"""Wearable and held meshes, Dredgeback and Hollowray."""
import json
import struct

import numpy as np

import dredgeback
from .core import EDITABLE, FLAT, ID, INERT, MODELS, blank, faces, ids, place, read, rgb, tile

SUITS = ("sounder", "lineman", "breaker")
SUIT_FINISH = {
    "bronze": "bronze", "gold": "brass", "brass": "brass", "copper": "copper",
    "graphite": "black", "black": "rubber", "dark": "rubber", "iron": "cast", "steel": "steel",
    "brown": "leather", "leather": "leather", "hide": "leather", "rust": "rust", "oxide": "oxide",
    "fire": "paint", "hazard": "paint", "navy": "enamel", "ivory": "paint", "bone": "paint",
    "teal": "paint", "forest": "oxide", "sea": "oxide", "amber": "lens", "arc": "lens", "flare": "lens",
}
DREDGE = {
    "canvas": "canvas", "fold": "canvas", "boot": "rubber", "hose": "rubber", "rib": "black",
    "leather": "leather", "strap": "leather", "brass": "brass", "trim": "brass", "bolt": "brass",
    "brassdark": "bronze", "gasket": "rubber", "copper": "copper", "rim": "copper", "bronze": "bronze",
    "plate": "oxide", "tank": "oxide", "steel": "steel", "iron": "cast", "silver": "polish",
    "bit": "cast", "glass": "lens", "lamp": "lens",
}


def suit_maps(folder, suit, image, meshes):
    """Bind material names from the editable models to the actual runtime UVs."""
    islands = {}
    for suffix in ("", "_fp"):
        name = suit + suffix
        model = folder / (name + ".bbmodel")
        for part in json.loads(model.read_text())["elements"]:
            if not part.get("export", True):
                continue
            kind = part["name"].split(" / ")[-1]
            # Edited Blockbench projects may introduce new non-luminous paints.
            material = SUIT_FINISH.get(kind, "paint")
            for face in part["faces"].values():
                if face.get("texture") is None:
                    continue
                x, y, u, v = face["uv"]
                x, u = sorted((round(x), round(u)))
                y, v = sorted((round(y), round(v)))
                if x < u and y < v:
                    key = (x, y, u, v)
                    islands.setdefault(key, set()).add(material)
    # A shared texel may be live on the visor and switchable on a helmet lamp.
    # Give the switch priority. The renderer already lights the active lens.
    active = np.zeros(image.shape[:2], dtype=bool)
    dark = np.zeros_like(active)
    for raw in meshes.values():
        for _, flags, *data in struct.iter_unpack(">BB19f", raw[4:]):
            x, y, u, v = np.rint(np.array(data[-4:]) * 512).astype(int)
            mask = active if flags & 1 and flags >> 1 != 4 else dark
            mask[min(y,v):max(y,v), min(x,u):max(x,u)] = True
    emit = active & ~dark & (image[:, :, 3] == 255)
    result = blank(image)
    # Build the border first, then write the actual islands. Some tool UVs
    # abut one another without the usual one-pixel padding.
    patches = []
    for (x, y, u, v), kinds in islands.items():
        mat = next(iter(kinds)) if len(kinds) == 1 else "paint"
        sl = np.s_[y:v, x:u]
        patch = tile(image[sl], mat, emission=emit[sl] * 138)
        if min(x, y) > 0 and max(u, v) < 512:
            place(result, patch, x, y, 1)
        patches.append((x, y, patch))
    for x, y, patch in patches:
        place(result, patch, x, y)
    # Suit padding can touch a second light, unlike the door atlases.
    result[1][:, :, 3][~emit] = 0
    result[0][image[:, :, 3] == 0] = FLAT
    result[1][image[:, :, 3] == 0] = INERT
    assert np.array_equal(result[1][:, :, 3] > 0, emit)
    return result


def dredge():
    image = read("entity/dredgeback")
    quads, texture = dredgeback.mesh()
    assert np.array_equal(texture, image[:, :, :3])
    result = blank(image)
    islands = {}
    for (_, kind, _, _, uv), (_, flags, *data) in zip(quads, faces("dredgeback"), strict=True):
        assert np.allclose(uv, np.asarray(data[-4:]) * dredgeback.N)
        assert bool(flags & 1) == (kind in ("glass", "lamp"))
        rect = tuple(np.rint(uv).astype(int))
        assert islands.setdefault(rect, kind) == kind
    for (x, y, u, v), kind in islands.items():
        patch = image[y:v, x:u]
        m = ids(patch, DREDGE[kind])
        if kind in ("tank", "plate", "bronze", "copper", "rim"):
            # Exposed copper and green patina appear on the same plate.
            r, g, b = rgb(patch)
            m[g > r * 1.12] = ID["oxide"]
            m[(r > g * 1.38) & (r > b * 1.75)] = ID["copper"]
        power = {"lamp": 116, "glass": 142}.get(kind, 0)
        pair = tile(patch, m, bevel=.04 if kind in ("bit", "steel", "bolt") else 0,
                    emission=power)
        place(result, pair, x, y, 1)
    return result


def ray():
    image = read("entity/hollowray")
    result = blank(image)
    # The animal is vertex-tinted. Only its existing three neutral luminous
    # masks get emission, so alert amber and calm turquoise both survive.
    lit = {11, 12, 13}
    used = set()
    for _, flags, *data in faces("hollowray"):
        x, y = (int(n * 256) // 64 for n in data[-4:-2])
        index = x + 4*y
        assert bool(flags & 1) == (index in lit)
        used.add(index)
    assert lit <= used
    for i in range(16):
        x, y = i % 4 * 64, i // 4 * 64
        kind = "fin" if i in (6, 7, 9, 10) else "skin"
        if i == 14:
            kind = "rubber"
        if i in lit:
            kind = "lens"
        patch = image[y:y+64, x:x+64]
        place(result, tile(patch, kind, emission=88 if i in lit else 0), x, y)
    return result


def generate(add):
    from repack import mesh
    for suit in SUITS:
        key = "armor/" + suit
        meshes = {name: (MODELS / (name + ".bin")).read_bytes() for name in (suit, suit + "_fp")}
        for name, data in meshes.items():
            assert mesh(EDITABLE / (name + ".bbmodel"), name.endswith("_fp")) == data, name
        add(key, suit_maps(EDITABLE, suit, read(key), meshes))
    add("entity/dredgeback", dredge())
    add("entity/hollowray", ray())
