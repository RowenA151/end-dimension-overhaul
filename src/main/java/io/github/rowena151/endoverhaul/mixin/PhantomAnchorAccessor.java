package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Phantom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The spot a phantom circles, so a Wyrm Shadow with nobody to hunt can circle the Wyrm that cast it. */
@Mixin(Phantom.class)
public interface PhantomAnchorAccessor {
    @Accessor("anchorPoint")
    void endoverhaul$anchor(BlockPos at);

    @Accessor("anchorPoint")
    BlockPos endoverhaul$anchor();
}
