package io.github.rowena151.endoverhaul.anim.motion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Now;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Stance;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** What {@link Landfall} says comes down does, on the real models in their real motion: on the ground at that moment, and well over it a little before. */
class LandfallTest {
    private final Map<String, MotionClip> clips = new HashMap<>();
    private final List<String> bones = new ArrayList<>();
    private final Map<String, JsonObject> geo = new HashMap<>();
    private DragonMotion d;

    private void read(String model) throws Exception {
        ClipFile.read(model, bones, clips);
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/assets/endoverhaul/geo/" + model + ".geo.json"), StandardCharsets.UTF_8)) {
            for (var b : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones"))
                geo.put(b.getAsJsonObject().get("name").getAsString(), b.getAsJsonObject());
        }
    }

    private DragonMotion fresh() {
        return new DragonMotion(new MotionRig(bones, 0.13F, DragonMotion.feel(1)), clips::get, new DragonMotion.Nature(2, 1.45F, 16, 2, List.of(), 1000));
    }

    private static Vector3f vec(JsonObject o, String key) {
        JsonArray a = o.getAsJsonArray(key);
        return a == null ? new Vector3f() : new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    /** {@code bone}'s place in the model now, in pixels (x to its right, as GeckoLib turns the file's). */
    private Matrix4f world(String bone) {
        JsonObject b = geo.get(bone);
        Matrix4f m = b.has("parent") ? world(b.get("parent").getAsString()) : new Matrix4f();
        Vector3f p = vec(b, "pivot"), r = vec(b, "rotation").mul((float) (Math.PI / 180));
        int i = bones.indexOf(bone) * 9;
        float[] a = d.pose();
        float[] v = new float[9];
        if (i >= 0) System.arraycopy(a, i, v, 0, 9);
        return m.translate(-v[3], v[4], v[5]).translate(-p.x, p.y, p.z).rotateZ(r.z + v[2]).rotateY(-r.y - v[1]).rotateX(-r.x - v[0])
                .scale(1 + v[6], 1 + v[7], 1 + v[8]).translate(p.x, -p.y, -p.z);
    }

    private float lowest(List<String> names) {
        float low = Float.MAX_VALUE;
        for (String n : names) {
            // the foot's or the tail's own cubes, and what hangs on it (toes, mace)
            for (var e : geo.entrySet()) {
                String at = e.getKey();
                if (!at.equals(n) && !(e.getValue().has("parent") && e.getValue().get("parent").getAsString().equals(n)) || !e.getValue().has("cubes")) continue;
                Matrix4f m = world(at);
                for (var c : e.getValue().getAsJsonArray("cubes")) {
                    Vector3f o = vec(c.getAsJsonObject(), "origin"), s = vec(c.getAsJsonObject(), "size");
                    for (int k = 0; k < 8; k++)
                        low = Math.min(low, m.transformPosition(new Vector3f(-(o.x + (k & 1) * s.x), o.y + (k >> 1 & 1) * s.y, o.z + (k >> 2) * s.z)).y);
                }
            }
        }
        return low;
    }

    @ParameterizedTest
    @ValueSource(strings = {"cluster_dragon", "wild_dragon", "sky_dragon"})
    void itComesDownWhenItIsHeard(String model) throws Exception {
        read(model);
        for (var e : Landfall.all().entrySet()) for (float phase : new float[] {3, 4.3F, 5.7F}) for (Landfall.Fall f : e.getValue()) {
            d = fresh(); // or how it stands depends on the move before, and Landfall's map gives the moves in another order every run
            boolean lands = e.getKey().equals("land");
            float t = 0, start = phase;
            for (; t < start; t += 1 / 60F) d.update(now(t + 100 * phase, lands ? Stance.HANG : Stance.WARN));
            if (!lands) d.call(e.getKey());
            float before = Float.MAX_VALUE, at = Float.MAX_VALUE;
            for (; t < start + f.at() + 0.05F; t += 1 / 60F) {
                d.update(now(t + 100 * phase, lands ? Stance.LAND : Stance.WARN));
                float in = t - start;
                if (Math.abs(in - f.at() + 0.25F) < 0.009F) before = lowest(f.bones());
                if (Math.abs(in - f.at()) < 0.05F) at = Math.min(at, lowest(f.bones()));
            }
            String what = model + "'s " + e.getKey() + " at " + f.at() + " (" + f.bones() + ")";
            assertTrue(at < 3.5F && at > -13, what + " is " + at + " px over the ground");
            assertTrue(before > at + 8, what + " was already down: " + before + " px over the ground a quarter second before, then " + at);
        }
    }

    private static Now now(float t, Stance s) {
        boolean air = s == Stance.HANG;
        return new Now(t, 5, s, 0, 0, 0, 0, 0, false, air, 0, null);
    }
}
