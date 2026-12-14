package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class BrewerGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "empty5", batch = "brewer_brew", timeoutTicks = 100)
    public static void oneIngredientBrewsWithNoBaseThenGivesClumps(GameTestHelper h) {
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR, 2));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.BREWING && b.potion() != null && b.potion().is(Potions.SWIFTNESS), "sugar did not start a Swiftness brew");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "the sugar was not taken");
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 1, "a busy Brewer took a second ingredient");
        b.hurry(2);
        h.runAfterDelay(10, () -> {
            h.assertTrue(b.state() == EndBrewer.READY && b.clumps() == EndOverhaulConfig.brewerClumps(), "the brew did not finish");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.interactOn(b, InteractionHand.MAIN_HAND);
            ItemStack clump = p.getMainHandItem();
            h.assertTrue(clump.is(ModBrewer.POTION_CLUMP.get()) && clump.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.SWIFTNESS),
                    "an empty hand took no Swiftness clump");
            h.assertTrue(b.clumps() == EndOverhaulConfig.brewerClumps() - 1, "the clump was not taken from the brew");
            // Eaten, the clump works as the potion.
            clump.getItem().finishUsingItem(clump, h.getLevel(), p);
            h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SPEED) && clump.isEmpty(), "eating the clump gave no Swiftness");
            h.assertTrue(b.shouldBeSaved() && !b.removeWhenFarAway(1000), "a Brewer is not kept");
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "brewer_recipes")
    public static void itSkipsTheAwkwardBaseAndRefusesWhatBrewsNothing(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(EndBrewer.brew(level, new ItemStack(Items.GHAST_TEAR)).filter(p -> p.is(Potions.REGENERATION)).isPresent(), "a Ghast Tear is not Regeneration");
        h.assertTrue(EndBrewer.brew(level, new ItemStack(Items.FERMENTED_SPIDER_EYE)).filter(p -> p.is(Potions.WEAKNESS)).isPresent(), "a Fermented Spider Eye is not Weakness (water base)");
        h.assertTrue(EndBrewer.brew(level, new ItemStack(Items.NETHER_WART)).isEmpty(), "Nether Wart brewed something (only the awkward base)");
        h.assertTrue(EndBrewer.brew(level, new ItemStack(Items.GLOWSTONE_DUST)).isEmpty(), "Glowstone alone brewed something");
        h.assertTrue(EndBrewer.brew(level, new ItemStack(Items.DIRT)).isEmpty(), "dirt brewed something");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "brewer_bottle")
    public static void aBottledClumpLastsLonger(GameTestHelper h) {
        ItemStack clump = new ItemStack(ModBrewer.POTION_CLUMP.get());
        clump.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.SWIFTNESS));
        CraftingInput in = CraftingInput.of(2, 1, List.of(clump, new ItemStack(Items.GLASS_BOTTLE)));
        ClumpBottlingRecipe r = new ClumpBottlingRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        h.assertTrue(r.matches(in, h.getLevel()), "a clump and a bottle do not match");
        h.assertFalse(r.matches(CraftingInput.of(2, 1, List.of(clump, new ItemStack(Items.SUGAR))), h.getLevel()), "a clump and sugar match");
        ItemStack out = r.assemble(in, h.getLevel().registryAccess());
        int[] dur = {0};
        out.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).forEachEffect(e -> {
            if (e.is(MobEffects.MOVEMENT_SPEED)) dur[0] = e.getDuration();
        });
        h.assertTrue(out.is(Items.POTION) && dur[0] == (int) Math.round(3600 * EndOverhaulConfig.brewerBottleFactor()), "the bottled Swiftness lasts " + dur[0]);
        ItemStack splash = ClumpBottlingRecipe.CONTAINER.getOutput(out, new ItemStack(Items.GUNPOWDER));
        h.assertTrue(splash.is(Items.SPLASH_POTION) && ClumpBottlingRecipe.bottled(splash), "gunpowder did not make the bottled clump a splash potion");
        h.assertTrue(ClumpBottlingRecipe.CONTAINER.getOutput(splash, new ItemStack(Items.DRAGON_BREATH)).is(Items.LINGERING_POTION), "breath did not make it lingering");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "brewer_village")
    public static void aVillageKeepsItsBrewerAndDoesNotReplaceIt(GameTestHelper h) {
        BlockPos heart = new BlockPos(2, 1, 2);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(heart.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(heart, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity be = (WellHeartBlockEntity) h.getBlockEntity(heart);
        be.settle(h.getLevel());
        AABB around = new AABB(h.absolutePos(heart)).inflate(EndOverhaulConfig.firstWellRadius() * 3);
        // Other tests' villages may have left Brewers nearby: count only the new.
        java.util.Set<java.util.UUID> old = new java.util.HashSet<>();
        h.getLevel().getEntitiesOfClass(EndBrewer.class, around).forEach(b -> old.add(b.getUUID()));
        be.count(h.getLevel());
        List<EndBrewer> brewers = h.getLevel().getEntitiesOfClass(EndBrewer.class, around, b -> !old.contains(b.getUUID()));
        h.assertTrue(brewers.size() == EndOverhaulConfig.brewerVillage(), "the village keeps " + brewers.size() + " Brewers");
        brewers.forEach(b -> b.discard());
        be.count(h.getLevel());
        h.assertTrue(h.getLevel().getEntitiesOfClass(EndBrewer.class, around, b -> !old.contains(b.getUUID())).isEmpty(), "a lost Brewer was replaced");
        be.first(h.getLevel()).forEach(f -> f.discard());
        h.succeed();
    }
}
