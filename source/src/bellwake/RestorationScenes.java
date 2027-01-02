package bellwake;

import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import static bellwake.WorkshopScenes.stack;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Each lesson changes the state of a single revealed section. No duplicate kinetic blocks. */
final class RestorationScenes {
    static void standby(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"reserve_flywheel","Keeping a bilge pump on standby");
        var s=w.scene;
        var wheel=new BlockPos(3,1,3);
        var crank=wheel.east();
        var pump=wheel.west();
        w.reveal(1,3);
        w.highlight(wheel,65);
        w.note(wheel,"Put the wheel between the drive and the pump socket. Its shaft runs straight through. Allow 4 SU per RPM for charging.",120);
        s.idle(125);
        s.world().setKineticSpeed(u.select().fromTo(pump,crank),32);
        s.idle(18);
        s.world().modifyBlock(wheel,state->state.setValue(LIT,true),false);
        w.icon(crank,stack("create:hand_crank"),55);
        w.note(crank,"Wind for 30 seconds at 32 RPM to fill the reserve. Right-click the wheel to check it, or read its comparator.",116);
        s.idle(123);
        s.world().setKineticSpeed(u.select().fromTo(pump,crank),0);
        w.note(pump,"The wheel waits while a directly connected bilge is dry or breached. Seal the leak to let it start.",110);
        s.idle(40);
        s.world().setBlocks(u.select().fromTo(1,1,2,5,1,2),Blocks.WATER.defaultBlockState(),false);
        s.world().modifyBlock(pump.above(),state->state.setValue(Instrument.VALUE,12),false);
        s.idle(75);
        s.world().setKineticSpeed(u.select().fromTo(pump,crank),16);
        w.note(wheel,"Reserve rotation runs at 16 RPM in the last direction with 128 SU to spare. A redstone signal holds the brake.",117);
        s.idle(55);
        s.world().setBlocks(u.select().fromTo(1,1,2,5,1,2),Blocks.AIR.defaultBlockState(),false);
        s.world().modifyBlock(pump.above(),state->state.setValue(Instrument.VALUE,0),false);
        s.idle(10);
        s.world().setKineticSpeed(u.select().fromTo(pump,crank),0);
        s.idle(60);
        w.finish(wheel,"Away from a bilge pump it takes over any compatible load on power loss. A full wheel lasts up to 30 seconds.");
    }
    static void reinforce(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"hull_band","Reinforcing a pressure hull");
        var s=w.scene;
        var glass=new BlockPos(3,2,4);
        w.reveal(1,3);
        w.note(glass,"Right-click an intact Observation Window or any of the five hull plates with a Hull Band. A cracked pane needs a repair first.",115);
        w.icon(glass,stack("hull_band"),60);
        s.idle(44);
        s.world().modifyBlock(glass,state->state.setValue(HullBand.BRACED,true),false);
        s.idle(78);
        w.note(glass.below(),"Plating gains blast resistance. A destructive hit spends the band before it can destroy the plate.",110);
        for(int x=2;x<=4;x++){
            s.idle(12);
            s.world().modifyBlock(glass.atY(1).offset(x-3,0,0),state->state.setValue(HullBand.BRACED,true),false);
        }
        s.idle(81);
        s.world().setBlocks(u.select().fromTo(2,1,5,4,3,5),Blocks.WATER.defaultBlockState(),false);
        w.note(glass,"The first hard impact on a wet pane breaks its band. The glass stays sealed and the pressure alarm stays quiet.",111);
        w.icon(glass,stack("minecraft:arrow"),40);
        s.idle(47);
        s.world().modifyBlock(glass,state->state.setValue(HullBand.BRACED,false),false);
        s.idle(70);
        s.world().modifyBlock(glass,state->state.setValue(ObservationWindow.DAMAGE,1),false);
        w.highlight(glass,85);
        w.finish(glass,"Another impact can crack the glass. Close the shutters, repair the pane and fit a new band.");
    }
    static void charter(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,9,"station_charter","Commissioning a research station");
        var s=w.scene;
        var pump=new BlockPos(3,1,3);
        var archive=pump.south().above();
        var glass=new BlockPos(4,2,6);
        w.reveal(1,4);
        w.note(glass,"Replace every temporary patch and damaged pane. Both rooms need a permanent seal, a working pump and normal pressure.",126);
        s.idle(38);
        var pane=Bellwake.WINDOW.get().defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH)
            .setValue(ObservationWindow.LEFT,true).setValue(ObservationWindow.RIGHT,true);
        s.world().setBlock(glass,pane.setValue(ObservationWindow.TOP,true),false);
        s.idle(25);
        s.world().setBlock(glass.above(),pane.setValue(ObservationWindow.BOTTOM,true),false);
        s.idle(69);
        s.world().setKineticSpeed(u.select().fromTo(pump.west(),pump),32);
        w.note(pump,"Drain the lab and keep the crank beside the archive turning. Open the archive once to collect the Echo Lens.",116);
        for(int y=2;y>0;y--){
            s.idle(23);
            s.world().setBlocks(u.select().fromTo(2,y,5,6,y,5),Blocks.AIR.defaultBlockState(),false);
        }
        s.idle(26);
        s.world().modifyBlock(archive,state->state.setValue(OPEN,true),false);
        s.idle(50);
        w.icon(archive,stack("station_charter"),66);
        w.note(archive,"Use a Station Charter on the open archive. Your name is recorded here and the hydrophone moves this site from Distress to Stations.",125);
        s.idle(46);
        s.world().modifyBlock(archive,state->state.setValue(StationRegister.RESTORED,true),false);
        s.idle(84);
        w.icon(archive,stack("create:copper_backtank"),84);
        w.note(archive,"The pump can store 600 seconds of air. Use a held copper or netherite backtank on the archive to refill it.",117);
        s.idle(122);
        s.world().setKineticSpeed(u.select().fromTo(pump.west(),pump),0);
        w.finish(archive,"Right-click empty-handed to check the keeper and remaining air. A fresh breach cuts off the supply until repairs are complete.");
    }
    static void decks(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"black_box_reader","Playing a crew recording");
        var s=w.scene;
        var deck=new BlockPos(3,2,3);
        var crank=deck.south();
        w.reveal(1,2);
        w.icon(deck.east(2),stack("black_box_survey"),69);
        w.note(deck.east(2),"Search wrecks for five crew recordings. An empty slot on the Black Box Reader gives a clue to the missing ship's log.",116);
        s.idle(122);
        w.note(deck,"Use a black box on the deck. You keep the original. Turn the rear crank or connect a shaft to wind the transport.",114);
        w.icon(deck,stack("black_box_survey"),56);
        s.idle(56);
        s.world().setKineticSpeed(u.select().fromTo(deck,crank),32);
        s.idle(9);
        s.world().modifyBlock(deck,state->state.setValue(LIT,true),false);
        s.world().modifyBlockEntity(deck,BlackBoxReader.Deck.class,d->{
            d.slot=2;d.copies=4;d.playing=BlackBoxReader.DURATION;
        });
        s.world().modifyBlock(deck.north(),state->state.setValue(POWERED,true),false);
        s.world().modifyBlock(deck.north(2),state->state.setValue(LIT,true),false);
        s.idle(20);
        s.world().setKineticSpeed(u.select().fromTo(deck,crank),0);
        s.idle(36);
        w.note(deck,"The spring plays one full recording, even with the crank released. Open the deck empty-handed to read the transcript or stop the reel.",125);
        s.idle(130);
        w.note(deck.north(),"A comparator reads 15 while playing. At rest the signal counts stored recordings. Each deck keeps its own copies.",118);
        s.idle(90);
        s.world().modifyBlockEntity(deck,BlackBoxReader.Deck.class,d->d.playing=0);
        s.world().modifyBlock(deck,state->state.setValue(LIT,false),false);
        s.idle(35);
        w.finish(deck,"Choose any stored reel and wind it again to replay. Listeners nearby hear the same recording.");
    }
}
