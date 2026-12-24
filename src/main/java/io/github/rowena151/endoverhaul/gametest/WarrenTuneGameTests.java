package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.Tune;
import io.github.rowena151.endoverhaul.dungeon.WarrenTune;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.under.AmethystHush;
import io.github.rowena151.endoverhaul.under.CrystalBars;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Chime Warren's bars, and the tune that opens its walled-up store (Rowen 2026-12-24). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WarrenTuneGameTests {
    private WarrenTuneGameTests() {}

    private static final int[] TUNE = {2, 4, 1, 2, 3};

    /** A walled-up store in the open: its vault, the doorway, the bars and the chimes, whichever way it faces. */
    private static CrackedVaultBlockEntity store(GameTestHelper h, Direction out) {
        var level = h.getLevel();
        BlockPos vault = h.absolutePos(new BlockPos(13, 2, 13));
        level.setBlockAndUpdate(vault, ModEnchanting.CRACKED_VAULT.get().defaultBlockState().setValue(CrackedVaultBlock.FACING, out));
        CrackedVaultBlockEntity v = (CrackedVaultBlockEntity) level.getBlockEntity(vault);
        WarrenTune t = new WarrenTune(TUNE, false);
        for (BlockPos p : WarrenTune.wall(vault, out)) level.setBlockAndUpdate(p, ModEndStone.END_COBBLESTONE.get().defaultBlockState());
        for (int k = 1; k <= Tune.BARS; k++) {
            BlockPos foot = WarrenTune.bar(vault, out, k);
            for (int y = 0; y < k; y++) level.setBlockAndUpdate(foot.above(y), Blocks.AMETHYST_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(foot.above(k), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
        for (int i = 0; i < TUNE.length; i++) {
            BlockPos c = t.chime(vault, out, i);
            for (int y = TUNE[i] - 1; y >= 1; y--) level.setBlockAndUpdate(c.above(y), Blocks.CHAIN.defaultBlockState());
            level.setBlockAndUpdate(c, Blocks.AMETHYST_BLOCK.defaultBlockState());
        }
        v.setTune(t);
        return v;
    }

    private static void play(GameTestHelper h, CrackedVaultBlockEntity v, Direction out, int k) {
        AmethystHush.ring(h.getLevel(), WarrenTune.bar(v.getBlockPos(), out, k).above(k - 1));
    }

    @GameTest(template = "empty27", timeoutTicks = 400)
    public static void theTuneBringsTheWallDown(GameTestHelper h) {
        Direction out = Direction.WEST;
        CrackedVaultBlockEntity v = store(h, out);
        var p = TestPlayers.survivor(h, new Vec3(12.5, 2, 13.5));
        v.open(h.getLevel(), p, out);
        h.assertTrue(!v.hasOpenedFor(p.getUUID()), "it opened without its tune");
        // the first two notes, a wrong one, and then all of it
        int[] all = {TUNE[0], TUNE[1], TUNE[1] - 1, TUNE[0], TUNE[1], TUNE[2], TUNE[3], TUNE[4]};
        for (int i = 0; i < all.length; i++) {
            int n = i;
            h.runAfterDelay(5 + 6L * i, () -> {
                play(h, v, out, all[n]);
                h.assertValueEqual(v.tune().heard(), n < 2 ? n + 1 : Math.max(0, n - 2), "notes heard after " + (n + 1));
            });
        }
        h.runAfterDelay(5 + 6L * all.length, () -> {
            h.assertTrue(v.tune() != null && v.tune().played(), "the tune was not heard");
            h.assertTrue(h.getLevel().getBlockState(WarrenTune.wall(v.getBlockPos(), out).get(0)).is(ModEndStone.END_COBBLESTONE.get()), "the wall fell before the tune had sounded");
        });
        h.runAfterDelay(5 + 6L * all.length + DungeonConfig.tuneBeat() * (Tune.NOTES + 3L) + 30, () -> {
            for (BlockPos q : WarrenTune.wall(v.getBlockPos(), out)) h.assertTrue(h.getLevel().getBlockState(q).isAir(), "the doorway still has " + h.getLevel().getBlockState(q));
            h.assertTrue(v.tune() == null, "the vault still waits");
            v.open(h.getLevel(), p, out);
            h.assertTrue(v.hasOpenedFor(p.getUUID()) && !h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(v.getBlockPos()).inflate(3)).isEmpty(), "it gave nothing");
            h.succeed();
        });
    }

    /** What a player sets into the doorway stays, a tune half played is forgotten in time, and a store saved while its wall falls goes on when it is loaded. */
    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void aPlayedTuneOutlastsAReload(GameTestHelper h) {
        Direction out = Direction.SOUTH;
        CrackedVaultBlockEntity v = store(h, out);
        BlockPos chest = WarrenTune.wall(v.getBlockPos(), out).get(4);
        h.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        play(h, v, out, TUNE[0]);
        h.assertValueEqual(v.tune().heard(), 1, "notes heard");
        h.runAfterDelay(DungeonConfig.tunePause() + 5L, () -> {
            h.assertValueEqual(v.tune().heard(), 0, "notes remembered after a long pause");
            v.setTune(new WarrenTune(TUNE, true));
            var tag = v.saveWithoutMetadata(h.getLevel().registryAccess());
            v.setTune(null);
            v.loadWithComponents(tag, h.getLevel().registryAccess());
            h.assertTrue(v.tune() != null && v.tune().played(), "it forgot that it was played");
        });
        h.runAfterDelay(DungeonConfig.tunePause() + DungeonConfig.tuneBeat() * (Tune.NOTES + 3L) + 40, () -> {
            h.assertTrue(v.tune() == null, "the wall never came down");
            for (BlockPos q : WarrenTune.wall(v.getBlockPos(), out)) h.assertTrue(q.equals(chest) ? h.getLevel().getBlockState(q).is(Blocks.CHEST) : h.getLevel().getBlockState(q).isAir(), "the doorway has " + h.getLevel().getBlockState(q));
            h.succeed();
        });
    }

    /** Touching a chime sounds the tune and plays nothing; amethyst anywhere rings by its length, and never goes silent. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void barsAndChimesRingByTheirLength(GameTestHelper h) {
        Direction out = Direction.NORTH;
        CrackedVaultBlockEntity v = store(h, out);
        for (int i = 0; i < TUNE.length; i++) AmethystHush.ring(h.getLevel(), v.tune().chime(v.getBlockPos(), out, i));
        h.assertValueEqual(v.tune().heard(), 0, "notes heard from the chimes themselves");
        // a held button rings a bar again and again: one note, not a wrong one after it; and a bar without its cluster still plays
        play(h, v, out, TUNE[0]);
        h.getLevel().setBlockAndUpdate(WarrenTune.bar(v.getBlockPos(), out, TUNE[1]).above(TUNE[1]), Blocks.AIR.defaultBlockState());
        for (int t = 4; t <= 12; t += 4) h.runAfterDelay(t, () -> play(h, v, out, TUNE[0]));
        h.runAfterDelay(13, () -> {
            h.assertValueEqual(v.tune().heard(), 1, "notes heard with the first bar held");
            play(h, v, out, TUNE[1]);
            h.assertValueEqual(v.tune().heard(), 2, "notes heard with a bare bar");
            h.succeed();
        });
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at, Blocks.AMETHYST_BLOCK);
        h.assertTrue(CrystalBars.at(h.getLevel(), h.absolutePos(at)) == null, "a bare block is a bar");
        for (int n = 1; n <= Tune.LONGEST; n++) {
            h.setBlock(at.above(n - 1), Blocks.AMETHYST_BLOCK);
            h.setBlock(at.above(n), Blocks.AMETHYST_CLUSTER);
            for (int y = 0; y <= n; y++) {
                CrystalBars.Bar b = CrystalBars.at(h.getLevel(), h.absolutePos(at.above(y)));
                h.assertTrue(b != null && b.length() == n && b.foot().equals(h.absolutePos(at)), "a bar of " + n + " touched at " + y + " is " + b);
            }
        }
        BlockPos hung = new BlockPos(6, 3, 3);
        h.setBlock(hung, Blocks.AMETHYST_BLOCK);
        for (int n = 1; n < Tune.LONGEST; n++) {
            h.setBlock(hung.above(n), Blocks.CHAIN);
            CrystalBars.Bar b = CrystalBars.at(h.getLevel(), h.absolutePos(hung));
            h.assertTrue(b != null && b.length() == n + 1, "a chime on " + n + " chains is " + b);
        }
    }
}
