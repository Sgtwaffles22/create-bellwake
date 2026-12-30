"""Regenerate Bellwake's rescue pack, atlas and inventory model with Python and Pillow."""
from pathlib import Path
import json,random
from PIL import Image, ImageDraw
root=Path('res/assets/bellwake')
atlas=Image.new('RGB',(128,128))
rng=random.Random(37)
c=['24313d','d95414','c28131','7b301c','ffedb7','13222b','228892','f7a22e','891912','556878','27242a','1e423e','d67923','9e3618','376273','fff896']
for i,hexcode in enumerate(c):
 x0=i%4*32;y0=i//4*32
 d=ImageDraw.Draw(atlas)
 for v in range(32):
  for u in range(32):
   k=rng.randrange(-8,8)
   k+=14 if u<3 or v<2 else -22 if u>28 or v>29 else 0
   if i in (1,2,7,8):k+=18 if 4<=u<10 else -20 if u>22 else 0
   atlas.putpixel((x0+u,y0+v),tuple(min(255,max(0,int(hexcode[h:h+2],16)+k)) for h in (0,2,4)))
 if i==12:
  for x in range(-34,35,10):
   for v in range(32):
    for k in range(4):
     u=x+v//2+k
     if 0<=u<32:d.point((x0+u,y0+v),'#22262d')
 if i==13:
  for y in [4,15]:
   for dx in range(11):
    for dy in range(5):
     for sign in [-1,1]:d.point((x0+15+sign*dx,y0+y+int(.7*dx)+dy),'#fff3ca')
 if i==14:
  for r,fill in [(15,'#161e2b'),(14,'#bc7934'),(12,'#fdd77a'),(11,'#142733'),(9,'#115064')]:
   d.ellipse([x0+15-r,y0+15-r,x0+15+r,y0+15+r],fill)
  for x,y in [(7,15),(9,10),(15,7),(21,10),(23,15)]:
   d.rectangle((x0+x,y0+y,x0+x+1,y0+y+1),'#85fffc')
  d.line([x0+15,y0+16,x0+20,y0+9],'#ff9b38',2)
  d.rectangle([x0+14,y0+14,x0+16,y0+16],'#fffade')
 if i==10:
  for v in range(2,32,5):
   d.line([x0+1,y0+v,x0+30,y0+v],'#6f7270',2)
atlas.save(root/'textures/block/emergency_ascent.png')
parts=[]
def box(label,a,b,mat,**detail):
 def face(index):
  x=index%4*4;y=index//4*4
  return dict(uv=[x,y,x+4,y+4],texture='#skin')
 parts.append(dict(name=label,**{'from':a,'to':b},faces={side:face(detail.get(side,mat)) for side in ('north','east','south','west','up','down')}))
box('Back plate',[3,2,8],[13,12,12],0,south=10)
box('Lower brace',[2,1,7],[14,3,11],2)
box('Valve housing',[5,4,4],[11,12,11],0)
box('Lifting chevrons',[6,4,3],[10,8,4],3,north=13)
box('Brass collar',[5.25,8,3.25],[10.75,13.5,7],2)
box('Manometer',[5.5,8.25,3],[10.5,13.25,3.25],5,north=14)
box('Shaft socket',[6,13,6],[10,14,10],0)
box('Drive coupling',[6.5,14,6.5],[9.5,15,9.5],2,up=5)
box('Intake',[6.5,1,4.5],[9.5,4,7.5],10)
for x in [3,13]:
 box('Rescue orange cylinder',[x-2,2,5],[x+2,13,10],1)
 for y in [3,11]:
  box('Compression band',[x-2.25,y,4.75],[x+2.25,y+1,10.25],2)
 box('Reflective tape',[x-2.08,8.4,4.92],[x+2.08,10,10.08],4)
 box('Hazard tape',[x-2.08,5,4.92],[x+2.08,6.35,10.08],12)
 box('Shoulder',[x-1.5,13,5.5],[x+1.5,14,9.5],1)
 box('Safety beacon',[x-1,14,6.5],[x+1,15.5,8.5],8,up=15,north=15)
 box('Exhaust shroud',[x-1.5,1,6],[x+1.5,2,9],9)
 box('Discharge port',[x-2,0,5.5],[x+2,1,9.5],0,down=6,north=10)
 box('Stopcock',[x-.5,11.1,4.3],[x+.5,11.9,4.75],6)
 box('Feed tube',[x-.5,11,10.2],[x+.5,13,11.2],2)
 box('Air pipe',[min(x,8),12,10.2],[max(x,8),13,11.2],2)
for x in [5.1,10.3]:
 box('Side lamp',[x,4.5,3.8],[x+.6,7.5,4.1],6,north=15)
def put(p,obj):p.write_text(json.dumps(obj,indent=2)+'\n')
name='bellwake:block/emergency_ascent'
put(root/'models/block/emergency_ascent.json',dict(parent='minecraft:block/block',textures=dict(particle=name,skin=name),elements=parts))
put(root/'models/item/emergency_ascent.json',dict(parent=name,display={
 'gui':dict(rotation=[24,210,0],translation=[0,0,0],scale=[.86]*3),
 'fixed':dict(rotation=[0,0,0],translation=[0,0,0],scale=[1]*3),
 'firstperson_righthand':dict(rotation=[0,165,0],translation=[1,1,0],scale=[.48]*3),
 'thirdperson_righthand':dict(rotation=[0,180,0],translation=[0,2.5,1],scale=[.5]*3)}))
put(root/'blockstates/emergency_ascent.json',dict(variants={'facing='+d:dict(model=name,y=i*90) for i,d in enumerate(['north','east','south','west'])}))
