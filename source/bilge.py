"""Bake dry volumes in pump-local coordinates, including rotated Sounding Stations."""
from outpost import b,put,line,iron,brass,green,wood,template,Path
from station import box,housing,model,variants,assets,write,directions
import json,math

def stack(x,z,sign):
    face='east' if sign==1 else 'west'
    view='north' if z>0 else 'south'
    tag=dict(id='bellwake:bilge_pump')
    put(x,1,z,'bellwake:bilge_pump',tag,facing=face)
    put(x+sign,1,z,'create:hand_crank',facing=face)
    put(x,2,z,'bellwake:pressure_gauge',facing=view)
    put(x,3,z,'bellwake:emergency_beacon',facing=view)
    return tag

def safety(wall):
    # The shutter shaft faces the aisle. Only the large, uninterrupted bays
    # have rolls. Corner lights, crane drive and glass remain in their own cells.
    bays={10:[(7,5),(11,5),(15,5),(18,0)],
          5:[(-9,5),(9,5),(-1,7),(1,7),(-12,0),(12,0)],
         -4:[(-2,9),(1,9),(-9,0)]}[wall]
    for x,d in bays:
        for z in (-d,d) if d else (0,):
            facing=b[x,3,z][1]['facing']
            dx,dz,view={'north':(0,1,'south'),'south':(0,-1,'north'),
                        'east':(-1,0,'west'),'west':(1,0,'east')}[facing]
            assert b[x,4,z][0].endswith('_plating') and b[x+dx,4,z+dz][0]=='minecraft:air',(x,4,z)
            put(x,4,z,'bellwake:emergency_shutter',dict(id='bellwake:emergency_shutter'),facing=view)
            put(x+dx,4,z+dz,'create:hand_crank',facing=view)
    for (x,y,z),(name,_,_) in list(b.items()):
        if y==5 and name=='minecraft:sea_lantern':
            assert (x,6,z) in b and b[x,6,z][0]!='minecraft:air',(x,6,z)
            # Cap the old recess and hang the cage below the beam. Leave three
            # blocks of headroom and keep the rotor clear of the pressure hull.
            assert b[x,y-1,z][0]=='minecraft:air',(x,y,z)
            put(x,y,z,iron)
            put(x,y-1,z,'bellwake:emergency_light',dict(id='bellwake:emergency_light'))
    # The strapped supply barrel is also the console pedestal. The chart desk,
    # dry landing tile, tap, existing crates and the moon pool all stay clear.
    x,z=(9,4) if wall==10 else (1,3)
    assert b[x,1,z][0] in ('minecraft:air','minecraft:dark_oak_planks') and b[x,2,z][0]=='minecraft:air'
    put(x,1,z,'barrel',dict(id='minecraft:barrel',LootTable='bellwake:chests/damage_control',
        CustomName='{"text":"Emergency stores"}'),facing='north')
    put(x,2,z,'bellwake:pressure_console',facing='north')

def instruments(wall,z):
    # Leave the boarding side crank at the original service position. On
    # the far side the wheel sits inline, with the crank on its exposed axle.
    sign=-1 if wall==-4 else 1
    face='east' if sign==1 else 'west'
    x=wall+2*sign
    assert b[x,1,z][0]=='create:hand_crank' and b[x+sign,1,z][0]=='minecraft:air'
    put(x,1,z,'bellwake:reserve_flywheel',dict(id='bellwake:reserve_flywheel'),facing=face,lit='false')
    put(x+sign,1,z,'create:hand_crank',facing=face)
    # Return the survey desk one block into the aisle. Nothing sits in
    # front of the reels and the rear crank can be reached from the well.
    x,d={10:(14,3),5:(10,2),-4:(-7,-3)}[wall]
    assert b[x,2,d][0]==b[x+1,2,d][0]=='minecraft:air'
    assert b[x,1,d][0]=='minecraft:air'
    put(x,1,d,wood if wall==5 else 'create:brass_casing')
    put(x,2,d,'bellwake:black_box_reader',dict(id='bellwake:black_box_reader'),facing='west',lit='false')
    put(x+1,2,d,'create:hand_crank',facing='east')

def partition(wall,interior):
    # Leave the chart table, pressure tap, swim well, suit stand and vault drive intact.
    z=-2 if wall==10 else 2
    for k in range(-8,9):
        for y in range(1,6):
            if b.get((wall,y,k),('',))[0]=='minecraft:air':
                put(wall,y,k,brass if y==4 else iron)
    for k in range(-1,2):
        for j in range(3):
            if k==j==0:
                put(wall,1,0,'bellwake:pressure_gate',dict(id='bellwake:bulkhead',OpenTarget=True),facing='east',open='true')
            else:put(wall,j+1,k,'bellwake:bulkhead_section',facing='east',open='true',row=str(j),column=str(2-k))
    rooms=[]
    for sign in (-1,1):
        x=wall+sign
        rooms.append((x,z,sign,stack(x,z,sign),lambda X,s=sign:(X-wall)*s>0 and (wall!=-4 or X<4)))
    if wall==-4:
        rooms.append((6,2,1,stack(6,2,1),lambda X:X>4))
    safety(wall)
    instruments(wall,z)
    # A waterlogged lamp outside the pump survey can refill a drained room.
    assert all(p in interior for p,(name,_,_) in b.items() if name=='bellwake:emergency_light')
    for (x,z,sign,tag,inside),number in zip(rooms,{10:[1,2],5:[3,2],-4:[2,4,5]}[wall]):
        def local(p):
            X,Y,Z=p
            return 32+sign*(X-x) | ((32+sign*(Z-z))<<6) | ((Y+31)<<12)
        cells={p for p in interior if inside(p[0])}
        skin=set()
        for X,Y,Z in cells:
            for dx,dy,dz in [(1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0),(0,-1,0)]:
                q=X+dx,Y+dy,Z+dz
                if q not in cells and b[q][0]!='minecraft:water':skin.add(q)
        assert 0<len(cells)<=1600
        tag.update(Compartment=number,Cells=sorted(map(local,cells)),Skin=sorted(map(local,skin)))
        print('Bilge',wall,x,len(cells),len(skin))
def models():
    parts=[]
    # Recesses for the shaft socket and brass drive bosses.
    housing(parts)
    for k,a,z in [('dark',2,.95),('brass',3,.6),('iron',4,.4),('dark',5,.2)]:
        box(parts,k,a,a,z,16-a,16-a,1.5,'north up down west east')
    model('bilge_pump',parts)
    variants('bilge_pump',[({},'bilge_pump')],'bilge_pump')
    for on in [False,True]:
        parts=[]
        housing(parts)
        for y in (3,7,11):
            box(parts,'dark',2,y-.5,.85,14,y+2.5,1.5)
            box(parts,'red' if on else 'screen',2.5,y,.45,13.5,y+2,.85)
            box(parts,'amber' if on else 'iron',3,y+.5,.2,13,y+1.5,.45)
        model('emergency_beacon'+('_on' if on else ''),parts)
    variants('emergency_beacon',[(dict(lit=on),'emergency_beacon'+('_on' if on else '')) for on in (False,True)],'emergency_beacon_on')
    states={}
    for i in range(16):
        parts=[]
        housing(parts)
        for y,w in enumerate((6,8,10,12,12,12,12,12,12,10,8,6),2):
            x=8-w/2
            box(parts,'brass',x,y,.75,16-x,y+1,1.5)
            if y in (2,13):continue
            box(parts,'dark',x+.75,y,.55,15.25-x,y+1,.75)
        def radial(k,t,r,size,depth):
            a=math.radians(70-140*t)
            x=8+r*math.sin(a);y=7+r*math.cos(a)
            box(parts,k,x-size,y-size,depth,x+size,y+size,depth+.09,'north')
        for n in range(9):radial('mint' if n==0 else 'red' if n>=7 else 'light',n/8,4.5,.38,.43)
        for n in range(9):radial('gold',i/15,.47*n,.32,.26-n*.01)
        box(parts,'brass',7.25,6.25,.04,8.75,7.75,.16)
        box(parts,'mint' if not i else 'red',6.5,4,.24,9.5,4.7,.55)
        key='pressure_gauge_'+str(i)
        model(key,parts)
        for j,face in enumerate(directions):
            states[f'facing={face},power={i}']=dict(model='bellwake:block/'+key,y=j*90)
    write('blockstates/pressure_gauge.json',dict(variants=states))
    write('models/item/pressure_gauge.json',dict(parent='bellwake:block/pressure_gauge_7'))
def resources():
    data=Path('res/data/bellwake')
    recipes={'bilge_pump':['create:fluid_pipe','create:cogwheel','create:mechanical_pump','create:shaft','bellwake:reinforced_plate'],
        'pressure_gauge':['bellwake:pressure_glass','create:brass_sheet','create:electron_tube','minecraft:comparator','create:brass_casing'],
        'emergency_beacon':['minecraft:red_stained_glass','create:brass_sheet','minecraft:redstone_lamp','minecraft:note_block','create:andesite_casing']}
    for key,items in recipes.items():
        obj=json.loads((data/'recipe/trench_sonar.json').read_text())
        for a,item in zip('ABCDE',items):obj['key'][a]['item']=item
        obj['result']['id']='bellwake:'+key
        (data/f'recipe/{key}.json').write_text(json.dumps(obj,indent=2)+'\n')
        (data/f'loot_table/blocks/{key}.json').write_text((data/'loot_table/blocks/iron_plating.json').read_text().replace('iron_plating',key))
    for path in ('minecraft/tags/block/mineable/pickaxe.json','create/tags/block/non_movable.json'):
        f=Path('res/data')/path
        obj=json.loads(f.read_text())
        for key in recipes:
            if 'bellwake:'+key not in obj['values']:obj['values'].append('bellwake:'+key)
        f.write_text(json.dumps(obj,indent=2)+'\n')
    b.clear()
    line(0,0,0,8,0,8,wood)
    stack(4,5,1)
    for x in range(2,7):
        for y in range(1,4):put(x,y,6,green if y!=2 else 'bellwake:observation_window',**(dict(facing='south') if y==2 else {}))
    template(assets/'ponder/bilge.nbt',b,[9,6,9])
if __name__=='__main__':
    models()
    resources()
