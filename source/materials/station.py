"""Hull finishes, rescue equipment, station hardware and alarm lighting."""
import numpy as np
from .core import ID, blank, colors, ids, place, read, rgb, tile

# Same order as ships/fleet.py. Each section repeats at the original texel density.
PLATES = (
    ("iron", "cast", "68524a"), ("rusted", "rust", "5c3227"),
    ("ochre", "paint", "905834"), ("ivory", "enamel", "ad8259"),
    ("verdigris", "oxide", "665645"),
)


def hull(add):
    plates = []
    for name, base, pits in PLATES:
        key = "block/" + name + "_plating"
        image = read(key)
        m = ids(image, base)
        # PlatingArt varies each pit by the same signed amount in all channels.
        delta = image[:, :, :3].astype(int) - list(bytes.fromhex(pits))
        corrosion = (np.ptp(delta, axis=2) == 0) & (abs(delta[:, :, 0]) <= 10)
        m[corrosion] = ID["rust"]
        relief = np.where(corrosion, -.068, 0)
        # Give each 2x2 fastener a rounded shoulder and a shallow recess.
        y, x = np.indices(m.shape)
        for i in (4, 27):
            for j in (4, 27):
                r = (x-i-.5)**2 + (y-j-.5)**2
                relief += np.where(r < 1, .17, np.where(r < 5, -.035, 0))
                m[r < 1] = ID[{"ochre": "brass", "rusted": "bronze",
                               "verdigris": "copper"}.get(name, "rivets")]
        pair = tile(image, m, bevel=.056, relief=relief, repeat=True)
        plates.append((image, pair))
        add(key, pair)

    image = read("block/fleet")
    result = blank(image)
    size = image.shape[0] // 4
    assert image.shape[:2] == (size*4, size*4) and size % 32 == 0
    others = ("black", "glass", "wood", "brass", "coral", "coral", "coral", "coral",
              "steel", "sand", "rubber")
    for i in range(16):
        x, y = (i % 4)*size, (i // 4)*size
        patch = image[y:y+size, x:x+size]
        copies = (size//32, size//32, 1)
        if i < len(plates):
            diffuse, pair = plates[i]
        else:
            diffuse = patch[:32, :32]
            pair = tile(diffuse, others[i-len(plates)], repeat=True)
        assert np.array_equal(patch, np.tile(diffuse, copies)), i
        place(result, tuple(np.tile(v, copies) for v in pair), x, y)
    add("block/fleet", result)


def rescue():
    a = read("block/emergency_ascent")
    result = blank(a)
    # Per-face slots from rescue_model.py. Tape reflects, only beacon lenses emit.
    slots = ("black", "enamel", "brass", "bronze", "enamel", "rubber", "oxide", "paint",
             "paint", "steel", "rubber", "oxide", "paint", "paint", "glass", "lens")
    for i, kind in enumerate(slots):
        x, y = (i % 4)*32, (i // 4)*32
        patch = a[y:y+32, x:x+32]
        m = ids(patch, kind)
        if i == 10:
            m[colors(patch, "6f7270")] = ID["steel"]
        if i == 14:
            m[colors(patch, "bc7934", "fdd77a")] = ID["brass"]
        pair = tile(patch, m, emission=80 if i == 15 else 0)
        if i == 4:
            pair[1][:, :, 0] = 158  # Reflective strip
        place(result, pair, x, y)
    return result


def generate(add):
    hull(add)
    add("block/emergency_ascent", rescue())
    # White tint mask shared by moving parts. Colour comes from the renderer.
    add("block/bulkhead_trim", tile(read("block/bulkhead_trim"), "enamel"))
    for age in range(2):
        key = f"block/patch_{age}"
        a = read(key)
        m = ids(a, "rubber")
        m[6:26, 6:26] = ID["rust" if age else "oxide"]
        m[colors(a, "966239", "c69959", "543824", "f7d890", "6b4024", "eaa44e", "9e602f")] = ID["brass"]
        m[colors(a, "bbb3a2", "413836")] = ID["steel"]
        m[colors(a, "ffe099", "ffbf6a")] = ID["paint"]
        add(key, tile(a, m, bevel=.07))
    for stage in (1, 2):
        key = f"block/observation_window_fracture_{stage}"
        a = read(key)
        cuts = colors(a, "182b39", "28384a")
        # Only fracture lines are sampled here. Clear pixels have no reflection.
        n, s = tile(a, "enamel", relief=np.where(cuts, -.12, 0))
        s[cuts, 0] = 65
        s[(a[:, :, 3] > 0) & ~cuts, 0] = 163
        add(key, (n, s))

    a = read("entity/shutter_slat")
    result = blank(a)
    for offset in (0, 32):
        patch = a[offset:offset+32]
        m = ids(patch, "cast")
        r, g, b = rgb(patch)
        m[r > b * 1.25] = ID["brass"]
        if offset:
            m[23:] = ID["paint"]
        j = np.arange(32)[:, None]
        ribs = np.where(j % 8 == 0, -.10, np.where(j % 8 == 1, .085, 0))
        place(result, tile(patch, m, relief=ribs), 0, offset)
    add("entity/shutter_slat", result)

    for state, strength in (("amber", 107), ("red", 155), ("dim", 35)):
        key = "block/safety_" + state
        add(key, tile(read(key), "lens", emission=strength))
    a = read("entity/rotor_lens")
    m = ids(a, "lens")
    frame = colors(a, "331b1d", "966138", "de9745")
    m[frame] = ID["bronze"]
    add("entity/rotor_lens", tile(a, m, emission=120 * ~frame))
    # The semi-transparent halo already fades, pulses and rotates at full light.
    # Avoid specular highlights or a second emissive pass on the billboard.
    add("entity/rotor_glow", tile(read("entity/rotor_glow"), "halo"))
