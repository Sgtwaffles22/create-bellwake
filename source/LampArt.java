import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Inset brass switch and indicator. The key label is drawn by the client. */
class LampArt {
    public static void main(String[] args)throws Exception{
        Path path=Files.createDirectories(Path.of("res/assets/bellwake/textures/gui/helmet"));
        for(boolean lit:new boolean[]{false,true}){
            var im=new BufferedImage(62,26,BufferedImage.TYPE_INT_ARGB);
            var g=im.createGraphics();
            int bright=lit?0xfff0af:0x718587;
            box(g,0,0,62,22,0x120f16);box(g,4,0,54,26,0x120f16);box(g,2,0,58,24,0x120f16);
            box(g,2,0,58,21,0x9c6937);box(g,5,21,52,3,0x714228);box(g,4,21,54,1,0xe3b05e);
            box(g,4,0,54,20,0x112129);box(g,6,19,50,2,0x112129);box(g,30,4,1,14,0x81502e);
            box(g,7,7,3,8,bright);box(g,9,5,4,12,bright);box(g,13,4,3,14,bright);
            box(g,14,5,2,10,lit?0xffffff:0xa6a698);
            if(lit){
                box(g,18,10,9,2,bright);
                for(int i=0;i<3;i++){box(g,18+i*2,6-i,3,2,bright);box(g,18+i*2,14+i,3,2,bright);}
            }else box(g,20,10,4,2,0x516469);
            g.dispose();ImageIO.write(im,"png",path.resolve("lamp_"+(lit?"on":"off")+".png").toFile());
        }
    }
    static void box(Graphics2D g,int x,int y,int w,int h,int c){g.setColor(new Color(c));g.fillRect(x,y,w,h);}
}
