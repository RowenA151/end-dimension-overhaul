package io.github.rowena151.endoverhaul.client;

import java.util.AbstractList;
import java.util.List;
import java.util.RandomAccess;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeLocation;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;

/**
 * One axis of a bone's moves as plain numbers. GeckoLib keeps five objects for every keyframe of every axis: our creatures' six million took 690 MB, and are about
 * 46 MB like this. Each keyframe is made again when it is asked for, as GeckoLib's own but for rounding, and {@link #at} finds the one a moment falls in by halving
 * instead of going through them all.
 *
 * <p>{@link ClipReader} makes these from our own files, {@code mixin/PackedFramesMixin} from any other; keyframes with formulas or an easing of another kind stay as GeckoLib made them.
 */
public final class PackedFrames extends AbstractList<Keyframe<MathValue>> implements RandomAccess {
    /** When each keyframe ends, in ticks; one array for the three axes. */
    private final float[] ends;
    /** What each keyframe ends on; a single number if it is the same all along. */
    private final float[] values;
    private final boolean spline;
    /** The one asked for last: a clip stays in one keyframe for several frames of the game. */
    private Made made;

    private record Made(int index, Keyframe<MathValue> frame) {}

    private PackedFrames(float[] ends, float[] values, boolean spline) {
        this.ends = ends;
        this.values = values;
        this.spline = spline;
    }

    /** The same moves packed, or {@code stack} itself where they can't be. */
    public static KeyframeStack<Keyframe<MathValue>> pack(KeyframeStack<Keyframe<MathValue>> stack) {
        List<Keyframe<MathValue>> x = stack.xKeyframes(), y = stack.yKeyframes(), z = stack.zKeyframes();
        int n = x.size();
        if (n == 0 || y.size() != n || z.size() != n || x instanceof PackedFrames) return stack;
        float[] ends = new float[n];
        double end = 0;
        for (int i = 0; i < n; i++) {
            double length = x.get(i).length();
            if (!(length >= 0) || y.get(i).length() != length || z.get(i).length() != length) return stack;
            ends[i] = (float) (end += length);
        }
        PackedFrames px = axis(x, ends), py = axis(y, ends), pz = axis(z, ends);
        return px == null || py == null || pz == null ? stack : new KeyframeStack<>(px, py, pz);
    }

    /** One axis from its numbers, which it keeps; {@code ends} is shared by the three. */
    static PackedFrames of(float[] ends, float[] values, boolean spline) {
        boolean still = true;
        for (float v : values) still &= v == values[0];
        return new PackedFrames(ends, still ? new float[] {values[0]} : values, spline);
    }

    private static PackedFrames axis(List<Keyframe<MathValue>> frames, float[] ends) {
        int n = frames.size();
        EasingType easing = frames.get(n - 1).easingType();
        if (easing != EasingType.LINEAR && easing != EasingType.CATMULLROM) return null;
        boolean spline = easing == EasingType.CATMULLROM;
        float[] values = new float[n];
        for (int i = 0; i < n; i++) {
            Keyframe<MathValue> k = frames.get(i);
            if (k.easingType() != easing || !(k.startValue() instanceof Constant start) || !(k.endValue() instanceof Constant stop)) return null;
            if (start.value() != value(frames, Math.max(0, i - 1))) return null;
            if (spline ? k.easingArgs().size() != 2 || !(k.easingArgs().get(0) instanceof Constant a) || !(k.easingArgs().get(1) instanceof Constant b)
                    || a.value() != (i < 2 ? start.value() : value(frames, i - 2)) || b.value() != value(frames, Math.min(n - 1, i + 1)) : !k.easingArgs().isEmpty()) return null;
            values[i] = (float) stop.value();
        }
        return of(ends, values, spline);
    }

    private static double value(List<Keyframe<MathValue>> frames, int i) {
        return frames.get(i).endValue().get();
    }

    private Constant value(int i) {
        return new Constant(values[values.length == 1 ? 0 : Math.clamp(i, 0, values.length - 1)]);
    }

    @Override
    public Keyframe<MathValue> get(int i) {
        Made m = made;
        if (m != null && m.index == i) return m.frame;
        double length = i == 0 ? ends[0] : (double) ends[i] - ends[i - 1];
        Constant end = value(i), start = values.length == 1 ? end : value(i - 1);
        Keyframe<MathValue> k = spline
                ? new Keyframe<>(length, start, end, EasingType.CATMULLROM, values.length == 1 ? List.of(end, end) : List.of(i < 2 ? start : value(i - 2), value(i + 1)))
                : new Keyframe<>(length, start, end, EasingType.LINEAR, List.of());
        made = new Made(i, k);
        return k;
    }

    @Override
    public int size() {
        return ends.length;
    }

    /** The keyframe that {@code tick} falls in and how far into it that is; past the end the last one, as GeckoLib has it. */
    public KeyframeLocation<Keyframe<MathValue>> at(double tick) {
        int last = ends.length - 1;
        if (tick >= ends[last]) return new KeyframeLocation<>(get(last), tick);
        int low = 0, high = last;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (ends[mid] > tick) high = mid;
            else low = mid + 1;
        }
        return new KeyframeLocation<>(get(low), low == 0 ? tick : tick - ends[low - 1]);
    }
}
