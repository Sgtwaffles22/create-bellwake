"""Build the damage-control equipment, glass overlays, spares, recipes and Ponder set."""
from pathlib import Path
from PIL import Image, ImageDraw
import itertools,json,math,random
from station import box,housing,model,variants,assets,write,directions,window,joins,WINDOW
from outpost import b,put,line,iron,brass,green,wood,template
from bilge import stack
DATA=Path('res/data/bellwake')
def render(name,parts,**textures):
    model(name,parts)
    path='models/block/'+name+'.json'
    obj=json.loads((assets/path).read_text())
    obj['textures'].update({k:'bellwake:block/'+v for k,v in textures.items()})
    write(path,obj)
def texture(key,img):
    path=assets/('textures/'+key+'.png')
    path.parent.mkdir(exist_ok=True,parents=True)
    img.save(path)
def dotted(img,box,c1,c2):
    d=ImageDraw.Draw(img)
    x,y,r,b=box
    d.rectangle(box,fill=c2)
    d.line((x,b-1,x,y,r-1,y),c1)

def steel():
    # The second tile is the moving, striped hem of the blind.
    rng=random.Random(71313)
    a=Image.new('RGB',(32,64),'#13161d')
    d=ImageDraw.Draw(a)
    for y in range(0,64,8):
        for n,c in enumerate(('141620','917256','596170','454957','3b4150','373948','242530','131720')):
            d.line((0,y+n,31,y+n),'#'+c)
        for _ in range(14):
            xx=rng.randrange(32);yy=y+rng.randint(2,5)
            d.line((xx,yy,xx+rng.randrange(1,4),yy),rng.choice(['#333b49','#454b58','#535664']))
        for x in (0,28):
            dotted(a,(x,y+1,x+3,y+6),'#867253','#3d3532')
            dotted(a,(x+1,y+3,x+2,y+4),'#f3bc5b','#936035')
    for y in range(56,62):
        for x in range(32):
            p=(x+(y-56)//2)%8
            a.putpixel((x,y),[(232,164,61),(207,135,42),(195,117,28),(186,103,29),
                 (35,32,32),(31,26,27),(35,29,25),(22,23,27)][p])
    d.line((0,55,31,55),'#fed478')
    d.line((0,62,31,62),'#724427')
    texture('entity/shutter_slat',a)

    # Reflector and soft halo are separate from the amber service lamp.
    a=Image.new('RGBA',(16,16))
    for i,c in enumerate(['331b1d','966138','de9745','961911','fd2010','ff6b30','ffdf91']):
        ImageDraw.Draw(a).rounded_rectangle((i,i//2,15-i,15-i//2),radius=max(0,4-i),fill='#'+c)
    texture('entity/rotor_lens',a)
    a=Image.new('RGBA',(32,32))
    for i,j in itertools.product(range(32),repeat=2):
        r=math.hypot(i-15.5,(j-15.5)*.96)/15.5
        a.putpixel((i,j),(255,33,5,round(145*max(0,1-r)**1.8)))
    texture('entity/rotor_glow',a)
    for k,ramp in {'amber':['a66830','d88c34','efae46','ffcf65','ffed9d','fff6d4'],
                   'red':['5c111c','96101b','c61b14','f3351a','ff4824','ff8550'],
                   'dim':['36101a','65181b','891719','af1412','c9181b','db2719']}.items():
        a=Image.new('RGB',(16,16))
        d=ImageDraw.Draw(a)
        for i in range(16):
            for j in range(16):
                shade=min(5,max(0,round(5-math.hypot((i-7)*.51,(j-7.5)*.77))))
                d.point((i,j),'#'+ramp[shade])
        texture('block/safety_'+k,a)
    for age in range(2):
        a=Image.new('RGB',(32,32),'#1c2029')
        d=ImageDraw.Draw(a)
        for i,color in enumerate(('18141b','966239','c69959','543824','2f1f20','181924')):
            d.rectangle((i,i,31-i,31-i),outline='#'+color)
        for i in range(6,26):
            for j in range(6,26):
                v=rng.randrange(-7,6)
                a.putpixel((i,j),tuple(c+v for c in ([126,45,29] if age else [42,69,66])))
        for k in (2,26):
            for m in (2,26):dotted(a,(k,m,k+3,m+3),'#f7d890','#6b4024')
        for k in (7,21):
            dotted(a,(k,4,k+3,27),'#eaa44e','#9e602f')
            for m in (6,22):dotted(a,(k-1,m,k+4,m+3),'#bbb3a2','#413836')
        if age:
            d.rectangle((15,10,16,17),'#ffe099')
            d.rectangle((15,20,16,21),'#ffbf6a')
        else:
            d.rectangle((14,10,17,21),'#ddc69a')
            d.rectangle((11,14,20,17),'#f1deae')
        texture('block/patch_'+str(age),a)

def kit_icon():
    a=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(a)
    def plate(rect,c):
        d.rounded_rectangle(rect,radius=2,fill='#'+c,outline='#18151e')
    plate((9,2,22,11),'c89854')
    plate((12,5,19,11),'211f29')
    plate((2,8,29,28),'392a2e')
    plate((3,8,28,25),'35635e')
    d.line((5,9,26,9),'#79b59a')
    d.rectangle((4,12,27,14),'#203c3d')
    d.rectangle((3,16,28,23),'#284647')
    d.line((4,24,27,24),'#437975')
    for i in [5,22]:
        d.rectangle((i,7,i+4,27),'#261d23')
        dotted(a,(i+1,8,i+3,26),'#e8ac57','#90532a')
        for y in (10,20):dotted(a,(i,y,i+4,y+3),'#fcd380','#77422a')
        dotted(a,(i,14,i+4,17),'#968b81','#44424c')
    for x in (2,27):
        for y in (9,23):dotted(a,(x,y,x+2,y+3),'#ecb359','#96552d')
    plate((10,11,21,22),'942e23')
    d.line((12,12,19,12),'#ed5b37')
    d.rectangle((14,13,17,20),'#e4c47b')
    d.rectangle((12,15,19,18),'#ffe8ad')
    d.rectangle((15,13,16,20),'#fff1c2')
    texture('item/emergency_repair_kit',a)
    write('models/item/emergency_repair_kit.json',dict(parent='minecraft:item/generated',
          textures=dict(layer0='bellwake:item/emergency_repair_kit')))

def panes():
    entries=[]
    for bits in itertools.product((0,1),repeat=4):
        name=window(*bits)
        for i,direction in enumerate(directions):
            cond=dict(zip(('left','right','top','bottom'),['true' if x else 'false' for x in bits]))
            cond['facing']=direction
            entries.append(dict(when=cond,apply=dict(model='bellwake:block/'+name,y=90*i)))
    a=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(a)
    rays=[
        [[(16,16),(13,11),(10,10),(9,7)],[(16,16),(19,13),(22,12),(23,9)],
         [(16,16),(16,20),(19,23),(19,25)],[(16,16),(13,17),(11,20),(7,20)],[(16,16),(19,16),(22,18)]],
        [[(9,7),(8,4),(6,2)],[(10,10),(7,12),(4,11),(2,12)],[(23,9),(27,6),(28,2)],
         [(22,12),(23,14),(29,12)],[(19,25),(17,27),(16,30)],[(19,23),(23,22),(26,26)],
         [(7,20),(3,24)],[(11,20),(12,24),(9,27),(8,29)],[(22,18),(25,18),(29,21)],
         [(13,11),(16,9),(19,13)],[(16,20),(21,19),(22,18)],[(7,12),(9,16),(7,20)]]]
    for stage,branches in enumerate(rays,1):
        for path in branches:
            d.line([(x+1,y) for x,y in path],fill='#182b39')
            d.line(path,fill='#9fcbcf')
            d.point(path[1],fill='#f6f3d6')
        d.polygon([(14,15),(16,14),(18,16),(17,18),(15,18)],fill='#deeedc')
        d.line((16,15,17,16,16,17),'#28384a')
        name='observation_window_fracture_'+str(stage)
        texture('block/'+name,a)
        parts=[]
        box(parts,'crack',0,0,1.54,16,16,14.46,'north south')
        parts[0]['faces']['south']['uv']=[16,0,0,16]
        render(name,parts,crack=name)
        for i,direction in enumerate(directions):
            entries.append(dict(when=dict(facing=direction,damage=str(stage)),apply=dict(model='bellwake:block/'+name,y=90*i)))
    write('blockstates/observation_window.json',dict(multipart=entries))
    write('models/item/observation_window.json',dict(parent='bellwake:block/observation_window_0000'))

def equipment():
    for i in range(2):
        parts=[]
        box(parts,'plate',0,0,0,16,16,16)
        render('hull_patch_'+str(i),parts,plate='patch_'+str(i))
    write('blockstates/hull_patch.json',dict(variants={'age='+str(i):dict(model='bellwake:block/hull_patch_'+str(int(i==5))) for i in range(6)}))
    for on,bright,key in [(False,False,'amber'),(True,False,'dim'),(True,True,'red')]:
        parts=[]
        box(parts,'steel',0,13,0,16,16,16)
        box(parts,'dark',0,12,0,16,13,16,'down west east north south')
        box(parts,'brass',2,10.5,2,14,12,14)
        box(parts,'bulb',5,3.5,5,11,10.5,11)
        for x in (2,12.5):
            for z in (2,12.5):
                box(parts,'dark',x,3.5,z,x+1.5,10.5,z+1.5)
                box(parts,'gold',x-.07,3.5,z-.07,x+1.57,4.25,z+1.57)
        box(parts,'brass',2,2,2,14,3.5,14,'down east west south north')
        box(parts,'dark',4,1,4,12,2,12)
        box(parts,'bulb',5,1,5,11,1.1,11,'down')
        parts[-2]['faces'].pop('down')
        for x,X,z,Z in [(4,5,4,12),(11,12,4,12),(5,11,4,5),(5,11,11,12)]:box(parts,'dark',x,1,z,X,1.2,Z,'down')
        render('emergency_light_'+key,parts,bulb='safety_'+key)
    write('blockstates/emergency_light.json',dict(variants={
        'alarm=false':dict(model='bellwake:block/emergency_light_amber'),
        'alarm=true,pulse=false':dict(model='bellwake:block/emergency_light_dim'),
        'alarm=true,pulse=true':dict(model='bellwake:block/emergency_light_red')}))
    write('models/item/emergency_light.json',dict(parent='bellwake:block/emergency_light_amber'))
    parts=[]
    housing(parts)
    box(parts,'dark',1.5,1.5,.97,14.5,14.5,1.5,'north up down east west')
    for x in (2,12):
        box(parts,'brass',x,2,.55,x+2,14,.97,'north up down east west')
        for y in (3,11.75):box(parts,'gold',x+.375,y,.28,x+1.625,y+1.25,.55)
    box(parts,'iron',4,4,.75,12,12,.97,'north up down east west')
    box(parts,'dark',5,5,.5,11,11,.75,'north up down east west')
    for i in range(8):box(parts,'gold' if i%2 else 'dark',4+i,2,.44,5+i,3,.97,'north up down east west')
    model('emergency_shutter',parts)
    variants('emergency_shutter',[({},'emergency_shutter')],'emergency_shutter')
    parts=[]
    housing(parts)
    def flat(k,x,y,X,Y,z):box(parts,k,x,y,z,X,Y,1.5,'north')
    flat('brass',1.5,1.5,14.5,14.5,1.26)
    flat('dark',2,2,14,14,.99)
    flat('screen',2.5,6,13.5,13.5,.86)
    for x in (3,7,11):
        flat('dark',x-.25,7,x+2.25,12.5,.76)
        flat('teal',x,7.25,x+2,12.25,.71)
        for i in range({3:3,7:2,11:4}[x]):
            flat('mint' if i<=1 else 'gold' if i==2 else 'red',x,7.25+i*1.25,x+2,8.25+i*1.25,.64)
        box(parts,'gold',x-.25,2.75,.42,x+2.25,5.25,.99,'north up down west east')
        box(parts,{3:'dark',7:'red',11:'mint'}[x],x+.125,3.125,.18,x+1.875,4.875,.42,'north up down west east')
    model('pressure_console',parts)
    variants('pressure_console',[({},'pressure_console')],'pressure_console')

def store(path,content):
    path.parent.mkdir(exist_ok=True,parents=True)
    path.write_text(json.dumps(content,indent=2,ensure_ascii=False)+'\n')
def resources():
    recipes={
        'emergency_light':['create:electron_tube','create:brass_sheet','minecraft:redstone_lamp',
                           'minecraft:red_stained_glass','bellwake:helmet_lamp'],
        'emergency_shutter':['create:shaft','create:cogwheel','create:brass_casing',
                             'create:precision_mechanism','bellwake:reinforced_plate'],
        'pressure_console':['bellwake:pressure_gauge','create:electron_tube','create:brass_casing',
                            'create:display_link','minecraft:comparator'],
        'emergency_repair_kit':['create:brass_sheet','minecraft:dried_kelp','bellwake:reinforced_seal',
                                'minecraft:leather','minecraft:iron_ingot']}
    for key,items in recipes.items():
        obj=json.loads((DATA/'recipe/trench_sonar.json').read_text())
        for a,item in zip('ABCDE',items):obj['key'][a]['item']=item
        obj['result']['id']='bellwake:'+key
        if key=='emergency_repair_kit':obj['result']['count']=2
        else:
            (DATA/f'loot_table/blocks/{key}.json').write_text(
                (DATA/'loot_table/blocks/iron_plating.json').read_text().replace('iron_plating',key))
        store(DATA/f'recipe/{key}.json',obj)
    for path in ('minecraft/tags/block/mineable/pickaxe.json','create/tags/block/non_movable.json'):
        f=DATA.parent/path
        obj=json.loads(f.read_text())
        for key in ('emergency_light','emergency_shutter','pressure_console','hull_patch'):
            if 'bellwake:'+key not in obj['values']:obj['values'].append('bellwake:'+key)
        store(f,obj)
    pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name='bellwake:'+k,
             functions=[dict(function='minecraft:set_count',count=n)])])
             for k,n in [('emergency_repair_kit',2),('pressure_glass',2),('observation_window',1)]]
    store(DATA/'loot_table/chests/damage_control.json',dict(type='minecraft:chest',pools=pools))
    obj=json.loads((assets/'sounds.json').read_text())
    loc=json.loads((assets/'lang/en_us.json').read_text())
    for k,v in {'hull':'Hull plates groan','glass':'Pressure glass splinters',
                'pipes':'Bilge pipes rattle','pop':'Pressure seal bursts'}.items():
        subtitle='subtitles.bellwake.station.'+k
        obj['station.'+k]=dict(subtitle=subtitle,sounds=['bellwake:station/'+k])
        loc[subtitle]=v
    store(assets/'sounds.json',obj)
    loc.update({
        'block.bellwake.emergency_light':'Emergency Light',
        'block.bellwake.emergency_shutter':'Emergency Shutter',
        'block.bellwake.pressure_console':'Pressure Control Console',
        'block.bellwake.hull_patch':'Temporary Hull Patch',
        'item.bellwake.emergency_repair_kit':'Emergency Repair Kit',
        'subtitles.bellwake.station.pressure':'Pressure klaxon sounds',
        'bellwake.mix.leaks':'Damage',
        'bellwake.mix.leaks_tip':'Visor leaks, strained glass, ruptures and rattling bilge pipes.',
        'bellwake.light.tip':'Install inside a surveyed room or power with redstone.',
        'bellwake.shutter.tip':'Mount above a window bay. Automatic shutters move faster with Create rotation.',
        'bellwake.shutter.shaft':'Turn the front shaft to speed up the blind',
        'bellwake.shutter.missing':'Mount directly above aligned Observation Windows',
        'bellwake.shutter.hold':'Holding shutters closed',
        'bellwake.shutter.auto':'Automatic protection restored',
        'bellwake.bilge.crack':'GLASS WARNING  •  %s atm  •  Check the pressure console',
        'bellwake.pane.tip':'Repair cracks with Pressure-Resistant Glass.',
        'bellwake.pane.repaired':'Pane sealed',
        'bellwake.pane.held':'Crack isolated  •  Fit Pressure-Resistant Glass',
        'bellwake.pane.crack':'Fracture  •  Fit Pressure-Resistant Glass to repair the pane',
        'bellwake.pane.leak':'LEAK  •  Repair the pane before it ruptures',
        'bellwake.patch.time':'Temporary seal  •  At most %s s remaining',
        'bellwake.patch.tip':'Seal damaged glass or a hole in a surveyed room for two minutes.',
        'bellwake.patch.finish':'Replace the patch with hull plating or an Observation Window.',
        'bellwake.patch.fitted':'Patch fitted  •  Replace within 2 minutes',
        'bellwake.patch.miss':'Target a cracked pane or the rim of a surveyed breach'
    })
    control={
        'tip':'Reads up to eight bilge pumps within %s blocks.',
        'title':'Pressure Control','pump':'Bilge','alerts':'Alarm ×%s','atm':'Pressure','water':'Flooding','hull':'Hull integrity',
        'prev':'Previous compartment','next':'Next compartment','offline':'No link',
        'room.0':'Custom room','room.1':'Workshop','room.2':'Moon pool','room.3':'Survey hall','room.4':'Control room','room.5':'Vault',
        'hold':'Close shutters','auto':'Resume automatic','test':'Test alarm','testing':'Testing…',
        'shutter_tip':'Hold this room’s shutters closed or return to automatic protection. Create rotation speeds up the springs.',
        'test_tip':'Sound the beacon and flash the lights for six seconds. The room stays dry and the gates stay put.',
        'scan':'Scanning for pumps…','missing':'No bilge pump within range','waiting':'Waiting for the room to load',
        'survey':'Right-click the pump in a sealed, dry room','drill':'Alarm test in progress',
        'open':'BREACH   •   Patch the hole before pumping',
        'leak':'Glass leaking   •   Lower shutter or repair',
        'crack':'Glass cracked   •   Fit pressure glass',
        'patch':'Temporary seal   •   Up to %s s left',
        'held':'Crack isolated   •   Repair the pane',
        'sound':'Hull sealed   •   Compartment dry',
        'stalled':'Water trapped   •   Turn the pump shaft','draining':'Pumping water overboard',
        'link':'Place the pump on the floor beside open air',
        'pump_at':'Pump   %s','fault_at':'Damage   %s','range':'Range   %s blocks',
        'none':'No shutters installed','shutters':'Shutters closed   %s / %s',
        'drive':'Shutters   %s / %s   •   Moving'
    }
    loc.update({'bellwake.control.'+k:v for k,v in control.items()})
    store(assets/'lang/en_us.json',loc)

def scene():
    b.clear()
    line(0,0,0,8,0,8,wood)
    line(1,1,6,7,4,6,green)
    for x in (1,7):line(x,1,6,x,5,6,iron)
    line(1,5,6,7,5,6,brass)
    for x in (3,4,5):
        for y in (2,3):put(x,y,6,'bellwake:observation_window',facing='north')
    put(4,4,6,'bellwake:emergency_shutter',dict(id='bellwake:emergency_shutter'),facing='north')
    put(4,4,5,'create:hand_crank',facing='north')
    stack(2,4,-1)
    put(6,1,4,'barrel',facing='north')
    put(6,2,4,'bellwake:pressure_console',facing='north')
    for x in (2,6):
        put(x,5,5,iron)
        put(x,4,5,'bellwake:emergency_light',dict(id='bellwake:emergency_light'))
    joins(b)
    template(assets/'ponder/emergency.nbt',b,[9,6,9])
if __name__=='__main__':
    steel()
    kit_icon()
    panes()
    equipment()
    resources()
    scene()
