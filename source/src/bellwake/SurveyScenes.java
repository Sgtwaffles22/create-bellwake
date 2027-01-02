package bellwake;

import java.util.function.Supplier;
import com.mojang.blaze3d.systems.RenderSystem;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.PonderOverlayElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static bellwake.WorkshopScenes.stack;

final class SurveyScenes {
    private static void explain(WorkshopScenes w,BlockPos pos,String caption,int ticks){
        w.note(pos,caption,ticks);
        w.scene.idle(ticks+6);
    }

    // A fresh element on each replay keeps sound samples out of language generation
    // and prevents skipped instructions from playing a burst of queued audio.
    private static void sample(WorkshopScenes w,Supplier<SoundEvent> sound){
        w.scene.addInstruction(scene->scene.addElement(new Example(sound,null,6)));
    }

    private enum Contact {
        COPPER(0,new Vec3(6,-3,-6),RadarDisplay.GOLD,DiveAudio.ORE),
        FISH(1,new Vec3(-10,1,-8),RadarDisplay.MINT,DiveAudio.LIFE),
        DROWNED(2,new Vec3(12,0,-10),RadarDisplay.RED,DiveAudio.THREAT);
        final int shape,color;
        final Vec3 delta;
        final Supplier<SoundEvent> sound;
        Contact(int shape,Vec3 delta,int color,Supplier<SoundEvent> sound){
            this.shape=shape;this.delta=delta;this.color=color;this.sound=sound;
        }
        String label(){
            return switch(this){
                case COPPER->Blocks.COPPER_ORE.getName().getString();
                case FISH->EntityType.COD.getDescription().getString();
                case DROWNED->EntityType.DROWNED.getDescription().getString();
            };
        }
        void show(WorkshopScenes w,int ticks){
            w.scene.addInstruction(scene->scene.addElement(new Example(sound,this,ticks)));
        }
    }

    /** Draw the same atlas, bearing calculation, brackets and Y readout as the visor. */
    private static final class Example extends PonderElementBase implements PonderOverlayElement {
        private final Supplier<SoundEvent> sound;
        private final Contact hit;
        private final int duration;
        private int age;
        private boolean played;
        Example(Supplier<SoundEvent> sound,Contact hit,int duration){
            this.sound=sound;this.hit=hit;this.duration=duration;
        }
        @Override public void tick(PonderScene scene){
            if(++age>=duration)setVisible(false);
        }
        @Override public void whileSkipping(PonderScene scene){played=true;}
        @Override public void render(PonderScene scene,PonderUI ui,GuiGraphics g,float partial){
            if(ui.getActiveScene()!=scene)return;
            if(!played && age<5){
                played=true;
                HelmetAudio.play(Minecraft.getInstance().getSoundManager(),sound.get(),.38f,1);
            }
            if(hit==null && sound!=DiveAudio.SWEEP)return;
            float scale=Math.min(1,Math.min(g.guiWidth()/520f,g.guiHeight()/380f));
            var pose=g.pose();
            pose.pushPose();
            try{
                pose.translate(6,g.guiHeight()-54-128*scale,0);
                pose.scale(scale,scale,1);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                var canvas=new Visor.Surface(g,ui.getFontRenderer());
                RadarDisplay.dial(pose,canvas,68,56,(age+partial)%60);
                if(hit==null)return;
                if(hit==Contact.DROWNED)RadarDisplay.mark(canvas,68,56,0,-1,Contact.FISH.delta,1);
                RadarDisplay.mark(canvas,68,56,0,-1,hit.delta,hit.shape);
                RadarDisplay.highlight(canvas,68,56,0,-1,hit.delta);
                RadarDisplay.row(canvas,0,112,hit.shape,hit.label(),RadarDisplay.distance(hit.delta),hit.color);
            }finally{
                pose.popPose();
                RenderSystem.disableBlend();
            }
        }
    }

    private static void select(WorkshopScenes w,BlockPos diver,String module,String caption){
        w.icon(diver,stack(module),42);
        w.scene.idle(45);
        explain(w,diver,"Carry this module in your inventory. Wear a matching suit and submerge in first person.",102);
        w.scene.overlay().showControls(w.util.vector().topOf(diver),Pointing.DOWN,34).rightClick().withItem(stack(module));
        w.scene.idle(37);
        sample(w,DiveAudio.SELECT);
        explain(w,diver,caption,99);
        w.scene.addInstruction(scene->scene.addElement(new Example(DiveAudio.SWEEP,null,106)));
        explain(w,diver,"The lower-left dial turns with you. The brass pointer at the top means straight ahead.",100);
    }

    static void ore(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"ore_radar","Finding a buried vein with Ore Radar");
        var s=w.scene;
        var ledge=new BlockPos(1,5,5);
        var vein=new BlockPos(4,1,1);
        w.reveal(1,4);
        s.world().createEntity(level->DiveScenes.diver(level,"breaker",1.5,4,5.5,180));
        select(w,ledge,"ore_radar","Press the radar key (default I) or right-click the module. Select Ores or Both channels.");
        s.world().hideSection(u.select().fromTo(3,2,1,5,2,3),Direction.UP);
        s.idle(20);
        s.overlay().showOutline(PonderPalette.INPUT,vein,u.select().fromTo(4,1,1,5,1,2),106);
        Contact.COPPER.show(w,324);
        explain(w,vein,"A high ping and gold diamond mark ore. Nearby blocks of the same ore share one marker.",104);
        explain(w,vein,"The inner ring is 12 m. Every two seconds, the module checks for ore within that range.",100);
        explain(w,vein,"Brackets pick out the nearest deposit. Here, 9m Y-3 means nine metres away and three below.",102);
        w.icon(vein,stack("pneumatic_drill"),42);
        s.idle(45);
        explain(w,vein,"Use the Pneumatic Drill to mine the vein. Radar itself uses no backtank air.",88);
        s.markAsFinished();
    }

    static void mobs(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"mob_radar","Reading contacts on Mob Radar");
        var s=w.scene;
        var diver=new BlockPos(3,2,4);
        var fish=new BlockPos(1,2,2);
        var threat=new BlockPos(5,1,2);
        w.reveal(1,4);
        s.world().createEntity(level->DiveScenes.diver(level,"sounder",3.5,1,4.5,180));
        select(w,diver,"mob_radar","Press the radar key (default I) or right-click the module. Select Mobs or Both channels.");
        s.world().createEntity(level->{
            var cod=EntityType.COD.create(level);
            cod.setNoAi(true);cod.setNoGravity(true);cod.moveTo(1.5,2,2.5,-90,0);
            return cod;
        });
        Contact.FISH.show(w,108);
        w.highlight(fish,99);
        explain(w,fish,"A soft blip and teal dot mark an ordinary mob. The outer ring is the 24 m detection limit.",102);
        s.world().createEntity(level->{
            var drowned=EntityType.DROWNED.create(level);
            drowned.setNoAi(true);drowned.setNoGravity(true);drowned.moveTo(5.5,1,2.5,45,0);
            return drowned;
        });
        Contact.DROWNED.show(w,324);
        s.overlay().showOutline(PonderPalette.RED,threat,u.select().fromTo(threat,threat.above()),100);
        explain(w,threat,"Two low blips and a red triangle mark a monster or Dredgeback. A guard can still be neutral.",104);
        explain(w,threat,"Brackets show which contact the readout names. Threats take priority over closer fish.",96);
        explain(w,threat,"Y+1 means one block above you. Y+0 means level with your feet. Players do not appear.",100);
        explain(w,diver,"Carry both modules to see ore and mobs together. Choose Off to silence and hide the dial.",106);
        s.markAsFinished();
    }

    static void drill(SceneBuilder b,SceneBuildingUtil u){
        var w=new WorkshopScenes(b,u,7,"pneumatic_drill","Mining underwater with the Pneumatic Drill");
        var s=w.scene;
        var head=new BlockPos(4,2,3);
        var ore=new BlockPos(2,2,3);
        w.reveal(1,4);
        var diver=s.world().createEntity(level->DiveScenes.diver(level,"breaker",4.5,1,3.5,90));
        w.icon(head,stack("create:copper_backtank"),36);
        s.idle(38);
        explain(w,head,"Wear any full matching suit and carry a charged Create backtank. Keep your head underwater.",105);
        s.world().modifyEntity(diver,e->((ArmorStand)e).setItemSlot(EquipmentSlot.MAINHAND,stack("pneumatic_drill")));
        sample(w,DiveAudio.DRILL_LOCK);
        explain(w,head,"Put the drill in your main hand. Aim at a block you would mine with a diamond pickaxe.",98);
        w.highlight(ore,100);
        explain(w,ore,"Hold Attack to brace the drill and spin up the bit. Keep aiming at the same block.",96);
        s.overlay().showControls(u.vector().topOf(ore),Pointing.DOWN,52).leftClick();
        sample(w,DiveAudio.DRILL_START);
        for(int i=1;i<=12;i++){
            float angle=-80*(float)WorkshopScenes.ease(i,12);
            s.world().modifyEntity(diver,e->((ArmorStand)e).setRightArmPose(new Rotations(angle,0,0)));
            s.idle(1);
        }
        sample(w,DiveAudio.DRILL_RUN);
        for(int i=0;i<36;i++){
            float angle=-80+(float)Math.sin(i*Math.PI/4)*1.5f;
            s.world().modifyEntity(diver,e->((ArmorStand)e).setRightArmPose(new Rotations(angle,0,0)));
            if(i%4==0)s.world().incrementBlockBreakingProgress(ore);
            s.idle(1);
        }
        sample(w,DiveAudio.DRILL_ORE);
        s.world().setBlock(ore,Blocks.AIR.defaultBlockState(),false);
        s.world().createItemEntity(ore.getCenter(),new Vec3(.07,.1,0),stack("minecraft:raw_iron"));
        s.idle(10);
        sample(w,DiveAudio.DRILL_BRAKE);
        for(int i=1;i<=12;i++){
            float angle=-80*(float)WorkshopScenes.ease(12-i,12);
            s.world().modifyEntity(diver,e->((ArmorStand)e).setRightArmPose(new Rotations(angle,0,0)));
            s.idle(1);
        }
        explain(w,ore,"A metallic strike means ore broke. Each normal Survival break costs one unit of air plus tool wear.",108);
        sample(w,DiveAudio.DRILL_STALL);
        explain(w,head,"A sputter means no air. Release Attack and switch to a charged tank. The ascent pack is separate.",108);
        explain(w,ore,"Check Mob Radar before mining. Breaking rock within 12 blocks of a Dredgeback can provoke it.",102);
        s.markAsFinished();
    }
}
