from pathlib import Path
import numpy as np, json, struct
from PIL import Image
assets=Path('res/assets/bellwake')
with (assets/'models/diving_bell.bin').open('rb') as b:
 count,=struct.unpack('>i',b.read(4))
 err=0
 tested=0
 for i in range(count):
  g,flags,*data=struct.unpack('>BB23f',b.read(94))
  if g==2:continue
  points=np.array(data[3:15]).reshape(-1,3)
  uv=np.array(data[15:]).reshape(-1,2)
  assert np.min(uv)>0 and np.max(uv)<1
  d=np.linalg.norm(points[:,None]-points,axis=2)
  t=np.linalg.norm(uv[:,None]-uv,axis=2)
  err=max(err,abs(t*512-d*32).max())
  tested+=1
 assert err<.0001,err
 assert b.read()==b''
 print('UV PASS',tested,'panels at 32 px/block. Maximum error',round(float(err),6),'px')
winch=json.loads((assets/'models/block/bell_winch.json').read_text())
for cube in winch['elements']:
 x,y,z=np.subtract(cube['to'],cube['from'])
 for k,f in cube['faces'].items():
  w,h=(x,z) if k in ('up','down') else (z if k in ('east','west') else x,y)
  assert np.allclose([w,h],f['uv'][2:])
print('UV PASS',len(winch['elements'])*6,'winch faces at 32 px/block')
textures=[p for p in (assets/'textures/entity').glob('diving_bell*.png') if not p.stem.endswith(('_n','_s'))]
assert len(textures)==9
for p in textures:
 im=Image.open(p);assert im.size==(512,512);im.verify()
print('UV PASS nine 512 x 512 atlases')
