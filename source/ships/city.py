"""Bellwake's first dive. Coordinates are relative to the Bell Station clock axis.
The same districts feed the command templates and natural generation.
"""
from math import hypot, atan2, sin
from yard import IRON, GREEN, RUST, GOLD, WHITE, DARK, BRASS, GRATE, W, SEA, SIDES
from cabins import fit

GLASS='cyan_stained_glass'
BLUE='light_blue_stained_glass'
RIB='waxed_exposed_cut_copper'
TILE='deepslate_tiles'
RELAY='bellwake:pressure_relay[indicator=true,lit=false]'


def plate(s,x,z,rx,rz,y,material,bevel=3,wall=False):
    for i in range(-rx,rx+1):
        for j in range(-rz,rz+1):
            distance=min(rx-abs(i),rz-abs(j),rx+rz-bevel-abs(i)-abs(j))
            if distance==0 or (distance>0 and not wall):
                s.set(x+i,y,z+j,material)


def ring(s,x,z,r,y,m,inside=0,broken=False):
    for i in range(-r,r+1):
        for j in range(-r,r+1):
            if inside<=hypot(i,j)<r+.45 and not (broken and i+j>28-y):
                s.set(x+i,y,z+j,m)


def tube(s,x,z,u,v):
    """Seven-wide cast rings. The ochre floor cable leads to the switchboard."""
    assert (x==u)!=(z==v)
    n=abs(u-x)+abs(v-z)
    dx,dz=(u-x)//n,(v-z)//n
    for i in range(n+1):
        a,b=x+dx*i,z+dz*i
        rib=i%5==0 or i==n
        if rib and (i%15==0 or i==n):
            for y in range(1,5):
                plate(s,a,b,2,2,y,IRON if y<4 else GREEN,2 if y in (2,3) else 1)
        for w in range(-3,4):
            for y in range(5,12):
                if y in (5,11) and abs(w)==3:continue
                m=W
                if y==5:m=GOLD if w==0 else TILE if abs(w)==1 else GREEN
                elif abs(w)==3 or y==11 or abs(w)==2 and y in (6,10):
                    m=BRASS if rib else IRON if y==6 else BLUE if y==11 else GLASS
                s.set(a+w*dz,y,b+w*dx,m)


def junction(s,x,z):
    for y in range(1,16):
        r=5 if y in (1,4,5,10,12) else 3 if y==15 else 4
        m=GOLD if y in (5,12) else IRON if y<6 else GREEN if y>10 else BLUE
        ring(s,x,z,r,y,m,3.4 if 6<=y<=11 else 0)
    s.fill(x-3,6,z-2,x+3,10,z+2,W)
    for d in SIDES:
        s.fill(x+3*d,6,z-2,x+3*d,11,z-2,RIB)
        s.fill(x+3*d,6,z+2,x+3*d,11,z+2,RIB)
    s.set(x,15,z,'waxed_chiseled_copper')


def approaches(s):
    tube(s,0,40,0,67)
    tube(s,0,52,64,52)
    tube(s,64,14,64,52)
    tube(s,22,0,45,0)
    tube(s,0,18,0,23)
    junction(s,0,52)
    junction(s,64,52)
    s.fill(-1,6,46,1,9,58,W)
    s.fill(1,6,51,6,9,53,W)
    s.fill(58,6,51,64,9,53,W)
    s.fill(63,6,46,65,9,52,W)
    # Torn copper rings face one another across exactly sixteen missing spans.
    for z,d in ((23,1),(40,-1)):
        for x in (-3,3):
            s.fill(x,6,z,x,8+(x*d>0),z,GREEN)
            s.fill(x,9+(x*d>0),z,x,11,z,W)
        for x in range(-2,3):
            if x*d<2:s.set(x,11,z,W)
        s.fill(-1,6,z,1,10,z,W)
    for d in SIDES:
        for y in range(1,15):
            plate(s,4*d,65,1,1,y,GOLD if y in (4,6,12,14) else GREEN,1)
        s.fill(4*d,7,66,4*d,11,66,RIB)
    s.fill(-5,14,64,5,15,66,BRASS)
    s.fill(-4,15,67,4,15,67,IRON)
    for i in (-2,0,2):s.set(i,15,67,GOLD)
    # Detour sign and arrow at the junction.
    for x,z in ((0,50),(1,51),(2,52),(1,53),(0,54)):
        s.set(x,5,z,WHITE)


def clock(s):
    # Recessed dial, twelve inlaid hour indices and two raised hands.
    for i in range(-7,8):
        for j in range(-7,8):
            r=hypot(i,j)
            if r>7.42:continue
            m=GOLD if r>=6.3 else WHITE if r>4.45 and abs(sin(6*atan2(j,i)))<.46 else DARK
            s.fill(i,34+j,9,i,34+j,11,IRON)
            s.set(i,34+j,12,m)
            if 6.3<=r:s.set(i,34+j,13,BRASS)
    s.fill(0,34,13,0,38,13,WHITE)
    for i in range(4):s.set(-i,34-i,13,GOLD)
    s.set(0,34,14,'waxed_chiseled_copper')


def station(s):
    for y in range(1,14):
        r=24 if y<5 else 22
        m=GREEN if y in (3,4,12,13) else RIB if y in (5,11) else IRON
        plate(s,0,0,r,r-4,y,m,5,6<=y<=10)
    s.fill(-17,6,-15,17,10,15,W)
    for d in SIDES:
        for u in range(-16,17):
            for y in range(6,11):
                m=BRASS if u%4==0 else IRON if y==6 else BLUE
                s.set(u,y,18*d,m)
                if abs(u)<14:s.set(22*d,y,u,m)
        # Two ticket galleries with glazed, broken corners.
        for y in range(14,25):
            m=GOLD if y in (14,21,24) else GREEN if y>21 else GLASS
            plate(s,16*d,0,5,12 if y<22 else 10,y,m,3,15<=y<=20)
        for z in range(-9,10,3):
            s.fill(21*d,15,z,21*d,20,z,RIB)
        for x in (14,16,18):
            s.fill(x*d,14,12,x*d,21,12,RIB)
        s.fill(16*d,16,12,16*d,18,12,W)
        for z in (-10,10):
            for x in (-15,-7,7,15):
                s.fill(x,6,z,x,10,z,GREEN)
                for y in (6,10):s.set(x,y,z,'waxed_chiseled_copper')
        for x in (7,14):
            for z in range(4,9):fit(s,d*x,6,z,'settee',1 if d<0 else 3)
        for x in range(5,16):
            s.set(x*d,6,-6,IRON)
            if x%5==0:s.fill(x*d,7,-6,x*d,10,-6,BRASS)
            elif x%5==2:fit(s,x*d,7,-6,'receiver',2)
            else:s.set(x*d,7,-6,'dark_oak_slab')
        s.fill(17*d,11,3,17*d,14,5,W)
    # Stepped clock tower with an accessible service shaft flooded to the crown.
    for y in range(14,48):
        w=11 if y<28 else 9 if y<42 else 7
        band=y in (14,15,27,28,41,42,47)
        plate(s,0,0,w,w,y,BRASS if band else GREEN if y>=43 else GLASS,3,not band)
        if not band:
            for u in range(3-w,w-2,3):
                for d in SIDES:
                    s.set(u,y,w*d,GREEN if u%2 else RIB)
                    s.set(w*d,y,u,GREEN if u%2 else RIB)
        for d in SIDES:
            s.set(d*(w-3),y,w+1,GOLD if y%5==0 else RIB)
    for y in range(11,43):s.fill(-2,y,-5,2,y,-3,W)
    for x in (-5,0,5):
        for y in range(48,55):
            plate(s,x,0,2 if y==54 else 1,2 if y==54 else 1,y,GOLD if y==54 else RIB,1)
        s.fill(x,55,0,x,56+int(x==0),0,GREEN)
    clock(s)
    s.fill(-2,6,17,2,10,19,W)
    s.fill(21,6,-2,23,10,2,W)
    for x in (-3,3):s.fill(x,5,19,x,10,19,GOLD)
    s.fill(-3,11,19,3,11,19,GOLD)
    s.fill(0,5,0,0,5,19,GOLD)
    s.fill(0,5,0,22,5,0,GOLD)
    for r,m in ((5,IRON),(4,WHITE),(3,TILE),(1,BRASS)):ring(s,0,0,r,5,m)
    for i in range(-4,5):s.set(i,5,0,GOLD)
    # Fallen panes on the west side, reserved for the orchard connection.
    s.fill(-22,7,6,-22,9,9,W)
    for i in range(7):s.set(-21+i,6,7+i,GRATE if i%2 else SEA)


def pump_works(s):
    for y in range(1,18):
        r=20 if y<=5 else 19
        m=IRON if y<5 else RIB if y in (6,16) else GREEN if y==17 else TILE
        plate(s,64,0,r,16 if y<=5 else 14,y,m,3,6<=y<=16)
    s.fill(48,6,-13,80,15,13,W)
    for d in SIDES:
        for x in range(49,80):
            for y in range(7,16):
                s.set(x,y,14*d,IRON if y==7 or x%5==0 else GLASS)
        for z in range(-10,11):
            s.fill(64+19*d,8,z,64+19*d,14,z,IRON if z%5==0 else BLUE)
    for x,h in ((55,39),(72,29)):
        for y in range(18,h+1):
            ring(s,x,-6,5 if y<21 or y==h else 4,y,
                 GOLD if y==h or y%7==0 else RUST,3,h==29 and y>24)
        # Turbine vents above the two independent piston banks.
        for y in range(18,22):
            ring(s,x,6,5 if y<21 else 4,y,IRON if y==18 else GOLD if y==21 else RIB,4)
        for i in range(-4,5):
            s.set(x+i,21,6,IRON)
            s.set(x,21,6+i,IRON)
        s.set(x,21,6,'waxed_chiseled_copper')
        for z in (-6,6):
            for y in range(6,17):
                r=3 if y in (6,7,14,15,16) else 2 if y<=10 else 1
                ring(s,x,z,r,y,BRASS if y in (7,10,14) else GREEN if r==3 else IRON)
            for d in SIDES:
                s.fill(x+d*3,8,z,x+d*3,13,z,'waxed_cut_copper')
        # Rim, axle and spokes of the exposed flywheel.
        for i in range(-4,5):
            for j in range(-4,5):
                r=hypot(i,j)
                if 3.3<=r<=4.6 or (r<3.3 and (not i or not j or abs(i)==abs(j))):
                    s.set(x+i,11+j,2,GOLD if r>=3.3 else RUST)
        s.fill(x,11,-6,x,11,6,IRON)
        s.set(x,11,3,'waxed_chiseled_copper')
    for x in (48,60,78):
        s.fill(x,18,-9,x,19,15,RIB)
        s.fill(x,4,15,x,19,15,RIB)
        for y in (5,10,15,18):plate(s,x,15,1,1,y,GOLD,1)
    s.fill(44,6,-2,46,10,2,W)
    s.fill(62,6,13,66,10,15,W)
    s.fill(64,5,-4,64,5,14,GOLD)
    s.fill(45,5,0,64,5,0,GOLD)
    # The underfloor inspection chamber is isolated by a waterlogged hatch.
    s.fill(61,2,-10,67,4,-4,W)
    s.fill(61,1,-10,67,1,-4,GREEN)
    for x in (61,67):
        for z in (-5,-7,-9):fit(s,x,2,z,'bobbin')
    s.set(64,2,-9,'chest[facing=south,type=single]')
    s.loot[64,2,-9]='bellwake:chests/pump_shift'
    for x,key in ((61,'panel'),(62,'receiver'),(63,'panel'),(66,'toolbox'),(67,'vice')):
        s.set(x,6,-7,GREEN)
        fit(s,x,7,-7,key,2)
    for x in (60,68):s.fill(x,6,-7,x,16,-7,BRASS)
    s.fill(60,9,-7,68,9,-7,IRON)
    s.set(64,5,-5,'iron_trapdoor[facing=south,half=top,open=false,powered=false]')
    s.set(65,5,-5,RELAY)
    s.set(66,5,-5,'redstone_lamp')
    s.set(65,5,-6,'sticky_piston[facing=up]')
    s.set(65,6,-6,'waxed_chiseled_copper')
    s.fill(65,7,-6,65,8,-6,W)
    s.fill(66,6,-5,66,15,-5,W)
    # A small breach in the glazing by the damaged stack.
    s.fill(71,10,-14,74,13,-14,W)
    s.fill(73,8,-14,73,9,-14,W)
    for x in (72,74,75):s.set(x,6,-13,GRATE)


def build(s):
    approaches(s)
    station(s)
    pump_works(s)
    import districts
    districts.south(s)
    return s
