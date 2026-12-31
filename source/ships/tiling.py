"""Map 32 texels per metre in the plane of each face, including diagonal rigging."""
from struct import pack
import numpy as np
from PIL import Image
import shell, joints

REPEAT=8


def atlas():
    tiles=shell.ATLAS.reshape(4,4,32,32,3)
    tiles=np.tile(tiles,(1,1,REPEAT,REPEAT,1))
    size=128*REPEAT
    return Image.fromarray(tiles.transpose(0,2,1,3,4).reshape(size,size,3))


def shorten(faces):
    # Only very long spans need extra vertices to stay inside one material region.
    kept=[]
    while len(faces):
        p=faces[:,:,:3]
        d=p-np.roll(p,-1,axis=1)
        lengths=np.sum(d*d,axis=2)
        mask=lengths.max(axis=1)>(REPEAT-1.25)**2
        kept.append(faces[~mask])
        if not mask.any():break
        order=(lengths[mask].argmax(axis=1)[:,None]+np.arange(3))%3
        a,b,c=faces[mask][np.arange(len(order))[:,None],order].transpose(1,0,2)
        mid=(a+b)*.5
        faces=np.concatenate([np.stack([a,mid,c],axis=1),np.stack([mid,b,c],axis=1)])
    return np.concatenate(kept)


def project(xyz,material):
    # Pick the same tangent on coplanar triangles regardless of winding.
    a,b,c=xyz.transpose(1,0,2)
    normal=np.cross(b-a,c-a)
    axis=np.argmax(np.abs(normal),axis=1)
    normal*=np.sign(normal[np.arange(len(axis)),axis])[:,None]
    normal/=np.linalg.norm(normal,axis=1)[:,None]
    ref=np.eye(3)[np.where(axis==0,2,0)]
    u=ref-np.sum(ref*normal,axis=1)[:,None]*normal
    u/=np.linalg.norm(u,axis=1)[:,None]
    v=np.cross(u,normal)
    v[axis==0]*=-1
    uv=xyz @ np.stack([u,v],axis=2)
    # Shift by integer repeats. Keep a gutter so nearest sampling cannot bleed.
    uv-=np.floor(uv.min(axis=1,keepdims=True)-.0625)
    assert uv.min()>.03 and uv.max()<REPEAT-.03
    region=np.stack([material%4,material//4],axis=1)
    return (uv/REPEAT+region[:,None,:])/4


def legacy(kind):
    # Replay Beta 5's piece ordering exactly so already placed hull cells keep
    # their indices and bounds. Modify only the UV words in each packed record.
    # Legacy cells must retain their original registry indices. Attach joint
    # strips to their owner only where all uses of a cell have the same seam.
    from collections import defaultdict
    seam=defaultdict(list)
    for name,faces in shell.geometry(kind):
        if name=='Reef':continue
        for tri in joints.weld(faces,kind)[len(faces):].tolist():
            for cell,poly in shell.cells(tri):
                seam[cell].extend(shell.facets(poly))
    seen=set()
    extras={}
    targets=[]
    for pos,tris in sorted(shell.compile_mesh(kind).items()):
        data=shell.encode(pos,tris)
        if not data:continue
        box,body=data
        strip=shell.encode(pos,seam[pos]) if seam.get(pos) else None
        extra=strip[1] if strip else b''
        if body in seen:
            if extras[body]!=extra:extras[body]=b''
            continue
        extras[body]=extra
        seen.add(body)
        targets.append((pos,box,body))
    assert (shell.RES/'bellwake'/(kind+'.bounds')).read_bytes()==b''.join(b for _,b,_ in targets)
    targets=[(p,b,d+extras[d]) for p,b,d in targets]
    dtype=[('t','u1'),('v','>u2',(3,5))]
    buf=np.frombuffer(bytearray(b''.join(d for _,_,d in targets)),dtype=dtype)
    offsets=np.repeat([p for p,_,_ in targets],[len(d)//31 for _,_,d in targets],axis=0)
    a=buf['v']
    xyz=a[:,:,:3].astype(float)/40000-.25+offsets[:,None,:]
    tile=a[:,0,3:].astype(int)*4//65535
    uv=project(xyz,tile[:,0]+4*tile[:,1])
    a[:,:,3:]=np.rint(uv*65535)
    with (shell.ART/'models'/(kind+'.shell')).open('wb') as f:
        i=0
        for _,_,d in targets:
            n=len(d)//31
            f.write(pack('>H',n)+buf[i:i+n].tobytes())
            i+=n


if __name__=='__main__':
    for kind in shell.LENGTH:
        legacy(kind)
        print('Retiled',kind,flush=True)
