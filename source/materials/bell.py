"""All nine cabin and winch finishes share a layout, but not the same alloys."""
from collections import defaultdict
import numpy as np
import bell_model as bell
from .core import FLAT, ID, blank, faces, ids, place, read, tile

# Tuples describe the trim, the bright edge strip and the coloured hull.
FINISH = {
    "black":  ("brass", "brass", "cast"),
    "white":  ("brass", "polish", "enamel"),
    "yellow": ("bronze", "brass", "paint"),
    "blue":   ("brass", "brass", "enamel"),
    "red":    ("brass", "brass", "paint"),
    "orange": ("paint", "paint", "cast"),
    "cyan":   ("steel", "enamel", "oxide"),
    "purple": ("steel", "polish", "enamel"),
    "brown":  ("copper", "copper", "copper"),
}


def finishes(dye):
    trim, strip, hull = FINISH[dye]
    return {
        "iron": "cast" if dye in ("black", "orange", "yellow") else "black",
        "rim": "black", "rubber": "rubber", "steel": "steel", "black": "black" if dye == "black" else hull,
        "gunmetal": "paint" if dye in ("red", "purple", "orange") else "cast",
        "gold": strip, "brass": trim, "plate": hull, "oxide": "oxide", "paint": "paint",
        "seat": "leather", "cord": "rope", "lamp": "lens", "red": "lens", "dial": "lens", "glass": "glass",
    }


def layout():
    # Reconstruct UV rectangles only. Do not call save() or replace any models.
    bell.quadlist.clear()
    bell.disks.clear()
    bell.shell()
    for sign in (-1, 1):
        bell.box("cord" if sign < 0 else "rim", sign*.045, .5, 0, .077, 1, .08)
    bell.upgrades()
    tiles, coords = bell.mapping()
    users = defaultdict(set)
    for (kind, *_), uv, (group, flags, *data) in zip(
            bell.quadlist, coords, faces("diving_bell", ">BB23f"), strict=True):
        if group == 2:  # Cable has its own wrapping sampler.
            continue
        assert np.allclose(uv.ravel(), data[-8:], rtol=0, atol=1e-6)
        # A shared UV may be used for a switchable floodlight or blackout lamp.
        # Leave these under the control of BellRenderer, even when the same
        # island also occurs on a normally illuminated part of the cabin.
        users[kind].add(bool(flags & 1) and not flags & 8 and group != 10)
    lit = {key for key, uses in users.items() if uses == {True}}
    assert lit == {"dial", "red"}
    return tiles, lit


def generate(add):
    tiles, lit = layout()
    assert FINISH.keys() == bell.finishes.keys()
    for dye in FINISH:
        surfaces = finishes(dye)
        suffix = bell.suffix(dye)
        key = "entity/diving_bell" + suffix
        a = read(key)
        assert np.array_equal(a, bell.panels(tiles, dye)), key
        pair = blank(a)
        for (kind, w, h, disk), (x, y) in tiles.items():
            patch = a[y:y+h, x:x+w]
            metal = ids(patch, surfaces[kind])
            relief = np.zeros_like(metal, dtype=np.float32)
            hard = kind not in ("glass", "lamp", "red", "dial", "seat", "rubber", "cord")
            if hard and min(w, h) >= 9 and not disk:
                # Match the four studs authored in bell_model.panels.
                for i in (2, w-3):
                    for j in (2, h-3):
                        metal[j, i] = ID["brass" if kind in ("gold", "brass") else "rivets"]
                        relief[j, i] = .15
            data = tile(patch, metal, bevel=.043 if hard and not disk else 0,
                        relief=relief, emission=94 if kind in lit else 0)
            place(pair, data, x, y, 1)
        glass = (a[:, :, 3] > 0) & (a[:, :, 3] < 255)
        assert glass.any() and (pair[0][glass] == FLAT).all()
        assert (pair[1][glass] == (210, 10, 0, 0)).all()
        add(key, pair)

        atlas = bell.atlas(dye)
        for kind in ("iron", "black", "brass", "gold"):
            name = "block/winch_" + kind + suffix
            image = read(name)
            offset = list(bell.colors).index(kind)*32
            assert np.array_equal(image, atlas[offset:offset+32]), name
            metal = ids(image, surfaces[kind])
            relief = np.zeros_like(metal, dtype=np.float32)
            for x in (3, 27):
                for y in (3, 27):
                    metal[y:y+2, x:x+2] = ID["brass" if kind in ("brass", "gold") else "rivets"]
                    relief[y:y+2, x:x+2] = .135
            add(name, tile(image, metal, relief=relief, bevel=.06))

    # Prevent light bleeding between the two separately sampled half-widths.
    cable = read("entity/bell_cable")
    pair = blank(cable)
    for x, mat in ((0, "rope"), (4, "rubber")):
        place(pair, tile(cable[:, x:x+4], mat, repeat=True), x, 0)
    add("entity/bell_cable", pair)
