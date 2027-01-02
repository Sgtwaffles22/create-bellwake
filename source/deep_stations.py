"""Hadal stations in deck coordinates. The roof coupling is always (0,6,0)."""
import json
from outpost import diving_house,b,template,Path,put,line,locker,iron,brass,cream,green,rust,wood
from station import joins

data=Path('res/data/bellwake')
def write(path,obj):
    (data/(path+'.json')).write_text(json.dumps(obj,indent=2)+'\n')
def pool(rolls,*items):
    entries=[]
    for key,weight,lo,hi in items:
        e=dict(type='minecraft:item',name=key,weight=weight)
        if hi>1:e['functions']=[dict(function='minecraft:set_count',count=dict(type='minecraft:uniform',min=lo,max=hi))]
        entries.append(e)
    return dict(rolls=rolls,entries=entries)
def loot(name,*pools):
    write('loot_table/chests/'+name,dict(type='minecraft:chest',pools=pools,random_sequence='bellwake:chests/'+name))
def supplies():
    loot('bathyal_machine',
         pool(1,('create:precision_mechanism',1,1,2)),
         pool(3,('create:brass_sheet',5,3,6),('create:sturdy_sheet',4,2,4),('create:electron_tube',4,1,3),
              ('create:brass_casing',2,1,2),('bellwake:crane_girder',3,2,4)))
    loot('bathyal_diver',
         pool(1,('bellwake:abyssal_plate',1,1,2)),
         pool(3,('bellwake:pressure_glass',3,1,2),('bellwake:reinforced_seal',4,2,4),('minecraft:golden_carrot',5,4,8),
              ('minecraft:prismarine_crystals',4,3,6),('minecraft:diamond',1,1,2)))
    plot=pool(1,('bellwake:trench_chart',1,1,1))
    plot['entries'][0]['functions']=[dict(function='bellwake:plot_trench')]
    loot('bathyal_survey',plot,pool(1,('bellwake:trench_sonar',1,1,1)),
         pool(1,('bellwake:bell_blackout',2,1,1),('bellwake:bell_instruments',2,1,1),('bellwake:bell_floodlights',1,1,1)),
         pool(2,('minecraft:amethyst_shard',3,4,8),('minecraft:gold_ingot',3,3,5),('create:rose_quartz',2,1,3)))
    loot('trench_vault',
         pool(1,('minecraft:netherite_scrap',1,2,3)),
         pool(1,('minecraft:diamond',1,3,6)),
         pool(1,*[('bellwake:bell_'+m,1,1,1) for m in ('claw','ballast','sonar','umbilical')]),
         pool(2,('minecraft:echo_shard',3,1,3),('create:precision_mechanism',4,2,4),
              ('minecraft:heart_of_the_sea',1,1,1),('bellwake:abyssal_plate',4,2,4)))

def shell(trench):
    # Twin survey pods joined to a raised drum, or one octagonal armoured vault.
    outer=rust if trench else green
    span=({x:min(9,13-abs(x)) for x in range(-9,10)} if trench else
          {x:h for x,h in enumerate([3,4,5,5,5,4,3,3,5,6,7,7,7,7,7,6,5,3,3,4,5,5,5,4,3],-12)})
    for x,s in span.items():
        edge=min(span.get(x-1,0),s,span.get(x+1,0))
        for z in range(-s,s+1):
            wall=abs(z)==s or abs(z)>edge or edge==0
            rib=x in (-10,-6,-4,0,4,6,10) or abs(z)==3 and x in (min(span),max(span))
            put(x,0,z,iron if wall or rib else 'polished_deepslate' if trench else wood)
            put(x,6,z,iron if wall or rib else outer)
            for y in range(1,6):
                if not wall:put(x,y,z,'air')
                elif y in (2,3) and not rib and (not trench or x<3):
                    face='west' if x==min(span) else 'east' if x==max(span) else 'north' if z<0 else 'south'
                    put(x,y,z,'bellwake:observation_window',facing=face)
                else:put(x,y,z,(brass if y in (1,5) else iron) if rib else (outer if y in (1,5) else iron if trench else cream))
        for sign in (-1,1):
            z=sign*(s+1)
            put(x,0,z,iron)
            put(x,6,z,outer)
            if x in (-8,-4,0,4,8):
                line(x,1,z,x,5,z,iron)
                for y in (1,5):put(x,y,z,brass)
                put(x,3,z,'sea_lantern')
            if abs(x) in (2,7):
                put(x,5,sign*2,'sea_lantern')
    for sign in (-1,1):
        # Floodlights deliberately inset into the hull, leaving the operator side clear.
        put(0,3,sign*span[0],'bellwake:industrial_floodlight',facing='north' if sign<0 else 'south',lit='true',aim='1')
        b.pop((0,3,sign*(span[0]+1)))
        for x in (-3,3):
            line(x,7,-4,x,7,4,iron)
            for z in (-4,4):put(x,7,z,brass)
        x=sign*(8 if trench else 10)
        for z in (-2,2):
            line(x,7,z,x,8,z,outer)
            put(x,9,z,'sea_lantern')
            put(x,10,z,'waxed_cut_copper_slab',waterlogged='true')
    interior={p for p,(key,_,_) in b.items() if key=="minecraft:air" and 1<=p[1]<=5}
    # Ballasted piers and flooded cross beams.
    spanX=8 if trench else 10
    for x in (-spanX,0,spanX):
        for z in (-4,4):
            line(x-1,-11,z-1,x+1,-9,z+1,'deepslate_bricks')
            line(x,-8,z,x,-1,z,iron)
            for y in (-8,-3):put(x,y,z,brass)
            put(x,-2,z,'sea_lantern')
        line(x,-1,-4,x,-1,4,iron)
    for z in (-4,4):line(-spanX,-1,z,spanX,-1,z,iron)
    # A full ring of solid tiles around the docking collar.
    for x in range(-2,3):
        for z in range(-2,3):
            put(x,6,z,'sea_lantern' if abs(x)==abs(z)==1 else brass if max(abs(x),abs(z))==1 else iron)
    put(0,6,0,'bellwake:docking_collar',facing='east',lit='false')
    put(0,0,0,brass)
    put(0,1,3,'create:brass_casing')
    put(0,2,3,'bellwake:docking_control_panel',facing='north')
    # Center aisle and a second entrance for divers arriving without a bell.
    well=-6 if trench else 9
    for x in range(well-2,well+3):
        for z in range(-2,3):
            if abs(x-well)==2 or abs(z)==2:
                put(x,0,z,iron if (x+z)%2 else brass)
                put(x,-1,z,'sea_lantern' if abs(x-well)==abs(z)==2 else outer)
            else:line(x,-2,z,x,0,z,'water',level='0')
    # Lit ribs and service desk on either side of the central walk.
    for sign in (-1,1):
        x=sign*2
        for z in (-4,4):
            line(x,1,z,x,4,z,iron)
            put(x,2,z,outer)
            put(x,4,z,brass)
        line(x,5,-4,x,5,4,iron)
        for z in (-2,2):put(x,5,z,'sea_lantern')
    put(-1,1,-4,'bookshelf')
    put(0,1,-4,'cartography_table')
    put(-1,2,-4,'lantern')
    from station_logs import lectern
    put(1,1,-4,'lectern',lectern('trench' if trench else 'bathyal'),facing='south',has_book='true')
    # Keep the workbench accessible past the right-hand support.
    put(3,1,-4,'crafting_table')

    return interior

def survey():
    # West fabrication pod and workbench, east dive lock and survey station.
    for x in (-6,6):
        for z in (-2,2):
            line(x,1,z,x,4,z,iron)
            put(x,3,z,green)
        line(x,4,-2,x,4,2,iron)
        put(x,4,0,'sea_lantern')
    put(-9,1,-2,'create:depot')
    put(-9,3,-2,'create:mechanical_press',facing='east')
    put(-8,3,-2,'create:hand_crank',facing='east')
    line(-10,1,-2,-10,3,-2,'create:andesite_casing')
    put(-10,3,-2,'create:gearbox',axis='y')
    for z,k in enumerate(('smithing_table','blast_furnace','crafting_table','bookshelf','loom'),-2):
        put(-11,1,z,k,**({'facing':'east'} if k=='blast_furnace' else {}))
    for x in (-10,-9,-8):put(x,1,3,'create:brass_casing')
    put(-9,2,3,'lantern')
    locker(-10,2,3,'bathyal_machine')
    locker(9,1,-3,'bathyal_diver')
    locker(1,1,5,'bathyal_survey')
    put(-1,1,5,'cartography_table')
    put(-1,2,5,'lantern')
    for x in (8,9,10):put(x,1,3,wood)
    put(9,2,3,'brewing_stand')
    put(8,2,3,'lantern')
    for x in (-9,9):
        for z in (-1,0,1):put(x,6,z,'light_blue_stained_glass')

def vault():
    # A west-facing Hadal Vault across the entire dry partition. Right is south.
    line(4,1,-8,4,5,8,iron)
    for z in range(-2,3):
        for row in range(5):
            if z==row==0:put(4,1,0,'bellwake:hadal_vault',facing='west',open='false')
            else:put(4,row+1,z,'bellwake:bulkhead_section',facing='west',column=str(z+2),row=str(row),open='false')
    # Solid vertical gearbox casings pass the drive under the threshold.
    for z in range(4):put(4,0,z,'create:gearbox',axis='x')
    put(4,1,3,'create:gearbox',axis='z')
    put(3,1,3,'create:gearbox',axis='z')
    put(3,2,3,'create:hand_crank',facing='up')
    for z in (-3,3):
        line(4,2,z,4,5,z,brass)
        put(4,4,z,'sea_lantern')
    line(5,0,-2,5,0,2,brass)
    for x in (6,7):
        for z in (-3,3):
            line(x,1,z,x,3,z,'create:brass_casing')
            put(x,4,z,'lantern')
    for z in (-2,0,2):
        put(8,1,z,'create:brass_casing')
        put(8,2,z,'sea_lantern')
    put(7,1,0,brass)
    locker(7,2,0,'trench_vault')
    locker(-1,1,6,'bathyal_diver')
    locker(-1,1,-6,'bathyal_machine')
    for z in (-6,6):
        line(1,1,z,1,2,z,'create:brass_casing')
        put(1,3,z,'lantern')
    for x in (0,6):
        for z in (-3,3):put(x,6,z,'sea_lantern')

def build(trench):
    b.clear()
    interior=shell(trench)
    if trench:vault()
    else:survey()
    diving_house(0)
    from bilge import partition
    partition(-4 if trench else 5,interior)
    joins(b)
    rx,rz=(10,10) if trench else (13,8)
    key='trench_station' if trench else 'bathyal_station'
    for (x,y,z),(name,_,_) in b.items():
        if name=='minecraft:air':
            for dx,dy,dz in ((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0),(0,-1,0)):
                assert (x+dx,y+dy,z+dz) in b,(x,y,z)
        if abs(x)<=1 and abs(z)<=1 and y>6:assert name==('bellwake:lock_shutter' if y==11 else 'minecraft:water')
    template(data/'structure'/(key+'.nbt'),b,[2*rx+1,23,2*rz+1],(rx,11,rz),
             suit_stand=(-3,1,-3,'breaker'))
    write('worldgen/structure/'+key,dict(type='bellwake:'+key,biomes='#minecraft:is_ocean',step='top_layer_modification',spawn_overrides={}))
    write('worldgen/structure_set/'+key+'s',dict(structures=[dict(structure='bellwake:'+key,weight=1)],
        placement=dict(type='minecraft:random_spread',spacing=11 if trench else 24,separation=5 if trench else 12,
                       salt=24690222 if trench else 24690220,locate_offset=[8,0,8])))
    print(key,len(b),'blocks')
def platform():
    # Keep the whole surface machine inside the collar chunk, even at short view distance.
    b.clear()
    for x in range(-7,8):
        for z in range(-7,8):
            if abs(x)+abs(z)>12 or max(abs(x),abs(z))<2:continue
            rim=max(abs(x),abs(z))==7 or abs(x)+abs(z)==12
            edge=max(abs(x),abs(z))==2
            put(x,0,z,green if rim else (brass if (x+z)%2 else iron) if edge else wood)
            if rim and (x,z) not in [(0,-7),(-7,0)]:
                put(x,1,z,'dark_oak_fence',**{d:'true' for d,a,c in
                    [('east',1,0),('west',-1,0),('north',0,-1),('south',0,1)]
                    if max(abs(x+a),abs(z+c))==7 and abs(x+a)+abs(z+c)<=12 and (x+a,z+c) not in [(0,-7),(-7,0)]})
            if abs(z) in (3,5) or edge:put(x,-1,z,iron)
            if 4<=abs(x)<=6 and abs(z)<=5:
                put(x,-1,z,brass if abs(z) in (2,5) else rust)
                put(x,-2,z,iron if abs(z) in (2,5) else green)
    for s in (-1,1):
        for t in (-1,1):
            x,z=5*s,7*t
            put(x,1,z,iron)
            put(x,2,z,'lantern')
            put(2*s,0,2*t,'sea_lantern')
        put(s,1,-7,iron)
        put(-7,1,s,iron)
    for y in (-2,-1,0):
        put(0,y,-7,iron)
        put(0,y,-8,'ladder',facing='north',waterlogged=str(y< -1).lower())
    for y in range(1,7):
        put(6,y,-4,'sea_lantern' if y==6 else cream if y%2 else rust)
    put(6,7,-4,'lightning_rod',facing='up')
    for s in (-1,1):
        for t in (-1,1):
            put(6*s,1,6*t,iron)
            put(6*s,2,6*t,'polished_blackstone_slab',type='bottom')
            put(7*s,1,5*t,iron)
    for x in (4,5):put(x,1,-4,'create:brass_casing')
    put(4,2,-4,'lantern')
    for x in (-5,-4,-3):
        for z in (5,6,7):
            put(x,0,z,brass if (x+z)%2 else iron)
            if z==7:put(x,1,z,'air')
    for y in (1,2,3):put(0,y,6,brass if y==2 else iron)
    put(0,4,6,'bellwake:telescopic_crane_boom',facing='west',finish='black')
    for x,y,z in [(1,4,6),(2,3,5)]:put(x,y,z,'create:cogwheel',axis='x')
    for x,y,z in [(1,3,5),(2,2,4)]:put(x,y,z,'create:large_cogwheel',axis='x')
    # Twin glazed headraces exhaust below the pontoons.
    for y in range(1,5):
        for x in (2,5):put(x,y,3,green)
        for x in (3,4):
            put(x,y,2,'glass')
            put(x,y,3,'water',level='0' if y==4 else '8')
            if y==2:put(x,y,4,'create:water_wheel',facing='east')
            else:put(x,y,4,iron)
    for x in (3,4):
        put(x,5,3,'waxed_weathered_copper_grate')
        for y in (0,-1,-2):put(x,y,3,'water',level='8')
    assert all(abs(x)>1 or abs(z)>1 for x,y,z in b)
    template(data/'structure/bathyal_platform.nbt',b,[15,10,16],(7,2,8))

def sonar():
    key='trench_sonar'
    from station import box,housing,model,variants,assets,write as asset
    for mode,suffix in enumerate(('','_on','_lock')):
        parts=[]
        housing(parts,mode>0)
        # Eight-sided brass dial. Each horizontal band owns its own depth interval.
        for y,w in enumerate((6,8,10,12,12,12,12,12,12,10,8,6),2):
            x=8-w/2
            box(parts,'brass',x,y,.65,16-x,y+1,1.5)
            if y in (2,13):continue
            box(parts,'dark',x+.6,y,.55,15.4-x,y+1,.65)
            if y in (3,12):continue
            box(parts,'screen' if mode else 'dark',x+1,y,.46,15-x,y+1,.55)
        for x,y,X,Y in [(4,7.8,12,8.2),(7.8,4,8.2,7.8),(7.8,8.2,8.2,12)]:
            box(parts,'teal' if mode else 'iron',x,y,.32,X,Y,.46)
        if mode:
            x,y=(7,7) if mode==2 else (9,9)
            box(parts,'mint' if mode==2 else 'amber',x,y,.14,x+2,y+2,.32)
            box(parts,'light',x+.5,y+.5,.04,x+1.5,y+1.5,.14)
        for x in (2,12):box(parts,('dark','amber','mint')[mode],x,2,.2,x+2,3.5,1.5)
        model(key+suffix,parts)
    variants(key,[(dict(lit=on,powered=lock),key+('_lock' if lock else '_on') if on else key)
                  for on in (False,True) for lock in (False,True)],key+'_lock')
    asset('models/item/trench_chart.json',dict(parent='minecraft:item/generated',textures=dict(layer0='minecraft:item/map')))
    recipe=json.loads((data/'recipe/docking_control_panel.json').read_text())
    for k,item in zip('ABCDE',['minecraft:compass','create:electron_tube','create:precision_mechanism','minecraft:amethyst_shard','bellwake:reinforced_plate']):
        recipe['key'][k]['item']=item
    recipe['result']['id']='bellwake:'+key
    write('recipe/'+key,recipe)
    drop=(data/'loot_table/blocks/iron_plating.json').read_text().replace('iron_plating',key)
    (data/'loot_table/blocks/trench_sonar.json').write_text(drop)
    b.clear()
    line(0,0,0,8,0,8,wood)
    put(3,1,3,green)
    put(3,2,3,'bellwake:trench_sonar',facing='north',lit='false',powered='false')
    put(3,2,4,'create:shaft',axis='z')
    put(3,2,5,'create:hand_crank',facing='south')
    put(6,4,3,'bellwake:bell_winch',facing='east',finish='black')
    line(7,1,3,7,3,3,iron)
    put(7,4,3,'create:gearbox',axis='y')
    put(7,4,4,'create:hand_crank',facing='south')
    for z in (2,3,4):put(6,0,z,green)
    template(assets/'ponder/trench_sonar.nbt',b,[9,6,9])

if __name__=='__main__':
    sonar()
    platform()
    supplies()
    build(False)
    build(True)
