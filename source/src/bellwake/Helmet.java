package bellwake;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import bellwake.Diving.Suit;

final class Helmet {
    static final int W=640,H=360,PW=192,PH=68,COLS=9;
    // The frame art remains 640 by 360. A larger drawing area keeps the rim
    // thinner while preserving the aspect of the corner slices and dials.
    static final int MIN_WIDTH=640, VIEW_HEIGHT=432;
    static final int X=9, Y=8, DEPTH_Y=Y+PH, LAMP_X=X+148, LAMP_Y=DEPTH_Y+8, SONAR_Y=DEPTH_Y+45;
    static final ResourceLocation CONSOLE=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/console.png");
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
    void rim(Canvas g,int w,int h){
        int a=136,b=100;
        for(int i=0;i<3;i++)for(int j=0;j<3;j++){
            if(i==1 && j==1)continue;
            g.sprite(frame,i==0?0:i==1?a:w-a,j==0?0:j==1?b:h-b,i==1?w-2*a:a,j==1?h-2*b:b,
                    i==0?0:i==1?a:W-a,j==0?0:j==1?b:H-b,i==1?W-2*a:a,j==1?H-2*b:b,W,H);
        }
    }

    void instruments(Canvas g,Oxygen air,String tool,Pressure pressure){
        int level=air.level();
        g.sprite(gauge,X,Y,PW,PH,(level%COLS)*PW,(level/COLS)*PH,PW,PH,PW*COLS,PH*12);
        int tone=level<=10?0xffff8166:switch(suit){
            case SOUNDER->0xff99ffe0;case BREAKER->0xffffd583;case LINEMAN->0xff9aefff;
        };
        if(air.sealed() && !air.creative() && air.capacity()>0){
            int digits=level==100?3:level>=10?2:1;
            g.text(level+"%",X+34-3*(digits+1),Y+45,26,8,tone);
        }else g.text("AIR",X+25,Y+45,23,8,0xffffda93);
        g.text(air.display(),X+106,Y+24,73,16,tone);
        g.text(tool,X+72,Y+48,108,11,0xfff6ebcf);

        int q=pressure.mark();
        int status=statusColor(pressure);
        g.sprite(DEPTH,X,DEPTH_Y,PW,44,(q%8)*PW,(3*suit.ordinal()+q/8)*44,PW,44,PW*8,44*9);
        g.text("DEPTH",X+11,DEPTH_Y+10,32,9,0xffffda93);
        g.text(pressure.meters(),X+48,DEPTH_Y+9,87,10,status);
        g.text(pressure.atmosphere(),X+11,DEPTH_Y+26,69,10,0xffdaeced);
        String label=pressure.over()?"ASCEND":pressure.near()?"LIMIT":!air.sealed()?"OPEN":"SAFE";
        g.text(label,X+88,DEPTH_Y+26,47,10,status);
    }

    int statusColor(Pressure pressure){
        if(pressure.over())return 0xffff7154;
        if(pressure.near())return 0xffffb13d;
        return switch(suit){
            case SOUNDER->0xff99ffe0;case BREAKER->0xffffd583;case LINEMAN->0xff9aefff;
        };
    }
}
