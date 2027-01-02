"""Regenerate Beta 13.6 dock models, recipes and Ponder layouts from the source directory."""
import json, math, struct
from station import assets,write,model,box,template,Path,directions,boolstr
from swing import arm
walk,rail,steps,ladder,hub,boom='industrial_catwalk catwalk_railing catwalk_stairs catwalk_ladder girder_corner telescopic_crane_boom'.split()
def apply(name,i=0):
    return dict(model='bellwake:block/'+name,y=i*90)
def state(name,**data):
    write('blockstates/'+name+'.json',data)
def item(name,parent):
    write('models/item/'+name+'.json',dict(parent='bellwake:block/'+parent))
def edges(name,piece,connected):
    parts=[dict(apply=apply(name))]
    for i,d in enumerate(directions):
        parts.append({'when':{d:boolstr(connected)},'apply':apply(piece,i)})
    state(name,multipart=parts)
def deck():
    a=[]
    for z in (0,14): box(a,'steel',0,13,z,16,15.5,z+2)
    for x in (0,14): box(a,'steel',x,13,2,x+2,15.5,14)
    for x in range(3,14,2): box(a,'iron',x,14.5,2,x+1,16,14)
    for z in (3,7,11): box(a,'dark',2,13.5,z,14,14.5,z+1)
    model(walk,a)
    trim=[]
    box(trim,'brass',1,15.5,0,15,16,1)
    model(walk+'_edge',trim)
    edges(walk,walk+'_edge',False)
    for z in (0,15): box(a,'brass',1,15.5,z,15,16,z+1)
    for x in (0,15): box(a,'brass',x,15.5,1,x+1,16,15)
    model(walk+'_single',a)
    item(walk,walk+'_single')
    a=[]
    box(a,'dark',5,0,5,11,2,11)
    box(a,'steel',6,2,6,10,14,10)
    box(a,'brass',6,14,6,10,16,10)
    model(rail,a)
    bars=[]
    for y,k in ((6,'iron'),(13,'brass')):box(bars,k,7,y,0,9,y+2,6)
    model(rail+'_side',bars)
    edges(rail,rail+'_side',True)
    for z in (0,10):
        for y,k in ((6,'iron'),(13,'brass')):box(a,k,7,y,z,9,y+2,z+6)
    model(rail+'_single',a)
    item(rail,rail+'_single')
    a=[]
    for x in (1,13):box(a,'steel',x,0,13,x+2,16,16)
    for y in range(1,16,4):box(a,'brass',3,y,13,13,y+1.5,15)
    model(ladder,a)
    state(ladder,variants={'facing='+d:apply(ladder,i) for i,d in enumerate(directions)})
    item(ladder,ladder)
    variants={}
    for kind in ('straight','outer_left','outer_right','inner_left','inner_right'):
        for half in ('bottom','top'):
            a=[]
            def tread(k,x,y,z,X,Y,Z):
                if half=='top':y,Y=16-Y,16-y
                box(a,k,x,y,z,X,Y,Z)
            for x in (0,8):
                for z in (0,8):
                    side=(x==0)==kind.endswith('left')
                    high=(z==0 and (not kind.startswith('outer') or side)) or (kind.startswith('inner') and side)
                    h=16 if high else 8
                    tread('steel',x,0,z,x+8,h-2,z+8)
                    tread('iron',x,h-2,z,x+8,h,z+7)
                    tread('brass',x,h-2,z+7,x+8,h,z+8)
            key=steps+'_'+half+'_'+kind
            model(key,a)
            for i,d in enumerate(directions):variants[f'facing={d},half={half},shape={kind}']=apply(key,i)
    state(steps,variants=variants)
    item(steps,steps+'_bottom_straight')
def corner():
    a=[]
    box(a,'steel',1,1,1,15,15,15)
    for i in range(3):
        for s in (0,1):
            def pad(k,x,y,z,X,Y,Z):
                if s:z,Z=16-Z,16-z
                p,q=[x,y,z],[X,Y,Z]
                box(a,k,*(p[i:]+p[:i]),*(q[i:]+q[:i]))
            pad('dark',2,2,.5,14,14,1)
            pad('brass',4,4,.25,12,12,.5)
            pad('iron',5,5,.20,11,11,.25)  # Seat the rotating transfer cap.
            for x in (2.5,12.5):
                for y in (2.5,12.5):pad('gold',x,y,.25,x+1,y+1,.5)
    model(hub,a)
    state(hub,variants={'':apply(hub)})
    item(hub,hub)
def slides():
    # Opposed rails nest inside the next pair. Leave an overlap at full stroke.
    parts=[p for p in arm() if p[2]==0]
    for joint in range(3):
        r=.32-.10*joint
        h=.46-.14*joint
        start=.4*joint+.15
        end=3.2+.4*joint
        for z in (-r,r):
            for y in (1-h,1+h):
                parts.append((joint,0 if joint!=1 else 5,(start+end)/2,y,z,end-start,.105,.09,0))
            for j in range(4):
                length=(end-start)/4
                parts.append((joint,2 if joint==1 else 5,start+(j+.5)*length,1,z,
                              math.hypot(length,2*h),.072,.06,math.atan2(2*h,length)*(-1)**j))
            for x in (start,end-.11):
                parts.append((joint,3,x,1,z,.16,2*h+.13,.13,0))
                for y in (1-h,1+h):parts.append((joint,2,x,y,z*1.015,.08,.08,.15,0))
    parts.extend((2,*p[1:]) for p in arm() if p[2]==4)
    (assets/'models/telescopic_arm.bin').write_bytes(struct.pack('>i',len(parts))+b''.join(struct.pack('>BB7f',*p) for p in parts))
    state(boom,**json.loads((assets/'blockstates/swing_crane.json').read_text()))
    a=[]
    box(a,'steel',0,0,4,7,7,12)
    box(a,'brass',1,1,3,6,6,4)
    box(a,'brass',1,1,12,6,6,13)
    box(a,'dark',2,7,6,5,9,10)
    for j in range(3):
        x=1+5*j
        box(a,'steel' if j!=1 else 'iron',x,9+j,5+j,x+4,15-j,11-j)
        box(a,'brass',x+4,8.75+j,4.75+j,x+5,15.25-j,11.25-j)
    box(a,'dark',14,6,7,15,11,9)
    box(a,'brass',13,4,6,16,6,10)
    model(boom+'_single',a)
    item(boom,boom+'_single')
def lessons():
    b={(x,0,z):('minecraft:light_blue_concrete' if x>=8 else 'minecraft:smooth_stone',{},None) for x in range(13) for z in range(13)}
    for y in range(1,6):b[6,y,6]=('bellwake:iron_plating',{},None)
    for x in range(4,9):
        for z in range(5):b[x,2,z]=('bellwake:'+walk,dict(north=boolstr(z>0),south=boolstr(z<4),west=boolstr(x>4),east=boolstr(x<8)),None)
    b[6,6,6]=('bellwake:'+boom,dict(facing='north',finish='black'),None)
    b[6,6,7]=('create:shaft',dict(axis='z'),None)
    b[6,6,8]=('create:creative_motor',dict(facing='north'),None)
    template(assets/'ponder'/(boom+'.nbt'),b,[13,9,13])
    b={(x,0,z):('minecraft:light_blue_concrete',{},None) for x in range(9) for z in range(9)}
    for x in range(1,8):
        for z in range(3,6):b[x,3,z]=('bellwake:'+walk,dict(north=boolstr(z>3),south=boolstr(z<5),west=boolstr(x>1),east=boolstr(x<7)),None)
        b[x,4,3]=('bellwake:'+rail,dict(east=boolstr(x<7),west=boolstr(x>1)),None)
    b[6,3,5][1]['east']='false'
    b[7,3,4][1]['south']='false'
    for y in (1,2,3):
        for x in ((1,7) if y<3 else (7,)): b[x,y,5]=('bellwake:iron_plating',{},None)
        b[7,y,6]=('bellwake:'+ladder,dict(facing='south'),None)
        b[3,y,9-y]=('bellwake:'+steps,dict(facing='north'),None)
    template(assets/'ponder/catwalk.nbt',b,[9,6,9])
    b={p:v for p,v in b.items() if p[1]==0}
    b[2,1,6]=('create:creative_motor',dict(facing='north'),None)
    b[2,1,5]=('create:shaft',dict(axis='z'),None)
    for x in (2,3):b[x,1,4]=('bellwake:crane_girder',dict(run='straight',facing='east'),None)
    b[4,1,4]=('bellwake:'+hub,{},None)
    for y in (2,3):b[4,y,4]=('bellwake:crane_girder',dict(run='vertical',facing='east'),None)
    b[4,4,4]=('bellwake:'+hub,{},None)
    b[5,5,4]=('bellwake:crane_girder',dict(run='diagonal',facing='east'),None)
    b[5,5,3]=('bellwake:bell_winch',dict(facing='north',finish='black'),None)
    template(assets/'ponder/girder_corner.nbt',b,[9,7,9])
def recipes():
    recipes={
      walk:(4,'brass_sheet iron_sheet minecraft:waxed_copper_grate iron_sheet metal_girder'),
      rail:(4,'brass_sheet minecraft:iron_nugget minecraft:iron_bars minecraft:iron_nugget andesite_alloy'),
      steps:(4,'brass_sheet bellwake:industrial_catwalk metal_girder bellwake:industrial_catwalk iron_sheet'),
      ladder:(4,'brass_sheet iron_sheet minecraft:ladder iron_sheet andesite_alloy'),
      hub:(1,'iron_sheet metal_girder gearbox metal_girder brass_sheet'),
      boom:(1,'piston_extension_pole bellwake:crane_girder bellwake:swing_crane bellwake:crane_girder precision_mechanism')}
    def dump(p,obj):
        p.parent.mkdir(parents=True,exist_ok=True)
        p.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
    data=Path('res/data')
    lang=assets/'lang/en_us.json'
    words=json.loads(lang.read_text())
    words.update({'bellwake.corner.tip':'Fit between girder ends to redirect rotation at the same speed.',
                  'bellwake.boom.tip' :'Wrench at the empty boarding pad to set reach (4–8 blocks).',
                  'bellwake.boom.locked':'Return to the pad and let both riders out before adjusting reach.',
                  'bellwake.boom.reach':'Boom reach set to %s blocks'})
    for key,(count,parts) in recipes.items():
        words['block.bellwake.'+key]=key.replace('_',' ').title()
        r=data/'bellwake/recipe'
        obj=json.loads((r/'docking_collar.json').read_text())
        for letter,part in zip('ABCDE',parts.split()):obj['key'][letter]['item']=part if ':' in part else 'create:'+part
        obj['result']=dict(id='bellwake:'+key,count=count)
        dump(r/(key+'.json'),obj)
        loot=data/'bellwake/loot_table/blocks'
        base='swing_crane' if key==boom else 'crane_girder'
        (loot/(key+'.json')).write_text((loot/(base+'.json')).read_text().replace(base,key))
    dump(lang,words)
    for domain,tag,keys in [('minecraft','mineable/pickaxe',recipes),('create','non_movable',[boom]),
                           ('minecraft','stairs',[steps]),('minecraft','climbable',[ladder]),('minecraft','fences',[rail])]:
        path=data/domain/'tags/block'/(tag+'.json')
        obj=json.loads(path.read_text()) if path.exists() else {'values':[]}
        for key in keys:
            if 'bellwake:'+key not in obj['values']:obj['values'].append('bellwake:'+key)
        dump(path,obj)
if __name__=='__main__':
    deck();corner();slides();lessons();recipes()
