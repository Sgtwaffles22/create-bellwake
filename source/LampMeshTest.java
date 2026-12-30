package bellwake;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import com.mojang.blaze3d.vertex.PoseStack;

public class LampMeshTest {
    public static void main(String[] args) {
        var pose=new HumanoidModel<>(LayerDefinition.create(
            HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot());
        pose.head.yRot=.8f;
        pose.head.xRot=-.5f;
        for(String suit:new String[]{"sounder","breaker","lineman"}){
            var model=SuitRenderer.read(suit);
            var helmet=new SuitRenderer.Worn(model,pose,EquipmentSlot.HEAD,true,true);
            var stack=new PoseStack();
            var off=new MeshTest.Record();
            helmet.renderToBuffer(stack,off,0,0,-1);
            var on=new MeshTest.Record();
            helmet.lampOn=true;
            helmet.renderToBuffer(stack,on,0,0,-1);
            long lens=model.get(0).stream().filter(f->f.joint()==4 && f.glow()).count();
            if(!stack.clear() || on.count!=off.count || off.lit<=0 || lens<6 || on.lit-off.lit!=4*lens)
                throw new AssertionError(suit+" lens illumination");
            System.out.println("PASS "+suit+" toggled "+lens+" lamp faces with visor light unchanged");
        }
    }
}
