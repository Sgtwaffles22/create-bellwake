"""Breakwater Station. Local +X faces the sea. Deck y=0, drum (22,4,0)."""
from crane import template, Path
from station_logs import lectern
b={}
iron,brass,cream,rust,green=['bellwake:'+c+'_plating' for c in ('iron','ochre','ivory','rusted','verdigris')]
wood='dark_oak_planks'
def put(x,y,z,name,tag=None,**props):
    b[x,y,z]=(name if ':' in name else 'minecraft:'+name,props,tag)
def line(x,y,z,X,Y,Z,name,**props):
    for i in range(x,X+1):
        for j in range(y,Y+1):
            for k in range(z,Z+1):put(i,j,k,name,**props)
def lamp(x,y,z):
    put(x,y,z,brass)
    put(x,y+1,z,'lantern')
def locker(x,y,z,loot):
    put(x,y,z,'barrel',dict(id='minecraft:barrel',LootTable='bellwake:chests/'+loot),facing='up')
def build():
    b.clear()
    # Rock shoes and riveted cantilever frames.
    for x in (1,6,11):
        for z in (-4,4):
            line(x,-6,z,x,-1,z,iron)
            if x<11:line(x-1,-6,z-1,x+1,-5,z+1,'deepslate_bricks')
            else:put(x,-6,z,iron)
            put(x,-4,z,brass)
            put(x,-1,z,brass)
        line(x,-1,-3,x,-1,3,iron)
    for z in (-4,4):
        line(1,-1,z,18,-1,z,iron)
        # Tie the lower knee back to both embedded shoes.
        line(6,-5,z,11,-5,z,iron)
        for j in range(5):put(12+j,-6+j,z,'bellwake:crane_girder',facing='east')
    line(16,-1,-4,16,-1,5,iron)
    for z in (-2,2):line(16,-1,z,22,-1,z,iron)
    # Planked deck with clipped corners, an open sweep and a marked boarding pad.
    deck=set()
    for x in range(25):
        span=6 if x<=13 else 4 if x<=19 else 3
        for z in range(-6 if x>=19 else -span,8 if 16<=x<=21 else span+1):

            if (x in (0,13) and abs(z)==span) or (x==24 and z==span):continue
            deck.add((x,z))
    for x,z in sorted(deck):
        edge=any((x+i,z+k) not in deck for i,k in ((1,0),(-1,0),(0,1),(0,-1)))
        tile=iron if edge else 'spruce_planks' if abs(z)<=1 else wood
        if x>=20 and -6<=z<=-2 and (x in (20,24) or z in (-6,-2)):tile=brass if (x+z)%2==0 else iron
        put(x,0,z,tile)
        if x<=13:line(x,1,z,x,6,z,'air')
        if edge and not (x==0 and abs(z)<=2 or x>=20 and -5<=z<=1 or x in (16,21) and z>=4):
            if x%5==1 and abs(z)>=4:lamp(x,1,z)
            else:put(x,1,z,'dark_oak_fence')
    for x,z in ((20,-6),(24,-6),(24,2),(16,-4),(13,4),(13,-4)): lamp(x,1,z)
    # Two walk-through doors, panoramic front glazing, shallow stepped copper roof.
    for x in range(2,12):
        for z in range(-4,5):
            if x not in (2,11) and abs(z)!=4:continue
            post=(x in (2,11) and abs(z) in (2,4)) or (abs(z)==4 and x in (5,8))
            for y in range(1,5):
                mat=[green,'light_blue_stained_glass','light_blue_stained_glass',cream][y-1]
                if post:mat=brass if y==4 else iron
                put(x,y,z,mat)
    for x,face in ((2,'west'),(11,'east')):
        for z in (0,1):
            for y in (1,2):
                put(x,y,z,'spruce_door',facing=face,half='lower' if y==1 else 'upper',
                    hinge='left' if (z==0)==(face=='east') else 'right')
            put(x,3,z,cream)
            put(x,4,z,'waxed_copper_bulb',lit='true')
    for x in range(1,13):
        for z in range(-5,6):
            h=5+(abs(z)<=3)
            trim=x in (1,12) or abs(z)==5
            put(x,h,z,iron if trim else 'waxed_weathered_cut_copper' if x%3 else 'waxed_oxidized_cut_copper')
            if abs(z)==3:put(x,5,z,cream)
    # Sheeted roof seams, twin skylights and a projecting lintel over the pier.
    for x in (3,6,9):
        for z in range(-3,4):put(x,6,z,green)
    for z in (-1,1):
        for x in (4,5,7,8):put(x,6,z,'light_blue_stained_glass')
    for z in range(-2,3):put(12,4,z,brass if abs(z)==2 else iron)
    for z in (-2,2):put(12,3,z,'lantern',hanging='true')
    # Chart room, tool bench, lockers and bunk alcove. Keep the center aisle clear.
    for x in (3,6,9):
        put(x,5,-1,'lantern',hanging='true')
    for x,name in enumerate(['cartography_table','bookshelf','chiseled_bookshelf','crafting_table',
                             'smithing_table','blast_furnace','create:andesite_casing','barrel'],3):
        put(x,1,-3,name,**({'facing':'south'} if name in ('blast_furnace','chiseled_bookshelf') else {}))
    put(3,2,-3,'potted_fern')
    put(6,2,-3,'lantern')
    # Listen for the next station without blocking the stand or aisle.
    put(7,2,-3,'bellwake:hydrophone',facing='west',lit='false')
    put(8,2,-3,'create:hand_crank',facing='east')
    put(9,2,-3,'create:depot')
    locker(10,1,-3,'engine_room')
    locker(3,1,3,'provisions')
    for x in (4,7):
        put(x,1,3,'red_bed',facing='east',part='foot')
        put(x+1,1,3,'red_bed',facing='east',part='head')
    for x in (6,9):put(x,1,3,wood);put(x,2,3,'lantern')
    put(10,1,3,'lectern',lectern('breakwater'),facing='north',has_book='true')
    for x in range(4,10):put(x,1,0,'red_carpet')
    # Weather beacon, banded stack and roof vent.
    for y in range(7,13):put(4,y,-2,iron if y%3 else rust)
    line(2,10,-2,6,10,-2,brass)
    for x in (2,6):put(x,11,-2,'lightning_rod')
    put(4,13,-2,'lantern')
    for y in range(7,10):put(8,y,-3,iron if y!=8 else rust)
    put(8,10,-3,'polished_blackstone_slab')
    for z in (1,2):line(8,7,z,10,7,z,'waxed_weathered_copper_grate')
    # Contained headrace. Falling water against the inboard rim runs out beneath the deck.
    for y in range(1,4):
        for x,z in ((15,6),(16,5),(16,7),(17,6)):
            put(x,y,z,'glass' if z==7 else iron if y==1 else green)
        put(16,y,6,'water',level='0' if y==3 else '8')
    put(16,0,6,'water',level='8')
    put(16,4,6,'waxed_weathered_copper_grate')
    # Recess the deck below the two-block wheel and gear rims.
    put(17,2,6,'air')
    for z in (4,6):put(17,0,z,'polished_blackstone_slab',type='bottom')
    put(17,1,6,'create:water_wheel',facing='south')
    # Two large-to-small steps give 32 RPM at the drum from an 8 RPM wheel.
    for x,y,z in ((17,1,4),(18,2,3)):put(x,y,z,'create:large_cogwheel',axis='z')
    for x,y,z in ((18,2,4),(19,1,3)):put(x,y,z,'create:cogwheel',axis='z')
    put(17,1,5,'create:shaft',axis='z')
    for j in range(4):put(19+j,1+j,2,'bellwake:crane_girder',facing='east')
    put(22,4,1,'create:shaft',axis='z')
    for y in (1,2,3):put(22,y,0,brass if y==2 else iron)
    put(22,4,0,'bellwake:swing_crane',finish='black',facing='north')
    line(19,-1,-5,24,-1,-5,iron)
    line(19,-1,-4,19,-1,-2,iron)
    for z in (-2,2):
        put(19,0,z,brass)
    for z in (-3,3):
        put(13,1,z,'barrel',facing='up')
        put(14,1,z,'create:andesite_casing')
        put(14,2,z,'create:depot')
    # Fences inside a structure template cannot depend on a later neighbor update.
    for (x,y,z),(name,props,tag) in b.items():
        if name!='minecraft:dark_oak_fence':continue
        for face,dx,dz in [('east',1,0),('west',-1,0),('north',0,-1),('south',0,1)]:
            neighbor=b.get((x+dx,y,z+dz),('minecraft:air',))[0]
            if neighbor in ('minecraft:dark_oak_fence',iron,brass,green,'minecraft:barrel','create:andesite_casing'):
                props[face]='true'
    for x in range(21,24):
        for z in range(-5,-2):
            assert (x,0,z) in b and not any((x,y,z) in b for y in range(1,4))
    assert (22,5,0) not in b
    return b
if __name__=='__main__':
    template(Path('res/data/bellwake/structure/cliff_outpost.nbt'),build(),[25,20,15],(0,6,7),
             suit_stand=(4,1,-2,'sounder'))

def diving_house(cx):
    """Sealed five-wide wet bay, with a three-wide powered iris over the skids."""
    for dx in range(-3,4):
        for z in range(-3,4):
            x=cx+dx
            r=max(abs(dx),abs(z))
            if r>1:put(x,6,z,iron if r==2 else green)
            for y in range(7,11):
                if r<3:put(x,y,z,'water',level='0')
                elif abs(dx)==abs(z):put(x,y,z,brass if y in (7,10) else iron)
                elif y in (7,10):put(x,y,z,green if y==7 else iron)
                elif dx*z==0:put(x,y,z,brass if y==8 else 'sea_lantern')
                else:put(x,y,z,'light_blue_stained_glass')
            if r<=1:put(x,11,z,'bellwake:lock_shutter',open='true')
            else:put(x,11,z,(iron if r==3 else 'sea_lantern' if abs(dx)==abs(z) else brass))
    put(cx,6,0,'bellwake:docking_collar',dict(id='bellwake:docking_collar',BellHouse=True),facing='east',lit='false')
