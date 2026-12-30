package bellwake;

import bellwake.Diving.Suit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Third-person mechanisms follow the equipped items independently of armor. */
@EventBusSubscriber(modid="bellwake", value=Dist.CLIENT)
public final class HeldTools {
    private static final EnumMap<Suit, List<SuitRenderer.Face>> MESH = new EnumMap<>(Suit.class);

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Only player models have this layer. Keep the handheld item for mobs and stands.
            ItemPropertyFunction player = (stack, level, wearer, seed) ->
                wearer instanceof AbstractClientPlayer ? 1f : 0f;
            ItemProperties.register(Bellwake.DRILL.get(), Bellwake.id("player"), player);
            for (var handle : Bellwake.TOOLS)
                ItemProperties.register(handle.get(), Bellwake.id("player"), player);
        });
    }

    @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer)
                renderer.addLayer(new Layer(renderer));
        }
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(PlayerRenderer renderer) { super(renderer); }

        @Override public void render(PoseStack matrices, MultiBufferSource buffers, int light,
                AbstractClientPlayer player, float walk, float amount, float partial, float age,
                float yaw, float pitch) {
            if (player.isSpectator()) return;
            if(Signals.lifting(player) && !player.isInvisible()){
                // Back-mounted rescue pack. The outer red cylinders and reflective
                // bands stay legible below the reach of ambient skylight.
                matrices.pushPose();
                getParentModel().body.translateAndRotate(matrices);
                matrices.translate(0,.315,.725);
                matrices.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180));
                float pulse=.5f+.5f*(float)Math.sin(age*.65f);
                matrices.scale(1.14f,1.05f,1.04f);
                int beacon=net.minecraft.client.renderer.LightTexture.pack(11+(int)(pulse*4),15);
                net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(
                    Bellwake.ASCENT.toStack(),net.minecraft.world.item.ItemDisplayContext.FIXED,beacon,
                    OverlayTexture.NO_OVERLAY,matrices,buffers,player.level(),player.getId());
                matrices.popPose();
            }
            for (InteractionHand hand : InteractionHand.values()) {
                var held=player.getItemInHand(hand);
                if(!(held.getItem() instanceof PneumaticDrill || held.getItem() instanceof DiveTool))continue;
                HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                    ? player.getMainArm() : player.getMainArm().getOpposite();
                if(held.getItem() instanceof PneumaticDrill){
                    matrices.pushPose();
                    getParentModel().translateToHand(arm,matrices);
                    matrices.translate(0,.49,-.08);
                    matrices.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-18));
                    matrices.scale(.8f,.8f,.8f);
                    boolean drill=player.swinging && player.swingingArm==hand && player.isUnderWater();
                    DredgeRenderer.drill(matrices,buffers.getBuffer(RenderType.entityCutoutNoCull(DredgeRenderer.TEXTURE)),
                        light,OverlayTexture.NO_OVERLAY,-1,drill?age*1.36f:0,true);
                    matrices.popPose();
                    continue;
                }
                var tool=(DiveTool)held.getItem();
                var cycle = Mechanism.sample(tool.model, Signals.elapsed(player, tool.model, hand, partial));
                var out = buffers.getBuffer(RenderType.entityCutoutNoCull(tool.texture));
                matrices.pushPose();
                getParentModel().translateToHand(arm, matrices);
                draw(matrices, out, light, arm, cycle);
                matrices.popPose();
            }
        }
    }

    static void draw(PoseStack matrices, VertexConsumer out, int light, HumanoidArm arm, Mechanism cycle) {
        // These meshes are already relative to the arm pivot. Reflect the whole assembly
        // before applying its authored hinges. PoseStack reflects the normals as well.
        var faces = MESH.computeIfAbsent(cycle.suit(), suit ->
            SuitRenderer.read(suit.name().toLowerCase(Locale.ROOT)).get(suit == Suit.LINEMAN ? 8 : 4));
        matrices.pushPose();
        if ((arm == HumanoidArm.LEFT) != (cycle.suit() == Suit.LINEMAN)) matrices.scale(-1, 1, 1);
        int joint = 0;
        for (var face : faces) {
            if (joint != face.joint()) {
                if (joint != 0) matrices.popPose();
                joint = face.joint();
                if (joint != 0) {
                    matrices.pushPose();
                    cycle.worn(matrices, joint);
                }
            }
            face.draw(matrices.last(), out, light, OverlayTexture.NO_OVERLAY, -1);
        }
        if (joint != 0) matrices.popPose();
        matrices.popPose();
    }
}
