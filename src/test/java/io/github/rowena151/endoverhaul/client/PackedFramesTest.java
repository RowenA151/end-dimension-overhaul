package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;
import software.bernie.geckolib.loading.object.BakedAnimations;

/** Packed keyframes move a creature as GeckoLib's own do, and nearly everything in our animation files can be packed. */
class PackedFramesTest {
    private static final double[] MOMENTS = {0, 0.013, 0.11, 0.25, 0.37, 0.5, 0.61, 0.78, 0.9, 0.999, 1, 1.2};

    @Test
    void packedKeyframesPlayTheSame() {
        for (EasingType easing : List.of(EasingType.LINEAR, EasingType.CATMULLROM))
            for (int n : new int[] {1, 2, 3, 7, 40}) {
                KeyframeStack<Keyframe<MathValue>> plain = new KeyframeStack<>(axis(n, easing, 1), axis(n, easing, 2), axis(n, easing, 0));
                KeyframeStack<Keyframe<MathValue>> packed = PackedFrames.pack(plain);
                assertInstanceOf(PackedFrames.class, packed.xKeyframes());
                same(plain.xKeyframes(), packed.xKeyframes());
                same(plain.yKeyframes(), packed.yKeyframes());
                same(plain.zKeyframes(), packed.zKeyframes());
                assertEquals(plain.getLastKeyframeTime(), packed.getLastKeyframeTime(), 1e-3);
            }
    }

    @Test
    void whatItCannotTellIsLeftAlone() {
        List<Keyframe<MathValue>> odd = axis(4, EasingType.EASE_IN_SINE, 1), even = axis(4, EasingType.LINEAR, 1);
        KeyframeStack<Keyframe<MathValue>> stack = new KeyframeStack<>(even, odd, even);
        assertTrue(stack == PackedFrames.pack(stack));
    }

    /** A keyframe's moment is rounded to about 0.00001 ticks, which shows only where a clip jumps a whole turn within a fiftieth of one. */
    private static final double NEAR = 1e-2;

    private int packed, plain;

    /** What GeckoLib's own reader makes of the files, packed, against the numbers in them. */
    @Test
    void everyFileIsPacked() throws Exception {
        List<Path> files;
        try (var all = Files.list(root().resolve("src/main/resources/assets/endoverhaul/animations"))) {
            files = all.filter(p -> p.toString().endsWith(".json")).toList();
        }
        assertTrue(files.size() > 40);
        for (Path file : files) {
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonObject("animations");
            BakedAnimations baked = KeyFramesAdapter.GEO_GSON.fromJson(json, BakedAnimations.class);
            for (var clip : baked.animations().values())
                for (var bone : clip.boneAnimations()) {
                    JsonObject told = json.getAsJsonObject(clip.name()).getAsJsonObject("bones").getAsJsonObject(bone.boneName());
                    String where = clip.name() + " " + bone.boneName();
                    check(where, told.get("rotation"), bone.rotationKeyFrames(), true);
                    check(where, told.get("position"), bone.positionKeyFrames(), false);
                    check(where, told.get("scale"), bone.scaleKeyFrames(), false);
                }
        }
        assertTrue(packed > 50_000 && plain < packed / 200, packed + " packed, " + plain + " not");
    }

    private void check(String where, JsonElement told, KeyframeStack<Keyframe<MathValue>> got, boolean turn) {
        if (!(told instanceof JsonObject keys) || keys.has("vector")) return;
        got = PackedFrames.pack(got); // unit tests run without mixins
        if (!(got.xKeyframes() instanceof PackedFrames x)) { // a few whole turns end in a jump, which is not eased
            plain++;
            return;
        }
        packed++;
        PackedFrames y = (PackedFrames) got.yKeyframes(), z = (PackedFrames) got.zKeyframes();
        for (var e : keys.entrySet()) {
            JsonElement v = e.getValue();
            while (v instanceof JsonObject o) v = o.has("vector") ? o.get("vector") : o.get("post");
            JsonArray a = v.getAsJsonArray();
            double tick = Double.parseDouble(e.getKey()) * 20;
            assertEquals(a.get(0).getAsDouble() * (turn ? -Math.PI / 180 : 1), play(x, tick), NEAR, where);
            assertEquals(a.get(1).getAsDouble() * (turn ? -Math.PI / 180 : 1), play(y, tick), NEAR, where);
            assertEquals(a.get(2).getAsDouble() * (turn ? Math.PI / 180 : 1), play(z, tick), NEAR, where);
        }
    }

    private static void same(List<Keyframe<MathValue>> plain, List<Keyframe<MathValue>> packed) {
        assertEquals(plain.size(), packed.size());
        double end = 0;
        for (var k : plain) end += k.length();
        for (double part : MOMENTS) assertEquals(slow(plain, end * part), play((PackedFrames) packed, end * part), 1e-5);
    }

    private static double play(PackedFrames frames, double tick) {
        var at = frames.at(tick);
        return value(at.keyframe(), at.startTick());
    }

    /** As GeckoLib looks for the keyframe. */
    private static double slow(List<Keyframe<MathValue>> frames, double tick) {
        double end = 0;
        for (var k : frames) {
            end += k.length();
            if (end > tick) return value(k, tick - (end - k.length()));
        }
        return value(frames.getLast(), tick);
    }

    private static double value(Keyframe<MathValue> k, double tick) {
        return EasingType.lerpWithOverride(new AnimationPoint(k, tick, k.length(), k.startValue().get(), k.endValue().get()), null);
    }

    /** {@code n} keyframes as GeckoLib's reader builds them; {@code size} 0: always the same value. */
    private static List<Keyframe<MathValue>> axis(int n, EasingType easing, double size) {
        double[] v = new double[n];
        for (int i = 0; i < n; i++) v[i] = 0.5 + size * Math.sin(i * 1.7);
        List<Keyframe<MathValue>> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            MathValue start = new Constant(v[Math.max(0, i - 1)]), end = new Constant(v[i]);
            // GeckoLib drops the easing of a keyframe that is alone
            EasingType own = n == 1 && easing == EasingType.CATMULLROM ? EasingType.LINEAR : easing;
            List<MathValue> args = own == EasingType.CATMULLROM ? List.of(i < 2 ? start : new Constant(v[i - 2]), i + 1 >= n ? end : new Constant(v[i + 1])) : List.of();
            out.add(new Keyframe<>(i == 0 ? 0 : 1.3 + i % 3, start, end, own, args));
        }
        return out;
    }

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (!Files.exists(p.resolve("build.gradle"))) p = p.getParent();
        return p;
    }
}
