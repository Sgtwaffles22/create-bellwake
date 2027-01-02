"""Draw the bell console's static metalwork and dial faces on a 1:1 GUI pixel grid."""
from PIL import Image, ImageDraw
from math import pi, sin, cos
from random import Random

art=Image.new("RGBA",(512,256))
d=ImageDraw.Draw(art)
rng=Random(117)
def rect(x,y,w,h,c):
    d.rectangle((x,y,x+w-1,y+h-1),fill="#"+c)
def edge(x,y,w,h,n,c):
    for i in range(n):
        rect(x+n-i,y+i,w-2*(n-i),1,c)
        rect(x+n-i,y+h-i-1,w-2*(n-i),1,c)
    rect(x,y+n,w,h-2*n,c)
def plate(x,y,w,h,n,*layers):
    for i,c in enumerate(layers):
        edge(x+i,y+i,w-2*i,h-2*i,max(0,n-i),c)
def screw(x,y):
    plate(x-3,y-3,7,7,2,"110f11","805335","d49748")
    rect(x-2,y-1,1,2,"efbe68")
    rect(x-1,y-2,3,1,"ffdd91")
    rect(x-2,y,5,1,"39241c")
    rect(x-1,y+2,3,1,"51301b")
def brass(x,y,w,h):
    plate(x,y,w,h,3,"100e12","8d562c","ffdb87","e5aa54")
    rect(x+2,y+h-3,w-4,1,"985624")
    rect(x+3,y+h-4,w-6,1,"c3873b")
    rect(x+3,y+3,w-6,2,"f1bf69")
    for i in range(w*h//28):
        rect(rng.randrange(x+4,x+w-6),rng.randrange(y+4,y+h-4),rng.randrange(1,4),1,rng.choice(["ecb75b","dda04d"]))
# Riveted cast case, outer brass piping and dark enamel liner.
plate(0,0,304,220,8,"080b0d","917450","392a21","b18445","674423","181517","565658","30353a","11181e")
rect(9,1,286,1,"d7b875")
rect(9,218,286,1,"403129")
for x in (1,297):
    for y in (31,94,157):
        plate(x,y,6,31,1,"0c0d10","64401f","c0823b")
        rect(x+1,y+2,1,27,"e9ba66")
        for k in (5,24):rect(x+1,y+k,4,2,"513121")
for x in (7,296):
    for y in (7,212):screw(x,y)
for x in (12,213):
    plate(x,9,79,17,3,"3d4143","080e13","102029")
brass(93,6,118,21)
for x in (101,202):screw(x,16)
for y in (27,50,183):
    rect(10,y,284,1,"59462d")
    rect(10,y+1,284,1,"060b0d")
# One equipment bay repeated for all rows.
plate(0,221,284,31,3,"090d11","38444a","1a2930")
rect(3,222,278,1,"485157")
rect(3,250,278,1,"101a21")
plate(3,223,28,27,4,"080e13","516067","1a1f24","0c171f")
for x in (7,26):
    for y in (227,245):rect(x,y,1,1,"947553")
for i in range(4):
    rect(186,230+i*4,5,2,"0a1217")
    rect(186,232+i*4,5,1,"394448")
# Three symbols, a selector bank, a wrench and a meter.
symbols=[
["..##......","..##..##..","######.###","..##..##..","......##..","..##..##..","#####.####","..##..##..","..##......"],
["......##..",".....##...",".....##..#",".....#####","....#####.","...##.....","..##......","###.......","###......."],
["..######..",".##....##.","##......##","#......#.#","#.....#..#","#....#...#","##..##..##",".##....##.","..######.."]]
for i,symbol in enumerate(symbols):
    for k,ink in enumerate(("402419","b1c7cc")):
        for y,line in enumerate(symbol):
            for x,c in enumerate(line):
                if c=="#":rect(310+i*14+x,85+k*12+y,1,1,ink)
# Paint the housing and the scale once. Only the needles move at runtime.
def circle(r,c):
    d.ellipse((338-r,34-r,338+r,34+r),fill="#"+c)
for r,c in [(29,"07090b"),(28,"b47d38"),(27,"f5cb7d"),(26,"8a562a"),(25,"422e24"),(24,"090f12"),(23,"193138"),(22,"0a1a20")]:circle(r-3,c)
for j in range(25):
    a=(j/24-.5)*pi*1.5
    for r in range(14 if j%4==0 else 16,19):
        rect(338+round(sin(a)*r),34-round(cos(a)*r),1,1,"ffe3a2" if j%4==0 else "739799")
art.save("res/assets/bellwake/textures/gui/bell/console.png")
