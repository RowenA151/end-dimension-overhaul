package io.github.rowena151.endoverhaul.anim;

import java.util.Set;
import java.util.function.Function;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * A base controller whose play speed may change every frame (a walk matched to ground speed with {@link Anims#gait}).
 * GeckoLib's own controller plays a clip at {@code speed * (time since the clip started)}, so a speed that changes
 * mid-clip makes the clip jump back and forth; this one keeps a {@link ClipClock} instead, so the clip only ever runs
 * faster or slower. {@link #clipTicks()} is how far into its current clip it is, for a handler that steers a clip
 * toward a clock ({@link ClipClock#lockTo}; TheFirst keeps its strides on the server's stretch-phase rhythm). It also
 * keeps to one gait while its handler wavers between two ({@link ClipHold}), and plays a fall, a paddle or a seat's
 * stillness over a gait where there is no ground to walk on.
 */
public class GaitController<T extends GeoAnimatable> extends AnimationController<T> {
    private final ClipClock clock = new ClipClock();
    private final ClipHold hold = new ClipHold();

    public GaitController(T animatable, String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(animatable, name, transitionTicks, handler);
    }

    /**
     * The walkers with a clip for each place their legs find no ground (scripts/models/edge_clips.py): {@code fall}, dropped, lifted or
     * hung from a lead, and {@code paddle}, in water or void tears. GameTests check that each has both.
     */
    public static final Set<String> EDGES = Set.of("stilled", "wick", "custodian", "peeled", "the_first", "yoked", "shellward", "end_brewer", "ingestor",
            "shardmole", "shellless_shulker", "scutter", "knucklebone", "seam_crawler", "chainbound_crawler", "chime_crawler", "chorus_crawler");
    /**
     * Ticks off the ground before it falls (a step down or a hop is not a fall); ticks out of the water before it stops
     * paddling, and with its feet on the ground; ticks unseen after which what it knew is old.
     */
    private static final int FALLS_AFTER = 6, WET_FOR = 8, WET_ON_GROUND = 3, UNSEEN = 5;
    private int groundedAt, wetAt = -100, seenAt = -100;
    /** It went up or down since it left the ground. The client hears of a mob's ground only when it moves, so one just loaded, or drawn in a book, stands. */
    private boolean dropped;
    private Function<T, Double> pace;

    @Override
    public void setAnimation(RawAnimation wanted) {
        if (animatable instanceof LivingEntity e && wanted != null && !wanted.getAnimationStages().isEmpty()) {
            footing(e);
            if (triggeredAnimation == null) {
                RawAnimation there = where(e, clip(wanted));
                if (there != null) {
                    wanted = there;
                    setAnimationSpeed(1);
                }
                if (!hold.change(currentRawAnimation == null ? null : clip(currentRawAnimation), clip(wanted), e.tickCount)) {
                    if (pace != null) animationSpeedModifier = pace; // the handler set the speed of the clip it asked for, not of the one still playing
                    return;
                }
                pace = animationSpeedModifier;
            }
        }
        super.setAnimation(wanted);
    }

    /** Keeps track of when it last had ground, a seat or a hold, and water about it. */
    private void footing(LivingEntity e) {
        int now = e.tickCount;
        boolean fresh = now < seenAt || now - seenAt > UNSEEN;
        seenAt = now;
        if (fresh) wetAt = now - WET_FOR;
        if (e.isInFluidType() && !e.onGround()) wetAt = now;
        if (fresh || e.onGround() || e.isPassenger() || e.onClimbable() || e.isNoGravity() || wetAt == now || e instanceof Mob m && m.isNoAi()) {
            groundedAt = now;
            dropped = false;
        } else if (Math.abs(e.getY() - e.yo) > 0.02) {
            dropped = true;
        }
    }

    /** What it does instead of the gait {@code clip} where it is: sits still in a boat, falls, paddles. Null: the gait is right. */
    private RawAnimation where(LivingEntity e, String clip) {
        int dot = clip.indexOf('.');
        if (dot < 0 || clip.lastIndexOf('.') <= dot || !ClipHold.gait(clip)) return null;
        String model = clip.substring(dot + 1, clip.lastIndexOf('.'));
        if (!EDGES.contains(model)) return null;
        if (e.isPassenger()) return ClipHold.moving(clip) ? Anims.loop(model, "idle") : null; // carried along, not walking
        if (e.tickCount - wetAt < (e.onGround() ? WET_ON_GROUND : WET_FOR)) return Anims.loop(model, "paddle");
        return dropped && e.tickCount - groundedAt >= FALLS_AFTER ? Anims.loop(model, "fall") : null;
    }

    private static String clip(RawAnimation a) {
        return a.getAnimationStages().isEmpty() ? "" : a.getAnimationStages().get(0).animationName();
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
