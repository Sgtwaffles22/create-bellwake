import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
/** Two hand-pixelled glass rims, shaded for the particle atlas. */
class BubbleArt {
    public static void main(String[] args)throws Exception{
        Path dir=Files.createDirectories(Path.of("res/assets/bellwake/textures/particle"));
        String[][] bubbles={{
            "     ++++++     ",
            "   +#======++   ",
            "  #==.. .  ..+  ",
            " +=.@@@.    ..+ ",
            " #.@@.       .+ ",
            "+=.@.         .+",
            "+=.@   .      .+",
            "+..          ..+",
            "+.            .+",
            "+.            .+",
            "+..          ..+",
            " +..        #.+ ",
            " +...     .#==+ ",
            "  ++....===++   ",
            "    ++====++    ",
            "      ++++      "
        },{
            "                ",
            "     ++++++     ",
            "   ++==###=+    ",
            "  +=..  .@@=+   ",
            "  +..    .@@=+  ",
            " +.       ..=+  ",
            " +.         .+  ",
            " +.         .+  ",
            " +.         .+  ",
            " +..        .+  ",
            "  +#..     .+   ",
            "  +=##.....=+   ",
            "   +======++    ",
            "     +++++      ",
            "                ",
            "                "
        }};
        for(int k=0;k<bubbles.length;k++){
            BufferedImage img=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
            for(int j=0;j<16;j++)for(int i=0;i<16;i++)
                img.setRGB(i,j,switch(bubbles[k][j].charAt(i)){
                    case '@'->0xffffffff;case '#'->0xeff1ffff;case '='->0xb5abebff;
                    case '+'->0x905ebacb;case '.'->0x4990d8ed;default->0;
                });
            ImageIO.write(img,"png",dir.resolve("exhale_"+k+".png").toFile());
        }
    }
}
