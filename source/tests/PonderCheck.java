package suitcheckmod;

import bellwake.DivingBell;
import java.util.*;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.WorldSectionElementImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Call frame after each Ponder tick, then finish at the end of a complete playback. */
public final class PonderCheck {
    final java.lang.reflect.Field selection=WorldSectionElementImpl.class.getDeclaredField("section");
    final java.lang.reflect.Method tip=Class.forName("bellwake.SwingRenderer").getDeclaredMethod("tutorialOffset",DivingBell.class,float.class);
    public PonderCheck() throws ReflectiveOperationException {selection.setAccessible(true);tip.setAccessible(true);}
    final Set<BlockPos> occupied=new HashSet<>();
    final Set<String> actors=new HashSet<>();
    Vec3 previous;
    double radius;
    int cabins;
    public void frame(PonderScene scene){
        occupied.clear();
        actors.clear();
        cabins=0;
        scene.forEachVisible(WorldSectionElement.class,section->{
            if(section.isEmpty())return;
            try{
                for(var p:(Selection)selection.get(section)){
                    if(!scene.getWorld().getBlockState(p).isAir() && !occupied.add(p.immutable()))
                        throw new AssertionError("overlapping sections at "+p);
                }
            }catch(IllegalAccessException e){throw new AssertionError(e);}
        });
        scene.forEachWorldEntity(Entity.class,e->{
            if(e.isRemoved())return;
            if(!actors.add(e.getType()+"/"+e.position()))throw new AssertionError("duplicate actor "+e);
            if(!(e instanceof DivingBell))return;
            if(++cabins>1)throw new AssertionError("duplicate bell");
            if(previous!=null && previous.distanceTo(e.position())>.45)
                throw new AssertionError("bell jump "+previous+" -> "+e.position());
            if(scene.getId().getPath().equals("swing_crane") || scene.getId().getPath().equals("telescopic_crane_boom")){
                var start=new Vec3(e.xOld,e.yOld,e.zOld);
                if(previous!=null && start.distanceTo(previous)>.00001)throw new AssertionError("crane reset "+start+" from "+previous);
                for(int i=0;i<=8;i++)try{
                    float partial=i/8f;
                    var delta=(Vec3)tip.invoke(null,e,partial);
                    var end=delta.add(6.5,6,6.5);
                    if(end.distanceTo(start.lerp(e.position(),partial))>1e-6 || delta.horizontalDistance()<3.998)
                        throw new AssertionError("truss and cabin diverged at "+partial+" "+end);
                }catch(ReflectiveOperationException error){throw new AssertionError(error);}
            }
            previous=e.position();
            radius=Math.max(radius,previous.x-6.5);
        });
    }
    public void finish(PonderScene scene){
        int reach=switch(scene.getId().getPath()){
            case "swing_crane" -> 4;
            case "telescopic_crane_boom" -> 6;
            default -> 0;
        };
        if(reach!=0 && (previous==null || previous.distanceTo(new Vec3(6.5,3,2.5))>.001 || Math.abs(radius-reach)>.001))
            throw new AssertionError("crane travel "+radius+" at "+previous);
    }
}
