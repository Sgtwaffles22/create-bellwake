package bellwake;

import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

final class PressureScenes {
    static void show(SceneBuilder b, SceneBuildingUtil u, String id){
        var w=new WorkshopScenes(b,u,9,id+"_demo","Operating the "+ShipyardScenes.name(id));
        var s=w.scene;
        boolean hatch=id.equals("deck_hatch");
        var base=new BlockPos(4,hatch?1:3,4);
        if(!hatch)s.scaleSceneView(.74f);
        if(id.equals("airlock_drain")){
            w.reveal(1,3);
            w.drive();
            w.highlight(base,100);
            w.note(base,"Center the Drain in a solid 3×3 floor. Pipe water through its underside to a tank holding at least 27 buckets.",115);
            s.idle(120);
            w.reveal(4,7);
            w.drive();
            w.note(base.above().north(2),"Face two Pressure Gates across a 3×3×3 room. Seal the other walls and roof. Drive both gates from below.",115);
            s.idle(120);
            w.note(base.below(),"Close both gates. Use water buckets on the Drain, or automate the transfer with a reversible Mechanical Pump.",110);
            s.world().setBlock(base.below(),com.simibubi.create.AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,net.minecraft.core.Direction.UP),false);
            w.drive();
            for(int y=1;y<=3;y++){
                s.idle(25);
                for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
                    s.world().setBlock(base.offset(x,y,z),Blocks.WATER.defaultBlockState(),false);
            }
            s.idle(45);
            w.note(base.above(2),"Wait two seconds after the last transfer. Only the side matching the chamber can open. Close it before reversing the pump.",125);
            s.idle(130);
        }else{
            w.reveal(1,hatch?2:7);
            if(!hatch)w.drive();
            w.highlight(base,95);
            w.note(base,hatch?"Place the hatch at floor level. It opens by hand down to 600 m.":
                "Place the frame at bottom center. Connect a vertical Create shaft underneath. Losing power pauses the door.",105);
            s.idle(110);
            w.note(base.above(),"Match water on both sides. Use an empty hand on the frame or pulse the bottom center with redstone.",105);
            s.idle(44);
            move(w,base,id,true);
            s.idle(25);
            w.note(base,switch(id){
                case "cargo_gate" -> "Wait for pale gold lights before passing. Pair two gates around a sealed 5×5×5 room with a central Airlock Drain for a cargo lock.";
                case "hadal_vault" -> "The wheel retracts the bolts first. Leave room for the disk to swing and step up over the sill.";
                case "pressure_gate" -> "Install a second gate and an Airlock Drain to cross between the ocean and a dry station.";
                default -> "Keep the passage clear. Use the frame again to close the hatch.";
            },100);
            s.idle(75);
            move(w,base,id,false);
            s.idle(18);
        }
        s.markAsFinished();
    }

    private static void move(WorkshopScenes w,BlockPos p,String id,boolean open){
        // Supply the same linear input as the drive. Each lock and leaf eases once in the renderer.
        int ticks=switch(id){
            case "deck_hatch" -> 36;
            case "cargo_gate" -> 72;
            case "hadal_vault" -> 80;
            default -> 48;
        };
        for(int i=1;i<=ticks;i++){
            float frame=(open?i:ticks-i)/(float)ticks;
            w.scene.world().modifyBlockEntity(p,Bulkhead.Drive.class,d->{d.previous=d.position;d.position=frame;});
            w.scene.idle(1);
        }
        w.scene.world().modifyBlockEntity(p,Bulkhead.Drive.class,d->d.previous=d.position);
    }
}
