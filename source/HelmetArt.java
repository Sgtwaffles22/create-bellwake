import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Pixel art for the visor layers. Run with java HelmetArt.java in source/. */
class HelmetArt {
 static final int brass=0xc48a41, copper=0xa4482a, green=0x28554d, indigo=0x243458, ink=0x100f16,cream=0xffe5a3;
 static Graphics2D g;
 static int tint(int c,double f){
  return min(255,(int)((c>>16&255)*f))*65536+min(255,(int)((c>>8&255)*f))*256+min(255,(int)((c&255)*f));
 }
 static void col(int c){g.setColor(new Color(c,c>>>24!=0));}
 static void box(int x,int y,int w,int h,int c){col(c);g.fillRect(x,y,w,h);}
 static void line(int x,int y,int u,int v,int c){col(c);g.drawLine(x,y,u,v);}
 static void disc(int x,int y,int r,int c){col(c);g.fillOval(x-r,y-r,2*r+1,2*r+1);}
 static void cut(int x,int y,int w,int h,int a,int c){
  col(c);g.fillPolygon(new int[]{x,x+a,x+w-a,x+w,x+w,x+w-a,x+a,x},new int[]{y+a,y,y,y+a,y+h-a,y+h,y+h,y+h-a},8);
 }
 static void metal(int x,int y,int w,int h,int b,int c){
  cut(x,y,w,h,b,ink);cut(x+1,y+1,w-2,h-2,b,tint(c,1.52));
  cut(x+1,y+3,w-2,h-4,b,tint(c,.51));cut(x+2,y+3,w-4,h-6,b,c);
  box(x+3+b,y+3,w-6-2*b,1,tint(c,1.21));
 }
 static void stud(int x,int y,int r){
  cut(x-r-2,y-r-1,2*r+5,2*r+5,2,ink);cut(x-r-1,y-r-1,2*r+3,2*r+3,2,0x72412a);
  cut(x-r,y-r,2*r+1,2*r+1,1,0xe39a44);box(x-r+1,y-r,r*2-1,2,0xffde80);
  box(x-r+1,y+r,r*2-1,1,0x9d5426); if(r>2)line(x-1,y+1,x+1,y-1,0x844520);
 }
 static int hash(int x,int y){int n=x*14747+y*92821+1889;n=(n^(n<<13))*15731;return (n^(n>>>17))&255;}
 static void wear(BufferedImage img){
  for(int y=0;y<img.getHeight();y++)for(int x=0;x<img.getWidth();x++){
   int c=img.getRGB(x,y);if(c>>>24!=255)continue;
   double lum=.896+hash(x/3,y/2)*.00058+hash(x,y)*.00027;
   if(hash(x/2,y/2)>250)lum+=.18;
   img.setRGB(x,y,0xff000000|tint(c,lum));
  }
 }
 static void frame(int s,File path)throws Exception{
  var img=new BufferedImage(640,360,2);
  int body=new int[]{green,copper,indigo}[s], rim=s==1?0xbf5f33:brass;
  for(int y=0;y<360;y++)for(int x=0;x<640;x++){
   int u=min(x,639-x),v=min(y,359-y);
   int d=min(u-(s==1?12:9),v-7);
   d=min(d,s==0?min(2*u+v-48,u+2*v-52):u+v-(s==1?49:99));
   int c=0;
   if(d<0)c=tint(body,.46+hash(u/10,v/9)*.0011);
   if(d>=-5 && d<0)c=tint(body,new double[]{.3,1.3,1.1,.86,.44}[d+5]);
   if(d>=0 && d<10)c=new int[]{ink,tint(rim,.53),tint(rim,1.4),tint(rim,1.05),rim,tint(rim,.75),tint(rim,.45),ink,0x26232b,0x090e17}[d];
   if(d>=10 && d<42){
    int a=(int)(125*pow((42-d)/32.,3));
    c=a<<24|0x020f1a;
    if(d==10)c=0x7de5f6d4;
    if(d==13)c=0x28aceddc;
   }
   if(c!=0)img.setRGB(x,y,d<10?0xff000000|c:c);
  }
  g=img.createGraphics();
  for(int k=0;k<4;k++){
   var pose=g.getTransform();
   g.translate(k%2*640,k/2*360);g.scale(k%2==0?1:-1,k<2?1:-1);
   for(int i:new int[]{117,192,273})stud(i,8,2);
   for(int i:new int[]{116,159})stud(s==1?12:9,i,2);
   if(s==0){
    metal(-6,-7,98,21,4,green); metal(-5,1,22,92,5,green);
    metal(-6,-6,48,34,7,green);stud(11,12,4);stud(31,10,3);
    for(int i=0;i<4;i++)box(6,38+5*i,7,3,0x0f2426);
    stud(8,81,3); stud(80,6,3);
    for(int x=0;x<5;x++)box(44+x*5,4,3,4,x==4?0x184038:0x91fadd);
    for(int x=223;x<268;x+=6)box(x,4,3,2,0xd6b168);
    metal(295,-6,52,17,4,green);stud(303,3,2);
   }else if(s==1){
    metal(-7,-4,91,26,5,copper);metal(-11,0,31,87,4,copper);
    metal(-8,-3,42,39,7,0x833720);stud(15,15,5);stud(12,61,4);
    metal(45,-14,26,65,5,0x773727);
    for(int j=0;j<12;j++)box(52+j,0,1,180,new int[]{ink,0x421e1d,0xee9450,0xaf4b2a,0x86321f,0x782f20,0x612519,0x5b221a,0x51221b,0x331618,ink,0x65110c11}[j]);
    for(int y:new int[]{0,164}){
     metal(48,y,20,y==0?33:24,3,0x944429);stud(58,y+10,3);
    }
    for(int i=0;i<4;i++)line(88+i*6,3,83+i*6,9,0xffb530);
    for(int i=0;i<4;i++)line(89+i*6,3,84+i*6,9,0xffb530);
    metal(214,-10,54,22,4,0x4a3632);
    for(int i=0;i<6;i++)box(220+i*7,1,4,6,0x171216);
   }else{
    for(int u=2;u<=84;u+=5)line(u,79-u,u+6,72-u,0x49557d);
    for(int u:new int[]{0,5,9})line(0,85+u,85+u,0,u==5?0xf6bc57:0x121627);
    for(int i:new int[]{12,35,58,83})stud(i,97-i,3);
    metal(-9,-9,46,42,7,indigo);stud(13,12,5);
    for(int i=0;i<3;i++)box(4,44+i*5,15-i*3,2,0x7accdc);
    metal(144,-10,84,19,3,indigo);
    for(int i=0;i<10;i++)box(155+i*7,2,5,3,i%3==0?cream:0x558399);
    metal(312,-8,16,48,4,brass);metal(-8,172,48,16,4,brass);
    box(317,0,3,31,0x4e3429);box(0,177,31,3,0x4e3429);
    stud(320,31,2);stud(31,180,2);
   }
   // Glints on the inner glass.
   int l=s==2?119:79;
   for(int x:new int[]{l,l+5,l+25}){
    int n=x==l?3:x==l+5?10:2;
    for(int j=0;j<n;j++)line(x+j,18,x+j-28,46,0x17dbffff);
   }
   g.setTransform(pose);
  }
  g.dispose();wear(img); ImageIO.write(img,"png",path);
 }
 static void label(String s,int x,int y,int scale,int color){
  String letters="SOUNDERBAKILM";
  String[] bits={"F88F11F","6999996","9999996","9DDBB99","E99999E","F88E88F","E99EA99","E99E99E","699F999","99ACA99","E44444E","888888F","9FF9999"};
  for(char ch:s.toCharArray()){
   String glyph=bits[letters.indexOf(ch)];
   for(int j=0;j<7;j++)for(int i=0;i<4;i++)if((Character.digit(glyph.charAt(j),16)&(8>>i))!=0)
     box(x+i*scale,y+j*scale,scale,scale,color);
   x+=scale*5+1;
  }
 }
 static void dial(int a,int b,int l,int r,int f,int c){
  double t=toRadians(-122+2.44*f);
  line(a+(int)round(l*sin(t)),b-(int)round(l*cos(t)),a+(int)round(r*sin(t)),b-(int)round(r*cos(t)),c);
 }
 static void panel(int suit,int level){
  int hot=level<=10?0xff5640:new int[]{0x74f9cb,0xffb141,0x55ddff}[suit];
  if(suit==0){
   metal(22,4,185,68,10,green);cut(49,9,151,58,6,0x071d21);
   box(69,44,129,2,0x386152);label("SOUNDER",85,13,1,0xffde94);label("AIR",85,29,1,0x99c8b5);
   for(int i=0;i<5;i++)box(158+6*i,14,4,5,i*20<level?hot:0x315851);
   stud(194,15,2);
   int x=39,y=37;
   int[] rings={ink,0x4f3120,0xf9cc7b,0xbd803a,0xa76a32,0x613221,ink,0x317469,0x0c292a};
   for(int i=0;i<rings.length;i++)disc(x,y,37-i,rings[i]);
   for(int i=0;i<=100;i++){
    dial(x,y,26,28,i,i<=10?0xe5603c:i<=level?hot:0x447063);
    if(i%5==0)dial(x,y,i%25==0?19:22,24,i,i<=10?0xff8464:cream);
   }
   for(int i=-1;i<=1;i++){dial(x+i,y,-5,23,level,hot);dial(x,y+i,-5,23,level,hot);}
   disc(x,y,5,ink);disc(x,y,4,brass);disc(x,y,2,cream);
   for(int i:new int[]{-21,21})stud(x+i,y+23,2);
   label("AIR",31,51,1,cream);
  }else if(suit==1){
   metal(1,2,206,72,6,copper);cut(8,7,192,60,5,0x22191b);
   label("BREAKER",19,13,1,cream);label("AIR",112,13,1,0xe8b375);
   for(int i=0;i<3;i++)for(int k=0;k<3;k++)line(80+k+7*i,19,84+k+7*i,13,0xffab38);
   metal(6,23,196,25,4,0x674338);box(12,27,184,16,ink);
   for(int i=0;i<20;i++){
    int x=15+9*i,c=i*5<level?hot:0x463533;
    box(x,29,7,12,tint(c,.65));box(x,30,7,9,c);box(x,30,7,2,tint(c,1.35));
    if(i<2)box(x,42,7,2,0xff6b4e);
   }
   int x=14+(int)round(1.8*level);
   for(int i=0;i<5;i++)box(x-i,42+i,1+i*2,1,0xfff3cb);
   for(int j:new int[]{15,185}){
    stud(j,56,3);box(j+5,51,3,11,0x60372d);
   }
   for(int i=0;i<3;i++)box(29+4*i,54,2,6,hot);
  }else{
   metal(4,1,202,74,15,indigo);cut(10,5,190,66,13,brass);cut(12,7,186,62,12,0x0b172c);
   label("LINEMAN",72,13,1,cream);label("AIR",72,29,1,0x79bdd1);
   box(65,44,123,1,0x54728a);box(65,46,123,1,0x233451);
   for(int j:new int[]{14,49})for(int i=0;i<8;i++){
    int y=15+6*i;box(j,y,10,5,0x823624);box(j,y,9,3,0xea884a);box(j+3,y,4,2,cream);
   }
   metal(23,2,27,72,5,brass);cut(26,8,21,60,3,0x0e2840);
   int n=(int)ceil(level*.56);
   box(28,66-n,17,n,tint(hot,.63));box(31,66-n,9,n,hot);
   if(n>0)box(28,66-n,17,1,tint(hot,1.7));
   box(29,11,2,54,0x8dfbffff);box(43,10,1,54,0x6afaffff);
   for(int j=0;j<10;j++)box(j%5==0?39:43,12+5*j, j%5==0?7:3,1,0xe9fedc);
   for(int i=0;i<4;i++)box(150+i*7,18-i*2,4,2+i*2,i*25<level?hot:0x304b66);stud(187,17,3);stud(190,57,2);
  }
 }
 // 20 scale divisions, a separate over-limit face, and the three suit trims.
 static void depth(File dest)throws Exception {
  int w=128,h=43;
  var sheet=new BufferedImage(w*11,h*6,2);
  for(int s=0;s<3;s++)for(int q=0;q<=21;q++){
   var tile=new BufferedImage(w,h,2);g=tile.createGraphics();
   int trim=new int[]{green,copper,indigo}[s], accent=new int[]{0x72ecc9,0xffc169,0x6adfff}[s];
   int bright=q>20?0xff5a3e:q>=18?0xffad41:accent;
   metal(0,0,w,h,s==1?3:6,trim);
   cut(4,4,w-8,h-9,3,tint(trim,.32));cut(5,5,w-10,h-11,3,0x07171e);
   for(int i=0;i<20;i++){
    int x=9+i*5+(i/5)*3;
    int c=i<q?bright:i>=18?0x69241a:tint(accent,.25);
    box(x,19,4,4,c);box(x,19,4,1,tint(c,1.5));
   }
   for(int i=0;i<2;i++)stud(4+119*i,21,1);
   g.dispose();wear(tile);
   g=sheet.createGraphics();g.drawImage(tile,q%11*w,(2*s+q/11)*h,null);g.dispose();
  }
  ImageIO.write(sheet,"png",new File(dest,"depth.png"));
 }
 public static void main(String[] args)throws Exception {
  File dest=new File("res/assets/bellwake/textures/gui/helmet");dest.mkdirs();
  depth(dest);
  if(args.length>0 && args[0].equals("depth"))return;
  int suit=0;
  for(String name:new String[]{"sounder","breaker","lineman"}){
   frame(suit,new File(dest,name+".png"));
   var atlas=new BufferedImage(208*9,76*12,2);
   for(int q=0;q<=100;q++){
    var p=new BufferedImage(208,76,2);g=p.createGraphics();panel(suit,q);g.dispose();wear(p);
    g=atlas.createGraphics();g.drawImage(p,q%9*208,q/9*76,null);g.dispose();
   }
   ImageIO.write(atlas,"png",new File(dest,name+"_air.png"));suit++;
  }
 }
}
