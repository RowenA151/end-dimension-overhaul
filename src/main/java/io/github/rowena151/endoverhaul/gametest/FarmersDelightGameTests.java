package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Farmer's Delight (optional): our recipes for it load only with it, and the End's fruit is a fruit to everyone. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FarmersDelightGameTests {
    private FarmersDelightGameTests() {}

    @GameTest(template = "empty5", batch = "compat")
    public static void recipesLoadOnlyWithFarmersDelight(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        boolean fd = ModList.get().isLoaded("farmersdelight");
        var files = FileToIdConverter.json("recipe");
        var ours = files.listMatchingResources(h.getLevel().getServer().getResourceManager()).keySet().stream().map(files::fileToId)
                .filter(id -> id.getNamespace().equals(EndOverhaul.MODID) && id.getPath().startsWith("compat/farmersdelight/")).toList();
        h.assertTrue(ours.size() >= 17, "found only " + ours.size() + " recipes for Farmer's Delight");
        for (var id : ours) {
            h.assertTrue(recipes.byKey(id).isPresent() == fd, id + (fd ? " didn't load with" : " loaded without") + " Farmer's Delight");
        }
        h.assertTrue(new ItemStack(ModItems.STABILISED_CHORUS_FRUIT.get()).is(Tags.Items.FOODS_FRUIT), "Stabilised Chorus Fruit is not a c:foods/fruit");
        h.succeed();
    }
}
