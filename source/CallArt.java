import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Brass speaking trumpet with a verdigris pressure chamber and a leather grip. */
class CallArt {
    static BufferedImage image=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
    static Graphics2D g=image.createGraphics();
    static void box(int x,int y,int w,int h,int c){
        g.setColor(new Color(c));
        g.fillRect(x,y,w,h);
    }
    static final int ink=0x25161b,shadow=0x6c3323,copper=0xb85b28,gold=0xf6aa3e,
        gleam=0xffed99,deep=0x123039,sea=0x146461,aqua=0x38b8a8;
    static void band(int x,int y,int w,int h){
        box(x,y,w,h,ink);box(x+1,y+1,w-2,h-2,shadow);
        box(x+1,y+1,w-2,h-4,copper);box(x+1,y+1,w-2,2,gold);box(x+1,y+2,w-2,1,gleam);
        box(x+1,y+h-3,w-2,1,gold);
    }
    public static void main(String[] args)throws Exception{
        box(5,16,6,14,ink);box(6,17,4,12,shadow);
        for(int y=19;y<=26;y+=3){box(6,y,4,1,ink);box(6,y+1,2,1,copper);}
        band(4,26,8,5);
        band(1,10,10,7);band(0,9,4,9);
        // Flared bell and rolled rim.
        for(int i=0;i<11;i++){
            int r=3+i*i/13;
            box(17+i,13-r,1,2*r+1,ink);
            box(17+i,14-r,1,2*r-1,shadow);
            box(17+i,14-r,1,r+1,copper);
            box(17+i,14-r,1,1+r/3,gold);
            box(17+i,15-r,1,1,gleam);
            box(17+i,11+r,1,1,copper);
        }
        band(26,2,5,23);box(27,3,1,20,gold);box(28,6,1,6,gleam);
        band(7,7,13,13);band(10,4,6,5);
        box(9,8,9,11,deep);box(8,9,11,9,ink);box(9,10,9,7,sea);
        box(10,9,7,9,sea);box(10,10,7,1,aqua);box(10,11,1,4,aqua);
        for(int x=11;x<17;x+=2){box(x,12,1,4,deep);box(x,12,1,1,ink);}
        box(13,11,1,6,deep);box(10,11,1,1,gleam);
        ImageIO.write(image,"png",new File("res/assets/bellwake/textures/item/dredgeback_call.png"));
    }
}
