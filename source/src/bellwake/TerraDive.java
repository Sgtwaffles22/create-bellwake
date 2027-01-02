package bellwake;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;
import terra.api.v1.DiveEvent;

/** Only loaded by client setup after Terra Core v1 was detected. */
final class TerraDive {
    static void register() {
        NeoForge.EVENT_BUS.addListener(TerraDive::dive);
    }

    private static void dive(DiveEvent event) {
        if (!event.connected() && WreckWater.covered(event.chunk(), event.eye(), event.seaLevel()))
            event.connectToOcean();
        var mc = Minecraft.getInstance();
        if (mc != null && mc.player != null && mc.getCameraEntity() == mc.player && InspectionModule.enabled(mc.player))
            event.suppressFade();
    }
}
