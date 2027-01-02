"""The swing crane uses a static geared base and a separate slewing truss."""
from crane import assets, write, template
from pathlib import Path
import math,struct,json
def arm():
    boxes=[]
    def part(material,x,y,z,w,h,d,a=0):
        boxes.append((0,material,x,y,z,w,h,d,a))
    # turntable, kingpin and thrust races
    for y,m,s,h in [(1,2,.91,.105),(1.09,3,.8,.08),(1.17,5,.88,.09),(1.35,2,.45,.34)]:
        part(m,0,y,0,s,h,s)
    for z in (-.28,.28):
        part(5,0,1.16,z,.27,.89,.12)
        for seg in range(4):
            x=seg+.5
            for y in (.52,1.45):
                part(0,x,y,z,1,.15,.145)
                part(3,x,y,z*1.24,.99,.045,.025)
            part(5,x,.985,z,1.34,.105,.09,math.atan(.93)*(-1)**seg)
        for x in range(5):
            part(2,x,.985,z,.095,.96,.11)
            for y in (.52,1.45):
                part(5,x,y,z,.22,.235,.18)
                part(3,x,y,z*1.38,.09,.09,.06)
        part(6,4,.95,z,.48,1.17,.12)
        part(2,4,.82,z*1.23,.32,.32,.08)
        part(3,4,.82,z*1.38,.17,.17,.05)
    for x in range(5):
        part(5,x,1.45,0,.155,.155,.56)
    part(2,2,1.24,0,4,.068,.068)
    part(2,4,.66,0,.092,1.28,.092)
    part(0,4,.21,0,.5,.34,.56)
    part(3,4,.07,0,.56,.085,.61)
    part(2,4,-.003,0,.2,.07,.2)
    part(7,4,1.585,0,.24,.15,.24)
    part(2,4,1.673,0,.29,.043,.29)
    return boxes
def build():
    boxes=arm()
    (assets/'models/swing_arm.bin').write_bytes(struct.pack('>i',len(boxes))+b''.join(struct.pack('>BB7f',*p) for p in boxes))
    (assets/'blockstates/swing_crane.json').write_bytes((assets/'blockstates/bell_winch.json').read_bytes())
    # Compact version of the truss and drum for the inventory.
    pieces=[]
    def cube(x,y,z,w,h,d,mat):
        pieces.append(dict(zip(('from','to'),([x,y,z],[x+w,y+h,z+d])),faces={f:{'texture':'#'+mat} for f in 'up down north south east west'.split()}))
    cube(1,0,4,7,7,8,'iron')
    for z in (3,11):
        cube(2,1,z,5,5,2,'brass')
        cube(3,2,z-.25,3,3,2.5,'dark')
    cube(3,7,6,3,7,4,'dark')
    for z in (5,10):
        for y in (9,13):cube(2,y,z,14,1,1,'iron')
        for x in (2,6,10,14):cube(x,9,z,1,5,1,'brass')
    cube(13,6,7,1,6,2,'dark')
    cube(12,5,6,3,2,4,'brass')
    write('models/item/swing_crane.json',dict(parent='minecraft:block/block',textures=dict(iron='bellwake:block/iron_plating',brass='bellwake:block/ochre_plating',dark='bellwake:block/winch_black',particle='#iron'),elements=pieces))
    blocks={(x,0,z):('minecraft:light_blue_concrete' if x>=8 else 'minecraft:smooth_stone',{},None) for x in range(13) for z in range(13)}
    for y in range(1,6):blocks[6,y,6]=('bellwake:iron_plating',{},None)
    for x in range(4,9):
        for z in range(5):blocks[x,2,z]=('minecraft:spruce_planks',{},None)
    blocks[6,6,6]=('bellwake:swing_crane',dict(facing='north',finish='black'),None)
    blocks[6,6,7]=('create:shaft',dict(axis='z'),None)
    blocks[6,6,8]=('create:creative_motor',dict(facing='north'),None)
    template(assets/'ponder/swing_crane.nbt',blocks,[13,8,13])
if __name__=='__main__': build()
