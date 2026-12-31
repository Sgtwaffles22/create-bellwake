import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Destructive fixture for the normal-preset seed 0 city in a disposable server only. */
public final class BasinCheck {
    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }

    public static void run(ServerLevel level, StructureStart start) {
        var box = start.getBoundingBox();
        var o = box.getCenter().atY(box.minY() + 3);
        check(level.getSeed() == 0 && o.equals(new BlockPos(1256,1,-424)), "unexpected test city");

        // The east bank lies outside the city tile grid. Exercise one real
        // structure-piece pass over controlled columns in the test world.
        BlockPos p=o.east(88);
        var c=new ChunkPos(p);
        level.getChunkAt(p);
        for(int x=0;x<12;x++) for(int y=-19;y<=57;y++){
            int h = switch(x){case 0 -> -16; case 1,6 -> -17; case 2,4,5,7,8 -> 10; default -> 0;};
            var b=y<=h ? Blocks.STONE : Blocks.WATER;
            if (y==0 && x==3) b=Blocks.SAND;
            if (y==4 && x==4) b=Blocks.PACKED_ICE;
            if (y==3 && x==5) b=Blocks.CHEST;
            if (y==26 && x==6) b=Blocks.STONE;
            if (y==0 && x==7) b=Blocks.BEDROCK;
            if (y==5 && x==8) b=Blocks.STONE;
            if (y==2 && x==9) b=Blocks.BLUE_ICE;
            if (y==6 && x==10) b=Blocks.STONE;
            level.setBlock(p.offset(x,y,0),b.defaultBlockState(),2);
        }
        var lava=p.offset(8,5,0);
        for(var face:Direction.values())level.setBlock(lava.relative(face),Blocks.STONE.defaultBlockState(),2);
        level.setBlock(lava,Blocks.LAVA.defaultBlockState(),2);
        check(level.getBlockEntity(p.offset(5,3,0)) instanceof ChestBlockEntity && level.getBlockState(p.east(7)).is(Blocks.BEDROCK)
            && level.getBlockState(lava).is(Blocks.LAVA),"fixture initialized");
        start.getPieces().getFirst().postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),
            net.minecraft.util.RandomSource.create(99L),box,c,o);
        for(int y=-16;y<=0;y++) if(!level.getBlockState(p.above(y)).isSolid())throw new AssertionError("missing foundation "+y);
        check(level.getBlockState(p.east()).is(Blocks.WATER) && level.getBlockState(p.offset(6,26,0)).is(Blocks.STONE)
            && level.getBlockState(p.east(6)).is(Blocks.WATER),"16-block fill anchored, deeper cliff and detached overhang skipped");
        check(level.getBlockState(p.offset(2,10,0)).is(Blocks.WATER) && level.getBlockState(p.east(2)).isSolid()
            && level.getBlockState(p.east(3)).is(Blocks.SAND),"grounded bank slopes and flat sand retained");
        check(level.getBlockState(p.offset(4,4,0)).is(Blocks.PACKED_ICE) && level.getBlockState(p.offset(4,10,0)).is(Blocks.STONE)
            && level.getBlockState(p.offset(9,2,0)).is(Blocks.BLUE_ICE) && level.getBlockState(p.offset(10,6,0)).is(Blocks.STONE),
            "ice and overhangs retained without partial clearing");
        check(level.getBlockEntity(p.offset(5,3,0)) instanceof ChestBlockEntity,"chest retained");
        check(level.getBlockState(p.east(7)).is(Blocks.BEDROCK),"bedrock retained");
        check(level.getBlockState(lava).is(Blocks.LAVA),"lava retained");
    }
}
