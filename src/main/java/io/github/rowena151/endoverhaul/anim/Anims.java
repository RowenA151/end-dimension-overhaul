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
    /** Ticks after a clip is triggered on {@link #ACTION} before it is seen: the time it takes to blend in (GeckoLib counts it from the first frame drawn). */
    public static final int SEEN_AFTER = 3;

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
            int forced = forcedIdle;
            if (forced >= 0) return clips[Math.min(forced, clips.length - 1)];
            // asleep or listening it holds the main one: no grooming or stretching
            if (e.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING || e.getPose() == io.github.rowena151.endoverhaul.alive.Mind.ALERT) return clips[0];
            return clips[IdleCycle.pick(e.level().getGameTime(), e.getUUID().hashCode(), clips.length,
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.animIdleSlotTicks(),
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.animIdleMainShare())];
        }

        /** As {@link #pick(net.minecraft.world.entity.Entity)}, but in slots of its own length, the main idle in {@code mainShare} of them. */
        public RawAnimation pick(net.minecraft.world.entity.Entity e, int slotTicks, double mainShare) {
            if (forcedIdle >= 0 || e.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING || e.getPose() == io.github.rowena151.endoverhaul.alive.Mind.ALERT) return pick(e);
            return clips[IdleCycle.pick(e.level().getGameTime(), e.getUUID().hashCode(), clips.length, slotTicks, mainShare)];
        }

        /** As above, for a pose it took up at {@code since} (game time), which may be in the middle of a slot: it holds the main one until the next begins. */
        public RawAnimation pick(net.minecraft.world.entity.Entity e, int slotTicks, double mainShare, long since) {
            long now = e.level().getGameTime();
            boolean late = now - since < IdleCycle.phase(now, e.getUUID().hashCode(), slotTicks) * slotTicks;
            return late && forcedIdle < 0 ? clips[0] : pick(e, slotTicks, mainShare);
        }

        public int size() {
            return clips.length;
        }

        public java.util.List<RawAnimation> clips() {
            return java.util.List.of(clips);
        }
    }

    /**
     * Dev only (client tour, screenshots): every creature plays its idle number {@code n} (0 the main one, then its
     * variations in order, the last one for a number past the end) instead of its timed pick; -1 for the normal pick.
     */
    public static volatile int forcedIdle = -1;

    /**
     * Idles: {@code main} (looping) and its variations. A variation plays once and then goes on into the main idle,
     * so one that ends where the main idle starts (animlib's {@code over}, posekit's windows) is never cut off or
     * repeated mid-slot: keep variations within one slot ({@code animation.idleSlotTicks}, 10 s by default).
     */
    public static Idles idles(String model, String main, String... variations) {
        RawAnimation[] c = new RawAnimation[variations.length + 1];
        c[0] = loop(model, main);
        for (int i = 0; i < variations.length; i++) c[i + 1] = RawAnimation.begin().thenPlay(name(model, variations[i])).thenLoop(name(model, main));
        return new Idles(c);
    }

    /**
     * How fast to play a locomotion clip so its feet (or wings, or body wave) match the ground covered: the creature's
     * speed over {@code nominal} (the blocks per second the clip was made for), kept within {@code min}..{@code max}.
     * Use it from a base controller's handler, {@code state.setControllerSpeed(Anims.gait(this, 3.0, 0.6F, 1.8F))}
     * while a walk/run/swim/fly clip is chosen, and {@code state.setControllerSpeed(1)} otherwise.
     */
    public static float gait(net.minecraft.world.entity.Entity e, double nominal, float min, float max) {
        double dx = e.getX() - e.xo, dz = e.getZ() - e.zo, dy = e.getY() - e.yo;
        double speed = Math.sqrt(dx * dx + dz * dz + (e.isNoGravity() ? dy * dy : 0)) * 20;
        return gaitFor(speed, nominal, min, max);
    }

    /** Dev only (the screenshot tour, -Dendoverhaul.clientTour): set once, read on every frame. */
    private static final boolean TOUR = Boolean.getBoolean("endoverhaul.clientTour");

    /**
     * Dev only: in the screenshot tour, a creature named {@code anim:<clip>} plays that clip as its base pose, so a
     * tour stop can show a walk or a climb on a NoAI creature. Null otherwise (always null outside the tour).
     */
    public static String tourPose(net.minecraft.world.entity.Entity e) {
        if (!TOUR || !e.hasCustomName()) return null;
        String n = e.getCustomName().getString();
        return n.startsWith("anim:") ? n.substring(5) : null;
    }

    /**
     * A base controller for creatures whose locomotion clips play at a changing speed ({@link #gait}): see {@link GaitController}.
     */
    public static <T extends GeoAnimatable> AnimationController<T> gaitController(T owner, String name, int transitionTicks,
            AnimationController.AnimationStateHandler<T> handler) {
        return new GaitController<>(owner, name, transitionTicks, handler);
    }

    /** The pure part of {@link #gait}: speed over nominal, clamped. */
    public static float gaitFor(double speed, double nominal, float min, float max) {
        if (nominal <= 0) return 1;
        return (float) Math.max(min, Math.min(max, speed / nominal));
    }

    /** What {@code owner}'s kind does for a player or at a meeting ({@code alive/antic}): one more trigger each on its mood controller. */
    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> void antics(T owner, String model, AnimationController<T> c) {
        for (String a : io.github.rowena151.endoverhaul.alive.antic.Antics.clips(owner.getType())) c.triggerableAnim(a, once(model, a));
    }

    /** Whether it has walked off from the clip it plays: one made to be played on the move goes on. */
    private static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> boolean walksOff(T owner, AnimationController<T> c, String model) {
        if (owner.walkAnimation.speed() <= 0.3F) return false;
        var now = c.getCurrentAnimation();
        // on its first frame a triggered clip isn't known yet
        return now != null && !io.github.rowena151.endoverhaul.alive.antic.Antics.moves(owner.getType(), now.animation().name().substring(("animation." + model + ".").length()));
    }

    /** The controller of a creature's moods (alive/): asleep by its pose, the rest triggered. */
    public static final String MOOD = "mood";

    /**
     * Over the base pose and under its actions: lies down and sleeps for as long as its pose says so, and plays its
     * waking, pricking up, looking up, greeting and playing when triggered; {@code cowers} until told to stop. A triggered
     * one gives way when it dies, falls asleep, walks off or is {@code hidden} (curled up, dug in).
     */
    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> AnimationController<T> moods(T owner, String model, boolean cowers) {
        return moods(owner, model, cowers, t -> false);
    }

    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> AnimationController<T> moods(T owner, String model, boolean cowers,
            java.util.function.Predicate<T> hidden) {
        RawAnimation asleep = RawAnimation.begin().thenPlay(name(model, "doze_in")).thenLoop(name(model, "doze"));
        AnimationController<T> c = new AnimationController<>(owner, MOOD, 5, state -> {
            boolean dozing = owner.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING;
            if (owner.isDeadOrDying()) return PlayState.STOP;
            if (state.getController().isPlayingTriggeredAnimation())
                return dozing || walksOff(owner, state.getController(), model) || hidden.test(owner) ? PlayState.STOP : PlayState.CONTINUE;
            return dozing ? state.setAndContinue(asleep) : PlayState.STOP;
        });
        c.receiveTriggeredAnimations();
        for (String a : new String[] {"wake", "perk", "look_up", "greet", "play"}) c.triggerableAnim(a, once(model, a));
        antics(owner, model, c);
        if (cowers) c.triggerableAnim("cower", loop(model, "cower"));
        return c;
    }

    /**
     * As {@link #moods}, for what swims without rest ({@link io.github.rowena151.endoverhaul.alive.FishCompany}): being on the
     * move doesn't cut it short, only dying or {@code busy} (fleeing, lying down; asked on the client) does. It never sleeps.
     */
    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> AnimationController<T> shoalMoods(T owner, String model,
            java.util.function.Predicate<T> busy) {
        AnimationController<T> c = new AnimationController<>(owner, MOOD, 5, state ->
                state.getController().isPlayingTriggeredAnimation() && !owner.isDeadOrDying() && !busy.test(owner) ? PlayState.CONTINUE : PlayState.STOP);
        c.receiveTriggeredAnimations();
        for (String a : new String[] {"perk", "look_up", "greet", "play"}) c.triggerableAnim(a, once(model, a));
        antics(owner, model, c);
        return c;
    }

    /**
     * As {@link #moods}, for those the dragons keep ({@link io.github.rowena151.endoverhaul.alive.FolkCompany}): its moods, in
     * irons and free, and {@code more} of its own. A clip for one that waits begins with how it waits ("kneel_", "rest_"), and
     * none is played over another pose than its own: {@code waiting} says which it is in now (null: it stands). Asked on the client.
     */
    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> AnimationController<T> folkMoods(T owner, String model,
            java.util.function.Predicate<T> busy, java.util.function.Function<T, String> waiting, String... more) {
        AnimationController<T> c = new AnimationController<>(owner, MOOD, 5, state -> {
            if (!state.getController().isPlayingTriggeredAnimation() || owner.isDeadOrDying() || walksOff(owner, state.getController(), model) || busy.test(owner)) return PlayState.STOP;
            var now = state.getController().getCurrentAnimation();
            String wait = waiting.apply(owner);
            boolean fits = now == null || (wait == null ? !now.animation().name().contains(".kneel_") && !now.animation().name().contains(".rest_")
                    : now.animation().name().contains("." + wait + "_"));
            return fits ? PlayState.CONTINUE : PlayState.STOP;
        });
        c.receiveTriggeredAnimations();
        for (String a : io.github.rowena151.endoverhaul.alive.FolkCompany.MOODS) c.triggerableAnim(a, once(model, a));
        for (String a : more) c.triggerableAnim(a, once(model, a));
        antics(owner, model, c);
        return c;
    }

    /**
     * As {@link #moods}, for those that keep no herd ({@link io.github.rowena151.endoverhaul.alive.Manners}): only the
     * {@code clips} its model has. {@code fits} says whether one may play over what it does now (asked on the client);
     * one that {@code floats} plays them as it goes, any other stops when it walks off.
     */
    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> AnimationController<T> manners(T owner, String model, boolean floats,
            java.util.function.BiPredicate<T, String> fits, java.util.Collection<String> clips) {
        String prefix = "animation." + model + ".";
        AnimationController<T> c = new AnimationController<>(owner, MOOD, 5, state -> {
            if (!state.getController().isPlayingTriggeredAnimation() || owner.isDeadOrDying() || !floats && walksOff(owner, state.getController(), model)) return PlayState.STOP;
            var now = state.getController().getCurrentAnimation();
            return now == null || fits.test(owner, now.animation().name().substring(prefix.length())) ? PlayState.CONTINUE : PlayState.STOP;
        });
        c.receiveTriggeredAnimations();
        for (String a : clips) c.triggerableAnim(a, once(model, a));
        antics(owner, model, c);
        return c;
    }

    /**
     * For what swims a few strokes and then coasts, each at its own time: whether it is in the first {@code share} of its
     * slot. Its {@link Idles} picked in slots as long begin with the slot, so one shorter than the rest of it is never cut off.
     */
    public static boolean strokes(net.minecraft.world.entity.Entity e, int slotTicks, double share) {
        return IdleCycle.phase(e.level().getGameTime(), e.getUUID().hashCode(), slotTicks) < share;
    }

    /** Whether a {@link #moods} controller is playing "cower". */
    public static boolean cowering(software.bernie.geckolib.animation.AnimatableManager<?> m) {
        var c = m.getAnimationControllers().get(MOOD);
        var now = c == null || !c.isPlayingTriggeredAnimation() ? null : c.getCurrentAnimation();
        return now != null && now.animation().name().endsWith(".cower");
    }

    /** A controller that plays nothing until one of {@code anims} is triggered, then plays it once over the base pose. */
    public static <T extends GeoAnimatable> BlowController<T> actions(T owner, String model, String... anims) {
        BlowController<T> c = new BlowController<>(owner, ACTION, SEEN_AFTER, state -> PlayState.STOP);
        for (String a : anims) c.triggerableAnim(a, once(model, a));
        return c;
    }

    /** As {@link #actions}, for a fighter: killed in the middle of a wind-up, it drops the pose so its death shows. */
    public static <T extends net.minecraft.world.entity.LivingEntity & GeoAnimatable> BlowController<T> fightActions(T owner, String model, String... anims) {
        BlowController<T> c = new BlowController<>(owner, ACTION, SEEN_AFTER,
                state -> !owner.isDeadOrDying() && state.getController().isPlayingTriggeredAnimation() ? PlayState.CONTINUE : PlayState.STOP);
        c.receiveTriggeredAnimations();
        for (String a : anims) c.triggerableAnim(a, once(model, a));
        return c;
    }
}
