package io.github.rowena151.endoverhaul.city;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What an End City is built of in each state (docs/10): a Domain City's pillars are amethyst and its glass purple. Everything that sets a
 * block of a city asks this last thing before it does (the templates in {@link CityDecayProcessor}, the dressing in {@link CityTops#set},
 * {@link CityLiftPiece} and the undercroft's {@code set}), so whoever dresses a city names the plain purpur and need not think of it.
 */
public final class CityStone {
    private CityStone() {}

    /** {@code s} as a city in {@code state} has it. */
    public static BlockState of(CityState state, BlockState s) {
        if (state != CityState.DOMAIN) return s;
        if (s.is(Blocks.PURPUR_PILLAR)) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        if (s.is(Blocks.MAGENTA_STAINED_GLASS)) return Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        if (s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)) return Blocks.PURPLE_STAINED_GLASS_PANE.withPropertiesOf(s);
        return s;
    }
}
