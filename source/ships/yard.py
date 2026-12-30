"""Shared fittings for the three harbor wrecks. −X port, +Z aft, Y=0 keel."""
from math import sqrt

IRON, RUST, GOLD, WHITE, GREEN = ['bellwake:'+color+'_plating' for color in
                                 ('iron','rusted','ochre','ivory','verdigris')]
DARK, BRASS, SEA = 'polished_blackstone','waxed_cut_copper','waxed_oxidized_cut_copper'
BAR, GRATE, GLASS = 'iron_bars','waxed_weathered_copper_grate','light_blue_stained_glass_pane'
WOOD, TEAK, W = 'dark_oak_planks','spruce_planks','water'
SIDES = (-1, 1)
BEAM = 'stripped_dark_oak_log[axis=x]'


def hull(s, length, beam, paint):
    """Flared bows, flat midships keel, round counter, flooded lower deck."""
    def width(y,z):
        if z<0 or z>=length or y<0 or y>8: return -1
        end = length-z-1
        t = min(1, (z+1)/(.29*length))
        bow = 1-(1-t)**2
        t = min(1,(end+1)/15)
        stern = sqrt(1-(1-t)**2)
        r = min(bow,stern)
        return round(beam*r - (4,3,2,1,.6,.3,0,0,0)[y] - max(0,(5-y)*(.92-r)))
    for z in range(length):
        for y in range(9):
            w = width(y,z)
            limit = min(w-1,width(y-1,z),width(y+1,z),width(y,z+1),width(y,z-1))
            if z < 15 or z >= length-11 or limit < w-1: limit -= 1  # lap the stepped steel plates
            for x in range(-w,w+1):
                edge=abs(x)>limit
                if y==8 and abs(x)<w:
                    b=BEAM if z%7==0 else TEAK
                elif y<=2 and abs(x)<w:
                    b=IRON if y<2 else 'polished_deepslate'
                elif edge:
                    b=paint[y]
                    if s.rng.random()<.075 and y!=6: b=s.rng.choice((RUST,IRON,GREEN))
                else: b=W
                s.set(x,y,z,b)
        w=width(8,z)
        for k in SIDES:
            if z%13 not in (6,7): s.set(k*w,9,z, BAR if z%5 else IRON)
            if z%5==2 and w>=4:
                s.set(k*width(5,z),5,z,'cyan_stained_glass')
                s.set(k*(width(5,z)+1),5,z,'iron_trapdoor[open=true,facing='+('west' if k<0 else 'east')+']')
        if z%7==0 and 10<z<length-8:
            for side in SIDES:
                s.fill(side*(width(3,z)-1),3,z,side*(width(3,z)-1),6,z,IRON)
            s.fill(1-width(7,z),7,z,width(7,z)-1,7,z,IRON)
    for z in (6,length-6):
        for side in SIDES:
            x=side*2
            s.set(x,9,z,'polished_blackstone_wall')
            s.set(x,10,z,'polished_blackstone_slab')
    return width


def room(s,w,y,z0,z1,color,trim,cut=1):
    # A chamfered deckhouse with framed windows and doors at both ends.
    for z in range(z0,z1+1):
        d=min(z-z0,z1-z)
        r=w-max(cut-d,0)
        for x in range(-r,r+1):
            wall=d==0 or abs(x)==r
            for h in range(4):
                b=W
                if wall:
                    b=color
                    if h in (1,2) and (d==0 and abs(x)<r and x%4!=0 or d>cut and (d-cut)%4):
                        b=GLASS
                    if d==0 and abs(x)<=1 and h<3: b=W
                s.set(x,y+h,z,b)
            s.set(x,y+4,z,trim if abs(x)==r or not d else WOOD)


def stack(s,x,y,z,height,body,band):
    for j in range(height+1):
        for dx in range(-2,3):
            for dz in range(-2,3):
                r=dx*dx+dz*dz
                if 2<=r<=5:
                    b=body
                    if j<=1:b=IRON
                    if j in (height-3,height-2):b=band
                    if j>=height-1:b=DARK
                    s.set(x+dx,y+j,z+dz,b)
                elif r<2:s.set(x+dx,y+j,z+dz,W)


def locker(s,x,floor,z,loot):
    # The access hatch seals a separate 3x3 compartment immediately underneath.
    s.fill(x-2,floor-4,z-2,x+2,floor,z+2,IRON)
    s.fill(x-1,floor-3,z-1,x+1,floor-1,z+1,W)
    s.set(x,floor,z,'iron_trapdoor[facing=east,half=top]')
    s.set(x+1,floor,z,'bellwake:pressure_relay[indicator=false,lit=false]')
    s.fill(x,floor+1,z,x+1,floor+2,z,W)
    s.chest(x,floor-3,z+1,loot)


def coral(s,x,y,z):
    kind=s.rng.choice(['tube','tube','horn','fire','brain','bubble'])
    s.set(x,y,z,kind+'_coral_block')
    s.set(x,y+1,z,kind+s.rng.choice(['_coral','_coral_fan']))


def boilers(s,z,n,span):
    for side in SIDES:
        x=side*span
        for i in range(n):
            for dx,dy in ((0,0),(-1,1),(0,1),(1,1),(0,2)):
                b=IRON if i%4==0 else (SEA if side<0 else BRASS)
                s.set(x+dx,3+dy,z+i,b)
            s.set(x,6,z+i,'chain[axis=z]')
        for j in (z-1,z+n): s.set(x,4,j,'chiseled_copper')
        s.fill(x,5,z+3,x,7,z+3,'waxed_weathered_copper')
