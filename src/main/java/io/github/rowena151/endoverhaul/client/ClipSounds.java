package io.github.rowena151.endoverhaul.client;

import com.google.common.collect.MapMaker;
import io.github.rowena151.endoverhaul.sound.ClipPeaks;
import io.github.rowena151.endoverhaul.sound.ClipTable;
import io.github.rowena151.endoverhaul.sound.SmallTable.Kind;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.loading.math.MathValue;

/**
 * Sounds a creature's one-off clips as they play on screen ({@link ClipTable}): the small sound comes on the moment the
 * clip moves most, read from the clip itself. {@link SmallSounds} plays it, if the creature is among those heard.
 */
final class ClipSounds {
    private ClipSounds() {}

    /** Radians a pixel's shift, or a tenth of its size, counts for beside a turn. */
    private static final float SHIFTED = 0.06F, GROWN = 2;
    /** Seconds after its moment that a sound may still start: longer than a slow frame, shorter than what looks late. */
    private static final float LATE = 0.25F;
    /** Seconds a yawn's breath begins before the jaw is at its widest. */
    private static final float YAWNS = 0.6F;

    /** By controller, or by the clip itself for one laid over a dragon's motion ({@link #begun}). */
    private static final DataTicket<Map<Object, Playing>> PLAYING = ticket();

    /** Sounds of a clip, {@code at} in seconds. By the very clip: a resource reload makes new ones. */
    private record Heard(ClipTable.Cue cue, float[] at) {}

    private static final Heard NOTHING = new Heard(null, new float[0]);
    private static final Map<Animation, Heard> CLIPS = new MapMaker().weakKeys().makeMap();

    private static final class Playing {
        Animation clip;
        float time, seen = -1;
        int next;

        void play(@Nullable Animation now) {
            if (now == clip) return;
            clip = now;
            time = 0;
            seen = -1;
            next = 0;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static DataTicket<Map<Object, Playing>> ticket() {
        return new DataTicket("endoverhaul_clip_sounds", Map.class);
    }

    /** The clips have posed {@code e}'s model for this frame. */
    static void pose(Entity e, AnimatableManager<?> manager, float partialTick) {
        Map<Object, Playing> all = manager.getData(PLAYING);
        if (all == null) manager.setData(PLAYING, all = new IdentityHashMap<>());
        float now = ((e.tickCount % 24000) + partialTick) / 20F;
        all.entrySet().removeIf(o -> o.getKey() instanceof Animation && sound(e, o.getValue(), now, 1));
        for (AnimationController<?> c : manager.getAnimationControllers().values()) {
            Playing p = all.computeIfAbsent(c, k -> new Playing());
            var current = c.getAnimationState() == AnimationController.State.RUNNING ? c.getCurrentAnimation() : null;
            // what is queued to go round is a pose; an idle variant is a moment, even one whose file repeats it till its turn is over
            p.play(current == null || current.loopType() == Animation.LoopType.LOOP ? null : current.animation());
            sound(e, p, now, (float) c.getAnimationSpeed());
            if (p.clip != null && p.clip.loopType() == Animation.LoopType.LOOP && p.time >= p.clip.length() / 20) { // again
                p.time %= (float) (p.clip.length() / 20);
                p.next = 0;
            }
        }
    }

    /** {@code clip} (null: none) starts {@code from} seconds in, over a dragon's own motion, which no controller plays; below zero it is broken off. */
    static void begun(AnimatableManager<?> manager, @Nullable Animation clip, float from) {
        if (clip == null) return;
        Map<Object, Playing> all = manager.getData(PLAYING);
        if (all == null) manager.setData(PLAYING, all = new IdentityHashMap<>());
        Playing p = new Playing();
        p.play(clip);
        p.time = from;
        if (from < 0) all.remove(clip);
        else all.put(clip, p);
    }

    /** Moves {@code p} on to {@code now} and sounds what it has come to; true once nothing of it is left to hear. */
    private static boolean sound(Entity e, Playing p, float now, float speed) {
        if (p.seen >= 0) p.time += Math.max(0, now - p.seen) * speed;
        p.seen = now;
        if (p.clip == null) return true;
        Heard h = CLIPS.computeIfAbsent(p.clip, ClipSounds::listen);
        for (; p.next < h.at.length && p.time >= h.at[p.next]; p.next++)
            if (p.time - h.at[p.next] < LATE) SmallSounds.cue(e, h.cue);
        return p.next >= h.at.length;
    }

    private static Heard listen(Animation clip) {
        ClipTable.Cue cue = ClipTable.of(clip.name().substring(clip.name().lastIndexOf('.') + 1));
        if (cue == null) return NOTHING;
        float gape = cue == ClipTable.YAWN ? widest(clip) : -1;
        if (gape >= 0) return new Heard(cue, new float[] {Math.max(0, gape - YAWNS)});
        float[] motion = new float[Math.max(1, (int) Math.ceil(clip.length() / 20 / ClipPeaks.STEP))];
        for (BoneAnimation b : clip.boneAnimations()) {
            add(motion, b.rotationKeyFrames(), 1);
            add(motion, b.positionKeyFrames(), SHIFTED);
            add(motion, b.scaleKeyFrames(), GROWN);
        }
        List<Float> peaks = ClipPeaks.of(motion, cue.first() ? 8 : cue.most());
        if (cue.first() && peaks.size() > cue.most()) peaks = peaks.subList(0, cue.most());
        float[] at = new float[peaks.size()];
        float swell = cue.kind() == Kind.SHIFT || cue.kind() == Kind.BREATH ? 0.2F : 0.05F; // these come in slowly: begun a little before
        for (int i = 0; i < at.length; i++) at[i] = Math.max(0, peaks.get(i) - swell);
        return new Heard(cue, at);
    }

    /** When {@code clip} opens the jaw (or lips) widest, in seconds; -1 if it has none that moves. */
    private static float widest(Animation clip) {
        float at = -1;
        double most = 0;
        for (BoneAnimation b : clip.boneAnimations()) {
            if (!b.boneName().equals("jaw") && !b.boneName().startsWith("lip_")) continue;
            for (var turn : List.of(b.rotationKeyFrames().xKeyframes(), b.rotationKeyFrames().zKeyframes())) {
                float t = 0;
                for (Keyframe<MathValue> k : turn) {
                    t += (float) k.length() / 20;
                    if (k.endValue().isMutable() || Math.abs(k.endValue().get()) <= most) continue;
                    most = Math.abs(k.endValue().get());
                    at = t;
                }
            }
        }
        return at;
    }

    private static void add(float[] motion, KeyframeStack<Keyframe<MathValue>> stack, float weight) {
        add(motion, stack.xKeyframes(), weight);
        add(motion, stack.yKeyframes(), weight);
        add(motion, stack.zKeyframes(), weight);
    }

    private static void add(float[] motion, List<Keyframe<MathValue>> frames, float weight) {
        float t = 0;
        for (Keyframe<MathValue> k : frames) {
            float end = t + (float) k.length() / 20;
            if (!k.startValue().isMutable() && !k.endValue().isMutable()) ClipPeaks.add(motion, t, end, (float) (k.endValue().get() - k.startValue().get()) * weight);
            t = end;
        }
    }
}
