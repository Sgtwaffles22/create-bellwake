"""Bellwake pressure systems. Measurements in blocks, origin at sill center, +Z out."""
from pathlib import Path
import json,struct,math
from math import pi,cos,sin
root=Path(__file__).parent/'res'
a=root/'assets/bellwake'
d=root/'data/bellwake'
def put(p,v):p.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n')
def load(p):return json.loads(p.read_text())
textures=['iron_plating','ivory_plating','winch_black','winch_brass','rusted_plating','winch_iron','ochre_plating']
navy,ivory,dark,brass,rust,steel,ochre=range(7)
amber,seal,blue,glint,red,wood,white,grey=range(7,15)
boxes=[]
def box(g,m,x,y,z,w,h,b,angle=0):
    assert min(w,h,b)>0
    boxes.append((g,m,x,y,z,w,h,b,angle))
def ring(g,m,x,y,z,r,t,b,n=12,relief=.012):
    for i in range(n):
        q=i*2*pi/n
        box(g,m,x-r*sin(q),y+r*cos(q),z,2*(r+t/2)*math.tan(pi/n),t,b+(i%2)*relief,q)
def lamp(x,y,z):
    box(0,dark,x,y,z,.57,.26,.12)
    box(0,brass,x,y,z,.49,.206,.146)
    box(0,amber,x,y,z,.42,.15,.155)

def frame(w,h):
    for i in [-1,1]:
        x=i*(w/2-.06)
        box(0,dark,x,h/2,0,.12,h,.61)
        for y in [.09,h-.1]:
            box(0,brass,x,y,0,.071,.078,.65)
    box(0,dark,0,h-.062,0,w-.24,.124,.61)
    box(0,brass,0,.012,0,w-.24,.024,.45)
def pierced(g,m,x,y,z,w,h,depth,cx,cy,pw,ph):
    # A through opening with four non-overlapping reveals, shared by both sides.
    left,right=cx-pw/2,cx+pw/2
    bottom,top=cy-ph/2,cy+ph/2
    for lo,hi in ((x-w/2,left),(right,x+w/2)):
        if hi>lo:box(g,m,(lo+hi)/2,y,z,hi-lo,h,depth)
    for lo,hi in ((y-h/2,bottom),(top,y+h/2)):
        if hi>lo:box(g,m,cx,(lo+hi)/2,z,pw,hi-lo,depth)
def pane(g,x,y,z,w,h):
    # The renderer draws a single two-sided sheet, with separate specular flecks.
    box(g,blue,x,y,z,w,h,.002)
    for i in range(-1,2):box(g,glint,x+i*.035,y+i*.05,z+.003,.032,.047,.002)
def hatch():
    # Axis runs through the front knuckles. The hinge stile stops behind the pin.
    for s in (-1,1):
        x=s*.44
        box(0,dark,x,1,-.083,.12,2,.444)
        for y in (.091,1.907):box(0,brass,x,y,-.083,.052,.052,.476)
    box(0,dark,0,1.951,-.083,.76,.098,.444)
    box(0,brass,0,.011,-.03,.76,.022,.44)
    z=.214
    # Recessed compression gasket overlaps both jambs and the closed leaf.
    # Keep its fixed lips outside the clear height of the open passage.
    pierced(0,seal,0,.97,.13,.79,1.92,.052,0,.9595,.70,1.861)
    pierced(1,ivory,0,.959,z,.736,1.87,.12,0,1.307,.346,.346)
    ring(1,brass,0,1.307,z,.208,.081,.145,8)
    ring(1,seal,0,1.307,z,.163,.027,.164,8)
    pane(1,0,1.307,z,.34,.34)
    # Shared black shoe and a single brass inlay below the flat enamel.
    box(1,dark,0,.132,z,.705,.174,.132)
    box(1,brass,0,.139,z,.603,.034,.144)
    for i in (-1,1):
        y=.94+i*.54
        box(0,dark,-.431,y,.154,.12,.252,.183)
        box(0,brass,-.415,y,.214,.10,.246,.103)
        box(1,dark,-.313,y,z,.214,.126,.15)
        box(1,brass,-.237,y,z,.056,.058,.171)
        box(1,dark,.165,.635,z+.068*i,.152,.152,.032)
        box(2,red,.231,.731,z+.092*i,.069,.28,.031,-.60)
        box(1,brass,.165,.635,z+.113*i,.073,.073,.023)
    for s in (-1,1):
        box(0,dark,0,1.943,-.083+s*.222,.50,.096,.054)
        box(0,brass,0,1.943,-.083+s*.245,.456,.08,.034)
        box(0,amber,0,1.943,-.083+s*.26,.416,.055,.027)
def cargo():
    # Through-pieces reproduce the mechanism on both faces. Joint 0 is
    # the permanent housing, 3/4 the carriages and 5/6 the pinions.
    hub=2.25
    box(0,dark,0,4.749,0,4.42,.486,.71)
    box(0,steel,0,4.962,0,4.86,.073,.81)
    box(0,brass,0,4.537,0,4.68,.055,.768)
    box(0,dark,0,.028,0,4.34,.056,.76)
    box(0,brass,0,.034,0,4.56,.028,.801)
    for s in [-1,1]:
        def part(g,m,x,y,w,h,depth,a=0):
            box(g,m,x*s,y,0,w,h,depth,a*s)
        def fixed(*args):part(0,*args)
        leaf=3 if s<0 else 4
        lock=leaf+10
        bolt=leaf+12
        def panel(*args):part(leaf,*args)
        def rotor(*args):part(lock,*args)
        # Thick jamb, recessed bronze guide, protected bolt receivers.
        fixed(dark,2.335,2.5,.33,5,.938)
        fixed(steel,2.444,2.50,.08,4.88,.978)
        fixed(brass,2.209,2.26,.061,4.38,.958)
        for y in (1.05,3.45):
            fixed(dark,2.32,y,.316,.474,.972)
            fixed(brass,2.32,y,.272,.296,.979)
            fixed(steel,2.32,y,.184,.217,.988)
            fixed(seal,2.32,y,.096,.092,.996)
        # Lamp guards and double-sided drive with solid bearing seats.
        fixed(navy,1.385,4.75,1.429,.332,.797)
        fixed(dark,1.424,4.755,.955,.30,.828)
        fixed(brass,1.424,4.755,.832,.217,.854)
        fixed(amber,1.424,4.755,.766,.144,.876)
        fixed(dark,.307,4.715,.608,.548,.735)
        gear=leaf+2
        for j in range(10):
            a=(j+(.5 if s>0 else 0))*pi/5
            box(gear,wood,s*.272-.243*sin(a),4.714+.243*cos(a),0,.079,.078,.833,a)
        ring(gear,brass,s*.272,4.714,0,.161,.098,.847,10,relief=.01)
        box(gear,steel,s*.272,4.714,0,.178,.178,.891)
        box(gear,brass,s*.272,4.714,0,.085,.085,.918)
        # Broad castings divide at the two ram housings, leaving clean fields of enamel.
        for j in range(3):panel(navy,1.115,.055+(j+.5)*1.48,2.17,1.48,.418)
        panel(dark,.132,2.287,.251,4.451,.544)
        panel(steel,.174,2.27,.103,4.404,.596)
        panel(brass,.091,2.27,.045,4.38,.607)
        panel(seal,.025,2.26,.05,4.40,.631)
        panel(dark,1.133,.296,2.053,.44,.574)
        panel(steel,1.133,.506,2.064,.057,.627)
        panel(brass,1.133,.288,1.784,.089,.614)
        panel(dark,1.175,4.292,1.91,.225,.534)
        for e in (-1,1):
            # Captive pistons above and below the wheel. The polished
            # moving rods disappear into their stationary sleeves.
            y=hub+e*1.20
            panel(dark,1.201,y,1.927,.423,.543)
            part(bolt,grey,1.673,y,1.217,.19,.605)
            part(bolt,brass,2.019,y,.232,.315,.661)
            part(bolt,seal,2.02,y,.047,.318,.688)
            panel(brass,.811,y,.933,.32,.712)
            panel(dark,.845,y,.66,.247,.727)
            for x in (.394,1.213):
                panel(steel,x,y,.139,.377,.754)
                panel(brass,x,y,.079,.091,.789)
        # A single inset flanks each half of the split lock.
        panel(dark,1.579,hub,1.11,1.853,.492)
        panel(steel,1.582,hub,.979,1.688,.516)
        panel(navy,1.581,hub,.888,1.583,.528)
        def band(fn,m,r,t,d,n=10):
            half=(r+t/2)*math.tan(pi/(2*n))
            # Offset alternating facets to prevent coplanar shimmer on the brass.
            # End on a flat cut at x=0 so no tooth crosses the parting line.
            for j in range(n+1):
                a=j*pi/n
                end=j==0 or j==n
                inset={.675:.018,.724:.012,.835:.011}[d] if end else 0
                fn(m,(half+inset)/2 if end else r*sin(a),hub+r*cos(a),half-inset if end else 2*half,t,d+.01*(j%2),-a)
        def disc(m,r,d,rows):
            for i in range(-rows,rows+1):
                h=2*r/(2*rows+1)
                width=math.sqrt(r*r-(h*i)**2)
                inset=.016 if m==seal else .009
                rotor(m,(width+inset)/2,hub+h*i,width-inset,h,d)
        band(panel,dark,.878,.363,.675)
        band(panel,brass,.928,.171,.724)
        disc(seal,.763,.795,6)
        band(rotor,rust,.624,.159,.835)
        for j in range(3):
            a=(j+.5)*pi/3
            rotor(brass,.377*sin(a),hub+.377*cos(a),.109,.483,.854,-a)
        disc(steel,.303,.877,2)
        rotor(dark,.112,hub,.214,1.443,.914)
        rotor(brass,.122,hub,.135,1.286,.944)
        rotor(ochre,.129,hub,.134,.288,.951)
        for e in (-1,1):rotor(seal,.121,hub+.537*e,.079,.078,.966)

def slider(w):
    frame(w,w)
    for s in [-1,1]:
        g=3 if s<0 else 4
        b=w/2-.095
        cx,cy=s*b*.5,w*.69
        # Leave the seam to the gasket and cut both the skin and the cast trim.
        pierced(g,ivory,s*(b+.036)/2,(w-.10)/2,0,b-.036,w-.142,.246,cx,cy,.255,.729)
        box(g,dark,s*.048,w/2-.05,0,.096,w-.136,.33)
        pierced(g,brass,cx,cy,0,.383,.81,.313,cx,cy,.263,.712)
        pierced(g,seal,cx,cy,0,.282,.736,.334,cx,cy,.198,.679)
        pane(g,cx,cy,0,.22,.695)
        # One continuous shoe and a flush push bar below the glass.
        box(g,dark,s*.737,.181,0,1.33,.282,.348)
        box(g,brass,s*.733,.183,0,1.216,.055,.363)
        box(g,dark,s*.707,1.122,0,1.106,.166,.325)
        box(g,brass,s*.707,1.122,0,.987,.105,.363)
        for side in [-1,1]:
            if s<0:box(0,steel,0,w-.174,.276*side,w-.35,.14,.14)
            box(0,dark,s*(w/2-.29),w-.205,side*.302,.361,.38,.28)
            box(0,brass,s*(w/2-.29),w-.19,side*.45,.116,.122,.042)
        x=s*.252
        gear=5 if s<0 else 6
        for j in range(10):
            q=(j+(0 if s<0 else .5))*pi/5
            box(gear,wood,x-.213*sin(q),w-.276+.213*cos(q),.38,.075,.078,.128+.014*s,q)
        ring(gear,brass,x,w-.276,.38,.144,.092,.17,10)
        box(gear,steel,x,w-.276,.38,.163,.163,.204)
        box(gear,brass,x,w-.276,.38,.081,.081,.231)
    lamp(.0,w-.16,-.31)
    for side in (-1,1):lamp(side*.821,w-.17,.312)
def vault():
    for j in range(4,36):
        y=(j+.5)/8
        r=math.sqrt(max(0,1.855**2-(y-2.5)**2))
        for k in [-1,1]:
            box(0,navy,k*(2.476+r)/2,y,-.22,2.476-r,.125,.51)
    for side in (-1,1):
        box(0,dark,side*2.25,2.5,-.2,.5,5,.574)
        box(0,dark,0,2.5+side*2.25,-.2,4,.5,.574)
    ring(0,brass,0,2.5,0,1.897,.123,.21,24)
    ring(0,brass,0,2.5,-.443,1.897,.123,.13,24)
    box(0,dark,-2.225,2.5,.338,.224,3.35,.281)
    for i in [-1,1]:
        box(7,dark,-2.04,2.5+i*1.29,.35,.83,.388,.266)
        for j in [-1,1]:
            box(0,brass,-2.225,2.5+i*1.29+j*.25,.338,.30,.135,.355)
            box(0,brass,i*2.31,2.5+j*2.31,.1,.14,.14,.052)
    for j in range(-22,23):
        width=2*math.sqrt(2.047**2-(j*.09)**2)
        box(7,navy,0,2.5+j*.09,.222,width,.09,.207)
    for r,t,z,b,m in [(2.042,.162,.23,.213,seal),(2.027,.095,.358,.12,brass),(1.889,.14,.36,.169,navy),(.84,.12,.379,.17,navy),(1.789,.13,.108,.077,brass)]:
        ring(7,m,0,2.5,z,r,t,b,16)
    for i in range(4):
        q=i*pi/2
        def spoke(g,m,r,z,w,h,b):box(g,m,-r*sin(q),2.5+r*cos(q),z,w,h,b,q)
        spoke(7,seal,1.24,.47,.31,1.528,.126)
        spoke(9+i,brass,1.266,.566,.177,1.575,.121)
        spoke(9+i,brass,1.61,.631,.449,.328,.19)
        spoke(9+i,seal,1.61,.732,.163,.163,.062)
        spoke(7,steel,1,.066,.132,1.51,.091)
    for z in [.826,-.08]:
        ring(8,red,0,2.5,z,.704,.131,.145,8)
        for i in range(2):box(8,red,0,2.5,z,.092,1.364,.084+.012*i,i*pi/2)
        box(8,brass,0,2.5,z,.381,.381,.193)
        box(8,dark,0,2.5,z,.16,.16,.247)
    box(0,dark,0,.248,-.198,3.96,.319,.601)
    box(0,brass,0,.252,-.198,3.647,.085,.616)
    box(0,dark,2.36,2.5,.31,.267,.612,.45)
    box(0,brass,2.36,2.5,.56,.202,.343,.064)
    lamp(0,4.759,.112)
    lamp(0,4.759,-.49)
def add(name,geom):
    boxes.clear()
    geom()
    if name=='cargo_gate':
        for g,m,x,y,z,w,h,d,angle in boxes:
            assert m not in (blue,glint)
            if g in (3,4,13,14,15,16):
                assert abs(x)+1e-6 >= (w*abs(cos(angle))+h*abs(sin(angle)))/2, (g,m,x,y)
    with (a/('models/'+name+'.bin')).open('wb') as stream:
        stream.write(struct.pack('>i',len(boxes)))
        for b in boxes:stream.write(struct.pack('>BB7f',*b))
    from cargo_finish import generate
    generate(a,boxes,name)
    print(name,len(boxes))
add('deck_hatch',hatch)
add('pressure_gate',lambda:slider(3))
add('cargo_gate',cargo)
add('hadal_vault',vault)

def cube(mat,x,y,z,X,Y,Z):
    return dict(name=mat,**{'from':[x,y,z],'to':[X,Y,Z]},faces={i:dict(texture='#'+mat) for i in ['north','south','east','west','up','down']})
tex={k:'bellwake:block/'+textures[n] for k,n in dict(particle=0,n=0,i=1,d=2,b=3,r=4,s=5,o=6).items()}
tex['g']='minecraft:block/blue_stained_glass'
tex['v']='minecraft:block/red_concrete'
cargo_tex={k:'bellwake:block/cargo_'+name for k,name in dict(
    particle='navy',n='navy',d='black',b='brass',s='steel',o='ochre',r='red').items()}
cargo_tex['v']=tex['v']
for id in ['deck_hatch','pressure_gate','hadal_vault','cargo_gate','airlock_drain','bulkhead_section']:
    drain=id=='airlock_drain'
    put(a/('blockstates/'+id+'.json'),dict(variants={'':dict(model='bellwake:block/'+id)}))
    block=dict(textures=tex if drain else cargo_tex)
    if drain:
        block['elements']=[cube('n',0,0,0,16,13,16),cube('d',1,13,1,15,13.3,15)]
        for x in [0,3,6,9,12,15]:block['elements'].append(cube('s',x,13,0,x+1,16,16))
        for z in [0,14]:block['elements'].append(cube('b',0,13,z,16,16,z+2))
        block['parent']='minecraft:block/block'
    put(a/('models/block/'+id+'.json'),block)
    for path in ('minecraft/tags/block/mineable/pickaxe.json','create/tags/block/non_movable.json'):
        p=root/'data'/path
        tag=load(p)
        if 'bellwake:'+id not in tag['values']:tag['values'].append('bellwake:'+id)
        put(p,tag)
    if id=='bulkhead_section':continue
    item=dict(parent='minecraft:block/block',textures=dict(cargo_tex,i='bellwake:block/cargo_navy',g=tex['g']))
    if drain:item=dict(parent='bellwake:block/airlock_drain')
    else:
        m=item['elements']=[]
        l=4 if id=='deck_hatch' else 1
        m.append(cube('d',l,0,6,16-l,16,10))
        m.append(cube('i' if id not in ['hadal_vault','cargo_gate'] else 'n',l+.6,.7,5.7,15.4-l,15.3,6))
        if id=='hadal_vault':
            m.append(cube('v',7,14.6,4.6,9,15.2,5.1))
            for n in range(16):
                angle=n*pi/8
                x=8+6*sin(angle);y=8+6*cos(angle)
                m.append(cube('b',x-.9,y-.9,5,x+.9,y+.9,5.68))
            m.extend([cube('b',1,7.56,4.6,15,8.44,5),cube('b',7.56,1,4.6,8.44,15,5),cube('v',5.7,5.7,4,10.3,10.3,4.6),cube('b',7,7,3.5,9,9,4)])
        elif id=='cargo_gate':
            item['textures']=cargo_tex
            for x in [1.1,13.83]:
                m.append(cube('d',x,.15,4.25,x+1.07,15.8,5.8))
                m.append(cube('b',x+.38,.5,4.1,x+.69,15.5,4.25))
            m.append(cube('d',1,14.2,4.04,15,16,5.75))
            for x in [3,10.5]:m.append(cube('v',x,14.65,3.85,x+2.5,15.38,4.05))
            for y in [3.8,10.72]:
                m.append(cube('s',2.27,y,4.76,13.73,y+.69,5.72))
                for x in [4.28,8.79]:m.append(cube('b',x,y-.12,4.34,x+2.93,y+.79,4.8))
            m.append(cube('d',7.41,.2,4.63,8.59,14.16,5.71))
            for x in (2.6,8.8):m.append(cube('b',x,.78,4.37,x+4.6,1.18,5.74))
            for i in range(16):
                x=8+2.69*sin(i*pi/8);y=7.61+2.69*cos(i*pi/8)
                m.append(cube('b',x-.632,y-.632,3.98,x+.632,y+.632,4.68))
            m.extend([cube('d',5.9,5.51,3.8,10.1,9.71,4.45),cube('r',6.22,5.82,3.64,9.78,9.40,3.85),
                cube('d',5.96,6.92,3.5,10.04,8.3,3.99),cube('b',6.2,7.24,3.25,9.8,7.98,3.51)])
        elif l==4:m.extend([cube('b',5.3,1.2,5.1,10.7,1.56,5.7),cube('b',5.6,8.5,5,10.4,13.3,5.7),cube('g',6.3,9.2,4.5,9.7,12.6,5),cube('v',6,4,4.5,7,7,5.7)])
        else:
            m.extend([cube('b',2,4.6,4.7,14,5.7,5.7),cube('d',7.63,.7,4.36,8.37,15.3,5.8),cube('b',2,1,5,14,2,5.7)])
            for x in [4,10]:m.extend([cube('b',x,8,5.02,x+2,13,5.7),cube('g',x+.34,8.45,4.4,x+1.66,12.55,5.04)])
    put(a/('models/item/'+id+'.json'),item)
    loot=load(d/'loot_table/blocks/iron_plating.json')
    put(d/('loot_table/blocks/'+id+'.json'),json.loads(json.dumps(loot).replace('iron_plating',id)))
keys={'P':'bellwake:reinforced_plate','S':'bellwake:reinforced_seal','A':'bellwake:abyssal_plate','G':'bellwake:pressure_glass','D':'minecraft:iron_door','B':'create:brass_sheet','C':'create:cogwheel','M':'create:mechanical_pump','V':'create:precision_mechanism','T':'bellwake:pressure_gate','H':'bellwake:deck_hatch','I':'minecraft:iron_bars','R':'bellwake:pressure_relay'}
patterns={'deck_hatch':'GSDCP','pressure_gate':'CHVHS','hadal_vault':'ATVAS','cargo_gate':'CTVTA','airlock_drain':'ICMCS'}
for id,pattern in patterns.items():
    parts=dict(zip('ABCDE',pattern))
    put(d/('recipe/'+id+'.json'),dict(type='create:mechanical_crafting',category='misc',pattern=[' A ','BCD',' E '],key={k:dict(item=keys[v]) for k,v in parts.items()},result=dict(id='bellwake:'+id,count=1),accept_mirrored=False))
# A white tile for vertex-tinted trims. The block atlas uses the smallest
# sprite to determine mip levels, so even a solid fill needs a 16px tile.
import zlib
def chunk(k,b):
    return struct.pack('>I',len(b))+k+b+struct.pack('>I',zlib.crc32(k+b))
(a/'textures/block/bulkhead_trim.png').write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,2,0,0,0))+chunk(b'IDAT',zlib.compress((bytes(1)+bytes([255])*48)*16))+chunk(b'IEND',b''))
