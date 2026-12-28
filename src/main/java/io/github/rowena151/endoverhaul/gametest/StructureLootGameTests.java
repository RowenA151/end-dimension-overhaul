package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.structure.RiftCryptPiece;
import io.github.rowena151.endoverhaul.structure.ThresholdLore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Nothing generated is empty (structure audit 2026-12-19, ticket D): the Rift crypt's reliquary vault, the Threshold
 * Stronghold's barrel tables and survey books, and the Fragment recipe for the Drifting Ender Eye. The real stronghold's
 * barrels and lecterns are checked by the smoke test.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class StructureLootGameTests {
    private StructureLootGameTests() {}

    private static List<ItemStack> roll(ServerLevel level, String table, int times, boolean vault) {
        LootTable t = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id(table)));
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            LootParams p = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .create(vault ? LootContextParamSets.VAULT : LootContextParamSets.CHEST);
            all.addAll(t.getRandomItems(p));
        }
        return all;
    }

    /** The crypt's reliquary holds a Cracked Vault on its loot table between two urns, facing the way in. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void cryptReliquaryHasAVault(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long seed = level.getSeed();
        Satellite sat = EndLattice.get(level.getServer()).cluster(0, 0).satellites().get(0);
        BlockPos base = h.absolutePos(new BlockPos(2, 130, 2));
        RiftExtras.Extra x = new RiftExtras.Extra(sat, 3, RiftExtras.Kind.CRYPT, base.getX() - 40, base.getZ(), base.getX(), base.getZ());
        RiftCryptPiece crypt = new RiftCryptPiece(base, seed, x, 6);
        BoundingBox b = crypt.getBoundingBox();
        try {
            for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                    ChunkPos cp = new ChunkPos(cx, cz);
                    crypt.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1),
                            new BoundingBox(cp.getMinBlockX(), b.minY(), cp.getMinBlockZ(), cp.getMaxBlockX(), b.maxY(), cp.getMaxBlockZ()), cp, b.getCenter());
                }
            BlockPos v = base.offset(11, 2, 0);
            h.assertTrue(level.getBlockState(v).is(ModEnchanting.CRACKED_VAULT.get()), "no Cracked Vault in the reliquary: " + level.getBlockState(v));
            h.assertTrue(level.getBlockEntity(v) instanceof CrackedVaultBlockEntity c && RiftCryptPiece.VAULT_LOOT.equals(c.loot()),
                    "the reliquary's vault does not roll vault/rift_crypt");
            h.assertTrue(level.getBlockState(base.offset(11, 2, -2)).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()) && level.getBlockState(base.offset(11, 2, 2)).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()),
                    "the reliquary lost its urns");
            List<ItemStack> loot = roll(level, "vault/rift_crypt", 40, true);
            h.assertTrue(loot.size() >= 80, "the crypt vault pays too little: " + loot.size() + " stacks in 40 opens");
            h.assertTrue(loot.stream().anyMatch(s -> s.is(ModEnchanting.VOID_ENCHANTMENT_ITEM.get()) || s.is(Items.SHULKER_SHELL)),
                    "40 crypt vault opens gave no Void Enchantment or shulker shell");
            h.succeed();
        } finally {
            for (Entity e : level.getEntities((Entity) null, AABB.of(b).inflate(2), e -> !(e instanceof Player))) e.discard();
            for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    /**
     * The Threshold barrels' tables roll End-trip supplies, and the map room's turns up a compass, a spyglass and a survey
     * book in 60 rolls; every survey book has translated pages.
     */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void thresholdBarrelsHoldSomething(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.assertTrue(roll(level, "chests/threshold_supplies", 40, false).size() >= 30, "storeroom barrels are mostly empty");
        h.assertTrue(roll(level, "chests/threshold_guardroom", 40, false).size() >= 30, "guardroom barrels are mostly empty");
        List<ItemStack> survey = roll(level, "chests/threshold_survey", 60, false);
        h.assertTrue(survey.stream().anyMatch(s -> s.is(Items.COMPASS)), "no compass in 60 survey barrels");
        h.assertTrue(survey.stream().anyMatch(s -> s.is(Items.SPYGLASS)), "no spyglass in 60 survey barrels");
        h.assertTrue(survey.stream().anyMatch(s -> s.is(Items.WRITTEN_BOOK)), "no survey book in 60 survey barrels");
        com.google.gson.JsonObject lang;
        try (var in = EndOverhaul.class.getResourceAsStream("/assets/endoverhaul/lang/en_us.json")) {
            lang = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("no en_us.json", e);
        }
        for (int n = 0; n < ThresholdLore.volumes(); n++) {
            ItemStack book = ThresholdLore.book(n);
            var content = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
            h.assertTrue(content != null && !content.pages().isEmpty(), "survey book " + n + " has no pages");
            for (var page : content.pages())
                h.assertTrue(page.raw().getContents() instanceof TranslatableContents t
                        && lang.has(t.getKey()), "survey book " + n + " has an untranslated page: " + page.raw());
        }
        h.succeed();
    }

    /** Change plan 2026-12-21: the ender chest's origin (survey volume 5) is a found note in End City vaults. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void cityVaultsHoldTheEnderChestNote(GameTestHelper h) {
        for (String id : new String[] {"vault/end_city", "vault/decaying_city"}) {
            var table = h.getLevel().getServer().reloadableRegistries().getLootTable(
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, EndOverhaul.id(id)));
            boolean found = false;
            for (int i = 0; i < 300 && !found; i++) {
                var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(net.minecraft.core.BlockPos.ZERO)))
                        .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.VAULT);
                for (ItemStack s : table.getRandomItems(params)) {
                    var c = s.get(DataComponents.WRITTEN_BOOK_CONTENT);
                    if (c == null) continue;
                    h.assertTrue("The First Ender Chest".equals(c.title().raw()), id + " gave the wrong survey book: " + c.title().raw());
                    found = true;
                }
            }
            h.assertTrue(found, id + " never gave the ender chest note in 300 rolls");
        }
        h.succeed();
    }

    /** Four Architectural Fragments and four Shelf Crystals round an Eye of Ender craft a Drifting Ender Eye (a Fragment sink). */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void fragmentsCraftADriftingEye(GameTestHelper h) {
        ItemStack f = new ItemStack(io.github.rowena151.endoverhaul.registry.ModFirst.ARCHITECTURAL_FRAGMENT.get());
        ItemStack s = new ItemStack(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL.get());
        CraftingInput in = CraftingInput.of(3, 3, List.of(s, f, s, f, new ItemStack(Items.ENDER_EYE), f, s, f, s));
        var out = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel()).map(r -> r.value().assemble(in, h.getLevel().registryAccess()));
        h.assertTrue(out.isPresent() && out.get().is(ModItems.DRIFTING_ENDER_EYE.get()), "fragments and shelf crystals round an eye craft " + out);
        // Fragments alone no longer do: an arrival court's urns hold enough of them to craft one on landing.
        CraftingInput cheap = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, f, ItemStack.EMPTY, f, new ItemStack(Items.ENDER_EYE), f, ItemStack.EMPTY, f, ItemStack.EMPTY));
        h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, cheap, h.getLevel()).isEmpty(), "four fragments alone still craft an eye");
        h.succeed();
    }

    /**
     * Vanilla prizes (docs/10, Rowen 2026-12-28): the best places give Diamonds and Gold or Iron, now and then a pile of Diamonds in one go,
     * and Ancient Debris hardly ever. 4,000 openings each: the rarest lucky roll (2%) would then have to miss 4,000 times to fail this.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theBestPlacesGiveDiamondsAndNowAndThenAPile(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int times = 4000;
        // A pile is more Diamonds than the table's everyday roll can give.
        record Best(String table, int least, boolean vault) {}
        for (Best b : List.of(new Best("vault/end_city_top", 8, true), new Best("vault/eyrie", 9, true), new Best("vault/keeper_dungeon", 8, true),
                new Best("vault/end_city", 6, true), new Best("dungeon/keyed", 6, true), new Best("gameplay/fallen_star_deep", 5, false))) {
            int piles = 0, debris = 0, metal = 0;
            for (ItemStack s : roll(level, b.table(), times, b.vault())) {
                if (s.is(Items.DIAMOND) && s.getCount() >= b.least()) piles++;
                if (s.is(Items.ANCIENT_DEBRIS)) debris += s.getCount();
                if (s.is(Items.GOLD_INGOT) || s.is(Items.IRON_INGOT)) metal++;
            }
            h.assertTrue(piles > 0 && piles < times / 5, b.table() + " gave " + piles + " piles of Diamonds in " + times);
            h.assertTrue(debris < times / 50, b.table() + " gave " + debris + " Ancient Debris in " + times);
            h.assertTrue(metal > 0, b.table() + " gave no gold or iron in " + times);
        }
        h.succeed();
    }
}
