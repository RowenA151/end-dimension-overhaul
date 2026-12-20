package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The ground blocks (T6): fireballs scorch End Stone, Void Slate breaks to cobble, the sets' recipes. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GroundGameTests {
    @GameTest(template = "empty5", batch = "ground", timeoutTicks = 100)
    public static void aDragonFireballScorchesTheEndStoneItLandsOn(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
        h.setBlock(new BlockPos(1, 1, 2), Blocks.STONE); // not End Stone: left alone
        DragonFireball ball = EntityType.DRAGON_FIREBALL.create(h.getLevel());
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3.5, 2.5));
        ball.moveTo(at.x, at.y, at.z);
        ball.setDeltaMovement(0, -0.6, 0);
        h.getLevel().addFreshEntity(ball);
        h.succeedWhen(() -> {
            h.assertBlockPresent(ModGround.SCORCHED_END_STONE.get(), new BlockPos(2, 1, 2));
            h.assertBlockPresent(Blocks.STONE, new BlockPos(1, 1, 2));
            h.assertBlockPresent(Blocks.END_STONE, new BlockPos(0, 1, 0)); // the corner is out of reach
            for (var c : h.getLevel().getEntitiesOfClass(AreaEffectCloud.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8))) c.discard();
        });
    }

    @GameTest(template = "empty5", batch = "ground")
    public static void voidSlateBreaksToCobbleAndCutsIntoItsSet(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModGround.VOID_SLATE.get());
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(at), level, h.absolutePos(at), null, null,
                new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModGround.COBBLED_VOID_SLATE.asItem()), "Void Slate dropped " + drops);
        // Every block of the set has a recipe that makes it (crafting, smelting or the stonecutter).
        var recipes = level.getServer().getRecipeManager().getRecipes();
        for (var item : ModGround.ALL) {
            var target = item.get();
            if (target == ModGround.CHORUS_LOAM.asItem() || target == ModGround.PEBBLED_LOAM.asItem() || target == ModGround.CRUSTED_END_STONE.asItem()
                    || target == ModGround.SCORCHED_END_STONE.asItem() || target == ModGround.COBBLED_VOID_SLATE.asItem()) continue; // found or mined, not made
            h.assertTrue(recipes.stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(target)), "no recipe makes " + target);
        }
        h.assertTrue(recipes.stream().anyMatch(r -> r.value() instanceof net.minecraft.world.item.crafting.StonecutterRecipe
                && r.value().getResultItem(level.registryAccess()).is(ModGround.VOID_SLATE_TILE_WALL.asItem())), "no stonecutter recipe for the tile wall");
        h.succeed();
    }
}
