"""Bell Station clockworks. Positions share the original unrotated city datum."""
from city import BLUE, GLASS, plate
from yard import WHITE, IRON, W, SIDES

BRASS='create:brass_casing'
COPPER='create:copper_casing'
FRAME='create:andesite_casing'
BARS='create:brass_bars[north=true,south=true,waterlogged=true]'
CLOCK='create:cuckoo_clock[facing=south]'


def shaft(s,x,y,z,axis,case=False):
    kind='brass_encased_shaft' if case else 'shaft'
    s.set(x,y,z,f'create:{kind}[axis={axis}'+(']' if case else ',waterlogged=true]'))


def drive(s):
    # Both toggle latches begin with their brakes applied. A rising edge
    # from the existing Repair Fork relay releases the corresponding clutch.
    s.set(65,4,-4,BRASS)
    s.set(65,5,-4,'create:powered_toggle_latch[facing=north,powering=true,powered=false]')
    s.set(65,6,-4,BLUE)
    # Submerged mill race. Magma draws water down on the south side.
    # A 2:1 gear pair brings the shared wheel axle up to the pump speed.
    shaft(s,66,5,-3,'x')
    s.set(67,5,-3,'create:cogwheel[axis=x,waterlogged=true]')
    s.set(67,6,-2,'create:large_cogwheel[axis=x,waterlogged=true]')
    for x in range(68,71):
        s.set(x,5,-3,FRAME)
        s.set(x,6,-2,'create:water_wheel[facing=west]')
        s.set(x,5,-1,'magma_block')
        s.set(x,6,-1,'bubble_column[drag=true]')
        s.set(x,7,-1,BLUE)
    s.set(65,5,-3,'create:clutch[axis=x,powered=true]')
    s.set(64,5,-3,'create:cogwheel[axis=x,waterlogged=true]')
    s.set(63,5,-3,'create:gearbox[axis=y]')
    s.set(63,5,-2,'create:gearbox[axis=x]')
    s.set(63,4,-2,'create:cogwheel[axis=y,waterlogged=true]')
    s.set(63,3,-2,'create:gearbox[axis=x]')
    shaft(s,63,3,-1,'z')
    s.set(63,3,0,'create:gearbox[axis=y]')
    # Glass inspection well and first lift pump.
    s.set(62,2,-2,W)
    s.set(62,3,-2,'create:encased_fluid_pipe[up=true,down=true,east=false,west=false,north=false,south=false]')
    s.set(62,4,-2,'create:mechanical_pump[facing=up,waterlogged=true]')
    s.set(62,5,-2,'create:fluid_tank[top=false,bottom=true]')
    s.set(62,6,-2,'create:fluid_tank[top=true,bottom=false]')
    for x in (61,62,63):
        s.set(x,5,-1,BLUE)
    # Twin drive and return lines under the west tube. Inspection slits
    # show real kinetic parts. Keep the concourse mosaic intact.
    for x in range(-69,63):
        shaft(s,x,3,0,'x',x%5==0)
        if x<-5:shaft(s,x,3,1,'x',x%5==0)
        if 25<=abs(x)<=41:
            s.fill(x,2,-1,x,2,2,FRAME if x%5==0 else IRON)
            for z in (-1,2):s.set(x,3,z,COPPER if x%5==0 else GLASS)
            for z in (0,1):s.set(x,4,z,BLUE)
            if x%5:s.set(x,5,1,BLUE)
    s.set(-70,3,0,'create:gearbox[axis=y]')
    for z in range(-14,0):shaft(s,-70,3,z,'z')
    s.set(-70,3,-15,'create:gearbox[axis=x]')
    for y in range(4,15):shaft(s,-70,y,-15,'y',y in (5,6,11))
    s.set(-70,12,-15,'create:clutch[axis=y,powered=true]')
    s.set(-70,11,-14,BRASS)
    s.set(-70,12,-14,'create:powered_toggle_latch[facing=south,powering=true,powered=false]')
    s.set(-70,13,-14,BLUE)
    s.set(-70,13,-15,'create:cogwheel[axis=y,waterlogged=true]')
    # The open pipe can take exactly one source. The only entrance to
    # this breathing niche is from below, so the ocean cannot refill it.
    for i,j in ((0,-1),(0,1),(-1,0)):
        s.set(-71+i,11,-15+j,GLASS)
    s.set(-71,11,-15,W)
    s.set(-71,12,-15,'create:encased_fluid_pipe[up=true,down=true,east=false,west=false,north=false,south=false]')
    s.set(-71,13,-15,'create:mechanical_pump[facing=up,waterlogged=true]')
    s.set(-71,14,-15,'create:fluid_tank[bottom=true,top=true]')
    s.set(-70,15,-15,'create:gearbox[axis=x]')
    for z in range(-14,1):shaft(s,-70,15,z,'z',z%4==0)
    s.set(-70,15,1,'create:gearbox[axis=x]')
    for y in range(4,15):shaft(s,-70,y,1,'y',y%4==0 or y==5)
    s.set(-70,3,1,'create:gearbox[axis=z]')
    s.set(-5,3,1,'create:gearbox[axis=z]')
    for y in range(4,34):shaft(s,-5,y,1,'y',y%5==0 or y in (11,13,14,27,28))
    s.set(-5,34,1,'create:gearbox[axis=x]')
    for z in range(2,9):shaft(s,-5,34,z,'z',z in (3,6))
    s.set(-5,34,9,CLOCK)


def archive(s):
    # Vault walls close the former hollow tower off from the lift.
    for y in range(30,39):
        plate(s,0,6,4,4,y,BRASS if y in (30,38) else FRAME,1,30<y<38)
    s.fill(-3,31,3,3,37,9,W)
    for d in SIDES:
        for z in (4,6,8):
            s.fill(d*3,31,z,d*3,35,z,COPPER)
            for y in (31,32,34):
                s.set(d*3,y,z,'create:item_vault[axis=x,large=false]')
        for y in (31,36):
            s.fill(d*2,y,3,d*2,y,8,'create:brass_encased_shaft[axis=z]')
    s.fill(-1,31,4,1,31,4,BRASS)
    s.set(0,32,4,'chest[facing=south,type=single]')
    s.loot[0,32,4]='bellwake:chests/clock_vault'
    s.set(0,35,3,'create:desk_bell[facing=south,waterlogged=true]')
    for x in (-1,1):
        s.set(x,32,4,'create:rose_quartz_lamp[powering=true]')
    # The shaft from the lower station surfaces above the northern line.
    s.fill(-2,28,-5,2,33,-3,W)
    for d in SIDES:
        for z in range(-4,12):
            for x in (6,7):
                s.set(x*d,30,z,BRASS if z%4==0 else FRAME)
            if z%4==0:s.set(d*7,31,z,COPPER)
        s.fill(min(d*6,d*7),31,9,max(d*6,d*7),33,11,W)
    s.fill(-7,30,-7,7,30,-6,BRASS)
    # Open-air landing south of the clock. Preserve the existing dial.
    for z in range(12,19):
        for x in range(-7,8):
            if abs(x)+z>23:continue
            s.set(x,30,z,BRASS if z in (12,18) or abs(x)==7 else BLUE if x%2 else FRAME)
    for d in SIDES:
        s.fill(7*d,31,12,7*d,31,16,BARS)
        s.set(6*d,31,17,COPPER)
    # The studs duplicate the caretaker's window markings. The order of
    # these three desks is deliberately different from the order upstairs.
    for x,n in ((-4,2),(0,3),(4,1)):
        for j in range(n):
            s.set(x+j-1,30,17,WHITE)
        s.set(x,31,16,f'bellwake:chime_register[note={n},lit=false,powered=false]')
        s.set(x,32,16,'create:desk_bell[facing=up,waterlogged=true]')
    s.fill(-1,31,9,1,33,13,W)
    # Same-axis chassis form a three-wide leaf. The valve drives exactly
    # a quarter-turn around the left jamb without attaching the stonework.
    s.fill(-1,31,12,1,33,12,'create:linear_chassis[axis=y,sticky_top=false,sticky_bottom=false]')
    s.set(-1,34,12,'create:mechanical_bearing[facing=down]')
    s.set(-1,35,12,'create:copper_valve_handle[facing=up,waterlogged=true]')
    for x,y,z in ((-2,35,12),(0,35,12),(-1,36,12),(-1,35,13),(-1,35,11)):
        s.set(x,y,z,BRASS)
    s.fill(-5,34,10,-5,34,13,W)


def build(s):
    archive(s)
    drive(s)
    return s
