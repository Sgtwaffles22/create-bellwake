"""Three-funnel passenger liner. Local bow points north, port side faces west."""

IRON = "bellwake:iron_plating"
RUST = "bellwake:rusted_plating"
IVORY = "bellwake:ivory_plating"
GOLD = "bellwake:ochre_plating"
PATINA = "bellwake:verdigris_plating"
RELAY = "bellwake:pressure_relay[indicator=false,lit=false]"
GRATE = "waxed_weathered_copper_grate"
DARK = "polished_blackstone"
EDGE = "polished_blackstone_slab[type=top]"
LIP = "polished_diorite_slab[type=top]"
CHAIN = "chain"
RAIL = "iron_bars"
GLASS = "light_blue_stained_glass_pane"
TEAK = "spruce_planks"
WALNUT = "dark_oak_planks"
SIDES = (-1, 1)
DECKS = (2, 7, 11)
W = "water"
FAN = ("fire_coral_fan", "horn_coral_fan", "brain_coral", "tube_coral_fan", "bubble_coral_fan")
HATCH = "iron_trapdoor[facing=east,half=top]"


def beam(y, z):
    """Waterlines of a fine raked bow, tumblehome and a round counter stern."""
    bow = z - (12,9,7,6,5,5,4,4,3,3,2,1,0,0)[y]
    aft = 108 - z - (12,10,9,7,6,5,4,3,2,1,1,0,0,0)[y]
    if min(bow, aft) < 0:
        return -1
    mid = (5,7,8,9,10,10,10,11,11,11,11,11,11,11)[y]
    stem = sum(bow >= i for i in (2,4,6,8,10,12,14,16,19,23,28))
    transom = (2,4,6,7,8,8,9,9,10,10,10,11)[min(11, aft)]
    return min(mid, stem, transom)


def sheer(z):
    return 13 if z < 8 else 12 if z < 16 or z >= 99 else 11


def hull(s):
    for z in range(109):
        top = sheer(z)
        for y in range(top+1):
            w = beam(y,z)
            # Keep overlapping seams in the sharp curves, and closed ends.
            inner = min(w-1, beam(y,z-1), beam(y,z+1), beam(y-1,z)-1 if y else -1)
            for x in range(-w,w+1):
                if abs(x) > inner or y < 2:
                    metal = IVORY if y == top else IRON
                    if y <= 2 or (y <= 5 and (z//7+x)%6 == 0):
                        metal = RUST
                    if s.rng.random() < (.22 if y < 5 else .055):
                        metal = PATINA if (z//4+x)%3 else RUST
                    if y in (5,9) and z % 3 == 0 and w >= 5 and z < 104 and abs(x)==w:
                        metal = "cyan_stained_glass" if (z+y+x)%3 else "gray_stained_glass"
                    s.set(x,y,z,metal)
                elif y in DECKS or y == top:
                    s.set(x,y,z,WALNUT if z%9==0 or abs(x)==w-1 else TEAK)
                else:
                    s.set(x,y,z,W)
        for d in SIDES:
            w = beam(top,z)
            x = d*w
            if z not in (78,79,92,93,101):
                s.set(x,top+1,z,RAIL)
            if z%8==0:
                s.set(x,top+1,z,IVORY)
                s.set(x,top+2,z,"polished_diorite_slab")
            s.set(x+d,top,z,LIP)
            if z%11 and 12 < z < 104:
                s.set(d*(beam(7,z)+1),7,z,EDGE)
            # A gilt feather motif traces the rising bulwark to the prow.
            for gap, length in ((1,15),(2,10),(3,7),(4,5)):
                y = top-gap
                if z < length and beam(y,z)>=0:
                    s.set(d*beam(y,z),y,z,GOLD)
            if z in (6,11,18,101,104):
                s.set(x-d,top+1,z,"polished_blackstone_wall")
                s.set(x-d,top+2,z,"polished_blackstone_slab")
        if z==108:
            s.fill(-2,13,z,2,13,z,RAIL)
    # Anchor chains hang clear of the flared bow below square hawseholes.
    for d in SIDES:
        x = 7*d
        s.set(6*d,9,16,DARK)
        s.set(x,9,16,DARK)
        s.fill(x,4,16,x,8,16,CHAIN)
        s.set(x,3,16,DARK)
        s.fill(x,5,15,x,5,17,"chain[axis=z]")
        for a, face in ((-1,"north"), (1,"south")):
            s.set(x,3,16+a,"polished_blackstone_stairs[facing="+face+"]")
            s.set(x,4,16+a,"polished_blackstone_slab")
        # Twin shaft bosses and staggered propeller blades below the counter.
        s.fill(4*d,2,95,4*d,2,102,IRON)
        s.set(4*d,2,102,GOLD)
        for a in SIDES:
            for dx,dy in ((1,0),(2,0),(2,1),(0,1),(0,2),(-1,2)):
                s.set(d*(4+dx*a),2+dy*a,102,PATINA)
    s.fill(0,0,96,0,3,103,IRON)
    s.fill(0,1,104,0,4,105,PATINA)


def rigging(s):
    for z,h in ((21,22),(98,19)):
        s.fill(0,12,z,0,h,z,"polished_blackstone_wall")
        s.fill(0,12,z,0,13,z,IRON)
        for y,r in ((16,4),(h-1,2)):
            s.fill(-r,y,z,r,y,z,"chain[axis=x]")
            s.set(0,y,z,GOLD)
            for d in SIDES:
                s.set(d*r,y,z,DARK)
                s.set(d*r,y-1,z,CHAIN)
        for d in SIDES:
            s.fill(d*3,12,z,d*3,13,z,PATINA)
            s.set(d*3,14,z,"polished_blackstone_slab")
        s.set(0,h+1,z,"lightning_rod[facing=up]")
    # Davits are cantilevered above the promenade. One sling hangs empty.
    for d in SIDES:
        for center in (51,63,75,87):
            missing = d < 0 and center==51
            for z in (center-3,center+3):
                if missing and z==48:
                    continue
                s.fill(d*8,16,z,d*8,18,z,"polished_blackstone_wall")
                for x in (8,9,10):
                    s.set(x*d,18,z,IRON if x!=9 else EDGE)
                s.fill(d*10,15 if missing else 16,z,d*10,17,z,CHAIN)
                if missing:
                    s.set(d*10,14,z,RAIL)
            if missing:
                continue
            for a in range(-4,5):
                z = center+a
                s.set(d*10,14,z,WALNUT)
                if abs(a)==4:
                    s.set(d*10,15,z,IVORY)
                else:
                    for edge in (9,11):
                        s.set(edge*d,15,z,IVORY if abs(a)<3 else RUST)
                        s.set(edge*d,14,z,"spruce_stairs[facing="+("west" if (edge==11)==(d>0) else "east")+",half=top]")
                    s.set(d*10,15,z,TEAK if a%2 else W)


def promenade(s):
    # Two open side galleries around the glazed lounge. Chamfer both ends.
    for z in range(22,95):
        w = min(8, 5+(z-22), 5+(94-z))
        s.fill(-w,12,z,w,14,z,W)
        s.fill(-w,15,z,w,15,z,TEAK)
        for d in SIDES:
            x=d*w
            s.fill(x,12,z,x,15,z,IVORY)
            s.set(x+d,15,z,LIP)
            if z%5:
                for y in (13,14):
                    s.set(x,y,z,GLASS if s.rng.random()>.125 else W)
            else:
                s.set(x,13,z,PATINA)
            if z%11 not in (0,1):
                s.set(x,16,z,RAIL)
            if z in (48,49,62,63,79,80,90,91):
                s.fill(x,12,z,x,14,z,W)
    for z in (22,94):
        s.fill(-5,12,z,5,14,z,IVORY)
        s.fill(-4,13,z,4,14,z,GLASS)
        s.fill(-1,12,z,1,14,z,W)
        s.fill(-5,16,z,5,16,z,RAIL)
    # Bridge with a stepped bay of shattered windows and two projecting wings.
    s.fill(-6,16,25,6,18,36,W)
    s.fill(-6,19,25,6,19,36,IVORY)
    for d in SIDES:
        s.fill(6*d,16,25,6*d,18,36,GLASS)
        s.fill(7*d,19,25,7*d,19,36,LIP)
        for z in (25,30,36):
            s.fill(6*d,16,z,6*d,18,z,IVORY)
        s.fill(d*6,16,27,d*6,18,28,W)
        for x in range(7,11):
            s.fill(d*x,15,26,d*x,15,29,IVORY)
            s.fill(d*x,16,27,d*x,16,28,W if x<10 else RAIL)
            for z in (26,29):
                s.set(d*x,16,z,RAIL)
        s.set(d*5,16,27,GOLD)
        s.set(d*5,17,27,"lightning_rod[facing=up]")
        s.set(d*3,19,28,GRATE)
        s.fill(d*4,16,32,d*4,17,35,WALNUT)
        s.fill(d*4,17,33,d*4,17,34,"bookshelf")
    for x in range(-5,6):
        z = 24 if abs(x)<4 else 25
        s.set(x,16,z,IVORY)
        s.fill(x,17,z,x,18,z,GLASS if x not in (-2,-1,0) else W)
        s.set(x,19,z,IVORY)
        s.set(x,19,z-1,LIP)
    s.fill(-5,16,36,5,18,36,IVORY)
    s.fill(-1,16,36,1,18,36,W)
    s.fill(-3,16,27,3,16,27,WALNUT)
    s.set(0,16,27,"chiseled_polished_blackstone")
    s.set(0,17,27,"waxed_copper_trapdoor[facing=south,open=true]")
    s.fill(-1,15,32,1,15,34,W)
    # A pair of open library bays and upholstered seats by the windows.
    for d in SIDES:
        for z in (59,76,90):
            for x in range(2,8):
                s.fill(d*x,12,z,d*x,14,z,"bookshelf" if x in (4,5) else WALNUT)
            for a,face in ((-1,"south"),(1,"north")):
                for x in (4,5,6):
                    s.set(d*x,12,z+a,"crimson_stairs[facing="+face+"]")
                s.set(d*5,12,z+a*2,WALNUT)


def funnels(s):
    # Oval-section stacks step aft at a double seam. The aft cap is split.
    for z0 in (52,68,84):
        for y in range(11,25):
            center = z0 + int(y>=21)
            for dz in range(-3,4):
                w = (3,3,2,1)[abs(dz)]
                for x in range(-w,w+1):
                    state = W
                    if abs(x) >= w or abs(dz)==3 or abs(x)+abs(dz)>=4:
                        if y < 17:
                            state = IRON
                        elif y>=23:
                            state = DARK
                        else:
                            state = RUST if s.rng.random()<.17 else "red_terracotta"
                        if z0==84 and y>=21 and x+dz < y-24:
                            state = W
                    elif abs(x)+abs(dz)==3 and not (z0==84 and y>=21 and x+dz<=y-24):
                        state = DARK if y>=23 else RUST if y>=17 else IRON
                    s.set(x,y,center+dz,state)
        for dz in (-2,4):
            s.fill(-1,20,z0+dz,1,20,z0+dz,RUST)
        # Service walkway, vent cowls and braces at the funnel base.
        for d in SIDES:
            s.fill(d*4,12,z0,d*4,14,z0,PATINA)
            s.set(d*4,13,z0,GRATE)
            for dz in (-1,1):
                s.fill(d*4,16,z0+dz,d*4,17,z0+dz,"polished_blackstone_wall")
                s.set(d*4,18,z0+dz,PATINA)
                s.set(d*5,18,z0+dz,EDGE)
        for x in range(-2,3):
            s.set(x,16,z0-4,"polished_blackstone_slab")


def atrium(s):
    # A triple-height well with gold-capped balcony piers and a compass mosaic.
    for y in (7,11):
        # Keep the outside walkway and the sill below the lounge windows intact.
        s.fill(-7,y,29,3,y,43,W)
        for z in range(29,44):
            s.set(4,y,z,IVORY)
            if not 34<=z<=38:
                s.set(4,y+1,z,RAIL)
        for z in (28,44):
            s.fill(-8,y,z,3,y,z,IVORY)
            s.fill(-8,y+1,z,3,y+1,z,RAIL)
    for z in (24,48):
        s.fill(-8,3,z,8,10,z,WALNUT)
        for y in (3,8):
            for x in (-6,-1,5):
                s.fill(x,y,z,x+1,y+2,z,W)
                s.set(x-1,y+1,z,GOLD)
        for x in (-8,-3,3,8):
            s.fill(x,3,z,x,10,z,IVORY)
            for y in (4,9):
                s.set(x,y,z,PATINA)
    for z in range(25,48):
        for x in range(-7,8):
            tile = "smooth_sandstone" if (x+z)%2 else "polished_diorite"
            if abs(x)+abs(z-36)==7:
                tile = PATINA
            if abs(x)==7 or z in (25,47):
                tile = "chiseled_polished_blackstone"
            s.set(x,2,z,tile)
    for x,z in [(6,z) for z in (28,32,40,44)] + [(x,z) for x in (-6,-3) for z in (28,44)]:
        s.fill(x,3,z,x,14,z,"stripped_birch_log")
        for y in (6,10,14):
            s.set(x,y,z,GOLD)
            for a in SIDES:
                s.set(x,y,z+a,"dark_prismarine_slab[type=top]")
    # Broken internal balconies leave an open shaft above the mosaic.
    for y, spans in ((7, (4,3,1,2,1,0,0,0,2,3,1,2,4,4,5)),
                     (11,(3,2,1,0,0,0,0,0,0,1,0,2,2,4,3))):
        for z, span in enumerate(spans,29):
            if not span:
                s.set(4,y+1,z,RAIL if z not in (34,35,36) else W)
                continue
            s.set(4,y+1,z,W)
            s.fill(4-span,y,z,3,y,z,WALNUT if y==7 else TEAK)
            s.set(4-span,y,z,PATINA if z%3 else IRON)
            if z in (29,30,41,42,43):
                s.set(4-span,y+1,z,RAIL)
    # Severed frames lean inwards on both sides of the gap. The jagged
    # planks stop at the break rather than descending through the hull.
    for z, sign, lengths in ((28,1,(2,4,3,1,2,1)), (44,-1,(4,3,5,2,1,3))):
        for i,n in enumerate(lengths):
            x = i-7
            s.set(x,8,z,W)
            for k in range(1,n+1):
                s.set(x,7,z+k*sign,IRON if i in (1,4) else WALNUT)
            s.set(x,7,z+n*sign,PATINA if i%2 else RUST)
            if i in (1,4):
                s.set(x,6,z+n*sign,CHAIN)
    # Detached trim has fallen onto the mosaic. Leave the compass visible.
    for x,z in ((-6,32),(-5,32),(-5,33),(-4,41),(-3,41),(-6,40)):
        s.set(x,3,z,PATINA if (x+z)%2 else RUST)
    for x,z,fan in ((-6,32,"horn_coral_fan"),(-5,33,"brain_coral"),(-3,41,"fire_coral_fan")):
        s.set(x,4,z,fan)
    for x,z in ((-6,34),(-7,33),(-4,32),(-5,39),(-3,40)):
        s.set(x,3,z,"polished_blackstone_slab")
    # Vacant sockets, corroded spokes and chains of a broken tiered chandelier.
    s.fill(-4,13,36,-4,14,36,CHAIN)
    s.fill(-5,12,35,-3,12,37,GRATE)
    s.set(-4,12,36,PATINA)
    for d in SIDES:
        for x,z in ((-4+2*d,36),(-4,36+2*d)):
            s.set(x,12,z,GOLD)
            if x != -6:
                s.set(x,11,z,CHAIN)
                s.set(x,10,z,PATINA)
    s.set(-4,9,38,CHAIN)


def holds(s):
    # Two open loading hatches cut across all decks below the foremast.
    for y in (7,11,12):
        s.fill(-2,y,13,2,y,19,W)
    for d in SIDES:
        s.fill(d*3,8,13,d*3,8,19,RAIL)
        for z in (17,20,22):
            s.fill(d*3,3,z,d*3,4,z,"stripped_spruce_log")
            s.set(d*3,5,z,"spruce_slab")
            s.fill(d*5,8,z,d*5,9,z,"stripped_dark_oak_log")
        s.set(d,6,20,CHAIN)
    s.fill(-2,11,17,2,11,17,IRON)
    s.fill(0,7,17,0,10,17,CHAIN)
    s.set(0,6,17,RAIL)
    s.fill(-1,3,14,1,3,16,"stripped_spruce_log")
    s.set(1,4,15,"stripped_spruce_log")
    # Staggered banks of marine boilers with intake flanges and service aisles.
    for d in SIDES:
        for start in (51,59,67):
            for z in range(start,start+6):
                metal = PATINA if z in (start,start+5) else IRON
                s.fill(d*5,3,z,d*5,5,z,metal)
                for x in (4,6):
                    s.set(d*x,4,z,metal)
                if z in (start,start+5):
                    s.set(d*3,4,z,"chiseled_polished_blackstone")
                    s.set(d*5,4,z,GRATE)
                    s.set(d*5,6,z,PATINA)
                else:
                    s.set(d*5,6,z,"polished_blackstone_slab[type=top]")
        s.fill(d*2,3,51,d*2,3,72,"polished_blackstone_slab")
        s.fill(d*8,4,73,d*8,5,90,PATINA)
        for z in (74,81,88):
            s.fill(d*8,3,z,d*8,6,z,IRON)
            s.set(d*8,4,z,DARK)
            s.set(d*7,6,z,CHAIN)
    s.set(-3,4,56,RELAY)
    s.set(-4,4,56,HATCH)
    # Steel strongroom beneath the centre passage. The only opening is the
    # sealed hatch by the relay. Other salvage can be reached without tools.
    s.fill(-3,3,80,3,7,87,IRON)
    s.fill(-2,3,81,2,6,86,W)
    s.fill(-2,3,81,2,4,81,"stripped_dark_oak_log")
    s.set(0,7,85,HATCH)
    s.set(0,7,84,RELAY)
    s.set(-1,7,84,PATINA)
    for d in SIDES:
        s.fill(d*3,7,80,d*3,7,87,GOLD)
        s.fill(d*2,3,82,d*2,4,84,WALNUT)
        s.fill(d*4,3,95,d*4,5,97,"stripped_spruce_log")
    s.fill(-2,7,93,2,7,96,W)
    s.fill(-2,11,95,2,11,97,W)


def saloon(s):
    # Formal dining room, turquoise inlays and a sunken musicians' dais.
    for z in (53,61,69):
        for d in SIDES:
            s.fill(5*d,8,z-2,5*d,8,z+2,"dark_oak_slab[type=top]")
            s.set(5*d,8,z,"dark_prismarine_slab[type=top]")
            for x,face in ((4,"west" if d>0 else "east"),(6,"east" if d>0 else "west")):
                s.fill(x*d,8,z-1,x*d,8,z+1,"spruce_stairs[facing="+face+"]")
            s.fill(d*8,8,z+3,d*8,10,z+3,IVORY)
            s.set(d*8,9,z+3,GOLD)
    s.fill(-1,7,49,1,7,50,W)
    s.fill(-2,7,69,2,7,72,"crimson_slab")
    # Six sleeping suites with bunks, dressers and writing desks.
    for z in (73,80,87,94):
        s.fill(-9,8,z,9,10,z,WALNUT)
        s.fill(-1,8,z,1,10,z,W)
        if z==94:
            break
        for d in SIDES:
            s.fill(3*d,8,z,3*d,10,z+6,WALNUT)
            s.fill(3*d,8,z+2,3*d,10,z+3,W)
            for x in (8,9):
                s.fill(d*x,8,z+1,d*x,8,z+2,"crimson_slab")
                s.set(d*x,8,z+3,"polished_diorite_slab")
            s.fill(d*4,8,z+1,d*4,9,z+1,"bookshelf")
            s.set(d*2,10,z,PATINA)
            s.set(d*6,8,z+6,"dark_oak_slab[type=top]")
            s.set(d*6,8,z+5,"spruce_stairs[facing=north]")
    for d in SIDES:
        s.fill(d*7,8,95,d*7,8,99,WALNUT)
        s.fill(d*5,8,99,d*5,9,101,"stripped_spruce_log")
    # The middle flue leads into the dining room.
    s.fill(-1,11,67,1,11,69,W)


def waterline(s):
    # A lost plate in the lower row of portholes, just below the rubbing
    # strake. Clear the water outside as well, even when buried in a bank.
    s.fill(-12,5,35,-9,6,37,W)
    # Corrosion follows the seams on the remaining plates. The short chain
    # and encrusted sill stay clear of the entire three-by-two passage.
    for z,y,metal in ((34,6,RUST),(34,5,PATINA),(35,4,RUST),(36,4,PATINA),
                      (37,4,PATINA),(38,5,RUST),(38,6,RUST),(38,7,PATINA)):
        s.set(-beam(y,z),y,z,metal)
    s.fill(-11,5,34,-11,6,34,CHAIN)
    s.set(-11,4,37,"dark_prismarine_slab[type=top]")
    s.set(-11,4,38,PATINA)
    s.set(-11,5,38,"fire_coral_fan")


def damage(s):
    waterline(s)
    # A second puncture leads straight into the engine room.
    for y in range(3,11):
        lo = 61 + abs(y-7)
        hi = 72 - abs(y-7)
        s.fill(8,y,lo,12,y,hi,W)
        for z in (lo-1,hi+1):
            s.set(beam(y,z),y,z,s.rng.choice((RUST,PATINA)))
    # Exposed beams and hanging chains inside the flooded atrium.
    for z,start,anchor in ((32,9,28),(39,8,44)):
        s.fill(-6,11,z,-5,11,z,IRON)
        s.fill(-5,11,min(z,anchor),-5,11,max(z,anchor),IRON)
        s.fill(-6,start,z,-6,10,z,CHAIN)

    for z in (28,43,46):
        s.fill(-6,11,z,-6,14,z,CHAIN)
    # Fallen plates extend from the keel and support coral in uneven clusters.
    for d,centers in ((-1,(18,24,45,50,79,91)),(1,(26,61,71,88))):
        for center in centers:
            for z in range(center-3,center+4):
                width = 12 - s.rng.randint(0,2)
                for dx in range(min(beam(2,z),6),width+1):
                    x=d*dx
                    high = max(1,6-abs(center-z)-abs(dx-10)+s.rng.randint(-1,1))
                    for y in range(1,high+1):
                        if s.get(x,y,z) in (None,W,IRON,RUST):
                            s.set(x,y,z,s.rng.choice((PATINA,"dark_prismarine",RUST,PATINA)))
                    if s.get(x,high+1,z) in (None,W) and s.get(x,high,z) in (RUST,PATINA,"dark_prismarine"):
                        if s.rng.random()<.48:
                            s.set(x,high+1,z,s.rng.choice(FAN))
    for x,y,z in ((-4,12,19),(-9,12,51),(-8,12,62),(4,12,96),(1,8,57),(0,3,29),
                  (-5,3,41),(4,16,57),(-5,16,76),(-3,16,65),(2,16,92)):
        if s.get(x,y,z) in (None,W) and s.get(x,y-1,z) in (TEAK,WALNUT,IRON,IVORY,"smooth_sandstone","polished_diorite"):
            s.set(x,y,z,s.rng.choice(FAN))


def build(s):
    hull(s)
    promenade(s)
    rigging(s)
    funnels(s)
    atrium(s)
    holds(s)
    saloon(s)
    damage(s)
    s.chest(-1,3,18,"cargo","south")
    s.chest(3,16,35,"bridge")
    s.chest(-4,3,76,"engine_room","east")
    s.chest(0,3,82,"purser","south")
    s.chest(6,8,96,"provisions","west")
