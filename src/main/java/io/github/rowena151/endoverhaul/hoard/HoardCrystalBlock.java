package io.github.rowena151.endoverhaul.hoard;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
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
 * ({@link HoardSteeping}).
 */
public class HoardCrystalBlock extends io.github.rowena151.endoverhaul.block.TooltipBlock {
    public HoardCrystalBlock(Properties props) {
        super(props);
    }

    /** XP one block gives with {@code fortune} levels of Fortune (before Silk Touch, which NeoForge applies after). */
    public static int xpFor(RandomSource random, int fortune) {
        int lo = EndOverhaulConfig.hoardCrystalXpMin(), hi = Math.max(lo, EndOverhaulConfig.hoardCrystalXpMax());
        return lo + random.nextInt(hi - lo + 1) + Math.max(0, fortune) * EndOverhaulConfig.hoardCrystalFortuneXp();
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, @Nullable BlockEntity be, @Nullable Entity breaker, ItemStack tool) {
        int fortune = 0;
        if (!tool.isEmpty()) {
            var fortuneHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FORTUNE);
            if (fortuneHolder.isPresent()) fortune = tool.getEnchantmentLevel(fortuneHolder.get());
        }
        return xpFor(level.getRandom(), fortune);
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
