package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives a block another sound type after it is made ({@link io.github.rowena151.endoverhaul.registry.BlockSounds}). */
@Mixin(BlockBehaviour.class)
public interface BlockSoundAccessor {
    @Mutable
    @Final
    @Accessor("soundType")
    void endoverhaul$setSoundType(SoundType type);
}
