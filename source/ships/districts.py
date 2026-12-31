"""Optional district commissions. All coordinates relative to Bell Station.
Keep the four desk layouts in sync with ClaimDesk.java.
"""
from cabins import fit, pair
from city import BLUE, GLASS, RELAY, RIB, TILE
from yard import GOLD, GREEN, WHITE, RUST, SEA, GRATE, W, WOOD, TEAK, SIDES
from vault import BRASS, COPPER, FRAME

BELL='create:desk_bell[facing=up,waterlogged=true]'
BOLT='create:linear_chassis[axis=y,sticky_top=false,sticky_bottom=false]'
LIGHT='create:rose_quartz_lamp[powering=true]'
PRIZES=('fare_box','governor','nursery','recital')


def bell(s,x,y,z,role):
    s.set(x,y,z,f'bellwake:claim_desk[role={role},step=0,lit=false,powered=false]')
    s.set(x,y+1,z,BELL)


def claim(s,x,y,z,role):
    bell(s,x,y,z,role)
    s.set(x+1,y,z,COPPER)
    s.set(x+2,y,z,'chest[facing=south,type=single]')
    s.loot[x+2,y,z]='bellwake:chests/'+PRIZES[role]
    s.set(x+3,y,z,FRAME)
    s.fill(x+2,y+1,z,x+3,y+1,z,BOLT)
    for d in SIDES:s.set(x+3,y+1,z+d,W)
    s.set(x+3,y+2,z,'create:mechanical_bearing[facing=down]')
    s.set(x+3,y+3,z,'create:copper_valve_handle[facing=up,waterlogged=true]')
    for dx,dz in ((2,0),(4,0),(3,-1),(3,1)):
        s.set(x+dx,y+3,z+dz,BRASS)
    s.set(x+3,y+4,z,LIGHT)


def fares(s):
    claim(s,16,15,-5,0)
    for x,n,color in ((14,2,RUST),(16,4,GOLD),(18,1,GREEN)):
        # Analog levers wash away in flowing water. Fit them in downward-open
        # glass recesses so they remain reachable from the flooded counter.
        s.set(x,14,0,color)
        s.set(x,18,0,'create:analog_lever[face=ceiling,facing=south]')
        for z in (-1,1):s.set(x,18,z,BLUE)
        for d in SIDES:s.set(x+d,18,0,BRASS)
        s.set(x,19,0,color)
        for i in range(1,5):
            s.set(x,14,i,WHITE if i<=n else TILE)
        s.set(x,14,5,color)


def governor(s):
    # The three gearshifts are in series. A reversal also changes all later outputs.
    claim(s,59,6,11,1)
    s.fill(49,6,11,58,6,11,FRAME)
    s.set(50,7,11,'create:water_wheel[facing=east]')
    s.set(50,6,12,'magma_block')
    s.set(50,7,12,'bubble_column[drag=true]')
    s.set(50,8,12,BLUE)
    for x,color in ((51,RUST),(54,RUST),(57,GREEN)):
        s.set(x,7,11,'create:gearshift[axis=x,powered=false]')
        s.set(x,8,11,RELAY)
        s.set(x+1,7,11,'create:cogwheel[axis=x,waterlogged=true]')
        s.set(x+1,6,11,color)
        if x<57:s.set(x+2,7,11,'create:shaft[axis=x,waterlogged=true]')


def nursery(s):
    # One isolated source. The first hand pump feeds the sight tank.
    # A second pump moves its contents on to the nursery tank.
    claim(s,-61,6,10,2)
    s.fill(-70,6,10,-62,6,10,COPPER)
    for x,y,z in ((-70,7,10),(-69,7,9),(-69,7,11),(-69,8,10)):s.set(x,y,z,BLUE)
    s.fill(-69,6,9,-69,6,11,COPPER)
    s.set(-69,7,10,W)
    for x in (-67,-64):
        s.set(x-1,7,10,'create:encased_fluid_pipe[east=true,west=true,up=false,down=false,north=false,south=false]')
        s.set(x,7,10,'create:mechanical_pump[facing=east,waterlogged=true]')
        s.set(x+1,7,10,'create:fluid_tank[bottom=true,top=true]')
        s.set(x,8,10,'create:cogwheel[axis=x,waterlogged=true]')
        s.set(x-1,8,10,'create:hand_crank[facing=west,waterlogged=true]')


def recital(s):
    claim(s,24,6,-69,3)
    colors=('blue_wool','red_wool','yellow_wool')
    for i,color in enumerate(colors):
        x=20+i*2
        bell(s,x,6,-67,4+i)
        for z in (-66,-65):s.set(x,5,z,color)
        s.set(x,5,-67,color)
        sign(s,x,6,-66,'south','','I'*(i+1))
    for i,n in enumerate((0,2,1,2,0)):
        s.set(18+i,8,-70,colors[n])
        sign(s,18+i,8,-69,'south','','I'*(n+1))
    s.fill(18,7,-70,22,7,-70,WOOD)
    s.fill(18,9,-70,22,9,-70,BRASS)
    for x in (17,23):s.fill(x,6,-70,x,9,-70,RIB)


def sign(s,x,y,z,facing,*lines):
    import json
    assert len(lines)<=4 and all(len(line)<=16 for line in lines),lines
    s.set(x,y,z,'birch_wall_sign[facing='+facing+',waterlogged=true]')
    s.signs[x,y,z]=[json.dumps({'text':line}) for line in (*lines,*(['']*(4-len(lines))))]


def pendant(s,x,y,z,length=1):
    # y is the underside of the slab or the beam carrying the light.
    s.fill(x,y-length,z,x,y-1,z,'chain[axis=y]')
    s.set(x,y-length-1,z,'lantern[hanging=true,waterlogged=true]')


def counter(s,x,y,z,items,wood=WOOD):
    for i,item in enumerate(items):
        s.set(x+i,y,z,wood)
        if item:fit(s,x+i,y+1,z,item,2)


def galleries(s):
    # Departure hall. The two existing ceiling hatches lead to different shops.
    for d,name in ((-1,'BLUE CUP'),(1,'FARE OFFICE')):
        x=17*d
        for z in (3,5):
            s.fill(x-d,6,z,x-d,10,z,BRASS)
            s.set(x-d,8,z,LIGHT)
        s.fill(x,10,2,x,10,6,W)
        s.fill(x-1,5,3,x+1,5,5,SEA if d<0 else GOLD)
        sign(s,x-2*d,9,5,'east' if d<0 else 'west',name,'UP','through','the ceiling')
        for a in (7,14):
            s.fill(d*a,10,3,d*a,10,9,FRAME)
            for z in (4,8):pendant(s,d*a,10,z)
        # Lost luggage racks behind the ticket windows.
        for z in (-14,-13):
            for a in range(6,17):
                for y in (6,8):
                    s.set(d*a,y,z,'create:item_vault[axis=z,large=false]' if a%4 else BRASS)
                if z==-14 or a%4==0:s.fill(d*a,7,z,d*a,9,z,TEAK)
                elif a%3:fit(s,d*a,7,z,'archive' if a%2 else 'toolbox',2)
        for a in (9,13):pendant(s,d*a,11,-9)
        sign(s,5*d,8,-5,'south',name,'upper gallery','by the seats')
        for z in (-8,0,8):
            s.fill(16*d-4,20,z,16*d+4,20,z,TEAK)
            for a in (13,19):pendant(s,d*a,20,z)
    # Numbered punch lanes under a striped awning.
    for x in range(13,20):
        if x%2:s.fill(x,19,-1,x,19,0,RUST)
        if x%2:
            s.fill(x,15,0,x,18,0,BRASS)
            if x!=17:s.set(x,15,4,'create:brass_casing')
    sign(s,15,17,1,'south','FARE OFFICE','Count ivory','Look up','Ring to check')
    counter(s,13,15,-7,['archive','vice','receiver','archive','panel'])
    counter(s,13,15,9,['chart','receiver','toolbox'])
    for i in (13,15,19):fit(s,i,15,7,'chair',2)
    # Café. Alternating enamel tiles, service well, four booths and a piano.
    for x in range(-20,-11):
        for z in range(-8,9):
            if x!=-17 or not 3<=z<=5:s.set(x,14,z,'create:cut_asurine_bricks' if (x+z)%2 else WHITE)
    counter(s,-19,15,-8,['archive','dinner','sample','vice','dinner','archive','receiver'])
    for x in (-19,-16,-13):
        s.fill(x,15,-9,x,18,-9,BRASS)
        s.set(x,17,-9,LIGHT)
    for x in (-19,-14):
        for z in (-4,0):pair(s,x,15,z,'settee','dinner')
    for x in (-19,-18,-17):fit(s,x,15,8,'keys',0)
    fit(s,-18,15,7,'bench',2)
    sign(s,-16,16,-8,'south','BLUE CUP','Night shift','tea and pie','two punches')
    # A suspended map with the same color key as the three floor lines.
    for x in range(-4,5):
        s.set(x,10,-11,BRASS)
        if x in (-3,0,3):
            s.set(x,10,-11,SEA if x<0 else WHITE if x==0 else GOLD)
            sign(s,x,10,-10,'south','Glasshouse' if x<0 else 'High Tide' if x==0 else 'Pump Works',
                 'WEST' if x<0 else 'NORTH' if x==0 else 'EAST')


def machine_shop(s):
    # The test bed sits below an inspection catwalk with a stepped access gap.
    # Draw the target colors twice so they read from the floor and the gallery.
    for x in range(49,61):
        s.set(x,10,11,FRAME if x%3 else COPPER)
        for z in (10,12):s.set(x,10,z,GRATE)
        if x<58:
            s.set(x,11,10,'create:brass_bars[east=true,west=true,waterlogged=true]')
    for x in (49,60):
        s.fill(x,6,12,x,16,12,BRASS)
        s.set(x,9,12,LIGHT)
        s.set(x,11,12,LIGHT)
    for x,color in ((52,RUST),(55,RUST),(58,GREEN)):
        s.set(x,9,11,color)
        sign(s,x,9,10,'north','REVERSE' if color==RUST else 'FORWARD','-' if color==RUST else '+')
    s.set(55,10,12,FRAME)
    sign(s,55,10,13,'south','REVERSING BED','Fork a relay','to flip the','rest in line')
    sign(s,59,6,12,'south','Ring to check','shaft speeds')
    sign(s,59,6,10,'north','REPAIR FORK','Flip a shaft','and all that','follow it')
    # Distinct feed and return mains overhead with copper elbow blocks.
    for z in (-11,10):
        for x in range(49,80):
            s.set(x,15,z,COPPER if x%5==0 else
                  'create:encased_fluid_pipe[east=true,west=true,north=false,south=false,up=false,down=false]')
            if x%5==0:
                s.set(x,16,z,FRAME)
                pendant(s,x,15,z)
        for x in (49,79):
            s.fill(x,6,z,x,14,z,'create:encased_fluid_pipe[up=true,down=true,east=false,west=false,north=false,south=false]')
            for y in (7,12,14):s.set(x,y,z,COPPER)
    # Clean tool crib and a dismantled rotor on the opposite side of the shop.
    counter(s,68,6,11,['vice','toolbox','bobbin','panel','chart','toolbox','vice'],FRAME)
    for x in (68,71,74):
        s.fill(x,6,12,x,9,12,BRASS)
        s.set(x,9,12,LIGHT)
        s.set(x,8,12,'create:cogwheel[axis=z,waterlogged=true]')
    for i in (0,1,2):
        s.fill(79,6,-7+i*2,80,8,-7+i*2,'create:item_vault[axis=x,large=false]')
        fit(s,78,6,-7+i*2,'bobbin')
    counter(s,51,6,-12,['receiver','panel','toolbox','sounder','vice','panel'],COPPER)
    s.fill(51,8,-12,56,8,-12,RIB)
    sign(s,54,8,-11,'south','IONA','meter repair')
    for x in (51,54,56):fit(s,x,6,-10,'chair')
    # A work lamp identifies the switchboard across from the main well.
    s.set(62,9,-7,LIGHT)
    sign(s,63,9,-6,'south','MAIN LIFT','Fork the relay','by the hatch')


def potting_shed(s):
    # Twin glazed propagation racks frame the southern side of the orchard.
    for x,z in ((-77,1),(-54,-7)):
        for i in range(5):
            a=x+i
            s.set(a,6,z,'create:cut_veridium_bricks')
            if i in (0,4):
                s.fill(a,7,z,a,9,z,TEAK)
                s.set(a,9,z,LIGHT)
            else:
                s.set(a,7,z,'moss_block')
                s.set(a,8,z,('tube','fire','horn')[i-1]+'_coral_fan')
                s.set(a,9,z,BLUE)
            s.set(a,10,z,SEA)
        for i,k in enumerate(('sample','toolbox','archive')):
            s.set(x+i+1,6,z+2,WOOD)
            fit(s,x+i+1,7,z+2,k,2)
    # Intake well, copper counter and a short glass canopy in the broken dome.
    for x in (-71,-62):
        s.fill(x,6,10,x,11,10,TEAK)
        s.set(x,9,10,LIGHT)
    for x in range(-71,-61):
        for z in range(9,12):
            s.set(x,11,z,BRASS if z==10 or x%3==0 else GLASS)
    for x in (-68,-65):pendant(s,x,11,11)
    sign(s,-71,8,9,'north','INTAKE','One bucket','Hold crank','to draw')
    sign(s,-62,8,9,'north','NURSERY','Move it all','into this','end tank')
    sign(s,-61,6,9,'north','Ring to read','both tanks')
    for x in range(-66,-61):
        s.set(x,5,7,WHITE if x in (-66,-63) else SEA)
    # Open-backed field desk on the eastern branch of the path.
    counter(s,-59,6,-11,['sample','archive','chart','sample'],TEAK)
    for x in (-59,-56):fit(s,x,6,-10,'bench')
    s.set(-58,6,-12,BRASS)
    s.set(-58,7,-12,LIGHT)


def school(s):
    # Night school on the ground floor. The first five wool squares are
    # directly over the keyboard. Each chime has a matching carpet runner.
    for x in range(18,23):fit(s,x,6,-70,'keys',2)
    sign(s,17,8,-69,'south','NIGHT SCHOOL','Read the wool','left to right','Play five')
    sign(s,23,8,-69,'south','Match floor','to wall','Wait for each','bell to rise')
    for x in (18,21,25,27):
        pendant(s,x,10,-64)
    for x in (18,19,21,22,24,25,27,28):
        fit(s,x,6,-63,'bench')
    for x in (28,29):
        s.fill(x,6,-68,x,8,-68,WOOD)
        for y in (6,7,8):fit(s,x,y,-67,'archive',2)
    s.set(27,6,-66,'jukebox')
    fit(s,28,6,-65,'chair',3)
    # Boxes left by the music school opposite the lift.
    for x in (18,19,21,22,23):
        s.set(x,6,-55,TEAK)
        fit(s,x,7,-55,'bobbin' if x%2 else 'toolbox')
    s.fill(18,8,-55,23,8,-55,BRASS)
    s.set(21,8,-55,LIGHT)
    sign(s,21,8,-56,'north','NIGHT SCHOOL','across the','main hall')


def post_office(s):
    # A postal counter in the caretaker's tower with sorting drawers and
    # clock faces for each departure. The stair core passes behind the desk.
    for x in range(-30,-15):
        if x in (-30,-26,-20,-16):
            s.fill(x,6,-56,x,9,-56,BRASS)
            s.set(x,8,-56,LIGHT)
        elif x not in (-24,-23):
            s.set(x,6,-56,WOOD)
            fit(s,x,7,-56,('archive','receiver','sample')[x%3])
        s.set(x,9,-56,TEAK)
    sign(s,-23,9,-57,'north','POST OFFICE','Caretaker','four floors up')
    for x in (-28,-23,-18):
        s.set(x,8,-52,'create:cuckoo_clock[facing=north]')
        s.fill(x-1,6,-52,x+1,7,-52,'create:item_vault[axis=z,large=false]')
        fit(s,x,6,-54,'chair',2)
        pendant(s,x,10,-58)
    for x in (-29,-27,-19,-17):
        for y in (6,7,8):
            fit(s,x,y,-69,'archive',2)
        fit(s,x,6,-66,'bobbin')


def flats_rooms(s):
    school(s)
    post_office(s)
    # A different trade on each occupied floor. Keep clear of both
    # bridge landings, the caretaker's shutters and the lift openings.
    trades=(('CARTOGRAPHER','chart','receiver','archive','blue_wool'),
            ('CLOCKMAKER','vice','keys','toolbox','yellow_wool'),
            ('GARDENER','sample','sample','archive','green_wool'),
            ('FITTER','vice','bobbin','toolbox','red_wool'),
            ('TICKET CLERK','receiver','panel','archive','cyan_wool'))
    for x,stop in ((-23,35),(23,30)):
        for level,y in enumerate(range(10,stop,5)):
            for d in SIDES:
                trade,first,second,last,cloth=trades[(level+2*(d>0)+(x>0))%len(trades)]
                a=x+5*d
                s.fill(a-1,y+1,-66,a-1,y+1,-64,cloth)
                s.set(a,y+1,-67,BRASS)
                s.set(a,y+2,-67,LIGHT)
                # Narrow food prep alcove on the window side.
                for j,key in enumerate((first,second,last)):
                    z=-65+j
                    s.set(a+2*d,y+1,z,TEAK)
                    fit(s,a+2*d,y+2,z,key,1 if d<0 else 3)
                    s.set(a+2*d,y+3,z,COPPER if j==1 else 'create:cut_veridium_bricks')
                s.set(a+2*d,y+1,-59,FRAME)
                s.set(a+2*d,y+2,-59,'create:fluid_tank[bottom=true,top=true]')
                s.set(a+2*d,y+3,-59,COPPER)
                # Door plates face into the central hallway.
                sign(s,x+d,y+2,-62,'east' if d<0 else 'west',str(y//5)+('A' if d<0 else 'B'),trade)
                s.set(x+2*d,y+3,-62,BRASS)
                s.set(x+2*d,y+4,-62,LIGHT)
            # The high landing in the east tower has a split roof.
            if y+5<=stop:pendant(s,x,y+5,-57)
    # Drying frames around the central laundry. The lift stays open.
    for d in SIDES:
        x=6*d
        s.fill(x,9,-69,x,9,-64,COPPER)
        for j,col in enumerate(('white','blue','yellow')):
            s.set(x,8,-69+j,col+'_wool')
        for z in (-58,-55):s.set(7*d,7,z,LIGHT)


def south(s):
    galleries(s)
    fares(s)
    governor(s)
    machine_shop(s)


def north(s):
    nursery(s)
    recital(s)
    potting_shed(s)
    flats_rooms(s)
