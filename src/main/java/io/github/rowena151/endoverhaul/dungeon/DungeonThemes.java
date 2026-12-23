package io.github.rowena151.endoverhaul.dungeon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * The dungeon theme table from data: every {@code data/<ns>/dungeon_themes/<name>.json} is one
 * {@link ThemeTable.Theme} named {@code <ns>:<name>}. A data pack adds, replaces or (with {@code "weight": 0}) turns off
 * a theme. Format:
 *
 * <pre>
 * { "biomes": ["endoverhaul:chorus_grove"], "life": "alive" | "quiet" | "any", "weight": 10,
 *   "loot": "endoverhaul:dungeon/hollow_pith",
 *   "waves": [ [ {"entity": "endoverhaul:seam_crawler", "count": 4, "from": "ring", "after": 0, "lead": false, "fixed": false} ], ... ],
 *   "hazards": {"blinkTraps": 2, "beams": 1, "pulses": 1, "falls": 3, "lifts": 2, "fall": "minecraft:purpur_block"} }
 * </pre>
 * {@code from} ({@link ThemeTable.From}, default any), {@code after} (ticks into the wave), {@code lead} and {@code fixed}
 * (the squad keeps its count, whatever {@code dungeons.mobFactor} says) are optional.
 * {@code biomes} may name underground biomes (a cave theme, chosen where such a cave lies under or near the dungeon's
 * island); {@code hazards} is optional (the arena's traps while a run is fought, {@link DungeonHazards}).
 */
public final class DungeonThemes extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    public static final String DIRECTORY = "dungeon_themes";
    private static volatile List<ThemeTable.Theme> themes = List.of();

    private DungeonThemes() {
        super(GSON, DIRECTORY);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new DungeonThemes()));
    }

    /** Every loaded theme. */
    public static List<ThemeTable.Theme> all() {
        return themes;
    }

    public static Optional<ThemeTable.Theme> byId(String id) {
        for (ThemeTable.Theme t : themes) if (t.id().equals(id)) return Optional.of(t);
        return Optional.empty();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        List<ThemeTable.Theme> out = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                out.add(parse(id.toString(), json.getAsJsonObject()));
            } catch (RuntimeException e) {
                EndOverhaul.LOGGER.error("Dungeon theme {} could not be read: {}", id, e.getMessage());
            }
        });
        out.sort(java.util.Comparator.comparing(ThemeTable.Theme::id));
        themes = List.copyOf(out);
        EndOverhaul.LOGGER.debug("Loaded {} dungeon themes", out.size());
    }

    static ThemeTable.Theme parse(String id, JsonObject o) {
        List<String> biomes = new ArrayList<>();
        for (JsonElement b : GsonHelper.getAsJsonArray(o, "biomes", new JsonArray())) biomes.add(b.getAsString());
        List<List<ThemeTable.Spawn>> waves = new ArrayList<>();
        for (JsonElement w : GsonHelper.getAsJsonArray(o, "waves")) {
            List<ThemeTable.Spawn> wave = new ArrayList<>();
            for (JsonElement s : w.getAsJsonArray()) {
                JsonObject so = s.getAsJsonObject();
                wave.add(new ThemeTable.Spawn(GsonHelper.getAsString(so, "entity"), Math.max(1, GsonHelper.getAsInt(so, "count", 1)),
                        ThemeTable.From.parse(GsonHelper.getAsString(so, "from", "any")), Math.max(0, GsonHelper.getAsInt(so, "after", 0)), GsonHelper.getAsBoolean(so, "lead", false), GsonHelper.getAsBoolean(so, "fixed", false)));
            }
            if (!wave.isEmpty()) waves.add(wave);
        }
        ThemeTable.Hazards hazards = ThemeTable.Hazards.NONE;
        if (o.has("hazards")) {
            JsonObject h = GsonHelper.getAsJsonObject(o, "hazards");
            hazards = new ThemeTable.Hazards(GsonHelper.getAsInt(h, "blinkTraps", 0), GsonHelper.getAsInt(h, "beams", 0),
                    GsonHelper.getAsInt(h, "pulses", 0), GsonHelper.getAsInt(h, "falls", 0), GsonHelper.getAsInt(h, "lifts", 0),
                    GsonHelper.getAsString(h, "fall", "minecraft:end_stone"));
        }
        return new ThemeTable.Theme(id, biomes, ThemeTable.Life.parse(GsonHelper.getAsString(o, "life", "any")), GsonHelper.getAsInt(o, "weight", 10), waves,
                GsonHelper.getAsString(o, "loot", "endoverhaul:dungeon/common"), hazards);
    }
}
