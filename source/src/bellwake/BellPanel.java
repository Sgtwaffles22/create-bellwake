package bellwake;

import net.minecraft.resources.ResourceLocation;
import java.util.function.ToIntFunction;

/** Pixel layout shared by the screen and the offline instrument preview. */
final class BellPanel {
    static final int W=304,H=220;
    static final int GOLD=0xffffce76, LIGHT=0xffffeed2, MINT=0xff73efcf;
    static final int[] METAL={0x343639,0xe4e2d3,0xffb212,0x315284,0x982635,0x44464e,0x65ac97,0x624089,0xa65330};
    static final int[] TRIM={0xc39953,0xb6c6cf,0xffe292,0xf2c974,0xe4b677,0xfc662f,0xf7e5ba,0xdad3ed,0xe48850};
    static final int[] LAMP={0xffab37,0x65dfff,0xfff4cf,0xffea9b,0xffb563,0xff5221,0x70ffe1,0xdc9aff,0xb2ff6c};
    interface Fill {void fill(int left,int top,int right,int bottom,int color);}
    private final Helmet.Canvas canvas;
    private final Fill fill;
    private final ToIntFunction<String> measure;
    BellPanel(Helmet.Canvas canvas,Fill fill,ToIntFunction<String> measure){
        this.canvas=canvas;this.fill=fill;this.measure=measure;
    }
    void rect(int x,int y,int w,int h,int color){fill.fill(x,y,x+w,y+h,0xff000000|color);}
    void rim(int x,int y,int w,int h,int high,int low,int face){
        rect(x,y,w,h,0x090c10);
        rect(x+1,y+1,w-2,h-2,low);
        rect(x+1,y+1,w-3,h-3,high);
        rect(x+2,y+2,w-4,h-4,face);
    }
    void label(String text,int cx,int y,int limit,int color){
        canvas.text(text,cx-Math.min(limit,measure.applyAsInt(text))/2,y,limit,8,color);
    }
    private void picture(String view,String id,int x,int y,int w,int h){
        var image=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/bell/"+view+"_"+id+".png");
        canvas.sprite(image,x,y,w,h,0,0,w*3,h*3,w*3,h*3);
    }
    void frame(int x,int y,String title){
        rim(x,y,W,H,0xa08a67,0x252023,0x484649);
        rim(x+4,y+4,W-8,H-8,0x17171b,0x92714b,0x1d242b);
        for(int dx:new int[]{8,W-14})for(int dy:new int[]{9,H-13}){
            rim(x+dx,y+dy,6,6,0xffdc87,0x654021,0xbe894a);
            rect(x+dx+1,y+dy+3,4,1,0x614125);
        }
        for(int i=0;i<3;i++){
            rect(x+21,y+10+i*4,43,2,0x0a1319);
            rect(x+W-64,y+10+i*4,43,2,0x0a1319);
        }
        rim(x+72,y+6,160,17,0xffdf90,0x70411f,0xd1a45f);
        label(title,x+W/2,y+11,150,0xff37201b);
    }
    static final int FAINT=0xffa7bdc4, ALERT=0xffff8267;
    static final int TAB_WIDTH=92, ROW_BUTTON=84;
    static int rowY(int slot){return 52+33*(slot%4);}
    static int tabX(int page){return 10+96*page;}
    private static final ResourceLocation CASE=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/bell/console.png");
    private void metal(int x,int y,int w,int h,int u,int v){
        canvas.sprite(CASE,x,y,w,h,u,v,w,h,512,256);
    }
    private void lamp(int x,int y,int color){
        rect(x-1,y-1,7,7,0x090e10);
        rect(x,y,5,5,color);
        rect(x+1,y,3,1,0xfff8de);
    }
    void console(int x,int y,String title,String role,String shaft,boolean powered){
        metal(x,y,W,H,0,0);
        label(title,x+152,y+13,91,0xff37201b);
        lamp(x+18,y+15,GOLD);
        label(role,x+56,y+13,59,LIGHT);
        lamp(x+219,y+15,powered?MINT:ALERT);
        label(shaft,x+257,y+13,60,powered?MINT:ALERT);
    }
    void station(int x,int y,String status,int color,int line,int total,String[] labels,String[] values,String hint){
        rim(x+14,y+38,276,47,0x161513,0x987746,0x071d23);
        label(status,x+152,y+47,256,color);
        for(int i=0;i<32;i++)rect(x+25+8*i,y+64,6,9,line*32>i*total?MINT:0x20414a);
        for(int i=0;i<3;i++){
            int left=x+14+93*i;
            rim(left,y+93,90,49,0x171c1d,0x827256,0x0b1a1e);
            label(labels[i],left+45,y+102,84,FAINT);
            label(values[i],left+45,y+121,80,LIGHT);
        }
        label(hint,x+152,y+154,265,FAINT);
    }
    void tab(int x,int y,int index,String name,boolean current,boolean focus){
        action(x,y,TAB_WIDTH,"",current,true,focus);
        metal(x+7,y+5,10,9,310+index*14,current?85:97);
        label(name,x+53,y+6,67,current?0xff37201b:focus?GOLD:LIGHT);
    }
    void gearRow(int x,int y,String name,String status,int ink,int percent){
        metal(x,y,284,31,0,221);
        canvas.text(name,x+38,y+6,144,8,LIGHT);
        lamp(x+38,y+18,ink);
        canvas.text(status,x+48,y+17,134,8,ink);
        if(percent>=0){
            rect(x+38,y+26,144,2,0x0b1116);
            if(percent>0)rect(x+38,y+26,Math.max(1,144*percent/100),2,ink);
        }
    }
    void reserve(int x,int y,String name,int seconds){
        int ink=seconds<20?ALERT:MINT;
        rim(x+10,y+186,111,25,0x090c10,0x3c4442,0x0b181f);
        canvas.text(name,x+16,y+190,28,8,GOLD);
        label(seconds+" / "+DivingBell.CAPACITY+" s",x+81,y+190,70,ink);
        for(int i=0;i<20;i++){
            int sx=x+16+5*i;
            rect(sx,y+201,4,5,0x26363a);
            int units=Math.clamp(seconds*80/DivingBell.CAPACITY-i*4,0,4);
            if(units>0)rect(sx,y+201,units,5,ink);
        }
    }
    void gauge(int x,int y,String title,String reading,float amount,boolean warning){
        int color=warning?ALERT:MINT;
        metal(x-29,y-29,59,59,309,5);
        label(title,x,y-36,88,GOLD);
        double angle=(Math.max(0,Math.min(1,amount))-.5)*Math.PI*1.5;
        for(int r=-3;r<=15;r++)rect(x+(int)Math.round(Math.sin(angle)*r),
            y-(int)Math.round(Math.cos(angle)*r),2,2,color);
        rim(x-3,y-3,7,7,0xffdf95,0x69431e,0xb88642);
        rim(x-33,y+16,66,14,0x98713b,0x432c1b,0x061113);
        label(reading,x,y+19,59,color);
    }
    void switchButton(int x,int y,String name,boolean on,boolean focus){
        rim(x,y,ROW_BUTTON,20,focus?LIGHT:on?0x7cd6b8:0x77838a,0x141417,on?0x14403c:0x303c43);
        label(name,x+30,y+6,50,focus?GOLD:LIGHT);
        rim(x+56,y+4,24,12,0x0a1113,0x65716e,0x091517);
        int knob=x+(on?68:57);
        rim(knob,y+5,11,10,0xffd883,0x76431e,0xc5893c);
        rect(knob+4,y+7,1,6,0x53351c);
        rect(knob+6,y+7,1,6,0x53351c);
        rect(x+(on?59:70),y+8,7,4,on?MINT:0x536065);
    }
    void emergency(int x,int y,String name,boolean confirm,boolean focus){
        rim(x,y,ROW_BUTTON,20,focus?LIGHT:0xf18b5d,0x531f18,confirm?0xc34428:0x702e24);
        for(int i=0;i<3;i++)rect(x+5,y+5+i*4,3,2,0xffbc72);
        label(name,x+45,y+6,68,LIGHT);
    }
    void plate(int x,int y,String title,String id,String name,String status,boolean current){
        frame(x,y,title);
        rim(x+10,y+27,108,159,0x916339,0x574632,0x0a171e);
        picture("assembly",id,x+12,y+29,104,130);
        rect(x+15,y+159,98,1,0x835d36);
        label(name,x+64,y+163,98,LIGHT);
        label(status,x+64,y+174,98,current?MINT:GOLD);
    }
    void option(int x,int y,int i,String id,boolean current,boolean selected,boolean focus){
        int edge=focus?LIGHT:selected?GOLD:current?MINT:0xff625946;
        rim(x,y,56,51,edge,edge,0x0a131a);
        picture("detail",id,x+2,y+2,52,42);
        rect(x+2,y+45,23,4,METAL[i]);
        rect(x+26,y+45,15,4,TRIM[i]);
        rect(x+42,y+45,12,4,LAMP[i]);
        if(current){
            rect(x+2,y+2,11,10,0x0a211f);
            for(int k=0;k<3;k++)rect(x+4+k,y+6+k,2,2,MINT);
            for(int k=0;k<5;k++)rect(x+6+k,y+8-k,2,2,MINT);
        }
    }
    void action(int x,int y,int w,String name,boolean apply,boolean enabled,boolean focus){
        boolean brass=apply && enabled;
        rim(x,y,w,20,focus?LIGHT:brass?GOLD:0x716c60,0x2f261c,
            brass?(focus?0xffda82:0xd5a352):focus?0x415258:0x293439);
        if(enabled){
            rect(x+2,y+2,w-4,1,brass?0xf7c56e:0x506067);
            rect(x+2,y+17,w-4,1,brass?0xa96d2e:0x182229);
        }
        if(!name.isEmpty())label(name,x+w/2,y+6,w-8,!enabled?FAINT:brass?0xff301e14:focus?GOLD:LIGHT);
    }
}
