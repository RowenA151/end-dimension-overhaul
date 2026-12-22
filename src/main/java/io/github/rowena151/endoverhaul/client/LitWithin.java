package io.github.rowena151.endoverhaul.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/** Creatures light up from inside (soft ones all through, a Wyrm in its jaws) as they gather themselves for a blow, and go dark again after it. Render thread only. */
final class LitWithin {
    /** Ticks it takes to light up; it goes dark twice as fast. */
    private static final float RISE = 10;
    /** Per creature: how lit it is (0 to 1), and the age it was at then. */
    private static final Map<Entity, float[]> LIT = new WeakHashMap<>();

    private LitWithin() {}

    /** {@code light} for {@code e} now: up to full while it plays {@code clip}. */
    static <T extends Entity & GeoAnimatable> int light(T e, String clip, float partial, int light) {
        float k = lit(e, clip, partial);
        if (k == 0) return light;
        return LightTexture.pack(Math.round(Mth.lerp(k, LightTexture.block(light), 15)), Math.round(Mth.lerp(k, LightTexture.sky(light), 15)));
    }

    /** How lit {@code e} is now, 0 to 1: it rises, flickering, while it plays {@code clip}. */
    static <T extends Entity & GeoAnimatable> float lit(T e, String clip, float partial) {
        return lit(e, plays(e, clip), partial);
    }

    /** How lit {@code e} is now, 0 to 1: it rises, flickering, while {@code on}. */
    static float lit(Entity e, boolean on, float partial) {
        float[] was = LIT.get(e);
        if (!on && was == null) return 0;
        float age = e.tickCount + partial;
        if (was == null) LIT.put(e, was = new float[] {0, age});
        float past = Mth.clamp(age - was[1], 0, RISE);
        was[0] = Mth.clamp(was[0] + (on ? past / RISE : -past * 2 / RISE), 0, 1);
        was[1] = age;
        if (!on && was[0] == 0) LIT.remove(e);
        return was[0] * (0.85F + 0.15F * Mth.sin(age * 1.9F));
    }

    private static <T extends Entity & GeoAnimatable> boolean plays(T e, String clip) {
        for (AnimationController<?> c : e.getAnimatableInstanceCache().getManagerForId(e.getId()).getAnimationControllers().values()) {
            RawAnimation a = c.isPlayingTriggeredAnimation() ? c.getCurrentRawAnimation() : null;
            if (a != null && !a.getAnimationStages().isEmpty() && a.getAnimationStages().getFirst().animationName().endsWith(clip)) return true;
        }
        return false;
    }
}
