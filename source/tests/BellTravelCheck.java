import net.minecraft.core.BlockPos;

/** Run in an isolated NeoForge client test harness with a backing server level. */
public final class BellTravelCheck {
 public static void run(net.minecraft.server.level.ServerLevel live) throws Exception{
   var level=new net.createmod.ponder.api.level.PonderLevel(BlockPos.ZERO,live){};
   var side=net.minecraft.world.level.Level.class.getField("isClientSide");
   side.setAccessible(true);side.setBoolean(level,true);
   var type=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse("bellwake:diving_bell"));
   var bell=(bellwake.DivingBell)type.create(level);
   bell.setSilent(true);
   bell.setPos(1.5,50,1.5);
   int frames=0;
   for(double speed:new double[]{-.0625,.0625,-.5,.5,-.0078125,.0078125}){
     double start=bell.getY();
     for(int i=1;i<=43;i++){
       double before=bell.getY();
       if(i<=40 && i!=12 && i!=13){
         double target=start+speed*i;
         bell.lerpTo(1.5,target,1.5,0,0,3);
         if(bell.getY()!=before || bell.lerpTargetY()!=target)throw new AssertionError("packet snap");
       }
       bell.setOldPosAndRot();
       bell.tick();
       double after=bell.getY();
       if((after-before)*speed<0 || Math.abs(after-before)>Math.abs(speed)*2.01)throw new AssertionError("travel acceleration");
       for(int k=0;k<=8;k++){
         double y=bell.getPosition(k/8f).y;
         if(Math.abs(y-(before+(after-before)*k/8))>1e-8)throw new AssertionError("discontinuous frame");
         frames++;
       }
     }
     if(bell.getY()!=start+speed*40)throw new AssertionError("stop");
   }
   bell.lerpTo(1.5,49.5,1.5,0,0,3);
   bell.lerpTo(1.5,49,1.5,0,0,3);
   bell.setOldPosAndRot();bell.tick();
   if(bell.getY()>=50 || bell.getY()<=49)throw new AssertionError("packet burst");
   bell.lerpTo(1.5,50,1.5,0,0,3);
   for(int j=0;j<3;j++)bell.tick();
   if(bell.getY()!=50)throw new AssertionError("reverse");
   bell.lerpTo(1.5,51,1.5,0,0,3);
   bell.lerpTo(1.5,72,1.5,0,0,3);bell.tick();
   if(bell.getY()!=72)throw new AssertionError("teleport");
   System.out.println("TRAVEL PASS "+frames+" frame samples at 4, 32 and 256 RPM, ascent and descent, delayed packets, braking, reversal and teleport");
 }
}
