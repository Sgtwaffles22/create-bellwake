package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static bellwake.WorkshopScenes.stack;

/** One relay drives the flooded hatch, an indicator and the control input above it. */
final class RelayScene {
    private static final BlockPos RELAY=new BlockPos(3,2,3);
    private static final BlockPos HATCH=RELAY.west(), LAMP=RELAY.east();
    private static final BlockPos CONTROL=RELAY.above();
    private static final BlockPos MOTOR=CONTROL.east(2), COG=CONTROL.west(2);
    private static final int RPM=-16; // Creative Motor facing west at its default speed.

    private final WorkshopScenes w;
    private final CreateSceneBuilder s;
    private final SceneBuildingUtil u;

    private RelayScene(SceneBuilder builder, SceneBuildingUtil util) {
        w=new WorkshopScenes(builder,util,7,"relay","Controlling underwater machinery with a Pressure Relay");
        s=w.scene;
        u=util;
    }

    static void show(SceneBuilder b, SceneBuildingUtil u) {
        new RelayScene(b,u).demonstrate();
    }

    private void explain(BlockPos pos, String text, int ticks) {
        w.note(pos,text,ticks);
        s.idle(ticks+5);
    }

    private void pulse(boolean powered) {
        w.highlight(RELAY,32);
        s.overlay().showControls(u.vector().centerOf(RELAY).add(0,0,-.55),Pointing.DOWN,30)
            .rightClick().withItem(stack("repair_fork"));
        s.idle(32);
        // Ponder's schematic world does not propagate neighbor updates.
        s.world().modifyBlock(RELAY,state -> state.setValue(Relay.LIT,powered),false);
        s.world().modifyBlock(HATCH,state -> state.setValue(BlockStateProperties.POWERED,powered)
            .setValue(BlockStateProperties.OPEN,powered),false);
        s.world().modifyBlock(LAMP,state -> state.setValue(BlockStateProperties.LIT,powered),false);
    }

    private void drive(boolean powered, int output) {
        s.world().modifyBlock(CONTROL,state -> state.setValue(BlockStateProperties.POWERED,powered),false);
        s.world().setKineticSpeed(u.select().fromTo(CONTROL,MOTOR),RPM);
        s.world().setKineticSpeed(u.select().fromTo(COG,CONTROL.west()),output);
        // Ponder retains the old block entity when a property changes. Keep its
        // cached state in sync so Create renders the output half at the right speed.
        s.world().modifyBlockEntity(CONTROL,SplitShaftBlockEntity.class,be -> {
            be.setBlockState(be.getBlockState().setValue(BlockStateProperties.POWERED,powered));
            be.source=CONTROL.east();
        });
        s.idle(6);
        s.effects().rotationDirectionIndicator(CONTROL.east());
        if(output!=0) s.effects().rotationDirectionIndicator(COG);
        else s.overlay().showOutline(PonderPalette.RED,COG,u.select().position(COG),70);
    }

    private void demonstrate() {
        w.reveal(1,2);
        s.world().showSection(u.select().fromTo(1,3,6,5,3,6),Direction.DOWN);
        s.idle(18);
        w.highlight(RELAY,40);
        s.idle(43);
        explain(RELAY,"Place a relay between a lamp and an iron hatch. All three work underwater without redstone dust.",106);
        explain(RELAY,"Equip a full suit and carry a charged backtank. Right-click the relay with a Repair Fork or press V (default).",118);
        pulse(true);
        w.highlight(HATCH,94);
        explain(LAMP,"The lamp lights and the hatch opens. The level 15 signal stays on when you put the fork away.",101);
        pulse(false);
        explain(HATCH,"Use the fork again to close the hatch and switch off the signal.",84);

        s.world().showSection(u.select().fromTo(CONTROL.east(),MOTOR),Direction.DOWN);
        s.world().setKineticSpeed(u.select().fromTo(CONTROL.east(),MOTOR),RPM);
        s.idle(20);
        s.effects().rotationDirectionIndicator(CONTROL.east());
        explain(MOTOR,"Supply rotation separately. This motor turns the input shaft. A water wheel also works.",104);
        s.world().showSection(u.select().position(CONTROL),Direction.DOWN);
        s.idle(16);
        s.world().showSection(u.select().fromTo(COG,CONTROL.west()),Direction.DOWN);
        s.idle(16);
        drive(false,RPM);
        explain(CONTROL,"Place a Clutch on top of the relay, in line with the shafts. With the relay off, rotation passes through.",118);
        pulse(true);
        drive(true,0);
        explain(COG,"Switch the relay on. The Clutch stops the output cogwheel while the input keeps turning.",105);
        pulse(false);
        drive(false,RPM);
        explain(COG,"Switch the relay off to reconnect the shafts. The cogwheel turns again.",82);

        s.world().setKineticSpeed(u.select().fromTo(COG,MOTOR),0);
        s.idle(18);
        w.icon(CONTROL,stack("create:gearshift"),40);
        s.idle(42);
        s.world().setBlock(CONTROL,AllBlocks.GEARSHIFT.getDefaultState()
            .setValue(BlockStateProperties.AXIS,Direction.Axis.X),false);
        explain(CONTROL,"For a reversible drive, stop the motor and replace the Clutch with a Gearshift.",94);
        drive(false,RPM);
        explain(COG,"Restart the motor. Watch which way the cogwheel turns.",72);
        pulse(true);
        drive(true,-RPM);
        explain(CONTROL,"A powered Gearshift reverses the output. The input direction and speed stay the same.",102);
        pulse(false);
        drive(false,RPM);
        explain(RELAY,"Switch off the relay to restore the original direction. The hatch closes too.",87);
        s.markAsFinished();
    }
}
