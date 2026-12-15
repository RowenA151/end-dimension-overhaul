package io.github.rowena151.endoverhaul.anim;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/** Shorthand for the GeckoLib creature models: animation names are {@code animation.<model>.<name>}. Common code. */
public final class Anims {
    private Anims() {}

    /** The controller that one-shot actions are triggered on (server side, synced by GeckoLib). */
    public static final String ACTION = "action";

    public static String name(String model, String anim) {
        return "animation." + model + "." + anim;
    }

    public static RawAnimation loop(String model, String anim) {
        return RawAnimation.begin().thenLoop(name(model, anim));
    }

    public static RawAnimation once(String model, String anim) {
        return RawAnimation.begin().thenPlay(name(model, anim));
    }

    public static RawAnimation hold(String model, String anim) {
        return RawAnimation.begin().thenPlayAndHold(name(model, anim));
    }

    /** A base pose by name: "death" plays once and holds its last frame, anything else loops. */
    public static RawAnimation loopOrHold(String model, String anim) {
        return "death".equals(anim) ? hold(model, anim) : loop(model, anim);
    }

    /** A controller that plays nothing until one of {@code anims} is triggered, then plays it once over the base pose. */
    public static <T extends GeoAnimatable> AnimationController<T> actions(T owner, String model, String... anims) {
        AnimationController<T> c = new AnimationController<>(owner, ACTION, 3, state -> PlayState.STOP);
        for (String a : anims) c.triggerableAnim(a, once(model, a));
        return c;
    }
}
