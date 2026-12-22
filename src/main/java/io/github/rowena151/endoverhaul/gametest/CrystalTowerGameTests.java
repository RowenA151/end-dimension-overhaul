package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.structure.EyriePillarPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Change plan Dec 21 (dragon track, PR 2): the crystal pillars are small climbable towers. Each kind is built for real
 * (the world-gen piece, chunk by chunk) and walked: its crystal on bedrock at the top with no fire, and a way up.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CrystalTowerGameTests {
    private CrystalTowerGameTests() {}

    private static final int HEIGHT = 22, RADIUS = 2;

    /** Builds a tower of {@code kind} on the template floor (its face toward a perch off to -x, so the ladder is on -x). */
    private static BlockPos build(GameTestHelper h, CrystalTowers.Kind kind) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(13, 1, 13));
        var piece = new EyriePillarPiece(o, level.getSeed(), 0, new DragonArena.Pillar(40, 0, RADIUS, HEIGHT, false), 0, 0, kind);
        BoundingBox box = piece.getBoundingBox();
        // the game test's own barrier ceiling runs through a tower this tall
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-9, 0, -4), o.offset(9, HEIGHT + 4, 4)))
            if (level.getBlockState(p).is(Blocks.BARRIER)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                var clip = new BoundingBox(cx << 4, level.getMinBuildHeight(), cz << 4, (cx << 4) + 15, level.getMaxBuildHeight(), (cz << 4) + 15);
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), clip, new ChunkPos(cx, cz), o);
            }
        return o;
    }

    private static void cleanUp(GameTestHelper h, BlockPos o) {
        AABB round = new AABB(o).inflate(8, 32, 8).move(0, 16, 0);
        h.getLevel().getEntitiesOfClass(EndCrystal.class, round).forEach(net.minecraft.world.entity.Entity::discard);
        h.getLevel().getEntitiesOfClass(Shulker.class, round).forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static void crownedWithoutFire(GameTestHelper h, BlockPos o) {
        BlockPos top = o.above(HEIGHT);
        h.assertTrue(h.getLevel().getBlockState(top).is(Blocks.BEDROCK), "no bedrock seat on the top");
        h.assertFalse(h.getLevel().getBlockState(top.above()).is(Blocks.FIRE), "fire on the top beside the climbers");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(EndCrystal.class, new AABB(top.above()).inflate(0.5)).isEmpty(), "no crystal on the top");
    }

    /** The Chorus Ladder on side {@code dx} (one block out from the shaft, one to its side) runs unbroken from {@code from} up to {@code to}. */
    private static void ladder(GameTestHelper h, BlockPos o, int dx, int from, int to) {
        for (int y = from; y <= to; y++)
            h.assertTrue(h.getLevel().getBlockState(o.offset(dx * (RADIUS + 1), y, dx)).is(ModChorusWood.CHORUS_LADDER.get()), "no ladder at height " + y + " on side " + dx);
    }

    /**
     * The lift on side {@code dx}: a crystal at {@code foot} pointing up whose beam holds a rider from the ground to within
     * a coast of {@code feet}, and leaves anyone standing on the landing (or balcony) beside it alone.
     */
    private static void lift(GameTestHelper h, BlockPos o, int dx, int foot, int feet) {
        ServerLevel level = h.getLevel();
        BlockPos crystal = o.offset(dx * (RADIUS + CrystalTowers.LIFT_OUT), foot, 0);
        var s = level.getBlockState(crystal);
        h.assertTrue(s.is(ModGravity.UPFALL_CLUSTER.get()) && s.getValue(UpfallClusterBlock.FACING) == Direction.UP
                && s.getValue(UpfallClusterBlock.SPAN) > 0, "no crystal beam at height " + foot + " on side " + dx + ": " + s);
        h.assertTrue(level.getBlockState(crystal.below()).is(ModGravity.UPFALL_CRYSTAL.get()), "the crystal does not stand on its base");
        Vec3 c = Vec3.atBottomCenterOf(crystal);
        for (int y = foot; y <= feet - 3; y++) {
            h.assertTrue(Upfall.holds(level, crystal, s, c.add(dx * 1.0, y - foot, 0)), "the beam does not hold a rider at height " + y);
            for (int k = -2; k <= 2; k++) {
                BlockPos p = crystal.offset(k, y - foot + 1, 0);
                h.assertTrue(level.getBlockState(p).isAir(), "the beam is blocked by " + level.getBlockState(p) + " at " + p.subtract(o));
            }
        }
        for (int k = 1; k <= CrystalTowers.LANDING_OUT; k++) {
            Vec3 on = Vec3.atBottomCenterOf(o.offset(dx * (RADIUS + k), feet, 0));
            h.assertFalse(Upfall.holds(level, crystal, s, on), "the beam reaches onto the landing " + k + " out");
            h.assertTrue(level.getBlockState(BlockPos.containing(on).below()).is(ModGround.POLISHED_VOID_SLATE.get()), "no landing " + k + " out at " + feet);
            h.assertTrue(level.getBlockState(BlockPos.containing(on)).isAir(),
                    "the way in from the landing is blocked by " + level.getBlockState(BlockPos.containing(on)) + " at " + BlockPos.containing(on).subtract(o));
        }
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aCagedLadderSpireIsClimbedToItsCagedCrystal(GameTestHelper h) {
        BlockPos o = build(h, CrystalTowers.Kind.CAGED_LADDER);
        try {
            crownedWithoutFire(h, o);
            ladder(h, o, -1, 4, HEIGHT - 1);
            lift(h, o, -1, 1, HEIGHT);
            var level = h.getLevel();
            BlockPos top = o.above(HEIGHT);
            h.assertTrue(level.getBlockState(top.offset(2, 1, 0)).is(Blocks.IRON_BARS), "the crystal is not caged on the far side");
            h.assertTrue(level.getBlockState(top.offset(0, 3, 0)).is(ModTearPond.TEAL_FROGLIGHT.get()), "the cage has no lamp in its roof");
            h.assertTrue(level.getBlockState(top.offset(-2, 0, 0)).isAir() && level.getBlockState(top.offset(-2, 1, 0)).isAir(),
                    "no doorway into the cage over the ladder");
        } finally {
            cleanUp(h, o);
        }
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aRuinedPillarHasASpiralStairToAnOpenLedge(GameTestHelper h) {
        BlockPos o = build(h, CrystalTowers.Kind.RUINED_STAIR);
        try {
            crownedWithoutFire(h, o);
            var level = h.getLevel();
            BlockPos top = o.above(HEIGHT);
            for (BlockPos p : BlockPos.betweenClosed(top.offset(-2, 0, -2), top.offset(2, 3, 2)))
                h.assertFalse(level.getBlockState(p).is(Blocks.IRON_BARS), "a ruined pillar's crystal is caged");
            int steps = 0, highest = Integer.MIN_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-RADIUS - 1, 0, -RADIUS - 1), o.offset(RADIUS + 1, HEIGHT, RADIUS + 1)))
                if (level.getBlockState(p).is(Blocks.END_STONE_BRICK_STAIRS)) {
                    steps++;
                    highest = Math.max(highest, p.getY() - o.getY());
                }
            h.assertTrue(highest == HEIGHT - 1, "the stair ends at " + highest + ", not beside the ledge at " + (HEIGHT - 1));
            h.assertTrue(steps >= HEIGHT - 6, "only " + steps + " steps");
            h.assertTrue(level.getBlockState(o.offset(-RADIUS - CrystalTowers.LIFT_OUT, 1, 0)).is(ModGravity.UPFALL_CLUSTER.get()), "no gravity crystal at its foot");
        } finally {
            cleanUp(h, o);
        }
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aWatchtowerHasAGuardedBalconyAndTwoLadders(GameTestHelper h) {
        BlockPos o = build(h, CrystalTowers.Kind.WATCHTOWER);
        try {
            crownedWithoutFire(h, o);
            var level = h.getLevel();
            int mid = Math.max(6, (4 + HEIGHT) / 2);
            ladder(h, o, -1, 4, mid);
            ladder(h, o, 1, mid + 1, HEIGHT - 1);
            lift(h, o, -1, 1, mid + 1);
            lift(h, o, 1, mid + 1, HEIGHT);
            int pale = 0; // round the whole rim: the casing is worn away on some sides
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-RADIUS, 4, -RADIUS), o.offset(RADIUS, HEIGHT - 6, RADIUS))) {
                var s = level.getBlockState(p);
                if (!s.is(Blocks.END_STONE_BRICKS) && !s.is(ModEndStone.CRACKED_END_STONE_BRICKS.get()) && !s.is(ModEndStone.CHISELED_END_STONE_BRICKS.get())) continue;
                int y = p.getY() - o.getY();
                h.assertFalse(y > 14 && Math.abs(y - mid) < 5, "a pale course right by the balcony, at " + y);
                pale++;
            }
            h.assertTrue(pale > 0, "the shaft is bare obsidian from foot to collar");
            h.assertTrue(level.getBlockState(o.offset(0, mid, RADIUS + 1)).is(ModGround.POLISHED_VOID_SLATE.get()),
                    "no balcony walkway at height " + mid);
            int guards = level.getEntitiesOfClass(Shulker.class, new AABB(o.above(mid + 1)).inflate(RADIUS + 2, 1, RADIUS + 2)).size();
            h.assertTrue(guards == io.github.rowena151.endoverhaul.config.CrystalTowerConfig.watchtowerGuards(), guards + " balcony guards");
            BlockPos top = o.above(HEIGHT);
            h.assertTrue(level.getBlockState(top.offset(2, 0, 0)).isAir(), "no doorway over the upper ladder");
            h.assertTrue(level.getBlockState(top.offset(-2, 1, 0)).is(Blocks.IRON_BARS), "the cage is open toward the lower ladder");
        } finally {
            cleanUp(h, o);
        }
        h.succeed();
    }

    /** A tower's crystal, broken up close, blows softer than vanilla's and leaves the tower whole. */
    // alone: a crystal broken by a player provokes every dragon for 192 blocks round, those of other tests too
    @GameTest(template = "empty27", batch = "tower_crystal", timeoutTicks = 60)
    public static void aTowerCrystalBlowsSofterAndSparesTheTower(GameTestHelper h) {
        BlockPos o = build(h, CrystalTowers.Kind.CAGED_LADDER);
        var level = h.getLevel();
        BlockPos top = o.above(HEIGHT);
        var crystals = level.getEntitiesOfClass(EndCrystal.class, new AABB(top.above()).inflate(0.5));
        h.assertFalse(crystals.isEmpty(), "no crystal");
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(top.getX() - 1.5, top.getY(), top.getZ() + 0.5);
        p.getAbilities().invulnerable = false;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setHealth(20.0F);
        crystals.get(0).hurt(level.damageSources().playerAttack(p), 1.0F);
        h.assertTrue(level.getBlockState(top.offset(2, 1, 0)).is(Blocks.IRON_BARS), "the blast broke the cage");
        h.assertTrue(level.getBlockState(top.offset(-RADIUS - 1, -1, -1)).is(ModChorusWood.CHORUS_LADDER.get()), "the blast broke the ladder");
        h.assertTrue(p.isAlive(), "a tower crystal killed the climber who broke it from 2 blocks");
        p.discard();
        cleanUp(h, o);
        h.succeed();
    }
}
