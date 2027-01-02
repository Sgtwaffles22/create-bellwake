package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import java.util.*;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Client-only mechanical details. No simulation, save data or packets. */
final class DriveMotion {
    // An independent flywheel keeps its phase across a clutch stop or gearshift.
    // Use the level's Create clock so pause, Ponder and repeat render passes agree.
    static final class Phase {
        private double last=Double.NaN, turns;
        float sample(double time,float rpm){
            if(time>last)turns=(turns+(time-last)*rpm/1200.0)%1.0;
            last=time;
            return (float)(turns*Mth.TWO_PI);
        }
    }
    private static final Map<KineticBlockEntity,Phase> phases=new WeakHashMap<>();
    private static float angle(KineticBlockEntity drive){
        var level=drive.getLevel();
        double now=(double)AnimationTickHolder.getTicks(level)+AnimationTickHolder.getPartialTicks(level);
        return phases.computeIfAbsent(drive,k->new Phase()).sample(now,drive.getSpeed());
    }

    private static final Map<BellFinish,ResourceLocation[]> textures=new EnumMap<>(BellFinish.class);
    static {
        for(var finish:BellFinish.values()){
            String end=finish==BellFinish.BLACK?"":"_"+finish.getSerializedName();
            var set=BulkheadRenderer.TEXTURES.toArray(ResourceLocation[]::new);
            set[2]=Bellwake.id("textures/block/winch_black"+end+".png");
            set[3]=Bellwake.id("textures/block/winch_brass"+end+".png");
            set[5]=Bellwake.id("textures/block/winch_iron"+end+".png");
            set[6]=Bellwake.id("textures/block/winch_gold"+end+".png");
            textures.put(finish,set);
        }
    }
    private enum Part {
        DRUM, DOG, RACE, COLLAR, SPINDLE, SWEEP, ARRAY, INDICATOR, INERTIA, REEL;
        final List<BulkheadRenderer.Surface> faces=BulkheadRenderer.load("drive_"+name().toLowerCase(Locale.ROOT),false);
    }
    // Local +Z is the outward normal. Opposite faces of a single axle must
    // turn in opposite screen directions when viewed from the two ends.
    private record Draw(PoseStack pose, MultiBufferSource buffers,int light,int overlay){
        void turn(Part part,Direction face,float z,float radians){
            turn(part,face,z,radians,BellFinish.BLACK,-1);
        }
        void turn(Part part,Direction face,float z,float radians,BellFinish dye,int tint){
            pose.pushPose();
            switch(face){
                case NORTH -> pose.mulPose(Axis.YP.rotation(Mth.PI));
                case EAST -> pose.mulPose(Axis.YP.rotation(Mth.HALF_PI));
                case WEST -> pose.mulPose(Axis.YP.rotation(-Mth.HALF_PI));
                case UP -> pose.mulPose(Axis.XP.rotation(-Mth.HALF_PI));
                case DOWN -> pose.mulPose(Axis.XP.rotation(Mth.HALF_PI));
                default -> {}
            }
            pose.translate(0,0,z/16);
            pose.mulPose(Axis.ZP.rotation(radians*face.getAxisDirection().getStep()));
            var set=textures.get(dye);
            int material=-1;
            com.mojang.blaze3d.vertex.VertexConsumer vertices=null;
            for(var surface:part.faces){
                if(material!=surface.material()){
                    material=surface.material();
                    vertices=buffers.getBuffer(RenderType.entityCutout(set[material]));
                }
                surface.face().draw(pose.last(),vertices,light,overlay,tint);
            }
            pose.popPose();
        }
    }
    static void drum(BellWinch.Drive drive,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var state=drive.getBlockState();
        pose.pushPose();
        pose.translate(.5,.5,.5);
        new Draw(pose,buffers,light,overlay).turn(Part.DRUM,state.getValue(HORIZONTAL_FACING),0,angle(drive),
            state.getValue(BellWinch.FINISH),-1);
        pose.popPose();
    }

    // These custom drive types do not register a Flywheel shaft visual.
    // Render Create's own model exactly once even when its default BER would
    // delegate to a non-existent visual on an instanced backend.
    static class Shaft<T extends KineticBlockEntity> extends ShaftRenderer<T> {
        Shaft(BlockEntityRendererProvider.Context context){super(context);}
        @Override protected void renderSafe(T drive,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            var state=getRenderedBlockState(drive);
            renderRotatingKineticBlock(drive,state,pose,buffers.getBuffer(getRenderType(drive,state)),light);
        }
    }
    static final class Girder extends Shaft<CraneGirder.Axle> {
        Girder(BlockEntityRendererProvider.Context context){super(context);}
        @Override protected void renderSafe(CraneGirder.Axle axle,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            super.renderSafe(axle,partial,pose,buffers,light,overlay);
            Direction side=axle.getBlockState().getValue(HORIZONTAL_FACING).getClockWise();
            float spin=angle(axle);
            var draw=new Draw(pose,buffers,light,overlay);
            pose.pushPose();
            pose.translate(.5,.5,.5);
            draw.turn(Part.RACE,side,6.45f,spin);
            draw.turn(Part.RACE,side.getOpposite(),6.45f,spin);
            pose.popPose();
        }
    }
    static void corner(GirderCorner.Hub hub,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var draw=new Draw(pose,buffers,light,overlay);
        float spin=angle(hub);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        for(Direction face:Direction.values())draw.turn(Part.DOG,face,7.85f,spin);
        pose.popPose();
    }
    static void collar(DockingCollar.Port port,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        // The solid pressure seal occludes skylight inside its own block.
        // Sample just outside each face while retaining the ready lamp's light.
        Direction side=port.getBlockState().getValue(HORIZONTAL_FACING);
        float spin=angle(port);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        for(Direction face:Direction.values()){
            boolean ring=face.getAxis()==Direction.Axis.Y;
            if(!ring && face.getAxis()!=side.getAxis())continue;
            int outer=LevelRenderer.getLightColor(port.getLevel(),port.getBlockPos().relative(face));
            int combined=LightTexture.pack(Math.max(LightTexture.block(light),LightTexture.block(outer)),
                Math.max(LightTexture.sky(light),LightTexture.sky(outer)));
            new Draw(pose,buffers,combined,overlay).turn(ring?Part.COLLAR:Part.DOG,face,ring?7.88f:7.86f,spin);
        }
        pose.popPose();
    }
    static void shutter(EmergencyShutter.Drive drive,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        new Draw(pose,buffers,light,overlay).turn(Part.DOG,Direction.SOUTH,7.9f,angle(drive));
    }
    static void bilge(BilgePump.Drive drive,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var face=drive.getBlockState().getValue(HORIZONTAL_FACING);
        float spin=angle(drive);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        for(var d:List.of(face.getClockWise(),face.getCounterClockWise())){
            int lit=LevelRenderer.getLightColor(drive.getLevel(),drive.getBlockPos().relative(d));
            new Draw(pose,buffers,lit,overlay).turn(Part.DOG,d,8.02f,spin);
        }
        pose.popPose();
    }
    static void sonar(TrenchSonar.Receiver scope,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        float spin=angle(scope);
        if(scope.getSpeed()==0)return;
        var state=scope.getBlockState();
        int tint=state.getValue(TrenchSonar.LOCK)?0xff80ffd5:0xffffc966;
        pose.pushPose();
        pose.translate(.5,.5,.5);
        new Draw(pose,buffers,light,overlay).turn(Part.SWEEP,state.getValue(HORIZONTAL_FACING),7.75f,spin,BellFinish.BLACK,tint);
        pose.popPose();
    }
    static void listen(Hydrophone.Listener r,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var facing=r.getBlockState().getValue(HORIZONTAL_FACING);
        var draw=new Draw(pose,buffers,light,overlay);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        draw.turn(Part.DOG,facing.getOpposite(),8.01f,angle(r));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate((2*r.band.ordinal()-4)/16d,-2.38/16,0);
        draw.turn(Part.INDICATOR,Direction.SOUTH,7.96f,0,BellFinish.BLACK,
            r.getSpeed()==0?0xff776454:r.strength>0?0xff74ffe4:0xffffae44);
        pose.popPose();
        pose.translate(0,5.45/16,0);
        // Bearing is measured clockwise from world north, independent of the base orientation.
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partial,r.lastHeading,r.heading)));
        draw.turn(Part.ARRAY,Direction.NORTH,0,0);
        pose.popPose();
    }
    static void inertia(ReserveFlywheel.Rotor d,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var face=d.getBlockState().getValue(HORIZONTAL_FACING);
        var draw=new Draw(pose,buffers,light,overlay);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        float spin=angle(d);
        draw.turn(Part.INERTIA,face,0,spin);
        draw.turn(Part.DOG,face,7.91f,spin);
        draw.turn(Part.DOG,face.getOpposite(),7.91f,spin);
        pose.popPose();
    }
    // The drive shaft winds the spring. Both reels keep moving at the transport
    // speed for the duration of playback, even with the drive disconnected.
    private static final Map<BlackBoxReader.Deck,Phase> reels=new WeakHashMap<>();
    static void recorder(BlackBoxReader.Deck d,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var face=d.getBlockState().getValue(HORIZONTAL_FACING);
        var draw=new Draw(pose,buffers,light,overlay);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        draw.turn(Part.DOG,face.getOpposite(),7.91f,angle(d));
        pose.mulPose(Axis.YP.rotationDegrees(-face.toYRot()));
        double time=(double)AnimationTickHolder.getTicks(d.getLevel())+AnimationTickHolder.getPartialTicks(d.getLevel());
        float turn=reels.computeIfAbsent(d,k->new Phase()).sample(time,d.playing>0?-34:d.armed?Math.abs(d.getSpeed()):0);
        for(int side=-1;side<=1;side+=2){
            pose.pushPose();
            pose.translate(side*3.24/16,2.69/16,0);
            draw.turn(Part.REEL,Direction.SOUTH,7.15f,turn+side*.44f);
            pose.popPose();
        }
        pose.popPose();
    }
    static void recovery(RecoveryWinch.Drum d,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var facing=d.getBlockState().getValue(HORIZONTAL_FACING);
        var draw=new Draw(pose,buffers,light,overlay);
        pose.pushPose();
        pose.translate(.5,.5,.5);
        float spin=angle(d);
        draw.turn(Part.DRUM,facing.getClockWise(),0,spin);
        draw.turn(Part.DOG,facing.getOpposite(),8.01f,spin);
        draw.turn(Part.DOG,facing.getClockWise(),8.01f,spin);
        draw.turn(Part.DOG,facing.getCounterClockWise(),8.01f,spin);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate((Mth.clamp((d.signal-2)/12f,0,1)-.5)*.51,.443,0);
        pose.scale(.72f,.62f,1);
        draw.turn(Part.INDICATOR,Direction.SOUTH,8.03f,0,BellFinish.BLACK,
            d.signal==15?0xff7ffff1:d.signal>0?0xffffc770:0xff71563c);
        pose.popPose();
    }
    // Driven inserts are independent of the clutch. The surrounding pinions
    // still turn only as their racks move, and the vault lock follows its bolts.
    static void door(Bulkhead.Drive drive,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var kind=drive.kind();
        if(kind==Bulkhead.Kind.HATCH)return;
        var draw=new Draw(pose,buffers,light,overlay);
        float spin=angle(drive);
        if(kind==Bulkhead.Kind.VAULT){
            pose.pushPose();
            pose.translate(2.36,2.5,0);
            draw.turn(Part.SPINDLE,Direction.SOUTH,9.47f,spin);
            draw.turn(Part.SPINDLE,Direction.NORTH,7.84f,spin);
            pose.popPose();
            return;
        }
        boolean cargo=kind==Bulkhead.Kind.CARGO;
        for(int sign=-1;sign<=1;sign+=2){
            pose.pushPose();
            pose.translate(sign*(cargo?.272:.252),cargo?4.714:2.724,0);
            draw.turn(Part.SPINDLE,Direction.SOUTH,cargo?7.38f:7.98f,sign*spin);
            if(cargo)draw.turn(Part.SPINDLE,Direction.NORTH,7.38f,sign*spin);
            pose.popPose();
        }
    }
}
