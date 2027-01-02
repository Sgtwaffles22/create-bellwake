package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.*;
import java.util.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.Minecraft;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.minecraft.world.InteractionHand;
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
            draw(transform,buffer,light,overlay,tint,lit,1);
        }
        void draw(PoseStack.Pose transform,VertexConsumer buffer,int light,int overlay,int tint,boolean lit,float repeats) {
            // Head joint 4 is switchable lens glass. The visor and tool lights remain independent.
            boolean dark=joint==4 && !lit;
            int illumination=glow&&!dark?0xF000F0:light;
            if(dark)tint=net.minecraft.util.FastColor.ARGB32.multiply(tint,0xff43536a);
            float[] f=data;
            for (int v=0;v<4;v++) {
                int j=3+3*v;
                // Cabin panels use independent corners. Suit meshes retain rectangular UVs.
                int u=f.length==23?15+2*v:(v==0||v==3?15:17);
                int t=f.length==23?u+1:(v<2?18:16);
                buffer.addVertex(transform,f[j],f[j+1],f[j+2])
                    .setColor(tint).setUv(f[u],f[t]*repeats)
                    .setOverlay(overlay).setLight(illumination).setNormal(transform,f[0],f[1],f[2]);
            }
        }
    }
    static List<List<Face>> read(String suit) {
        var bones = new ArrayList<List<Face>>();
        int groups=suit.equals("diving_bell")?17:SLOTS.length;
        for(int i=0;i<groups;i++)bones.add(new ArrayList<>());
        String file = "/assets/bellwake/models/"+suit+".bin";
        try (var in = new DataInputStream(new BufferedInputStream(
                Objects.requireNonNull(SuitRenderer.class.getResourceAsStream(file),file)))) {
            int count = in.readInt();
            if (count < 1 || count > 20000) throw new IOException(file);
            for (int i=0; i<count; i++) {
                int bone = in.readUnsignedByte();
                int flags = in.readUnsignedByte();
                float[] f = new float[suit.equals("diving_bell")?23:19];
                for (int j=0; j<f.length; j++) f[j]=in.readFloat();
                bones.get(bone).add(new Face((flags&1)!=0,flags>>1,f));
            }
            if (in.read()!=-1) throw new IOException(file);
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return bones;
    }
    private static final int GLOVE=7; // First-person group in repack.py, independent of the tool mount.
    private record Rig(List<List<Face>> armor,List<List<Face>> view,ResourceLocation texture){
        VertexConsumer buffer(MultiBufferSource buffers){
            return buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        }
    }
    private static final Map<Suit,Rig> RIGS=new EnumMap<>(Suit.class);

    // This hook runs inside the vanilla swing, equip and map transforms, once per visible arm.
    @SubscribeEvent public static void arm(RenderArmEvent event){
        var player=event.getPlayer();
        if(player.isSpectator() || player.isInvisible() || !player.isAlive())return;
        if(drawArm(Diving.suit(player),event.getArm(),event.getPoseStack(),
                   event.getMultiBufferSource(),event.getPackedLight()))event.setCanceled(true);
    }

    static boolean drawArm(Suit suit,HumanoidArm arm,PoseStack pose,MultiBufferSource buffers,int light){
        var rig=RIGS.get(suit);
        if(rig==null)return false;
        boolean right=arm==HumanoidArm.RIGHT;
        var faces=rig.armor.get(right?3:7);
        if(faces.isEmpty())return false;
        var out=rig.buffer(buffers);
        pose.pushPose();
        // Match the player model's resting shoulder pivot and roll. Both gauntlets
        // already have their own knuckles, cuffs and sleeve in the wearable mesh.
        pose.translate((right?-5f:5f)/16,2f/16,0);
        pose.mulPose(Axis.ZP.rotation(right?.1f:-.1f));
        for(var face:faces)face.draw(pose.last(),out,light,OverlayTexture.NO_OVERLAY,-1);
        pose.popPose();
        return true;
    }

    @SubscribeEvent public static void hand(RenderHandEvent event) {
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (p==null || mc.getCameraEntity()!=p || !mc.options.getCameraType().isFirstPerson() ||
            p.isSpectator() || p.isInvisible() || !p.isAlive() || p.isScoping() ||
            !(event.getItemStack().getItem() instanceof DiveTool tool))return;
        Suit s=tool.model;
        var arm=event.getHand()==InteractionHand.MAIN_HAND?p.getMainArm():p.getMainArm().getOpposite();
        if(!RIGS.containsKey(s))return;
        var cycle=Mechanism.sample(s,Signals.elapsed(p,s,event.getHand(),event.getPartialTick()));
        float bob=(float)Math.sin((p.tickCount+event.getPartialTick())*.105)*.004f;
        firstPerson(Diving.suit(p),cycle,event.getPoseStack(),event.getMultiBufferSource(),
            event.getPackedLight(),event.getSwingProgress(),event.getEquipProgress(),bob,arm);
        event.setCanceled(true);
    }
    static void firstPerson(Suit worn,Mechanism cycle,PoseStack m,MultiBufferSource buffers,int light,
                            float swing,float equip,float bob,HumanoidArm arm){
        var tool=RIGS.get(cycle.suit());
        var out=tool.buffer(buffers);
        m.pushPose();
        boolean leftMount=cycle.suit()==Suit.LINEMAN;
        if((arm==HumanoidArm.LEFT)!=leftMount)m.scale(-1,1,1);
        cycle.view(m,swing,equip,bob);
        for(int i=0;i<tool.view.size();i++){
            if(i==GLOVE || tool.view.get(i).isEmpty() || !cycle.show(i))continue;
            m.pushPose();
            cycle.first(m,i);
            for(Face face:tool.view.get(i))face.draw(m.last(),out,light,OverlayTexture.NO_OVERLAY,-1);
            m.popPose();
        }
        // Keep the tool's grip pose. The fork was authored left-handed, so reflect
        // the thumb when borrowing a glove from an opposite-handed mount.
        Suit glove=worn==null?cycle.suit():worn;
        if(leftMount!=(glove==Suit.LINEMAN))m.scale(-1,1,1);
        var sleeve=RIGS.get(glove);
        if(sleeve!=tool)out=sleeve.buffer(buffers);
        for(Face face:sleeve.view.get(GLOVE))face.draw(m.last(),out,light,OverlayTexture.NO_OVERLAY,-1);
        m.popPose();
    }

    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        for (var handle : Bellwake.PIECES) {
            var item=handle.get();
            Suit suit=Suit.of(item.suit);
            var mesh=RIGS.computeIfAbsent(suit,key->
                new Rig(read(item.suit),read(item.suit+"_fp"),item.texture)).armor;
            event.registerItem(new IClientItemExtensions() {
                @Override public Model getGenericArmorModel(LivingEntity wearer, ItemStack stack,
                          EquipmentSlot slot, HumanoidModel<?> pose) {
                    // Historical tool bones belong to the held item layer only.
                    Worn worn=new Worn(mesh,pose,slot);
                    if(slot==EquipmentSlot.HEAD && wearer instanceof Player p)worn.lampOn=Headlamps.lit(p);
                    return worn;
                }
            }, item);
        }
    }
    static final class Worn extends Model {
        final List<List<Face>> mesh;
        boolean lampOn;
        final HumanoidModel<?> pose;
        final EquipmentSlot slot;
        Worn(List<List<Face>> mesh,HumanoidModel<?> pose,EquipmentSlot slot) {
            super(RenderType::armorCutoutNoCull);
            this.mesh=mesh; this.pose=pose; this.slot=slot;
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
                if (slot!=SLOTS[i] || i==4 || i==8 || mesh.get(i).isEmpty()) continue;
                matrices.pushPose();
                part(i).translateAndRotate(matrices);
                for (Face face : mesh.get(i)) face.draw(matrices.last(),buffer,light,overlay,tint,lampOn);
                matrices.popPose();
            }
        }
    }
}
