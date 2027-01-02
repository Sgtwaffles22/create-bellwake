"""Repack edited Bellwake cuboids and standalone PNGs into a copy of the mod."""
import sys,json,struct,zipfile
from pathlib import Path
from math import radians,cos,sin
from itertools import product

bones='head body waist right_arm right_tool right_leg right_boot left_arm left_tool left_leg left_boot'.split()
def pivot(b):
 if b<3:return (0,24,0)
 return ((5 if b in (3,4,7,8) else 1.9)*(-1 if b<7 else 1),22 if b in (3,4,7,8) else 12,0)
def turn(v,angles):
 x,y,z=v
 for a in angles:
  c=cos(radians(a));s=sin(radians(a))
  x,y,z=y*c-z*s,y*s+z*c,x
 return x,y,z
axes={'south':(0,1,1,1,1),'north':(0,-1,1,1,-1),'east':(2,-1,1,1,1),'west':(2,1,1,1,-1),'up':(0,1,2,-1,1),'down':(0,1,2,1,-1)}
rig=['mount','carriage','port','starboard','drive','emitter','discharge','glove']
def mesh(f,fp=False):
 d=json.loads(f.read_text())
 if d['resolution']!={'width':512,'height':512}:raise ValueError('Use 512 x 512 UVs')
 cubes={e['uuid']:e for e in d['elements']}
 groups={g['uuid']:g for g in d.get('groups',[])}
 faces=[]
 def visit(item,b=None,part=""):
  if isinstance(item,dict):
   desc=groups.get(item['uuid'],item)
   if any(desc.get('rotation',[])):raise ValueError('Bake group rotations into cubes first')
   for ch in item['children']:visit(ch,b if b is not None else (rig if fp else bones).index(desc['name']),desc['name'])
   return
  e=cubes[item]
  if not e.get('export',True):return
  if b is None or e.get('type','cube')!='cube' or e.get('inflate',0) or e.get('box_uv',False):raise ValueError(e['name'])
  glow=e['name'].split(' / ')[-1] in ['amber','arc','flare']
  r=e.get('rotation',[0,0,0]);o=e['origin'];pv=(0,0,0) if fp else pivot(b)
  signs=(1,1,1) if fp else (1,-1,-1)
  # High bits of the light byte retain the tool subassembly.
  joint=0
  # Joint 4 on a helmet marks the switchable lamp glass. The visor keeps its own illumination.
  if not fp and b==0 and e['name'].startswith('Lamp lens / '):
   joint=4
   glow=True
  if not fp and b in (4,8):
   x,y,z=o
   if part=='Hydrophone' and y>15.8:joint=1
   if part=='Ram assembly' and y<12.3:joint=1
   if part=='Outer jaw':joint=2
   if part=='Inner jaw':joint=3
   if part=='Repair fork' and x<0:joint=1
  glow=int(glow)+joint*2
  for side,face in e['faces'].items():
   if face.get('texture') is None:continue
   if face.get('rotation',0):raise ValueError('Use unrotated UVs')
   a,u,j,v,t=axes[side];k=3-a-j
   n=[0,0,0];n[k]=t
   normal=[x*y for x,y in zip(turn(n,r),signs)]
   points=[]
   for X,Y in [(-1,-1),(1,-1),(1,1),(-1,1)]:
    s=n.copy();s[a]=X*u;s[j]=Y*v
    pt=turn([e['to' if s[l]>0 else 'from'][l]-o[l] for l in range(3)],r)
    points.extend((pt[l]+o[l]-pv[l])*signs[l]/16 for l in range(3))
   faces.append(struct.pack('>BB19f',b,glow,*normal,*points,*(q/512 for q in face['uv'])))
 return_data=d['outliner']
 for root in return_data:visit(root)
 if not 0<len(faces)<=20000:raise ValueError('Unexpected face count')
 return struct.pack('>i',len(faces))+b''.join(faces)
def suit_materials(folder,replacements):
 # Imported only for JARs that ship paired material maps.
 from io import BytesIO
 import numpy as np
 from PIL import Image
 from materials.entities import SUITS,suit_maps
 for suit in SUITS:
  base='assets/bellwake/textures/armor/'+suit
  with Image.open(BytesIO(replacements[base+'.png'])) as image:
   pixels=np.asarray(image.convert('RGBA'))
  meshes={n:replacements['assets/bellwake/models/'+n+'.bin'] for n in (suit,suit+'_fp')}
  for suffix,data in zip(('_n','_s'),suit_maps(folder,suit,pixels,meshes),strict=True):
   buf=BytesIO()
   Image.fromarray(data).save(buf,format='PNG',compress_level=9)
   replacements[base+suffix+'.png']=buf.getvalue()

def repack(folder,jar,new):
 replacements={}
 for suit in ['sounder','breaker','lineman']:
  png=(folder/(suit+'.png')).read_bytes()
  if png[:8]!=b'\x89PNG\r\n\x1a\n' or struct.unpack('>II',png[16:24])!=(512,512):raise ValueError('Expected 512 x 512 PNG')
  replacements['assets/bellwake/models/'+suit+'_fp.bin']=mesh(folder/(suit+'_fp.bbmodel'),True)
  replacements['assets/bellwake/textures/armor/'+suit+'.png']=png
  replacements['assets/bellwake/models/'+suit+'.bin']=mesh(folder/(suit+'.bbmodel'))
 with zipfile.ZipFile(jar) as z:
  names=set(z.namelist())
  if any(n.startswith('assets/bellwake/textures/armor/') and n.endswith(('_n.png','_s.png')) for n in names):
   suit_materials(folder,replacements)
  if not replacements.keys()<=names:raise ValueError('Missing suit resources in the original JAR')
  with zipfile.ZipFile(new,'x',zipfile.ZIP_DEFLATED) as dst:
   for n in z.namelist():dst.writestr(n,replacements[n] if n in replacements else z.read(n))
if __name__=='__main__':
 folder,jar,new=map(Path,sys.argv[1:])
 repack(folder,jar,new)
