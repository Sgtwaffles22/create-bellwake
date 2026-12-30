package bellwake;

import bellwake.Diving.Suit;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.Tags;

/** One vanilla particle packet per supported boot, with a material tint shared by all observers. */
final class Sediment {
    static ParticleType<ColorParticleOption> type(){
        return new ParticleType<ColorParticleOption>(false){
            public MapCodec<ColorParticleOption> codec(){return ColorParticleOption.codec(this);}
            public StreamCodec<? super RegistryFriendlyByteBuf,ColorParticleOption> streamCodec(){
                return ColorParticleOption.streamCodec(this);
            }
        };
    }

    private enum Floor {
        SAND(0xffeed6a3,1), RED(0xffdf9561,1), GRAVEL(0xffafa39a,.78),
        MUD(0xff897360,1.14), DIRT(0xffad8966,1), CLAY(0xffb4bcc6,.9), ROCK(0xff9da69f,.44);
        final int tint;
        final double loose;
        Floor(int tint,double loose){this.tint=tint;this.loose=loose;}
    }

    private static Floor floor(BlockState s){
        if(s.is(Blocks.RED_SAND) || s.is(Tags.Blocks.SANDS_RED))return Floor.RED;
        if(s.is(BlockTags.SAND) || s.is(Tags.Blocks.SANDS))return Floor.SAND;
        if(s.is(Blocks.GRAVEL) || s.is(Tags.Blocks.GRAVELS))return Floor.GRAVEL;
        if(s.is(Blocks.MUD) || s.is(Blocks.MUDDY_MANGROVE_ROOTS))return Floor.MUD;
        if(s.is(Blocks.CLAY))return Floor.CLAY;
        if(s.is(BlockTags.DIRT))return Floor.DIRT;
        return Floor.ROCK;
    }
    static int tint(BlockState s){return floor(s).tint;}
    static int count(Suit suit,BlockState s,boolean sneaking){
        int grains=switch(suit){case SOUNDER->6;case BREAKER->12;case LINEMAN->8;};
        return Math.max(1,(int)Math.round(grains*floor(s).loose*(sneaking?.5:1)));
    }

    private record Foot(double x,double z){}
    private static Foot boot(ServerPlayer p,boolean left){
        double yaw=Math.toRadians(p.yBodyRot);
        double side=(left?.145:-.145)*p.getScale();
        return new Foot(p.getX()+Math.cos(yaw)*side,p.getZ()+Math.sin(yaw)*side);
    }
    static BlockPos contact(ServerPlayer p,boolean left){
        return contact(p,boot(p,left));
    }
    private static BlockPos contact(ServerPlayer p,Foot foot){
        if(!p.onGround() || !p.isUnderWater() || p.isPassenger()
            || p.isSpectator() || !p.isAlive() || p.getAbilities().flying || p.isFallFlying())return null;
        var world=p.serverLevel();
        BlockPos pos=BlockPos.containing(foot.x,p.getY()-.001,foot.z);
        if(!world.isLoaded(pos) || !world.getFluidState(BlockPos.containing(foot.x,p.getY()+.15,foot.z)).is(FluidTags.WATER))
            return null;
        var shape=world.getBlockState(pos).getCollisionShape(world,pos,CollisionContext.of(p));
        // VoxelShape's transverse axes for Y run Z, X. Check each foot at ledges and slab edges.
        double top=shape.max(Direction.Axis.Y,foot.z-pos.getZ(),foot.x-pos.getX());
        return Math.abs(pos.getY()+top-p.getY())<.04?pos:null;
    }
    static void land(ServerPlayer p,Suit suit,float impact){
        // A descending swimmer may still be in the swim pose on the first grounded tick.
        plume(p,boot(p,true),suit,impact);
        plume(p,boot(p,false),suit,impact);
    }
    private static void plume(ServerPlayer p,Foot foot,Suit suit,float impact){
        BlockPos pos=contact(p,foot);
        if(pos==null)return;
        var world=p.serverLevel();
        Floor bed=floor(world.getBlockState(pos));
        int grains=switch(suit){case SOUNDER->32;case LINEMAN->40;case BREAKER->52;};
        int count=(int)Math.round(grains*impact*(.35+.65*bed.loose));
        world.sendParticles(ColorParticleOption.create(Bellwake.LANDING_SILT.get(),bed.tint),
            foot.x,p.getY()+.12,foot.z,count,.095,.025,.095,.12*impact);
    }
    static void kick(ServerPlayer p,Suit suit,boolean left){
        if(p.isSwimming())return;
        Foot foot=boot(p,left);
        BlockPos floor=contact(p,foot);
        if(floor==null)return;
        var world=p.serverLevel();
        var state=world.getBlockState(floor);
        double velocity=switch(suit){case SOUNDER->.022;case BREAKER->.044;case LINEMAN->.030;};
        boolean soft=p.isShiftKeyDown();
        world.sendParticles(ColorParticleOption.create(Bellwake.SILT.get(),tint(state)),foot.x,p.getY()+.15,foot.z,
            count(suit,state,soft),.075,.018,.075,velocity*(soft?.65:1));
    }
}
