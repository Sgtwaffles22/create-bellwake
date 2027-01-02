package bellwake;

import com.simibubi.create.content.redstone.diodes.ToggleLatchBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import static bellwake.WorkshopScenes.stack;

/** Show the target before the input, then play the tool's effect. */
final class ToolScenes {
    private static void use(WorkshopScenes w, BlockPos pos, String tool) {
        w.highlight(pos,46);
        var click=w.scene.overlay().showControls(w.util.vector().topOf(pos),Pointing.DOWN,42).rightClick();
        if(!tool.equals("sonar"))click.withItem(stack(tool));
        w.scene.idle(44);
    }

    private static void explain(WorkshopScenes w, BlockPos pos, String text, int ticks) {
        w.note(pos,text,ticks);
        w.scene.idle(ticks+5);
    }

    static void sonar(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,7,"sonar","Following a Handheld Sonar bearing");
        var s=w.scene;
        w.reveal(1,2);
        var ledge=new BlockPos(1,3,5);
        var hull=new BlockPos(3,2,3);
        var cache=new BlockPos(5,1,1);
        var diver=s.world().createEntity(level -> {
            var stand=DiveScenes.diver(level,"sounder",1.5,2,5.5,180);
            stand.setItemSlot(EquipmentSlot.MAINHAND,stack("sonar"));
            stand.setRightArmPose(new Rotations(-74,0,0));
            return stand;
        });
        explain(w,ledge,"Wear any complete suit and carry a charged backtank. Hold the Sonar in either hand.",103);
        explain(w,ledge,"Right-click in open water or press the tool key (default V) to send a ping.",92);
        use(w,ledge,"sonar");

        var origin=u.vector().centerOf(ledge);
        for(int ring=1;ring<=4;ring++){
            double radius=ring*.45;
            for(int i=0;i<16;i++){
                double a=i*Math.PI/8, next=(i+1)*Math.PI/8;
                s.overlay().showLine(PonderPalette.BLUE,
                    origin.add(radius*Math.cos(a),0,radius*Math.sin(a)),
                    origin.add(radius*Math.cos(next),0,radius*Math.sin(next)),7);
            }
            s.idle(5);
        }
        s.overlay().showOutline(PonderPalette.INPUT,hull,u.select().fromTo(3,1,3,6,2,3),108);
        explain(w,hull,"A ping finds up to four contacts within 48 blocks in loaded chunks. The nearest wreck comes first.",110);
        w.highlight(cache,96);
        explain(w,cache,"Cache marks a container. The visor shows its distance, direction and height for nine seconds.",100);

        // The example starts facing north. The barrel lies four blocks east and four north.
        s.overlay().showBigLine(PonderPalette.WHITE,origin,origin.add(0,0,-4),100);
        s.overlay().showBigLine(PonderPalette.BLUE,origin,origin.add(4,0,-4),100);
        explain(w,cache,"Cache 6m  R45°  Y-2 means turn 45 degrees right. L means turn left.",94);
        for(int i=1;i<=30;i++){
            float yaw=180+45*(float)WorkshopScenes.ease(i,30);
            s.world().modifyEntity(diver,entity -> {
                ArmorStand stand=(ArmorStand)entity;
                stand.setYRot(yaw);
                stand.yBodyRot=yaw;
                stand.setYHeadRot(yaw);
            });
            double angle=Math.toRadians(yaw);
            s.overlay().showBigLine(PonderPalette.GREEN,origin,
                origin.add(-4*Math.sin(angle),0,4*Math.cos(angle)),2);
            s.idle(1);
        }
        var above=origin.add(4,0,-4);
        s.overlay().showBigLine(PonderPalette.GREEN,origin,above,95);
        s.overlay().showBigLine(PonderPalette.BLUE,above,u.vector().centerOf(cache),95);
        explain(w,cache,"When the visor reads AHEAD, follow the bearing. Y-2 puts the barrel two blocks below eye level.",104);
        w.highlight(cache,45);
        s.idle(47);
        explain(w,ledge,"Each ping costs 2 seconds of tank air in Survival. Wait 6 seconds before scanning again.",99);
        s.markAsFinished();
    }

    static void claw(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"claw","Prying open doors and hatches");
        var s=w.scene;
        var door=new BlockPos(3,1,3);
        var hatch=new BlockPos(1,2,1);
        w.reveal(1,3);
        explain(w,door,"Equip a complete suit and carry a charged backtank. Hold the Hydraulic Claw.",95);
        s.overlay().showOutline(PonderPalette.RED,door.west(),u.select().position(door.west()),85);
        explain(w,door.west(),"The claw cannot cut through hull plating. Look for a closed iron or copper door.",93);
        explain(w,door,"Move within normal reach. Aim at either half and right-click or press the tool key (default V).",102);
        use(w,door,"hydraulic_claw");
        s.world().cycleBlockProperty(door,BlockStateProperties.OPEN);
        s.world().cycleBlockProperty(door.above(),BlockStateProperties.OPEN);
        s.overlay().showBigLine(PonderPalette.GREEN,u.vector().centerOf(door.north()),u.vector().centerOf(door.south()),65);
        s.idle(68);
        explain(w,door,"Both halves swing open together. The claw only opens doors. Redstone can close them again.",104);
        explain(w,hatch,"Iron and copper trapdoors work too. Aim at the closed hatch above this cargo barrel.",97);
        use(w,hatch,"hydraulic_claw");
        s.world().cycleBlockProperty(hatch,BlockStateProperties.OPEN);
        s.idle(18);
        w.highlight(hatch.below(),65);
        s.idle(67);
        explain(w,hatch,"In Survival, each successful pry costs 4 seconds of air. The claw resets in 1.5 seconds.",100);
        s.markAsFinished();
    }

    static void fork(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"fork","Switching circuits with the Repair Fork");
        var s=w.scene;
        var relay=new BlockPos(4,2,3);
        var lamp=relay.west();
        var bulb=new BlockPos(0,2,3);
        var lever=new BlockPos(4,1,1);
        var button=new BlockPos(2,1,1);
        var latch=new BlockPos(0,1,1);
        w.reveal(1,2);
        explain(w,relay,"Wear a complete suit, carry a charged backtank and hold the Repair Fork.",91);
        explain(w,relay,"Aim at the Pressure Relay within reach. Right-click or press the tool key (default V).",97);
        use(w,relay,"repair_fork");
        s.world().cycleBlockProperty(relay,Relay.LIT);
        s.world().cycleBlockProperty(lamp,BlockStateProperties.LIT);
        s.overlay().showBigLine(PonderPalette.RED,u.vector().topOf(relay),u.vector().topOf(lamp),54);
        s.idle(56);
        explain(w,lamp,"The relay holds a level 15 signal underwater. The adjacent lamp stays on when you move away.",105);
        explain(w,relay,"Use the fork again to cut power. A wreck relay still switches even if its indicator is broken.",105);
        use(w,relay,"repair_fork");
        s.world().cycleBlockProperty(relay,Relay.LIT);
        s.world().cycleBlockProperty(lamp,BlockStateProperties.LIT);
        s.idle(28);
        explain(w,bulb,"A copper bulb can be toggled directly. Aim the fork at the bulb itself.",90);
        use(w,bulb,"repair_fork");
        s.world().cycleBlockProperty(bulb,BlockStateProperties.LIT);
        s.idle(36);
        explain(w,button,"Levers and Create Powered Toggle Latches stay switched. A button gives a short pulse.",104);
        use(w,lever,"repair_fork");
        s.world().cycleBlockProperty(lever,BlockStateProperties.POWERED);
        s.idle(12);
        use(w,button,"repair_fork");
        s.world().cycleBlockProperty(button,BlockStateProperties.POWERED);
        s.idle(20);
        s.world().cycleBlockProperty(button,BlockStateProperties.POWERED);
        s.idle(10);
        use(w,latch,"repair_fork");
        s.world().cycleBlockProperty(latch,ToggleLatchBlock.POWERING);
        s.idle(28);
        explain(w,latch,"Each use costs 3 seconds of air in Survival. Wait 1.25 seconds between pulses.",95);
        s.markAsFinished();
    }
}
