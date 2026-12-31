"""Small fitted hull plates at the junction between two different slopes."""
from functools import lru_cache
from math import atan2,ceil,sqrt
from itertools import combinations
import sections as lib


def dot(p,q):
    return sum(a*b for a,b in zip(p,q))


def cross(p,q):
    return tuple(p[(i+1)%3]*q[(i+2)%3]-p[(i+2)%3]*q[(i+1)%3] for i in range(3))


def unit(p):
    length=sqrt(dot(p,p))
    return tuple(x/length for x in p)


def basis(n):
    u=unit(cross((0,1,0) if n[0] or n[2] else (0,0,1),n))
    return u,cross(unit(n),u)


CUBE=((1,0,0,0),(0,1,0,0),(0,0,1,0),(-1,0,0,-1),(0,-1,0,-1),(0,0,-1,-1))


@lru_cache(None)
def facets(cuts):
    # Enumerate exact plane intersections. Only the non-redundant cuts
    # make a face, so a lone conventional slope reuses its regular block.
    bounds=CUBE+cuts
    points=set()
    for a,b,c in combinations(bounds,3):
        p,q,r=cross(b,c),cross(c,a),cross(a,b)
        det=dot(a,p)
        if not det:continue
        v=tuple((i*a[3]+j*b[3]+k*c[3])/det for i,j,k in zip(p,q,r))
        if all(dot(v,n)>=n[3]-1e-8 for n in bounds):points.add(v)
    faces={}
    for n in bounds:
        ring=[v for v in points if abs(dot(v,n)-n[3])<1e-8]
        if len(ring)<3:continue
        u,v=basis(tuple(-x for x in n[:3]))
        centre=tuple(sum(axis)/len(ring) for axis in zip(*ring))
        ring.sort(key=lambda p:atan2(dot(v,p)-dot(v,centre),dot(u,p)-dot(u,centre)))
        faces[n]=ring
    assert len(faces)>=4,cuts
    return faces


def standard(cut,side,dz,upper):
    a,b,c,k=cut
    rot=(0 if side<0 else 1) if dz>0 else (3 if side<0 else 2)
    vertical=1 if side>0 else 3
    end=0 if dz>0 else 2
    inv='' if upper else 'inverted_'
    half='_toe' if k==2 else '_heel'
    if max(a,b,c)>2:return None
    if b==0:
        if a==c:return 'corner',rot
        hand='left' if (side==dz)==(a>c) else 'right'
        return hand+'_taper'+half,vertical if a>c else end
    if not a or not c:
        if a+c==b:key='slope' if upper else 'overhang'
        else:key=inv+('shallow' if b==2 else 'steep')+half
        return key,vertical if a else end
    if a==b==c:return inv+('inner_' if k==1 else '')+'tri_corner',rot
    return None


def faces_for(m,planes,flip):
    # Project each plate onto its own orthonormal axes. Clip at tile
    # boundaries so even a compound diagonal has square pixels.
    for n,ring in planes.items():
        u,v=basis(tuple(-x for x in n[:3]))
        if sum(flip)%2:ring=ring[::-1]
        start=min(dot(p,u) for p in ring),min(dot(p,v) for p in ring)
        uv=[(dot(p,u)-start[0],dot(p,v)-start[1]) for p in ring]
        for i in range(ceil(max(s for s,t in uv)-1e-7)):
            for j in range(ceil(max(t for s,t in uv)-1e-7)):
                poly=lib.cut(lib.cut(uv,-1,0,-i),1,0,i+1)
                poly=lib.cut(lib.cut(poly,0,-1,-j),0,1,j+1)
                def vertex(st):
                    s,t=st
                    p=tuple(o+(s-uv[0][0])*a+(t-uv[0][1])*b for o,a,b in zip(ring[0],u,v))
                    xyz=[round(1-x if f else x,7) for x,f in zip(p,flip)]
                    return xyz+[round(.002+.996*(s-i),7),round(.998-.996*(t-j),7)]
                for l in range(1,len(poly)-1):
                    a,b,c=poly[0],poly[l],poly[l+1]
                    if abs((b[0]-a[0])*(c[1]-a[1])-(c[0]-a[0])*(b[1]-a[1]))<1e-7:continue
                    q=[vertex(p) for p in (a,b,c)]
                    yield dict(texture=m,vertices=q+[q[-1]])


def hull_shape(planes,flip=(False,False,False)):
    # The convex solid before triangulation or UV splitting. Keep one copy of
    # each real edge, so selection never outlines internal texture seams.
    def point(p):
        return tuple(1-x if f else x for x,f in zip(p,flip))
    edges=set()
    bounds=[]
    for n,ring in planes.items():
        normal=tuple(-x if f else x for x,f in zip(n,flip))
        bounds.append(normal+(n[3]-sum(x for x,f in zip(n,flip) if f),))
        for a,b in zip(ring[-1:]+ring[:-1],ring):
            edges.add(tuple(sorted((point(a),point(b)))))
    return dict(planes=bounds,edges=[a+b for a,b in sorted(edges)])


@lru_cache(None)
def block(m,cuts,side,dz,upper):
    planes=facets(cuts)
    active=tuple(sorted(n for n in planes if n not in CUBE))
    if len(active)==1:
        match=standard(active[0],side,dz,upper)
        if match:
            key,rot=match
            return 'wreck_angle_'+m+'_'+key,rot
    # Rotate a port-bow or starboard-bow prototype into either stern quarter.
    flip=(side==dz,upper,False)
    code='_'.join(''.join(map(str,n)) for n in active)
    ident='wreck_joint_'+m+'_'+('r' if flip[0] else 'l')+('u' if upper else 'd')+'_'+code
    if ident not in lib.PARTS:
        data=dict(name=ident,metal=m,**hull_shape(planes,flip))
        model=dict(parent='minecraft:block/block',loader='bellwake:wreck',
                   textures={m:lib.TEX[m],'particle':lib.TEX[m]},faces=list(faces_for(m,planes,flip)))
        lib.PARTS[ident]=data,model
    return ident,0 if dz>0 else 2
