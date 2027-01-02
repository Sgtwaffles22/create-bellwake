package bellwake;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import static bellwake.WorkshopScenes.stack;

/** One receiver, one window bay and one visitor. The same actors persist for an entire sweep. */
final class AbyssScenes {
    private static final BlockPos DIAL=new BlockPos(3,2,3);
    private static void sweep(WorkshopScenes w,AcousticSurvey.Band band,int strength,float bearing){
        var s=w.scene;
        s.world().modifyBlockEntity(DIAL,Hydrophone.Listener.class,d->{
            d.band=band;d.strength=strength;d.bearing=bearing;
        });
        s.world().modifyBlock(DIAL.north(),b->b.setValue(POWERED,strength!=0),false);
        s.world().modifyBlock(DIAL.north(2),b->b.setValue(LIT,strength!=0),false);
    }
    static void listen(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"hydrophone","Finding a bearing");
        var s=w.scene;
        w.reveal(1,2);
        w.highlight(DIAL.south(),85);
        w.note(DIAL.south(),"Drive the back with a shaft or Hand Crank. One turn starts a sweep. Read the result within eight seconds of its return.",110);
        s.idle(36);
        s.world().setKineticSpeed(u.select().fromTo(DIAL,DIAL.south()),32);
        s.world().modifyBlock(DIAL,state->state.setValue(LIT,true),false);
        s.idle(45);
        sweep(w,AcousticSurvey.Band.STATIONS,4,270);
        s.idle(40);
        w.icon(DIAL,stack("create:hand_crank"),60);
        w.note(DIAL,"Start the crank again to change bands. Or sneak and right-click with an empty hand. Use a held crank on the front to tune either way.",130);
        for(var band:AcousticSurvey.Band.values()){
            sweep(w,band,0,0);s.idle(26);
        }
        s.idle(12);
        w.note(DIAL,"Stations and Wrecks find structures. Distress finds damaged labs. Freight locates sealed cases. Life listens for nearby creatures.",135);
        s.idle(70);
        sweep(w,AcousticSurvey.Band.DISTRESS,11,315);
        s.idle(72);
        w.highlight(DIAL.north(),90);
        w.note(DIAL.north(),"The dish points toward a contact. A comparator reads stronger as you approach. Keep the shaft turning for a continuous signal.",120);
        s.idle(126);
        w.icon(DIAL,stack("echo_lens"),80);
        w.note(DIAL,"Right-click for bearing, range and depth. Hold an Echo Lens in your off hand for exact coordinates.",110);
        s.idle(115);
        s.markAsFinished();
    }
    static void repair(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,9,"abandoned_station","Restoring an abandoned laboratory");
        var s=w.scene;
        var pump=new BlockPos(3,1,3);
        var glass=new BlockPos(4,2,6);
        w.reveal(1,4);
        w.icon(glass,stack("hydrophone"),60);
        w.note(glass,"Follow a Distress bearing and swim in through a floor well. Look for a signed journal and the barrel of spare panes.",115);
        s.idle(120);
        w.note(glass,"Right-click the Bilge Pump for a leak position. Close both holes with spare Observation Windows before pumping.",115);
        w.icon(glass,stack("observation_window"),65);
        var pane=Bellwake.WINDOW.get().defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH)
            .setValue(ObservationWindow.LEFT,true).setValue(ObservationWindow.RIGHT,true);
        s.idle(38);
        s.world().setBlock(glass,pane.setValue(ObservationWindow.TOP,true),false);
        s.idle(34);
        s.world().setBlock(glass.above(),pane.setValue(ObservationWindow.BOTTOM,true),false);
        s.idle(50);
        w.highlight(pump.west(),70);
        w.note(pump,"Turn the crank on the flooded side until the gauge returns to normal. The pressure gate opens once both rooms are safe.",120);
        s.world().setKineticSpeed(u.select().fromTo(pump.west(),pump),32);
        for(int y=2;y>0;y--){
            s.idle(34);
            s.world().setBlocks(u.select().fromTo(2,y,5,6,y,5),Blocks.AIR.defaultBlockState(),false);
            int stage=y==2?7:0;
            s.world().modifyBlock(pump.above(),state->state.setValue(Instrument.VALUE,stage),false);
        }
        s.idle(56);
        var archive=pump.south().above();
        w.note(archive,"Keep the pump spinning. Open the brass Research Archive beside it to recover an Echo Lens. Each archive opens once.",120);
        w.highlight(archive,55);
        s.idle(57);
        s.world().modifyBlock(archive,state->state.setValue(OPEN,true),false);
        w.icon(archive,stack("echo_lens"),60);
        s.idle(70);
        s.markAsFinished();
    }
    static void silence(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,17,"hollowray","Running quiet below 1,000 metres");
        var s=w.scene;
        s.scaleSceneView(.52f);
        w.reveal(1,4);
        var winch=new BlockPos(8,4,13);
        var light=new BlockPos(3,4,13);
        s.world().setKineticSpeed(u.select().fromTo(winch,winch.east()),32);
        w.note(light,"Below 1,000 metres a Hollowray can follow shafts, bright lamps and sonar. Watch for bubbles or a shadow crossing the light.",125);
        s.idle(95);
        var ray=s.world().createEntity(level->{
            var mob=Hollowray.TYPE.get().create(level);
            mob.setNoGravity(true);mob.setNoAi(true);mob.setSilent(true);
            mob.moveTo(8.5,4,4.5,0,0);
            return mob;
        });
        for(int i=1;i<=168;i++){
            if(i==40)w.note(new BlockPos(8,4,7),"The feelers glow orange before a straight charge. Swim sideways or take cover inside the bell.",110);
            double distance=i<96?3.5*WorkshopScenes.ease(i,96):i<129?3.5:3.5+4*WorkshopScenes.ease(i-129,39);
            int step=i;
            s.world().modifyEntity(ray,e->{
                var h=(Hollowray)e;
                h.setPos(8.5,4,4.5+distance);
                if(step==96)h.phase(Hollowray.FLARE,33);
                if(step==129)h.phase(Hollowray.DIVE,39);
            });
            s.idle(1);
        }
        s.world().modifyEntity(ray,e->((Hollowray)e).phase(Hollowray.RETREAT,72));
        w.icon(winch,stack("hush_coil"),65);
        w.note(winch,"Fit a Hush Coil to the home winch while the bell is parked. It dampens the motor. Darken the lamps and pause sonar too.",125);
        s.idle(55);
        for(var p:new BlockPos[]{light,light.east(10)})s.world().modifyBlock(p,state->state.setValue(LIT,false),false);
        s.idle(78);
        s.markAsFinished();
    }
}
