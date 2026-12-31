"""Fair the hull as continuous planes, then intersect those planes with individual blocks."""
from functools import lru_cache
from typing import NamedTuple


class Lines(NamedTuple):
    length: int
    height: int
    beam: int
    # Each end is (half transom, first knuckle, second knuckle, rake).
    # Knuckles are the stations where the horizontal slope changes.
    bow: tuple
    stern: tuple
    # Transverse limits on breadth X in the form a*X <= b*Y+d.
    bilge: tuple


PLANS={
    'tug': Lines(63,10,8,(0,0,3,5),(2,1,3,5),((1,2,1),(1,1,3),(2,1,10))),
    'liner': Lines(109,13,11,(0,0,1,10),(2,2,5,11),((1,2,3),(1,1,6))),
    'cable': Lines(89,8,10,(0,0,2,5),(3,1,3,6),((1,2,4),(1,1,6),(2,1,15))),
    'paddle': Lines(75,8,9,(0,0,3,5),(3,1,3,5),((1,2,3),(1,1,5),(2,1,13))),
    'survey': Lines(67,10,5,(0,0,5,4),(0,0,5,6),((1,1,1),)),
}


@lru_cache(None)
def planes(kind,y,dz):
    """Each plane limits a*X <= b*Y + c*Z + d, Z measured from the nearer end.
    Petrel's upper half uses distance down from the crown for Y.
    """
    p=PLANS[kind]
    flat,first,second,rake=p.bow if dz>0 else p.stern
    result=[(a,b,0,d) for a,b,d in p.bilge]
    if kind=='liner':
        # The two rows of windows straddle a one-block flare below the promenade.
        if y<6:result.append((1,0,0,10))
        elif y==6:result.append((1,1,0,4))
    # Change from a broad 2:1 stern to 1:1, then 1:2. Both the upright
    # and raked portions use exactly the same breakpoints.
    advance=2 if kind=='survey' and dz<0 else 0
    shape=[(1,1,flat+first),(2,1,2*(flat+first)+second)]
    if kind!='survey':
        # Ease the last block of breadth over four stations as the hull
        # becomes parallel. The 1:2 and 1:4 lines meet exactly at beam-1.
        shape.append((4,1,2*(flat+first+p.beam-1)+second))
    if first:shape.append((1,2,flat))
    for a,c,d in shape:
        result.extend(((a,0,c,d-c*advance),(a,c,c,d-c*rake)))
    return result


@lru_cache(None)
def section(kind,y,z):
    """Return half breadth and local clipping planes, starting at the centre post.
    All coordinates of a cut increase toward solid metal. Its most restrictive
    corner determines whether there is any plate left in a cell.
    """
    p=PLANS[kind]
    if not (0<=y<=p.height and 0<=z<p.length):return ()
    dz=1 if 2*z<p.length else -1
    station=z if dz>0 else p.length-1-z
    h=p.height-y if kind=='survey' and y>5 else y
    end=p.bow if dz>0 else p.stern
    if kind=='survey' and dz<0 and station<2:return ()
    # The center post and transom terminate at the raked end, too.
    limit=end[3]-station-h
    if limit>=2:return ()
    cuts=planes(kind,y,dz)
    row=[]
    for x in range(p.beam+1):
        cell=[]
        if limit>0:cell.append((0,1,1,limit))
        if x:
            for a,b,c,d in cuts:
                k=a*x-b*h-c*station-d
                if k>=a+b+c:return tuple(row)
                if k>0:cell.append((a,b,c,k))
        row.append(tuple(cell))
    return tuple(row)


def width(kind,y,z):
    return len(section(kind,y,z))-1


def straight(kind,y,z):
    row=section(kind,y,z)
    return bool(row) and not row[-1]
