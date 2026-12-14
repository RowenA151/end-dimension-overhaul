package io.github.rowena151.endoverhaul.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Potion of Ascent's lasting effect: phantom wings and no fall damage while it lasts (see {@link Ascent}). */
public class AscentEffect extends MobEffect {
    public AscentEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9FB4D8);
    }
}
