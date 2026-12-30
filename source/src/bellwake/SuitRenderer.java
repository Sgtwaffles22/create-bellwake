package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.*;
import java.util.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.minecraft.core.component.DataComponents;
import bellwake.Diving.Suit;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid="bellwake", value=Dist.CLIENT)
public final class SuitRenderer {
    // Bone order matches models.py. Each vertex is relative to its vanilla limb pivot.
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
        EquipmentSlot.CHEST,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,
        EquipmentSlot.CHEST,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    record Face(boolean glow,int joint,float[] data) {
        void draw(PoseStack.Pose transform,VertexConsumer buffer,int light,int overlay,int tint) {
            draw(transform,buffer,light,overlay,tint,true);
        }
        void draw(PoseStack.Pose transform,VertexConsumer buffer,int light,int overlay,int tint,boolean lit) {
            // Head joint 4 is switchable lens glass. The visor and tool lights remain independent.
            boolean dark=joint==4 && !lit;
            int illumination=glow&&!dark?0xF000F0:light;
            if(dark)tint=net.minecraft.util.FastColor.ARGB32.multiply(tint,0xff43536a);
            float[] f=data;
            for (int v=0;v<4;v++) {
                int j=3+3*v;
                buffer.addVertex(transform,f[j],f[j+1],f[j+2])
                    .setColor(tint).setUv(f[v==0||v==3?15:17], f[v<2?18:16])
                    .setOverlay(overlay).setLight(illumination).setNormal(transform,f[0],f[1],f[2]);
            }
        }
    }
    static List<List<Face>> read(String suit) {
        var bones = new ArrayList<List<Face>>();
        for (var slot : SLOTS) bones.add(new ArrayList<>());
        String file = "/assets/bellwake/models/"+suit+".bin";
        try (var in = new DataInputStream(new BufferedInputStream(
                Objects.requireNonNull(SuitRenderer.class.getResourceAsStream(file),file)))) {
            int count = in.readInt();
            if (count < 1 || count > 20000) throw new IOException(file);
            for (int i=0; i<count; i++) {
                int bone = in.readUnsignedByte();
                int flags = in.readUnsignedByte();
                float[] f = new float[19];
                for (int j=0; j<f.length; j++) f[j]=in.readFloat();
                bones.get(bone).add(new Face((flags&1)!=0,flags>>1,f));
            }
            if (in.read()!=-1) throw new IOException(file);
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return bones;
    }
    private static final Map<Suit,List<List<Face>>> VIEWS=new EnumMap<>(Suit.class);
    @SubscribeEvent public static void hand(RenderHandEvent event) {
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (p==null || mc.getCameraEntity()!=p || !mc.options.getCameraType().isFirstPerson() ||
            p.isSpectator() || p.isInvisible() || !p.isAlive() || p.isScoping() || !event.getItemStack().isEmpty())return;
        ItemStack chest=p.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof Bellwake.Piece piece))return;
        Suit s=Suit.of(piece.suit);
        if (event.getHand()!=s.hand(p) || !p.getItemInHand(event.getHand()).isEmpty()
            || p.getMainHandItem().has(DataComponents.MAP_ID))return;
        var model=VIEWS.get(s);
        if (model==null)return;
        var cycle=Mechanism.sample(s,Signals.elapsed(p,s,event.getPartialTick()));
        var consumer=event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(piece.texture));
        float bob=(float)Math.sin((p.tickCount+event.getPartialTick())*.105)*.004f;
        firstPerson(model,cycle,event.getPoseStack(),consumer,event.getPackedLight(),event.getSwingProgress(),event.getEquipProgress(),bob);
        event.setCanceled(true);
    }
    static void firstPerson(List<List<Face>> model,Mechanism cycle,PoseStack m,VertexConsumer out,int light,
                             float swing,float equip,float bob) {
        m.pushPose();
        cycle.view(m,swing,equip,bob);
        for(int i=0;i<model.size();i++){
            if(model.get(i).isEmpty() || !cycle.show(i))continue;
            m.pushPose();
            cycle.first(m,i);
            for(Face face:model.get(i))face.draw(m.last(),out,light,OverlayTexture.NO_OVERLAY,-1);
            m.popPose();
        }
        m.popPose();
    }

    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        var cache = new HashMap<String,List<List<Face>>>();
        for (var handle : Bellwake.PIECES) {
            var item=handle.get();
            Suit suit=Suit.of(item.suit);
            VIEWS.computeIfAbsent(suit,key->read(item.suit+"_fp"));
            var mesh=cache.computeIfAbsent(item.suit, SuitRenderer::read);
            event.registerItem(new IClientItemExtensions() {
                @Override public Model getGenericArmorModel(LivingEntity wearer, ItemStack stack,
                          EquipmentSlot slot, HumanoidModel<?> pose) {
                    boolean right = wearer.getMainArm()==HumanoidArm.RIGHT;
                    boolean main = wearer.getMainHandItem().isEmpty(), off=wearer.getOffhandItem().isEmpty();
                    Worn worn=new Worn(mesh, pose, slot, right?main:off, right?off:main);
                    if(slot==EquipmentSlot.HEAD && wearer instanceof Player p)worn.lampOn=Headlamps.lit(p);
                    if(slot==EquipmentSlot.CHEST && wearer instanceof Player p) {
                        float partial=Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
                        worn.cycle=Mechanism.sample(suit,Signals.elapsed(p,suit,partial));
                    }
                    return worn;
                }
            }, item);
        }
    }
    static final class Worn extends Model {
        final List<List<Face>> mesh;
        Mechanism cycle;
        boolean lampOn;
        final HumanoidModel<?> pose;
        final EquipmentSlot slot;
        final boolean rightFree, leftFree;
        Worn(List<List<Face>> mesh,HumanoidModel<?> pose,EquipmentSlot slot,boolean right,boolean left) {
            super(RenderType::armorCutoutNoCull);
            this.mesh=mesh; this.pose=pose; this.slot=slot; rightFree=right; leftFree=left;
        }
        ModelPart part(int i) {
            return switch(i) {
                case 0 -> pose.head;
                case 1,2 -> pose.body;
                case 3,4 -> pose.rightArm;
                case 5,6 -> pose.rightLeg;
                case 7,8 -> pose.leftArm;
                default -> pose.leftLeg;
            };
        }
        @Override public void renderToBuffer(PoseStack matrices, VertexConsumer buffer, int light, int overlay, int tint) {
            for (int i=0; i<SLOTS.length; i++) {
                if (slot!=SLOTS[i] || (i==4&&!rightFree) || (i==8&&!leftFree) || mesh.get(i).isEmpty()) continue;
                matrices.pushPose();
                part(i).translateAndRotate(matrices);
                int joint=0;
                for (Face face : mesh.get(i)) {
                    if (cycle!=null && joint!=face.joint()) {
                        if (joint!=0)matrices.popPose();
                        joint=face.joint();
                        if (joint!=0) {
                            matrices.pushPose();
                            cycle.worn(matrices,joint);
                        }
                    }
                    face.draw(matrices.last(),buffer,light,overlay,tint,lampOn);
                }
                if(joint!=0)matrices.popPose();
                matrices.popPose();
            }
        }
    }
}
