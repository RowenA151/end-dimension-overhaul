package io.github.rowena151.endoverhaul.anim.motion;

import static io.github.rowena151.endoverhaul.anim.motion.DragonMotion.clamp;
import static io.github.rowena151.endoverhaul.anim.motion.DragonMotion.ramp;
import static io.github.rowena151.endoverhaul.anim.motion.DragonMotion.toward;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What a Wyrm's long body does. Its spine is not in the clips: each link points the way the head went when it was there, so
 * a turn, a climb or a roll runs down the body as it swims through it, with a swimmer's wave over that. The clips
 * hold the rest (legs, jaws, whiskers), whatever it does lying down, and what it does over all that; {@link Mover} joins them
 * up. Pure maths (no Minecraft types).
 */
public final class SerpentMotion implements BodyMotion<SerpentMotion.Now> {
    /** What it is doing: swimming, after somebody, drawn back to strike, going along the ground, lying coiled, getting up. */
    public enum Stance { SWIM, HUNT, REAR, SLITHER, CURL, WAKE, FALL, DEATH }

    /**
     * One frame's facts.
     *
     * @param time    seconds, only going forward (a step back starts it afresh)
     * @param yaw     where it heads, degrees (+ to its right)
     * @param speed   blocks a second over the ground, {@code climb} upward
     * @param carried whether somebody rides it: it keeps its back still for them
     * @param age     seconds since it began to die
     * @param held    a clip to show instead of all this, or null (the screenshot tour)
     */
    public record Now(float time, int seed, Stance stance, float yaw, float speed, float climb, boolean carried, float age, String held) {}

    /**
     * What tells one from another.
     *
     * @param links  how many links its body has, {@code link} blocks each
     * @param wave   blocks from one crest of its swimming to the next, {@code sway} degrees to each side at speed
     * @param idle   blocks a second the wave runs down it when it hangs still
     * @param cruise blocks a second at which it swims in earnest
     * @param quick  how much faster than a grown dragon's its loose parts answer
     * @param manners what it does about somebody near
     */
    public record Nature(int links, float link, float wave, float sway, float idle, float cruise, float quick, List<String> habits, float habitEvery, List<String> manners) {
        public Nature(int links, float link, float wave, float sway, float idle, float cruise, float quick, List<String> habits, float habitEvery) {
            this(links, link, wave, sway, idle, cruise, quick, habits, habitEvery, List.of());
        }
    }

    private static final float RAD = (float) (Math.PI / 180), TURN = (float) (2 * Math.PI);
    /** The most one link bends on the one before it, degrees. */
    private static final float BEND = 21;
    /** Blocks between two marks on the way it came, and how many are kept. */
    private static final float STEP = 0.05F;
    private static final int MARKS = 320;
    /** Seconds in a stance, for one that began unseen. */
    private static final float SETTLED = 60;
    /** Seconds one roll about its own length takes. */
    private static final float ROLL = 2.2F;

    /** How each part of it hangs on (bone name prefixes, first match). The later the link, the later it changes its mind. */
    public static List<MotionRig.Feel> feel(Nature nature) {
        float q = nature.quick;
        List<MotionRig.Feel> all = new ArrayList<>();
        for (int i = nature.links; i > 0; i--) all.add(new MotionRig.Feel("body_" + i, (0.13F + 0.24F * i / nature.links) / q, 0, 1)); // body_12 before body_1
        for (Object[] f : new Object[][] {{"tail_tip", 0.4F, 2.4F, 0.5F}, {"tail_fan", 0.42F, 2.2F, 0.4F}, {"neck_1", 0.13F, 0F, 1F}, {"neck", 0.15F, 7F, 0.7F}, {"head", 0.17F, 7F, 0.65F},
                {"jaw", 0.09F, 0F, 1F}, {"eye", 0.05F, 0F, 1F}, {"lip", 0.08F, 0F, 1F}, {"tongue", 0.12F, 0F, 1F}, {"throat", 0.16F, 4F, 0.4F}, {"frill_tip", 0.16F, 3.4F, 0.34F},
                {"frill", 0.12F, 4.2F, 0.4F}, {"crest", 0.15F, 4.4F, 0.4F}, {"spine", 0.15F, 4.6F, 0.4F}, {"fin", 0.2F, 3.4F, 0.45F}, {"beard", 0.2F, 2.6F, 0.32F}, {"mane", 0.2F, 2.8F, 0.34F},
                {"whisker", 0.22F, 2.3F, 0.32F}, {"barbel", 0.2F, 2.6F, 0.32F}, {"brow", 0.13F, 5F, 0.5F}, {"foreleg_foot", 0.16F, 5F, 0.5F}, {"hindleg_foot", 0.18F, 5F, 0.5F}, {"foreleg_low", 0.14F, 6F, 0.6F}, {"hindleg_low", 0.16F, 6F, 0.6F}})
            all.add(new MotionRig.Feel((String) f[0], (float) f[1] / q, (float) f[2] * q, (float) f[3]));
        return all;
    }

    /** What it does only lying down: laid over anything else these open eyes that are not shut. */
    private static final List<String> LYING = List.of("peer", "dream");
    /** The most an eye may open. */
    private static final float WIDE = 0.12F;

    private final Function<String, MotionClip> clips;
    private final Nature nature;
    private final MotionRig rig;
    private final Mover mover;
    private final Overlays overlays;
    private final int root, neck, head;
    private final int[] body, spine, finLeft, finRight;

    private float last = Float.NaN;
    private Stance stance;
    private String shown = "";
    private float in, at;
    private float habitAt = -1;
    private int habits;

    /** Marks on the way it came, newest at {@code mark}: heading, pitch and roll, degrees. {@code gone} blocks since the newest. */
    private final float[] headings = new float[MARKS], pitches = new float[MARKS], rolls = new float[MARKS];
    private int mark;
    private float gone;
    /** The way it heads now, never wrapped, and as last told; how fast it goes, smoothed; how hard it turns, degrees a second. */
    private float heading, told, pitch, roll, speed, climb, turning;
    /** Turns about its own length begun, and seconds left of this one. */
    private float rolled, rolling;
    /** Where its wave is from side to side, up and down, and the ripple of its fins (turns); how much of each there is, of the path it follows, and of its anger. */
    private float phase, dip, ripple, sway, aloft, follow, anger, fast;

    public SerpentMotion(MotionRig rig, Function<String, MotionClip> clips, Nature nature) {
        this.rig = rig;
        this.clips = clips;
        this.nature = nature;
        mover = new Mover(rig);
        overlays = new Overlays(clips, nature.habits, nature.manners);
        root = rig.bones.indexOf("root");
        neck = rig.bones.indexOf("neck_1");
        head = rig.bones.indexOf("head");
        int n = nature.links + 1; // and the tail's end
        body = new int[n];
        spine = new int[n];
        finLeft = new int[n];
        finRight = new int[n];
        for (int i = 0; i < n; i++) {
            body[i] = rig.bones.indexOf(i < nature.links ? "body_" + (i + 1) : "tail_tip");
            spine[i] = rig.bones.indexOf("spine_" + (i + 1));
            finLeft[i] = rig.bones.indexOf("fin_left_" + (i + 1));
            finRight[i] = rig.bones.indexOf("fin_right_" + (i + 1));
        }
    }

    @Override
    public MotionRig rig() {
        return rig;
    }

    @Override
    public float[] pose() {
        return mover.out();
    }

    /** {@inheritDoc} "spin" is a roll about its own length, which runs down it like any other turn. */
    @Override
    public void call(String name) {
        if (name.equals(LEAVE_OFF)) {
            overlays.dropHabits();
            return;
        }
        if (name.equals("spin")) {
            if (rolling <= 0 && follow > 0.6F) rolling = ROLL;
            return;
        }
        if (name.equals("bite") || name.equals("reel")) overlays.cut("lunge"); // the dive ends in one or the other
        overlays.call(name);
    }

    @Override
    public List<Begun> begun() {
        return overlays.begun();
    }

    @Override
    public void update(Now now) {
        float dt = Float.isNaN(last) ? 0 : now.time - last;
        if (dt == 0 && !Float.isNaN(last)) return;
        boolean fresh = Float.isNaN(last) || dt < 0 || dt > 2;
        float gap = Float.isNaN(last) ? 0 : Math.max(0, dt); // its clocks run on while nobody looks
        last = now.time;
        mover.begin(fresh ? -1 : dt);
        dt = fresh ? 0 : Math.min(dt, 0.6F);
        if (now.stance != stance) {
            boolean first = stance == null;
            stance = now.stance;
            in = fresh ? SETTLED : 0; // come upon already doing it
            habitAt = -1;
            if (stance == Stance.WAKE && !fresh) overlays.began("wake", 0);
            if (!first) overlays.dropHabits();
            if (stance != Stance.HUNT && stance != Stance.REAR) overlays.drop("lunge"); // a dive broken off
            if (stance != Stance.CURL) for (String s : LYING) overlays.drop(s);
        }
        in += gap;
        at += gap;
        swim(now, dt, fresh);
        if (now.held != null) {
            show(now.held);
            for (String part : now.held.split("\\+")) loop(part, at, 1);
            overlays.clear();
        } else base(now);
        mover.settle();
        if (now.held == null || upright(now.held)) bend(mover.pose());
        if (now.held == null) over(now, dt);
        for (int i = 0; i < rig.size(); i++) if (rig.bones.get(i).startsWith("eye")) mover.pose()[i * 9 + 7] = Math.min(WIDE, mover.pose()[i * 9 + 7]);
        mover.finish();
    }

    /** A clip of the tour's that is made to have the spine moving under it. */
    private static boolean upright(String held) {
        return held.contains("hover") || held.contains("swim") || held.contains("hunt") || held.contains("slither");
    }

    // ---- the spine ----

    private void swim(Now now, float dt, boolean fresh) {
        float turned = fresh ? 0 : (now.yaw - told) % 360;
        turned = turned > 180 ? turned - 360 : turned < -180 ? turned + 360 : turned;
        told = now.yaw;
        heading = fresh ? now.yaw : heading + turned;
        float ease = fresh ? 1 : dt, much = fresh ? 1000 : 1;
        speed = toward(speed, now.speed, ease, 5 * much);
        climb = toward(climb, now.climb, ease, 5 * much);
        turning = toward(turning, dt > 0 ? turned / dt : 0, ease, 3.5F * much);
        boolean loose = now.stance == Stance.SWIM || now.stance == Stance.HUNT || now.stance == Stance.SLITHER || now.stance == Stance.REAR
                || now.stance == Stance.WAKE && in > 0.7F;
        follow = toward(follow, loose ? 1 : now.stance == Stance.FALL ? 0.5F : 0, ease, (loose ? 1.6F : 2.6F) * much);
        fast = toward(fast, ramp(nature.cruise * 0.12F, nature.cruise, now.speed), ease, 2.2F * much);
        anger = toward(anger, now.stance == Stance.HUNT ? 1 : now.stance == Stance.REAR ? 1.25F : 0, ease, 3 * much);
        boolean ground = now.stance == Stance.SLITHER;
        float want = now.stance == Stance.REAR ? 0.25F : ground ? 0.25F + 1.1F * ramp(0.05F, 0.8F, now.speed) : 0.5F + 0.5F * fast;
        sway = toward(sway, want * (now.carried && !ground ? 0.55F : 1), ease, 2 * much);
        aloft = toward(aloft, ground || now.stance == Stance.REAR ? 0 : now.carried ? 0.4F : 1, ease, 2.5F * much);
        float steep = ground ? 0.6F : 0.5F + nature.idle; // hardly moving, a little rise is not a steep climb
        float most = now.carried ? 30 : 62; // whoever rides it sits level, so it stays near it
        pitch = toward(pitch, clamp((float) Math.toDegrees(Math.atan2(climb, Math.max(steep, speed))), -most, most), ease, 4 * much);
        if (rolling > 0) {
            float was = rolling / ROLL;
            rolling = Math.max(0, rolling - dt * (loose ? 1 : 1.6F)); // it brings one it is in the middle of to its end
            rolled += 360 * (ramp(0, 1, was) - ramp(0, 1, rolling / ROLL));
            if (rolling == 0) { // right way up again: a whole turn is none
                rolled = 0;
                for (int i = 0; i < MARKS; i++) rolls[i] -= 360;
            }
        }
        float lean = ground ? 0 : clamp(turning * 0.22F, -28, 28) * (now.carried ? 0.4F : 1);
        roll = toward(roll, lean, ease, 3 * much);

        phase += dt * (nature.idle + speed * 1.2F) / nature.wave;
        phase -= (float) Math.floor(phase);
        dip += dt * (nature.idle * 0.7F + speed * 0.7F) / nature.wave;
        dip -= (float) Math.floor(dip);
        ripple += dt * (0.9F + 0.22F * speed + 0.5F * anger) * nature.quick * 0.7F;
        ripple -= (float) Math.floor(ripple);

        if (fresh || follow < 0.02F) { // nothing behind it to follow: it lies as the clip has it
            if (fresh) rolled = rolling = 0;
            java.util.Arrays.fill(headings, heading);
            java.util.Arrays.fill(pitches, pitch);
            java.util.Arrays.fill(rolls, roll + rolled);
            gone = 0;
            return;
        }
        // what is behind it goes where it went; hanging still, it draws slowly into line
        gone += dt * Math.max(speed, nature.idle * 0.8F);
        while (gone >= STEP) {
            gone -= STEP;
            mark = (mark + 1) % MARKS;
            headings[mark] = heading;
            pitches[mark] = pitch;
            rolls[mark] = roll + rolled;
        }
    }

    /** What {@code marks} says of the place {@code back} blocks behind its shoulders, where it is {@code here} now. */
    private float along(float[] marks, float here, float back) {
        if (back <= gone) return here + (marks[mark] - here) * (gone <= 0 ? 0 : back / gone);
        float x = Math.min((back - gone) / STEP, MARKS - 2);
        int i = (int) x;
        float a = marks[Math.floorMod(mark - i, MARKS)], b = marks[Math.floorMod(mark - i - 1, MARKS)];
        return a + (b - a) * (x - i);
    }

    private static float soft(float bend) {
        return BEND * (float) Math.tanh(bend / BEND);
    }

    /** Bends the spine. A clip file's x and y come out of GeckoLib the other way round, so theirs are taken off. */
    private void bend(float[] pose) {
        float w = follow, leans = roll + rolled;
        add(pose, root, 2, -rolled - roll * w); // a roll is never half taken
        if (w < 0.001F) return;
        add(pose, root, 0, pitch * w);
        float h0 = heading, p0 = pitch, r0 = leans, s0 = 0, v0 = 0;
        for (int i = 0; i < body.length; i++) {
            float back = (i + 0.5F) * nature.link, u = i / (float) nature.links;
            float h = along(headings, heading, back), p = along(pitches, pitch, back), r = along(rolls, leans, back);
            float grow = 0.25F + 0.95F * (float) Math.sqrt(u);
            float s = nature.sway * sway * grow * (float) Math.sin(TURN * (phase - back / nature.wave));
            // it rises and dips along its length too, most of all when it only hangs in the air
            float v = 13 * sway * (1.5F - fast) * aloft * grow * (float) Math.sin(TURN * (dip - back / (nature.wave * 1.25F)));
            float side = soft(h - h0 + s - s0), up = soft(p - p0 + v - v0);
            add(pose, body[i], 1, -side * w);
            add(pose, body[i], 0, up * w);
            add(pose, body[i], 2, -clamp(r - r0, -40, 40) * w);
            h0 = h;
            p0 = p;
            r0 = r;
            s0 = s;
            v0 = v;
            // its scales open on the outside of a bend, and all together when it is angry
            float open = Math.min(26, Math.abs(side) * 0.9F) + 24 * anger * (0.8F + 0.2F * (float) Math.sin(TURN * (ripple - u * 1.5F)));
            add(pose, spine[i], 0, -open * w);
            float fin = (9 + 13 * sway) * (0.6F + 0.4F * (float) Math.sin(Math.PI * u)) * (float) Math.sin(TURN * (ripple - i * 0.16F));
            add(pose, finLeft[i], 2, (fin - 7 * anger) * w);
            add(pose, finRight[i], 2, -(fin - 7 * anger) * w);
        }
        // the neck gives a little against the wave, and the head hangs level at the end of it
        float nod = nature.sway * sway * 0.22F * (float) Math.sin(TURN * (phase + 0.1F));
        add(pose, neck, 1, nod * w);
        add(pose, head, 1, -nod * 0.9F * w);
        add(pose, head, 0, -pitch * 0.25F * w);
        add(pose, head, 2, clamp(roll, -28, 28) * 0.6F * w);
    }

    private static void add(float[] pose, int bone, int axis, float degrees) {
        if (bone >= 0) pose[bone * 9 + axis] += degrees * RAD;
    }

    // ---- the clips ----

    private void show(String move) {
        if (move.equals(shown)) return;
        if (!shown.isEmpty()) mover.turned();
        shown = move;
        at = 0;
    }

    private void loop(String name, float t, float weight) {
        MotionClip c = clips.apply(name);
        if (c != null && weight > 0.001F) c.addLoop(t, weight, mover.pose());
    }

    private void once(String name, float t) {
        MotionClip c = clips.apply(name);
        if (c != null) c.add(Math.min(t, c.length()), 1, mover.pose());
    }

    private void base(Now now) {
        MotionClip c;
        switch (now.stance) {
            case DEATH -> {
                show("death");
                once("death", now.age);
            }
            case CURL -> {
                c = clips.apply("coil");
                if (c != null && in < c.length()) {
                    show("coil");
                    once("coil", in);
                } else {
                    show("curl");
                    loop("curl", at, 1);
                }
            }
            case FALL -> {
                show("fall");
                loop("fall", at, 1);
            }
            case SLITHER -> {
                show("slither");
                loop("slither", at, 1);
            }
            default -> {
                c = clips.apply("wake");
                if (now.stance == Stance.WAKE && c != null && in < c.length()) {
                    show("wake");
                    once("wake", in);
                    return;
                }
                show("flight");
                float hunts = clamp(anger, 0, 1);
                loop("hover", at, (1 - fast) * (1 - hunts));
                loop("swim", at, fast * (1 - hunts));
                loop("hunt", at, hunts);
            }
        }
    }

    private void over(Now now, float dt) {
        overlays.hold("carry", now.carried && now.stance != Stance.DEATH, dt, 2.5F);
        overlays.hold("rear", now.stance == Stance.REAR, dt, 7);
        habit(now);
        boolean alive = now.stance != Stance.DEATH;
        overlays.lay(dt, mover.pose(), (clip, w) -> w, clip -> alive);
    }

    /** Hanging about, every so often it does one of the small things it does; under way, now and then a roll. Asleep, it dreams. */
    private void habit(Now now) {
        boolean asleep = now.stance == Stance.CURL && in > 8;
        if (now.stance != Stance.SWIM && !asleep) return;
        float every = nature.habitEvery * (asleep ? 2 : now.carried ? 3 : 1);
        if (habitAt < 0) {
            habitAt = in + every * (0.3F + 0.9F * Wingbeat.roll(now.seed, habits * 7 + 3));
            return;
        }
        if (in < habitAt || overlays.busy()) return;
        float pick = Wingbeat.roll(now.seed ^ 0x5bd1, habits++);
        if (asleep) call("dream");
        else if (fast > 0.35F) call(pick < 0.4F && !now.carried ? "spin" : "look_back");
        else call(nature.habits.get(Math.min(nature.habits.size() - 1, (int) (pick * nature.habits.size()))));
        habitAt = -1;
    }

    /** Every clip name this may ask for ({@code calls}: what the creature itself {@link #call}s), so a test can check that its file holds them all. */
    public static List<String> names(Nature nature, List<String> calls) {
        List<String> all = new ArrayList<>(List.of("death", "coil", "curl", "wake", "slither", "hover", "swim", "dream", "look_back"));
        all.addAll(nature.habits);
        all.addAll(nature.manners);
        all.addAll(calls);
        all.remove("spin");
        return all;
    }
}
