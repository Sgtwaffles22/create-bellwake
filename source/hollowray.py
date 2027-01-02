"""Original Hollowray. Model space +Y up, +Z forward. Both fins share their root with the mantle."""
from pathlib import Path
from math import sin,cos,pi,sqrt
import random,struct
from PIL import Image,ImageDraw
import numpy as np

assets=Path('res/assets/bellwake')
T=256
skin=Image.new('RGB',(T,T),'#112331')
colors=['122837','19374a','214761','31586c','162c43','08192c','547d87','6a999a',
        '263143','233c50','198289','d4e1df','fcfbf3','ffffff','040c19','394f64']
# The three luminous materials are neutral masks. The animated tint supplies
# both the calm turquoise and the warning amber without multiplying them.
glow={11,12,13}
rng=random.Random(827018)
for k,col in enumerate(colors):
    c=bytes.fromhex(col)
    # Broad tonal patches and smaller highlights. The ocean skin stays matte.
    ox,oy=k%4*64,k//4*64
    for y in range(64):
        for x in range(64):
            t=1+.048*sin((x*.75+y+cos(x*.24)*2)*.66)+rng.uniform(-.085,.075)
            if rng.randrange(90)==0:t+=.18
            skin.putpixel((ox+x,oy+y),tuple(min(255,round(v*t)) for v in c))
faces=[]
def quad(mat,points,out):
    p=np.array(points,dtype=float)
    n=np.cross(p[1]-p[0],p[3]-p[0])
    if n@out<0:
        p=p[[0,3,2,1]]
        n=-n
    n/=np.linalg.norm(n)
    u=mat%4*64+1
    v=mat//4*64+1
    w=min(61,max(1,round(np.linalg.norm(p[1]-p[0])*12)))
    h=min(61,max(1,round(np.linalg.norm(p[3]-p[0])*12)))
    uv=np.array([u+.01,v+.01,u+w-.01,v+h-.01])/T
    faces.append(struct.pack('>BB19f',0,int(mat in glow),*(n*[1,-1,-1]),*(p*[1,-1,-1]).flatten(),*uv))
def prism(mat,x,y,z,w,h,d,tilt=0,roll=0):
    def pt(i,j,k):
        X=i*w/2;Y=j*h/2;Z=k*d/2
        X,Z=X*cos(tilt)+Z*sin(tilt),-X*sin(tilt)+Z*cos(tilt)
        return np.array([x+X*cos(roll)-Y*sin(roll),y+Y*cos(roll)+X*sin(roll),z+Z])
    for f in (-1,1):
        for pts in ([pt(f,i,j) for i,j in square],[pt(i,f,j) for i,j in square],[pt(i,j,f) for i,j in square]):
            quad(mat,pts,np.mean(pts,axis=0)-[x,y,z])
square=[(-1,-1),(-1,1),(1,1),(1,-1)]
# Half span, nose, trailing edge, camber centre, half thickness. Fin tips sweep back.
ribs=[(0,2.3,-3.5,.02,.91),(.9,2.3,-3.26,0,.87),(1.52,2.12,-2.78,-.01,.67),
 (2.0,1.9,-2.36,-.09,.49),(2.65,1.56,-2.25,-.16,.33),(3.6,.92,-2.03,-.15,.26),
 (4.58,.11,-2.16,-.07,.19),(5.35,-.53,-2.54,.035,.16),(6.12,-1.27,-2.75,.2,.12),
 (6.68,-2.18,-2.84,.3,.09),(6.95,-2.65,-2.99,.36,.06)]
sections=[(0,.32),(.07,.66),(.23,.95),(.40,1),(.60,.81),(.82,.48),(.96,.23),(1,.12)]
def surface(side,i,k,upper):
    x,nose,tail,y,h=ribs[i]
    u,f=sections[k]
    return np.array((side*x,y+upper*f*h,nose*(1-u)+tail*u))
for s in (-1,1):
    for i in range(len(ribs)-1):
        for k in range(7):
            for up in (1,-1):
                pts=[surface(s,u,v,up) for u,v in [(i,k),(i+1,k),(i+1,k+1),(i,k+1)]]
                dorsal=([4,0,1,2,1,4,5] if i<3 else [4,1,0,1,0,5,4])[k]
                ventral=([5,3,6,7,6,3,4] if i<3 else [0,3,3,2,1,4,5])[k]
                mat=dorsal if up>0 else ventral
                if k==1 and i in (3,6,7,8):mat=10
                if k==0 and i>=7:mat=6
                quad(mat,pts,[0,up,0])
        for k,z in [(0,1),(7,-1)]:
            quad(5 if i<6 else 3,[surface(s,u,k,v) for u,v in [(i,1),(i+1,1),(i+1,-1),(i,-1)]],[0,0,z])
    for k in range(7):
        quad(10,[surface(s,10,u,v) for u,v in [(k,1),(k+1,1),(k+1,-1),(k,-1)]],[s,0,0])
    # A lens sunk in a dark socket, with a raised brow and narrow pupil.
    a=.41*s
    prism(5,1.58*s,.14,1.96,.78,.59,.65,a)
    prism(10,1.61*s,.14,2.07,.71,.49,.6,a)
    prism(12,1.68*s,.14,2.22,.54,.35,.44,a)
    prism(14,1.76*s,.14,2.41,.14,.23,.085,a)
    prism(13,1.88*s,.23,2.37,.092,.092,.091,a)
    prism(2,1.58*s,.439,1.92,.83,.135,.82,a,-s*.07)
    # Paired cephalic lobes channel water to the ventral intake.
    prism(1,1.13*s,-.20,2.38,.43,.34,.89,s*.31)
    prism(3,1.24*s,-.30,2.95,.37,.31,.65,-s*.14)
    prism(6,1.12*s,-.42,3.38,.28,.26,.55,-s*.35)
    prism(11,1.045*s,-.43,3.60,.21,.135,.24,-s*.35)
    # Edge photophores follow the luminous lateral line.
    for i in range(4,10):
        x,nose,tail,y,h=ribs[i]
        for upper in (1,-1):
            d=.18 if i<7 else .12
            prism(11 if i in (4,5,7,8) else 10,s*x,y+upper*h*.73,nose*.88+tail*.12,d,d*.82,d*1.4,s*.54)
        if i<9:
            prism(10,s*x,y+h*.81,nose*.45+tail*.55,d*.7,.09,d,s*.54)
            # Short broken arcs track the leading edge, visible as the
            # animal banks over the player. Keep the central saddle dark.
            for j in range(2):
                u=.28+.085*j
                prism(11,s*(x-.13*j),y+h*(.96-.05*j),nose*(1-u)+tail*u,d*(.6-.13*j),.068,d*.7,s*.54)
    for k in range(4):
        prism(0,.94*s,-.844+.012*k,.64-k*.32,.87,.09,.135,.21*s,-s*.14)
        prism(10,.92*s,-.884+.012*k,.64-k*.32,.6,.05,.056,.21*s,-s*.14)
    # A long, flexible double whip. Short diamond pennants break its silhouette.
    for k in range(10):
        w=.295-.019*k
        prism(4 if k%2 else 1,s*(.35+k*.078),.07-k*.026,-3.39-k*.56,w,w*.81,.68,-s*.14)
        if k in (2,5,8):
            prism(10,s*(.35+k*.078),.07-k*.026,-3.45-k*.56,w+.017,w*.82+.013,.105,-s*.14)
    prism(3,1.16*s,-.14,-8.86,.36,.105,.97,-s*.16)
    prism(11,1.20*s,-.132,-9.26,.21,.083,.46,-s*.16)
# Recessed mouth, pale underlip and broken dorsal crest.
prism(14,0,-.081,2.304,1.94,.29,.12)
prism(6,0,-.266,2.31,1.96,.094,.14)
prism(3,0,.09,2.31,1.93,.095,.14)
for j in range(6):
    prism(5,0,.7-j*.061,-.72-.37*j,.195,.51-j*.04,.5)
    prism(10,0,.97-j*.078,-.72-.37*j,.1,.07,.28)
(assets/'models/hollowray.bin').write_bytes(struct.pack('>i',len(faces))+b''.join(faces))
skin.save(assets/'textures/entity/hollowray.png')
print('Hollowray',len(faces),'quads, 13.9 m span')
