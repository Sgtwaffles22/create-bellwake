"""Exercise the meshes, brace seams and blockstate variants in a resource build."""
from itertools import product
import json
import math
from pathlib import Path
import struct

assets=Path(__file__).resolve().parents[1]/'res/assets/bellwake'
def read(path):
    return json.loads((assets/f'{path}.json').read_text())

def elements(name):
    return read('models/block/'+name)['elements']

# Check full rotation analytically. Corners are the extrema of a rectangular
# spoke. Project them onto the plane perpendicular to the axle.
for name,part in [('reserve_flywheel','inertia'),('black_box_reader','reel')]:
    data=(assets/f'models/drive_{part}.bin').read_bytes()
    boxes=list(struct.iter_unpack('>BB7f',data[4:]))
    assert len(boxes)==int.from_bytes(data[:4])>0
    for joint,material,x,y,z,w,h,d,a in boxes:
        assert not joint and material in (1,2,3,5,6,7) and min(w,h,d)>0
        size=16*max(math.hypot(x+u*math.cos(a)-v*math.sin(a),y+u*math.sin(a)+v*math.cos(a))
                    for u,v in product((-w/2,w/2),(-h/2,h/2)))
        if part=='inertia':
            # The inside of the charge strip is .89 pixels from the outer wall.
            assert size < 8-.89 and 16*(abs(z)+d/2)<8
            if size>4:
                assert 16*(abs(z)+d/2)<8-2.92
        else:
            # Both spools clear the frame, one another and the black backing.
            assert size < min(3.24,4.76-1.48,10.69-7.35,14.52-10.69)
            assert 0 < .85-16*(z+d/2) < .85-16*(z-d/2) < 1.34
    variants=read('blockstates/'+name)['variants']
    assert len(variants)==8
    for variant,model in variants.items():
        assert model['model']=='bellwake:block/'+name+('_on' if 'lit=true' in variant else '')
    assert read('models/item/'+name)['parent']=='bellwake:block/'+name+'_item'
    frame=elements(name)
    parked=elements(name+'_item')
    assert len(parked)>len(frame)==len(elements(name+'_on')) and all(b in parked for b in frame)
    print(f'PASS {part} sweep and clearance, parked inventory model and all 8 shaft states')

# Raster at half-pixel precision to prove there are no holes or coplanar faces.
axes={'east':0,'west':0,'up':1,'down':1,'north':2,'south':2}
for prefix in ('ivory','iron','rusted','ochre','verdigris'):
    name=prefix+'_plating'
    variant=read('blockstates/'+name)['variants']
    assert variant['braced=false']['model']=='bellwake:block/'+name
    assert variant['braced=true']['model']=='bellwake:block/'+name+'_braced'
    cells={side:set() for side in axes}
    for tile in elements(name+'_braced'):
        assert len(tile['faces'])==1
        side,face=next(iter(tile['faces'].items()))
        assert face['cullface']==side and 'uv' not in face
        axis=axes[side]
        assert tile['from'][axis]==0 and tile['to'][axis]==16
        spans=[]
        for i in range(3):
            if i==axis:continue
            lo,hi=tile['from'][i]*2,tile['to'][i]*2
            assert int(lo)==lo and int(hi)==hi and 0<=lo<hi<=32
            spans.append(range(int(lo),int(hi)))
        points=set(product(*spans))
        assert not cells[side].intersection(points)
        cells[side].update(points)
    assert all(len(mask)==32*32 for mask in cells.values())
print('PASS five braced hull finishes, all 30 surfaces covered once at original UVs')

pieces=read('blockstates/observation_window')['multipart']
braces=[p for p in pieces if 'braced' in p['when']]
assert len(braces)==16
for index,direction in enumerate(('north','east','south','west')):
    for left,right in product((False,True),repeat=2):
        state=dict(facing=direction,braced='true',left=str(left).lower(),right=str(right).lower())
        matches=[p['apply'] for p in braces if p['when']==state]
        assert len(matches)==1 and matches[0]['y']==index*90
        model=matches[0]['model'].removeprefix('bellwake:block/')
        straps=[p for p in elements(model) if p['from'][1]==0 and p['to'][1]==16]
        assert len(straps)==4
        for s in straps:
            east=s['from'][0]>8
            inside=16-s['to'][0] if east else s['from'][0]
            assert math.isclose(inside,0 if (left if east else right) else 1.52)
            assert s['to'][0]<=3 or s['from'][0]>=13
print('PASS 16 reinforced window joins, matching inner and outer straps with clear centres')
