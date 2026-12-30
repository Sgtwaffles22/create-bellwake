package bellwake;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import bellwake.Diving.Suit;

final class Helmet {
    static final int W=640,H=360,PW=208,PH=76,COLS=9;
    // The frame art remains 640 by 360. A larger drawing area keeps the rim
    // thinner while preserving the aspect of the corner slices and dials.
    static final int MIN_WIDTH=640, VIEW_HEIGHT=432;
    static final int DEPTH_X=218, DEPTH_Y=8, LAMP_X=DEPTH_X, LAMP_Y=DEPTH_Y+45, SONAR_Y=85;
    private static final ResourceLocation CRACKS=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/cracks.png");
    static final ResourceLocation DEPTH=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/depth.png");
    final ResourceLocation frame, gauge;
    final Suit suit;
    Helmet(Suit suit){
        this.suit=suit;
        String path="textures/gui/helmet/"+suit.name().toLowerCase(Locale.ROOT);
        frame=ResourceLocation.fromNamespaceAndPath("bellwake",path+".png");
        gauge=ResourceLocation.fromNamespaceAndPath("bellwake",path+"_air.png");
    }
    static final Helmet[] DESIGNS={new Helmet(Suit.SOUNDER),new Helmet(Suit.BREAKER),new Helmet(Suit.LINEMAN)};
    interface Canvas {
        void sprite(ResourceLocation sheet,int x,int y,int w,int h,int u,int v,int sw,int sh,int tw,int th);
        void text(String value,int x,int y,int width,int size,int color);
    }
    // Work in virtual pixels. Match the screen aspect without distorting instruments or corner bevels.
    static int width(int w,int h){return Math.max(MIN_WIDTH,Math.round((float)w*VIEW_HEIGHT/h));}
    static int height(int w,int h){return Math.max(VIEW_HEIGHT,Math.round((float)h*MIN_WIDTH/w));}
    // Two edge strips per stage leave the center clear at every aspect ratio.
    static void glass(Canvas g,int w,int h,int stage){
        if(stage==0)return;
        int u=(stage-1)%2*512, v=(stage-1)/2*VIEW_HEIGHT;
        for(int side=0;side<2;side++)
            g.sprite(CRACKS,side*(w-256),0,256,h,u+side*256,v,256,VIEW_HEIGHT,1024,3*VIEW_HEIGHT);
    }
    void draw(Canvas g,int w,int h,Oxygen air,String tool){
        int a=136,b=100;
        for(int i=0;i<3;i++)for(int j=0;j<3;j++){
            if(i==1 && j==1)continue;
            g.sprite(frame,i==0?0:i==1?a:w-a,j==0?0:j==1?b:h-b,i==1?w-2*a:a,j==1?h-2*b:b,
                    i==0?0:i==1?a:W-a,j==0?0:j==1?b:H-b,i==1?W-2*a:a,j==1?H-2*b:b,W,H);
        }
        int level=air.level();
        g.sprite(gauge,9,6,PW,PH,(level%COLS)*PW,(level/COLS)*PH,PW,PH,PW*COLS,PH*12);
        int tone=level<=10?0xffff8166:switch(suit){
            case SOUNDER->0xff99ffe0;case BREAKER->0xffffd583;case LINEMAN->0xff9aefff;
        };
        switch(suit){
            case SOUNDER->{
                g.text(air.display(),127,33,72,17,tone);
                g.text(tool,94,59,106,13,0xfffff0ca);
            }
            case BREAKER->{
                g.text(air.display(),147,17,55,14,tone);
                g.text(tool,54,59,129,13,0xffffe3bb);
            }
            case LINEMAN->{
                g.text(air.display(),119,32,78,17,tone);
                g.text(tool,81,58,107,13,0xffe7f4ff);
            }
        }
    }

    int statusColor(Pressure pressure){
        if(pressure.over())return 0xffff7154;
        if(pressure.near())return 0xffffb13d;
        return switch(suit){
            case SOUNDER->0xff99ffe0;case BREAKER->0xffffd583;case LINEMAN->0xff9aefff;
        };
    }
    void depth(Canvas g,Pressure pressure,boolean sealed){
        int q=pressure.mark(),x=DEPTH_X,y=DEPTH_Y;
        int tone=statusColor(pressure);
        g.sprite(DEPTH,x,y,128,43,(q%11)*128,(2*suit.ordinal()+q/11)*43,128,43,128*11,43*6);
        g.text("DEPTH",x+9,y+8,30,9,0xffebdbb8);
        g.text(pressure.meters(),x+43,y+7,77,11,tone);
        g.text(pressure.atmosphere(),x+9,y+26,62,10,0xffdaeced);
        String label=pressure.over()?"ASCEND":pressure.near()?"LIMIT":!sealed?"OPEN":"SAFE";
        g.text(label,x+76,y+26,43,10,tone);
    }
}
