package bellwake;

import bellwake.internal.terracore.OptionalTypes;
import com.seibel.distanthorizons.api.methods.events.DhApiEventRegister;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderEvent;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeDeferredRenderEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiCancelableEventParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** DH draws terrain beyond the vanilla fog plane in a separate pass. */
@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class OceanHorizons {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        String path="com.seibel.distanthorizons.api.methods.events.abstractEvents.";
        if(OptionalTypes.present(path+"DhApiBeforeRenderEvent",OceanHorizons.class)
                && OptionalTypes.present(path+"DhApiBeforeDeferredRenderEvent",OceanHorizons.class))
            event.enqueueWork(Hooks::register);
    }
    private static final class Hooks {
        static void register(){
            DhApiEventRegister.on(DhApiBeforeRenderEvent.class,new DhApiBeforeRenderEvent(){
                @Override public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> event){
                    if(OceanView.restricted())event.cancelEvent();
                }
            });
            DhApiEventRegister.on(DhApiBeforeDeferredRenderEvent.class,new DhApiBeforeDeferredRenderEvent(){
                @Override public void beforeRender(DhApiCancelableEventParam<DhApiRenderParam> event){
                    if(OceanView.restricted())event.cancelEvent();
                }
            });
        }
    }
}
