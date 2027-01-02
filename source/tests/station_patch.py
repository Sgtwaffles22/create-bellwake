"""Compare Bellwake structure block states by coordinate, allowing palette reordering."""
import gzip
import io
import struct
from collections import Counter
from pathlib import Path
from zipfile import ZipFile

def nbt(raw):
    src=io.BytesIO(gzip.decompress(raw))
    def read(fmt):
        return struct.unpack('>'+fmt,src.read(struct.calcsize('>'+fmt)))[0]
    def string():
        return src.read(read('H')).decode('utf-8','replace')
    def tag(kind):
        if 0 < kind < 7:
            return read(' bhiqfd'[kind])
        if kind==8:
            return string()
        if kind==9:
            element=read('b')
            return [tag(element) for i in range(read('i'))]
        if kind==10:
            obj={}
            while t:=read('b'):
                key=string()
                obj[key]=tag(t)
            return obj
        return src.read(read('i')*{7:1,11:4,12:8}[kind])
    assert read('b')==10
    string()
    data=tag(10)
    assert not src.read()
    return data

def read_blocks(data):
    blocks={}
    palette=data['palette']
    for b in data['blocks']:
        pos=tuple(b['pos'])
        blocks[pos]=(palette[b['state']],b.get('nbt'))
    return blocks

def name(b):
    return b[0]['Name'].partition(':')[2] if b else '-'

def compare(previous,current):
    with ZipFile(previous) as before, ZipFile(current) as after:
        names={n for n in before.namelist() if n.endswith('.nbt')}
        assert names=={n for n in after.namelist() if n.endswith('.nbt')}
        changed=[]
        removed=Counter()
        kept=Counter()
        trap=[]
        towards={'north':(0,0,1),'south':(0,0,-1),'east':(-1,0,0),'west':(1,0,0),'up':(0,-1,0),'down':(0,1,0)}
        assert not any('recovery_winch' in n or 'RecoveryWinch' in n for n in after.namelist())
        assert len(names)==149
        assert not any(n.startswith(('visual/', 'suitcheckmod/')) for n in after.namelist())
        for n in after.namelist():
            if n.endswith(('.json','.nbt')):
                raw=after.read(n)
                if n.endswith('.nbt'):raw=gzip.decompress(raw)
                assert b'recovery_winch' not in raw and b'Recovery Winch' not in raw,n

        for filename in sorted(names):
            a,b=before.read(filename),after.read(filename)
            if gzip.decompress(a)==gzip.decompress(b):continue
            changed.append(filename)
            old,new=nbt(a),nbt(b)
            l,r=read_blocks(old),read_blocks(new)
            delta=Counter((name(l.get(pos)),name(r.get(pos))) for pos in l.keys()|r.keys() if l.get(pos)!=r.get(pos))
            print(Path(filename).stem,dict(delta))
            if not filename.startswith('data/'):continue
            assert old['size']==new['size']
            assert l.keys()==r.keys()
            for pos,(state,tag) in l.items():
                old_name=name(l[pos]);new_name=name(r[pos])
                if old_name=='hand_crank':
                    behind=tuple(a+b for a,b in zip(pos,towards[state['Properties']['facing']]))
                    target=name(l.get(behind))
                    if target in ('emergency_shutter','black_box_reader','hydrophone','bilge_pump'):
                        assert new_name in ('water','air')
                        removed[target]+=1
                    else:
                        assert l[pos]==r[pos]
                        kept[target]+=1
                elif old_name=='hadal_vault' and Path(filename).stem=='trench_station':
                    assert new_name=='cargo_gate' and state['Properties']==r[pos][0]['Properties']
                    trap.append(pos)
                elif l[pos]!=r[pos]:
                    assert old_name==new_name and old_name in ('barrel','lectern') and state==r[pos][0]
        print('Removed',dict(removed),'retained',dict(kept),'gate',trap)
        assert removed=={'emergency_shutter':42,'black_box_reader':5,'hydrophone':3,'bilge_pump':6}
        assert kept=={'reserve_flywheel':5,'mechanical_press':3,'gearbox':1}
        assert len(trap)==1
        assert len(changed)==14

        print("Compared", len(names),"templates,",len(changed),"data changes")

if __name__=='__main__':
    import argparse
    parser=argparse.ArgumentParser(description="Check the 13.16.Beta to 13.16.Beta.1 station and freight changes.")
    parser.add_argument("previous",type=Path,help="Original 13.16.Beta JAR")
    parser.add_argument("current",type=Path,help="New 13.16.Beta.1 JAR")
    args=parser.parse_args()
    compare(args.previous,args.current)
