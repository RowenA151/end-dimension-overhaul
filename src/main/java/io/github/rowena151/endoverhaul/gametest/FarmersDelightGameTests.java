package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Farmer's Delight (optional): cutting-board recipes load only with it, and the End's fruit is a fruit to everyone. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FarmersDelightGameTests {
    private FarmersDelightGameTests() {}

    @GameTest(template = "empty5", batch = "compat")
    public static void cuttingBoardRecipesLoadOnlyWithFarmersDelight(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        boolean fd = ModList.get().isLoaded("farmersdelight");
        for (String r : List.of("chorus_pith", "chorus_wood", "chorus_door", "chorus_trapdoor", "chorus_bale", "domain_coral_block")) {
            var id = ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "compat/farmersdelight/" + r);
            h.assertTrue(recipes.byKey(id).isPresent() == fd, id + (fd ? " didn't load with" : " loaded without") + " Farmer's Delight");
        }
        h.assertTrue(new ItemStack(ModItems.STABILISED_CHORUS_FRUIT.get()).is(Tags.Items.FOODS_FRUIT), "Stabilised Chorus Fruit is not a c:foods/fruit");
        h.succeed();
    }
}
