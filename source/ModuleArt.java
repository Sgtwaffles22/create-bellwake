import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
public class ModuleArt{
 public static void main(String[] a)throws Exception{
 var img=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
 for(int y=0;y<32;y++)for(int x=0;x<32;x++){
 int u=x-15,v=y-15,i=Math.abs(u),j=Math.abs(v);
 double r=Math.hypot(u,v);
 int c=0;
 if(i<=13&&j<=12&&i+j<22){
 c=i==13||j==12||i+j==21?0x140f1c:i==12||j==11||i+j==20?(u+v<0?0xf4bc61:0x743e26):i==11||j==10?(v<0?0x994929:0xc48132):0x143948;
 if(i>9 && j<=5)c=j%3==1?0xab6832:0x49212a;
 if(i==9&&j==8)c=0xffe499;
 if(r<10)c=0x100f22;
 if(r<9)c=v<2?0xe39339:0x92431f;
 if(r<8)c=v<0?0xffffad:0xffbe50;
 if(r<7)c=0x133842;
 if(r<6)c=0x097584;
 if(r<5)c=v<=0?0x39ecdc:0x18b8b9;
 if(r<2.5||i==0&&j<=4||j==0&&i<=4)c=0xfdffda;
 if(u==-3&&v==-3)c=0xe3fcfe;
 }
 if(i<6&&j>=11&&j<15)c=i==5||j==14?0x170f17:i%3==0?0x613b28:v<0?0xffcf72:0xb26835;
 if(c!=0)img.setRGB(x,y,0xff000000|c);
 }
 ImageIO.write(img,"png",new File("res/assets/bellwake/textures/item/inspection_module.png"));
 }
}
