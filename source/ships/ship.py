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


# The templates use only TAG_Int, TAG_String, TAG_List and TAG_Compound.
# A Minecraft structure's keys and registry IDs are all ASCII.
def string(value):
    raw = value.encode('ascii')
    return pack('>H', len(raw)) + raw


def nbt(value):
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
    import shell, rooms
    chunks=shell.compile_mesh(kind)
    rooms.fit(s,kind,shell.LENGTH[kind],chunks)
    shell.install(s,kind,chunks)
    return s


def export(kind):
    name, _, count = SHIPS[kind]
    s = make(kind)
    assert len(s.loot) == count, s.loot
    axes = list(zip(*s.blocks))
    start = list(map(min, axes))
    size = [max(axis)-lo+1 for axis,lo in zip(axes,start)]
    assert start[1:] == [0,0] and max(size) <= 121
    palette, blocks = {}, []
    for pos in sorted(s.blocks, key=lambda p:(p[1],p[2],p[0])):
        key = s.palette_entry(pos)
        entry = {'pos':[v-lo for v,lo in zip(pos,start)], 'state':palette.setdefault(key,len(palette))}
        if pos in s.loot:
            entry['nbt'] = {'id':'minecraft:chest','LootTable':s.loot[pos]}
        blocks.append(entry)
    states = [{'Name':k, **({'Properties':dict(p)} if p else {})} for k,p in palette]
    tag, data = nbt({'DataVersion':3955, 'size':size, 'entities':[], 'palette':states, 'blocks':blocks})
    ROOT.mkdir(parents=True, exist_ok=True)
    with (ROOT / (name+'.nbt')).open('wb') as f:
        with gzip.GzipFile(filename='',fileobj=f,mode='wb',mtime=0) as output:
            output.write(bytes([tag])+string('')+data)
    print(name,size,len(blocks),'blocks',len(states),'states',s.loot)


if __name__ == '__main__':
    import shell
    for key in SHIPS:
        export(key)
    shell.finish()
