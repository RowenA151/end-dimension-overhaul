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
}
