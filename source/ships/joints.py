"""Join the open ends of adjoining polygon tubes using the source rim vertices."""
from collections import defaultdict
import numpy as np
from shell import facets


def rings(tris):
    # The authoring tool emits a pair of triangles per side in strip order.
    # Locate only closed polygon cross-sections, never a window or hull breach.
    xyz=tris[:,:,:3]
    same=lambda a,b:np.all(a==b,axis=-1)
    pair=same(xyz[:-1,0],xyz[1:,0]) & same(xyz[:-1,2],xyz[1:,1])
    link=(
        same(xyz[:-3,1],xyz[2:-1,0]) & same(xyz[:-3,2],xyz[3:,2]))
    seen=0
    for i in np.flatnonzero(pair[:-2]&link):
        if i<seen:continue
        for j in range(i+2,min(i+64,len(pair)),2):
            if not pair[j]:break
            if j-i>=8 and np.array_equal(xyz[j,1],xyz[i,0]) and np.array_equal(xyz[j,2],xyz[i+1,2]):
                n=(j-i)//2+1
                if n in (5,6,8,10,12,14,16,22,24):
                    a=xyz[i:j+1:2,0]
                    b=xyz[i+1:j+2:2,2]
                    if all(np.ptp(np.linalg.norm(r-r.mean(axis=0),axis=1))<.00005 for r in (a,b)):
                        seen=j+2
                        yield a,b,int(tris[i,0,4]*16)
                break
            if j>=len(link) or not link[j]:break


def weld(tris,kind):
    ends=defaultdict(list)
    for a,b,m in rings(tris):
        for r in (a,b):
            key=(len(r),*np.round(r.mean(axis=0),4))
            ends[key].append((r,m))
    joins=[]
    def bridge(a,b,material):
        for j in range(len(a)):
            ring=[(*pt,.5,(material+.5)/16,1.) for pt in (a[j-1],a[j],b[j],b[j-1])]
            joins.extend(facets(ring))
    bands=0
    for key,rims in ends.items():
        if len(rims)!=2:continue
        (a,ma),(b,mb)=rims
        j=np.argmin(np.linalg.norm(b-a[0],axis=1))
        b=np.roll(b,-j,axis=0)
        if np.linalg.norm(a[1]-b[-1])<np.linalg.norm(a[1]-b[1]):b=np.roll(b[::-1],1,axis=0)
        if np.max(np.abs(a-b))<1e-5:continue
        if key[0]==16:
            bands+=1
            bridge(a,b,5 if 5 in (ma,mb) else 0)
        else:
            bridge(a,b,ma)
    if joins:
        print(kind,len(joins),'joint faces,',bands,'funnel seams')
        return np.concatenate([tris,np.asarray(joins)])
    return tris
