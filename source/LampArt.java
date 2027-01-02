import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Recessed headlamp lens. The client draws the bound key below it. */
class LampArt {
    public static void main(String[] args)throws Exception{
        Path path=Files.createDirectories(Path.of("res/assets/bellwake/textures/gui/helmet"));
        for(boolean lit:new boolean[]{false,true}){
            var im=new BufferedImage(30,14,BufferedImage.TYPE_INT_ARGB);
            var g=im.createGraphics();
            g.setColor(new Color(lit?0xffc368:0x648384));
            g.fillRect(1,5,5,5);g.fillRect(4,3,6,9);g.fillRect(7,1,5,13);
            g.setColor(new Color(lit?0xfff5bf:0xc5dad5));g.fillRect(10,2,2,11);
            if(lit){
                for(int j=0;j<2;j++){
                    g.drawLine(16,4+j,25,j);g.drawLine(16,9+j,25,12+j);
                    g.drawLine(16,6+j,28,6+j);
                }
            }else g.fillRect(18,6,7,2);
            g.dispose();ImageIO.write(im,"png",path.resolve("lamp_"+(lit?"on":"off")+".png").toFile());
        }
    }
}
