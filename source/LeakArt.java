import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Two tileable wave edges, three rivulets, one droplet and a brass leak indicator. */
class LeakArt {
    final BufferedImage sheet=new BufferedImage(512,256,BufferedImage.TYPE_INT_ARGB);
    void dot(int x,int y,int rgba){sheet.setRGB(x,y,rgba);}
    void rect(int x,int y,int w,int h,int c){
        for(int j=y;j<y+h;j++)for(int i=x;i<x+w;i++)dot(i,j,c);
    }
    void render() throws Exception {
        for(int x=0;x<512;x++){
            double t=x*PI/128;
            int crest=7+(int)round(2.8*sin(2*t)+1.5*sin(5*t)+sin(9*t));
            for(int y=crest;y<70;y++){
                int d=y-crest;
                dot(x,y,d==0?0xabe0ffff:d==1?0x9037c6d4:d==2?0x94265c76:
                    ((82+min(75,d*2))<<24)|(d<6?0x1782a2:0x074a6b));
            }
            if(sin(3*t)+cos(11*t)>.95)dot(x,crest+4,0x844adfe1);
            int line=82+(int)round(3*sin(t)+2*cos(4*t));
            dot(x,line,0x7947c5dd);
            if(sin(6*t)>.3)dot(x,line-1,0xa7abfbff);
            int u=x%256;
            if(u%37==13||u%49==18)rect(x,crest+8+u%11,2,2,0x88a7f5fa);
        }
        for(int n=0;n<3;n++)for(int y=0;y<144;y++){
            double t=y/143.0;
            int x=n*16+8+(int)round((sin(t*14+n*2)*2+cos(t*7+n))*sin(t*PI));
            int r=t<.46?1:t<.83?2:3;
            for(int i=-r;i<=r;i++){
                int rgb=i==-r?0xb2faff:i==r?0x032a44:i==0?0x2aaecb:0x12678b;
                int opacity=(int)((i==-r?172:112)*sqrt(t));
                dot(x+i,96+y,opacity<<24|rgb);
            }
        }
        for(int y=0;y<14;y++){
            int r=new int[]{0,1,1,2,2,3,4,4,5,5,5,4,3,2}[y];
            for(int x=-r;x<=r;x++)
                dot(58+x,96+y,x==-r?0xd289e4fb:x==r||y==13?0xd2092d4a:y>10?
                    0xd667e6e6:x<0?0x9d27a9ca:0xb40d6288);
        }
        rect(55,103,2,3,0xfaffffff);
        for(int i=0;i<4;i++){
            int c=new int[]{0xff171319,0xff8a4e27,0xffce8542,0xff0d2128}[i];
            for(int y=i;y<26-i;y++){
                int inset=i+max(0,4+i-min(y,25-y));
                rect(80+inset,96+y,63-inset*2,1,c);
            }
        }
        rect(85,98,49,1,0xffffce7c);
        rect(86,118,51,1,0xff502e27);
        sheet.getRaster().setRect(86,101,sheet.getSubimage(52,96,12,14).getRaster());
        ImageIO.write(sheet,"png",new File("res/assets/bellwake/textures/gui/helmet/leak.png"));
    }
    public static void main(String[] args)throws Exception{new LeakArt().render();}
}
