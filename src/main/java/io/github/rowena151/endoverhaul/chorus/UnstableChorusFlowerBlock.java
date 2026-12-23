package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Unstable Chorus's flower (Claude's proposal, accepted): it grows erratically (some ticks nothing, some ticks two
 * steps at once) and now and then a tip blinks one block sideways round the stem that holds it, always to a spot
 * where the whole plant stays valid. Ripe or growing, its tips keep blinking.
 */
public class UnstableChorusFlowerBlock extends ChorusFlowerBlock {
    public UnstableChorusFlowerBlock(Block plant, Properties p) {
        super(plant, p);
        registerDefaultState(defaultBlockState().setValue(ChargedChorus.CHARGED, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(ChargedChorus.CHARGED);
    }

    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, RandomSource r) {
        ChargedChorus.sparks(state, level, pos, r);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (r.nextDouble() < EndOverhaulConfig.unstableBlinkChance() && blink(level, pos, r)) return;
        if (state.getValue(AGE) >= DEAD_AGE || r.nextDouble() >= EndOverhaulConfig.unstableGrowChance()) return;
        super.randomTick(state, level, pos, r);
        // Erratic: now and then a second step at once.
        if (r.nextDouble() < EndOverhaulConfig.unstableSurgeChance()) {
            BlockState now = level.getBlockState(pos);
            if (now.is(this) && now.getValue(AGE) < DEAD_AGE) super.randomTick(now, level, pos, r);
        }
    }

    /** Moth Dust: one plain chorus growth step now (no blink, no chance roll, no surge). */
    public void dustStep(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (state.getValue(AGE) < DEAD_AGE) super.randomTick(state, level, pos, r);
    }

    private static boolean chorus(BlockState s) {
        return io.github.rowena151.endoverhaul.crawler.Tending.isChorus(s); // plain too: a plant Crawlers are part way through turning
    }

    /** Every chorus block within one block of {@code a} or {@code b} can still stand. */
    private static boolean allStand(ServerLevel level, BlockPos... around) {
        for (BlockPos c : around)
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
                BlockState s = level.getBlockState(q);
                if (chorus(s) && !s.canSurvive(level, q)) return false;
            }
        return true;
    }

    /**
     * Blinks the flower at {@code pos} to another free spot beside (or on top of) the stem that holds it. Tries each
     * spot with no neighbour updates, keeps the first that leaves every block around valid, and undoes the rest.
     * Returns whether it moved. Public for tests.
     */
    public static boolean blink(ServerLevel level, BlockPos pos, RandomSource r) {
        BlockState flower = level.getBlockState(pos);
        if (!flower.is(ModChorus.UNSTABLE_CHORUS_FLOWER.get())) return false;
        Block plant = ModChorus.UNSTABLE_CHORUS_PLANT.get();
        BlockPos stem = null;
        if (level.getBlockState(pos.below()).is(plant)) stem = pos.below();
        else for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(pos.relative(d)).is(plant)) stem = pos.relative(d);
        if (stem == null) return false; // rooted straight in the ground: nothing to blink round
        List<BlockPos> spots = new ArrayList<>();
        spots.add(stem.above());
        for (Direction d : Direction.Plane.HORIZONTAL) spots.add(stem.relative(d));
        spots.remove(pos);
        net.minecraft.Util.shuffle(spots, r);
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos to : spots) {
            if (!level.isEmptyBlock(to) || !level.isEmptyBlock(to.above()) || !level.isLoaded(to)) continue;
            level.setBlock(pos, air, quiet);
            level.setBlock(to, flower, quiet);
            if (allStand(level, pos, to, stem)) {
                // Settle the shapes round both spots now the move is known to be good.
                level.setBlock(stem, UnstableChorusPlantBlock.connections(level, stem, level.getBlockState(stem)), Block.UPDATE_ALL);
                level.setBlock(to, flower, Block.UPDATE_ALL);
                level.blockUpdated(pos, air.getBlock());
                level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.25, 0.25, 0.25, 0.4);
                level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.05);
                level.playSound(null, to, ModSounds.VOID_SLIP.get(), SoundSource.BLOCKS, 0.35F, 1.4F);
                return true;
            }
            level.setBlock(to, air, quiet);
            level.setBlock(pos, flower, quiet);
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.unstable_chorus_flower").withStyle(ChatFormatting.GRAY));
    }
}
