package bellwake;

import com.google.gson.Gson;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IModelBuilder;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.SimpleUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;

/** Bake local plate facets once per model rotation, into the normal chunk render layer. */
@EventBusSubscriber(modid="bellwake", value=Dist.CLIENT)
public final class WreckModel extends SimpleUnbakedGeometry<WreckModel> {
    private record Face(String texture, float[][] vertices) {}
    private final Face[] faces;

    private WreckModel(Face[] faces) { this.faces = faces; }

    @SubscribeEvent
    public static void loaders(ModelEvent.RegisterGeometryLoaders event) {
        Gson gson = new Gson();
        event.register(Bellwake.id("wreck"), (IGeometryLoader<WreckModel>) (json, context) ->
            new WreckModel(gson.fromJson(json.get("faces"), Face[].class)));
    }

    @Override protected void addQuads(IGeometryBakingContext ctx, IModelBuilder<?> builder, ModelBaker baker,
            Function<Material, TextureAtlasSprite> sprites, ModelState state) {
        var transform = state.getRotation().getMatrix();
        for (var face : faces) {
            var points = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                var v = face.vertices()[i];
                var point = new Vector3f(v[0] - .5f, v[1] - .5f, v[2] - .5f);
                points[i] = transform.transformPosition(point).add(.5f, .5f, .5f);
            }
            var n = new Vector3f(points[1]).sub(points[0]).cross(new Vector3f(points[2]).sub(points[0])).normalize();
            var side = Direction.getNearest(n.x, n.y, n.z);
            var sprite = sprites.apply(ctx.getMaterial(face.texture()));
            var writer = new QuadBakingVertexConsumer();
            writer.setSprite(sprite);
            writer.setDirection(side);
            boolean boundary = true;
            for (int i = 0; i < 4; i++) {
                var p = points[i];
                var v = face.vertices()[i];
                float plane = (p.x-.5f)*side.getStepX() + (p.y-.5f)*side.getStepY() + (p.z-.5f)*side.getStepZ();
                boundary &= Math.abs(plane-.5f) < .00001f;
                writer.addVertex(p.x,p.y,p.z).setColor(255,255,255,255)
                    .setUv(sprite.getU(v[3]),sprite.getV(v[4])).setNormal(n.x,n.y,n.z);
            }
            var quad = writer.bakeQuad();
            if (boundary) builder.addCulledFace(side, quad);
            else builder.addUnculledFace(quad);
        }
    }
}
