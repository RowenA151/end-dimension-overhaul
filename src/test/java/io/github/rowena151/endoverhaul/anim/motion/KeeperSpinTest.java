package io.github.rowena151.endoverhaul.anim.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The Threshold Keeper's spin goes round as its sweep lands: 24 ticks after it begins, and 13 after that again, less the 3 GeckoLib takes to blend in. */
class KeeperSpinTest {
    private static JsonObject clip(String name) throws Exception {
        try (var in = new InputStreamReader(KeeperSpinTest.class.getResourceAsStream("/assets/endoverhaul/animations/threshold_keeper.animation.json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("animations").getAsJsonObject("animation.threshold_keeper." + name);
        }
    }

    /** How far round the whole of it stands at {@code at} seconds, degrees. */
    private static float turn(JsonObject clip, float at) {
        float t0 = 0, a0 = 0;
        for (var e : clip.getAsJsonObject("bones").getAsJsonObject("root").getAsJsonObject("rotation").entrySet()) {
            float t = Float.parseFloat(e.getKey()), a = e.getValue().getAsJsonObject().getAsJsonArray("vector").get(1).getAsFloat();
            assertTrue(Math.abs(a) <= 220, "it stands " + a + " degrees round: broken off there, it would whirl back");
            if (t >= at) return t == t0 ? a : a0 + (a - a0) * (at - t0) / (t - t0);
            t0 = t;
            a0 = a;
        }
        return a0;
    }

    @Test
    void itIsThreeQuartersRoundAsTheBlowLands() throws Exception {
        JsonObject first = clip("sweep"), again = clip("sweep_again");
        assertEquals(90, turn(first, (24 - 3) / 20F), 8);
        assertEquals(90, turn(again, (13 - 3) / 20F), 8);
        assertEquals(0, turn(first, 0), 0.01F);
        assertEquals(0, turn(again, 0), 0.01F);
        // done before it sags open, 8 ticks into the frame after the blow
        assertEquals(0, turn(first, 1.05F + 0.3F), 0.5F);
        assertEquals(0, turn(again, 0.5F + 0.3F), 0.5F);
    }
}
