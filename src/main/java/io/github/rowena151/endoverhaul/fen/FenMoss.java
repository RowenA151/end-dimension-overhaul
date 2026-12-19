package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * What Breath Moss does in a Breath Fen on its random ticks (docs/20), besides creeping: where the fen is dead it greys
 * to Ashen Moss; where it is alive it now and then grows a Breathbloom bud. Only in the Fen biome, so the Grove's moss
 * keeps its own rules.
 */
public final class FenMoss {
    private FenMoss() {}

    /** Breath Moss's random tick in a fen; true when the moss greyed (it is no longer moss). */
    public static boolean tick(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!FenLife.inFen(level, pos)) return false;
        return settle(level, pos, FenLife.life(level, pos), random);
    }

    /** One random tick's work at {@code life} for Breath Moss known to lie in a fen. Public for game tests. */
    public static boolean settle(ServerLevel level, BlockPos pos, double life, RandomSource random) {
        BreathFen.Look look = BreathFen.look(life, FenConfig.deadLife(), FenConfig.aliveLife());
        if (look == BreathFen.Look.DEAD) {
            if (random.nextDouble() >= FenConfig.greyChance()) return false;
            level.setBlockAndUpdate(pos, ModFen.ASHEN_MOSS.get().defaultBlockState()); // a bloom or carpet on it drops off
            return true;
        }
        if (look == BreathFen.Look.ALIVE && random.nextDouble() < FenConfig.bloomGrowChance() * life) {
            BlockPos up = pos.above();
            if (!level.getBlockState(up).isAir() || bloomNear(level, up, FenConfig.bloomSpacing())) return false;
            var bud = ModBloom.BREATHBLOOM.get().defaultBlockState();
            if (bud.canSurvive(level, up)) level.setBlockAndUpdate(up, bud);
        }
        return false;
    }

    private static boolean bloomNear(ServerLevel level, BlockPos at, int r) {
        if (r <= 0) return false;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r)))
            if (level.getBlockState(q).is(ModBloom.BREATHBLOOM.get())) return true;
        return false;
    }
}
