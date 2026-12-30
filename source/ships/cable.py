"""Spindle • an 89-block cable ship with twin drums and a bent stern gantry."""
from yard import (hull,room,stack,locker,boilers,coral,IRON,RUST,WHITE,GOLD,GREEN,
                  BRASS,BAR,GRATE,GLASS,SEA,WOOD,TEAK,DARK,W,SIDES)


def build(s):
    b,f=s.set,s.fill
    hull(s,89,10,(IRON,RUST,RUST,GREEN,GREEN,GREEN,WHITE,GREEN,IRON))
    # Bridge rises in two steps forward of the machinery well.
    room(s,7,9,16,35,WHITE,GREEN,2)
    room(s,5,14,18,28,WHITE,IRON,2)
    f(-1,7,23,1,13,24,W)
    f(3,12,22,6,13,24,W)
    f(-4,14,20,4,14,20,WOOD)
    b(0,15,20,'chiseled_copper')
    f(-5,9,29,-3,9,33,WOOD)
    f(-5,10,29,-5,10,33,'bookshelf')
    f(3,9,29,4,9,33,SEA)
    for x in (-4,4):
        f(x,18,23,x,20,23,IRON)
        b(x,21,23,'lightning_rod')
    stack(s,0,9,39,12,GOLD,DARK)
    for x in (-3,3):
        f(x,9,38,x,12,38,GREEN)
        b(x,12,37,'waxed_cut_copper')
    # Windlass and cable guide fairleads.
    for x in (-2,2):
        f(x,9,6,x,9,14,'chain[axis=z]')
        f(x,9,11,x,10,11,IRON)
        b(x,11,11,'chiseled_copper')
    # Twin flanged storage drums. Broken cheek on the aft drum.
    for zc in (51,66):
        for x in range(-6,7):
            for y in range(-5,6):
                for z in range(-5,6):
                    d=y*y+z*z
                    if d>30: continue
                    if abs(x)==5:
                        if zc==66 and x<0 and y>1 and z>=1: continue
                        if d<19 and min(abs(y),abs(z)) and abs(y)!=abs(z): continue
                        t=GOLD if d>=19 else RUST
                    elif abs(x)==6:
                        if d>2:continue
                        t=BRASS
                    else:
                        if d>13:continue
                        t=IRON if x%3==0 else DARK
                    b(x,14+y,zc+z,t)
        for k in SIDES:
            f(6*k,9,zc,6*k,14,zc,IRON)
            f(6*k,9,zc-2,6*k,9,zc+2,GOLD)
            b(7*k,14,zc,'chiseled_copper')
    # Inclined A-frame. Cables run over the roller and hang down the transom.
    for side in SIDES:
        for h in range(14):
            x=side*(6-h//5)
            z=76+h//2
            f(x,9+h,z-1,x,9+h,z+1,GOLD if h%5 else IRON)
            b(x-side,9+h,z,GOLD)
            b(x+side,9+h,z,'chain')
        f(2*side,10,82,2*side,20,82,'chain')
        f(2*side,10,76,2*side,10,82,'chain[axis=z]')
    f(-5,21,81,5,22,83,GOLD)
    f(-4,21,82,4,21,82,DARK)
    f(-1,20,82,1,21,82,IRON)
    f(-2,9,77,2,10,78,SEA)
    # Engine room, ceramic insulators and a cable sorting floor.
    boilers(s,29,14,4)
    for z in (14,26,44,59,74):
        f(-5,3,z,5,7,z,GREEN)
        f(-1,3,z,1,5,z,W)
        for x in (-3,3):b(x,5,z,GLASS)
    for side in SIDES:
        for z in range(47,73,5):
            x=4*side
            f(x-1,3,z-1,x+1,3,z+1,WOOD)
            f(x,4,z,x,5,z,'quartz_pillar')
            f(x-1,6,z-1,x+1,6,z+1,GRATE)
        for z in range(17,23,2):f(side*4,3,z,side*4,5,z,'bookshelf')
    f(-11,4,49,-6,6,56,W)
    f(-10,7,51,-7,9,54,W)
    f(3,5,60,4,8,62,W)
    f(-2,6,12,1,8,13,W)
    f(-3,6,72,-1,8,73,W)
    f(-8,3,51,-7,3,54,RUST)
    for x,z in ((-8,51),(-7,52),(-8,54),(-7,53),(-9,56)):coral(s,x,4,z)
    for x,z in ((-7,28),(-8,30),(6,46),(6,57),(-7,63),(-5,75),(3,79)):coral(s,x,9,z)
    locker(s,0,8,58,'cargo')
    s.chest(3,14,25,'cable_office','north')
    s.chest(-2,3,35,'engine_room','east')
    s.chest(3,3,69,'provisions','west')
