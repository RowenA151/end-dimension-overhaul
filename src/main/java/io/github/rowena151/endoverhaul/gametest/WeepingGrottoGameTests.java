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

    /** However often the spawner looks, a grotto gets its few frogs back and its few cubes, and no more. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aGrottoNeverFillsUp(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) h.setBlock(p, io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get());
        h.setBlock(new BlockPos(2, 1, 2), ModFluids.VOID_TEARS_BLOCK.get());
        BlockPos pool = h.absolutePos(new BlockPos(2, 1, 2));
        var box = h.getBounds();
        for (int i = 1; i <= 30; i++) h.runAfterDelay(i, () -> {
            for (int k = 0; k < 10; k++) io.github.rowena151.endoverhaul.pond.TearPondSpawner.inGrotto(h.getLevel(), pool, box);
        });
        h.runAfterDelay(35, () -> {
            int size = 0;
            for (TearCube c : h.getLevel().getEntitiesOfClass(TearCube.class, box)) size += c.getSize();
            int frogs = h.getLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.pond.TearFrog.class, box).size();
            int most = io.github.rowena151.endoverhaul.config.UnderConfig.grottoCubes() * io.github.rowena151.endoverhaul.config.UnderConfig.grottoCubeSize();
            h.assertTrue(size > 0 && size <= most, "cubes of size " + size + " in all came up, of at most " + most);
            h.assertTrue(frogs == io.github.rowena151.endoverhaul.config.UnderConfig.grottoFrogsMin(), frogs + " frogs came back");
            h.succeed();
        });
    }

    /** Tears run through the gap in a pool's lip into the pool below, and nowhere else. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void tearsRunFromPoolToPoolAndStayThere(GameTestHelper h) {
        Block slate = io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get(), tears = ModFluids.VOID_TEARS_BLOCK.get();
        for (BlockPos p : BlockPos.betweenClosed(1, 1, 1, 7, 1, 5)) h.setBlock(p, slate);
        for (BlockPos p : BlockPos.betweenClosed(1, 2, 1, 7, 2, 5)) h.setBlock(p, p.getX() >= 5 && p.getX() <= 6 && p.getZ() >= 2 && p.getZ() <= 4 ? tears : slate); // the lower pool
        for (BlockPos p : BlockPos.betweenClosed(1, 3, 1, 4, 3, 5)) h.setBlock(p, slate);
        for (BlockPos p : BlockPos.betweenClosed(1, 4, 1, 4, 4, 5)) h.setBlock(p, p.getX() >= 2 && p.getX() <= 3 && p.getZ() >= 2 && p.getZ() <= 4 || p.getX() == 4 && p.getZ() == 3 ? tears : slate); // the upper, its lip open at (4, 3)
        h.getLevel().scheduleTick(h.absolutePos(new BlockPos(4, 4, 3)), ModFluids.VOID_TEARS.get(), 1);
        h.runAfterDelay(160, () -> {
            h.assertTrue(!h.getLevel().getFluidState(h.absolutePos(new BlockPos(5, 3, 3))).isEmpty(), "no tears run over the lip");
            for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 8, 6, 6)) {
                boolean run = p.getX() == 5 && p.getY() >= 3 && p.getY() <= 4;
                boolean pool = p.getY() == 2 && p.getX() >= 5 && p.getX() <= 6 || p.getY() == 4 && p.getX() >= 2 && p.getX() <= 4;
                h.assertTrue(run || pool || h.getLevel().getFluidState(h.absolutePos(p)).isEmpty(), "tears ran out to " + p.toShortString());
            }
            h.succeed();
        });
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
        h.assertTrue(h.getBlockState(pot).getBlock().getCloneItemStack(h.getLevel(), h.absolutePos(pot), h.getBlockState(pot)).is(Items.CAULDRON), "picking it gives no cauldron");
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

    /** Under a roof two blocks over the pool a Tear Cube still comes up, and none of them in the rock. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aCubeComesUpUnderALowRoof(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 4, 4, 4)) h.setBlock(p, p.getY() == 1 || p.getY() == 4 ? io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get() : net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(new BlockPos(2, 1, 2), ModFluids.VOID_TEARS_BLOCK.get());
        BlockPos pool = h.absolutePos(new BlockPos(2, 1, 2));
        var box = h.getBounds();
        int[] came = {0};
        for (int i = 1; i <= 60; i++) h.runAfterDelay(i, () -> {
            if (!(io.github.rowena151.endoverhaul.pond.TearPondSpawner.inGrotto(h.getLevel(), pool, box) instanceof TearCube c)) {
                for (var f : h.getLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.pond.TearFrog.class, box)) {
                    f.setNoAi(true); // out of the pool, or no cube would have room in it
                    f.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 2, 0.5)));
                }
                return;
            }
            h.assertTrue(h.getLevel().noCollision(c), "a cube of size " + c.getSize() + " came up in the rock");
            c.discard();
            came[0]++;
        });
        // one time in four, once its two frogs are there
        h.runAfterDelay(65, () -> {
            h.assertTrue(came[0] > 2, "only " + came[0] + " cubes came up in 60 tries");
            h.succeed();
        });
    }
}
