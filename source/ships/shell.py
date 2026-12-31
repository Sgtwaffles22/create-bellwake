"""Cut the authored GLB triangles on cell boundaries without snapping the surface.
Local +X of the GLB points aft (+Z in the template). Port is template -X.
"""
from collections import defaultdict
from functools import lru_cache
from math import ceil, floor
from pathlib import Path
from struct import pack,unpack_from
import io,json,os

import numpy as np
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
MODELS=ROOT.parent/'models/fleet'
RES=ROOT/'res'
ART=RES/'assets/bellwake'
LENGTH=dict(tug=63,liner=109,survey=71,cable=89,paddle=75)
BANK=64
MANIFEST=[]
ATLAS=None

def geometry(kind):
    """Read the indexed, double-sided mesh, skipping the tug's stand-in block room."""
    global ATLAS
    data=(MODELS/(kind+'.glb')).read_bytes()
    sig,version,size,n=unpack_from('<4sIII',data)
    assert sig==b'glTF' and version==2 and size==len(data)
    doc=json.loads(data[20:20+n])
    def view(i):
        v=doc['bufferViews'][i]
        offset=28+n+v.get('byteOffset',0)
        return data[offset:offset+v['byteLength']]
    def acc(i):
        a=doc['accessors'][i]
        return np.frombuffer(view(a['bufferView']),{5126:'<f4',5125:'<u4',5123:'<u2'}[a['componentType']]).reshape(a['count'],-1)
    im=np.asarray(Image.open(io.BytesIO(view(doc['images'][0]['bufferView']))).convert('RGB'))
    if ATLAS is None:ATLAS=im
    assert np.array_equal(im,ATLAS)
    for mesh in doc['meshes']:
        if mesh['name']=='Flooded lower deck':continue
        for primitive in mesh['primitives']:
            attr=primitive['attributes']
            pos=acc(attr['POSITION']).astype(float)
            pos[:,0]+=LENGTH[kind]/2
            xyz=np.stack([.5-pos[:,2],pos[:,1],pos[:,0]],axis=1)
            uv=acc(attr['TEXCOORD_0']).astype(float)
            tint=np.clip(acc(attr['COLOR_0'])[:,0:1]**(1/2.2)*1.25,.1,1.25)
            indices=acc(primitive['indices']).reshape(-1,3)
            yield mesh['name'],np.concatenate([xyz,uv,tint],axis=1)[indices]


def split(poly,axis,plane):
    lower,upper=[],[]
    a=poly[-1]
    for b in poly:
        u,v=a[axis]-plane,b[axis]-plane
        if u*v<0:
            t=u/(u-v)
            p=tuple(x+(y-x)*t for x,y in zip(a,b))
            lower.append(p)
            upper.append(p)
        if v<=0:lower.append(b)
        if v>=0:upper.append(b)
        a=b
    return lower,upper


def cells(poly,axis=0,key=()):
    if axis==3:
        yield key,poly
        return
    low=min(p[axis] for p in poly)
    high=max(p[axis] for p in poly)
    start=floor(low+1e-6)
    end=ceil(high-1e-6)-1
    # Sheets lying exactly on an integer plane belong to the inboard cell.
    if end<start:
        if axis==1 and start>0 or axis==0 and start>0 or axis==2 and start>1:
            start-=1
        end=start
    for k in range(start,end+1):
        if k<end:
            part,poly=split(poly,axis,k+1)
        else:part=poly
        if len(part)>=3:yield from cells(part,axis+1,key+(k,))


def facets(poly):
    # Make each surviving triangle convex even where a diagonal crosses a cell.
    a=poly[0]
    for j in range(1,len(poly)-1):
        b,c=poly[j:j+2]
        u,v,w=(b[i]-a[i] for i in range(3))
        x,y,z=(c[i]-a[i] for i in range(3))
        if (v*z-w*y)**2+(w*x-u*z)**2+(u*y-v*x)**2>1.e-14:yield a,b,c


def access(kind,x,y,z):
    # Hidden companionways through the floor sheets, with no visible change to the hull.
    return {
        'tug': -2<=x<=0 and 22<=z<=24 and y in (8,9,12,13),
        'liner': (-1<=x<=1 and 31<=z<=33 and y in (15,16)) or (-12<=x<=-8 and 35<=z<=37 and 5<=y<=6),
        'cable': -1<=x<=1 and 23<=z<=24 and y in (13,14),
        'paddle': -1<=x<=0 and 21<=z<=23 and y in (13,14,18,19),
        'survey': -1<=x<=1 and 27<=z<=29 and y>=15,
    }[kind]


def compile_mesh(kind):
    chunks=defaultdict(list)
    for name,triangles in geometry(kind):
        for triangle in triangles.tolist():
            for key,poly in cells(triangle):
                x,y,z=key
                if access(kind,x,y,z):continue
                key=x,max(0,y),max(0,min(z,LENGTH[kind]-1))
                for tri in facets(poly):
                    chunks[key].append(tri)
    return chunks


def encode(pos,triangles):
    # Unsigned 16-bit local positions preserve the UV and vertex interpolation
    # across split triangles. The collision envelope rounds out to eighths.
    a=np.array(triangles)
    xyz=a[:,:,:3]-pos
    assert xyz.min()>-.25 and xyz.max()<1.25
    p=np.rint((xyz+.25)*40000).astype('int64')
    q=np.cross(p[:,1]-p[:,0],p[:,2]-p[:,0])
    keep=np.any(q!=0,axis=1)
    if not keep.any():return
    uv=a[:,:,3:5].copy()
    tile=np.floor(uv[:,:,1]*16)
    assert np.all(tile[:,0]==tile[:,1]) and np.all(tile[:,0]==tile[:,2])
    uv[:,:,1]=16*uv[:,:,1]-tile
    uv=(uv+np.stack([tile%4,tile//4],axis=2))/4
    data=np.concatenate((p,np.rint(uv*65535)),axis=2)[keep].astype('>u2')
    tint=np.rint(a[keep,0,5:6]*200).astype('u1')
    body=np.concatenate([tint,data.view('u1').reshape(len(tint),30)],axis=1).tobytes()
    lo=np.floor(xyz.min((0,1))*8+1.e-6).clip(0,7).astype(int)
    hi=np.ceil(xyz.max((0,1))*8-1.e-6).clip(1,8).astype(int)
    hi=np.maximum(hi,lo+1)
    return bytes([*lo,*hi]),body


def install(s,kind,chunks):
    pool={}
    records=[]
    for pos,tri in sorted(chunks.items()):
        encoded=encode(pos,tri)
        if not encoded:continue
        bounds,body=encoded
        idx=pool.setdefault(body,len(pool))
        if idx==len(records):records.append((bounds,body))
        old=s.get(*pos)
        assert pos not in s.loot and not str(old).startswith(('bellwake:pressure_relay','iron_trapdoor')), (kind,pos,old)
        s.set(*pos,f'bellwake:shell_{kind}_{idx//BANK}[facing=north,piece={idx%BANK}]')
    with (RES/'bellwake'/(kind+'.bounds')).open('wb') as f:
        for box,_ in records:f.write(box)
    with (ART/'models'/(kind+'.shell')).open('wb') as f:
        for _,data in records:f.write(pack('>H',len(data)//31)+data)
    for bank in range(ceil(len(pool)/BANK)):
        name=f'shell_{kind}_{bank}'
        MANIFEST.append('bellwake:'+name)
        (ART/'blockstates'/(name+'.json')).write_text('{"variants":{"":{"model":"bellwake:block/fleet"}}}\n')
    print(kind,len(chunks),'occupied cells,',len(records),'unique,',sum(len(d)//31 for _,d in records),'facets',flush=True)


def finish():
    tex=ATLAS.reshape(4,4,32,32,3).transpose(0,2,1,3,4).reshape(128,128,3)
    Image.fromarray(tex).save(ART/'textures/block/fleet.png')
    (ART/'models/block/fleet.json').write_text('{"loader":"bellwake:fleet","ambientocclusion":false,"textures":{"particle":"bellwake:block/iron_plating","shell":"bellwake:block/fleet"}}\n')
    (RES/'data/bellwake/tags/block/fleet.json').write_text(json.dumps(dict(values=MANIFEST),indent=2)+'\n')
