"""Continuous exterior meshes. The original tug is the reference asset, imported unchanged."""
from math import *
import numpy as np, sys, random as r, json, struct, io
from pathlib import Path
from PIL import Image
out=Path(__file__).resolve().parents[2]/'models/fleet'
A=np.array
r.seed(103)
rng=np.random.default_rng(104)

tiles=[]
for name in ['iron','rusted','ochre','ivory','verdigris']:
 tiles.append(A(Image.open(out.parent.parent/'source/res/assets/bellwake/textures/block'/(name+'_plating.png')).convert('RGB')))
for c in [(26,35,43),(16,35,45),(102,69,49),(163,99,48),(201,68,46),(210,112,118),(240,156,54),(68,75,143),(100,124,133),(147,139,103),(34,56,60)]:
 a=A(c)+rng.integers(-8,9,(32,32,1))
 if c[0]==102:
  a[::8]-=30
  a+=rng.integers(-9,9,(32,1,1))
 if c[0]==16:
  for i in range(32):
   for j in range(32):
    a[i,j]+=int(15*(1-i/32)+(9 if (j+i)%22<4 else 0))
 tiles.append(a.clip(0,255).astype('uint8'))
atlas=np.vstack(tiles)

png=io.BytesIO();Image.fromarray(atlas).save(png,format='PNG')
iron,rust,gold,ivory,teal,black,glass,wood,brass,red,pink,orange,blue,steel,sand,dark=range(16)
groups={}
def group(n):
 global faces
 faces=groups.setdefault(n,[])
def quad(m,a,b,c,d,tint=1.):
 faces.append((m,tint,a,b,c,d))
def box(m,x,y,z,w,h,d,t=1.):
 a,b=x-w/2,x+w/2;c,e=y-h/2,y+h/2;f,g=z-d/2,z+d/2
 p=[(a,c,f),(b,c,f),(b,c,g),(a,c,g)]
 q=[(i,e,k) for i,j,k in p]
 quad(m,*p,t);quad(m,*q[::-1],t)
 for i in range(4):quad(m,p[i],p[i-1],q[i-1],q[i],t)
def tube(m,a,b,R,S=None,n=8,cap=True,t=1):
 if S is None:S=R
 a=A(a);b=A(b);v=b-a;v=v/np.linalg.norm(v)
 u=np.cross(v,(1,0,0) if abs(v[0])<.8 else (0,0,1));u/=np.linalg.norm(u);w=np.cross(v,u)
 ring=[u*cos((i+.5)*tau/n)+w*sin((i+.5)*tau/n) for i in range(n)]
 for i in range(n):
  p,q=ring[i-1],ring[i]
  quad(m,a+p*R,a+q*R,b+q*S,b+p*S,t)
  if cap:
   quad(m,a,a+q*R,a+p*R,a,t);quad(m,b,b+p*S,b+q*S,b,t)
def line(m,points,radius,n=6):
 for a,b in zip(points,points[1:]):tube(m,a,b,radius,n=n,cap=False)
def pillar(m,x,z,a,b,R,n=8):tube(m,(x,a,z),(x,b,z),R,n=n)
def rim(m,x,y,z,R,r0,depth,n=12):
 def pt(i,r,h):return (x+r*cos((i+.5)*tau/n),y+r*sin((i+.5)*tau/n),z+h)
 for i in range(n):
  for h in [-depth/2,depth/2]:
   quad(m,pt(i,R,h),pt(i+1,R,h),pt(i+1,r0,h),pt(i,r0,h))
  for rad in [R,r0]:quad(m,pt(i,rad,-depth/2),pt(i+1,rad,-depth/2),pt(i+1,rad,depth/2),pt(i,rad,depth/2))
def coral(x,y,z,k):
 m=r.choice([red,red,orange,pink,blue])
 for i in range(6):
  a=i*2.4;h=r.uniform(.32,.85)*k;u=x+cos(a)*k*.34;v=z+sin(a)*k*.34
  box(m,u,y+h*.44,v,.18*k,h,.2*k)
  box(m,u+.09*k,y+h*.72,v,.34*k,.14*k,.2*k)
  box(m,u+.22*k,y+h*.94,v,.13*k,.34*k,.17*k,1.23)
def save(name):
 global groups
 raw=[];blob=bytearray()
 scene=dict(asset=dict(version='2.0',generator='Bellwake shipyard'),scene=0,scenes=[dict(nodes=[])],nodes=[],meshes=[],materials=[dict(name='Salvage plating',doubleSided=True,pbrMetallicRoughness=dict(baseColorTexture=dict(index=0),metallicFactor=0.,roughnessFactor=.87))],buffers=[{}],bufferViews=[],accessors=[],images=[dict(bufferView=0,mimeType='image/png')],samplers=[dict(magFilter=9728,minFilter=9728)],textures=[dict(sampler=0,source=0)])
 def add(data):
  scene['bufferViews'].append(dict(buffer=0,byteOffset=len(blob),byteLength=len(data)));blob.extend(data);blob.extend(bytes(-len(blob)%4))
 add(png.getvalue())
 for key,data in groups.items():
  mat,tints,*points=zip(*data)
  pos=np.stack(points,axis=1).astype('f')
  uv=(A([[.25,31.75],[31.75,31.75],[31.75,.25],[.25,.25]])[None,:,:]+A(mat)[:,None,None]*A([0,32]))/A([32,512])
  idx=np.arange(len(data))[:,None]*4+[0,1,2,0,2,3]
  idx=idx.reshape(-1,3)
  p,q,s=pos.reshape(-1,3)[idx].transpose(1,0,2)
  norm=np.cross(q-p,s-p);valid=np.linalg.norm(norm,axis=1)>1.e-6
  idx=idx[valid]
  v=np.concatenate([pos,uv,np.broadcast_to(A(tints)[:,None,None],(*pos.shape[:2],1))],axis=2).astype('f').reshape(-1,6)
  raw.append(v[idx])
  attrs={}
  for k,a in [('POSITION',v[:,:3]-[L/2,0,0]),('TEXCOORD_0',v[:,3:5]),('COLOR_0',np.tile((v[:,5:]/1.25).clip(0,1)**2.2,(1,3))),('index',idx.reshape(-1,1))]:
   ind=k=='index'
   a=a.astype('<u4' if ind else '<f4')
   add(a.astype('<u4' if ind else '<f4').tobytes())
   attrs[k]=len(scene['accessors'])
   scene['accessors'].append(dict(bufferView=len(scene['bufferViews'])-1,componentType=5125 if ind else 5126,count=len(a),type={1:'SCALAR',2:'VEC2',3:'VEC3'}[a.shape[1]],min=a.min(0).tolist(),max=a.max(0).tolist()))
  i=len(scene['nodes']);scene['nodes'].append(dict(mesh=i,name=key));scene['scenes'][0]['nodes'].append(i)
  index=attrs.pop('index');scene['meshes'].append(dict(name=key,primitives=[dict(indices=index,material=0,attributes=attrs)]))
 scene['buffers'][0]['byteLength']=len(blob)
 j=json.dumps(scene,separators=(',',':')).encode();j+=b' '*(-len(j)%4)
 (out/(name+'.glb')).write_bytes(struct.pack('<4sIII4s',b'glTF',2,28+len(j)+len(blob),len(j),b'JSON')+j+struct.pack('<I4s',len(blob),b'BIN\0')+blob)
 a=np.vstack(raw);print(name,len(a),'triangles')
 groups={}

# All vessels share the reference's axes: X aft, Y above the keel, Z to port.
# These stations are in metres, independent of the structure block grid.
sides=(-1,1)

def rail(a,b,y,z):
 for h in (.54,1.14):
  line(steel,[(a,y+h,z),(b,y+h,z)],.055,5)
 for i in range(ceil((b-a)/2)+1):
  pillar(iron,a+(b-a)*i/ceil((b-a)/2),z,y,y+1.2,.085,5)

def lamp_port(x,y,z,rad=.52):
 tube(glass,(x,y,z-.07),(x,y,z+.07),rad*.85,n=10)
 rim(brass,x,y,z,rad,rad*.76,.19,10)

def waist(x,y):
 # Raked stem, round counter and rolled bilge.
 a=min(1,max(0,x/(.24*L)))
 b=max(0,min(1,(L-x)/(.155*L)))
 return (.055+(W-.055)*min(a*(2-a),sqrt(b*(2-b))))*(.49+.51*sqrt(1-max(0,1-y/5)**2))

def stem(x,y):
 return x+max(0,1-x/16)**2*max(0,1-y/H)**1.45*6-max(0,1-(L-x)/14)**2*max(0,1-y/H)**1.9*4

def girth(x,y,d,extra=0):
 return (stem(x,y),y,d*(waist(x,y)+extra))

def hull(paint,breach,openings,portrows):
 group('Riveted pressure shell')
 for i in range(L):
  for d in sides:
   def pt(x,y,delta=0):return girth(x,y,d,delta)
   for j,(a,b,m) in enumerate(paint):
    if breach(i,a,d):continue
    patina=r.random()<(.095 if b<=5 else .035)
    quad(teal if patina else m,pt(i,a),pt(i+1,a),pt(i+1,b),pt(i,b),r.uniform(.85,1.05))
    if j in (1,len(paint)-1):
     for h,k,t in [(.235,black,.045),(.061,brass,.073)]:
      quad(k,pt(i,b-h,t),pt(i+1,b-h,t),pt(i+1,b,t),pt(i,b,t))
    if i%5==0 and .22*L<i<.84*L:
     line(iron,[pt(i,a,.045),pt(i,b,.045)],.074,5)
     for y in [a+.15,b-.15]:box(steel,*pt(i,y,.095),.135,.135,.1)
    if i%3==0 and .18*L<i<.86*L and a in portrows:
     lamp_port(*pt(i+.5,(a+b)/2,.14))
   if breach(i,H,d):continue
   # Raised bullwarks wrap around the foredeck and stern.
   if i<12 or i>=L-6:
    quad(paint[-2][2],pt(i,H),pt(i+1,H),pt(i+1,H+1.14),pt(i,H+1.14))
    line(black,[pt(i,H+1.14),pt(i+1,H+1.14)],.14)
   else:
    for h in [.51,1.11]:line(steel,[pt(i,H+h),pt(i+1,H+h)],.058,5)
    if i%2==0:line(iron,[pt(i,H),pt(i,H+1.18)],.091,6)
   line(iron,[pt(i,H,.08),pt(i+1,H,.08)],.16)
  quad(iron,girth(i,0,-1),girth(i+1,0,-1),girth(i+1,0,1),girth(i,0,1))
  # Leave room for real deck hatches and the drowned atrium.
  holes=sorted((a,b) for x0,x1,a,b in openings if x0<=i<x1)
  for a,b in zip([-W]+[h[1] for h in holes],[h[0] for h in holes]+[W]):
   if b<=a:continue
   count=ceil((b-a)/4)
   def plank(x,j):
    z=a+(b-a)*j/count
    return (x,H,max(-waist(x,H),min(z,waist(x,H))))
   for j in range(count):
    quad(wood,plank(i,j),plank(i,j+1),plank(i+1,j+1),plank(i+1,j),r.uniform(.85,1.16))
 for i in [0,L]:
  for a,b,m in paint:
   quad(m,girth(i,a,-1),girth(i,a,1),girth(i,b,1),girth(i,b,-1))
 group('Anchor gear')
 for d in sides:
  x=.135*L
  z=d*(waist(x,H)+.21)
  rim(iron,x,H-.9,z,.78,.36,.45)
  line(black,[(x,H-.9,z),(x,H-5,z)],.18)
  line(black,[(x-1.38,H-3.9,z),(x-.65,H-4.82,z),(x,H-5,z),(x+.65,H-4.82,z),(x+1.38,H-3.9,z)],.22)
  box(black,x,H-2.28,z,2,.26,.3)
  for dx in [-1.36,1.36]:box(iron,x+dx,H-3.9,z,.5,.42,.41)
  for i in [9,19,L-17,L-7]:
   zz=d*(waist(i,H)-1.45)
   pillar(black,i,zz,H,H+.81,.32);pillar(iron,i,zz,H+.75,H+.98,.43)
 tube(wood,(7,H+.9,-2),(7,H+.9,2),.84)
 for z in [-2,-.9,.9,2]:tube(iron,(7,H+.9,z-.13),(7,H+.9,z+.13),1.03)

def cabin(a,b,y,h,w,m,trim,gap=None):
 # Chamfered cabin with a projecting brow and narrow mullions.
 top=y+h
 for d in sides:
  z=d*w
  for i in range(a+1,b-1):
   if d==1 and gap and gap[0]<=i<gap[1]:continue
   box(m,i+.5,y+.65,z,1,1.3,.24)
   box(glass,i+.5,(top+y+1)/2,z,1,h-1.55,.13)
   box(trim,i+.5,y+1.29,z,1,.14,.37)
   if i%2==0:box(m,i,y+(h+1)/2,z,.18,h-1,.38)
  for x,di in [(a,1),(b,-1)]:
   for mat,lo,hi in [(m,y,y+1.3),(glass,y+1.3,top-.32)]:
    quad(mat,(x,lo,z-d),(x+di,lo,z),(x+di,hi,z),(x,hi,z-d))
   box(m,x+di,y+h/2,z,.25,h,.26)
   box(m,x,y+h/2,z-d,.26,h,.25)
 for x in (a,b):
  box(m,x,y+.65,0,.29,1.3,w*2-2)
  box(glass,x,(top+y+1)/2,0,.17,h-1.55,w*2-2)
  box(trim,x,y+1.3,0,.35,.11,w*2-2)
  for zz in range(-w+2,w-1,2):box(m,x,(top+y+1)/2,zz,.35,h-1,.19)
 for i in range(a-1,b+1):
  for d in sides:
   if gap and d==1 and gap[0]<=i<gap[1]:continue
   box(trim,i+.5,top-.26,d*(w+.67),1,.42,.29)
   box(m,i+.5,top-.04,d*(w+.67),1,.11,.33)
   for j in range(3):
    span=(w+.67)/3
    box(iron if r.random()>.15 else teal,i+.5,top-.175,d*span*(j+.5),1,.35,span)

def stack(x,y,z,h,R,m,band,lean=.15,broken=False):
 def p(f):return (x+f*h*lean,y+f*h,z)
 for a,b,mat,rad in [(0,.11,iron,1.09),(.11,.51,m,1),(.51,.55,black,1.032),(.55,.7,band,1.01),(.7,.73,brass,1.03),(.73,.86,m,1),(.86,.96,black,1.01),(.96,1,iron,1.09)]:
  if broken and a>=.73:continue
  tube(mat,p(a),p(b),R*rad,n=16,cap=False)
 if broken:
  for i in range(14):
   def edge(j,f):
    t=j*tau/16
    return A(p(f))+A([R*cos(t),0,R*sin(t)])
   quad(black,edge(i,.73),edge(i+1,.73),edge(i+1,.81+.03*((i+1)%4)),edge(i,.81+.03*(i%4)))
 tube(black,p(.58),p(.59),R*.98,n=16)
 for d in sides:
  zz=z+d*(R+.78)
  pillar(teal,x,zz,y,y+2.1,.41)
  tube(teal,(x,y+2,zz),(x+.65,y+2.67,zz),.42,.55)
  tube(iron,(x+.58,y+2.6,zz),(x+1.34,y+2.6,zz),.57,.72)
  tube(black,(x+1.34,y+2.6,zz),(x+1.37,y+2.6,zz),.55)

def mast(x,y,h,w):
 pillar(iron,x,0,y,y+h*.74,.25)
 pillar(brass,x,0,y+h*.74,y+h,.138)
 box(iron,x,y+h*.74,0,.27,.31,w*1.54)
 for d in sides:
  line(black,[(x,y+h*.74,d*w*.76),(x,y+h,0),(x-5,y,d*w)],.06,5)

def growth(cells):
 group('Reef')
 for x,y,z in cells:coral(x,y,z,r.uniform(.91,1.65))

def fray(x,y,d):
 z=d*waist(x,y)
 for dx,dy in [(-1,0),(1,0),(-1,2),(1,2)]:
  a=(x+dx,y+dy,z)
  b=(x+dx*.24,y+dy+.42,z+d*.93)
  quad(rust,a,b,(b[0],b[1]+.74,b[2]),(a[0],a[1]+1,a[2]))
  line(iron,[a,b],.082)

def ocean_liner():
 global L,W,H
 L,W,H=109,11.5,12
 hull([(0,2,rust),(2,4,rust),(4,5,iron),(5,7,iron),(7,9,iron),(9,11,iron),(11,12,ivory)],
      lambda i,y,d:d==1 and 35<=i<38 and y==5 or d<0 and 62+abs(y-6)<=i<73-abs(y-6) and 2<=y<11,
      [(13,20,-2.5,2.5),(29,44,-3.5,7.5),(67,70,-1.5,1.5),(89,93,-2,2)],(5,9))
 group('Promenade')
 cabin(23,94,12,4,8,ivory,teal,(60,65))
 cabin(25,37,16,4,6,ivory,brass)
 for d in sides:
  rail(24,92,16,d*8.4)
  for k in range(3):
   line(gold,[girth(i,11.3-k*.73,d,.09) for i in range(1,15-k*3)],.103)
  for i in (42,54,66,78,90):
   if i==42 and d==1:continue
   z=d*10.1
   for dx in (-2.65,2.65):
    line(iron,[(i+dx,15,d*8),(i+dx,18,d*8.3),(i+dx,18,z),(i+dx,15.6,z)],.11)
   for j in range(8):
    def cradle(t,v,e):return (i+t-4,14.04+v,z+e*(.16+.82*sin(t*pi/8))*(.42+.58*v))
    for e in sides:quad(ivory,cradle(j,0,e),cradle(j+1,0,e),cradle(j+1,1,e),cradle(j,1,e))
    quad(wood,cradle(j,.85,1),cradle(j,.85,-1),cradle(j+1,.85,-1),cradle(j+1,.85,1))
 group('Three funnels')
 for i in (48,64,80):stack(i,16,0,9,3.14,red,rust,.146,i==80)
 mast(21,12,12,5);mast(98,12,9,4)
 for a,b in [(21,49),(49,65),(65,81),(81,98)]:
  y1,y2=(23 if a!=81 else 21),(23 if b<81 else 21)
  line(black,[(a,y1,0),((a+b)/2,19.9,0),(b,y2,0)],.052)
 line(black,[(34,7,11.68),(34,5,11.79)],.125)
 fray(67,5,-1)
 growth([(38.7,4.95,11.62),(41,12,10),(68,4,-11.27),(46,16,6),(86,16,-5),(91,16,5),(20,12,6),(11,12,0),(38,16,6)])
 save('liner')

def cable_layer():
 global L,W,H
 L,W,H=89,10.5,9
 hull([(0,2,iron),(2,3,rust),(3,4,teal),(4,7,teal),(7,8,ivory),(8,9,teal)],
       lambda i,y,d:d==1 and (y==4 and 49<=i<57 or y>=7 and 51<=i<55),
       [(12,14,-1.5,2.5),(23,25,-1.5,1.5),(51,55,6,11),(57,60,-2.5,2.5),(60,63,-4.5,-2.5),(72,74,.5,3.5)],(4,))
 group('Cable office')
 cabin(16,36,9,5,7,ivory,teal);cabin(18,29,14,4,5,ivory,gold)
 mast(23,18,5,4)
 stack(39,9,0,12,2.39,gold,black)
 for d in sides:rail(17,35,14,d*7.48)
 group('Flanged drums')
 for x in (51.5,66.5):
  y=14.58
  tube(black,(x,y,-4.7),(x,y,4.7),3.58,n=22)
  for i in range(-12,13):
   z=i*.36
   tube(brass if i%6 else iron,(x,y,z-.136),(x,y,z+.136),3.66,n=22,cap=False)
  for d in sides:
   z=5*d
   for i in range(24):
    if x>60 and d>0 and i<5:continue
    def pt(k,rad,w=0):return (x+cos(k*tau/24)*rad,y+sin(k*tau/24)*rad,z+w)
    for w in (-.36,.36):quad(gold,pt(i,4.59,w),pt(i,5.45,w),pt(i+1,5.45,w),pt(i+1,4.59,w))
    for rad in (4.59,5.45):quad(brass,pt(i,rad,-.36),pt(i,rad,.36),pt(i+1,rad,.36),pt(i+1,rad,-.36))
    if not i%3:line(rust,[(x,y,z),pt(i,4.89)],.27)
   tube(iron,(x,y,4.3*d),(x,y,6.92*d),.98,n=12)
   tube(brass,(x,y,6.86*d),(x,y,7.28*d),.59)
   for e in sides:line(iron,[(x,y,6.39*d),(x+2*e,9,6.39*d)],.34)
 group('Stern gantry')
 for d in sides:
  line(gold,[(75,9,d*6.78),(81.5,21.83,d*4.24),(85,9,d*4.51)],.5)
  for i in range(6):line(iron,[(76+i*.97,11+i*1.6,d*(6.4-.32*i)),(84-i*.47,11+i*1.6,d*4.5)],.14)
  line(black,[(67,17.9,d*1.71),(81.5,22.84,d*1.71),(84,21.69,d*1.71),(88.8,9,d*1.71),(88.8,4,d*1.71)],.124)
 tube(iron,(81.5,21.83,-4.6),(81.5,21.83,4.6),1.03,n=12)
 for d in sides:tube(gold,(81.5,21.83,d*4.42),(81.5,21.83,d*5.06),1.17,n=12)
 growth([(50,4,10.4),(55.5,4,10.34),(47,9,8),(64,9,8),(15,9,4),(32,14,6),(35,9,-9)])
 save('cable')

def steamer():
 global L,W,H
 L,W,H=75,9.5,9
 hull([(0,2,iron),(2,3,rust),(3,5,iron),(5,7,red),(7,8,gold),(8,9,ivory)],
       lambda i,y,d:False,[(13,16,-1.5,1.5),(57,60,-2.5,2.5),(64,66,-1.5,1.5)],(5,))
 group('Open ballroom gallery')
 cabin(10,65,9,5,6,ivory,rust,(49,55))
 cabin(14,58,14,5,5,ivory,gold,(48,56))
 cabin(17,26,19,4,3,ivory,teal)
 for d in sides:
  for a,b in [(14,31),(48,60)]:
   if d>0 and a==48:a=55
   rail(a,b,14,8*d)
   for i in range(a,b,3):
    pillar(ivory,i,d*7.8,9,14,.184); pillar(brass,i,d*7.8,13.45,14,.36)
    line(iron,[(i,12.83,d*7.8),(i,13.85,d*6.2)],.109)
   box(wood,(a+b)/2,13.88,d*7.33,b-a,.24,1.48)
  stack(31,19,4*d,6,1.69,red,gold,.15)
 group('Side wheels')
 for d in sides:
  x,y=39.5,9.46
  tube(iron,(x,y,d*8.5),(x,y,d*15.32),1.04,n=12)
  tube(brass,(x,y,d*14.15),(x,y,d*15.18),1.62,n=12)
  for i in range(32):
   if d>0 and 1<=i<=6:continue
   def pt(j,rad,z):return (x+rad*cos(j*tau/32),y+rad*sin(j*tau/32),d*z)
   for z in [10.17,14.26]:
    for off in [-.24,.24]:
     quad(red,pt(i,6.56,z+off),pt(i+1,6.56,z+off),pt(i+1,7.35,z+off),pt(i,7.35,z+off))
    for rad in [6.56,7.35]:
     quad(rust,pt(i,rad,z-.24),pt(i+1,rad,z-.24),pt(i+1,rad,z+.24),pt(i,rad,z+.24))
    if not i%4:line(red,[(x,y,d*z),pt(i,6.95,z)],.29)
   if not i%2:
    for a,b in [(6.4,6.96),(6.96,7.64)]:
     quad(wood,pt(i,a,10.12),pt(i,b,10.12),pt(i,b,14.33),pt(i,a,14.33))
    tube(brass,pt(i,6.94,9.94),pt(i,6.94,14.66),.136)
  for i in range(16):
   def cover(j,q):return (x+8.45*cos(j*pi/16),y+8.45*sin(j*pi/16),d*q)
   quad(rust,cover(i,7),cover(i+1,7),cover(i+1,14.84),cover(i,14.84))
   line(ivory,[cover(i,14.81),cover(i+1,14.81)],.34)
   line(gold,[cover(i,14.99),cover(i+1,14.99)],.215)
 for i in (49,54):
  line(iron,[(i,18.95,5.1),(i+.63,16.38,6.56)],.145)
 growth([(49,9,5),(54,9,6),(57,14,5),(17,9,-7),(13,9,7),(28,19,4),(67,9,3)])
 save('paddle')

def submarine():
 global L
 L=71
 group('Pressure cylinder')
 def radius(i):return 5.49*sqrt(max(.006,1-max(0,(11-i)/11,(i-46)/21.35)**2))
 def surface(i,j,k=0):
  a=tau*j/32
  return (i,5.51+(radius(i)+k)*sin(a),(radius(i)+k)*cos(a))
 for i in range(67):
  for j in range(32):
   if 38<=i<43 and j in [31,0,1,2]:continue
   if 27<=i<30 and 6<=j<=9:continue
   if 52<=i<55 and 5<=j<=8:continue
   m=ivory if j in (0,15) else black if j in (1,14) else gold if j<16 else iron
   if i in (5,18,37,52,57):m=teal
   if r.random()<.038:m=rust
   quad(m,surface(i,j),surface(i+1,j),surface(i+1,j+1),surface(i,j+1),r.uniform(.88,1.08))
   if i in (6,18,37,52,57) and j%2==0:
    line(iron,[surface(i,j,.059),surface(i,j+1,.059),surface(i,j+2,.059)],.112)
 for x in (0,67):
  tube(iron,(x,5.51,0),(x+.18,5.51,0),radius(x),n=24)
 for d in sides:
  for i in range(11,57,5):
   if d>0 and i in (41,):continue
   z=d*(sqrt(radius(i)**2-1.7**2)+.12)
   lamp_port(i,7.21,z,.58)
  for x in [11,61]:
   for h in [-.23,.23]:
    quad(teal if x>30 else iron,(x-2.3,5.5+h,d*2),(x-.93,5.5+h,d*8.44),(x+1.44,5.5+h,d*8.44),(x+2.44,5.5+h,d*2))
   line(gold,[(x-2.3,5.5,d*2),(x-.93,5.5,d*8.44),(x+1.44,5.5,d*8.44),(x+2.44,5.5,d*2)],.245)
 group('Observation sail')
 cabin(21,36,10,7,2,gold,black)
 for x,h in [(25,21.6),(32,19.83)]:
  pillar(iron,x,0,17,h,.32)
  for a in (17.3,h-.63):pillar(brass,x,0,a,a+.2,.42)
  tube(teal,(x, h,0),(x-1.7,h,0),.42,.52)
  tube(black,(x-1.72,h,0),(x-2.0,h,0),.49)
  tube(glass,(x-2.01,h,0),(x-2.11,h,0),.33)
 # The access trunk opens through the canopy.
 for d in sides:rail(22,34,17,1.91*d)
 group('Tail planes and screw')
 for d in sides:
  quad(iron,(57,5.5,.06*d),(63,5.5+5*d,.06*d),(65,5.5+5*d,.06*d),(65,5.5,.06*d))
  line(gold,[(57,5.5,0),(63,5.5+5*d,0),(65,5.5+5*d,0),(65,5.5,0)],.16)
 tube(iron,(64,5.5,0),(70.84,5.5,0),.7,.39)
 for i in range(4):
  t=i*pi/2
  def rot(x,a,b):return (x,5.5+a*cos(t)-b*sin(t),a*sin(t)+b*cos(t))
  quad(brass,rot(69,0,-.2),rot(68.44,2.96,-.34),rot(69.42,3.32,1.26),rot(69.76,.43,.56))
  line(gold,[rot(69,0,-.2),rot(68.44,2.96,-.34),rot(69.42,3.32,1.26)],.16)
 growth([(38.5,4.47,5.4),(41.7,4.54,5.4),(15,10.93,.2),(26,17,-1.5),(45,10.96,0)])
 save('survey')

if __name__=='__main__':
 ocean_liner()
 submarine()
 cable_layer()
 steamer()
