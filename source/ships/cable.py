"""Spindle • an 89-block cable ship with twin drums and a inclined stern gantry."""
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


def machinery(s):
    """Spindle's reels and stern fairlead. All dimensions are deck coordinates."""
    from profiles import Panel
    from hybrid import spoke_cell, outward
    from sections import place
    # Remove the former coral footings on this section of the working deck.
    for x,z in ((6,46),(6,57),(-7,63),(-5,75),(3,79)):
        if s.get(x,9,z)==GREEN:s.set(x,9,z,W)
    for center in (51,66):
        # The flanges on older saves use these same spoke profiles.
        for side in SIDES:
            for dz in range(-5,6):
                for dy in range(-5,6):
                    part=spoke_cell(False,side*dz,dy)
                    place(s,(5*side,14+dy,center+dz),part,outward(side))
            support=Panel()
            for dz in SIDES:
                support.beam('verdigris',(center+.5+dz*2,9.4),(center+.5,14.5),.63,.25,.75)
            support.beam('iron',(center-2,9.4),(center+3,9.4),.8,.08,.92)
            support.disk('iron',center+.5,14.5,.99,0,.8)
            support.disk('brass',center+.5,14.5,.7,.8,.9)
            support.disk('ochre',center+.5,14.5,.41,.9,1)
            support.install(s,'winch',lambda z,y:(6*side,y,z),side)
        for x in range(-4,5):
            drum=Panel()
            drum.disk('iron' if x%3==0 else 'black',center+.5,14.5,3.88,0,1,32)
            if center==66 and abs(x)==2:
                drum.beam('black',(65.5,18.25),(82.5,22.47),.20,.4,.6)
                drum.disk('iron',82.5,21.5,.99,0,1)
                drum.beam('black',(83.46,21.5),(83.46,10),.2,.4,.6)
                s.set(x,9,83,GREEN)
            drum.install(s,'winch',lambda z,y:(x,y,z),1)
    # Twin raked legs on flush deck shoes. Continuous steel roller
    # between the bearings, with collars to retain both cable runs.
    for side in SIDES:
        leg=Panel()
        for z in (75.5,79.5):
            leg.beam('ochre',(z,9.5),(82.5,21.5),.73,.14 if z<76 else .2,.86 if z<76 else .8)
        leg.beam('iron',(74.5,9.5),(80.5,9.5),1,.05,.95)
        for h in (3,6,9):
            leg.beam('iron',(75.5+7*h/12,9.5+h),(79.5+3*h/12,9.5+h),.4,.3,.7)
        leg.disk('ochre',82.5,21.5,1.45,0,.92)
        leg.disk('iron',82.5,21.5,.95,.92,.98)
        leg.disk('brass',82.5,21.5,.47,.98,1)
        leg.install(s,'winch',lambda z,y:(side*5,y,z),side)
    for x in range(-4,5):
        if abs(x)==2:continue
        roller=Panel()
        collar=abs(x) in (1,3)
        roller.disk('ochre' if collar else 'iron',82.5,21.5,1.22 if collar else .99,0,1)
        roller.install(s,'winch',lambda z,y:(x,y,z),1)
