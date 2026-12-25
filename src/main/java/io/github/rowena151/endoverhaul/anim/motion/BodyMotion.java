package io.github.rowena151.endoverhaul.anim.motion;

/** Something that works out a creature's whole pose from what it is up to, {@code N}, frame by frame. */
public interface BodyMotion<N> {
    MotionRig rig();

    /** What {@link #call} is told when somebody it was minding is no longer worth it: it leaves off what it was at for them. */
    String LEAVE_OFF = "leave_off";

    /** Lays a one-shot over whatever it is doing. */
    void call(String name);

    /** A one-shot that starts, {@code from} seconds into its clip; or is broken off, if that is below zero. */
    record Begun(String clip, float from) {}

    /** The one-shots begun or broken off since last asked, its own small habits among them. */
    java.util.List<Begun> begun();

    /** Works out this frame. The same moment asked for twice gives the same pose. */
    void update(N now);

    /** The pose to draw: nine numbers a bone (see {@link MotionClip}). */
    float[] pose();
}
