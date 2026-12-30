package bellwake;

import bellwake.Diving.Suit;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import java.util.*;
import javax.imageio.ImageIO;

public final class ParticleTest {
    static void test(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void message(Signals.Vent v,Suit suit,boolean start){
        test(v!=null && v.wearer()==13452 && v.suit()==suit && v.begin()==start,"message");
        var buffer=new FriendlyByteBuf(Unpooled.buffer());
        try{
            Signals.Vent.CODEC.encode(buffer,v);
            test(Signals.Vent.CODEC.decode(buffer).equals(v) && !buffer.isReadable(),"vent codec");
        }finally{buffer.release();}
    }
    static void cycle(Suit suit){
        var full=new Oxygen(256,600,true,false);
        var empty=new Oxygen(0,600,true,false);
        var regulator=new Regulator();var server=new Respiration();
        int period=Respiration.period(suit),start=Respiration.release(suit),perBreath=0;
        for(int i=0;i<period*3;i++){
            var cue=regulator.tick(suit,full);
            int phase=i%period;
            var m=server.update(13452,suit,true);
            if(phase==start)message(m,suit,true);else test(m==null,"extra message");
            test(cue.inhale()==(phase==0),"intake timing");
            int n=0;
            for(int side:new int[]{-1,1})n+=Exhaust.count(suit,cue.ventAge(),side);
            if(phase<start || phase>=start+Respiration.length(suit))test(n==0,"bubbles outside release");
            if(phase==start)test(n>0 && cue.ventAge()==0,"first bubble");
            if(i<period)perBreath+=n;
        }
        test(perBreath==switch(suit){case SOUNDER->13;case BREAKER->36;case LINEMAN->16;},"burst size");
        for(int i=0;i<=start;i++){regulator.tick(suit,full);server.update(13452,suit,true);}
        message(server.update(13452,suit,false),suit,false);
        for(int i=0;i<2*period;i++){
            test(regulator.tick(suit,empty).ventAge()==-1,"dry regulator");
            test(server.update(13452,suit,false)==null,"repeat cancel");
        }
        test(regulator.tick(suit,full).inhale(),"resupply");
        for(int i=0;i<=start;i++)server.update(13452,suit,true);
        message(server.update(13452,null,false),suit,false);
        test(server.update(13452,suit,true)==null,"fresh dive");
        var creative=new Oxygen(0,0,true,true);var clock=new Regulator();
        for(int i=0;i<start;i++)test(clock.tick(suit,creative).ventAge()<0,"creative intake");
        test(clock.tick(suit,creative).ventAge()==0,"creative release");
        System.out.println("PASS "+suit+" "+perBreath+" bubbles per exhale, audio sync, observer packet round trips, empty, resupply, removal and Creative");
    }
    static void placement(Suit suit){
        for(int pitch:new int[]{-90,-45,0,45,90})for(int yaw=0;yaw<360;yaw+=30){
            var f=Vec3.directionFromRotation(pitch,yaw);
            var r=Vec3.directionFromRotation(0,yaw+90);
            for(boolean swim:new boolean[]{false,true})for(boolean first:new boolean[]{false,true}){
                var feet=new Vec3(318,30,-520);var eye=feet.add(0,swim?.4:1.62,0);
                for(int side:new int[]{-1,1}){
                    if(suit==Suit.SOUNDER && side<0)continue;
                    var at=Exhaust.port(suit,side,feet,eye,f,r,1,swim,first).subtract(eye);
                    test(at.dot(r)*side>.21 && at.length()<1.35,"helmet attachment");
                    if(first)test(at.dot(f)>.3 && Math.abs(at.dot(r)/at.dot(f))<1,"camera port");
                }
            }
        }
        System.out.println("PASS "+suit+" vent positions in first and third person, straight up/down, turning and swimming");
    }
    static void sprites()throws Exception{
        var hashes=new HashSet<Integer>();
        for(String type:List.of("exhale","silt")){
            var json=AudioTest.load("particles/"+type+".json");
            for(var id:json.getAsJsonArray("textures")){
                try(var input=AudioTest.asset(id.getAsString().replace("bellwake:","textures/particle/")+".png")){
                    var image=ImageIO.read(input);
                    test(image.getWidth()==16 && image.getHeight()==16,"size");
                    int[] pixels=image.getRGB(0,0,16,16,null,0,16);
                    test(hashes.add(Arrays.hashCode(pixels)) && Arrays.stream(pixels).anyMatch(c->c>>>24==0)
                      && Arrays.stream(pixels).anyMatch(c->c>>>24>150),"sprite content");
                }
            }
        }
        test(hashes.size()==5,"sprite count");
        System.out.println("PASS two bubble rims and three silt sprites in particle manifests");
    }
    public static void main(String[] args)throws Exception{
        for(var suit:Suit.values()){cycle(suit);placement(suit);}
        sprites();
    }
}
