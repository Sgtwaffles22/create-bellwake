"""Flooded rooms and small passive fittings. Origin of each fitting faces north."""
from math import tau,cos,sin
from functools import lru_cache
from sections import define,box,prism,disc,place,TEX,METAL
from yard import W,IRON,GOLD,WHITE,GREEN,WOOD,GRATE,SEA,SIDES,BRASS,DARK

TEX.update(velvet='minecraft:block/red_wool',paper='minecraft:block/sandstone_top',
           bluecloth='minecraft:block/blue_wool',pine='minecraft:block/spruce_planks')
METAL.update(velvet='rusted',paper='ivory',bluecloth='iron',pine='rusted')


def dial(m,x,y,r,a,b,n=12):
    return prism(m,[(x+r*cos(tau*i/n),y+r*sin(tau*i/n)) for i in range(n)],a,b)


@lru_cache(None)
def fitting(key):
    model_key=key
    parts=[]
    def add(m,*p):parts.append(box(m,*p))
    def gauge(x,y,r,z):
        parts.extend((dial('ochre',x,y,r,z-.03,z),dial('paper',x,y,r*.8,z-.055,z-.03)))
        add('black',x-.021,y-.04,z-.07,x+.021,y+r*.58,z-.055)
    if key in ('panel_rack','receiver_rack'):
        add('wood',0,.86,.34,1,1,.97)
        key=key.removesuffix('_rack')
    if key in ('panel','receiver','sounder'):
        # Instruments slotted into the face of a metal case.
        add('verdigris',.02,0,.37,.98,.77,.94)
        add('iron',.06,.77,.42,.94,.86,.89)
        if key=='panel':
            for x in (.25,.75):gauge(x,.52,.19,.37)
        elif key=='sounder':
            for m,r,z in [('ochre',.34,.33),('black',.285,.3),('verdigris',.23,.27)]:
                parts.append(dial(m,.5,.49,r,z,z+.04))
            add('ivory',.48,.51,.25,.52,.68,.27)
            add('ivory',.36,.47,.25,.64,.51,.27)
        else:
            for i in range(5):
                y=.33+i*.075
                add('black',.12,y,.31,.64,y+.04,.37)
            gauge(.8,.51,.125,.37)
        for x in (.17,.38,.62,.83):
            parts.append(dial('brass',x,.14,.064,.26,.37,8))
    elif key=='helm':
        add('wood',.18,0,.38,.82,.16,.93)
        add('verdigris',.33,.16,.52,.67,.62,.83)
        parts.append(dial('ochre',.5,.55,.15,.17,.53))
        for i in range(8):
            a=i*tau/8
            def point(u,v):return (.5+u*cos(a)-v*sin(a),.55+u*sin(a)+v*cos(a))
            parts.append(prism('wood',[point(u,v) for u,v in ((.1,-.03),(.45,-.03),(.45,.03),(.1,.03))],.21,.28))
            parts.append(prism('ochre',[point(u,v) for u,v in ((.31,-.13),(.36,-.15),(.36,.15),(.31,.13))],.18,.31))
    elif key in ('vice','toolbox'):
        add('iron',.06,0,.1,.94,.17,.86)
        if key=='vice':
            for x in (.24,.65):
                add('verdigris',x,.17,.2,x+.13,.6,.71)
                add('iron',x-.05,.6,.16,x+.18,.7,.77)
            add('ochre',.42,.22,.04,.58,.39,.28)
            add('black',.47,.03,.08,.53,.55,.13)
        else:
            add('rusted',.08,.17,.13,.92,.52,.84)
            add('wood',.06,.52,.1,.94,.6,.86)
            for x in (.19,.72):add('ochre',x,.4,.08,x+.09,.57,.13)
            add('iron',.32,.6,.4,.68,.69,.54)
    elif key=='bobbin':
        for m,r,a,b in [('iron',.44,0,.14),('brass',.32,.14,.86),('iron',.44,.86,1)]:
            parts.append(disc(m,r,a,b,1))
        for y in (.23,.41,.59,.77):parts.append(disc('bronze',.34,y,y+.047,1))
    elif key in ('bench','settee','chair'):
        cloth='bluecloth' if key=='bench' else 'velvet'
        for x in (.1,.75):
            for z in (.21,.71):add('wood',x,0,z,x+.13,.34,z+.13)
        add('wood',0,.34,.12,1,.44,.98)
        add(cloth,.025,.44,.12,.975,.59,.83)
        add(cloth,.025,.44,.83,.975,.94,.98)
        add('ochre',0,.94,.83,1,1,.98)
        if key=='chair':
            # Rest on the cushion and butt against the back. Coplanar
            # side faces on the old overlapping boxes shimmered underwater.
            for x in (.045,.855):add('wood',x,.59,.18,x+.1,.73,.83)
    elif key in ('table','chart','dinner'):
        add('wood',.14,0,.14,.86,.1,.86)
        parts.append(disc('brass',.13,.1,.75,1,8))
        add('wood',0,.75,0,1,.84,1)
        if key=='chart':
            add('paper',.09,.84,.19,.86,.86,.87)
            add('verdigris',.24,.86,.33,.65,.88,.68)
            add('ochre',.37,.88,.39,.59,.9,.49)
            add('iron',.1,.84,.04,.8,.89,.094)
        if key=='dinner':
            parts.append(disc('ivory',.246,.84,.89,1))
            add('ochre',.12,.84,.32,.17,.88,.69)
            add('verdigris',.78,.84,.72,.91,.99,.87)
    elif key=='keys':
        add('wood',0,0,.45,1,1,1)
        add('wood',0,.48,.05,1,.58,.45)
        for i in range(7):
            add('ivory',i/7,.58,.065,i/7+.136,.64,.45)
            if i in (1,2,4,5,6):add('black',i/7-.03,.64,.24,i/7+.03,.71,.45)
    elif key in ('archive','sample'):
        add('wood',0,0,.51,1,1,1)
        for y in (0,.46,.92):add('pine',0,y,.1,1,y+.08,.51)
        for i in range(2):
            for j in range(3):
                x=.05+j*.315
                y=.08+i*.46
                if key=='archive':
                    add('iron',x,y,.14,x+.27,y+.36,.51)
                    add('ochre',x+.08,y+.12,.1,x+.2,y+.21,.14)
                else:
                    add(('verdigris','ivory','brass')[(i+j)%3],x+.046,y,.17,x+.23,y+.23,.42)
                    add('black',x+.077,y+.23,.23,x+.2,y+.32,.36)
    elif key=='pipe':
        parts.append(disc('brass',.16,0,1,2))
        for z in (.04,.86):parts.append(disc('verdigris',.25,z,z+.1,2))
        add('iron',.44,.5,.43,.56,1,.57)
    elif key=='sconce':
        # Empty brass cage. No light block, torch or glowing material.
        for y in (.18,.76):parts.append(disc('brass',.28,y,y+.08,1,8))
        for x in (.31,.64):
            for z in (.31,.64):add('iron',x,.26,z,x+.05,.76,z+.05)
        add('black',.445,.84,.445,.555,1,.555)
    else:raise KeyError(key)
    ident=define('cabin_'+model_key,'verdigris' if key in ('panel','sounder','receiver','pipe') else 'iron',tuple(parts))
    return ident


def fit(s,x,y,z,key,turn=0):
    place(s,(x,y,z),fitting(key),turn)


def pair(s,x,y,z,seat='settee',top='dinner'):
    fit(s,x,y,z,top)
    fit(s,x,y,z-1,seat,2)
    fit(s,x,y,z+1,seat,0)


def desk(s,x,y,z,keys,turn):
    for i,key in enumerate(keys):
        zz=z+i
        s.set(x,y,zz,'stripped_dark_oak_log[axis=z]')
        fit(s,x,y+1,zz,key,turn)


def machinery(s,z0,z1,ceiling,width):
    for d in SIDES:
        for z in range(z0,z1+1):
            x=width*d
            if s.get(x,ceiling,z)==W and s.get(x,ceiling+1,z) not in (None,W):
                fit(s,x,ceiling,z,'pipe')
        for z in range(z0+1,z1,5):
            if s.get(d*width,ceiling-1,z)==W and s.get(d*width,ceiling,z) not in (None,W):
                s.set(d*width,ceiling-1,z,'chain')


def liner(s):
    # Reception counter and safe-deposit drawers overlooking the compass.
    for z in range(30,43):
        if z in (32,40):continue
        s.set(8,3,z,WOOD)
        for y in (4,5):fit(s,8,y,z,'archive',3)
    for z in range(33,40):
        s.set(5,3,z,WOOD)
        s.set(5,4,z,'waxed_cut_copper_slab')
    for z in (33,39):
        s.set(5,4,z,GOLD)
        s.set(5,5,z,'polished_blackstone_wall')
        s.set(5,6,z,GRATE)
    fit(s,5,4,35,'receiver',3)
    fit(s,5,4,38,'toolbox',3)
    # Overhead lintel and brass service grille between the two counter ends.
    for z in range(34,39):
        s.set(5,6,z,WOOD)
        if z in (34,38):s.set(5,5,z,'iron_bars')
    for z in (27,45):
        for x in (-2,2):pair(s,x,3,z,'settee','chart')
    # Linen, place settings, a scraped-back chair, overhead brass cages.
    for d in SIDES:
        for z in (53,61,69):
            for dz in (-1,0,1):
                fit(s,d*5,8,z+dz,'dinner' if dz else 'table')
                for x in (4,6):
                    fit(s,d*x,8,z+dz,'chair',1 if (x==4)==(d>0) else 3)
            fit(s,d*5,10,z,'sconce')
        for z in (73,80,87):
            fit(s,d*6,8,z+6,'chart')
            fit(s,d*6,8,z+5,'chair',2)
            s.set(8*d,9,z+3,'waxed_oxidized_copper_slab')
            fit(s,4*d,10,z+1,'archive',3 if d>0 else 1)
    # Inlaid sideboards and crockery racks stop before the starboard tear.
    for d in SIDES:
        for z in range(50,62):
            s.set(9*d,8,z,WOOD)
            if z in (50,55,57,61):
                s.set(9*d,9,z,GOLD)
                s.set(9*d,10,z,GREEN)
            elif z!=56:
                fit(s,d*9,9,z,'sample',3 if d>0 else 1)
                s.set(d*9,10,z,'dark_oak_slab[type=top]')
    s.set(-4,8,62,W)
    fit(s,-3,8,62,'chair',0)
    machinery(s,51,71,6,3)
    for d in SIDES:
        for z in (52,60,68):
            fit(s,d*3,4,z,'panel',3 if d>0 else 1)
            s.set(d*3,3,z,IRON)


def tug(s):
    # Machine shop ahead of the side breach. A vice and a tool chest flank
    # the receivers, with a low cable spool on the floor by the open end.
    desk(s,-5,3,21,['vice','toolbox','panel','receiver','vice'],1)
    for z in (21,22,24,25):
        fit(s,-5,5,z,'archive',1)
        s.set(-5,6,z,GRATE)
    for z in (21,25):
        s.set(-5,7,z,'chain')
        s.fill(-6,3,z,-6,6,z,IRON)
    s.fill(-6,5,22,-6,5,24,WOOD)
    fit(s,-4,3,24,'bobbin')
    fit(s,-3,3,22,'bench',3)
    for z in (25,33):
        fit(s,2,5,z,'panel',3)
        for dz in (-1,1):s.set(2,5,z+dz,'waxed_cut_copper')
    machinery(s,42,53,7,2)
    for z in (43,48,52):
        for d in SIDES:fit(s,d*3,3,z,'toolbox' if z==48 else 'bobbin')
    # The skipper's table in the chart room faces a navy upholstered mess.
    pair(s,-2,9,23,'bench','chart')
    pair(s,2,9,23,'bench')
    desk(s,-4,9,26,['receiver','panel','toolbox'],1)
    fit(s,0,11,23,'sconce')


def survey(s):
    # Banks of hydrophones and receiver cabinets along the pressure vessel.
    for d in SIDES:
        turn=3 if d>0 else 1
        desk(s,d*3,5,18,['receiver_rack','sounder','panel','receiver_rack','sounder','panel_rack'],turn)
        for z in range(18,24):
            if z in (18,21,23):
                # A mounting rail on top of the lower receiver supports the gauge.
                fit(s,d*3,7,z,'panel',turn)
            if z in (19,22):fit(s,d*2,5,z,'bench',turn+2)
        for z in range(29,33):
            s.set(3*d,5,z,SEA)
            fit(s,3*d,6,z,'sample',turn)
            if z!=31:fit(s,3*d,7,z,'sample',turn)
        for z in (45,48):
            fit(s,d*2,6,z,'panel',turn)
    machinery(s,16,32,9,2)
    # Keep the vertical escape trunk clear.
    for d in SIDES:
        fit(s,d,11,24,'chair',2)
        s.set(d,11,23,IRON)
        fit(s,d,12,23,'sounder',2)


def cable(s):
    # Telegraphy room and cable splicing benches under the bridge.
    for d in SIDES:
        turn=3 if d>0 else 1
        desk(s,5*d,9,18,['receiver','receiver','panel','vice','toolbox'],turn)
        for z in (19,21):fit(s,d*4,9,z,'chair',turn+2)
        for z in range(19,23):
            s.set(6*d,9,z,SEA)
            fit(s,6*d,10,z,'bobbin')
            if z in (19,22):fit(s,6*d,11,z,'bobbin')
        for z in range(26,29):
            fit(s,d*5,9,z,'bobbin')
            if z!=27:fit(s,d*5,10,z,'bobbin')
        fit(s,3*d,12,20,'sconce')
        for z in (47,52,57,62,67,72):
            if d<0 and z==52:continue
            for x in (3,5):fit(s,d*x,4,z,'bobbin')
            fit(s,d*4,5,z,'bobbin')
        desk(s,6*d,3,16,['toolbox','vice','receiver','panel','vice'],turn)
    machinery(s,29,42,7,2)
    for z in (30,32):fit(s,-4,10,z,'archive',1)


def paddle(s):
    # A brass ticket grille, waiting room and two rows of curved-back seats.
    for z in range(16,23):
        s.set(2,9,z,WOOD)
        if z not in (18,19):s.set(2,10,z,'iron_bars')
        s.set(2,11,z,GOLD if z in (16,22) else 'iron_bars')
    s.set(2,9,20,W)
    s.set(2,10,20,W)
    for z in (16,20,24):pair(s,-3,9,z,'settee','chart' if z==16 else 'table')
    for z in (26,30,34,38):
        for d in SIDES:
            pair(s,3*d,9,z,'settee')
            if s.get(3*d,13,z) not in (None,W):fit(s,3*d,12,z,'sconce')
    # Keyboard, backboard, stool and a pair of empty brass chandeliers.
    for x in range(-3,1):
        fit(s,x,10,59,'keys')
        s.set(x,11,60,WOOD)
    for x in (-4,3):
        s.fill(x,10,61,x,12,61,'red_wool')
        s.set(x,11,61,GOLD)
        s.set(x,10,60,'crimson_stairs[facing=south]')
    s.fill(-3,12,61,2,12,61,'crimson_slab[type=top]')
    s.set(-2,9,58,WOOD)
    fit(s,-2,10,58,'chair',2)
    for z in (48,54):
        for d in SIDES:
            fit(s,d,11,z,'sconce')
            s.set(d,12,z,'chain')
    for d in SIDES:
        for z in (46,51,56):
            # Remove the old high slab tables, including the one in the breach.
            s.set(d*4,10,z,W)
            if d<0 and z==51:
                s.fill(-4,9,50,-4,9,52,W)
                continue
            pair(s,d*4,9,z,'chair')
        desk(s,4*d,14,16,['archive','receiver','toolbox'],3 if d>0 else 1)
    machinery(s,26,43,7,2)


BUILDERS={'tug':tug,'liner':liner,'survey':survey,'cable':cable,'paddle':paddle}
