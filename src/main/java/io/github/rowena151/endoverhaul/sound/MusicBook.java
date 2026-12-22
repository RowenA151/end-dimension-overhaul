package io.github.rowena151.endoverhaul.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * What the End can play, read from {@code assets/endoverhaul/music.json} (written by scripts/music/tracks.py; a resource
 * pack may replace it): each biome's mood, each mood's pieces by weight, each piece's key, and the short phrases a
 * creature or an item can bring in. Ids are plain strings, so this stays free of Minecraft types.
 */
public record MusicBook(Map<String, String> biomes, Map<String, Map<String, Integer>> moods, Set<String> quiet, Map<String, Integer> keys,
        Map<String, String> entities, Map<String, String> items) {
    public static final MusicBook EMPTY = new MusicBook(Map.of(), Map.of(), Set.of(), Map.of(), Map.of(), Map.of());

    public static MusicBook read(Reader in) {
        JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
        Map<String, Map<String, Integer>> moods = new HashMap<>();
        for (var e : o.getAsJsonObject("moods").entrySet()) {
            Map<String, Integer> w = new LinkedHashMap<>();
            for (var t : e.getValue().getAsJsonObject().entrySet()) w.put(t.getKey(), t.getValue().getAsInt());
            moods.put(e.getKey(), w);
        }
        Set<String> quiet = new HashSet<>();
        for (JsonElement q : o.getAsJsonArray("quiet")) quiet.add(q.getAsString());
        Map<String, Integer> keys = new HashMap<>();
        o.getAsJsonObject("keys").entrySet().forEach(e -> keys.put(e.getKey(), e.getValue().getAsInt()));
        Map<String, String> biomes = new HashMap<>(), entities = new HashMap<>(), items = new HashMap<>();
        o.getAsJsonObject("biomes").entrySet().forEach(e -> biomes.put(e.getKey(), e.getValue().getAsString()));
        for (var p : o.getAsJsonObject("phrases").entrySet()) {
            JsonObject by = p.getValue().getAsJsonObject();
            for (JsonElement q : by.getAsJsonArray("entities")) entities.put(q.getAsString(), p.getKey());
            for (JsonElement q : by.getAsJsonArray("items")) items.put(q.getAsString(), p.getKey());
        }
        return new MusicBook(biomes, moods, quiet, keys, entities, items);
    }

    public Map<String, Integer> mood(String name) {
        return moods.getOrDefault(name, Map.of());
    }

    public int key(String track) {
        return keys.getOrDefault(track, 0);
    }
}
