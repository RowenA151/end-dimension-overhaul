package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.animation.Animation;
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
    private static final double NEAR = 2e-2;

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
            BakedAnimations read;
            try (var in = Files.newBufferedReader(file)) {
                read = ClipReader.read(in);
            }
            assertNotNull(read, file + " is left to GeckoLib's slow reader");
            sameFile(baked, read);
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

    /** {@link ClipReader} makes of a file what GeckoLib's reader and {@link PackedFrames#pack} make of it, number for number. */
    private static void sameFile(BakedAnimations slow, BakedAnimations fast) {
        assertEquals(slow.animations().keySet(), fast.animations().keySet());
        for (var clip : slow.animations().values()) {
            var other = fast.getAnimation(clip.name());
            assertEquals(clip.length(), other.length(), clip.name());
            assertTrue(clip.loopType() == other.loopType(), clip.name());
            assertEquals(events(clip), events(other), clip.name());
            assertEquals(clip.boneAnimations().length, other.boneAnimations().length, clip.name());
            for (int i = 0; i < clip.boneAnimations().length; i++) {
                var bone = clip.boneAnimations()[i];
                var twin = other.boneAnimations()[i];
                assertEquals(bone.boneName(), twin.boneName());
                sameStack(bone.rotationKeyFrames(), twin.rotationKeyFrames(), clip.name() + " " + bone.boneName());
                sameStack(bone.positionKeyFrames(), twin.positionKeyFrames(), clip.name() + " " + bone.boneName());
                sameStack(bone.scaleKeyFrames(), twin.scaleKeyFrames(), clip.name() + " " + bone.boneName());
            }
        }
    }

    private static List<String> events(Animation clip) {
        List<String> out = new ArrayList<>();
        for (var s : clip.keyFrames().sounds()) out.add(s.getStartTick() + " " + s.getSound());
        for (var p : clip.keyFrames().particles()) out.add(p.getStartTick() + " " + p.getEffect() + " " + p.getLocator() + " " + p.script());
        for (var c : clip.keyFrames().customInstructions()) out.add(c.getStartTick() + " " + c.getInstructions());
        return out;
    }

    private static void sameStack(KeyframeStack<Keyframe<MathValue>> slow, KeyframeStack<Keyframe<MathValue>> fast, String where) {
        slow = PackedFrames.pack(slow);
        sameAxis(slow.xKeyframes(), fast.xKeyframes(), where);
        sameAxis(slow.yKeyframes(), fast.yKeyframes(), where);
        sameAxis(slow.zKeyframes(), fast.zKeyframes(), where);
    }

    private static void sameAxis(List<Keyframe<MathValue>> slow, List<Keyframe<MathValue>> fast, String where) {
        assertEquals(slow.size(), fast.size(), where);
        assertEquals(slow instanceof PackedFrames, fast instanceof PackedFrames, where);
        for (int i = 0; i < slow.size(); i++) {
            Keyframe<MathValue> a = slow.get(i), b = fast.get(i);
            if (a.length() != b.length() || a.startValue().get() != b.startValue().get() || a.endValue().get() != b.endValue().get() || a.easingType() != b.easingType()
                    || a.easingArgs().size() != b.easingArgs().size()) fail(where + " keyframe " + i + ": " + a + " but " + b);
            for (int j = 0; j < a.easingArgs().size(); j++) assertEquals(a.easingArgs().get(j).get(), b.easingArgs().get(j).get(), where);
        }
    }

    /** The other ways to write a keyframe, and what is left to GeckoLib. */
    @Test
    void readsWhatGeckoLibReads() {
        for (String bone : List.of("{\"scale\":2,\"rotation\":[1,2,3],\"position\":{\"vector\":[4,5,6]}}", "{}", "{\"rotation\":{}}",
                "{\"rotation\":{\"0.5\":[1,2,3],\"1\":{\"vector\":[3,4,5],\"lerp_mode\":\"catmullrom\"}}}",
                "{\"scale\":{\"0\":{\"pre\":[1,1,1],\"post\":[2,2,2]},\"1\":{\"pre\":{\"vector\":[1,1,1]},\"post\":{\"vector\":[3,3,3]},\"lerp_mode\":\"catmullrom\"},\"2\":{\"pre\":[1,2,3]}}}")) {
            for (String more : List.of("", ",\"animation_length\":2.5,\"loop\":true", ",\"loop\":\"hold_on_last_frame\",\"sound_effects\":{\"0.5\":{\"effect\":\"a\"}}")) {
                String file = "{\"animations\":{\"a\":{\"bones\":{\"b\":" + bone + "}" + more + "}}}";
                BakedAnimations read = ClipReader.read(new StringReader(file));
                assertNotNull(read, file);
                sameFile(KeyFramesAdapter.GEO_GSON.fromJson(JsonParser.parseString(file).getAsJsonObject().get("animations"), BakedAnimations.class), read);
            }
        }
        for (String bone : List.of("{\"scale\":\"query.anim_time\"}", "{\"scale\":[1,\"1+1\",1]}", "{\"scale\":{\"0\":{\"vector\":[1,1,1],\"easing\":\"easeInSine\"}}}", "{\"scale\":{\"0\":{}}}", "[",
                "{\"scale\":{\"1\":[2,2,2],\"1\":[3,3,3]}}", "{\"scale\":{\"1\":[2,2,2],\"0.5\":[3,3,3]}}", "{\"scale\":{\"08\":[2,2,2]}}", "{},\"b\":{}"))
            assertNull(ClipReader.read(new StringReader("{\"animations\":{\"a\":{\"bones\":{\"b\":" + bone + "}}}}")), bone);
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
