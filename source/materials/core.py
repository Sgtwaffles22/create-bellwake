"""Numeric LabPBR 1.3 data. Base colour and transparency are always read-only."""
from pathlib import Path
import struct

import numpy as np
from PIL import Image

SOURCE = Path(__file__).resolve().parents[1]
ART = SOURCE / "res/assets/bellwake"
TEXTURES = ART / "textures"
MODELS = ART / "models"
EDITABLE = SOURCE.parent / "models"
FLAT = (128, 128, 255, 255)
INERT = (0, 10, 0, 0)

# Perceptual smoothness, linear F0 or LabPBR conductor, porosity / SSS, relief.
# Brass and bronze use tinted reflection. Weathering sits over bare conductors.
SURFACES = {
    "cast":    (91, 230, 0, .38),
    "steel":   (129, 230, 0, .36),
    "polish":  (176, 230, 0, .21),
    "rivets":  (149, 230, 0, .46),
    "copper":  (127, 234, 0, .34),
    "brass":   (151, 255, 0, .36),
    "bronze":  (112, 255, 0, .35),
    "oiled":   (134, 255, 0, .29),
    "black":   (78, 15, 0, .29),
    "paint":   (93, 11, 0, .23),
    "enamel":  (111, 11, 0, .18),
    "oxide":   (52, 10, 14, .38),
    "rust":    (42, 9, 23, .46),
    "glass":   (210, 10, 0, 0),
    "lens":    (181, 10, 0, 0),
    "halo":    (0, 0, 0, 0),
    "rubber":  (40, 9, 2, .15),
    "leather": (57, 9, 10, .22),
    "canvas":  (38, 8, 28, .25),
    "wood":    (53, 9, 12, .28),
    "paper":   (31, 8, 25, .13),
    "wax":     (107, 10, 0, .19),
    "rope":    (49, 9, 18, .48),
    "sand":    (33, 9, 55, .37),
    "coral":   (54, 10, 19, .24),
    "skin":    (82, 9, 81, .13),
    "fin":     (94, 10, 93, .12),
    "alloy":   (130, 255, 0, .34),
}
ID = {name: index for index, name in enumerate(SURFACES)}
PALETTE = np.array(list(SURFACES.values()), dtype=np.float32)


def read(name):
    with Image.open(TEXTURES / (name + ".png")) as image:
        return np.asarray(image.convert("RGBA"))


def faces(name, fmt=">BB19f"):
    raw = (MODELS / (name + ".bin")).read_bytes()
    assert len(raw) == 4 + struct.calcsize(fmt) * int.from_bytes(raw[:4]), name
    return struct.iter_unpack(fmt, raw[4:])


def blank(image):
    return tuple(np.full_like(image, color) for color in (FLAT, INERT))


def ids(image, name):
    return np.full(image.shape[:2], ID[name], dtype=np.uint8)


def rgb(image):
    return image[:, :, :3].astype(np.float32).transpose(2, 0, 1)


def colors(image, *hex_values):
    """Exact palette masks. A pale specular glint is not a light source."""
    r, g, b = image[:, :, :3].astype(np.int32).transpose(2, 0, 1)
    return np.isin((r << 16) | (g << 8) | b, [int(c, 16) for c in hex_values])


def tile(image, material, *, emission=0, relief=0, bevel=0, repeat=False):
    """Shade one UV island. Derivatives never include another face or cutout."""
    if isinstance(material, str):
        material = ids(image, material)
    sm, f0, porosity, strength = PALETTE[material].transpose(2, 0, 1)
    r, g, b = rgb(image)
    value = (r * .26 + g * .62 + b * .12) / 255
    visible = image[:, :, 3] > 0
    if not visible.any():
        return blank(image)
    variation = value - value[visible].mean()
    height = variation * strength + relief
    if bevel and min(value.shape) >= 4:
        y, x = np.indices(value.shape)
        height += bevel * ((x > 0) & (x < x.shape[1]-1) & (y > 0) & (y < y.shape[0]-1))
    mode = "wrap" if repeat else "edge"
    samples = np.pad(height, 1, mode=mode)
    solid = np.pad(visible, 1, mode=mode)

    def at(y, x):
        return np.where(solid[y, x], samples[y, x], height)

    # DirectX convention. Green points down the image. A flat alpha keeps
    # parallax from wrapping across tile boundaries on animated equipment.
    mid = slice(1, -1)
    dx = .82 * (at(mid, slice(None, -2)) - at(mid, slice(2, None)))
    dy = .82 * (at(slice(None, -2), mid) - at(slice(2, None), mid))
    scale = 127.5 / np.sqrt(1 + dx * dx + dy * dy)
    normal, spec = blank(image)
    normal[:, :, 0] = np.rint(127.5 + scale * dx)
    normal[:, :, 1] = np.rint(127.5 + scale * dy)
    normal[:, :, 2] = np.rint(255 - 66 * np.clip(-height, 0, .34))
    normal[(strength == 0) | ~visible] = FLAT
    spec[:, :, 0] = np.rint(sm + np.where(strength == 0, 0, variation * 48)).clip(0, 255)
    spec[:, :, 1] = f0
    spec[:, :, 2] = porosity
    # 255 is the ignored legacy alpha. Use 0 throughout unlit areas so mip
    # interpolation with light masks cannot introduce a bright fringe.
    spec[:, :, 3] = np.where(image[:, :, 3] == 255,
                             np.rint(emission * (.36 + .64 * value)).clip(0, 254), 0)
    spec[~visible] = INERT
    return normal, spec


def place(pair, sub, x, y, pad=0):
    """Copy the UV island with the same border as its colour sprite."""
    h, w = sub[0].shape[:2]
    for target, data in zip(pair, sub):
        if pad:
            data = np.pad(data, ((pad, pad), (pad, pad), (0, 0)), mode="edge")
        target[y-pad:y+h+pad, x-pad:x+w+pad] = data
