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

    /**
     * Every clip name the code has built a RawAnimation for (filled as classes load and controllers register), so a
     * game test can check each one is in its animation file (AnimationClipsGameTests).
     */
    public static final java.util.Set<String> NAMED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static String name(String model, String anim) {
        String n = "animation." + model + "." + anim;
        NAMED.add(n);
        return n;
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

    /** A creature's idle clips: the main one first, then its variations (T13a); {@link #pick} chooses one on a timer. */
    public static final class Idles {
        private final RawAnimation[] clips;

        private Idles(RawAnimation[] clips) {
            this.clips = clips;
        }

        /** The idle {@code e} plays now (client side; the same on every client, see {@link IdleCycle}). */
        public RawAnimation pick(net.minecraft.world.entity.Entity e) {
            return clips[IdleCycle.pick(e.level().getGameTime(), e.getUUID().hashCode(), clips.length,
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.animIdleSlotTicks(),
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.animIdleMainShare())];
        }

        public int size() {
            return clips.length;
        }

        public java.util.List<RawAnimation> clips() {
            return java.util.List.of(clips);
        }
    }

    /** Looping idles: {@code main} and its variations. */
    public static Idles idles(String model, String main, String... variations) {
        RawAnimation[] c = new RawAnimation[variations.length + 1];
        c[0] = loop(model, main);
        for (int i = 0; i < variations.length; i++) c[i + 1] = loop(model, variations[i]);
        return new Idles(c);
    }

    /** A controller that plays nothing until one of {@code anims} is triggered, then plays it once over the base pose. */
    public static <T extends GeoAnimatable> AnimationController<T> actions(T owner, String model, String... anims) {
        AnimationController<T> c = new AnimationController<>(owner, ACTION, 3, state -> PlayState.STOP);
        for (String a : anims) c.triggerableAnim(a, once(model, a));
        return c;
    }
}
