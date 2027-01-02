"""13.15.Beta. Run last, after station, emergency, ships, abyssal and lost_sites.
Creates original sprites and moving meshes. Waveforms are sampled from the final Vorbis assets."""
import json,math,ctypes as ct,ctypes.util
from PIL import Image,ImageDraw
from station import box,rim,model,variants,assets,write,directions
from deep_stations import data,write as save
from abyssal import mesh,detail,brasswork
from math import pi,sin,cos

REELS=[
  [
    "tug",
    "Towline",
    "Salvage tug",
    "Deck captain",
    [
      "The tow line went tight. I cut it.",
      "We're still going down.",
      "And the loose end's swimming back up to us."
    ]
  ],
  [
    "liner",
    "A Pencil Mark",
    "Ocean liner",
    "Purser",
    [
      "The little girl drew this room yesterday.",
      "She even got the crack in the glass.",
      "It only cracked a minute ago."
    ]
  ],
  [
    "survey",
    "Through the Hull",
    "Petrel",
    "Ida, listening post",
    [
      "Ellis, leave the headphones off. The cable's cut.",
      "There. That's the fourth bell.",
      "I can feel it in my teeth."
    ]
  ],
  [
    "cable",
    "Loose End",
    "Spindle",
    "Eli, cable office",
    [
      "Four knots in the shore line.",
      "Dad used to tie them for me so I could count in the dark.",
      "There's a fifth one now."
    ]
  ],
  [
    "paddle",
    "Return Passage",
    "Marigold",
    "Ferry master",
    [
      "Rose, lock the ticket office.",
      "I can see the passengers coming back.",
      "They're walking along the bottom."
    ]
  ]
]
LOOT=['bridge','purser','listening_post','cable_office','ticket_booth']
HINTS=['Search the bridge of a salvage tug.',"Check the ocean liner’s purser’s safe.",
       'Find the listening post on a survey sub.','Try the cable office on a cable ship.',
       'Search a paddle steamer’s ticket booth.']
WHEEL='reserve_flywheel'
DECK='black_box_reader'
BRACE='hull_band'
PIN='breakaway_coupling'
SEAL='station_charter'
def read(path):return json.loads(path.read_text())
def radial(p,k,r,z,w,h,d,a):
    mesh(p,k,-r*sin(a),r*cos(a),z,w,h,d,a)

def rotor():
    # The real rotor is open between the five spokes. Never bake a second
    # copy into the static world model. The inventory gets a parked version.
    moving=[]
    mesh(moving,2,0,0,0,4.1,4.1,15.8)
    mesh(moving,5,0,0,0,5,5,10.76)
    for side in (-1,1):
        mesh(moving,3,0,0,side*5.86,4.68,4.68,.96)
        mesh(moving,6,0,0,side*6.4,3.24,3.24,.14)
    for j in range(5):
        a=2*pi*j/5
        radial(moving,5,3.96,0,1.26,3.98,3.88,a)
        radial(moving,3,4.18,0,.52,3.42,4.2,a)
    for j in range(16):
        a=pi*j/8
        radial(moving,5 if j%2 else 2,6.26,0,2.43,1.33,6.58,a)
        if j%2==0:
            radial(moving,6 if j==0 else 3,6.99,0,1.23,.18,4.92,a)
        for s in (-1,1):
            radial(moving,6 if j==0 else 3,6.17,s*3.69,2.48,1.48,.88,a)
            if j%2==0:radial(moving,1 if j==0 else 5,6.17,s*4.26,.68,.64,.29,a)
    detail('inertia',moving)
    for on in (False,True):
        p=[]
        for x in (.2,14.2):
            for z in (0,13.08):box(p,'dark',x,0,z,x+1.6,16,z+2.92)
            # Leave inspection slots open to the turning bands on the rim.
            edge=.14 if x<1 else 15.23
            for y in (4.28,10.87):
                box(p,'iron',edge,y,2.92,edge+.63,y+.85,13.08)
            box(p,'dark',edge,7.07,2.92,edge+.63,8.93,13.08)
            box(p,'brass',edge-.08,7.31,5.06,edge+.71,8.69,10.94,'west east')
            box(p,'light' if on else 'teal',edge-.12,7.6,5.54,edge+.75,8.4,10.46,'west east')
            for y in (0,14):
                box(p,'brass',x-.2,y,.15,x+1.8,y+2,15.85)
                box(p,'gold',x+.22,y+.47,.02,x+1.38,y+1.54,15.98,'north south')
        for z in (.3,13.2):
            for y in (0,14.34):box(p,'steel',1.8,y,z,14.2,y+1.66,z+2.5)
            box(p,'dark',6.58,1.66,z+.55,9.42,5.4,z+1.95)
            box(p,'brass',5.07,5.4,z+.3,10.93,10.6,z+2.2)
        for y in (1.6,12.24):
            for x in (.1,14.08):
                for z in (.22,13.13):box(p,'iron',x,y,z,x+1.82,y+2.16,z+2.65)
        for x in (.05,14.04):
            for z in (.3,13.24):box(p,'brass',x,6.18,z,x+1.91,9.82,z+2.46)
            box(p,'light' if on else 'teal',x+.29,6.72,.1,x+1.62,9.28,15.9,'north south')
        box(p,'brass',5.1,14.66,.18,10.9,15.68,15.82,'north south')
        box(p,'light' if on else 'rust',5.75,14.84,.11,10.25,15.52,15.89,'north south')
        brasswork(WHEEL+('_on' if on else ''),p)
        if not on:
            box(p,'dark',6,6,.13,10,10,15.87)
            box(p,'gold',7,7,.02,9,9,15.98,'north south')
            # Parked octagonal rim, with horizontal and vertical spokes.
            box(p,'iron',7.24,1.88,5.71,8.76,14.12,10.29)
            box(p,'iron',1.88,7.24,5.72,14.12,8.76,10.28)
            for i in range(2):
                for lo,hi in [(1.1,2.59),(13.41,14.9)]:
                    box(p,'brass',5.38,lo,3.87,10.62,hi,12.13)
                    box(p,'brass',lo,5.38,3.87,hi,10.62,12.13)
                    if i:
                        for e in p[-2:]:
                            e['rotation']=dict(origin=[8,8,8],axis='z',angle=45)
                            e['from'][2]+=.02
                            e['to'][2]-=.02
            brasswork(WHEEL+'_item',p)
    variants(WHEEL,[({'lit':on},WHEEL+('_on' if on else '')) for on in (False,True)],WHEEL+'_item')

def transport():
    moving=[]
    mesh(moving,3,0,0,.15,2,2,.73)
    for j in range(8):
        a=pi*j/4
        radial(moving,5 if j%2 else 3,2.17,0,1.79,.73,.68,a)
        if j%2==0:radial(moving,6,1.35,.14,.69,1.02,.52,a)
    mesh(moving,1,0,0,.59,.87,.87,.22)
    detail('reel',moving)
    for on in (False,True):
        p=[]
        box(p,'teal',.35,.42,2,15.65,15.74,15.34)
        for y in (0,14.52):
            box(p,'dark',0,y,.14,16,y+1.48,15.65)
            box(p,'brass',1.5,y+.32,.05,14.5,y+1.16,.14)
        for x in (.12,14.52):
            box(p,'brass',x,1.48,.32,x+1.36,14.52,15.73)
            for y in (2.12,12.81):box(p,'gold',x+.25,y,.1,x+1.11,y+.85,.32)
        # Enamel maker's plates on the two exposed cheeks. The little
        # brass waveform is legible even when the deck is against a wall.
        for side in ('west','east'):
            def plaque(k,y,z,Y,Z):
                a,b=(.072,.12) if k=='dark' else (.02,.072)
                if side=='east':a,b=16-b,16-a
                box(p,k,a,y,z,b,Y,Z,side+' up down north south')
            plaque('dark',5.1,2.45,10.9,13.55)
            for j,h in enumerate((.47,.95,1.82,1.2,.53,1.04,.42)):
                u=4.37+1.12*j
                plaque('gold',8-h,u,8+h,u+.54)
            for u in (2.99,12.47):plaque('iron',7.73,u,8.27,u+.54)
        box(p,'dark',1.48,7.35,1.34,14.52,14.52,2)
        box(p,'iron',1.48,1.48,.66,14.52,7.35,2)
        box(p,'brass',2.57,4.42,.41,13.43,6.85,.66)
        box(p,'dark',3.08,4.86,.22,12.92,6.46,.41)
        for x in (3.5,5.5,7.5,9.5,11.5):
            box(p,'light' if on else 'teal',x,5.26,.12,x+1,6.06,.22)
        for x,k in ((2.36,'rust'),(4.68,'cream'),(7,'cream'),(9.32,'cream'),(11.64,'gold')):
            box(p,k,x,2.26,.21,x+1.86,3.81,.66)
        box(p,'dark',5.2,5.2,15.34,10.8,10.8,15.71)
        box(p,'brass',6.1,6.1,15.71,9.9,9.9,15.84)
        for x in (2.66,12.54):
            for y in range(5,12,2):box(p,'dark',x,y,15.34,x+.8,y+1.15,15.63)
        brasswork(DECK+('_on' if on else ''),p)
        if not on:
            for x in (4.76,11.24):
                box(p,'brass',x-1.89,8.8,.48,x+1.89,12.58,1.34)
                box(p,'dark',x-1.33,9.36,.37,x+1.33,12.02,.48)
                box(p,'cream',x-.56,10.13,.11,x+.56,11.25,.37)
            brasswork(DECK+'_item',p)
    variants(DECK,[({'lit':on},DECK+('_on' if on else '')) for on in (False,True)],DECK+'_item')



def armor():
    # Each side is tiled at the original UVs. The old plating pixels are never
    # redrawn behind a brace, so there are no overlapping faces at range.
    for key in ['iron','ivory','ochre','verdigris','rusted']:
        key+='_plating'
        p=[]
        def tile(k,u,v,U,V):
            for f in ['north','south','west','east','up','down']:
                if f in ('north','south'):box(p,k,u,v,0,U,V,16,f)
                elif f in ('west','east'):box(p,k,0,v,u,16,V,U,f)
                else:box(p,k,u,0,v,U,16,V,f)
        tile('skin',0,2,16,14)
        for flip in (False,True):
            a,b=(14,16) if flip else (0,2)
            tile('dark',0,a,16,a+.5) if not flip else tile('dark',0,b-.5,16,b)
            a,b=(a,b-.5) if flip else (a+.5,b)
            for u,U,k in [(0,1,'brass'),(1,2.5,'gold'),(2.5,13.5,'brass'),(13.5,15,'gold'),(15,16,'brass')]:
                tile(k,u,a,U,b)
        write('models/block/'+key+'_braced.json',dict(parent='minecraft:block/block',elements=p,
            textures=dict(particle='#skin',skin='bellwake:block/'+key,brass='bellwake:block/winch_brass',
                          gold='bellwake:block/winch_gold',dark='bellwake:block/winch_black')))
        write('blockstates/'+key+'.json',dict(variants={'braced=false':dict(model='bellwake:block/'+key),
            'braced=true':dict(model='bellwake:block/'+key+'_braced')}))
    path='blockstates/observation_window.json'
    entries=[m for m in read(assets/path)['multipart'] if 'braced' not in m['when']]
    # Each panel has two continuous straps bedded against the glass. At
    # a join the two half-width straps meet and share one brass mullion.
    for left,right in [(0,0),(0,1),(1,0),(1,1)]:
        p=[]
        for flip,joined in [(False,right),(True,left)]:
            def strap(k,x,y,X,Y,z,back):
                if flip:x,X=16-X,16-x
                # The backs of the metal straps remain visible through the pane.
                box(p,k,x,y,z,X,Y,back)
                box(p,k,x,y,16-back,X,Y,16-z)
            x,w=(0,.52) if joined else (1.52,.96)
            strap('brass',x,0,x+w,16,.36,1.58)
            for y in (3.46,10.58):
                strap('iron',x,y,x+w+.65,y+1.96,.18,.36)
                strap('gold',x+.09,y+.52,x+w+.18,y+1.44,.04,.18)
        name='observation_window_brace'+(f'_{left}{right}' if left or right else '')
        model(name,p)
        for i,d in enumerate(directions):
            entries.append(dict(when=dict(facing=d,braced='true',left=str(bool(left)).lower(),right=str(bool(right)).lower()),
                apply=dict(model='bellwake:block/'+name,y=i*90)))
    write(path,dict(multipart=entries))

def archive():
    # A filled gauge and three brass bottle straps replace the broken face.
    name='research_archive'
    p=read(assets/('models/block/'+name+'_open.json'))['elements']
    p=[e for e in p if e['from'][2] not in (.29,.15,0)]
    box(p,'teal',3.1,3.04,.29,12.9,12.96,15.71,'north south')
    for x in (4,7,10):
        box(p,'brass',x,4.16,.22,x+2,11.84,15.78,'north south')
        box(p,'dark',x+.29,4.64,.15,x+1.71,11.36,15.85,'north south')
        box(p,'light',x+.61,5.24,.09,x+1.39,10.76,15.91,'north south')
    for y in (5.9,9.59):box(p,'gold',3.54,y,.03,12.46,y+.51,15.97,'north south')
    box(p,'light',5.43,14.55,0,10.57,15.47,16,'north south')
    brasswork(name+'_restored',p)
    write('blockstates/'+name+'.json',dict(variants={
        'open='+o+',restored='+r:dict(model='bellwake:block/'+name+('_restored' if r=='true'
        else '_open' if o=='true' else ''),y=270) for o in ('false','true') for r in ('false','true')}))

def recipes():
    for k,parts,count in [
        (WHEEL,['create:clutch','create:brass_sheet','create:flywheel','create:shaft','bellwake:reinforced_plate'],1),
        (DECK,['create:electron_tube','create:cogwheel','create:precision_mechanism','minecraft:amethyst_shard','create:brass_casing'],1),
        (BRACE,['create:brass_sheet','minecraft:iron_nugget','bellwake:reinforced_plate','minecraft:iron_nugget','create:iron_sheet'],6),
        (PIN,['minecraft:chain','create:sturdy_sheet','create:clutch','bellwake:reinforced_seal','create:brass_sheet'],1),
        (SEAL,['minecraft:paper','create:brass_sheet','minecraft:compass','create:electron_tube','minecraft:paper'],1)]:
        obj=read(data/'recipe/trench_sonar.json')
        obj['key']={c:dict(item=id) for c,id in zip('ABCDE',parts)}
        obj['result']=dict(id='bellwake:'+k,count=count)
        save('recipe/'+k,obj)
    for k in (WHEEL,DECK):
        drop=read(data/'loot_table/blocks/trench_sonar.json')
        drop['pools'][0]['entries'][0]['name']='bellwake:'+k
        save('loot_table/blocks/'+k,drop)
        for path in ('create/tags/block/non_movable','minecraft/tags/block/mineable/pickaxe'):
            tag=read(data.parent/(path+'.json'))
            if 'bellwake:'+k not in tag['values']:tag['values'].append('bellwake:'+k)
            save('../'+path,tag)
    # Two bands are enough to protect the pair of replacement lab panes.
    for table in ('lab_spares','damage_control'):
        path='loot_table/chests/'+table
        obj=read(data/(path+'.json'))
        item='bellwake:'+BRACE
        pool=dict(rolls=1,entries=[dict(type='minecraft:item',name=item,
            functions=[dict(function='minecraft:set_count',count=2)])])
        obj['pools']=[p for p in obj['pools'] if not any(e.get('name')==item for e in p['entries'])]+[pool]
        save(path,obj)
    for (track,*_),table in zip(REELS,LOOT):
        path='loot_table/chests/'+table
        obj=read(data/(path+'.json'))
        id='bellwake:black_box_'+track
        pool=dict(rolls=1,entries=[dict(type='minecraft:item',name=id)])
        # The tug shares its bridge supplies with two larger vessels.
        if table=='bridge':
            pool['conditions']=[dict(condition='minecraft:location_check',predicate=dict(structures='bellwake:salvage_tug'))]
        obj['pools']=[p for p in obj['pools'] if not any(e.get('name')==id for e in p['entries'])]+[pool]
        save(path,obj)


def sprites():
    # Original inventory sprites. Shared bevels and key light on brass, worn iron and wax.
    ink='#191824'
    iron=('#aeb9b1','#576577','#334051')
    gold=('#ffe09e','#bf7c37','#774226')
    paper=('#fff1bd','#dfbd84','#a97a5a')
    red=('#ffab70','#c04231','#79232c')
    dark=('#53525a','#373344','#232535')
    def start():
        nonlocal img,d
        img=Image.new('RGBA',(32,32))
        d=ImageDraw.Draw(img)
    img=d=None
    def frame(x,y,r,b,c):
        a,m,g=c
        d.rectangle((x,y,r,b),fill=m,outline=ink)
        d.line((x+1,b-2,x+1,y+1,r-2,y+1),a)
        d.line((x+1,b-1,r-1,b-1,r-1,y+1),g)
        d.point((x+2,y+2),a)
    def bolt(x,y,c=gold):
        d.rectangle((x-1,y-1,x+1,y+1),c[2])
        d.rectangle((x-1,y-1,x,y),c[0]);d.point((x,y),c[1])
    def finish(k):
        img.save(assets/('textures/item/'+k+'.png'))
        write('models/item/'+k+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':'bellwake:item/'+k}})
    start()
    frame(5,3,26,26,iron)
    frame(7,5,24,24,dark)
    d.rectangle((10,8,21,21),(0,0,0,0))
    for y in (4,20):
        frame(2,y,29,y+7,gold)
        d.line((10,y+3,21,y+3),gold[0]);d.line((9,y+4,22,y+4),gold[2])
        for x in (6,25):bolt(x,y+3,iron)
    frame(9,14,22,18,iron)
    finish(BRACE)
    start()
    frame(9,1,22,16,iron)
    frame(12,4,19,12,dark)
    d.rectangle((14,6,17,9),(0,0,0,0))
    frame(6,11,25,25,gold)
    frame(9,18,22,30,iron)
    frame(12,22,19,28,dark)
    d.rectangle((14,24,17,26),(0,0,0,0))
    frame(4,12,27,20,dark)
    frame(1,13,30,18,red)
    for x in (7,24):bolt(x,15)
    frame(11,11,20,20,gold);frame(13,13,18,18,red)
    finish(PIN)
    start()
    frame(5,4,25,27,paper)
    frame(3,2,27,7,gold)
    for x in (4,23):frame(x,2,x+4,7,paper)
    frame(3,24,26,29,gold)
    for y,w in [(10,9),(12,12),(15,6),(17,8),(19,4)]:d.line((9,y,9+w,y),paper[2])
    d.polygon([(17,21),(25,21),(24,30),(21,28),(18,30)],fill=red[2],outline=ink)
    d.ellipse((14,14,28,27),fill=red[1],outline=ink)
    d.ellipse((16,16,26,25),outline=red[0])
    d.line((18,21,21,23,24,21),gold[0]);d.line((21,18,21,22),gold[0]);d.line((19,19,23,19),gold[0])
    finish(SEAL)
    for i,(name,*_) in enumerate(REELS):
        start()
        t=['#f99a41','#ffe6b7','#70ddbf','#85b5ed','#e66768'][i]
        frame(6,2,25,14,iron);frame(9,5,22,11,dark)
        d.rectangle((11,6,20,8),(0,0,0,0))
        frame(2,8,29,28,dark)
        frame(3,10,28,26,iron)
        frame(5,10,26,21,dark)
        for x in (10,21):
            d.ellipse((x-4,11,x+4,19),fill=gold[1],outline=gold[0])
            d.ellipse((x-3,12,x+3,18),fill=ink)
            bolt(x,15,gold)
        for x in (2,26):
            for y in (8,24):frame(x,y,x+4,y+5,gold)
        frame(7,21,24,27,dark)
        for k in range(5):
            x=9+k*3
            d.rectangle((x,23,x+1,25),t if k<=i else iron[2])
        d.line((9,9,22,9),t)
        finish('black_box_'+name)

def trace(path):
    # libsndfile is needed only to rebuild the display, never in Minecraft.
    class Info(ct.Structure):
        _fields_=[('frames',ct.c_int64)]+[(n,ct.c_int) for n in ('rate','channels','format','sections','seekable')]
    lib=ct.CDLL(ct.util.find_library('sndfile'))
    lib.sf_open.restype=ct.c_void_p
    lib.sf_readf_float.restype=ct.c_int64
    info=Info()
    f=ct.c_void_p(lib.sf_open(bytes(path),0x10,ct.byref(info)))
    if not f:raise ValueError(path)
    try:
        n=info.frames
        assert n==691200 and info.channels==1 and info.rate==48000,(n,path)
        buf=(ct.c_float*n)()
        assert lib.sf_readf_float(f,buf,ct.c_int64(n))==n
    finally:lib.sf_close(f)
    rms=[]
    for j in range(88):
        samples=buf[j*n//88:(j+1)*n//88]
        rms.append(math.sqrt(sum(x*x for x in samples)/len(samples)))
    assert .04<max(rms)<.95
    return bytes(round(8*(v/max(rms))**.64) for v in rms)

def text():
    labels=read(assets/'lang/en_us.json')
    sounds=read(assets/'sounds.json')
    waves=b''
    def group(prefix,values):
        for k,t in values.items():labels['bellwake.'+prefix+'.'+k]=t
    for k,t in [(WHEEL,'Reserve Flywheel'),(DECK,'Black Box Reader')]:labels['block.bellwake.'+k]=t
    for k,t in [(BRACE,'Hull Band'),(SEAL,'Station Charter'),(PIN,'Breakaway Coupling')]:labels['item.bellwake.'+k]=t
    for (name,title,ship,role,lines),hint in zip(REELS,HINTS):
        labels['item.bellwake.black_box_'+name]='Black Box • '+title
        group('log.'+name,dict(ship=ship+'  /  '+title,role=role,hint=hint,**{'line'+str(i):v for i,v in enumerate(lines)}))
        id='black_box.'+name
        sub='subtitles.bellwake.'+id
        sounds[id]=dict(subtitle=sub,sounds=[dict(name='bellwake:black_box/'+name,attenuation_distance=16)])
        labels[sub]=ship+' recording plays'
        waves+=trace(assets/('sounds/black_box/'+name+'.ogg'))
    (assets/'models/recordings.bin').write_bytes(waves)
    write('sounds.json',sounds)
    group('log',dict(title='Black Box',time='Playing  %s / 14 s',wind='Winding  %s%%',locked='No copy',ready='Copy ready',
        count='%s / 5',play='Wind & play',stop='Stop',slot='Reel %s',missing='Signal missing',
        loaded='Black box loaded',idle='Waiting for rotation',
        turn='Turn the rear crank or connect a powered shaft.',automatic='Playback starts when the spring is wound.',
        media='Load a black box and turn the rear shaft.',keep='The deck keeps a copy. You keep the original.',
        tip='Wind a crew recording with a Create shaft or crank.',busy='Stop the current reel before loading another.',
        queued='%s • Turn the rear shaft to play.'))
    group('band',dict(tip='Fit to intact hull plating or an observation window to absorb one impact.',
        repair='Repair the glass before fitting a band.',already='This section is already reinforced.',fitted='Hull band secured'))
    group('inertia',dict(tip='Store spare rotation for up to 30 s at 16 RPM. Redstone holds the brake.',
        bilge='Directly beside a bilge shaft it waits for a sealed, flooded room.',
        **{k:t+' • %1$s%% • %2$s s' for k,t in [('braked','Brake set'),('overload','Overstressed'),
        ('running','Running on reserve'),('full','Fully wound'),('charging','Charging'),('ready','Standing by'),('empty','Empty')]}))
    group('charter',dict(tip='Restore a drained laboratory. Run the archive-side pump and use this on the open archive.',
        needed='Use a Station Charter to restore this laboratory.',locked='Recover the research archive first.',
        seal='Repair the hull and gate, replace temporary patches, then drain and equalize both rooms.',
        power='Turn the bilge crank beside the archive.',done='Station restored • Keeper %s',
        keeper='%1$s • Air reserve %2$s / %3$s s',full='Backtank already full',
        pump='Turn the crank beside the archive to store air.',transfer='Added %1$s s • Reserve %2$s s'))
    group('echo',dict(restored_station='Restored laboratory'))
    group('control',dict(reserve='Reserve   %s%%',brake='Brake set   %s%%',backup='On reserve   %s%%'))
    group('mix',dict(recordings='Black boxes',recordings_tip='Crew recordings also use the Jukebox and Note Blocks slider.'))
    for i,s in enumerate(['Free ascent','Awaiting cable','Ascent blocked','Venting airlock'],14):
        group('bell.state',{str(i):s});group('panel.state',{str(i):s})
    group('gear',dict(page3='Rescue',pin_tip='Fit at the dock with a ballast tank. Full ballast can lift the cabin without a cable.',
        cut_tip='Disconnect the cable and spend the ballast. Confirm within three seconds.',
        blow='Blow tanks',cut='Release',cut_confirm='Cut cable',pin_missing='Not fitted',pin_ready='Fitted',free='Line released',
        need_ballast='Install emergency ballast first',ballast_level='Ballast reserve',above='Release below the waterline.',
        roof='Secure the airlock before releasing.',broken='Winch lost • Emergency ascent',
        detached='Cable released • Ballast spent',gone='Winch lost • Leave the cabin when safe.',
        misaligned='Line out of reach. Align the hoist and check clearance.',afloat='At the surface • Use the winch control to reconnect.',
        caught='Cable secured • Winch controls restored',
        rehook='Reattach',rehook_tip='Catch the cable under the original winch. No rotation required.',
        adrift='Adrift',rescue_lost0='The original winch is gone.',
        rescue_lost1='Leave the cabin when the surface is safe.',rescue_lost2='An empty cabin is removed after 10 seconds.',
        rescue_surface0='The bell is floating below the hoist.',rescue_surface1='The pilot can reattach without power.',
        rescue_surface2='Restore rotation to haul the bell home.',
        rescue_blocked0='Something is blocking the ascent.',rescue_blocked1='Clear the path above the cabin.',
        rescue_blocked2='Watch the air gauge while you wait.',
        rescue_lock0='The docking bay is equalizing.',rescue_lock1='Stay aboard while the shutters open.',
        rescue_lock2='The bell will rise automatically.',
        rescue_fit0='Fit the coupling here at the winch.',rescue_fit1='Install ballast and spin the shaft at home.',
        rescue_fit2='A full tank protects an occupied bell.',rescue_check0='Confirm cable release within 3 seconds.',
        rescue_check1='Hoses disconnect. Cargo stays at the winch.',rescue_check2='Ascent uses the full ballast charge.',
        rescue_free0='Rising on ballast. Watch the air gauge.',rescue_free1='Refill from a held backtank if needed.',
        rescue_free2='Stay aboard until the cabin surfaces.',rescue_help0='Emergency ascent needs no shaft power.',
        rescue_help1='Use only below water with full ballast.',rescue_help2='Select Release, then confirm Cut cable.'))
    write('lang/en_us.json',labels)

def lessons():
    from outpost import b,put,line,iron,green,brass,wood,template
    from station import joins
    def base():
        b.clear()
        line(0,0,0,6,0,6,wood)
        for i in range(7):
            for x,z in [(i,0),(i,6),(0,i),(6,i)]:put(x,0,z,iron)
    base()
    put(2,1,3,'bellwake:bilge_pump',facing='east')
    put(2,2,3,'bellwake:pressure_gauge',facing='north')
    put(3,1,3,'bellwake:reserve_flywheel',facing='east')
    put(4,1,3,'create:hand_crank',facing='east')
    line(1,1,5,5,2,5,green)
    for x in (1,5):put(x,3,5,'lantern')
    template(assets/'ponder/standby.nbt',b,[7,4,7])
    base()
    line(1,1,4,5,3,4,green)
    line(1,1,4,5,1,4,iron)
    for x in range(2,5):
        for y in (2,3):put(x,y,4,'bellwake:observation_window',facing='north')
    joins(b)
    template(assets/'ponder/hull_work.nbt',b,[7,5,7])
    base()
    for x in range(1,6):put(x,1,3,brass if x==3 else green)
    put(1,2,3,'lantern')
    put(5,2,3,'barrel',facing='north')
    put(3,2,3,'bellwake:black_box_reader',facing='north')
    put(3,2,4,'create:hand_crank',facing='south')
    put(3,1,2,iron)
    put(3,2,2,'comparator',facing='south')
    put(3,2,1,'redstone_lamp')
    template(assets/'ponder/crew_reels.nbt',b,[7,4,7])

if __name__=='__main__':
    rotor();transport();armor();archive();sprites();recipes();text()
    lessons()
