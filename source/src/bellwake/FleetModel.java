package bellwake;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IModelBuilder;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.*;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;

/** Clip once at authoring time, stream facets through normal chunk baking at runtime. */
@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class FleetModel extends SimpleUnbakedGeometry<FleetModel> {
    @SubscribeEvent
    public static void register(ModelEvent.RegisterGeometryLoaders event) {
        event.register(Bellwake.id("fleet"),(IGeometryLoader<FleetModel>)(json,ctx)->new FleetModel());
    }

    @Override protected void addQuads(IGeometryBakingContext ctx,IModelBuilder<?> builder,ModelBaker baker,
            Function<Material,TextureAtlasSprite> sprites,ModelState state) {
        // Geometry depends on the cell stored in the block state.
    }

    @Override public BakedModel bake(IGeometryBakingContext ctx,ModelBaker baker,
            Function<Material,TextureAtlasSprite> sprites,ModelState state,ItemOverrides overrides) {
        return new Surface(super.bake(ctx,baker,sprites,state,overrides),sprites.apply(ctx.getMaterial("shell")));
    }

    private static byte[][] read(String name) {
        try (var stream=new DataInputStream(Objects.requireNonNull(FleetModel.class.getResourceAsStream(
                "/assets/bellwake/models/"+name+".shell")))) {
            var pieces=new ArrayList<byte[]>();
            int high;
            while ((high=stream.read())!=-1) {
                int n=(high<<8)+stream.readUnsignedByte();
                byte[] data=new byte[31*n];
                stream.readFully(data);
                pieces.add(data);
            }
            return pieces.toArray(byte[][]::new);
        } catch (IOException e) {
            throw new IllegalStateException("Bad shell mesh for "+name,e);
        }
    }

    private static final class Surface extends BakedModelWrapper<BakedModel> {
        private final TextureAtlasSprite sprite;
        private final Map<String,byte[][]> geometry=new ConcurrentHashMap<>();
        Surface(BakedModel parent,TextureAtlasSprite sprite) {
            super(parent);
            this.sprite=sprite;
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,ModelData data,RenderType layer) {
            return getQuads(state,side,random);
        }
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random) {
            if (side!=null || state==null || !(state.getBlock() instanceof FleetHull hull)) return List.of();
            var input=java.nio.ByteBuffer.wrap(geometry.computeIfAbsent(hull.ship,FleetModel::read)[hull.offset+hull.index(state)]);
            int turn=FleetHull.turn(state);
            var result=new ArrayList<BakedQuad>(input.remaining()/31*2);
            var xyz=new Vector3f[]{new Vector3f(),new Vector3f(),new Vector3f()};
            var u=new float[3];
            var v=new float[3];
            var normal=new Vector3f();
            var edge=new Vector3f();
            var writer=new QuadBakingVertexConsumer();
            while (input.hasRemaining()) {
                int shade=Math.min(255,Math.round((input.get()&255)*1.275f));
                for (int i=0;i<3;i++) {
                    float x=input.getChar()/40000f-.25f,y=input.getChar()/40000f-.25f,z=input.getChar()/40000f-.25f;
                    for (int j=0;j<turn;j++) {
                        float old=x;
                        x=1-z;
                        z=old;
                    }
                    xyz[i].set(x,y,z);
                    u[i]=sprite.getU(input.getChar()/65535f);
                    v[i]=sprite.getV(input.getChar()/65535f);
                }
                normal.set(xyz[1]).sub(xyz[0]).cross(edge.set(xyz[2]).sub(xyz[0]));
                if (normal.lengthSquared()<1e-18f) continue;
                normal.normalize();
                // The GLBs are double-sided, so the same skin is visible from flooded rooms.
                for (int face=0;face<2;face++) {
                    writer.setSprite(sprite);
                    writer.setDirection(Direction.getNearest(normal.x,normal.y,normal.z));
                    for (int i=0;i<4;i++) {
                        int j=face==0?Math.min(i,2):2-Math.min(i,2);
                        Vector3f p=xyz[j];
                        writer.addVertex(p.x,p.y,p.z).setColor(shade,shade,shade,255)
                            .setUv(u[j],v[j]).setNormal(normal.x,normal.y,normal.z);
                    }
                    result.add(writer.bakeQuad());
                    normal.negate();
                }
            }
            return result;
        }
    }
}
