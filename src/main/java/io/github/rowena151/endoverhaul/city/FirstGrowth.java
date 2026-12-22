package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import javax.annotation.Nullable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * First architecture growing over a Decaying City's purpur (docs/10, ecosystem v2 "First wells"): a people with no
 * potions who live on XP build low, in carved End Stone and obsidian with crying obsidian accents, and leave sculk veins
 * where they walk. It takes over whole 4-block patches, not scattered blocks, and braces them with an upright post
 * every fourth column: chiselled End Stone Brick, here and there obsidian (loose obsidian blocks read as holes in the wall, 2026-12-22). Every roll comes from the world seed and
 * the position ({@link CityState#roll}), so overlapping chunks and the runtime decay agree. No level access: thread safe.
 */
public final class FirstGrowth {
    private FirstGrowth() {}

    /** Whether the 4x4x4 patch holding this block has been grown over, at {@code chance} of patches. */
    public static boolean patch(long seed, int x, int y, int z, double chance) {
        return chance > 0 && CityState.roll(seed, x >> 2, y >> 2, z >> 2, 7) < chance;
    }

    /**
     * What the First built in place of {@code s} (purpur blocks, pillars, crumbled purpur, stairs and slabs), or null
     * to leave it: posts every fourth column along
     * a wall whichever way it runs (chiselled brick, or obsidian with crying obsidian in it), otherwise End Stone Bricks in the same shape.
     */
    @Nullable
    public static BlockState over(BlockState s, long seed, int x, int y, int z, double obsidian, double crying) {
        if (s.is(Blocks.PURPUR_STAIRS) || s.is(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_STAIRS.get())) return Blocks.END_STONE_BRICK_STAIRS.withPropertiesOf(s);
        if (s.is(Blocks.PURPUR_SLAB) || s.is(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_SLAB.get())) return Blocks.END_STONE_BRICK_SLAB.withPropertiesOf(s);
        if (!s.is(Blocks.PURPUR_BLOCK) && !s.is(Blocks.PURPUR_PILLAR) && !s.is(Blocks.AMETHYST_BLOCK)
                && !s.is(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR.get())
                && !s.is(io.github.rowena151.endoverhaul.registry.ModCities.CRUMBLED_PURPUR_PILLAR.get())) return null;
        double share = obsidian + crying;
        if (Math.floorMod(x + z, 4) != 0) return Blocks.END_STONE_BRICKS.defaultBlockState();
        if (share <= 0 || CityState.roll(seed, x, y >> 2, z, 10) >= share * 4) return ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState();
        return CityState.roll(seed, x, y, z, 8) < crying / share ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();
    }

    /** Whether a block is First stonework (it holds sculk veins and rubble like a floor). */
    public static boolean stone(BlockState s) {
        return s.is(Blocks.END_STONE_BRICKS) || s.is(ModEndStone.CHISELED_END_STONE_BRICKS.get()) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN);
    }

    /** A sculk vein lying on the floor below, where the First walked; at {@code chance} of open spots. */
    @Nullable
    public static BlockState vein(long seed, int x, int y, int z, double chance) {
        if (CityState.roll(seed, x, y, z, 9) >= chance) return null;
        return Blocks.SCULK_VEIN.defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(net.minecraft.core.Direction.DOWN), true);
    }
}
