"""Marigold • a 75-block side-wheeler with twin stacks and a flooded dance hall."""
from math import atan2, sin
from yard import (hull,room,stack,locker,boilers,coral,IRON,RUST,GOLD,WHITE,GREEN,
                  BAR,GRATE,GLASS,SEA,BRASS,WOOD,TEAK,DARK,W,SIDES)


def build(s):
    b,f=s.set,s.fill
    hull(s,75,9,(IRON,RUST,RUST,IRON,IRON,'red_terracotta',GOLD,WHITE,RUST))
    room(s,6,9,10,64,WHITE,RUST,2)
    room(s,5,14,14,57,WHITE,GOLD,1)
    room(s,3,19,17,25,WHITE,GREEN)
    f(-1,19,19,1,19,19,WOOD)
    b(0,20,19,'chiseled_copper')
    f(-1,15,22,0,18,23,W)
    f(2,12,25,3,13,27,W)
    for k in SIDES:
        stack(s,4*k,14,32,10,'red_terracotta',GOLD)
        # Walkways and delicate iron supports along both sides.
        for z in range(14,60):
            for x in (7,8): b(k*x,13,z,TEAK)
            b(k*8,14,z,BAR if z%6 else GOLD)
            if z%6==0:
                f(k*8,9,z,k*8,12,z,WHITE)
                f(k*6,14,z,k*6,17,z,'dark_oak_fence')
                b(k*6,18,z,GOLD)
        # An open paddle cage. Some floats have snapped off the port wheel.
        for dy in range(-7,8):
            for dz in range(-7,8):
                r=(dy*dy+dz*dz)**.5
                if r>7.4: continue
                a=atan2(dy,dz)
                broken=k<0 and dz>=3 and dy>=1
                spoke=abs(sin(a*4))*r<3.1
                if r<2 or (r>=5.6 and not broken) or (spoke and not (broken and r>4)):
                    for x in (10,14):
                        b(x*k,9+dy,39+dz,BRASS if r<2 else 'red_terracotta')
                if r>=6 and spoke and not broken:
                    for x in (11,12,13):b(x*k,9+dy,39+dz,WOOD)
                if r<1.5:
                    for x in range(8,16):b(k*x,9+dy,39+dz,GOLD if x==15 else IRON)
        b(15*k,9,39,'chiseled_copper')
        # Red and cream arches guard the wheelhouses.
        for d in range(-8,9):
            h=17-max(0,abs(d)-4)
            for x in range(7,15): b(k*x,h,39+d,WHITE if x==14 else RUST)
            b(k*14,h+1,39+d,'cut_copper_slab')
    # A checkerboard ballroom with a collapsed end wall and a piano on its dais.
    for x in range(-5,6):
        for z in range(43,63):b(x,8,z, 'smooth_quartz' if (x+z)%2 else DARK)
    f(-4,9,59,4,9,62,WOOD)
    f(-3,10,60,0,11,61,DARK)
    f(-3,10,59,0,10,59,'smooth_quartz_slab')
    for x in (-4,4):
        for z in (46,51,56):
            b(x,9,z,'dark_oak_fence')
            b(x,10,z,'waxed_cut_copper_slab[type=top]')
            for d in (-1,1):b(x,9,z+d,'dark_oak_stairs[facing='+('north' if d<0 else 'south')+']')
    for z in (46,54):
        f(0,11,z,0,12,z,'chain')
        f(-1,11,z,1,11,z,GRATE)
    for x in (-4,4):
        f(x,9,15,x,9,24,WOOD)
        f(x,10,17,x,11,18,'bookshelf')
    for z in range(37,57,5):
        f(-4,14,z,4,17,z,WOOD)
        f(-1,14,z,1,16,z,W)
        for x in (-3,3):
            b(x,15,z,GLASS)
            f(x,14,z+1,x,14,z+2,'red_wool')
    # Collapse through the upper gallery to the dance floor, not through the keel.
    for y in range(9,20):
        d=(y-9)//3
        f(-9,y,50-d,-5+d,y,53+d,W)
    for z in (49,50,52,54):coral(s,-5,9,z)
    for x,z in ((-6,12),(-4,8),(4,62),(6,60),(-3,66),(1,68),(-4,67)):coral(s,x,9,z)
    for x,z in ((3,49),(2,47),(2,55),(3,45)):coral(s,x,19,z)
    # Open machinery space beneath the saloon and access from the bow.
    boilers(s,26,18,4)
    for z in (21,46):
        f(-6,3,z,6,7,z,WHITE)
        f(-1,3,z,1,6,z,W)
    f(-1,6,13,1,8,15,W)
    f(-1,5,64,1,8,65,W)
    f(-1,11,45,1,13,47,W)
    f(-4,15,42,-2,18,44,W)
    locker(s,0,8,57,'cargo')
    s.chest(3,9,20,'ticket_booth','west')
    s.chest(2,3,32,'engine_room','west')
    s.chest(3,14,49,'provisions','north')
    s.chest(-2,19,22,'bridge','east')
