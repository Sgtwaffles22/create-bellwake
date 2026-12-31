"""Convex, block-local prisms for wrecks. One geometry source drives both quads and collisions."""
from pathlib import Path
from math import floor, ceil, hypot, sin, cos, tau
from functools import lru_cache
import json

RES = Path(__file__).resolve().parents[1] / 'res'
ART = RES / 'assets/bellwake'
PAINT = ('iron','rusted','ochre','ivory','verdigris')
TEX = {m:'bellwake:block/'+m+'_plating' for m in PAINT}
TEX.update(black='minecraft:block/polished_blackstone', red='minecraft:block/red_terracotta',
           brass='minecraft:block/cut_copper', wood='minecraft:block/dark_oak_planks',
           lens='minecraft:block/cyan_stained_glass', bronze='minecraft:block/exposed_cut_copper')
METAL = dict(black='iron',red='rusted',brass='ochre',wood='rusted',lens='iron',bronze='rusted')
SQUARE = ((0,0),(1,0),(1,1),(0,1))
PARTS = {}
SHARED = {}
FACING = ('north','east','south','west')


def cut(poly, a, b, c):
    """Intersect a convex section with a*x + b*y <= c."""
    result = []
    for p, q in zip(poly[-1:]+poly[:-1],poly):
        d = a*p[0]+b*p[1]-c
        e = a*q[0]+b*q[1]-c
        if d*e < 0:
            result.append(tuple(x+(y-x)*d/(d-e) for x,y in zip(p,q)))
        if e <= 0:
            result.append(q)
    return result


def prism(m, poly=SQUARE, lo=0, hi=1, axis=2):
    return (m, tuple(poly), lo, hi, axis)


def box(m,x,y,z,u,v,w):
    return prism(m,((x,y),(u,y),(u,v),(x,v)),z,w)


def disc(m,r,lo,hi,axis=2,n=12):
    return prism(m,[(.5+r*cos(i*tau/n), .5+r*sin(i*tau/n)) for i in range(n)],lo,hi,axis)


def xyz(axis, u, v, depth):
    # Cross product of the two profile axes points along the extrusion.
    return ((depth,u,v),(v,depth,u),(u,v,depth))[axis]


def mesh(prisms):
    quads,boxes=[],set()
    def face(m,points):
        a,b,c = points[:3]
        u = [x-y for x,y in zip(b,a)]
        v = [x-y for x,y in zip(c,a)]
        n = [u[i-2]*v[i-1]-u[i-1]*v[i-2] for i in range(3)]
        d = max(range(3), key=lambda i:abs(n[i]))
        if abs(n[d])<1e-6:return
        verts=[]
        for p in points:
            s,t = ((p[2],1-p[1]),(p[0],p[2]),(p[0],1-p[1]))[d]
            verts.append([round(k,5) for k in (*p,.002+.996*s,.002+.996*t)])
        if len(verts)==3:verts.append(verts[-1])
        quads.append(dict(texture=m,vertices=verts))

    for m,poly,lo,hi,axis in prisms:
        # Remove duplicate or collinear vertices produced at plane intersections.
        poly=list(dict.fromkeys((round(x,5),round(y,5)) for x,y in poly))
        poly=[q for p,q,r in zip(poly[-1:]+poly[:-1],poly,poly[1:]+poly[:1])
              if abs((q[0]-p[0])*(r[1]-q[1])-(r[0]-q[0])*(q[1]-p[1]))>1e-6]
        if len(poly)<3:continue
        assert 0<=lo<hi<=1 and all(0<=q<=1 for p in poly for q in p)
        assert sum(x*b-y*a for (x,y),(a,b) in zip(poly,poly[1:]+poly[:1]))>0,poly
        a=[xyz(axis,*p,lo) for p in poly]
        b=[xyz(axis,*p,hi) for p in poly]
        for i in range(len(poly)):
            face(m,[a[i-1],a[i],b[i],b[i-1]])
        # Preserve normal quad winding for triangles too.
        for i in range(1,len(poly)-1,2):
            for ring,rev in [(a,True),(b,False)]:
                pts=[ring[0]]+ring[i:i+3]
                face(m,pts[::-1] if rev else pts)
        # Eighth-block slices give continuous collision over angled faces.
        for row in range(8):
            strip=cut(cut(poly,0,-1,-row/8),0,1,(row+1)/8)
            if not strip:continue
            x,y=zip(*strip)
            if max(y)-min(y)<1e-5:continue
            x0,x1=floor(min(x)*8)/8,ceil(max(x)*8)/8
            if x1>x0:boxes.add((*xyz(axis,x0,row/8,lo),*xyz(axis,x1,(row+1)/8,hi)))
    # Merge adjoining rectangular slices before sending them to the game.
    for axis in range(3):
        merged=[]
        order=lambda b:tuple(b[i] for i in range(6) if i%3!=axis)
        for b in sorted(boxes,key=lambda b:(order(b),b[axis])):
            if merged and order(merged[-1])==order(b) and merged[-1][axis+3]==b[axis]:
                last=list(merged.pop())
                last[axis+3]=b[axis+3]
                b=tuple(last)
            merged.append(b)
        boxes=merged
    return quads,sorted(boxes)


@lru_cache(None)
def define(key, metal, prisms):
    faces,boxes=mesh(prisms)
    if not faces:return None
    assert boxes
    name='wreck_'+key
    textures={f['texture']:TEX[f['texture']] for f in faces}
    textures['particle']=TEX[METAL.get(metal,metal)]
    model=dict(loader='bellwake:wreck', textures=textures, faces=faces)
    if 'lens' in textures:model['render_type']='minecraft:translucent'
    data=(dict(name=name,metal=METAL.get(metal,metal),boxes=boxes),model)
    # Identical straight spokes and plates share a block, regardless of station.
    identity=(data[0]['metal'],json.dumps(faces,separators=(',',':')))
    if identity in SHARED:return SHARED[identity]
    SHARED[identity]=name
    assert name not in PARTS or PARTS[name]==data,name
    PARTS[name]=data
    # Angles and banded curves supply their own continuous convex outline.
    # All other fittings use the rendering prisms, including small end caps.
    if not key.startswith(('angle_', 'curve_')):
        precise_parts(name,prisms)
    return name


def precise_parts(ident,parts):
    """Keep each prism separate for picking. A table's empty space is usable."""
    pieces=[]
    edges=set()
    boxes=set()
    for material,ring,lo,hi,axis in parts:
        poly=list(dict.fromkeys((round(x,5),round(y,5)) for x,y in ring))
        poly=[q for p,q,r in zip(poly[-1:]+poly[:-1],poly,poly[1:]+poly[:1])
              if abs((q[0]-p[0])*(r[1]-q[1])-(r[0]-q[0])*(q[1]-p[1]))>1e-6]
        if len(poly)<3:continue
        lo,hi=round(lo,5),round(hi,5)
        def point(x,y,z):return xyz(axis,x,y,z)
        planes=[(*point(0,0,1),lo),(*point(0,0,-1),-hi)]
        for (x,y),(u,v) in zip(poly[-1:]+poly[:-1],poly):
            length=hypot(x-u,y-v)
            a,b=(y-v)/length,(u-x)/length
            planes.append((*point(a,b,0),a*x+b*y))
            for h in (lo,hi):
                edges.add(tuple(sorted((point(x,y,h),point(u,v,h)))))
            edges.add((point(x,y,lo),point(x,y,hi)))
        pieces.append(planes)
        # Rectangular components retain their exact dimensions. Only oblique
        # edges need strips. Cap each strip at the true limits of the part.
        xs,ys=zip(*poly)
        if len(set(xs))==len(set(ys))==2 and len(poly)==4:
            boxes.add((*point(min(xs),min(ys),lo),*point(max(xs),max(ys),hi)))
            continue
        for i in range(floor(min(ys)*64),ceil(max(ys)*64)):
            bottom,top=max(i/64,min(ys)),min((i+1)/64,max(ys))
            strip=cut(cut(poly,0,-1,-bottom),0,1,top)
            if not strip:continue
            left=[p[0] for p in strip]
            a=max(min(xs),floor(min(left)*64)/64)
            b=min(max(xs),ceil(max(left)*64)/64)
            if a<b and top>bottom:boxes.add((*point(a,bottom,lo),*point(b,top,hi)))
    PARTS[ident][0].update(boxes=sorted(boxes),solids=pieces,edges=[a+b for a,b in sorted(edges)])
    return ident


def place(s,pos,part,heading=0):
    if not part:return
    assert pos not in s.loot and not str(s.get(*pos)).startswith(('bellwake:pressure_relay','chest','iron_trapdoor'))
    boxes=PARTS[part][0].get('boxes')
    wet='false' if boxes==[(0,0,0,1,1,1)] else 'true'
    s.set(*pos,'bellwake:'+part+'[facing='+FACING[heading%4]+',waterlogged='+wet+']')


def write():
    def save(path,obj):
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_text(json.dumps(obj,separators=(',',':'))+'\n')
    manifest=[]
    for name,(entry,model) in sorted(PARTS.items()):
        manifest.append(entry)
        save(ART/'models/block/wreck'/(name+'.json'),model)
        save(ART/'blockstates'/(name+'.json'),dict(variants={'facing='+direction:
            dict(model='bellwake:block/wreck/'+name,y=i*90) for i,direction in enumerate(FACING)}))
    save(RES/'bellwake/wreck_sections.json',manifest)
    save(RES/'data/bellwake/tags/block/wreck_sections.json',dict(values=['bellwake:'+p['name'] for p in manifest]))
    print('Wreck section library:',len(manifest),'models')
