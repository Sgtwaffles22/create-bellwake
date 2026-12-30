"""Generate the two pressure plate sprites with Pillow from source/."""
from pathlib import Path
from PIL import Image, ImageDraw
for deep,name in enumerate(['reinforced_plate','abyssal_plate']):
    im=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(im)
    metal=['#26323d','#455563','#73838a','#9caeb2','#cddbd6','#fff6d3']
    if deep: metal=['#101627','#172e42','#13505d','#26747b','#50b0a7','#a7ffde']
    brass=['#361e20','#6d371c','#af6229','#da923a','#f5c767','#fff2b5']
    ink='#120f1a'
    def xy(u,v,h=0):return round(15.5+u-v),round(2+(u+v)*.59)+h
    def bar(x,y,X,Y,h,col):
        d.polygon([xy(u,v,h) for u,v in [(x,y),(X,y),(X,Y),(x,Y)]],col)
    for h,pal in [(7,metal),(5,brass),(3,metal),(1,metal)]:
        for offset in (2,1,0):
            bar(0,0,14,14,h+offset,ink if offset==2 else pal[1])
            if offset==2:continue
            for j,c in enumerate((2,1,3,2,4,3,2)):
                bar(j*2,13,j*2+2,14,h+offset,pal[c-offset])
                bar(13,j*2,14,j*2+2,h+offset,pal[max(0,c-1-offset)])
    bar(0,0,14,14,0,ink)
    bar(1,1,13,13,0,metal[4])
    bar(2,2,13,13,0,metal[2])
    bar(2,2,12,12,0,metal[3])
    for i in (3,4,9):
        bar(i,2,i+1,12,0,metal[4])
    for i in (2,10):
        bar(i-1,0,i+2,14,0,brass[0])
        bar(i,0,i+2,14,0,brass[3])
        bar(i,0,i+1,14,0,brass[4])
        for j in (2,12):
            x,y=xy(i+1,j)
            d.rectangle((x-1,y-1,x+1,y+1),brass[1])
            d.point((x,y-1),brass[5]);d.point((x,y),brass[4])
    for i in range(1+deep):
        for h in [1,0]:
            d.line([(12,8+i*4+h-2*deep),(15,10+i*4+h-2*deep),(19,8+i*4+h-2*deep)],ink if h else (metal[5] if deep else brass[5]),2)
    im.save(Path('res/assets/bellwake/textures/item')/(name+'.png'))
