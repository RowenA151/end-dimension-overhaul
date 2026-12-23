package io.github.rowena151.endoverhaul.anim;

import io.github.rowena151.endoverhaul.config.ThrownConfig;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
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
     * hung from a lead, and {@code paddle}, in water or void tears. {@code land} takes up a fall in
     * its legs. How a blow throws each, and how it gets up, is in {@link Throws} (clips by scripts/models/thrown.py). GameTests check that each has them all.
     */
    public static final Set<String> EDGES = Set.of("stilled", "wick", "custodian", "peeled", "the_first", "yoked", "shellward", "end_brewer", "ingestor",
            "shardmole", "shellless_shulker", "scutter", "knucklebone", "seam_crawler", "chainbound_crawler", "chime_crawler", "chorus_crawler",
            "overfull", "vaulter", "tear_frog");
    /** Too heavy to throw: a real blow ({@link ThrownConfig#rockFromHealth}) goes through them where they stand ({@code rock}), and what does lift them has one {@code reel}. */
    public static final Set<String> HEAVY = Set.of("yoked", "custodian", "ingestor", "shellward");
    /** Those that fly, swim or cling: struck, they have one clip for each kind of blow and come round in it ({@link Tossed}, scripts/models/tossed.py). */
    public static final Set<String> FLYERS = Set.of("breath_grazer", "chorus_moth", "puffwisp", "deepwisp", "onlooker", "rasp", "skylance", "skyray", "moonfish",
            "bellfish", "gloamfish", "reedlance", "tideray", "void_drifter");
    /** Swims already, by its own rule. */
    public static final Set<String> SWIMMERS = Set.of("tear_frog");
    /**
     * Ticks off the ground before it falls (a step down or a hop is not a fall); ticks out of the water before it stops
     * paddling, and with its feet on the ground; ticks unseen after which what it knew is old.
     */
    private static final int FALLS_AFTER = 6, WET_FOR = 8, WET_ON_GROUND = 3, UNSEEN = 5;
    /** Ticks a blow keeps it thrown in the air, ticks a blow to a heavy one may take to show in its health, and those of the blend into these clips, however slow its own is. */
    static final int REELS_FOR = 24;
    private static final int BLOW_FOR = 4, SUDDEN_BLEND = 1;
    /** What it was at besides its gait that a throw breaks off; it goes on with it once down, or up again. */
    private static final Set<String> BROKEN_OFF = Set.of("dig_in", "burrowed", "curl_in", "curled", "curled_roll", "uncurl", "croak");
    private static final Set<String> SUDDEN = Set.of("reel", "stagger", "pitch", "land", "regain", "recover", "rock");
    /** Blocks: it lands heavily from this far up; a step down and a leap on the flat are less. */
    private static final double LANDS_FROM = 1.35;
    /** Blocks a tick at which one getting its balance back has it, and walks on. */
    private static final double WALKS_ON = 0.03;
    /** Blocks of air below it that make a drop of it. Running down steps and hopping up them leave less, however long the feet are off the ground. */
    private static final double DEEP = 1.4;
    /** Blocks a tick: the client hears that it has landed before it has drawn it all the way down. */
    private static final double STILL_FALLING = 0.15;
    private double peak;
    /** There was a drop below it since it left the ground, or a blow sent it up: this is no step. */
    private boolean falling;
    private int lookedAt;
    private int groundedAt, wetAt = -100, seenAt = -100, reelAt = -100, blowAt = -100, hurt;
    private float health;
    /** The clip it is thrown in, and the one that puts it back on its feet; null when neither. */
    private String thrown, rise;
    private int riseAt, downFor = 16;
    /** The tick it was struck, one of {@link #FLYERS}; under 0: long since. */
    private int tossedAt = -1;
    private String tossed;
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
                    setAnimationSpeed(clip(there).endsWith(".recover") ? pace("recover") : tossedAt >= 0 && clip(there).endsWith(".reel") ? pace("reel") : 1);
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
        if (SUDDEN.contains(last.substring(last.lastIndexOf('.') + 1))) {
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
            reelAt = blowAt = -100;
            thrown = rise = null;
            hurt = e.hurtTime;
            health = e.getHealth();
        }
        if (e.hurtTime > hurt) blowAt = now;
        hurt = e.hurtTime;
        if (now - blowAt > BLOW_FOR) health = e.getHealth();
        peak = Math.max(peak, e.getY());
        if (e.isInFluidType() && !e.onGround()) wetAt = now;
        boolean down = e.onGround() && !(dropped && e.yo - e.getY() > STILL_FALLING);
        if (!fresh && dropped && down && (thrown != null || falling && peak - e.getY() > LANDS_FROM)) {
            rise = thrown == null || now - reelAt >= REELS_FOR ? "land" : riseOf(thrown);
            riseAt = now;
        }
        if (rise != null && now != riseAt && (!e.onGround() && !rise.equals("rock") || risen(e, now - riseAt))) rise = null;
        if (fresh || down || e.isPassenger() || e.onClimbable() || e.isNoGravity() || wetAt == now || e instanceof Mob m && m.isNoAi()) {
            groundedAt = now;
            peak = e.getY();
            dropped = falling = false;
            thrown = null;
        } else if (Math.abs(e.getY() - e.yo) > 0.02) {
            dropped = true;
            if (!falling && lookedAt != now) {
                lookedAt = now;
                falling = e.hurtTime > 0 || airBelow(e);
            }
            Floored.Told told = flies(e) ? null : Floored.told(e);
            if (told != null) {
                thrown = told.how().air;
                downFor = told.down();
                reelAt = now;
                blowAt = -100;
                rise = null;
            }
        }
    }

    private static boolean airBelow(LivingEntity e) {
        AABB box = e.getBoundingBox();
        return e.level().noCollision(e, new AABB(box.minX, box.minY - DEEP, box.minZ, box.maxX, box.minY - 0.01, box.maxZ));
    }

    private static String riseOf(String air) {
        for (Throws t : Throws.values()) if (air.equals(t.air)) return t.rise;
        return "land";
    }

    /** It is on its feet again {@code ticks} after landing: the clip is over, or it has set off. */
    private boolean risen(LivingEntity e, int ticks) {
        double pace = Math.hypot(e.getX() - e.xo, e.getZ() - e.zo);
        if (rise.equals("recover")) return ticks > downFor || ticks > 6 && pace > WALKS_ON;
        return ticks > 5 && pace > WALKS_ON || ticks > 3 && ticks >= length(rise) + SUDDEN_BLEND;
    }

    /** Ticks the clip lasts, once it plays; until then a second. */
    private double length(String last) {
        return currentAnimation != null && currentAnimation.animation().name().endsWith("." + last) ? currentAnimation.animation().length() : 20;
    }

    /** What it does instead of the gait {@code clip} where it is: sits still in a boat, falls, paddles. Null: the gait is right. */
    private RawAnimation where(LivingEntity e, String clip) {
        int dot = clip.indexOf('.');
        if (dot < 0 || clip.lastIndexOf('.') <= dot ) return null;
        String model = clip.substring(dot + 1, clip.lastIndexOf('.'));
        if (FLYERS.contains(model)) return clip.endsWith(".death") ? null : tossed(e, model);
        boolean gait = ClipHold.gait(clip);
        if (!gait && !BROKEN_OFF.contains(clip.substring(clip.lastIndexOf('.') + 1))) return null;
        if (!EDGES.contains(model)) return null;
        if (e.isPassenger()) return ClipHold.moving(clip) ? Anims.loop(model, "idle") : null; // carried along, not walking
        if (gait && !SWIMMERS.contains(model) && e.tickCount - wetAt < (e.onGround() ? WET_ON_GROUND : WET_FOR)) return Anims.loop(model, "paddle");
        boolean heavy = HEAVY.contains(model);
        if (dropped && thrown != null && e.tickCount - reelAt < REELS_FOR) {
            unflinch();
            return Anims.hold(model, heavy ? "reel" : thrown);
        }
        if (heavy && (gait || clip.contains(".dormant")) && rise == null && !falling && e.tickCount - blowAt <= BLOW_FOR && health - e.getHealth() >= ThrownConfig.rockFromHealth() && !ClipHold.moving(clip)) {
            blowAt = -100;
            rise = "rock";
            unflinch();
            riseAt = e.tickCount;
        }
        if (rise != null && (rise.equals("rock") || e.onGround() && (gait || rise.equals("recover")))) return Anims.hold(model, heavy && !rise.equals("rock") ? "land" : rise);
        return gait && falling && e.tickCount - groundedAt >= FALLS_AFTER ? Anims.loop(model, "fall") : null;
    }

    private static boolean flies(LivingEntity e) {
        return FLYERS.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath());
    }

    /** The speed at which the clip takes as long as the server said. */
    private double pace(String last) {
        return Math.max(0.1, length(last) / downFor);
    }

    /** Struck in the air or the water: the whole of it, tumble and coming round, is one clip. */
    private RawAnimation tossed(LivingEntity e, String model) {
        Floored.Told told = Floored.told(e);
        if (told != null) {
            tossed = told.how().air;
            if (currentRawAnimation != null && clip(currentRawAnimation).endsWith("." + tossed)) forceAnimationReset(); // struck again: from the start
            downFor = told.down();
            tossedAt = e.tickCount;
        }
        if (tossedAt < 0) return null;
        int ticks = e.tickCount - tossedAt;
        if (ticks < 0 || ticks > 2 && ticks >= (tossed.equals("reel") ? downFor : length(tossed)) + SUDDEN_BLEND) {
            tossedAt = -1;
            return null;
        }
        unflinch();
        return Anims.hold(model, tossed);
    }

    /** Its flinch moves the same bones, over these: away with it. */
    private void unflinch() {
        var manager = animatable.getAnimatableInstanceCache().getManagerForId(((LivingEntity) animatable).getId());
        AnimationController<?> action = manager.getAnimationControllers().get(Anims.ACTION);
        RawAnimation now = action == null ? null : action.getTriggeredAnimation();
        if (now != null && (clip(now).contains(".hurt") || clip(now).contains(".startle"))) manager.stopTriggeredAnimation(Anims.ACTION, null);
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
