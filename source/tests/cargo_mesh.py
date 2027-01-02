"""Offline Cargo Gate clearances. Run from the source directory after bulkheads.py."""
from math import cos, sin, hypot
from pathlib import Path
import struct
from door_atlas import check_atlas

base = Path(__file__).resolve().parents[1] / 'res/assets/bellwake/models'
data = (base/'cargo_gate.bin').read_bytes()
parts = list(struct.iter_unpack('>BB7f', data[4:]))
assert len(parts) == int.from_bytes(data[:4])
assert {p[0] for p in parts} == {0,3,4,5,6,13,14,15,16}
assert b'glass' not in (base/'item/cargo_gate.json').read_bytes()

for joint, material, cx, cy, cz, width, height, depth, angle in parts:
    assert material not in (9,10)
    assert abs(cz) + depth/2 <= .5
    sign = -1 if joint % 2 else 1
    for u in (-width/2, width/2):
        for v in (-height/2, height/2):
            x = cx + u*cos(angle) - v*sin(angle)
            y = cy + u*sin(angle) + v*cos(angle)
            assert abs(x) <= 2.50001 and -.00001 <= y <= 5.00001
            if joint == 0 and .06 < y < 4.42:
                assert abs(x) >= 2.15625
            if joint in (5,6):
                # Worst case over all angles, including between client frames.
                assert hypot(x-sign*.272, y-4.714) <= 5-4.714
            elif joint in (3,4,13,14,15,16):
                # The rotor reaches its vertical park position before sliding.
                assert sign*x >= -1e-6
                retraction = .63 if joint in (15,16) else 0
                assert x*sign + 2.22 - retraction >= 2.186
print(f'PASS Cargo Gate • {len(parts)} parts, solid leaves, gear sweep, lock seam and parked clearance')

check_atlas(base, 'cargo_gate', parts)
