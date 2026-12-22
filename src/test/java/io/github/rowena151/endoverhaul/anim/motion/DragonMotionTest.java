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

/** The Eyrie Sovereign's own clips, played by the motion that plays them in the game: nothing it does may snap. */
class DragonMotionTest {
    private static final DragonMotion.Nature NATURE = new DragonMotion.Nature(2.0F, 1.45F, 16, 2.0F, List.of("yawn", "preen", "scratch"), 3);
    private static final Map<String, MotionClip> CLIPS = new HashMap<>();
    private static final List<String> BONES = new ArrayList<>();
    private static MotionRig rig;

    @BeforeAll
    static void read() throws Exception {
        JsonObject all;
        try (InputStream in = DragonMotionTest.class.getResourceAsStream("/assets/endoverhaul/animations/cluster_dragon.animation.json")) {
            all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
        }
        for (Map.Entry<String, JsonElement> e : all.entrySet()) {
            JsonObject clip = e.getValue().getAsJsonObject();
            List<MotionClip.Track> tracks = new ArrayList<>();
            for (Map.Entry<String, JsonElement> b : clip.getAsJsonObject("bones").entrySet()) {
                if (!BONES.contains(b.getKey())) BONES.add(b.getKey());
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
                    tracks.add(new MotionClip.Track(BONES.indexOf(b.getKey()), part, times, values));
                }
            }
            String name = e.getKey().substring(e.getKey().lastIndexOf('.') + 1);
            CLIPS.put(name, new MotionClip(name, clip.get("animation_length").getAsFloat(), tracks));
        }
        rig = new MotionRig(BONES, 0.13F, List.of(new MotionRig.Feel("tail", 0.3F, 3, 0.5F), new MotionRig.Feel("head", 0.18F, 8, 0.65F)));
    }

    private static Now now(float t, Stance s) {
        boolean air = s == Stance.FLY || s == Stance.HANG || s == Stance.CHARGE || s == Stance.TAKEOFF;
        return new Now(t, 5, s, s == Stance.HANG ? 1 : air ? 14 : 0, s == Stance.CHARGE ? -12 : 0, 0, 0, 0, false, air, Math.max(0, t - 5), null);
    }

    private static DragonMotion dragon() {
        return new DragonMotion(rig, CLIPS::get, NATURE);
    }

    @Test
    void nothingSnapsWhenItChangesItsMind() {
        float dt = 1 / 60F;
        int body = BONES.indexOf("body") * 9, head = BONES.indexOf("head") * 9, leg = BONES.indexOf("hindleg_upper_left") * 9, arm = BONES.indexOf("wing_arm_left") * 9;
        for (Stance from : Stance.values()) for (Stance to : Stance.values()) {
            if (from == to || from == Stance.DEATH || from == Stance.REBORN || to == Stance.REBORN) continue;
            DragonMotion d = dragon();
            float t = 0;
            for (; t < 5; t += dt) d.update(now(t, from));
            float[] last = d.pose().clone();
            for (float end = t + 1; t < end; t += dt) {
                d.update(now(t, to));
                float[] p = d.pose();
                for (int b : new int[] {body, head, leg, arm}) for (int i = b; i < b + 3; i++) {
                    float step = Math.abs(p[i] - last[i]);
                    // 1/60 s: even a wing thrown open for takeoff turns under 30 degrees
                    assertTrue(step < 0.52F, from + " to " + to + ": " + BONES.get(b / 9) + " jumps " + Math.toDegrees(step) + " degrees in a frame");
                }
                last = p.clone();
            }
        }
    }

    @Test
    void theFirstFrameIsAlreadyThePose() {
        DragonMotion a = dragon();
        a.update(now(3, Stance.PERCH));
        float[] rest = new float[rig.size() * 9];
        CLIPS.get("perch_idle").addLoop(0, 1, rest);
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
        for (float end = t + 2; t < end; t += 0.02F) d.update(now(t, Stance.WARN));
        int arm = BONES.indexOf("wing_arm_left") * 9;
        float least = Float.MAX_VALUE;
        for (float at = 0; at < 4; at += 0.02F) {
            float[] want = new float[rig.size() * 9];
            CLIPS.get("warn").add(at, 1, want);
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
        for (String n : DragonMotion.names(NATURE, List.of())) assertTrue(CLIPS.containsKey(n), n);
    }
}
