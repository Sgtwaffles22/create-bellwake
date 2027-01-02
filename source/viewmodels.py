"""Author the integrated, camera-facing mechanical rigs in 1/16 block units."""
import uuid,json,sys
from pathlib import Path
from math import *
from repack import axes,mesh,rig
out=Path(sys.argv[1] if len(sys.argv)>1 else 'models')
def uid(k):return str(uuid.uuid5(uuid.NAMESPACE_URL,suit+'/viewmodel/'+str(k)))
def group(n,p=(0,0,0)):
 global active
 active=groups.setdefault(n,dict(name=rig[n],children=[],origin=p,uuid=uid(rig[n]),isOpen=False))
def box(m,x,y,z,w,h,d,r=(0,0,0),label=None):
 i=len(elements)
 dims=[q+.00012*(i%61) for q in (w,h,d)]
 c=[x,y,z];faces={}
 for side,(a,_,b,_,_) in axes.items():
  def score(uv):
   X,Y,U,V=uv
   return abs(log((U-X)/(dims[a]*4)))+abs(log((V-Y)/(dims[b]*4)))
  pool=sorted(uvs[m],key=score)
  faces[side]=dict(texture=0,uv=pool[(i+len(faces))%min(3,len(pool))])
 e={'name':(label or active['name'])+' / '+m,'uuid':uid(i),'type':'cube','origin':c,'rotation':r,'from':[round(u-v/2,5) for u,v in zip(c,dims)],'to':[round(u+v/2,5) for u,v in zip(c,dims)],'box_uv':False,'autouv':0,'faces':faces}
 elements.append(e);active['children'].append(e['uuid'])
def rim(m,R,t,z,d):
 for j in range(8):
  a=j*pi/4
  box(m,R*sin(a),2.3+R*cos(a),z,2*(R+t*.42)*tan(pi/8),t,d,(0,0,-j*45))
def bar(m,a,b,w,h):
 x,y,z=a;X,Y,Z=b
 box(m,(x+X)/2,(y+Y)/2,(z+Z)/2,w,h,dist(a,b)+.05,(-degrees(atan2(Y-y,hypot(Z-z,X-x))),degrees(atan2(X-x,Z-z)),0))
def sleeve(base,trim):
 group(7)
 box(base,0,-1,6.4,5.2,4.9,8.6,label='Sleeve')
 for z in [4.6,8.8]:
  box(trim,0,-1,z,5.57,5.29,1.09,label='Cuff')
  for s in [-1,1]:box('brass',s*1.96,1.72,z,.52,.27,.55)
 box('leather',0,-.98,1.59,4.59,4.52,4.08,label='Glove')
 for i in (-1,0,1):box('brown',i*1.31,-1.03,.16,1.24,4.41,1.85,label='Finger')
 box('leather',(-1 if suit!='lineman' else 1)*2.16,-.21,1.24,1.23,2.42,2.78,(20,0,0),'Thumb')
 group(0)
def sounder():
 sleeve('teal','ivory')
 box('graphite',0,-.85,-.55,1.5,9.2,1.52)
 for y in [-3.41,.09]:box('brass',0,y,-.55,1.91,.58,1.94)
 bar('black',(0,-3.42,-.55),(2.85,-2.83,2.8),.56,.56)
 bar('black',(2.85,-2.83,2.8),(2.58,.08,6),.54,.54)
 group(1,(0,0,-.58))
 box('forest',0,2.3,-1.31,5.7,5.69,1.52)
 rim('teal',3.23,1.13,-.85,1.72)
 rim('brass',3.73,.54,-.04,1.38)
 rim('gold',3.89,.32,.62,.29)
 rim('bronze',3.28,.56,.22,.6)
 for j in range(-5,6):
  box('forest',0,2.3+j*.55,.027,6.27-max(0,abs(j)-2)*1.06,.552,.36)
 rim('sea',2.07,.17,.29,.12);rim('sea',1.16,.13,.29,.14)
 for j in range(24):
  a=j*pi/12
  box('gold' if j%3==0 else 'brass',2.81*sin(a),2.3+2.81*cos(a),.38,.14,.41 if j%3==0 else .21,.18,(0,0,-15*j))
 for s in [-1,1]:
  box('bronze',3.97*s,2.3,-.47,.67,1.45,1.75)
  box('gold',3.97*s,2.3,.48,.45,.56,.33)
 group(4,(0,2.3,.57))
 box('brass',0,3.8,.56,.44,2.69,.21)
 box('amber',0,3.8,.71,.18,2.61,.16)
 box('gold',0,1.64,.57,.72,.99,.35)
 box('bronze',0,2.3,.68,1.09,1.09,.52)
 box('amber',0,2.3,.99,.68,.68,.24)
 group(5)
 for x,y in [(1.2,3.1),(-.98,1.13),(-1.87,3.76)]:box('amber',x,y,.42,.29,.29,.17)
def breaker():
 sleeve('rust','oxide')
 box('rust',0,-.14,3.55,6.72,5.31,3.97)
 box('iron',0,-.11,1.64,6.02,4.81,.87)
 for s in [-1,1]:
  box('oxide',2.26*s,1.82,2.71,1.87,1.94,4.3)
  box('brass',2.26*s,1.82,.78,1.97,2.06,.72)
  box('gold',2.26*s,2.88,3.23,.57,.28,.59)
  bar('graphite',(s*2.26,1.83,4.5),(s*2.52,.99,7.4),.7,.7)
 box('graphite',0,2.56,3.44,2.06,.34,1.04)
 group(5)
 for j in (-1,0,1):box('amber',j*.58,2.77,3.44,.32,.21,.67)
 group(4)
 for s in [-1,1]:
  box('gold',s*2.26,1.84,-.83,1.07,1.07,6.32)
  box('steel',s*2.26,1.84,-2.56,1.42,1.42,.76)
 group(1)
 box('iron',0,.56,-3.47,7.01,4.25,1.67)
 box('steel',0,.34,-4.33,6.34,3.71,.82)
 box('hazard',0,2.72,-3.58,5.78,.28,1.74)
 for s in [-1,0,1]:box('graphite',s*1.65,2.91,-3.59,.71,.14,1.98,(0,-28,0))
 for s in [-1,1]:
  group(2 if s==-1 else 3,(s*2.58,.7,-4.25))
  box('graphite',s*2.58,.7,-4.72,1.83,3.12,2.26)
  box('bronze',s*2.58,2.32,-4.72,1.1,.52,1.12)
  box('gold',s*2.58,2.64,-4.72,.61,.15,.65)
  path=[(s*2.58,.77,-4.6),(s*4.04,1.35,-6.69),(s*3.93,1.92,-9.85),(s*1.65,2.26,-12.08)]
  for a,b in zip(path,path[1:]):
   bar('iron',b,a,1.64,2.51)
   bar('steel',(b[0],b[1]+1.27,b[2]),(a[0],a[1]+1.27,a[2]),1.3,.29)
  for j in (1,2):box('iron',*path[j],1.51,2.55,1.29)
  for j in range(3):box('graphite',s*3.13,1.49+j*.22,-7.05-j*1.08,.93,1.87,.65)
  box('steel',s*1.81,2.3,-11.99,1.12,2.62,1.08,(0,-s*46,0))
def lineman():
 sleeve('navy','ivory')
 box('navy',0,.46,3.21,4.31,3.51,3.98)
 box('graphite',0,1.51,.56,2.11,2.13,10.81)
 for z in (4.52,2.16,-2.36):box('brass',0,1.51,z,2.49,2.51,.71)
 for j in range(5):box('copper',0,1.51,1.48-j*.75,2.38,2.38,.49)
 for s in [-1,1]:
  box('bone',s*1.42,1.21,-.43,.47,1.21,4.16)
  bar('copper',(s*1.43,1.28,1.56),(s*2.2,1,4.66),.4,.44)
 group(5)
 for j in range(4):box('arc',0,2.73,1.12-j*.75,1.97,.19,.27)
 group(4)
 box('steel',0,1.56,-4.92,1.29,1.29,5.09)
 for z in (-3.02,-5.42):box('brass',0,1.56,z,1.71,1.71,.7)
 group(1)
 box('bronze',0,1.56,-6.63,5.93,1.94,1.28)
 box('ivory',0,1.56,-7.09,5.97,1.56,.67)
 for s in [-1,1]:
  group(2 if s==-1 else 3)
  box('steel',s*2.38,1.59,-9.55,1.09,1.07,5.27)
  for z in [-7.13,-11.76]:box('brass',s*2.38,1.59,z,1.31,1.34,.61)
  box('arc',s*2.38,1.59,-12.49,.84,.84,1.12)
  box('flare',s*2.38,1.59,-13.23,.55,.55,.54)
 group(6,(0,1.59,-13.17))
 pts=[(-2.38,1.59,-13.17),(-1.21,2.84,-13.17),(-.37,1.23,-13.17),(.54,2.76,-13.17),(1.44,1.33,-13.17),(2.38,1.59,-13.17)]
 for j,(a,b) in enumerate(zip(pts,pts[1:])):
  bar('arc',a,b,.46,.44)
  bar('flare',(a[0],a[1]+.15,a[2]),(b[0],b[1]+.15,b[2]),.21,.23)
for suit,setup in [('sounder',sounder),('breaker',breaker),('lineman',lineman)]:
 model=json.loads((out/(suit+'.bbmodel')).read_text())
 uvs={}
 for e in model['elements']:
  m=e['name'].split(' / ')[-1]
  for face in e['faces'].values():
   if face['uv'] not in uvs.setdefault(m,[]):uvs[m].append(face['uv'])
 # The repair fork uses copper swatches that are absent from the wearable mesh.
 if suit=="lineman" and "copper" not in uvs:
  uvs["copper"]=[[x,y,x+w,y+h] for y,w,h,xs in [
   (151,16,16,[384,348,366]),(188,3,10,[102,107,112]),(243,16,2,[88,106,70]),
   (233,3,3,[381,386,391]),(172,3,12,[362,367,372])] for x in xs]
 elements=[];groups={};setup()
 model.update(name=suit.title()+' • First person',elements=elements,outliner=list(groups.values()))
 path=out/(suit+'_fp.bbmodel')
 path.write_text(json.dumps(model,separators=(',',':')))
 (Path('res/assets/bellwake/models')/path.with_suffix('.bin').name).write_bytes(mesh(path,True))
 body=out/(suit+'.bbmodel')
 (Path('res/assets/bellwake/models')/body.with_suffix('.bin').name).write_bytes(mesh(body))
 print(suit,len(elements),'viewmodel cubes')
