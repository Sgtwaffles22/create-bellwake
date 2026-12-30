import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Inventory sprites for the twelve wearable pieces. Draw at native resolution. */
class ArmorArt {
    static final int INK=0x13121e;
    static final int[] BRASS={0x592d21,0x9e5424,0xcf8535,0xffbf4b,0xffe69c,0xffffce};
    static final int[] TEAL={0x09252a,0x10504e,0x247d70,0x47ad90,0x8fe7b6,0xd5ffcb};
    static final int[] COPPER={0x41171c,0x832e20,0xc34c26,0xeb793a,0xffac59,0xffde91};
    static final int[] BLUE={0x10152c,0x202d53,0x354e81,0x567dbc,0x96bfdf,0xd6f5fa};
    static final int[] IVORY={0x58382c,0x906649,0xc39a66,0xf5d397,0xffefd1,0xffffef};
    static final int[] IRON={0x1a1825,0x35323e,0x5c5662,0x8c8888,0xccc9ba,0xfffae0};
    static final int[] HIDE={0x241522,0x472329,0x753d2b,0xae613a,0xea9b53,0xfdc685};
    static final int[] GLASS={0x87280e,0xd74c0a,0xf88708,0xffbb22,0xffff82,0xfffee2};
    final BufferedImage img=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
    final int[] paint,trim;
    final int type;
    ArmorArt(int suit){
        type=suit;
        paint=suit==0?TEAL:suit==1?COPPER:BLUE;
        trim=suit==1?COPPER:IVORY;
    }
    void dot(int x,int y,int c){img.setRGB(x,y,0xff000000|c);}
    void rect(int x,int y,int w,int h,int c){
        for(int i=x;i<x+w;i++)for(int j=y;j<y+h;j++)dot(i,j,c);
    }
    // A clipped plate with a lit upper left corner, reflected light and a dark foot.
    void plate(int x,int y,int w,int h,int bevel,int[] colors){
        for(int j=0;j<h;j++)for(int i=0;i<w;i++){
            int l=min(i,w-1-i),v=min(j,h-1-j);
            if(l+v<bevel)continue;
            int k=i<w/3?3:i<w*3/4?2:1;
            if(j>=h*3/4)k=max(1,k-1);
            if(i==0||j==0||l+v==bevel)k=i+j<(w+h)/2?4:2;
            if(j==h-1||i==w-1)k=0;
            if(i==1&&j==1)k=5;
            dot(x+i,y+j,colors[k]);
        }
    }
    void stud(int x,int y){
        rect(x,y,2,2,BRASS[0]);dot(x,y,BRASS[5]);dot(x+1,y,BRASS[3]);dot(x,y+1,BRASS[2]);
    }
    void pane(int x,int y,int w,int h,int clip){
        for(int j=0;j<h;j++)for(int i=0;i<w;i++){
            int edge=min(min(i,w-1-i),min(j,h-1-j));
            int d=min(i,w-1-i)+min(j,h-1-j)-clip;
            if(d<0)continue;
            int k=min(4,1+min(d,edge));
            if(i+j==w/3+1&&edge>0)k=5;
            if(j==0||i==w-1)k=0;
            dot(x+i,y+j,GLASS[k]);
        }
    }
    void helmet(){
        if(type==0){
            plate(4,5,20,22,3,paint);plate(7,3,14,4,1,paint);
            plate(3,7,22,5,1,paint);
            stud(5,8);stud(21,8);
            plate(2,11,23,13,1,BRASS);
            rect(3,13,21,9,BRASS[0]);pane(4,13,19,8,0);
            for(int x:new int[]{5,12,19}){stud(x,11);stud(x,21);}
            plate(23,16,5,4,1,IRON);plate(26,10,3,9,0,IRON);
            plate(23,5,7,8,1,BRASS);pane(24,6,5,5,1);
        }else if(type==1){
            for(int x:new int[]{3,22}){
                plate(x,4,7,18,2,IRON);plate(x+1,2,5,4,0,BRASS);
                for(int j=0;j<3;j++)rect(x,9+j*4,7,2,IRON[0]);
            }
            plate(6,6,20,21,2,COPPER);plate(9,4,14,4,2,COPPER);
            plate(5,9,22,17,1,COPPER);rect(6,12,20,11,INK);
            for(int x:new int[]{7,13,19}){
                pane(x,12,5,11,1);rect(x+2,15,1,5,GLASS[4]);
                rect(x+5,12,1,11,COPPER[2]);
            }
            for(int x:new int[]{6,12,18,24}){stud(x,9);stud(x,23);}
        }else{
            plate(23,8,6,17,1,BRASS);
            for(int j=0;j<4;j++)plate(24,11+3*j,6,3,0,COPPER);
            plate(3,4,23,23,2,BLUE);plate(6,3,17,3,0,BLUE);
            plate(2,11,3,8,0,BRASS);
            for(int x:new int[]{4,22})stud(x,6);
            plate(5,7,19,19,5,BRASS);
            pane(7,9,15,15,4);
            rect(14,9,1,15,BRASS[1]);rect(7,16,15,1,BRASS[1]);
            rect(13,10,1,5,BRASS[5]);rect(9,15,4,1,BRASS[5]);stud(14,16);
        }
        plate(type==0?4:6,25,20,5,1,type==2?IVORY:paint);
        stud(type==0?7:9,26);stud(type==0?19:21,26);
    }
    void belt(int y){
        plate(6,y,20,5,0,HIDE);
        for(int x:new int[]{8,22})plate(x,y,2,5,0,BRASS);
        plate(12,y-1,8,6,1,BRASS);
        rect(14,y+1,4,2,HIDE[0]);dot(17,y+1,BRASS[3]);
    }
    void chest(){
        for(int x:new int[]{3,22}){
            plate(x,8,7,11,1,type==1?HIDE:paint);
            plate(x-1,13,9,4,1,trim);
        }
        plate(6,6,20,21,2,paint);
        for(int side:new int[]{-1,1}){
            for(int i=0;i<9;i++){
                int x=side<0?10-i:21+i,y=4+(type==0?i/5:i/2);
                rect(x,y,1,7,paint[i==8?0:i<5?3:2]);
                dot(x,y,paint[i>5?3:4]);dot(x,y+6,trim[3]);dot(x,y+7,trim[0]);
                if(type==2&&i==4)rect(x,y,1,6,IVORY[4]);
            }
            stud(side<0?4:26,8);
            for(int i=0;i<15;i++){
                int x=side<0?8+i/4:21-i/4;
                rect(x,9+i,3,1,HIDE[0]);dot(x,9+i,HIDE[3]);dot(x+1,9+i,HIDE[2]);
            }
            if(type==1)plate(side<0?8:20,13,4,4,0,BRASS);
        }
        plate(9,3,14,7,2,type==2?IVORY:paint);rect(11,3,10,3,INK);
        rect(12,6,8,1,BRASS[2]);stud(10,7);stud(20,7);
        if(type==0){
            plate(13,12,6,6,1,BRASS);rect(14,13,4,4,TEAL[1]);rect(16,14,2,1,BRASS[4]);
        }else if(type==1){
            for(int j=0;j<3;j++)plate(13,11+3*j,6,3,0,COPPER);
        }else{
            plate(14,11,4,10,0,IVORY);plate(13,11,6,3,0,IVORY);
        }
        belt(23);
    }
    void leggings(){
        plate(5,5,22,11,2,paint);
        for(int x:new int[]{5,17}){
            plate(x,10,10,20,1,paint);
            if(type!=2){
                plate(x-1,9,12,9,2,paint);stud(x+1,14);stud(x+7,14);
            }else plate(x+1,11,7,2,0,BLUE);
            plate(x,19,10,5,1,trim);
            if(type==0)plate(x+3,20,4,7,0,IVORY);
            else {stud(x+1,20);stud(x+7,20);}
            rect(x+1,27,8,2,type==1?IRON[1]:paint[1]);
        }
        belt(3);
    }
    void boots(){
        for(int x:new int[]{4,19}){
            int[] toe=type==0?BRASS:type==1?IRON:BLUE;
            plate(x,6,11,21,1,paint);
            plate(x-1,4,13,6,1,type==0?BRASS:trim);
            stud(x+1,6);stud(x+8,6);
            plate(x,12,11,4,0,type==2?IVORY:HIDE);
            stud(x+6,13);
            plate(x-1,17,12,10,1,toe);
            plate(x-3,20,14,9,2,toe);
            rect(x-2,26,12,3,IRON[0]);
            for(int i=0;i<3;i++)rect(x-2+4*i,27,3,2,IRON[2]);
            if(type==0)for(int i=0;i<3;i++)plate(x-1+3*i,19,2,7,0,BRASS);
            else{stud(x,22);stud(x+6,22);}
        }
    }
    void save(String name)throws Exception{
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            if(img.getRGB(x,y)!=0)continue;
            for(int[] d:new int[][]{{-1,0},{1,0},{0,-1},{0,1}}){
                int c=img.getRGB(max(0,min(31,x+d[0])),max(0,min(31,y+d[1])));
                if(c!=0&&c!=(INK|0xff000000))dot(x,y,INK);
            }
        }
        ImageIO.write(img,"png",new File("res/assets/bellwake/textures/item/"+name+".png"));
    }
    public static void main(String[] args)throws Exception{
        String[] names={"sounder","breaker","lineman"};
        for(int i=0;i<3;i++)for(String slot:new String[]{"helmet","chestplate","leggings","boots"}){
            var a=new ArmorArt(i);
            switch(slot){
                case "helmet" -> a.helmet();
                case "chestplate" -> a.chest();
                case "leggings" -> a.leggings();
                case "boots" -> a.boots();
            }
            a.save(names[i]+"_"+slot);
        }
    }
}
