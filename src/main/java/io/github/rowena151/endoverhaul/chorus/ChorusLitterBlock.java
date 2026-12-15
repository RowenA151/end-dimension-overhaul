package io.github.rowena151.endoverhaul.chorus;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.CarpetBlock;

/**
 * Chorus Litter: a carpet-thin layer of dropped, half-popped chorus fruit and husk. Laid under chorus by world gen and
 * dropped by broken chorus; it burns like a stick, composts like grass and presses into a Chorus Bale.
 */
public class ChorusLitterBlock extends CarpetBlock {
    public static final MapCodec<ChorusLitterBlock> CODEC = simpleCodec(ChorusLitterBlock::new);

    public ChorusLitterBlock(Properties props) {
        super(props);
    }

    @Override
    public MapCodec<? extends CarpetBlock> codec() {
        return CODEC;
    }
}
