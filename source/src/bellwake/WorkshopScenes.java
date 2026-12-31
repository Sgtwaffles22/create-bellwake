package bellwake;

import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The same station choreography is used for finished items and their ingredients. */
final class WorkshopScenes {
    static final BlockPos BASE = new BlockPos(2,1,2);
    final CreateSceneBuilder scene;
    final SceneBuildingUtil util;

    WorkshopScenes(SceneBuilder builder, SceneBuildingUtil util, int size, String id, String title) {
        this.scene = new CreateSceneBuilder(builder);
        this.util = util;
        scene.title(id,title);
        scene.configureBasePlate(0,0,size);
        scene.showBasePlate();
        scene.idle(8);
    }

    static ItemStack stack(String id) {
        var key = id.contains(":") ? ResourceLocation.parse(id) : Bellwake.id(id);
        return BuiltInRegistries.ITEM.get(key).getDefaultInstance();
    }

    void reveal(int bottom, int top) {
        for (int y=bottom; y<=top; y++) {
            scene.world().showSection(util.select().layer(y),Direction.DOWN);
            scene.idle(6);
        }
        scene.idle(6);
    }

    void drive() {
        scene.world().setKineticSpeed(util.select().layersFrom(1),64);
    }

    void note(BlockPos pos, String text, int duration) {
        scene.overlay().showText(duration).text(text).pointAt(util.vector().centerOf(pos)).attachKeyFrame();
    }

    void highlight(BlockPos pos, int ticks) {
        scene.overlay().showOutline(PonderPalette.GREEN,pos,util.select().position(pos),ticks);
    }

    void icon(BlockPos pos, ItemStack item, int ticks) {
        scene.overlay().showControls(util.vector().topOf(pos),Pointing.DOWN,ticks).withItem(item);
    }

    void depot(BlockPos pos, ItemStack stack) {
        scene.world().modifyBlockEntity(pos,DepotBlockEntity.class,be -> be.setHeldItem(stack.copy()));
    }

    private void press(BlockPos pos, PressingBehaviour.Mode mode) {
        scene.world().modifyBlockEntity(pos.above(2),MechanicalPressBlockEntity.class,
            be -> be.getPressingBehaviour().start(mode));
        scene.idle(15);
    }

    private void finish(BlockPos pos, String item, String caption) {
        highlight(pos,72);
        icon(pos,stack(item),38);
        scene.idle(40);
        note(pos,caption,90);
        scene.idle(92);
        scene.markAsFinished();
    }

    private void basin(boolean mix, String result, int amount, String caption, String... inputs) {
        reveal(1,3);
        drive();
        if (mix) scene.world().setKineticSpeed(util.select().position(2,3,3),-64);
        scene.effects().rotationSpeedIndicator(BASE.above(2));
        note(BASE,caption,104);
        scene.idle(106);
        for (int i=0; i<inputs.length; i++) {
            int slot=i;
            var input=stack(inputs[i]);
            icon(BASE,input,23);
            scene.world().modifyBlockEntity(BASE,BasinBlockEntity.class,
                be -> be.getInputInventory().setStackInSlot(slot,input.copy()));
            scene.idle(26);
        }
        if (mix) {
            scene.world().modifyBlockEntity(BASE.above(2),MechanicalMixerBlockEntity.class,
                be -> { be.runningTicks=0; be.running=true; });
            scene.idle(48);
            scene.world().modifyBlockEntity(BASE.above(2),MechanicalMixerBlockEntity.class,
                be -> be.runningTicks=21);
        } else press(BASE,PressingBehaviour.Mode.BASIN);
        scene.world().modifyBlockEntity(BASE,BasinBlockEntity.class,be -> {
            for(int i=0; i<inputs.length; i++) be.getInputInventory().setStackInSlot(i,ItemStack.EMPTY);
            be.getOutputInventory().setStackInSlot(0,stack(result).copyWithCount(amount));
        });
        scene.idle(20);
    }

    static void plates(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"reinforced_plate","Pressing Reinforced Plates");
        w.basin(false,"reinforced_plate",1,"Place two Iron Sheets and one Brass Sheet in a Basin under a powered press.",
            "create:iron_sheet","create:iron_sheet","create:brass_sheet");
        w.finish(BASE,"reinforced_plate","Each cycle makes one Reinforced Plate. Make four for a Lineman suit.");
    }

    static void seals(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"seals","Mixing Reinforced Seals");
        w.basin(true,"reinforced_seal",4,"Mix Dried Kelp, a Slimeball and an Iron Sheet in an unheated Basin.",
            "minecraft:dried_kelp","minecraft:slime_ball","create:iron_sheet");
        w.finish(BASE,"reinforced_seal","One batch makes four seals. Fit one to each piece of a Lineman or Breaker suit.");
    }

    static void glass(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"glass","Pressing a pressure-resistant lens");
        w.reveal(1,3);
        w.drive();
        w.depot(BASE,stack("create:framed_glass"));
        w.note(BASE,"Stonecut clear glass into Framed Glass. Place it on a Depot under the press.",98);
        w.scene.idle(100);
        w.press(BASE,PressingBehaviour.Mode.BELT);
        w.depot(BASE,stack("pressure_glass"));
        w.scene.idle(18);
        w.finish(BASE,"pressure_glass","Use this lens in the center of the Helmet Lamp Assembly.");
    }

    private void apply(BlockPos pos, String item, ItemStack result, String caption) {
        BlockPos hand=pos.above(2);
        var held=stack(item);
        scene.world().modifyBlockEntityNBT(util.select().position(hand),DeployerBlockEntity.class,
            tag -> tag.put("HeldItem",held.save(scene.world().getHolderLookupProvider())));
        note(hand,caption,80);
        scene.idle(82);
        icon(hand,held,24);
        scene.world().moveDeployer(hand,1,12);
        scene.idle(13);
        depot(pos,result);
        scene.world().modifyBlockEntityNBT(util.select().position(hand),DeployerBlockEntity.class,
            tag -> tag.remove("HeldItem"));
        scene.world().moveDeployer(hand,-1,12);
        scene.idle(16);
    }

    static void abyssal(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"abyssal","Reinforcing a plate for the abyss");
        w.reveal(1,3);
        w.drive();
        w.depot(BASE,stack("reinforced_plate"));
        w.apply(BASE,"create:sturdy_sheet",stack("abyssal_plate"),
            "Have a downward Deployer apply a Sturdy Sheet to a Reinforced Plate.");
        w.finish(BASE,"abyssal_plate","One Abyssal Plate protects one Breaker piece. Your Lineman suit stays intact.");
    }

    static void reglaze(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"reglaze","Replacing cracked visor glass");
        w.reveal(1,3);
        w.drive();
        var helmet=HelmetWorkshop.fitGoggles(stack("breaker_helmet"));
        HelmetWorkshop.strain(helmet,new Pressure(1980,1800));
        w.depot(BASE,helmet);
        w.note(BASE,"Cracked glass leaks air underwater. Put the damaged helmet on a Depot.",100);
        w.scene.idle(103);
        w.apply(BASE,"pressure_glass",HelmetWorkshop.reglaze(helmet),
            "Give the powered Deployer one Pressure-Resistant Glass. Select Use mode.");
        w.finish(BASE,"breaker_helmet","The new lens clears every crack. Goggles, enchantments and armor wear stay the same.");
    }

    static void goggles(SceneBuilder b, SceneBuildingUtil u) {
        var w=new WorkshopScenes(b,u,5,"goggles","Fitting Engineer’s Goggles");
        w.reveal(1,3);
        w.drive();
        var helmet=stack("sounder_helmet");
        w.depot(BASE,helmet);
        w.note(BASE,"Place any finished Bellwake helmet on a Depot. Leave one block of space above it.",100);
        w.scene.idle(103);
        var fitted=HelmetWorkshop.fitGoggles(helmet);
        w.apply(BASE,"create:goggles",fitted,"Give the Deployer Engineer’s Goggles and select Use mode.");
        w.finish(BASE,"sounder_helmet","Wear the upgraded helmet to read machinery. Its lamp and enchantments still work.");
    }

    private void load(int x, int y, String item) {
        var pos=new BlockPos(x,y,2);
        highlight(pos,21);
        scene.world().modifyBlockEntity(pos,MechanicalCrafterBlockEntity.class,
            be -> be.getInventory().setStackInSlot(0,stack(item)));
        scene.idle(22);
    }

    private void craft(boolean lamp) {
        reveal(1,4);
        drive();
        // Adjacent crafters turn opposite ways, starting from the drive cog at (1,4,2).
        for(int x=1;x<=3;x++)
            for(int y=2;y<=4;y++)
                if((x+y)%2==0) scene.world().setKineticSpeed(util.select().position(x,y,2),-64);
        var end=BASE.above();
        String item=lamp?"helmet_lamp":"twin_tank_frame";
        scene.world().setCraftingResult(end,stack(item));
        note(BASE.above(2),lamp
            ?"Arrange five Mechanical Crafters in a cross. Aim the top and sides inward, then route down."
            :"Use two columns of three Mechanical Crafters. Route the left column right and the right column down.",110);
        scene.idle(113);
        if(lamp){
            note(BASE.above(3),"Put a Brass Sheet on top, with an Andesite Alloy on each side.",84);
            load(2,4,"create:brass_sheet");
            load(3,3,"create:andesite_alloy");
            load(1,3,"create:andesite_alloy");
            scene.idle(20);
            note(BASE.above(2),"Place Pressure-Resistant Glass in the center and an Electron Tube below it.",90);
            load(2,3,"pressure_glass");
        } else {
            note(BASE.above(3),"Load two Brass Sheets across the top and two Fluid Tanks across the middle.",94);
            for(int x : new int[]{3,2}) load(x,4,"create:brass_sheet");
            for(int x : new int[]{3,2}) load(x,3,"create:fluid_tank");
            scene.idle(10);
            note(end,"Finish the bottom row with two Sturdy Sheets.",74);
            load(3,2,"create:sturdy_sheet");
        }
        scene.idle(60);
        load(2,2,lamp?"create:electron_tube":"create:sturdy_sheet");
        scene.world().modifyBlockEntity(end,MechanicalCrafterBlockEntity.class,be -> be.checkCompletedRecipe(true));
        scene.idle(85);
        depot(BASE,stack(item));
        finish(BASE,item,lamp?"Use the lamp in a Lineman helmet or the final Deployer step for Breaker."
            :"Move the frame to a Depot to begin the Emergency Ascent Module.");
    }

    // Facing north, the left column has the highest world X. Missing corners need no crafter.
    enum ToolPlan {
        DRILL("pneumatic_drill","Building a Pneumatic Drill",
            "Set a Mechanical Drill between two Brass Sheets.",
            "Put a Reinforced Plate below the drill and a Shaft on its right.",
            "create:brass_sheet","create:mechanical_drill",null,"reinforced_plate","create:shaft"),
        SONAR("sonar","Building a Handheld Sonar",
            "Set a Compass between two Brass Ingots.",
            "Place Prismarine Crystals below the compass and a Shaft on their right.",
            "create:brass_ingot","minecraft:compass",null,"minecraft:prismarine_crystals","create:shaft"),
        CLAW("hydraulic_claw","Building a Hydraulic Claw",
            "Set a Piston between two Iron Ingots.",
            "Place a Shaft below the piston with an Andesite Alloy on either side.",
            "minecraft:iron_ingot","minecraft:piston","create:andesite_alloy","create:shaft","create:andesite_alloy"),
        FORK("repair_fork","Building a Repair Fork",
            "Set an Electron Tube between two Copper Sheets.",
            "Place the Shaft directly under the tube. Leave both bottom corners open.",
            "create:copper_sheet","create:electron_tube",null,"create:shaft",null);

        final String id,title,upper,lower,side,head,left,center,right;
        ToolPlan(String id,String title,String upper,String lower,String side,String head,String left,String center,String right){
            this.id=id;this.title=title;this.upper=upper;this.lower=lower;
            this.side=side;this.head=head;this.left=left;this.center=center;this.right=right;
        }
    }

    static void machine(SceneBuilder b,SceneBuildingUtil u,ToolPlan tool){
        var w=new WorkshopScenes(b,u,5,"mechanical_"+tool.id,tool.title);
        var s=w.scene;
        var end=BASE.above();
        w.reveal(1,3);
        w.drive();
        for(int x=1;x<=3;x++)for(int y=2;y<=3;y++)
            if((x+y)%2==0)s.world().setKineticSpeed(u.select().position(x,y,2),-64);
        s.world().setCraftingResult(end,stack(tool.id));
        w.note(end.above(),"Power the Mechanical Crafters from the side. Point each outer crafter toward the middle.",102);
        s.idle(106);
        w.note(end,"Aim both middle arrows down. Put a Depot below the bottom crafter to catch the tool.",96);
        s.idle(100);
        w.note(end.above(),tool.upper,85);
        w.load(3,3,tool.side);
        w.load(2,3,tool.head);
        w.load(1,3,tool.side);
        s.idle(24);
        w.note(end,tool.lower,95);
        if(tool.left!=null)w.load(3,2,tool.left);
        if(tool.right!=null)w.load(1,2,tool.right);
        s.idle(48);
        w.load(2,2,tool.center);
        s.world().modifyBlockEntity(end,MechanicalCrafterBlockEntity.class,be->be.checkCompletedRecipe(true));
        s.idle(88);
        w.depot(BASE,stack(tool.id));
        w.finish(BASE,tool.id,"Collect the finished tool. The crafting table uses the same parts in a different layout.");
    }

    static void lamp(SceneBuilder b, SceneBuildingUtil u) {
        new WorkshopScenes(b,u,5,"lamp","Assembling helmet lamps").craft(true);
    }

    static void frame(SceneBuilder b, SceneBuildingUtil u) {
        new WorkshopScenes(b,u,5,"frame","Building a twin-tank frame").craft(false);
    }

    private void sequence(boolean helmet) {
        reveal(1,3);
        drive();
        BlockPos left=new BlockPos(4,1,3), right=new BlockPos(2,1,3);
        String result=helmet?"breaker_helmet":"emergency_ascent";
        String partial="incomplete_"+result;
        depot(left,stack(helmet?"minecraft:iron_helmet":"twin_tank_frame"));
        note(left,helmet?"Start with a plain Iron Helmet on the Depot. Use the Deployer above it in Use mode."
            :"Put a Twin-Tank Frame under the Deployer. Keep it there for three passes.",98);
        scene.idle(102);
        if (helmet) {
            apply(left,"abyssal_plate",stack(partial),"First, apply one Abyssal Plate to the helmet.");
            apply(left,"minecraft:piston",stack(partial),"Feed a Piston into the same Deployer for the second pass.");
            apply(left,"reinforced_seal",stack(partial),"Next, fit a Reinforced Seal to the pressure shell.");
            apply(left,"helmet_lamp",stack(partial),"Install the Helmet Lamp Assembly last.");
        } else {
            apply(left,"create:mechanical_pump",stack(partial),"First, install a Mechanical Pump on the frame.");
            apply(left,"create:propeller",stack(partial),"Apply a Propeller for the second pass.");
            apply(left,"create:precision_mechanism",stack(partial),"Finish the controls with a Precision Mechanism.");
        }
        note(right,"Transfer the unfinished assembly to the press for one final stroke.",82);
        scene.overlay().showBigLine(PonderPalette.OUTPUT,util.vector().topOf(left),util.vector().topOf(right),44);
        scene.idle(42);
        depot(left,ItemStack.EMPTY);
        depot(right,stack(partial));
        scene.idle(43);
        press(right,PressingBehaviour.Mode.BELT);
        depot(right,stack(result));
        scene.idle(17);
        finish(right,result,helmet?"The helmet is ready. Wear it with the other three Breaker pieces for a pressure seal."
            :"The reusable module starts empty. Drive its top shaft on dry land until full.");
    }

    static void helmet(SceneBuilder b, SceneBuildingUtil u) {
        new WorkshopScenes(b,u,7,"breaker","Building the Breaker helmet").sequence(true);
    }

    static void reserve(SceneBuilder b, SceneBuildingUtil u) {
        new WorkshopScenes(b,u,7,"reserve","Assembling the emergency module").sequence(false);
    }
}
