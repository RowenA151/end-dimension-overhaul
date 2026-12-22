package io.github.rowena151.endoverhaul.anim.motion;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What a big dragon's body does, frame by frame, from what it is up to. Flight is mixed from how it really moves: beats and
 * glides as the air asks ({@link Wingbeat}), hanging, diving, leaning into turns and climbs by degrees; on the ground it holds a
 * pose and does small things of its own accord; blows, flinches and voices are laid over whatever that is. {@link Mover}
 * joins it all up. Clips by name, as scripts/models/*_anims.py writes them. Pure maths (no Minecraft types).
 */
public final class DragonMotion {
    /** What it is doing. */
    public enum Stance { FLY, HANG, CHARGE, LAND, TAKEOFF, PERCH, WALK, WATCH, ALERT, WARN, REST, REST_WATCH, WAKE, BREATH, ROAR, DEATH, REBORN }

    /**
     * One frame's facts.
     *
     * @param time   seconds, only going forward (a step back starts it afresh)
     * @param speed  blocks a second over the ground, {@code climb} upward, {@code turn} degrees a second (+ to its right)
     * @param gather how far it has gathered itself for a blow, 0..1
     * @param spent  0 fresh, 1 at the end of its strength
     * @param age    seconds since its death or rebirth began (for those two only)
     * @param held   a clip to show instead of all this ("roar+perch_idle" lays one on another), or null (the screenshot tour)
     */
    public record Now(float time, int seed, Stance stance, float speed, float climb, float turn, float gather, float spent, boolean healing,
            boolean airborne, float age, String held) {}

    /** What tells one dragon from another: its clock, its size of beat, its small habits. */
    public record Nature(float beat, float hangBeat, float cruise, float walkSpeed, List<String> habits, float habitEvery) {}

    /** A clip laid over the rest. */
    private static final class Overlay {
        final MotionClip clip;
        final float strength;
        /** Kept up while asked for (a loop), or gone when it ends. */
        final boolean held;
        float t, weight;
        boolean wanted = true;
        /** A one-shot broken off: seconds since, and how strongly it lay then. */
        float broken = -1, from;

        Overlay(MotionClip clip, float strength, boolean held) {
            this.clip = clip;
            this.strength = strength;
            this.held = held;
        }
    }

    /** Where in the body each looseness sits (bone name prefixes, first match): shared by every dragon on this skeleton. */
    public static final List<MotionRig.Feel> FEEL = List.of(
            new MotionRig.Feel("neck_1", 0.13F, 0, 1), new MotionRig.Feel("neck_2", 0.14F, 9, 0.75F), new MotionRig.Feel("neck_3", 0.155F, 8.5F, 0.7F),
            new MotionRig.Feel("neck_4", 0.17F, 8, 0.7F), new MotionRig.Feel("head", 0.18F, 8, 0.65F), new MotionRig.Feel("jaw", 0.09F, 0, 1),
            new MotionRig.Feel("brow", 0.08F, 0, 1), new MotionRig.Feel("lip", 0.08F, 0, 1), new MotionRig.Feel("eye", 0.05F, 0, 1),
            new MotionRig.Feel("tongue", 0.12F, 3.2F, 0.35F), new MotionRig.Feel("throat", 0.16F, 4, 0.4F), new MotionRig.Feel("frill", 0.10F, 4.2F, 0.38F),
            new MotionRig.Feel("wing_arm", 0.17F, 0, 1), new MotionRig.Feel("wing_fore", 0.19F, 6.5F, 0.7F), new MotionRig.Feel("wing_tip", 0.21F, 5, 0.6F),
            new MotionRig.Feel("finger", 0.23F, 4.6F, 0.55F), new MotionRig.Feel("thumb", 0.2F, 5, 0.4F), new MotionRig.Feel("web", 0.21F, 6, 0.42F),
            new MotionRig.Feel("tail_1", 0.17F, 5.5F, 0.7F), new MotionRig.Feel("tail_2", 0.19F, 5, 0.65F), new MotionRig.Feel("tail_3", 0.21F, 4.4F, 0.6F),
            new MotionRig.Feel("tail_4", 0.23F, 3.9F, 0.58F), new MotionRig.Feel("tail_5", 0.26F, 3.4F, 0.55F), new MotionRig.Feel("tail_6", 0.29F, 3.0F, 0.52F),
            new MotionRig.Feel("tail_7", 0.32F, 2.7F, 0.5F), new MotionRig.Feel("tail", 0.35F, 2.4F, 0.48F), new MotionRig.Feel("mace", 0.35F, 2.4F, 0.45F),
            new MotionRig.Feel("spine", 0.14F, 5, 0.36F), new MotionRig.Feel("mane", 0.14F, 5, 0.36F), new MotionRig.Feel("quills", 0.14F, 5, 0.36F),
            new MotionRig.Feel("ruff", 0.13F, 5.5F, 0.4F), new MotionRig.Feel("crest", 0.16F, 4.5F, 0.42F), new MotionRig.Feel("barbel", 0.18F, 3, 0.34F),
            new MotionRig.Feel("primary", 0.26F, 3.8F, 0.5F), new MotionRig.Feel("vane_tip", 0.24F, 4, 0.5F), new MotionRig.Feel("vane", 0.2F, 5, 0.6F),
            new MotionRig.Feel("streamer", 0.38F, 2.1F, 0.42F),
            new MotionRig.Feel("fin_", 0.2F, 4, 0.45F), new MotionRig.Feel("chin", 0.12F, 5, 0.4F), new MotionRig.Feel("toe", 0.08F, 7, 0.55F));

    /** {@link #FEEL} for a body whose loose parts answer {@code quick} times faster: a smaller one. */
    public static List<MotionRig.Feel> feel(float quick) {
        return quick == 1 ? FEEL : FEEL.stream().map(f -> new MotionRig.Feel(f.prefix(), f.settle() / quick, f.freq() * quick, f.damping())).toList();
    }

    private final Function<String, MotionClip> clips;
    private final Nature nature;
    private final MotionRig rig;
    private final Mover mover;
    private final Wingbeat wings = new Wingbeat();
    private final List<Overlay> overlays = new ArrayList<>();
    /** Seconds in a stance, for one that began unseen. */
    private static final float SETTLED = 60;
    /** Seconds into waking up by which its head is up. */
    private static final float HEAD_UP = 1.3F;
    /** Seconds in which it leaves off what it was in the middle of. */
    private static final float BREAK_OFF = 0.45F;
    private float last = Float.NaN;
    private Stance stance;
    private String shown = "";
    /** Seconds in this stance, and in the clip shown. */
    private float in, at;
    private float hang, dive, bank, lift, spent, effort, walk;
    private float habitAt = -1;
    private int habits;

    public DragonMotion(MotionRig rig, Function<String, MotionClip> clips, Nature nature) {
        this.rig = rig;
        this.clips = clips;
        this.nature = nature;
        mover = new Mover(rig);
    }

    public MotionRig rig() {
        return rig;
    }

    /** The pose to draw: nine numbers a bone (see {@link MotionClip}). */
    public float[] pose() {
        return mover.out();
    }

    /** Lays a one-shot over whatever it is doing. A second blow of the same kind close on the first is weaker. */
    public void call(String name) {
        MotionClip clip = clips.apply(name);
        if (clip == null) return;
        float strength = 1;
        for (Overlay o : overlays) {
            if (o.held || o.clip != clip) continue;
            if (o.t < 0.2F) return;
            if (o.t < clip.length() * 0.7F) strength = 0.55F;
        }
        if (!nature.habits.contains(name)) dropHabits(); // it leaves off what it was at, or the two poses add up
        overlays.add(new Overlay(clip, strength, false));
    }

    private void dropHabits() {
        for (Overlay o : overlays) if (!o.held && nature.habits.contains(o.clip.name())) o.wanted = false;
    }

    private boolean busy() {
        for (Overlay o : overlays) if (!o.held) return true;
        return false;
    }

    private void hold(String name, boolean want, float dt, float ease) {
        Overlay found = null;
        for (Overlay o : overlays) if (o.held && o.clip.name().equals(name)) found = o;
        if (found == null) {
            MotionClip clip = want ? clips.apply(name) : null;
            if (clip == null) return;
            overlays.add(found = new Overlay(clip, 1, true));
        }
        found.wanted = want;
        found.weight = toward(found.weight, want ? 1 : 0, dt, ease);
    }

    /** Works out this frame. The same moment asked for twice gives the same pose. */
    public void update(Now now) {
        float dt = Float.isNaN(last) ? 0 : now.time - last;
        if (dt == 0 && !Float.isNaN(last)) return;
        boolean fresh = Float.isNaN(last) || dt < 0 || dt > 2;
        float gone = Float.isNaN(last) ? 0 : Math.max(0, dt); // its clocks run on while nobody looks
        last = now.time;
        mover.begin(fresh ? -1 : dt);
        dt = fresh ? 0 : Math.min(dt, 0.6F);

        if (now.stance != stance) entered(now, fresh);
        in += gone;
        at += gone;
        follow(now, dt, fresh);

        if (now.held != null) {
            show(now.held);
            for (String part : now.held.split("\\+")) loop(part, at, 1);
            overlays.clear();
        } else {
            base(now, dt);
        }
        mover.settle();
        if (now.held == null) over(now, dt);
        mover.finish();
    }

    private void entered(Now now, boolean fresh) {
        Stance was = stance;
        stance = now.stance;
        in = fresh ? SETTLED : 0; // come upon already doing it: not just lying down, or landing
        habitAt = -1;
        // what it was about to do of its own accord, it leaves
        if (was != null) dropHabits();
        if (fresh) return;
        if (stance == Stance.REST && was == Stance.REST_WATCH) in = SETTLED; // it only lays its head down again
        if (stance == Stance.WAKE && was == Stance.REST_WATCH) in = HEAD_UP;
        switch (stance) {
            case HANG -> { if (was == Stance.FLY || was == Stance.CHARGE) call("brake"); }
            case ROAR -> call("roar");
            case ALERT -> call("notice");
            default -> {}
        }
    }

    /** Its speed, climb and turn, smoothed as a body that heavy would. */
    private void follow(Now now, float dt, boolean fresh) {
        float slow = 1 - ramp(2.5F, 9, now.speed);
        boolean hangs = now.stance == Stance.HANG, charges = now.stance == Stance.CHARGE;
        float wantHang = charges ? 0 : hangs ? Math.max(0.75F, slow) : slow * 0.9F;
        float wantDive = charges ? 1 : hangs ? 0 : ramp(9, 17, -now.climb);
        float wantBank = clamp(now.turn / 42, -1, 1) * (1 - 0.6F * wantHang);
        float wantLift = clamp(now.climb / 9, -1, 1);
        float wantEffort = clamp(0.34F + now.climb * 0.06F + Math.abs(now.turn) * 0.004F + 0.5F * wantHang + 0.35F * ramp(nature.cruise, nature.cruise * 1.8F, now.speed)
                + 0.4F * now.gather, 0, 1);
        float ease = fresh ? 1000 : 1;
        hang = toward(hang, wantHang, fresh ? 1 : dt, 2.4F * ease);
        dive = toward(dive, wantDive, fresh ? 1 : dt, 3.4F * ease);
        bank = toward(bank, wantBank, fresh ? 1 : dt, 2.6F * ease);
        lift = toward(lift, wantLift, fresh ? 1 : dt, 2.2F * ease);
        effort = toward(effort, wantEffort, fresh ? 1 : dt, 3 * ease);
        spent = toward(spent, now.spent, fresh ? 1 : dt, 0.8F * ease);
        wings.step(dt, effort, hang, nature.beat + (nature.hangBeat - nature.beat) * hang, now.seed);
    }

    /** Says which move the base pose is; another one than last frame's is joined on by the mover. */
    private void show(String move) {
        if (move.equals(shown)) return;
        if (!shown.isEmpty()) mover.turned();
        shown = move;
        at = 0;
    }

    private void loop(String name, float t, float weight) {
        MotionClip c = clips.apply(name);
        if (c != null) c.addLoop(t, weight, mover.pose());
    }

    private void lean(String name, float weight) {
        MotionClip c = clips.apply(name);
        if (c != null) c.lay(0, weight, mover.pose());
    }

    private void once(String name, float t) {
        MotionClip c = clips.apply(name);
        if (c != null) c.add(Math.min(t, c.length()), 1, mover.pose());
    }

    /** Plays {@code first} through, then goes round in {@code then}. */
    private void into(String first, String then) {
        MotionClip c = clips.apply(first);
        if (c != null && in < c.length()) {
            show(first);
            at = Math.max(at, in);
            once(first, at);
        } else {
            show(then);
            loop(then, at, 1);
        }
    }

    private void base(Now now, float dt) {
        switch (now.stance) {
            case DEATH -> {
                show("death");
                once("death", now.age);
            }
            case REBORN -> {
                show("resummon");
                once("resummon", now.age);
            }
            case LAND -> into("land", "perch_idle");
            case TAKEOFF -> {
                MotionClip c = clips.apply("takeoff");
                if (c != null && in < c.length()) {
                    show("takeoff");
                    once("takeoff", at);
                } else fly();
            }
            case REST -> into("lie_down", "rest_curled");
            case WAKE -> into("wake_up", "perch_idle");
            case REST_WATCH -> held("rest_watch");
            case ALERT -> held("alert");
            case WARN -> held("warn");
            case WALK -> {
                show("walk");
                walk += dt * now.speed / Math.max(0.1F, nature.walkSpeed);
                loop("walk", walk, 1);
            }
            case PERCH, BREATH, ROAR, WATCH -> held("perch_idle");
            default -> fly();
        }
    }

    private void held(String name) {
        show(name);
        loop(name, at, 1);
    }

    private void fly() {
        show("flight");
        float glide = wings.glide() * (1 - hang) * (1 - dive);
        float beats = Math.max(0, 1 - glide - dive);
        float hanging = beats * hang, going = beats - hanging, tired = going * spent;
        beat("fly", going - tired);
        beat("fly_tired", tired);
        beat("hover", hanging);
        loop("glide", at, glide);
        loop("dive", at, dive);
    }

    private void beat(String name, float weight) {
        MotionClip c = clips.apply(name);
        if (c != null) c.add(wings.phase() * c.length(), weight, mover.pose());
    }

    /** What lies over the base pose: leans, gathering, healing, blows and habits. */
    private void over(Now now, float dt) {
        float[] pose = mover.pose();
        if (now.airborne && now.stance != Stance.DEATH && now.stance != Stance.REBORN) {
            lean(bank < 0 ? "bank_left" : "bank_right", Math.abs(bank));
            lean(lift > 0 ? "climb" : "sink", Math.abs(lift) * (1 - dive));
        }
        boolean alive = now.stance != Stance.DEATH;
        hold("gather", alive && now.airborne && now.gather > 0.02F, dt, 5);
        hold("crystal_heal", alive && now.healing, dt, 3);
        hold("breath_hold", now.stance == Stance.BREATH && in > 1.2F, dt, 7);
        if (now.stance == Stance.BREATH && in - dt <= 0) call("breath");
        habit(now);
        for (int i = overlays.size() - 1; i >= 0; i--) {
            Overlay o = overlays.get(i);
            o.t += dt;
            if (o.held) {
                float w = o.clip.name().equals("gather") ? o.weight * Math.min(1, now.gather * 1.15F) : o.weight;
                if (!o.wanted && o.weight < 0.004F) overlays.remove(i);
                else o.clip.layLoop(o.t, w, pose);
                continue;
            }
            // a breath goes on into its held loop
            boolean spare = o.wanted && alive && !(o.clip.name().equals("breath") && (in > 1.2F || now.stance != Stance.BREATH));
            if (spare) {
                o.weight = Math.min(1, o.weight + dt / 0.05F);
            } else {
                if (o.broken < 0) {
                    o.broken = 0;
                    o.from = o.weight;
                } else o.broken += dt;
                o.weight = o.from * (1 - ramp(0, BREAK_OFF, o.broken)); // let go of gently at first
            }
            float tail = Math.min(1, (o.clip.length() - o.t) / 0.12F);
            if (tail <= 0 || !spare && o.weight < 0.004F) {
                overlays.remove(i);
                continue;
            }
            o.clip.lay(o.t, o.weight * tail * o.strength, pose);
        }
    }

    /** Standing about, every so often it does one of the small things it does. Asleep, it dreams. */
    private void habit(Now now) {
        boolean asleep = now.stance == Stance.REST && in > 8;
        boolean flying = now.stance == Stance.FLY && hang < 0.3F && dive < 0.2F && now.gather < 0.02F, warning = now.stance == Stance.WARN;
        if (now.stance != Stance.PERCH && !asleep && !flying && !warning) return;
        float every = nature.habitEvery * (asleep ? 2 : flying ? 2.5F : warning ? 0.6F : 1);
        if (habitAt < 0) {
            habitAt = in + every * (0.3F + 0.9F * Wingbeat.roll(now.seed, habits * 7 + 3));
            return;
        }
        if (in < habitAt || busy()) return;
        float pick = Wingbeat.roll(now.seed ^ 0x5bd1, habits++);
        call(asleep ? "dream" : flying ? pick < 0.6F ? "look_back" : "shake_off"
                : warning ? pick < 0.4F ? "stamp" : pick < 0.75F ? "snap" : "tail_slap" : nature.habits.get(Math.min(nature.habits.size() - 1, (int) (pick * nature.habits.size()))));
        habitAt = -1;
    }

    static float toward(float v, float to, float dt, float rate) {
        return v + (to - v) * (1 - (float) Math.exp(-dt * rate));
    }

    static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    /** 0 at a, 1 at b, smooth between. */
    static float ramp(float a, float b, float v) {
        float u = clamp((v - a) / (b - a), 0, 1);
        return u * u * (3 - 2 * u);
    }

    /** Every clip name this may ask for ({@code calls}: what the creature itself {@link #call}s), so a test can check that a dragon's file holds them all. */
    public static List<String> names(Nature nature, List<String> calls) {
        List<String> all = new ArrayList<>(List.of("death", "resummon", "land", "perch_idle", "takeoff", "lie_down", "rest_curled", "wake_up", "rest_watch", "alert", "warn",
                "walk", "fly", "fly_tired", "hover", "glide", "dive", "bank_left", "bank_right", "climb", "sink", "gather", "crystal_heal", "breath", "breath_hold", "roar",
                "notice", "dream", "look_back", "shake_off", "brake", "stamp", "snap", "tail_slap"));
        all.addAll(nature.habits);
        all.addAll(calls);
        return all;
    }
}
