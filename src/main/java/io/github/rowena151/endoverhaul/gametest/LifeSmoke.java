package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.life.ChunkLife;
import io.github.rowena151.endoverhaul.life.LifeCatchup;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModLife;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The smoke test's life catch-up check, on real End terrain: the nearest alive Breath Fen (generated green) is loaded;
 * its domain is set slain long enough ago that its life has faded; catch-up (the real one, swept and checked through
 * the domain's life key, run tick by tick here with every pace at once) greys the fen in place; the dragon set back
 * alive greens it again. Logs the catch-up's worst tick over the whole smoke run so far.
 */
final class LifeSmoke {
    private LifeSmoke() {}

    private static int[] count(ServerLevel end, int[] at) {
        int[] n = new int[2];
        for (int x = at[0] - 20; x <= at[0] + 20; x++)
            for (int z = at[1] - 20; z <= at[1] + 20; z++) {
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                for (int y = top; y > top - 3; y--) {
                    var s = end.getBlockState(new BlockPos(x, y, z));
                    if (s.is(ModBloom.BREATH_MOSS.get())) n[0]++;
                    else if (s.is(ModFen.ASHEN_MOSS.get())) n[1]++;
                    else continue;
                    break;
                }
            }
        return n;
    }

    private static boolean settled(ServerLevel end, int[] at) {
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) {
                ChunkPos c = new ChunkPos((at[0] >> 4) + i, (at[1] >> 4) + j);
                if (LifeCatchup.catchingUp(end, c) || LifeCatchup.checkPending(end, c)) return false;
            }
        return true;
    }

    /** Runs catch-up ticks until the fen's chunks settle with {@code done}; the ticks it took. */
    private static int run(ServerLevel end, int[] at, java.util.function.BooleanSupplier done, String what) {
        for (int t = 1; t <= 20000; t++) {
            LifeCatchup.tick(end);
            if (t > 2 && settled(end, at) && done.getAsBoolean()) return t;
        }
        throw new AssertionError("the fen at " + at[0] + "," + at[1] + " did not " + what + " within 20000 catch-up ticks: " + java.util.Arrays.toString(count(end, at)));
    }

    static void check(ServerLevel end, ClusterLattice l) {
        long[] before = LifeCatchup.stats(end);
        EndOverhaul.LOGGER.info("SMOKE life catch-up so far: {} End chunks watched, {} changed, {} checks, worst tick {} us",
                before[2], before[8], before[9], before[4] / 1000);
        int[] at = FenSmoke.spot(l, 80000, true);
        if (at == null) {
            EndOverhaul.LOGGER.info("SMOKE life catch-up: no alive fen within 80000, skipped");
            return;
        }
        // The fen's chunks and a ring round them: catch-up works a chunk only once its neighbours are loaded.
        for (int i = -3; i <= 3; i++)
            for (int j = -3; j <= 3; j++) end.getChunk((at[0] >> 4) + i, (at[1] >> 4) + j, ChunkStatus.FULL, true);
        Domain d = Domains.at(end, at[0] + 0.5, at[1] + 0.5);
        if (d == null) throw new AssertionError("the alive fen at " + at[0] + "," + at[1] + " lies in no domain");
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        long now = end.getGameTime();
        DomainRegistry.Entry was = reg.touch(d, now);
        int[] green = count(end, at);
        if (green[0] == 0) throw new AssertionError("the alive fen at " + at[0] + "," + at[1] + " has no Breath Moss to start with");
        LifeCatchup.setPaceScale(0);
        try {
            reg.setState(d, DomainState.SLAIN, now - 2 * EndOverhaulConfig.lifeFadeTicks() - 1);
            double life = Domains.life(end, at[0] + 0.5, at[1] + 0.5);
            if (life >= FenConfig.deadLife()) {
                EndOverhaul.LOGGER.info("SMOKE life catch-up: the fen at {} {} keeps life {} from other dragons with its own slain, skipped", at[0], at[1], life);
                return;
            }
            int t1 = run(end, at, () -> count(end, at)[0] == 0, "grey");
            int[] grey = count(end, at);
            ChunkLife data = end.getChunkAt(new BlockPos(at[0], 64, at[1])).getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
            if (data == null || data.catchingUp()) throw new AssertionError("the fen's chunk records no settled life: " + data);
            reg.restore(d.key(), was);
            int t2 = run(end, at, () -> count(end, at)[1] == 0, "green again");
            int[] back = count(end, at);
            long[] s = LifeCatchup.stats(end);
            EndOverhaul.LOGGER.info("SMOKE life catch-up: fen at {} {} in domain {}: {} Breath Moss tops alive; slain: {} Ashen Moss, {} green, in {} ticks; returned: {} Breath Moss, {} grey, in {} ticks; {} End chunks watched, {} blocks changed in all",
                    at[0], at[1], d, green[0], grey[1], grey[0], t1, back[0], back[1], t2, s[2], s[8]);
            EndOverhaul.LOGGER.info("SMOKE life catch-up timing: {} ticks worked, {} over twice the {} us budget; worst tick {} us ({} us of CPU), worst check {} us, worst column {} us, worst event drain {} us",
                    s[10], s[11], io.github.rowena151.endoverhaul.config.LifeCatchupConfig.budgetMicros(), s[4] / 1000, s[16] / 1000, s[12] / 1000, s[13] / 1000, s[14] / 1000);
            if (back[0] == 0) throw new AssertionError("the fen did not green again");
        } finally {
            reg.restore(d.key(), was);
            LifeCatchup.setPaceScale(1);
        }
    }
}
