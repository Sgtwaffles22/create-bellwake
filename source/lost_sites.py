"""Build the two damaged survey stations and the deep cargo sled from local, authored parts."""
from outpost import b,put,line,iron,brass,cream,rust,green,wood,template,diving_house,locker
from deep_stations import shell,survey,pool,loot,write,data
from station_logs import lectern
from bilge import partition
from station import joins

ENTRY=(
    ("Sound in the Glass","ARRAY 04",[
        "We heard the taps with the receiver off. Pell pulled out both shafts to prove it. Then the north panes went in.",
        "Spares are beside me. Swim under to the west well. Fill both holes in the north wall. Turn the west pump until the room clears.",
        "Keep the pump turning to open the brass archive beside it. Take the lens. With it in your off hand, the receiver gives a precise fix."]),
    ("Night Watch","ANNEX 07",[
        "The return crossed the lamps twice. At a thousand metres you count the eyes. I counted two. They were farther apart than my arms.",
        "South windows gone. Take spares from this barrel and dive under to the west well. Fit two panes. Wind the pump on that side of the gate.",
        "When the water is out, keep the shaft moving to release the archive. Hold the lens in your off hand to read exact positions."])
)
LAST=(
    ("An Empty Sling","ARRAY 04",[
        "I found our lost cargo on the freight band. We lowered the bell directly over its lifting eye. The claw needs an empty sling and a cargo locker.",
        "Raise the bell home. Put a recovery winch against the bell winch. Turn its rear shaft and keep three locker slots clear.",
        "Use the alloy to wind a hush coil. Fit it to the winch while the bell is home. It quiets the motor. The lamps still give us away."]),
    ("Blind Run","ANNEX 07",[
        "One ping. A note came back from behind us. Two knocks on the glass. Then the water moved as if the whole ocean had turned in its sleep.",
        "Below a kilometre, cut the lamps and stop the shaft. Keep still when the lights flare. If it folds its wings, swim sideways.",
        "I went back for the recorder alone. All it had picked up was my own voice asking to come in."])
)

def research(annex):
    b.clear()
    interior=shell(False)
    survey()
    diving_house(0)
    # Intake wells stay below the surveyed air volume even when the gate is closed.
    for x in range(-10,-7):
        for z in range(-1,2):
            line(x,-2,z,x,0,z,'water',level='0')
    for x in (-10,-8):
        put(x,-1,2,'sea_lantern')
        put(x,0,2,brass)
    for x,y,z in ((-10,2,3),(9,1,-3),(1,1,5),(1,1,-4)):
        put(x,y,z,'air')
    put(8,1,-3,'lectern',lectern(None,ENTRY[annex]),facing='south',has_book='true')
    locker(9,1,-3,'lab_spares')
    locker(-10,2,3,'lab_spares')
    put(1,1,5,'create:brass_casing')
    put(1,2,5,'bellwake:hydrophone',facing='west')
    put(2,2,5,'create:hand_crank',facing='east')
    put(1,1,-4,'bookshelf')
    # Distinctive repair seams, torn-off signal mast and collapsed test bench.
    side=1 if annex else -1
    for (x,y,z),(key,props,_) in list(b.items()):
        if key not in (green,cream,iron,brass) or y>6:continue
        if ((x+15)*5+(z+10)*side+7*y+annex*3)%11<2 or (x<-4 and y in (0,5,6) and z*side>2):
            put(x,y,z,rust)
    for z in (-2,2):
        line(-10,7,z,-10,10,z,'water',level='0')
        if z==side*2:
            line(-10,7,z,-10,8,z,rust)
            for x in range(-9,-5):
                put(x,7,z,'chain',axis='x',waterlogged='true')
            put(-5,7,z,'sea_lantern')
        else:
            put(-10,7,z,'waxed_oxidized_cut_copper_slab',waterlogged='true')
    if annex:
        for p in [(-9,3,-2),(-8,3,-2),(-9,1,-2),(-10,3,-2)]:put(*p,'air')
        put(-10,3,-2,rust)
        put(-9,1,-2,'waxed_oxidized_cut_copper_stairs',facing='west',waterlogged='true')
        put(-8,1,-2,'create:brass_casing')
        put(-8,2,-2,'chain',axis='y',waterlogged='true')
    # Bake the survey *before* breaking the glass. These cells remain part of the skin.
    partition(5,interior)
    b[4,1,2][2]['Compartment']=6
    # The wall wraps around the pump to the south. Put the lock and the
    # journal on the same west-facing stack, open to the crank aisle.
    put(4,1,3,'barrel',dict(id='minecraft:barrel',Items=[dict(Slot=0,**lectern(None,LAST[annex])['Book'])]),facing='west')
    put(4,2,3,'bellwake:research_archive',open='false')
    assert all(b[x,y,3][0]=='minecraft:air' for x in (2,3) for y in (1,2))
    for z in (-1,0,1):
        for y in (1,2,3):
            _,props,tag=b[5,y,z]
            props['open']='false'
            if tag:tag['OpenTarget']=False
    for p in interior:
        if p[0]>=5:continue
        name,state,_=b[p]
        if name=='minecraft:air':put(*p,'water',level='0')
        elif name in ('minecraft:lantern','bellwake:emergency_light'):state['waterlogged']='true'
    for y in (2,3):
        p=(-9,y,5*side)
        assert b[p][0]=='bellwake:observation_window'
        put(*p,'water',level='0')
    joins(b)
    assert b[3,1,2][0]=='create:hand_crank'
    assert b[8,1,-2][0]=='minecraft:air'
    assert not any((s or {}).get('LootTable','').startswith('bellwake:chests/bathyal') for _,_,s in b.values())
    key='abandoned_annex' if annex else 'abandoned_station'
    template(data/'structure'/(key+'.nbt'),b,[27,23,17],(13,11,8))

def cargo():
    b.clear()
    for x in (-3,3):
        for z in (-3,3):
            line(x,0,z,x,2,z,rust)
            put(x,3,z,brass)
            put(x,4,z,'sea_lantern' if z==x else iron)
            if z==x:
                put(x,5,z,'chain',axis='y',waterlogged='true')
                put(x,6,z,'lantern',waterlogged='true')
        line(x,2,-2,x,2,2,green)
        line(x,3,-2,x,3,2,'chain',axis='z',waterlogged='true')
    for z in (-3,0,3):
        line(-2,2,z,2,2,z,iron)
        if z:line(-2,3,z,2,3,z,'chain',axis='x',waterlogged='true')
    for x in range(-2,3):
        for z in range(-2,3):
            put(x,3,z,iron if x==0 or z==0 else brass if abs(x)==abs(z)==1 else rust)
    for x,z in ((-2,-2),(-2,-1),(2,2)):
        put(x,4,z,'waxed_oxidized_cut_copper_slab',waterlogged='true')
    line(-1,4,-1,1,6,1,'water',level='0')
    put(0,4,0,'bellwake:sunken_freight',waterlogged='true')
    template(data/'structure/sunken_cargo.nbt',b,[9,7,9],(4,0,4))

def generate():
    research(0)
    research(1)
    cargo()
    for name,spacing,gap,salt in [('abandoned_station',35,17,24690231),('sunken_cargo',15,8,24690233)]:
        write('worldgen/structure/'+name,dict(type='bellwake:'+name,biomes='#minecraft:is_ocean',step='top_layer_modification',spawn_overrides={}))
        write('worldgen/structure_set/'+name+'s',dict(structures=[dict(structure='bellwake:'+name,weight=1)],
            placement=dict(type='minecraft:random_spread',spacing=spacing,separation=gap,salt=salt,locate_offset=[8,0,8])))
    loot('lab_spares',pool(1,('bellwake:observation_window',1,3,4)),pool(1,('create:hand_crank',1,1,1)),
         pool(1,('bellwake:emergency_repair_kit',1,1,2)),pool(1,('minecraft:golden_carrot',1,2,4)))
    loot('research_archive',pool(1,('bellwake:echo_lens',1,1,1)),
         pool(1,('create:precision_mechanism',2,1,2),('bellwake:pressure_glass',3,2,3)),
         pool(1,('bellwake:reinforced_seal',1,2,3),('create:sturdy_sheet',2,2,4)))
    # One stack per pool. The receiver reserves exactly three locker slots.
    loot('sunken_freight',pool(1,('bellwake:hadal_alloy',1,2,4)),
         pool(1,('create:precision_mechanism',3,1,2),('create:brass_sheet',4,4,8),('create:sturdy_sheet',2,2,4)),
         pool(1,('bellwake:abyssal_plate',4,1,3),('minecraft:diamond',3,1,2),('minecraft:netherite_scrap',1,1,1)))

if __name__=='__main__':generate()
