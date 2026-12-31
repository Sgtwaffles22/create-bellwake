"""Continuous rounded deck outlines, clipped at integer boundaries into rotatable blocks."""
from functools import lru_cache
from hashlib import sha256
from math import cos,sin,pi,hypot,sqrt
import sections as lib
from sections import cut,prism,define,place,PAINT
from yard import W,IRON,WHITE,GREEN,BAR,GRATE,SIDES
from cabins import fit

FULL={m:'bellwake:'+m+'_plating' for m in PAINT}
FULL.update(black='polished_blackstone',lens='cyan_stained_glass',brass='waxed_cut_copper')


@lru_cache(None)
def footprint(w,start,end,r):
    # Coordinates are (Z,X), the two axes of a vertical prism. Six chords
    # per quadrant keep the largest bridge within 1/16 block of a true arc.
    r=min(w,(end-start)*.5,r)
    cuts=[]
    for i in range(24):
        theta=(i+.5)*pi/12
        u,v=cos(theta),sin(theta)
        cuts.append((u,v,u*(end-r if u>0 else start+r)+abs(v)*(w-r)+r*cos(pi/24)))
    return cuts


def tile(cuts,x,z):
    poly=lib.SQUARE
    for a,b,c in cuts:
        poly=cut(poly,a,b,c-a*z-b*(x-.5))
        if not poly:return ()
    poly=list(dict.fromkeys((round(u,5),round(v,5)) for u,v in poly))
    poly=[q for p,q,r in zip(poly[-1:]+poly[:-1],poly,poly[1:]+poly[:1])
          if abs((q[0]-p[0])*(r[1]-q[1])-(r[0]-q[0])*(q[1]-p[1]))>1e-6]
    return tuple(poly) if len(poly)>2 else ()


def canonical(poly):
    choices=[]
    for turn in range(4):
        i=poly.index(min(poly))
        choices.append((poly[i:]+poly[:i],turn))
        poly=tuple((round(1-x,5),z) for z,x in poly)
    return min(choices)


@lru_cache(None)
def profile(poly,bands):
    # Each horizontal paint band follows the same curve. Only the outside
    # of the combined solid is used for outlines and targeting.
    key='curve_'+sha256(repr((poly,bands)).encode()).hexdigest()[:16]
    parts=tuple(prism(m,poly,lo,hi,1) for m,lo,hi in bands)
    metal=lib.METAL.get(bands[0][0],bands[0][0])
    ident=define(key,metal,parts)
    data,model=lib.PARTS[ident]
    lo,hi=bands[0][1],bands[-1][2]
    lines=[]
    planes=[(0,1,0,lo),(0,-1,0,-hi)]
    for (z,x),(b,a) in zip(poly,poly[1:]+poly[:1]):
        lines.extend(((x,lo,z,a,lo,b),(x,hi,z,a,hi,b),(x,lo,z,x,hi,z)))
        dx,dz=a-x,b-z
        length=hypot(dx,dz)
        planes.append((dz/length,0,-dx/length,(dz*x-dx*z)/length))
    data.pop('boxes',None)
    data.update(planes=planes,edges=lines)
    # Do not render shared horizontal surfaces between two paint bands.
    seams={b[2] for b in bands[:-1]}
    visible=[]
    for face in model['faces']:
        points=face['vertices']
        if points[0][1] in seams and all(p[1]==points[0][1] for p in points):continue
        a,b,c,d=points
        if a[1]==b[1] and c[1]==d[1] and a[1]!=c[1]:
            length=hypot(a[0]-b[0],a[2]-b[2])
            if length<=1:
                for v in (a,d):v[3]=.002
                for v in (b,c):v[3]=.002+.996*length
        visible.append(face)
    model['faces']=visible
    return ident


def paint(s,x,y,z,poly,bands):
    if not poly:
        s.set(x,y,z,W)
        return
    if isinstance(bands,str):bands=((bands,0,1),)
    if len(bands)==1 and bands[0][1:]==(0,1) and set(poly)==set(lib.SQUARE):
        s.set(x,y,z,FULL[bands[0][0]])
        return
    poly,turn=canonical(poly)
    place(s,(x,y,z),profile(poly,bands),turn)


def bore(poly,x,z,radius):
    # Join the two intersections of the inner circle with this cell.
    # The neighbouring block sees exactly the same edge endpoints.
    if hypot(max(0,abs(x)-.5),max(0,abs(z)-.5))>=radius:return poly
    if hypot(abs(x)+.5,abs(z)+.5)<=radius:return ()
    points=[]
    for a in (-.5,.5):
        for i,j,swap in ((x,z,False),(z,x,True)):
            d=radius**2-(i+a)**2
            if d<=0:continue
            for sign in (-1,1):
                b=sign*sqrt(d)-j
                if abs(b)<.5:points.append((a,b) if swap else (b,a))
    (u,v),(a,b)=points
    du,dv=b-v,u-a
    if du*z+dv*x>0:du,dv=-du,-dv
    return tuple((round(q,5),round(t,5)) for q,t in cut(poly,du,dv,du*(u+.5)+dv*(v+.5)))


def funnel(s,cx,cz,r,base,top,body,band,broken=False):
    # A continuous rolled lip, two thin collars and a dark open uptake.
    # The outside is circular across all rows, with a straight shaft inside.
    for y in range(base,top+1):
        radius=r+(.48 if y==top else .36 if y==base else .17)
        cuts=footprint(radius,-radius,radius,radius)
        if y==top:
            colors=(('iron',0,.18),('black',.18,.82),('iron',.82,1))
        elif y==base:colors='iron'
        elif y==top-1:colors='black'
        elif y==top-2:colors=((body,0,.15),(band,.15,.88),('iron',.88,1))
        else:colors=body
        for x in range(-r,r+1):
            for z in range(-r,r+1):
                poly=tile(cuts,x,z-.5)
                poly=bore(poly,x,z,r-.94)
                empty=False
                if broken and y>=top-3 and x+z<y-top+1:empty=True
                paint(s,cx+x,y,cz+z,() if empty else poly,colors)


def house(s,w,front,rear,y,h,r,base,frame,trim,door=None,holes=(),skylight=()):
    # The curved window ribbon and the lip above it use concentric outlines.
    # Keep the floors, controls and salvage inside the original cabin.
    outer=footprint(w+.5,front,rear+1,r)
    roof=footprint(w+1.32,front-.82,rear+1.82,r+.82)
    for x in range(-w-1,w+2):
        for z in range(front-1,rear+2):
            cell=tile(outer,x,z)
            cap=tile(roof,x,z)
            edge=abs(x)>=w or z<=front or z>=rear or len(cell)!=4 or set(cell)!=set(lib.SQUARE)
            # Include the cell behind a small arc in the weather skin.
            if not edge and any(not tile(outer,x+dx,z+dz) for dx,dz in ((1,0),(-1,0),(0,1),(0,-1))):
                edge=True
            if edge and abs(x)<=w and front<=z<=rear:
                post=(abs(x)==w and (z-front)%4==0 or z in (front,rear) and abs(x)%4==2
                      or abs(x)==w-1 and z in (front+1,rear-1))
                for i in range(h):
                    opening=(door and door(x,z) and i<3) or (i in (1,2) and (x,z) in holes)
                    if i==0:color=base
                    elif i>=3:color=frame
                    elif post:color=frame
                    else:color='lens'
                    paint(s,x,y+i,z,() if opening else cell,color)
            if (x,z) in skylight:continue
            if cell and not edge:
                s.set(x,y+h,z,FULL[trim])
            else:
                # A slim brass seam separates the dark underside from the roof.
                bottom=0 if cell else .375
                paint(s,x,y+h,z,cap,((frame,bottom,.57),('brass',.57,.69),(trim,.69,1)))


def ends(s,w,front,rear,y,roof,base,trim):
    # Run both paint bands around the whole perimeter. An old roof slope
    # between two rounded corners leaves a triangular notch in the deck.
    wall=footprint(w+.5,front,rear+1,3.5)
    lip=footprint(w+1.28,front-.78,rear+1.78,4.28)
    for x in range(-w-1,w+2):
        for z in range(front-1,rear+2):
            dx,dz=w-abs(x),min(z-front,rear-z)
            if min(dx,dz)>0 and max(dx,dz)>2:continue
            if 0<=dx<=2 and 0<=dz<=2 and (dx,dz)!=(2,2):
                poly=tile(wall,x,z)
                for h in range(y,roof):
                    m=base if h==y else 'ivory' if h==roof-1 or dx==dz else 'lens'
                    paint(s,x,h,z,poly,m)
            # Keep the collapsed gallery, the paddle guards and the full
            # width of the timber promenade. Preserve the liner's mast.
            state=s.get(x,roof,z)
            mast=roof==15 and z==21 and x==0
            if w in (5,6) and x<0 and 46<=z<=57 and state==W and dz>2:continue
            if w==6 and dx==-1 and 14<=z<=59:continue
            if w==7 and dx==-1 and 20<=z<=24:continue
            if w==8 and dx==-1 and state in (WHITE, 'bellwake:rusted_plating'):continue
            p=tile(lip,x,z)
            thickness=0 if mast or min(dx,dz)>=0 else .375
            paint(s,x,roof,z,p,(('ivory',thickness,.6),(trim,.6,1)))


def promenade_rail(s):
    """Twin rails set back from the overhang, clipped into waterlogged cells."""
    from math import floor
    from collections import defaultdict
    parts=defaultdict(list)
    def beam(a,b,c,d):
        # Two concentric edges for each segment. Clip at cell boundaries
        # after offsetting so both faces meet the neighbouring piece.
        ring=(a,b,c,d)
        for x in range(floor(min(q[1] for q in ring)+.5),floor(max(q[1] for q in ring)+.5)+1):
            for z in range(floor(min(q[0] for q in ring)),floor(max(q[0] for q in ring))+1):
                poly=[(u-z,v-x+.5) for u,v in ring]
                for plane in ((1,0,1),(0,1,1),(-1,0,0),(0,-1,0)):
                    if poly:poly=cut(poly,*plane)
                if len(poly)<3:continue
                for m,lo,hi in (('iron',.4,.47),('brass',.90,1)):
                    parts[x,z].append(prism(m,poly,lo,hi,1))
    def post(z,x):
        # Keep the uprights inset from the rail faces.
        i,j=floor(x+.5),floor(z)
        a,b=x-i+.5,z-j
        assert .052<a<.948 and .052<b<.948,(x,z)
        parts[i,j].append(lib.box('iron',a-.052,0,b-.052,a+.052,.90,b+.052))
    # Assemble the forward half in local coordinates, then rotate for aft.
    beam((21.69,-5),(21.81,-5),(21.81,5),(21.69,5))
    for x in range(-5,6):post(21.75,x)
    for sign in SIDES:
        def point(i,r):
            t=i*pi/12
            return 25.5-r*cos(t),sign*(5+r*sin(t))
        for i in range(6):
            q=(point(i,3.81),point(i,3.69),point(i+1,3.69),point(i+1,3.81))
            beam(*(q if sign==1 else q[::-1]))
            post(*point(i+1,3.75))
        q=((25.5,sign*8.81),(25.5,sign*8.69),(26,sign*8.69),(26,sign*8.81))
        beam(*(q if sign==1 else q[::-1]))
    # The mast passes through the leading edge. Stop rails at a solid shoe.
    for (x,y,z),v in list(s.blocks.items()):
        if y==16 and (21<=z<=25 or 91<=z<=95) and abs(x)<=9 and v==BAR:
            s.set(x,y,z,W)
    for (x,z),pieces in parts.items():
        ident=define('promenade_%d_%d'%(x+9,z),'iron',tuple(pieces))
        for pos,turn in (((x,16,z),0),((-x,16,116-z),2)):
            if pos==(0,16,21):continue
            assert s.get(*pos) in (None,W),pos
            place(s,pos,ident,turn)
    shoe=define('signal_shoe','iron',(lib.box('iron',0,0,.25,1,1,1),))
    place(s,(0,16,21),shoe)
    # Steel yards carry the signal fittings at the ends of each run.
    spar=define('signal_yard','iron',(lib.disc('iron',.16,0,1,0,8),))
    for (x,y,z),state in list(s.blocks.items()):
        if z in (21,98) and y>=17 and state=='chain[axis=x]':
            place(s,(x,y,z),spar)


def anchor_arm(s,width,z):
    # The waterline taper has no flat outer face for the chain support.
    # Seat a solid plate in the hull and run a pin down to the first link.
    for side in SIDES:
        s.set(side*width,9,z,IRON)
        sleeve=(lib.disc('iron',.40,0,.22,0),lib.disc('black',.28,.22,1,0))
        eye=(lib.disc('black',.28,0,.32,0),lib.disc('brass',.36,.32,.68,0),
             lib.disc('iron',.28,.68,.81,0),lib.disc('black',.12,0,.5,1))
        for offset,key,parts in ((1,'sleeve',sleeve),(2,'eye',eye)):
            part=define('anchor_'+key,'iron',parts)
            place(s,(side*(width+offset),9,z),part,0 if side>0 else 2)


def liner(s):
    anchor_arm(s,9,16)
    ends(s,8,22,94,12,15,'ivory','verdigris')
    for z in (52,68,84):
        # Remove the old staggered lip and its ladder before fitting the ring.
        for y in range(16,25):
            s.fill(-3,y,z+4,3,y,z+4,W)
        funnel(s,0,z,3,16,24,'rusted','ochre',z==84)
    # Wraparound bridge front with open wings, broken port lights, aft door.
    s.fill(-7,16,23,7,18,25,W)
    for d in SIDES:
        s.fill(6*d,16,25,6*d,18,36,W)
    house(s,6,24,36,16,3,4.25,'verdigris','ivory','verdigris',
          lambda x,z: (z==36 and abs(x)<=1) or (abs(x)==6 and z in (27,28)),
          [(-1,24),(0,24),(-2,24)])
    # An oval navigation shelter under the signal yard.
    house(s,2,30,34,20,2,2.5,'ivory','ivory','verdigris',lambda x,z:z==34 and x==0)
    for d in SIDES:
        for z in (25,26):s.set(5*d,20,z,W)
        for z in (29,30,31):
            s.set(4*d,20,z,BAR)
            s.set(4*d,21,z,W)
            s.set(4*d,22,z,W)
        for z in (26,27,28):
            if s.get(d*5,16,z)==W and z!=27:s.set(d*5,16,z,WHITE)
    promenade_rail(s)
    fit(s,0,17,27,'helm',2)
    for x in (-2,2):fit(s,x,17,27,'panel',2)


def tug(s):
    for y in range(11,22):
        s.fill(-3,y,40,3,y,40,W)
    ends(s,5,18,32,9,12,'ochre','iron')
    # The wheelhouse projects two blocks farther forward than the chart
    # room. Its underside must span the whole upper footprint at the bow.
    brow=footprint(6.28,15.22,26.78,5.03)
    for x in range(-6,7):
        for z in range(15,21):
            paint(s,x,12,z,tile(brow,x,z),(('ivory',0 if abs(x)<=5 and z>=16 else .375,.6),('iron',.6,1)))
    funnel(s,0,36,3,11,21,'rusted','ivory')
    anchor_arm(s,6,8)
    for d in SIDES:
        for z in range(18,25):s.set(d*6,17,z,W)
        for z in (16,17,24,25):s.set(3*d,17,z,W)
    house(s,5,16,25,13,3,4.25,'ochre','iron','ochre',
          lambda x,z:z==25 and abs(x)<=1 or abs(x)==5 and z in (20,21),
          [(-2,16),(-1,16)])
    fit(s,0,14,17,'helm',2)
    for x in (-1,1):fit(s,x,14,17,'panel',2)


def cable(s):
    ends(s,7,16,35,9,13,'ivory','verdigris')
    funnel(s,0,39,2,13,21,'ochre','ivory')
    house(s,5,18,28,14,4,4.5,'verdigris','ivory','iron',
          lambda x,z:z==28 and abs(x)<=1 or abs(x)==5 and z in (21,22),
          [(2,18),(3,18)])
    # Close the central break in the signal yard with a mast foot.
    s.set(0,19,23,IRON)
    for d in SIDES:s.fill(d*4,19,23,d*4,20,23,IRON)
    fit(s,0,15,20,'helm',2)
    for x,key in ((-2,'panel'),(-1,'sounder'),(2,'receiver')):
        fit(s,x,15,20,key,2)


def paddle(s):
    ends(s,6,10,64,9,13,'ivory','rusted')
    ends(s,5,14,57,14,18,'ivory','ochre')
    for d in SIDES:
        funnel(s,4*d,32,2,18,24,'rusted','ochre')
        # Cylindrical boss through the wheel. Cut the circle in the YZ
        # plane so the centre row and the outer corners share a radius.
        ring=footprint(1.49,-1.49,1.49,1.49)
        for dy in (-1,0,1):
            for dz in (-1,0,1):
                poly=tile(ring,dz,dy-.5)
                if dy==dz==0:continue
                part=define('paddle_hub_%d_%d'%(dy+1,dz+1),'ochre',
                            (prism('ochre',poly,0,.77,0),))
                place(s,(15*d,9+dy,39+d*dz),part,0 if d>0 else 2)
        boss=define('paddle_axle','ochre',(prism('ochre',lib.SQUARE,0,.77,0),
                     lib.disc('brass',.46,.77,.92,0,16),lib.disc('iron',.27,.92,1,0,12)))
        place(s,(15*d,9,39),boss,0 if d>0 else 2)
    house(s,3,17,25,19,4,3.5,'ivory','ivory','verdigris',
          lambda x,z:z==25 and abs(x)<=1,[(0,17)])
    fit(s,0,20,19,'helm',2)
    for x in (-1,1):fit(s,x,20,19,'panel',2)


def survey(s):
    # The sail terminates in two semicircles. Keep the conning hatch and both
    # periscopes, with a narrow observation band above the pressure vessel.
    for z in (19,20,36,37):s.fill(-1,11,z,1,16,z,W)
    curve=footprint(2.5,20,37,2.5)
    for x in range(-2,3):
        for z in range(20,37):
            if abs(x)<2 and 23<=z<=33:continue
            p=tile(curve,x,z)
            for y,m in enumerate(('ochre','ochre','ivory','lens','iron','iron'),11):
                if y==14 and z in (23,28,32):m='verdigris'
                paint(s,x,y,z,p,m)
    # Bring the deck out to the sail's footprint, including the end arcs.
    for d in SIDES:
        for z in (20,21,35,36):
            if tile(curve,2,z):s.set(d*2,10,z,FULL['ochre'])
        for z,turn in ((19,0 if d<0 else 1),(37,3 if d<0 else 2)):
            place(s,(d*2,10,z),'wreck_angle_ochre_inner_tri_corner',turn)
    # The outboard planes replace the bevels at their roots. A taper cut
    # through the middle of a plane exposed the seabed in triangular gaps.
    for z0 in (11,61):
        tip=footprint(2.5,-2.5,8.5,2.5)
        for d in SIDES:
            for dz in range(-2,3):
                z=z0+dz
                shade=('verdigris' if z0==61 else 'iron') if dz!=-2 else ('ivory' if z0==61 else 'ochre')
                for x in range(2,9):
                    if x<3 and z<63:continue
                    # tile() returns longitudinal, transverse. Here the long
                    # direction runs outboard, so rotate the root by 90°.
                    poly=tile(tip,dz,x-.5)
                    poly=tuple((u,round(1-v,5)) for v,u in poly) if d<0 else tuple((u,v) for v,u in reversed(poly))
                    paint(s,d*x,5,z,poly,shade)


BUILDERS={'tug':tug,'liner':liner,'survey':survey,'cable':cable,'paddle':paddle}
