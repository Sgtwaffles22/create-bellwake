"""Fit shipyard sections to original exterior cells after the damage and loot passes."""
from math import cos,sin,hypot,tau
from functools import lru_cache
from sections import PAINT,SQUARE,box,cut,define,disc,place,prism

PALETTE={'bellwake:'+m+'_plating':m for m in PAINT}
PALETTE.update(polished_blackstone='black',red_terracotta='red',waxed_cut_copper='brass',
               waxed_oxidized_cut_copper='verdigris',dark_oak_planks='wood')
SIDES=(-1,1)


def outward(d):
    return 3 if d<0 else 1


def simple(s,pos,key,metal,parts,turn=0):
    place(s,pos,define(key,metal,tuple(parts)),turn)


def rounded(s,p,metal,plane,turn):
    # A short flat at each end keeps a metal seam where diagonal plates meet.
    shapes={
        'stem':prism(metal,cut(SQUARE,-1,-1,-.9375),axis=1),
        'bilge':prism(metal,cut(SQUARE,-1,-1,-.875),axis=0),
        'crown':prism(metal,cut(SQUARE,1,-1,.125),axis=0),
    }
    simple(s,p,plane+'_'+metal,metal,[shapes[plane]],turn)


def slope(s,p,d,m,bow,first):
    # In the local XZ profile, +Z is the inside and X runs along the vessel.
    mirrored=(d<0)==bow
    poly=cut(SQUARE,.5 if mirrored else -.5,-1,(.5 if mirrored else 0)-(.9375 if first else .46875))
    label='taper_'+str(int(first))+str(int(mirrored))+'_'+m
    simple(s,p,label,m,[prism(m,poly,axis=1)],outward(d))


def port(s,p,d,metal):
    # A recessed through-glass centre and brass ferrules on both faces.
    parts=[box('lens',0,0,.16,1,1,.84)]
    for a,b in [(.06,.16),(.84,.94)]:
        for i in range(12):
            def point(j,r):
                t=tau*j/12
                return (.5+cos(t)*r,.5+sin(t)*r)
            parts.append(prism('brass',[point(i,.335),point(i,.48),point(i+1,.48),point(i+1,.335)],a,b))
    for x,y in [(0,0),(0,1),(1,0),(1,1)]:
        poly=cut(SQUARE,1-2*x,1-2*y,.49-x-y)
        parts.append(prism(metal,poly))
    simple(s,p,'port_'+metal,metal,parts,outward(d))


def rail(s,p,axis):
    # Half-height horizontal rails, with a post on each continuous run.
    simple(s,p,'guardrail','iron',[
        box('iron',.43,0,.43,.57,.96,.57),box('iron',0,.35,.45,1,.45,.55),
        box('verdigris',0,.86,.415,1,1,.585)],axis)


def belt(s,p,d,m):
    simple(s,p,'strake_'+m,m,[box(m,0,0,.085,1,1,1),
        box('iron',0,.61,.025,1,.84,.085),box('brass',0,.84,0,1,.91,.085)],outward(d))


def rib(s,p,d,m):
    parts=[box(m,0,0,.07,1,1,1),box('iron',.39,0,.025,.61,1,.07)]
    for y in [.19,.81]:parts.append(box('brass',.45,y-.05,0,.55,y+.05,.025))
    simple(s,p,'rib_'+m,m,parts,outward(d))


def shell(s,kind):
    blocks=s.blocks.copy()
    length=max(z for x,y,z in blocks)+1
    limits=dict(tug=12,liner=13,survey=10,cable=8,paddle=8)
    def solid(x,y,z):
        v=blocks.get((x,y,z),'water')
        return v in PALETTE or 'glass' in v or v in ('spruce_planks','polished_deepslate')
    for (x,y,z),state in blocks.items():
        p=x,y,z
        d=1 if x>0 else -1
        if kind=='paddle' and abs(x)==8 and 9<=y<13 and state=='bellwake:ivory_plating':
            simple(s,p,'balustrade','ivory',[disc('ivory',.245,0,1,1),disc('ochre',.32,.8,.92,1)])
            continue
        if state=='iron_bars' and abs(x)>=5 and y>=9:
            if all(blocks.get((x,y,z+k))=='iron_bars' for k in SIDES):
                rail(s,p,1)
            continue
        if not y or y>limits[kind]:continue  # Keep the original solid keel under every hull.
        # Preserve the flat, patched port wall around the liner’s sole 3 by 2 opening.
        if kind=="liner" and x<0 and 28<=z<=44 and 4<=y<=11:continue
        if kind=='survey' and 10<=z<=46 and abs(x)<=5 and y<=10:
            # A real circular pressure shell, clipped at the sail, specimen hatch,
            # port rupture and the intact planes. Do not fill a single water cell.
            m=PALETTE.get(state)
            if m and 4.98<hypot(x,y-5)<5.75 and not (y==5 and 9<=z<=13):
                part=circle_cell('barrel',x,y-5,5.59,m,(0,1),2)
                if part:
                    place(s,p,part)
                    continue
        if solid(x+d,y,z) or not x:continue
        if state in ('cyan_stained_glass','gray_stained_glass') and abs(x)>=4:
            port(s,p,d,'ochre' if kind=='survey' else 'iron')
            continue
        if state not in PALETTE:continue
        m=PALETTE[state]
        if m in ('wood','brass'):continue
        if kind=='paddle' and abs(x)>9:continue
        if kind=='survey' and 9<=z<=13 and y==5:continue
        if kind=='survey' and abs(x)>5:continue
        if kind=='tug' and abs(x)>8:continue
        # Only shape exterior corners supported by the following plate.
        forward=not solid(x,y,z-1) and solid(x,y,z+1)
        aft=not solid(x,y,z+1) and solid(x,y,z-1)
        # Split a shallow turn over two courses of plating. Steep transitions
        # take one facet, while the long run back to midships takes two.
        bow=z < length//2
        step=1 if bow else -1
        def edge(i):
            return solid(x,y,z+i*step) and not solid(x+d,y,z+i*step)
        if (forward if bow else aft) and solid(x-d,y,z):
            if edge(1) and solid(x-d,y,z+step) and not solid(x+d,y,z):
                slope(s,p,d,m,bow,True)
            else:
                rounded(s,p,m,'stem',(0 if d<0 else 1) if forward else (3 if d<0 else 2))
        elif edge(-1) and not solid(x,y,z-2*step) and solid(x-d,y,z) and solid(x-d,y,z-step):
            slope(s,p,d,m,bow,False)
        elif y<6 and not solid(x,y-1,z) and solid(x,y+1,z) and solid(x-d,y,z):
            rounded(s,p,m,'bilge',outward(d))
        elif kind=='survey' and y>5 and not solid(x,y+1,z) and solid(x,y-1,z):
            rounded(s,p,m,'crown',outward(d))
        elif y==dict(tug=7,liner=7,cable=6,paddle=6,survey=5)[kind]:
            belt(s,p,d,m)
        elif z%6==1 and y>2:
            rib(s,p,d,m)


@lru_cache(None)
def circle_cell(key,u,v,r,m,depth,axis):
    # Clip each square to a common polygon, so curves continue across chunk seams.
    poly=clipped_disk(u,v,r)
    if len(poly)<3:return None
    tag='%s_%s_%s_%s'%(key,m,u,v)
    return define(tag.replace('-','m'),m,(prism(m,poly,*depth,axis),))


def funnels(s,kind):
    layouts={
        'tug':[(0,36,9,21,3.48,17)],
        'liner':[(0,z,17,24,3.61,21) for z in (52,68,84)],
        'paddle':[(x,32,15,24,2.51,99) for x in (-4,4)],
        'cable':[(0,39,10,21,2.51,99)],
        'survey':[]}
    for cx,cz,bottom,top,r,shift in layouts[kind]:
        for y in range(bottom,top+1):
            for dz in range(-3,4):
                for dx in range(-3,4):
                    p=cx+dx,y,cz+dz+int(y>=shift)
                    m=PALETTE.get(s.get(*p))
                    if not m or hypot(dx,dz)<r-.58:continue
                    if r<3 and max(abs(dx),abs(dz))>2:continue
                    if r>3 and abs(dx)+abs(dz)>4:continue
                    # Reuse the first quadrant by rotating each cell with its hull.
                    u,v,turn=dx,dz,0
                    while u<=0 or v<0:
                        u,v=v,-u
                        turn+=1
                    piece=circle_cell('stack'+str(round(r*100)),v,u,r,m,(0,1),1)
                    if piece:place(s,p,piece,turn)


def tubework(s,kind):
    if kind=='survey':
        for z,h in [(25,21),(32,19)]:
            for y in range(17,h+1):
                simple(s,(0,y,z),'periscope','iron',[disc('iron',.26,0,1,1),disc('brass',.33,.74,.88,1)])
            simple(s,(0,h,z-1),'scope_barrel','verdigris',[disc('verdigris',.33,0,1)])
            simple(s,(0,h,z-2),'scope_eye','iron',[disc('black',.42,.44,1),disc('brass',.44,.35,.44),disc('lens',.32,.31,.35)])
        for x in SIDES:
            for z in (11,61):
                for a in range(6,9):
                    for dz in (-2,-1,0,1,2):
                        p=x*a,5,z+dz
                        if s.get(*p) in PALETTE:
                            simple(s,p,'dive_plane_'+('fin' if dz else 'spar'),'iron',
                                   [box('iron' if dz else 'ochre',0,.28,0,1,.72,1)])
        for z in (67,68,70):
            simple(s,(0,5,z),'screw_shaft','iron',[disc('iron',.37,0,1)])
        for x,y in [(1,0),(-1,0),(0,1),(0,-1)]:
            for i in range(1,4):
                p=x*i,5+y*i,69
                poly=cut(SQUARE,-y,x,.84+.5*(x-y))
                simple(s,p,'blade_%s_%s'%(x+1,y+1),'ochre',[prism('brass',poly,.24,.73)])
        simple(s,(0,5,69),'screw_hub','ochre',[disc('brass',.5,0,1)])
    if kind=='liner':
        for z,h in ((21,22),(98,19)):
            for y in range(14,h+1):
                p=0,y,z
                if s.get(*p)=='polished_blackstone_wall':
                    simple(s,p,'foremast','iron',[disc('iron',.23,0,1,1),disc('brass',.29,.82,.96,1)])
        for d in SIDES:
            for center in (51,63,75,87):
                if d<0 and center==51:continue
                for x in (9,11):
                    for dz in range(-3,4):
                        p=x*d,15,center+dz
                        if s.get(*p) not in PALETTE:continue
                        # Taper the two ends of the boat toward its central keel.
                        if abs(dz)==3:
                            side=d if x==11 else -d
                            rounded(s,p,'rusted','stem',(0 if side<0 else 1) if dz<0 else (3 if side<0 else 2))
                        else:
                            simple(s,p,'lifeboat','ivory',[box('ivory',0,0,.22,1,.73,.79),
                                box('rusted',0,.73,.17,1,.9,.84)],outward(d))


def clipped_disk(u,v,r):
    poly=SQUARE
    for i in range(32):
        a,b=cos(tau*i/32),sin(tau*i/32)
        poly=cut(poly,a,b,r-a*(u-.5)-b*(v-.5))
    return poly


@lru_cache(None)
def spoke_cell(wheel,u,v):
    """Two concentric rims and spokes crossing voxel boundaries, including diagonals."""
    outer,inner,hub=(7.4,6.37,1.64) if wheel else (5.45,4.49,1.15)
    key='paddle' if wheel else 'reel'
    m='red' if wheel else 'ochre'
    parts=[]
    poly=clipped_disk(u,v,outer)
    if not poly:return None
    # Use radial planes for the inner rim. Every segment is a closed prism.
    dist=hypot(u,v)
    if dist>inner-.72:
        a,b=u/dist,v/dist
        edge=cut(poly,-a,-b,dist-inner-.5*(a+b))
        if edge:parts.append(prism(m,edge,.12,.88))
    if dist<hub+.72:
        core=clipped_disk(u,v,hub)
        if core:parts.append(prism('brass',core,.055,.945))
    if hub-.45<dist<inner+.63:
        for a,b in [(1,0),(0,1),(.707107,.707107),(.707107,-.707107)]:
            k=a*(u-.5)+b*(v-.5)
            band=cut(cut(poly,a,b,.255-k),-a,-b,.255+k)
            if band:parts.append(prism('red' if wheel else 'rusted',band,.26,.74))
    label=('%s_%d_%d'%(key,u,v)).replace('-','m')
    return define(label,m,tuple(parts))


def ring(s,x,y,z,d,wheel):
    extent=7 if wheel else 5
    for dz in range(-extent,extent+1):
        for dy in range(-extent,extent+1):
            if d<0 and ((wheel and dz>=3 and dy>=1) or (not wheel and z==66 and dy>1 and dz>=1)):
                continue
            p=x,y+dy,z+dz
            if s.get(*p) not in (None,'water','red_terracotta','waxed_cut_copper',
                                 'bellwake:ochre_plating','bellwake:rusted_plating','bellwake:iron_plating'):
                continue
            piece=spoke_cell(wheel,d*dz,dy)
            if piece:place(s,p,piece,outward(d))
            elif s.get(*p) in ('red_terracotta','bellwake:ochre_plating','bellwake:rusted_plating'):
                s.set(*p,'water')


def machinery(s,kind):
    if kind=='tug':
        # Model each suspended tyre in eight sections, preserving its central opening.
        for d in SIDES:
            for z in (16,37,51):
                for u in range(-1,2):
                    for v in range(-1,2):
                        p=9*d,6+v,z+u
                        if not (u or v) or 'blackstone' not in str(s.get(*p)):continue
                        piece=circle_cell('fender',u*d,v,1.49,'black',(.14,.87),2)
                        place(s,p,piece,outward(d))
        for i in range(15):
            for d in SIDES:
                for h in (0,1,2):
                    p=d,11+i//2+h,45+i
                    m=PALETTE.get(s.get(*p),'iron')
                    if s.get(*p)=='water':continue
                    if not h or h==2:
                        # Overlap consecutive half-block rises at a bolted gusset.
                        a=.38*(i%2)
                        b=a+.38
                        if d<0:a,b=b,a
                        poly=[(0,a),(1,b),(1,b+.24),(0,a+.24)]
                        parts=[prism(m,poly,.21,.79),
                               box('iron',.38,0 if h else .5*(a+b),.37,.62,.5*(a+b)+.18 if h else 1,.63)]
                        key='chord_'+m+'_'+str(h)+'_'+str(i%2)+'_'+str(d+1)
                    else:
                        poly=cut(cut(SQUARE,1,-1,.16),-1,1,.16)
                        if (i%2==1)==(d>0):poly=[(1-x,y) for x,y in reversed(poly)]
                        parts=[prism('iron',poly,.3,.7),box('iron',.41,0,.41,.59,1,.59)]
                        key='brace_'+str((i%2==1)==(d>0)).lower()
                    simple(s,p,key,m if h!=1 else 'iron',parts,outward(d))
        for x in SIDES:
            simple(s,(x,19,59),'pulley','ochre',[disc('ochre',.49,.2,1),disc('black',.22,.07,.2)],outward(x))
    if kind not in ('paddle','cable'):return
    wheel=kind=='paddle'
    for d in SIDES:
        if not wheel:
            # An angled steel shoe and a cable fairlead over the stern.
            for h in range(12):
                x=d*(6-h//5)
                for dx in (0,-d):
                    for dz in (-1,0,1):
                        p=x+dx,9+h,76+h//2+dz
                        m=PALETTE.get(s.get(*p))
                        if m not in ('iron','ochre'):continue
                        a=.5*(h%2)
                        # Local YZ plane, slope of one block aft for every two up.
                        poly=cut(cut(SQUARE,.5,-1,.78+dz-a),-.5,1,1.78+a-dz)
                        if dz==0 or not poly:continue
                        key='gantry_'+m+'_'+str(h%2)+'_'+str(dz+1)
                        piece=define(key,m,(prism(m,poly,axis=0),))
                        if piece:place(s,p,piece)
            for x in range(-3,4):
                for y in (21,22):
                    for z in (81,82,83):
                        p=x,y,z
                        if s.get(*p) not in PALETTE:continue
                        part=circle_cell('roller',y-21.5,z-82,1.17,'ochre' if abs(x)==3 else 'iron',(0,1),0)
                        if part:place(s,p,part)
        for z in ([39] if wheel else [51,66]):
            y=9 if wheel else 14
            for x in ([10,14] if wheel else [5]):
                ring(s,d*x,y,z,d,wheel)
            cap=15 if wheel else 7
            simple(s,(d*cap,y,z),'axle_cap','ochre',[disc('brass',.5,.28,1),disc('iron',.33,.14,.28),
                   disc('ochre',.2,.07,.14)],outward(d))
            if not wheel:
                for x in range(1,5):
                    for a,b in [(0,3),(0,-3),(3,0),(-3,0)]:
                        p=x*d,y+a,z+b
                        if s.get(*p) not in PALETTE:continue
                        simple(s,p,'winding','iron',[box('black',0,0,.04,1,1,1),
                            box('bronze',0,.09,0,1,.2,.04),box('bronze',0,.57,0,1,.68,.04)],
                            2 if b>0 else 0)


def fit(s,kind):
    shell(s,kind)
    funnels(s,kind)
    tubework(s,kind)
    machinery(s,kind)
