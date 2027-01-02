"""Moving doors use a binary material index and three padded UVs per part."""
import struct
import numpy as np
from .core import MODELS, FLAT, ID, blank, colors, faces, ids, place, read, tile

DOORS = ("deck_hatch", "pressure_gate", "hadal_vault", "cargo_gate")
FINISHES = {"navy": 0, "black": 2, "brass": 3, "red": 4, "steel": 5, "ochre": 6}
SURFACE = {0: "enamel", 2: "black", 3: "brass", 4: "paint", 5: "steel", 6: "paint",
           7: "lens", 8: "rubber", 9: "glass", 10: "glass", 12: "oiled", 14: "polish"}


def panel(a, index):
    m = ids(a, SURFACE[index])
    if index == 3:
        m[colors(a, "6a5b39", "4b523c")] = ID["oxide"]
    if index in (0, 2, 4, 6):
        m[colors(a, "8f5733")] = ID["rust"]
        m[colors(a, "71828a")] = ID["steel"]
    if index == 0:
        m[colors(a, "dbc38b", "e2ad58")] = ID["brass"]
    h, w = m.shape
    ridges = np.zeros_like(m, dtype=np.float32)
    if min(h, w) >= 13 and index in (0, 2, 5):
        y, x = np.indices(m.shape)
        for u in (3, w-4):
            for v in (3, h-4):
                if a[v, u, :3].min() >= 130:
                    d2 = (x-u-.5)**2 + (y-v-.5)**2
                    ridges += .18 * np.maximum(0, 1-d2/3.5)
                    m[d2 < 1] = ID["rivets"]
    return tile(a, m, relief=ridges, emission=86 if index == 7 else 0,
                bevel=.065 if index in (3, 4, 5, 6, 12, 14) else 0)


def generate(add):
    for name in DOORS:
        key = "entity/" + name
        a = read(key)
        uv = (MODELS / (name + ".uv")).read_bytes()
        size, count = struct.unpack(">HH", uv[:4])
        parts = list(faces(name, ">BB7f"))
        rects = list(struct.iter_unpack(">4H", uv[4:]))
        assert size == a.shape[0] == a.shape[1] and count == len(parts)
        assert len(rects) == 3 * count
        islands = {}
        for i, (_, index, *_) in enumerate(parts):
            if name != "cargo_gate":
                index = {1: 0, 11: 4}.get(index, index)
            for rect in rects[3*i:3*i+3]:
                assert islands.setdefault(rect, index) == index
        pair = blank(a)
        mask = np.full(a.shape[:2], -1)
        for (x, y, w, h), index in islands.items():
            sl = np.s_[y-1:y+h+1, x-1:x+w+1]
            assert (mask[sl] == -1).all()
            mask[sl] = index
            patch = a[y:y+h, x:x+w]
            assert np.array_equal(np.pad(patch, ((1, 1), (1, 1), (0, 0)), mode="edge"), a[sl])
            place(pair, panel(patch, index), x, y, 1)
        glass = (mask == 9) | (mask == 10)
        assert bool(glass.any()) == (name in DOORS[:2])
        assert (pair[0][glass] == FLAT).all() and (pair[1][glass] == (210, 10, 0, 0)).all()
        assert np.array_equal(pair[1][:, :, 3] > 0, mask == 7)
        add(key, pair)
    for finish, index in FINISHES.items():
        key = "block/cargo_" + finish
        add(key, panel(read(key), index))
