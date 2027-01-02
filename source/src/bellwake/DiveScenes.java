package bellwake;

import com.simibubi.create.content.equipment.armor.BacktankBlockEntity;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static bellwake.WorkshopScenes.stack;

final class DiveScenes {
    static void suit(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,7,"suit","Building a first diving suit");
        var s=w.scene;
        w.reveal(1,2);
        var bench=new BlockPos(3,1,2);
        var rack=new BlockPos(3,3,4);
        var diver=s.world().createEntity(level -> {
            var stand=new ArmorStand(level,3.5,2,4.5);
            stand.setNoGravity(true);
            stand.setShowArms(true);
            stand.setYRot(160);
            stand.yBodyRot=160;
            stand.setYHeadRot(160);
            return stand;
        });
        String[] pieces={"helmet","chestplate","leggings","boots"};
        EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
        int[] columns={5,4,2,1};
        for(int i=0;i<4;i++) w.depot(new BlockPos(columns[i],1,2),stack("minecraft:iron_"+pieces[i]));
        w.note(bench,"Start Sounder with four plain iron armor pieces. Craft each piece separately.",95);
        s.idle(98);
        w.note(bench,"Each piece needs a Copper Sheet, Andesite Alloy and Prismarine Crystals.",90);
        s.idle(93);
        for(String material:new String[]{"create:copper_sheet","create:andesite_alloy","minecraft:prismarine_crystals"}){
            w.icon(bench,stack(material),22);
            s.idle(25);
        }
        w.note(bench,"Add Glass for the helmet and a Brass Ingot for the chestplate.",84);
        s.idle(87);
        for(int i=0;i<4;i++) {
            var pos=new BlockPos(columns[i],1,2);
            if(i<2)w.icon(pos,stack(i==0?"minecraft:glass":"create:brass_ingot"),24);
            w.highlight(pos,25);
            s.idle(25);
            w.depot(pos,stack("sounder_"+pieces[i]));
            s.idle(10);
        }
        w.note(rack,"Equip all four matching pieces. Carry a charged backtank in your inventory.",96);
        for(int i=0;i<4;i++){
            int step=i;
            w.depot(new BlockPos(columns[i],1,2),net.minecraft.world.item.ItemStack.EMPTY);
            s.world().modifyEntity(diver,e -> ((ArmorStand)e).setItemSlot(slots[step],stack("sounder_"+pieces[step])));
            s.idle(20);
        }
        s.idle(20);
        w.note(rack,"Check the air gauge before diving. The helmet light can be switched with the lamp key (default N).",106);
        s.idle(108);
        s.markAsFinished();
    }

    static void charge(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"charge","Charging two separate air supplies");
        var s=w.scene;
        var tank=new BlockPos(3,1,2);
        var reserve=new BlockPos(1,1,2);
        w.reveal(1,1);
        w.note(tank,"The Copper Backtank supplies breathing air and powers your tools.",89);
        s.idle(92);
        w.note(reserve,"The orange module stores a separate charge for one emergency ascent.",88);
        s.idle(92);
        w.reveal(2,4);
        s.world().setKineticSpeed(u.select().column(3,2),64);
        s.world().setKineticSpeed(u.select().column(2,2),-64);
        s.effects().rotationSpeedIndicator(tank.above());
        w.note(tank.above(),"Drive the Copper Backtank from above. The ascent module fills on its own. Keep both dry.",104);
        // Ponder also compiles scenes when generating language data without a loaded world.
        for (int step=1;step<=20;step++){
            int fill=step;
            for (BlockPos pos:new BlockPos[]{tank,reserve})
                s.world().modifyBlockEntity(pos,BacktankBlockEntity.class,be -> be.setAirLevel(BacktankUtil.maxAirWithoutEnchants()*fill/20));
            s.idle(5);
        }
        s.idle(6);
        s.world().hideSection(u.select().layersFrom(2),net.minecraft.core.Direction.UP);
        s.idle(20);
        s.overlay().showControls(u.vector().topOf(reserve),net.createmod.catnip.math.Pointing.DOWN,52).rightClick();
        s.idle(53);
        s.world().hideSection(u.select().position(reserve),net.minecraft.core.Direction.UP);
        w.note(reserve,"Pick up the module with an empty hand. Carry both supplies loose in your inventory.",102);
        s.idle(106);
        w.icon(reserve,stack("emergency_ascent"),44);
        s.idle(46);
        w.note(tank,"Keep the matching suit chestplate equipped. Air tanks inside bags are disconnected.",98);
        s.idle(100);
        s.markAsFinished();
    }

    static ArmorStand diver(Level level, String suit,
                            double x, double y, double z, float yaw) {
        var stand=new ArmorStand(level,x,y,z);
        stand.setNoGravity(true);
        stand.setInvisible(true);
        stand.setNoBasePlate(true);
        stand.setShowArms(true);
        stand.setYRot(yaw);
        stand.yBodyRot=yaw;
        stand.setYHeadRot(yaw);
        stand.setItemSlot(EquipmentSlot.HEAD,stack(suit+"_helmet"));
        stand.setItemSlot(EquipmentSlot.CHEST,stack(suit+"_chestplate"));
        stand.setItemSlot(EquipmentSlot.LEGS,stack(suit+"_leggings"));
        stand.setItemSlot(EquipmentSlot.FEET,stack(suit+"_boots"));
        return stand;
    }

    private static void dive(SceneBuilder builder, SceneBuildingUtil u, boolean escape) {
        var w=new WorkshopScenes(builder,u,7,escape?"escape":"depth",
            escape?"Making an emergency ascent":"Understanding depth and pressure");
        var s=w.scene;
        w.reveal(1,6);
        var bottom=new BlockPos(3,2,3);
        var surface=new BlockPos(3,5,3);
        var suit=escape?"breaker":"sounder";
        var diver=s.world().createEntity(level -> diver(level,suit,3.5,escape?2:4.3,3.5,155));
        if (escape) {
            w.note(bottom,"Carry a fully charged Emergency Ascent Module with a complete suit.",92);
            s.idle(94);
            s.world().setBlock(surface,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(),false);
            s.idle(12);
            s.overlay().showOutline(PonderPalette.RED,surface,u.select().position(surface),95);
            w.note(surface,"A ceiling blocks launch. Swim clear of the wreck first. The charge is safe.",96);
            s.idle(99);
            for(int i=1;i<=24;i++){
                double x=3.5-1.4*WorkshopScenes.ease(i,24);
                s.world().modifyEntity(diver,entity -> entity.setPos(x,2,3.5));
                s.idle(1);
            }
            surface=surface.west();
            bottom=bottom.west();
            s.idle(22);
            w.note(bottom,"With open water above you, use Emergency Ascent (default K). Running out of tank air also triggers it.",117);
            s.idle(119);
            s.overlay().showBigLine(PonderPalette.GREEN,u.vector().centerOf(bottom),u.vector().centerOf(surface),44);
        } else {
            w.note(surface,"Seal the suit with four matching pieces. Mixed armor leaves you with a 100 m limit.",100);
            s.idle(103);
            w.note(new BlockPos(5,5,3),"Depth follows the water surface above your eyes. A flooded wreck open to the ocean keeps ocean pressure.",100);
            s.idle(102);
        }
        int duration=escape?16:70;
        for(int i=1;i<=duration;i++){
            double t=escape?i/(double)duration:WorkshopScenes.ease(i,duration);
            double y=escape?2+2.3*t:4.3-2.3*t;
            s.world().modifyEntity(diver,entity -> entity.setPos(escape?2.1:3.5,y,3.5));
            s.idle(1);
        }
        if(escape) {
            for(int i=1;i<=24;i++){
                double t=i/24.0;
                double y=4.3+5.6*t*(1-t);
                s.world().modifyEntity(diver,entity -> entity.setPos(2.1,y,3.5));
                s.idle(1);
            }
            w.note(surface,"With room overhead, the pack blasts you out of the water. Recharge it before diving again.",110);
            s.idle(113);
        } else {
            s.idle(20);
            w.note(new BlockPos(5,3,3),"LIMIT warns at 90% of your rating. Sounder, Lineman and Breaker have increasing depth limits.",112);
            s.idle(115);
            w.note(new BlockPos(5,1,3),"ASCEND means you are too deep. Rise immediately to avoid pressure damage.",92);
            s.idle(95);
            for(int i=1;i<=30;i++){
                double y=2+2.3*WorkshopScenes.ease(i,30);
                s.world().modifyEntity(diver,entity -> entity.setPos(3.5,y,3.5));
                s.idle(1);
            }
            w.note(surface,"Standard limits are 105, 115 and 125 m. In deep worlds they rise to 600, 1,200 and 1,800 m.",114);
            s.idle(117);
        }
        s.markAsFinished();
    }

    static void depth(SceneBuilder b, SceneBuildingUtil u) { dive(b,u,false); }
    static void escape(SceneBuilder b, SceneBuildingUtil u) { dive(b,u,true); }

    static void hatch(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"hatch","Opening a flooded cargo hatch");
        var s=w.scene;
        BlockPos relay=new BlockPos(3,1,2), hatch=new BlockPos(2,1,2);
        w.reveal(1,3);
        w.icon(hatch,stack("sonar"),42);
        s.idle(44);
        w.note(hatch,"Use Handheld Sonar to find a nearby wreck. A sealed suit can operate all three tools.",100);
        s.idle(104);
        w.highlight(relay,45);
        w.icon(relay,stack("repair_fork"),42);
        s.idle(46);
        w.note(relay,"Right-click the Pressure Relay with the Repair Fork. The contact works even with a dead indicator.",108);
        s.idle(110);
        s.world().cycleBlockProperty(relay,Relay.LIT);
        s.world().cycleBlockProperty(hatch,BlockStateProperties.OPEN);
        s.idle(40);
        w.note(hatch,"Use the fork again to close the hatch. Always leave yourself a way out.",88);
        s.idle(90);
        s.world().cycleBlockProperty(relay,Relay.LIT);
        s.world().cycleBlockProperty(hatch,BlockStateProperties.OPEN);
        s.idle(25);
        w.icon(hatch,stack("hydraulic_claw"),42);
        s.idle(44);
        w.note(hatch,"No relay within reach? Aim the Hydraulic Claw directly at a closed metal hatch.",96);
        s.idle(97);
        s.world().cycleBlockProperty(hatch,BlockStateProperties.OPEN);
        w.highlight(hatch,50);
        s.idle(52);
        s.markAsFinished();
    }
}
