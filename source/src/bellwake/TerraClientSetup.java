package bellwake;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Keep the optional event type out of automatic subscriber scanning. */
@EventBusSubscriber(modid="bellwake", value=Dist.CLIENT)
public final class TerraClientSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (Seabed.V1) event.enqueueWork(TerraDive::register);
    }
}
