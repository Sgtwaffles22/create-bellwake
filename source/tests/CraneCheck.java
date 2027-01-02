package suitcheckmod;
import bellwake.CraneGirder;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayer;

public class CraneCheck {
    public static void run(ServerLevel level){
        var p=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"GantryCheck"));
        var block=(CraneGirder)BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:crane_girder"));
        var origin=new BlockPos(31,211,31);
        for(Direction d:Direction.Plane.HORIZONTAL){
            var high=origin.relative(d).above();
            var low=origin.relative(d.getOpposite()).below();
            var s=block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,d);
            check(s.rotate(Rotation.CLOCKWISE_90)==block.getRotatedBlockState(s,Direction.UP),"wrench "+d);
            check(!s.getShape(level,origin).isEmpty() && !s.isCollisionShapeFullBlock(level,origin),"slim hitbox "+d);
            var profile=s.getShape(level,origin);
            check(profile==s.getCollisionShape(level,origin),"matching outline and collision");
            var cross=d.getClockWise();
            var center=Vec3.atCenterOf(origin);
            for(int sign:new int[]{1,-1}){
                var web=center.relative(d,sign*5/16.).add(0,sign*5/16.,0);
                var hit=profile.clip(web.relative(cross,-.75),web.relative(cross,.75),origin);
                check(hit!=null && Math.abs(hit.getLocation().distanceTo(web)-1.5/16)<.001,"web recess "+d);
                var flange=center.relative(d,sign*7/16.).add(0,sign*2/16.,0);
                var lip=profile.clip(flange.relative(cross,-.75),flange.relative(cross,.75),origin);
                check(lip!=null && Math.abs(lip.getLocation().distanceTo(flange)-.25)<.001,"flange "+d);
                var gap=center.relative(d,sign*6/16.).add(0,-sign*6/16.,0);
                check(profile.clip(gap.relative(cross,-.75),gap.relative(cross,.75),origin)==null,"clear corner "+d);
            }
            var bearing=center.relative(d,3/16.);
            var cap=profile.clip(bearing.relative(cross,-.75),bearing.relative(cross,.75),origin);
            check(cap!=null && Math.abs(cap.getLocation().distanceTo(bearing)-6/16.)<.001,"bearing "+d);
            var shaft=profile.clip(center.relative(cross,-.75),center.relative(cross,.75),origin);
            check(shaft!=null && Math.abs(shaft.getLocation().distanceTo(center)-.5)<.001,"axle "+d);
            level.setBlockAndUpdate(origin,s);
            level.setBlockAndUpdate(low,Blocks.WATER.defaultBlockState());
            var side=d.getClockWise();
            p.moveTo(origin.getX()+.5+2*side.getStepX(),origin.getY()-.5,origin.getZ()+.5+2*side.getStepZ(),0,0);
            var held=new ItemStack(block,4);
            p.setItemInHand(InteractionHand.MAIN_HAND,held);
            for(int sign:new int[]{1,-1}){
                var hit=new BlockHitResult(Vec3.atCenterOf(origin).add(0,.24*sign,0),side,origin,false);
                var ctx=new UseOnContext(p,InteractionHand.MAIN_HAND,hit);
                check(held.useOn(ctx).consumesAction(),"extend "+d+" "+sign);
                var target=sign>0?high:low;
                var placed=level.getBlockState(target);
                check(placed==s.setValue(BlockStateProperties.WATERLOGGED,sign<0),"direction and water "+placed);
                check(!held.useOn(ctx).consumesAction(),"occupied target");
            }
            check(held.getCount()==2,"exact cost");
            var a=(CraneGirder.Axle)level.getBlockEntity(origin);
            var b=(CraneGirder.Axle)level.getBlockEntity(high);
            check(a.isCustomConnection(b,s,s)&&b.isCustomConnection(a,s,s),"bidirectional");
            check(!a.isCustomConnection(b,s,s.rotate(Rotation.CLOCKWISE_180)),"no crossed booms");
            for(var pos:new BlockPos[]{origin,high,low})level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            exercise(level,p,block,origin,d);
        }
        yard(level,p,block,origin);
        System.out.println("PASS crane girder web recesses, flanges, corners, bearings, axle and collision on four headings");
        System.out.println("PASS crane placement, all four headings, waterlogging, occupied targets and alignment");
    }
    static void exercise(ServerLevel level, FakePlayer p, CraneGirder block, BlockPos origin, Direction d){
        var cross=d.getClockWise();
        var base=block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,d);
        var center=Vec3.atCenterOf(origin);
        int[] rails={0};
        base.getShape(level,origin).forAllEdges((x,y,z,X,Y,Z)->{
            if(Math.abs(Y-y)>.99 && Math.abs(Math.abs(X-x)+Math.abs(Z-z)-1)<1e-7)rails[0]++;
        });
        check(rails[0]==4,"continuous diagonal outlines "+d+" got "+rails[0]);
        for(int i=-20;i<=20;i++){
            var at=center.relative(d,i/64.);
            var hit=base.getShape(level,origin).clip(at.add(0,1.5,0),at.add(0,-1.5,0),origin);
            check(hit!=null && Math.abs(hit.getLocation().y-at.y-i/64.-Math.sqrt(2)/4)<1e-6,"smooth top ray "+d+" "+i);
        }
        for(var run:CraneGirder.Run.values()){
            var state=base.setValue(CraneGirder.RUN,run);
            var turned=block.getRotatedBlockState(state,cross);
            check(turned==state.cycle(CraneGirder.RUN),"cycle "+run);
            var support=run==CraneGirder.Run.STRAIGHT?d:Direction.UP;
            p.moveTo(center.relative(cross,2));
            p.setYRot(d.toYRot());
            p.setShiftKeyDown(run==CraneGirder.Run.DIAGONAL);
            var held=new ItemStack(block,5);
            p.setItemInHand(InteractionHand.MAIN_HAND,held);
            var start=origin.relative(support.getOpposite());
            level.setBlockAndUpdate(start,Blocks.STONE.defaultBlockState());
            var place=new BlockHitResult(center.relative(support,-.5),support,start,false);
            check(held.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,place)).consumesAction(),"start "+run+" "+d);
            check(level.getBlockState(origin)==state,"placed "+level.getBlockState(origin)+" expected "+state);
            p.setShiftKeyDown(false);
            level.setBlockAndUpdate(start,Blocks.AIR.defaultBlockState());
            var high=run==CraneGirder.Run.VERTICAL?origin.above():origin.relative(d).above(run==CraneGirder.Run.DIAGONAL?1:0);
            var low=origin.subtract(high.subtract(origin));
            for(int sign:new int[]{-1,1}){
                var point=run==CraneGirder.Run.STRAIGHT?center.relative(d,sign*.25):center.add(0,.25*sign,0);
                var hit=new BlockHitResult(point,cross,origin,false);
                check(held.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit)).consumesAction(),"extend "+run);
                check(level.getBlockState(sign>0?high:low)==state,"continued "+run);
            }
            var power=low.relative(cross);
            var input=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:hand_crank"));
            level.setBlockAndUpdate(power,input.defaultBlockState().setValue(BlockStateProperties.FACING,cross));
            var crank=(com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity)level.getBlockEntity(power);
            var a=(CraneGirder.Axle)level.getBlockEntity(low);
            var b=(CraneGirder.Axle)level.getBlockEntity(origin);
            var c=(CraneGirder.Axle)level.getBlockEntity(high);
            for(int i=0;i<12;i++){crank.tick();crank.turn(false);a.tick();b.tick();c.tick();}
            check(Math.abs(a.getSpeed())==32 && a.getSpeed()==b.getSpeed() && a.getSpeed()==c.getSpeed(),
                "transmission "+run+" "+d+" "+a.getSpeed()+" "+b.getSpeed()+" "+c.getSpeed());
            if(run!=CraneGirder.Run.VERTICAL)for(int count:new int[]{20,7,5}){
                double stride=1.4/count;
                p.moveTo(center.relative(d,-.7).add(0,1,0));
                p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,-2,0));
                double initial=p.getY();
                for(int sign:new int[]{1,-1}){
                    for(int i=0;i<count;i++){
                        double before=p.getY();
                        p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(d.getStepX()*stride*sign,-stride-.02,d.getStepZ()*stride*sign));
                        check(Math.abs(p.getY()-before)<stride+.02,"snag "+run+" "+p.position());
                    }
                    check(Math.abs(p.position().subtract(center).dot(Vec3.atLowerCornerOf(d.getNormal()))-.7*sign)<1e-5,
                        "walk "+run+" "+d+" "+p.position());
                    // Minecraft applies gravity before horizontal travel.
                    p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(0,-stride-.02,0));
                    double rise=sign==1 && run==CraneGirder.Run.DIAGONAL?1.4:0;
                    check(Math.abs(p.getY()-initial-rise)<.025,"walk height "+run+" "+p.position()+" from "+initial);
                }
            }
            p.moveTo(center.relative(cross,2));
            var click=new BlockHitResult(center.relative(cross,.5),cross,origin,false);
            var ctx=new UseOnContext(p,InteractionHand.MAIN_HAND,click);
            block.onWrenched(state,ctx);
            check(level.getBlockState(origin)==turned,"wrench switches a live run");
            for(int i=0;i<8;i++){crank.tick();crank.turn(false);a.tick();c.tick();}
            check(c.getSpeed()==0,"disconnected run stops after wrench "+run);
            for(int i=0;i<2;i++)block.onWrenched(level.getBlockState(origin),ctx);
            check(level.getBlockState(origin)==state,"three wrench turns restore the original run");
            for(var pos:new BlockPos[]{power,origin,high,low})level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
        System.out.println("PASS crane girder "+d+" smooth rays, walking both ways, placement, extension and 32 RPM in all three modes");
    }
    static Block part(String name){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:"+name));}
    static void yard(ServerLevel l,FakePlayer p,CraneGirder girder,BlockPos pos){
        var deck=part("industrial_catwalk").defaultBlockState();
        l.setBlockAndUpdate(pos,deck.setValue(BlockStateProperties.WATERLOGGED,true));
        l.setBlockAndUpdate(pos.east(),deck);
        var joined=l.getBlockState(pos);
        check(joined.getValue(BlockStateProperties.EAST) && joined.getFluidState().isSource()
            && joined.rotate(Rotation.CLOCKWISE_90).getValue(BlockStateProperties.SOUTH),"wet joined deck rotation");
        l.removeBlock(pos.east(),false);
        check(l.getBlockState(pos).getValue(BlockStateProperties.EAST)==false,"deck edge restoration");
        l.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        var beam=girder.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
        var crankPos=pos.west().south();
        l.setBlockAndUpdate(pos.west(),beam.setValue(CraneGirder.RUN,CraneGirder.Run.STRAIGHT));
        l.setBlockAndUpdate(pos,part("girder_corner").defaultBlockState());
        l.setBlockAndUpdate(pos.above(),beam.setValue(CraneGirder.RUN,CraneGirder.Run.VERTICAL));
        p.setShiftKeyDown(true);
        p.setYRot(Direction.EAST.toYRot());
        p.moveTo(Vec3.atCenterOf(pos.south(2)));
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(girder,2));
        var diagonal=new UseOnContext(p,InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
        check(p.getMainHandItem().useOn(diagonal).consumesAction() && l.getBlockState(pos.above().east())==beam,
            "diagonal starts at corner "+l.getBlockState(pos.above().east()));
        check(!p.getMainHandItem().useOn(diagonal).consumesAction() && p.getMainHandItem().getCount()==1,"occupied branch");
        p.setShiftKeyDown(false);
        l.setBlockAndUpdate(pos.above(2),part("catwalk_railing").defaultBlockState());
        l.setBlockAndUpdate(pos.above(2).east(),beam);
        check(l.getBlockState(pos.above(2)).getValue(BlockStateProperties.EAST),"railing connects to girder");
        l.removeBlock(pos.above(2),false);
        l.removeBlock(pos.above(2).east(),false);
        System.out.println("PASS crane catwalk waterlogging, connected trim, railings and restored edges");
        l.setBlockAndUpdate(crankPos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:hand_crank"))
            .defaultBlockState().setValue(BlockStateProperties.FACING,Direction.SOUTH));
        var crank=(com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity)l.getBlockEntity(crankPos);
        var input=(CraneGirder.Axle)l.getBlockEntity(pos.west());
        var hub=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)l.getBlockEntity(pos);
        var up=(CraneGirder.Axle)l.getBlockEntity(pos.above());
        var slope=(CraneGirder.Axle)l.getBlockEntity(pos.above().east());
        for(int i=0;i<15;i++){crank.tick();crank.turn(false);input.tick();hub.tick();up.tick();slope.tick();}
        check(Math.abs(input.getSpeed())==32 && hub.getSpeed()==input.getSpeed() && up.getSpeed()==input.getSpeed()
            && slope.getSpeed()==input.getSpeed(),"corner drive "+input.getSpeed()+" "+hub.getSpeed()+" "+up.getSpeed()+" "+slope.getSpeed());
        l.removeBlock(pos,false);
        for(int i=0;i<8;i++){crank.tick();crank.turn(false);input.tick();up.tick();slope.tick();}
        check(up.getSpeed()==0 && slope.getSpeed()==0,"corner disconnect");
        for(var at:new BlockPos[]{crankPos,pos.west(),pos.above(),pos.above().east()})l.removeBlock(at,false);
        System.out.println("PASS crane corner hand crank through straight, vertical and diagonal at 32 RPM and removal");
        var boom=part("telescopic_crane_boom");
        l.setBlockAndUpdate(pos,boom.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
        var motor=(bellwake.BellWinch.Drive)l.getBlockEntity(pos);
        p.setShiftKeyDown(false);
        p.moveTo(Vec3.atCenterOf(pos.south(2)));
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false);
        var ctx=new UseOnContext(p,InteractionHand.MAIN_HAND,hit);
        for(int reach:new int[]{6,7,8,4,5,6}){
            int saved=motor.saveWithoutMetadata(l.registryAccess()).getInt("Reach");
            check(saved==reach,"saved reach "+saved+" expected "+reach);
            ((com.simibubi.create.content.equipment.wrench.IWrenchable)boom).onWrenched(l.getBlockState(pos),ctx);
        }
        l.removeBlock(pos,false);
        System.out.println("PASS crane boom wrench cycle and saved reach from four through eight");
    }
    static void check(boolean test,String why){if(!test)throw new AssertionError(why);}
}
