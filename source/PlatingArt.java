import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Riveted 32px ship plates. Run with java PlatingArt.java from source/. */
public class PlatingArt {
    static int tint(int rgb, int v) {
        int result=0;
        for(int shift=0;shift<24;shift+=8)
            result |= Math.clamp(((rgb>>shift)&255)+v, 0, 255) << shift;
        return result;
    }
    static void plate(String name, int base, int pits, int edge, int seed) throws Exception {
        var img=new BufferedImage(32,32,BufferedImage.TYPE_INT_RGB);
        var rng=new Random(seed);
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            int wear=rng.nextInt(-6,7)+(y<4?6:y>26?-5:0);
            if(x==0||y==0) wear=-37;
            else if(y==1||x==1) wear=19;
            else if(x==31||y==31) wear=-17;
            img.setRGB(x,y,tint(base,wear));
        }
        for(int i=0;i<50;i++){
            int x=rng.nextInt(2,30), y=rng.nextInt(2,30);
            int shade=rng.nextInt(-10,8), w=rng.nextInt(1,5);
            for (int dx=0;dx<w && x+dx<30;dx++)
                img.setRGB(x+dx,y,tint(img.getRGB(x+dx,y),shade));
        }
        for(int i=0;i<15;i++){
            int x=rng.nextInt(2,30), y=rng.nextInt(2,30);
            if(i<8)y=(i%2==0?2:29);
            int count=rng.nextInt(1,8);
            for(int j=0;j<count;j++){
                img.setRGB(x,y,tint(pits,rng.nextInt(-10,9)));
                x=Math.clamp(x+rng.nextInt(-1,2),1,30);
                y=Math.clamp(y+rng.nextInt(-1,2),1,30);
            }
        }
        for(int x:new int[]{4,27}) for(int y:new int[]{4,27}){
            for(int i=2;i<rng.nextInt(4,11) && y+i<30;i++)
                img.setRGB(x,y+i,tint(img.getRGB(x,y+i),-9));
            img.setRGB(x,y+2,tint(base,-30));
            img.setRGB(x-1,y,tint(base,-20));img.setRGB(x+2,y,tint(base,-20));
            img.setRGB(x,y-1,tint(base,-15));img.setRGB(x,y+1,tint(edge,-18));
            img.setRGB(x,y,tint(edge,45));img.setRGB(x+1,y,edge);
            img.setRGB(x+1,y+1,tint(edge,-35));img.setRGB(x+1,y+2,tint(base,-35));
        }
        var dir=new File("res/assets/bellwake/textures/block");
        dir.mkdirs();
        ImageIO.write(img,"png",new File(dir,name+"_plating.png"));
    }
    public static void main(String[] args) throws Exception {
        plate("iron",0x344356,0x68524a,0x66747e,7104);
        plate("rusted",0x934932,0x5c3227,0xb66948,7232);
        plate("verdigris",0x397c76,0x665645,0x67a398,7371);
        plate("ivory",0xdecfb0,0xad8259,0xb19d7a,7431);
        plate("ochre",0xd59030,0x905834,0xeab555,7500);
    }
}
