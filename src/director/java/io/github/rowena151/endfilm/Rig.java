package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * What an actor's body and face do beyond the game's own animation: numbers sampled evenly over a shot, worked out by film/ingame/acting.py.
 * {@code "rig": [{"t": from, "fps": 48, "tracks": {"armR": [[forward, out, in, twist, elbow, weight], ...], ...}}, ...]}.
 */
final class Rig {
    private record Stretch(double from, double to, double fps, Map<String, float[][]> tracks) {}

    private final List<Stretch> all = new ArrayList<>();

    Rig(JsonArray stretches) {
        for (JsonElement e : stretches) {
            JsonObject o = e.getAsJsonObject();
            Map<String, float[][]> tracks = new HashMap<>();
            int longest = 0;
            for (var t : o.getAsJsonObject("tracks").entrySet()) {
                JsonArray rows = t.getValue().getAsJsonArray();
                float[][] v = new float[rows.size()][];
                for (int i = 0; i < v.length; i++) {
                    JsonArray r = rows.get(i).getAsJsonArray();
                    v[i] = new float[r.size()];
                    for (int k = 0; k < v[i].length; k++) v[i][k] = r.get(k).getAsFloat();
                }
                tracks.put(t.getKey(), v);
                longest = Math.max(longest, v.length);
            }
            double from = o.get("t").getAsDouble(), fps = o.get("fps").getAsDouble();
            all.add(new Stretch(from, from + (longest - 1) / fps, fps, tracks));
        }
    }

    @Nullable
    private Stretch stretch(double t) {
        for (Stretch s : all) if (t >= s.from - 1 && t <= s.to + 1) return s;
        return null;
    }

    boolean plays(double t) {
        return stretch(t) != null;
    }

    java.util.Set<String> names(double t) {
        Stretch s = stretch(t);
        return s == null ? java.util.Set.of() : s.tracks.keySet();
    }

    /** The track's numbers at {@code t}, or null where it has none. */
    @Nullable
    float[] at(String name, double t) {
        Stretch s = stretch(t);
        float[][] v = s == null ? null : s.tracks.get(name);
        if (v == null) return null;
        double k = Math.max(0, Math.min(v.length - 1, (t - s.from) * s.fps));
        int i = (int) k;
        float[] a = v[i], b = v[Math.min(v.length - 1, i + 1)], out = new float[a.length];
        float u = (float) (k - i);
        for (int c = 0; c < out.length; c++) out[c] = a[c] + (b[c] - a[c]) * u;
        return out;
    }
}
