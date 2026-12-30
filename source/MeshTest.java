package bellwake;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.EquipmentSlot;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
public class MeshTest {
 static class Record implements VertexConsumer {
  int count=0;int lit=0;
  public VertexConsumer addVertex(float x,float y,float z){ if(!Float.isFinite(x+y+z))throw new AssertionError();count++;return this; }
  public VertexConsumer setColor(int a,int b,int c,int d){return this;}
  public VertexConsumer setUv(float x,float y){if(!(x>0&&x<=1&&y>0&&y<=1))throw new AssertionError();return this;}
  public VertexConsumer setUv1(int x,int y){return this;}
  public VertexConsumer setUv2(int x,int y){if(x==240&&y==240)lit++;return this;}
  public VertexConsumer setNormal(float a,float b,float c){return this;}
 }
 static class Capture extends Record {
  ByteBuffer data=ByteBuffer.allocate(500000).order(ByteOrder.LITTLE_ENDIAN);
  public VertexConsumer addVertex(float x,float y,float z){
   super.addVertex(x,y,z);
   data.putFloat(x).putFloat(y).putFloat(z);
   return this;
  }
  public VertexConsumer setUv(float x,float y){super.setUv(x,y);data.putFloat(x).putFloat(y);return this;}
  public VertexConsumer setUv2(int x,int y){super.setUv2(x,y);data.putFloat(x==240&&y==240?1:0);return this;}
  public VertexConsumer setNormal(float x,float y,float z){data.putFloat(x).putFloat(y).putFloat(z);return this;}
  byte[] finish(){return Arrays.copyOf(data.array(),data.position());}
 }
 static void testCycle(String name,HumanoidModel<?> pose) throws Exception {
  var suit=Diving.Suit.of(name);var model=SuitRenderer.read(name+"_fp");
  var body=SuitRenderer.read(name);
  for(var main:net.minecraft.world.entity.HumanoidArm.values()) {
   var arm=suit.handFor(main)==net.minecraft.world.InteractionHand.MAIN_HAND?main:main.getOpposite();
   if((arm==net.minecraft.world.entity.HumanoidArm.LEFT)!=name.equals("lineman"))throw new AssertionError("hand");
  }
  var drawn=new Capture();
  var testStack=new PoseStack();
  SuitRenderer.firstPerson(model,Mechanism.sample(suit,-1),testStack,drawn,44,.4f,.75f,.003f);
  if(!testStack.clear()||drawn.count==0)throw new AssertionError("equip and swing");
  System.out.println("PASS "+name+" left and right hand preferences, swing and equip");
  var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
  var stroke=new Signals.Stroke(248,suit);Signals.Stroke.CODEC.encode(buf,stroke);
  if(!stroke.equals(Signals.Stroke.CODEC.decode(buf)))throw new AssertionError("feedback packet");
  buf.release();
  Set<Integer> frames=new HashSet<>(),wornFrames=new HashSet<>();
  byte[] idle=null; int end=Mechanism.duration(suit)*2;
  for(int i=-1;i<=end;i++) {
   var stack=new PoseStack();var fp=new Capture();var motion=Mechanism.sample(suit,.5f*i);
   SuitRenderer.firstPerson(model,motion,stack,fp,0,0,0,0);
   byte[] data=fp.finish();
   if(!stack.clear()||fp.count<600||(suit!=Diving.Suit.BREAKER&&fp.lit==0)||data.length!=fp.count*36)throw new AssertionError("bad viewmodel");
   if(i<0)idle=data;
   if(i==end&&!Arrays.equals(idle,data))throw new AssertionError("cycle didn't reset");
   frames.add(Arrays.hashCode(data));
   if(System.getenv("CAPTURE")!=null)Files.write(Path.of("renders",name+i+".mesh"),data);
   var worn=new SuitRenderer.Worn(body,pose,EquipmentSlot.CHEST,true,true);
   worn.cycle=motion;
   var world=new Capture();
   worn.renderToBuffer(stack,world,0,0,-1);
   if (!stack.clear())throw new AssertionError("unbalanced worn pose");
   wornFrames.add(Arrays.hashCode(world.finish()));
  }
  if(frames.size()<20||wornFrames.size()<10)throw new AssertionError("static model");
  System.out.println("PASS "+name+" cycle, stroke packet and reset ("+frames.size()+" distinct first person, "+wornFrames.size()+" worn poses)");
 }
 public static void main(String[] args) throws Exception {
  if (Visor.trim(Diving.Suit.BREAKER,.0,false,false,false,false)>=0
    || Visor.trim(Diving.Suit.LINEMAN,-.04,false,false,false,false)!=0
    || Visor.trim(Diving.Suit.SOUNDER,0,true,false,false,false)<=0
    || Visor.trim(Diving.Suit.SOUNDER,0,false,true,false,false)>=0
    || Visor.trim(Diving.Suit.BREAKER,.6,false,true,false,false)!=.6)
      throw new AssertionError("trim");
  System.out.println("PASS ascent, descent, ballast, depth hold and impulse handling");
  var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
  var echo=new Signals.Echo(List.of(new Signals.Contact(new net.minecraft.core.BlockPos(-43,-1000,512),true),
      new Signals.Contact(new net.minecraft.core.BlockPos(128,27,-128),false)));
  Signals.Echo.CODEC.encode(buf,echo);
  if(!echo.equals(Signals.Echo.CODEC.decode(buf)))throw new AssertionError("echo codec");
  buf.release();
  System.out.println("PASS sonar packet round trip at depth");
  var pose=new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot());
  for(String name:List.of("sounder","breaker","lineman")) {
   testCycle(name,pose);
   var mesh=SuitRenderer.read(name);
   for(boolean free:new boolean[]{true,false}) {
    pose.leftArm.xRot=free?-.2f:1.4f;pose.head.yRot=free?.3f:-.8f;
    int sum=0;
    for(var s:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){
      var r=new Record();var stack=new PoseStack();
      new SuitRenderer.Worn(mesh,pose,s,free,free).renderToBuffer(stack,r,0,0,-1);
      if(r.count==0||!stack.clear()||(s==EquipmentSlot.HEAD&&r.lit==0))throw new AssertionError(s);
      sum+=r.count;
    }
    int total=0;
    for(int j=0;j<mesh.size();j++)if(free||(j!=4&&j!=8))total+=mesh.get(j).size()*4;
    if(sum!=total)throw new AssertionError(sum+" != "+total);
    System.out.println(name+" attachments="+free+" vertices="+sum+" OK");
   }
  }
 }
}
