"""Author Bellwake's suspended two-person observation bell in block units."""
from pathlib import Path
from math import sin,cos,pi,tau
import numpy as np
from PIL import Image
import json,struct

assets=Path('res/assets/bellwake')
colors=dict(iron='333436',rim='19191b',rubber='121214',steel='585652',black='262729',gunmetal='454548',
            gold='c39953',brass='937042',plate='353739',oxide='59442f',paint='d2b78b',seat='522f23',
            lamp='ffab37',dial='ff9c29',glass='99acb5',cord='493a29',red='ff9226')
quadlist=[]
# A single planar projection across all the wedges in a round face.
disks={}
A=np.array
def pt(r,y,a):return A([r*sin(a),y,r*cos(a)])
def quad(m,a,b,c,d):
 p=A([a,b,c,d])
 n=np.cross(p[1]-p[0],p[3]-p[0]);n/=np.linalg.norm(n)
 quadlist.append((m,p,n))
def ring(m,y0,y1,r,s=None,N=16,off=pi/16):
 if s is None:s=r
 for i in range(N):
  a=tau*i/N-off;b=tau*(i+1)/N-off
  if y0==y1 and min(r,s)<.005:
   disks[len(quadlist)]=(max(r,s),np.array([[r*sin(a),r*cos(a)],[r*sin(b),r*cos(b)],[s*sin(b),s*cos(b)],[s*sin(a),s*cos(a)]]))
  quad(m,pt(r,y0,a),pt(r,y0,b),pt(s,y1,b),pt(s,y1,a))
def collar(m,y,h,r,inner):
 ring(m,y,y+h,r)
 ring(m,y+h,y+h,r,inner)
 ring(m,y,y,inner,r)
 ring(m,y+h,y,inner)
def box(m,x,y,z,w,h,d,a=0):
 u=pt(w/2,0,a+pi/2);v=A([0,h/2,0]);t=pt(d/2,0,a)
 o=A([x,y,z])
 for X,Y,Z in [(u,v,t),(v,t,u),(t,u,v)]:
  for side in [-1,1]:
   c=o+Z*side;xx=X*side
   quad(m,c-xx-Y,c+xx-Y,c+xx+Y,c-xx+Y)
def around(m,r,y,w,h,d,a):
 box(m,*pt(r,y,a),w,h,d,a)
def badge(x,y,z,r,edge,face):
 # Raised, stepped faces on a circular brass instrument bezel.
 for i in range(12):
  a=tau*i/12;b=tau*(i+1)/12
  def f(t,R,d):return A([x+R*cos(t),y+R*sin(t),z+d])
  quad(edge,f(a,r,0),f(b,r,0),f(b,r,.03),f(a,r,.03))
  quad(edge,f(a,r,.03),f(b,r,.03),f(b,r*.79,.04),f(a,r*.79,.04))
  disks[len(quadlist)]=(r*.79,A([[R*cos(t),-R*sin(t)] for t,R in [(a,r*.79),(b,r*.79),(b,.0001),(a,.0001)]]))
  quad(face,f(a,r*.79,.037),f(b,r*.79,.037),f(b,.0001,.037),f(a,.0001,.037))
def details():
 # Cast runners, three flared layers at the cable socket and a riveted lifting ring.
 for sign in [-1,1]:
  box('iron',sign*.67,.051,0,.24,.1,1.93)
  box('brass',sign*.67,.092,.936,.256,.074,.102)
  box('steel',sign*.67,.053,-.936,.256,.086,.102)
 for i in range(8):
  a=i*pi/4
  around('rim',.414,2.762,.099,.086,.169,a)
  around('gold',.434,2.82,.056,.036,.054,a)
 collar('brass',2.83,.04,.286,.137)
 collar('iron',2.87,.028,.206,.067)
 collar('gold',2.898,.024,.159,.066)
 # Each pane has a dark seal, curved brass handrail and corner clasps.
 for i in range(16):
  a=i*pi/8
  for y in [.707,1.901]:
   around('iron',1.147,y,.461,.035,.058,a)
  if i in (1,15):
   offset=1 if i==1 else -1
   box("brass",*(pt(1.293,.827,a)+pt(.131*offset,0,a+pi/2)),.262,.046,.052,a)
  if i not in (0,1,8,15):
   around('brass',1.293,.827,.524,.046,.052,a)
  if i%2:
   around('gold',1.302,.824,.081,.091,.096,a)
   around('brass',1.219,1.65,.163,.048,.139,a)
   around('brass',1.219,.98,.163,.048,.139,a)
   around('steel',1.309,1.31,.039,.695,.041,a)
   for y in [.983,1.65]:
    around('gold',1.284,y,.075,.076,.112,a)
  else:
   for t in [-.11,.11]:
    around('gold',1.248,2.201,.044,.043,.039,a+t)
    around('steel',1.248,.352,.055,.053,.041,a+t)
 # Double-sided gauge cluster, with individual dial hands and indicator ticks.
 box('black',0,.788,1.0,.606,.327,.153)
 for x in [-.147,.147]:
  badge(x,.819,1.076,.111,'gold','paint')
  box('rim',x,.837,1.121,.014,.068,.012)
  box('oxide',x,.806,1.126,.04,.04,.017)
  for j in [-1,1]:box('iron',x+.049*j,.849,1.121,.017,.019,.014)
 for x in [-.295,.295]:
  box('brass',x,.833,.872,.043,.189,.048)
  box('oxide',x,.944,.872,.092,.069,.077)
 # Front hatch sill, retaining dogs and hand wheel below the field of view.
 box('iron',0,.334,1.237,.586,.377,.116)
 for x in [-.258,.258]:
  box('brass',x,.333,1.307,.058,.329,.073)
  for y in [.23,.434]:box('gold',x,y,1.353,.053,.055,.039)
 badge(0,.336,1.292,.172,'plate','rim')
 box('gold',0,.336,1.345,.225,.025,.019)
 box('gold',0,.336,1.346,.026,.226,.021)
 badge(0,.336,1.348,.055,'brass','steel')
 # Small port and starboard running lights.
 for s in [-1,1]:
  a=s*pi/2
  around('rim',1.276,2.165,.274,.182,.097,a)
  around('dial' if s>0 else 'red',1.348,2.163,.169,.103,.055,a)
  for j in [-.05,.05]:around('iron',1.365,2.17+j,.204,.024,.027,a)
def shell():
 details()
 # Ballast shoe, recessed deck and rolled flange.
 collar('rim',.025,.12,1.31,.001)
 collar('steel',.145,.045,1.23,.001)
 collar('iron',.19,.33,1.24,1.1)
 collar('brass',.18,.055,1.28,1.22)
 collar('black',.27,.17,1.25,1.23)
 collar('rim',.52,.055,1.28,1.06)
 collar('gold',.575,.07,1.27,1.095)
 collar('rubber',.645,.038,1.21,1.11)
 ring('glass',.681,1.94,1.175)
 collar('rubber',1.937,.04,1.22,1.095)
 collar('gold',1.977,.064,1.27,1.09)
 collar('rim',2.041,.05,1.3,1.08)
 collar('black',2.091,.21,1.265,1.055)
 collar('gunmetal',2.30,.044,1.28,1.04)
 ring('plate',2.344,2.545,1.242,1.025)
 ring('brass',2.545,2.73,1.025,.607)
 ring('gold',2.73,2.76,.607,.39)
 collar('iron',2.76,.092,.4,.001)
 collar('gold',2.852,.018,.258,.001)
 collar('iron',2.285,.016,1.07,.001)
 collar('brass',2.223,.058,.44,.001)
 collar('lamp',2.20,.023,.36,.001)
 # Eight cast uprights with bolted caps.
 for i in range(8):
  a=tau*i/8+pi/8
  for r,m,w,d in [(1.15,'iron',.123,.145),(1.245,'brass',.086,.05)]:
   around(m,r,1.31,w,1.32,d,a)
  for y in [.754,1.868]:
   around('black',1.188,y,.192,.213,.206,a)
   around('gold',1.301,y,.058,.06,.03,a)
  around('rim',1.258,.356,.212,.323,.089,a)
  around('steel',1.326,.352,.104,.082,.061,a)
  around('iron',1.267,2.195,.188,.246,.08,a)
  around('gold',1.318,2.19,.074,.068,.04,a)
  # Strakes over the sloped copper roof.
  for y,Y,r,R in [(2.343,2.545,1.254,1.04),(2.545,2.735,1.04,.623)]:
   d=pt(.048,0,a+pi/2);p=pt(r,y,a);q=pt(R,Y,a)
   quad('gold',p-d,p+d,q+d,q-d)
 for i in range(16):
  for y in [.352,2.19]:around('brass',1.25,y,.057,.057,.052,tau*i/16)
 # Forward lamps and rear air cylinders.
 for sign in [-1,1]:
  a=sign*pi/4
  around('iron',1.263,2.047,.37,.375,.176,a)
  around('brass',1.362,2.047,.309,.31,.071,a)
  around('lamp',1.403,2.047,.225,.223,.04,a)
  for v in [-.056,.056]:
   around('rim',1.426,2.047+v,.279,.021,.025,a)
  a=sign*3*pi/4
  around('rim',1.22,1.28,.39,1.45,.29,a)
  around('black',1.275,1.3,.329,1.29,.217,a)
  for y in [.77,1.78]:
   around('gold',1.292,y,.385,.087,.24,a)
  around('paint',1.376,1.31,.144,.4,.033,a)
  around('brass',1.298,1.94,.136,.144,.152,a)
  # Two leather seats and backrests.
  x=sign*.49
  box('rim',x,.302,0,.46,.23,.51)
  box('brass',x,.416,0,.744,.092,.639)
  box('seat',x,.493,0,.70,.092,.624)
  box('iron',x,.777,-.34,.722,.776,.11)
  box('seat',x,.825,-.272,.644,.598,.096)
  for side in [-1,1]:
   box('gold',x+side*.32,.841,-.296,.04,.663,.078)
  box('brass',x,1.174,-.322,.77,.052,.148)
 # Low instrument binnacle in front of both seats.
 box('iron',0,.52,.876,.74,.62,.248)
 box('brass',0,.811,.862,.854,.134,.314)
 box('rim',0,.864,.838,.768,.06,.27)
 for i in range(7):
  box('dial' if i<5 else 'lamp',.08*i-.24,.899,.832,.053,.016,.087)
 for a in [0,pi]:
  around('iron',1.25,2.191,.475,.216,.105,a)
  around('paint',1.312,2.191,.359,.124,.028,a)
  for s in [-1,1]:around('brass',1.336,2.191,.044,.124,.026,a+s*.084)
# All finishes share the same mesh, material indices and UVs.
finish_keys='iron steel black gunmetal plate gold brass oxide paint lamp'.split()
finishes={'black': None,
 'white': '37485b 83939c e4e2d3 24384b e2e0ce b6c6cf f0b952 355172 e4f5ff '
          '65dfff',
 'yellow': '363739 5c6062 ffb212 2b2c30 f4aa16 ffe292 e49d14 885428 fde8a2 '
           'fff4cf',
 'blue': '17233a 374e6d 233e67 182b50 2d5081 f2c974 b18a44 614022 fbf1d2 '
         'ffea9b',
 'red': '311e23 754446 8d2230 701623 94222c e4b677 9b633b 553330 fceed8 ffb563',
 'orange': '22252a 555b60 36373d da461c 47494c fc662f a32d0f 672617 e7d7aa '
           'ff5221',
 'cyan': '284944 60857b 65ac97 286860 559f8c f7e5ba cdd4b7 445952 fff0db '
         '70ffe1',
 'purple': '2d243d 584375 624089 372455 5f3d8b dad3ed 9992b4 534467 f3e7f7 '
           'dc9aff',
 'brown': '522e22 99543b a65330 66351e 9c4e2c e48850 994623 532718 fed59c '
          'b2ff6c'}
def suffix(dye): return '' if dye=='black' else '_'+dye
def atlas(dye='black'):
 palette=colors.copy()
 if finishes[dye]:
  palette.update(zip(finish_keys,finishes[dye].split(),strict=True))
  palette.update(dial=palette['lamp'],red=palette['lamp'],seat=palette['oxide'])
 rng=np.random.default_rng(17)
 tex=np.zeros((1024,32,4),np.uint8)
 for i,(key,c) in enumerate(palette.items()):
  base=A(list(bytes.fromhex(c)))
  tile=tex[32*i:32*i+32];tile[:,:,:3]=(base*rng.uniform(.90,1.08,(32,32,1))).clip(0,255)
  tile[:,:,3]=255
  if key=='glass':
   tile[:,:,3]=43
   for x in range(32):
    for y in range(32):
     if x+y in [16,17,21,48]:tile[y,x]=[168,234,241,78]
  elif key in ['lamp','dial','red']:
   tile[4:28,4:28,:3]=[255,186,72] if dye=='black' else base*.82+255*.18
   tile[9:23,9:23,:3]=[255,225,154] if dye=='black' else base*.43+255*.57
  else:
   for j,f in [(0,.54),(1,1.25),(-1,.49),(-2,.77)]:
    tile[j,:,:3]=tile[:,j,:3]=np.clip(base*f,0,255)
   # Exposed metal along chipped seams. Keep the central faces dark.
   for _ in range(24 if key in ('gold','brass') else 10):
    x=int(rng.integers(2,29));y=int(rng.choice([2,3,4,26,27,28,29]))
    c=base*rng.choice([.53,1.46,1.74])
    tile[y,x:x+int(rng.integers(1,4)),:3]=np.clip(c,0,255)
   for x in [3,27]:
    for y in [3,27]:
     tile[y:y+2,x:x+2,:3]=base*.64;tile[y,x,:3]=np.clip(base*1.48,0,255)
 return tex
def turn(first,x,y,z,yaw=0,pitch=0):
 # Local +Z faces out of the fixture.
 rx=A([[1,0,0],[0,cos(pitch),-sin(pitch)],[0,sin(pitch),cos(pitch)]])
 ry=A([[cos(yaw),0,sin(yaw)],[0,1,0],[-sin(yaw),0,cos(yaw)]])
 rot=ry@rx
 for j in range(first,len(quadlist)):
  m,p,n=quadlist[j]
  quadlist[j]=m,p@rot.T+A([x,y,z]),rot@n

def upgrades():
 groups=[]
 def finish():
  groups.append(len(quadlist))
 # Suspended yokes and fluted projector barrels below the running lights.
 for s in [-1,1]:
  around('iron',1.303,1.855,.162,.292,.19,s*pi/4)
  a=len(quadlist)
  for mat,r,z,h in [('iron',.202,-.12,.121),('black',.226,-.012,.21),('brass',.238,.152,.082),('gold',.228,.228,.04)]:
   b=len(quadlist)
   collar(mat,z,h,r,.001)
   turn(b,0,0,0,0,pi/2)
  badge(0,0,.268,.19,'rim','lamp')
  for k in [-1,1]:
   box('gunmetal',0,k*.07,.319,.32,.018,.017)
   box('gold',k*.224,0,.013,.04,.134,.122)
  turn(a,*pt(1.359,1.692,s*pi/4),s*.55,.51)
 finish()
 # Acoustic transducer and a ribbed resonator above the front window.
 box('black',0,2.446,1.138,.436,.284,.283)
 for s in [-1,1]:
  box('brass',s*.198,2.43,1.158,.057,.346,.286)
  box('gold',s*.249,2.439,1.165,.053,.112,.086)
 for i,(m,face,r) in enumerate([('brass','iron',.251),('gold','black',.191),('steel','rim',.124),('gold','dial',.059)]):
  badge(0,2.49,1.286+i*.042,r,m,face)
 finish()
 # Port locker with two hinged straps and recessed latch.
 b=len(quadlist)
 box('black',0,.83,1.25,.802,.704,.302)
 box('steel',0,.825,1.41,.739,.615,.041)
 box('iron',0,.82,1.435,.695,.567,.018)
 box('rim',0,.936,1.45,.77,.039,.021)
 for s in [-1,1]:
  box('brass',s*.26,.83,1.455,.084,.673,.025)
  for y in [.578,1.077]:box('gold',s*.26,y,1.48,.039,.048,.028)
 box('gold',0,.938,1.472,.169,.179,.044)
 box('rim',0,.925,1.497,.057,.082,.014)
 turn(b,.012,0,0,-pi/2)
 finish()
 # Twin starboard ballast vessels with a shared pressure gauge.
 b=len(quadlist)
 box('black',0,.996,1.21,.736,.997,.143)
 for s in [-1,1]:
  a=len(quadlist)
  collar('gunmetal',.508,.906,.171,.001)
  for y in [.53,.82,1.29]:collar('brass',y,.071,.186,.166)
  collar('gold',1.411,.053,.11,.001)
  collar('steel',1.462,.092,.059,.001)
  turn(a,s*.192,0,1.306)
 box('brass',0,1.544,1.294,.476,.079,.076)
 badge(0,1.184,1.454,.113,'gold','paint')
 box('rim',.019,1.203,1.5,.023,.073,.009)
 turn(b,-.012,0,0,pi/2)
 finish()
 # Twin hose reels behind the air cylinders. The coupling points aft.
 for side in (-1,1):
  start=len(quadlist)
  box('iron',0,0,.006,.42,.5,.194)
  for x in [-.18,.18]:box('gold',x,0,.102,.048,.44,.07)
  for i in range(4):box('rubber',0,-.105+.07*i,.132,.326,.053,.098)
  badge(0,0,.185,.111,'gold','rim')
  badge(0,0,.227,.066,'brass','gold')
  turn(start,.269*side,1.26,-1.184,pi)
 finish()
 # Flush underfloor capture ring and four dogs.
 collar('iron',.003,.06,.398,.28)
 collar('gold',.002,.034,.321,.218)
 for i in range(4):around('steel',.34,.044,.14,.08,.147,i*pi/2)
 finish()
 for x in [-.94,.94]:
  for z in [-.68,.68]:
   start=len(quadlist)
   collar('rim',.007,.466,.147,.058)
   for y in [.011,.295,.456]:collar('gold',y,.049,.157,.078)
   collar('gunmetal',.092,.202,.149,.131)
   turn(start,x,0,z)
 finish()
 # Caged red emergency lamps flanking the ceiling light.
 for side in [-1,1]:
  start=len(quadlist)
  collar('black',2.157,.119,.129,.001)
  collar('lamp',2.079,.109,.105,.001)
  collar('brass',2.054,.034,.117,.001)
  for i in range(4):around('iron',.105,2.129,.022,.12,.018,i*pi/2)
  turn(start,.655*side,0,.38)
 finish()
 # Three crew-facing gauges, a clutch lever and status lights.
 box('iron',0,1.085,.878,1.058,.382,.178)
 box('brass',0,1.094,.776,1.072,.337,.041)
 box('black',0,1.09,.747,1.031,.289,.029)
 for x in [-.314,0,.314]:
  first=len(quadlist)
  badge(0,0,0,.136,'gold','paint')
  for i in range(9):
   a=(-.75+i*.1875)*pi
   box('rim',.087*sin(a),.087*cos(a),.041,.012,.013,.009)
  turn(first,x,1.09,.732,pi)
 for side in [-1,1]:
  box('steel',.43*side,.935,.732,.169,.067,.097)
  box('dial',.43*side,.935,.672,.093,.023,.028)
 finish()
 # Separate local-space meshes for telescoping feet, claw hub, jaw, needles and lever.
 collar('black',0,.06,.162,.001)
 collar('gold',.06,.039,.143,.001)
 collar('steel',.098,.063,.096,.001)
 finish()
 collar('rim',-.071,.093,.228,.001)
 collar('brass',-.054,.047,.238,.179)
 collar('steel',.016,.064,.121,.001)
 collar('gold',.054,.07,.088,.001)
 finish()
 box('brass',0,-.113,0,.086,.265,.118)
 box('steel',0,-.258,0,.109,.072,.151)
 box('gunmetal',-.035,-.375,0,.092,.198,.105)
 box('gold',-.095,-.47,0,.195,.057,.108)
 box('iron',-.172,-.434,0,.043,.07,.098)
 finish()
 box('rim',0,.041,0,.012,.109,.011)
 box('oxide',0,0,-.003,.033,.033,.018)
 finish()
 box('iron',0,0,-.049,.023,.023,.106)
 box('gold',0,0,-.12,.104,.05,.049)
 finish()
 return groups

# Unfold every panel in its own plane, preserving distances even on tapers.
# Equal-sized parts share tiles. A one-pixel gutter protects adjacent materials.
SIZE=512
def mapping():
 tiles={}
 faces=[]
 for i,(m,p,n) in enumerate(quadlist):
  if i in disks:
   r,xy=disks[i]
   xy=xy+r
   extent=A([r*2,r*2])
  else:
   u=p[1]-p[0];u/=np.linalg.norm(u)
   xy=np.stack([p@u,p@np.cross(u,n)],axis=1)
   xy-=xy.min(0)
   extent=xy.max(0)
  size=extent*32
  w,h=np.ceil(size-1e-6).astype(int).clip(1)
  key=(m,w,h,i in disks)
  tiles[key]=None
  faces.append((key,xy*32+(A([w,h])-size)/2))
 x=y=row=0
 for key in sorted(tiles,key=lambda k:-k[2]):
  _,w,h,_=key
  if x+w+2>SIZE:x=0;y+=row;row=0
  assert y+h+2<=SIZE
  tiles[key]=A([x+1,y+1])
  x+=w+2;row=max(row,h+2)
 return tiles,[(xy+tiles[k])/SIZE for k,xy in faces]

def panels(tiles,dye):
 palette=colors.copy()
 if finishes[dye]:
  palette.update(zip(finish_keys,finishes[dye].split(),strict=True))
  palette.update(dial=palette['lamp'],red=palette['lamp'],seat=palette['oxide'])
 tex=np.zeros((SIZE,SIZE,4),np.uint8)
 rng=np.random.default_rng(73)
 for (m,w,h,disk),(x,y) in tiles.items():
  base=A(list(bytes.fromhex(palette[m])))
  t=tex[y:y+h,x:x+w]
  t[:,:,:3]=np.clip(base*rng.uniform(.91,1.09,(h,w,1)),0,255)
  t[:,:,3]=255
  v,u=np.indices((h,w))
  if m=='glass':
   t[:,:,3]=43
   t[np.isin((v+u)%32,[9,10,14])]=[168,234,241,74]
  elif m in ('lamp','dial','red'):
   d=np.hypot((u+.5)/w-.5,(v+.5)/h-.5)
   t[d<.43,:3]=[255,186,72] if dye=='black' else base*.82+255*.18
   t[d<.26,:3]=[255,225,154] if dye=='black' else base*.43+255*.57
  elif min(w,h)>=4 and not disk:
   t[0,:,:3]=t[:,0,:3]=np.clip(base*1.21,0,255)
   t[-1,:,:3]=t[:,-1,:3]=base*.53
   if min(w,h)>=9 and m!='seat':
    for i in (2,w-3):
     for j in (2,h-3):
      t[j,i,:3]=np.clip(base*1.55,0,255)
      t[j+1,i,:3]=base*.55
    for _ in range((w+h)//7):
     t[rng.choice([1,h-2]),rng.integers(1,w-1),:3]=np.clip(base*rng.choice([.71,1.38]),0,255)
  tex[y-1:y+h+1,x-1:x+w+1]=np.pad(t,((1,1),(1,1),(0,0)),mode='edge')
 return tex

def write_collision(groups):
 # Sample the actual panels at sub-voxel intervals. Store occupied vertical runs,
 # separately for the shell and each attachment. The cable is never solid.
 with (assets/'models/bell_collision.bin').open('wb') as f:
  for group in [0,3,4,5,6,7,8,9]:
   grid=np.zeros((96,96,94),bool)
   for (_,p,_),g in zip(quadlist,groups):
    if g!=group and not (g==1 and group==0):continue
    def steps(i,j,k,l):
     length=max(np.linalg.norm(p[i]-p[j]),np.linalg.norm(p[k]-p[l]))
     return np.linspace(0,1,int(np.ceil(length*96))+1)
    u=steps(0,1,3,2)[:,None,None]
    v=steps(0,3,1,2)[None,:,None]
    points=(1-v)*((1-u)*p[0]+u*p[1])+v*((1-u)*p[3]+u*p[2])
    x,y,z=np.floor((points.reshape(-1,3)+[1.5,0,1.5])*32).astype(int).T
    assert x.min()>=0 and z.min()>=0 and y.min()>=0 and x.max()<96 and z.max()<96 and y.max()<94
    grid[x,z,y]=True
   # Fill the sealed central volume, retaining the curved roof and the gap between the skids.
   if group==0:
    shell=grid[:,:,1:75]
    inside=np.maximum.accumulate(shell,0)&np.maximum.accumulate(shell[::-1],0)[::-1]
    inside&=np.maximum.accumulate(shell,1)&np.maximum.accumulate(shell[:,::-1],1)[:,::-1]
    shell|=inside
   # Flood from outside so sealed lamp barrels, hardware and tanks have solid cores.
   # Padding leaves a path around a fitting even if it touches the cell boundary.
   water=np.pad(~grid,1,constant_values=True)
   outside=water.copy()
   outside[1:-1,1:-1,1:-1]=False
   while True:
    near=outside[1:-1,1:-1,:-2] | outside[1:-1,1:-1,2:]
    near|=outside[1:-1,:-2,1:-1] | outside[1:-1,2:,1:-1]
    near|=outside[:-2,1:-1,1:-1] | outside[2:,1:-1,1:-1]
    add=near & ~grid & ~outside[1:-1,1:-1,1:-1]
    if not add.any():break
    outside[1:-1,1:-1,1:-1]|=add
   grid=~outside[1:-1,1:-1,1:-1]
   diff=np.diff(grid.astype(np.int8),axis=2,prepend=0,append=0)
   x,z,y=np.where(diff==1)
   end=np.where(diff==-1)[2]
   f.write(struct.pack('>i',len(x)))
   f.write(np.stack([x,z,y,end],axis=1).astype('uint8').tobytes())

def save():
 shell()
 count=len(quadlist)
 for sign in [-1,1]:box('cord' if sign<0 else 'rim',sign*.045,.5,0,.077,1,.08)
 ends=[len(quadlist),*upgrades()]
 groups=[int(m=='glass') if i<count else 2+sum(i>=end for end in ends) for i,(m,p,n) in enumerate(quadlist)]
 write_collision(groups)
 tiles,uvs=mapping()
 # The two strands wrap on a dedicated texture, once per metre of deployed line.
 v,u=np.indices((32,8))
 cable=A([[49,42,34],[106,85,61],[79,65,48],[63,50,39]])[(v+u)%4]
 cable[:,4:]=cable[:,4:]*.55
 Image.fromarray(cable.astype(np.uint8)).save(assets/'textures/entity/bell_cable.png')
 for dye in finishes:
  tex=atlas(dye)
  for k in ['iron','black','gold','brass']:
   i=list(colors).index(k)
   Image.fromarray(tex[32*i:32*i+32]).save(assets/f'textures/block/winch_{k}{suffix(dye)}.png')
  Image.fromarray(panels(tiles,dye)).save(assets/f'textures/entity/diving_bell{suffix(dye)}.png')
 with (assets/'models/diving_bell.bin').open('wb') as f:
  f.write(struct.pack('>i',len(quadlist)))
  for i,(m,p,n) in enumerate(quadlist):
   group=groups[i]
   flags=int(m in ['lamp','dial','red']) | (8 if group==3 and m=='lamp' else 0)
   uv=uvs[i]
   if group==2:
    # Box side vertices can start on either a horizontal or a vertical edge.
    u0=.01 if m=='cord' else .51
    u=p[:,0] if np.ptp(p[:,0])>.001 else p[:,2]
    uv=np.stack([u0+.48*(u-u.min())/np.ptp(u),1-p[:,1]],axis=1)
   f.write(struct.pack('>BB23f',group,flags,*n,*p.flatten(),*uv.flatten()))
 print(count,'cabin quads')
if __name__=='__main__':save()

# Shared block and inventory model. The live Create shaft runs along local Z.
drum=[]
def winch():
 # Two bearing plates flanking a visible, grooved cable spool.
 for z in [1,13]:
  for x in [1,12]:
   drum.append(('black',x,1,z,x+3,15,z+2))
   for y in [2,12]:drum.append(('gold',x+.5,y,z-.125,x+2.5,y+2,z+2.125))
  for y in [1,12]:drum.append(('black',4,y,z,12,y+3,z+2))
  for y in [4,10]:drum.append(('gold',4,y,z-.2,12,y+2,z+2.2))
  for x in [4,10]:drum.append(('gold',x,6,z-.2,x+2,10,z+2.2))
  for x in [5.5,9]:drum.append(('iron',x,5.5,z-.45,x+1.5,10.5,z+2.45))
  for y in [5.5,9]:drum.append(('iron',7,y,z-.45,9,y+1.5,z+2.45))
 for z in [3,12]:
  drum.append(('brass',2,2,z,14,14,z+1))
  drum.append(('gold',1.9,4,z+.1,14.1,12,z+.9))
 for z in range(4,12):
  drum.append(('iron',3.25,3,z,12.75,13,z+.89))
  drum.append(('iron',3,4,z,13,12,z+.88))
 for x in [1,13]:drum.append(('gold',x,13,3,x+2,15,13))
 drum.append(('iron',1,0,1,15,1,15))
 drum.append(('black',1,15,1,15,16,15))
 drum.append(('gold',4.5,-.375,4.5,11.5,0,11.5))
 drum.append(('iron',6,-1,6,10,-.375,10))
def block():
 drum.clear()
 winch()
 elements=[]
 for key,x,y,z,u,v,w in drum:
  faces={}
  for name in ['up','down','west','east','north','south']:
   width,height=(u-x,w-z) if name in ('up','down') else (w-z if name in ('west','east') else u-x,v-y)
   faces[name]={'texture':'#'+key,'uv':[0,0,width,height]}
  elements.append({'from':[x,y,z],'to':[u,v,w],'faces':faces})
 def write(path,data):(assets/(path+'.json')).write_text(json.dumps(data,indent=2)+'\n')
 # The placed model supplies the frame. The drive renderer owns the rotating cable.
 frame=[face for face,(_,x,y,z,X,Y,Z) in zip(elements,drum)
        if not (z>=3 and Z<=13 and y>=2 and Y<=14)]
 # The collision frame includes the axle. WinchShape supplies the rounded live drum.
 with (assets/'models/bell_winch.bin').open('wb') as f:
  f.write(struct.pack('>i',len(frame)+1))
  for element in frame:f.write(struct.pack('>6f',*element['from'],*element['to']))
  f.write(struct.pack('>6f',6,6,0,10,10,16))
 variants={}
 for dye in finishes:
  end=suffix(dye)
  textures={key:'bellwake:block/winch_'+key+end for key in ['iron','gold','black','brass']}
  textures['particle']=textures['black']
  model=dict(parent='bellwake:block/bell_winch',textures=textures) if end else dict(parent='minecraft:block/block',textures=textures,elements=frame)
  write('models/block/bell_winch'+end,model)
  for i,d in enumerate(['north','east','south','west']):
   variants[f'facing={d},finish={dye}']=dict(model='bellwake:block/bell_winch'+end,y=i*90)
 write('models/item/bell_winch',dict(parent='bellwake:block/bell_winch',elements=elements))
 write('blockstates/bell_winch',dict(variants=variants))
if __name__=='__main__':block()
