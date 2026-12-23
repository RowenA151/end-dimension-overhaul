package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.entity.PartBoxes;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A body part knows where its level keeps its box ({@link PartBoxes}). */
@Mixin(value = PartEntity.class, remap = false)
public abstract class PartEntityBoxMixin implements PartBoxes.Kept {
    @Unique private PartBoxes.Body endoverhaul$body;
    @Unique private int endoverhaul$slot;

    @Override
    public PartBoxes.Body endoverhaul$body() {
        return endoverhaul$body;
    }

    @Override
    public int endoverhaul$slot() {
        return endoverhaul$slot;
    }

    @Override
    public void endoverhaul$keptIn(PartBoxes.Body body, int slot) {
        endoverhaul$body = body;
        endoverhaul$slot = slot;
    }
}
