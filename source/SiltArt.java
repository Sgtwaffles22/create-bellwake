import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Random;
import javax.imageio.ImageIO;

/** Original irregular pixel clusters. The renderer supplies the seabed tint and animation. */
class SiltArt {
    public static void main(String[] args)throws Exception{
        Path dir=Files.createDirectories(Path.of("res/assets/bellwake/textures/particle"));
        int[][][] lobes={
            {{6,8,6,5},{10,6,4,4},{10,10,3,4}},
            {{7,8,4,6},{5,5,4,3},{11,9,4,5}},
            {{6,10,5,4},{9,6,4,5},{4,6,3,4},{12,9,3,3}}
        };
        for(int k=0;k<lobes.length;k++){
            Random rng=new Random(481+k);
            var image=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<16;y++)for(int x=0;x<16;x++){
                double base=0;
                for(int[] l:lobes[k]){
                    double dx=(x+.5-l[0])/l[2],dy=(y+.5-l[1])/l[3];
                    base=Math.max(base,1-dx*dx-dy*dy);
                }
                double density=base*(.7+.22*rng.nextDouble());
                if(base>0 && rng.nextInt(12)==0)density*=.3;
                if(x>0 && x<15 && y>0 && y<15 && rng.nextInt(19)==0)density=.95;
                int alpha=Math.min(255,32*(int)Math.round(8*density));
                image.setRGB(x,y,(alpha<<24)|0xffffff);
            }
            ImageIO.write(image,"png",dir.resolve("silt_"+k+".png").toFile());
        }
    }
}
