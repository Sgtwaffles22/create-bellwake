package bellwake;

import java.awt.image.BufferedImage;
import java.util.*;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;

/** Check the packaged instruments without a running game or a graphics context. */
public class VisorCheck implements Helmet.Canvas {
    private final Map<ResourceLocation,BufferedImage> sheets = new HashMap<>();
    private final Map<String,Integer> labels = new HashMap<>();
    private int width,height,air,mark;
    private Helmet design;

    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }

    private BufferedImage load(ResourceLocation id){
        try(var stream=getClass().getResourceAsStream("/assets/"+id.getNamespace()+"/"+id.getPath())){
            return ImageIO.read(stream);
        }catch(Exception e){throw new AssertionError(id.toString(),e);}
    }

    public void sprite(ResourceLocation id,int x,int y,int w,int h,int u,int v,int sw,int sh,int tw,int th){
        var image=sheets.computeIfAbsent(id,this::load);
        check(image.getWidth()==tw && image.getHeight()==th,"sheet size "+id);
        check(u>=0 && v>=0 && u+sw<=tw && v+sh<=th,"source "+id);
        check(x>=0 && y>=0 && x+w<=width && y+h<=height,"bounds "+id);
        if(id.equals(design.gauge)){
            check(u/Helmet.PW+v/Helmet.PH*Helmet.COLS==air,"air index");
            check(x+w<=width/3 && y+h<=Helmet.DEPTH_Y,"gauge placement");
        }
        if(id.equals(Helmet.DEPTH)){
            check(u/Helmet.PW+v/44%3*8==mark && v/132==design.suit.ordinal(),"depth index");
            check(x+w<=width/3 && y+h<=Helmet.SONAR_Y,"depth placement");
        }
    }

    public void text(String value,int x,int y,int limit,int size,int color){
        check(x>=0 && x+limit<=width/3 && y>=0 && y+size<height/2,"label "+value);
        labels.put(value,color);
    }

    void run(){
        for(Helmet h:Helmet.DESIGNS){
            design=h;
            var rim=sheets.computeIfAbsent(h.frame,this::load);
            for(int i=136;i<504;i++)for(int j=100;j<260;j++)
                check((rim.getRGB(i,j)>>>24)==0,"center");
            for(int[] d:new int[][]{{320,240},{1920,1080},{1280,800},{3440,1440},{900,1200},{5120,1440}}){
                width=Helmet.width(d[0],d[1]);height=Helmet.height(d[0],d[1]);
                check(Math.abs((double)width*d[1]/height/d[0]-1)<.003,"aspect");
                h.rim(this,width,height);
                for(int stage=1;stage<=6;stage++){
                    Helmet.glass(this,width,height,stage);
                    VisorLeak.water(this,width,height,stage,255);
                    VisorLeak.warning(this);
                }
                check(Helmet.SONAR_Y+26+4*17<=height-195,"echo / radar prompt overlap");
                for(air=0;air<=100;air++)for(mark=0;mark<=21;mark++){
                    var pressure=new Pressure(mark*90,1800);
                    var oxygen=new Oxygen(air,100,true,false);
                    labels.clear();
                    h.instruments(this,oxygen,"[V] Sonar  -2s",pressure);
                    check(labels.containsKey(air+"%") && labels.containsKey(oxygen.display()),"air");
                    check((labels.get(oxygen.display())==0xffff8166)==(air<=10),"low air");
                    check(labels.containsKey(mark==21?"ASCEND":mark>=18?"LIMIT":"SAFE"),"pressure");
                }
                for(var special:List.of(new Oxygen(0,0,false,false),new Oxygen(0,0,true,true),new Oxygen(0,0,true,false))){
                    labels.clear();air=special.level();mark=0;
                    h.instruments(this,special,"Hold a tool",new Pressure(0,100));
                    check(labels.containsKey(special.display()) && labels.containsKey(special.sealed()?"SAFE":"OPEN"),"special");
                }
            }
            System.out.println("PASS "+h.suit+" 101 air levels, 22 depth steps, 6 aspect ratios, 6 leak stages");
        }
    }
    public static void main(String[] args){new VisorCheck().run();}
}
