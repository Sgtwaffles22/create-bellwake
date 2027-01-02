"""Capped pressure lock, mirrored inside and out. Local drive runs north/south."""
from crane import assets, write, template

def model(lit):
    textures={name:'bellwake:block/'+id for name,id in dict(steel='iron_plating',iron='winch_iron',
        black='winch_black',brass='winch_brass',gold='winch_gold').items()}
    textures.update(particle='#steel',indicator='minecraft:block/'+('emerald_block' if lit else 'orange_concrete'))
    elements=[]
    def box(key,x,y,z,X,Y,Z,faces='up down north south east west'):
        elements.append({'from':[x,y,z],'to':[X,Y,Z],'faces':{f:{'texture':'#'+key} for f in faces.split()}})
    box('steel',.3,.8,.3,15.7,15.2,15.7)
    for front in (False,True):
        for n,key in enumerate(('brass','black','iron')):
            a=4+n
            depth=(.20,.15,.12)[n]  # clearance for the shaft caps
            box(key,a,a,depth if front else 15.7,16-a,16-a,.3 if front else 16-depth,
                'up down east west '+('north' if front else 'south'))
    # Full-height lips close the join against the surrounding tiles.
    for x in (0,15.7):box('black',x,0,0,x+.3,16,16)
    for z in (0,15.7):
        for x,X in ((.3,4),(12,15.7)):box('black',x,0,z,X,16,z+.3)
        for y,Y in ((0,4),(12,16)):box('black',4,y,z,12,Y,z+.3)
    for upper in (False,True):
        def plate(key,x,z,X,Z,h):
            a,b=(15.2,15.2+h) if upper else (.8-h,.8)
            box(key,x,a,z,X,b,Z,'north south east west '+('up' if upper else 'down'))
        def disc(key,a,h):
            # Three non-overlapping strips make a stepped, bolted pressure ring.
            for x,X,z in [(a,a+1,a+2),(a+1,a+2,a+1),(a+2,14-a,a)]:
                plate(key,x,z,X,16-z,h)
                if x!=a+2:plate(key,16-X,z,16-x,16-z,h)
        disc('black',1,.12)
        disc('brass',2,.28)
        disc('black',3,.42)
        disc('iron',4,.55)
        plate('black',7.5,4,8.5,12,.60)
        for z in (5,10):plate('gold',5,z,11,z+1,.68)
        plate('indicator',6.5,7,9.5,9,.76)
        for x in (0.5,13.5):
            for z in (0.5,13.5):
                plate('black',x,z,x+2,z+2,.45)
                plate('gold',x+.5,z+.5,x+1.5,z+1.5,.8)
        for z in (1,14):plate('indicator',6,z,10,z+1,.78)
    return dict(parent='minecraft:block/block',textures=textures,elements=elements)

def build():
    variants={}
    for lit in (False,True):
        name='docking_collar'+('_ready' if lit else '')
        write('models/block/'+name+'.json',model(lit))
        for face in ('north','south','east','west'):
            variants['facing='+face+',lit='+str(lit).lower()]=dict(model='bellwake:block/'+name,y=90 if face in ('east','west') else 0)
    write('blockstates/docking_collar.json',dict(variants=variants))
    write('models/item/docking_collar.json',dict(parent='bellwake:block/docking_collar'))
    blocks={}
    def put(x,y,z,key,**state):blocks[x,y,z]=(key,state,None)
    for x in range(9):
        for z in range(9):put(x,0,z,'minecraft:dark_oak_planks')
    for x in range(2,7):
        for z in range(2,7):
            put(x,3,z,'bellwake:verdigris_plating' if x in (2,6) or z in (2,6)
                else 'minecraft:sea_lantern' if x!=4 and z!=4 else 'bellwake:ochre_plating')
    for x in (2,6):
        for z in (2,6):
            for y in (1,2):put(x,y,z,'bellwake:iron_plating')
    put(4,3,4,'bellwake:docking_collar',facing='east',lit='false')
    put(4,8,4,'bellwake:bell_winch',facing='east',finish='black')
    for x in (5,6):put(x,8,4,'create:shaft',axis='x')
    put(7,8,4,'create:creative_motor',facing='west')
    template(assets/'ponder/docking_collar.nbt',blocks,[9,10,9])
if __name__=='__main__':build()
