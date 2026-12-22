package io.github.rowena151.endoverhaul.anim.motion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Now;
import io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Stance;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** The dragons' own clips, played by the motion that plays them in the game: nothing they do may snap. */
abstract class DragonMotionTest {
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class SovereignTest extends DragonMotionTest {
        SovereignTest() {
            super("cluster_dragon", new DragonMotion.Nature(2.0F, 1.45F, 16, 2.0F, List.of("yawn", "preen", "scratch"), 3), 0.13F);
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class RagwingTest extends DragonMotionTest {
        RagwingTest() {
            super("wild_dragon", new DragonMotion.Nature(1.4F, 1.05F, 15, 2.2F, List.of("listen", "gnaw", "bristle", "scratch", "shake"), 3), 0.10F);
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class VeilwingTest extends DragonMotionTest {
        VeilwingTest() {
            super("sky_dragon", new DragonMotion.Nature(2.7F, 1.8F, 12, 2.0F, List.of("nod", "set_sail", "comb", "ruffle", "preen", "wingover"), 9), 0.13F);
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class EyasTest extends DragonMotionTest {
        EyasTest() {
            super("young_dragon", new DragonMotion.Nature(0.66F, 0.5F, 8, 1.0F, List.of("practise", "wonder", "chase_tail", "nod_off", "sneeze", "stretch", "beg", "eat", "wiggle", "pounce", "call"), 3.5F), 0.07F, 1.7F);
        }
    }

    private final String model;
    private final DragonMotion.Nature nature;
    /** {@code quick}: how much faster than a grown dragon it answers, and may. */
    private final float trunk, quick;

    DragonMotionTest(String model, DragonMotion.Nature nature, float trunk) {
        this(model, nature, trunk, 1);
    }

    DragonMotionTest(String model, DragonMotion.Nature nature, float trunk, float quick) {
        this.model = model;
        this.nature = nature;
        this.trunk = trunk;
        this.quick = quick;
    }

    private final Map<String, MotionClip> clips = new HashMap<>();
    private final List<String> bones = new ArrayList<>();
    private MotionRig rig;

    @BeforeAll
    void read() throws Exception {
        JsonObject all;
        try (InputStream in = DragonMotionTest.class.getResourceAsStream("/assets/endoverhaul/animations/" + model + ".animation.json")) {
            all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
        }
        for (Map.Entry<String, JsonElement> e : all.entrySet()) {
            JsonObject clip = e.getValue().getAsJsonObject();
            List<MotionClip.Track> tracks = new ArrayList<>();
            for (Map.Entry<String, JsonElement> b : clip.getAsJsonObject("bones").entrySet()) {
                if (!bones.contains(b.getKey())) bones.add(b.getKey());
                for (Map.Entry<String, JsonElement> ch : b.getValue().getAsJsonObject().entrySet()) {
                    int part = switch (ch.getKey()) { case "rotation" -> 0; case "position" -> 3; default -> 6; };
                    var keys = ch.getValue().getAsJsonObject().entrySet();
                    float[] times = new float[keys.size()], values = new float[keys.size() * 3];
                    int i = 0;
                    for (Map.Entry<String, JsonElement> k : keys) {
                        times[i] = Float.parseFloat(k.getKey());
                        var v = k.getValue().getAsJsonObject().getAsJsonArray("vector");
                        for (int a = 0; a < 3; a++) values[i * 3 + a] = part == 0 ? (float) Math.toRadians(v.get(a).getAsFloat()) : v.get(a).getAsFloat() - (part == 6 ? 1 : 0);
                        i++;
                    }
                    tracks.add(new MotionClip.Track(bones.indexOf(b.getKey()), part, times, values));
                }
            }
            String name = e.getKey().substring(e.getKey().lastIndexOf('.') + 1);
            clips.put(name, new MotionClip(name, clip.get("animation_length").getAsFloat(), tracks));
        }
        rig = new MotionRig(bones, trunk, DragonMotion.feel(quick));
    }

    private static Now now(float t, Stance s) {
        boolean air = s == Stance.FLY || s == Stance.HANG || s == Stance.CHARGE || s == Stance.TAKEOFF;
        return new Now(t, 5, s, s == Stance.HANG ? 1 : air ? 14 : 0, s == Stance.CHARGE ? -12 : 0, 0, 0, 0, false, air, Math.max(0, t - 5), null);
    }

    private DragonMotion dragon() {
        return new DragonMotion(rig, clips::get, nature);
    }

    @Test
    void nothingSnapsWhenItChangesItsMind() {
        float dt = 1 / 120F;
        for (Stance from : Stance.values()) for (Stance to : Stance.values()) {
            if (from == to || from == Stance.DEATH || from == Stance.REBORN || to == Stance.REBORN) continue;
            DragonMotion d = dragon();
            float t = 0;
            for (; t < 5; t += dt) d.update(now(t, from));
            float[] a = d.pose().clone();
            d.update(now(t, from));
            t += dt;
            float[] b = d.pose().clone();
            for (int f = 0; f < 6; f++, t += dt) {
                d.update(now(t, to));
                float[] c = d.pose().clone();
                for (int i = 0; i < c.length; i++) {
                    // how much its speed changes in one frame, in degrees (or pixels, or hundredths of its size) a frame
                    float jolt = Math.abs(i % 9 < 3 ? (float) Math.IEEEremainder(c[i] - 2 * b[i] + a[i], 2 * Math.PI) : c[i] - 2 * b[i] + a[i]) * (i % 9 < 3 ? 57.3F : i % 9 < 6 ? 1 : 100);
                    assertTrue(jolt < (i % 9 < 6 ? 4 : 12) * quick, from + " to " + to + ": " + bones.get(i / 9) + " " + i % 9 + " jolts by " + jolt + " in frame " + f);
                }
                a = b;
                b = c;
            }
        }
    }

    @Test
    void itsSmallMovesDoNotJerk() {
        float dt = 1 / 60F;
        List<String> moves = new ArrayList<>(nature.habits());
        moves.addAll(List.of("hurt", "flinch_left", "flinch_right", "notice", "look_about", "sniff", "shift_feet"));
        for (String move : moves) {
            DragonMotion d = dragon();
            float t = 0;
            float[] a = null, b = null;
            for (; t < 0.5F; t += dt) {
                d.update(now(t, Stance.PERCH));
                a = b;
                b = d.pose().clone();
            }
            d.call(move);
            for (float end = t + clips.get(move).length(); t < end; t += dt) {
                d.update(now(t, Stance.PERCH));
                float[] c = d.pose().clone();
                for (int i = 0; i < c.length; i++) {
                    if (i % 9 > 2) continue;
                    float jolt = 57.3F * (float) Math.abs(Math.IEEEremainder(c[i] - 2 * b[i] + a[i], 2 * Math.PI));
                    assertTrue(jolt < 10 * quick, move + ": " + bones.get(i / 9) + " " + i % 9 + " jerks by " + jolt + " degrees a frame at " + (t - 0.5F));
                }
                a = b;
                b = c;
            }
        }
    }

    @Test
    void nothingTurnsInsideOut() {
        for (Stance s : new Stance[] {Stance.PERCH, Stance.REST, Stance.WAKE, Stance.FLY, Stance.BREATH, Stance.WARN}) {
            DragonMotion d = dragon();
            for (float t = 0; t < 12; t += 0.02F) {
                if (Math.round(t * 50) % 25 == 0) for (String c : List.of("hurt", "flinch_left", "flinch_right")) d.call(c);
                d.update(now(t, s));
                float[] p = d.pose();
                for (int i = 0; i < p.length; i++) if (i % 9 > 5) assertTrue(1 + p[i] > 0, s + ": " + bones.get(i / 9) + " is " + (1 + p[i]) + " of its size");
            }
        }
    }

    @Test
    void whatItBeganUnseenIsDone() {
        DragonMotion d = dragon();
        d.update(now(1, Stance.PERCH));
        d.update(now(90, Stance.REST));
        float[] asleep = new float[rig.size() * 9];
        clips.get("rest_curled").addLoop(0, 1, asleep);
        assertArrayEquals(asleep, d.pose(), 1e-4F);
    }

    @Test
    void theFirstFrameIsAlreadyThePose() {
        DragonMotion a = dragon();
        a.update(now(3, Stance.PERCH));
        float[] rest = new float[rig.size() * 9];
        clips.get("perch_idle").addLoop(0, 1, rest);
        assertArrayEquals(rest, a.pose(), 1e-5F, "it should not swing into its first pose from nowhere");
    }

    @Test
    void theSameMomentDrawnTwiceIsTheSamePose() {
        DragonMotion d = dragon();
        for (float t = 0; t < 2; t += 0.05F) d.update(now(t, Stance.FLY));
        d.update(now(2, Stance.FLY));
        float[] once = d.pose().clone();
        d.update(now(2, Stance.FLY));
        assertArrayEquals(once, d.pose(), 1e-6F, "a second pass over the frame (shadows, a shader pack) must not move it");
    }

    @Test
    void itComesToRestInTheNewPose() {
        DragonMotion d = dragon();
        float t = 0;
        for (; t < 3; t += 0.02F) d.update(now(t, Stance.FLY));
        for (float end = t + 2; t < end; t += 0.02F) d.update(now(t, Stance.REST_WATCH));
        int arm = bones.indexOf("wing_arm_left") * 9;
        float least = Float.MAX_VALUE;
        for (float at = 0; at < clips.get("rest_watch").length(); at += 0.02F) {
            float[] want = new float[rig.size() * 9];
            clips.get("rest_watch").add(at, 1, want);
            least = Math.min(least, Math.abs(want[arm + 2] - d.pose()[arm + 2]));
        }
        assertTrue(least < 0.02F, "two seconds on, the wing is still " + least + " rad off");
    }

    @Test
    void itGlidesAndItBeats() {
        Wingbeat w = new Wingbeat();
        float gliding = 0, beating = 0;
        for (int i = 0; i < 6000; i++) {
            w.step(0.02F, 0.35F, 0, 2, 9);
            if (w.glide() > 0.9F) gliding++;
            if (w.glide() < 0.1F) beating++;
        }
        assertTrue(gliding > 600 && beating > 600, "gliding " + gliding + ", beating " + beating + " of 6000");
        for (int i = 0; i < 2000; i++) {
            w.step(0.02F, 0.9F, 0, 2, 9);
            if (i > 200) assertTrue(w.glide() < 0.1F, "climbing hard it has nothing to spare for a glide");
        }
    }

    @Test
    void everyClipItMayAskForIsThere() {
        for (String n : DragonMotion.names(nature, List.of())) assertTrue(clips.containsKey(n), n);
    }
}
