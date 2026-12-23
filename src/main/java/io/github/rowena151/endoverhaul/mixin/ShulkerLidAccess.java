package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A Shulker's lid (endfolk/ShulkerKin). */
@Mixin(Shulker.class)
public interface ShulkerLidAccess {
    /** Opens it so far (0 shut, 100 wide), with its sound and armour. */
    @Invoker("setRawPeekAmount")
    void endoverhaul$lid(int percent);

    @Invoker("getRawPeekAmount")
    int endoverhaul$lidWanted();

    /** How far open it is now, 0..1: it follows what is wanted at a twentieth a tick. */
    @Accessor("currentPeekAmount")
    float endoverhaul$lidNow();

    @Accessor("currentPeekAmount")
    void endoverhaul$lidNow(float open);
}
