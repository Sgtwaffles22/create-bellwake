"""Check dock assets including the telescopic mesh and all blockstate targets."""
from pathlib import Path
import json,struct
assets=Path('res/assets/bellwake')
keys='industrial_catwalk catwalk_railing catwalk_stairs catwalk_ladder girder_corner telescopic_crane_boom'.split()
visited=set()
def model(ref):
    if ref in visited or ref.startswith('minecraft:'):return
    visited.add(ref)
    assert ref.startswith('bellwake:')
    data=json.loads((assets/'models'/(ref.split(':')[1]+'.json')).read_text())
    if 'parent' in data:model(data['parent'])
    textures=data.get('textures',{})
    for tex in textures.values():
        if tex.startswith('bellwake:'):assert (assets/'textures'/(tex[9:]+'.png')).exists(),tex
    for element in data.get('elements',[]):
        assert all(a<b for a,b in zip(element['from'],element['to'])),element
        for f in element['faces'].values():
            if f['texture'].startswith('#'):assert f['texture'][1:] in textures,f
for name in keys:
    model('bellwake:item/'+name)
    data=json.loads((assets/'blockstates'/(name+'.json')).read_text())
    if 'multipart' in data:
        assert len(data['multipart'])==5
        for rule in data['multipart']:model(rule['apply']['model'])
    else:
        for rule in data['variants'].values():model(rule['model'])
        if name=='catwalk_stairs':assert len(data['variants'])==40
    for path in ['recipe','loot_table/blocks']:
        assert 'bellwake:'+name in (Path('res/data/bellwake')/path/(name+'.json')).read_text()
print('PASS all six yard blockstates,',len(visited),'models, textures, recipes and drops')
raw=(assets/'models/telescopic_arm.bin').read_bytes()
parts=list(struct.iter_unpack('>BB7f',raw[4:]))
assert len(parts)==int.from_bytes(raw[:4],'big')
assert sorted(p[0] for p in parts)==[p[0] for p in parts]
assert all(abs(p[4])+p[7]/2<=(.5 if p[2]==0 else .43) and p[3]+p[6]/2<=1.75 for p in parts)
for step in range(81):
    extension=step/20
    amber=[p[2]+p[0]*extension/2 for p in parts if p[1]==7]
    assert amber==[4+extension]
    spans=[]
    for stage in range(3):
        rails=[(p[2]-p[5]/2,p[2]+p[5]/2) for p in parts if p[0]==stage and p[5]>2 and p[8]==0]
        assert len(rails)==4
        spans.append([x+stage*extension/2 for x in rails[0]])
    for a,b in zip(spans,spans[1:]):assert a[1]-b[0]>.5
print('PASS telescopic sheave position and rail overlap at 81 extension settings')
