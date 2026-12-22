package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.EndInfo;
import io.github.rowena151.endoverhaul.guide.GuideGift;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The guide book (Rowen, 2026-12-19): its contents file names only things that exist and text that is written, it holds
 * a page for every info page recipe viewers show (so a new item can't be left out of the book), and each player is given
 * it once.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GuideGameTests {
    private static JsonObject json(String path) {
        try (InputStream in = EndOverhaul.class.getResourceAsStream(path)) {
            if (in == null) throw new GameTestAssertException("missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "empty5")
    public static void theGuideHasAPageForEverythingAndEveryKeyIsWritten(GameTestHelper h) {
        JsonObject lang = json("/assets/endoverhaul/lang/en_us.json");
        JsonObject guide = json("/assets/endoverhaul/guide/guide.json");
        List<String> bad = new ArrayList<>();
        Set<String> pages = new HashSet<>(), chapters = new HashSet<>(), cats = new HashSet<>();
        for (JsonElement ce : guide.getAsJsonArray("categories")) {
            JsonObject c = ce.getAsJsonObject();
            String id = c.get("id").getAsString();
            if (!cats.add(id)) bad.add("category twice: " + id);
            for (String k : List.of("guide.endoverhaul.category." + id, "guide.endoverhaul.category." + id + ".desc"))
                if (!lang.has(k)) bad.add("no text for " + k);
            if (BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.get("icon").getAsString())) == Items.AIR) bad.add("category " + id + " icon is no item");
            JsonElement entries = c.get("entries");
            if (entries == null || entries.getAsJsonArray().isEmpty()) bad.add("category " + id + " is empty");
            else for (JsonElement ee : entries.getAsJsonArray()) {
                JsonObject e = ee.getAsJsonObject();
                if (e.has("picture") && EndOverhaul.class.getResource("/assets/endoverhaul/textures/gui/guide/" + e.get("picture").getAsString() + ".png") == null)
                    bad.add("no picture textures/gui/guide/" + e.get("picture").getAsString() + ".png for " + e);
                if (e.has("chapter")) {
                    if (e.has("icon") && BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.get("icon").getAsString())) == Items.AIR)
                        bad.add("chapter icon is no item: " + e.get("icon").getAsString());
                    String ch = e.get("chapter").getAsString();
                    if (!chapters.add(ch)) bad.add("chapter twice: " + ch);
                    for (String k : List.of("guide.endoverhaul.chapter." + ch, "guide.endoverhaul.chapter." + ch + ".title"))
                        if (!lang.has(k)) bad.add("no text for " + k);
                    continue;
                }
                String page = e.get("page").getAsString();
                if (!pages.add(page)) bad.add("page twice: " + page);
                if (!lang.has("info.endoverhaul." + page)) bad.add("no text for page " + page);
                if (e.has("enchantment")) {
                    ResourceLocation ench = ResourceLocation.parse(e.get("enchantment").getAsString());
                    if (h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, ench)) == null)
                        bad.add("page " + page + " names no enchantment: " + ench);
                } else {
                    String icon = e.has("icon") ? e.get("icon").getAsString() : EndOverhaul.MODID + ":" + page;
                    if (BuiltInRegistries.ITEM.get(ResourceLocation.parse(icon)) == Items.AIR) bad.add("page " + page + " icon is no item: " + icon);
                }
                if (e.has("title") && !lang.has(e.get("title").getAsString())) bad.add("no text for title " + e.get("title").getAsString());
            }
        }
        // Every page recipe viewers show is in the book too.
        List<String> wanted = new ArrayList<>(EndInfo.ids());
        wanted.addAll(EndInfo.extraKeys());
        for (String en : EndInfo.ENCHANTMENTS) wanted.add("enchantment." + en);
        for (String w : wanted) if (!pages.contains(w)) bad.add("the guide has no page for " + w + " (add it to assets/endoverhaul/guide/guide.json)");
        for (String k : List.of("title", "subtitle", "intro", "contents", "search", "no_results", "results", "back", "page"))
            if (!lang.has("guide.endoverhaul." + k)) bad.add("no text for guide.endoverhaul." + k);
        if (!bad.isEmpty()) throw new GameTestAssertException(bad.size() + " gaps:\n" + String.join("\n", bad));
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aPlayerIsGivenTheGuideOnce(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        h.assertTrue(p.getInventory().countItem(ModItems.END_GUIDE.get()) == 0, "a mock player was given the guide on login");
        h.assertTrue(GuideGift.give(p), "the guide was not given");
        h.assertFalse(GuideGift.give(p), "the guide was given a second time");
        h.assertTrue(p.getInventory().countItem(ModItems.END_GUIDE.get()) == 1,
                "the player holds " + p.getInventory().countItem(ModItems.END_GUIDE.get()) + " guides, not one");
        h.succeed();
    }
}
