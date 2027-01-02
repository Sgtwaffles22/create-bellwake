package bellwake;

import bellwake.internal.terracore.Curves;
import bellwake.Diving.Suit;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sample the original helmet cones with a small number of vanilla block lights. */
enum Beam {
    SEARCH(18,10,23), WORK(15,15,32), FLOOD(12,22,42);

    private final double reach,ringCos,ringPower;
    private static final int RAYS=8;
    private final double[] side=new double[RAYS],up=new double[RAYS];

    Beam(double reach,double inner,double outer){
        this.reach=reach;
        double angle=Math.toRadians(inner+.40*(outer-inner));
        ringCos=Math.cos(angle);
        double ringSin=Math.sin(angle);
        ringPower=.69*smooth(Math.cos(Math.toRadians(outer)),Math.cos(Math.toRadians(inner)),ringCos);
        for(int i=0;i<RAYS;i++){
            double phase=2*Math.PI*i/RAYS;
            side[i]=ringSin*Math.cos(phase);
            up[i]=ringSin*Math.sin(phase);
        }
    }
    static Beam of(Suit suit){
        return switch(suit){case SOUNDER->SEARCH;case LINEMAN->WORK;case BREAKER->FLOOD;};
    }
    private static double smooth(double lo,double hi,double value){
      return Curves.smooth((value-lo)/(hi-lo));
    }

    void cast(Level level,Vec3 eye,Vec3 forward,Long2IntMap lights){
        // Keep the four-block working light. The second point extends the bright
        // centerline. Minecraft supplies the remaining falloff past each sample.
        sample(level,eye,forward,4,1,lights);
        sample(level,eye,forward,.58*reach,1,lights);
        Vec3 right=new Vec3(-forward.z,0,forward.x);
        if(right.lengthSqr()<1e-8)right=new Vec3(1,0,0);
        else right=right.normalize();
        Vec3 vertical=right.cross(forward);
        Vec3 center=forward.scale(ringCos);
        for(int i=0;i<RAYS;i++){
            Vec3 ray=center.add(right.scale(side[i])).add(vertical.scale(up[i]));
            sample(level,eye,ray,7.5,ringPower,lights);
        }
    }

    private void sample(Level level,Vec3 eye,Vec3 ray,double distance,double power,Long2IntMap lights){
        BlockPos pos=target(level,eye,ray.scale(distance));
        if(pos==null)return;
        // Near a wall the source stays on the diver's side. Quantize the old
        // smooth intensity curve to light levels, taking the brightest overlap.
        double d=Math.min(distance,eye.distanceTo(pos.getCenter()));
        double range=1-smooth(.18,1,d/reach);
        int value=(int)Math.round(LampLight.LEVEL*Math.sqrt(Math.sqrt(range*power)));
        long key=pos.asLong();
        if(value>lights.get(key))lights.put(key,value);
    }

    static BlockPos target(Level level,Vec3 origin,Vec3 offset){
        class Trace {
            BlockPos last;
            Boolean visit(BlockPos p){
                if(level.isOutsideBuildHeight(p) || !level.hasChunkAt(p))return true;
                var state=level.getBlockState(p);
                var block=state.getBlock();
                if (block instanceof FleetHull || block instanceof WreckSection) {
                    // A diver's eyes can share the cell of a thin underwater brace.
                    // Stop the beam here, but keep a source on the wet side even
                    // when the trace starts in that cell and has no prior sample.
                    if (last==null && p.equals(BlockPos.containing(origin)) && !state.getFluidState().isEmpty())
                        last=p.immutable();
                    return true;
                }
                if(!state.getCollisionShape(level,p).isEmpty() || state.getLightBlock(level,p)>1)return true;
                last=p.immutable();
                return null;
            }
        }
        var trace=new Trace();
        BlockGetter.traverseBlocks(origin,origin.add(offset),trace,Trace::visit,t->false);
        return trace.last;
    }
}
