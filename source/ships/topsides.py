"""Upper works fitted after hull fairing. X across the beam, +Z aft."""
from yard import IRON, RUST, WHITE, GOLD, GREEN, DARK, BAR, BRASS, GRATE, W, SIDES
from angles import name, PLATES, place

BLACK='polished_blackstone_slab'
LIP='polished_diorite_slab'
COPPER='waxed_cut_copper_slab'
TEAL='waxed_oxidized_cut_copper_slab'
POST='polished_blackstone_wall'
PANE='light_blue_stained_glass'
WIRE='chain[axis=x]'
ROD='lightning_rod[facing=up]'


def angle(s,x,y,z,paint,shape,turn):
    place(s,(x,y,z),name(PLATES[paint],shape),turn)


def quarter(x,z):
    return (0 if x<0 else 1) if z<0 else (3 if x<0 else 2)


def collar(s,cx,y,cz,r,paint):
    """Hollow, bevelled ring. Leave the central flue open for divers."""
    # The three diagonal cells at each corner share a single 45 degree face.
    for x in range(-r,r+1):
        for z in range(-r,r+1):
            d=abs(x)+abs(z)
            if d>=r*2:
                s.set(cx+x,y,cz+z,W)
            elif d==r*2-1:
                angle(s,cx+x,y,cz+z,paint,'corner',quarter(x,z))
            elif max(abs(x),abs(z))==r or d==r*2-2:
                s.set(cx+x,y,cz+z,paint)


def mast(s,z,base,top,arm,accent):
    b,f=s.set,s.fill
    f(0,base,z,0,top-1,z,POST)
    b(0,base,z,accent)
    for y,r in [(top-4,arm),(top-2,arm-1)]:
        f(-r,y,z,r,y,z,WIRE)
        b(0,y,z,accent)
        for sign in SIDES:
            b(sign*r,y,z,IRON)
            b(sign*r,y+1,z,ROD)
    b(0,top,z,ROD)


def skylight(s,z0,z1,y,half,paint):
    """Low pitched engine-room skylight with ribbed end caps."""
    for z in range(z0,z1+1):
        rib=z in (z0,z1) or (z-z0)%4==0
        for x in range(-half,half+1):
            if abs(x)==half:
                angle(s,x,y,z,paint,'slope',1 if x>0 else 3)
            else:
                s.set(x,y,z,paint if rib or not x else 'cyan_stained_glass')
        s.set(0,y+1,z,TEAL if not rib else COPPER)


def liner(s):
    b,f=s.set,s.fill
    # Swept bridge wings and a brass brow over the broken wheelhouse windows.
    for d in SIDES:
        for z in (26,29):
            angle(s,d*10,15,z,WHITE,'corner',quarter(d,z-28))
        for z in range(25,37):
            b(d*7,19,z,COPPER+'[type=top]')
        for x in range(4,7):
            b(d*x,19,24,COPPER+'[type=top]')
        b(d*9,16,27,GREEN)
        b(d*9,17,27,'lightning_rod[facing=north]')
        for z in (25,30,36):
            b(d*6,16,z,GREEN)
        # Paired navigators' shelters, the port roof is torn open.
        f(5*d,20,27,5*d,20,31,BAR)
        f(4*d,20,29,4*d,20,31,WHITE)
        b(4*d,21,30,PANE)
        if d>0:f(4*d,22,29,4*d,22,31,BLACK)
        for z in (39,46,58,62,74,78,90):
            # Mushroom vents between the lifeboat davits.
            f(d*6,16,z,d*6,17,z,POST)
            b(d*6,18,z,WHITE)
            b(d*6,18,z-1,GRATE)
            b(d*6,19,z,TEAL)
    f(-3,19,23,3,19,23,COPPER+'[type=top]')
    f(-3,20,25,3,20,25,BAR)
    f(-2,20,30,2,21,34,WHITE)
    f(-2,21,30,2,21,30,PANE)
    f(-2,22,30,2,22,34,TEAL)
    for d in SIDES:
        for z in (30,34):
            angle(s,d*2,20,z,WHITE,'rounded_corner',quarter(d,z-32))
        f(d*2,21,31,d*2,21,33,PANE)
    f(-1,21,34,1,21,34,PANE)
    f(-1,20,31,1,20,33,W)
    # Short direction finder ahead of the atrium.
    f(0,22,32,0,23,32,POST)
    f(-3,23,32,3,23,32,WIRE)
    b(0,23,32,GOLD)
    b(0,24,32,ROD)
    # Fair the old rectangular flues around the existing central shafts.
    for i,zc in enumerate((52,68,84)):
        for y in range(16,25):
            z=zc+int(y>=21)
            paint=IRON if y in (16,23,24) else GOLD if y==21 else RUST
            collar(s,0,y,z,3,paint)
            if i==2 and y>=21:
                for x in range(-3,4):
                    for dz in range(-3,4):
                        if x+dz<y-24:b(x,y,z+dz,W)
        # Raked fore and aft lips bridge the one-block shift at the belt.
        for x in (-1,0,1):
            if i!=2:angle(s,x,21,zc-3,RUST,'slope',0)
            angle(s,x,20,zc+4,RUST,'overhang',2)
        # Inspection ladders stop at the sheared rear cap.
        for y in range(17,20):
            b(0,y,zc+4,'ladder[facing=south]')
        for d in SIDES:
            for z in range(zc-2,zc+3):
                b(4*d,16,z,GREEN)
                if abs(z-zc)==2:angle(s,4*d,17,z,IRON,'slope',1 if d>0 else 3)
    for z in (59,75):
        skylight(s,z,z+2,16,2,GREEN)
    # Broken aft signal mast and a taller forward yard.
    for z,h in ((21,22),(98,19)):
        for x in range(-4,5):
            for y in range(15,h+2):
                if abs(x)<=2 or y<=16:b(x,y,z,W)
    mast(s,21,14,24,5,GOLD)
    mast(s,98,14,21,4,GREEN)


def tug(s):
    b,f=s.set,s.fill
    # The upper wheelhouse projects over the chart room. Replace the square
    # corners with diagonal metal mullions, retaining the smashed port window.
    for d in SIDES:
        for front in (True,False):
            z0=16 if front else 25
            sign=1 if front else -1
            for j in range(3):
                z=z0+sign*j
                for y in range(13,16):
                    if d<0 and front and not j and y>13:continue
                    angle(s,d*(3+j),y,z,GOLD if y==13 else IRON,'corner',quarter(d,-sign))
                angle(s,d*(4+j),16,z,GOLD,'corner',quarter(d,-sign))
        f(6*d,16,19,6*d,16,22,COPPER+'[type=top]')
        f(5*d,13,19,5*d,13,23,GREEN)
        for z in (20,21):b(6*d,13,z,W)
        # Twin horn pipes on the wheelhouse roof.
        b(3*d,18,21,GOLD)
        b(3*d,18,20,'lightning_rod[facing=north]')
        b(d*4,14,35,GRATE)
    f(-3,16,15,3,16,15,COPPER+'[type=top]')
    for y in range(11,22):
        collar(s,0,y,36+int(y>=17),3,IRON if y>=20 else WHITE if y in (15,16) else RUST)
    for x in (-1,0,1):
        angle(s,x,17,33,RUST,'slope',0)
        angle(s,x,16,40,WHITE,'overhang',2)
    # Rounded crane pivot, open truss and uninterrupted upper chord.
    for d in SIDES:
        for z in (42,46):
            for y in (9,10):
                angle(s,d*3,y,z,IRON,'rounded_corner',quarter(d,z-44))
        b(d*3,13,44,'chiseled_copper')
    # Braced drums beside the winch.
    for d in SIDES:
        for z in (42,45,49):
            b(d*5,10,z,GOLD)
            b(d*5,11,z,TEAL)
        for z in (43,44,46,47,48):
            b(d*5,10,z,'stripped_dark_oak_log[axis=z]')


def survey(s):
    b,f=s.set,s.fill
    # A streamlined fin with two sloping shoulders, open trunk and a glazed
    # observation slit. A second, shorter blister carries the aft periscope.
    for d in SIDES:
        for z in range(22,35):
            b(d*2,10,z,GOLD)
            b(d*2,13,z,WHITE if z in (22,23,28,32,34) else GREEN)
            if z in (23,28,32):b(d*2,14,z,IRON)
            angle(s,d*2,16,z,IRON,'slope',1 if d>0 else 3)
        for z,turn in ((21,0),(35,2)):
            for y in range(11,17):
                angle(s,d,y,z,GOLD if y<13 else WHITE if y==13 else IRON,'corner',quarter(d,z-28))
            for j in range(2):
                zz=z+(-1-j if turn==0 else 1+j)
                for y in range(11,15-2*j):
                    angle(s,d,y,zz,GOLD if y<13 else GREEN,'corner',quarter(d,z-28))
                    b(0,y,zz,IRON)
                angle(s,0,15-2*j,zz,IRON,'slope',turn)
        # Foil tips taper both fore and aft.
        for x in range(3,8):
            for z in range(24,29):
                if abs(z-26)+x>8:continue
                if abs(z-26)+x==8:
                    angle(s,d*x,12,z,GREEN,'corner',quarter(d,z-26))
                elif x==7:angle(s,d*x,12,z,IRON,'slope',1 if d>0 else 3)
                else:b(d*x,12,z,GREEN if z==24 else IRON)
    for z in (25,32):
        for d in SIDES:angle(s,d,17,z,GREEN,'slope',1 if d>0 else 3)
        b(0,17,z,GREEN)
        b(0,18,z,POST)
    for d in SIDES:
        f(d,17,26,d,17,30,BAR)
        b(d,17,26,GREEN)
        b(d,17,30,GREEN)
    b(0,19,32,IRON)
    b(0,20,32,ROD)
    b(0,21,24,GOLD)
    b(0,21,23,'cyan_stained_glass')
    # Flush intake grilles sit in the flat three-block crown. The adjacent
    # hull slopes have no top surface on which to mount a raised vent.
    for z in range(44,49):
        f(-1,10,z,1,10,z,GRATE if z%2==0 else GREEN)


def cable(s):
    b,f=s.set,s.fill
    # Two separated deck levels, deep bridge wings and a transverse signal yard.
    for y,w,z0,z1,trim in ((9,7,16,35,GREEN),(14,5,18,28,IRON)):
        for d in SIDES:
            for z in range(z0+2,z1-1):
                b(w*d,y,z,trim)
                b((w+1)*d,y+4,z,TEAL if y==9 else COPPER)
                if z%4==0:b(w*d,y+3,z,GREEN)
            for z in (z0,z1):
                for j in range(3):
                    angle(s,d*(w-2+j),y+4,z+(j if z==z0 else -j),trim,'corner',quarter(d,z-z0-3))
        f(2-w,y+4,z0-1,w-2,y+4,z0-1,TEAL if y==9 else COPPER)
    for d in SIDES:
        for x in (6,7,8):
            f(x*d,13,20,x*d,13,24,GREEN)
            for z in (20,24):b(x*d,14,z,BAR)
        for z in (20,24):
            angle(s,d*8,13,z,GREEN,'corner',quarter(d,z-22))
        f(d*8,14,21,d*8,14,23,BAR)
        f(d*5,14,21,d*5,16,22,W)
        b(d*7,14,21,GOLD)
        b(d*7,15,21,GRATE)
    f(-4,20,23,4,20,23,WIRE)
    f(-2,19,21,2,19,21,GRATE)
    b(0,20,23,GOLD)
    b(0,21,23,ROD)
    for y in range(13,22):
        collar(s,0,y,39,2,IRON if y>=19 else WHITE if y==17 else GOLD)
    from cable import machinery
    machinery(s)


def paddle(s):
    b,f=s.set,s.fill
    # Two tiers of scalloped veranda trim, with the collapsed bay left open.
    for d in SIDES:
        for z in range(15,58):
            if d<0 and z>=46:continue
            if z not in range(30,36):
                b(6*d,18,z,COPPER+'[type=top]')
                if z%6 in (1,5):b(6*d,17,z,LIP+'[type=top]')
                if z%6==0:
                    b(6*d,17,z,WHITE)
                    b(6*d,18,z,GOLD)
                    b(6*d,19,z,TEAL)
                elif z%6 in (2,3,4):b(6*d,19,z,BAR)
            if z<31 or z>47:
                if z%6==0:b(8*d,12,z,GOLD)
                if z%6 in (1,5):b(8*d,12,z,LIP+'[type=top]')
        # Smooth the sloping paddle guards with matching wedges across their width.
        for sign in SIDES:
            for j in range(1,5):
                z=39+sign*(4+j)
                y=18-j
                for x in range(7,15):
                    angle(s,x*d,y,z,WHITE if x==14 else RUST,'slope',0 if sign<0 else 2)
        for z in range(35,44):b(d*14,18,z,COPPER)
        # Twin banded smokestacks and short steam whistles.
        for y in range(19,25):
            collar(s,d*4,y,32,2,IRON if y>=23 else GOLD if y==22 else RUST)
        f(d*2,19,28,d*2,21,28,POST)
        b(d*2,22,28,GOLD)
        b(d*2,23,28,ROD)
        for z in range(18,25):
            b(d*4,23,z,TEAL)
            if z in (18,24):b(d*3,22,z,GREEN)
        b(d*2,24,21,BLACK)
        # Gentle roof pitch over the upper saloon, just aft of the stacks.
        for z in range(37,46):
            for x in (3,4):
                angle(s,d*x,19,z,GREEN,'shallow_'+('toe' if x==4 else 'heel'),1 if d>0 else 3)
    # The sides rise to the glass, clear of the broken gallery below.
    for z in range(37,46):
        for d in SIDES:
            b(d*2,19,z,WHITE if z%4==1 else PANE)
            b(d,19,z,W)
    skylight(s,37,45,20,2,GREEN)
    f(-2,23,16,2,23,16,TEAL)
    for d in SIDES:
        for z in (17,25):
            angle(s,3*d,23,z,GREEN,'corner',quarter(d,z-21))
    for x in (-1,0,1):b(x,24,21,COPPER)


BUILDERS={'tug':tug,'liner':liner,'survey':survey,'cable':cable,'paddle':paddle}
