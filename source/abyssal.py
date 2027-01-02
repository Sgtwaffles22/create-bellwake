"""Acoustic and salvage instruments. Keep blocks, inventory geometry and moving pieces in sync."""
from pathlib import Path
import json,math,struct
from PIL import Image,ImageDraw
from station import box,rim,model,variants,assets,write
from outpost import b,put,line,iron,brass,green,wood,template
from deep_stations import data,write as save

def mesh(parts,mat,x,y,z,w,h,d,roll=0):
    parts.append((0,mat,x/16,y/16,z/16,w/16,h/16,d/16,roll))
def detail(name,parts):
    parts.sort(key=lambda t:t[1])
    (assets/'models'/('drive_'+name+'.bin')).write_bytes(struct.pack('>I',len(parts))+
        b''.join(struct.pack('>BB7f',*p) for p in parts))
def item_mesh(body,motion):
    # Inventory meshes face north at rest. The placed version uses only the moving renderer.
    parts=list(body)
    mats=['steel','cream','dark','brass','rust','iron','gold','light']
    for _,key,x,y,z,w,h,d,roll in motion:
        assert not roll
        x,y,z,w,h,d=8-x*16,13.45+y*16,8-z*16,w*8,h*8,d*8
        box(parts,mats[key],x-w,y-h,z-d,x+w,y+h,z+d)
    return parts

def brasswork(key,parts):
    model(key,parts)
    path='models/block/'+key+'.json'
    obj=json.loads((assets/path).read_text())
    obj['textures'].update(cream='bellwake:block/ivory_plating',rust='bellwake:block/rusted_plating',
                           ochre='bellwake:block/ochre_plating',slag='bellwake:block/winch_black')
    write(path,obj)

def receiver():
    # Paired receivers, dark flared throats and witness lamp. Height never crosses 16.
    motion=[]
    mesh(motion,5,0,-.56,-1,10,1.36,2)
    mesh(motion,3,0,-1.57,-.7,4.3,.72,3.2)
    mesh(motion,2,0,.44,-1.15,2.4,1,1.46)
    mesh(motion,6,0,1.22,-1.15,1.15,.56,1.26)
    for x in [-3.35,3.35]:
        mesh(motion,2,x,0,-2.84,2.35,2.42,2.19)
        mesh(motion,6,x,0,-3.94,1.43,1.44,.38)
        mesh(motion,3,x,0,-1.35,2.86,2.84,1.07)
        mesh(motion,5,x,0,-.33,3.45,3.42,1)
        mesh(motion,3,x,0,.93,4.18,4.16,1.55)
        mesh(motion,6,x,0,2.15,4.87,4.86,.98)
        mesh(motion,2,x,0,2.67,3.85,3.84,.21)
        for j in range(3):mesh(motion,3,x,1.06*j-1.06,2.84,3.86,.36,.25)
        mesh(motion,6,x,0,3.11,.92,.93,.3)
    detail('array',motion)
    pointer=[]
    mesh(pointer,6,0,0,0,1.66,1.56,.16)
    mesh(pointer,7,0,0,.135,.91,.79,.15)
    detail('indicator',pointer)
    for on in [False,True]:
        p=[]
        box(p,'dark',0,0,0,16,1.5,16)
        box(p,'teal',.25,1.5,.95,15.75,9.25,15.35)
        for x in (0,14.5):
            box(p,'brass',x,1.5,.52,x+1.5,9.25,15.54)
            for y in (2.36,7.56):box(p,'gold',x+.33,y,.3,x+1.17,y+.85,.52)
        box(p,'steel',0,9.25,.17,16,10.25,15.82)
        box(p,'brass',4.65,10.25,4.65,11.35,10.84,11.35)
        box(p,'dark',5.46,10.84,5.46,10.54,11.61,10.54)
        box(p,'brass',6,11.61,6,10,12.1,10)
        # Rear Create axle is centred at y=8.
        box(p,'dark',5,5,15.35,11,10.25,16)
        box(p,'brass',2.13,2,.74,13.87,8.82,.95)
        box(p,'dark',2.54,2.39,.49,13.46,8.45,.74)
        box(p,'screen',2.95,4.55,.33,13.05,8.02,.49)
        for i in range(5):
            x=3.52+i*2
            box(p,'gold' if i==2 else 'cream',x,6.94,.14,x+.86,7.69,.33)
            box(p,'dark',x-.19,5,.15,x+1.05,6.22,.33)
        for i in range(7):
            x=3.33+i*1.43
            box(p,'mint' if on else 'iron',x,2.81,.24,x+.96,3.27+.12*i,.49)
        brasswork('hydrophone'+('_on' if on else ''),p)
        if on:
            icon=item_mesh(p,motion)
            box(icon,'gold',7.28,4.97,.02,8.72,6.24,.11)
            brasswork('hydrophone_item',icon)
    variants('hydrophone',[({'lit':v},'hydrophone'+('_on' if v else '')) for v in (False,True)],'hydrophone_item')

def hauler():
    for on in (False,True):
        p=[]
        box(p,'dark',0,0,0,16,1.5,16)
        box(p,'steel',0,14.5,.23,16,16,16)
        box(p,'dark',2.33,1.5,14.5,13.67,14.5,16)
        for x in (0,13.67):
            box(p,'teal',x,1.5,.55,x+2.33,14.5,16)
            for y in (2.04,11.75):
                box(p,'brass',x,y,.25,x+2.33,y+2.13,.55)
                box(p,'gold',x+.65,y+.54,.12,x+1.68,y+1.57,.25)
        for x in (2.33,12.6):box(p,'brass',x,3,3,x+1.07,13,13)
        for y in (1.51,13.72):
            box(p,'iron',2.34,y,.53,13.66,y+.75,2.32)
        box(p,'brass',2.37,14.44,.1,13.63,15.81,.23)
        for x in (3,4.65,6.3,7.95,9.60,11.25):
            box(p,'mint' if on else 'dark',x,14.7,.02,x+1,15.51,.10)
        brasswork('recovery_winch'+('_on' if on else ''),p)
        if on:
            # The real drum rolls in the gap. Use a dedicated still for item rendering.
            for x in [3.37,11.83]:
                box(p,'brass',x,2.47,2.41,x+.8,13.53,13.59)
            for i in range(6):
                x=4.17+i*1.27
                box(p,'iron',x,3.41,3.38,x+1.15,12.59,12.62)
                box(p,'gold',x,7.8+i*.43,3.13,x+1.15,8.42+i*.43,3.38)
            brasswork('recovery_winch_item',p)
    variants('recovery_winch',[({'lit':v},'recovery_winch'+('_on' if v else '')) for v in (False,True)],'recovery_winch_item')

def containers():
    p=[]
    box(p,'ochre',.3,.31,.3,15.7,14.69,15.7)
    for y in [0,14.69]:box(p,'steel',0,y,0,16,y+.31,16)
    for x in (2,12):
        box(p,'dark',x,.31,.1,x+2,14.69,15.9)
        box(p,'iron',x,15,0,x+2,15.4,16)
        for y in (1.5,5.7,12):box(p,'brass',x,y,0,x+2,y+.88,16,'north south')
    for z in (1.54,12.73):box(p,'iron',0,.31,z,16,14.69,z+1.24,'west east')
    for y in (5.03,8.85):
        box(p,'dark',5.4,y,.06,10.6,y+.8,15.94,'north south')
    for x in (5.4,9.8):box(p,'dark',x,5.83,.06,x+.8,8.85,15.94,'north south')
    box(p,'light',7.38,6.16,.162,8.62,8.53,15.838,'north south')
    for x in (6.15,9.1):box(p,'brass',x,15,7.55,x+.75,15.65,8.45)
    box(p,'gold',6.15,15.65,7.55,9.85,16,8.45)
    brasswork('sunken_freight',p)
    write('blockstates/sunken_freight.json',{'variants':{'':{'model':'bellwake:block/sunken_freight'}}})
    write('models/item/sunken_freight.json',{'parent':'bellwake:block/sunken_freight'})
    for opened in (False,True):
        p=[]
        box(p,'steel',.42,0,.42,15.58,16,15.58)
        for x in (0,14):
            box(p,'brass',x,0,.28,x+2,16,15.72)
            for z in (0,14):box(p,'dark',x+.32,0,z,x+1.68,16,z+2,'north south')
        for y in (0,14):
            box(p,'brass',2,y,.11,14,y+2,15.89)
        box(p,'dark',2.32,2.3,.32,13.68,13.7,15.68,'north south')
        box(p,'rust' if opened else 'brass',3.16,3.12,.29,12.84,12.88,15.71,'north south')
        for y in (5,7,9):
            box(p,'dark',4.36,y,.15,11.64,y+1.2,15.85,'north south')
        if not opened:
            box(p,'teal',6.1,4.2,.09,9.9,11.8,15.91,'north south')
            box(p,'gold',6.77,6.14,.02,9.23,9.48,15.98,'north south')
        box(p,'mint' if opened else 'red',5.43,14.55,0,10.57,15.47,16,'north south')
        brasswork('research_archive'+('_open' if opened else ''),p)
    write('blockstates/research_archive.json',dict(variants={
        'open=false':dict(model='bellwake:block/research_archive',y=270),
        'open=true':dict(model='bellwake:block/research_archive_open',y=270)}))

def icons():
    # Original 32 px inventory art, lit from the upper left.
    for name in ['hadal_alloy','hush_coil','echo_lens']:
        image=Image.new('RGBA',(32,32))
        d=ImageDraw.Draw(image)
        ink='#151321';gold='#e5a245';glint='#fff2ab';rim='#894525';iron='#364559';blue='#277e80';mint='#7df3d5'
        def ring(r,color,cy=16):
            k=round(r*.44)
            d.polygon([(16+a,cy+b) for a,b in [(-k,-r),(k,-r),(r,-k),(r,k),(k,r),(-k,r),(-r,k),(-r,-k)]],fill=color)
        if name=='echo_lens':
            for r,col in [(14,ink),(12,rim),(11,gold),(9,ink),(8,'#115462'),(6,blue),(4,mint),(2,ink)]:ring(r,col)
            d.line([(6,14),(6,11),(11,6),(20,6)],fill=glint,width=2)
            for x,y in [(15,3),(3,15),(27,15),(15,27)]:d.rectangle((x,y,x+2,y+2),fill=iron)
            d.rectangle((11,10,13,12),fill='#f7ffff')
            d.point((14,13),fill='#efffff')
            d.line((19,21,22,18),fill=mint,width=1)
        elif name=='hush_coil':
            for r,col in [(14,ink),(13,'#563b33'),(12,iron),(11,'#18293e'),(8,blue),(7,ink)]:ring(r,col)
            ring(5,(0,0,0,0))
            for angle in range(0,360,20):
                a=math.radians(angle)
                def p(r,t=0):return (round(16+r*math.cos(a)-t*math.sin(a)),round(16+r*math.sin(a)+t*math.cos(a)))
                d.line([p(7,-1),p(13,1)],fill=ink,width=4)
                d.line([p(7,-1),p(13,1)],fill=gold if angle%60 else mint,width=2)
                d.line([p(10,0),p(12,1)],fill=glint if angle%60 else '#e8fffc',width=1)
            for x in (7,21):
                d.rectangle((x,23,x+4,30),fill=ink)
                d.rectangle((x+1,24,x+3,28),fill=gold)
                d.line((x+1,23,x+1,26),fill=glint)
        else:
            d.polygon([(1,18),(6,11),(20,4),(28,7),(31,15),(30,19),(12,28),(1,23)],fill=ink)
            d.polygon([(3,19),(11,22),(11,26),(3,22)],fill=iron)
            d.polygon([(12,22),(29,14),(29,18),(12,26)],fill='#153646')
            d.polygon([(4,17),(8,12),(20,6),(27,9),(11,18)],fill='#4ca6a2')
            d.polygon([(4,18),(11,19),(11,21)],fill='#c7fff0')
            d.polygon([(12,18),(27,10),(29,13),(12,21)],fill=blue)
            d.line([(7,14),(20,7),(24,8)],fill=mint,width=2)
            d.line([(13,19),(21,15)],fill=mint)
            d.line([(4,21),(10,24)],fill='#678393')
            for x,y in [(18,14),(20,17),(22,12),(25,14),(14,20),(26,13)]:d.rectangle((x,y,x+1,y+1),fill=glint)
        image.save(assets/('textures/item/'+name+'.png'))
        write('models/item/'+name+'.json',dict(parent='minecraft:item/generated',textures=dict(layer0='bellwake:item/'+name)))
    write('models/item/hollowray_spawn_egg.json',dict(parent='minecraft:item/template_spawn_egg'))

def resources():
    recipes={
        'hydrophone':['minecraft:compass','create:brass_sheet','create:electron_tube','create:brass_sheet','create:andesite_casing'],
        'recovery_winch':['minecraft:chain','create:sturdy_sheet','create:rope_pulley','create:sturdy_sheet','bellwake:reinforced_plate'],
        'hush_coil':['minecraft:echo_shard','bellwake:hadal_alloy','create:precision_mechanism','bellwake:hadal_alloy','bellwake:reinforced_seal']}
    for key,items in recipes.items():
        obj=json.loads((data/'recipe/trench_sonar.json').read_text())
        for a,item in zip('ABCDE',items):obj['key'][a]['item']=item
        obj['result']['id']='bellwake:'+key
        save('recipe/'+key,obj)
        if key!='hush_coil':
            drop=(data/'loot_table/blocks/trench_sonar.json').read_text().replace('trench_sonar',key)
            (data/f'loot_table/blocks/{key}.json').write_text(drop)
    def store(f,obj):f.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
    for path in ['minecraft/tags/block/mineable/pickaxe.json','create/tags/block/non_movable.json']:
        f=data.parent/path
        obj=json.loads(f.read_text())
        for key in ['hydrophone','recovery_winch','sunken_freight','research_archive']:
            id='bellwake:'+key
            if id not in obj['values']:obj['values'].append(id)
        store(f,obj)
    lang=assets/'lang/en_us.json'
    loc=json.loads(lang.read_text())
    sounds=json.loads((assets/'sounds.json').read_text())
    for key,file,sub,dist in [('deep.knock','knock','Something knocks on the glass',16),
                              ('deep.hollowray','ray','A deep call rolls through the water',80),
                              ('bell.haul','drag','Recovery chain rattles',16),
                              ('radar.return','echo','A distant signal answers',16)]:
        id='subtitles.bellwake.'+key
        loc[id]=sub
        sounds[key]=dict(subtitle=id,sounds=[dict(name='bellwake:abyss/'+file,attenuation_distance=dist)])
    store(assets/'sounds.json',sounds)
    def group(prefix,values):
        for k,v in values.items():loc[prefix+'.'+str(k)]=v
    group('block.bellwake',dict(hydrophone='Hydrophone',recovery_winch='Recovery Winch',
        sunken_freight='Sunken Freight',research_archive='Research Archive'))
    group('item.bellwake',dict(hadal_alloy='Hadal Alloy',hush_coil='Hush Coil',echo_lens='Echo Lens',hollowray_spawn_egg='Hollowray Spawn Egg'))
    loc['entity.bellwake.hollowray']='Hollowray'
    loc['bellwake.control.room.6']='Research lab'
    loc['bellwake.gear.freight']='Case secured'
    loc['bellwake.gear.release_case']='Use Recovery Winch'
    group('bellwake.listen',dict(tip='Drive the rear shaft. Right-click to read. Sneak and use an empty hand to change bands.',
        stations='Stations',wrecks='Wrecks',distress='Distress',freight='Freight',life='Life',
        off='%s  /  Turn the rear shaft to listen',scanning='%s  /  Sweeping…',clear='%s  /  No return in range',
        contact='%1$s  •  %2$s  /  %3$s %4$s°  /  %5$s m away  /  %6$s m down',coords='  /  XYZ %1$s, %2$s, %3$s'))
    group('bellwake.bearing',dict(enumerate(['N','NE','E','SE','S','SW','W','NW'])))
    group('bellwake.echo',dict(cliff_outpost='Breakwater',shelf_outpost='Sounding',bathyal_station='Bathyal',
        trench_station='Trench',abandoned_station='Abandoned laboratory',sunken_cargo='Heavy cargo',
        survey_submarine='Survey submarine',salvage_tug='Salvage tug',ocean_liner='Ocean liner',
        cable_layer='Cable layer',paddle_steamer='Paddle steamer',unknown='Unidentified contact',diver='Dredgeback'))
    group('bellwake.haul',dict(
        tip='Sealed cargo',occupied='The hoist already carries a sealed load',align='Brake a powered bell directly above the case. Fit a claw and locker.',
        refused='Could not release this case',hooked='Freight secured. Raise the bell home to unload.',
        dock='Return the bell to its home position first',fitted='Hush Coil fitted. Searchlights and sonar still carry.',
        removed='Hush Coil removed',coil='Use on the home winch to damp motor noise. Sneak and use an empty hand to remove.',
        lens='Hold in your off hand while reading a Hydrophone for exact coordinates.',
        case='Sealed freight. Recover underwater with a powered bell claw and cargo locker.',
        winch='Place beside the bell winch. Drive the rear shaft with Create rotation.',
        attach='Place alongside a bell winch',idle='No freight on the hoist',locker='Fit a cargo locker',
        power='Supply rotation to the recovery shaft',shared='Another winch is handling this load',
        wind='Releasing freight  /  %s%%',space='Make room for three stacks in the bell locker',
        done='Freight delivered to the bell locker',empty='The archive is empty',
        reseal='Repair all damaged panes and drain the laboratory',spin='Turn the laboratory pump to unlock',
        archive='Archive recovered. Hold the lens in your off hand at a Hydrophone.'))
    loc['bellwake.haul.return']='Raise the bell and park the crane to unload'
    store(lang,loc)
def lessons():
    from bilge import stack
    from station import joins
    def base(n):
        b.clear()
        line(0,0,0,n-1,0,n-1,wood)
        for x in range(n):
            for z in range(n):
                if x in (0,n-1) or z in (0,n-1):put(x,0,z,brass if x in (0,n-1) and z in (0,n-1) else iron)
    base(7)
    for x in range(1,6):put(x,1,3,green if x!=3 else brass)
    for x in (1,5):put(x,2,3,'lantern')
    put(3,2,3,'bellwake:hydrophone',facing='north')
    put(3,2,4,'create:hand_crank',facing='south')
    put(3,1,2,iron)
    put(3,2,2,'comparator',facing='south')
    put(3,2,1,'redstone_lamp')
    template(assets/'ponder/listening_post.nbt',b,[7,4,7])
    base(9)
    line(1,1,6,7,4,6,green)
    for x in (1,7):line(x,1,6,x,4,6,iron)
    for x in range(2,7):
        for y in (2,3):put(x,y,6,'bellwake:observation_window',facing='north')
    for y in (2,3):put(4,y,6,'water',level='0')
    line(2,1,5,6,2,5,'water',level='0')
    stack(3,3,-1)
    put(3,1,4,'barrel',facing='west')
    put(3,2,4,'bellwake:research_archive')
    put(6,1,4,'barrel',facing='north')
    put(6,2,4,'lantern')
    joins(b)
    template(assets/'ponder/lab_recovery.nbt',b,[9,6,9])
    base(9)
    for x in (1,7):
        for y in range(1,9):put(x,y,4,brass if y in (2,6) else iron)
        put(x,9,4,'lantern')
    for x in range(2,7):put(x,8,4,iron)
    put(4,8,4,'bellwake:bell_winch',facing='east',finish='black')
    put(5,8,4,'create:shaft',axis='x')
    put(6,8,4,'create:creative_motor',facing='west')
    put(3,8,4,'bellwake:recovery_winch',facing='north')
    put(3,8,5,'create:shaft',axis='z')
    put(3,8,6,'create:creative_motor',facing='north')
    for x in (3,5):put(x,1,4,brass)
    put(4,1,4,'bellwake:sunken_freight')
    template(assets/'ponder/heavy_salvage.nbt',b,[9,10,9])
    base(17)
    for x in range(1,16):
        for z in range(1,16):put(x,0,z,'dark_prismarine' if (x+z)%4==0 else 'prismarine_bricks')
    for x in (3,13):
        line(x,1,13,x,3,13,iron)
        put(x,4,13,'bellwake:industrial_floodlight',facing='north',lit='true',aim='1')
    line(4,1,13,12,2,13,green)
    line(4,3,13,12,3,13,brass)
    put(8,4,13,'bellwake:bell_winch',facing='east',finish='black')
    put(9,4,13,'create:creative_motor',facing='west')
    template(assets/'ponder/hollowray.nbt',b,[17,9,17])

if __name__=='__main__':
    receiver();hauler();containers();icons();resources();lessons()
