package io.github.rowena151.endoverhaul.anim.motion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion.Now;
import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion.Stance;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** The Wyrms' own clips and spine, moved as in the game: nothing may snap, and the body goes where the head went. */
abstract class SerpentMotionTest {
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class WyrmTest extends SerpentMotionTest {
        WyrmTest() {
            super("wyrm", new SerpentMotion.Nature(14, 0.3125F, 4.5F, 28, 1.3F, 4, 1.5F, List.of("look_around", "stretch", "preen", "tail_flick", "scratch", "shake", "snap", "yawn"), 5), 0.08F, "hunt", "rear", "fall");
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class ElderWyrmTest extends SerpentMotionTest {
        ElderWyrmTest() {
            super("elder_wyrm", new SerpentMotion.Nature(20, 0.3125F, 5.6F, 24, 0.9F, 4.5F, 1, List.of("look_around", "stretch", "preen", "rub", "nod", "shake", "tail_flick", "yawn"), 8), 0.12F, "carry", "eat", "refuse", "tame", "hum");
        }
    }

    private final String model;
    private final SerpentMotion.Nature nature;
    private final float trunk;
    private final List<String> own;
    private final Map<String, MotionClip> clips = new HashMap<>();
    private final List<String> bones = new ArrayList<>();
    private MotionRig rig;

    SerpentMotionTest(String model, SerpentMotion.Nature nature, float trunk, String... own) {
        this.model = model;
        this.nature = nature;
        this.trunk = trunk;
        this.own = List.of(own);
    }

    @BeforeAll
    void read() throws Exception {
        ClipFile.read(model, bones, clips);
        rig = new MotionRig(bones, trunk, SerpentMotion.feel(nature));
    }

    private SerpentMotion serpent() {
        return new SerpentMotion(rig, clips::get, nature);
    }

    private static Now now(float t, Stance s, float yaw) {
        float speed = switch (s) { case SWIM, HUNT -> 4; case SLITHER -> 1.5F; case REAR -> 0.3F; default -> 0; };
        return new Now(t, 5, s, yaw, speed, s == Stance.FALL ? -8 : 0, false, Math.max(0, t - 5), null);
    }

    private static float jolt(float[] a, float[] b, float[] c, int i) {
        float d = c[i] - 2 * b[i] + a[i];
        return i % 9 < 3 ? 57.3F * Math.abs((float) Math.IEEEremainder(d, 2 * Math.PI)) : i % 9 < 6 ? Math.abs(d) : 100 * Math.abs(d);
    }

    /** How sharply what {@code step} does to it may show, frame to frame. */
    private void smooth(String what, SerpentMotion s, float from, float to, float dt, float most, java.util.function.Function<Float, Now> step) {
        float[] a = null, b = null;
        for (float t = from; t < to; t += dt) {
            s.update(step.apply(t));
            float[] c = s.pose().clone();
            if (a != null) for (int i = 0; i < c.length; i++) {
                float j = jolt(a, b, c, i);
                assertTrue(j < (i % 9 < 6 ? most : most * 3), what + ": " + bones.get(i / 9) + " " + i % 9 + " jolts by " + j + " at " + (t - from));
            }
            a = b;
            b = c;
        }
    }

    @Test
    void nothingSnapsWhenItChangesItsMind() {
        for (Stance from : Stance.values()) for (Stance to : Stance.values()) {
            if (from == to || from == Stance.DEATH) continue;
            SerpentMotion s = serpent();
            for (float t = 0; t < 4.9F; t += 1 / 60F) s.update(now(t, from, 0));
            smooth(from + " to " + to, s, 4.9F, 5.6F, 1 / 120F, 6, t -> now(t, t < 5 ? from : to, 0));
        }
    }

    @Test
    void itsMovesDoNotJerk() {
        for (String move : clips.keySet()) {
            if (List.of("hover", "swim", "hunt", "slither", "fall", "coil", "curl", "wake", "death", "rear", "carry").contains(move)) continue;
            Stance at = move.equals("peer") || move.equals("dream") ? Stance.CURL : Stance.SWIM;
            SerpentMotion s = serpent();
            for (float t = 0; t < 0.5F; t += 1 / 60F) s.update(now(t, at, 0));
            s.call(move);
            smooth(move, s, 0.5F, 0.5F + clips.get(move).length(), 1 / 60F, 14, t -> now(t, at, 0));
        }
    }

    /** Its jaws are wide open for the whole of a dive, however long, and nothing of that is left once it bites, reels or gives up. */
    @Test
    void aDivesJawsShutWhenItEnds() {
        if (!clips.containsKey("lunge")) return;
        int jaw = bones.indexOf("jaw") * 9, turn = bones.indexOf("head") * 9 + 1;
        for (float dive : new float[] {0.3F, 0.6F, 1}) for (String end : new String[] {"bite", "reel", ""}) {
            assertTrue(end.isEmpty() || clips.containsKey(end), "no clip " + end);
            SerpentMotion s = serpent();
            float t = 0;
            for (; t < 0.5F; t += 1 / 60F) s.update(now(t, Stance.HUNT, 0));
            float shut = Math.abs(s.pose()[jaw]);
            s.call("lunge");
            for (; t < 0.5F + dive; t += 1 / 60F) s.update(now(t, Stance.HUNT, 0));
            float wide = Math.abs(s.pose()[jaw]);
            assertTrue(wide > shut + 0.5F, "after " + dive + " s of diving its jaws are open by " + wide + ", hunting " + shut);
            Stance then = end.isEmpty() ? Stance.SWIM : Stance.HUNT;
            if (!end.isEmpty()) s.call(end);
            float shook = 0;
            for (float stop = t + 0.5F; t < stop; t += 1 / 60F) {
                s.update(now(t, then, 0));
                shook = Math.max(shook, Math.abs(s.pose()[turn]));
            }
            assertTrue(Math.abs(s.pose()[jaw]) < wide - 0.4F, "half a second after the " + end + " they are still open by " + Math.abs(s.pose()[jaw]) + " of " + wide);
            assertTrue(end.isEmpty() || shook > 0.2F, "the " + end + " never turns its head: " + shook);
        }
    }

    /** Somebody climbs on, rides it straight up, and gets off: no jolt, and it never tips so far that they would slide off. */
    @Test
    void itCarriesSomebodyGently() {
        int pitch = bones.indexOf("root") * 9;
        SerpentMotion s = serpent();
        java.util.function.Function<Float, Now> ride = t -> new Now(t, 5, Stance.SWIM, 0, t < 3 ? 0 : 3, t < 3 || t > 6 ? 0 : 6, t > 1 && t < 8, 0, null);
        for (float t = 0; t < 0.5F; t += 1 / 60F) s.update(ride.apply(t));
        smooth("ridden", s, 0.5F, 10, 1 / 60F, 14, ride);
        for (float t = 10; t < 14; t += 1 / 60F) {
            s.update(new Now(t, 5, Stance.SWIM, 0, 1, 6, true, 0, null));
            assertTrue(Math.abs(s.pose()[pitch]) < 0.6F, "it tips by " + s.pose()[pitch]);
        }
    }

    /** Hard turns, a turn over the 180 degree line and a roll: smooth all the way down. */
    @Test
    void itTurnsWithoutAKink() {
        SerpentMotion s = serpent();
        for (float t = 0; t < 1; t += 1 / 60F) s.update(now(t, Stance.SWIM, 170));
        s.call("spin");
        smooth("turning", s, 1, 6, 1 / 60F, 9, t -> now(t, Stance.SWIM, (float) Math.IEEEremainder(170 + 120 * (t - 1), 360)));
    }

    /** After a roll, or in the middle of one, it lies down, falls or dies without whirling round again. */
    @Test
    void aRollLeavesNothingBehind() {
        int z = bones.indexOf("root") * 9 + 2;
        for (float after : new float[] {0.6F, 1.4F, 4}) for (Stance to : new Stance[] {Stance.CURL, Stance.FALL, Stance.DEATH}) {
            SerpentMotion s = serpent(), plain = serpent();
            for (float t = 0; t < 1; t += 1 / 60F) {
                s.update(now(t, Stance.SWIM, 0));
                plain.update(now(t, Stance.SWIM, 0));
            }
            s.call("spin");
            smooth("rolling, then " + to, s, 1, 1 + after + 4, 1 / 60F, 14, t -> now(t, t < 1 + after ? Stance.SWIM : to, 0));
            for (float t = 1; t < 1 + after + 4; t += 1 / 60F) plain.update(now(t, t < 1 + after ? Stance.SWIM : to, 0));
            assertEquals(0, Math.IEEEremainder(s.pose()[z] - plain.pose()[z], 2 * Math.PI), 0.12F, "rolled for " + after + " s, then " + to);
        }
    }

    /** Woken while it peers about, its eyes don't start out of its head. */
    @Test
    void wokenAsItPeersItsEyesStayTheirSize() {
        int eye = bones.indexOf("eye_left") * 9 + 7;
        for (Stance to : new Stance[] {Stance.WAKE, Stance.HUNT}) for (float in = 0.25F; in < 3; in += 0.25F) {
            SerpentMotion s = serpent();
            float t = 0, up = in;
            for (; t < 4; t += 1 / 60F) s.update(now(t, Stance.CURL, 0));
            s.call("peer");
            for (; t < 4 + up; t += 1 / 60F) s.update(now(t, Stance.CURL, 0));
            for (; t < 8 + up; t += 1 / 60F) {
                s.update(now(t, to, 0));
                assertTrue(1 + s.pose()[eye] < 1.2F, to + " " + in + " s into its look: its eye is " + (1 + s.pose()[eye]) + " times as tall");
            }
        }
    }

    /** It turned a quarter and swims on: its body bends to that at once near the head, later at the tail, and then lies straight again. */
    @Test
    void itsBodyGoesWhereItsHeadWent() {
        SerpentMotion s = serpent(), straight = serpent();
        for (float t = 0; t < 2; t += 1 / 60F) {
            s.update(now(t, Stance.SWIM, 0));
            straight.update(now(t, Stance.SWIM, 0));
        }
        int near = bones.indexOf("body_2") * 9 + 1, far = bones.indexOf("body_" + (nature.links() - 1)) * 9 + 1;
        float most = 0, mostFar = 0, atNear = 0, atFar = 0, sum = 0;
        for (float t = 2; t < 7; t += 1 / 60F) {
            s.update(now(t, Stance.SWIM, Math.min(90, (t - 2) * 180)));
            straight.update(now(t, Stance.SWIM, 0));
            float n = Math.abs(s.pose()[near] - straight.pose()[near]), f = Math.abs(s.pose()[far] - straight.pose()[far]);
            if (n > most) { most = n; atNear = t; }
            if (f > mostFar) { mostFar = f; atFar = t; }
            sum = n + f;
        }
        assertTrue(most > 0.08F && mostFar > 0.08F, "its body hardly bends: " + most + " near its shoulders, " + mostFar + " by its tail");
        assertTrue(atFar > atNear + 0.4F, "the bend reached its shoulders at " + atNear + " and its tail at " + atFar);
        assertEquals(0, sum, 0.06F, "the turn is long done, and it is still bent");
    }

    @Test
    void theFirstFrameIsAlreadyThePose() {
        SerpentMotion s = serpent();
        s.update(now(3, Stance.CURL, 40));
        float[] rest = new float[rig.size() * 9];
        clips.get("curl").addLoop(0, 1, rest);
        assertArrayEquals(rest, s.pose(), 1e-4F, "come upon asleep it should lie coiled at once");
    }

    @Test
    void theSameMomentDrawnTwiceIsTheSamePose() {
        SerpentMotion s = serpent();
        for (float t = 0; t < 2; t += 0.05F) s.update(now(t, Stance.SWIM, t * 60));
        s.update(now(2, Stance.SWIM, 120));
        float[] once = s.pose().clone();
        s.update(now(2, Stance.SWIM, 120));
        assertArrayEquals(once, s.pose(), 1e-6F);
    }

    @Test
    void nothingTurnsInsideOut() {
        for (Stance st : Stance.values()) {
            SerpentMotion s = serpent();
            for (float t = 0; t < 12; t += 0.02F) {
                if (Math.round(t * 50) % 25 == 0) for (String c : List.of("hurt", "flinch_left", "flinch_right")) s.call(c);
                s.update(now(t, st, t * 30));
                float[] p = s.pose();
                for (int i = 0; i < p.length; i++) if (i % 9 > 5) assertTrue(1 + p[i] > 0, st + ": " + bones.get(i / 9) + " is " + (1 + p[i]) + " of its size");
            }
        }
    }

    @Test
    void everyClipItMayAskForIsThere() {
        for (String n : SerpentMotion.names(nature, own)) assertTrue(clips.containsKey(n), n);
    }
}
