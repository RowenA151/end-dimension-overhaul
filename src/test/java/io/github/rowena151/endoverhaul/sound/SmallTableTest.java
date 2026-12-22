package io.github.rowena151.endoverhaul.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.anim.life.LifeInput;
import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import io.github.rowena151.endoverhaul.anim.life.LifeState;
import io.github.rowena151.endoverhaul.anim.life.Lives;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SmallTableTest {
    @Test
    void aHerdIsAFewNearAnimals() {
        List<SmallTable.Near<String>> near = new ArrayList<>();
        for (int i = 0; i < 30; i++) near.add(new SmallTable.Near<>("scutter" + i, "scutter", 8 - i * 0.2));
        near.add(new SmallTable.Near<>("wyrm", "wyrm", 9));
        Map<String, Float> heard = SmallTable.heard(near, 7, 3, 0.5F);
        assertEquals(Set.of("scutter29", "scutter28", "scutter27", "wyrm"), stringKeys(heard));
        for (var e : heard.entrySet())
            assertEquals(switch (e.getKey()) { case "scutter28" -> 0.5F; case "scutter27" -> 0.25F; default -> 1F; }, e.getValue(), e.getKey());
        assertEquals(2, SmallTable.heard(near, 2, 3, 0.5F).size());
        assertEquals(0, SmallTable.heard(near, 0, 3, 0.5F).size());
    }

    private static Set<String> stringKeys(Map<String, Float> m) {
        return new HashSet<>(m.keySet());
    }

    /** The bone a creature's voice comes from is on its model. */
    @Test
    void everyMouthIsOnTheModel() throws Exception {
        List<String> bad = new ArrayList<>();
        for (var e : SmallTable.all().entrySet()) {
            if (e.getValue().mouth() == null || e.getKey().equals("aberrant")) continue; // the Aberrant is drawn as an Enderman: its eyes stand in
            Set<String> bones = new HashSet<>();
            try (var in = SmallTable.class.getResourceAsStream("/assets/endoverhaul/geo/" + e.getKey() + ".geo.json")) {
                if (in == null) {
                    bad.add(e.getKey() + " has no model");
                    continue;
                }
                for (JsonElement b : JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                        .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) bones.add(b.getAsJsonObject().get("name").getAsString());
            }
            if (!bones.contains(e.getValue().mouth())) bad.add(e.getKey() + " has no bone " + e.getValue().mouth());
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** Drawn or not, a creature breathes at about the same pace: where the model shows its breath, its row (used unseen) is close to that. */
    @Test
    void breathsMatchTheModel() {
        List<String> bad = new ArrayList<>();
        for (var e : SmallTable.all().entrySet()) {
            LifeProfile life = Lives.get(e.getKey());
            if (life == null || life.breathes.isEmpty() || e.getValue().breath() == 0) continue;
            LifeState s = new LifeState(life);
            int breaths = 0;
            for (int f = 0; f <= 60 * 60; f++) {
                s.update(new LifeInput(f / 60F, 12345, 0, 0, 0, 0, 0, 0, true, false, true, LifeInput.PLAIN), 1);
                if (s.breathedOut()) breaths++;
            }
            float seen = breaths == 0 ? 0 : 60F / breaths;
            if (seen < 1 || Math.abs(seen / e.getValue().breath() - 1) > 0.35F) bad.add(e.getKey() + " breathes every " + seen + " s, its row says " + e.getValue().breath());
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** A twitch is told once, at the frame it starts. */
    @Test
    void twitchesAreToldOnce() {
        LifeState s = new LifeState(Lives.get("chorus_moth"));
        int told = 0;
        for (int f = 0; f <= 60 * 60; f++) {
            s.update(new LifeInput(f / 60F, 99, 0, 0, 0, 0, 0, 0, true, false, true, LifeInput.PLAIN), 1);
            if (s.twitched() == null) continue;
            told++;
            s.update(new LifeInput(f / 60F, 99, 0, 0, 0, 0, 0, 0, true, false, true, LifeInput.PLAIN), 1); // the same frame drawn again (a shadow pass)
            assertTrue(s.twitched() == null, "told twice");
        }
        assertTrue(told > 15 && told < 150, "twitched " + told + " times a minute");
    }
}
