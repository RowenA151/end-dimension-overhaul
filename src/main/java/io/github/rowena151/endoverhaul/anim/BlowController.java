package io.github.rowena151.endoverhaul.anim;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Plays one-shots on call, and plays one again when it is called again before it is over. GeckoLib lets the first run on
 * and drops the second call, so of two quick blows only the first was seen. One asked for tick after tick (a pose kept up
 * by asking) is still left to run.
 */
public class BlowController<T extends GeoAnimatable> extends AnimationController<T> {
    /** Ticks between two calls that make the second one a new blow. */
    static final int AGAIN = 4;
    private final Map<String, Double> asked = new HashMap<>();

    public BlowController(T owner, String name, int blend, AnimationStateHandler<T> handler) {
        super(owner, name, blend, handler);
    }

    @Override
    public boolean tryTriggerAnimation(String name) {
        RawAnimation clip = triggerableAnimations.get(name);
        double now = animatable instanceof Entity e ? e.tickCount : 0;
        Double last = asked.put(name, now);
        if (clip != null && last != null && now - last > AGAIN && clip == currentRawAnimation && getAnimationState() != State.STOPPED) forceAnimationReset();
        return super.tryTriggerAnimation(name);
    }
}
