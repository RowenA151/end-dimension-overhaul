package io.github.rowena151.endoverhaul.anim.motion;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The clips laid over what a body is doing: blows and voices played once, poses held for as long as they are wanted, and
 * small habits, which give way to anything else. Pure maths.
 */
final class Overlays {
    /** Seconds in which it leaves off what it was in the middle of. */
    private static final float BREAK_OFF = 0.45F;
    /** Seconds a one-shot takes to come in. */
    private static final float COME_IN = 0.05F;

    private static final class Overlay {
        final MotionClip clip;
        final float strength;
        /** Kept up while asked for (a loop), or gone when it ends. */
        final boolean held;
        float t, weight;
        boolean wanted = true;
        /** A one-shot broken off: seconds since, and how strongly it lay then. */
        float broken = -1, from, off = BREAK_OFF;

        Overlay(MotionClip clip, float strength, boolean held) {
            this.clip = clip;
            this.strength = strength;
            this.held = held;
        }
    }

    /** How strongly a held clip lies now, given the weight it has eased to. */
    interface Share {
        float of(String clip, float weight);
    }

    private final Function<String, MotionClip> clips;
    /** What it does for no reason, and what it does about somebody near ({@code alive/antic}): both give way, but only the second is worth leaving off the first for. */
    private final List<String> habits, manners;
    private final List<Overlay> all = new ArrayList<>();
    private List<BodyMotion.Begun> begun = new ArrayList<>();

    Overlays(Function<String, MotionClip> clips, List<String> habits, List<String> manners) {
        this.clips = clips;
        this.habits = habits;
        this.manners = manners;
    }

    /** Lays a one-shot over whatever it is doing. A second blow of the same kind close on the first is weaker. */
    void call(String name) {
        MotionClip clip = clips.apply(name);
        if (clip == null) return;
        float strength = 1;
        for (Overlay o : all) {
            if (o.held || o.clip != clip) continue;
            if (o.t < 0.2F) return;
            if (o.t < clip.length() * 0.7F) strength = 0.55F;
        }
        if (!habits.contains(name)) dropHabits(); // it leaves off what it was at, or the two poses add up
        all.add(new Overlay(clip, strength, false));
        began(name, 0);
    }

    /** A one-shot starts, here or as the body's own pose ({@link BodyMotion.Begun}). */
    void began(String name, float from) {
        begun.add(new BodyMotion.Begun(name, from));
    }

    /** Those begun since last asked. */
    List<BodyMotion.Begun> begun() {
        if (begun.isEmpty()) return List.of();
        List<BodyMotion.Begun> now = begun;
        begun = new ArrayList<>();
        return now;
    }

    /** What it was about to do of its own accord, or to be seen, it leaves. */
    void dropHabits() {
        dropIdling();
        for (Overlay o : all) if (!o.held && manners.contains(o.clip.name())) o.wanted = false;
    }

    /** Only what it did for no reason. */
    void dropIdling() {
        for (Overlay o : all) if (!o.held && habits.contains(o.clip.name())) o.wanted = false;
    }

    /** Whether it is in the middle of something it does about somebody. */
    boolean minding() {
        for (Overlay o : all) if (!o.held && o.wanted && manners.contains(o.clip.name())) return true;
        return false;
    }

    /** One blow ends in another: {@code name} makes way at once, in the time the next takes to come in. */
    void cut(String name) {
        for (Overlay o : all) if (!o.held && o.wanted && o.clip.name().equals(name)) {
            o.wanted = false;
            o.off = COME_IN;
        }
    }

    /** Leaves off a one-shot that no longer fits. */
    void drop(String name) {
        for (Overlay o : all) if (!o.held && o.clip.name().equals(name)) o.wanted = false;
    }

    boolean busy() {
        for (Overlay o : all) if (!o.held) return true;
        return false;
    }

    void hold(String name, boolean want, float dt, float ease) {
        Overlay found = null;
        for (Overlay o : all) if (o.held && o.clip.name().equals(name)) found = o;
        if (found == null) {
            MotionClip clip = want ? clips.apply(name) : null;
            if (clip == null) return;
            all.add(found = new Overlay(clip, 1, true));
        }
        found.wanted = want;
        found.weight = DragonMotion.toward(found.weight, want ? 1 : 0, dt, ease);
    }

    void clear() {
        all.clear();
    }

    /** Lays them all over {@code pose}. {@code spare}: which one-shots may go on. */
    void lay(float dt, float[] pose, Share share, Predicate<String> spare) {
        for (int i = all.size() - 1; i >= 0; i--) {
            Overlay o = all.get(i);
            o.t += dt;
            if (o.held) {
                if (!o.wanted && o.weight < 0.004F) all.remove(i);
                else o.clip.layLoop(o.t, share.of(o.clip.name(), o.weight), pose);
                continue;
            }
            boolean on = o.wanted && spare.test(o.clip.name());
            if (on) {
                o.weight = Math.min(1, o.weight + dt / COME_IN);
            } else {
                if (o.broken < 0) {
                    o.broken = 0;
                    began(o.clip.name(), -1);
                    o.from = o.weight;
                } else o.broken += dt;
                o.weight = o.from * (1 - DragonMotion.ramp(0, o.off, o.broken)); // let go of gently at first
            }
            float tail = Math.min(1, (o.clip.length() - o.t) / 0.12F);
            if (tail <= 0 || !on && o.weight < 0.004F) {
                all.remove(i);
                continue;
            }
            o.clip.lay(o.t, o.weight * tail * o.strength, pose);
        }
    }
}
