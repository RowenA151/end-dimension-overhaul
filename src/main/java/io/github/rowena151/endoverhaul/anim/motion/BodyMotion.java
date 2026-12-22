package io.github.rowena151.endoverhaul.anim.motion;

/** Something that works out a creature's whole pose from what it is up to, {@code N}, frame by frame. */
public interface BodyMotion<N> {
    MotionRig rig();

    /** Lays a one-shot over whatever it is doing. */
    void call(String name);

    /** The one-shots begun since last asked, its own small habits among them. */
    java.util.List<String> begun();

    /** Works out this frame. The same moment asked for twice gives the same pose. */
    void update(N now);

    /** The pose to draw: nine numbers a bone (see {@link MotionClip}). */
    float[] pose();
}
