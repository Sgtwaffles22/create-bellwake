package bellwake;

import net.createmod.ponder.api.scene.*;
import net.minecraft.core.BlockPos;

final class StationScenes {
    private static final BlockPos BOARD=new BlockPos(2,2,3),LAMP=new BlockPos(6,2,4),GLASS=new BlockPos(4,2,4);
    private static WorkshopScenes setup(SceneBuilder b,SceneBuildingUtil u,String id,String title){
        var w=new WorkshopScenes(b,u,9,id,title);
        w.reveal(1,5);
        return w;
    }
    static void sonar(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"trench_sonar","Finding the trench drop");
        var scope=new BlockPos(3,2,3);
        var shaft=scope.south();
        w.highlight(scope,90);
        w.note(scope,"Dive from the striped Bathyal platform. The survey locker beside the chart table holds a chart and sonar. Sail to the chart coordinates.",130);
        w.scene.idle(135);
        w.scene.world().modifyBlock(scope,s->s.setValue(TrenchSonar.RUNNING,true),false);
        w.scene.world().setKineticSpeed(u.select().fromTo(scope,shaft),32);
        w.note(shaft,"Drive the rear shaft with Create rotation. Use the chart on the scope, or listen for a loaded trench collar within 64 blocks.",115);
        w.scene.idle(120);
        w.highlight(new BlockPos(6,4,3),95);
        w.note(scope,"Place a winch or boom within 12 blocks. Right-click the sonar for X and Z corrections to the fully extended drop point.",115);
        w.scene.idle(120);
        w.scene.world().modifyBlock(scope,s->s.setValue(TrenchSonar.LOCK,true),false);
        w.note(scope,"Green and comparator 15 confirm alignment with a live collar. Keep air above the drive and clear a three-block-wide descent.",115);
        w.scene.idle(120);
    }
    static void bilge(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"bilge","Stopping a hull breach");
        var s=w.scene;
        var pump=new BlockPos(4,1,5);
        var window=pump.above().south().west(2);
        w.highlight(pump,90);
        w.note(pump,"Install a Bilge Pump at floor level. In a custom dry room, right-click the pump to survey it.",110);
        s.idle(115);
        s.world().setBlock(window,net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(),false);
        s.world().modifyBlock(pump.above(2),v->v.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true),false);
        w.note(pump.above(2),"A breach trips the beacon. A pair of pumps beside the same Pressure Gate jamb closes the gate automatically.",115);
        for(int i=1;i<=15;i++){
            int value=i;
            s.world().modifyBlock(pump.above(),v->v.setValue(Instrument.VALUE,value),false);
            s.idle(4);
        }
        s.idle(60);
        w.note(window,"Right-click the pump for breach coordinates. Seal the opening, then drive the pump with a crank or shaft.",110);
        s.world().setBlock(window,Bellwake.WINDOW.get().defaultBlockState(),false);
        s.idle(35);
        s.world().setKineticSpeed(u.select().fromTo(pump,pump.east()),32);
        for(int i=14;i>=0;i--){
            int value=i;
            s.world().modifyBlock(pump.above(),v->v.setValue(Instrument.VALUE,value),false);
            s.idle(5);
        }
        s.world().modifyBlock(pump.above(2),v->v.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,false),false);
        w.note(pump.above(),"A comparator reads 0 to 15. Keep turning until both sides are dry and the gate has opened.",110);
        s.idle(115);
    }
    static void panel(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"docking_control_panel","Calling the diving bell from below");
        w.highlight(BOARD,90);
        w.note(BOARD,"Mount the panel within eight blocks of the nearest docking collar. Right-click to read depth, cable, air and shaft speed.",115);
        w.scene.idle(120);
        var pad=new BlockPos(4,5,2);
        w.highlight(pad,90);
        w.note(pad,"Align the winch or the fully extended crane tip over the collar. Supply Create rotation at the surface.",110);
        w.scene.idle(115);
        w.scene.world().modifyBlock(pad,s->s.setValue(DockingCollar.READY,true),false);
        w.note(BOARD,"Call lowers an empty bell. Stop brakes it, and Return hoists it back to the boarding pad. Riders have control while aboard.",120);
        w.scene.idle(125);
    }
    static void light(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"industrial_floodlight","Lighting the water outside a sealed wall");
        w.highlight(LAMP,75);
        w.note(LAMP,"Point the lens out to sea. The lamp lights up immediately and needs no Create power.",105);
        w.scene.idle(110);
        w.scene.world().modifyBlock(LAMP,s->s.setValue(IndustrialFloodlight.AIM,1),false);
        w.note(LAMP,"Right-click the housing to aim level, down, up or close the shutter. Rotate the housing with a wrench.",100);
        w.scene.idle(105);
        w.scene.world().modifyBlock(LAMP,s->s.setValue(IndustrialFloodlight.LIT,false),false);
        w.note(LAMP,"Redstone closes the shutter. Remove the signal to restore the selected beam.",100);
        w.scene.idle(75);
        w.scene.world().modifyBlock(LAMP,s->s.setValue(IndustrialFloodlight.LIT,true),false);
        w.scene.idle(30);
    }
    static void window(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"observation_window","Joining reinforced observation windows");
        w.highlight(GLASS,90);
        w.note(GLASS,"Place the first window facing the view. Build side to side or upward in the same wall to join the frame.",110);
        w.scene.idle(115);
        w.note(GLASS.east(),"Use a Create wrench to align a misplaced pane. Each window seals a full block, including in an airlock wall.",110);
        w.scene.idle(115);
    }
}
