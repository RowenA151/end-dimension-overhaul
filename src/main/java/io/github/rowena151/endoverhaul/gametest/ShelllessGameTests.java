package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import io.github.rowena151.endoverhaul.shellless.Shedding;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Shellless Shulkers (bestiary sphere 3): a shed shulker leaves a cracked shell and a soft body that hunts on foot. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ShelllessGameTests {
    private ShelllessGameTests() {}

    @GameTest(template = "empty5", batch = "shellless")
    public static void aShedCityShulkerLeavesACrackedShellAndAKeptBody(GameTestHelper h) {
        var level = h.getLevel();
        var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
        shulker.setPersistenceRequired(); // as a city's shulker is
        ShelllessShulker body = Shedding.shed(level, shulker);
        h.assertTrue(shulker.isRemoved(), "the shulker is still in its shell");
        h.assertTrue(body != null && body.isAlive(), "no Shellless Shulker was left");
        h.assertTrue(body.isPersistenceRequired(), "a city's Shellless Shulker would despawn");
        var shells = level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(3), i -> i.getItem().is(ModShellless.CRACKED_SHELL.get()));
        h.assertTrue(shells.size() == 1, shells.size() + " cracked shells dropped");
        shells.forEach(ItemEntity::discard);
        body.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "shellless", timeoutTicks = 200)
    public static void aShelllessShulkerBitesWhatItHunts(GameTestHelper h) {
        var body = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(1, 1, 1));
        var prey = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        prey.setNoAi(true);
        body.setTarget(prey);
        h.succeedWhen(() -> {
            h.assertTrue(prey.getLastHurtByMob() == body, "the Shellless Shulker has not bitten (alive " + body.isAlive() + ", target " + body.getTarget() + ", dist " + body.distanceTo(prey) + ", hp " + prey.getHealth() + ", by " + prey.getLastHurtByMob() + ")");
            body.discard();
            prey.discard();
        });
    }

    /**
     * Playtest: a shulker that shows a cracked shell drops Cracked Shulker Shells in place of whole ones, never both,
     * when a player kills it; an uncracked one beside it still drops whole shells.
     */
    @GameTest(template = "empty5", batch = "shellless_drops")
    public static void aCrackedShulkerKilledDropsOnlyCrackedShells(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        int crackedShells = 0, wholeFromCracked = 0, wholeFromPlain = 0;
        for (int i = 0; i < 40; i++) {
            boolean crack = i % 2 == 0;
            var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
            if (crack) io.github.rowena151.endoverhaul.shellless.CrackedShells.crack(shulker);
            shulker.setLastHurtByPlayer(p);
            // The whole of vanilla's death: the loot table, then the drops event every mod listens to.
            shulker.die(level.damageSources().playerAttack(p));
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, shulker.getBoundingBox().inflate(4))) {
                if (e.getItem().is(ModShellless.CRACKED_SHELL.get())) crackedShells += e.getItem().getCount();
                else if (e.getItem().is(Items.SHULKER_SHELL)) {
                    if (crack) wholeFromCracked += e.getItem().getCount();
                    else wholeFromPlain += e.getItem().getCount();
                }
                e.discard();
            }
            shulker.discard();
        }
        h.assertTrue(wholeFromCracked == 0, wholeFromCracked + " whole shells from cracked shulkers");
        h.assertTrue(crackedShells >= 2, "20 cracked shulkers dropped " + crackedShells + " Cracked Shulker Shells");
        h.assertTrue(wholeFromPlain >= 2, "20 plain shulkers dropped " + wholeFromPlain + " whole shells");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "shellless")
    public static void twoCrackedShellsMakeAWholeOne(GameTestHelper h) {
        var level = h.getLevel();
        ItemStack cracked = new ItemStack(ModShellless.CRACKED_SHELL.get());
        var in = CraftingInput.of(2, 1, List.of(cracked, cracked.copy()));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level);
        h.assertTrue(recipe.isPresent(), "two cracked shells match no recipe");
        h.assertTrue(recipe.get().value().assemble(in, level.registryAccess()).is(Items.SHULKER_SHELL), "two cracked shells did not make a shell");
        var one = CraftingInput.of(1, 1, List.of(cracked.copy()));
        h.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, one, level)
                .map(r -> !r.value().assemble(one, level.registryAccess()).is(Items.SHULKER_SHELL)).orElse(true), "one cracked shell made a whole one");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "shellless", timeoutTicks = 120)
    public static void aBulletThatLosesItsLockFallsAway(GameTestHelper h) {
        // Two shulkers and two pigs, side by side: one bullet keeps its lock, one loses it.
        var keeper = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, new BlockPos(0, 1, 0));
        var loser = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, new BlockPos(0, 1, 4));
        keeper.setNoAi(true);
        loser.setNoAi(true);
        var pigA = h.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 1, 0));
        var pigB = h.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 1, 4));
        pigA.setNoAi(true);
        pigB.setNoAi(true);
        var kept = new net.minecraft.world.entity.projectile.ShulkerBullet(h.getLevel(), keeper, pigA, net.minecraft.core.Direction.Axis.Y);
        var lost = new net.minecraft.world.entity.projectile.ShulkerBullet(h.getLevel(), loser, pigB, net.minecraft.core.Direction.Axis.Y);
        h.getLevel().addFreshEntity(kept);
        h.getLevel().addFreshEntity(lost);
        h.assertTrue(((io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor) lost).endoverhaul$target() == pigB, "the bullet never locked on");
        double x0 = lost.getX(), z0 = lost.getZ();
        io.github.rowena151.endoverhaul.shellless.ShulkerAim.miss(lost, net.minecraft.util.RandomSource.create(7));
        h.assertTrue(lost.getDeltaMovement().horizontalDistanceSqr() > 0.01, "a lost bullet was not flung");
        double[] moved = {0};
        h.onEachTick(() -> {
            if (!lost.isRemoved()) moved[0] = Math.max(moved[0], Math.hypot(lost.getX() - x0, lost.getZ() - z0));
        });
        h.succeedWhen(() -> {
            h.assertTrue(pigA.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "the kept bullet hasn't hit its pig yet");
            h.assertTrue(((io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor) lost).endoverhaul$target() == null, "the lost bullet locked on again");
            h.assertFalse(pigB.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "a lost bullet still found its pig");
            h.assertTrue(moved[0] > 0.5, "the lost bullet dropped where it was fired (moved " + moved[0] + ")");
            lost.discard();
            keeper.discard(); // left on the grid they would guard a neighbouring test's vault
            loser.discard();
        });
    }
}
