package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class SwingWatchTest {
    @Test
    void onceASwingAndNeverForAWobble() {
        SwingWatch w = new SwingWatch(20);
        int n = 0;
        for (int f = 0; f < 600; f++) if (w.turned((float) (25 * Math.sin(f * Math.PI * 2 / 60) + 2 * Math.sin(f * 1.7)))) n++;
        assertEquals(10, n);
        SwingWatch still = new SwingWatch(20);
        for (int f = 0; f < 600; f++) assertTrue(!still.turned((float) (6 * Math.sin(f * 0.1))));
    }

    /** The real walks: each foot is heard once a stride, the two half a stride apart; and the wings once a beat. */
    @Test
    void hearsTheRealClips() throws Exception {
        for (String clip : new String[] {"walk", "stalk", "run", "stride"}) feet("threshold_keeper", clip, 20, "thigh_left", "thigh_right");
        feet("custodian", "walk", 25, "thigh_left", "thigh_right");
        for (String clip : new String[] {"walk", "run"}) feet("peeled", clip, 25, "thigh_left", "thigh_right");
        for (String clip : new String[] {"walk", "run"}) feet("shellward", clip, 30, "leg_fl", "leg_fr");
        feet("ingestor", "walk", 8, "leg_front_left", "leg_front_right");
        for (String clip : new String[] {"stalk", "stretch_walk"}) feet("the_first", clip, 20, "thigh_left", "thigh_right");
        assertEquals(1, turns("cluster_dragon", "hover", "wing_arm_left", 2, 22).size());
        assertEquals(1, turns("cluster_dragon", "fly", "wing_arm_left", 2, 22).size());
        assertEquals(1, turns("wild_dragon", "fly", "wing_arm_left", 2, 22).size());
        assertTrue(turns("wild_dragon", "glide", "wing_arm_left", 2, 22).isEmpty(), "still wings are silent");
        assertTrue(!turns("wyrm_shadow", "climb", "skirt_left_2", 2, 14).isEmpty());
    }

    private static void feet(String model, String clip, float least, String left, String right) throws Exception {
        var l = turns(model, clip, left, 0, least);
        var r = turns(model, clip, right, 0, least);
        assertEquals(1, l.size(), model + " " + clip + " left " + l);
        assertEquals(1, r.size(), model + " " + clip + " right " + r);
        double apart = Math.abs(l.get(0) - r.get(0));
        assertTrue(apart > 0.3 && apart < 0.7, model + " " + clip + ": feet " + apart + " of a stride apart");
    }

    /** When in the clip (0..1) the limb turns, over its second time round. Clip files hold a forward thigh and a raised left wing as negative. */
    private static java.util.List<Double> turns(String model, String clip, String bone, int axis, float least) throws Exception {
        JsonObject a = JsonParser.parseString(Files.readString(root().resolve("src/main/resources/assets/endoverhaul/animations/" + model + ".animation.json")))
                .getAsJsonObject().getAsJsonObject("animations").getAsJsonObject("animation." + model + "." + clip);
        double length = a.get("animation_length").getAsDouble();
        var keys = new TreeMap<Double, Double>();
        a.getAsJsonObject("bones").getAsJsonObject(bone).getAsJsonObject("rotation").entrySet().forEach(e -> {
            var v = e.getValue();
            if (v.isJsonObject() && v.getAsJsonObject().has("post")) v = v.getAsJsonObject().get("post");
            if (v.isJsonObject()) v = v.getAsJsonObject().get("vector");
            keys.put(Double.parseDouble(e.getKey()), v.getAsJsonArray().get(axis).getAsDouble());
        });
        SwingWatch w = new SwingWatch(least);
        var out = new java.util.ArrayList<Double>();
        for (int f = 0; f < 400; f++) {
            double t = f % 200 / 200.0 * length;
            var lo = keys.floorEntry(t);
            var hi = keys.ceilingEntry(t);
            if (lo == null) lo = hi;
            if (hi == null) hi = lo;
            double k = hi.getKey().equals(lo.getKey()) ? 0 : (t - lo.getKey()) / (hi.getKey() - lo.getKey());
            if (w.turned((float) -(lo.getValue() + k * (hi.getValue() - lo.getValue()))) && f >= 200) out.add(f % 200 / 200.0);
        }
        return out;
    }

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (!Files.exists(p.resolve("build.gradle"))) p = p.getParent();
        return p;
    }
}
