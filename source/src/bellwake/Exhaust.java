package bellwake;

import bellwake.Diving.Suit;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;

/** Vent positions use the wearable helmet's neck pivot and local head axes. */
final class Exhaust {
    static int count(Suit suit,int age,int side){
        if(age<0 || age>=Respiration.length(suit))return 0;
        return switch(suit){
            case SOUNDER -> side==1 && age%3==0 ? (age<9?2:1) : 0;
            case BREAKER -> age%3==0 ? (age<12 || age==18?2:1) : 0;
            case LINEMAN -> age%9==0 || age%9==2 ? 1 : 0;
        };
    }
    static Vec3 port(Suit suit,int side,Vec3 feet,Vec3 eye,Vec3 f,Vec3 right,
                     double scale,boolean swimming,boolean first){
        Vec3 up=right.cross(f);
        Vec3 pivot=eye.add(0,-.21*scale,0);
        if(first){
            // The camera stays at the eye while the third-person swimming model rotates.
            // Bring the small vents into view at the sides of the glass.
            double spread=suit==Suit.BREAKER?.326:suit==Suit.LINEMAN?.286:.302;
            return eye.add(right.scale(side*spread*scale)).add(f.scale(.385*scale)).add(up.scale(-.125*scale));
        }
        if(swimming){
            pivot=feet.add(f.scale(.407*scale)).add(up.scale(.30*scale));
            Vec3 forward=f;
            f=forward.subtract(up).scale(Math.sqrt(.5));
            up=forward.add(up).scale(Math.sqrt(.5));
        }
        Vec3 offset=switch(suit){
            case SOUNDER -> right.scale(.29).add(up.scale(.10)).add(f.scale(.36));
            case BREAKER -> right.scale(side*.28).add(up.scale(.04)).add(f.scale(.43));
            case LINEMAN -> right.scale(side*.34).add(up.scale(.237)).add(f.scale(.02));
        };
        return pivot.add(offset.scale(scale));
    }
    static void emit(Player p,Suit suit,int age,boolean first){
        if(age<0)return;
        int left=count(suit,age,-1),rightCount=count(suit,age,1);
        if(left+rightCount==0)return;
        float yaw=first?p.getYRot():p.getYHeadRot();
        Vec3 forward=Vec3.directionFromRotation(p.getXRot(),yaw);
        Vec3 right=Vec3.directionFromRotation(0,yaw+90);
        var rng=p.getRandom();
        for(int side=-1;side<=1;side+=2){
            int count=side>0?rightCount:left;
            if(count==0)continue;
            Vec3 start=port(suit,side,p.position(),p.getEyePosition(),forward,right,p.getScale(),p.isVisuallySwimming(),first);
            for(int i=0;i<count;i++){
                Vec3 at=start.add(rng.triangle(0,.028),rng.triangle(0,.022),rng.triangle(0,.028));
                BlockPos block=BlockPos.containing(at);
                var fluid=p.level().getFluidState(block);
                if(!fluid.is(FluidTags.WATER) || at.y>=block.getY()+fluid.getHeight(p.level(),block))continue;
                Vec3 velocity=right.scale(side*(.019+rng.nextDouble()*.018))
                    .add(forward.scale(.014+rng.nextDouble()*.014))
                    .add(rng.triangle(0,.008),suit==Suit.BREAKER?.042:.032,rng.triangle(0,.008));
                p.level().addParticle(Bellwake.EXHALE.get(),at.x,at.y,at.z,velocity.x,velocity.y,velocity.z);
            }
        }
    }
}
