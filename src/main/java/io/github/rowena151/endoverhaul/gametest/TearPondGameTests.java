package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.pond.CubeMass;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.pond.TearPondSpawner;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Tear Frog and the Tear Cube (bestiary sphere 2): the frog eats small cubes and leaves its froglight; cubes merge and split. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class TearPondGameTests {
    private TearPondGameTests() {}

    /** The empty5 template's floor is air: a stone floor at relative y 0. */
    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    /**
     * This test's own box (its barrier walls included) and nothing past it. A wider search reaches the neighbouring tests
     * of the batch, which run at the same time five blocks off: the froglight test's frog, walking to its cube, was
     * counted as a second new frog by the breeding test.
     */
    private static AABB area(GameTestHelper h) {
        return h.getBounds().inflate(1);
    }

    private static TearCube cube(GameTestHelper h, BlockPos at, int size) {
        TearCube c = h.spawn(ModTearPond.TEAR_CUBE.get(), at); // spawn() makes it persistent
        c.setSize(size, true);
        c.setNoAi(true);
        return c;
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 400)
    public static void aTearFrogEatsASmallTearCubeAndLeavesAFroglightInItsColour(GameTestHelper h) {
        floor(h);
        TearFrog frog = h.spawn(ModTearPond.TEAR_FROG.get(), new BlockPos(1, 1, 2));
        frog.setColour(TearFrog.Colour.TEAL);
        frog.getBrain().setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 400); // no hopping about the test box
        TearCube small = cube(h, new BlockPos(3, 1, 2), 1);
        h.succeedWhen(() -> {
            List<ItemEntity> lights = h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h),
                    i -> i.getItem().is(ModTearPond.TEAL_FROGLIGHT_ITEM.get()));
            h.assertTrue(!lights.isEmpty(), "no Teal Void Froglight yet (cube alive " + small.isAlive() + ", frog target " + frog.getTarget() + ")");
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h),
                    i -> i.getItem().is(ModTearPond.VIOLET_FROGLIGHT_ITEM.get()) || i.getItem().is(ModTearPond.PALE_FROGLIGHT_ITEM.get())).isEmpty(),
                    "a froglight of another colour was left");
            lights.forEach(ItemEntity::discard);
            frog.discard();
        });
    }

    @GameTest(template = "empty5", batch = "tearpond")
    public static void tearFrogsEatOnlySmallCubesAndLeaveEndermitesAlone(GameTestHelper h) {
        floor(h);
        TearCube small = cube(h, new BlockPos(1, 1, 1), 1), medium = cube(h, new BlockPos(3, 1, 3), 2);
        var mite = h.spawn(EntityType.ENDERMITE, new BlockPos(1, 1, 3));
        h.assertTrue(Frog.canEat(small), "a small Tear Cube is not frog food");
        h.assertFalse(Frog.canEat(medium), "a medium Tear Cube is frog food");
        h.assertFalse(Frog.canEat(mite), "Endermites are frog food");
        small.discard();
        medium.discard();
        mite.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 100)
    public static void twoTouchingTearCubesOfOneSizeMergeIntoTheNextSizeUp(GameTestHelper h) {
        floor(h);
        TearCube a = cube(h, new BlockPos(2, 1, 2), 1), b = cube(h, new BlockPos(2, 1, 2), 1);
        a.setMergeCooldown(0);
        b.setMergeCooldown(0);
        h.assertTrue(a.canJoin(b), "two ready tiny cubes can't join");
        h.succeedWhen(() -> {
            List<TearCube> cubes = h.getLevel().getEntitiesOfClass(TearCube.class, area(h), TearCube::isAlive);
            h.assertTrue(cubes.size() == 1, cubes.size() + " cubes, not one merged cube");
            TearCube merged = cubes.get(0);
            h.assertTrue(merged.getSize() == 2, "the merged cube is size " + merged.getSize() + ", not 2");
            h.assertTrue(merged.mergeCooldown() > 0, "a merged cube can merge again at once");
            h.assertTrue(merged.isPersistenceRequired(), "the merged cube lost its persistence");
            merged.discard();
        });
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 100)
    public static void aKilledTearCubeSplitsAndItsPiecesWaitBeforeMerging(GameTestHelper h) {
        floor(h);
        TearCube big = cube(h, new BlockPos(2, 1, 2), 2);
        big.kill();
        h.succeedWhen(() -> {
            h.assertTrue(big.isRemoved(), "the killed cube is still there");
            List<TearCube> pieces = h.getLevel().getEntitiesOfClass(TearCube.class, area(h), TearCube::isAlive);
            h.assertTrue(pieces.size() == 2, pieces.size() + " pieces after the split, not 2 (merge-then-kill must not multiply cubes)");
            for (TearCube p : pieces) {
                h.assertTrue(p.getSize() == 1, "a piece is size " + p.getSize());
                h.assertTrue(p.mergeCooldown() > EndOverhaulConfig.pondMergeCooldown(), "a piece can merge back too soon (" + p.mergeCooldown() + ")");
            }
            pieces.forEach(TearCube::discard);
        });
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 100)
    public static void cubesOfAnySizesJoinAndAddUpButNotPastTheCap(GameTestHelper h) {
        floor(h);
        TearCube big = cube(h, new BlockPos(2, 1, 2), 3), tiny = cube(h, new BlockPos(2, 1, 2), 1);
        big.setMergeCooldown(0);
        tiny.setMergeCooldown(0);
        h.assertTrue(CubeMass.joined(EndOverhaulConfig.pondMergeCap(), 1, EndOverhaulConfig.pondMergeCap()) == 0, "cubes join past the cap");
        big.setHealth(4);
        h.assertTrue(tiny.tryMerge(), "a tiny cube and a bigger one that touch didn't join");
        h.assertTrue(tiny.isRemoved() && big.isAlive(), "the smaller one took in the bigger one");
        h.assertTrue(big.getSize() == 4 && big.getHealth() == 5, "3 and 1 made size " + big.getSize() + " with " + big.getHealth() + " health, not 4 with 5");
        big.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 600)
    public static void cubesHopToEachOtherToJoin(GameTestHelper h) {
        floor(h);
        TearCube a = cube(h, new BlockPos(0, 1, 0), 1), b = cube(h, new BlockPos(4, 1, 4), 1);
        for (TearCube c : List.of(a, b)) {
            c.setNoAi(false);
            c.setMergeCooldown(0);
        }
        h.succeedWhen(() -> {
            List<TearCube> cubes = h.getLevel().getEntitiesOfClass(TearCube.class, area(h), TearCube::isAlive);
            h.assertTrue(cubes.size() == 1 && cubes.get(0).getSize() == 2, cubes.size() + " cubes, still apart");
            cubes.get(0).discard();
        });
    }

    /** A pool of {@code size} x {@code size} source blocks at relative y 1 from (1, 1), stone round it. */
    private static void pool(GameTestHelper h, int size, Block liquid) {
        floor(h);
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean in = x >= 1 && x <= size && z >= 1 && z <= size;
                h.setBlock(new BlockPos(x, 1, z), in ? liquid : Blocks.STONE);
            }
    }

    private static TearCube thirsty(GameTestHelper h, BlockPos over, int size) {
        TearCube c = cube(h, over, size);
        c.setNoAi(false);
        c.setDrinkCooldown(0);
        return c;
    }

    @GameTest(template = "empty5", batch = "tearpond")
    public static void aCubeDrinksTearsAndABucketDrawsThemBackOut(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        pool(h, 1, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube c = thirsty(h, at.above(), 1);
        h.assertTrue(c.tryDrink(), "a thirsty cube on a pool didn't drink");
        h.assertBlockPresent(Blocks.AIR, at);
        h.assertTrue(c.getSize() == 2 && c.heldTears() == 1 && !c.looksWatery(), "it is size " + c.getSize() + " and holds " + c.heldTears());
        h.assertTrue(c.getHealth() == c.getMaxHealth(), "a drink left it hurt: " + c.getHealth());
        h.assertFalse(c.tryDrink(), "it drank twice at once");
        // what it holds is saved
        TearCube copy = ModTearPond.TEAR_CUBE.get().create(h.getLevel());
        copy.load(c.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(copy.getSize() == 2 && copy.heldTears() == 1, "a reloaded cube holds " + copy.heldTears());
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        h.assertTrue(c.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "an empty bucket drew nothing out");
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).is(ModDrifters.VOID_TEARS_BUCKET.get()) || p.getInventory().contains(new ItemStack(ModDrifters.VOID_TEARS_BUCKET.get())), "no Bucket of Void Tears");
        h.assertTrue(c.getSize() == 1 && c.heldTears() == 0, "drawn out, it is size " + c.getSize() + " and holds " + c.heldTears());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        h.assertFalse(c.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "a bucket drew out the cube's own tears");
        c.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 200)
    public static void aBurstCubeGivesBackWhatItDrank(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        pool(h, 1, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube c = thirsty(h, at.above(), 1);
        h.assertTrue(c.tryDrink(), "it didn't drink");
        c.setNoAi(true);
        c.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5))); // on open ground: tears must not spill there
        c.kill();
        h.succeedWhen(() -> {
            List<TearCube> pieces = h.getLevel().getEntitiesOfClass(TearCube.class, area(h), TearCube::isAlive);
            if (c.isRemoved()) pieces.forEach(TearCube::kill);
            h.assertTrue(c.isRemoved() && pieces.isEmpty(), pieces.size() + " pieces left");
            h.assertBlockPresent(ModFluids.VOID_TEARS_BLOCK.get(), at);
            h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
        });
    }

    /** A cube with two blocks in it: every piece puts its own block back, wherever it dies, and only the cube's own tears pay. */
    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 200)
    public static void piecesRefillEveryBlockAndDrunkOnesDropNothing(GameTestHelper h) {
        pool(h, 0, Blocks.STONE);
        BlockPos first = new BlockPos(1, 1, 1), second = new BlockPos(3, 1, 3);
        for (BlockPos p : List.of(first, second)) h.setBlock(p, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube c = thirsty(h, first.above(), 1);
        h.assertTrue(c.tryDrink(), "no first drink");
        c.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5)));
        c.setDrinkCooldown(0);
        h.assertTrue(c.tryDrink() && c.getSize() == 3 && c.heldTears() == 2, "no second drink: size " + c.getSize());
        c.setNoAi(true);
        c.kill();
        h.succeedWhen(() -> {
            List<TearCube> pieces = h.getLevel().getEntitiesOfClass(TearCube.class, area(h), TearCube::isAlive);
            if (c.isRemoved()) pieces.forEach(TearCube::kill);
            h.assertTrue(c.isRemoved() && pieces.isEmpty(), pieces.size() + " pieces left");
            h.assertBlockPresent(ModFluids.VOID_TEARS_BLOCK.get(), first);
            h.assertBlockPresent(ModFluids.VOID_TEARS_BLOCK.get(), second);
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, area(h)).size() <= 1, "a cube made of drunk tears dropped something");
        });
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 100)
    public static void piecesOfADungeonCubeDontDrink(GameTestHelper h) {
        pool(h, 1, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube c = thirsty(h, new BlockPos(1, 2, 1), 2);
        c.addTag(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG);
        h.assertFalse(c.wantsToDrink(), "a dungeon's cube drinks");
        c.kill();
        h.succeedWhen(() -> {
            List<TearCube> pieces = h.getLevel().getEntitiesOfClass(TearCube.class, area(h), TearCube::isAlive);
            h.assertTrue(pieces.size() == 2, pieces.size() + " pieces");
            for (TearCube p : pieces) {
                p.setDrinkCooldown(0);
                h.assertFalse(p.wantsToDrink(), "a piece of a dungeon's cube drinks");
            }
            pieces.forEach(TearCube::discard);
        });
    }

    @GameTest(template = "empty5", batch = "tearpond")
    public static void cubesLeaveBroodPoolsAlone(GameTestHelper h) {
        pool(h, 1, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube c = thirsty(h, new BlockPos(1, 2, 1), 2);
        BlockPos pool = h.absolutePos(new BlockPos(1, 1, 1));
        h.assertTrue(c.drinkable(pool), "a plain pool is no drink");
        h.setBlock(new BlockPos(1, 4, 1), io.github.rowena151.endoverhaul.registry.ModUnder.WEEPING_STONE.get());
        h.assertFalse(c.drinkable(pool), "a cube drinks the pool a Weeping Stone drips into");
        c.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tearpond")
    public static void aCubeThatFadesPutsItsDrinkBack(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        pool(h, 1, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube c = thirsty(h, at.above(), 1);
        h.assertTrue(c.tryDrink(), "it didn't drink");
        java.util.function.Consumer<MobDespawnEvent> gone = e -> {
            if (e.getEntity() == c) e.setResult(MobDespawnEvent.Result.ALLOW);
        };
        NeoForge.EVENT_BUS.addListener(gone);
        c.checkDespawn();
        NeoForge.EVENT_BUS.unregister(gone);
        h.assertTrue(c.isRemoved(), "it didn't despawn");
        h.assertBlockPresent(ModFluids.VOID_TEARS_BLOCK.get(), at);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tearpond")
    public static void aCubeFullOfWaterLooksItAndABigPoolClosesOver(GameTestHelper h) {
        pool(h, 1, Blocks.WATER);
        TearCube w = thirsty(h, new BlockPos(1, 2, 1), 1);
        h.assertTrue(w.tryDrink() && w.heldWater() == 1 && w.looksWatery(), "it holds " + w.heldWater() + " water");
        w.discard();
        pool(h, 3, ModFluids.VOID_TEARS_BLOCK.get());
        TearCube t = thirsty(h, new BlockPos(2, 2, 2), 1);
        h.assertTrue(t.tryDrink() && t.heldTears() == 1, "it drank nothing from the big pool");
        h.assertBlockPresent(ModFluids.VOID_TEARS_BLOCK.get(), new BlockPos(2, 1, 2));
        t.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tearpond", timeoutTicks = 200)
    public static void twoTearFrogsInLoveMakeAKeptFrog(GameTestHelper h) {
        floor(h);
        TearFrog a = h.spawn(ModTearPond.TEAR_FROG.get(), new BlockPos(1, 1, 2)), b = h.spawn(ModTearPond.TEAR_FROG.get(), new BlockPos(3, 1, 2));
        h.assertTrue(a.isFood(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHORUS_FRUIT)), "Chorus Fruit doesn't breed Tear Frogs");
        a.setColour(TearFrog.Colour.VIOLET);
        b.setColour(TearFrog.Colour.VIOLET);
        a.getBrain().setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 400); // no hopping out of the box
        b.getBrain().setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 400);
        a.setInLove(null);
        b.setInLove(null);
        h.succeedWhen(() -> {
            List<TearFrog> frogs = h.getLevel().getEntitiesOfClass(TearFrog.class, area(h), f -> f != a && f != b);
            h.assertTrue(frogs.size() == 1, frogs.size() + " new frogs");
            TearFrog child = frogs.get(0);
            h.assertTrue(child.isPersistenceRequired(), "a bred Tear Frog would fade");
            h.assertTrue(child.colour() == TearFrog.Colour.VIOLET, "two violet frogs made a " + child.colour().id() + " one");
            h.assertTrue(h.getLevel().getBlockStates(area(h)).noneMatch(s -> s.is(Blocks.FROGSPAWN)), "frogspawn was laid");
            frogs.forEach(TearFrog::discard);
            a.discard();
            b.discard();
        });
    }

    @GameTest(template = "empty5", batch = "tearpond")
    public static void aVoidTearPoolIsFoundWithARimForFrogs(GameTestHelper h) {
        floor(h);
        // A one-block pool sunk into a stone patch: tears at relative (2, 1, 2), stone round it at y 1.
        for (int x = 1; x <= 3; x++)
            for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 2), ModFluids.VOID_TEARS_BLOCK.get());
        BlockPos pool = h.absolutePos(new BlockPos(2, 1, 2));
        // (The test's barrier ceiling hides the sky, so look down from inside the box rather than from the heightmap.)
        h.assertTrue(pool.equals(TearPondSpawner.poolSurface(h.getLevel(), h.absolutePos(new BlockPos(2, 4, 2)))), "the pool's surface was not found");
        h.assertTrue(TearPondSpawner.poolSurface(h.getLevel(), h.absolutePos(new BlockPos(0, 4, 0))) == null, "dry ground was taken for a pool");
        var rim = TearPondSpawner.rim(h.getLevel(), pool, 1);
        h.assertTrue(!rim.isEmpty(), "the pool has no rim");
        h.assertTrue(rim.stream().allMatch(p -> h.getLevel().getFluidState(p.below()).isEmpty()), "a rim spot stands on the tears");
        h.assertTrue(rim.contains(h.absolutePos(new BlockPos(1, 2, 2))), "the stone beside the pool is not rim");
        // The End is dark and grassless: a natural Tear Frog must still pass its spawn rules on the rim.
        TearFrog f = ModTearPond.TEAR_FROG.get().create(h.getLevel());
        f.moveTo(h.absolutePos(new BlockPos(1, 2, 2)).getCenter());
        h.assertTrue(f.checkSpawnRules(h.getLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL), "a Tear Frog fails its spawn rules on a dark rim");
        f.discard();
        h.succeed();
    }
}
