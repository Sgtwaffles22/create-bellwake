"""Build Bellwake's small Ponder sets with the same NBT encoder as the wrecks."""
import gzip
from pathlib import Path
from ships.ship import nbt, string

ROOT = Path(__file__).parent / 'res/assets/bellwake/ponder'
ROOT.mkdir(parents=True, exist_ok=True)


class Set:
    def __init__(self, width=5):
        self.width = width
        self.blocks = {}
        for x in range(width):
            for z in range(width):
                edges = sum(v in (0, width-1) for v in (x, z))
                self.put(x, 0, z, ['minecraft:smooth_stone', 'minecraft:dark_prismarine',
                                   'minecraft:cut_copper'][edges])

    def put(self, x, y, z, name, **properties):
        assert (x, y, z) not in self.blocks
        assert 0 <= x < self.width and 0 <= z < self.width and 0 <= y
        self.blocks[x,y,z] = (name if ':' in name else 'create:'+name, tuple(sorted(properties.items())))

    def write(self, name):
        palette, blocks = {}, []
        for pos, state in sorted(self.blocks.items(), key=lambda b: b[0][1]):
            blocks.append(dict(pos=list(pos), state=palette.setdefault(state, len(palette))))
        states = [dict(Name=n, Properties=dict(p)) for n,p in palette]
        size = [self.width, 1+max(pos[1] for pos in self.blocks), self.width]
        tag, data = nbt(dict(DataVersion=3955, size=size, entities=[], palette=states, blocks=blocks))
        with (ROOT / (name+'.nbt')).open('wb') as f:
            with gzip.GzipFile(filename='', fileobj=f, mode='wb', mtime=0) as stream:
                stream.write(bytes([tag])+string('')+data)


def station(s, x, z, tool, base='depot'):
    s.put(x, 1, z, base, **({'facing':'down'} if base=='basin' else {}))
    if tool == 'mechanical_mixer':
        s.put(x, 3, z, tool)
        s.put(x, 3, z+1, 'cogwheel', axis='y')
        s.put(x, 2, z+1, 'shaft', axis='y')
        s.put(x, 1, z+1, 'creative_motor', facing='up')
    else:
        if tool == 'deployer':
            s.put(x, 3, z, tool, facing='down', axis_along_first='false')
        else:
            s.put(x, 3, z, tool, facing='north')
        s.put(x, 3, z+1, 'shaft', axis='z')
        s.put(x, 3, z+2, 'creative_motor', facing='north')
        s.put(x, 2, z+2, 'minecraft:cut_copper')
        s.put(x, 1, z+2, 'minecraft:polished_deepslate')


for name, tool, base in [('compacting','mechanical_press','basin'),
                         ('mixing','mechanical_mixer','basin'),
                         ('pressing','mechanical_press','depot'),
                         ('deploying','deployer','depot')]:
    s=Set()
    station(s,2,2,tool,base)
    s.write(name)

s=Set(7)
station(s,4,3,'deployer')
station(s,2,3,'mechanical_press')
s.write('assembly')

# Faces look north. In the front view, the leftmost input has the highest X.
for name, rows in [('lamp',(' D ','RDL',' D ')), ('frame',('RD','RD','RD'))]:
    s=Set()
    for j,row in enumerate(rows):
        for i,arrow in enumerate(row):
            if arrow!=' ':
                s.put(3-i,4-j,2,'mechanical_crafter',facing='north',
                      pointing=dict(D='down',R='right',L='left')[arrow])
    s.put(2,1,2,'depot')
    # Mechanical Crafters mesh with a cog at their edge.
    s.put(1,4,2,'cogwheel',axis='z')
    s.put(1,4,3,'shaft',axis='z')
    s.put(1,4,4,'creative_motor',facing='north')
    for y in range(1,4):
        s.put(1,y,4,'minecraft:polished_deepslate' if y!=3 else 'minecraft:cut_copper')
    s.write(name)

s=Set()
for x,block in [(3,'copper_backtank'),(1,'bellwake:emergency_ascent')]:
    s.put(x,1,2,block,facing='north')
    if x==1:continue  # The emergency reserve fills on its own.
    s.put(x,2,2,'shaft',axis='y')
    s.put(x,3,2,'cogwheel',axis='y')
s.put(2,3,2,'cogwheel',axis='y')
s.put(2,4,2,'creative_motor',facing='down')
s.write('charging')

s=Set(7)
for y in range(1,6):
    for x in range(1,6):
        block = 'minecraft:light_blue_stained_glass' if y>3 else 'minecraft:blue_stained_glass'
        s.put(x,y,5,block)
    s.put(5,y,3,['bellwake:rusted_plating','bellwake:ochre_plating','bellwake:ochre_plating',
                   'bellwake:verdigris_plating','bellwake:ivory_plating'][y-1])
    s.put(1,y,4,'minecraft:prismarine_bricks')
s.put(5,6,3,'minecraft:cut_copper')
s.put(1,6,4,'minecraft:cut_copper')
s.put(3,1,3,'bellwake:iron_plating')
s.write('depth')

s=Set()
for x in range(5):
    for z in range(2,5):
        if (x,z)==(2,2):
            s.put(x,1,z,'minecraft:iron_trapdoor',facing='north',half='top',open='false',waterlogged='true')
        elif (x,z)==(3,2):
            s.put(x,1,z,'bellwake:pressure_relay',indicator='false',lit='false')
        else:
            s.put(x,1,z,'bellwake:verdigris_plating' if (x+z)%3==0 else 'bellwake:rusted_plating')
for x in (0,4):
    for y in (2,3):
        s.put(x,y,4,'bellwake:iron_plating')
s.put(2,2,4,'minecraft:barrel',facing='north')
s.write('hatch')

s=Set(7)
s.put(3,1,4,'minecraft:cut_copper')
for x in (1,2,4,5):
    s.put(x,1,2,'depot')
s.put(3,1,2,'minecraft:crafting_table')
for x in (1,5):
    s.put(x,1,5,'minecraft:polished_deepslate')
    s.put(x,2,5,'minecraft:cut_copper')
s.write('suiting_up')

# A survey ledge overlooking a broken hull. The barrel is four blocks east
# and four blocks north of the diver, two blocks below eye level.
s=Set(7)
for x,z in [(0,5),(1,5),(1,6),(0,6),(0,4),(2,6)]:
    s.put(x,1,z,'minecraft:prismarine')
for x in range(3,7):
    s.put(x,1,3,'bellwake:rusted_plating' if x!=4 else 'bellwake:verdigris_plating')
for z in range(3):
    s.put(6,1,z,'bellwake:iron_plating')
for x in (3,6):
    s.put(x,2,3,'bellwake:iron_plating')
s.put(3,1,2,'bellwake:ochre_plating')
s.put(5,1,1,'minecraft:barrel',facing='up')
s.write('sonar')

# A bulkhead and a cutaway of a flooded locker beneath a copper hatch.
s=Set()
for x in (2,4):
    for y in range(1,4):
        s.put(x,y,3,'bellwake:rusted_plating' if y==1 else 'bellwake:iron_plating')
s.put(3,3,3,'bellwake:ochre_plating')
for y,half in [(1,'lower'),(2,'upper')]:
    s.put(3,y,3,'minecraft:iron_door',facing='north',hinge='left',half=half,open='false')
for z in (1,2,3):
    s.put(0,1,z,'bellwake:verdigris_plating')
s.put(1,1,2,'bellwake:rusted_plating')
s.put(1,1,1,'minecraft:barrel',facing='north')
s.put(1,2,1,'minecraft:weathered_copper_trapdoor',facing='north',half='bottom',waterlogged='true',open='false')
s.write('claw')

# Separate the relay demonstration from the four independent switch targets.
s=Set()
for x in range(5):
    s.put(x,1,3,'bellwake:iron_plating')
s.put(4,2,3,'bellwake:pressure_relay',indicator='true',lit='false')
s.put(3,2,3,'minecraft:redstone_lamp',lit='false')
s.put(0,2,3,'minecraft:copper_bulb',lit='false')
s.put(4,1,1,'minecraft:lever',face='floor',facing='north')
s.put(2,1,1,'minecraft:stone_button',face='floor',facing='north')
s.put(0,1,1,'powered_toggle_latch',facing='south')
s.write('fork')

# Diving lanes share the same depth key. The diver's eyes line up with
# green, amber and red as the scene moves through the pressure warnings.
for suit in ('sounder','lineman','breaker'):
    s=Set(7)
    for y,colour in enumerate(('red','red','yellow','lime','lime'),1):
        s.put(5,y,4,'minecraft:'+colour+'_concrete')
        for x in range(1,6):
            s.put(x,y,6,'minecraft:'+('light_blue' if y>3 else 'blue')+'_stained_glass')
    s.put(5,6,4,'minecraft:cut_copper')
    if suit=='sounder':
        for x in (1,5):
            for z in (1,3):
                s.put(x,1,z,'minecraft:prismarine_bricks')
                s.put(x,2,z,'bellwake:verdigris_plating')
        s.put(1,1,4,'minecraft:barrel',facing='up')
    elif suit=='lineman':
        for y in range(1,5):
            s.put(1,y,4,'bellwake:iron_plating')
        s.put(1,5,4,'bellwake:pressure_relay',lit='false',indicator='true')
        s.put(2,5,4,'minecraft:redstone_lamp',lit='false')
        s.put(0,5,4,'bellwake:ochre_plating')
    else:
        for x,z in ((0,2),(0,3),(1,3),(1,4),(2,4)):
            s.put(x,1,z,'minecraft:deepslate')
        s.put(1,1,2,'minecraft:deepslate_iron_ore')
        s.put(1,2,2,'minecraft:deepslate_iron_ore')
        s.put(0,2,3,'minecraft:deepslate')
    s.write(suit+'_dive')

# Flooded service deck. Relay, lamp and hatch share the front row. The
# clutch sits on the relay, leaving both shaft ends accessible.
s=Set(7)
for x in range(1,6):
    for y in range(1,4):
        s.put(x,y,6,'minecraft:light_blue_stained_glass' if y==3 else 'minecraft:blue_stained_glass')
for x in range(1,6):
    s.put(x,1,4,'bellwake:iron_plating' if x%2 else 'bellwake:verdigris_plating')
s.put(2,1,3,'minecraft:barrel',facing='north')
s.put(3,1,3,'bellwake:ochre_plating')
s.put(4,1,3,'bellwake:rusted_plating')
s.put(2,2,3,'minecraft:iron_trapdoor',facing='north',half='bottom',waterlogged='true',open='false')
s.put(3,2,3,'bellwake:pressure_relay',indicator='true',lit='false')
s.put(4,2,3,'minecraft:redstone_lamp',lit='false')
s.put(5,1,3,'bellwake:rusted_plating')
s.put(5,2,3,'bellwake:iron_plating')
s.put(5,3,3,'creative_motor',facing='west')
s.put(3,3,3,'clutch',axis='x',powered='false')
for x in (2,4):
    s.put(x,3,3,'shaft',axis='x',waterlogged='true')
s.put(1,3,3,'cogwheel',axis='x',waterlogged='true')
s.write('relay')

# Cutaway shelf, open wreck lane and a separate face for the drill.
for name in ('ore_radar','mob_radar','pneumatic_drill'):
    s=Set(7)
    for x in range(1,6):
        for y in range(1,5):
            s.put(x,y,6,'minecraft:'+('light_blue' if y>2 else 'blue')+'_stained_glass')
    if name=='ore_radar':
        for x in range(1,6):
            for z in range(1,6):
                s.put(x,1,z,'minecraft:copper_ore' if (x,z) in ((4,1),(5,1),(4,2)) else 'minecraft:stone')
                s.put(x,2,z,'minecraft:andesite')
                if z>=4:s.put(x,3,z,'minecraft:prismarine_bricks')
    elif name=='mob_radar':
        for x in range(1,6):
            s.put(x,1,5,'bellwake:rusted_plating')
        for x in (1,5):
            for y in (2,3):s.put(x,y,5,'bellwake:verdigris_plating')
        s.put(5,1,4,'minecraft:barrel',facing='up')
    else:
        for x in (1,2):
            for z in (2,3,4):
                for y in (1,2):
                    s.put(x,y,z,'minecraft:deepslate_iron_ore' if (x,y,z)==(2,2,3) else 'minecraft:deepslate')
    s.write(name)

# Use the actual machine recipes to lay out the crafter faces in the tutorial.
import json
for tool in ('pneumatic_drill','sonar','hydraulic_claw','repair_fork'):
    recipe=Path(__file__).parent / ('res/data/bellwake/recipe/mechanical_'+tool+'.json')
    rows=json.loads(recipe.read_text())['pattern']
    s=Set()
    for j,row in enumerate(rows):
        for i,symbol in enumerate(row):
            if symbol!=' ':
                s.put(3-i,3-j,2,'mechanical_crafter',facing='north',pointing=('right','down','left')[i])
    s.put(2,1,2,'depot')
    s.put(0,3,2,'cogwheel',axis='z')
    s.put(0,3,3,'shaft',axis='z')
    s.put(0,3,4,'creative_motor',facing='north')
    s.put(0,2,4,'minecraft:cut_copper')
    s.put(0,1,4,'minecraft:polished_deepslate')
    s.write('mechanical_'+tool)

# Smallest routed crafter wall for the relay. A single side drive feeds all three.
s=Set()
for x in (1,2,3):
    s.put(x,2,2,'mechanical_crafter',facing='north',pointing=('left','down','right')[x-1])
s.put(2,1,2,'depot')
s.put(0,2,2,'cogwheel',axis='z')
s.put(0,2,3,'shaft',axis='z')
s.put(0,2,4,'creative_motor',facing='north')
s.put(0,1,4,'minecraft:cut_copper')
s.write('relay_wall')

s=Set(7)
s.put(3,1,3,'mechanical_saw',facing='up',axis_along_first='false')
s.put(3,1,4,'shaft',axis='z')
s.put(3,1,5,'creative_motor',facing='north')
for x in (1,5):s.put(x,1,3,'depot')
for x in (0,6):
    s.put(x,1,5,'bellwake:iron_plating')
    s.put(x,2,5,'minecraft:lantern')
s.write('shipyard')

# Winch over a clear shaft, exposed intake, short service platform and a salvage bed.
s=Set(9)
for x in (1,7):
    for y in range(1,8):
        s.put(x,y,4,'bellwake:'+('ochre' if y in (2,6) else 'iron')+'_plating')
    s.put(x,9,4,'minecraft:lantern')
for x in range(1,8):
    s.put(x,8,4,'bellwake:bell_winch' if x==4 else 'creative_motor' if x==7 else 'shaft',
          **({'facing':'north','finish':'black'} if x==4 else {'facing':'west'} if x==7 else {'axis':'x'}))
    for z in (6,7):
        s.put(x,5,z,'minecraft:dark_oak_planks')
    s.put(x,6,7,'minecraft:iron_bars',east=str(x<7).lower(),west=str(x>1).lower())
for x in (1,7):
    s.put(x,5,5,'bellwake:ochre_plating')
for x,z in ((1,2),(7,2),(2,7),(6,7)):
    s.put(x,1,z,'minecraft:prismarine_bricks')
s.put(5,1,2,'minecraft:barrel',facing='up')
s.write('bell_dock')

def door(s,x,y,z,door_id,facing):
    s.put(x,y,z,'bellwake:'+door_id,facing=facing,open='false')
    if door_id!='deck_hatch':
        s.put(x,y-2,z,'creative_motor',facing='up')
        s.put(x,y-1,z,'shaft',axis='y')

for door_id in ('deck_hatch','pressure_gate','hadal_vault','cargo_gate'):
    s=Set(9)
    door(s,4,1 if door_id=='deck_hatch' else 3,4,door_id,'north')
    s.write(door_id+'_demo')

s=Set(9)
for z,facing in ((2,'north'),(6,'south')):
    door(s,4,4,z,'pressure_gate',facing)
for z in range(3,6):
    for x in range(3,6):
        s.put(x,3,z,'bellwake:airlock_drain' if x==z==4 else 'bellwake:iron_plating')
        s.put(x,7,z,'minecraft:glass')
    for x in (2,6):
        for y in range(4,7):
            s.put(x,y,z,'minecraft:glass')
s.put(4,2,4,'mechanical_pump',facing='down')
s.put(4,1,4,'fluid_pipe',up='true',west='true')
s.put(3,1,4,'fluid_pipe',east='true',west='true')
s.put(2,1,4,'fluid_pipe',east='true',west='true')
s.put(5,2,4,'cogwheel',axis='y')
s.put(5,1,4,'creative_motor',facing='up')
for y in range(1,5):
    s.put(1,y,4,'fluid_tank')
s.write('airlock_drain_demo')
