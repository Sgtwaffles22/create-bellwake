"""Dredgeback. 16 units per block, +Y up, +Z forward. The drill has its own +Z spindle."""
import base64, json, math, struct, uuid
from pathlib import Path
import numpy as np
from PIL import Image

assets=Path('res/assets/bellwake')
palette=dict(canvas='3b3332',fold='302a2a',boot='272329',hose='24212a',rib='36333d',
    leather='563626',strap='402a20',brass='aa7136',trim='dba459',bolt='eeb96a',
    brassdark='704324',gasket='221c20',copper='99583b',rim='c07a50',bronze='75422d',
    plate='537875',tank='48716e',steel='666071',iron='47414d',silver='938c99',
    bit='37313b',glass='ffad24',lamp='ffbc51')
parts=[]
def rot(x=0,y=0,z=0):
    a,b,c=np.radians([x,y,z]);C,S=math.cos,math.sin
    return np.array([[C(c),-S(c),0],[S(c),C(c),0],[0,0,1]]) @ np.array([[C(b),0,S(b)],[0,1,0],[-S(b),0,C(b)]]) @ np.array([[1,0,0],[0,C(a),-S(a)],[0,S(a),C(a)]])
def box(m,x,y,z,w,h,d,r=(0,0,0)):
    parts.append((bone,m,np.array([x,y,z]),np.array([w,h,d]),r))
def studs(x,y,z,w,h,size=.95):
    for a in [-1,1]:
        for b in [-1,1]:
            box('brassdark',x+a*w,y+b*h,z,size+.23,size+.23,.52)
            box('bolt',x+a*w,y+b*h,z+math.copysign(.31,z),size,size,.5)
def ribbed_hose():
    # Cubic bends from the chin, past the right cheek, to the pack manifold.
    path=[]
    for p0,p1,p2,p3 in [((.4,50.7,14),(-3,49,16),(-12,50,15),(-12,55,12)),
                        ((-12,55,12),(-12,60,8),(-10,61,-5),(-6,60,-11))]:
        for t in np.arange(0,1,.01):
            path.append(np.array([(1-t)**3,3*t*(1-t)**2,3*t*t*(1-t),t**3])@[p0,p1,p2,p3])
    dist=np.cumsum([0]+list(np.linalg.norm(np.diff(path,axis=0),axis=1)))
    points=np.array([np.interp(np.linspace(0,dist[-1],34),dist,q) for q in np.array(path).T]).T
    for i,(p,q) in enumerate(zip(points,points[1:])):
        x,y,z=q-p
        angle=(-math.degrees(math.atan2(y,math.hypot(x,z))),math.degrees(math.atan2(x,z)),0)
        box('hose',*(.5*(p+q)),2.72,2.72,1.82,angle)
        box('rib',*(.5*(p+q)),3,3,.91,angle)
def suit():
    global bone
    bone=0
    box('canvas',0,42,0,24,21,15)
    box('fold',0,30,0,24,12,15.3)
    box('bronze',0,48,0,25,14,16)
    box('leather',0,39,0,25,4,16)
    for s in [-1,1]:
        box('leather',s*11.05,46,1,2.5,19,17)
        box('brass',s*11.05,43,9.6,2.65,1.9,.7)
        box('strap',s*11.05,43,10,1.5,.9,.4)
        box('copper',s*12.45,48,0,1.2,11,13)
        for y in (44,52):
            for z in (-5,5):box('trim',s*13.1,y,z,.67,1,1)
    box('brassdark',0,45.5,8.6,19,14,3)
    box('rim',0,45.5,10,18.5,13.4,1)
    box('copper',0,45.5,10.58,16.8,12,.45)
    studs(0,45.5,10.86,8,5.55)
    # Ballast belt with an open brass buckle and three lead weights.
    box('strap',0,34,0,27,5.6,18)
    box('leather',0,34,0,27.35,4.4,18.3)
    box('brass',0,34,9.5,7.6,5,1.7)
    box('strap',0,34,10.42,5.5,3.1,.36)
    box('trim',1.75,34,10.8,3.3,.71,.6)
    for s in [-1,1]:
        for z in [-9.3,9.3]:
            box('strap',s*10,34,z,2.4,5.6,1.5)
            box('brass',s*10,34,z*1.092,.94,.94,.68)
        box('bronze',s*11,30,0,5.35,3.1,16,(0,0,-s*13))
        box('leather',s*11,30,0,5.65,.9,16.4,(0,0,-s*13))
    for i in [-1,0,1]:
        box('brass',i*5.7,31,9.7,1.05,3,1.05)
        box('iron',i*5.7,26.9,10,4.1,5.45,2.58,(0,0,6*i))
        box('steel',i*5.7,27,10.5,3.96,5.15,2,(0,0,6*i))
        box('silver',i*5.7,29.55,10.8,3.73,.48,1.4,(0,0,6*i))
    # Copper bell, ledge and recessed amber window.
    box('gasket',0,52,2,20,4,17)
    box('bronze',0,58,3.2,17.8,15,16.6)
    box('copper',0,58.5,3.9,17.95,13.6,16.3)
    box('rim',0,65.23,3,17,1.28,15.6)
    box('copper',0,66,3,15.6,.54,14.4)
    for s in [-1,1]:
        box('rim',s*7.89,58.15,12,1.5,14,1.4)
        box('bronze',s*8.97,57.7,3,1,9.5,10)
        box('brass',s*9.4,58,3,1.1,7.6,7.6,(45,0,0))
        box('brassdark',s*10,58,3,.8,6.5,6.5,(45,0,0))
        for z in [1,3,5]:box('gasket',s*10.43,58,z,.35,4,.78)
    box('gasket',0,57.54,12.43,14.96,9.2,.98)
    box('brass',0,57.54,13.15,14,8.15,1.13)
    box('brassdark',0,57.54,13.8,12.8,6.92,.42)
    box('glass',0,57.54,14,12.05,6.04,.2)
    for s in [-1,1]:
        box('trim',0,57.54+s*3.71,13.88,12.6,.74,.88)
        box('trim',s*6.58,57.54,13.85,.79,5.7,.86)
        for t in [-1,1]:box('trim',s*5.98,57.54+t*3.09,13.88,.9,2.15,.95,(0,0,45*s*t))
    box('bronze',0,62.1,13,18,1.42,5)
    box('rim',0,62.55,13.3,18.22,.97,4.92)
    studs(0,58.05,12.86,7.94,6,.93)
    box('brass',0,51.46,13,5,2.6,3.4)
    box('brassdark',0,50.8,14,3.44,2.34,2.2)
    box('brass',1.48,50.97,14.8,1.48,3.84,3.94)
    # Paired reservoirs and valve wheels.
    box('strap',0,49,-8,22,25,5)
    for y in [41,58]:box('bronze',0,y,-11,24,3,4)
    for s in [-1,1]:
        x=6.16*s
        box('tank',x,50,-12.4,10.1,27,9.9)
        for y in [37.6,62.8]:
            box('brassdark',x,y,-12.4,10.66,3.42,10.5)
            box('brass',x,y,-12.4,10.91,2.6,10.78)
            box('trim',x,y+1.13,-12.4,10.94,.51,10.79)
        box('brass',x,64.77,-12.4,9.2,1.75,9.2)
        box('brassdark',x,65.81,-12.4,6.65,1.1,6.65)
        box('brass',x,67.26,-12.4,3.86,2,3.86)
        box('iron',x,69,-12.4,1.63,3,1.63)
        box('brass',x,71,-12.4,7.3,1.99,2.1)
        box('trim',x,71,-12.4,2.12,2,6.44)
        box('strap',x,49,-12.6,10.8,4.66,10.7)
        box('leather',x,49,-12.7,10.95,3.5,10.87)
        box('brass',x*.51,49,-18.28,3.6,4.95,1)
        box('leather',x*.51,49,-18.87,2.1,3,.43)
        box('trim',x*1.55,49,-18.14,1.07,1.07,.69)
    ribbed_hose()

def limbs():
    global bone
    for side,s in enumerate([-1,1]):
        bone=1+side
        box('canvas',s*8.1,23,0,11.5,14,12,(0,0,6*s))
        box('fold',s*7.66,25,0,12.4,3.5,12.43,(0,0,6*s))
        box('canvas',s*8.55,21,0,11.88,3.5,12.4,(0,0,9*s))
        box('boot',s*9,16.8,0,11.6,4.5,12.1)
        bone=3+side
        x=s*9
        box('canvas',x,12,0,10.8,11.9,11.9)
        box('leather',x,15,0,11.45,4.25,12.64)
        box('brass',x,15.1,6.5,9.8,8,1.72)
        box('plate',x,15.1,7.4,8.35,6.68,.54)
        studs(x,15.1,7.83,3.98,3.08,.85)
        box('fold',x,8,0,11.38,3.2,12.66)
        box('boot',x,5,1,12.3,6.4,15.3)
        box('leather',x,6,1,12.77,3.23,15.86)
        box('bronze',x,4.36,3.88,13.1,3.8,12.8)
        box('brass',x,4,1.77,13.34,2.16,17.56)
        box('trim',x,4.96,1.8,13.4,.46,17.58)
        for a in [-1,1]:box('bolt',x+a*4.75,4,10.65,.95,.95,.61)
        box('iron',x,1.5,1.75,13.85,3,18)
        box('steel',x,2.68,1.75,13.9,.56,18.1)
        # Upper arms from shoulders at (+/-16,52,0) to elbows at (+/-20,39,0).
        bone=5+side
        def sleeve(m,y,w,h,d):
            box(m,s*(16+(52-y)*.305),y,0,w,h,d,(0,0,s*17))
        sleeve('fold',46,10.86,17,12)
        sleeve('canvas',45.1,11.42,5.9,12.5)
        sleeve('leather',42.55,11.72,2.1,12.86)
        sleeve('canvas',40,10.93,2.6,12)
        sleeve('fold',39.2,10.16,5.1,10.16)
        sleeve('gasket',51.65,12.1,10.4,13.1)
        sleeve('brass',51.67,12.28,9.86,13.43)
        sleeve('plate',51.84,12.46,8.15,13.61)
        sleeve('trim',47.59,12.74,1,13.97)
        sleeve('tank',56.15,10.26,1.1,11.5)
        for a in [-1,1]:
            for b in [-1,1]:
                v=rot(0,0,s*17)@[a*4.82,b*3.32,7.01]
                box('trim',*(v+[s*16.1,51.67,0]),.98,.98,.75,(0,0,s*17))
    bone=7
    box('fold',20,38.8,0,10.45,5.9,10.76)
    for m,y,w,h in [('canvas',36,10,6),('brassdark',36,11.8,3.6),('brass',36,12,2.88),
                    ('canvas',32.8,10.5,3.39),('fold',30,10.7,2.8),('leather',28.9,10.88,1.2)]:
        box(m,20+(39-y)*.16,y,(39-y)*.12,w,h,w,(7,0,9))
    box('trim',21,36,6.5,2.05,1.86,.8,(7,0,9))
    box('boot',21.7,26.37,2,10,6.22,10.26)
    for i in range(4):
        x=18.15+i*2.38
        box('canvas',x,25.72,6,2.23,4.92,4,(10,0,0))
        box('fold',x,23.73,4.17,2.23,2.77,4.44)
        box('leather',x,26.47,8,2.21,.98,.67)
    box('fold',17,26.5,5.4,3.76,5.8,4.89,(14,0,23))
    box('canvas',17.6,25.53,7.65,3.23,3.49,2.12,(9,0,23))

def auger():
    global bone
    bone=8
    def band(m,z,r,h):
        for a in (0,45):box(m,0,0,z,r*2,r*2,h,(0,0,a))
    box('plate',0,0,1,9.88,9.88,4.5)
    box('copper',0,0,2.41,10.2,10.2,1.68)
    band('brass',3.62,4.99,1.62)
    band('iron',7.42,4.39,7.18)
    for i in range(4):
        a=90*i;c,s=math.cos(math.radians(a)),math.sin(math.radians(a))
        box('brassdark',5*c,5*s,7.2,1.82,4.77,6.8,(0,0,a))
        box('brass',5.69*c,5.69*s,7.24,1.23,4.21,6.36,(0,0,a))
        box('trim',6.39*c,6.39*s,7.09,.91,1.92,1.77,(0,0,a))
    band('brassdark',11,5.46,2.21)
    band('brass',12.18,5.14,1.75)
    bone=9
    for i in range(16):
        a=math.pi*i/8
        box('trim',6.07*math.cos(a),6.07*math.sin(a),11.86,1.56,1.35,2.48,(0,0,22.5*i))
    band('gasket',13.49,4.53,1.16)
    # A continuous three-and-a-half turn cutting flight over a stepped steel core.
    for i in range(16):
        w=8.03-i*.481
        box('bit',0,0,14.38+i*1.21,w,w,1.32,(0,0,11.25*i))
        box('iron',0,0,14.38+i*1.21,w*.99,w*.99,1.31,(0,0,45+11.25*i))
    for i in range(63):
        a=i*math.pi/9;r=5.06-i*.073
        box('silver',r*math.cos(a),r*math.sin(a),14.1+i*.294,
            min(2.7,r*.77),r*.38+.13,1.53-i*.012,(math.degrees(math.atan(.84/r)),0,i*20))
    box('silver',0,0,33,.68,.68,1.87,(0,0,45))
    # Player-only wrist socket. The Dredgeback has an elbow here.
    bone=10
    band('gasket',-2.3,4.95,3.75)
    band('leather',-5.2,4.5,3.0)
    band('brassdark',-6.5,5.15,1.39)
    band('copper',-1.58,5.41,1.06)
    for i in range(8):
        a=math.pi*i/4;c,s=math.cos(a),math.sin(a)
        box('plate',5.55*c,5.55*s,-3.82,1.26,4.52,4.28,(0,0,i*45))
        for z in (-5.32,-2.34):
            box('bolt',6.23*c,6.23*s,z,.56,.83,.81,(0,0,i*45))
    for x in (-1,1):
        box('brassdark',x*5.47,2.5,.1,2.4,2.42,6.23)
        box('steel',x*5.47,2.5,-4.02,1.29,1.32,3.41)
        box('trim',x*5.47,2.5,-2.86,2.58,2.49,.92)
    box('brass',0,6.21,-1.32,4.84,2.06,4.99)
    box('gasket',0,7.28,-1.32,3.94,.36,4.37)
    for z in (-2.56,-1.32,-.08):
        box('lamp',0,7.49,z,2.75,.28,.68)

N=1024
def tile(m,w,h,rng):
    rgb=np.array(list(bytes.fromhex(palette[m])),float)
    y,x=np.mgrid[:h,:w]
    def field(span):
        return rng.random(((h+span-1)//span,(w+span-1)//span))[y//span,x//span]
    tone=.77+.145*field(1)+.16*field(3)+.13*field(6)-.09*y/h
    ink=np.full((h,w,3),rgb)
    if m in ('plate','tank','copper','rim','bronze'):
        # Islands of verdigris, remaining lacquer and copper exposed along edges.
        wet=.49*field(5)+.32*field(2)+.19*field(1)+.12*y/h
        if m in ('plate','tank'):
            ink[wet<.30]=[157,93,58]
            ink[wet>.68]=[80,126,119]
            ink[(wet<.34)&(wet>=.30)]=[115,88,63]
        else:
            ink[wet>.73]=[84,123,108]
            ink[wet>.78]=[78,150,135]
            ink[wet<.29]=[186,114,80]
    if m in ('brass','trim','bolt','rim','brassdark','steel','silver'):
        tone+=.095*np.cos((x+y*.27)*.68)
    if min(w,h)>3:
        tone[-1,:]*=.71;tone[:,0]*=.86;tone[0,:]*=1.18;tone[:,-1]*=1.13
    if m=='glass':
        # Hot core, darker corners, vertical reflections and highlights on the glass.
        t=np.clip(1-((x/w-.48)*1.61)**2-((y/h-.64)*1.15)**2,0,1)
        t+=field(3)*.19+field(1)*.057-.17
        t[:,w//4:w//4+2]+=.26;t[:,w*4//5:w*4//5+1]+=.36
        t[h*2//3:h*2//3+2,w//3:2*w//3]+=.33
        return np.clip(np.array([96,38,4])+np.power(np.maximum(t,0)[:,:,None],[.72,1.35,3.8])*[265,174,67],0,255)
    return np.clip(ink*tone[:,:,None],0,255)

def mesh():
    parts.clear();suit();limbs();auger()
    rng=np.random.default_rng(7331)
    texture=np.zeros((N,N,3),np.uint8)
    quads=[];tiles={};x=y=row=0
    for idx,(bone,m,c,s,angles) in enumerate(parts):
        r=rot(*angles)
        s=s+(idx%137)*.000065
        for side,(i,si,j,sj) in enumerate([(0,1,1,1),(0,-1,1,1),(2,-1,1,1),(2,1,1,1),(0,1,2,-1),(0,1,2,1)]):
            u,v=np.eye(3)[i]*si,np.eye(3)[j]*sj
            n=np.cross(u,v)
            pts=np.array([r@((n+a*u+b*v)*s*.5)+c for a,b in [(-1,-1),(1,-1),(1,1),(-1,1)]])
            w,h=[max(2,round(s[k]*2)) for k in (i,j)]
            key=(m,w,h,idx%2)
            if key not in tiles:
                if x+w+2>N:x=0;y+=row;row=0
                if y+h+2>N:raise ValueError("atlas full")
                texture[y:y+h+2,x:x+w+2]=np.pad(tile(m,w,h,rng),((1,1),(1,1),(0,0)),mode='edge')
                tiles[key]=np.array([x+1.04,y+1.04,x+w+.96,y+h+.96])
                x+=w+2;row=max(row,h+2)
            quads.append((bone,m,pts,r@n,tiles[key]))
    return quads,texture

def blockbench(quads):
    """Editable rest pose with the same face UVs, pivot positions and shared spindle."""
    def uid(name):
        return str(uuid.uuid5(uuid.NAMESPACE_URL,'bellwake:dredgeback/'+name))
    def group(name,pivot,rotation=(0,0,0)):
        return dict(name=name,origin=pivot,rotation=rotation,uuid=uid(name),children=[])
    roots=[group('Pressure suit',[0,30,0])]
    for title,x,y in [('Thigh',7,30),('Boot',9,15),('Shoulder',16,52)]:
        for s in [-1,1]:
            roots.append(group(title+(' R' if s<0 else ' L'),[s*x,y,0]))
    elbow=[-20,39,0]
    roots.extend([group('Gauntlet',[20,39,0]),group('Drill',elbow,[79,0,-7]),group('Spindle',elbow)])
    for parent,child in [(1,3),(2,4),(5,8),(6,7),(8,9)]:
        roots[parent]['children'].append(roots[child])
    cubes=[]
    for idx,(joint,material,center,size,angles) in enumerate(parts):
        if joint==10:continue  # Only the player has a wrist socket.
        if joint>=8:center=center+elbow
        size=size+(idx%137)*.000065
        faces={name:dict(uv=quads[idx*6+k][4].tolist(),texture=0)
               for k,name in enumerate(('south','north','east','west','up','down'))}
        cube=dict(name=f'{material} {idx}',uuid=uid(str(idx)),type='cube',box_uv=False,autouv=0,
                  origin=center.tolist(),rotation=angles,faces=faces)
        cube['from']=(center-size/2).tolist()
        cube['to']=(center+size/2).tolist()
        roots[joint]['children'].append(cube['uuid'])
        cubes.append(cube)
    png=(assets/'textures/entity/dredgeback.png').read_bytes()
    tex=dict(name='dredgeback.png',id='0',uuid=uid('atlas'),width=N,height=N,uv_width=N,uv_height=N,
             mode='bitmap',visible=True,saved=True,source='data:image/png;base64,'+base64.b64encode(png).decode())
    data=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Dredgeback',
              resolution=dict(width=N,height=N),elements=cubes,outliner=[roots[i] for i in (0,1,2,5,6)],
              textures=[tex],animations=[])
    Path('../models/dredgeback.bbmodel').write_text(json.dumps(data,separators=(',',':')))

def project(quads,atlas,angles,size,tool=False):
 # Orthographic rasterization of the same mesh used by the entity and the held item.
 view=rot(*angles)
 faces=[]
 for bone,m,p,n,uv in quads:
  if tool and bone<8 or not tool and bone==10:continue
  if not tool and bone>=8:
   r=rot(79,0,-7);p=p@r.T+[-20,39,0];n=r@n
  if (view@n)[2]>1e-6:faces.append((m,p@view.T,n,uv))
 pts=np.concatenate([q[1] for q in faces])
 span=pts.max(0)-pts.min(0);scale=(size-4)/max(span[:2])
 center=pts.min(0)+span*.5
 canvas=np.zeros((size,size,4),np.uint8);depth=np.full((size,size),-np.inf)
 for m,p,n,uv in faces:
  q=(p-center)*[scale,-scale,scale]+[size/2,size/2,0]
  x0,y0=np.maximum(0,np.floor(q[:,:2].min(0)).astype(int))
  x1,y1=np.minimum(size,np.ceil(q[:,:2].max(0)).astype(int))
  X,Y=q[1]-q[0],q[3]-q[0]
  det=X[0]*Y[1]-X[1]*Y[0]
  y,x=np.ogrid[y0:y1,x0:x1];x=x+.5-q[0,0];y=y+.5-q[0,1]
  u=(x*Y[1]-y*Y[0])/det;v=(y*X[0]-x*X[1])/det
  z=q[0,2]+X[2]*u+Y[2]*v
  sub=depth[y0:y1,x0:x1];mask=(u>=0)&(u<=1)&(v>=0)&(v<=1)&(z>sub)
  sub[mask]=z[mask]
  a,b,c,d=uv
  tex=atlas[(d-(d-b)*v[mask]).astype(int),(a+(c-a)*u[mask]).astype(int)]
  normal=view@n
  light=.63+.5*max(0,np.dot(normal,[-.45,.75,.56]))+.23*normal[1]+.24*normal[2]
  if m in ['glass','lamp']:light=1.35
  canvas[y0:y1,x0:x1,:3][mask]=np.clip(tex*light,0,255)
  canvas[y0:y1,x0:x1,3][mask]=255
 return canvas

if __name__=='__main__':
 quads,atlas=mesh()
 (assets/'textures/entity').mkdir(exist_ok=True)
 Image.fromarray(atlas).save(assets/'textures/entity/dredgeback.png')
 with (assets/'models/dredgeback.bin').open('wb') as f:
  f.write(struct.pack('>i',len(quads)))
  for bone,m,p,n,uv in quads:
   f.write(struct.pack('>BB19f',bone,int(m in ['glass','lamp']),*(n*[1,-1,-1]),*(p*[1,-1,-1]/16).flatten(),*(uv/N)))
 icon=project(quads,atlas,(0,73,42),64,True)
 empty=icon[:,:,3]==0
 outline=~empty
 for axis in [0,1]:
  for offset in [-1,1]:outline|=np.roll(~empty,offset,axis)
 icon[outline&empty]=[17,18,29,255]
 Image.fromarray(icon).save(assets/'textures/item/pneumatic_drill.png')
 blockbench(quads)
 print(len(parts),'cuboids,',len(quads),'faces')
