"""Rebuild the Bellwake structure templates with Python 3, NumPy and Pillow."""
from pathlib import Path
from random import Random
from struct import pack
import gzip


ROOT = Path(__file__).resolve().parents[1] / 'res/data/bellwake/structure/large'
SHIPS = {'tug': ('salvage_tug', 74041, 3), 'liner': ('ocean_liner_waterline', 85281, 5),
         'survey': ('survey_submarine', 45061, 3), 'cable': ('cable_layer', 26019, 4),
         'paddle': ('paddle_steamer', 12651, 5)}
DIRS = {'north': (0,-1), 'south': (0,1), 'east': (1,0), 'west': (-1,0)}


class Ship:
    def __init__(self, seed=0):
        self.blocks = {}
        self.loot = {}
        self.signs = {}
        self.rng = Random(seed)

    def get(self, x, y, z):
        return self.blocks.get((x,y,z))

    def set(self, x, y, z, state):
        pos = x,y,z
        if pos in self.loot:
            raise ValueError(f'Overwriting a chest at {pos} with {state}')
        if state in ('air','minecraft:air',None):
            raise ValueError('Use explicit source water for flooded rooms')
        self.blocks[pos] = state

    def fill(self, x0,y0,z0,x1,y1,z1,state):
        assert x0<=x1 and y0<=y1 and z0<=z1
        for y in range(y0,y1+1):
            for z in range(z0,z1+1):
                for x in range(x0,x1+1):
                    self.set(x,y,z,state)

    def chest(self, x, y, z, loot, facing='north'):
        assert loot in ('bridge','engine_room','purser','provisions','cargo','listening_post','cable_office','ticket_booth')
        self.set(x,y,z,f'chest[facing={facing},type=single]')
        self.loot[x,y,z] = 'bellwake:chests/' + loot

    def palette_entry(self, pos):
        state = self.blocks[pos]
        name, _, properties = state.partition('[')
        props = dict(p.split('=') for p in properties.rstrip(']').split(',') if p)
        if name.endswith(('_slab','_stairs','_trapdoor','_pane','_fence','_wall',
                          '_coral','_coral_fan','_coral_wall_fan','_lantern','_grate')) or name in (
                          'chest','chain','iron_bars','glass_pane','ladder','lantern','sea_pickle',
                          'lightning_rod','conduit','scaffolding','pointed_dripstone'):
            props['waterlogged'] = 'true'
        x,y,z = pos
        if name == 'iron_bars' or name.endswith(('_pane','_fence')):
            for d,(dx,dz) in DIRS.items():
                nb = (self.get(x+dx,y,z+dz) or 'water').split('[')[0]
                connect = nb not in ('water','chain','lantern','soul_lantern','seagrass','sea_pickle',
                                     'lightning_rod','ladder') and not nb.endswith(
                                     ('_coral','_fan','_slab','_stairs','_trapdoor'))
                props.setdefault(d, str(connect).lower())
        return (name if ':' in name else 'minecraft:'+name), tuple(sorted(props.items()))


# Structure entities also use TAG_Byte flags and TAG_Double positions.
# A Minecraft structure's keys and registry IDs are all ASCII.
def string(value):
    raw = value.encode('ascii')
    return pack('>H', len(raw)) + raw


def nbt(value):
    if type(value) is bool:
        return 1, pack('>b', value)
    if type(value) is float:
        return 6, pack('>d', value)
    if type(value) is int:
        return 3, pack('>i', value)
    if type(value) is str:
        return 8, string(value)
    if type(value) is list:
        parts = [nbt(v) for v in value]
        kind = parts[0][0] if parts else 10
        assert all(t == kind for t, _ in parts)
        return 9, pack('>Bi', kind, len(parts)) + b''.join(p for _,p in parts)
    if type(value) is dict:
        data = bytearray()
        for k,v in value.items():
            tag, payload = nbt(v)
            data.extend(bytes([tag]) + string(k) + payload)
        return 10, bytes(data) + b'\x00'
    raise ValueError(value)


def make(kind):
    s = Ship(SHIPS[kind][1])
    import importlib, angles
    importlib.import_module(kind).build(s)
    angles.finish(s,kind)
    import topsides
    topsides.BUILDERS[kind](s)
    import curved
    curved.BUILDERS[kind](s)
    import cabins
    cabins.BUILDERS[kind](s)
    return s


def export(kind):
    name, _, count = SHIPS[kind]
    s = make(kind)
    assert len(s.loot) == count, s.loot
    write_template(s,ROOT,name)


def write_template(s,folder,name,origin=None,positions=None):
    selected = s.blocks if positions is None else positions
    axes = list(zip(*selected))
    start = list(map(min, axes)) if positions is None else list(origin)
    size = [max(axis)-lo+1 for axis,lo in zip(axes,start)]
    if origin is None:
        assert start[1:] == [0,0] and max(size) <= 121
    elif positions is None:
        assert start == list(origin),start
    else:
        assert all(min(axis)>=lo for axis,lo in zip(axes,start)) and max(size[::2])<=16
    palette, blocks = {}, []
    for pos in sorted(selected, key=lambda p:(p[1],p[2],p[0])):
        key = s.palette_entry(pos)
        entry = {'pos':[v-lo for v,lo in zip(pos,start)], 'state':palette.setdefault(key,len(palette))}
        if pos in s.loot:
            entry['nbt'] = {'id':'minecraft:chest','LootTable':s.loot[pos]}
        if pos in s.signs:
            assert 'wall_sign' in key[0]
            entry['nbt'] = {'id':'minecraft:sign','front_text':{'messages':s.signs[pos],'color':'black'}}
        blocks.append(entry)
    states = [{'Name':k, **({'Properties':dict(p)} if p else {})} for k,p in palette]
    tag, data = nbt({'DataVersion':3955, 'size':size, 'entities':[], 'palette':states, 'blocks':blocks})
    folder.mkdir(parents=True, exist_ok=True)
    with (folder / (name+'.nbt')).open('wb') as f:
        with gzip.GzipFile(filename='',fileobj=f,mode='wb',mtime=0) as output:
            output.write(bytes([tag])+string('')+data)
    if positions is None: print(name,size,len(blocks),'blocks',len(states),'states',s.loot)


if __name__ == '__main__':
    import angles
    for key in SHIPS:
        export(key)
    import city, north_line
    folder=ROOT.parent/'city'
    south=city.build(Ship())
    write_template(south,folder,'south_gate',(-24,1,-20))
    north=north_line.build(Ship())
    write_template(north,folder,'north_line',(-86,1,-74))
    south.blocks.update(north.blocks)
    south.loot.update(north.loot)
    south.signs.update(north.signs)
    import vault
    works=vault.build(Ship())
    write_template(works,folder,"clockworks",(-72,2,-16))
    south.blocks.update(works.blocks)
    south.loot.update(works.loot)
    import railway
    rail=railway.build(Ship())
    import stations
    halls=stations.build(Ship())
    write_template(halls,folder,'stations',(-44,12,-45))
    assert not halls.blocks.keys() & rail.signs.keys()
    rail.blocks.update(halls.blocks)
    rail.signs.update(halls.signs)
    rail.loot.update(halls.loot)
    write_template(rail,folder,'railway',(-44,1,-45))
    assert not rail.blocks.keys() & (south.loot.keys() | south.signs.keys() | works.blocks.keys())
    south.blocks.update(rail.blocks)
    south.signs.update(rail.signs)
    south.loot.update(rail.loot)
    import freight
    goods=freight.build(Ship())
    assert not any(south.get(*p) not in (None,'water') for p in goods.blocks)
    write_template(goods,folder,'freight',(-44,11,-45))
    south.blocks.update(goods.blocks)
    south.signs.update(goods.signs)
    south.loot.update(goods.loot)
    write_template(south,folder,'bellwake',(-86,1,-74))
    # Worldgen centers the station at chunk (8,8). Resolve connected states
    # against the complete city, including neighbours across a tile boundary.
    tiles={}
    for pos in south.blocks:
        x,y,z=pos
        tiles.setdefault(((x+8)//16,(z+8)//16),[]).append(pos)
    for (dx,dz),positions in tiles.items():
        write_template(south,folder/'tiles',f'{dx}_{dz}',(16*dx-8,1,16*dz-8),positions)
    # Targeted upgrade for earlier cities. Leave the original pump circuit,
    # vault and loot intact, including previously opened containers.
    import districts
    rooms=Ship()
    districts.south(rooms)
    districts.north(rooms)
    assert not rooms.blocks.keys() & works.blocks.keys()
    assert all(south.get(*p)==state for p,state in rooms.blocks.items())
    write_template(rooms,folder,'rooms',(-77,5,-70))
    angles.write()
