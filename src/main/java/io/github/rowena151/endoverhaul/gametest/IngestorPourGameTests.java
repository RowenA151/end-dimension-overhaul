package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.Cultures;
import io.github.rowena151.endoverhaul.brewer.CultureCauldronBlock;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Ingestor's liquids (Rowen 2026-12-22): poured into a cauldron, bottled, and used in place of the real ingredient. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class IngestorPourGameTests {
    private static final BlockPos POT = new BlockPos(4, 1, 2);

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static Ingestor ingestor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Ingestor i = h.spawn(ModBrewer.INGESTOR.get(), new BlockPos(1, 1, 2));
        i.setNoAi(true);
        i.setPersistenceRequired();
        return i;
    }

    private static void feed(ServerPlayer p, Ingestor i, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.interactOn(i, InteractionHand.MAIN_HAND);
    }

    private static void bottle(GameTestHelper h, ServerPlayer p) {
        BlockPos at = h.absolutePos(POT);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
    }

    private static int dropped(GameTestHelper h, Ingestor i, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, i.getBoundingBox().inflate(3), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void done(GameTestHelper h, ServerPlayer p, Ingestor i) {
        i.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Fed Blaze Powder, it pours what it grew into the cauldron by itself; a bottle takes the liquid, no hand does. */
    @GameTest(template = "empty5", batch = "ingestor_cauldron", timeoutTicks = 300)
    public static void itPoursAnIngredientIntoACauldronToBeBottled(GameTestHelper h) {
        Ingestor i = ingestor(h);
        ServerPlayer p = player(h);
        feed(p, i, new ItemStack(Items.BLAZE_POWDER, 2));
        h.assertTrue(i.seed().is(Items.BLAZE_POWDER) && p.getMainHandItem().getCount() == 1, "Blaze Powder did not seed it");
        i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() * 2L + 5);
        h.runAfterDelay(25, () -> {
            h.assertTrue(i.stock() == 2, "two days grew " + i.stock());
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.interactOn(i, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().isEmpty() && i.stock() == 2, "a hand took a liquid");
            h.setBlock(POT, Blocks.CAULDRON);
            h.runAfterDelay(110, () -> {
                h.assertBlockPresent(ModBrewer.CULTURE_CAULDRON.get(), POT);
                h.assertTrue(i.stock() == 1 && h.getBlockState(POT).getValue(LayeredCauldronBlock.LEVEL) == 1, "one pour is not one dose: stock " + i.stock());
                i.restDone();
                h.runAfterDelay(110, () -> {
                    h.assertTrue(i.stock() == 0 && h.getBlockState(POT).getValue(LayeredCauldronBlock.LEVEL) == 2, "the second dose did not land");
                    bottle(h, p);
                    ItemStack got = p.getMainHandItem();
                    h.assertTrue(got.is(ModBrewer.BOTTLED_CULTURE.get()) && Cultures.real(got).is(Items.BLAZE_POWDER), "a bottle took " + got);
                    bottle(h, p);
                    h.assertBlockPresent(Blocks.CAULDRON, POT);
                    done(h, p, i);
                });
            });
        });
    }

    /** With no cauldron it fills an open Breathbloom, never a shut one; bottled, the bloom is a Breathbloom again. A cauldron goes first. */
    @GameTest(template = "empty5", batch = "ingestor_bloom", timeoutTicks = 200)
    public static void itPoursIntoAnOpenBreathbloom(GameTestHelper h) {
        Ingestor i = ingestor(h);
        ServerPlayer p = player(h);
        feed(p, i, new ItemStack(Items.SUGAR));
        i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() * 2L + 5);
        var bloom = io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM.get();
        var open = bloom.defaultBlockState().setValue(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.OPEN, true);
        h.setBlock(POT.below(), io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get());
        h.runAfterDelay(25, () -> {
            h.setBlock(POT, bloom.defaultBlockState());
            h.assertTrue(i.stock() == 2 && i.cauldronToFill() == null, "it would pour into a shut bloom");
            h.setBlock(POT, open.setValue(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.STORED, 2));
            h.assertTrue(h.absolutePos(POT).equals(i.cauldronToFill()), "it does not see the open bloom");
            BlockPos pot2 = new BlockPos(4, 1, 4);
            h.setBlock(pot2, Blocks.CAULDRON);
            h.assertTrue(h.absolutePos(pot2).equals(i.cauldronToFill()), "a bloom goes before a cauldron");
            h.setBlock(pot2, Blocks.AIR);
            h.assertTrue(i.fillCauldron(h.getLevel(), h.absolutePos(POT)) && i.stock() == 1, "the dose did not go in");
            h.assertBlockPresent(ModBrewer.CULTURE_BLOOM.get(), POT);
            h.assertFalse(i.fillCauldron(h.getLevel(), h.absolutePos(POT)), "a full bloom took another dose");
            h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new net.minecraft.world.phys.AABB(h.absolutePos(POT)).inflate(2)).size() > 0, "the bloom's XP was lost");
            bottle(h, p);
            h.assertTrue(Cultures.real(p.getMainHandItem()).is(Items.SUGAR), "a bottle took " + p.getMainHandItem());
            h.assertTrue(h.getBlockState(POT).equals(open), "the bloom did not open again: " + h.getBlockState(POT));
            h.assertTrue(i.fillCauldron(h.getLevel(), h.absolutePos(POT)), "it would not fill a second time");
            // Bottled with no living domain round it, it shuts at once, even with an old check still waiting.
            h.getLevel().scheduleTick(h.absolutePos(POT), bloom, 1000);
            bottle(h, p);
            h.runAfterDelay(3, () -> {
                h.assertTrue(h.getBlockState(POT).equals(bloom.defaultBlockState()), "the bottled bloom stayed open: " + h.getBlockState(POT));
                h.setBlock(POT, ModBrewer.CULTURE_BLOOM.get());
                h.setBlock(POT.below(), Blocks.STONE);
                h.assertBlockPresent(Blocks.AIR, POT);
                done(h, p, i);
            });
        });
    }

    /** A potion comes back out as itself; water and an enchanted Turtle Shell are turned down; emptied, it spits out the potion it was fed. */
    @GameTest(template = "empty5", batch = "ingestor_potion")
    public static void aPotionIsCopiedAndNothingElseOnTheItemIs(GameTestHelper h) {
        Ingestor i = ingestor(h);
        ServerPlayer p = player(h);
        feed(p, i, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        h.assertTrue(i.seed().isEmpty(), "it grows water");
        ItemStack shell = new ItemStack(Items.TURTLE_HELMET);
        shell.enchant(h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.UNBREAKING), 3);
        feed(p, i, shell);
        h.assertTrue(i.seed().isEmpty() && !p.getMainHandItem().isEmpty(), "it took an enchanted Turtle Shell");
        ItemStack potion = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING);
        potion.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mine"));
        feed(p, i, potion);
        h.assertTrue(i.seed().is(Items.SPLASH_POTION) && !i.seed().has(DataComponents.CUSTOM_NAME), "the culture is " + i.seed());
        h.setBlock(POT, Blocks.CAULDRON);
        h.assertTrue(CultureCauldronBlock.pourInto(h.getLevel(), h.absolutePos(POT), i.seed()), "a potion would not pour");
        h.assertFalse(CultureCauldronBlock.takes(h.getLevel(), h.absolutePos(POT), new ItemStack(Items.SUGAR)), "sugar would mix into the potion");
        bottle(h, p);
        h.assertTrue(p.getMainHandItem().is(Items.SPLASH_POTION) && p.getMainHandItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.STRONG_HEALING),
                "the bottle took " + p.getMainHandItem());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setShiftKeyDown(true);
        p.interactOn(i, InteractionHand.MAIN_HAND);
        h.assertTrue(i.seed().isEmpty() && dropped(h, i, Items.SPLASH_POTION) == 1, "the fed potion did not come back once");
        done(h, p, i);
    }

    /** A bottled ingredient seeds another Ingestor, but only the bottle comes back out: a liquid never turns into the item. */
    @GameTest(template = "empty5", batch = "ingestor_liquid")
    public static void aBottledIngredientNeverTurnsSolid(GameTestHelper h) {
        Ingestor i = ingestor(h);
        ServerPlayer p = player(h);
        feed(p, i, Cultures.bottled(new ItemStack(Items.BLAZE_POWDER)));
        h.assertTrue(i.seed().is(Items.BLAZE_POWDER) && p.getMainHandItem().isEmpty(), "a bottled culture did not seed it");
        var tag = i.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        i.load(tag);
        i.pourOut();
        h.assertTrue(dropped(h, i, Items.BLAZE_POWDER) == 0 && dropped(h, i, ModBrewer.BOTTLED_CULTURE.get()) == 1, "the bottle did not come back as a bottle");
        // A seed is for the hand: never poured, turned down in a bottle, and grown without the name it was given.
        feed(p, i, Cultures.bottled(new ItemStack(Items.PHANTOM_MEMBRANE)));
        h.assertTrue(i.seed().isEmpty(), "a bottled seed would grow solid");
        ItemStack named = new ItemStack(Items.PHANTOM_MEMBRANE);
        named.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mine"));
        feed(p, i, named);
        h.assertTrue(i.seed().is(Items.PHANTOM_MEMBRANE) && !i.seed().has(DataComponents.CUSTOM_NAME), "the seed is " + i.seed());
        i.ageCulture(EndOverhaulConfig.ingestorGrowTicks() * 2L + 5);
        h.setBlock(POT, Blocks.CAULDRON);
        h.runAfterDelay(25, () -> {
            h.assertTrue(i.stock() > 0 && i.cauldronToFill() == null && !i.fillCauldron(h.getLevel(), h.absolutePos(POT)), "it would pour a seed away");
            done(h, p, i);
        });
    }

    /** A brewing stand and an End Brewer take the bottled liquid for the real ingredient and give the bottle back. */
    @GameTest(template = "empty5", batch = "ingestor_stand_in", timeoutTicks = 500)
    public static void aBottledIngredientBrewsLikeTheRealOne(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        ItemStack swift = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
        for (ItemStack bottle : Cultures.examples()) {
            ItemStack real = Cultures.real(bottle);
            h.assertTrue(brewing.isIngredient(bottle), bottle.getHoverName().getString() + " is no ingredient");
            for (ItemStack in : new ItemStack[] {awkward, swift, PotionContents.createItemStack(Items.POTION, Potions.WATER)}) {
                h.assertTrue(brewing.hasMix(in, bottle) == brewing.hasMix(in, real), real + " and its bottle differ on " + in);
                if (brewing.hasMix(in, real)) h.assertTrue(ItemStack.isSameItemSameComponents(brewing.mix(bottle, in), brewing.mix(real, in)), real + " bottled brews something else");
            }
        }
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(1, 1, 1));
        b.setNoAi(true);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, Cultures.bottled(new ItemStack(Items.SUGAR)));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.BREWING && b.potion().is(Potions.SWIFTNESS) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "a Brewer would not take bottled sugar");
        h.getLevel().getServer().getPlayerList().remove(p);
        // The real stand, start to finish.
        h.setBlock(POT, Blocks.BREWING_STAND);
        BrewingStandBlockEntity stand = h.getBlockEntity(POT);
        stand.setItem(0, awkward.copy());
        stand.setItem(3, Cultures.bottled(new ItemStack(Items.SUGAR)));
        stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
        h.succeedWhen(() -> {
            h.assertTrue(stand.getItem(0).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.SWIFTNESS), "the stand has not brewed Swiftness");
            h.assertTrue(stand.getItem(3).is(Items.GLASS_BOTTLE), "the stand kept the bottle");
        });
    }
}
