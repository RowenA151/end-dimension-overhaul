package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.AmethystSpyglassItem;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Amethyst Spyglass (docs/06): sneak-use cycles the kind of light it shows; plain use scopes like a spyglass. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SpyglassGameTests {
    private SpyglassGameTests() {}

    @GameTest(template = "empty5", batch = "spyglass")
    public static void sneakUseCyclesTheKindAndPlainUseScopes(GameTestHelper h) {
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.AMETHYST_SPYGLASS.get()));
        h.assertTrue(AmethystSpyglassItem.filter(p.getMainHandItem()) == null, "a new spyglass doesn't show every light");
        p.setShiftKeyDown(true);
        for (SkyGraph.Kind k : SkyGraph.Kind.values()) {
            p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
            h.assertTrue(AmethystSpyglassItem.filter(p.getMainHandItem()) == k, "sneak-use set " + AmethystSpyglassItem.filter(p.getMainHandItem()) + ", not " + k);
            h.assertFalse(p.isUsingItem(), "sneak-use started scoping");
        }
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(AmethystSpyglassItem.filter(p.getMainHandItem()) == null, "the setting did not come back round to every light");
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isScoping(), "plain use does not scope");
        p.stopUsingItem();
        h.succeed();
    }
}
