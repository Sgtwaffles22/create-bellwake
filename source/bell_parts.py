"""Mechanical recipes and 32px inventory sprites for the nine winch modules."""
from pathlib import Path
import json
from PIL import Image,ImageDraw
root=Path('res/assets/bellwake')
kits=[
 ('floodlights','Twin Floodlights','pressure_glass','helmet_lamp','create:brass_sheet','create:electron_tube'),
 ('sonar','External Sonar','create:electron_tube','create:brass_sheet','sonar','create:precision_mechanism'),
 ('locker','Salvage Locker','reinforced_seal','create:sturdy_sheet','minecraft:barrel','reinforced_plate'),
 ('ballast','Emergency Ballast','create:mechanical_pump','create:fluid_tank','create:precision_mechanism','reinforced_plate'),
 ('umbilical','Diver Umbilical','create:fluid_pipe','reinforced_seal','create:hose_pulley','create:mechanical_pump'),
 ('claw','Salvage Claw','create:rope_pulley','create:iron_sheet','create:deployer','create:brass_hand'),
 ('legs','Hydraulic Landing Legs','create:mechanical_pump','create:mechanical_piston','create:fluid_pipe','reinforced_plate'),
 ('blackout','Blackout Lamps','create:electron_tube','minecraft:redstone_torch','helmet_lamp','create:brass_sheet'),
 ('instruments','Cabin Instruments','create:speedometer','create:electron_tube','create:precision_mechanism','create:brass_casing')]
ink,shadow,iron,edge,chrome=['#'+x for x in ['100f19','252334','484656','7b7880','ccd1c4']]
wood,bronze,brass,gold,shine=['#'+x for x in ['492621','89502b','ca8337','ffcb67','fff3bf']]
def rectangle(x,y,X,Y,c,b=None,r=0):d.rounded_rectangle([x,y,X,Y],r,fill=c,outline=b)
def circle(x,y,r,c,b=None):d.ellipse([x-r,y-r,x+r,y+r],fill=c,outline=b)
def rivets(x,y):
 rectangle(x-1,y-1,x+1,y+1,wood)
 d.point((x,y),gold)
def part(x,y,w,h):
 rectangle(x,y,x+w-1,y+h-1,ink,None,2)
 rectangle(x+1,y+1,x+w-2,y+h-2,edge,None,1)
 rectangle(x+2,y+2,x+w-2,y+h-2,iron)
 rectangle(x+2,y+h-4,x+w-2,y+h-2,shadow)
def band(x,y,w):
 rectangle(x,y,x+w-1,y+4,brass,wood)
 rectangle(x+2,y+1,x+w-3,y+1,gold)
 rivets(x+3,y+2);rivets(x+w-4,y+2)
def sprite(i):
 if i==0:
  part(10,4,12,24);band(9,5,14)
  part(3,11,26,12)
  for x in [9,22]:
   for r,c in [(7,ink),(6,bronze),(5,brass),(4,wood),(3,gold)]:circle(x,16,r,c)
   rectangle(x-2,14,x+1,16,shine)
   for y in [12,18]:rectangle(x-4,y,x+4,y,wood)
  band(9,24,14)
 if i==1:
  part(9,8,14,21);band(7,24,18)
  for r,c in [(12,ink),(11,bronze),(10,gold),(9,wood),(8,shadow),(7,'#0f4d52'),(6,'#152735')]:circle(16,14,r,c)
  d.arc([12,10,20,18],0,360,'#197976')
  d.polygon([(16,14),(17,8),(21,10)],'#2cb8a4')
  d.line((16,14,21,10),'#8affdf',1)
  for x,y in [(12,16),(18,17),(12,11)]:rectangle(x,y,x+1,y+1,'#9bffea')
  for x,y in [(6,14),(26,14),(16,4),(16,24)]:rivets(x,y)
 if i==2:
  part(3,5,26,23)
  for y in [8,18,21]:rectangle(4,y,27,y+1,shadow)
  for x in [6,22]:
   rectangle(x,5,x+3,27,brass,wood)
   rectangle(x+1,6,x+1,24,gold)
   for y in [8,24]:rivets(x+2,y)
  band(2,11,28);rectangle(12,11,19,20,brass,wood,1)
  rectangle(13,12,18,16,shine,bronze);rectangle(15,15,16,18,ink)
 if i==3:
  part(11,3,10,26)
  for x in [4,17]:
   part(x+3,3,6,10);part(x,8,11,21)
   rectangle(x+2,13,x+8,23,'#a54428');rectangle(x+3,13,x+4,23,'#ee7836')
   for y in [9,22]:band(x-1,y,13)
  for r,c in [(6,ink),(5,brass),(4,wood),(3,shine)]:circle(16,14,r,c)
  d.line((16,15,18,12),wood,2)
 if i==4:
  part(4,5,24,20)
  for j in [6,11,16,21]:
   rectangle(j,6,j+3,23,wood,ink)
   rectangle(j,8,j+1,12,bronze)
  for x in (3,24):band(x,4,6);band(x,19,6)
  d.line([(14,19),(14,27),(22,27)],ink,5);d.line([(14,19),(14,27),(22,27)],edge,2)
  band(19,24,7)
 if i==5:
  for sign in [-1,1]:
   pts=[(16+sign*x,y) for x,y in [(4,10),(11,17),(11,22),(6,27)]]
   d.line(pts,ink,7);d.line(pts,brass,5);d.line(pts,gold,2)
   circle(16+sign*10,19,3,iron,ink);rivets(16+sign*10,19)
  part(12,2,9,9);band(8,7,17);part(12,12,9,5)
 if i==6:
  for x in (6,18):
   part(x,4,9,14);rectangle(x+2,15,x+6,25,chrome,ink)
   band(x-1,12,11);band(x-1,3,11);part(x-2,23,13,6)
 if i==7:
  part(7,4,18,24)
  rectangle(8,8,23,23,'#d73525',ink,3);rectangle(12,9,18,21,'#ff8660')
  for j in [10,16,22]:rectangle(j,8,j+1,22,wood)
  band(5,4,22);band(5,22,22)
 if i==8:
  part(2,9,28,17)
  for x,y,r in [(16,12,10),(8,20,7),(24,20,7)]:
   for a,c in [(r,ink),(r-1,gold),(r-2,wood),(r-3,'#183437')]:circle(x,y,a,c)
   d.line((x,y,x+3,y-3),'#93ffe3',2);d.point((x,y),shine)
def write(p,v):p.write_text(json.dumps(v,indent=2,ensure_ascii=False)+'\n')
lang=root/'lang/en_us.json';labels=json.loads(lang.read_text())
for i,(code,name,top,side,middle,bottom) in enumerate(kits):
 key='bell_'+code
 img=Image.new('RGBA',(32,32));d=ImageDraw.Draw(img);sprite(i)
 img.save(root/('textures/item/'+key+'.png'))
 write(root/('models/item/'+key+'.json'),{'parent':'minecraft:item/generated','textures':{'layer0':'bellwake:item/'+key}})
 labels['item.bellwake.'+key]=name
 recipe={'type':'create:mechanical_crafting','category':'misc','pattern':[' T ','SMS',' B '],
 'key':{ch:{'item':v if ':' in v else 'bellwake:'+v} for ch,v in zip('TSMB',[top,side,middle,bottom])},
 'result':{'id':'bellwake:'+key,'count':1},'accept_mirrored':False,'show_notification':False}
 write(Path('res/data/bellwake/recipe')/(key+'.json'),recipe)
write(lang,labels)
