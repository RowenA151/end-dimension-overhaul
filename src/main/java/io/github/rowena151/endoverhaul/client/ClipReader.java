package io.github.rowena151.endoverhaul.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import io.github.rowena151.endoverhaul.EndOverhaul;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import org.apache.commons.lang3.math.NumberUtils;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.EasingType;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.math.MathValue;
import software.bernie.geckolib.loading.math.value.Constant;
import software.bernie.geckolib.loading.object.BakedAnimations;

/**
 * Reads an animation file straight into {@link PackedFrames}. GeckoLib makes a tree of the whole file first, then objects for every keyframe: for our 126 MB of
 * files that was most of what the mod adds to the game's start. What this makes is what GeckoLib and {@link PackedFrames#pack} make of the same file, its quirks
 * included (a bare {@code vector} keyframe is never eased, whatever its {@code lerp_mode} says).
 *
 * <p>Put in place by {@code mixin/ClipReaderMixin} for our own files. It knows the ways those are written; at anything else it gives up, and GeckoLib reads the file.
 */
public final class ClipReader {
    /** Something in a file that this reader doesn't know: GeckoLib may. */
    private static final class Unknown extends RuntimeException {
        Unknown(String what) {
            super(what, null, false, false);
        }
    }

    private static final AtomicBoolean TOLD = new AtomicBoolean();

    private final JsonReader in;
    // The keyframes of the channel being read: when (seconds), what (three numbers each) and how eased.
    private double[] times = new double[64], values = new double[192];
    private EasingType[] easings = new EasingType[64];
    private int count;

    private ClipReader(Reader file) {
        in = new JsonReader(file);
    }

    /** The file's clips, or null where it holds something this doesn't know. */
    @Nullable
    public static BakedAnimations read(Reader file) {
        try {
            return new ClipReader(file).file();
        } catch (IOException | RuntimeException e) {
            return null;
        } catch (LinkageError e) { // a GeckoLib built another way
            if (!TOLD.getAndSet(true)) EndOverhaul.LOGGER.warn("This GeckoLib is not the one our animation reader knows: it reads our files itself", e);
            return null;
        }
    }

    private BakedAnimations file() throws IOException {
        Map<String, Animation> clips = null;
        in.beginObject();
        while (in.hasNext()) {
            if (!in.nextName().equals("animations")) {
                in.skipValue();
                continue;
            }
            if (clips != null) throw new Unknown("animations twice");
            clips = new Object2ObjectOpenHashMap<>();
            in.beginObject();
            while (in.hasNext()) {
                String name = in.nextName();
                if (clips.put(name, clip(name)) != null) throw new Unknown(name + " twice");
            }
            in.endObject();
        }
        in.endObject();
        if (clips == null) throw new Unknown("no animations");
        return new BakedAnimations(clips);
    }

    private Animation clip(String name) throws IOException {
        double length = -1;
        JsonElement loop = null;
        BoneAnimation[] bones = {};
        JsonObject rest = new JsonObject(); // the sounds, particles and instructions: GeckoLib reads those
        in.beginObject();
        while (in.hasNext()) {
            String key = in.nextName();
            switch (key) {
                case "animation_length" -> length = number() * 20;
                case "loop" -> loop = JsonParser.parseReader(in);
                case "bones" -> bones = bones();
                default -> rest.add(key, JsonParser.parseReader(in));
            }
        }
        in.endObject();
        if (length == -1) {
            length = 0;
            for (BoneAnimation b : bones)
                length = Math.max(length, Math.max(b.rotationKeyFrames().getLastKeyframeTime(),
                        Math.max(b.positionKeyFrames().getLastKeyframeTime(), b.scaleKeyFrames().getLastKeyframeTime())));
            if (length == 0) length = Double.MAX_VALUE;
        }
        return new Animation(name, length, Animation.LoopType.fromJson(loop), bones, KeyFramesAdapter.GEO_GSON.fromJson(rest, Animation.Keyframes.class));
    }

    private BoneAnimation[] bones() throws IOException {
        List<BoneAnimation> bones = new ArrayList<>();
        Set<String> names = new HashSet<>();
        in.beginObject();
        while (in.hasNext()) {
            String name = in.nextName();
            if (!names.add(name)) throw new Unknown(name + " twice");
            KeyframeStack<Keyframe<MathValue>> turn = null, move = null, size = null;
            in.beginObject();
            while (in.hasNext()) {
                switch (in.nextName()) {
                    case "rotation" -> turn = channel(true);
                    case "position" -> move = channel(false);
                    case "scale" -> size = channel(false);
                    default -> in.skipValue();
                }
            }
            in.endObject();
            bones.add(new BoneAnimation(name, turn == null ? new KeyframeStack<>() : turn, move == null ? new KeyframeStack<>() : move, size == null ? new KeyframeStack<>() : size));
        }
        in.endObject();
        return bones.toArray(BoneAnimation[]::new);
    }

    /** One of a bone's three moves: a number, three numbers, a {@code vector}, or keyframes by their second. */
    private KeyframeStack<Keyframe<MathValue>> channel(boolean turn) throws IOException {
        count = 0;
        switch (in.peek()) {
            case NUMBER -> {
                double v = in.nextDouble();
                int at = room();
                values[at] = values[at + 1] = values[at + 2] = v;
            }
            case BEGIN_ARRAY -> vector(room());
            case BEGIN_OBJECT -> {
                double last = Double.NEGATIVE_INFINITY;
                in.beginObject();
                while (in.hasNext()) {
                    String key = in.nextName();
                    if (key.equals("vector")) {
                        if (count > 0) throw new Unknown("a vector among keyframes");
                        vector(room());
                        while (in.hasNext()) {
                            unlessEasing(in.nextName());
                            in.skipValue();
                        }
                    } else {
                        double time = Double.parseDouble(key);
                        // GeckoLib takes a number it finds odd ("08") for 0, and the last of two keyframes at one time
                        if (!(time > last) || !NumberUtils.isCreatable(key)) throw new Unknown("a keyframe at " + key);
                        last = time;
                        keyframe(time);
                    }
                }
                in.endObject();
            }
            default -> throw new Unknown("a move that is " + in.peek());
        }
        return count == 0 ? new KeyframeStack<>() : stack(turn);
    }

    private void keyframe(double time) throws IOException {
        if (time == 0 && count > 0) throw new Unknown("a first keyframe behind another");
        if (in.peek() == JsonToken.BEGIN_ARRAY) {
            int at = room();
            times[count - 1] = time;
            vector(at);
            return;
        }
        // {vector}, or {pre and post, lerp_mode}: the way it is eased belongs to "post"
        boolean bare = false, before = false, after = false;
        String lerp = null;
        int from = count;
        in.beginObject();
        while (in.hasNext()) {
            String key = in.nextName();
            switch (key) {
                case "vector" -> {
                    bare = true;
                    vector(room());
                }
                case "pre" -> {
                    if (after) throw new Unknown("pre behind post");
                    before = true;
                    inner(room());
                }
                case "post" -> {
                    after = true;
                    inner(room());
                }
                case "lerp_mode" -> lerp = in.nextString();
                default -> {
                    unlessEasing(key);
                    in.skipValue();
                }
            }
        }
        in.endObject();
        if (count - from != (bare ? 1 : 0) + (before ? 1 : 0) + (after ? 1 : 0) || count == from || bare && (before || after)) throw new Unknown("a keyframe with too much or nothing in it");
        for (int i = from; i < count; i++) times[i] = time;
        if (before && time != 0) times[from] = time - 0.001;
        if (after && lerp != null) easings[count - 1] = EasingType.fromJson(new JsonPrimitive(lerp));
    }

    private static void unlessEasing(String key) {
        if (key.startsWith("easing")) throw new Unknown(key);
    }

    /** {@code [x, y, z]} or {@code {"vector": [x, y, z]}}. */
    private void inner(int at) throws IOException {
        if (in.peek() == JsonToken.BEGIN_ARRAY) {
            vector(at);
            return;
        }
        in.beginObject();
        if (!in.nextName().equals("vector")) throw new Unknown("no vector");
        vector(at);
        in.endObject();
    }

    private void vector(int at) throws IOException {
        in.beginArray();
        for (int i = 0; i < 3; i++) {
            values[at + i] = number();
        }
        in.endArray();
    }

    private double number() throws IOException {
        if (in.peek() != JsonToken.NUMBER) throw new Unknown("a formula");
        return in.nextDouble();
    }

    /** One more keyframe, at 0 and not eased until told otherwise; returns where its numbers go. */
    private int room() {
        if (count == times.length) {
            times = Arrays.copyOf(times, count * 2);
            values = Arrays.copyOf(values, count * 6);
            easings = Arrays.copyOf(easings, count * 2);
        }
        times[count] = 0;
        easings[count] = EasingType.LINEAR;
        return count++ * 3;
    }

    private KeyframeStack<Keyframe<MathValue>> stack(boolean turn) {
        if (turn) for (int i = 0; i < count * 3; i++) values[i] = Math.toRadians(i % 3 == 2 ? values[i] : -values[i]);
        if (count == 1) easings[0] = EasingType.LINEAR;
        EasingType easing = easings[0];
        boolean pack = easing == EasingType.LINEAR || easing == EasingType.CATMULLROM;
        float[] ends = new float[count];
        double end = 0;
        for (int i = 0; i < count; i++) {
            double length = length(i);
            pack &= easings[i] == easing && length >= 0;
            ends[i] = (float) (end += length);
        }
        if (!pack) return new KeyframeStack<>(plain(0), plain(1), plain(2));
        boolean spline = easing == EasingType.CATMULLROM;
        return new KeyframeStack<>(PackedFrames.of(ends, axis(0), spline), PackedFrames.of(ends, axis(1), spline), PackedFrames.of(ends, axis(2), spline));
    }

    private double length(int i) {
        return (times[i] - (i == 0 ? 0 : times[i - 1])) * 20;
    }

    private float[] axis(int axis) {
        float[] out = new float[count];
        for (int i = 0; i < count; i++) out[i] = (float) values[i * 3 + axis];
        return out;
    }

    /** As GeckoLib makes them, for the few that jump a whole turn between eased keyframes. */
    private List<Keyframe<MathValue>> plain(int axis) {
        MathValue[] v = new MathValue[count];
        for (int i = 0; i < count; i++) v[i] = new Constant(values[i * 3 + axis]);
        List<Keyframe<MathValue>> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            MathValue start = v[Math.max(0, i - 1)];
            List<MathValue> args = easings[i] == EasingType.CATMULLROM ? List.of(i < 2 ? start : v[i - 2], v[Math.min(count - 1, i + 1)]) : List.of();
            out.add(new Keyframe<>(length(i), start, v[i], easings[i], args));
        }
        return out;
    }
}
