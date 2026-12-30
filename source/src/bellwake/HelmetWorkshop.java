package bellwake;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Persistent visor condition and Create operations on a single helmet. */
final class HelmetWorkshop {
    static final int STAGES = 6;
    private static final String CRACKS = "bellwake:visor_cracks";

    static int cracks(ItemStack helmet) {
        var data = helmet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!data.contains(CRACKS)) return 0;
        return Math.clamp(data.copyTag().getInt(CRACKS), 0, STAGES);
    }

    // Record only increases in severity. Equipment sync sends it to the wearer.
    static boolean strain(ItemStack helmet, Pressure gauge) {
        if (!gauge.over()) return false;
        int stage = 1 + Math.min(STAGES - 1, (gauge.depth() - gauge.limit()) * 20 / gauge.limit());
        if (stage <= cracks(helmet)) return false;
        CustomData.update(DataComponents.CUSTOM_DATA, helmet, tag -> tag.putInt(CRACKS, stage));
        return true;
    }

    static ItemStack reglaze(ItemStack helmet) {
        var output = helmet.copyWithCount(1);
        CustomData.update(DataComponents.CUSTOM_DATA, output, tag -> tag.remove(CRACKS));
        return output;
    }

    private static final String GOGGLES_KEY = "bellwake:engineers_goggles";

    static boolean hasGoggles(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(GOGGLES_KEY);
    }

    static ItemStack fitGoggles(ItemStack helmet) {
        var output = helmet.copyWithCount(1);
        CustomData.update(DataComponents.CUSTOM_DATA, output, tag -> tag.putBoolean(GOGGLES_KEY, true));
        return output;
    }

    static void register() {
        GogglesItem.addIsWearingPredicate(player -> Headlamps.helmet(player) != null
            && hasGoggles(player.getItemBySlot(EquipmentSlot.HEAD)));
    }

    static void findRecipe(DeployerRecipeSearchEvent event) {
        // Let explicit pack recipes and sequenced assembly take precedence.
        if (!event.shouldAddRecipeWithPriority(25)) return;
        var input = event.getInventory();
        ItemStack helmet = input.getItem(0);
        if (!(helmet.getItem() instanceof Bellwake.Piece piece)
                || piece.getEquipmentSlot() != EquipmentSlot.HEAD) return;
        var held = input.getItem(1);
        boolean repair = held.is(Bellwake.GLASS.get());
        if (repair) {
            if (cracks(helmet) == 0) return;
        } else if (!held.is(AllItems.GOGGLES.get()) || hasGoggles(helmet)) return;

        // Build the output from this individual stack. A fixed JSON result would
        // erase wear, enchantments, lamp state, custom names and add-on data.
        event.addRecipe(() -> {
            var output = repair ? reglaze(helmet) : fitGoggles(helmet);
            var id = Bellwake.id("deploying/" + piece.suit + (repair ? "_reglaze" : "_goggles"));
            var recipe = new ItemApplicationRecipe.Builder<DeployerApplicationRecipe>(
                    DeployerApplicationRecipe::new, id)
                .require(piece)
                .require(held.getItem())
                .output(output)
                .build();
            return Optional.of(new RecipeHolder<>(id, recipe));
        }, 25);
    }
}
