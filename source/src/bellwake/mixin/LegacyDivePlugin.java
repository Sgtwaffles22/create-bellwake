package bellwake.mixin;

import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Pre-API compatibility only. Inspect resources without loading the target classes. */
public final class LegacyDivePlugin implements IMixinConfigPlugin {
    private String prefix;

    public void onLoad(String pkg) {
        var list = LoadingModList.get();
        if (list == null) return;
        var terra = list.getModFileById("terra");
        if (terra != null) {
            if (!Files.isRegularFile(terra.getFile().findResource("terra/api/v1/TerrainApi.class")))
                prefix = "terra.";
        } else if (list.getModFileById("descent") != null) {
            prefix = "descent.";
        }
    }

    public boolean shouldApplyMixin(String target, String mixin) {
        return prefix != null && target.startsWith(prefix);
    }
    public String getRefMapperConfig() { return null; }
    public void acceptTargets(Set<String> mine, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
