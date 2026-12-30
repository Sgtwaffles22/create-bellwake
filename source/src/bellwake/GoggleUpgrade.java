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

/** A Deployer installs one pair of Engineer's Goggles on the original helmet. */
final class GoggleUpgrade {
    private static final String KEY = "bellwake:engineers_goggles";

    static boolean installed(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(KEY);
    }

    static ItemStack fit(ItemStack helmet) {
        var output = helmet.copyWithCount(1);
        CustomData.update(DataComponents.CUSTOM_DATA, output, tag -> tag.putBoolean(KEY, true));
        return output;
    }

    static void register() {
        GogglesItem.addIsWearingPredicate(player -> Headlamps.helmet(player) != null
            && installed(player.getItemBySlot(EquipmentSlot.HEAD)));
    }

    static void findRecipe(DeployerRecipeSearchEvent event) {
        // Let explicit pack recipes and sequenced assembly take precedence.
        if (!event.shouldAddRecipeWithPriority(25)) return;
        var input = event.getInventory();
        ItemStack helmet = input.getItem(0);
        if (!(helmet.getItem() instanceof Bellwake.Piece piece)
                || piece.getEquipmentSlot() != EquipmentSlot.HEAD || installed(helmet)
                || !input.getItem(1).is(AllItems.GOGGLES.get())) return;

        // Build the output from this individual stack. A fixed JSON result would
        // erase wear, enchantments, lamp state, custom names and add-on data.
        event.addRecipe(() -> {
            var output = fit(helmet);
            var id = Bellwake.id("deploying/" + piece.suit + "_goggles");
            var recipe = new ItemApplicationRecipe.Builder<DeployerApplicationRecipe>(
                    DeployerApplicationRecipe::new, id)
                .require(piece)
                .require(AllItems.GOGGLES.get())
                .output(output)
                .build();
            return Optional.of(new RecipeHolder<>(id, recipe));
        }, 25);
    }
}
