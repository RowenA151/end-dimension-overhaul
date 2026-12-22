package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Field Guide (optional): every creature the mod registers has a written entry in the guide, and the guide's data
 * ({@code data/endoverhaul/fieldguide/...}, the {@code fieldguide} tags) names only things that exist. The first two run
 * without Field Guide too, so a new creature without an entry fails in CI; the last asks a loaded Field Guide itself.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FieldGuideGameTests {
    private FieldGuideGameTests() {}

    /** Field Guide's description key for an entity: {@code fieldguide.<kind>.<namespace>.<path>.description}. */
    static String descriptionKey(ResourceLocation id) {
        return "fieldguide.entity." + id.getNamespace() + "." + id.getPath() + ".description";
    }

    /** Long enough for a field note, short enough that the guide's page shows most of it without scrolling. */
    static final int MAX_DESCRIPTION = 260;
    private static final TagKey<EntityType<?>> BLACKLISTED =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("fieldguide", "blacklisted"));

    private static JsonObject lang() {
        try (InputStream in = EndOverhaul.class.getResourceAsStream("/assets/endoverhaul/lang/en_us.json")) {
            if (in == null) throw new IllegalStateException("no en_us.json on the class path");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A creature: a living thing a player can meet, so it belongs in the guide (not a bolt, marker or projectile, nor the skin a Second Skin leaves standing). */
    private static boolean creature(EntityType<?> type) {
        return DefaultAttributes.hasSupplier(type) && type != io.github.rowena151.endoverhaul.registry.ModMoult.EMPTY_SKIN.get();
    }

    private static List<EntityType<?>> ours() {
        List<EntityType<?>> out = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE)
            if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(EndOverhaul.MODID)) out.add(type);
        return out;
    }

    /** Our own {@code fieldguide/<dir>} JSON files, from the live data packs. */
    private static Map<ResourceLocation, Resource> ownData(ResourceManager rm, String dir) {
        Map<ResourceLocation, Resource> all = rm.listResources("fieldguide/" + dir, p -> p.getPath().endsWith(".json"));
        all.keySet().removeIf(id -> !id.getNamespace().equals(EndOverhaul.MODID));
        return all;
    }

    private static JsonObject read(Resource r) {
        try (Reader in = r.openAsReader()) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The values under {@code one} (a string) or {@code many} (an array) in {@code o}. */
    private static List<String> list(JsonObject o, String one, String many) {
        List<String> out = new ArrayList<>();
        if (o.has(one)) out.add(o.get(one).getAsString());
        if (o.has(many)) for (JsonElement e : o.getAsJsonArray(many)) out.add(e.getAsString());
        return out;
    }

    /** Entities our category files add by hand (ones Field Guide's own sorting would leave out). */
    private static Set<ResourceLocation> listedByHand(ResourceManager rm) {
        Set<ResourceLocation> out = new HashSet<>();
        for (Resource r : ownData(rm, "categories").values())
            for (JsonElement e : read(r).getAsJsonArray("contents")) {
                JsonObject o = e.getAsJsonObject();
                if (o.get("type").getAsString().equals("entry")) out.add(ResourceLocation.parse(o.get("id").getAsString()));
            }
        return out;
    }

    private static void fail(GameTestHelper h, List<String> bad) {
        if (!bad.isEmpty()) throw new GameTestAssertException(bad.size() + " gaps:\n" + String.join("\n", bad));
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void everyCreatureHasAFieldGuideEntry(GameTestHelper h) {
        JsonObject lang = lang();
        Set<ResourceLocation> byHand = listedByHand(h.getLevel().getServer().getResourceManager());
        List<String> bad = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (EntityType<?> type : ours()) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String p = id.getPath();
            if (!creature(type)) {
                // Field Guide lists a MISC type with a spawn egg, and anything else unless it is blacklisted.
                if (!type.is(BLACKLISTED)) bad.add("not a creature, so it must be in #fieldguide:blacklisted: " + p);
                continue;
            }
            String key = descriptionKey(id);
            keys.add(key);
            if (!lang.has(key) || lang.get(key).getAsString().isBlank()) bad.add("creature has no Field Guide entry (" + key + "): " + p);
            else if (lang.get(key).getAsString().length() > MAX_DESCRIPTION)
                bad.add("Field Guide entry longer than " + MAX_DESCRIPTION + " characters: " + p);
            if (type.is(BLACKLISTED)) bad.add("creature is blacklisted from the Field Guide: " + p);
            // Field Guide's auto-populated Animals and Monsters skip MISC types without a spawn egg; those need a hand entry.
            boolean auto = type.getCategory() != MobCategory.MISC || SpawnEggItem.byId(type) != null;
            if (!auto && !byHand.contains(id)) bad.add("Field Guide won't list it (MISC, no egg): add it to a fieldguide/categories file: " + p);
        }
        String prefix = "fieldguide.entity." + EndOverhaul.MODID + ".";
        for (String k : lang.keySet())
            if (k.startsWith(prefix) && k.endsWith(".description") && !keys.contains(k)) bad.add("Field Guide entry for no creature: " + k);
        fail(h, bad);
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void fieldGuideDataNamesRealThings(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ResourceManager rm = server.getResourceManager();
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        List<String> bad = new ArrayList<>();
        Map<String, List<String>> files = Map.of("biome_modifiers", List.of("biome"), "loot_modifiers", List.of("item"));
        for (var kind : files.entrySet()) {
            for (var f : ownData(rm, kind.getKey()).entrySet()) {
                for (JsonElement e : read(f.getValue()).getAsJsonArray("additions")) {
                    JsonObject o = e.getAsJsonObject();
                    for (String entry : list(o, "entry", "entries")) {
                        ResourceLocation id = ResourceLocation.parse(entry.contains("#") ? entry.substring(0, entry.indexOf('#')) : entry);
                        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) bad.add(f.getKey() + ": no entity " + entry);
                    }
                    for (String v : list(o, "value", "values")) {
                        ResourceLocation id = ResourceLocation.parse(v);
                        boolean ok = kind.getKey().equals("biome_modifiers") ? biomes.containsKey(id) : BuiltInRegistries.ITEM.containsKey(id);
                        if (!ok) bad.add(f.getKey() + ": no " + kind.getValue().get(0) + " " + v);
                    }
                }
            }
        }
        for (var f : ownData(rm, "variants").entrySet())
            for (JsonElement e : read(f.getValue()).getAsJsonArray("entries")) {
                JsonObject o = e.getAsJsonObject();
                if (!BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(o.get("id").getAsString())))
                    bad.add(f.getKey() + ": no entity " + o.get("id").getAsString());
                JsonArray vs = o.getAsJsonArray("variants");
                if (vs == null || vs.isEmpty()) bad.add(f.getKey() + ": no variants for " + o.get("id").getAsString());
            }
        for (ResourceLocation id : listedByHand(rm))
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) bad.add("categories: no entity " + id);
        // Every End creature that lives somewhere in the End is placed: Field Guide can't read our code-driven spawns.
        Set<String> placed = new HashSet<>();
        for (Resource r : ownData(rm, "biome_modifiers").values())
            for (JsonElement e : read(r).getAsJsonArray("additions")) placed.addAll(list(e.getAsJsonObject(), "entry", "entries"));
        for (EntityType<?> type : ours()) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (creature(type) && !UNPLACED.contains(id.getPath()) && !placed.contains(id.toString())) bad.add("creature has no Field Guide biomes: " + id.getPath());
        }
        fail(h, bad);
    }

    /**
     * Creatures with no End biome to show: the Keeper lives in Overworld ruins, the Aberrant only where a resummon
     * caught a First, and the Seam Crawler in the caves of any big island whatever the biome above.
     */
    static final Set<String> UNPLACED = Set.of("threshold_keeper", "aberrant_enderman", "seam_crawler");

    @GameTest(template = "empty5", batch = "compat")
    public static void loadedFieldGuideListsEveryCreature(GameTestHelper h) {
        if (!ModList.get().isLoaded("fieldguide")) {
            h.succeed();
            return;
        }
        List<ResourceLocation> creatures = new ArrayList<>();
        for (EntityType<?> type : ours()) if (creature(type)) creatures.add(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        List<String> bad = new ArrayList<>();
        for (ResourceLocation id : io.github.rowena151.endoverhaul.compat.fieldguide.FieldGuideProbe.missing(creatures))
            bad.add("Field Guide has no entry for " + id);
        ResourceLocation wyrm = EndOverhaul.id("wyrm");
        if (!io.github.rowena151.endoverhaul.compat.fieldguide.FieldGuideProbe.biomes(wyrm).contains(EndOverhaul.id("chorus_grove").toString()))
            bad.add("Field Guide didn't take the Wyrm's biomes: " + io.github.rowena151.endoverhaul.compat.fieldguide.FieldGuideProbe.biomes(wyrm));
        fail(h, bad);
    }
}
