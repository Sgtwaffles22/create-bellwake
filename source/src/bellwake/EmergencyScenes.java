package bellwake;

import net.createmod.ponder.api.scene.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** A single wall section stays in the scene for the entire lesson, including replay. */
final class EmergencyScenes {
    private static final BlockPos GLASS=new BlockPos(4,2,6),ROLL=GLASS.above(2),LIGHT=new BlockPos(2,4,5),
        PUMP=new BlockPos(2,1,4),BEACON=PUMP.above(2),CONSOLE=new BlockPos(6,2,4);
    private static WorkshopScenes setup(SceneBuilder b,SceneBuildingUtil u,String key,String title){
        var w=new WorkshopScenes(b,u,9,key,title);
        w.reveal(1,5);
        return w;
    }
    private static BlockState pane(int stage){
        return Bellwake.WINDOW.get().defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH)
            .setValue(ObservationWindow.LEFT,true).setValue(ObservationWindow.RIGHT,true)
            .setValue(ObservationWindow.TOP,true).setValue(ObservationWindow.DAMAGE,stage);
    }
    private static void alarm(WorkshopScenes w,boolean active,boolean bright){
        for(var p:new BlockPos[]{LIGHT,LIGHT.east(4)})
            w.scene.world().modifyBlock(p,s->s.setValue(EmergencyLight.ALARM,active)
                .setValue(EmergencyLight.PULSE,bright),false);
        w.scene.world().modifyBlock(BEACON,s->s.setValue(LIT,bright),false);
    }
    private static void pulses(WorkshopScenes w,int count){
        for(int i=0;i<count;i++){
            alarm(w,true,true);w.scene.idle(10);
            alarm(w,true,false);w.scene.idle(10);
        }
    }
    static void console(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"pressure_control","Reading a compartment");
        w.highlight(PUMP,85);
        w.note(PUMP,"Right-click the Bilge Pump on the floor of a sealed, dry room to survey it. Station pumps are already set up.",110);
        w.scene.idle(115);
        w.highlight(CONSOLE,85);
        w.note(CONSOLE,"Right-click the console. Use the arrows to check nearby pumps. The dials show pressure, flooding and the weakest hull seal.",115);
        w.scene.idle(120);
        w.note(LIGHT,"Test alarm flashes the red rotors and sounds the beacon for six seconds. Redstone also activates an individual light.",115);
        pulses(w,6);
        alarm(w,false,false);
        w.scene.idle(20);
        w.scene.world().setBlock(GLASS,pane(1),false);
        w.scene.world().modifyBlock(PUMP.above(),s->s.setValue(Instrument.VALUE,1),false);
        w.note(GLASS,"If glass cracks for real, read the damage coordinates. A pressure warning gives way to a breach siren when the hull opens.",115);
        pulses(w,6);
        w.scene.world().setBlock(GLASS,pane(0),false);
        w.scene.world().modifyBlock(PUMP.above(),s->s.setValue(Instrument.VALUE,0),false);
        alarm(w,false,false);
        w.scene.idle(25);
        w.scene.markAsFinished();
    }
    private static void roll(WorkshopScenes w,boolean lower){
        var s=w.scene;
        // Demonstrate an unpowered spring drop, then a Create-assisted return.
        int ticks=lower?64:32;
        s.world().setKineticSpeed(w.util.select().fromTo(ROLL,ROLL.north()),lower?0:16);
        for(int frame=1;frame<=ticks;frame++){
            if(lower && frame%10==1)alarm(w,true,frame%20==1);
            float at=lower?frame/32f:2-frame/16f;
            s.world().modifyBlockEntity(ROLL,EmergencyShutter.Drive.class,d->{
                d.mask=0b01110_01110;
                d.previous=d.travel;
                d.travel=at;
            });
            s.idle(1);
        }
        s.world().setKineticSpeed(w.util.select().fromTo(ROLL,ROLL.north()),0);
        alarm(w,false,false);
    }
    static void shutter(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"emergency_shutter","Armouring a window bay");
        var s=w.scene;
        w.highlight(ROLL,90);
        w.note(ROLL,"Mount the drive over the middle of a joined bay, facing in. It reaches two panes to either side and three rows down.",115);
        s.idle(120);
        s.world().setBlock(GLASS,pane(1),false);
        w.note(GLASS,"A cracked pane releases the spring automatically. A bilge alarm closes every shutter in the surveyed room.",115);
        roll(w,true);s.idle(56);
        w.note(ROLL.north(),"Once covered, glass stops leaking and cracking. Add Create rotation to the front shaft for a faster response.",105);
        s.idle(110);
        w.icon(GLASS,WorkshopScenes.stack("pressure_glass"),65);
        w.note(GLASS,"Use Pressure-Resistant Glass on the cracked pane. After repairs, the blind lifts automatically when the room is dry.",105);
        s.idle(64);s.world().setBlock(GLASS,pane(0),false);roll(w,false);s.idle(18);
        w.note(PUMP,"After a flood, drive the Bilge Pump to drain the room. Once both sides are safe, a powered stroke releases the gate.",115);
        s.world().setKineticSpeed(u.select().fromTo(PUMP,PUMP.west()),32);
        s.idle(118);
        s.world().setKineticSpeed(u.select().fromTo(PUMP,PUMP.west()),0);
        w.note(CONSOLE,"Hold the room closed at the console. A redstone signal or a manual hold on the shutter also keeps it down.",105);
        s.idle(110);
        s.markAsFinished();
    }
    static void patch(SceneBuilder b,SceneBuildingUtil u){
        var w=setup(b,u,"patch_hull","Buying time after a breach");
        var s=w.scene;
        s.world().setBlock(GLASS,pane(1),false);
        w.note(GLASS,"Unprotected glass under water pressure can crack, leak, then rupture. Intact panes need no maintenance.",110);
        pulses(w,3);
        s.world().setBlock(GLASS,pane(2),false);
        pulses(w,3);
        s.world().setBlock(GLASS,Blocks.WATER.defaultBlockState(),false);
        s.world().modifyBlock(PUMP.above(),v->v.setValue(Instrument.VALUE,9),false);
        w.note(GLASS,"After rupture, aim the repair kit at the edge of the hole from either side of the surveyed hull. A shutter cannot replace missing glass.",130);
        pulses(w,3);
        w.icon(GLASS,WorkshopScenes.stack("emergency_repair_kit"),48);
        pulses(w,3);
        s.world().setBlock(GLASS,Bellwake.PATCH.get().defaultBlockState(),false);
        pulses(w,1);
        w.note(PUMP,"With the hole sealed, turn the pump to remove trapped water. Leave the gate shut until pressure falls.",110);
        s.world().setKineticSpeed(u.select().fromTo(PUMP,PUMP.west()),32);
        for(int i=8;i>=0;i--){
            int signal=i;
            s.world().modifyBlock(PUMP.above(),v->v.setValue(Instrument.VALUE,signal),false);
            alarm(w,i>0,i>0 && i%2==0);
            s.idle(10);
        }
        s.world().setKineticSpeed(u.select().fromTo(PUMP,PUMP.west()),0);
        s.idle(26);
        s.world().modifyBlock(GLASS,v->v.setValue(HullPatch.AGE,5),false);
        w.note(GLASS,"The patch lasts two minutes. Red means twenty seconds left. Place plating or an Observation Window straight over the patch.",120);
        s.idle(33);
        w.icon(GLASS,WorkshopScenes.stack("observation_window"),47);
        s.idle(50);
        s.world().setBlock(GLASS,pane(0),false);
        s.idle(42);
        s.markAsFinished();
    }
}
