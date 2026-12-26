package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.MothFlights;
import io.github.rowena151.endoverhaul.under.MothRoostBlock;
import io.github.rowena151.endoverhaul.under.RoostLife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Lantern Hollow's Moth Roost (plan Dec 21): light by moths, going home with dust, hatching, shearing and Silk Touch. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LanternHollowGameTests {
    private LanternHollowGameTests() {}

    private static final BlockPos ROOST = new BlockPos(2, 4, 2);

    private static BlockState roost(int moths, int dust) {
        return ModUnder.MOTH_ROOST.get().defaultBlockState().setValue(MothRoostBlock.MOTHS, moths).setValue(MothRoostBlock.DUST, dust);
    }

    @GameTest(template = "empty5")
    public static void aFullRoostIsLightFourteen(GameTestHelper h) {
        h.assertTrue(MothRoostBlock.light(roost(0, 0)) == 5, "an empty roost is not light 5");
        h.assertTrue(MothRoostBlock.light(roost(3, 0)) == 14, "a full roost is not light 14");
        h.assertTrue(roost(3, 0).getLightEmission() == 14, "the block's light does not follow its moths");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aMothGoesInWithItsDust(GameTestHelper h) {
        h.setBlock(ROOST, roost(1, 4));
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        MothFlights.giveDust(m);
        h.assertTrue(MothRoostBlock.enter(h.getLevel(), h.absolutePos(ROOST), m), "the moth did not go in");
        h.assertFalse(m.isAlive(), "the moth is still out");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 2, "no moth counted in");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.DUST) == 5, "its dust was not added");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aFullRoostTakesNoMore(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 0));
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        h.assertFalse(MothRoostBlock.enter(h.getLevel(), h.absolutePos(ROOST), m), "a full roost took a fourth moth");
        h.assertTrue(m.isAlive(), "the moth was lost");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRoostWithTwoMothsAndAFlowerHatches(GameTestHelper h) {
        h.setBlock(ROOST, roost(2, 0));
        h.setBlock(new BlockPos(1, 1, 1), Blocks.END_STONE);
        h.setBlock(new BlockPos(1, 2, 1), Blocks.CHORUS_FLOWER);
        h.assertTrue(MothRoostBlock.hatch(h.getLevel(), h.absolutePos(ROOST)), "no hatching");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 3, "the hatchling is not inside");
        h.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        h.setBlock(ROOST, roost(2, 0));
        h.assertFalse(MothRoostBlock.hatch(h.getLevel(), h.absolutePos(ROOST)), "a roost with no flower near hatched");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRoostLetsItsMothsOut(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 2));
        int n = MothRoostBlock.release(h.getLevel(), h.absolutePos(ROOST), false);
        h.assertTrue(n == 3, "let out " + n);
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 0, "the roost still counts moths");
        var out = h.getLevel().getEntitiesOfClass(ChorusMoth.class, new AABB(h.absolutePos(ROOST)).inflate(3));
        h.assertTrue(out.size() == 3, out.size() + " moths out");
        h.assertTrue(h.absolutePos(ROOST).equals(MothFlights.home(out.get(0))), "a moth forgot its roost");
        h.succeed();
    }

    /** With wood under it they leave by a side; let out into it they would choke. Walled in, they stay. */
    @GameTest(template = "empty5")
    public static void noMothIsLetOutIntoABlock(GameTestHelper h) {
        BlockPos abs = h.absolutePos(ROOST);
        for (var d : net.minecraft.core.Direction.values()) if (d != net.minecraft.core.Direction.EAST) h.setBlock(ROOST.relative(d), Blocks.END_STONE);
        for (boolean scatter : new boolean[] {false, true}) {
            h.setBlock(ROOST, roost(3, 0));
            int n = scatter ? MothRoostBlock.scatter(h.getLevel(), abs).size() : MothRoostBlock.release(h.getLevel(), abs, false);
            var out = h.getLevel().getEntitiesOfClass(ChorusMoth.class, new AABB(abs).inflate(3));
            h.assertTrue(n == 3 && out.size() == 3, "let out " + n + ", there are " + out.size());
            for (ChorusMoth m : out) h.assertTrue(h.getLevel().noCollision(m), "a moth was let out into a block at " + m.position());
            out.forEach(ChorusMoth::discard);
        }
        h.setBlock(ROOST.east(), Blocks.END_STONE);
        h.setBlock(ROOST, roost(3, 0));
        h.assertTrue(MothRoostBlock.release(h.getLevel(), abs, false) == 0 && MothRoostBlock.scatter(h.getLevel(), abs).isEmpty(), "moths left a walled-in roost");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 3, "a walled-in roost lost its moths");
        for (var d : net.minecraft.core.Direction.values()) h.setBlock(ROOST.relative(d), Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEmptiedRoostFillsAgainUpToItsShare(GameTestHelper h) {
        h.setBlock(ROOST, roost(0, 0));
        BlockPos abs = h.absolutePos(ROOST);
        h.assertFalse(RoostLife.restock(h.getLevel(), abs, 0), "a roost that should be empty got a moth");
        for (int i = 0; i < 3; i++) h.assertTrue(RoostLife.restock(h.getLevel(), abs, 3), "no moth " + (i + 1) + " came back");
        h.assertFalse(RoostLife.restock(h.getLevel(), abs, 3), "a full roost got a fourth moth");
        MothRoostBlock.release(h.getLevel(), abs, false);
        h.assertFalse(RoostLife.restock(h.getLevel(), abs, 3), "moths that are only out were made up for");
        for (ChorusMoth m : h.getLevel().getEntitiesOfClass(ChorusMoth.class, new AABB(abs).inflate(3))) m.discard();
        h.assertTrue(RoostLife.restock(h.getLevel(), abs, 3), "lost moths were not made up for");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRoostLetsAFewMothsOutForCompany(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 0));
        BlockPos abs = h.absolutePos(ROOST);
        AABB room = new AABB(abs).inflate(4);
        h.assertTrue(RoostLife.company(h.getLevel(), abs, room, 2) != null, "no first moth came out");
        h.assertTrue(RoostLife.company(h.getLevel(), abs, room, 2) != null, "no second moth came out");
        h.assertTrue(RoostLife.company(h.getLevel(), abs, room, 2) == null, "a third came out over the most");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 1, "the moths out are still counted in");
        h.succeed();
    }

    /** By day a moth goes home from above its roost too (moths used to press on the lantern's top for good). */
    @GameTest(template = "empty5", timeoutTicks = 500)
    public static void aMothOverItsRoostGoesIn(GameTestHelper h) {
        h.getLevel().setDayTime(6000);
        h.setBlock(ROOST, roost(0, 0));
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 5.1, 2.5));
        MothFlights.setHome(m, h.absolutePos(ROOST));
        h.succeedWhen(() -> h.assertTrue(!m.isAlive() && h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 1, "the moth is still out"));
    }

    /** Come to an emptied roost at night, or in a quiet hollow: moths still turn up in the dome, up to the quiet number. */
    @GameTest(template = "empty5")
    public static void anEmptyDomeGetsMothsWhileSomeoneIsNear(GameTestHelper h) {
        BlockPos abs = h.absolutePos(ROOST);
        AABB room = new AABB(abs).inflate(4);
        for (boolean night : new boolean[] {true, false}) {
            h.setBlock(ROOST, roost(0, 0));
            if (night) for (int i = 0; i < 200; i++) RoostLife.keep(h.getLevel(), abs, room, false, false, true);
            h.assertTrue(h.getLevel().getEntitiesOfClass(ChorusMoth.class, room).isEmpty(), "moths came with nobody near");
            for (int i = 0; i < 400; i++) RoostLife.keep(h.getLevel(), abs, room, false, true, night);
            var out = h.getLevel().getEntitiesOfClass(ChorusMoth.class, room);
            int most = io.github.rowena151.endoverhaul.config.UnderConfig.mothsOutQuiet();
            h.assertTrue(!out.isEmpty() && out.size() <= most, out.size() + " moths out " + (night ? "at night" : "by day"));
            if (night) h.assertTrue(out.size() == most, "only " + out.size() + " moths out at night");
            out.forEach(ChorusMoth::discard);
        }
        h.succeed();
    }

    /** Under a roof a moth flutters about over the floor, instead of pressing up under the ceiling toward the surface. */
    @GameTest(template = "empty5", timeoutTicks = 1600)
    public static void aMothUnderARoofFluttersLow(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 0; y <= 24; y++)
                    h.setBlock(new BlockPos(x, y, z), y == 0 || y == 24 || x == 0 || x == 4 || z == 0 || z == 4 ? Blocks.GLASS : Blocks.AIR); // air too: a test this small has a barrier ceiling at 5, a false floor
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 20, 2.5));
        // Its flight is random, so how soon it comes down varies: pressed against the ceiling, it never would.
        h.succeedWhen(() -> {
            double y = h.relativeVec(m.position()).y;
            h.assertTrue(m.isAlive() && y > 0.9 && y < 16, "the moth is at height " + y);
            for (int x = 0; x < 5; x++)
                for (int z = 0; z < 5; z++)
                    for (int yy = 0; yy <= 24; yy++) h.setBlock(new BlockPos(x, yy, z), Blocks.AIR);
            m.discard();
        });
    }

    /** A rod it can see but not fly to, behind a wall, does not keep it pressed against that wall. */
    @GameTest(template = "empty5", timeoutTicks = 500)
    public static void aMothDoesNotPressAgainstAWallForAPerch(GameTestHelper h) {
        for (int x = 0; x < 4; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 0; y <= 24; y++)
                    h.setBlock(new BlockPos(x, y, z), y == 0 || y == 24 || x == 0 || x == 3 || z == 0 || z == 4 ? Blocks.GLASS : Blocks.AIR); // air too: a test this small has a barrier ceiling at 5, a false floor
        for (int y = 12; y <= 22; y += 5) h.setBlock(new BlockPos(4, y, 2), Blocks.END_ROD);
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2, 20, 2.5));
        int[] high = {0};
        h.onEachTick(() -> {
            if (h.getTick() > 250 && h.relativeVec(m.position()).y > 15) high[0]++;
        });
        h.runAfterDelay(400, () -> {
            h.assertTrue(m.isAlive() && high[0] == 0, "it hung by the rods behind the glass for " + high[0] + " ticks");
            for (int x = 0; x < 5; x++)
                for (int z = 0; z < 5; z++)
                    for (int y = 0; y <= 24; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            m.discard();
            h.succeed();
        });
    }

    /** From below and beside it a moth takes a flower and really gets onto it; from right under it, or with a wall between, not. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aMothReachesAFlowerFromBelowItsTop(GameTestHelper h) {
        BlockPos stem = new BlockPos(2, 2, 2), flower = stem.above();
        h.setBlock(new BlockPos(2, 1, 2), Blocks.END_STONE);
        h.setBlock(stem, Blocks.END_STONE);
        h.setBlock(flower, Blocks.CHORUS_FLOWER);
        Vec3[] from = {new Vec3(0.5, 2.6, 2.5), new Vec3(4.5, 2.6, 2.5), new Vec3(2.5, 2.6, 0.5), new Vec3(4.4, 2.8, 4.4)};
        Vec3 top = h.absoluteVec(new Vec3(2.5, 4.02, 2.5));
        java.util.List<ChorusMoth> moths = new java.util.ArrayList<>();
        for (Vec3 v : from) {
            ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), v);
            m.goalSelector.removeAllGoals(g -> true); // only the steering a settling moth does, below
            m.setPersistenceRequired();
            h.assertTrue(h.absolutePos(flower).equals(m.perchInReach()), "from " + v + " it takes " + m.perchInReach());
            moths.add(m);
        }
        ChorusMoth under = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 1.2, 0.8));
        h.setBlock(stem, Blocks.AIR);
        under.setPos(h.absoluteVec(new Vec3(2.5, 2.1, 2.5)));
        h.assertFalse(under.reaches(h.absolutePos(flower)), "it means to fly up through the flower");
        h.setBlock(stem, Blocks.END_STONE);
        under.discard();
        h.onEachTick(() -> moths.removeIf(m -> {
            m.getMoveControl().setWantedPosition(top.x, top.y, top.z, 1.0);
            if (m.position().distanceToSqr(top) >= 0.3) return false;
            m.discard();
            return true;
        }));
        h.succeedWhen(() -> h.assertTrue(moths.isEmpty(), moths.size() + " moths did not get onto the flower"));
    }

    /** The nearest rod is behind a wall: it takes the next one, not none. */
    @GameTest(template = "empty5")
    public static void aMothTakesTheNearestRodItCanFlyTo(GameTestHelper h) {
        for (int y = 0; y < 5; y++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(3, y, z), Blocks.GLASS);
        h.setBlock(new BlockPos(4, 2, 2), Blocks.END_ROD);
        BlockPos open = new BlockPos(0, 1, 0);
        h.setBlock(open, Blocks.END_ROD);
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        h.assertFalse(m.reaches(h.absolutePos(new BlockPos(4, 2, 2))), "it means to fly through the glass");
        h.assertTrue(h.absolutePos(open).equals(m.perchInReach()), "it takes " + m.perchInReach());
        m.discard();
        h.succeed();
    }

    private static void shear(GameTestHelper h) {
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        BlockPos abs = h.absolutePos(ROOST);
        h.getBlockState(ROOST).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.DOWN, abs, false));
    }

    @GameTest(template = "empty5")
    public static void shearingACalmRoostGivesDust(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 5));
        h.setBlock(new BlockPos(2, 2, 2), Blocks.END_ROD);
        shear(h);
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.DUST) == 0, "the dust was not taken");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 3, "the moths left a calm roost");
        int dust = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(ROOST)).inflate(4)))
            if (e.getItem().is(ModPrey.MOTH_DUST.get())) dust += e.getItem().getCount();
        h.assertTrue(dust == 3, "sheared " + dust + " Moth Dust");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void shearingAnUncalmRoostScattersTheMoths(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 5));
        shear(h);
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.DUST) == 0, "the dust is still there");
        h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 0, "the moths did not scatter");
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(ROOST)).inflate(4)))
            h.assertFalse(e.getItem().is(ModPrey.MOTH_DUST.get()), "an uncalm roost gave dust");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void silkTouchKeepsTheMothsInside(GameTestHelper h) {
        h.setBlock(ROOST, roost(2, 3));
        ItemStack pick = new ItemStack(Items.DIAMOND_AXE);
        pick.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        var drops = Block.getDrops(h.getBlockState(ROOST), h.getLevel(), h.absolutePos(ROOST), null, null, pick);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModUnder.MOTH_ROOST_ITEM.get()), "silk touch dropped " + drops);
        var bs = drops.get(0).get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        h.assertTrue(bs != null && "2".equals(bs.properties().get("moths")), "the item lost its moths: " + bs);
        h.assertTrue(Block.getDrops(h.getBlockState(ROOST), h.getLevel(), h.absolutePos(ROOST), null, null, new ItemStack(Items.DIAMOND_AXE)).isEmpty(),
                "a roost broken without Silk Touch dropped something");
        h.succeed();
    }

    /** A campfire under it calms it as a light does, and keeps its moths in at night. */
    @GameTest(template = "empty5")
    public static void aCampfiresSmokeCalmsARoost(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 5));
        BlockPos abs = h.absolutePos(ROOST);
        h.assertFalse(MothRoostBlock.calm(h.getLevel(), abs), "a roost over nothing is calm");
        // out of the light's reach (3), within the smoke's (5)
        BlockPos fire = ROOST.below(4);
        BlockState under = h.getLevel().getBlockState(h.absolutePos(fire));
        h.getLevel().setBlockAndUpdate(h.absolutePos(fire), Blocks.CAMPFIRE.defaultBlockState());
        boolean calm = MothRoostBlock.calm(h.getLevel(), abs);
        h.getLevel().setBlockAndUpdate(h.absolutePos(fire), under);
        h.assertTrue(calm, "smoke does not calm it");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void fireDrivesTheMothsOutOfARoostAndNoneGoBackIn(GameTestHelper h) {
        h.setBlock(ROOST, roost(3, 2));
        BlockPos abs = h.absolutePos(ROOST);
        h.setBlock(ROOST.east(), Blocks.FIRE);
        h.assertTrue(h.getBlockState(ROOST).is(ModUnder.MOTH_ROOST.get()) && h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS) == 0, "the moths stayed in the fire");
        var out = h.getLevel().getEntitiesOfClass(ChorusMoth.class, new AABB(abs).inflate(3));
        h.assertTrue(out.size() == 3, out.size() + " moths came out");
        h.assertFalse(MothRoostBlock.enter(h.getLevel(), abs, out.get(0)), "a moth went into a burning roost");
        out.forEach(net.minecraft.world.entity.Entity::discard);
        h.setBlock(ROOST.east(), Blocks.AIR);
        h.assertTrue(((net.minecraft.world.level.block.FireBlock) Blocks.FIRE).canCatchFire(h.getLevel(), abs, Direction.UP), "a roost does not burn");
        h.succeed();
    }

    /**
     * Hung beside a fire that already burns: the moths come out a tick later, not lost with the paper. A player stands by:
     * with only another test's player in the world, far off, the moths would despawn in the tick they come out.
     */
    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void aRoostHungByAFireLetsItsMothsOut(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
        h.setBlock(ROOST.east().below(), Blocks.NETHERRACK);
        h.setBlock(ROOST.east(), Blocks.FIRE);
        BlockPos abs = h.absolutePos(ROOST);
        h.setBlock(ROOST, roost(2, 0));
        h.runAfterDelay(3, () -> {
            var out = h.getLevel().getEntitiesOfClass(ChorusMoth.class, new AABB(abs).inflate(6), m -> abs.equals(MothFlights.home(m)));
            int in = h.getBlockState(ROOST).getValue(MothRoostBlock.MOTHS);
            h.setBlock(ROOST.east(), Blocks.AIR);
            out.forEach(net.minecraft.world.entity.Entity::discard);
            h.getLevel().getServer().getPlayerList().remove(p);
            h.assertTrue(in == 0, in + " moths stayed in");
            h.assertTrue(out.size() == 2, out.size() + " moths came out");
            h.succeed();
        });
    }

    /** A dispenser's shears take a calm roost's dust, and a comparator reads how full it is. */
    @GameTest(template = "empty5")
    public static void aDispenserShearsARoost(GameTestHelper h) {
        BlockPos disp = ROOST.east();
        h.setBlock(ROOST, roost(1, 5));
        h.setBlock(ROOST.below(), Blocks.END_ROD);
        h.assertTrue(h.getBlockState(ROOST).getAnalogOutputSignal(h.getLevel(), h.absolutePos(ROOST)) == 5, "a comparator does not read the dust");
        h.setBlock(disp, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, Direction.WEST));
        var be = (net.minecraft.world.level.block.entity.DispenserBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(disp));
        be.setItem(0, new ItemStack(Items.SHEARS));
        h.setBlock(disp.above(), Blocks.REDSTONE_BLOCK);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(ROOST).getValue(MothRoostBlock.DUST) == 0, "the dispenser did not shear it");
            h.assertTrue(be.getItem(0).getDamageValue() == 1, "the shears did not wear");
        });
    }
}
