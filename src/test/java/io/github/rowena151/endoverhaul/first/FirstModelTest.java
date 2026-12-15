package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The model files the code names are there: every First role has its own pieces on the First's model (and no piece
 * belongs to no role, or it would show on every First), and the Shellless Shulker's and Void Mote's animations exist.
 */
class FirstModelTest {
    private static final Path ASSETS = root().resolve("src/main/resources/assets/endoverhaul");

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        if (p == null) throw new IllegalStateException("no build.gradle above " + Path.of("").toAbsolutePath());
        return p;
    }

    private static JsonObject json(String file) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(file))).getAsJsonObject();
    }

    /** Bone name -> parent name ("" for a root). */
    private static Map<String, String> bones(String model) throws IOException {
        Map<String, String> out = new HashMap<>();
        for (JsonElement b : json("geo/" + model + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            JsonObject o = b.getAsJsonObject();
            out.put(o.get("name").getAsString(), o.has("parent") ? o.get("parent").getAsString() : "");
        }
        return out;
    }

    @Test
    void everyRoleHasItsOwnPieces() throws IOException {
        Map<String, String> bones = bones("the_first");
        int roleBones = 0;
        for (FirstRole r : FirstRole.values()) {
            if (r == FirstRole.NONE) continue;
            assertTrue(bones.containsKey(r.modelBone(0)), "no pieces for " + r);
            for (int i = 0; i < FirstRole.MODEL_GROUPS; i++) {
                String parent = bones.get(r.modelBone(i));
                if (parent == null) continue;
                roleBones++;
                assertTrue(bones.containsKey(parent) && !parent.startsWith("role_"), r.modelBone(i) + " hangs off " + parent);
            }
            assertTrue(Files.isRegularFile(ASSETS.resolve("textures/entity/the_first_" + r.id() + ".png")), "no texture for " + r);
        }
        // Every role_ bone is one the renderer knows to hide: none outside MODEL_GROUPS, none for an unknown role.
        assertEquals(roleBones, bones.keySet().stream().filter(n -> n.startsWith("role_")).count());
    }

    @Test
    void finishedModelsHaveTheAnimationsTheCodePlays() throws IOException {
        Map<String, String[]> used = Map.of(
                "shellless_shulker", new String[] {"idle", "walk", "death", "leap", "bite", "emerge", "hurt"},
                "void_mote", new String[] {"drift", "released", "fade"});
        for (var e : used.entrySet()) {
            JsonObject anims = json("animations/" + e.getKey() + ".animation.json").getAsJsonObject("animations");
            for (String a : e.getValue()) assertTrue(anims.has("animation." + e.getKey() + "." + a), e.getKey() + " has no " + a);
            assertTrue(Files.isRegularFile(ASSETS.resolve("geo/" + e.getKey() + ".geo.json")));
            assertTrue(Files.isRegularFile(ASSETS.resolve("textures/entity/" + e.getKey() + ".png")));
        }
    }
}
