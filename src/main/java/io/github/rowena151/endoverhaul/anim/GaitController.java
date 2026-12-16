package io.github.rowena151.endoverhaul.anim;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;

/**
 * A base controller whose play speed may change every frame (a walk matched to ground speed with {@link Anims#gait}).
 * GeckoLib's own controller plays a clip at {@code speed * (time since the clip started)}, so a speed that changes
 * mid-clip makes the clip jump back and forth; this one keeps a {@link ClipClock} instead, so the clip only ever runs
 * faster or slower. {@link #clipTicks()} is how far into its current clip it is, for a handler that steers a clip
 * toward a clock ({@link ClipClock#lockTo}; TheFirst keeps its strides on the server's stretch-phase rhythm).
 */
public class GaitController<T extends GeoAnimatable> extends AnimationController<T> {
    private final ClipClock clock = new ClipClock();

    public GaitController(T animatable, String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(animatable, name, transitionTicks, handler);
    }

    @Override
    protected double adjustTick(double tick) {
        if (shouldResetTick) {
            clock.reset(tick);
            return super.adjustTick(tick);
        }
        return clock.advance(tick, animationSpeedModifier.apply(animatable));
    }

    /** Ticks into the clip (or transition) now playing, at its own speed. */
    public double clipTicks() {
        return clock.ticks();
    }
}
