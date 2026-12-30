#include <bits/stdc++.h>
#include <png.h>
using namespace std;
using F=float;
struct V{
 F x,y,z;
 F& operator[](int i){return (&x)[i];}
 V operator+(V b)const{return{x+b.x,y+b.y,z+b.z};}
 V operator-(V b)const{return{x-b.x,y-b.y,z-b.z};}
 V operator*(F b)const{return{x*b,y*b,z*b};}
 V operator*(V b)const{return{x*b.x,y*b.y,z*b.z};}
 F dot(V b){return x*b.x+y*b.y+z*b.z;}
 V norm(){return *this*(1.f/sqrtf(dot(*this)));}
};
V minv(V a,V b){return {min(a.x,b.x),min(a.y,b.y),min(a.z,b.z)};}
V maxv(V a,V b){return {max(a.x,b.x),max(a.y,b.y),max(a.z,b.z)};}
mt19937 gen(503);
F u(){return(F)gen()/gen.max();}
F noise(int a,int b,int c){unsigned x=(unsigned)a*0xf18b90efU+(unsigned)b*0x319e3779U+(unsigned)c*0x35a627c1U; x^=x>>16;x*=0xb5297a4dU;x^=x>>15;x*=0x6c8e9cf5U;x^=x>>19;return (F)x/4294967295.;}
F noise(V p,F s=1){return noise(floorf(p.x*s),floorf(p.y*s),floorf(p.z*s));}
struct Box{V lo,hi,c;int m;};
vector<Box> arr;
void box(F x,F y,F z,F w,F h,F d,V c,int m=0){arr.push_back({{x,y,z},{x+w,y+h,z+d},c,m});}
struct Node{V lo,hi;int l,r,start,n;};
Node tree[100000];int ni;
int build(int a,int b){
 int id=ni++;auto& n=tree[id];n.start=a;n.n=b-a;n.lo={1000,1000,1000};n.hi={-1000,-1000,-1000};
 for(int i=a;i<b;i++)n.lo=minv(n.lo,arr[i].lo),n.hi=maxv(n.hi,arr[i].hi);
 if(n.n>5){
  V d=n.hi-n.lo;int ax=d.x>d.y?0:1;if(d[ax]<d.z)ax=2;int m=(a+b)/2;
  nth_element(arr.begin()+a,arr.begin()+m,arr.begin()+b,[ax](Box x,Box y){return x.hi[ax]+x.lo[ax]<y.hi[ax]+y.lo[ax];});
  n.n=0;n.l=build(a,m);n.r=build(m,b);
 }
 return id;
}
struct Ray{
 V p,v,iv;F t;int id=-1;
 Ray(V a,V b,F dist=100):p(a),v(b),iv{1/b.x,1/b.y,1/b.z},t(dist){}
 F coll(V lo,V hi){
  V a=(lo-p)*iv,b=(hi-p)*iv,l=minv(a,b),h=maxv(a,b);
  F mn=max(l.x,max(l.y,l.z)),mx=min(h.x,min(h.y,h.z));
  return mn<mx&&mx>0?max(mn,0.f):1e6;
 }
 void trace(int k=0){
  auto &n=tree[k];if(coll(n.lo,n.hi)>=t)return;
  if(!n.n){trace(n.l);trace(n.r);return;}
  for(int i=n.start;i<n.start+n.n;i++){
   F hit=coll(arr[i].lo,arr[i].hi);if(hit<t)t=hit,id=i;
  }
 }
};
V copper{38,20,11},rust{35,17,11},steel{13,22,25},iron{24,29,30},gold{56,38,15},dark{7,12,15},green{8,35,28},sand{32,31,23},timber{46,21,10},patina{13,35,34},pink{55,16,17},red{60,17,7},violet{35,19,43},blue{10,39,46};
void chamber(){
 for(int x=-6;x<=5;x++)for(int z=0;z<9;z++){
  box(x,-.36,z,.994,.36,.994,(u()>.58?iron:steel)*(.75+u()*.36),1);
  if(x<3||z<4)box(x,5.1,z,1,.5,.995,(u()>.6?steel:copper)*.8,1);
 }
 for(int z=0;z<9;z++)for(int y=0;y<6;y++){
  if(y<2||y>=4||z%4<1)box(-5,y,z,1,.998,.995,(u()>.66?steel:rust),1);
  if(y<1||y>=4||z<4)box(4,y,z,1,.998,.995,(u()>.5?steel:copper),1);
 }
 for(int x=-5;x<5;x++)for(int y=0;y<6;y++)
  if(!(x>=1&&x<=3&&y>0&&y<5&&(y!=1||x>1)&&(y!=4||x!=3)))box(x,y,8,.997,.999,.5,(u()>.38?steel:rust),1);
 for(int z=0;z<=8;z+=4){
  for(int s:{-1,1}){
   F x=s*3.84-.21;
   box(x,0,z,.42,5.1,.45,steel,1);
   for(F y:{0.f,1.96f,3.8f,4.5f})box(x-.09,y,z-.05,.6,.23,.55,copper,1);
   for(int i=0;i<6;i++)box(x+.15,.45+i*.79,z-.05,.1,.1,.08,gold*.65);
   for(int i=0;i<4;i++)box(x+(s<0?.41:-.25)*(i+1),4+i*.28,z,.42,.42,.45,steel,1);
  }
  box(-4,4.87,z,8,.23,.5,copper,1);box(-4,4.77,z,8,.10,.5,steel);
 }
 for(int i=0;i<4;i++){
  F x=-3.1+.45*i;
  box(x,4.55,0,.31,.32,8,i%2?copper:patina,1);
  for(int z=1;z<8;z+=2)box(x-.04,4.51,z,.39,.4,.22,iron,1);
 }
 for(int i=0;i<2;i++){
  F y=.79+i*.37;
  box(-4,y,0,.35,.27,8,i?rust:patina,1);
  for(int z=1;z<8;z+=2)box(-4,y-.05,z,.42,.37,.22,iron);
 }
 for(F x:{-3.25f,-2.8f,.35f}){
  box(x,0,7.58,.34,5.1,.33,copper,1);for(int i=0;i<5;i++)box(x-.04,i+.35,7.51,.42,.21,.42,steel);
 }
 F x=-1.24;
 box(x-1.34,0,7.61,2.68,3.74,.35,dark);
 box(x-1.19,.08,7.42,2.38,3.51,.33,patina,1);
 for(int i=-1;i<=1;i+=2){
  box(x+i*1.16-.08,0,7.31,.16,3.6,.16,copper,1);
  for(int j=0;j<7;j++)box(x+i*1.16-.044,.25+j*.485,7.25,.088,.088,.1,gold);
 }
 for(F y:{.24f,1.5f,3.35f})box(x-.99,y,7.31,1.98,.15,.16,steel);
 for(int i=0;i<28;i++){
  F a=i*M_PI/14;
  box(x+.62*cos(a)-.09,2.24+.62*sin(a)-.09,7.1,.18,.18,.16,rust*1.7);
 }
 box(x-.61,2.17,7.1,1.22,.14,.17,copper);box(x-.07,1.62,7.1,.14,1.22,.17,copper);box(x-.15,2.09,6.95,.3,.3,.36,gold);
 for(int j=0;j<2;j++){
  F xx=2.2+j*.28;for(int i=0;i<10+j*4;i++)box(xx+((i%2)?.05:0),5.04-i*.19,5.92,.09,.21,.09,steel);
 }
 for(int i=0;i<6;i++)box(i*.35+1.8,.1+i*.22,6.2,.38,.24+i*.1,1.5,steel,1);
 for(auto q:vector<V>{{2.86,4.07,11.8},{3.62,4.7,12.5},{3.14,5.28,13.9},{-11.25,4.23,13.5},{-9.45,3.9,12}}){
  V fish{8,28,32};box(q.x-.21,q.y,q.z,.46,.127,.068,fish);
  box(q.x-.1,q.y+.088,q.z,.19,.083,.061,fish);
  box(q.x+.19,q.y+.03,q.z,.12,.051,.061,fish);
  box(q.x+.28,q.y-.03,q.z,.069,.185,.061,fish);
 }
 for(int i=0;i<46;i++){
  F x=-10+u()*32,z=11+u()*15,y=-2+u()*8;
  box(x,-8,z,1.8,y+8,2,steel*.7);
  box(x+.45,y,z+.23,.8,1,1.3,iron*.6);
 }
}
void chest(){
 F cx=.06,cz=4.53;
 box(-1.35,0,3.98,2.7,.27,1.98,iron,1);
 box(-1.15,.27,4.15,2.3,.25,1.65,steel,1);
 F y=.52;
 for(int i=0;i<6;i++)box(cx-.92,y+i*.2,cz,1.84,.193,1.18,timber*(.84+.3*u()),2);
 box(cx-.89,y+1.19,cz+.035,1.78,.12,1.12,timber,2);
 for(F h:{0.f,.755f,.90f,1.16f}){
  box(cx-.965,y+h,cz-.05,1.93,.115,1.28,h==.90f?gold:copper,1);
 }
 for(F x:{cx-.91f,cx-.57f,cx+.435f,cx+.775f}){
  box(x,y+.01,cz-.071,.135,1.29,1.32,gold*.86,1);
  for(F h:{.105f,.522f,.83f,1.094f})box(x+.033,y+h,cz-.096,.074,.074,.052,iron*1.46);
 }
 box(cx-.20,y+.55,cz-.105,.4,.53,.08,dark);box(cx-.145,y+.57,cz-.14,.29,.48,.10,gold*1.38);
 box(cx-.058,y+.76,cz-.17,.116,.125,.08,dark);box(cx-.027,y+.68,cz-.18,.054,.16,.06,dark);
 for(int i=0;i<3;i++)box(cx-.43+.3*i,y+.863,cz-.019,.26,.032,.05,{131,89,24},3);
}
void debris(){
 for(int i=0;i<163;i++){
  F x=u()*8-4,z=u()*8;
  if(abs(x)<1.2&&z>3.9&&z<5.6)continue;
  F s=.12+u()*.35;
  box(x,0,z,s,.02+.08*u(),s,u()>.8?copper:sand*(.64+.34*u()),1);
 }
 for(int i=0;i<85;i++){
  F x=u()*8-4,z=u()*8;
  if(abs(x)<1.28&&z<6)continue;
  F h=(abs(x)>2.8||z>6)?1.4:.58;
  V c=green*(.75+u()*.55);
  for(int j=0;j<3;j++){
   F ox=x+.24*u(),oz=z+.18*u();
   int n=2+u()*h*8;
   for(int k=0;k<n;k++){
    box(ox,.16*k,oz,.078,.20,.089,c);
    int dir=(k%2)?-1:1;
    box(ox+dir*.082,.16*k+.05,oz,.11,.12,.055,c*1.22);
    ox+=.055*(u()-.37);
   }
  }
 }
 for(auto q:vector<V>{{-1.69,0,3.34},{1.54,0,4.27},{2.77,0,5.9},{-2.44,0,5.9},{2.19,0,2.48},{-2.78,0,2.2},{-1.26,0,5.87},{1.28,0,6.84}}){
  V c=u()<.42?pink:red;
  for(int i=0;i<16;i++){
   F x=q.x+u()*.6-.3,z=q.z+u()*.63-.33;
   int n=2+u()*8;
   for(int j=0;j<n;j++){
    box(x,j*.097,z,.115,.12,.115,c*(.8+.32*u()));
    if(j>1&&u()<.59)box(x+(u()>.5?.1:-.1),j*.097,z,.103,.103,.1,c*1.25);
    x+=.098*(int(u()*3)-1);
   }
  }
  for(int i=0;i<17;i++)box(q.x+u()*.82-.34,0,q.z+u()*.6-.44,.13,u()*.42,.11,u()>.5?violet:blue);
 }
}
V shade(Ray &r){
 V dir=r.v;F d=r.t;
 if(r.id<0){
  F q=dir.y+.18;
  F shafts=pow(max(0.,.5+.5*cos(dir.x*32-dir.y*16)),8)*.5+.2*cos(dir.x*60-dir.y*30)+.22*sin(dir.x*12-dir.y*6);
  return V{7,56,76}+V{38,149,136}*max(0.f,q)*(.96+.25*shafts);
 }
 V pos=r.p+dir*d,n{};
 auto b=arr[r.id];
 F dist=999;int ax=0;
 for(int k=0;k<3;k++){
  F dn=min(abs(pos[k]-b.lo[k]),abs(pos[k]-b.hi[k]));
  if(dn<dist)dist=dn,ax=k;
 }
 n[ax]=dir[ax]>0?-1:1;
 V p=pos+n*.0001;
 V base=b.c;
 F h=noise(p,16),g=noise(p,5);
 if(b.m==1){
  if((h+.6*g+.7*noise(p,2))>1.77)base=base*.6+copper*.42;
  if(h+.7*g<.22)base=base*.6+patina*.4;
 }
 if(b.m==2)base=base*(.8+.5*noise(p*V{.2,1,1},21));
 if(b.m==3)return base;
 base=base*(.74+.37*h+.19*g);
 F ao=.0;
 for(int i=0;i<7;i++){
  V v=V{noise(p+V{F(i),0,0},13)-.5f,noise(p+V{0,F(i),0},13)-.5f,noise(p+V{0,0,F(i)},13)-.5f}.norm();
  if(v.dot(n)<0)v=v*(-1);
  Ray t(p,v,.7);t.trace();ao+=min(1.f,t.t*2.3f)/7;
 }
 base=base*(.46+.62*ao)*(n.y>.5?1.14:n.y<-.5?.63:(ax==2?.98:.84));
 V col=base+V{0,3,6};
 for(int j=0;j<2;j++){
  V l=j==0?V{.74,.6,.43}.norm():V{-.9,.44,.1}.norm();
  if(l.dot(n)<0)continue;
  Ray a(p,l,6);a.trace();
  if(a.id<0){
   F energy=l.dot(n)*(.7+.6*noise(p,6));
   col=col+V{4,21,23}*energy+base*V{.13,.43,.5}*energy;
  }
 }
 F fog=1-exp(-.038*max(d-2.f,0.f));
 col=col*(1-fog)+V{9,59,75}*fog;
 return col;
}
const int W=960,H=540;
unsigned char rgb[H*W*3];F depth[W*H];
int main(){
 chamber();chest();debris();build(0,arr.size());
 V eye{0,2.41,0},f=V{0,-.225,1}.norm(),up={0,f.z,-f.y};
 #pragma omp parallel for schedule(dynamic)
 for(int y=0;y<H;y++)for(int x=0;x<W;x++){
  V col{};
  F z;
  for(int k=0;k<4;k++){
   F u=(x+.25+.5*(k%2)-W*.5)/H*2*tan(M_PI*35/180);
   F v=(H*.5-y-.25-.5*(k/2))/H*2*tan(M_PI*35/180);
   V dir=f+V{u,0,0}+up*v;
   Ray r(eye,dir,48);r.trace();
   if(k==0)z=r.t;
   V c=shade(r);
   F beam=pow(max(0.,.5+.5*cos(u*6-v*3.2+2.81)),4);
   F str=.6+.25*cos(u*30-v*16)+.1*cos(u*79-v*42)+.05*sin(u*262-v*140);
   c=c+V{5,45,44}*(beam*str*min(r.t/10,1.f)*max(.08f,v+.38f));
   if(noise(x,y,66)>.99937)c=c+V{35,60,64};
   col=col+c*.25;
  }
  int i=x+y*W;depth[i]=z;
  for(int j=0;j<3;j++)rgb[3*i+j]=clamp(int(col[j]+.5),0,255);
 }
 png_image img={};img.version=PNG_IMAGE_VERSION;img.width=W;img.height=H;img.format=PNG_FORMAT_RGB;
 png_image_write_to_file(&img,"scene.png",false,rgb,0,nullptr);
 auto fp=fopen("scene.bin","wb");fwrite(depth,4,W*H,fp);fclose(fp);
}
