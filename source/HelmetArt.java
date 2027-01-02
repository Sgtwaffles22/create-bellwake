import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Pixel art for the visor layers. Run with java HelmetArt.java in source/. */
class HelmetArt {
 static final int brass=0xc48a41, copper=0xa4482a, green=0x28726a, indigo=0x355580, ink=0x100f16,cream=0xffe5a3;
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
   double lum=.94+hash(x/4,y/2)*.00036+hash(x,y)*.00014;
   if(hash(x/2,y/2)>250)lum+=.18;
   img.setRGB(x,y,0xff000000|tint(c,lum));
  }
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
 static final int[] trim={green,copper,indigo}, light={0x68ffda,0xffbf55,0x75ddff};
 static final int face=0x0a2026, dark=0x051319;
 static final File dest=new File("res/assets/bellwake/textures/gui/helmet");
 static BufferedImage begin(int w,int h){
  var img=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);g=img.createGraphics();return img;
 }
 static void save(BufferedImage img,String name)throws Exception{
  g.dispose();wear(img);ImageIO.write(img,"png",new File(dest,name+".png"));
 }
 static void shell(int x,int y,int w,int h,int c){
  metal(x,y,w,h,6,brass);
  metal(x+3,y+3,w-6,h-6,4,c);
  cut(x+6,y+6,w-12,h-13,3,dark);
  cut(x+7,y+8,w-14,h-16,2,face);
 }
 static void frame(int s,String name)throws Exception{
  var img=begin(640,360);
  // Short corner flanges leave the sightline open. Only straight rails stretch.
  int[] rim={ink,0x60341e,0xe3a858,0xffdf8d,0xb56a34,0x69391e,ink,0x13262c,0x060f16};
  for(int y=0;y<360;y++)for(int x=0;x<640;x++){
   int u=min(x,639-x),v=min(y,359-y);
   int d=min(u-6,v-4);
   int r=s==0?65:s==1?36:54;
   if(u<r+6 && v<r+4)
    d=min(d,s==2?u+v-64:r-(int)round(hypot(u-r-6,v-r-4)));
   if(d<0)img.setRGB(x,y,0xff000000|tint(trim[s],d==-1?.45:d==-2?1.2:.74));
   else if(d<9)img.setRGB(x,y,0xff000000|rim[d]);
   else if(d<32)img.setRGB(x,y,d==9?0xb6c8fff1:d==12?0x526bdfed:((32-d)*(32-d)/5<<24)|0x021522);
  }
  for(int k=0;k<4;k++){
   var pose=g.getTransform();
   g.translate(k%2*640,k/2*360);g.scale(k%2==0?1:-1,k<2?1:-1);
   for(int i:new int[]{116,200,265})stud(i,5,2);
   for(int i:new int[]{93,151})stud(6,i,2);
   metal(-9,-7,94,17,3,trim[s]);metal(-9,-7,21,79,3,trim[s]);
   metal(-5,-5,35,34,6,brass);metal(-4,-5,31,31,5,trim[s]);stud(12,11,5);
   for(int i=0;i<5;i++)box(36+7*i,2,4,4,i==4?ink:light[s]);
   for(int j=0;j<4;j++)box(2,35+j*7,6,4,ink);
   for(int j=0;j<8;j++)box(151+5*j,1,2,j%4==0?5:3,cream);
   // Clasp and glow on each side of the visor.
   metal(-5,164,24,22,4,brass);metal(-5,167,21,20,4,trim[s]);
   box(4,172,6,9,ink);box(5,173,4,7,light[s]);
   if(s==1){
    metal(-5,96,22,51,4,copper);
    for(int i=0;i<5;i++)for(int j=0;j<3;j++)line(2,106+i*7+j,10,102+i*7+j,0xffbd4a);
    stud(6,140,2);
   }else if(s==2){
    for(int a=27;a<60;a+=7)line(a,55-a,a+3,58-a,0xffdb84);
    stud(28,31,3);
   }else{
    stud(29,13,2);stud(13,30,2);
   }
   for(int i:new int[]{0,4,5,6,7,8,9,19})line(90+i,15,69+i,36,0x20c2fcff);
   g.setTransform(pose);
  }
  save(img,name);
 }
 // Turned brass, dark rubber gasket, then the face behind glass.
 static void bezel(int x,int y,int r){
  int[] rings={ink,0x65341e,0xffda83,0xd99a4c,0x995027,ink,0x325458,dark};
  for(int i=0;i<rings.length;i++)disc(x,y,r-i,rings[i]);
  for(int i=0;i<8;i++){
   double a=i*PI/4;
   int u=x+(int)round((r-3)*cos(a)),v=y+(int)round((r-3)*sin(a));
   box(u-1,v-1,3,3,0x5a2d1a);box(u-1,v-1,2,2,cream);
  }
 }
 static void instrument(int s,int q,int c){
  int x=34,y=33;
  bezel(x,y,33);
  if(s==0){
   for(int i=0;i<=100;i++)dial(x,y,22,24,i,i<=10?0xff684d:i<=q?c:0x27524f);
   for(int i=0;i<=100;i+=5)dial(x,y,i%25==0?15:18,21,i,i<=10?0xff8764:cream);
   for(int i=-1;i<=1;i++){dial(x+i,y,-6,20,q,c);dial(x,y+i,-6,20,q,c);}
   disc(x,y,5,ink);disc(x,y,4,brass);disc(x,y,2,cream);
  }else if(s==1){
   for(int i=0;i<20;i++){
    int f=3+5*i;
    for(int j=-1;j<=1;j++)dial(x,y,15,23,f+j,5*i<q?c:0x52362a);
   }
   for(int i=0;i<2;i++){
    int a=x-10+i*14;
    box(a,y-10,7,17,0x743628);box(a+1,y-9,4,16,0xd78240);box(a+2,y-9,2,16,cream);
   }
   int v=y+7-(int)round(q*.16);
   metal(x-12,v-3,25,8,2,brass);box(x-9,v,19,2,c);
  }else{
   for(int a:new int[]{x-17,x+10})for(int i=-3;i<=2;i++){
    box(a,y+4*i-2,8,3,0xb2572e);box(a+1,y+4*i-2,6,1,cream);
   }
   metal(x-10,y-23,21,35,3,brass);box(x-7,y-19,15,28,0x122f42);
   int n=(int)ceil(q*.28);
   box(x-6,y+9-n,13,n,tint(c,.58));box(x-4,y+9-n,8,n,c);
   if(n>0)box(x-6,y+9-n,13,1,0xe0feff);
   box(x-5,y-18,1,27,0x91cdfaff);
   for(int j=0;j<6;j++)box(x+3,y-16+j*4,4,1,cream);
  }
  cut(x-15,y+10,31,12,3,0x375353);cut(x-14,y+11,29,10,2,dark);
 }
 static void air(int s,String name)throws Exception{
  var atlas=begin(192*9,68*12);
  for(int q=0;q<=100;q++){
   var pose=g.getTransform();g.translate(q%9*192,q/9*68);
   int c=q<=10?0xff614b:light[s];
   shell(9,0,183,68,trim[s]);
   metal(62,4,94,16,3,0xdca555);
   label(name.toUpperCase(java.util.Locale.ROOT),77,9,1,0x402315);
   for(int i=0;i<3;i++)for(int j=0;j<2;j++)line(131+5*i+j,14,134+5*i+j,9,0x734027);
   for(int i=0;i<3;i++)box(161+5*i,11,3,5,q>i*33?c:0x475057);
   label("AIR",74,29,1,cream);box(98,25,1,14,0x406366);
   box(70,43,111,1,0x34565b);box(70,44,111,1,ink);
   instrument(s,q,c);
   g.setTransform(pose);
  }
  // Apply wear at the same coordinates on every frame to avoid flicker.
  g.dispose();
  for(int i=0;i<=100;i++)wear(atlas.getSubimage(i%9*192,i/9*68,192,68));
  ImageIO.write(atlas,"png",new File(dest,name+"_air.png"));
 }
 static void depth()throws Exception{
  var atlas=begin(192*8,44*9);
  for(int s=0;s<3;s++)for(int q=0;q<22;q++){
   var pose=g.getTransform();g.translate(q%8*192,(3*s+q/8)*44);
   shell(0,0,192,44,trim[s]);
   int bright=q>20?0xff6349:q>=18?0xffb444:light[s];
   for(int i=0;i<20;i++){
    int x=11+i*6+(i/5)*2;
    int c=i<q?bright:i>=18?0x893728:0x254449;
    box(x,20,5,3,c);box(x,20,5,1,tint(c,1.42));
   }
   box(140,9,1,26,0x4b7772);box(141,9,1,26,ink);
   g.setTransform(pose);
  }
  g.dispose();
  for(int i=0;i<72;i++)wear(atlas.getSubimage(i%8*192,i/8*44,192,44));
  ImageIO.write(atlas,"png",new File(dest,"depth.png"));
 }
 // The switchboard, four button finishes, power switch and sonar strips share one sheet.
 static void console()throws Exception{
  var sheet=begin(320,320);
  shell(0,0,300,186,green);
  for(int x:new int[]{12,287})for(int y:new int[]{12,173})stud(x,y,3);
  for(int x:new int[]{21,213}){
   for(int i=0;i<3;i++){
    box(x,13+4*i,66,2,0x34605c);box(x,12+4*i,66,2,dark);
   }
  }
  metal(91,5,118,23,4,0xd69b55);
  stud(100,16,2);stud(199,16,2);
  metal(11,31,110,120,5,0x24494a);
  cut(14,35,104,112,4,dark);
  for(int x:new int[]{19,112})for(int y:new int[]{40,140})stud(x,y,2);
  for(int i=0;i<4;i++){
   int y=190+i*28;
   boolean on=i==1,focus=i==2,locked=i==3;
   int c=on?0x4bcdb1:focus?0xf7bf65:locked?0x394548:0x486b6c;
   metal(0,y,162,27,3,c);
   cut(3,y+3,156,20,2,on?0x144841:focus?0x493022:locked?0x112126:0x183237);
   cut(4,y+4,36,18,2,dark);
   box(42,y+5,1,15,tint(c,.8));
   if(locked){
    cut(147,y+8,7,9,2,0x99aaa8);box(149,y+10,3,5,face);box(146,y+12,9,7,0x99aaa8);box(150,y+14,1,3,dark);
   }else{
    disc(150,y+13,5,ink);disc(150,y+13,4,tint(c,.65));disc(150,y+13,3,on?0x67ffcf:focus?cream:0x172429);
    box(149,y+11,2,2,on||focus?0xfffee0:0x446865);
   }
  }
  // Independent selected detent remains visible while hovering the active button.
  disc(202,196,6,dark);disc(202,196,5,0x64f4d4);
  for(int j=0;j<2;j++){line(199,196+j,201,198+j,dark);line(201,198+j,205,194+j,dark);}
  // Off symbol at 172,190.
  disc(180,198,6,0xffdb91);disc(180,198,4,dark);box(177,190,7,6,dark);box(179,191,3,7,0xffdb91);
  for(int i=0;i<2;i++){
   int y=210+i*18;
   cut(170,y,146,17,3,0x1b1116);cut(171,y+1,144,15,2,i==0?0xc48845:0x864d2b);
   cut(172,y+2,142,13,2,0x071b21);
   for(int a=0;a<3;a++)box(176+3*a,y+7-a*2,2,4+a*2,i==0?0xffd476:0x64f4d4);
  }
  metal(170,250,140,20,4,0xbd6a39);cut(173,253,134,14,2,0x34191c);
  for(int i=0;i<4;i++)for(int j=0;j<2;j++)line(176+i*4+j,264,180+i*4+j,255,0xffbe58);
  save(sheet,"console");
 }
 public static void main(String[] args)throws Exception{
  dest.mkdirs();depth();console();
  int s=0;
  for(String name:new String[]{"sounder","breaker","lineman"}){
   frame(s,name);air(s++,name);
  }
 }
}
