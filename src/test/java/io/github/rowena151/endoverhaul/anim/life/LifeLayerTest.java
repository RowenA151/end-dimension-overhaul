package io.github.rowena151.endoverhaul.anim.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The life layer (anim/life): springs settle, blinks and flicks stay in range, and every profile names real bones. */
class LifeLayerTest {
    private static final Path ROOT = root();

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        if (p == null) throw new IllegalStateException("no build.gradle above " + Path.of("").toAbsolutePath());
        return p;
    }

    @Test
    void springSettlesOnItsTarget() {
        Spring s = new Spring();
        for (int i = 0; i < 400; i++) s.step(10, 1 / 60F, 2, 0.4F);
        assertEquals(10, s.value, 0.05);
        Spring big = new Spring();
        big.step(5, 0.25F, 6, 0.2F); // one long frame stays finite and sane
        assertTrue(Float.isFinite(big.value) && Math.abs(big.value) < 20, "long frame blew up: " + big.value);
    }

    @Test
    void spinsTurnSteadilyWithinOneTurnAndNeverJumpAtTheWrap() {
        assertEquals(30, LifeState.spinStep(0, 60, 0.5F), 1e-3);
        assertEquals(350, LifeState.spinStep(20, -60, 0.5F), 1e-3); // backwards wraps into 0..360
        assertEquals(10, LifeState.spinStep(350, 40, 0.5F), 1e-3);
        LifeProfile p = LifeProfile.of("test").spin("lattice", LifeProfile.Axis.Y, 70).build();
        LifeState st = new LifeState(p);
        float before = 0, after = 0;
        for (int i = 0; i <= 10; i++) before = st.update(input(1199.5F + i * 0.05F), 1).get("lattice")[1];
        after = st.update(input(0.05F), 1).get("lattice")[1]; // the clock wrapped (LifeLayer wraps it every 1200 s)
        assertEquals(before, after, 1e-3, "a spin jumped when the clock wrapped");
        float next = st.update(input(0.1F), 1).get("lattice")[1];
        assertEquals((before + 70 * 0.05F) % 360, next, 1e-2);
    }

    private static LifeInput input(float time) {
        return new LifeInput(time, 7, 0, 0, 0, 0, 0, 0, true, false, false);
    }

    @Test
    void blinksAreBriefAndRegular() {
        int shut = 0, n = 0;
        for (float t = 0; t < 600; t += 0.02F, n++) {
            float c = Blinks.closed(t, 12345, 4, 0.18F, 0.15F);
            assertTrue(c >= 0 && c <= 1);
            if (c > 0.5F) shut++;
        }
        double share = shut / (double) n;
        assertTrue(share > 0.005 && share < 0.06, "eyes shut " + share + " of the time");
        for (float t = 0; t < 120; t += 0.03F) {
            float f = Blinks.flick(t, 99, 3, 3.5F);
            assertTrue(f >= -1 && f <= 1);
        }
    }

    @Test
    void stillCreatureOnlyBreathesAndLooks() {
        LifeState st = new LifeState(Lives.get("tear_frog"));
        Map<String, float[]> o = null;
        for (int i = 0; i < 200; i++) o = st.update(new LifeInput(i / 60F, 1, 30, 0, 0, 0, 20, 10, true, false, true), 1);
        float[] head = o.get("head");
        assertEquals(20 * 0.8F, head[1], 0.5F, "head yaw follows the look");
        assertEquals(10 * 0.6F, head[0], 0.5F, "head pitch follows the look");
        for (Map.Entry<String, float[]> en : o.entrySet())
            if (!en.getKey().equals("head")) {
                float[] v = en.getValue();
                assertEquals(0, v[1], 1e-4, en.getKey() + " turned while standing still");
                assertEquals(0, v[2], 1e-4, en.getKey() + " rolled while standing still");
            }
    }

    @Test
    void motionPushesTheRightWay() {
        // a right turn (yaw rising): the dragon's tail lags into the turn, +Y
        LifeState st = new LifeState(Lives.get("cluster_dragon"));
        float yaw = 0;
        Map<String, float[]> o = null;
        for (int i = 0; i < 40; i++) o = st.update(new LifeInput(i / 60F, 7, yaw += 1.5F, 8, 0, 0, 0, 0, true, false, false), 1);
        assertTrue(o.get("tail_2")[1] > 0, "tail swung the wrong way in a right turn: " + o.get("tail_2")[1]);
        // walking forward: an End Brewer's hanging arms trail back (-X)
        st = new LifeState(Lives.get("end_brewer"));
        for (int i = 0; i < 120; i++) o = st.update(new LifeInput(i / 60F, 7, 0, 3, 0, 0, 0, 0, true, false, true), 1);
        assertTrue(o.get("arm_left")[0] < 0, "arms swung forward while walking: " + o.get("arm_left")[0]);
        // rising: the Grazer's body tips nose-up (+X)
        st = new LifeState(Lives.get("breath_grazer"));
        float maxX = 0;
        for (int i = 0; i < 90; i++) {
            o = st.update(new LifeInput(i / 60F, 7, 0, 0, 0, 3, 0, 0, true, false, false), 1);
            maxX = Math.max(maxX, o.get("body")[0]);
        }
        assertTrue(maxX > 1, "body did not tip up when climbing: " + maxX);
        // a right turn at speed: the Grazer banks into it, right side down (-Z; +Z lifts a GeckoLib bone's right side)
        st = new LifeState(Lives.get("breath_grazer"));
        float yaw2 = 0;
        for (int i = 0; i < 90; i++) o = st.update(new LifeInput(i / 60F, 7, yaw2 += 1.5F, 3.5F, 0, 0, 0, 0, true, false, false), 1);
        assertTrue(o.get("body")[2] < -1, "banked out of a right turn: " + o.get("body")[2]);
    }

    @Test
    void turningSwingsATailAndItSettles() {
        LifeState st = new LifeState(Lives.get("cluster_dragon"));
        float yaw = 0, max = 0;
        Map<String, float[]> o = null;
        for (int i = 0; i < 120; i++) { // a 2 s turn at 90 deg/s
            yaw += 1.5F;
            o = st.update(new LifeInput(i / 60F, 7, yaw, 8, 0, 0, 0, 0, true, false, false), 1);
            max = Math.max(max, Math.abs(o.get("tail_4")[1]));
        }
        assertTrue(max > 1, "tail barely moved in a turn: " + max);
        for (int i = 120; i < 900; i++) o = st.update(new LifeInput(i / 60F, 7, yaw, 0, 0, 0, 0, 0, true, false, false), 1);
        assertTrue(Math.abs(o.get("tail_4")[1]) < 2.5F, "tail did not settle: " + o.get("tail_4")[1]);
    }

    @Test
    void repeatedFrameChangesNothing() {
        LifeState st = new LifeState(Lives.get("void_drifter"));
        st.update(new LifeInput(1, 3, 0, 2, 0, 0, 0, 0, true, false, false), 1);
        float[] a = st.update(new LifeInput(1.1F, 3, 10, 2, 0, 0, 0, 0, true, false, false), 1).get("body_3").clone();
        float[] b = st.update(new LifeInput(1.1F, 3, 10, 2, 0, 0, 0, 0, true, false, false), 1).get("body_3");
        assertEquals(java.util.Arrays.toString(a), java.util.Arrays.toString(b));
    }

    @Test
    void everyProfileNamesBonesInItsModel() throws IOException {
        List<String> bad = new ArrayList<>();
        for (LifeProfile p : Lives.all().values()) {
            Path geo = ROOT.resolve("src/main/resources/assets/endoverhaul/geo/" + p.model + ".geo.json");
            if (!Files.isRegularFile(geo)) {
                bad.add(p.model + ": no geo file");
                continue;
            }
            Set<String> names = new HashSet<>();
            JsonElement root = JsonParser.parseString(Files.readString(geo));
            for (JsonElement b : root.getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones"))
                names.add(b.getAsJsonObject().get("name").getAsString());
            for (String bone : p.bones()) if (!names.contains(bone)) bad.add(p.model + ": " + bone);
        }
        assertTrue(bad.isEmpty(), "profiles name missing bones: " + bad);
    }

    /**
     * Geos drawn over another creature's bones, whose animation files start from that creature's clips (the Chainbound
     * Crawler's are the Seam Crawler's plus its own lash clips, over extra plate and chain bones): every base bone must
     * still be there, hinged in the same place.
     */
    /** Models of things that aren't alive. */
    private static final java.util.Set<String> THINGS = java.util.Set.of("stilled_irons", "custodian_plates", "gathered_hand");
    private static final java.util.Map<String, String> SHARED_RIGS = java.util.Map.of();
    /** Variants play their parent's clips too, on longer legs, feelers or rods of their own: every bone is there, on the same parent. */
    private static final java.util.Map<String, String> VARIANTS = java.util.Map.of("gale_scutter", "scutter", "hushed_scutter", "scutter", "storm_shardmole", "shardmole",
            "eggshell_knucklebone", "knucklebone", "hushed_peeled", "peeled");

    private static java.util.Map<String, String> bonePivots(String model) throws IOException {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        JsonElement root = JsonParser.parseString(Files.readString(ROOT.resolve("src/main/resources/assets/endoverhaul/geo/" + model + ".geo.json")));
        for (JsonElement b : root.getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            var o = b.getAsJsonObject();
            out.put(o.get("name").getAsString(), String.valueOf(o.get("pivot")) + " " + o.get("rotation") + " " + o.get("parent"));
        }
        return out;
    }

    /** A shared-rig geo plays the other's clips, so it has every one of its bones, hinged in the same place. */
    @Test
    void sharedRigsKeepTheBaseBones() throws IOException {
        List<String> bad = new ArrayList<>();
        for (var e : SHARED_RIGS.entrySet()) {
            var base = bonePivots(e.getValue());
            var skin = bonePivots(e.getKey());
            for (var b : base.entrySet()) if (!b.getValue().equals(skin.get(b.getKey()))) bad.add(e.getKey() + ": " + b.getKey());
        }
        for (var e : VARIANTS.entrySet()) {
            var base = bonePivots(e.getValue());
            var skin = bonePivots(e.getKey());
            for (var b : base.entrySet()) {
                String own = skin.get(b.getKey()), parent = b.getValue().substring(b.getValue().lastIndexOf(' '));
                if (own == null || !own.endsWith(parent)) bad.add(e.getKey() + ": " + b.getKey());
            }
        }
        assertTrue(bad.isEmpty(), "shared-rig bones missing or moved: " + bad);
    }

    @Test
    void everyGeckoLibCreatureHasAProfile() throws IOException {
        List<String> missing = new ArrayList<>();
        try (var files = Files.list(ROOT.resolve("src/main/resources/assets/endoverhaul/geo"))) {
            files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".geo.json")).map(n -> n.substring(0, n.length() - 9))
                    .filter(m -> !THINGS.contains(m))
                    .filter(m -> Lives.get(VARIANTS.getOrDefault(m, SHARED_RIGS.getOrDefault(m, m))) == null).forEach(missing::add);
        }
        assertTrue(missing.isEmpty(), "creatures without a life profile: " + missing);
    }

    @Test
    void aSleeperShutsItsEyesAndHoldsItsHeadAndWakesQuickly() {
        LifeProfile p = LifeProfile.of("x").look("head").breathe("chest", 3, 0.03F).blink(4, 0.18F, "eye").build();
        LifeState st = new LifeState(p);
        java.util.Map<String, float[]> o = null;
        int f = 0;
        for (; f < 300; f++) o = st.update(mood(f / 60F, LifeInput.DOZING), 1);
        assertEquals(0, o.get("head")[0], 1, "its doze clip lays its head down, not this");
        assertEquals(0, o.get("head")[1], 1, "a sleeper still looks about");
        assertTrue(o.get("eye")[7] < 0.2F, "its eyes are open");
        for (; f < 330; f++) o = st.update(mood(f / 60F, LifeInput.ALERT), 1);
        assertTrue(o.get("head")[0] > 0, "half a second after it woke its head is still down");
        assertTrue(o.get("eye")[7] > 0.8F, "half a second after it woke its eyes are still shut");
    }

    @Test
    void aDazedOneReelsAndSquintsAndGetsOverIt() {
        LifeProfile p = LifeProfile.of("test").look("head", 1, 1).blink(4, 0.18F, "eye").build();
        LifeState st = new LifeState(p);
        int f = 0;
        float left = 0, right = 0, eye = 1;
        Map<String, float[]> o = Map.of();
        for (; f < 180; f++) {
            o = st.update(mood(f / 60F, LifeInput.DAZED), 1);
            left = Math.min(left, o.get("head")[1]);
            right = Math.max(right, o.get("head")[1]);
            if (f > 30) eye = Math.min(eye, o.get("eye")[7]);
        }
        assertTrue(left < -8 && right > 8 && right - left < 90, "its head turned from " + left + " to " + right);
        assertTrue(eye < 0.3F, "its eyes never shut further than " + eye);
        for (; f < 420; f++) o = st.update(mood(f / 60F, LifeInput.PLAIN), 1);
        assertEquals(30, o.get("head")[1], 2, "four seconds on it still isn't looking where it should");
    }

    private static LifeInput mood(float time, byte mood) {
        return new LifeInput(time, 7, 0, 0, 0, 0, 30, 0, true, false, true, mood);
    }
}
