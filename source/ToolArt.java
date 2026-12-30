import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Bellwake handheld sprites. Run java ToolArt.java from source/. */
public final class ToolArt {
    private static final int SIZE = 32;
    private static final int INK = 0x14141d;
    // Each ramp runs from the reflected lower edge to the polished upper bevel.
    private static final int[] GOLD = {0x593224,0x9d5624,0xd68a36,0xffc154,0xffed9d};
    private static final int[] IRON = {0x252534,0x464551,0x787b83,0xb5c2c0,0xeff3e1};
    private static final int[] RUST = {0x501e1b,0x8b371f,0xc65a29,0xeb8340,0xffbc65};
    private static final int[] JADE = {0x0e322f,0x17544f,0x398371,0x69c39a,0xb0f9ca};
    private static final int[] INDIGO = {0x161e36,0x253354,0x364e7f,0x6389af,0xa8cdde};
    private static final int[] ARC = {0x0d4b79,0x148aba,0x31d8f5,0x92fdff,0xfbfffa};
    private static final int[] BONE = {0x694039,0x98735a,0xc6ae88,0xf4deb4,0xffffe0};
    private final BufferedImage sprite = new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
    void dot(int x,int y,int c) { sprite.setRGB(x,y,0xff000000|c); }

    // Coordinates run up the handle and across it. Half steps land exactly
    // on alternate diagonal rows, so small parts never get antialiased.
    void band(double start,double end,double center,double r,int[] ramp) {
        for(int y=1;y<31;y++) for(int x=1;x<31;x++){
            double t=(31+x-y)*.5, d=(x+y-31)*.5-center;
            if(t<start||t>end||abs(d)>r)continue;
            int tone=d<=-r+.4?3 : d<=-.35*r?4 : d<=.12*r?3 : d<=.51*r?2 : d<=.82*r?1 : 0;
            if(t==start||t==end)tone=max(0,tone-2);
            dot(x,y,ramp[tone]);
        }
    }
    void grip(int[] enamel) {
        band(3,12,0,1.5,IRON);
        for(int i=4;i<=10;i+=2)band(i-.5,i+.5,0,1.5,enamel);
        band(2.5,4.5,0,2,GOLD);
        band(5,5,0,2,new int[]{INK,INK,INK,INK,INK});
    }
    void bolt(int x,int y){
        for(int j=-2;j<=2;j++)for(int i=-2;i<=2;i++)if(i*i+j*j<=5)
            dot(x+i,y+j,i*i+j*j>2?IRON[i+j<0?1:0]:GOLD[i+j==0?2:i+j<0?4:1]);
        dot(x,y,GOLD[0]);
    }
    void sonar(){
        grip(JADE);
        band(8.5,12,0,2.5,IRON);
        band(9,11,0,3,GOLD);
        band(10.5,14,0,3.5,JADE);
        // Eight-faced casing, shadowed lip and recessed circular glass.
        for(int y=1;y<=24;y++) for(int x=7;x<=30;x++){
            int i=x-19,j=y-12;
            int edge=max(max(abs(i),abs(j)),abs(i)+abs(j)-4);
            double r=hypot(i,j);
            boolean high=i+j<0;
            if(edge>10)continue;
            int c;
            if(edge==10)c=JADE[high?2:0];
            else if(edge==9)c=GOLD[high?4:2];
            else if(edge==8)c=GOLD[high?2:1];
            else if(r>7.5)c=GOLD[0];
            else {
                c=high?0x0c332c:0x0c4940;
                if(abs(r-5.3)<.44||abs(r-2.85)<.5)c=0x337866;
                if(i==0||j==0)c=JADE[1];
                if(i>0&&j<0&&-j<=i)c=(-j>=i*.49)?0x72c97d:0x398a65;
                if(r>=6.3&&(i==0||j==0||abs(i)==abs(j)))c=GOLD[3];
            }
            dot(x,y,c);
        }
        for(int x:new int[]{9,29}){
            for(int i=-1;i<=1;i++) for(int j=-2;j<=2;j++)
                dot(x+i,12+j,j==-2||j==2?GOLD[0]:i==0?GOLD[j>0?2:4]:GOLD[1]);
        }
        for(int i=1;i<=4;i++) {
            dot(19+i,13-i,GOLD[2]);
            dot(19+i,12-i,GOLD[4]);
        }
        for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++)
            dot(19+i,12+j,abs(i)+abs(j)>1?GOLD[0]:GOLD[i+j>=0?2:4]);
        dot(19,12,0xfff3b9);
        dot(15,10,0xb2ffcf);dot(16,10,JADE[3]);dot(18,16,0xffc763);
        dot(22,14,0x9bf5bd);
        for(int i=0;i<3;i++){dot(12+i,8-i,JADE[3]);dot(23+i,19-i,GOLD[3]);}
    }
    // One hooked jaw with notched teeth. Mirror around the axis of the ram.
    void jaws(){
        String[] rows={
            "        WWWW",
            "       WHHHHH",
            "      WHSMSHS",
            "     WHSMMSH",
            "    WHSMD M",
            "   WHSMDSH",
            "  WHSMD",
            " WHSMDMH",
            "WHSMD",
            "HHSMDS",
            "HSMMD",
            "MSMD",
            "DMM"
        };
        for(int j=0;j<rows.length;j++)for(int i=0;i<rows[j].length();i++){
            int k="DMSHW".indexOf(rows[j].charAt(i));
            if(k<0)continue;
            int x=11+i,y=1+j;
            dot(x,y,IRON[k]);
            dot(31-y,31-x,IRON[k==4?3:k]);
        }
    }
    void hydraulicClaw(){
        grip(RUST);
        band(8,16,0,3,IRON);
        for(int side:new int[]{-1,1}){
            band(10,15,2.5*side,1,GOLD);
            band(5.5,11.5,2.5*side,1.5,RUST);
            band(10,11.5,2.5*side,1.5,GOLD);
        }
        band(5.5,10,0,2,RUST);
        band(6,8,0,.5,IRON);
        band(13,16,0,4,IRON);
        // Warning stripes on the lower face of the head.
        for(int x=10;x<=19;x++) for(int y=11;y<=21;y++){
            int t=31+x-y,d=x+y-31;
            if(t>=26&&t<=30&&abs(d)<=6)dot(x,y,(x+1)%3==0?INK:GOLD[t==30?4:3]);
        }
        jaws();
        bolt(12,12);bolt(19,19);
    }
    void repairFork(){
        grip(INDIGO);
        band(8,19,0,1.5,IRON);
        band(6.5,13,0,2.5,INDIGO);
        for(int n=0;n<5;n++)band(7+n,8+n,0,2.5,RUST);
        band(6,7,0,3,GOLD);
        band(12,13.5,0,3,GOLD);
        for(int side:new int[]{-1,1}){
            band(7.5,12,side*2.5,.5,BONE);
            band(17,25,side*4,1,IRON);
            band(23,24.5,side*4,1.5,GOLD);
            band(24.5,25.5,side*4,1,ARC);
        }
        band(15.5,18,0,5.5,GOLD);
        band(17,18,0,5,BONE);
        for(int side:new int[]{-1,1})band(17.5,19,side*4,1.5,GOLD);
        for(int n=0;n<4;n++){
            int x=8+n,y=23-n;
            dot(x-1,y,RUST[4]);dot(x,y-1,RUST[3]);
            dot(x,y+1,RUST[2]);dot(x+1,y,RUST[1]);
            dot(x,y,ARC[n%2==0?3:1]);
        }
        // Cyan contact tips and a white-hot zigzag between the electrodes.
        int[][] trace={{21,2},{22,2},{23,2},{24,2},{25,2},{25,3},{24,4},{24,5},
                       {23,6},{24,6},{25,6},{26,5},{27,5},{28,5},{28,6},{27,7},{27,8},{28,9},{29,10}};
        for(int[] p:trace) {
            dot(p[0]+1,p[1],ARC[1]);dot(p[0],p[1]+1,ARC[2]);
        }
        for(int[] p:trace)dot(p[0],p[1],ARC[4]);
    }
    void export(String id)throws Exception{
        // A single dark outline separates the silhouette from pale inventory slots.
        boolean[][] edge=new boolean[SIZE][SIZE];
        for(int y=1;y<31;y++)for(int x=1;x<31;x++)if(sprite.getRGB(x,y)!=0){
            edge[x-1][y]=edge[x+1][y]=edge[x][y-1]=edge[x][y+1]=true;
        }
        for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)
            if(edge[x][y]&&sprite.getRGB(x,y)==0)dot(x,y,INK);
        var assets=Path.of("res/assets/bellwake");
        ImageIO.write(sprite,"png",assets.resolve("textures/item/"+id+".png").toFile());
    }
    public static void main(String[] args)throws Exception{
        var sonar=new ToolArt(); sonar.sonar(); sonar.export("sonar");
        var claw=new ToolArt(); claw.hydraulicClaw(); claw.export("hydraulic_claw");
        var fork=new ToolArt(); fork.repairFork(); fork.export("repair_fork");
    }
}
