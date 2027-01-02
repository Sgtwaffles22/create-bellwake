package bellwake;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Stable block-state and resource names, in gallery order. */
enum BellFinish implements StringRepresentable {
    BLACK, WHITE, YELLOW, BLUE, RED, ORANGE, CYAN, PURPLE, BROWN;

    private final String id=name().toLowerCase(java.util.Locale.ROOT);
    final ResourceLocation texture=Bellwake.id("textures/entity/diving_bell"+(id.equals("black")?"":"_"+id)+".png");
    @Override public String getSerializedName(){return id;}
    Component label(){return Component.translatable("bellwake.bell.finish."+id);}
}
