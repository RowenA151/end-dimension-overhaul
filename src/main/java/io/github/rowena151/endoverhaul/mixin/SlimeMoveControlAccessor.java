package io.github.rowena151.endoverhaul.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * A slime's jump countdown (it counts down on the ground while the slime means to move, and the slime hops at 0), so a
 * Tear Cube can crouch just before each hop instead of guessing when it comes.
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Slime$SlimeMoveControl")
public interface SlimeMoveControlAccessor {
    @Accessor("jumpDelay")
    int endoverhaul$jumpDelay();

    /** Which way it hops next; {@code aggressive} hops follow each other three times as fast (a Tear Cube off to join another). */
    @Invoker("setDirection")
    void endoverhaul$setDirection(float yRot, boolean aggressive);
}
