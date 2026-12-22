package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.EndInfo;
import io.github.rowena151.endoverhaul.registry.ModCreativeTab;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The coverage sweep (T22a) kept honest: every block, item, entity, effect and potion the mod registers has what a
 * player sees of it (a name, a tooltip, an info page, one place in the creative tab, a model) and what the game needs
 * (a loot table, a tool tag, attributes, a spawn egg). Each test lists every gap it finds at once.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CoverageGameTests {
    /** Blocks that are deliberately never dropped as themselves: technical or world-only blocks without a loot table. */
    static final Set<String> NO_LOOT = Set.of(
            "chain_anchor", // a crystal tower's top once its crystal is broken: part of the tower
            "fixed_star", // the Halo's landmark (docs/22): a world feature
            // Portals, fluids and world features: never an item.
            "threshold_frame", "threshold_portal", "dead_portal", "stray_door", "dimensional_tear", "void_tears",
            // Set pieces (registry/Sturdy): they never drop (vanilla's vault has no loot table either), and like
            // vanilla's vault (hardness 50, in no mineable tag) no tool speeds up breaking them.
            "cracked_vault", "guarded_vault", "top_vault", "eyrie_vault", "ruin_vault", "void_altar", "ender_relay", "void_well", "well_heart",
            "trial_core", "trial_vault", // the repeatable dungeons (change plan, Dec 21)
            // Drops itself from code, with its tether data (RiftGateBlock#playerWillDestroy).
            "rift_gate",
            // The XP altar's fuel: mined, it is gone (RiftGameTests checks it drops nothing).
            "seeped_sculk",
            // A Tearspout is a column of rising tears, like a bubble column: never an item.
            "tearspout",
            // The light a freed Wick walks in: air that glows, gone when it moves on.
            "wick_glow");
    /** What can't be mined because it is no block at all: portal films, tears, rising water and glowing air. Everything else breaks (Rowen, 2026-12-22). */
    static final Set<String> NOT_MINED = Set.of("threshold_portal", "dead_portal", "stray_door", "dimensional_tear", "tearspout", "wick_glow");
    /** Entities that are not creatures a player can meet as a mob, so they get no spawn egg. */
    static final Set<String> NO_EGG = Set.of(
            // Bosses bound to their place: the Keeper to its ruin hall, the dragon to its domain.
            "threshold_keeper", "cluster_dragon",
            // A Bottled Void Mote releases one: that is its egg.
            "void_mote");
    /** Creatures whose drops come from code, not a loot table (the dragon's Heart and scales, as vanilla's dragon). */
    static final Set<String> NO_ENTITY_LOOT = Set.of("cluster_dragon");
    /** Items whose page lives on another item (variants that share a page). */
    static final Set<String> NO_INFO = Set.of();

    private static JsonObject lang() {
        try (InputStream in = EndOverhaul.class.getResourceAsStream("/assets/endoverhaul/lang/en_us.json")) {
            if (in == null) throw new IllegalStateException("no en_us.json on the class path");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean resource(String path) {
        return EndOverhaul.class.getResource("/" + path) != null;
    }

    private static boolean named(JsonObject lang, String key) {
        return lang.has(key) || !key.contains(EndOverhaul.MODID); // vanilla keys come from vanilla's lang
    }

    private static void fail(GameTestHelper h, List<String> bad) {
        if (!bad.isEmpty()) throw new net.minecraft.gametest.framework.GameTestAssertException(bad.size() + " gaps:\n" + String.join("\n", bad));
        h.succeed();
    }

    /** Every translatable key in a component (and its siblings and arguments). */
    private static void keys(Component c, List<String> out) {
        if (c.getContents() instanceof TranslatableContents t) {
            out.add(t.getKey());
            for (Object a : t.getArgs()) if (a instanceof Component ac) keys(ac, out);
        }
        for (Component s : c.getSiblings()) keys(s, out);
    }

    private static boolean ours(ResourceLocation id) {
        return id.getNamespace().equals(EndOverhaul.MODID);
    }

    /** Anything can be broken, not everything can be taken (docs/THEME.md): every block mines in survival. */
    @GameTest(template = "empty5")
    public static void everyBlockCanBeBroken(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
        for (var b : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
            if (!ours(id) || NOT_MINED.contains(id.getPath()) || b instanceof net.minecraft.world.level.block.LiquidBlock) continue;
            for (var s : b.getStateDefinition().getPossibleStates())
                if (s.getDestroyProgress(p, h.getLevel(), at) <= 0) {
                    bad.add("block can't be mined: " + s);
                    break;
                }
        }
        fail(h, bad);
    }

    @GameTest(template = "empty5")
    public static void everyItemHasANameATooltipAPageAModelAndOneTabSlot(GameTestHelper h) {
        JsonObject lang = lang();
        List<String> bad = new ArrayList<>();
        Map<Item, Integer> inTab = new HashMap<>();
        for (ItemStack s : ModCreativeTab.allDisplayItems(new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), false, h.getLevel().registryAccess()))) if (s.getComponentsPatch().isEmpty()) inTab.merge(s.getItem(), 1, Integer::sum);
        Item.TooltipContext ctx = Item.TooltipContext.of(h.getLevel());
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!ours(id)) continue;
            String p = id.getPath();
            ItemStack stack = new ItemStack(item);
            if (!lang.has(item.getDescriptionId())) bad.add("item has no name: " + p + " (" + item.getDescriptionId() + ")");
            List<Component> lines = new ArrayList<>();
            item.appendHoverText(stack, ctx, lines, TooltipFlag.NORMAL);
            if (lines.isEmpty()) bad.add("item has no tooltip: " + p);
            List<String> ks = new ArrayList<>();
            for (Component c : lines) keys(c, ks);
            for (String k : ks) if (!named(lang, k)) bad.add("tooltip key missing from lang: " + p + " -> " + k);
            if (!NO_INFO.contains(p) && !EndInfo.ids().contains(p)) bad.add("item has no info page: " + p);
            if (!resource("assets/endoverhaul/models/item/" + p + ".json") && !(item instanceof SpawnEggItem))
                bad.add("item has no item model: " + p);
            // The Void Enchantment and the Potion Clump are listed once per enchantment / potion, with components.
            boolean listedWithData = item == io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get()
                    || item == io.github.rowena151.endoverhaul.registry.ModBrewer.POTION_CLUMP.get()
                    || item == io.github.rowena151.endoverhaul.registry.ModBrewer.BOTTLED_CULTURE.get();
            int n = inTab.getOrDefault(item, 0);
            if (!listedWithData && n != 1) bad.add("item is in the creative tabs " + n + " times: " + p);
        }
        // No mod item sits in a vanilla tab (the mod's tab is the only one).
        for (CreativeModeTab other : BuiltInRegistries.CREATIVE_MODE_TAB) {
            if (ModCreativeTab.ours(other) || other.getType() != CreativeModeTab.Type.CATEGORY) continue;
            try {
                other.buildContents(new CreativeModeTab.ItemDisplayParameters(h.getLevel().enabledFeatures(), false, h.getLevel().registryAccess()));
            } catch (RuntimeException e) {
                continue; // some vanilla tabs need client data; not ours to check
            }
            for (ItemStack s : other.getDisplayItems())
                if (ours(BuiltInRegistries.ITEM.getKey(s.getItem()))) bad.add("mod item in a vanilla tab " + BuiltInRegistries.CREATIVE_MODE_TAB.getKey(other) + ": " + s.getItem());
        }
        fail(h, bad);
    }

    @GameTest(template = "empty5")
    public static void everyBlockHasANameAModelALootTableAndATool(GameTestHelper h) {
        JsonObject lang = lang();
        MinecraftServer server = h.getLevel().getServer();
        List<String> bad = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!ours(id)) continue;
            String p = id.getPath();
            if (!lang.has(block.getDescriptionId())) bad.add("block has no name: " + p);
            if (!resource("assets/endoverhaul/blockstates/" + p + ".json")) bad.add("block has no blockstate: " + p);
            ResourceKey<LootTable> loot = block.getLootTable();
            if (NO_LOOT.contains(p)) {
                if (!NO_ENTITY_LOOT.contains(p) && loot != BuiltInLootTables.EMPTY && server.reloadableRegistries().getLootTable(loot) != LootTable.EMPTY)
                    bad.add("block listed as lootless has a loot table: " + p);
            } else if (loot == BuiltInLootTables.EMPTY) {
                bad.add("block has noLootTable() but is not listed in NO_LOOT: " + p);
            } else if (server.reloadableRegistries().getLootTable(loot) == LootTable.EMPTY) {
                bad.add("block has no loot table: " + p + " (" + loot.location() + ")");
            }
            BlockState s = block.defaultBlockState();
            float hardness = s.getDestroySpeed(h.getLevel(), net.minecraft.core.BlockPos.ZERO);
            boolean tooled = s.is(BlockTags.MINEABLE_WITH_PICKAXE) || s.is(BlockTags.MINEABLE_WITH_AXE) || s.is(BlockTags.MINEABLE_WITH_SHOVEL)
                    || s.is(BlockTags.MINEABLE_WITH_HOE) || s.is(net.minecraft.tags.BlockTags.SWORD_EFFICIENT);
            if (s.requiresCorrectToolForDrops() && !tooled) bad.add("block needs a tool but is in no mineable tag: " + p);
            if (hardness >= 1.0F && !tooled && !NO_LOOT.contains(p) && !s.liquid() && s.getBlock().asItem() != Items.AIR) bad.add("hard block (" + hardness + ") in no mineable tag: " + p);
        }
        fail(h, bad);
    }

    @GameTest(template = "empty5")
    public static void everyEntityHasANameAnEggAttributesAndLoot(GameTestHelper h) {
        JsonObject lang = lang();
        MinecraftServer server = h.getLevel().getServer();
        List<String> bad = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!ours(id)) continue;
            String p = id.getPath();
            if (!lang.has(type.getDescriptionId())) bad.add("entity has no name: " + p);
            if (type.getCategory() == MobCategory.MISC) continue; // projectiles, shadows, markers
            boolean living = DefaultAttributes.hasSupplier(type);
            if (!living) {
                bad.add("creature entity has no attributes: " + p);
                continue;
            }
            if (!NO_EGG.contains(p) && SpawnEggItem.byId(type) == null) bad.add("creature has no spawn egg: " + p);
            ResourceKey<LootTable> loot = type.getDefaultLootTable();
            if (!NO_ENTITY_LOOT.contains(p) && loot != BuiltInLootTables.EMPTY && server.reloadableRegistries().getLootTable(loot) == LootTable.EMPTY)
                bad.add("creature has no loot table: " + p + " (" + loot.location() + ")");
        }
        fail(h, bad);
    }

    @GameTest(template = "empty5")
    public static void everyEffectAndPotionIsNamedAndEveryEffectHasAnIcon(GameTestHelper h) {
        JsonObject lang = lang();
        List<String> bad = new ArrayList<>();
        for (MobEffect e : BuiltInRegistries.MOB_EFFECT) {
            ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(e);
            if (!ours(id)) continue;
            if (!lang.has(e.getDescriptionId())) bad.add("effect has no name: " + id.getPath());
            if (!resource("assets/endoverhaul/textures/mob_effect/" + id.getPath() + ".png")) bad.add("effect has no icon: " + id.getPath());
        }
        var potions = h.getLevel().registryAccess().registryOrThrow(Registries.POTION);
        for (var entry : potions.entrySet()) {
            if (!ours(entry.getKey().location())) continue;
            Holder<Potion> holder = potions.wrapAsHolder(entry.getValue());
            for (Item form : new Item[] {Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW}) {
                String key = Potion.getName(java.util.Optional.of(holder), form.getDescriptionId() + ".effect.");
                if (!lang.has(key)) bad.add("potion form has no name: " + key);
            }
        }
        fail(h, bad);
    }

    @GameTest(template = "empty5")
    public static void everyRecipeAndAdvancementLoads(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        List<String> bad = new ArrayList<>();
        var rm = server.getResourceManager();
        for (var e : rm.listResources("recipe", rl -> ours(rl) && rl.getPath().endsWith(".json")).entrySet()) {
            String path = e.getKey().getPath();
            ResourceLocation id = EndOverhaul.id(path.substring("recipe/".length(), path.length() - 5));
            boolean conditional;
            try (var r = e.getValue().openAsReader()) {
                conditional = JsonParser.parseReader(r).getAsJsonObject().has("neoforge:conditions");
            } catch (IOException ex) {
                bad.add("recipe unreadable: " + id);
                continue;
            }
            if (!conditional && server.getRecipeManager().byKey(id).isEmpty()) bad.add("recipe did not load: " + id);
        }
        for (var e : rm.listResources("advancement", rl -> ours(rl) && rl.getPath().endsWith(".json")).entrySet()) {
            String path = e.getKey().getPath();
            ResourceLocation id = EndOverhaul.id(path.substring("advancement/".length(), path.length() - 5));
            if (server.getAdvancements().get(id) == null) bad.add("advancement did not load: " + id);
        }
        for (var e : rm.listResources("loot_table", rl -> ours(rl) && rl.getPath().endsWith(".json")).entrySet()) {
            String path = e.getKey().getPath();
            ResourceLocation id = EndOverhaul.id(path.substring("loot_table/".length(), path.length() - 5));
            if (server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id)) == LootTable.EMPTY)
                bad.add("loot table did not load: " + id);
        }
        fail(h, bad);
    }
}
