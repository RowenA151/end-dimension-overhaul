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
        assertEquals(10 * 0.6F, head[2 - 2], 0.5F, "head pitch follows the look");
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

    @Test
    void everyGeckoLibCreatureHasAProfile() throws IOException {
        List<String> missing = new ArrayList<>();
        try (var files = Files.list(ROOT.resolve("src/main/resources/assets/endoverhaul/geo"))) {
            files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".geo.json")).map(n -> n.substring(0, n.length() - 9))
                    .filter(m -> Lives.get(m) == null).forEach(missing::add);
        }
        assertTrue(missing.isEmpty(), "creatures without a life profile: " + missing);
    }
}
