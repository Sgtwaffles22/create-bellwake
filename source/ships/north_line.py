"""The north line of Bellwake, in station coordinates. Build separately so
an earlier South Gate can be extended without replacing its control room.
"""
from math import atan2, hypot, sin, sqrt

from cabins import fit
from city import BLUE, GLASS, RELAY, RIB, TILE, junction, plate, ring, tube
from yard import BAR, BRASS, GOLD, GREEN, IRON, RUST, SEA, SIDES, WHITE, WOOD, W

CENTER = -64
LOG = 'stripped_mangrove_log'
MOSS = 'moss_block'
TRIM = 'waxed_chiseled_copper'
FAN = ('fire', 'brain', 'bubble', 'horn', 'tube')


def cache(s, x, y, z, loot):
    s.set(x,y,z,'chest[facing=south,type=single]')
    s.loot[x,y,z]='bellwake:chests/'+loot


def connections(s):
    # Leave only three new doorways in the original footprint. The north
    # service tube returns directly to the concourse, under the clock.
    tube(s,-44,0,-22,0)
    tube(s,0,-46,0,-18)
    tube(s,-64,-60,-64,-19)
    tube(s,64,-60,64,-14)
    for sign in SIDES:
        x=sign*64
        tube(s,x,-60,sign*34,-60)
        junction(s,x,-60)
        s.fill(x-1,6,-61,x+1,9,-54,W)
        s.fill(min(x,x-6*sign),6,-61,max(x,x-6*sign),9,-59,W)
    s.fill(-23,6,-2,-21,10,2,W)
    s.fill(-2,6,-19,2,10,-17,W)
    s.fill(62,6,-15,66,10,-13,W)
    for x in range(-43,-4):
        s.set(x,5,0,SEA)
    for z in range(-17,-5):
        s.set(0,5,z,WHITE if z%4==0 else GREEN)


def reef(s,x,y,z,h,c):
    """Branches of living coral. Put fans on supported, waterlogged cells."""
    block=c+'_coral_block'
    for i in range(h):
        s.set(x,y+i,z,block)
    for d in SIDES:
        k=h-(2 if d<0 else 1)
        if k<0:continue
        s.set(x+d,y+k,z,block)
        if s.get(x+d,y+k+1,z) in (None,W):
            s.set(x+d,y+k+1,z,c+'_coral_fan')
    s.set(x,y+h,z,c+'_coral')


def orchard_tree(s,x,z,height,shade):
    # Bare orchard trunks carry reefs in place of foliage.
    s.fill(x,6,z,x,5+height,z,LOG)
    for d in SIDES:
        y=height+3+(d>0)
        s.fill(min(x,x+d*2),y,z,max(x,x+d*2),y,z,LOG+'[axis=x]')
        s.set(x+d*2,y+1,z,LOG)
        reef(s,x+d*2,y+2,z,2,FAN[(shade+d)%5])
    reef(s,x,height+6,z,3,FAN[shade])
    s.fill(x,5+height,z-2,x,5+height,z,LOG+'[axis=z]')
    reef(s,x,6+height,z-2,2,'brain')


def dome(s):
    # Fill the voxel shell between two ellipsoids. Successive rings overlap
    # at the shoulders. Angular ribs converge at the brass crown.
    for y in range(9,28):
        r=20*sqrt(max(0,1-((y-8.5)/19)**2))
        inner=20*sqrt(max(0,1-((y-7.5)/19)**2))-1.12
        for i in range(-21,22):
            for z in range(-21,22):
                q=hypot(i,z)
                if q<inner or q>r+.55:continue
                rib=abs(sin(8*atan2(z,i)))*q<4.6
                torn=(i<-9 and abs(z+1)<7 and y<19) or (
                    z>5 and -13<i<5 and y<24 and (not rib or i<2))
                if torn:continue
                if y in (9,15,21,26,27):
                    m=GOLD if rib else RIB
                elif rib:
                    m=BRASS
                else:
                    m=BLUE if y>20 or (i+z)%7==0 else GLASS
                s.set(CENTER+i,y,z,m)


def glasshouse(s):
    x=CENTER
    for y in range(1,9):
        r=22 if y in (1,4,5,8) else 21
        ring(s,x,0,r,y,IRON if y<4 else RIB if y in (4,8) else GREEN,19 if y>5 else 0)
    dome(s)
    # A tiled loop and four petal-shaped planting beds around the rotunda.
    for r,m in ((18,TILE),(16,WHITE),(15,SEA),(13,RIB),(12,MOSS),(6,SEA),(4,TILE),(2,WHITE)):
        ring(s,x,0,r,5,m)
    for d in SIDES:
        for i in range(-17,18):
            s.set(x+i,5,2*d,WHITE)
            s.set(x+2*d,5,i,WHITE)
        for z in (-8,8):
            orchard_tree(s,x+8*d,z,6+(z>0)+int(d>0),int(z>0)+d+1)
    s.fill(x,5,0,x+21,5,0,SEA)
    s.fill(x,5,-21,x,5,0,SEA)
    s.fill(x+17,6,-2,x+22,10,2,W)
    s.fill(x-2,6,-22,x+2,10,-17,W)
    # Western break, open to the sea for ascent. The north gallery is
    # reached by following the toppled trunk over the mosaic.
    s.fill(x-21,6,-3,x-17,10,3,W)
    for i in range(14):
        y=6+i//2
        z=2-i
        if i and i%2==0:s.fill(x-5,y-1,z,x-4,y-1,z,LOG+'[axis=z]')
        s.fill(x-5,y,z,x-4,y,z,LOG+'[axis=z]')
        if i in (3,8,11):
            s.set(x-6,y,z,LOG+'[axis=x]')
            reef(s,x-6,y+1,z,2,'fire')
    # A sealed specimen locker beneath the walkway. Leave the lower
    # northbound tunnel fully traversable on its east side.
    for y in range(6,13):
        plate(s,x-5,-14,3,2,y,GREEN if y in (6,12) else GLASS,1,6<y<12)
    s.fill(x-7,7,-15,x-3,11,-13,W)
    s.fill(x-8,12,-15,x+7,12,-11,BRASS)
    s.fill(x-7,12,-14,x+6,12,-12,SEA)
    for i in (-8,-3,3,7):
        s.fill(x+i,6,-11,x+i,11,-11,IRON)
        s.set(x+i,11,-11,TRIM)
    for i in range(-7,7):
        if i not in (-5,-4,0,1):
            s.set(x+i,13,-11,BAR)
    for i in range(1,6):
        s.set(x+i,13,-14,WOOD)
        fit(s,x+i,14,-14,'sample' if i%2 else 'archive',2)
    s.set(x-5,12,-13,'iron_trapdoor[facing=south,half=top,open=false,powered=false]')
    s.set(x-6,12,-13,RELAY)
    s.set(x-7,12,-13,'redstone_lamp')
    cache(s,x-5,7,-15,'seed_bank')
    for i in (-7,-3):
        for z in (-14,-13):fit(s,x+i,7,z,'sample',2)
    # Petals set into the green line point from the trunk towards the flats.
    for z in (-6,-17):
        for i,j in ((0,-1),(-1,0),(1,0),(0,1)):
            s.set(x+i,5,z+j,WHITE)
    # The old ticket punch faces the route from the station.
    s.fill(x+13,6,3,x+16,6,3,WOOD)
    for i,k in enumerate(('receiver','vice','chart','archive')):
        fit(s,x+13+i,7,3,k)
    for i,z,h,n in [(-14,6,5,0),(-9,13,4,1),(-5,15,6,0),(0,12,4,4),
                    (5,14,4,2),(13,8,5,0),(14,-6,4,3),(-14,-6,3,1),(4,5,2,3)]:
        reef(s,x+i,6,z,h,FAN[n])
    for i,z in ((-12,3),(-7,12),(11,11),(12,-9),(4,-6),(-4,9)):
        s.set(x+i,6,z,'sea_pickle[pickles=3]')


def residence(s,x,y,z,level):
    # Paired flats with a shared passage, a kitchen and a sleeping alcove.
    for d in SIDES:
        a=x+d*5
        for i in range(-6,7):
            if i not in (-3,-2,3,4):
                s.fill(x+2*d,y+1,z+i,x+2*d,y+4,z+i,WOOD if i%3 else RIB)
        for j in range(-5,6):
            s.set(a,y,z+j,RUST if (j+level)%3 else WHITE)
        for i in (-1,0,1):
            fit(s,a+i,y+1,z+5,'settee' if level%2 else 'bench')
        fit(s,a,y+1,z+3,'dinner' if d>0 else 'chart')
        fit(s,a+1,y+1,z-5,'archive',2)
        s.fill(a-1,y+1,z-5,a-1,y+1,z-3,'red_wool')
        s.set(a-1,y+1,z-6,'white_wool')
        fit(s,a,y+4,z+3,'sconce')
        if (level+d)%3==0:reef(s,a+1,y+1,z+1,2,'brain' if d>0 else 'fire')


def tower(s,x,top,broken=False):
    z=-61
    # Uneven shear through the lift house, leaving the back wall highest.
    fracture=(17,18,20,20,20,22,23,24,26,27,27,27,28,29,31,31,33,33,35)
    for y in range(6,top+1):
        inset=0 if broken else int(y>top-10)+2*int(y>top-5)
        w=9-inset
        r=w+1
        for i in range(-w,w+1):
            for j in range(-r,r+1):
                edge=min(w-abs(i),r-abs(j),w+r-3-abs(i)-abs(j))
                if edge<0:continue
                if broken and y>(fracture[i+9]+27-j)//2:continue
                if y%5==0 or (not broken and y in (top-10,top-5,top)):
                    m=WHITE if y%10==0 else RIB
                elif edge==0:
                    side=i if abs(j)==r else j
                    m=GREEN if side%4==0 or abs(i)+abs(j)==w+r-3 else (
                        IRON if y%5==1 else BLUE if (side//4+y//5)%3==0 else GLASS)
                    if not broken and y%5==4 and (i*19+j*37+y)%17==0:m=W
                else:
                    m=W
                s.set(x+i,y,z+j,m)
    if broken:
        # Broken cage, two guide rails and a continuous vertical swim path.
        for i in (-3,3):
            s.fill(i,6,z-3,i,25,z-3,IRON)
            s.fill(i,6,z+3,i,22,z+3,BRASS)
        s.fill(-2,6,z-2,2,36,z+2,W)
        for i in range(5):
            s.fill(-7+i,21+i,z+4,-7+i,22+i,z+6,RIB if i%2 else GREEN)
        for yy in (10,15,20,25):
            s.fill(-2,yy,z+3,2,yy,z+3,GOLD)
        # The lift motor still hangs from the back wall. Its two chains
        # stop at different heights above the laundry.
        s.fill(-6,20,z-9,6,20,z-7,IRON)
        for i in (-4,4):
            s.set(i,21,z-8,TRIM)
            fit(s,i,21,z-7,'bobbin',2)
            s.fill(i,14 if i>0 else 8,z-7,i,19,z-7,'chain[axis=y]')
        for i,j,h,c in ((5,5,3,'fire'),(-6,-5,3,'bubble'),(5,-4,2,'horn')):
            y=max(k for k in (15,20,25,30) if s.get(i,k,z+j) not in (None,W))
            reef(s,i,y+1,z+j,h,c)
        return
    for level,y in enumerate(range(10,top-10,5)):
        if y+5<=top:residence(s,x,y,z,level)
    # An open shaft in each intact stair core and a split crown.
    s.fill(x-1,6,z-5,x+1,top-1,z-3,W)
    for i in (-6,0,6):
        s.fill(x+i,6,z+11,x+i,top-10,z+11,RIB)
        for y in range(10,top-9,5):
            s.set(x+i,y,z+11,GOLD)
    plate(s,x,z,5,5,top+1,GREEN,2)
    plate(s,x,z,2,2,top+2,BRASS,1)
    plate(s,x,z,2,2,top+3,GOLD,1)
    s.fill(x,top+4,z,x,top+5,z,GREEN)


def shutters(s):
    """Three timed lights. A sealed repeater channel carries the signal east.
    Each tap powers a lamp and a waterlogged shutter. The stamped vertical
    bars remain visible even if the visitor misses the light sequence.
    """
    s.fill(-32,25,-51,-14,25,-47,SEA)
    s.fill(-32,25,-52,-14,25,-52,IRON)
    s.fill(-32,26,-53,-14,26,-53,IRON)
    s.fill(-32,27,-52,-14,27,-52,IRON)
    s.fill(-32,26,-51,-14,26,-51,GREEN)
    s.fill(-32,26,-52,-14,26,-52,IRON)
    s.set(-31,26,-52,RELAY)
    s.set(-31,26,-51,W)
    for x in range(-30,-16):
        if x in (-29,-23,-17):continue
        s.set(x,26,-52,'repeater[facing=west,delay=4,powered=false,locked=false]')
    for n,x in enumerate((-29,-23,-17),1):
        s.fill(x,26,-50,x,29,-50,W)
        s.set(x,26,-52,TRIM)
        s.set(x,27,-52,'redstone_lamp')
        s.set(x,26,-51,'iron_trapdoor[facing=north,half=bottom,open=false,powered=false]')
        for i in (-2,2):
            s.fill(x+i,27,-51,x+i,29,-51,BRASS)
        # Count the ivory studs above the windows from the street.
        for i in range(n):
            s.set(x+i-1,31,-51,WHITE)
        for i in (-1,0,1):
            s.fill(x+i,27,-51,x+i,29,-51,BLUE)
            s.set(x+i,30,-51,GOLD)
            for j in range(n):
                s.set(x+i,25,-48-j,WHITE if i==0 else IRON)
    for x in range(-32,-13):
        if x not in (-25,-24,-23,-22,-21):
            s.set(x,26,-47,BAR)
    s.fill(-26,27,-51,-26,29,-50,W)
    cache(s,-15,26,-49,'caretaker')


def flats(s):
    plate(s,0,-60,35,14,1,IRON,4)
    for y in range(2,5):plate(s,0,-60,35,14,y,GREEN if y==4 else TILE,4)
    plate(s,0,-60,35,14,5,RIB,4)
    tower(s,-23,42)
    tower(s,0,36,True)
    tower(s,23,36)
    # Communal laundry on the ground floor under the collapsed lift.
    for d in SIDES:
        x=6*d
        for j,k in enumerate(('bobbin','vice','bobbin','sample','bobbin')):
            s.set(x,6,-67+j,IRON)
            fit(s,x,7,-67+j,k,1 if x<0 else 3)
        s.fill(x,8,-67,x,8,-63,RIB)
        s.fill(d*7,6,-58,d*7,6,-55,WOOD)
        for j in range(3):s.set(d*7,7,-58+j,'white_wool')
    s.fill(-35,6,-61,35,9,-59,W)
    s.fill(-1,6,-60,1,9,-46,W)
    s.fill(-35,5,-60,35,5,-60,SEA)
    s.fill(0,5,-60,0,5,-46,GOLD)
    for d in SIDES:
        # Covered skybridges meet the apartment hallways through their ends.
        for y in (10,20):
            for i in range(8,16):
                for j in range(-2,3):
                    for h in range(5):
                        m=GREEN if h in (0,4) else GLASS if abs(j)==2 else W
                        s.set(d*i,y+h,-61+j,m)
            s.fill(min(d*6,d*17),y+1,-62,max(d*6,d*17),y+3,-60,W)
    # Hanging boards mark the laundry entrance beside the lift opening.
    for d in SIDES:
        s.set(d*4,9,-56,'chain[axis=y]')
        s.fill(d*4-1,8,-56,d*4+1,8,-56,WHITE)
        s.set(d*4,8,-56,TRIM)
    s.fill(-24,26,-51,-22,29,-50,W)
    # Shattered south windows, coral and a damaged music room on the east.
    s.fill(26,17,-51,28,19,-51,W)
    s.set(26,16,-54,'jukebox')
    reef(s,28,16,-53,3,'fire')
    reef(s,25,6,-54,3,'bubble')
    shutters(s)


def build(s):
    connections(s)
    glasshouse(s)
    flats(s)
    import districts
    districts.north(s)
    return s
