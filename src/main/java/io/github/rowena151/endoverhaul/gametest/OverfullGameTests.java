package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.PotionClumpItem;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OverfullConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Gunpowder in an End Brewer, and the Overfull one it makes ({@link io.github.rowena151.endoverhaul.brewer.Overfull}). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class OverfullGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, BlockPos at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absolutePos(at).getBottomCenter());
        return p;
    }

    private static void leave(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    /** A Brewer holding what {@code ingredient} brews, still kept from thinking. */
    private static EndBrewer ready(GameTestHelper h, ServerPlayer p, BlockPos at, net.minecraft.world.item.Item ingredient) {
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), at);
        b.setNoAi(true);
        give(p, b, ingredient, 1);
        h.assertTrue(b.state() == EndBrewer.BREWING, ingredient + " brewed nothing");
        return b;
    }

    private static void give(ServerPlayer p, EndBrewer b, net.minecraft.world.item.Item item, int times) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, Math.max(1, times)));
        for (int i = 0; i < times; i++) p.interactOn(b, InteractionHand.MAIN_HAND);
    }

    private static void fill(ServerPlayer p, EndBrewer b) {
        give(p, b, Items.GUNPOWDER, OverfullConfig.gunpowder());
    }

    @GameTest(template = "empty5", batch = "overfull_splash")
    public static void oneGunpowderMakesSplashClumps(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        EndBrewer b = ready(h, p, new BlockPos(2, 1, 2), Items.SUGAR);
        give(p, b, Items.GUNPOWDER, 1);
        h.assertTrue(p.getMainHandItem().isEmpty() && b.gunpowder() == 1 && !b.overfull(), "it did not take one gunpowder");
        b.hurry(1);
        h.runAfterDelay(5, () -> {
            h.assertTrue(b.state() == EndBrewer.READY && b.clumps() == EndOverhaulConfig.brewerClumps(), "with gunpowder in it, it did not finish its brew");
            p.interactOn(b, InteractionHand.MAIN_HAND);
            ItemStack clump = p.getMainHandItem().copy();
            h.assertTrue(PotionClumpItem.splash(clump) && clump.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.SWIFTNESS), "no splash clump of Swiftness: " + clump);
            clump.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            List<ThrownPotion> thrown = h.getLevel().getEntitiesOfClass(ThrownPotion.class, p.getBoundingBox().inflate(3));
            h.assertTrue(thrown.size() == 1 && thrown.getFirst().getItem().has(DataComponents.POTION_CONTENTS) && p.getMainHandItem().isEmpty(), "it was not thrown");
            thrown.forEach(ThrownPotion::discard);
            ItemStack bottled = new ClumpBottlingRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.MISC)
                    .assemble(CraftingInput.of(2, 1, List.of(clump.copyWithCount(1), new ItemStack(Items.GLASS_BOTTLE))), h.getLevel().registryAccess());
            h.assertTrue(bottled.is(Items.SPLASH_POTION), "bottled, it is no splash potion: " + bottled);
            give(p, b, Items.AIR, 0);
            // emptied and brewed again it is a plain brew
            p.setShiftKeyDown(true);
            p.interactOn(b, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            h.assertTrue(b.state() == EndBrewer.IDLE && b.gunpowder() == 0, "emptied, it still has gunpowder in it");
            leave(h, p);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "overfull_tips")
    public static void theFourthGunpowderMakesItOverfull(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        EndBrewer b = ready(h, p, new BlockPos(2, 1, 2), Items.SPIDER_EYE);
        float small = b.getBbHeight();
        give(p, b, Items.GUNPOWDER, OverfullConfig.gunpowder() - 1);
        h.assertTrue(!b.overfull() && b.getBbHeight() == small, "it tipped over too soon");
        give(p, b, Items.GUNPOWDER, 1);
        h.assertTrue(b.overfull() && b.state() == EndBrewer.READY && b.getBbHeight() > small + 0.5, "the last gunpowder did not make it Overfull");
        give(p, b, Items.GUNPOWDER, 1);
        h.assertTrue(p.getMainHandItem().getCount() == 1, "an Overfull one took more gunpowder");
        // saved and loaded it is as full as before
        CompoundTag tag = new CompoundTag();
        b.saveWithoutId(tag);
        EndBrewer again = ModBrewer.END_BREWER.get().create(h.getLevel());
        again.load(tag);
        h.assertTrue(again.overfull() && again.potion() != null && again.potion().is(Potions.POISON) && again.getBbHeight() == b.getBbHeight(), "it was not saved Overfull");
        // a Chorus Fruit settles it: its clumps are there to take, and splash ones
        give(p, b, Items.CHORUS_FRUIT, 1);
        h.assertTrue(!b.overfull() && b.getBbHeight() == small && b.gunpowder() == 1, "a Chorus Fruit did not settle it");
        h.assertTrue(b.state() == EndBrewer.BREWING && b.brewTicksLeft() > 0, "overfilling it finished its brew for nothing");
        leave(h, p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overfull_refill", timeoutTicks = 60)
    public static void overfilledAndSettledItHoldsNoMoreThanBeforeAndMovesAgain(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        EndBrewer b = ready(h, p, new BlockPos(2, 1, 2), Items.SPIDER_EYE);
        b.hurry(1);
        h.runAfterDelay(5, () -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            while (b.clumps() > 1) {
                p.interactOn(b, InteractionHand.MAIN_HAND);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            b.setNoAi(false);
            fill(p, b);
            h.assertTrue(b.overfull(), "it was not overfilled");
            give(p, b, Items.CHORUS_FRUIT, 1); // while it is still being stretched
            h.assertTrue(!b.overfull() && b.clumps() == 1, "overfilling made clumps out of nothing: " + b.clumps());
            h.assertTrue(!b.overfullness().tipping(), "settled, it is frozen for good");
            leave(h, p);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "overfull_broken_cage", timeoutTicks = 60)
    public static void aDecayingCitysOneSwellsBesideItsBrokenCage(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModBrewer.BREWER_CAGE.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.brewer.BrewerCageBlock.BROKEN, true));
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), at);
        b.setFeral(true);
        b.overfillLater();
        h.runAfterDelay(30, () -> {
            h.assertTrue(b.overfull(), "in a broken cage it never became Overfull");
            b.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "overfull_cage")
    public static void aCagedOneIsNeverOverfilled(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModBrewer.BREWER_CAGE.get());
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        EndBrewer b = ready(h, p, at, Items.SPIDER_EYE);
        fill(p, b);
        h.assertTrue(!b.overfull() && p.getMainHandItem().getCount() == 1 && b.gunpowder() == OverfullConfig.gunpowder() - 1, "it swelled in its cage");
        leave(h, p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overfull_monster", timeoutTicks = 200)
    public static void itRunsAtAMonsterAndBursts(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        EndBrewer b = ready(h, p, new BlockPos(1, 1, 1), Items.FERMENTED_SPIDER_EYE); // Weakness
        Mob husk = h.spawn(EntityType.HUSK, new BlockPos(4, 1, 4));
        husk.setNoAi(true);
        fill(p, b);
        leave(h, p);
        b.setNoAi(false);
        h.succeedWhen(() -> {
            h.assertTrue(b.isRemoved(), "it has not burst");
            h.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "the monster was not weakened");
            h.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the blast itself hurt");
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds()).isEmpty(), "it left something behind");
        });
    }

    /** An Aberrant that blinks behind the player as it swells: a player's own Brewer lets go and runs on, or it would burst on them alone. */
    @GameTest(template = "empty27", batch = "overfull_blinked", timeoutTicks = 200)
    public static void onesOwnIsNotWastedOnAMonsterThatGotAway(GameTestHelper h) {
        for (int x = 0; x < 14; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        EndBrewer b = ready(h, p, new BlockPos(1, 1, 1), Items.FERMENTED_SPIDER_EYE); // Weakness
        Mob husk = h.spawn(EntityType.HUSK, new BlockPos(4, 1, 2));
        husk.setNoAi(true);
        fill(p, b);
        leave(h, p);
        b.setNoAi(false);
        boolean[] away = new boolean[1];
        h.onEachTick(() -> {
            if (away[0] || b.overfullness().swell(1) < 0.5F) return;
            away[0] = true;
            husk.setPos(b.position().add(5.5, 0, 0));
        });
        h.succeedWhen(() -> {
            h.assertTrue(away[0] && b.isRemoved(), "it has not burst");
            h.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "it burst with the monster out of reach");
        });
    }

    @GameTest(template = "empty5", batch = "overfull_undead", timeoutTicks = 120)
    public static void itLeavesAloneWhatItsPotionCannotHurt(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        EndBrewer b = ready(h, p, new BlockPos(1, 1, 1), Items.SPIDER_EYE); // Poison: nothing to a Husk
        h.spawn(EntityType.HUSK, new BlockPos(3, 1, 3)).setNoAi(true);
        h.spawn(EntityType.PIG, new BlockPos(3, 1, 1)).setNoAi(true);
        fill(p, b);
        leave(h, p);
        b.setNoAi(false);
        h.runAfterDelay(100, () -> {
            h.assertTrue(!b.isRemoved() && b.getTarget() == null, "it ran at something Poison does nothing to, or at a Pig");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "overfull_care", timeoutTicks = 260)
    public static void aGoodPotionRunsToWhoeverFilledItOnceTheyAreHurt(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(4, 1, 4));
        EndBrewer b = ready(h, p, new BlockPos(1, 1, 1), Items.GHAST_TEAR); // Regeneration
        p.moveTo(h.absolutePos(new BlockPos(1, 1, 2)).getBottomCenter());
        fill(p, b);
        p.moveTo(h.absolutePos(new BlockPos(4, 1, 4)).getBottomCenter());
        b.setNoAi(false);
        h.runAfterDelay(90, () -> {
            h.assertTrue(!b.isRemoved() && b.getTarget() == null, "it burst on someone who was not hurt");
            p.hurtTime = 10;
            h.succeedWhen(() -> {
                h.assertTrue(b.isRemoved() && p.hasEffect(MobEffects.REGENERATION), "it did not come to help: " + b.getTarget());
                leave(h, p);
            });
        });
    }

    @GameTest(template = "empty5", batch = "overfull_killed", timeoutTicks = 60)
    public static void killedItBurstsAtOnce(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        EndBrewer b = ready(h, p, new BlockPos(2, 1, 2), Items.FERMENTED_SPIDER_EYE);
        LivingEntity pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 2));
        fill(p, b);
        leave(h, p);
        b.hurt(h.getLevel().damageSources().generic(), 100);
        h.assertTrue(b.isRemoved() && pig.hasEffect(MobEffects.WEAKNESS), "killed, it did not burst");
        h.assertTrue(pig.getDeltaMovement().horizontalDistance() > 0.1, "the burst did not shove");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overfull_command")
    public static void removedByACommandItDoesNotBurst(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        EndBrewer b = ready(h, p, new BlockPos(2, 1, 2), Items.FERMENTED_SPIDER_EYE);
        LivingEntity pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 2));
        fill(p, b);
        leave(h, p);
        b.kill();
        h.assertTrue(!b.isAlive() && !pig.hasEffect(MobEffects.WEAKNESS), "/kill made it burst");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overfull_edge")
    public static void itsShoveThrowsNoPlayerOffAnEdge(GameTestHelper h) {
        onAnEdge(h, player(h, new BlockPos(2, 4, 2)), Items.FERMENTED_SPIDER_EYE);
    }

    @GameTest(template = "empty5", batch = "overfull_edge_harm", timeoutTicks = 100)
    public static void neitherDoesTheHarmInIt(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        h.runAfterDelay(65, () -> onAnEdge(h, p, null)); // a player just joined can't be hurt for three seconds
    }

    /** {@code ingredient} null: Harming, which no ingredient brews from nothing. */
    private static void onAnEdge(GameTestHelper h, ServerPlayer p, @javax.annotation.Nullable net.minecraft.world.item.Item ingredient) {
        // one block to stand on, nothing within reach under the ground round it
        h.setBlock(new BlockPos(2, 3, 2), Blocks.STONE);
        p.moveTo(h.absolutePos(new BlockPos(2, 4, 2)).getBottomCenter());
        EndBrewer b = ready(h, p, new BlockPos(2, 1, 2), ingredient == null ? Items.SPIDER_EYE : ingredient);
        b.setNoGravity(true);
        fill(p, b);
        h.assertTrue(b.overfull() || b.gunpowder() == OverfullConfig.gunpowder() - 1, "no gunpowder went in");
        h.setBlock(new BlockPos(2, 3, 2), Blocks.AIR);
        if (!b.overfull()) fill(p, b);
        h.setBlock(new BlockPos(2, 3, 2), Blocks.STONE);
        if (ingredient == null) { // nobody's: the test server lets no player harm one
            CompoundTag tag = b.saveWithoutId(new CompoundTag());
            tag.putString("Potion", "minecraft:harming");
            tag.remove("OverfullMaker");
            b.load(tag);
        }
        b.moveTo(h.absolutePos(new BlockPos(1, 4, 2)).getBottomCenter());
        p.setDeltaMovement(0, 0, 0);
        b.hurt(h.getLevel().damageSources().generic(), 100);
        h.assertTrue(ingredient == null ? p.getHealth() < p.getMaxHealth() : p.hasEffect(MobEffects.WEAKNESS), "the burst did not reach the player");
        h.assertTrue(p.getDeltaMovement().horizontalDistance() < 0.05, "it threw a player off an edge: " + p.getDeltaMovement());
        leave(h, p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overfull_wild", timeoutTicks = 100)
    public static void aWildOneIsFeralAndHoldsSomethingHarmful(GameTestHelper h) {
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(2, 1, 2));
        b.setFeral(true);
        b.overfillLater(); // as world generation leaves it
        h.runAfterDelay(3, () -> {
            h.assertTrue(b.overfull() && b.feral() && b.potion() != null, "it did not become Overfull");
            h.assertTrue(b.potion().value().getEffects().stream().allMatch(i -> !i.getEffect().value().isBeneficial()), "its potion is a good one: " + b.potion());
            // on a lead it is held, and takes to whoever leads it
            ServerPlayer p = player(h, new BlockPos(2, 1, 4));
            b.setLeashedTo(p, true);
            h.runAfterDelay(60, () -> {
                h.assertTrue(b.isAlive() && b.overfull() && !b.feral(), "led, it burst or stayed wild");
                b.dropLeash(true, false);
                leave(h, p);
                b.discard();
                h.succeed();
            });
        });
    }
}
