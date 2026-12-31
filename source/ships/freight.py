"""The upper goods line uses the Tide Line alignment, eleven blocks higher."""
from city import BLUE, GLASS
from districts import BELL, LIGHT, sign
from railway import STOPS, viaduct
from sections import FACING
from stations import locker, indicator
from vault import BRASS, FRAME
from yard import IRON, RUST, WHITE, GOLD, GREEN, WOOD, W, GRATE

RISE=11
ADDRESSES=('Bell','Glasshouse','Flats','Pump')
BOXES=('yellow','lime','light_blue','red')


def build(s):
    # Copy only the track bed, tracks and loading gauge, never the tram.
    from ship import Ship
    track=Ship()
    viaduct(track)
    for (x,y,z),m in track.blocks.items():
        if y>=12:s.set(x,y+RISE,z,RUST if m==GREEN else m)
    for n,(x,z,u,v,name,color,*_) in enumerate(STOPS):
        def at(i,h,j):return x+v*i+u*j,h+RISE,z-u*i+v*j
        def put(i,h,j,m):s.set(*at(i,h,j),m)
        def board(i,*text,h=18):
            sign(s,*at(i,h,5),FACING[n],*text)
        # Outboard supports clear both trains, including on the curves.
        for i in (-18,18):
            for j in range(2,5):
                put(i,0,j,BRASS)
                put(i,12,j,FRAME)
            for h in range(1,12):
                put(i,h,4,LIGHT if h==6 else color if h in (1,5,7,11) else IRON)
        # Leave the lower station's illuminated crest in view from the tracks.
        for i in (-7,7):
            for j in (3,6):
                for h in range(11 if j==6 else 10,15):put(i,h,j,BRASS if h==13 else IRON)
            for j in range(2,7):put(i,14,j,FRAME)
        for i in range(-12,10):
            for j in range(2,7):
                put(i,15,j,(GOLD if i%2 else IRON) if j==2 else color if j==6 else WOOD)
                for h in range(16,20):put(i,h,j,W)
                put(i,20,j,RUST if j in (2,6) else GLASS if j==4 else FRAME)
            for h in range(16,20):
                put(i,h,6,BRASS if h==19 else color if h==16 else BLUE)
            if i in (-12,-7,0,8):
                put(i,19,3,LIGHT)
                for h in range(16,20):put(i,h,6,color)
            if i in (-12,9):
                for j in (3,4,5):
                    for h in range(16,20):put(i,h,j,GRATE if h in (17,18) else IRON)
        put(-5,16,4,'create:track_station')
        indicator(n,put)
        board(-7,'ARRIVAL','Lamp on means','freight train','at this dock',h=19)
        # The postal stripe and paired lamps mark the upper platform.
        for i in range(-5,6):
            put(i,21,3,LIGHT if abs(i)==5 else color if i%2 else BRASS)
        sign(s,*at(0,21,2),FACING[n],'GOODS LINE',name,'Freight only','Swim below')

        put(-3,16,4,'create:'+BOXES[n]+'_postbox[facing='+FACING[n]+',waterlogged=true]')
        board(-3,'FREIGHT',name,'Address below',ADDRESSES[n])
        put(3,16,4,f'bellwake:freight_desk[role={n},lit=false]')
        put(3,17,4,BELL)
        put(3,19,4,color)
        board(3,'CUSTOMS','Night Mail first','Ring with goods','train stopped')
        if not n:
            put(0,16,4,'bellwake:freight_dispatch[lit=false]')
            put(0,17,4,BELL)
            board(0,'GOODS LINE','Ring here once','to dispatch','three parcels')
            board(6,'RETURNS','Leave all three','boxes sealed','Ring Customs')
            locker(s,n,at,put,'freight_dividend')
            board(-10,'DIVIDEND','Complete all','returns and','Night Mail',h=19)
        else:
            board(6,'SET THE DIAL','Count samples','over barrels','Use from below',h=19)
            put(5,19,4,GOLD)
            for i,j in ((4,4),(6,4),(5,3),(5,5)):put(i,18,j,GLASS)
            put(5,18,4,'create:analog_lever[face=ceiling,facing='+FACING[n]+']')
            board(-9,'WAYBILL',('','Beetroot seeds','Paper','Copper ingots')[n],'One per barrel','Keep box shut',h=19)
            for i in range(-11,-11+(0,3,4,2)[n]):
                put(i,16,3,'barrel[facing='+FACING[n]+']')
                put(i,17,3,('','moss_block','bookshelf','waxed_cut_copper')[n])
    wagon(s)
    return s


def wagon(s):
    def put(i,h,j,m):s.set(i,h+RISE,28+j,m)
    for i in (-4,2):put(i,14,0,'create:small_bogey[axis=x,waterlogged=true]')
    for i in range(-5,4):
        for j in (-1,0,1):
            put(i,15,j,FRAME if not j else RUST)
            if i<=-3:
                put(i,18,j,IRON if j else LIGHT)
                if j:
                    put(i,16,j,GOLD)
                    put(i,17,j,BLUE if i!=-3 else RUST)
            elif i in (-2,3):
                put(i,16,j,BRASS)
                if j:put(i,17,j,LIGHT)
            elif j:
                put(i,16,j,'barrel[facing='+('south' if j>0 else 'north')+']')
                put(i,17,j,GRATE if i in (-1,2) else RUST)
    put(-5,16,0,'create:controls[facing=east,waterlogged=true]')
    put(-5,17,0,BLUE)
    put(-4,16,0,'create:blaze_burner[blaze=smouldering]')
    put(-3,16,0,RUST)
    put(-3,17,0,GOLD)
