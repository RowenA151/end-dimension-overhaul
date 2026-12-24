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

    /**
     * Breath Moss's random tick in a fen; true when the moss greyed (it is no longer moss). Breath Moss ticks everywhere
     * (Groves, bone-mealed floors), so the dice come first: most ticks end there with no biome or life lookup at all, and
     * the biome check reads the chunk's own quart biome (no fuzzy zoom).
     */
    public static boolean tick(ServerLevel level, BlockPos pos, RandomSource random) {
        double roll = random.nextDouble();
        if (roll >= Math.max(FenConfig.greyChance(), FenConfig.bloomGrowChance())) return false;
        if (roll < FenConfig.greyChance() && io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) return false;
        if (!FenLife.inFen(level, pos)) {
            // Outside a fen (life catch-up, mossGreysEverywhere): in the End it only greys where the life is dead.
            if (level.dimension() != net.minecraft.world.level.Level.END || !io.github.rowena151.endoverhaul.config.LifeCatchupConfig.mossGreysEverywhere()
                    || roll >= FenConfig.greyChance()) return false;
            if (BreathFen.look(FenLife.life(level, pos), FenConfig.deadLife(), FenConfig.aliveLife()) != BreathFen.Look.DEAD) return false;
            return settle(level, pos, 0, roll);
        }
        return settle(level, pos, FenLife.life(level, pos), roll);
    }

    /** One random tick's work at {@code life} for Breath Moss known to lie in a fen. Public for game tests. */
    public static boolean settle(ServerLevel level, BlockPos pos, double life, RandomSource random) {
        return settle(level, pos, life, random.nextDouble());
    }

    private static boolean settle(ServerLevel level, BlockPos pos, double life, double roll) {
        BreathFen.Look look = BreathFen.look(life, FenConfig.deadLife(), FenConfig.aliveLife());
        if (look == BreathFen.Look.DEAD) {
            if (roll >= FenConfig.greyChance()) return false;
            // A dead fen's floor is bare: a bud drops, a carpet goes with the moss.
            if (level.getBlockState(pos.above()).is(ModBloom.BREATHBLOOM.get())) level.destroyBlock(pos.above(), true);
            if (level.getBlockState(pos.above()).is(io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_CARPET.get()))
                level.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
            level.setBlockAndUpdate(pos, ModFen.ASHEN_MOSS.get().defaultBlockState());
            return true;
        }
        if (look == BreathFen.Look.ALIVE && roll < FenConfig.bloomGrowChance() * life) {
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
            if (level.getBlockState(q).is(ModBloom.BREATHBLOOM.get()) || level.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModBrewer.CULTURE_BLOOM.get())) return true;
        return false;
    }
}
