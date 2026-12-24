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
        h.assertTrue(EndBrewer.brew(level, new ItemStack(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_ITEM.get()))
                .filter(p -> p.is(io.github.rowena151.endoverhaul.registry.ModPotions.POTION_DRIFTING)).isPresent(), "a Shelf Crystal is not Drifting (no Leaping base)");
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

    /** Brewers left the First's villages for the cities (2026-12-15): a village's census places none. */
    @GameTest(template = "empty5", batch = "brewer_village")
    public static void aVillageKeepsNoBrewer(GameTestHelper h) {
        BlockPos heart = new BlockPos(2, 1, 2);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(heart.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(heart, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity be = (WellHeartBlockEntity) h.getBlockEntity(heart);
        be.settle(h.getLevel());
        AABB around = new AABB(h.absolutePos(heart)).inflate(EndOverhaulConfig.firstWellRadius() * 3);
        java.util.Set<java.util.UUID> old = new java.util.HashSet<>();
        h.getLevel().getEntitiesOfClass(EndBrewer.class, around).forEach(b -> old.add(b.getUUID()));
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        be.count(h.getLevel());
        h.assertTrue(h.getLevel().getEntitiesOfClass(EndBrewer.class, around, b -> !old.contains(b.getUUID())).isEmpty(), "a village placed a Brewer");
        be.first(h.getLevel()).forEach(f -> f.discard());
        h.succeed();
    }
    /** Rowen: sneak with an empty hand empties a Brewer; the brew in progress is lost, the clumps it holds drop. */
    @GameTest(template = "empty5", batch = "brewer_empty", timeoutTicks = 100)
    public static void sneakingWithAnEmptyHandEmptiesIt(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(true);
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.IDLE && b.potion() == null, "sneaking did not pour out a brew in progress");
        p.setShiftKeyDown(false);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        b.hurry(2);
        h.runAfterDelay(10, () -> {
            h.assertTrue(b.state() == EndBrewer.READY, "the second brew did not finish");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setShiftKeyDown(true);
            p.interactOn(b, InteractionHand.MAIN_HAND);
            h.assertTrue(b.state() == EndBrewer.IDLE, "sneaking did not empty a ready Brewer");
            int dropped = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, b.getBoundingBox().inflate(3),
                    i -> i.getItem().is(ModBrewer.POTION_CLUMP.get())).stream().mapToInt(i -> i.getItem().getCount()).sum();
            h.assertTrue(dropped == EndOverhaulConfig.brewerClumps(), "the ready clumps did not drop (" + dropped + ")");
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    /** Rowen: fed a small mushroom, a Brewer brews itself and a baby buds off; once a day. */
    @GameTest(template = "empty5", batch = "brewer_bud", timeoutTicks = 100)
    public static void aMushroomBudsABabyOnceADay(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BROWN_MUSHROOM, 2));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.BREWING && b.budding() && p.getMainHandItem().getCount() == 1, "a mushroom did not start a bud");
        java.util.Set<java.util.UUID> before = new java.util.HashSet<>();
        h.getLevel().getEntitiesOfClass(EndBrewer.class, b.getBoundingBox().inflate(4)).forEach(e -> before.add(e.getUUID()));
        b.hurry(2);
        h.runAfterDelay(10, () -> {
            h.assertTrue(b.state() == EndBrewer.IDLE && !b.budding(), "the bud did not finish");
            List<EndBrewer> babies = h.getLevel().getEntitiesOfClass(EndBrewer.class, b.getBoundingBox().inflate(4), e -> !before.contains(e.getUUID()));
            h.assertTrue(babies.size() == 1 && babies.get(0).isBaby(), "no baby Brewer budded off");
            h.assertTrue(babies.get(0).getBbHeight() < b.getBbHeight(), "the baby is full size");
            // A baby neither brews nor buds.
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
            p.interactOn(babies.get(0), InteractionHand.MAIN_HAND);
            h.assertTrue(babies.get(0).state() == EndBrewer.IDLE, "a baby brewed");
            // Again the same day: refused, and the food kept.
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_SPROUTS.get()));
            p.interactOn(b, InteractionHand.MAIN_HAND);
            h.assertTrue(b.state() == EndBrewer.IDLE && p.getMainHandItem().getCount() == 1, "it budded twice in a day");
            babies.get(0).setBaby(false);
            h.assertTrue(!babies.get(0).isBaby(), "a grown baby stayed a baby");
            babies.get(0).discard();
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    /** Rowen 2026-12-22: killed, a Brewer leaves the potion it was brewing; all it holds when ready; an Awkward clump when empty; a baby nothing. */
    @GameTest(template = "empty5", batch = "brewer_drop", timeoutTicks = 100)
    public static void aKilledBrewerLeavesWhatItWasBrewing(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        ServerPlayer p = player(h);
        var got = left(h, p, null, false);
        h.assertTrue(got.equals(java.util.Map.of("awkward", 1)), "an empty one left " + got);
        got = left(h, p, Items.SUGAR, false);
        h.assertTrue(got.equals(java.util.Map.of("swiftness", 1)), "one at its brew left " + got);
        got = left(h, p, Items.BROWN_MUSHROOM, false);
        h.assertTrue(got.equals(java.util.Map.of("awkward", 1)), "one brewing itself left " + got);
        got = left(h, p, Items.CHORUS_FRUIT, false);
        h.assertTrue(got.equals(java.util.Map.of("shifting", 1)), "one brewing Shifting left " + got);
        h.assertTrue(left(h, p, null, true).isEmpty(), "a baby left something");
        var i = h.spawn(ModBrewer.INGESTOR.get(), new BlockPos(2, 1, 2));
        i.setNoAi(true);
        got = kill(h, i);
        h.assertTrue(got.size() == 1 && got.keySet().iterator().next().contains("breath_gel"), "an Ingestor left " + got);
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        b.hurry(2);
        h.runAfterDelay(10, () -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.interactOn(b, InteractionHand.MAIN_HAND);
            h.assertTrue(kill(h, b).equals(java.util.Map.of("swiftness", EndOverhaulConfig.brewerClumps() - 1)), "a ready one with one clump taken did not leave the rest");
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    private static java.util.Map<String, Integer> left(GameTestHelper h, ServerPlayer p, @javax.annotation.Nullable net.minecraft.world.item.Item food, boolean baby) {
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        b.setBaby(baby);
        if (food != null) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food));
            p.interactOn(b, InteractionHand.MAIN_HAND);
            h.assertTrue(b.state() == EndBrewer.BREWING, food + " started nothing");
        }
        return kill(h, b);
    }

    /** Kills {@code b} and takes up what fell: potion to how many clumps. */
    private static java.util.Map<String, Integer> kill(GameTestHelper h, EndBrewer b) {
        b.hurt(h.getLevel().damageSources().genericKill(), 1000);
        java.util.Map<String, Integer> out = new java.util.HashMap<>();
        for (var i : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, b.getBoundingBox().inflate(3))) {
            var potion = i.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion();
            out.merge(i.getItem().is(ModBrewer.POTION_CLUMP.get()) && potion.isPresent() ? potion.get().unwrapKey().orElseThrow().location().getPath() : i.getItem().toString(),
                    i.getItem().getCount(), Integer::sum);
            i.discard();
        }
        b.discard();
        return out;
    }

    /** Wild ones mostly hold a clump: a hand takes it, a blow spills it, and it is kept over a save. */
    @GameTest(template = "empty5", batch = "brewer_wild")
    public static void aWildBrewerHoldsAClumpOfASpilledPotion(GameTestHelper h) {
        ServerPlayer p = player(h);
        int full = 0;
        var r = net.minecraft.util.RandomSource.create(7);
        for (int n = 0; n < 40; n++) {
            EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
            b.setNoAi(true);
            b.makeWild(r);
            h.assertTrue(b.feral(), "a wild one is calm");
            if (b.state() != EndBrewer.READY) {
                b.discard();
                continue;
            }
            var potion = b.potion();
            h.assertTrue(potion.is(ModBrewer.WILD_BREWS) && b.clumps() == 1 && b.liquidColor() == new PotionContents(potion).getColor(), "it holds " + potion);
            var tag = new net.minecraft.nbt.CompoundTag();
            b.addAdditionalSaveData(tag);
            b.readAdditionalSaveData(tag);
            if (full++ % 2 == 0) {
                h.assertTrue(kill(h, b).equals(java.util.Map.of(potion.unwrapKey().orElseThrow().location().getPath(), 1)), "killed, it did not leave its " + potion);
            } else {
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.interactOn(b, InteractionHand.MAIN_HAND);
                h.assertTrue(p.getMainHandItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(potion) && b.state() == EndBrewer.IDLE && b.feral(), "a hand did not take its " + potion);
                b.discard();
            }
        }
        h.assertTrue(full > 20 && full < 40, full + " of 40 held something");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A wild one's day: it picks at a sprout, brews one clump of it, drinks that; robbed, it brews no more for a while. */
    @GameTest(template = "empty27", batch = "brewer_day", timeoutTicks = 700)
    public static void aWildBrewerBrewsForItself(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
            if (x % 8 == 0 || z % 8 == 0) for (int y = 1; y < 3; y++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.GLASS);
        }
        BlockPos sprout = new BlockPos(6, 1, 4);
        h.setBlock(sprout, io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_SPROUTS.get());
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 4));
        h.assertFalse(b.brewsNow(), "a kept one brews for itself");
        b.setFeral(true);
        b.setPersistenceRequired();
        ServerPlayer p = player(h);
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR); // or it runs from them
        h.startSequence()
                .thenExecuteAfter(20, () -> {
                    b.setLoose(true);
                    h.assertTrue(b.brewsNow(), "it found nothing to pick");
                })
                .thenWaitUntil(() -> h.assertTrue(b.state() == EndBrewer.BREWING, "it brews nothing"))
                .thenExecute(() -> {
                    h.assertTrue(b.blockPosition().closerThan(h.absolutePos(sprout), 3), "it brewed far from the sprout");
                    h.assertBlockPresent(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_SPROUTS.get(), sprout);
                    b.hurry(1);
                })
                .thenWaitUntil(() -> h.assertTrue(b.state() == EndBrewer.READY, "it is still at it"))
                .thenExecute(() -> {
                    h.assertTrue(b.clumps() == 1, "it holds " + b.clumps() + " clumps");
                    h.assertTrue(b.brewsNow(), "it won't drink");
                })
                .thenWaitUntil(() -> h.assertTrue(b.state() == EndBrewer.IDLE, "it never drank it"))
                .thenExecute(() -> {
                    b.makeWild(net.minecraft.util.RandomSource.create(7));
                    while (b.state() != EndBrewer.READY) b.makeWild(b.getRandom());
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    p.interactOn(b, InteractionHand.MAIN_HAND);
                    h.assertTrue(b.state() == EndBrewer.IDLE && !b.brewsNow(), "robbed, it brews another at once");
                    h.getLevel().getServer().getPlayerList().remove(p);
                })
                .thenSucceed();
    }

    /** The recipe viewers are shown bottling for each clump, and the crafting grid agrees with every one. */
    @GameTest(template = "empty5", batch = "brewer_viewers")
    public static void everyShownBottlingIsWhatCraftingGives(GameTestHelper h) {
        var real = new ClumpBottlingRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
        var shown = ClumpBottlingRecipe.viewerRecipes();
        h.assertTrue(shown.size() > 25, "only " + shown.size() + " shown");
        for (var s : shown) {
            var in = CraftingInput.of(2, 1, s.value().getIngredients().stream().map(i -> i.getItems()[0]).toList());
            h.assertTrue(real.matches(in, h.getLevel()) && ItemStack.isSameItemSameComponents(real.assemble(in, h.getLevel().registryAccess()), s.value().getResultItem(h.getLevel().registryAccess())), s.id() + " is not what crafting gives");
        }
        h.succeed();
    }

    /** An Awkward clump is no food; bottled it is a real Awkward Potion, which a stand brews on from. */
    @GameTest(template = "empty5", batch = "brewer_awkward")
    public static void anAwkwardClumpBottlesIntoAnAwkwardPotion(GameTestHelper h) {
        ItemStack clump = io.github.rowena151.endoverhaul.brewer.PotionClumpItem.of(Potions.AWKWARD, 1);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, clump);
        h.assertFalse(clump.use(h.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction(), "it could be eaten");
        ItemStack out = new ClumpBottlingRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC)
                .assemble(CraftingInput.of(2, 1, List.of(clump, new ItemStack(Items.GLASS_BOTTLE))), h.getLevel().registryAccess());
        h.assertTrue(ItemStack.isSameItemSameComponents(out, PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)), "it bottled into " + out.getComponents());
        h.assertTrue(h.getLevel().potionBrewing().hasMix(out, new ItemStack(Items.SUGAR)), "a stand would not brew on from it");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A Decaying City's Brewer is feral: it won't brew until a Chorus Fruit (or a lead) calms it. */
    @GameTest(template = "empty5", batch = "brewer_feral")
    public static void aFeralBrewerIsCalmedByChorusFruit(GameTestHelper h) {
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        b.setFeral(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.IDLE, "a feral Brewer brewed");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(!b.feral() && p.getMainHandItem().isEmpty(), "Chorus Fruit did not calm it");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.BREWING, "a calmed Brewer would not brew");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A Domain City's caged Brewer: the cage keeps it in, and using the cage uses the Brewer. */
    @GameTest(template = "empty5", batch = "brewer_cage", timeoutTicks = 120)
    public static void aCageKeepsItsBrewerAndBrewsThroughTheBars(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        BlockPos cage = new BlockPos(2, 1, 2);
        h.setBlock(cage, ModBrewer.BREWER_CAGE.get());
        BlockPos abs = h.absolutePos(cage);
        EndBrewer b = ModBrewer.END_BREWER.get().create(h.getLevel());
        b.moveTo(abs.getX() + 0.5, abs.getY() + 2 / 16.0, abs.getZ() + 0.5, 0, 0);
        h.getLevel().addFreshEntity(b);
        // A nudge toward the bars: it stays inside.
        b.setDeltaMovement(0.6, 0, 0.6);
        h.runAfterDelay(60, () -> {
            h.assertTrue(b.blockPosition().getX() == abs.getX() && b.blockPosition().getZ() == abs.getZ(), "the Brewer left its cage: " + b.blockPosition());
            ServerPlayer p = player(h);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), net.minecraft.core.Direction.NORTH, abs, false);
            p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            h.assertTrue(b.state() == EndBrewer.BREWING, "using the cage did not use its Brewer");
            h.getLevel().getServer().getPlayerList().remove(p);
            b.discard();
            h.succeed();
        });
    }
    /** Rowen: a Brewer fed Breath Gel where breath hangs grows into an Ingestor (T9: was Dragon's Breath); elsewhere it refuses. */
    @GameTest(template = "empty5", batch = "ingestor_grow", timeoutTicks = 200)
    public static void breathGrowsABrewerIntoAnIngestor(GameTestHelper h) {
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setNoAi(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get(), 64));
        EndBrewer plain = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        plain.setNoAi(true);
        p.interactOn(plain, InteractionHand.MAIN_HAND);
        h.assertTrue(plain.breathFed() == 0 && plain.state() == EndBrewer.BREWING && p.getMainHandItem().getCount() == 63, "a Brewer outside any domain did not brew Breath Gel");
        plain.discard();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get(), 64));
        EndBrewer.BREATHY_FOR_TESTS.set(true);
        try {
            int need = EndOverhaulConfig.ingestorGel();
            for (int i = 0; i < need - 1; i++) p.interactOn(b, InteractionHand.MAIN_HAND);
            h.assertTrue(b.isAlive() && b.breathFed() == need - 1 && b.renderScale() > 1.5F, "it did not swell with each bottle");
            p.interactOn(b, InteractionHand.MAIN_HAND);
        } finally {
            EndBrewer.BREATHY_FOR_TESTS.remove();
        }
        h.assertTrue(p.getMainHandItem().getCount() == 64 - EndOverhaulConfig.ingestorGel(), "the gel was not used up one per feed");
        h.assertTrue(b.isAlive() && b.change() == EndBrewer.LEAVING, "it is not swelling up into an Ingestor");
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 64 - EndOverhaulConfig.ingestorGel(), "it was fed while it changed shape");
        h.runAfterDelay(60, () -> {
            h.assertTrue(b.isRemoved(), "the Brewer did not grow");
            var grown = h.getLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.Ingestor.class, b.getBoundingBox().inflate(4));
            h.assertTrue(grown.size() == 1 && grown.get(0).isPersistenceRequired(), "no Ingestor where the Brewer stood");
            h.assertTrue(grown.get(0).change() == EndBrewer.ARRIVING, "the Ingestor did not burst out of the Brewer");
            h.runAfterDelay(45, () -> {
                h.assertTrue(grown.get(0).change() == EndBrewer.STEADY, "the Ingestor never settled");
                grown.get(0).discard();
                h.getLevel().getServer().getPlayerList().remove(p);
                h.succeed();
            });
        });
    }

    /**
     * Playtest ("the ingestor doesn't seem to accept ingredients"): the packets a real client sends on a right-click (an
     * interact-at, then an interact), from a survival hand. Every seed is taken; anything else is kept and turned down out loud; offering the seed it already grows takes the click, so the
     * client doesn't go on to eat or drink it, and takes nothing.
     */
    @GameTest(template = "empty5", batch = "ingestor_feed")
    public static void aRightClickFeedsAnIngestorItsSeedAndItSaysWhatItTakes(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        var i = h.spawn(ModBrewer.INGESTOR.get(), new BlockPos(2, 1, 2));
        i.setNoAi(true);
        ServerPlayer p = player(h);
        p.moveTo(i.getX() + 2.0, i.getY(), i.getZ());
        h.assertTrue(!p.getAbilities().instabuild, "the test player is in creative");
        h.assertTrue(!io.github.rowena151.endoverhaul.brewer.Ingestor.seedNames().getString().isEmpty(), "the Ingestor names no seeds");
        // A stick: nothing to brew. It is kept, and nothing is cultivated.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 3));
        rightClick(p, i);
        h.assertTrue(i.seed().isEmpty() && p.getMainHandItem().getCount() == 3, "a stick was taken as a seed");
        for (var id : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(io.github.rowena151.endoverhaul.brewer.Ingestor.SEEDS)) {
            // Every seed, one after another, from a stack: one is taken and the culture is that seed.
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(id, 2));
            rightClick(p, i);
            h.assertTrue(i.seed().is(id), id.value() + " did not seed the Ingestor (it holds " + i.seed() + ")");
            h.assertTrue(p.getMainHandItem().getCount() == 1, id.value() + " was not taken from the hand");
            // The same seed again: the click is taken (the client goes no further) and the hand keeps it.
            h.assertTrue(p.interactOn(i, InteractionHand.MAIN_HAND).consumesAction(), id.value() + " offered again falls through to being used");
            h.assertTrue(p.getMainHandItem().getCount() == 1 && i.seed().is(id), id.value() + " offered again was taken");
        }
        // A seed in the off hand with something else in the main hand still feeds it.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        var off = i.seed().is(Items.CHORUS_FRUIT) ? Items.PHANTOM_MEMBRANE : Items.CHORUS_FRUIT;
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(off));
        p.connection.handleInteract(net.minecraft.network.protocol.game.ServerboundInteractPacket.createInteractionPacket(i, false, InteractionHand.OFF_HAND));
        h.assertTrue(i.seed().is(off) && p.getOffhandItem().isEmpty() && p.getMainHandItem().is(Items.STICK), "a seed in the off hand did not feed it");
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, i.getBoundingBox().inflate(6)).forEach(net.minecraft.world.entity.Entity::discard);
        i.discard();
        h.succeed();
    }

    /** A right-click on {@code e} with the main hand, as the client sends it: an interact-at at its middle, then an interact. */
    private static void rightClick(ServerPlayer p, net.minecraft.world.entity.Entity e) {
        var at = new net.minecraft.world.phys.Vec3(0, e.getBbHeight() * 0.5, 0);
        p.connection.handleInteract(net.minecraft.network.protocol.game.ServerboundInteractPacket.createInteractionPacket(e, false, InteractionHand.MAIN_HAND, at));
        p.connection.handleInteract(net.minecraft.network.protocol.game.ServerboundInteractPacket.createInteractionPacket(e, false, InteractionHand.MAIN_HAND));
    }

    /** The Ingestor cultivates its seed: one a day up to its stock; an empty hand takes them; a new seed loses the old. */
    @GameTest(template = "empty5", batch = "ingestor_culture", timeoutTicks = 300)
    public static void anIngestorCultivatesItsSeed(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        var i = h.spawn(ModBrewer.INGESTOR.get(), new BlockPos(2, 1, 2));
        i.setNoAi(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        p.interactOn(i, InteractionHand.MAIN_HAND);
        h.assertTrue(i.seed().isEmpty() && p.getMainHandItem().getCount() == 1, "a stick was taken as a seed");
        h.assertTrue(!i.canBeLeashed(), "an Ingestor takes a lead");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT, 2));
        p.interactOn(i, InteractionHand.MAIN_HAND);
        h.assertTrue(i.seed().is(Items.CHORUS_FRUIT) && p.getMainHandItem().getCount() == 1, "Chorus Fruit did not seed it");
        i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() * 3L + 5);
        h.runAfterDelay(25, () -> {
            h.assertTrue(i.stock() == 3, "three days grew " + i.stock() + ", not 3");
            i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() * 100L);
            h.runAfterDelay(25, () -> {
                h.assertTrue(i.stock() == EndOverhaulConfig.ingestorStock(), "the stock passed its cap: " + i.stock());
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.interactOn(i, InteractionHand.MAIN_HAND);
                h.assertTrue(p.getMainHandItem().is(Items.CHORUS_FRUIT) && p.getMainHandItem().getCount() == EndOverhaulConfig.ingestorStock() && i.stock() == 0,
                        "an empty hand did not take the stock");
                h.assertTrue(i.seed().is(Items.CHORUS_FRUIT), "taking the stock took the seed");
                // A new seed: the old culture goes.
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PHANTOM_MEMBRANE));
                p.interactOn(i, InteractionHand.MAIN_HAND);
                h.assertTrue(i.seed().is(Items.PHANTOM_MEMBRANE), "a new seed did not replace the old");
                // The plan's Shelf Crystal culture.
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_ITEM.get()));
                p.interactOn(i, InteractionHand.MAIN_HAND);
                h.assertTrue(i.seed().is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_ITEM.get()), "a Shelf Crystal did not seed it");
                h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, i.getBoundingBox().inflate(3),
                        e -> e.getItem().is(Items.PHANTOM_MEMBRANE)).isEmpty(), "the old seed did not spill out");
                // Sneaking pours out the seed (and any stock).
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.setShiftKeyDown(true);
                p.interactOn(i, InteractionHand.MAIN_HAND);
                h.assertTrue(i.seed().isEmpty(), "sneaking did not pour out the seed");
                h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, i.getBoundingBox().inflate(3),
                        e -> e.getItem().is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_ITEM.get())).isEmpty(), "the seed did not drop");
                // Its domain's fate: back to a Brewer.
                i.setCustomName(net.minecraft.network.chat.Component.literal("Vat"));
                i.shrink();
                i.shrink(); // asked again (its fate is checked every so often): it goes on, not over
                h.assertTrue(i.isAlive() && i.change() == EndBrewer.LEAVING, "it is not shrinking");
                h.runAfterDelay(70, () -> {
                    var left = h.getLevel().getEntitiesOfClass(EndBrewer.class, i.getBoundingBox().inflate(3), b -> !(b instanceof io.github.rowena151.endoverhaul.brewer.Ingestor));
                    h.assertTrue(i.isRemoved() && left.size() == 1, "it did not shrink into a Brewer");
                    h.assertTrue(left.get(0).hasCustomName() && left.get(0).isPersistenceRequired(), "the Brewer lost its name");
                    left.get(0).discard();
                    h.getLevel().getServer().getPlayerList().remove(p);
                    h.succeed();
                });
            });
        });
    }

    /** One that stands too near for the stream comes when it is called, walking off to where the pour will land. */
    @GameTest(template = "empty5", batch = "ingestor_calls", timeoutTicks = 400)
    public static void aBrewerComesToWhereTheIngestorPours(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        ServerPlayer p = player(h);
        var i = h.spawn(ModBrewer.INGESTOR.get(), new BlockPos(1, 1, 1));
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(3, 1, 3));
        b.goalSelector.removeAllGoals(g -> true); // it moves only because it is called
        i.goalSelector.removeAllGoals(g -> true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PHANTOM_MEMBRANE));
        p.interactOn(i, InteractionHand.MAIN_HAND);
        i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() + 5L);
        h.succeedWhen(() -> {
            h.assertTrue(b.state() == EndBrewer.BREWING, "never filled: " + b.distanceTo(i) + " apart, ground " + b.onGround() + ", path " + b.getNavigation().getPath());
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** Rowen: an Ingestor pours its ingredient into Brewers near it. One of its stock goes, and the Brewer brews it; a feral or busy one is left alone, and one that can't come holds up nobody. */
    @GameTest(template = "empty5", batch = "ingestor_pour", timeoutTicks = 260)
    public static void anIngestorPoursIntoABrewerNearIt(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        ServerPlayer p = player(h);
        var i = h.spawn(ModBrewer.INGESTOR.get(), new BlockPos(1, 1, 2));
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(4, 1, 2));
        i.setNoAi(true);
        b.setNoAi(true);
        b.setFeral(true);
        EndBrewer stuck = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(1, 1, 0)); // nearer, but too near to fill, and it can't move
        stuck.setNoAi(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PHANTOM_MEMBRANE));
        p.interactOn(i, InteractionHand.MAIN_HAND);
        i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() * 2L + 5);
        h.runAfterDelay(65, () -> {
            h.assertTrue(i.stock() == 2 && b.state() == EndBrewer.IDLE && i.pourTo() == null, "it poured into a feral Brewer");
            b.setFeral(false);
            h.succeedWhen(() -> {
                h.assertTrue(b.state() == EndBrewer.BREWING, "the Brewer was not filled");
                h.assertTrue(stuck.state() == EndBrewer.IDLE, "it filled the one under its feet");
                h.assertTrue(i.stock() == 1 && i.seed().is(Items.PHANTOM_MEMBRANE), "it poured " + (2 - i.stock()) + ", not 1");
                h.assertTrue(b.potion() != null && b.potion().is(net.minecraft.world.item.alchemy.Potions.SLOW_FALLING), "it brews something else");
                float want = (float) Math.toDegrees(Math.atan2(b.getZ() - i.getZ(), b.getX() - i.getX())) - 90F;
                h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(i.yBodyRot - want)) < 5, "it did not turn to the Brewer");
                h.getLevel().getServer().getPlayerList().remove(p);
            });
        });
    }

    /** A wild Ingestor nobody dealt with shrinks into a wild Brewer, which may leave again; one that was fed becomes a kept one. */
    @GameTest(template = "empty5", timeoutTicks = 400, batch = "brewer_loose") // its own batch: another test's player far off would make it leave
    public static void aWildIngestorShrinksIntoAWildBrewer(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 0, z, net.minecraft.world.level.block.Blocks.END_STONE);
        // a player that a batch before left behind stands far off, and a wild one would leave for that: they come near
        var near = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 13, 2.5));
        h.getLevel().players().forEach(p -> p.moveTo(near));
        var i = ModBrewer.INGESTOR.get().create(h.getLevel());
        i.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        i.setLoose(true);
        h.getLevel().addFreshEntity(i);
        h.assertTrue(i.looseWild(), "a wild Ingestor counts as kept");
        i.shrink();
        h.succeedWhen(() -> {
            var b = h.getEntities(ModBrewer.END_BREWER.get());
            h.assertTrue(b.size() == 1, "it has not shrunk yet");
            h.assertTrue(b.get(0).looseWild() && !b.get(0).isPersistenceRequired(), "what it left is no wild Brewer");
            h.assertTrue(b.get(0).removeWhenFarAway(200 * 200) && !b.get(0).removeWhenFarAway(30 * 30), "it leaves at the wrong distance");
        });
    }
}
