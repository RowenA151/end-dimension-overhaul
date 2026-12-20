package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.advancement.EndMomentTrigger;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The advancement tree (gameplay audit ticket E, 2026-12-19): every advancement loads, hangs from a parent that exists
 * (all but Surveyed from the End tab's root), has its text, and uses a real trigger; every End moment has an
 * advancement; and each custom trigger ({@code end_moment}, {@code well_offering}, {@code hollow_fate}) fires from the
 * code that makes the thing happen.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class AdvancementGameTests {
    private AdvancementGameTests() {}

    /** Advancements outside the End tab: Surveyed hangs from vanilla's "Eye Spy" (the stronghold is in the Overworld). */
    private static final Set<String> OUTSIDE_THE_TAB = Set.of("surveyed");

    private static JsonObject lang() {
        try (InputStream in = EndOverhaul.class.getResourceAsStream("/assets/endoverhaul/lang/en_us.json")) {
            if (in == null) throw new IllegalStateException("no en_us.json on the class path");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String key(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : null;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 abs = h.absoluteVec(at);
        p.moveTo(abs.x, abs.y, abs.z, 0, 0);
        return p;
    }

    private static boolean done(GameTestHelper h, ServerPlayer p, String id) {
        AdvancementHolder a = h.getLevel().getServer().getAdvancements().get(EndOverhaul.id(id));
        if (a == null) throw new GameTestAssertException("no advancement " + id);
        return p.getAdvancements().getOrStartProgress(a).isDone();
    }

    @GameTest(template = "empty5")
    public static void everyAdvancementLoadsHasItsParentTextAndARealTrigger(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        JsonObject lang = lang();
        List<String> bad = new ArrayList<>();
        Set<Moment> unused = EnumSet.allOf(Moment.class);
        int n = 0;
        var files = server.getResourceManager().listResources("advancement",
                rl -> rl.getNamespace().equals(EndOverhaul.MODID) && rl.getPath().endsWith(".json"));
        for (ResourceLocation file : files.keySet()) {
            String path = file.getPath();
            ResourceLocation id = EndOverhaul.id(path.substring("advancement/".length(), path.length() - 5));
            AdvancementHolder a = server.getAdvancements().get(id);
            if (a == null) {
                bad.add("did not load (bad JSON, unknown trigger or moment, or a missing parent): " + id);
                continue;
            }
            n++;
            var parent = a.value().parent();
            if (parent.isPresent() && server.getAdvancements().get(parent.get()) == null) bad.add(id + ": parent " + parent.get() + " is missing");
            if (parent.isEmpty() && !id.getPath().equals("root")) bad.add(id + " is a root of its own");
            // In the End tab: its chain of parents ends at endoverhaul:root.
            if (!OUTSIDE_THE_TAB.contains(id.getPath())) {
                var node = server.getAdvancements().tree().get(id);
                while (node != null && node.parent() != null) node = node.parent();
                if (node == null || !node.holder().id().equals(EndOverhaul.id("root"))) bad.add(id + " is not in the End tab");
            }
            DisplayInfo d = a.value().display().orElse(null);
            if (d == null) bad.add(id + " has no display");
            else for (Component c : List.of(d.getTitle(), d.getDescription())) {
                String k = key(c);
                if (k == null || !lang.has(k)) bad.add(id + ": no text for " + k);
            }
            for (var e : a.value().criteria().entrySet()) {
                if (e.getValue().trigger() == CriteriaTriggers.IMPOSSIBLE) bad.add(id + ": criterion " + e.getKey() + " can only be given by hand");
                if (e.getValue().triggerInstance() instanceof EndMomentTrigger.Instance m) unused.remove(m.moment());
            }
        }
        if (n < 30) bad.add("only " + n + " advancements loaded");
        for (Moment m : unused) bad.add("no advancement listens for the moment " + m.getSerializedName());
        if (!bad.isEmpty()) throw new GameTestAssertException(bad.size() + " problems:\n" + String.join("\n", bad));
        h.succeed();
    }

    /** Every recipe-viewer page has its text, the ones on another item's stack (the Hollow, the Cluster Chart) too. */
    @GameTest(template = "empty5")
    public static void everyInfoPageHasItsText(GameTestHelper h) {
        JsonObject lang = lang();
        List<String> bad = new ArrayList<>();
        var pages = io.github.rowena151.endoverhaul.compat.EndInfo.pages();
        for (var page : pages) {
            String k = key(page.text());
            if (k == null || !lang.has(k)) bad.add("info page " + page.key() + " has no text " + k);
        }
        for (String extra : io.github.rowena151.endoverhaul.compat.EndInfo.extraKeys())
            if (pages.stream().noneMatch(page -> page.key().equals(extra))) bad.add("no info page " + extra);
        if (!bad.isEmpty()) throw new GameTestAssertException(String.join("\n", bad));
        h.succeed();
    }

    /** end_moment, through a real hook: a bottle filled from a breath cloud earns Borrowed Breath, and nothing else. */
    @GameTest(template = "empty5", batch = "advancements")
    public static void bottlingBreathEarnsBorrowedBreath(GameTestHelper h) {
        ServerPlayer p = player(h, new Vec3(2.5, 1, 2.5));
        AreaEffectCloud cloud = new AreaEffectCloud(h.getLevel(), p.getX(), p.getY(), p.getZ());
        cloud.setRadius(3F);
        cloud.setDuration(200);
        cloud.addTag(Breath.TAG);
        h.getLevel().addFreshEntity(cloud);
        h.assertFalse(done(h, p, "borrowed_breath"), "a new player has Borrowed Breath");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        h.assertTrue(Breath.tryBottle(p, InteractionHand.MAIN_HAND), "the bottle did not fill from the breath cloud");
        h.assertTrue(done(h, p, "borrowed_breath"), "bottling breath did not earn Borrowed Breath");
        h.assertFalse(done(h, p, "the_air_clears"), "bottling breath earned another moment's advancement");
        cloud.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** well_offering: any offering taken earns Something Given; only a Dragon Scale earns A Scale for the Well. */
    @SuppressWarnings("removal")
    @GameTest(template = "empty5", batch = "advancements")
    public static void aWellsOfferingsEarnTheirAdvancements(GameTestHelper h) {
        BlockPos well = new BlockPos(2, 1, 2);
        h.setBlock(well, ModFirst.VOID_WELL.get());
        h.setBlock(well.east(), ModFirst.WELL_HEART.get());
        WellHeartBlockEntity heart = (WellHeartBlockEntity) h.getBlockEntity(well.east());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        f.setPersistenceRequired();
        heart.adopt(f);
        ServerPlayer p = player(h, new Vec3(0.5, 1, 4.5));
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(well).add(0, 0.2, 0));
        // Dirt floats back: no offering, nothing earned.
        ItemEntity dirt = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIRT));
        dirt.setThrower(p);
        h.getLevel().addFreshEntity(dirt);
        FirstWell.offer(h.getLevel(), h.absolutePos(well), dirt);
        h.assertFalse(done(h, p, "something_given"), "dirt that floated back earned Something Given");
        dirt.discard();
        // A Wyrm Scale (a small gift) is taken.
        ItemEntity small = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(ModMaterials.WYRM_SCALE.get()));
        small.setThrower(p);
        h.getLevel().addFreshEntity(small);
        FirstWell.offer(h.getLevel(), h.absolutePos(well), small);
        h.assertTrue(done(h, p, "something_given"), "a small gift taken did not earn Something Given");
        h.assertFalse(done(h, p, "a_scale_for_the_well"), "a Wyrm Scale earned A Scale for the Well");
        ItemEntity scale = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(ModItems.DRAGON_SCALE.get()));
        scale.setThrower(p);
        h.getLevel().addFreshEntity(scale);
        FirstWell.offer(h.getLevel(), h.absolutePos(well), scale);
        h.assertTrue(done(h, p, "a_scale_for_the_well"), "a Dragon Scale taken did not earn A Scale for the Well");
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(well)).inflate(6)).forEach(ItemEntity::discard);
        // The well goes again: other batches' wide searches (a horn heard from far off) would find it.
        f.discard();
        h.setBlock(well.east(), net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(well, net.minecraft.world.level.block.Blocks.AIR);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** hollow_fate, witnessed: the player who sees a Hollow fade earns Seen to the End (and not A Life Kept). */
    @GameTest(template = "empty5", batch = "advancements")
    public static void watchingAHollowFadeEarnsSeenToTheEnd(GameTestHelper h) {
        ServerPlayer p = player(h, new Vec3(0.5, 1, 0.5));
        Hollow x = h.spawn(ModHollow.HOLLOW.get(), new BlockPos(3, 1, 3));
        x.setPersistenceRequired();
        x.fadeAway(h.getLevel());
        h.assertTrue(done(h, p, "seen_to_the_end"), "watching a Hollow fade did not earn Seen to the End");
        h.assertFalse(done(h, p, "a_life_kept"), "watching a Hollow fade earned A Life Kept");
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(4)).forEach(ItemEntity::discard);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** hollow_fate, saved: the player a steadied Hollow follows, when it becomes a First at a well, earns A Life Kept. */
    @GameTest(template = "empty5", batch = "advancements")
    public static void bringingAHollowHomeEarnsALifeKept(GameTestHelper h) {
        ServerPlayer p = player(h, new Vec3(0.5, 1, 0.5));
        BlockPos well = new BlockPos(4, 1, 4);
        h.setBlock(well, ModFirst.VOID_WELL.get());
        Hollow x = h.spawn(ModHollow.HOLLOW.get(), new BlockPos(2, 1, 2));
        x.setPersistenceRequired();
        x.steady(p, h.getLevel().getGameTime());
        TheFirst f = x.restore(h.getLevel(), h.absolutePos(well));
        h.assertTrue(f != null, "the Hollow did not become a First");
        h.assertTrue(done(h, p, "a_life_kept"), "bringing a Hollow home did not earn A Life Kept");
        h.assertFalse(done(h, p, "seen_to_the_end"), "saving a Hollow earned Seen to the End");
        f.discard();
        h.setBlock(well, net.minecraft.world.level.block.Blocks.AIR);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** end_moment through another hook: feeding a young dragon by hand earns Hush. */
    @GameTest(template = "empty5", batch = "advancements")
    public static void feedingAYoungDragonEarnsHush(GameTestHelper h) {
        ServerPlayer p = player(h, new Vec3(0.5, 1, 0.5));
        var d = h.spawn(io.github.rowena151.endoverhaul.registry.ModYoungDragons.YOUNG_DRAGON.get(), new BlockPos(3, 1, 3));
        d.setNoAi(true);
        d.setPersistenceRequired();
        h.assertFalse(done(h, p, "hush"), "a new player has Hush");
        d.feed(h.getLevel(), p, new ItemStack(ModMaterials.GRAZER_FLANK.get()));
        h.assertTrue(done(h, p, "hush"), "feeding a young dragon did not earn Hush");
        d.discard();
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(6)).forEach(ItemEntity::discard);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** end_moment, Hoard battery: a Hoard Crystal set touching a placed Drift Crystal earns A Slow Battery; one set alone does not. */
    @GameTest(template = "empty5", batch = "advancements_shelf")
    public static void aHoardCrystalSetAgainstADriftCrystalEarnsASlowBattery(GameTestHelper h) {
        ServerPlayer p = player(h, new Vec3(0.5, 1, 0.5));
        var hoard = io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get();
        ItemStack stack = new ItemStack(hoard);
        // Alone: no battery.
        BlockPos alone = new BlockPos(0, 1, 4);
        h.setBlock(alone, hoard);
        hoard.setPlacedBy(h.getLevel(), h.absolutePos(alone), h.getBlockState(alone), p, stack);
        h.assertFalse(done(h, p, "a_slow_battery"), "a Hoard Crystal touching nothing earned A Slow Battery");
        BlockPos crystal = new BlockPos(2, 1, 2);
        h.setBlock(crystal.below(), net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(crystal, io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get());
        BlockPos at = crystal.east();
        h.setBlock(at, hoard);
        hoard.setPlacedBy(h.getLevel(), h.absolutePos(at), h.getBlockState(at), p, stack);
        h.assertTrue(done(h, p, "a_slow_battery"), "a Hoard Crystal set against a placed Drift Crystal did not earn A Slow Battery");
        for (BlockPos b : List.of(alone, at, crystal, crystal.below())) h.setBlock(b, net.minecraft.world.level.block.Blocks.AIR);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** end_moment, home field: a bud grown on a placed Drift Crystal's XP credits the player in its field, not one far off. */
    @GameTest(template = "empty5", batch = "advancements_shelf")
    public static void aBudGrownInAHomeFieldEarnsAGardenThatFloats(GameTestHelper h) {
        if (io.github.rowena151.endoverhaul.config.ShelfHomeConfig.placedBudGrowth() <= 0) { h.succeed(); return; }
        BlockPos crystal = new BlockPos(2, 1, 2);
        h.setBlock(crystal.below(), net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(crystal, io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get());
        BlockPos abs = h.absolutePos(crystal);
        var l = h.getLevel();
        // Another batch's Heart or grown field nearby would change the answer: nothing to check here then.
        if (io.github.rowena151.endoverhaul.shelf.DriftFields.heartPowered(l, abs) || io.github.rowena151.endoverhaul.shelf.DriftFields.inNaturalField(l, abs)) { h.succeed(); return; }
        var be = (io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity) l.getBlockEntity(abs);
        be.setStoredXp(100);
        ServerPlayer in = player(h, new Vec3(2.5, 1, 3.5));
        ServerPlayer far = player(h, new Vec3(2.5, 1, 60.5));
        BlockPos bud = new BlockPos(0, 1, 0);
        h.setBlock(bud.below(), net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(bud, io.github.rowena151.endoverhaul.registry.ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock.FACING, net.minecraft.core.Direction.UP));
        h.assertTrue(io.github.rowena151.endoverhaul.shelf.DriftFields.budGrows(l, h.absolutePos(bud)), "a bud in a fed placed field can't grow");
        for (int i = 0; i < 3000 && h.getBlockState(bud).is(io.github.rowena151.endoverhaul.registry.ModShelf.SMALL_SHELF_CRYSTAL_BUD.get()); i++)
            h.getBlockState(bud).randomTick(l, h.absolutePos(bud), l.random);
        h.assertFalse(h.getBlockState(bud).is(io.github.rowena151.endoverhaul.registry.ModShelf.SMALL_SHELF_CRYSTAL_BUD.get()), "the bud never grew");
        h.assertTrue(done(h, in, "a_garden_that_floats"), "a bud grown in a home field did not earn A Garden That Floats");
        h.assertFalse(done(h, far, "a_garden_that_floats"), "a player far outside the field earned A Garden That Floats");
        be.setStoredXp(0);
        for (BlockPos b : List.of(bud, bud.below(), crystal, crystal.below())) h.setBlock(b, net.minecraft.world.level.block.Blocks.AIR);
        h.getLevel().getServer().getPlayerList().remove(in);
        h.getLevel().getServer().getPlayerList().remove(far);
        h.succeed();
    }

    /** end_moment, fed Scutter: a wild dig earns nothing; a dig from a meal the player fed earns What the Scutter Found. */
    @GameTest(template = "empty5", batch = "advancements")
    public static void aFedScuttersDigEarnsWhatTheScutterFound(GameTestHelper h) {
        if (io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterFedTicks() <= 0) { h.succeed(); return; }
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        var s = h.spawn(io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get(), new Vec3(2.5, 1, 2.5));
        s.setNoAi(true);
        s.setPersistenceRequired();
        ServerPlayer p = player(h, new Vec3(0.5, 1, 0.5));
        s.dig(h.getLevel(), false);
        h.assertFalse(done(h, p, "what_the_scutter_found"), "a wild Scutter's dig earned What the Scutter Found");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT, 4));
        h.assertTrue(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "the Scutter would not take the fruit");
        h.assertFalse(done(h, p, "what_the_scutter_found"), "feeding alone earned What the Scutter Found");
        s.dig(h.getLevel(), true);
        h.assertTrue(done(h, p, "what_the_scutter_found"), "a fed Scutter's dig did not earn What the Scutter Found for its feeder");
        s.discard();
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, 1, 2))).inflate(6)).forEach(ItemEntity::discard);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
