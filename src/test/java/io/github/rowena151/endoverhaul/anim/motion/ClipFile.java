package io.github.rowena151.endoverhaul.anim.motion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads a creature's clips as the game does, without the game. */
public final class ClipFile {
    private ClipFile() {}

    /** Every clip of {@code model} into {@code clips}, and the bones they move into {@code bones}. */
    public static void read(String model, List<String> bones, Map<String, MotionClip> clips) throws Exception {
        JsonObject all;
        try (InputStream in = ClipFile.class.getResourceAsStream("/assets/endoverhaul/animations/" + model + ".animation.json")) {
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
    }
}
