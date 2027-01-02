"""Station instruments. North-facing models, window edges in local coordinates."""
from crane import assets,write,template,Path
import json,itertools
PANEL='docking_control_panel'
LAMP='industrial_floodlight'
WINDOW='observation_window'
directions=('north','east','south','west')
def boolstr(b):return str(bool(b)).lower()
def joins(blocks):
    for (x,y,z),(key,props,_) in blocks.items():
        if key!='bellwake:'+WINDOW:continue
        face=props['facing']
        dx,dz=[(1,0),(0,1),(-1,0),(0,-1)][directions.index(face)]
        for edge,pos in zip(('left','right','top','bottom'),[(x+dx,y,z+dz),(x-dx,y,z-dz),(x,y+1,z),(x,y-1,z)]):
            other,state,_=blocks.get(pos,('',{},None))
            props[edge]=boolstr(other==key and directions.index(state['facing'])%2==directions.index(face)%2)
def model(name,parts):
    tex={k:'bellwake:block/'+v for k,v in dict(steel='iron_plating',dark='winch_black',brass='winch_brass',gold='winch_gold',iron='winch_iron',teal='verdigris_plating').items()}
    tex.update({k:'minecraft:block/'+v for k,v in dict(glass='glass',light='sea_lantern',amber='yellow_concrete',mint='emerald_block',red='redstone_block',screen='cyan_terracotta',blue='cyan_concrete').items()})
    obj=dict(parent='minecraft:block/block',textures=dict(particle='#steel',**tex),elements=parts)
    if name.startswith(WINDOW):obj.update(render_type='minecraft:cutout',ambientocclusion=False)
    write('models/block/'+name+'.json',obj)
def box(parts,k,x,y,z,X,Y,Z,sides='north south up down west east'):
    assert 0<=x<X<=16 and 0<=y<Y<=16 and 0<=z<Z<=16
    faces={}
    for f in sides.split():
        uv=[1,1,15,15] if k=='glass' else None
        data={'texture':'#'+k}
        if uv:data['uv']=uv
        if dict(north=z==0,south=Z==16,west=x==0,east=X==16,up=Y==16,down=y==0)[f]:data['cullface']=f
        faces[f]=data
    parts.append({'from':[x,y,z],'to':[X,Y,Z],'faces':faces})
def rim(parts,k,a,b,z,Z,sides='north south up down west east'):
    for lo,hi in ((a,b),(16-b,16-a)):
        box(parts,k,a,lo,z,16-a,hi,Z,sides)
        box(parts,k,lo,b,z,hi,16-b,Z,sides)
def housing(parts,light=None):
    box(parts,'steel',0,0,1.5,16,16,15)
    # Both housings occlude their neighbors. Close the reveal between the
    # recessed trim and the block edge, including the top of a casing below.
    rim(parts,'dark',0,.25,0,.35)
    if light is None:
        box(parts,'dark',0,0,15,16,16,16)
    else:
        # Tile the rear indicator in one flush plane.
        box(parts,'dark',0,0,15,16,16,16,'north up down west east')
        for a,b,k in [(0,3,'steel'),(3,4,'brass'),(4,5,'dark')]:
            rim(parts,k,a,b,15,16,'south')
        for y,Y,k in [(5,7,'iron'),(7,9,'light' if light else 'screen'),(9,11,'iron')]:
            box(parts,k,5,y,15,11,Y,16,'south')
    for y in (0,14.5):box(parts,'brass',0,y,.35,16,y+1.5,1.5)
    for x in (0,14.5):box(parts,'dark',x,1.5,.35,x+1.5,14.5,1.5)
    for x in (.4,14.6):
        for y in (.25,14.75):box(parts,'gold',x,y,0,x+1,y+1,.35)
def console():
    parts=[]
    housing(parts)
    def tile(k,x,y,w,h,z):box(parts,k,x,y,z,x+w,y+h,1.5,'north up down east west')
    tile('brass',2,6,12,8,1.25)
    tile('dark',2.5,6.5,11,7,1)
    tile('screen',3,7,10,6,.85)
    for y in (8,10,12):tile('gold',3.5,y,1.25,.35,.65)
    tile('mint',6,8,.5,4,.6)
    tile('light',5.5,9,1.5,1,.35)
    for i in range(4):tile(('mint','mint','light','amber')[i],8+i,7.5,.6,1+i*.65,.6)
    tile('light',8,11.5,4,.5,.5)
    tile('dark',2,2,12,3.5,.8)
    for i,k in enumerate(('mint','red','amber')):
        tile('brass',2.75+i*3.75,2.5,3,2.5,.45)
        tile(k,3.25+i*3.75,3,2,1.5,.05)
    model(PANEL,parts)
def flood(lit):
    parts=[]
    housing(parts,lit)
    box(parts,'dark',1.5,1.5,1.35,14.5,14.5,1.5)
    for a,k,z in [(2,'brass',1.1),(3,'gold',.92),(3.5,'dark',.7),(4,'light' if lit else 'screen',.5)]:
        for x,X,b in [(a,a+1,a+2),(a+1,a+2,a+1),(a+2,14-a,a)]:
            for u,v in ([(x,X),(16-X,16-x)] if x!=a+2 else [(x,X)]):
                box(parts,k,u,b,z,v,16-b,1.35,'north up down east west')
    for y in (5.5,7.75,10):box(parts,'iron',2.5,y,.15,13.5,y+.5,.5,'north up down east west')
    for x in (1.75,13.25):box(parts,'gold',x,5,.04,x+1,11,.32)
    model(LAMP+('_on' if lit else ''),parts)
def window(l,r,t,b):
    parts=[]
    # Crop the opaque rim out of vanilla glass, keeping both clear faces and edge glints.
    box(parts,'glass',0,0,1.6,16,16,14.4,'north south')
    for back in (False,True):
        def trim(k,x,y,X,Y,z,Z):
            if back:z,Z=16-Z,16-z
            box(parts,k,x,y,z,X,Y,Z)
        # Opposite walls share one model. Viewed from north, east is screen left.
        for hide,x,sign in ((l,16,-1),(r,0,1)):
            if hide:continue
            def strip(k,a,c,y,Y,z,Z):
                u,v=sorted([x+sign*a,x+sign*c])
                trim(k,u,y,v,Y,z,Z)
            strip('steel',0,1.5,0,16,0,1.6)
            strip('brass',1.5,2,0,16,.5,1.6)
        for hide,y,sign in ((t,16,-1),(b,0,1)):
            if hide:continue
            u,v=sorted((y,y+sign*1.5))
            trim('steel',0 if r else 2,u,16 if l else 14,v,0,1.6)
            u,v=sorted((y+sign*1.5,y+sign*2))
            trim('brass',0 if r else 2,u,16 if l else 14,v,.5,1.6)
            for hideSide,x,dx in ((l,16,-1),(r,0,1)):
                if hideSide:continue
                for i in range(3):
                    u,v=sorted((x+dx*(2+i),x+dx*(3+i)))
                    q,s=sorted((y+sign*2,y+sign*(5-i)))
                    trim('brass',u,q,v,s,.5,1.6)
                u,v=sorted((x+2.1*dx,x+3.2*dx))
                q,s=sorted((y+2.1*sign,y+3.2*sign))
                trim('gold',u,q,v,s,.12,.5)
    # Recessed peripheral reveals between the two trim faces.
    for hide,x in ((l,15),(r,0)):
        if not hide:box(parts,'dark',x,0,1.6,x+1,16,14.4,'west east')
    for hide,y in ((t,15),(b,0)):
        if not hide:box(parts,'dark',0,y,1.6,16,y+1,14.4,'up down')
    name=WINDOW+'_'+''.join(str(int(n)) for n in (l,r,t,b))
    model(name,parts)
    return name
def variants(key,entries,item):
    variants={}
    for state,name in entries:
        for i,face in enumerate(directions):
            variant=','.join(['facing='+face]+[k+'='+boolstr(v) for k,v in state.items()])
            variants[variant]=dict(model='bellwake:block/'+name,y=i*90)
    write('blockstates/'+key+'.json',dict(variants=variants))
    write('models/item/'+key+'.json',dict(parent='bellwake:block/'+item))
def recipes():
    data=Path('res/data/bellwake')
    for name,items in [(PANEL,['create:display_link','create:electron_tube','create:precision_mechanism','create:brass_sheet','bellwake:reinforced_plate']),
        (LAMP,['bellwake:pressure_glass','create:brass_sheet','bellwake:helmet_lamp','create:brass_sheet','minecraft:glowstone']),
        (WINDOW,['create:brass_sheet','bellwake:reinforced_seal','bellwake:pressure_glass','bellwake:reinforced_seal','minecraft:iron_bars'])]:
        recipe=json.loads((data/'recipe/docking_collar.json').read_text())
        for key,item in zip('ABCDE',items):recipe['key'][key]['item']=item
        recipe['result']['id']='bellwake:'+name
        (data/('recipe/'+name+'.json')).write_text(json.dumps(recipe,indent=2)+'\n')
        drop=(data/'loot_table/blocks/iron_plating.json').read_text().replace('iron_plating',name)
        (data/('loot_table/blocks/'+name+'.json')).write_text(drop)
def scene():
    b={}
    def put(x,y,z,k,**props):b[x,y,z]=(k,props,None)
    for x in range(9):
        for z in range(9):put(x,0,z,'minecraft:dark_oak_planks')
    for x in range(1,8):
        for y in range(1,6):
            if 3<=x<=5 and y in (2,3):put(x,y,4,'bellwake:'+WINDOW,facing='south')
            else:put(x,y,4,'bellwake:'+('iron' if x in (1,7) else 'verdigris')+'_plating')
    put(6,2,4,'bellwake:'+LAMP,facing='south',aim='0',lit='true')
    put(2,1,3,'create:brass_casing')
    put(2,2,3,'bellwake:'+PANEL,facing='north')
    for x in (3,4,5):
        for z in (1,2,3):put(x,5,z,'bellwake:ochre_plating')
    put(4,5,2,'bellwake:docking_collar',facing='east',lit='false')
    joins(b)
    template(assets/'ponder/station.nbt',b,[9,6,9])
if __name__=='__main__':
    console()
    flood(True)
    flood(False)
    variants(PANEL,[({},PANEL)],PANEL)
    variants(LAMP,[({'lit':v},LAMP+('_on' if v else '')) for v in (False,True)],LAMP)
    # Include the fracture overlays when rebuilding the original station equipment.
    from emergency import panes
    panes()
    recipes()
    scene()
