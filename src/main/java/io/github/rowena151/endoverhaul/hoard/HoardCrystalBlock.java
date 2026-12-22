package io.github.rowena151.endoverhaul.hoard;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.ShelfHomeConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Hoard Crystal: experience set into crystal in End Stone. Dragons have trailed XP over the islands for ages and some of
 * it sank into the rock; deep in the island cores it set. Mined it drops only XP ({@code hoardCrystalXpMin..Max}, plus
 * {@code hoardCrystalFortuneXp} per Fortune level); Silk Touch keeps the block (its loot table) and, as for every ore,
 * drops no XP. No item, no ingot, no gear tier (Rowen 2026-12-18). Players make one by pouring XP into End Stone
 * ({@link HoardSteeping}). Set touching a placed Drift Crystal or a Lift Pad it is a slow XP battery ({@link #feed}): it
 * feeds {@code shelfHome.batteryXp} a time, {@code shelfHome.batteryCharges} times, then turns back to End Stone.
 */
public class HoardCrystalBlock extends io.github.rowena151.endoverhaul.block.TooltipBlock {
    /** Battery charges already drawn (0: full; world gen and steeping make full ones). Silk Touch keeps it on the item. */
    public static final IntegerProperty DRAWN = IntegerProperty.create("drawn", 0, ShelfHomeConfig.MAX_CHARGES - 1);

    public HoardCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(DRAWN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DRAWN);
    }

    /**
     * Whether a Hoard Crystal at {@code pos} touches something it can feed: a placed Drift Crystal or a Lift Pad (what
     * {@link #feed} pays into). For the Hoard Battery advancement.
     */
    public static boolean touchesConsumer(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.getBlock() instanceof io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock && !s.getValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL)) return true;
            if (s.getBlock() instanceof io.github.rowena151.endoverhaul.lift.LiftPadBlock) return true;
        }
        return false;
    }

    /** Set down (Silk Touch) touching a placed Drift Crystal or a Lift Pad: its placer has wired a battery. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer != null && touchesConsumer(level, pos))
            io.github.rowena151.endoverhaul.ModAdvancements.moment(placer, io.github.rowena151.endoverhaul.advancement.Moment.HOARD_BATTERY);
    }

    /** Charges a Hoard Crystal in this state still holds (of {@code shelfHome.batteryCharges}). */
    public static int chargesLeft(BlockState state) {
        return Math.max(0, ShelfHomeConfig.batteryCharges() - state.getValue(DRAWN));
    }

    /**
     * A slow XP battery: once the store of {@code consumer} (a placed Drift Crystal or a Lift Pad) runs low (under
     * {@code shelfHome.batteryLowXp}) and has room, a Hoard Crystal touching it feeds it that many points and draws one
     * charge; its last charge turns it back to End Stone. So the Hoard keeps its charge while the store has XP. Returns
     * the points fed (0 if none). The first touching crystal found pays.
     */
    public static int feed(ServerLevel level, BlockPos consumer, int stored, int max) {
        int xp = ShelfHomeConfig.batteryXp();
        if (xp <= 0 || stored >= ShelfHomeConfig.batteryLowXp() || max - stored < xp) return 0;
        for (Direction d : Direction.values()) {
            BlockPos p = consumer.relative(d);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof HoardCrystalBlock)) continue;
            int left = chargesLeft(s);
            if (left <= 0) { // spent already (batteryCharges lowered since it was drawn): no more XP
                level.setBlock(p, net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), Block.UPDATE_ALL);
                continue;
            }
            if (left <= 1) level.setBlock(p, net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), Block.UPDATE_ALL);
            else level.setBlock(p, s.setValue(DRAWN, s.getValue(DRAWN) + 1), Block.UPDATE_ALL);
            level.playSound(null, p, ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 0.7F, left <= 1 ? 0.7F : 1.3F);
            // A stream of glyphs from the Hoard Crystal into what it feeds.
            double dx = consumer.getX() - p.getX(), dy = consumer.getY() - p.getY(), dz = consumer.getZ() - p.getZ();
            level.sendParticles(ParticleTypes.ENCHANT, p.getX() + 0.5 + dx * 0.5, p.getY() + 0.5 + dy * 0.5, p.getZ() + 0.5 + dz * 0.5, 12, 0.25, 0.25, 0.25, 0.5);
            return xp;
        }
        return 0;
    }

    /**
     * XP one block gives with {@code fortune} levels of Fortune (before Silk Touch, which NeoForge applies after). Never
     * more than steeping one costs, so no config or Fortune level turns pour-and-mine into an XP farm.
     */
    public static int xpFor(RandomSource random, int fortune) {
        int lo = EndOverhaulConfig.hoardCrystalXpMin(), hi = Math.max(lo, EndOverhaulConfig.hoardCrystalXpMax());
        int xp = lo + random.nextInt(hi - lo + 1) + Math.max(0, fortune) * EndOverhaulConfig.hoardCrystalFortuneXp();
        return Math.min(xp, EndOverhaulConfig.hoardCrystalSteepXp());
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, @Nullable BlockEntity be, @Nullable Entity breaker, ItemStack tool) {
        int fortune = 0;
        if (!tool.isEmpty()) {
            var fortuneHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FORTUNE);
            if (fortuneHolder.isPresent()) fortune = tool.getEnchantmentLevel(fortuneHolder.get());
        }
        // A part-spent battery breaks into its share of the XP.
        int full = xpFor(level.getRandom(), fortune), charges = ShelfHomeConfig.batteryCharges();
        return state.getValue(DRAWN) == 0 ? full : (int) Math.ceil((double) full * chargesLeft(state) / charges);
    }

    /** Now and then a glyph lifts off an open face, like the ones an enchanting table draws in. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        Direction d = Direction.getRandom(random);
        BlockPos side = pos.relative(d);
        if (level.getBlockState(side).isSolidRender(level, side)) return;
        double x = pos.getX() + 0.5 + d.getStepX() * 0.55 + (d.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
        double y = pos.getY() + 0.5 + d.getStepY() * 0.55 + (d.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
        double z = pos.getZ() + 0.5 + d.getStepZ() * 0.55 + (d.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
        level.addParticle(ParticleTypes.ENCHANT, x, y, z, d.getStepX() * 0.4, 0.3 + d.getStepY() * 0.4, d.getStepZ() * 0.4);
    }
}
