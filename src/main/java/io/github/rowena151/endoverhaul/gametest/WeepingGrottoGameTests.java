package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.WeepingStoneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Weeping Grotto (plan Dec 21): sealed pools, Weeping Stone's drips, the Void Tears cauldron and brood pools. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WeepingGrottoGameTests {
    private WeepingGrottoGameTests() {}

    /** Tears a few blocks deep on Void Slate, above the sea, are a sealed pool; on End Stone, or too deep, they are not. */
    @GameTest(template = "empty5")
    public static void aSealedPoolIsOnlyAPool(GameTestHelper h) {
        var level = h.getLevel();
        // The test floor sits under the tear sea's height; build the pool well above it and clear it after.
        BlockPos base = h.absolutePos(new BlockPos(2, 1, 2)).atY(Math.max(h.absolutePos(BlockPos.ZERO).getY() + 40, VoidTearsBlock.SEA_LEVEL + 20));
        Block tears = ModFluids.VOID_TEARS_BLOCK.get();
        try {
            level.setBlock(base, io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int i = 1; i <= 2; i++) level.setBlock(base.above(i), tears.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.assertTrue(VoidTearsBlock.sealed(level, base.above(2)), "two blocks of tears on Void Slate are not sealed");
            level.setBlock(base, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.assertFalse(VoidTearsBlock.sealed(level, base.above(2)), "tears on End Stone count as sealed");
            level.setBlock(base, io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int i = 3; i <= 7; i++) level.setBlock(base.above(i), tears.defaultBlockState(), Block.UPDATE_CLIENTS);
            h.assertFalse(VoidTearsBlock.sealed(level, base.above(7)), "seven blocks of tears count as sealed");
            h.assertFalse(VoidTearsBlock.sealed(level, h.absolutePos(new BlockPos(2, 1, 2)).atY(VoidTearsBlock.SEA_LEVEL)), "the sea counts as sealed");
        } finally {
            for (int i = 0; i <= 7; i++) level.setBlock(base.above(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        h.succeed();
    }

    /** Weeping Stone's drips turn a cauldron below it into a Void Tears cauldron and fill it a level at a time. */
    @GameTest(template = "empty5")
    public static void weepingStoneFillsACauldron(GameTestHelper h) {
        BlockPos stone = new BlockPos(2, 4, 2), pot = new BlockPos(2, 1, 2);
        h.setBlock(stone, ModUnder.WEEPING_STONE.get());
        h.setBlock(pot, Blocks.CAULDRON);
        RandomSource r = RandomSource.create(1);
        for (int i = 0; i < 4; i++) WeepingStoneBlock.drip(h.getLevel(), h.absolutePos(stone), r);
        h.assertBlockPresent(ModUnder.VOID_TEARS_CAULDRON.get(), pot);
        h.assertTrue(h.getBlockState(pot).getValue(LayeredCauldronBlock.LEVEL) == 3, "four drips did not fill the cauldron");
        h.succeed();
    }

    /** A glass bottle takes a Bottle of Void Tears out of the cauldron and lowers it a level. */
    @GameTest(template = "empty5")
    public static void aBottleTakesTearsFromTheCauldron(GameTestHelper h) {
        BlockPos pot = new BlockPos(2, 1, 2);
        h.setBlock(pot, ModUnder.VOID_TEARS_CAULDRON.get().defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        BlockPos abs = h.absolutePos(pot);
        h.getBlockState(pot).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertTrue(p.getMainHandItem().is(ModItems.VOID_TEARS_BOTTLE.get()), "no Bottle of Void Tears: " + p.getMainHandItem());
        h.assertTrue(h.getBlockState(pot).getValue(LayeredCauldronBlock.LEVEL) == 1, "the cauldron did not go down a level");
        h.succeed();
    }

    /** A drip into a shallow pool a grown Tear Cube sits in may bud a tiny cube. */
    @GameTest(template = "empty5")
    public static void aBroodPoolBudsATinyCube(GameTestHelper h) {
        for (int x = 1; x <= 3; x++)
            for (int z = 1; z <= 3; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                if (x != 2 || z != 2) h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            }
        BlockPos pool = new BlockPos(2, 2, 2);
        h.setBlock(pool, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube parent = h.spawn(ModTearPond.TEAR_CUBE.get(), new Vec3(2.5, 3.0, 2.5));
        parent.setSize(2, true);
        parent.setNoAi(true);
        h.assertTrue(VoidTearsBlock.shallow(h.getLevel(), h.absolutePos(pool)), "the pool is not shallow");
        RandomSource r = RandomSource.create(5);
        TearCube bud = null;
        for (int i = 0; i < 400 && bud == null; i++) bud = WeepingStoneBlock.brood(h.getLevel(), h.absolutePos(pool), r);
        h.assertTrue(bud != null, "no bud in 400 drips");
        h.assertTrue(bud.getSize() == 1, "the bud is not tiny: " + bud.getSize());
        h.succeed();
    }
}
