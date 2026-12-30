import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Prebake six cumulative visor fractures. Coordinates measure inward from each rim. */
class CrackArt {
    final BufferedImage sheet = new BufferedImage(1024,1296,BufferedImage.TYPE_INT_ARGB);
    Graphics2D g;

    // A dark lip against bright water and a broken, ice-blue reflection in the dark.
    void split(int intensity, int... xy) {
        for (int i=2; i<xy.length; i+=2) {
            int x=xy[i-2], y=xy[i-1], a=xy[i], b=xy[i+1];
            boolean steep=Math.abs(a-x)<Math.abs(b-y);
            int dx=steep?1:0, dy=steep?0:1;
            g.setColor(new Color(1,12,23,intensity*3/4));
            g.drawLine(x+dx,y+dy,a+dx,b+dy);
            int opacity=i%6==0?intensity*2/3:intensity;
            g.setColor(new Color(191,228,240,opacity));
            g.drawLine(x,y,a,b);
            if (intensity>125) {
                g.setColor(new Color(240,255,255,185));
                g.drawLine(x,y,x+(a-x)/4,y+(b-y)/4);
            }
        }
    }
    void chip(int x,int y,int a,int b,int c,int d) {
        g.setColor(new Color(170,227,246,34));
        g.fillPolygon(new int[]{x,a,c},new int[]{y,b,d},3);
    }
    void right(int n) {
        // First fracture starts at the forehead seal.
        chip(130,15,146,42,153,23);
        split(183,130,12,131,23,142,32,146,42,143,47,152,61,155,75,169,86);
        split(114,146,42,153,23,165,16);
        split(122,142,32,125,38,118,50,105,54,98,66);
        split(82,118,50,114,46,107,46);
        split(79,152,61,166,57,171,60,182,58);
        if(n<2)return;
        split(147,169,86,169,94,182,108,182,114,202,126,210,137);
        split(97,155,75,137,79,134,85,114,91,107,104);
        split(62,137,79,131,69,118,50);
        chip(155,75,137,79,144,68);
        split(83,182,108,196,103,206,105,219,102);
        if(n<3)return;
        split(161,12,287,48,282,64,267,81,266,95,253,110,252,128,238);
        split(121,64,267,67,248,81,237,80,226,86,217);
        split(92,81,266,89,282,99,288,100,300);
        split(74,48,282,57,298,55,309,67,321);
        chip(64,267,81,266,67,248);
        split(69,67,248,87,249,95,253);
        if(n<4)return;
        split(129,128,238,138,237,149,224,167,220,176,210,192,209,200,202);
        split(84,149,224,149,208,155,198,152,184);
        split(92,110,252,124,264,124,275,142,290,147,306);
        split(80,100,300,105,321,102,337,114,343,120,357);
        split(85,86,217,80,202,88,186,86,168,93,160);
        if(n<5)return;
        split(110,210,137,208,149,218,157,221,173,236,186);
        split(78,182,114,168,133,167,147,153,168,152,184);
        split(90,107,104,87,107,67,125,65,139,49,147,20,143);
        split(83,67,125,85,138,93,160);
        split(65,87,107,103,124,103,145,93,160);
        chip(87,107,67,125,85,138);
        split(137,178,420,179,402,172,390,181,373,164,361,163,346);
        split(89,181,373,196,366,201,352,214,345);
        if(n<6)return;
        split(119,163,346,147,306,162,296,163,279,185,268,190,254,212,245,227,225);
        split(85,185,268,202,276,210,290,228,301);
        split(80,176,210,182,235,190,254);
        split(82,152,184,134,181,120,169,93,160);
        split(75,120,357,147,348,163,346,184,339,191,316);
        split(92,172,390,140,387,126,369,120,357);
        split(66,200,202,220,207,229,201,236,186,245,179);
        chip(147,306,163,346,168,333);
        split(88,147,306,168,333,184,339);
    }
    void left(int n) {
        if(n<2)return;
        chip(44,319,76,304,63,292);
        split(174,13,311,44,319,59,307,76,304,92,289,109,288,121,277);
        split(119,44,319,63,292,65,279,78,266);
        split(108,76,304,84,320,100,329,101,340,113,353);
        split(80,92,289,94,271,108,262);
        if(n<3)return;
        split(127,121,277,139,259,141,247,163,232,168,223,187,216);
        split(103,141,247,127,223,130,206,121,199);
        split(77,109,288,125,307,145,310,160,326);
        split(94,113,353,111,369,119,381,113,395,128,422);
        split(65,84,320,75,349,76,362,65,370);
        if(n<4)return;
        split(151,13,150,53,144,66,154,86,155,96,168,113,171,124,185,121,199);
        split(101,86,155,92,141,109,129,113,117);
        split(98,66,154,65,175,81,191,77,210);
        split(76,96,168,91,178,81,191);
        split(69,124,185,143,183,154,174,174,168);
        chip(66,154,86,155,65,175);
        if(n<5)return;
        split(132,174,168,180,154,203,148,209,136,228,127);
        split(71,180,154,173,133,156,127,148,111);
        split(77,187,216,199,222,218,211,238,207);
        split(82,163,232,191,247,197,263,216,276);
        split(112,77,210,91,219,90,241,78,266,94,271);
        split(72,90,241,117,234,127,223);
        split(81,65,279,49,267,43,254,18,249);
        if(n<6)return;
        split(130,160,326,168,344,164,368,181,383,184,402,199,420);
        split(91,164,368,138,371,119,381);
        split(82,160,326,184,314,198,315,224,297,236,299);
        split(79,145,310,159,285,151,275,139,259);
        split(68,159,285,181,282,197,263);
        split(97,174,168,191,184,187,216);
        split(64,191,184,215,180,225,166,244,163);
        split(69,109,129,132,136,156,127);
        split(84,113,353,137,337,143,325,145,310);
        chip(113,353,137,337,119,381);
    }
    void render() throws Exception {
        for(int i=0;i<6;i++){
            var stage=new BufferedImage(512,432,BufferedImage.TYPE_INT_ARGB);
            g=stage.createGraphics();
            left(i+1);
            g.translate(511,0);
            g.scale(-1,1);
            right(i+1);
            g.dispose();
            sheet.getRaster().setRect(512*(i%2),432*(i/2),stage.getRaster());
        }
        ImageIO.write(sheet,"png",new File("res/assets/bellwake/textures/gui/helmet/cracks.png"));
    }
    public static void main(String[] args) throws Exception { new CrackArt().render(); }
}
