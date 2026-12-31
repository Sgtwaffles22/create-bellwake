"""Inboard layouts in template coordinates: port is -X and the bow is at Z=0."""
from math import sqrt
import liner,tug
from yard import IRON,RUST,WHITE,GREEN,GOLD,WOOD,TEAK,BRASS,GRATE,SEA,W,SIDES,locker,boilers

def bulkhead(s,z,w,y,h,metal):
    s.fill(-w,y,z,w,y+h-1,z,metal)
    s.fill(-1,y,z,1,y+h-2,z,W)
    for d in SIDES:
        s.set(d*3,y+1,z,'cyan_stained_glass')
        s.fill(d*2,y,z,d*2,y+h-1,z,IRON)


def deck(s,a,b,y,w,m):
    for z in range(a,b):
        s.fill(-w,y,z,w,y,z,IRON if z%7==0 else m)


def bridge(s,x,y,z,w):
    s.fill(-w,y,z-2,w,y,z-2,WOOD)
    s.set(0,y+1,z-2,'chiseled_copper')
    for d in SIDES:
        s.set(d*w,y+1,z-2,'cartography_table')
        s.set(d*w,y,z+2,'dark_oak_stairs[facing=north]')


def salvage(s):
    tug.lower_deck(s)
    s.fill(-3,5,36,-3,6,37,W)
    deck(s,19,32,9,4,TEAK)
    deck(s,17,26,13,4,TEAK)
    s.fill(-2,8,22,0,13,24,W)
    s.fill(3,10,26,3,11,30,'bookshelf')
    s.fill(2,10,26,2,10,30,'dark_oak_slab')
    bridge(s,0,14,20,3)
    s.chest(3,14,23,'bridge','west')


def passenger(s):
    deck(s,14,102,7,9,TEAK)
    deck(s,25,93,12,7,WOOD)
    liner.atrium(s)
    liner.holds(s)
    liner.saloon(s)
    s.fill(-3,11,29,3,12,42,W)
    s.fill(-1,11,67,1,12,69,W)
    s.fill(-1,15,31,1,16,33,W)
    deck(s,27,36,16,5,TEAK)
    s.fill(-1,16,31,1,16,33,W)
    bridge(s,0,17,30,4)
    s.fill(-12,5,35,-8,6,37,W)
    s.fill(7,4,65,12,7,68,W)
    s.chest(-1,3,18,'cargo','south')
    s.chest(3,17,35,'bridge')
    s.chest(-4,3,76,'engine_room','east')
    s.chest(0,3,82,'purser','south')
    s.chest(6,8,96,'provisions','west')


def petrel(s):
    deck(s,5,61,4,4,'polished_deepslate')
    for z in (15,34,49):bulkhead(s,z,4,5,4,GREEN)
    for z in [8,13,19,25,32,45]:
        for d in SIDES:s.fill(3*d,5,z,3*d,8,z,SEA)
        s.fill(-2,8,z,2,8,z,IRON)
    for d in SIDES:
        s.fill(d*3,5,18,d*3,5,25,WOOD)
        for z in range(18,26):s.set(d*4,6,z,'cyan_stained_glass' if z%3==0 else 'chiseled_copper')
        for z in range(44,57):
            s.set(d*2,5,z,SEA if z%3==0 else IRON)
            s.set(d*2,6,z,GRATE if z%3==0 else BRASS)
            s.set(d*2,7,z,'chain[axis=z]')
        for z in (8,10,12):
            s.set(d*2,5,z,BRASS)
            s.set(d*2,6,z,'blue_stained_glass')
    s.fill(-1,11,22,1,11,34,IRON)
    s.fill(-1,7,27,1,18,29,W)
    s.fill(-6,5,38,-2,7,42,W)
    locker(s,0,4,20,'cargo')
    s.chest(2,5,24,'listening_post','west')
    s.chest(1,5,46,'engine_room','west')


def spindle(s):
    boilers(s,29,14,4)
    for z in (14,26,44,59,74):bulkhead(s,z,6,3,5,GREEN)
    for d in SIDES:
        for z in range(47,73,5):
            x=4*d
            s.fill(x-1,3,z-1,x+1,3,z+1,WOOD)
            s.fill(x,4,z,x,5,z,'quartz_pillar')
            s.fill(x-1,6,z,x+1,6,z,GRATE)
        for z in range(17,23,2):s.fill(d*4,3,z,d*4,5,z,'bookshelf')
    deck(s,17,35,9,6,TEAK)
    deck(s,19,28,14,4,WOOD)
    s.fill(-1,7,23,1,14,24,W)
    s.fill(-5,10,29,-5,11,33,'bookshelf')
    bridge(s,0,15,22,3)
    locker(s,0,8,58,'cargo')
    s.chest(3,15,25,'cable_office','north')
    s.chest(-2,3,35,'engine_room','east')
    s.chest(3,3,69,'provisions','west')


def marigold(s):
    boilers(s,26,18,4)
    s.fill(-15,4,22,0,6,24,W)  # level swim path from the port loading door
    for z in (21,46):bulkhead(s,z,6,3,5,WHITE)
    deck(s,11,64,8,5,TEAK)
    deck(s,15,57,14,4,WOOD)
    deck(s,18,25,19,2,TEAK)
    for x in range(-5,6):
        for z in range(43,63):s.set(x,8,z,'smooth_quartz' if (x+z)%2 else 'polished_blackstone')
    s.fill(-4,9,59,4,9,62,WOOD)
    s.fill(-3,10,60,0,11,61,'polished_blackstone')
    s.fill(-3,10,59,0,10,59,'smooth_quartz_slab')
    for d in SIDES:
        for z in (46,51,56):
            s.set(4*d,9,z,'dark_oak_fence')
            s.set(4*d,10,z,'waxed_cut_copper_slab[type=top]')
        s.fill(4*d,9,15,4*d,9,24,WOOD)
        s.fill(4*d,10,17,4*d,11,18,'bookshelf')
    for z in range(37,57,5):bulkhead(s,z,4,15,4,WOOD)
    s.fill(-1,6,13,1,8,15,W)
    s.fill(-1,8,21,0,19,23,W)
    s.fill(-5,14,49,-2,14,54,W)
    bridge(s,0,20,21,2)
    locker(s,0,8,57,'cargo')
    s.chest(3,9,20,'ticket_booth','west')
    s.chest(2,3,32,'engine_room','west')
    s.chest(3,15,49,'provisions','north')
    s.chest(-1,20,24,'bridge','east')


def fit(s,kind,length,chunks):
    # Flood the envelope, then build the keel, deck beams and fittings inboard.
    # Keep the original seabed outside the vessel. Cell faces win over timber.
    widths=dict(tug=8,liner=11,survey=5,cable=10,paddle=9)
    w=widths[kind]
    peak=dict(tug=17,liner=20,survey=17,cable=18,paddle=23)[kind]
    for z in range(length):
        t=min(1,(z+.5)/(length*.24))
        u=min(1,(length-z-.5)/(length*.16))
        span=min(t*(2-t),sqrt(u*(2-u)))
        if kind=='survey':span=sqrt(max(0,1-max(0,(11-z)/11,(z-46)/21)**2))
        radius=int((w+.5)*span)
        s.fill(-radius,1,z,radius,peak,z,W)
        keel=max(0,int((w-1)*span*.46))
        if span>.55 and z>=6 and z<length-5:
            s.fill(-keel,0,z,keel,0,z,IRON)
            s.fill(-keel,1,z,keel,1,z,RUST)
            r=max(0,int(w*.82*span)-1)
            s.fill(-r,2,z,r,2,z,'polished_deepslate')
    {'tug':salvage,'liner':passenger,'survey':petrel,'cable':spindle,'paddle':marigold}[kind](s)
    # Foundation lies under the shell. No protruding block-built bow or ends.
    for p,b in list(s.blocks.items()):
        x,y,z=p
        if y<1 or b==W or p in s.loot:continue
        if z<length*.2 or z>length*.84:
            if kind=='survey':continue
            a=max(0,min(1,(z-1-max(0,6-y))/(.24*length)))
            t=max(0,min(1,(length-z-1-max(0,4-y))/(.155*length)))
            if abs(x)+.5>(w+.5)*min(a*(2-a),sqrt(t*(2-t))) and b not in (IRON,RUST):
                s.set(*p,W)
