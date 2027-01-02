"""Sounding Station. The three aft ribs socket into rock, the wet well faces down."""
from station import joins
from station_logs import lectern
from outpost import diving_house,b, template, Path, put, line, locker, iron, brass, cream, green, rust, wood
glass='light_blue_stained_glass'
def build():
    b.clear()
    # Clipped pressure shell. Spell out air in every dry cell, including the roof crown.
    span={x:min(5,3+x-3,3+18-x) for x in range(3,19)}
    for x,s in span.items():
        for z in range(-s,s+1):
            end=x in (3,18)
            frame=x in (5,9,13,16)
            wall=end or abs(z)==s
            cap=5+(abs(z)<=s-2 and not end)
            for y in range(cap+1):
                mat='air'
                if y==0:mat=iron if wall else wood if x<11 else 'polished_deepslate'
                elif y==cap:mat=iron if frame or wall else green
                elif wall:
                    mat=cream if y==4 else green if y==1 else glass
                    if frame or end and abs(z) in (1,3) or x<6:mat=brass if y in (1,4) else iron
                    if x==18 and abs(z)<=2:mat=[green,glass,glass,cream][y-1]
                elif y==5:mat=iron if frame else 'air'
                put(x,y,z,mat)
    # Seal the step between the raised crown and the eaves.
    for x,s in span.items():
        for z in range(-s,s+1):
            if b[x,5,z][0]=='minecraft:air' and any((x+dx,6,z+dz) not in b for dx,dz in ((1,0),(-1,0),(0,1),(0,-1))):
                put(x,5,z,cream)
    for z in (-4,4):
        line(0,-5,z,2,3,z,'deepslate_bricks')
        line(0,2,z,5,2,z,iron)
        line(1,-1,z,16,-1,z,iron)
        line(1,-5,z,6,-5,z,iron)
        for i in range(5):put(6+i,-6+i,z,'bellwake:crane_girder',facing='east',waterlogged='true')
        for x in (5,9,13,16):
            put(x,-1,z,brass)
            sign=z//4
            line(x,0,sign*6,x,5,sign*6,iron)
            for y in (0,4):put(x,y,sign*6,brass)
            put(x,3,sign*6,'sea_lantern')
            put(x,6,sign*5,green)
            line(x,6,min(sign*4,sign*3),x,6,max(sign*4,sign*3),iron)
            put(x,6,sign*3,brass)
        line(5,0,sign*6,16,0,sign*6,iron)
    for x in (5,9,13,16):
        line(x,7,-3,x,7,3,iron)
        for z in (-2,2):put(x,5,z,'sea_lantern')
    for x in (6,7,8,10,11,12,14,15):
        for z in (-1,0,1):put(x,6,z,glass)
    for z in (-2,2):
        line(5,7,z,16,7,z,'waxed_cut_copper')
        line(5,8,z,5,9,z,iron)
        put(5,10,z,'sea_lantern')
        put(5,11,z,'waxed_weathered_cut_copper_slab',waterlogged='true')
    interior={p for p,(key,_,_) in b.items() if key=="minecraft:air" and 1<=p[1]<=5}
    # Flush landing bed. Air comes from the surface winch.
    for x in range(7,10):
        for z in (-1,0,1):
            b.pop((x,7,z),None)
            put(x,6,z,'sea_lantern' if x!=8 and z else brass)
    put(8,6,0,'bellwake:docking_collar',facing='east',lit='false')
    put(8,0,0,brass)
    for x,z in ((7,0),(9,0),(8,-1),(8,1)):put(x,0,z,iron)
    # Moon pool with striped coaming, guide lights and an unobstructed swim path.
    for x in range(12,17):
        for z in range(-2,3):
            if x in (12,16) or abs(z)==2:
                put(x,0,z,brass if (x+z)%2 else iron)
                put(x,-1,z,'sea_lantern' if x in (12,16) and abs(z)==2 else green)
            else:line(x,-2,z,x,0,z,'water',level='0')
    # Double ribs with a broad central passage and an illuminated lintel.
    for z in (-4,-3,3,4):
        line(10,1,z,10,4,z,iron)
        put(10,2,z,green)
        put(10,4,z,brass)
    line(10,4,-2,10,4,2,iron)
    put(10,4,0,'sea_lantern')
    # Crank drives the press over a depot, leaving the center aisle free.
    put(7,1,-3,'create:depot')
    put(7,3,-3,'create:mechanical_press',facing='east')
    put(8,3,-3,'create:hand_crank',facing='east')
    for x in (6,8):put(x,1,-3,'create:andesite_casing')
    line(6,2,-3,6,3,-3,iron)
    put(6,3,-3,'create:gearbox',axis='y')
    for z,mat in enumerate(['barrel','smithing_table','blast_furnace','crafting_table','cartography_table','bookshelf','loom'],-3):
        put(4,1,z,mat,**({'facing':'east'} if mat=='blast_furnace' else {}))
    locker(4,1,-3,'engine_room')
    locker(4,1,3,'provisions')
    for x in (6,7,9):put(x,1,4,'bookshelf' if x==6 else wood)
    put(6,2,4,'potted_fern')
    put(7,2,4,'lantern')
    put(8,1,4,'lectern',lectern('sounding'),facing='north',has_book='true')
    for z in (-3,3):
        put(12,1,z,'barrel',facing='up')
        put(12,2,z,'lantern')
    # Dock operator's desk against the workshop side of the arch.
    put(10,1,2,'create:brass_casing')
    put(10,2,2,'bellwake:docking_control_panel',facing='west')
    # Full-block viewing bays. Keep the roof skylights and structural ribs.
    for (x,y,z),(block,_,_) in list(b.items()):
        if block=='minecraft:'+glass and y in (2,3):
            face='east' if x==18 else 'south' if z>0 else 'north'
            put(x,y,z,'bellwake:observation_window',facing=face)
    for z in (-3,3):
        put(18,2,z,'bellwake:industrial_floodlight',facing='east',lit='true',aim='1' if z<0 else '0')
    diving_house(8)
    from bilge import partition
    partition(10,interior)
    joins(b)
    # No direct side or roof connection from dry air to outside water.
    for (x,y,z),(name,_,_) in b.items():
        if name=='minecraft:air':
            for dx,dy,dz in ((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0)):
                assert (x+dx,y+dy,z+dz) in b,(x,y,z)
    return b
if __name__=='__main__':
    template(Path('res/data/bellwake/structure/shelf_outpost.nbt'),build(),[19,18,13],(0,6,6),
             suit_stand=(14,1,-3,'lineman'))
