package bellwake;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import static bellwake.BellEquipment.*;
import static bellwake.WorkshopScenes.stack;

/** The storyboard moves a real cabin in the Ponder level. No live winch commands. */
final class BellScenes {
    private static final BlockPos WINCH=new BlockPos(4,8,4);
    private static final BlockPos SEAT=new BlockPos(4,6,4);
    private static final String[] TASKS={
        "The pilot opens Systems and selects Turn on beside Twin Floodlights. Keep the shaft turning.",
        "Either rider can use Systems and Send pulse. Both see nearby wrecks and containers.",
        "Choose Open locker in Systems. Either rider can use its 27 slots, even without shaft power.",
        "Charge at the dock with shaft power and air above the winch. Watch the percentage in Systems.",
        "Wear a complete suit. Open Dive Gear and connect your hose before leaving the cabin.",
        "Fit a Salvage Locker with free space. Stop over loose cargo and keep the shaft turning.",
        "Enable landing legs in Dive Gear. Descend above a level surface that supports all four feet.",
        "Choose Test lamps in Dive Gear for a three-second check while the shaft is turning.",
        "Open Instruments to check depth, shared air and shaft speed. Only the pilot operates the winch."
    };
    private static final String[] TIPS={
        "Both beams shine forward and down. Brake with the bell controls so you can work with the lights on.",
        "Look for up to four contacts within 48 blocks. Both riders share the six-second cooldown.",
        "At the dock, open the locker from Upgrades. Empty it before removing the module.",
        "At full charge, select Blow tanks and confirm within three seconds. The cable stays attached.",
        "Two divers can work within 32 blocks. Both need a turning shaft and clear intake. Carry backup air.",
        "Select Lower claw in Dive Gear. It reaches six blocks. Hold the right tool to recover a wreck block.",
        "The bell brakes within 1.5 blocks of the floor. Start the winch to retract the feet and rise.",
        "Red lamps switch on automatically when rotation stops. They provide light, but the pump needs power.",
        "Read pressure and line length below the dials. Use the shortcuts for lights, sonar and shared cargo."
    };
    private final WorkshopScenes w;
    private final ElementLink<EntityElement> cabin;

    private BellScenes(SceneBuilder b,SceneBuildingUtil u,String id,String title){
        w=new WorkshopScenes(b,u,9,id,title);
        var s=w.scene;
        s.scaleSceneView(.74f);
        w.reveal(1,8);
        w.drive();
        cabin=s.world().createEntity(level->{
            var bell=BellWinch.CABIN.get().create(level);
            bell.setSilent(true);
            var data=new CompoundTag();
            data.putLong("Winch",WINCH.asLong());
            data.putInt("Reserve",2400);
            data.putBoolean("Lower",true);
            bell.readAdditionalSaveData(data);
            bell.moveTo(4.5,5,4.5,0,0);
            return bell;
        });
        s.idle(10);
    }
    private void note(BlockPos pos,String message){
        w.note(pos,message,108);
        w.scene.idle(113);
    }
    private void move(double from,double to,int duration){
        for(int i=1;i<=duration;i++){
            double y=from+(to-from)*WorkshopScenes.ease(i,duration);
            w.scene.world().modifyEntity(cabin,e->e.setPos(4.5,y,4.5));
            w.scene.idle(1);
        }
    }
    private void fit(int slot,boolean lit){
        w.scene.world().modifyBlockEntity(WINCH,BellWinch.Drive.class,drive->{
            var tag=new CompoundTag();
            tag.putInt("Gear",1<<slot | (slot==CLAW?1<<LOCKER:0));
            tag.putBoolean("Lamps",lit);
            drive.gear.load(tag,drive.getLevel().registryAccess(),true);
        });
    }
    static void collar(SceneBuilder b,SceneBuildingUtil u){
        var demo=new BellScenes(b,u,"docking_collar","Docking with a submerged workshop");
        var pad=new BlockPos(4,3,4);
        var w=demo.w;
        w.highlight(pad,90);
        demo.note(pad,"Center the collar in a solid 3 by 3 roof. Leave two to five air blocks down to the floor.");
        demo.note(WINCH,"Align the winch or swung crane over the center. Keep the intake open and the shaft turning.");
        demo.move(5,4,24);
        w.scene.world().modifyBlock(pad,s->s.setValue(DockingCollar.READY,true),false);
        demo.note(pad,"The bell brakes on contact. Wait for the green seal and comparator strength 15 before sneaking to enter.");
        demo.note(pad.west(),"The winch supplies pressure through the tether. Keep the roof ring solid and the landing below dry.");
        demo.note(pad.below(),"Right-click the underside to board again. Use the pilot control to raise the bell.");
        w.scene.world().modifyBlock(pad,s->s.setValue(DockingCollar.READY,false),false);
        demo.move(4,5,24);
    }
    static void walk(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,9,"catwalk","Building a boarding platform");
        w.scene.scaleSceneView(.84f);
        w.reveal(1,3);
        var deck=new BlockPos(4,3,4);
        w.highlight(deck,90);
        w.note(deck,"Join Catwalks into a level pad. Brass trim follows the outside edges. Leave three by three free for the bell.",110);
        w.scene.idle(116);
        w.highlight(new BlockPos(3,3,6),70);
        w.note(new BlockPos(3,3,6),"Use stairs for walk-up access or attach a ladder to a solid support for a compact climb.",100);
        w.scene.idle(106);
        w.reveal(4,4);
        w.note(new BlockPos(4,4,3),"Add railings along exposed sides. Keep them clear of the bell and its swing path.",100);
        w.scene.idle(106);
        w.scene.markAsFinished();
    }
    static void corner(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,9,"girder_corner","Turning a powered girder run");
        w.scene.scaleSceneView(.8f);
        var joint=new BlockPos(4,1,4);
        w.reveal(1,1);
        w.highlight(joint,95);
        w.note(joint,"End a straight run at a Girder Corner. Feed a side axle on the girder with a Create shaft.",100);
        w.scene.idle(105);
        w.reveal(2,4);
        w.note(joint.above(3),"Run vertically to a second corner. Face uphill and sneak-click the corner with a girder to start a diagonal.",95);
        w.scene.idle(100);
        w.reveal(5,5);
        w.drive();
        w.scene.effects().rotationSpeedIndicator(joint.above(4).east());
        w.note(joint.above(4).east().north(),"The corners carry rotation at the same speed. Connect the final side axle to the winch.",100);
        w.scene.idle(106);
        w.scene.markAsFinished();
    }
    static void boom(SceneBuilder b,SceneBuildingUtil u){swing(b,u,true);}
    static void swing(SceneBuilder b,SceneBuildingUtil u){swing(b,u,false);}
    private static void swing(SceneBuilder b,SceneBuildingUtil u,boolean extend){
        var w=new WorkshopScenes(b,u,13,extend?"telescopic_crane_boom":"swing_crane",
            extend?"Setting the reach of a telescopic boom":"Swinging a bell out over open water");
        var s=w.scene;
        var pivot=new BlockPos(6,6,6);
        s.scaleSceneView(extend ? .56f : .62f);
        w.reveal(1,7);
        s.world().setKineticSpeed(u.select().fromTo(6,6,6,6,6,8),32);
        var bell=s.world().createEntity(l->{
            var e=BellWinch.CABIN.get().create(l);
            e.setSilent(true);
            e.dock(pivot,0);
            e.setOldPosAndRot();
            return e;
        });
        w.note(pivot,"Face the pad when placing the crane. Power its rear shaft and leave the air intake open.",100);
        s.idle(106);
        if(extend){
            s.overlay().showControls(u.vector().topOf(pivot),Pointing.DOWN,36).rightClick().withItem(stack("create:wrench"));
            s.idle(40);
            w.note(pivot,"At the empty pad, wrench the base to cycle from four to eight blocks. The default reach is six.",105);
            s.idle(110);
        }
        w.note(new BlockPos(6,3,2),"Board four blocks ahead. Use the bell control to swing clockwise through a clear quarter circle.",100);
        s.idle(28);
        int reach=extend?6:4;
        slew(w,pivot,bell,reach,false);
        s.idle(18);
        var tip=pivot.east(reach).below(3);
        w.note(tip,"Use the control again to lower, brake and raise. Swing home only after the cable is fully reeled in.",100);
        s.idle(14);
        for(int leg=0;leg<2;leg++){
            for(int i=1;i<=42;i++){
                double y=3-2*WorkshopScenes.ease(leg==0?i:42-i,42);
                s.world().modifyEntity(bell,e->e.setPos(6.5+reach,y,6.5));
                s.idle(1);
            }
            s.idle(18);
        }
        slew(w,pivot,bell,reach,true);
        s.idle(22);
        s.markAsFinished();
    }
    private static void slew(WorkshopScenes w,BlockPos pivot,ElementLink<EntityElement> bell,int reach,boolean home){
        int extension=(reach-4)*10;
        int ticks=64+extension;
        for(int i=1;i<=ticks;i++){
            int frame=home?ticks-i:i;
            // Ease the turn and slide separately so the sheave never snaps sideways.
            double path=frame<=64?WorkshopScenes.ease(frame,64):1+WorkshopScenes.ease(frame-64,extension)*(reach-4)/6;
            float t=(float)(path/(1+(reach-4)/6.));
            w.scene.world().modifyEntity(bell,e->{
                if(e.level().getBlockEntity(pivot) instanceof BellWinch.Drive drive)
                    e.setPos(Vec3.atBottomCenterOf(pivot.below(3)).add(drive.offset(t)));
            });
            w.scene.idle(1);
        }
    }
    static void crane(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,9,"crane_girder","Driving a diving bell from a diagonal boom");
        w.scene.scaleSceneView(.84f);
        w.reveal(1,1);
        var heel=new BlockPos(2,1,5);
        w.highlight(heel,90);
        w.note(heel,"Click a side for straight or the top or bottom for vertical. Sneak and face uphill for diagonal.",90);
        for(var run:new CraneGirder.Run[]{CraneGirder.Run.STRAIGHT,CraneGirder.Run.VERTICAL,CraneGirder.Run.DIAGONAL}){
            w.scene.world().modifyBlock(heel,s->s.setValue(CraneGirder.RUN,run),false);
            w.scene.idle(32);
        }
        w.highlight(heel,44);
        w.note(heel,"Click near either end to extend. Wrench the shaft end to change the run, or another face to turn it.",108);
        w.scene.idle(30);
        w.reveal(2,4);
        w.scene.idle(65);
        w.drive();
        w.scene.effects().rotationSpeedIndicator(heel.south());
        w.note(heel.south(),"Feed a side axle with a Create shaft. Aligned links carry the same speed and direction.",105);
        w.scene.idle(110);
        var drum=new BlockPos(5,4,3);
        w.highlight(drum,95);
        w.note(drum,"Connect the last axle to the winch. Keep the three by three drop clear and the air intake open.",105);
        w.scene.idle(110);
    }
    static void winch(SceneBuilder b,SceneBuildingUtil u){
        var demo=new BellScenes(b,u,"bell_winch","Lowering a two-seat diving bell");
        var w=demo.w;
        w.highlight(WINCH,90);
        demo.note(WINCH,"Leave a clear 3 by 3 by 3 space below the winch. Leave the intake above it open to air.");
        w.scene.effects().rotationSpeedIndicator(WINCH.east());
        demo.note(WINCH.east(),"Power either side with a horizontal Create shaft. Rotation pumps air even while the brake is set.");
        w.scene.overlay().showControls(u.vector().centerOf(SEAT),Pointing.DOWN,35).rightClick();
        w.scene.idle(38);
        demo.note(SEAT,"Right-click to board. The first rider pilots. Press V by default to lower, stop and raise.");
        demo.move(5,2,48);
        w.icon(SEAT.below(3),stack("create:copper_backtank"),40);
        w.scene.idle(44);
        demo.note(SEAT.below(3),"Hold a charged Create backtank. Either rider can press period and choose Refill bell, even without power.");
        demo.move(2,5,48);
        demo.note(WINCH,"Sneak to dismount. Right-click the winch with an empty hand to change the finish or install upgrades.");
        w.scene.markAsFinished();
    }
    static void rescue(SceneBuilder b,SceneBuildingUtil u){
        var demo=new BellScenes(b,u,"breakaway_coupling","Escaping a disabled hoist");
        var w=demo.w;
        var s=w.scene;
        demo.fit(BALLAST,false);
        w.icon(WINCH,stack("breakaway_coupling"),74);
        demo.note(WINCH,"At home, install Emergency Ballast in Systems and a Breakaway Coupling in Rescue. Power the winch with air above it.");
        demo.move(5,2,56);
        s.world().setKineticSpeed(u.select().layersFrom(1),0);
        w.highlight(WINCH,81);
        demo.note(WINCH,"If rotation stops, Blow tanks raises a tethered bell. For an independent ascent, open Rescue below the surface.");
        demo.note(SEAT.below(3),"With a full charge the pilot can select Release, then Cut cable. An occupied bell also releases if its winch breaks.");
        s.world().modifyEntity(demo.cabin,e->((DivingBell)e).getEntityData().set(DivingBell.ESCAPE,
            BellRescue.detached(1<<BALLAST,BellFinish.BLACK,false)));
        s.idle(16);
        demo.move(2,4,34);
        demo.note(SEAT.below(),"Air now comes from the cabin. Stay aboard while the roof equalizes. If snagged, clear the path above the bell.");
        s.world().modifyEntity(demo.cabin,e->((DivingBell)e).getEntityData().set(DivingBell.ESCAPE,0));
        demo.note(WINCH,"Use the winch control to catch an intact line. Restore power and raise the bell to recharge. If the winch is gone, dismount at the surface.");
        w.drive();
        demo.move(4,5,26);
        s.markAsFinished();
    }
    static void module(SceneBuilder b,SceneBuildingUtil u,int slot,String id){
        var demo=new BellScenes(b,u,id,"Using "+ShipyardScenes.name(id));
        var w=demo.w;
        var s=w.scene;
        w.icon(WINCH,stack(id),40);
        s.idle(44);
        demo.note(WINCH,"Carry the module. Dock, step out and right-click the winch empty-handed. Choose Upgrades and Install.");
        demo.fit(slot,false);
        demo.note(SEAT,"Board the bell and press period by default to open the controls.");
        demo.note(SEAT,TASKS[slot]);
        if(slot==LIGHT)demo.fit(slot,true);
        demo.move(5,slot==CLAW?4:2,48);
        if(slot==BLACKOUT || slot==BALLAST)s.world().setKineticSpeed(u.select().layer(8),0);
        if(slot==LEGS || slot==CLAW){
            for(int i=1;i<=32;i++){
                int n=(int)Math.round(32*WorkshopScenes.ease(i,32));
                s.world().modifyEntity(demo.cabin,e->{
                    var bell=(DivingBell)e;
                    if(slot==LEGS)bell.getEntityData().set(DivingBell.FEET,0x01010101*n);
                    else bell.getEntityData().set(DivingBell.STROKE,n*3);
                    bell.rig.animate();
                });
                s.idle(1);
            }
        }
        if(slot==SONAR || slot==HOSE){
            var cargo=new BlockPos(5,1,2);
            s.overlay().showLine(PonderPalette.GREEN,u.vector().centerOf(SEAT.below(3)),u.vector().centerOf(cargo),96);
            w.highlight(cargo,96);
        }
        demo.note(SEAT.below(slot==CLAW?1:3),TIPS[slot]);
        if(slot==BALLAST)demo.move(2,5,12);
        s.markAsFinished();
    }

    static void freight(SceneBuilder b,SceneBuildingUtil u){
        var demo=new BellScenes(b,u,"recovery_winch","Recovering sealed freight");
        var w=demo.w;var s=w.scene;
        var load=new BlockPos(4,1,4);
        var drum=WINCH.west();
        var input=u.select().fromTo(drum,drum.south(2));
        s.world().setKineticSpeed(input,0);
        w.highlight(load,90);
        demo.note(load,"Tune a Hydrophone to Freight. Centre the bell over the case. Breaking the case by hand destroys its contents.");
        demo.fit(CLAW,false);
        w.icon(WINCH,stack("bell_claw"),65);
        demo.note(WINCH,"Fit a Salvage Claw and a Salvage Locker at the home winch. Leave three locker slots empty.");
        demo.move(5,4,32);
        demo.note(SEAT.below(1),"Brake within six blocks above the case. Keep rotation on and use Grab from the pilot seat.");
        for(int i=0;i<=64;i++){
            int length=(int)Math.round(64*WorkshopScenes.ease(Math.min(i,64-i),32));
            if(i==32){
                s.world().setBlock(load,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),false);
                s.world().modifyBlockEntity(WINCH,BellWinch.Drive.class,d->d.gear.freight=true);
            }
            s.world().modifyEntity(demo.cabin,e->{
                var bell=(DivingBell)e;
                bell.getEntityData().set(DivingBell.STROKE,length);
                bell.rig.animate();
            });
            s.idle(1);
        }
        s.idle(12);
        demo.move(4,5,32);
        w.highlight(drum,90);
        demo.note(drum,"Hoist the bell all the way home and park any swing crane. Place a Recovery Winch beside the bell drive.");
        w.note(drum.south(),"Drive the rear shaft. The marker shows progress. A full locker pauses delivery without losing the case.",110);
        s.world().setKineticSpeed(input,32);
        s.world().modifyBlock(drum,v->v.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true),false);
        for(int step=2;step<=14;step++){
            int signal=step;
            s.world().modifyBlockEntity(drum,RecoveryWinch.Drum.class,d->d.signal=signal);
            s.idle(5);
        }
        s.world().modifyBlockEntity(WINCH,BellWinch.Drive.class,d->d.gear.freight=false);
        s.world().modifyBlockEntity(drum,RecoveryWinch.Drum.class,d->d.signal=15);
        s.idle(52);
        w.icon(WINCH,stack("hadal_alloy"),80);
        demo.note(WINCH,"A comparator pulse of 15 confirms delivery. Collect Hadal Alloy from the locker to craft a Hush Coil.");
        s.markAsFinished();
    }
    static void call(SceneBuilder b,SceneBuildingUtil u,boolean egg){
        String id=egg?"dredgeback_spawn_egg":"dredgeback_call";
        var w=new WorkshopScenes(b,u,7,id,egg?"Meeting a Dredgeback":"Drawing a guard off a wreck");
        var s=w.scene;
        w.reveal(1,2);
        var bed=new BlockPos(1,1,2);
        var origin=new BlockPos(5,2,2);
        var diver=s.world().createEntity(level->{
            var suit=DiveScenes.diver(level,"sounder",5.5,1,2.5,90);
            suit.setItemSlot(EquipmentSlot.MAINHAND,stack(id));
            return suit;
        });
        w.note(bed,egg?"Use the Creative spawn egg over a submerged floor with room for the guard.":
            "Find a calm Dredgeback near a metal wreck. Choose a clear patch of seabed away from your route.",100);
        s.idle(105);
        if(egg){s.overlay().showControls(u.vector().centerOf(bed),Pointing.DOWN,35).rightClick();s.idle(38);}
        var guard=s.world().createEntity(level->{
            var mob=Dredgeback.TYPE.get().create(level);
            mob.setNoGravity(true);mob.setNoAi(true);mob.setSilent(true);
            mob.moveTo(1.5,1,2.5,-90,0);
            return mob;
        });
        s.idle(20);
        if(!egg){
            s.overlay().showControls(u.vector().centerOf(origin),Pointing.DOWN,35).rightClick();
            s.idle(40);
            s.overlay().showLine(PonderPalette.BLUE,u.vector().centerOf(origin),u.vector().centerOf(bed.above()),80);
            w.note(origin,"Right-click underwater. Calm guards within 24 blocks investigate the floor beneath the call.",98);
            s.idle(101);
            for(int i=1;i<=60;i++){
                double f=WorkshopScenes.ease(i,60);
                s.world().modifyEntity(diver,e->e.setPos(5.5,1+f*2,2.5+f*2));
                s.world().modifyEntity(guard,e->e.setPos(1.5+f*4,1,2.5));
                s.idle(1);
            }
        }
        w.note(egg?bed:origin,egg?"In Survival, attacking or mining nearby can provoke it. Leave the water or retreat beyond 24 blocks.":
            "Swim clear while the guard approaches the old location. The call takes 15 seconds to recharge.",108);
        s.idle(112);
        s.markAsFinished();
    }
    static void inspection(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"inspection","Inspecting a flooded wreck in Creative");
        w.reveal(1,2);
        w.scene.world().createEntity(level->DiveScenes.diver(level,"breaker",3.5,1,2.5,165));
        var head=new BlockPos(3,2,2);
        w.icon(head,stack("inspection_module"),45);
        w.scene.idle(48);
        w.note(head,"In Creative, carry the Inspection Module and submerge in a complete matching diving suit.",100);
        w.scene.idle(105);
        w.highlight(new BlockPos(5,1,4),92);
        w.note(new BlockPos(5,1,4),"Only your view brightens. Remove the module to check the wreck's ordinary lighting.",98);
        w.scene.idle(104);
        w.scene.markAsFinished();
    }
}
