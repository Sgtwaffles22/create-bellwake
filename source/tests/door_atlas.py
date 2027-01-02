import struct

def check_atlas(base, name, parts):
    # Face pairs appear in the same Z, X, Y order as BulkheadRenderer.SIDES.
    uv = (base/(name+'.uv')).read_bytes()
    atlas = (base.parent/'textures/entity'/(name+'.png')).read_bytes()
    size, count = struct.unpack('>HH',uv[:4])
    assert struct.unpack('>II',atlas[16:24]) == (size,size)
    rects = list(struct.iter_unpack('>4H',uv[4:]))
    assert count == len(parts) and len(rects) == 3*count
    for i,(_,material,_,_,_,w,h,d,_) in enumerate(parts):
        for side,(a,b) in enumerate(((w,h),(d,h),(w,d))):
            x,y,sw,sh = rects[3*i+side]
            assert 0 < x and x+sw < size and 0 < y and y+sh < size
            if material in (9,10):
                assert (sw,sh) == (1,1)
                continue
            assert abs(sw-max(1,32*a)) <= .50001 and abs(sh-max(1,32*b)) <= .50001
    # Each unique tile owns its entire one-pixel border.
    used=set()
    for x,y,w,h in set(rects):
        pad={(x+i,y+j) for i in range(-1,w+1) for j in range(-1,h+1)}
        assert not used.intersection(pad)
        used.update(pad)
    print(f'PASS {name} • {len(rects)} UV rectangles, {len(set(rects))} padded tiles, 32 pixels per block')
