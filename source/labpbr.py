"""Build or verify Bellwake's optional LabPBR materials. Run from source with Python 3."""
import argparse
import io
import json
import re
from collections import Counter
from pathlib import Path
from zipfile import ZipFile

import numpy as np
from PIL import Image

from materials import bell, doors, entities, items, station
from materials.core import FLAT, INERT, SOURCE, TEXTURES, read

PREFIX = "assets/bellwake/textures/"
SUFFIXES = ("_n", "_s")
FAMILIES = {"armor", "block", "entity", "item"}
FILTER = "assets/minecraft/atlases/blocks.json"


def check_filter(names, maps):
    """Minecraft searches the path. An unanchored _s would also remove cargo_steel."""
    atlas = json.loads((SOURCE / "res" / FILTER).read_text())
    source, = atlas["sources"]
    assert source["type"] == "minecraft:filter"
    pattern = source["pattern"]
    path = re.compile(pattern["path"])
    namespace = re.compile(pattern["namespace"])
    assert namespace.search("bellwake")
    for other in ("minecraft", "create", "bellwake_extra", "other_bellwake"):
        assert not namespace.search(other)
    assert not any(path.search(key) for key in names)
    for key in maps:
        assert bool(path.search(key)) == key.startswith(("block/", "item/")), key
    for key in ("block/cargo_navy", "block/cargo_steel", "item/bell_sonar", "item/black_box_survey",
                "item/reinforced_seal", "other/item/test_s", "gui/test_n", "particle/test_s"):
        assert not path.search(key), key
    return atlas


def inventory():
    names = set()
    aux = set()
    for file in TEXTURES.rglob("*.png"):
        key = file.relative_to(TEXTURES).with_suffix("").as_posix()
        family = key.split("/")[0]
        if key.endswith(SUFFIXES):
            aux.add(key)
        elif family in FAMILIES:
            names.add(key)
        elif family not in {"gui", "particle"}:
            raise ValueError("Unclassified texture " + key)
    return names, aux


def validate(key, pair):
    a = read(key)
    n, s = pair
    assert n.shape == s.shape == a.shape and s.dtype == n.dtype == np.uint8, key
    assert np.all(n[:, :, 3] == 255), key
    assert np.all(np.sum((n[:, :, :2].astype(float) / 127.5 - 1)**2, axis=2) < 1), key
    assert np.all(n[a[:, :, 3] == 0] == FLAT) and np.all(s[a[:, :, 3] == 0] == INERT), key
    assert not np.any(s[a[:, :, 3] < 255, 3]), key
    assert np.all(s[:, :, 3] < 255), key
    assert key == "entity/hollowray" or np.all(s[:, :, 2] <= 64), key
    if s[:, :, 3].any():
        assert key.startswith(("armor/", "entity/diving_bell", "block/safety_")) or key in {
            "entity/dredgeback", "entity/hollowray", "entity/rotor_lens", "block/emergency_ascent",
            *("entity/" + door for door in doors.DOORS)
        }, key


def generate():
    names, existing = inventory()
    output = {}
    covered = set()

    def add(key, pair):
        assert key in names and key not in covered, key
        validate(key, pair)
        covered.add(key)
        for suffix, data in zip(SUFFIXES, pair, strict=True):
            output[key + suffix] = data

    for module in (bell, doors, entities, items, station):
        module.generate(add)
    if names != covered:
        raise ValueError("Missing material recipes for " + str(sorted(names - covered)))
    if existing - output.keys():
        raise ValueError("Orphan material maps " + str(sorted(existing - output.keys())))
    check_filter(names, output)
    print("Physical textures:", dict(sorted(Counter(k.split("/")[0] for k in names).items())))
    return output


def check(name, data, raw):
    with Image.open(io.BytesIO(raw)) as img:
        if img.mode != "RGBA" or img.format != "PNG" or not np.array_equal(np.asarray(img), data):
            raise ValueError("Mismatched material channels in " + name)


def main():
    if not __debug__:
        raise RuntimeError("Do not disable the asset checks with python -O")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify on disk without writing")
    parser.add_argument("--jar", type=Path, help="also verify a built JAR, without writing")
    args = parser.parse_args()
    output = generate()
    for name, data in output.items():
        file = TEXTURES / (name + ".png")
        if not args.check and not args.jar:
            Image.fromarray(data).save(file, compress_level=9)
        check(name, data, file.read_bytes())
    if args.jar:
        with ZipFile(args.jar) as jar:
            entries = jar.namelist()
            assert jar.testzip() is None and len(entries) == len(set(entries))
            actual = {key for key in entries if key.startswith(PREFIX) and key.endswith(".png")}
            assert actual == {PREFIX + p.relative_to(TEXTURES).as_posix() for p in TEXTURES.rglob("*.png")}
            for name, data in output.items():
                check(name, data, jar.read(PREFIX + name + ".png"))
            for path in actual:
                if not path[:-4].endswith(SUFFIXES):
                    assert jar.read(path) == (SOURCE / "res" / path).read_bytes(), path
            assert json.loads(jar.read(FILTER)) == check_filter(inventory()[0], output)
    print("PASS", len(output), "LabPBR maps, UVs, DirectX normals, alpha and emissive masks.")


if __name__ == "__main__":
    main()
