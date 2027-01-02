"""Rebuild the diagonal drive and its Ponder model. East is uphill in model space."""
from pathlib import Path
import gzip, json, math
from ships.ship import nbt, string

assets=Path('res/assets/bellwake')
def write(path, obj):
    (assets/path).write_text(json.dumps(obj,indent=2)+'\n')
def template(path,blocks,dimensions,offset=(0,0,0),*,suit_stand=None):
    palette, entries={},[]
    for pos,(name,props,tag) in sorted(blocks.items(),key=lambda kv:(kv[0][1],kv[0])):
        xyz=[v+d for v,d in zip(pos,offset)]
        assert all(0<=v<n for v,n in zip(xyz,dimensions)),pos
        state=palette.setdefault((name,tuple(sorted(props.items()))),len(palette))
        entry=dict(pos=xyz,state=state)
        if tag: entry['nbt']=tag
        entries.append(entry)
    states=[dict(Name=name,Properties=dict(props)) for name,props in palette]
    entities=[]
    if suit_stand:
        # A regular, unlocked stand faces south. The structure owns its spawn and UUID.
        x,y,z,tier=suit_stand
        for dy in (0,1):
            for dz in (0,1):assert blocks[x,y+dy,z+dz][0]=='minecraft:air',(x,y+dy,z+dz)
        assert blocks[x,y-1,z][0] not in ('minecraft:water','minecraft:air')
        foot=[x+offset[0],y+offset[1],z+offset[2]]
        armor=[dict(id=f'bellwake:{tier}_{part}',count=1) for part in ('boots','leggings','chestplate','helmet')]
        entities.append(dict(blockPos=foot,pos=[foot[0]+.5,float(foot[1]),foot[2]+.5],
                             nbt=dict(id='minecraft:armor_stand',ShowArms=True,ArmorItems=armor)))
    kind,data=nbt(dict(DataVersion=3955,size=dimensions,entities=entities,palette=states,blocks=entries))
    path.write_bytes(gzip.compress(bytes([kind])+string('')+data,mtime=0))
def boom():
    parts=[]
    def box(mat,x,y,z,X,Y,Z,angle=0):
        faces={}
        for side in ('up','down','east','west','south','north'):
            u,v=(X-x,Z-z) if side in ('up','down') else ((Z-z,Y-y) if side in ('east','west') else (X-x,Y-y))
            u,v=min(u,16),min(v,16)
            faces[side]=dict(texture='#'+mat,uv=[8-u/2,8-v/2,8+u/2,8+v/2])
        part={'from':[x,y,z],'to':[X,Y,Z],'faces':faces}
        if angle: part['rotation']=dict(axis='z',origin=[8,8,8],angle=angle)
        parts.append(part)
    # Steel flanges, recessed web, paired brass roller tracks and keyed splice plates.
    half=8*math.sqrt(2)
    for start,end in ((8-half,8),(8,8+half)):
        box('web',start,5,6.5,end,11,9.5,45)
        for y in (4,11):
            box('steel',start,y,4,end,y+1,12,45)
        for z in (5.75,9.5):
            for y in (5.5,9.75):
                box('brass',start,y,z,end,y+.75,z+.75,45)
    for x in (8-half+1,8+half-2.5):
        box('steel',x,5,4.5,x+1.5,11,11.5,45)
        for z in (4,11.5): box('brass',x+.25,7.5,z,x+1.25,8.5,z+.5,45)
    diagonal=parts
    parts=[]
    box('steel',4,4,3,12,12,13)
    for z in (2,13):
        box('brass',4.5,4.5,z,11.5,11.5,z+1)
        box('web',5.5,5.5,z-.2,10.5,10.5,z+1.2)
        for x in (4.75,10.5):
            for y in (4.75,10.5): box('steel',x,y,z-.12,x+.75,y+.75,z+1.12)
    bearing=parts
    def model(name,beam):
        write('models/block/'+name+'.json',dict(parent='minecraft:block/block',
            textures=dict(particle='#steel',steel='bellwake:block/iron_plating',web='minecraft:block/polished_deepslate',
                          brass='bellwake:block/ochre_plating'),elements=beam+bearing))
    # Keep the diagonal running surface clear of the square bearing corners.
    # Inset its casting slightly so it cannot share a plane with either flange.
    straight_bearing=bearing
    parts=[]
    box('steel',4.125,4.125,3,11.875,11.875,13,45)
    for part in straight_bearing[1:]:
        material=part['faces']['up']['texture'][1:]
        box(material,*part['from'],*part['to'],0 if material=='web' else 45)
    bearing=parts
    model('crane_girder',diagonal)
    bearing=straight_bearing
    # Level runs meet the bearing at its faces. Transpose the beam for a column,
    # leaving the shaft and both square bearing plates on their original axis.
    parts=[]
    for start,end in ((0,4),(12,16)):
        box('web',start,5,6.5,end,11,9.5)
        for y in (4,11):box('steel',start,y,4,end,y+1,12)
        for z in (5.75,9.5):
            for y in (5.5,9.75):box('brass',start,y,z,end,y+.75,z+.75)
    model('crane_girder_straight',parts)
    horizontal=parts
    parts=[]
    for part in horizontal:
        x,y,z=part['from']
        X,Y,Z=part['to']
        box(part['faces']['up']['texture'][1:],y,x,z,Y,X,Z)
    model('crane_girder_vertical',parts)
    write('models/item/crane_girder.json',dict(parent='bellwake:block/crane_girder',
        display=dict(gui=dict(rotation=[20,25,0],translation=[0,0,0],scale=[.69]*3))))
    write('blockstates/crane_girder.json',dict(variants={
        'facing='+face+',run='+run:dict(model='bellwake:block/crane_girder'+suffix,y=i*90)
        for run,suffix in [('diagonal',''),('straight','_straight'),('vertical','_vertical')]
        for i,face in enumerate(['east','south','west','north'])}))
    blocks={(x,0,z):('minecraft:smooth_stone' if min(x,z,8-x,8-z)>0 else 'minecraft:cut_copper',{},None)
            for x in range(9) for z in range(9)}
    for i in range(4):blocks[2+i,1+i,5]=('bellwake:crane_girder',dict(facing='east'),None)
    for p in [(2,1,6),(5,4,4)]:blocks[p]=('create:shaft',dict(axis='z'),None)
    blocks[2,1,7]=('create:creative_motor',dict(facing='north'),None)
    blocks[5,4,3]=('bellwake:bell_winch',dict(facing='north',finish='black'),None)
    template(assets/'ponder/crane_girder.nbt',blocks,[9,5,9])
if __name__=='__main__': boom()
