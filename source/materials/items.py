"""Authored sprite palettes for held items, frames, drops and Create workpieces."""
import numpy as np
from .core import ID, colors, ids, read, rgb, tile

# Swatches are local to their original sprite family. In particular the
# charter's cream paper and red wax are neither luminous glass nor brass.
FAMILIES = [
    (" ".join(s+"_"+p for s in ("breaker", "lineman", "sounder")
              for p in ("boots", "leggings", "chestplate", "helmet")), {
        "brass": "592d21 9e5424 cf8535 ffbf4b ffe69c ffffce",
        "copper": "41171c 832e20 c34c26 eb793a ffac59 ffde91",
        "steel": "1a1825 35323e 5c5662 8c8888 ccc9ba fffae0",
        "leather": "241522 472329 753d2b ae613a ea9b53 fdc685",
        "lens": "87280e d74c0a f88708 ffbb22 ffff82 fffee2",
    }),
    ("bell_floodlights bell_sonar bell_locker bell_ballast bell_umbilical bell_claw "
     "bell_legs bell_blackout bell_instruments", {
        "steel": "484656 7b7880", "polish": "ccd1c4", "wood": "492621",
        "brass": "89502b ca8337 ffcb67 fff3bf", "rubber": "252334",
        "lens": "d73525 ff8660 93ffe3 183437 0f4d52 152735 197976 2cb8a4 8affdf 9bffea",
    }),
    ("black_box_tug black_box_liner black_box_cable black_box_survey black_box_paddle "
     "station_charter hull_band breakaway_coupling", {
        "paper": "fff1bd dfbd84 a97a5a", "steel": "aeb9b1 576577 334051",
        "brass": "ffe09e bf7c37 774226", "black": "53525a 373344 232535",
    }),
    ("pressure_glass reinforced_seal helmet_lamp twin_tank_frame "
     "incomplete_emergency_ascent incomplete_breaker_helmet", {
        "steel": "475364 8699a1 dae8cf", "brass": "50271c 995126 d38133 f7c663 fff5be",
        "glass": "103343 1a686e 44bdac bcffdd", "lens": "f3982d ffd453 fffab8 ffffef",
        "rubber": "203041",
    }),
    ("hydraulic_claw repair_fork sonar", {
        "brass": "593224 9d5624 d68a36 ffc154 ffed9d", "steel": "252534 464551 787b83 b5c2c0 eff3e1",
        "copper": "501e1b 8b371f c65a29 eb8340 ffbc65",
        "lens": "0d4b79 148aba 31d8f5 92fdff fbfffa 0c332c 0c4940 337866 398a65 72c97d 9bf5bd b2ffcf",
    }),
    ("ore_radar mob_radar inspection_module", {
        "lens": "061416 09282e 164952 21d9bd 2b6966 c2fff5 9e5c23 e5892b ffbd39 fff6ab "
                "097584 133842 18b8b9 39ecdc e3fcfe fdffda",
        "brass": "592a1c 693018 6e371d a45d27 b56724 c67c36 c77a33 efab51 ffcb67 ffd97b "
                 "743e26 92431f 994929 ab6832 b26835 c48132 e39339 f4bc61 ffbe50 ffcf72 ffe499 ffffad",
        "cast": "34323a 49212a 613b28",
    }),
    ("reinforced_plate abyssal_plate", {
        "brass": "361e20 6d371c af6229 da923a f5c767 fff2b5",
        "steel": "26323d 455563 73838a 9caeb2 cddbd6 fff6d3",
        "alloy": "101627 172e42 13505d 26747b 50b0a7 a7ffde",
    }),
    ("dredgeback_call", {"brass": "6c3323 b85b28 f6aa3e ffed99", "oxide": "123039 146461 38b8a8"}),
    ("echo_lens", {"brass": "894525 e5a245 fff2ab", "glass": "115462 277e80 7df3d5 efffff f7ffff"}),
    ("hadal_alloy", {"alloy": "153646 277e80 364559 4ca6a2 678393 7df3d5 c7fff0 fff2ab"}),
    ("hush_coil", {"bronze": "563b33 e5a245 fff2ab", "alloy": "7df3d5 e8fffc", "cast": "364559 18293e"}),
    ("emergency_repair_kit", {"canvas": "203c3d 284647 35635e 437975 79b59a", "steel": "44424c 968b81",
                              "brass": "77422a 90532a 96552d c89854 e4c47b e8ac57 ecb359 fcd380 ffe8ad fff1c2"}),
]


def generate(add):
    for names, palette in FAMILIES:
        for name in names.split():
            key = "item/" + name
            a = read(key)
            m = ids(a, "paint")
            m[np.max(a[:, :, :3], axis=2) < 39] = ID["rubber"]
            for kind, swatches in palette.items():
                m[colors(a, *swatches.split())] = ID[kind]
            if name == "station_charter":
                m[colors(a, "ffab70", "c04231", "79232c")] = ID["wax"]
            if name == "bell_floodlights":
                y, x = np.indices(m.shape)
                lenses = ((abs(x-9) <= 3) | (abs(x-22) <= 3)) & (abs(y-16) <= 3)
                m[lenses & colors(a, "fff3bf", "ffcb67")] = ID["lens"]
            if name == "bell_umbilical":
                m[m == ID["wood"]] = ID["rope"]
            # Offline components have no live power state. Reflections only.
            add(key, tile(a, m))

    # This sprite is a shaded projection of the auger, not a palette icon.
    key = "item/pneumatic_drill"
    a = read(key)
    r, g, b = rgb(a)
    m = ids(a, "cast")
    m[(r > g * 1.12) & (g > b * 1.15)] = ID["brass"]
    m[(b > r) & (b > 75)] = ID["steel"]
    m[np.maximum.reduce((r, g, b)) < 38] = ID["rubber"]
    add(key, tile(a, m))
