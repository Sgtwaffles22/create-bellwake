"""Tide Line parcel service. Keep the overlay off the train, stations and track.
Local i runs toward the tail. j runs away from the car, starting at its axle."""
from cabins import fit
from city import BLUE, GLASS, RELAY, TILE
from districts import BELL, BOLT, LIGHT, sign
from railway import STOPS
from sections import FACING
from vault import BRASS, COPPER, FRAME
from yard import WOOD, WHITE, GOLD, GREEN, IRON, RUST, W, GRATE

MAIL=('last_collection','seed_parcel','night_mail','dispatch_parts')
ROOMS=('Postal exchange','Seed depot','Night wire','Motor pool')


def build(s):
    for n,stop in enumerate(STOPS):
        hall(s,n,*stop)
    return s


def hall(s,n,x,z,u,v,name,color,seat,nxt):
    def at(i,h,j):return x+v*i+u*j,h,z-u*i+v*j
    def put(i,h,j,m):s.set(*at(i,h,j),m)
    def board(i,*text,h=18,j=5):
        sign(s,*at(i,h,j),FACING[n],*text)
    def prop(i,h,j,key):fit(s,*at(i,h,j),key,n)

    # Riveted bay windows, skylights and a continuous boarding edge.
    for side in (-1,1):
        for k in range(8,16):
            i=k*side
            for j in range(2,7):
                if k>8:
                    put(i,15,j,GOLD if j==2 else color if j==6 or k==15 else WOOD)
                    for h in range(16,20):put(i,h,j,W)
                if k==8 and j==6:put(i,15,j,color)
                put(i,20,j,color if j in (2,6) or k in (8,15) else WHITE if j==3 else GLASS)
                if k in (9,14):put(i,14,j,FRAME)
                if k==15 and j>=3:
                    for h in range(16,20):put(i,h,j,BRASS if h in (16,19) else BLUE)
            for h in range(16,20):
                put(i,h,6,color if k in (8,15) or h==16 else BRASS if h==19 else BLUE)
            if k in (9,14):
                for h in (12,13):put(i,h,2,IRON)
                put(i,19,3,LIGHT)
            if k in (8,15):
                for h in range(16,20):put(i,h,5,BRASS if h==17 else color)
                put(i,19,2,color)
    # The colour and number of lit bull's-eyes identify the stop from above.
    for i in range(-7,8):
        put(i,21,6,color)
        if abs(i)<=4:
            for h in range(21,24-abs(i)//2):
                put(i,h,3,WHITE if h==22 else color)
            if abs(i)<=3:put(i,21,2,BRASS)
        if abs(i) in (6,7):put(i,21,2,GRATE)
    for k in range(n+1):put(2*k-n,22,3,LIGHT)
    board(0,name,ROOMS[n],'< Work   Mail >',h=22,j=2)

    indicator(n,put)
    board(-8,'ARRIVAL LAMP','Lamp on + train','at platform','Punch mail now',h=19)

    # Keep the existing dispatch bell separate from the platform punches.
    for i in ((-3,-4) if n==2 else (-3,)):
        role=4 if i==-4 else n
        put(i,16,3,f'bellwake:mail_punch[role={role},step=0,lit=false,powered=false]')
        put(i,17,3,BELL)
        put(i,19,3,GREEN if i==-4 else GOLD)
    board(-3,'MAIL PUNCH',('Ring from seat','Set both dials','Gold and teal','Set both gears')[n],
          'when car stops','Lamp must glow')

    locker(s,n,at,put,MAIL[n])
    board(-11,'PARCEL LOCKER',name,'Brass punch','releases bolt',h=18)
    board(9,'FIELD ORDERS','Read the clue','for the next','station',h=19)

    if n==0:
        # The sorting office has a colour-coded shipment count for the nursery.
        for i in (-14,-13,-12):
            put(i,16,5,WOOD)
            prop(i,17,5,'archive' if i!=-13 else 'receiver')
        board(-13,'LAST COLLECTION','3 lit punches','then ring from','front red seat',h=19)
        for i in range(10,15):
            put(i,16,5,BRASS)
            put(i,17,5,GOLD if i<13 else GREEN)
            prop(i,18,5,'toolbox' if i<13 else 'sample')
        board(12,'Glasshouse','Count crates','by base colour','Gold then teal',h=19)
        prop(9,16,4,'chair')
    elif n==1:
        # Match the dispatch counts with two downward-facing Create levers.
        for i,base in ((-14,GOLD),(-12,GREEN)):
            put(i,15,4,base)
            put(i,19,4,base)
            for a,b in ((i-1,4),(i+1,4),(i,3),(i,5)):put(a,18,b,GLASS)
            put(i,18,4,'create:analog_lever[face=ceiling,facing='+FACING[n]+']')
        board(-13,'SEED COUNTS','Use levers','from below','See Bell crates',h=19)
        for i in range(9,15):
            put(i,16,5,'moss_block')
            put(i,17,5,'seagrass' if i%2 else 'tube_coral[waterlogged=true]')
        for i,c in enumerate((GOLD,GREEN,GREEN,GOLD),10):
            put(i,18,5,c)
            put(i,19,5,GLASS)
        board(14,'Flats signal','Read this row','left to right','at both bells',h=18,j=5)
        for i in (9,14):prop(i,16,4,'sample')
    elif n==2:
        for i in (-14,-13,-12):
            put(i,16,5,WOOD)
            prop(i,17,5,'receiver' if i!=-12 else 'panel')
        board(-13,'NIGHT WIRE','Copy the four','garden colours','at the bells',h=19)
        for i in range(10,15):
            prop(i,16,5,'keys' if i%2 else 'archive')
            if i%2:prop(i,16,4,'bench')
        board(12,'Pump Works','Wheel to cogs','First opposite','Second matches')
        for i in (10,14):put(i,18,5,'create:cuckoo_clock[facing='+FACING[n]+']')
    else:
        for i in (-14,-13,-12):
            put(i,16,5,COPPER)
            prop(i,17,5,'bobbin' if i!=-13 else 'toolbox')
        board(-13,'GEAR ORDERS','See Flats wire','Use repair fork','on both relays',h=19)
        # Positive world Z along the shaft. The wheel and both output speeds
        # are read live, so an unpowered transmission cannot clear the job.
        for i in range(9,15):put(i,15,5,FRAME)
        put(14,16,5,'create:water_wheel[facing=south]')
        put(14,15,4,'magma_block')
        put(14,16,4,'bubble_column[drag=true]')
        put(14,17,4,BLUE)
        for i in (13,10):
            put(i,16,5,'create:gearshift[axis=z,powered=false]')
            put(i,17,5,RELAY)
            put(i-1,16,5,'create:cogwheel[axis=z,waterlogged=true]')
        put(11,16,5,'create:shaft[axis=z,waterlogged=true]')
        board(12,'Bell Station','Three punches','Ride up front','Ring on arrival',h=19)


def locker(s,n,at,put,prize):
    # A bearing swings the lid bolt sideways. The crank is boxed in.
    put(-11,16,4,'chest[facing='+FACING[n]+',type=single]')
    s.loot[at(-11,16,4)]='bellwake:chests/'+prize
    put(-10,16,4,FRAME)
    for i in (-11,-10):put(i,17,4,BOLT)
    put(-10,18,4,'create:mechanical_bearing[facing=down]')
    put(-10,19,4,'create:copper_valve_handle[facing=up,waterlogged=true]')
    for i,j in ((-11,4),(-9,4),(-10,3),(-10,5)):put(i,19,j,BRASS)
    put(-10,20,4,LIGHT)


def indicator(n,put):
    # Read the Create station through solid copper so the comparator stays dry.
    # Arrival lights follow Create's own trainPresent indication.
    put(-6,16,4,'waxed_copper_block')
    put(-7,16,4,'comparator[facing='+FACING[(n+1)%4]+',mode=compare,powered=false]')
    for j in (3,5):put(-7,16,j,BLUE)
    put(-7,17,4,GLASS)
    put(-8,16,4,'redstone_lamp')
