package bellwake;

import net.minecraft.resources.ResourceLocation;

/** Water on the inside of the lens. The frame, instruments and hotbar draw over it. */
final class VisorLeak {
    private static final ResourceLocation WATER=ResourceLocation.fromNamespaceAndPath(
        "bellwake","textures/gui/helmet/leak.png");
    // Positions on CrackArt's edge strips, measured from the left (+) or right (-).
    private record Source(int x,int y) {}
    private static final Source[] SOURCES={
        new Source(-146,42),new Source(92,289),new Source(-95,253),
        new Source(96,168),new Source(-168,133),new Source(174,168)
    };

    static void water(Helmet.Canvas g,int w,int h,int stage,int ticks){
        int surface=h-25-stage*(stage+1);
        for(int i=0;i<stage;i++){
            Source source=SOURCES[i];
            int x=source.x>0?source.x:w-1+source.x, y=source.y*h/Helmet.VIEW_HEIGHT;
            int period=84-7*stage+i*3;
            int phase=Math.floorMod(ticks+i*37,period);
            // Bead at the split, then accelerate down the lens leaving a thinning trail.
            float t=phase/(float)(period-1);
            int travel=Math.round((surface+6-y)*t*t);
            int width=5+stage;
            int length=Math.min(42+stage*18,travel);
            if(length>0)g.sprite(WATER,x-width/2,y+travel-length,width,length,
                16*(i%3),96,16,144,512,256);
            int size=5+stage;
            g.sprite(WATER,x-size/2,y+travel-size/2,size,size+2,52,96,12,14,512,256);
            g.sprite(WATER,x-2,y-2,5,6,52,96,12,14,512,256);
        }
        // Scroll two seamless ripples in opposite directions.
        for(int x=0;x<w;x+=256){
            int span=Math.min(256,w-x);
            g.sprite(WATER,x,surface,span,h-surface,ticks&255,0,span,h-surface,512,256);
            g.sprite(WATER,x,surface+2,span,14,(-2*ticks)&255,76,span,14,512,256);
        }
    }
    static void warning(Helmet.Canvas g){
        int x=Helmet.X+Helmet.PW-63,y=Helmet.SONAR_Y;
        g.sprite(WATER,x,y,63,26,80,96,63,26,512,256);
        g.text("LEAK",x+20,y+7,36,12,0xffffbf77);
    }
}
