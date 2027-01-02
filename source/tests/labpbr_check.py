"""Regression checks on the actual on-disk maps and optional release JARs."""
from collections import Counter
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
from zipfile import ZipFile

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import labpbr
from materials.core import EDITABLE, FLAT, INERT, TEXTURES, faces, read, tile
from materials.entities import SUITS
from materials.station import PLATES
from repack import repack


def artwork():
    names, aux = labpbr.inventory()
    assert Counter(key.split('/')[0] for key in names) == {
        "armor": 3, "entity": 19, "block": 57, "item": 49}
    assert aux == {name + suffix for name in names for suffix in labpbr.SUFFIXES}
    labpbr.check_filter(names, aux)
    assert sum(file.suffix == ".png" for file in (TEXTURES / "gui").rglob("*")) == 32
    assert len(list((TEXTURES / "particle").rglob("*.png"))) == 5
    for key in names:
        a, n, s = (read(key + part) for part in ("", "_n", "_s"))
        labpbr.validate(key, (n, s))
        if key.startswith("item/"):
            assert not s[:, :, 3].any(), key
        if key.startswith("entity/diving_bell"):
            glass = (a[:, :, 3] > 0) & (a[:, :, 3] < 255)
            assert glass.any() and np.all(n[glass] == FLAT)
            assert np.all(s[glass] == (210, 10, 0, 0))
    for suit in SUITS:
        lamp = np.zeros((512, 512), dtype=bool)
        for _, flags, *data in faces(suit):
            if flags >> 1 == 4:
                x, y, u, v = np.rint(np.array(data[-4:]) * 512).astype(int)
                lamp[min(y,v):max(y,v), min(x,u):max(x,u)] = True
        light = read("armor/" + suit + "_s")[:, :, 3]
        assert lamp.any() and light.any() and not light[lamp].any(), suit
    for suffix in labpbr.SUFFIXES:
        fleet = read("block/fleet" + suffix)
        size = len(fleet) // 4
        for index, (name, *_) in enumerate(PLATES):
            u, v = index % 4 * size, index // 4 * size
            plate = read("block/" + name + "_plating" + suffix)
            assert np.array_equal(fleet[v:v+size, u:u+size], np.tile(plate, (size//32, size//32, 1)))
    print("PASS 128 paired surfaces, atlas filter, 37 unmodified effects, unlit switches, hull and glass")


def slopes():
    data = np.full((5, 5, 4), 255, dtype=np.uint8)
    raised = np.zeros((5, 5))
    raised[2, 2] = .25
    n, _ = tile(data, "cast", relief=raised)
    assert n[2, 1, 0] < 128 < n[2, 3, 0] and n[1, 2, 1] < 128 < n[3, 2, 1]
    # An adjacent transparent pixel must be inert whatever RGB data it carries.
    data[0, :, :] = 0
    n, s = tile(data, "paint")
    assert np.all(n == FLAT) and np.all(s[0] == INERT)
    print("PASS DirectX orientation, flat height and cutout edges")


def roundtrip(jar):
    with TemporaryDirectory() as dest:
        out = Path(dest) / "roundtrip.jar"
        repack(EDITABLE, jar, out)
        with ZipFile(jar) as original, ZipFile(out) as copied:
            assert original.namelist() == copied.namelist()
            for key in copied.namelist():
                if key.startswith(labpbr.PREFIX + "armor/") and key.endswith(("_s.png", "_n.png")):
                    labpbr.check(key, read(key[len(labpbr.PREFIX):-4]), copied.read(key))
                else:
                    assert copied.read(key) == original.read(key), key
    print("PASS wearable and first-person suit repack", Path(jar).name)


def release(current, previous):
    metadata = "META-INF/neoforge.mods.toml"
    with ZipFile(previous) as old, ZipFile(current) as new:
        old_keys, new_keys = [set(n for n in z.namelist() if not n.endswith("/")) for z in (old, new)]
        assert not old_keys - new_keys
        assert new_keys - old_keys == {labpbr.FILTER, *(
            labpbr.PREFIX + key + ".png" for key in labpbr.inventory()[1])}
        assert old.read(metadata).replace(b'13.15.Beta', b'13.16.Beta') == new.read(metadata)
        for key in old_keys - {metadata}:
            assert new.read(key) == old.read(key), key
    print("PASS 13.15.Beta upgrade adds only shader maps, the scoped atlas filter and version metadata")


if __name__ == "__main__":
    if not __debug__:
        raise RuntimeError("Run checks without -O")
    if len(sys.argv) > 3:
        raise SystemExit("usage: python3 tests/labpbr_check.py [13.16.jar [13.15.jar]]")
    slopes()
    artwork()
    for path in sys.argv[1:]:
        roundtrip(path)
    if len(sys.argv) == 3:
        release(*sys.argv[1:])
