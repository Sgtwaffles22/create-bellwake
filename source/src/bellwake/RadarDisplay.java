package bellwake;

import java.util.Comparator;
import java.util.List;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import static bellwake.RadarModule.*;

/** The top of the scope is always forward. Both channels share the same metres per pixel. */
final class RadarDisplay {
    private static final ResourceLocation ART=Bellwake.id("textures/gui/helmet/radar.png");
    static final int GOLD=0xffffcf62, MINT=0xff71ffe7, RED=0xffff795f;
    private static final int RADIUS=42;
    private static List<Mob> mobs=List.of();
    private static int mode;

    static boolean danger(Mob m){return m instanceof Enemy || m instanceof Dredgeback;}
    static boolean visible(Player p,Mob m){
        return p.level()==m.level() && m.isAlive() && !m.isInvisibleTo(p)
            && p.distanceToSqr(m)<=MOB_RANGE*MOB_RANGE;
    }

    static List<Mob> nearby(Player p){
        var list=p.level().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(MOB_RANGE),m->visible(p,m));
        list.sort(Comparator.comparing((Mob m)->!danger(m)).thenComparingDouble(p::distanceToSqr));
        return List.copyOf(list.subList(0,Math.min(LIMIT,list.size())));
    }

    static void tick(Player p){
        int next=p!=null && diving(p)?bands(p,false):0;
        if((next&MOB)==0)mobs=List.of();
        else if((mode&MOB)==0 || p.tickCount%5==0)mobs=nearby(p);
        if(p!=null && (next&ORE)==0)OreRadar.READINGS.remove(p);
        mode=next;
    }

    static int contacts(Player p){
        int mask=0;
        if((mode&ORE)!=0){
            var hits=ores(p);
            if(hits!=null)for(var hit:hits)
                if(hit.pos().distSqr(p.blockPosition())<=ORE_RANGE*ORE_RANGE){mask|=RadarAudio.MINERAL;break;}
        }
        if((mode&MOB)!=0)for(var m:mobs)
            if(visible(p,m))mask|=danger(m)?RadarAudio.DANGER:RadarAudio.ANIMAL;
        return mask;
    }

    static int channels(){return mode;}

    private static List<OreRadar.Deposit> ores(Player p){
        var reading=OreRadar.READINGS.get(p);
        if(reading==null || p.tickCount-reading.tick()>OreRadar.PERIOD+10
            || !reading.pulse().dimension().equals(p.level().dimension().location()))return null;
        return reading.pulse().hits();
    }

    static int right(double dx,double dz,double sin,double cos){
        return (int)Math.round((-dx*cos-dz*sin)*RADIUS/MOB_RANGE);
    }
    static int down(double dx,double dz,double sin,double cos){
        return (int)Math.round((dx*sin-dz*cos)*RADIUS/MOB_RANGE);
    }
    static String distance(Vec3 delta){
        long rise=Math.round(delta.y);
        return Math.round(delta.length())+"m Y"+(rise>=0?"+":"")+rise;
    }

    static void mark(Helmet.Canvas g,int cx,int cy,double sin,double cos,Vec3 d,int shape){
        int x=cx+right(d.x,d.z,sin,cos),y=cy+down(d.x,d.z,sin,cos);
        symbol(g,x-4,y-4,shape);
    }

    static void symbol(Helmet.Canvas g,int x,int y,int shape){
        g.sprite(ART,x,y,9,9,112+shape*10,112,9,9,224,144);
    }

    static void highlight(Helmet.Canvas g,int cx,int cy,double sin,double cos,Vec3 d){
        if(d==null)return;
        int x=cx+right(d.x,d.z,sin,cos),y=cy+down(d.x,d.z,sin,cos);
        g.sprite(ART,x-7,y-7,15,15,144,112,15,15,224,144);
    }

    static void row(Helmet.Canvas g,int x,int y,int shape,String label,String info,int color){
        g.sprite(ART,x,y,136,15,0,128,136,15,224,144);
        symbol(g,x+3,y+3,shape);
        g.text(label,x+15,y+3,info.isEmpty()?113:67,9,color);
        if(!info.isEmpty())g.text(info,x+85,y+3,47,9,0xffe7ede1);
    }

    static void dial(PoseStack pose,Helmet.Canvas g,int cx,int cy,float time){
        g.sprite(ART,cx-56,cy-56,112,112,0,0,112,112,224,144);
        pose.pushPose();
        pose.translate(cx,cy,0);
        pose.mulPose(Axis.ZP.rotationDegrees(time*6));
        g.sprite(ART,-56,-56,112,112,112,0,112,112,224,144);
        pose.popPose();
    }

    static void draw(PoseStack pose,Helmet.Canvas g,Player p,int height,float partial){
        if(mode==0)return;
        int cx=77,cy=height-139;
        // Tuck the key into the empty corner outside the circular scope.
        String hint=Visor.radarHint().getString();
        int width=Mth.clamp(hint.length()*5+6,44,74);
        g.sprite(ART,cx+36,cy-56,width,12,0,128,136,15,224,144);
        g.text(hint,cx+40,cy-54,width-8,8,0xffffda93);
        scope(pose,g,p,cx,cy,partial,true);
    }

    // The channel selector reuses the visor's contacts and never initiates another scan.
    static void scope(PoseStack pose,Helmet.Canvas g,Player p,int cx,int cy,float partial,boolean rows){
        if(mode==0 || p==null){
            g.sprite(ART,cx-56,cy-56,112,112,0,0,112,112,224,144);
            return;
        }
        dial(pose,g,cx,cy,p.tickCount%60+partial);
        double yaw=Math.toRadians(p.getViewYRot(partial)),sin=Math.sin(yaw),cos=Math.cos(yaw);
        Vec3 origin=p.getPosition(partial);
        int y=cy+56;
        if((mode&ORE)!=0){
            var deposits=ores(p);
            String label=Component.translatable(deposits==null?"bellwake.radar.scanning":"bellwake.radar.no_ores").getString();
            String info="";
            Vec3 nearest=null;
            if(deposits!=null)for(var hit:deposits){
                Vec3 delta=Vec3.atBottomCenterOf(hit.pos()).subtract(origin);
                if(hit.pos().distSqr(p.blockPosition())>ORE_RANGE*ORE_RANGE)continue;
                mark(g,cx,cy,sin,cos,delta,0);
                if(nearest==null || delta.lengthSqr()<nearest.lengthSqr()){
                    nearest=delta;
                    label=hit.block().getName().getString();
                    info=distance(delta);
                }
            }
            highlight(g,cx,cy,sin,cos,nearest);
            if(rows)row(g,cx-68,y,0,label,info,GOLD);
            y+=15;
        }
        if((mode&MOB)!=0){
            Mob first=null;
            for(int i=mobs.size()-1;i>=0;i--){
                Mob m=mobs.get(i);
                if(!visible(p,m))continue;
                first=m;
                mark(g,cx,cy,sin,cos,m.getPosition(partial).subtract(origin),danger(m)?2:1);
            }
            boolean alert=first!=null && danger(first);
            Vec3 target=first==null?null:first.getPosition(partial).subtract(origin);
            highlight(g,cx,cy,sin,cos,target);
            if(rows)row(g,cx-68,y,alert?2:1,first==null?Component.translatable("bellwake.radar.no_mobs").getString():
                first.getType().getDescription().getString(),target==null?"":distance(target),
                alert?RED:MINT);
        }
    }
}
