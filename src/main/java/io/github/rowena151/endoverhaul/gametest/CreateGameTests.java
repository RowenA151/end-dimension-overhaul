package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Create (optional): saw, millstone and crushing recipes for the End's materials load only with it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CreateGameTests {
    private CreateGameTests() {}

    @GameTest(template = "empty5", batch = "compat")
    public static void processingRecipesLoadOnlyWithCreate(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        boolean create = ModList.get().isLoaded("create");
        for (String r : List.of("cutting/chorus_pith", "cutting/chorus_wood", "cutting/stripped_chorus_pith", "milling/domain_coral",
                "milling/bleached_domain_coral", "milling/chorus_bale", "crushing/domain_coral_block")) {
            var id = ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "compat/create/" + r);
            h.assertTrue(recipes.byKey(id).isPresent() == create, id + (create ? " didn't load with" : " loaded without") + " Create");
        }
        h.succeed();
    }
}
