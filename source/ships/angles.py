"""Block-built wrecks with reusable angled hull blocks. Local north points outward."""
import fairing, lines, liner, tug
import json
import sections as lib
from sections import ART,RES,PAINT,SQUARE,box,cut,define,place,prism

# Profile planes use (y,z) for slopes and (z,x) for plan-view tapers.
# The thin and thick halves of a pair meet on a half-block edge.
PROFILES={
    'slope': (0,1,-1,0),
    'overhang': (0,-1,-1,-1),
    'corner': (1,-1,-1,-1),
    'shallow_toe': (0,2,-1,0),
    'shallow_heel': (0,2,-1,1),
    'inverted_shallow_toe': (0,-2,-1,-2),
    'inverted_shallow_heel': (0,-2,-1,-1),
    'steep_toe': (0,1,-2,-1),
    'steep_heel': (0,1,-2,0),
    'inverted_steep_toe': (0,-1,-2,-2),
    'inverted_steep_heel': (0,-1,-2,-1),
    'left_taper_toe': (1,-2,-1,-2),
    'left_taper_heel': (1,-2,-1,-1),
    'right_taper_toe': (1,-2,1,-1),
    'right_taper_heel': (1,-2,1,0),
}
PLATES={'bellwake:'+m+'_plating':m for m in PAINT}
W='water'
DIR=((0,-1),(1,0),(0,1),(-1,0))


def name(m,key):
    return 'wreck_angle_'+m+'_'+key


def triangular_corner(m, inverted, inner=False):
    """An outer tip or its matching cut-back plate. The north-facing variant tapers to the northwest."""
    key = ('inverted_' if inverted else '')+('inner_' if inner else '')+'tri_corner'
    faces = []

    def triangle(a,b,c):
        points=[a,b,c]
        if inverted:
            points=[(x,1-y,z,u,v) for x,y,z,u,v in reversed(points)]
        vertices=[[round(n,7) for n in (x,y,z,.002+.996*u,.002+.996*v)]
                  for x,y,z,u,v in points]
        faces.append(dict(texture=m,vertices=vertices+[vertices[-1]]))

    # Three right triangles meet at the solid back corner. Each matches
    # the end of an existing slope or vertical corner in the next cell.
    a,b,c,d=(1,0,0),(0,0,1),(1,1,1),(1,0,1)
    if inner:
        e,f,g=(0,0,0),(1,1,0),(0,1,1)
        sides=[((d,b,e,a),(0,2)),((d,a,f,c),(2,1)),((d,c,g,b),(0,1)),
               ((e,f,a),(0,1)),((e,b,g),(2,1)),((c,f,g),(0,2))]
    else:
        sides=[((d,b,a),(0,2)),((d,a,c),(2,1)),((d,c,b),(0,1))]
    for points,(i,j) in sides:
        ring=[p+(p[i],1-p[j]) for p in points]
        for k in range(1,len(ring)-1):
            triangle(ring[0],ring[k],ring[k+1])

    # Unfold the three-tip face in its own plane. Clip at texture repeats
    # before mapping back to XYZ, keeping the plating pixels square.
    base,height=2**.5,1.5**.5
    face=[(0,0),(base,0),(base/2,height)]
    for u,v in ((0,0),(1,0),(0,1)):
        poly=cut(cut(face,-1,0,-u),1,0,u+1)
        poly=cut(cut(poly,0,-1,-v),0,1,v+1)
        def point(s,t):
            y=t/height
            xyz=(1-s/base+y/2,y,s/base+y/2)
            if inner:xyz=tuple(1-w for w in xyz)
            return (*xyz,s-u,1-(t-v))
        for i in range(1,len(poly)-1):
            triangle(point(*poly[0]),point(*poly[i]),point(*poly[i+1]))

    cuts=((1,-1,1,0 if inner else 1),)
    shape=fairing.hull_shape(fairing.facets(cuts),(False,inverted,False))
    ident=name(m,key)
    lib.PARTS[ident]=(dict(name=ident,metal=m,**shape),
        dict(parent='minecraft:block/block',loader='bellwake:wreck',
             textures={m:lib.TEX[m],'particle':lib.TEX[m]},faces=faces))


def facets():
    if name('iron','slope') in lib.PARTS:return
    for m in PAINT:
        for inverted in (False,True):
            for inner in (False,True):
                triangular_corner(m,inverted,inner)
        # Three facets ease the transition from a square transom to a flat side.
        profiles=[(key,ax,[(u,v,c)]) for key,(ax,u,v,c) in PROFILES.items()]
        profiles.append(('rounded_corner',1,[(-2,-1,-1),(-1,-1,-.75),(-1,-2,-1)]))
        for key,ax,cuts in profiles:
            polygon=SQUARE
            bounds=[]
            for u,v,c in cuts:
                polygon=cut(polygon,u,v,c)
                bounds.append((*lib.xyz(ax,-u,-v,0),-c))
            part=define('angle_'+m+'_'+key,m,(prism(m,polygon,axis=ax),))
            assert part==name(m,key)
            entry=lib.PARTS[part][0]
            del entry['boxes']
            entry.update(fairing.hull_shape(fairing.facets(tuple(bounds))))
            # The long edge of a diagonal is sqrt(2) blocks. Split its UVs at one
            # repeat, preserving square rivets instead of stretching a single tile.
            model=lib.PARTS[part][1]
            quads=[]
            for face in model['faces']:
                a,b,c,d=face['vertices']
                def length(a,b):return sum((x-y)**2 for x,y in zip(a[:3],b[:3]))**.5
                span=length(a,b)
                # Cap faces already have planar UVs. Remap every oblique
                # extrusion edge, including the short facets of a rounded corner.
                if a[ax]!=b[ax] or a[ax]==d[ax] or sum(x!=y for x,y in zip(a[:3],b[:3]))<2:
                    quads.append(face)
                    continue
                def corner(p,q,t,uv,v):
                    return [*(round(x+(y-x)*t,6) for x,y in zip(p[:3],q[:3])),.002+.996*uv,.002+.996*v]
                for start,end in ([(0,1),(1,span)] if span>1 else [(0,span)]):
                    left,right=start/span,end/span
                    quads.append(dict(texture=m,vertices=[
                        corner(a,b,left,0,1),corner(a,b,right,end-start,1),
                        corner(d,c,right,end-start,0),corner(d,c,left,0,0)]))
            model['faces']=quads
            model['parent']='minecraft:block/block'


def trim(s,kind):
    """Lay continuous waterlines before fitting the bilge and deckhouse trim."""
    facets()
    plan=lines.PLANS[kind]
    blocks=s.blocks.copy()
    top=plan.height

    def shell(x,y,z):
        return (abs(x)<=lines.width(kind,y,z) and
                (kind!='tug' or y<=tug.height(z)) and
                (kind!='liner' or y<=liner.sheer(z)))

    def metal(p):
        # The submarine's dark belt and the steamer's red stripe stay intact
        # amidships. Use the closest riveted finish on their curved ends.
        state=s.get(*p)
        if kind=='survey' and state=='polished_blackstone':return 'iron'
        if kind=='paddle' and state=='red_terracotta':return 'rusted'
        return PLATES.get(state)

    def fit(p,key,heading):
        if not metal(p):return False
        place(s,p,name(metal(p),key),heading)
        return True

    def pair(p,q,key,heading):
        if not (metal(p) and metal(q)):return False
        fit(p,key+'_toe',heading)
        fit(q,key+'_heel',heading)
        return True

    # Fit both sides to the same hull lines. Fittings and the intentional
    # breaches are already in place, so this pass never fills a missing cell.
    for y in range(top+1):
        upper=kind=='survey' and y>5
        for z in range(plan.length):
            dz=1 if 2*z<plan.length else -1
            for w,cuts in enumerate(lines.section(kind,y,z)):
                if not cuts or not shell(w,y,z):continue
                for side in (-1,1) if w else (1,):
                    p=(side*w,y,z)
                    m=metal(p)
                    if not m:continue
                    # Keep the finish across the inner and outer halves of
                    # the same sloping strake, even where a cut spans 3 cells.
                    outer=side*lines.width(kind,y,z)
                    m=PLATES.get(blocks.get((outer,y,z)),m)
                    part,rot=fairing.block(m,cuts,side,dz,upper)
                    place(s,p,part,rot)

    if kind=='tug':
        for z in (*range(13),*range(59,plan.length)):
            deck=tug.height(z)
            for w,cuts in enumerate(lines.section(kind,deck,z)):
                if not cuts:continue
                for side in (-1,1):
                    p=(side*w,deck+1,z)
                    if metal(p):
                        part,rot=fairing.block(metal(p),cuts,side,1 if z<13 else -1,False)
                        place(s,p,part,rot)
    if kind=='survey':
        # Fair the rudder into the pressure vessel, then round the diving planes.
        pair((0,10,65),(0,10,64),'shallow',2)
        pair((0,10,63),(0,9,63),'steep',0)
        for zc in (11,61):
            for side in (-1,1):
                for dz in (-1,1):
                    turn=(0 if side<0 else 1) if dz<0 else (3 if side<0 else 2)
                    fit((side*6,5,zc+2*dz),'corner',turn)
                    fit((side*7,5,zc+dz),'corner',turn)
                fit((8*side,5,zc),'slope',1 if side>0 else 3)

    # Outfitting is independent of the waterlines. Round the outer corners
    # of the bridge, wheelhouse, funnels and winches without cutting interior walls.
    def solid(x,y,z):
        b=blocks.get((x,y,z),W)
        return b in PLATES or b in ('polished_deepslate','polished_blackstone','red_terracotta',
            'dark_oak_planks','spruce_planks','waxed_cut_copper','waxed_oxidized_cut_copper',
            'smooth_quartz','gray_stained_glass','cyan_stained_glass','light_blue_stained_glass')
    for (x,y,z),state in blocks.items():
        if state not in PLATES or y<8 or shell(x,y,z) or s.get(x,y,z)!=state:continue
        around=[solid(x+dx,y,z+dz) for dx,dz in DIR]
        rot=next((i for i in range(4) if not around[i] and not around[i-1]
                  and around[(i+1)%4] and around[(i+2)%4]),None)
        if rot is not None:
            fit((x,y,z),'rounded_corner',rot)
        elif abs(x)>=2 and around.count(False)==1:
            rot=around.index(False)
            dx,dz=DIR[rot]
            up,down=solid(x,y+1,z),solid(x,y-1,z)
            if up!=down and dx*x>=0 and solid(x-dx,y,z-dz):
                fit((x,y,z),'slope' if down else 'overhang',rot)


def marking(s):
    # Raised ivory stencil on the flat upper strake of the tug, legible on both sides.
    for d,rotation in ((-1,3),(1,1)):
        for i,rows in enumerate([('111','101','101','101','111'),('111','001','010','010','010')]):
            for lower in range(2):
                parts=[box('rusted',0,0,.036,1,1,1)]
                for row,pattern in enumerate(rows):
                    for col,bit in enumerate(pattern[::-1]):
                        if bit=='0':continue
                        y0=max(0,1.86-(row+1)*.344-(1-lower))
                        y1=min(1,1.86-row*.344-(1-lower))
                        if y0<y1:
                            parts.append(box('ivory',.125+col*.25,y0,0,.375+col*.25,y1,.036))
                digit=define('stencil_'+str(i)+'_'+str(lower),'rusted',tuple(parts))
                place(s,(d*8,7-lower,43+i if d<0 else 44-i),digit,rotation)


def finish(s,kind):
    # Keep the original wreck tools, controls, fittings and loot. Restore solid
    # corroded plates beneath removed fans so they leave no holes in the deck.
    for pos,state in list(s.blocks.items()):
        if 'coral' in state:s.set(*pos,'bellwake:verdigris_plating' if 'coral_block' in state else W)
    if kind=='paddle':
        # Open cargo door immediately ahead of the port wheel, folded against the hull.
        for z in (21,25):
            s.fill(-9,3,z,-9,7,z,'bellwake:ochre_plating')
        for y in (3,7):
            s.fill(-9,y,22,-9,y,24,'bellwake:ochre_plating')
        s.fill(-10,4,19,-10,6,21,'bellwake:verdigris_plating')
        s.set(-11,5,20,'chiseled_copper')
        for y in (4,6):s.set(-11,y,21,'waxed_cut_copper_slab[type=bottom]')
    z0,y0,w,h,end={
        'tug':(27,4,4,3,-4),'liner':(35,5,3,2,-8),'paddle':(22,4,3,3,0),
        'survey':(38,5,5,3,-3),'cable':(49,5,3,2,-4)
    }[kind]
    left=min(x for x,y,z in s.blocks)
    s.fill(left,y0,z0,end,y0+h-1,z0+w-1,W)
    trim(s,kind)
    if kind=='tug':marking(s)
    assert all(s.get(x,y,z)==W for x in range(left,end+1) for y in range(y0,y0+h) for z in range(z0,z0+w))
    assert not any('coral' in state for state in s.blocks.values())


def write():
    # Retain the old library as-is for existing worlds, replacing only the new entries.
    def save(path,obj):
        path.parent.mkdir(exist_ok=True,parents=True)
        path.write_text(json.dumps(obj,separators=(',',':'))+'\n')
    path=RES/'bellwake/wreck_sections.json'
    manifest={p['name']:p for p in json.loads(path.read_text())}
    for ident,(entry,model) in sorted(lib.PARTS.items()):
        manifest[ident]=entry
        parent='bellwake:block/wreck/'+ident
        save(ART/'models/block/wreck'/(ident+'.json'),model)
        save(ART/'blockstates'/(ident+'.json'),dict(variants={'facing='+f:dict(model=parent,y=i*90)
             for i,f in enumerate(lib.FACING)}))
        if ident.startswith('wreck_angle_'):
            save(ART/'models/item'/(ident+'.json'),model)
            metal=entry['metal']
            plate='bellwake:'+metal+'_plating'
            save(RES/'data/bellwake/recipe'/(ident+'.json'),dict(type='minecraft:stonecutting',
                ingredient=dict(item=plate),result=dict(id='bellwake:'+ident,count=1)))
            src=RES/'data/bellwake/loot_table/blocks'
            save(src/(ident+'.json'),json.loads((src/(metal+'_plating.json')).read_text().replace(plate,'bellwake:'+ident)))
    save(path,list(manifest.values()))
    save(RES/'data/bellwake/tags/block/wreck_sections.json',dict(values=['bellwake:'+p for p in manifest]))
