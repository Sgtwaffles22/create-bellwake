"""63-block salvage tug. Negative X is port. Negative Z is forward."""
import lines

HULL = 'bellwake:rusted_plating'
PATINA = 'bellwake:verdigris_plating'
IRON = 'bellwake:iron_plating'
YELLOW = 'bellwake:ochre_plating'
WHITE = 'bellwake:ivory_plating'
DARK = 'polished_blackstone'
DECK = 'dark_oak_planks'
RELAY = 'bellwake:pressure_relay[indicator=false,lit=false]'
GRATE = 'waxed_weathered_copper_grate'
GLASS = 'light_blue_stained_glass'
RAIL = 'iron_bars'
HOOK = 'polished_blackstone_stairs'
CHAIN = 'chain'
W = 'water'
SIDES = (-1, 1)
RIM = 'polished_blackstone_slab'
STEEL = 'polished_deepslate_slab[type=top]'


def width(z,y):
    return lines.width('tug',y,z)


def height(z):
    return 10 if z < 10 else 9 if z < 17 or z > 56 else 8


def hull(s):
    b, f, rng = s.set, s.fill, s.rng
    for z in range(63):
        deck = height(z)
        for y in range(deck+1):
            w = width(z,y)
            # Join the adjoining waterlines so there are no diagonal gaps.
            edge = max(0,min(w,width(z-1,y),width(z+1,y),
                             width(z,y-1) if y else w))
            for x in range(-w,w+1):
                if abs(x) >= edge or lines.section('tug',y,z)[abs(x)]:
                    salt = (x//3 + z//6 + y//2) % 5 == 0
                    metal = PATINA if rng.random() < (.23 if salt or y<4 else .035) else HULL
                    if y in (0,3,deck):
                        metal = IRON
                    elif y==6 and z%3==0 and w>=6 and lines.straight('tug',y,z):
                        metal = 'gray_stained_glass' if z%2 else 'cyan_stained_glass'
                    state = metal
                elif y <= 2:
                    state = IRON if y<2 else 'polished_deepslate'
                elif y==deck:
                    state = DECK if z%7 else 'stripped_dark_oak_log[axis=x]'
                else:
                    state = W
                b(x,y,z,state)
        w=width(z,deck)
        for d in SIDES:
            x=d*w
            # Heavy raised bulwark forward and rolled rubbing strip at the waterline.
            b(x,deck+1,z,HULL if z<13 or z>58 else RAIL)
            if z<13 or z>58:
                # Back the curved gunwale and set the cap one plate inboard.
                b(x-d,deck+1,z,HULL)
                b(x-d,deck+2,z,RIM)
            if z in (13,18,35,42,53,57):
                b(x,deck+1,z,IRON)
                b(x,deck+2,z,RIM)
            if lines.straight('tug',deck,z) and z not in (23,24,31,32):
                b(x+d,deck,z,STEEL)
            if z in (16,37,51):
                # Black rubber fenders suspended from short chains.
                fx=x+d
                b(fx,8,z,CHAIN)
                for i,face in ((-1,'south'),(1,'north')):
                    b(fx,6,z+i,DARK)
                    for j,half in ((-1,'top'),(1,'bottom')):
                        b(fx,6+j,z+i,f'{HOOK}[facing={face},half={half}]')
                    b(fx,6+i,z,DARK)
        if z==0:
            b(0,deck+1,z,HULL)
            b(0,deck+2,z,RIM)
        if z==62:
            f(-w,10,z,w,10,z,HULL)
            f(-w+2,11,z,w-2,11,z,RIM)
    # The raised foredeck and afterdeck close against the main deck with
    # stairs across the centre and flush steel shoulders on either side.
    for z,y,face in ((9,10,'north'),(16,9,'north'),(57,9,'south')):
        w=width(z,y)
        f(-w,y-1,z,w,y-1,z,IRON)
        f(-2,y,z,2,y,z,'dark_oak_stairs[facing='+face+']')
    for d in SIDES:
        # Anchor shank and curved flukes just below the hawse pipe.
        x=d*(width(9,9)+1)
        b(d*width(8,9),9,8,IRON)
        b(x-d,9,8,DARK)
        b(x,9,8,DARK)
        f(x,5,8,x,8,8,CHAIN)
        b(x,4,8,DARK)
        for dz,face in ((-1,'north'),(1,'south')):
            b(x,4,8+dz,f'{HOOK}[facing={face}]')
            b(x,5,8+dz,RIM)
        # Two blade propellers and drive shafts underneath the stern.
        f(3*d,2,54,3*d,2,60,IRON)
        b(3*d,2,60,DARK)
        f(2*d,3,60,2*d,4,60,YELLOW)
        b(3*d,3,60,YELLOW)
        b(3*d,1,60,YELLOW)
        b(4*d,1,60,YELLOW)
    f(0,0,58,0,4,61,PATINA)


def lower_deck(s):
    b,f=s.set,s.fill
    # Plate frames, two bulkheads, an overhead service run and a low cargo rail.
    for z in (14,20,26,33,41,47,54):
        f(-7,7,z,7,7,z,IRON)
        for d in SIDES:
            f(7*d,4,z,7*d,7,z,IRON)
            b(6*d,7,z,'polished_deepslate_stairs[half=top,facing='+('west' if d==-1 else 'east')+']')
        if z in (20,41):
            f(-7,3,z,7,7,z,PATINA)
            f(-1,3,z,1,6,z,W)
            f(-1,7,z,1,7,z,GRATE)
            for d in SIDES:
                f(2*d,3,z,2*d,6,z,IRON)
                b(4*d,5,z,'cyan_stained_glass')
    for d in SIDES:
        x=d*4
        f(x,7,13,x,7,53,STEEL)
        for z in (15,21,29,35,40,47,52):
            b(x,7,z,IRON)
            if z in (15,35,47):
                b(x,6,z,CHAIN)
        # Fore hold, cargo tied down on timber skids.
        for z,h in ((13,3),(16,2),(17,1)):
            f(x,3,z,x,2+h,z,'stripped_spruce_log[axis=x]')
            b(x,3+h,z,'dark_oak_slab')
            b(x-d,3,z,'stripped_dark_oak_log[axis=z]')
        f(3*d,8,11,3*d,8,15,IRON)
        f(3*d,9,11,3*d,9,15,GRATE)
    f(-2,9,11,2,9,15,W)
    f(-2,8,11,2,8,15,W)
    f(-1,3,9,1,6,9,IRON)
    f(-1,5,9,1,5,9,GRATE)
    s.chest(-2,3,14,'cargo','east')
    # Two horizontal boilers. Bands clasp the rounded jackets and a pair
    # of pipes rises through the deck under the exhaust trunk.
    for z in (25,33):
        for dz in range(-2,3):
            for dx in range(-2,3):
                for y in range(3,8):
                    if abs(dx)+abs(y-5)>3: continue
                    b(4+dx,y,z+dz,PATINA if abs(dz)==1 else IRON)
        for side in SIDES:
            b(4+2*side,5,z,'cyan_stained_glass')
            b(4,5,z+2*side,'chiseled_polished_blackstone')
        b(1,5,z,'waxed_oxidized_copper_trapdoor[facing=west,open=true]')
        f(4,7,z,4,7,z+1,GRATE)
        for y in (4,6):
            b(2,y,z,GRATE)
    for y in (4,6):
        f(4,y,27,4,y,31,PATINA)
    f(-5,3,36,-3,5,38,IRON)
    f(-5,5,36,-3,5,38,GRATE)
    b(-3,4,36,RELAY)
    b(-3,4,37,'iron_trapdoor[facing=north,half=top]')
    s.chest(-2,3,38,'engine_room','east')
    # Exposed shaft alley aft. Follow the drive shafts to the stern hatch.
    for d in SIDES:
        x=4*d
        f(x,3,42,x,3,55,IRON)
        for z in range(43,56):
            b(x,4,z,'stripped_dark_oak_log[axis=z]' if z%4 else PATINA)
            if z%4==0:
                for t in SIDES:
                    b(x+t,4,z,GRATE)
                b(x,5,z,IRON)
        f(d*3,8,50,d*3,8,54,GRATE)
    f(-2,8,50,2,8,54,W)


def wheelhouse(s):
    b,f=s.set,s.fill
    # A chamfered lower chart room and narrower bridge with wraparound
    # windows. The roof and bridge wings overhang the walls by one block.
    for y0,z0,z1 in ((9,18,32),(13,16,25)):
        high=y0==13
        for z in range(z0,z1+1):
            end=min(z-z0,z1-z)
            w=5-max(0,2-end)
            for x in range(-w,w+1):
                edge=abs(x)==w or end==0
                post=abs(x)==w and (end<=1 or z%5==0)
                if end==0 and x in (-2,2): post=True
                for y in range(y0,y0+3):
                    if not edge: v=W
                    elif y==y0: v=YELLOW if (z+x)%11 else HULL
                    elif post: v=IRON if high else YELLOW
                    elif y==y0+1 or high: v=GLASS
                    else: v=YELLOW
                    b(x,y,z,v)
            for x in range(-w-1,w+2):
                b(x,y0+3,z,YELLOW if abs(x)>w or not end else IRON if high else DECK)
        for z in (z0-1,z1+1):
            f(-3,y0+3,z,3,y0+3,z,YELLOW)
        f(-1,y0,z1,1,y0+2,z1,W)
    for d in SIDES:
        f(5*d,9,24,5*d,11,25,W)
        f(5*d,14,20,5*d,15,21,W)
        # Built-in benches, chart desks and bridge telegraphs.
        f(4*d,9,21,4*d,9,23,'dark_oak_slab')
        b(3*d,9,29,'cartography_table')
        b(3*d,10,29,'horn_coral_fan')
        f(6*d,13,21,6*d,13,30,RAIL)
        f(6*d,17,18,6*d,17,23,RAIL)
        b(3*d,13,18,PATINA)
        b(3*d,14,18,'lightning_rod')
    f(-3,14,16,-2,15,16,W)
    f(-4,10,19,-4,10,20,W)
    f(-2,9,19,2,9,19,'dark_oak_stairs[facing=north,half=top]')
    b(0,9,19,'cartography_table')
    # Open stair, two blocks wide, between lounge and bridge deck.
    for i in range(4):
        if i: f(1,9,26+i,2,8+i,26+i,DECK)
        f(1,12,26+i,2,12,26+i,W)
        f(1,9+i,26+i,2,9+i,26+i,'dark_oak_stairs[facing=south]')
    f(-3,13,31,3,13,31,RAIL)
    f(-2,13,17,2,13,17,'dark_oak_stairs[half=top,facing=north]')
    b(-2,13,17,'cartography_table')
    b(0,14,17,'waxed_copper_trapdoor[open=true,facing=south]')
    b(0,13,20,'dark_oak_stairs[facing=south]')
    s.chest(3,13,22,'bridge','west')
    # Broken radio mast, top rail, angled bridge brows and ventilators.
    f(-3,17,16,3,17,16,RAIL)
    f(-3,17,25,3,17,25,RAIL)
    f(1,17,22,1,20,22,'polished_blackstone_wall')
    f(-2,19,22,3,19,22,'chain[axis=x]')
    b(1,19,22,IRON)
    b(1,21,22,'lightning_rod')
    for x in (-3,3):
        b(x,17,21,PATINA)
        b(x,18,21,RIM)


def fittings(s):
    b,f=s.set,s.fill
    # Chain locker, bollards and a horizontal windlass.
    f(0,11,2,0,11,6,'chain[axis=z]')
    for d in SIDES:
        for x,z in ((2,7),(5,12),(6,45),(4,57)):
            y=height(z)+1
            b(d*x,y,z,DARK)
            b(d*x,y+1,z,RIM)
        b(1*d,11,6,IRON)
        b(1*d,12,6,RIM)
    f(-1,11,6,1,11,6,'stripped_dark_oak_log[axis=x]')
    # Circular stack with a rolled rim, an off-white stripe and a slight rake.
    for y in range(9,22):
        z0=36+int(y>=17)
        shade=IRON if y in (9,10,20,21) else WHITE if y in (15,16) else HULL
        for x in range(-3,4):
            for dz in range(-3,4):
                r=x*x+dz*dz
                if r<=12:
                    b(x,y,z0+dz,W if r<=4 else shade)
    for d in SIDES:
        x=d*4
        f(x,9,35,x,13,35,PATINA)
        f(x,13,35,x,13,39,PATINA)
        f(x,9,39,x,12,39,IRON)
        b(x,11,39,GRATE)
        # Fairlead rollers and winch drums on deck.
        f(d*5,9,42,d*5,9,49,'stripped_dark_oak_log[axis=z]')
        for z in (42,45,49):
            b(d*5,9,z,IRON)
            b(d*5,10,z,GRATE)
    # Stern crane turntable and support mast.
    f(-3,9,42,3,10,46,IRON)
    f(-2,11,43,2,11,45,PATINA)
    for d in SIDES:
        f(2*d,11,43,2*d,15,43,IRON)
        f(2*d,12,44,2*d,14,44,YELLOW)
        b(3*d,10,44,GRATE)
    f(-2,16,43,2,16,43,PATINA)
    f(0,16,43,0,19,43,IRON)
    f(0,20,44,0,20,58,'chain[axis=z]')
    b(0,20,43,PATINA)
    crane(s)


def crane(s):
    from profiles import Panel
    # Two matching side trusses with open triangular bays. The cross
    # pins bridge the gap between the two cheeks at the actual nodes.
    web = Panel()
    def node(i, upper):
        return 45.5+2*i,11.55+i+2*upper
    for h,metal in enumerate(('iron','verdigris')):
        web.beam(metal,node(0,h),node(7,h),.56,.15,.85)
    for i in range(7):
        web.beam('brass',node(i,i%2),node(i+1,1-i%2),.27,.33,.67)
    for i in (0,7):
        web.beam('iron',node(i,0),node(i,1),.52,.19,.81)
    for i in range(8):
        for h in (0,1):
            if h!=i%2 and i not in (0,7):
                continue
            z,y=node(i,h)
            web.disk('ochre',z,y,.38,0,.94)
            web.disk('black',z,y,.18,.94,.99,8)
    web.beam('black',(45.5,11),(45.5,11.55),.88,.10,.90)
    web.disk('black',59.5,19.55,.85,0,.88)
    web.disk('ochre',59.5,19.55,.61,.88,.96)
    web.disk('iron',59.5,19.55,.31,.96,1)
    for side in SIDES:
        web.install(s,'crane',lambda z,y:(side,y,z),side)
    pins=Panel()
    for i in range(7):
        z,y=node(i,i%2)
        pins.disk('iron',z,y,.22,0,1,8)
    pins.disk('black',59.5,19.55,.96,0,1)
    # Include both line ends in the sheave cells so neither can
    # replace part of the wheel when the template is written.
    pins.beam('black',(59,20.5),(59.5,20.5),.21,.39,.61)
    pins.beam('black',(59.5,18),(59.5,18.7),.2,.4,.6)
    pins.install(s,'crane',lambda z,y:(0,y,z),1)
    s.fill(0,16,59,0,17,59,CHAIN)
    grab=Panel()
    grab.beam('black',(.5,14.85),(.5,16),.2,.4,.6)
    grab.disk('verdigris',.5,14.48,.5,.15,.85)
    grab.disk('ochre',.5,14.48,.29,.09,.91)
    grab.disk('black',.5,14.48,.14,.04,.96,8)
    for side in SIDES:
        points=[(.5+side*u,v) for u,v in ((0,14.48),(.87,13.85),(1.15,13.12),(.83,12.53))]
        for j,(a,b) in enumerate(zip(points,points[1:])):
            grab.beam('iron' if j==0 else 'black',a,b,.31,.24+j*.02+side*.005,.76-j*.02-side*.005)
            grab.disk('iron',*b,.2,.22,.78,8)
        grab.disk('ochre',*points[1],.135,.18,.82,8)
        grab.beam('iron',points[-1],(.5+side*.15,12.24),.19,.33,.67)
    grab.install(s,'crane',lambda x,y:(x,y,59))


def breach(s):
    b,f,rng=s.set,s.fill,s.rng
    # A sloping gouge tears through the gunwale and two frames. Broken
    # ribs, trailing chains and colonies mark the two lips of the tear.
    for y in range(3,11):
        half={3:4,4:6,5:7,6:6,7:5,8:4,9:4,10:3}[y]
        mid=26+(y-4)//2
        lo,hi=mid-half+rng.randrange(-1,2),mid+half+rng.randrange(-1,2)
        f(-9,y,lo,-6,y,hi,W)
        for z in (lo-1,hi+1):
            if s.get(-8,y,z) not in (None,W): b(-8,y,z,PATINA)
    for z in (22,33):
        b(-5,8,z,IRON)
        b(-5,7,z,CHAIN)
        b(-5,6,z,CHAIN)
    for z in range(24,31):
        f(-8,2,z,-6,2,z,PATINA)
        if z in (25,29,30):
            b(-8,3,z,HULL)
    for x,z in ((-8,24),(-7,25),(-6,26),(-8,27),(-6,30),(-7,30),(6,22),(6,39),
                (5,51),(-4,54),(-4,11),(5,36),(-6,41),(4,48),(-3,5),(3,15)):
        y=3 if x<0 and 24<=z<=30 else height(z)+1
        c=rng.choice(['fire','horn','brain','tube'])
        b(x,y-1,z,c+'_coral_block')
        b(x,y,z,c+'_coral')
        if s.get(x,y,z+1) in (None,W) and s.get(x,y-1,z+1) not in (None,W):
            b(x,y,z+1,'horn_coral_fan')
    for x,face in ((-9,'west'),(9,'east')):
        for z in (17,19,20,21,26,28,34,36,40,41,42,45,48,54):
            y=rng.choice([4,5,6,7])
            if s.get(x,y,z) is None and s.get(x-(1 if x>0 else -1),y,z) in (IRON,HULL,PATINA):
                b(x,y,z,rng.choice(['fire','horn','tube'])+'_coral_wall_fan[facing='+face+']')


def build(s):
    hull(s)
    lower_deck(s)
    wheelhouse(s)
    fittings(s)
    breach(s)
