package bellwake;

import bellwake.Diving.Suit;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import java.util.Locale;
import java.util.function.Consumer;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import static bellwake.WorkshopScenes.stack;

/** Each lane demonstrates the suit's passive movement before the pressure drill. */
final class SuitScenes {
    private final WorkshopScenes w;
    private final CreateSceneBuilder s;
    private final ElementLink<EntityElement> diver;
    private final Suit suit;
    private final Selection scale;
    private Vec3 feet;

    static void show(SceneBuilder b, SceneBuildingUtil u, Suit suit) {
        var lesson=new SuitScenes(b,u,suit);
        switch (suit) {
            case SOUNDER -> lesson.sounder();
            case LINEMAN -> lesson.lineman();
            case BREAKER -> lesson.breaker();
        }
        lesson.pressure();
    }

    private SuitScenes(SceneBuilder b, SceneBuildingUtil u, Suit suit) {
        this.suit=suit;
        String id=suit.name().toLowerCase(Locale.ROOT);
        String title=switch (suit) {
            case SOUNDER -> "Sounder • Swimming between wrecks";
            case LINEMAN -> "Lineman • Holding depth for repairs";
            case BREAKER -> "Breaker • Mining on the seabed";
        };
        w=new WorkshopScenes(b,u,7,id+"_dive",title);
        s=w.scene;
        // The exercise lane has no pressure scale until the rating demonstration.
        scale=u.select().fromTo(5,1,4,5,6,4);
        s.world().showSection(u.select().layersFrom(1).substract(scale),Direction.DOWN);
        s.idle(18);
        Vec3 start=switch (suit) {
            case SOUNDER -> new Vec3(5.5,2.6,2.5);
            case LINEMAN -> new Vec3(2.5,1.2,2.5);
            case BREAKER -> new Vec3(3.5,4,2.5);
        };
        feet=start;
        diver=s.world().createEntity(level -> DiveScenes.diver(level,id,start.x,start.y,start.z,145));
        s.idle(10);
        explain(eyes(),"Wear all four matching pieces. Keep a charged Create backtank in your inventory for air.",101);
    }

    private BlockPos eyes() { return BlockPos.containing(feet.add(0,1.6,0)); }

    private void explain(BlockPos pos, String caption, int duration) {
        w.note(pos,caption,duration);
        s.idle(duration+5);
    }

    private void pose(Consumer<ArmorStand> action) {
        s.world().modifyEntity(diver,e -> action.accept((ArmorStand)e));
    }

    private float bearing=145;
    private void face(float yaw) {
        float turn=net.minecraft.util.Mth.wrapDegrees(yaw-bearing);
        int ticks=Math.max(8,(int)Math.ceil(Math.abs(turn)/9));
        for(int i=1;i<=ticks;i++){
            float heading=bearing+turn*(float)WorkshopScenes.ease(i,ticks);
            pose(stand -> {
                stand.setYRot(heading);
                stand.yBodyRot=heading;
                stand.setYHeadRot(heading);
            });
            s.idle(1);
        }
        bearing+=turn;
    }

    private void move(double x, double y, int ticks, boolean kicking) {
        Vec3 end=new Vec3(x,y,feet.z);
        for(int i=1;i<=ticks;i++) {
            double t=(double)i/ticks;
            Vec3 pos=feet.lerp(end,t*t*(3-2*t));
            float angle=kicking?(float)(32*Math.sin(t*4*Math.PI)):0;
            pose(stand -> {
                stand.setPos(pos);
                if(kicking) {
                    stand.setLeftLegPose(new Rotations(angle,0,0));
                    stand.setRightLegPose(new Rotations(-angle,0,0));
                    stand.setRightArmPose(new Rotations(-angle,0,0));
                    stand.setLeftArmPose(new Rotations(angle,0,0));
                }
            });
            s.idle(1);
        }
        feet=end;
    }

    private String bonuses() {
        return String.format(Locale.ROOT,"Swim speed +%d%%  •  Submerged mining +%.2f",
            Math.round(suit.swim*100),suit.mining);
    }

    private void sounder() {
        face(90);
        explain(eyes(),"Sounder swims fastest. Sprint-swim across open water to scout the next wreck.",92);
        s.overlay().showBigLine(PonderPalette.GREEN,feet.add(0,-.3,0),feet.add(-4,-.3,0),55);
        move(1.5,2.6,33,true);
        s.idle(24);
        explain(eyes(),bonuses(),72);
        explain(eyes(),"Hold Sneak to descend toward the cargo. Hold Jump to rise over the next bulkhead.",101);
        move(1.5,1.2,22,false);
        w.highlight(new BlockPos(1,1,4),46);
        s.idle(48);
        face(-90);
        move(3.5,3.2,31,true);
    }

    private void lineman() {
        var relay=new BlockPos(1,5,4);
        explain(relay,"Lineman swims quickly and holds depth. Hold Jump to rise to the relay or Sneak to dive.",87);
        move(2.5,3.4,37,false);
        face(34);
        s.overlay().showBigLine(PonderPalette.BLUE,new Vec3(.6,5,2.5),new Vec3(4.2,5,2.5),119);
        explain(eyes(),"Stop sprint-swimming and release Jump and Sneak. Lineman holds depth once vertical motion settles.",113);
        explain(relay,"You can work here without standing on a block. This Repair Fork is a separate tool any suit can use.",110);
        pose(stand -> {
            stand.setItemSlot(EquipmentSlot.MAINHAND,stack("repair_fork"));
            stand.setRightArmPose(new Rotations(-85,0,0));
        });
        w.highlight(relay,40);
        s.idle(42);
        s.world().cycleBlockProperty(relay,Relay.LIT);
        s.world().cycleBlockProperty(relay.east(),BlockStateProperties.LIT);
        w.highlight(relay.east(),45);
        s.idle(47);
        stow();
        explain(eyes(),bonuses(),72);
        move(3.5,3.2,24,true);
    }

    private void stow() {
        pose(stand -> {
            stand.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            stand.setRightArmPose(new Rotations(0,0,0));
        });
    }

    private void breaker() {
        var ore=new BlockPos(1,2,2);
        explain(eyes(),"Release Jump to sink quickly, even while sprint-swimming. Hold Sneak for a faster drop.",105);
        move(3.5,1,12,false);
        s.idle(20);
        face(90);
        s.overlay().showBigLine(PonderPalette.RED,new Vec3(1.9,2,2.5),new Vec3(3.1,2,2.5),58);
        move(3.7,1,6,false);
        s.idle(55);
        explain(eyes(),"Breaker adds 0.80 knockback resistance in water. You can still be pushed.",92);
        explain(ore,"Set your boots on the seabed and mine with a pickaxe. Breaker has the strongest underwater mining bonus.",113);
        pose(stand -> stand.setItemSlot(EquipmentSlot.MAINHAND,stack("minecraft:iron_pickaxe")));
        w.highlight(ore,48);
        for(int i=1;i<=42;i++){
            int frame=(i-1)%14+1;
            float start=i<=7?0:-53;
            float angle=frame<=7?start+(-130-start)*(float)WorkshopScenes.ease(frame,7)
                :-130+77*(float)WorkshopScenes.ease(frame-7,7);
            pose(stand -> stand.setRightArmPose(new Rotations(angle,0,0)));
            if(frame==14)s.world().incrementBlockBreakingProgress(ore);
            s.idle(1);
        }
        s.world().setBlock(ore,Blocks.AIR.defaultBlockState(),false);
        s.idle(23);
        stow();
        explain(eyes(),bonuses(),72);
        explain(eyes(),"Hold Jump to brake and rise. Emergency ascent overrides the ballast.",88);
        move(3.5,3.2,46,false);
    }

    // Read both ratings from the same rules as the visor, independent of the viewing world.
    private static String rating(Suit suit, int bottom) {
        int limit=Pressure.limit(suit,bottom);
        int warning=limit;
        while(new Pressure(warning-1,limit).near()) warning--;
        return String.format(Locale.ROOT,"%,d m maximum. LIMIT starts at %,d m.",limit,warning);
    }

    private void pressure() {
        face(145);
        var safe=new BlockPos(5,4,4);
        var warning=safe.below();
        var danger=warning.below();
        s.world().showSection(scale,Direction.DOWN);
        s.idle(25);
        s.overlay().showLine(PonderPalette.GREEN,feet.add(0,1.6,0),Vec3.atCenterOf(safe),99);
        w.highlight(safe,99);
        explain(safe,"Standard worlds • "+rating(suit,-64),100);
        move(3.5,2,37,false);
        s.overlay().showLine(PonderPalette.WHITE,feet.add(0,1.6,0),Vec3.atCenterOf(warning),107);
        s.overlay().showOutline(PonderPalette.WHITE,warning,w.util.select().position(warning),107);
        explain(warning,"Terra • "+rating(suit,-512),105);
        explain(warning,"Check your visor for the active rating. The amber LIMIT warning starts at 90% of that depth.",104);
        explain(danger,"ASCEND means you are too deep. Rise immediately. Each full second over the limit hurts in Survival.",114);
        s.overlay().showOutline(PonderPalette.RED,danger,w.util.select().position(danger),27);
        move(3.5,1,13,false);
        s.overlay().showLine(PonderPalette.RED,feet.add(0,1.6,0),Vec3.atCenterOf(danger),11);
        s.overlay().showBigLine(PonderPalette.GREEN,feet.add(0,1.6,0),feet.add(0,3.8,0),44);
        move(3.5,3.2,23,false);
        w.highlight(safe,45);
        s.idle(48);
        s.markAsFinished();
    }
}
