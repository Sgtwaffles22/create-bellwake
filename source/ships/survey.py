"""Petrel • 71-block oceanographic submarine with a split port hull."""
from math import sqrt
from yard import (IRON, RUST, GOLD, WHITE, GREEN, DARK, SEA, BAR, GLASS, BRASS, W,
                  GRATE, SIDES, locker, coral)


def build(s):
    b,f=s.set,s.fill
    # Rounded pressure vessel narrowing to a single screw.
    def radius(z):
        return 5.7*sqrt(max(0,1-max(0,(10-z)/11,(z-46)/21)**2))
    def width(y,z):
        rad=radius(z)
        if z<0 or z>66 or abs(y-5)>rad:return -1
        return int(sqrt(rad*rad-(y-5)**2))
    for z in range(67):
        for y in range(11):
            w=width(y,z)
            inside=min(w-1,width(y-1,z),width(y+1,z),width(y,z-1),width(y,z+1))
            if z < 5 or inside < w-1: inside -= 1
            for x in range(-w,w+1):
                if abs(x)>inside or y<4:
                    t=IRON if y<5 else GOLD
                    if y==5:t=WHITE
                    if y==6:t=DARK
                    if z in (5,6,18,37,38,52,57):t=GREEN
                    if s.rng.random()<.08:t=RUST
                elif y==4:t='polished_deepslate' if z%5 else GRATE
                else:t=W
                b(x,y,z,t)
        if 6<z<56 and z%5==1:
            for side in SIDES:
                x=width(7,z)*side
                b(x,7,z,'cyan_stained_glass')
                b(x,8,z,WHITE)
    # Survey planes, a ventral rudder and a battered bronze propeller.
    for side in SIDES:
        for dz in range(5):
            for x in range(3,9-abs(2-dz)):
                b(side*x,5,9+dz,IRON if dz!=0 else GOLD)
                b(side*x,5,59+dz,GREEN if dz!=0 else WHITE)
    for z in range(57,66):
        for y in range(2,11):
            if abs(y-5)<=(z-55)*.75:b(0,y,z,IRON if y<9 else GOLD)
    f(0,5,65,0,5,70,IRON)
    for i,j in [(1,0),(-1,0),(0,1),(0,-1)]:
        for r in (1,2,3):
            b(i*r,5+j*r,69,BRASS)
            if r>1:b(i*r-j,5+j*r+i,69,SEA)
    # Sail, flooded observation blister and twin periscopes.
    for z in range(21,36):
        r=min(2, z-20,36-z)
        for x in range(-r,r+1):
            for y in range(10,17):
                wall=abs(x)==r or z in (21,35)
                t=W
                if y in (10,16): t=IRON
                elif wall:
                    t=GOLD if y<13 else WHITE
                    if y==14 and z not in (23,28,32):t=GLASS
                    if y==15:t=DARK
                b(x,y,z,t)
    for z,h in ((25,21),(32,19)):
        f(0,17,z,0,h,z,IRON)
        b(0,h,z-1,GREEN)
        b(0,h,z-2,'polished_blackstone_slab')
    f(-1,7,27,1,16,29,W)
    # Two pressure bulkheads, ring frames, hydrophone desk and specimen racks.
    for z in (15,34,49):
        for y in range(5,10):
            for x in range(-width(y,z)+1,width(y,z)):
                if abs(x)>1 or y>=8:b(x,y,z, GREEN if abs(x)==2 else IRON)
    for z in range(7,47,5):
        if z in (27,32,37,42):continue
        for side in SIDES:
            x=side*3
            f(x,5,z,x,8,z,SEA)
        f(-2,8,z,2,8,z,SEA)
    for side in SIDES:
        for z in range(18,26):
            b(side*3,5,z,'dark_oak_planks')
            b(side*4,6,z,'chiseled_copper' if z%3 else 'cyan_stained_glass')
        for z in (8,10,12):
            b(side*2,5,z,BRASS)
            b(side*2,6,z,'blue_stained_glass')
        for z in range(44,57):
            b(side*2,5,z,IRON if z%3 else SEA)
            b(side*2,6,z,GRATE if z%3 else 'cut_copper')
            b(side*2,7,z,'chain[axis=z]')
    f(-6,5,38,-2,7,42,W)
    f(-5,8,39,-3,8,41,W)
    f(-2,8,52,0,10,54,W)
    for x,z in ((-3,38),(-4,41),(-2,40),(2,29),(-1,17),(1,47),(-1,13)):
        coral(s,x,5 if 38<=z<=41 else 11,z)
    # The specimen hatch sits above the keel. Its chest is reachable through the seal.
    locker(s,0,4,20,'cargo')
    s.chest(2,5,24,'listening_post','west')
    s.chest(1,5,46,'engine_room','west')
