package bellwake;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;

class HudTest implements Helmet.Canvas {
    final Map<ResourceLocation,BufferedImage> sheets=new HashMap<>();
    int width,height,calls,labels,air;
    Pressure pressure;
    static void check(boolean ok){if(!ok)throw new AssertionError("helmet");}
    public void sprite(ResourceLocation sheet,int x,int y,int w,int h,int u,int v,int sw,int sh,int tw,int th){
        check(x>=0 && y>=0 && w>0 && h>0 && x+w<=width && y+h<=height);
        check(u>=0 && v>=0 && sw>0 && sh>0 && u+sw<=tw && v+sh<=th);
        BufferedImage image=sheets.get(sheet);
        check(image.getWidth()==tw && image.getHeight()==th);
        if(sheet.equals(Helmet.DEPTH)){
            check(x>=94 && y>=80 && x+w<width/2 && y+h<126 && u/128+v/43%2*11==pressure.mark());
            check((image.getRGB(u+60,v+15)>>>24)==255);
        }
        if(++calls==9){
            check(x+w<width/2 && y+h<height/2);
            check(u/Helmet.PW+v/Helmet.PH*Helmet.COLS==air);
            check((image.getRGB(u+100,v+25)>>>24)==255);
        }
    }
    public void text(String s,int x,int y,int limit,int size,int color){
        if(pressure!=null){
            check(x>=96 && y>=80 && x+limit<=224 && y+size<=123);
            if(++labels==3)check(s.equals("DEPTH"));
            if(labels==4)check(s.equals(pressure.meters()));
            if(labels==5)check(s.equals(pressure.atmosphere()));
            if(labels==6)check(s.equals(pressure.over()?"ASCEND":pressure.near()?"LIMIT":"SAFE"));
            return;
        }
        check(x>=9 && y>=6 && x+limit<=9+Helmet.PW && y+size<=6+Helmet.PH);
        if(++labels==1)check((color==0xffff8166)==(air<=10));
    }
    void test()throws Exception{
        check(new Oxygen(0,0,true,true).level()==100);
        check(new Oxygen(0,0,false,true).level()==0);
        check(new Oxygen(1,900,true,false).level()==1);
        check(new Oxygen(90,900,true,false).level()==10);
        check(new Oxygen(91,900,true,false).level()==11);
        check(new Oxygen(899,900,true,false).level()==99);
        check(new Oxygen(36002,40000,true,false).display().equals("600:02"));
        for(Helmet h:Helmet.DESIGNS){
            for(var sheet:List.of(h.frame,h.gauge,Helmet.DEPTH)){
                try(var stream=HudTest.class.getResourceAsStream("/assets/"+sheet.getNamespace()+"/"+sheet.getPath())){
                    sheets.put(sheet,ImageIO.read(stream));
                }
            }
            for(int x=136;x<504;x++)for(int y=100;y<260;y++)check((sheets.get(h.frame).getRGB(x,y)>>>24)==0);
            for(int[] dims:new int[][]{{320,240},{1920,1080},{1280,800},{3440,1440},{900,1200},{5120,1440}}){
                width=Helmet.width(dims[0],dims[1]);height=Helmet.height(dims[0],dims[1]);
                check(Math.abs((double)width*dims[1]/height/dims[0]-1)<.003);
                for(air=0;air<=100;air++){
                    pressure=null;calls=labels=0;
                    h.draw(this,width,height,new Oxygen(air,100,true,false),"[V] Test");
                    check(calls==9 && labels==2);
                    int base=air%2==0?-2032:-64;
                    int d=Pressure.limit(h.suit,base)*air/90;
                    pressure=Pressure.measure(h.suit,base,63,62.75-d,true);
                    check(pressure.depth()==d);
                    h.depth(this,pressure,true);
                    check(calls==10 && labels==6);
                }
            }
            check(Pressure.measure(h.suit,-64,63,-32.4,false).depth()==0);
            check(Pressure.measure(h.suit,-64,63,64,true).depth()==0);
            check(Pressure.measure(h.suit,-2032,63,-1027,true).atmosphere().equals("110.0 atm"));
            check(Pressure.measure(h.suit,-64,45,32.8,true).depth()==12);
            check(new Pressure(89,100).mark()==17 && new Pressure(90,100).near() && !new Pressure(100,100).over()
                    && new Pressure(101,100).over() && new Pressure(2000,1200).mark()==21);
            System.out.println("PASS "+h.suit+" depth and pressure atlas, limit and ascend text, negative Y, dry reset and custom sea levels");
            System.out.println("PASS "+h.suit+" gauge levels 0-100, warning colors, texture bounds, clear center and 6 aspect ratios");
        }
        System.out.println("PASS oxygen display time, unsealed, Creative, near-empty and near-full rounding");
    }
    public static void main(String[] args)throws Exception{new HudTest().test();}
}
