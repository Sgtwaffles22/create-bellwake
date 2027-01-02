"""Validate rotating parts and their clearances throughout a turn."""
import json,struct,math
from pathlib import Path
assets=Path(__file__).resolve().parents[1]/'res/assets/bellwake'
models=assets/'models'
def elements(path):
    return json.loads((models/(path+'.json')).read_text())['elements']
def key(box):
    return tuple(box['from']+box['to'])
frame=elements('block/bell_winch')
inventory=elements('item/bell_winch')
bounds=(models/'bell_winch.bin').read_bytes()
assert all(
    math.isclose(a,b,abs_tol=1e-5) for i,rect in enumerate(struct.iter_unpack('>6f',bounds[4:-24]))
    for a,b in zip(rect,key(frame[i])))
assert struct.unpack('>6f',bounds[-24:])==(6,6,0,10,10,16)
assert len(frame)==int.from_bytes(bounds[:4])-1
assert len(inventory)-len(frame)==20
assert all(c in inventory for c in frame)
for box in frame:
    x,y,z,X,Y,Z=key(box)
    assert Z<=3.45 or z>=12.55 or y>=15 or Y<=1 or min(abs(x-8),abs(X-8))>=5 and y>=13
print('PASS single drum, complete inventory model and separate frame and shaft hitboxes')
for name,limit in [('drum',6.99),('race',3.59),('dog',2.99),('collar',6),('sweep',4.5),('spindle',1.42)]:
    data=(models/('drive_'+name+'.bin')).read_bytes()
    boxes=list(struct.iter_unpack('>BB7f',data[4:]))
    assert len(boxes)==int.from_bytes(data[:4])>0
    for joint,m,x,y,z,w,h,d,a in boxes:
        assert not joint and m in (2,3,5,6,7)
        assert min(w,h,d)>0
        for u in (-w/2,w/2):
            for v in (-h/2,h/2):
                r=16*math.hypot(x+u*math.cos(a)-v*math.sin(a),y+u*math.sin(a)+v*math.cos(a))
                assert r<limit,(name,r)
        if name=='drum':assert 16*(abs(z)+d/2)<4.55
        if name=='race':assert 16*(math.hypot(x,y)-h/2)>math.sqrt(8)
        if name=='dog':assert 7.87+16*(z+d/2)<8
        if name=='collar':assert 7.88+16*(z+d/2)<8
        if name=='sweep':assert 7.68<7.75-8*d<7.75+8*d<7.86
    print('PASS drive',name,'rotational clearance')
