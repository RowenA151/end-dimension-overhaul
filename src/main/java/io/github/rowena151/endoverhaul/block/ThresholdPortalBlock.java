package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.EndPortalBlock;

/**
 * The lit opening of a 2×2 End frame. Behaves exactly like the vanilla End portal, which this mod makes positional
 * (see {@code EndPortalBlockMixin}); it shares the vanilla portal's block entity so it renders the same starfield.
 */
public class ThresholdPortalBlock extends EndPortalBlock {
    public static final MapCodec<ThresholdPortalBlock> CODEC = simpleCodec(ThresholdPortalBlock::new);

    public ThresholdPortalBlock(Properties props) {
        super(props);
    }

    @Override
    public MapCodec<EndPortalBlock> codec() {
        @SuppressWarnings("unchecked")
        MapCodec<EndPortalBlock> c = (MapCodec<EndPortalBlock>) (MapCodec<?>) CODEC;
        return c;
    }
}
