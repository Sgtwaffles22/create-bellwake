"""Bellwake drive meshes. Dimensions in 16ths of a block, +Z faces the viewer."""
from pathlib import Path
from math import sin,cos,pi,tau,sqrt
import struct

# Material indices match BulkheadRenderer. Use the winch's dyed set in the drum.
black,brass,iron,gold,lit=2,3,5,6,7
def build():
    parts=[]
    def box(m,x,y,z,w,h,d,a=0):
        assert min(w,h,d)>0
        parts.append((0,m,x/16,y/16,z/16,w/16,h/16,d/16,a))
    def save(name):
        parts.sort(key=lambda p:p[1])
        data=struct.pack('>I',len(parts))+b''.join(struct.pack('>BB7f',*p) for p in parts)
        (Path(__file__).parent/'res/assets/bellwake/models'/('drive_'+name+'.bin')).write_bytes(data)
        parts.clear()
    def radial(m,r,z,w,h,d,a):
        box(m,-r*sin(a),r*cos(a),z,w,h,d,a)
    def disk(m,r,z,d,rows):
        # Parallel chords keep the end faces coplanar without intersecting.
        step=r*2/rows
        for i in range(rows):
            y=(i+.5)*step-r
            box(m,0,y,z,2*sqrt(r*r-y*y),step,d)
    for side in (-1,1):
        disk(brass,6,side*4.25,.48,9)
        for j in range(6):
            radial(gold if j else black,5.53,side*4.25,1.32,1.13,.54,j*tau/6)
    # Faceted cable barrel with seven recessed grooves and a brass winding mark.
    for i in range(8):
        disk(iron,5,i-3.5,.87,7)
        radial(gold,5,i-3.5,.94,.36,.78,i*.23)
    box(black,0,0,0,6.9,6.9,8.06)
    save('drum')
    # A square drive dog with one brass key, recessed in the corner/port housing.
    box(black,0,0,0,4.1,4.1,.08)
    box(brass,0,0,.055,3.45,3.45,.06)
    box(iron,0,0,.091,1.92,1.92,.03)
    box(black,0,0,.114,1.44,.48,.024)
    box(gold,0,1.32,.10,1.1,.53,.055)
    save('dog')
    # Open hollow bearing around a standard 4 px Create shaft.
    for i in range(8):
        radial(gold if i==0 else brass,3.12,0,2.42,.5,.66,i*pi/4)
    save('race')
    # Witness marks on the two pressure rings sit outside the readiness lamps.
    for i in range(3):
        radial(gold if i==0 else brass,5.41,-.16,2.15,.72,.46,i*tau/3)
    save('collar')
    # Slim spindle insert inside the existing lock housing.
    box(black,0,0,0,2,2,.12)
    box(brass,0,0,.095,1.72,1.72,.09)
    box(iron,0,0,.165,.51,1.33,.058)
    box(gold,.55,0,.17,.41,.52,.06)
    save('spindle')
    # Sweep stays inside the sonar bezel and behind the live contact.
    box(lit,0,2.37,0,.29,3.64,.045)
    box(lit,0,4.21,0,.61,.41,.055)
    save('sweep')
if __name__=='__main__':build()
