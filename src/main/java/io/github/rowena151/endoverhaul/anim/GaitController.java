package io.github.rowena151.endoverhaul.anim;

import java.util.Set;
import java.util.function.Function;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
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
     * hung from a lead, and {@code paddle}, in water or void tears. {@code reel} throws it back
     * when a blow lifts it off its feet, and {@code land} takes up a fall in its legs. GameTests check that each has them all.
     */
    public static final Set<String> EDGES = Set.of("stilled", "wick", "custodian", "peeled", "the_first", "yoked", "shellward", "end_brewer", "ingestor",
            "shardmole", "shellless_shulker", "scutter", "knucklebone", "seam_crawler", "chainbound_crawler", "chime_crawler", "chorus_crawler",
            "overfull", "vaulter", "tear_frog");
    /** Swims already, by its own rule. */
    public static final Set<String> SWIMMERS = Set.of("tear_frog");
    /**
     * Ticks off the ground before it falls (a step down or a hop is not a fall); ticks out of the water before it stops
     * paddling, and with its feet on the ground; ticks unseen after which what it knew is old.
     */
    private static final int FALLS_AFTER = 6, WET_FOR = 8, WET_ON_GROUND = 3, UNSEEN = 5;
    /** Ticks a blow keeps it thrown back in the air, those of the {@code land} clip (0.45 s), and those of the blend into either, however slow its own is. */
    private static final int REELS_FOR = 14, LANDS_FOR = 10, SUDDEN_BLEND = 1;
    /** Blocks: it lands heavily from this far up, or from half as far when thrown there; a step down and a leap on the flat are less. */
    private static final double LANDS_FROM = 1.35, THROWN_FROM = 0.6;
    /** Blocks of air below it that make a drop of it. Running down steps and hopping up them leave less, however long the feet are off the ground. */
    private static final double DEEP = 1.4;
    /** Blocks a tick: the client hears that it has landed before it has drawn it all the way down. */
    private static final double STILL_FALLING = 0.15;
    private double peak;
    /** There was a drop below it since it left the ground, or a blow sent it up: this is no step. */
    private boolean falling;
    private int lookedAt;
    private int groundedAt, wetAt = -100, seenAt = -100, reelAt = -100, landAt = -100;
    /** It went up or down since it left the ground. The client hears of a mob's ground only when it moves, so one just loaded, or drawn in a book, stands. */
    private boolean dropped;
    private Function<T, Double> pace;
    /** Its own blend, while a sudden clip plays with a short one; -1 when none does. */
    private double ownBlend = -1;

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
        blend();
    }

    /** Lets a blow and a landing show at once. Some handlers set their blend every frame, some only when made. */
    private void blend() {
        String last = currentRawAnimation == null ? "" : clip(currentRawAnimation);
        if (last.endsWith(".reel") || last.endsWith(".land")) {
            if (ownBlend < 0 || transitionLength != SUDDEN_BLEND) ownBlend = transitionLength;
            transitionLength = SUDDEN_BLEND;
        } else if (ownBlend >= 0) {
            if (transitionLength == SUDDEN_BLEND) transitionLength = ownBlend;
            ownBlend = -1;
        }
    }

    /** Keeps track of when it last had ground, a seat or a hold, and water about it. */
    private void footing(LivingEntity e) {
        int now = e.tickCount;
        boolean fresh = now < seenAt || now - seenAt > UNSEEN;
        seenAt = now;
        if (fresh) {
            wetAt = now - WET_FOR;
            reelAt = landAt = -100;
        }
        peak = Math.max(peak, e.getY());
        if (e.isInFluidType() && !e.onGround()) wetAt = now;
        boolean down = e.onGround() && !(dropped && e.yo - e.getY() > STILL_FALLING);
        if (!fresh && dropped && down && (groundedAt <= reelAt ? peak - e.getY() > THROWN_FROM : falling && peak - e.getY() > LANDS_FROM)) landAt = now;
        if (fresh || down || e.isPassenger() || e.onClimbable() || e.isNoGravity() || wetAt == now || e instanceof Mob m && m.isNoAi()) {
            groundedAt = now;
            peak = e.getY();
            dropped = falling = false;
        } else if (Math.abs(e.getY() - e.yo) > 0.02) {
            dropped = true;
            if (!falling && lookedAt != now) {
                lookedAt = now;
                falling = e.hurtTime > 0 || airBelow(e);
            }
            if (e.hurtTime > 0 && now - reelAt > REELS_FOR && flungBack(e)) reelAt = now;
        }
    }

    private static boolean airBelow(LivingEntity e) {
        AABB box = e.getBoundingBox();
        return e.level().noCollision(e, new AABB(box.minX, box.minY - DEEP, box.minZ, box.maxX, box.minY - 0.01, box.maxZ));
    }

    /** Moving, and not the way it faces: a blow did that, not its own leap. */
    private static boolean flungBack(LivingEntity e) {
        double dx = e.getX() - e.xo, dz = e.getZ() - e.zo, yaw = Math.toRadians(e.yBodyRot);
        return -Math.sin(yaw) * dx + Math.cos(yaw) * dz < -0.03;
    }

    /** What it does instead of the gait {@code clip} where it is: sits still in a boat, falls, paddles. Null: the gait is right. */
    private RawAnimation where(LivingEntity e, String clip) {
        int dot = clip.indexOf('.');
        if (dot < 0 || clip.lastIndexOf('.') <= dot || !ClipHold.gait(clip)) return null;
        String model = clip.substring(dot + 1, clip.lastIndexOf('.'));
        if (!EDGES.contains(model)) return null;
        if (e.isPassenger()) return ClipHold.moving(clip) ? Anims.loop(model, "idle") : null; // carried along, not walking
        if (!SWIMMERS.contains(model) && e.tickCount - wetAt < (e.onGround() ? WET_ON_GROUND : WET_FOR)) return Anims.loop(model, "paddle");
        if (dropped && e.tickCount - reelAt < REELS_FOR) return Anims.hold(model, "reel");
        if (e.onGround() && e.tickCount - landAt < LANDS_FOR) return Anims.hold(model, "land");
        return falling && e.tickCount - groundedAt >= FALLS_AFTER ? Anims.loop(model, "fall") : null;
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
