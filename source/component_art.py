"""Generate the six industrial diving sprites. Run from source/ with Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw

path = Path('res/assets/bellwake/textures/item')
ink, navy, slate, steel, light = '#120f1b', '#203041', '#475364', '#8699a1', '#dae8cf'
brown, copper, brass, gold, glint = '#50271c', '#995126', '#d38133', '#f7c663', '#fff5be'
deep, ocean, aqua, ice = '#103343', '#1a686e', '#44bdac', '#bcffdd'

def start():
    global img, d
    img = Image.new('RGBA', (32, 32))
    d = ImageDraw.Draw(img)

def finish(name):
    img.save(path / (name + '.png'))

def box(x, y, w, h, fill, outline=None, r=0):
    d.rounded_rectangle((x, y, x+w-1, y+h-1), r, fill=fill, outline=outline)

def ring(x, y, r, color, edge=None):
    d.ellipse((x-r,y-r,x+r,y+r), color, edge)

def bolt(x,y):
    box(x-1,y-1,3,3,ink)
    d.point((x,y),gold)
    d.point((x,y-1),glint)

def lens(x,y,r):
    ring(x,y,r,deep,ink)
    ring(x,y-1,r-2,ocean)
    ring(x-1,y-2,r-4,aqua)
    d.line((x-r+3,y+1,x-1,y-r+3),ice,2)
    d.line((x-2,y+r-3,x+r-3,y-2),aqua)
    d.point((x+2,y-r+4),glint)

start()
for x,y in [(12,18),(18,13)]:
    ring(x,y,11,navy,ink)
    ring(x,y-1,10,brass,brown)
    ring(x,y-2,9,gold,copper)
    lens(x,y-2,8)
    for sx in (-1,1):
        for sy in (-1,1):
            d.point((x+sx*7,y-2+sy*6),glint)
finish('pressure_glass')

start()
for y in [19,16,13]:
    d.ellipse((1,y-9,30,y+10),navy,ink)
    d.ellipse((2,y-9,29,y+8),slate,steel)
    d.ellipse((4,y-8,27,y+7),navy)
for x in [4,13,23]:
    box(x,19 if x!=13 else 22,5,7,brass,brown)
    box(x+1,20 if x!=13 else 23,1,5,gold)
d.ellipse((7,7,24,19),ink)
d.ellipse((8,8,23,18),copper)
d.ellipse((9,10,22,17),(0,0,0,0))
for x,y in [(5,13),(15,6),(26,13),(15,20)]:
    bolt(x,y)
finish('reinforced_seal')

start()
box(9,2,14,27,navy,ink,2)
for y in (3,6,22,25):
    box(10,y,12,2,steel)
for x in [1,26]:
    box(x,11,5,11,brass,ink,1)
    box(x+1,12,2,6,gold)
box(7,26,18,5,copper,ink,1)
box(9,27,14,1,gold)
ring(15,15,12,copper,ink)
ring(15,14,11,brass,brown)
ring(15,14,10,gold)
ring(15,14,8,brown,ink)
ring(15,14,7,'#f3982d')
ring(15,13,6,'#ffd453')
ring(14,12,5,'#fffab8')
ring(13,11,3,'#ffffef')
for x,y in [(8,7),(22,7),(8,21),(22,21)]:
    bolt(x,y)
finish('helmet_lamp')

def frame(assembled):
    start()
    for y in (7,21):
        box(1,y,30,6,slate,ink,1)
        box(3,y+1,26,1,steel)
    for x in (3,19):
        box(x+2,2,6,6,copper,ink)
        box(x+1,2,8,3,gold,ink)
        box(x,5,10,24,brass if assembled else slate,ink,3)
        box(x+2,7,6,19,'#c04a20' if assembled else steel)
        box(x+2,7,2,18,'#ff9734' if assembled else light)
        for y in [8,22]:
            box(x-1,y,12,4,copper,ink)
            box(x,y+1,9,1,gold)
        box(x,26,10,4,navy,ink,1)
        box(x+2,27,6,1,steel)
    if assembled:
        box(10,10,12,14,brown,ink,2)
        box(11,11,10,11,brass)
        ring(15,15,5,deep,ink)
        ring(15,15,4,ocean,gold)
        d.line((15,16,17,13),glint,2)
        box(13,21,6,4,slate,ink)
        box(14,22,3,1,aqua)
    else:
        for y in (8,22):
            bolt(15,y)
    finish('incomplete_emergency_ascent' if assembled else 'twin_tank_frame')

frame(False)
frame(True)
start()
ring(16,15,13,copper,ink)
ring(16,14,12,brass,brown)
ring(15,13,10,gold)
box(6,6,20,17,slate,brown,5)
box(7,8,18,14,navy,ink,4)
for x in (2,25):
    box(x,11,5,11,copper,ink,1)
    box(x+1,12,2,6,gold)
    bolt(x+2,18)
for y in (11,16):
    box(9,y,13,2,slate)
for x in (11,18):
    box(x,9,2,11,steel)
box(4,22,24,8,copper,ink,2)
box(5,23,22,2,gold)
for x in (8,15,23):
    bolt(x,26)
box(11,1,10,6,brown,ink,2)
box(13,2,6,3,navy,steel)
finish('incomplete_breaker_helmet')
