package io.github.rowena151.endoverhaul.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClipTableTest {
    @Test
    void theStrongestMomentsInOrder() {
        float[] motion = new float[60]; // three seconds
        ClipPeaks.add(motion, 0.5F, 0.7F, 20);
        ClipPeaks.add(motion, 1.5F, 1.7F, -40);
        ClipPeaks.add(motion, 1.9F, 2.1F, 30); // too soon after the one before
        ClipPeaks.add(motion, 2.6F, 2.8F, 5); // too slight
        assertEquals(1, ClipPeaks.of(motion, 1).size());
        assertEquals(1.6F, ClipPeaks.of(motion, 1).get(0), 0.11F);
        List<Float> all = ClipPeaks.of(motion, 5);
        assertEquals(2, all.size());
        assertEquals(0.6F, all.get(0), 0.11F);
        assertTrue(ClipPeaks.of(new float[60], 3).isEmpty());
    }

    @Test
    void aSetAngleOnTheSpotIsNoCrash() {
        float[] motion = new float[4];
        ClipPeaks.add(motion, 0.1F, 0.1F, 90); // two keys at one time
        ClipPeaks.add(motion, 0.15F, 9, 90); // past the end
        assertTrue(ClipPeaks.of(motion, 3).size() <= 1);
    }

    @Test
    void clipsSoundLikeWhatTheyShow() {
        assertEquals(SmallTable.Kind.GREET, ClipTable.of("free_greet").kind());
        assertEquals(SmallTable.Kind.BREATH, ClipTable.of("glide_yawn").kind());
        assertEquals(SmallTable.Kind.FIDGET, ClipTable.of("look_up").kind());
        assertEquals(SmallTable.Kind.SHIFT, ClipTable.of("idle_hitch").kind());
        assertEquals(SmallTable.Kind.SHIFT, ClipTable.of("tail_sweep").kind());
        for (String quiet : List.of("swell_up", "bite", "slam_windup", "roar", "perch_roar", "sweep", "hurt", "free_hurt", "death", "charge", "swim", "walk", "free_walk", "idle", "leap", "eat"))
            assertNull(ClipTable.of(quiet), quiet);
    }

    /** One-off moments of company are heard for every creature that has them. */
    @Test
    void everyGreetingIsHeard() throws Exception {
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (String creature : SmallTable.all().keySet()) {
            try (var in = ClipTable.class.getResourceAsStream("/assets/endoverhaul/animations/" + creature + ".animation.json")) {
                if (in == null) continue;
                JsonObject clips = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
                for (String clip : clips.keySet()) {
                    String name = clip.substring(clip.lastIndexOf('.') + 1);
                    if (!name.endsWith("greet") && !name.equals("perk") && !name.equals("look_up")) continue;
                    n++;
                    assertNotNull(ClipTable.of(name), clip);
                    if (clips.getAsJsonObject(clip).has("loop") && clips.getAsJsonObject(clip).get("loop").toString().equals("true")) bad.add(clip + " goes round: it is a moment, not a pose");
                }
            }
        }
        assertTrue(n > 60, "found only " + n);
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
