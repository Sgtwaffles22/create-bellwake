"""Pixel materials and UV layout for the Bellwake door family."""
import struct, random, zlib

# shadow, base, raised edge, specular. Keep adjacent ramps in the same hue family.
RAMPS = {
    0: '172437 344b61 56728b 91aabb',   # petrol-blue enamel
    2: '0e131c 212831 3c4651 626b71',   # blackened iron
    3: '5c3826 b37a3b e2ad58 ffe3a0',   # brass
    4: '5e2521 a63d28 d56539 f3a65a',   # red oxide
    5: '1b2430 434f5a 71828a a3b1ab',   # steel
    6: '8a451e df922c f6bf49 ffe39a',   # safety ochre
    7: '633633 b29275 ffeacb ffffff',   # tintable lamp
    8: '080e17 151b23 232e3a 425262',   # gasket
    12:'442719 83532d c08843 f8c46d',   # pinion teeth
    14:'2d3846 778894 acc2ca dee6dc',   # polished piston
}
PALETTE={i:[tuple(bytes.fromhex(c)) for c in ramp.split()] for i,ramp in RAMPS.items()}
SIZE=512
DENSITY=32

def png(path,lines):
    def part(name,body):
        return struct.pack('>I',len(body))+name+body+struct.pack('>I',zlib.crc32(name+body))
    header=struct.pack('>IIBBBBB',len(lines[0]),len(lines),8,2,0,0,0)
    data=b''.join(b'\0'+b''.join(map(bytes,row)) for row in lines)
    path.write_bytes(b'\x89PNG\r\n\x1a\n'+part(b'IHDR',header)+part(b'IDAT',zlib.compress(data,9))+part(b'IEND',b''))

def blend(a,b,amt):
    return tuple(round(x+(y-x)*amt) for x,y in zip(a,b))

def tile(m,w,h,style,variant):
    rng=random.Random((((m*256+w)*256+h)*16+variant)*16+style)
    shadow,base,light,shine=PALETTE[m]
    horizontal=w>=h
    length,span=max(w,h),min(w,h)
    img=[[base]*w for _ in range(h)]
    def dot(x,y,c):
        if 0<=x<w and 0<=y<h:img[y][x]=c
    # Keep highlights blocky. Restrict tarnish and paint loss to exposed corners.
    grain=[rng.randrange(-2,3) for _ in range(length//4+1)]
    for y in range(h):
        for x in range(w):
            u,v=(x,y) if horizontal else (y,x)
            edge=min(u,length-1-u,v,span-1-v)
            f=(v+.5)/span
            ridge=grain[u//4]+rng.choice([-1,0,0,0,1])
            if m in (3,4,5,6,12,14):
                # Dark oil line below a brushed metal lip.
                stops=(1,2,3,2,1,1,0,1) if m==14 else (2,2,1,1,1,1,0,1)
                c=PALETTE[m][stops[int(f*8)]]
                if m==14 and span==6:c=PALETTE[m][(1,3,2,1,0,1)[v]]
                if m==3 and span>=4 and (u+v//2+variant*5)%21 in (0,1,2):
                    c=blend(c,shine,.30)
                if m in (4,6):c=blend(c,base,.48)
                if span<=2:c=(light if v==0 else base) if m!=5 else (base if v==0 else shadow)
            else:
                c=blend(base,shadow,.32 if f>.8 else .11)
                if m==0:
                    c=blend(base,light,.12 if f<.38 else .03)
                    if (u//4+v//3+variant)%6==0:c=blend(c,light,.09)
            if span>=3 and style!=3:
                if x==0 or y==0:c=light if m!=14 else base
                if x==w-1 or y==h-1:c=shadow
                if edge==1 and span>=7 and m in (0,2,8):
                    c=blend(base,shadow,.56)
                if edge==0 and rng.randrange(9)==0:c=blend(c,base,.48)
            if span<=4 and length<=5:
                c=light if v==0 or u==0 else base
                if u==length-1 or v==span-1:c=shadow
                if u==0 and v==0:c=shine
                if m==12:c=blend(c,base,.6)
            if m==7:
                # Multiply by the live red, orange or pale-gold state color.
                c=[(160,)*3,(255,)*3,(237,)*3,(201,)*3,(122,)*3][int(f*5)]
                if u in (0,length-1):c=(96,)*3
                ridge=0
            if style==3 and m==0:
                # One enamel field across the strips forming the circular vault and the glass reveals.
                c=base
                ridge=rng.randrange(-1,2)
            if m==8 and style==3:
                c=blend(base,shadow,.28)
            dot(x,y,tuple(max(0,min(255,k+ridge*(2 if m in (2,8) else 3))) for k in c))
    def along(u,v,c):
        if horizontal:dot(u,v,c)
        else:dot(v,u,c)
    if m in (0,2,3,4,5,6) and span>=3 and length>=6 and style!=3:
        for i in range(max(1,length//8)):
            u=rng.randrange(1,length-1)
            v=rng.choice([0,span-1,1])
            chip=blend(light,shine,.48)
            if v==span-1:chip=blend(shadow,base,.42)
            along(u,v,chip)
            if u<length-2 and i%2==0:along(u+1,v,chip)
        if span>=5 and m in (0,2,4,6):
            for i in range((w*h+63)//132):
                u=rng.randrange(2,length-1)
                v=rng.choice((1,2,span-2))
                along(u,v,shadow)
                along(u-1,v,blend(shadow,base,.26))
                along(u,v-1,PALETTE[5][2] if i%3 else (143,87,51))
        if m==3 and length>8 and span>=5:
            along(1,span-2,(106,91,57))
            along(2,span-2,(75,82,60))
    if m in (0,2,5) and span>=13 and style!=3:
        for x in (3,w-4):
            for y in (3,h-4):
                dot(x,y,shine);dot(x+1,y,light)
                dot(x,y+1,base);dot(x+1,y+1,shadow)
                dot(x,y+2,shadow);dot(x-1,y+1,shadow)
    if style==6:  # Joined brass pinion segments need a continuous band.
        for y in range(h):
            for x in range(w):dot(x,y,light if y==0 else shadow if y==h-1 else base)
    if style==1: # black piston sleeve with parallel oil grooves
        for x in range(3,w-2,3):
            for y in range(2,h-2):
                dot(x,y,shadow);dot(x+1,y,light)
    if style==2: # individual slotted bolt heads
        dot(w//2,h//2,shadow)
        dot(w//2-1,h//2+1,shadow)
    if style in (4,5): # cast identification plate, centered on the two exposed top panels
        for x in range(7,w-7):
            for y in range(13,22):
                dot(x,y,PALETTE[2][0 if y in (13,21) else 1])
        for x in (8,w-9):dot(x,17,PALETTE[3][2])
        glyphs=['010 110 010 010 111','111 101 111 101 111','111 101 101 101 111','111 101 101 101 111']
        if style==5:
            glyphs=['000000111000000 111110010011111 001100111001100 000001010100000 000000111000000']
        for i,glyph in enumerate(glyphs):
            for j,row in enumerate(glyph.split()):
                for k,bit in enumerate(row):
                    if bit=='1':dot(w//2-7+4*i+k,15+j,(219,195,139))
    return img

def generate(assets,boxes,name):
    # Opposing sides share a UV rectangle. A one-pixel gutter stops bleeding
    # between adjacent materials when the moving leaves are clipped.
    slots=[]
    cargo=name=='cargo_gate'
    for idx,(g,m,x,y,z,w,h,d,angle) in enumerate(boxes):
        # All four doors use the same castings, enamel and oxide finish.
        if not cargo:m={1:0,11:4}.get(m,m)
        for axis,(du,dv) in enumerate(((w,h),(d,h),(w,d))):
            width,height=max(1,round(du*DENSITY)),max(1,round(dv*DENSITY))
            style=0
            if m in (9,10):
                slots.append((m,1,1,0,0))
                continue
            if not cargo:
                if m==0 or (name=='hadal_vault' and g==7 and m==2):style=3
                if m==3 and angle!=0:style=6
            elif axis==0:
                if g in (5,6) and m==3 and w>.1:style=6
                if m==2 and w==.66 and h==.247:style=1
                if m==2 and w==.093:style=2
                if g in (13,14) and m in (8,5):style=3
                if m==0 and 3.9<y<4.1 and abs(x)<.9:style=4 if x<0 else 5
            variant=idx%4 if style!=3 and axis==0 and m in (0,2,3,4,6) and min(width,height)>3 else 0
            slots.append((m,width,height,style,variant))
    positions={}
    image=[[(22,26,34)]*SIZE for _ in range(SIZE)]
    left=top=row=0
    for key in sorted(set(slots),key=lambda k:(-k[2],-k[1],k)):
        m,w,h,style,variant=key
        if left+w+2>SIZE:top+=row;left=row=0
        assert top+h+2<=SIZE, name+' atlas overflow'
        pixels=[[(255,255,255)]] if m in (9,10) else tile(*key)
        for yy in range(-1,h+1):
            line=pixels[max(0,min(yy,h-1))]
            image[top+yy+1][left:left+w+2]=[line[0]]+line+[line[-1]]
        positions[key]=(left+1,top+1,w,h)
        row=max(row,h+2);left+=w+2
    png(assets/('textures/entity/'+name+'.png'),image)
    with (assets/('models/'+name+'.uv')).open('wb') as f:
        f.write(struct.pack('>HH',SIZE,len(boxes)))
        for key in slots:f.write(struct.pack('>4H',*positions[key]))
    print(name+' atlas',len(positions),'tiles',top+row,'rows')
    if not cargo:return
    for key,m in [('navy',0),('black',2),('brass',3),('red',4),('steel',5),('ochre',6)]:
        png(assets/('textures/block/cargo_'+key+'.png'),tile(m,32,32,0,0))
