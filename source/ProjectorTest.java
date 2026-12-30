package bellwake;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.Proxy;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL30.*;
import bellwake.Diving.Suit;
public class ProjectorTest {
 static native int openGL();
 static ShaderInstance shader;
 static TextureTarget main,copy;
 static int W=960,H=540;
 static boolean underwater;
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
 static void init()throws Exception{
  System.load(Path.of("check/libpreview.so").toAbsolutePath().toString());
  check(openGL()==0,"egl");
  GL.createCapabilities();
  RenderSystem.initRenderThread();Tesselator.init();
  System.out.println("OpenGL "+glGetString(GL_VERSION)+" "+glGetString(GL_RENDERER));
  var pack=(PackResources)Proxy.newProxyInstance(ProjectorTest.class.getClassLoader(),new Class[]{PackResources.class},(p,m,a)->"Bellwake");
  ResourceProvider assets=id->{
   var url=ProjectorTest.class.getResource("/assets/"+id.getNamespace()+"/"+id.getPath());
   return url==null?Optional.empty():Optional.of(new Resource(pack,url::openStream));
  };
  shader=new ShaderInstance(assets,ResourceLocation.parse("bellwake:headlamp"),DefaultVertexFormat.POSITION);
  check(glGetProgrami(shader.getId(),GL_LINK_STATUS)!=0,"link");
  for(String u:new String[]{"InvViewProj","Count","Underwater","Beam0","Beam1","Beam2","Beam3"})check(shader.getUniform(u)!=null,"uniform "+u);
  System.out.println("PASS Minecraft ShaderInstance compiled and linked the packaged shader and uniforms");
  main=new TextureTarget(W,H,true,false);
  copy=new TextureTarget(W,H,false,false);
  System.out.println("framebuffers "+main.frameBufferId+" "+copy.frameBufferId);
 }
 static ByteBuffer rgb=ByteBuffer.allocateDirect(4*W*H);
 static FloatBuffer depth=ByteBuffer.allocateDirect(4*W*H).order(ByteOrder.nativeOrder()).asFloatBuffer();
 static final float NEAR=.05f,FAR=256f;
 static Matrix4f PROJ=new Matrix4f().perspective((float)Math.toRadians(70),W/(float)H,NEAR,FAR);
 static void scene(Path folder)throws Exception{
  BufferedImage img=ImageIO.read(folder.resolve("scene.png").toFile());
  var z=ByteBuffer.wrap(Files.readAllBytes(folder.resolve("scene.bin"))).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
  for(int y=H-1;y>=0;y--)for(int x=0;x<W;x++){
   int c=img.getRGB(x,y);rgb.put((byte)(c>>16)).put((byte)(c>>8)).put((byte)c).put((byte)255);
   float d=z.get(y*W+x);depth.put(FAR*(d-NEAR)/(d*(FAR-NEAR)));
  }
  rgb.flip();depth.flip();
 }
 static org.joml.Vector4f clear=new Vector4f(0,0,0,-1);
 static final Vec3 look=new Vec3(0,0,-1);
 static BufferedImage draw(int tex,Matrix4f... lights){
  int err=glGetError();check(err==0,"GL before "+err);
  RenderSystem.activeTexture(GL_TEXTURE0);
  GlStateManager._bindTexture(main.getColorTextureId());
  glTexSubImage2D(GL_TEXTURE_2D,0,0,0,W,H,GL_RGBA,GL_UNSIGNED_BYTE,rgb);
  GlStateManager._bindTexture(main.getDepthTextureId());
  glTexSubImage2D(GL_TEXTURE_2D,0,0,0,W,H,GL_DEPTH_COMPONENT,GL_FLOAT,depth);
  GlStateManager._bindTexture(0);
  shader.safeGetUniform("InvViewProj").set(new Matrix4f(PROJ).invert());
  shader.safeGetUniform("Count").set(lights.length);
  shader.safeGetUniform("Underwater").set(underwater?1:0);
  for(int i=0;i<lights.length;i++)shader.safeGetUniform("Beam"+i).set(lights[i]);
  LampRenderer.project(main,copy,shader,tex==0?main.getColorTextureId():tex);
  main.bindWrite(true);
  ByteBuffer out=ByteBuffer.allocateDirect(W*H*4);
  glReadPixels(0,0,W,H,GL_RGBA,GL_UNSIGNED_BYTE,out);
  err=glGetError();check(err==0,"GL after "+err);
  BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
  for(int y=H-1;y>=0;y--)for(int x=0;x<W;x++){
   int c=out.getInt();img.setRGB(x,y,c>>>8);
  }
  return img;
 }
 static int center(BufferedImage img){return img.getRGB(W/2,H/2)&0xffffff;}
 static int red(BufferedImage img){return center(img)>>16;}
 // Render a black-to-gray step wedge at 5 blocks. One sky pixel sits inside
 // the cone so a broken depth guard cannot pass by virtue of the cone cutoff.
 static void darkness(){
  rgb.clear();depth.clear();
  int[] ramp={0,1,2,4,8,16,25,52,190,240,0};
  for(int y=0;y<H;y++)for(int x=0;x<W;x++){
   int i=x-W/2;
   int c=i>=0&&i<ramp.length?ramp[i]:0;
   rgb.putInt(c*0x01010100+255);
   depth.put(i==10?1f:FAR*(5-NEAR)/(5*(FAR-NEAR)));
  }
  rgb.flip();depth.flip();
  underwater=true;
  var off=draw(0);
  check(center(off)==0,"no beam when disabled");
  for(Suit suit:Suit.values()){
   var beam=Beam.of(suit);
   var light=beam.uniforms(Vec3.ZERO,look,clear);
   underwater=false;
   var dry=draw(0,light);
   underwater=true;
   var wet=draw(0,light);
   int core=center(wet);
   check(red(wet)>=16 && red(wet)<=34 && red(wet)>red(dry)*2,"dark-surface floor "+suit);
   check(suit==Suit.LINEMAN?(core&255)>red(wet):red(wet)>(core&255),"underwater tint "+suit);
   int last=-1;
   for(int i=0;i<8;i++){
    int r=(wet.getRGB(W/2+i,H/2)>>>16)&255;
    check(r>last,"shadow contrast "+suit+" value "+ramp[i]);
    last=r;
   }
   for(int i=8;i<=10;i++)check(wet.getRGB(W/2+i,H/2)==dry.getRGB(W/2+i,H/2),"highlights and sky "+suit);
   check(wet.getRGB(0,0)==off.getRGB(0,0),"dark water off-axis "+suit);
   check(red(draw(0,beam.uniforms(new Vec3(0,0,16),look,clear)))==0,"dark water range "+suit);
   System.out.println("PASS "+suit+" underwater at 5 blocks, black surface RGB "+
      red(wet)+"/"+((core>>8)&255)+"/"+(core&255)+" (dry red "+red(dry)+"), shadow contrast, range, edges, sky and highlights");
  }
  underwater=false;
 }
 // A close wall with colored swatches, a midtone ramp and two very dark
 // pixels. Measure actual shader output, including four superimposed beams.
 static void colors(){
  int[] samples={0x240804,0x061e20,0x040a32,0x482d0b,0x120509,0x05040f,0x600909,
                 0x020101,0x010102,0x181818,0x303030,0x484848,0x606060,0x787878,0x909090,0xb0b0b0,0xec8011};
  rgb.clear();depth.clear();
  for(int y=0;y<H;y++)for(int x=0;x<W;x++){
   int i=x-W/2+samples.length/2;
   int c=i>=0&&i<samples.length?samples[i]:0;
   rgb.putInt((c<<8)|255);
   depth.put(FAR*(2-NEAR)/(2*(FAR-NEAR)));
  }
  rgb.flip();depth.flip();
  for(var s:Suit.values()){
   var beam=Beam.of(s).uniforms(Vec3.ZERO,look,clear);
   for(boolean wet:new boolean[]{true,false}){
    underwater=wet;
    for(int n:new int[]{1,4}){
     var img=n==1?draw(0,beam):draw(0,beam,beam,beam,beam);
     int last=0;
     for(int i=0;i<samples.length;i++){
      int result=img.getRGB(W/2+i-samples.length/2,H/2)&0xffffff;
      int r=result>>16,g=result>>8&255,b=result&255;
      int hi=Math.max(r,Math.max(g,b)),lo=Math.min(r,Math.min(g,b));
      if(i<7){
       check(hi-lo>=hi*0.53 && hi<190,"retained saturation "+i+" "+s+" "+Integer.toHexString(result));
       check(i==1 ? Math.min(g,b)>r*2 : i==2||i==5 ? b>r&&b>g : r>g&&r>b,"material hue "+s);
      }else if(i<9){
       check(i==7?r>b:b>r,"faint color "+s);
      }else if(i<16){
       check(hi>last+3 && hi<190,"midtone contrast "+s+" "+hi+" after "+last);
       last=hi;
      }else check(result==samples[i],"bright colors unchanged");
     }
    }
   }
   System.out.println("PASS "+s+" close red, teal, blue and ochre stay distinct, shadow hue and midtone contrast survive 1 and 4 beams above and below water");
  }
  underwater=false;
 }
 static void test()throws Exception{
  rgb.clear();depth.clear();
  for(int j=0;j<W*H;j++){rgb.putInt(0x191919ff);depth.put(FAR*(5-NEAR)/(5*(FAR-NEAR)));}
  rgb.flip();depth.flip();
  var base=draw(0);check(center(base)==0x191919,"unlit color");
  for(Suit s:Suit.values()){
   Beam beam=Beam.of(s);
   var front=beam.uniforms(Vec3.ZERO,look,clear);
   var lit=draw(0,front);
   int r=red(lit),b=center(lit)&255;
   check(r>80 && (s==Suit.LINEMAN?b>r:r>b),"profile "+s+" red="+r+" blue="+b);
   check((lit.getRGB(0,0)&0xffffff)==center(base),"unlit edges");
   check(red(draw(0,beam.uniforms(Vec3.ZERO,new Vec3(1,0,0),clear)))==25,"turned away");
   check(red(draw(0,beam.uniforms(new Vec3(0,0,16),look,clear)))==25,"out of range");
   System.out.println("PASS "+s+" visible detail, tint, off-axis and distance cutoff (center red "+r+", blue "+b+")");
  }
  var original=PROJ;
  PROJ=new Matrix4f(original).rotateY((float)Math.PI/2);
  check(red(draw(0,Beam.of(Suit.SOUNDER).uniforms(Vec3.ZERO,new Vec3(1,0,0),clear)))>80,"rotated view");
  check(red(draw(0,Beam.of(Suit.SOUNDER).uniforms(Vec3.ZERO,look,clear)))==25,"old direction");
  PROJ=original;
  System.out.println("PASS rotating the view rotates the beam");
  var map=new net.minecraft.client.renderer.texture.DynamicTexture(1600,160,true);
  var other=Beam.of(Suit.SOUNDER).uniforms(new Vec3(1,0,0),new Vec3(-1,0,-5),new Vector4f(20.5f,20.5f,20.5f,40));
  map.upload();
  check(red(draw(map.getId(),other))>80,"side lamp reaches center");
  for(int x=0;x<40;x++)for(int y=0;y<40;y++)map.getPixels().setPixelRGBA(18*40+x,40+y,0xffffffff);
  map.upload();
  check(red(draw(map.getId(),other))==25,"solid wall shadows distant point");
  var own=Beam.of(Suit.LINEMAN).uniforms(Vec3.ZERO,look,clear);
  check(red(draw(map.getId(),own,other))==red(draw(0,own)),"blocked source does not stack");
  check(red(draw(0,own,own,own,own))>red(draw(0,own)),"multiple sources");
  underwater=true;
  check(red(draw(map.getId(),other))==25,"wall still occludes underwater");
  underwater=false;
  map.close();
  System.out.println("PASS multiple lights, intervening wall, unobstructed path, framebuffer and texture sampling");
 }
 public static void main(String[] args)throws Exception{
  init();test();darkness();colors();
  if(args.length>0){
   rgb.clear();depth.clear();scene(Path.of(args[0]));
   ImageIO.write(draw(0),"png",new File("off.png"));
   for(var s:Suit.values()){
    var lamp=Beam.of(s).uniforms(Vec3.ZERO,look,clear);
    underwater=false;
    ImageIO.write(draw(0,lamp),"png",new File(s.name()+"-baseline.png"));
    underwater=true;
    ImageIO.write(draw(0,lamp),"png",new File(s.name()+".png"));
   }
  }
  shader.close();main.destroyBuffers();copy.destroyBuffers();
 }
}
