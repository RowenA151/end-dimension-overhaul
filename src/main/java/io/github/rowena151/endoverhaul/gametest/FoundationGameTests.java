package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M0 foundation: lattice service, domain registry and admin commands on a real server. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FoundationGameTests {
    private FoundationGameTests() {}

    @GameTest(template = "empty")
    public static void latticeMatchesServerSeed(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ClusterLattice l = EndLattice.get(server);
        h.assertTrue(l.seed() == server.getWorldData().worldGenOptions().seed(), "lattice seed differs from world seed");
        h.assertTrue(EndLattice.hasActive() && EndLattice.active() == l, "active lattice not set at server start");
        Cluster spawn = l.cluster(0, 0);
        h.assertTrue(spawn.distance(0, 0) <= l.settings().spawnMaxDistance() + 1, "spawn cluster too far");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void domainStateRoundTrips(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        DomainRegistry reg = DomainRegistry.get(server);
        CellPos cell = new CellPos(-1000 - h.getLevel().getRandom().nextInt(100000), 11);
        long now = server.overworld().getGameTime();
        h.assertTrue(reg.touch(cell, now).state() == DomainState.ACTIVE, "new domain not active");
        reg.setState(cell, DomainState.SLAIN, now + 5);
        var saved = reg.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess());
        h.assertTrue(saved.getList("domains", 10).size() >= 1, "domain not saved");
        DomainRegistry.Entry e = reg.peek(cell);
        h.assertTrue(e.state() == DomainState.SLAIN && e.firstSeen() == now && e.stateSince() == now + 5, "state not kept: " + e);
        reg.setState(cell, DomainState.ACTIVE, now + 6);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void commandsRun(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        var src = server.createCommandSourceStack().withSuppressedOutput();
        server.getCommands().performPrefixedCommand(src, "endoverhaul lattice dump 1");
        server.getCommands().performPrefixedCommand(src, "endoverhaul domain set 1 2 slain");
        server.getCommands().performPrefixedCommand(src, "endoverhaul where");
        Path dump = server.getWorldPath(LevelResource.ROOT).resolve("endoverhaul").resolve("lattice-dump.txt");
        h.assertTrue(Files.exists(dump), "dump file missing");
        h.assertTrue(DomainRegistry.get(server).peek(new CellPos(1, 2)).state() == DomainState.SLAIN, "domain set failed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCreativeTabHoldsEveryEndItemOnce(GameTestHelper h) {
        var params = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS, true, h.getLevel().registryAccess());
        var items = io.github.rowena151.endoverhaul.registry.ModCreativeTab.allDisplayItems(params);
        // Each item sits in the tab TabSort gives it.
        for (var e : io.github.rowena151.endoverhaul.registry.ModCreativeTab.TABS_BY_KIND.entrySet()) {
            e.getValue().get().buildContents(params);
            for (var s : e.getValue().get().getDisplayItems()) {
                if (!s.getComponentsPatch().isEmpty() || !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(EndOverhaul.MODID)) continue;
                h.assertTrue(io.github.rowena151.endoverhaul.registry.ModCreativeTab.tabOf(s.getItem()) == e.getKey(), s.getItem() + " is in the " + e.getKey() + " tab");
            }
        }
        h.assertTrue(items.stream().anyMatch(s -> s.is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_HEART.get())), "no Dragon Heart in the tab");
        h.assertTrue(items.stream().anyMatch(s -> s.is(net.minecraft.world.item.Items.POTION)
                && s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).potion().map(p -> p.unwrapKey().get().location().getNamespace().equals(EndOverhaul.MODID)).orElse(false)),
                "no End potion in the tab");
        h.assertTrue(items.stream().anyMatch(s -> s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get())), "no Void Enchantment in the tab");
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if (key.getNamespace().equals(EndOverhaul.MODID))
                h.assertTrue(items.stream().anyMatch(s -> s.is(item)), key + " is missing from the creative tab");
        }
        // Never counted twice: no two entries are the same item with the same components.
        var seen = new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
        for (var s : items) {
            h.assertTrue(seen.stream().noneMatch(o -> net.minecraft.world.item.ItemStack.isSameItemSameComponents(o, s)), "listed twice in the creative tab: " + s);
            seen.add(s);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void noVanillaTabHoldsAnEndItem(GameTestHelper h) {
        var params = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS, true, h.getLevel().registryAccess());
        for (var tab : net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB) {
            if (io.github.rowena151.endoverhaul.registry.ModCreativeTab.ours(tab) || tab.getType() != net.minecraft.world.item.CreativeModeTab.Type.CATEGORY) continue;
            tab.buildContents(params);
            for (var s : tab.getDisplayItems()) {
                var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem());
                h.assertTrue(!key.getNamespace().equals(EndOverhaul.MODID),
                        key + " is in " + net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab) + ", not only the mod's tab");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyEndEffectHasItsOwnIcon(GameTestHelper h) {
        var seen = new java.util.HashMap<String, String>();
        for (var key : net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.keySet()) {
            if (!key.getNamespace().equals(EndOverhaul.MODID)) continue;
            String path = "/assets/endoverhaul/textures/mob_effect/" + key.getPath() + ".png";
            try (var in = EndOverhaul.class.getResourceAsStream(path)) {
                h.assertTrue(in != null, "no icon for " + key + " at " + path);
                var img = javax.imageio.ImageIO.read(in);
                h.assertTrue(img.getWidth() == 18 && img.getHeight() == 18, key + "'s icon is " + img.getWidth() + "x" + img.getHeight() + ", not 18x18");
                int opaque = 0;
                var pixels = new StringBuilder();
                for (int y = 0; y < 18; y++)
                    for (int x = 0; x < 18; x++) {
                        int argb = img.getRGB(x, y);
                        if ((argb >>> 24) > 0) opaque++;
                        pixels.append(Integer.toHexString(argb)).append(',');
                    }
                h.assertTrue(opaque > 40, key + "'s icon is (nearly) blank");
                String twin = seen.put(pixels.toString(), key.toString());
                h.assertTrue(twin == null, key + " has the same icon as " + twin);
            } catch (java.io.IOException e) {
                h.fail("could not read " + path + ": " + e);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyInfoPageNamesAnItem(GameTestHelper h) {
        for (String id : io.github.rowena151.endoverhaul.compat.EndInfo.ids())
            h.assertTrue(id.equals("guarded_vault") || net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(EndOverhaul.id(id)), "an info page names no item: " + id);
        h.succeed();
    }
}
