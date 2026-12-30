import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Pixel art for the two inventory modules and the rotating visor instrument. */
public class RadarArt {
    static final String ROOT="res/assets/bellwake/textures/";
    static void pixel(BufferedImage img,int x,int y,int color){img.setRGB(x,y,0xff000000|color);}
    static void module(boolean ore)throws Exception{
        var out=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        int accent=ore?0xffbd39:0x21d9bd,shine=ore?0xfff6ab:0xc2fff5;
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int u=x-15,v=y-15,a=Math.abs(u),b=Math.abs(v);
            double r=Math.hypot(u,v);
            if(a<=14 && b<=11 && a+b<=22){
                int edge=Math.min(22-a-b,Math.min(14-a,11-b));
                int c=edge==0?0x1a1017:edge==1?(v<0?0xefab51:0x693018):edge==2?0xa45d27:0x34323a;
                if(a>=12 && b<=6)c=b%3==0?0x281817:b%3==1?0xc77a33:0xffcb67;
                pixel(out,x,y,c);
            }
            if(a<=7 && b>=10 && b<=14)pixel(out,x,y,b==14||a==7?0x211a22:b==11?accent:a%3==0?0x592a1c:0xc67c36);
            if(r<=11.5){
                int c=r>10.5?0x21171c:r>9?(u+v<0?0xffd97b:0xb56724):r>8?0x6e371d:
                    r>7?0x061416:v<0?0x164952:0x09282e;
                if(r<7 && (a==0||b==0))c=0x2b6966;
                if(ore && a+b<=6)c=a+b>=5?0x9e5c23:v<0 && u<=0?shine:u<1?accent:0xe5892b;
                if(ore && a+b<3)c=shine;
                if(!ore && a<=6 && (v==0 && a>3 || Math.abs(v-(u==-2?-3:u==0?4:u==2?-2:0))<2 && a<4))
                    c=accent;
                if(!ore && ((u==5&&v==-4)||(u==-5&&v==3)||u==-2&&v==-3))c=shine;
                pixel(out,x,y,c);
            }
        }
        ImageIO.write(out,"png",new File(ROOT+"item/"+(ore?"ore":"mob")+"_radar.png"));
    }
    public static void main(String[] args)throws Exception{
        module(true);module(false);
        var a=new BufferedImage(224,144,BufferedImage.TYPE_INT_ARGB);
        for(int x=0;x<112;x++)for(int y=0;y<112;y++){
            double dx=x-55.5,dy=y-55.5,r=Math.hypot(dx,dy);
            double angle=Math.atan2(dx,-dy);
            if(r>55.5)continue;
            int c=r>54?0x170f14:r>53?(dy<0?0xe8ad62:0x743619):r>50?0x5b321e:
                r>49?0xc57638:r>46?0x112128:r>45?0x447469:0x061e23;
            if(r>=47 && r<53 && Math.abs(Math.sin(angle*16))<.21)c=0xe8c27a;
            if(r<45){
                if(Math.abs(dx)<1 || Math.abs(dy)<1 || Math.abs(dx-dy)<.5 || Math.abs(dx+dy)<.5)c=0x133f40;
                if(Math.abs(r-21)<.60 || Math.abs(r-42)<.6)c=0x246359;
                if(Math.abs(r-31.5)<.5 || Math.abs(r-10.5)<.5)c=0x103536;
                if(r<2.5)c=0xfff1c8;
                if(angle>=-1.15 && angle<0 && r<43 && r>3){
                    int alpha=angle>-.045?210:(int)(75*(1+angle/1.15));
                    a.setRGB(x+112,y,(alpha<<24)|0x48ffd2);
                }
            }
            if(y>=1 && y<=9 && Math.abs(dx)<(10-y)*.6)c=0xffd683;
            pixel(a,x,y,c);
        }
        for(int i=0;i<3;i++)for(int x=-4;x<=4;x++)for(int y=-4;y<=4;y++){
            int d=switch(i){
                case 0->Math.abs(x)+Math.abs(y);
                case 1->(int)Math.ceil(Math.hypot(x,y));
                default->Math.max(2*Math.abs(x)-y,Math.max(y+1,-y));
            };
            if(d<=4)pixel(a,116+i*10+x,116+y,d==4?0x04131a:i==0?0xffffc751:i==1?0x65ffe4:0xff6651);
        }
        for(int x=0;x<15;x++)for(int y=0;y<15;y++)
            if((Math.abs(x-7)==7 && Math.abs(y-7)>=4)||(Math.abs(y-7)==7 && Math.abs(x-7)>=4))
                pixel(a,144+x,112+y,0xf1f6cd);
        for(int x=0;x<136;x++)for(int y=0;y<15;y++)
            if(Math.min(x,135-x)+Math.min(y,14-y)>1)a.setRGB(x,128+y,y==0?0xff935628:0xee04191f);
        ImageIO.write(a,"png",new File(ROOT+"gui/helmet/radar.png"));
    }
}
