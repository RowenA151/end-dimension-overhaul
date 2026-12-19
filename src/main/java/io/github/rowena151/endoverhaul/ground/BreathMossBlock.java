package io.github.rowena151.endoverhaul.ground;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Breath Moss (Rowen, 2026-12-16): the glowing moss of a living domain's floor, now a full block like vanilla's moss.
 * It is the only ground Breathblooms and Grove Sprouts take root in. Bone meal spreads it over the soils around (End
 * Stone and the Grove's soils, tag {@code endoverhaul:breath_moss_replaceable}), now and then with a carpet or a
 * sprout on top, and it creeps onto them by itself on random ticks; both go faster with living Domain Coral nearby.
 */
public class BreathMossBlock extends TooltipBlock implements BonemealableBlock {
    public BreathMossBlock(Properties properties) {
        super(properties);
    }

    /** Whether living Domain Coral grows within {@code mossCoralRange} of {@code pos}. */
    public static boolean coralNear(LevelReader level, BlockPos pos) {
        int r = EndOverhaulConfig.mossCoralRange();
        if (r <= 0) return false;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            BlockState s = level.getBlockState(q);
            if (s.is(ModCoral.DOMAIN_CORAL.get()) || s.is(ModCoral.DOMAIN_CORAL_BLOCK.get()) || s.is(ModCoral.DOMAIN_CORAL_FAN.get())
                    || s.is(ModCoral.DOMAIN_CORAL_WALL_FAN.get())) return true;
        }
        return false;
    }

    /** Turns soil at {@code q} to moss if it is open to the air; true when it did. */
    public static boolean spreadTo(Level level, BlockPos q) {
        if (!level.getBlockState(q).is(ModGround.BREATH_MOSS_REPLACEABLE) || !level.getBlockState(q.above()).isAir()) return false;
        level.setBlockAndUpdate(q, ModBloom.BREATH_MOSS.get().defaultBlockState());
        return true;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true; // it creeps, and in a Breath Fen it greys and blooms with the live life (docs/20)
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (io.github.rowena151.endoverhaul.fen.FenMoss.tick(level, pos, random)) return; // greyed in a dead Breath Fen
        double chance = EndOverhaulConfig.mossSpreadChance();
        if (random.nextDouble() >= chance * EndOverhaulConfig.mossCoralBoost()) return; // the most it could be
        if (random.nextDouble() * EndOverhaulConfig.mossCoralBoost() >= 1 && !coralNear(level, pos)) return; // no coral: the plain chance
        BlockPos q = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
        // On its own it creeps only where living dragons give life (V1-A: as often as the life there, so it slows toward a
        // domain's edge and dies back over the days after a kill, not all at once); bone meal spreads it anywhere.
        if (random.nextDouble() >= io.github.rowena151.endoverhaul.domain.Domains.life(level, q.getX() + 0.5, q.getZ() + 0.5)) return;
        spreadTo(level, q);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int r = EndOverhaulConfig.mossBonemealRadius();
        int tries = EndOverhaulConfig.mossBonemealTries() * (coralNear(level, pos) ? 2 : 1);
        BlockState carpet = ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(), sprout = ModBloom.GROVE_SPROUT.get().defaultBlockState();
        for (int i = 0; i < tries; i++) {
            BlockPos q = pos.offset(random.nextInt(2 * r + 1) - r, random.nextInt(3) - 1, random.nextInt(2 * r + 1) - r);
            if (!spreadTo(level, q) && !(level.getBlockState(q).is(this) && level.getBlockState(q.above()).isAir())) continue;
            double roll = random.nextDouble();
            if (roll < EndOverhaulConfig.mossSproutChance()) level.setBlockAndUpdate(q.above(), sprout);
            else if (roll < EndOverhaulConfig.mossSproutChance() + EndOverhaulConfig.mossCarpetChance()) level.setBlockAndUpdate(q.above(), carpet);
        }
    }

    @Override
    public BonemealableBlock.Type getType() {
        return BonemealableBlock.Type.NEIGHBOR_SPREADER;
    }


    /** A Grove Sprout grown with bone meal becomes chorus where it stood, so chorus of every type roots in Breath Moss. */
    @Override
    public net.neoforged.neoforge.common.util.TriState canSustainPlant(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos soil,
            net.minecraft.core.Direction facing, BlockState plant) {
        if (facing == net.minecraft.core.Direction.UP && GroveSoilBlock.chorus(plant)) return net.neoforged.neoforge.common.util.TriState.TRUE;
        return super.canSustainPlant(state, level, soil, facing, plant);
    }
}
