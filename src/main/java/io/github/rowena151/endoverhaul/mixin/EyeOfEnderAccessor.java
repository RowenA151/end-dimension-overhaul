package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.projectile.EyeOfEnder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A Drifting Ender Eye never shatters, and tests read where an eye is headed. */
@Mixin(EyeOfEnder.class)
public interface EyeOfEnderAccessor {
    @Accessor("surviveAfterDeath")
    void endoverhaul$setSurvive(boolean survive);

    @Accessor("surviveAfterDeath")
    boolean endoverhaul$survives();

    @Accessor("tx")
    double endoverhaul$tx();

    @Accessor("tz")
    double endoverhaul$tz();
}
