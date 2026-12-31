"""Run after ship.py. Check the city route and the precision data used in old and new saves."""
import json
import city
import north_line
import vault
import districts
import railway
import stations
import freight
import ship
from sections import RES


def clear(s,x,y,z):
    assert s.get(x,y,z) in (None,'water'), (x,y,z,s.get(x,y,z))


def check_city():
    s=city.build(ship.Ship())
    for y in (7,8,9):
        for z in range(69):
            clear(s,0,y,z)
        for x in range(65):
            for z in (0,52):
                clear(s,x,y,z)
        for z in range(-5,53):
            clear(s,64,y,z)
    for y in (2,3,4,6):
        clear(s,64,y,-5)
    for z in range(-9,-4):
        clear(s,64,3,z)
    assert s.get(65,5,-5)==city.RELAY
    assert s.get(64,5,-5).startswith('iron_trapdoor')
    assert s.loot[64,2,-9]=='bellwake:chests/pump_shift'
    assert all(s.get(0,5,z) is None for z in range(24,40))
    extra=north_line.build(ship.Ship())
    # Extending the first preview must leave the pump chamber, its relay
    # and the contents of every old chest untouched.
    assert not s.loot.keys() & extra.blocks.keys()
    assert not any(60<=x<=68 and -10<=z<=-4 for x,y,z in extra.blocks)
    assert s.loot[18,15,-5]=='bellwake:chests/fare_box'
    assert s.loot[61,6,11]=='bellwake:chests/governor'
    assert extra.loot=={(-59,6,10):'bellwake:chests/nursery',
                        (26,6,-69):'bellwake:chests/recital',
                        (-69,7,-15):'bellwake:chests/seed_bank',
                        (-15,26,-49):'bellwake:chests/caretaker'}
    s.blocks.update(extra.blocks)
    s.signs.update(extra.signs)
    s.loot.update(extra.loot)
    for y in (7,8,9):
        for x in range(-64,65):
            clear(s,x,y,0)
            clear(s,x,y,-60)
        for x in (-64,0,64):
            # The original switchboard has a lintel at y=9.
            for z in range(-60,-7 if x==64 and y==9 else 1):
                clear(s,x,y,z)
    for y in range(7,37):
        clear(s,0,y,-61)
    for y in (11,12,13,21,22,23):
        for x in range(-17,18):
            clear(s,x,y,-61)
    assert s.get(-70,12,-13)==city.RELAY
    assert s.get(-69,12,-13).startswith('iron_trapdoor')
    for y in range(7,16):
        if y!=12:clear(s,-69,y,-13)
    clear(s,-69,8,-15)
    clear(s,-15,27,-49)
    assert s.get(-31,26,-52)==city.RELAY
    for x in range(-30,-16):
        if x in (-29,-23,-17):
            assert s.get(x,27,-52)=='redstone_lamp'
            assert s.get(x,26,-51).startswith('iron_trapdoor')
            clear(s,x,27,-50)
        else:
            assert s.get(x,26,-52).startswith('repeater[facing=west,delay=4')
            for y,z in ((25,-52),(27,-52),(26,-53),(26,-51)):
                assert s.get(x,y,z) not in (None,'water')
    for (x,y,z),state in extra.blocks.items():
        if state.endswith(('_coral','_coral_fan')) or state.startswith('sea_pickle'):
            assert s.get(x,y-1,z) not in (None,'water')
    works=vault.build(ship.Ship())
    assert not works.blocks.keys() & (s.loot.keys() | extra.loot.keys())
    for p in ((65,5,-5),(-70,12,-13),(-31,26,-52)):
        assert p not in works.blocks
    s.blocks.update(works.blocks)
    check_desks(s,works)
    check_railway(s)
    check_freight(s)
    assert not any('creative_' in state for state in s.blocks.values())
    for x in range(68,71):
        assert s.get(x,6,-2)=='create:water_wheel[facing=west]'
        assert s.get(x,5,-1)=='magma_block' and s.get(x,6,-1)=='bubble_column[drag=true]'
    assert s.get(67,6,-2).startswith('create:large_cogwheel[axis=x')
    assert s.get(67,5,-3).startswith('create:cogwheel[axis=x')
    assert works.loot=={(0,32,4):'bellwake:chests/clock_vault'}
    for x in range(-69,63):
        assert 'shaft' in s.get(x,3,0)
        if x<-5:assert 'shaft' in s.get(x,3,1)
    for x,n in ((4,1),(-4,2),(0,3)):
        assert 'note='+str(n) in s.get(x,31,16)
        assert 'desk_bell' in s.get(x,32,16)
        assert sum(s.get(x+i,30,17)==city.WHITE for i in (-1,0,1))==n
    for x in (0,1):
        for y in range(31,34):
            for z in range(5,16):
                if z==12:assert 'linear_chassis' in s.get(x,y,z)
                else:clear(s,x,y,z)
    for y in range(6,33):
        clear(s,0,y,-4)
    clear(s,0,33,4)
    for y in range(8,12):
        clear(s,-71,y,-15)
    # Once the pipe has taken the source, only the bottom may be wet.
    for i,j in ((1,0),(-1,0),(0,1),(0,-1)):
        assert s.get(-71+i,11,-15+j) in (city.GLASS,'create:brass_encased_shaft[axis=y]')
    assert 'encased_fluid_pipe' in s.get(-71,12,-15)
    remaining={pos for pos,state in s.blocks.items() if state!='water'}
    todo=[remaining.pop()]
    for x,y,z in todo:
        for pos in ((x-1,y,z),(x+1,y,z),(x,y-1,z),(x,y+1,z),(x,y,z-1),(x,y,z+1)):
            if pos in remaining:
                remaining.remove(pos)
                todo.append(pos)
    assert not remaining, list(remaining)[:5]


def check_freight(s):
    line=freight.build(ship.Ship())
    assert not any(s.get(*p) not in (None,'water') for p in line.blocks)
    assert len(line.loot)==1 and line.loot[-11,27,32]=='bellwake:chests/freight_dividend'
    assert sum(v.startswith('create:track[') for v in line.blocks.values())==210
    assert sum(v.startswith('create:small_bogey') for v in line.blocks.values())==2
    for p in line.signs:
        x,y,z=p
        dx,dz=ship.DIRS[line.get(*p).split('facing=')[1].split(',')[0]]
        assert line.get(x-dx,y,z-dz) not in (None,'water'),p
    for n,(x,z,u,v,*_) in enumerate(railway.STOPS):
        def get(i,h,j):return line.get(x+v*i+u*j,h+freight.RISE,z-u*i+v*j)
        assert get(-5,16,4)=='create:track_station'
        assert '_postbox[' in get(-3,16,4)
        assert get(3,16,4).startswith(f'bellwake:freight_desk[role={n},')
        assert get(3,17,4)==districts.BELL
        assert get(-7,16,4).startswith('comparator[')
        if n:
            assert get(5,18,4).startswith('create:analog_lever')
            assert sum(get(i,16,3).startswith('barrel[') for i in range(-11,-7))==(0,3,4,2)[n]
        else:
            assert get(0,17,4)==districts.BELL
            assert get(-11,17,4)==districts.BOLT
            assert all(get(i,16,j).startswith('barrel[') for i in range(-1,3) for j in (-1,1))


def check_railway(s):
    rail=railway.build(ship.Ship())
    assert len(railway.STOPS)==4
    for p,state in rail.blocks.items():
        if s.get(*p) not in (None,'water'):
            # Only the swim wells may cut into the existing city.
            assert state=='water' and p[1]==11 and s.get(*p) in (city.BLUE,city.BRASS)
    s.blocks.update(rail.blocks)
    halls=stations.build(ship.Ship())
    assert len(halls.loot)==4
    for p,state in halls.blocks.items():
        assert p not in s.loot and p not in rail.signs
        orig=s.get(*p)
        if p not in rail.blocks:assert orig in (None,'water'),(p,orig)
        else:assert not orig.startswith(('create:track','create:small_bogey','bellwake:rail_dispatch','create:desk_bell'))
    for p in halls.signs:
        x,y,z=p
        face=halls.get(*p).split('facing=')[1].split(',')[0]
        dx,dz=ship.DIRS[face]
        assert halls.get(x-dx,y,z-dz) not in (None,'water') or s.get(x-dx,y,z-dz) not in (None,'water'),p
    for n,(x,z,u,v,*_) in enumerate(railway.STOPS):
        def at(i,h,j):return x+v*i+u*j,h,z-u*i+v*j
        assert halls.loot[at(-11,16,4)]=='bellwake:chests/'+stations.MAIL[n]
        assert halls.get(*at(-3,17,3))==districts.BELL
        for i in range(-15,16):
            for j in range(-1,2):
                for h in range(13,20):assert at(i,h,j) not in halls.blocks
        assert halls.get(*at(-8,16,4))=='redstone_lamp'
        assert halls.get(*at(-7,16,4)).startswith('comparator[')
        assert halls.get(*at(-11,17,4))==districts.BOLT
        assert halls.get(*at(-10,17,4))==districts.BOLT
    s.blocks.update(halls.blocks)
    assert sum(v.startswith('create:track[') for v in rail.blocks.values())==210
    assert sum(v.startswith('create:small_bogey') for v in rail.blocks.values())==2
    for x,z,u,v,name,*rest in railway.STOPS:
        for i in range(-8,9):
            a,b=x+v*i,z-u*i
            assert s.get(a,13,b).startswith('create:track[')
            assert s.get(a+2*u,15,b+2*v)==city.GOLD
            for y in (16,17,18):clear(s,a+2*u,y,b+2*v)
        assert s.get(x-5*v+4*u,16,z+5*u+4*v)=='create:track_station'
        if z!=28:
            for y in range(6,19):
                clear(s,x+4*u,y,z+4*v)
    assert s.get(0,17,32)==districts.BELL
    for z in range(27,30):
        for y in (16,17):clear(s,0,y,z)


def check_desks(s,works):
    additions=ship.Ship()
    districts.south(additions)
    districts.north(additions)
    assert not additions.blocks.keys() & works.blocks.keys()
    assert not additions.blocks.keys() & (s.loot.keys()-additions.loot.keys())
    assert all(s.get(*p)==v for p,v in additions.blocks.items())
    for role,(x,y,z) in enumerate(((16,15,-5),(59,6,11),(-61,6,10),(24,6,-69))):
        assert s.get(x,y,z).startswith(f'bellwake:claim_desk[role={role},')
        assert s.get(x,y+1,z)==districts.BELL
        assert s.loot[x+2,y,z]=='bellwake:chests/'+districts.PRIZES[role]
        for dx in (2,3):assert s.get(x+dx,y+1,z)==districts.BOLT
        assert s.get(x+3,y+2,z)=='create:mechanical_bearing[facing=down]'
        assert s.get(x+3,y+3,z).startswith('create:copper_valve_handle')
        for dz in (-1,1):clear(s,x+3,y+1,z+dz)
    for x,n in ((14,2),(16,4),(18,1)):
        assert sum(s.get(x,14,z)==city.WHITE for z in range(1,5))==n
        assert s.get(x,18,0).startswith('create:analog_lever[face=ceiling')
        clear(s,x,17,0)
        for dx,dz in ship.DIRS.values():assert s.get(x+dx,18,dz) not in (None,'water')
    for x in (51,54,57):
        assert s.get(x,8,11)==city.RELAY
        assert 'gearshift' in s.get(x,7,11) and 'cogwheel' in s.get(x+1,7,11)
    for x in (-67,-64):
        assert 'hand_crank' in s.get(x-1,8,10)
        assert 'mechanical_pump' in s.get(x,7,10) and 'fluid_tank' in s.get(x+1,7,10)
    for n,key in enumerate((0,2,1,2,0)):
        assert s.get(18+n,8,-70)==s.get(20+key*2,5,-65)
    for (x,y,z),text in s.signs.items():
        assert len(text)==4
        facing=s.get(x,y,z).split('facing=')[1].split(',')[0]
        dx,dz=ship.DIRS[facing]
        assert s.get(x-dx,y,z-dz) not in (None,'water')


def check_profiles():
    profiles={e['name']:e for e in json.loads((RES/'bellwake/wreck_sections.json').read_text())}
    for key,data in profiles.items():
        assert data['edges'] and (bool(data.get('planes'))!=bool(data.get('solids'))),key
    def test(name,p,expected):
        part=profiles['wreck_'+name]
        hit=any(all(sum(a*b for a,b in zip(face,p))>=face[3] for face in solid) for solid in part['solids'])
        collision=any(all(b[i]<=p[i]<=b[i+3] for i in range(3)) for b in part['boxes'])
        assert hit==collision==expected,(name,p,hit,collision)
    test('paddle_axle',(.96,.5,.5),True)
    test('paddle_axle',(.96,.72,.72),False)
    test('paddle_axle',(.83,.72,.72),True)
    test('paddle_axle',(.83,.9,.9),False)
    test('cabin_chair',(.5,.21,.265),False)
    test('cabin_chair',(.14,.21,.265),True)
    test('cabin_dinner',(.1,.55,.52),False)
    test('cabin_dinner',(.49,.52,.51),True)
    s=ship.make('cable')
    for x in (-2,2):
        for y in range(10,22):
            assert s.get(x,y,83).startswith('bellwake:wreck_winch_')
    assert not any(v.startswith('chain') and p[2]>=75 and p[1]>=9 for p,v in s.blocks.items())


if __name__=='__main__':
    check_city()
    check_profiles()
    print('City routes and fittings passed')
