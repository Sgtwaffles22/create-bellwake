"""Split planar machinery at cell boundaries, sharing identical sections."""
from collections import defaultdict
from math import ceil, cos, floor, hypot, sin, tau
from hashlib import sha256
from sections import cut, define, place, prism, SQUARE


class Panel:
    def __init__(self):
        self.cells = defaultdict(list)

    def polygon(self, material, points, lo, hi):
        us, vs = zip(*points)
        for i in range(floor(min(us)), ceil(max(us))):
            for j in range(floor(min(vs)), ceil(max(vs))):
                poly = [(u-i, v-j) for u,v in points]
                for a,b,c in ((1,0,1),(-1,0,0),(0,1,1),(0,-1,0)):
                    poly = cut(poly,a,b,c)
                    if not poly:
                        break
                poly = list(dict.fromkeys((round(u,5),round(v,5)) for u,v in poly))
                poly = [q for p,q,r in zip(poly[-1:]+poly[:-1],poly,poly[1:]+poly[:1])
                        if abs((q[0]-p[0])*(r[1]-q[1])-(r[0]-q[0])*(q[1]-p[1]))>1e-6]
                if len(poly)>=3:
                    self.cells[i,j].append((material,poly,lo,hi))

    def beam(self, material, start, end, width, lo, hi):
        x,y = start
        a,b = end
        k = width*.5/hypot(a-x,b-y)
        u,v = (y-b)*k,(a-x)*k
        self.polygon(material,[(x-u,y-v),(a-u,b-v),(a+u,b+v),(x+u,y+v)],lo,hi)

    def disk(self, material, x, y, r, lo, hi, n=16):
        self.polygon(material,[(x+r*cos(i*tau/n),y+r*sin(i*tau/n)) for i in range(n)],lo,hi)

    def install(self, s, label, position, side=0):
        # On a lateral panel the horizontal drawing axis is Z. Swap the
        # profile axes and reverse winding. Mirror only depth on port.
        for (u,v),items in self.cells.items():
            pieces=[]
            for m,poly,a,b in items:
                if side:
                    poly=[(y,x) for x,y in reversed(poly)]
                    if side<0:
                        a,b=round(1-b,5),round(1-a,5)
                pieces.append(prism(m,poly,a,b,0 if side else 2))
            # A completely buried cell needs no registered custom geometry.
            solid=next((m for m,poly,a,b,_ in pieces if a==0 and b==1 and set(poly)==set(SQUARE)),None)
            if solid:
                s.set(*position(u,v),'polished_blackstone' if solid=='black' else 'bellwake:'+solid+'_plating')
                continue
            key=label+'_'+sha256(repr(pieces).encode()).hexdigest()[:16]
            part=define(key,'iron',tuple(pieces))
            place(s,position(u,v),part)
