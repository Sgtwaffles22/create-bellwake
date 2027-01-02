"""Test the full-block shell with neighboring wall faces culled, on disk or in a built JAR."""
from pathlib import Path
import json
import sys
from zipfile import ZipFile

base = Path(__file__).resolve().parents[1] / 'res'
archive = ZipFile(sys.argv[1]) if len(sys.argv)>1 else None

def asset(name):
    path = 'assets/bellwake/' + name + '.json'
    return json.loads(archive.read(path) if archive else (base/path).read_bytes())

def boundary(parts, side, axis, plane):
    # Partition the plane at every quad edge. Each cell has constant coverage.
    u,v = [a for a in range(3) if a != axis]
    rects = []
    for part in parts:
        if side not in part['faces'] or part['to' if plane else 'from'][axis] != plane:
            continue
        assert part['faces'][side].get('cullface') == side
        rects.append((part['from'][u],part['to'][u],part['from'][v],part['to'][v]))
    def samples(i):
        edges = sorted({0, .25, 15.75, 16} | {r[k] for r in rects for k in (i,i+1)})
        return [(x+y)/2 for x,y in zip(edges,edges[1:])]
    for x in samples(0):
        for y in samples(2):
            count = sum(a<x<b and c<y<d for a,b,c,d in rects)
            # The lens and controls are recessed inside a closed lip.
            if side=='north' and min(x,y,16-x,16-y)>.25:
                assert count <= 1
            else:
                assert count==1, (side,x,y,'face count',count)

def check(block, suffix='', properties=''):
    variants=asset('blockstates/'+block)['variants']
    name='block/'+block+suffix
    for turn,direction in enumerate(('north','east','south','west')):
        entry=variants[f'facing={direction}'+properties]
        assert entry['model']=='bellwake:'+name and entry.get('y',0)==90*turn
    parts=asset('models/'+name)['elements']
    for axis,faces in enumerate([('west','east'),('down','up'),('north','south')]):
        for side,plane in zip(faces,(0,16)):
            boundary(parts,side,axis,plane)
    print('PASS flush rear, sealed front rim and four complete sides in all rotations, '+name)

check('industrial_floodlight',properties=',lit=false')
check('industrial_floodlight','_on',',lit=true')
check('docking_control_panel')
