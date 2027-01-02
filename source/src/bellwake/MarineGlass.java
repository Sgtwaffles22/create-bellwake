package bellwake;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Entity glass draws before translucent terrain. Keep the depth test for the
 * surrounding frame, but never let a clear pane erase the water behind it. */
final class MarineGlass extends RenderType {
    private MarineGlass(){super("bellwake_glass",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,
        1536,false,true,()->{},()->{});}
    private static final Map<ResourceLocation,RenderType> TYPES=new HashMap<>();
    static RenderType of(ResourceLocation atlas){
        return TYPES.computeIfAbsent(atlas,key->create("bellwake_glass",DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,1536,false,true,CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(key,false,false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE).createCompositeState(false)));
    }
}
