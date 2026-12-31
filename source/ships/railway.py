"""Tide Line viaduct. Native curves and station targets are commissioned
by RailDispatch on the server, once neighbouring chunks are all present."""
from math import hypot
from yard import IRON, GREEN, RUST, GOLD, WHITE, SEA, W, WOOD
from city import GLASS, BLUE
from vault import BRASS, FRAME
from districts import BELL, LIGHT, sign

# Track centre, outward normal, name, enamel, seat, next stop
STOPS = ((0,28,0,1,'Bell Station',GOLD,'yellow','Glasshouse'),
         (-38,0,-1,0,'Glasshouse',GREEN,'lime','High Tide Flats'),
         (0,-39,0,-1,'High Tide Flats',WHITE,'light_blue','Pump Works'),
         (38,0,1,0,'Pump Works',RUST,'red','Bell Station'))


def platform(s,x,z,u,v,name,color,seat,nxt):
    # Along the platform, positive distances run towards the tail.
    def at(i,j):return x+i*v+j*u,z-i*u+j*v
    def put(i,y,j,m):
        a,b=at(i,j)
        s.set(a,y,b,m)
    def plaque(i,y,j,*lines):
        a,b=at(i,j)
        facing={(0,1):'north',(0,-1):'south',(1,0):'west',(-1,0):'east'}[u,v]
        sign(s,a,y,b,facing,*lines)
    for i in range(-8,9):
        for j in range(2,7):
            if abs(i)==8 and j==6:continue
            s.fill(at(i,j)[0],16,at(i,j)[1],at(i,j)[0],19,at(i,j)[1],W)
            put(i,15,j,GOLD if j==2 else color if j==6 or abs(i)==8 else WOOD)
            if abs(i)<=7:
                put(i,20,j,color if j in (2,6) or abs(i)==7 else GLASS if j==4 else WHITE)
        if abs(i) in (3,7):
            for j in range(2,7):put(i,14,j,FRAME)
            for y in range(12,15):put(i,y,3,IRON)
            for y in range(16,20):put(i,y,6,BRASS if y in (16,19) else color)
            put(i,19,3,LIGHT)
        elif abs(i)<=7:
            put(i,16,6,color)
            for y in (17,18,19):put(i,y,6,BLUE)
        if i in (-2,2,4,5,6):put(i,16,5,'create:'+seat+'_seat')
    plaque(-5,18,5,'TIDE LINE',name,'Next stop',nxt)
    plaque(5,18,5,name,'Right click','a seat to ride','Sneak to leave')
    put(-5,16,4,'create:track_station')
    if z==28:
        put(0,16,4,'bellwake:rail_dispatch[lit=false]')
        put(0,17,4,BELL)
        plaque(0,18,5,'TIDE LINE','Ring once to','start service','Keep clear')
    else:
        # Two-wide open swim well into the existing district tube.
        for i in (-1,0,1):
            for j in (3,4):
                for y in range(11,16):put(i,y,j,W)
            put(i,15,5,LIGHT)
        for i in (-2,2):
            for j in (3,4):
                for y in range(12,15):put(i,y,j,GLASS)
        plaque(0,18,5,name,'Swim down','then outwards','to district')


def tram(s):
    for i in (-4,2):s.set(i,14,28,'create:small_bogey[axis=x,waterlogged=true]')
    for i in range(-5,4):
        for j in range(27,30):
            s.set(i,15,j,GREEN if j!=28 else FRAME)
            s.set(i,18,j,WHITE if j==28 else GREEN)
            if j==28 or i==0:continue
            if i in (-5,-3,3):
                s.set(i,16,j,BRASS)
                s.set(i,17,j,WHITE)
            elif i==-4:
                s.set(i,16,j,GOLD)
                s.set(i,17,j,GLASS)
            else:s.set(i,16,j,'create:red_seat')
    s.set(-5,16,28,'create:controls[facing=east,waterlogged=true]')
    s.set(-5,17,28,BLUE)
    s.set(-4,16,28,'create:blaze_burner[blaze=smouldering]')
    s.set(3,16,28,RUST)
    s.set(3,17,28,BLUE)
    for i in (-5,0,3):s.set(i,18,28,SEA)


def viaduct(s):
    for x in range(-41,42):
        for z in range(-42,32):
            dx=max(0,abs(x)-28)
            dz=max(0,z-18,-29-z)
            distance=hypot(dx,dz)
            # Explicit loading gauge. Basin sculpting deliberately leaves some
            # steep terrain alone. Clear the swept volume, including overhang
            # at both ends of the car as it rounds a 9.5-block bend.
            if abs(distance-10)<=2.7:s.fill(x,13,z,x,19,z,W)
            if abs(distance-10)>1.55:continue
            s.set(x,12,z,IRON if distance<9.5 else FRAME if distance<=10.5 else GREEN)
            if distance==10 and not dx*dz:
                axis='xo' if dz else 'zo'
                s.set(x,13,z,'create:track[shape='+axis+',turn=false,waterlogged=true]')
                if (abs(x) in (8,18,28) if dz else z in (-29,-18,-8,8,18)) or (x,z)==(0,28):
                    for y in range(1,12):
                        s.set(x,y,z,BRASS if y in (3,10) else IRON)
                    for j in (-1,1):
                        a,b=x+j*int(dx>0),z+j*int(dz>0)
                        s.set(a,11,b,GREEN)
                        s.set(a,10,b,LIGHT)
                        s.set(a,1,b,IRON)


def build(s):
    viaduct(s)
    for stop in STOPS:platform(s,*stop)
    tram(s)
    return s
