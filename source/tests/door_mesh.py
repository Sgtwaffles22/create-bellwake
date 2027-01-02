"""Check packed door surfaces for coplanar overlaps and blocked sightlines."""
from collections import defaultdict
from math import cos, sin
from pathlib import Path
import struct
from door_atlas import check_atlas

BASE = Path(__file__).resolve().parents[1] / 'res/assets/bellwake/models'
EPS = 1e-5
GLASS, GLINT = 9, 10

def dot(a, b):
    return a[0]*b[0] + a[1]*b[1]

def radius(edges, axis):
    return sum(abs(dot(edge, axis)) for edge in edges)

def faces(part):
    _, material, x, y, z, w, h, d, a = part
    u, v = (cos(a), sin(a)), (-sin(a), cos(a))
    for sign in (-1, 1):
        # The renderer uses one front quad per pane and reflection.
        if material in (GLASS, GLINT) and sign == -1:
            continue
        yield (0, 0, sign, z+sign*d/2), (x, y), (u, v), (w/2, h/2)
        if material in (GLASS, GLINT):
            continue
        for (s, t), normal, tangent in ((u, w, h), (v, h, w)):
            key = sign*s, sign*t, 0, sign*(x*s+y*t)+normal/2
            yield key, (sign*(x*t-y*s), z), ((1, 0), (0, 1)), (tangent/2, d/2)

def check_planes(parts):
    # Project same-facing rectangles into their shared plane and use the
    # separating axis test. Flush neighbors sharing only an edge are fine.
    planes = defaultdict(list)
    for index, part in enumerate(parts):
        for plane, center, axes, scales in faces(part):
            key = tuple(round(n, 5) for n in plane)
            edges = [(u*r, v*r) for (u, v), r in zip(axes, scales)]
            for other, point, directions, sides in planes[key]:
                delta = center[0]-point[0], center[1]-point[1]
                assert any(abs(dot(delta, a)) >= radius(edges, a) + radius(sides, a) - EPS
                           for a in axes+directions), (index, other, key)
            planes[key].append((index, center, axes, edges))

def check_windows(parts, count):
    panes = [p for p in parts if p[1] == GLASS]
    assert len(panes) == count
    for _, _, x, y, _, w, h, _, _ in panes:
        for i in range(-2, 3):
            for j in range(-2, 3):
                for _, m, cx, cy, _, width, height, _, a in parts:
                    if m in (GLASS, GLINT):
                        continue
                    dx, dy = x+w*i/8-cx, y+h*j/8-cy
                    assert abs(dx*cos(a)+dy*sin(a)) >= width/2 or abs(dy*cos(a)-dx*sin(a)) >= height/2, (m,cx,cy)

def check_hatch(parts):
    # In a closed hatch, every projected point outside the porthole must hit
    # opaque material. Use the exact interval endpoints, not a pixel grid.
    edges=[{-.5,.5},{0,2}]
    rects=[]
    for joint,mat,x,y,z,w,h,d,a in parts:
        if a or mat in (GLASS,GLINT):continue
        rect=(x-w/2,x+w/2,y-h/2,y+h/2)
        rects.append(rect)
        edges[0].update(rect[:2])
        edges[1].update(rect[2:])
    def mids(values):
        ordered=sorted(values)
        return [(lo+hi)/2 for lo,hi in zip(ordered,ordered[1:]) if hi-lo>EPS]
    for u in mids(edges[0]):
        for v in mids(edges[1]):
            if abs(u)<.177 and abs(v-1.307)<.177:continue
            assert any(x<=u<=X and y<=v<=Y for x,X,y,Y in rects),('daylight',u,v)
    # The octagonal brass outer edge covers all four corners of the cutout.
    from math import hypot
    cut=max(w for j,m,x,y,z,w,h,d,a in parts if j==1 and m==1 and abs(x)<EPS)
    outer=max(y+h/2-1.307 for j,m,x,y,z,w,h,d,a in parts if j==1 and m==3 and not a)
    assert hypot(cut/2,cut/2)<outer
    print('PASS closed hatch perimeter and porthole corners')

for name, count in [('deck_hatch',1), ('pressure_gate',2), ('hadal_vault',0), ('cargo_gate',0)]:
    data = (BASE / (name+'.bin')).read_bytes()
    parts = list(struct.iter_unpack('>BB7f', data[4:]))
    assert len(parts) == int.from_bytes(data[:4])
    check_planes(parts)
    check_atlas(BASE, name, parts)
    check_windows(parts, count)
    if name=="deck_hatch":check_hatch(parts)
    print(f'PASS {name} • {len(parts)} parts, no overlapping outward faces, {count} clear panes')
