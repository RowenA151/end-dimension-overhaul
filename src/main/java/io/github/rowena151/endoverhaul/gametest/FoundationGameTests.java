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
    public static void theCreativeTabHoldsEveryEndItemAndEveryInfoPageNamesOne(GameTestHelper h) {
        var tab = io.github.rowena151.endoverhaul.registry.ModCreativeTab.TAB.get();
        tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS, true, h.getLevel().registryAccess()));
        var items = tab.getDisplayItems();
        h.assertTrue(items.stream().anyMatch(s -> s.is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_HEART.get())), "no Dragon Heart in the tab");
        h.assertTrue(items.stream().anyMatch(s -> s.is(net.minecraft.world.item.Items.POTION)
                && s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).potion().map(p -> p.unwrapKey().get().location().getNamespace().equals(EndOverhaul.MODID)).orElse(false)),
                "no End potion in the tab");
        h.assertTrue(items.stream().anyMatch(s -> s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get())), "no Void Enchantment in the tab");
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if (key.getNamespace().equals(EndOverhaul.MODID) && !io.github.rowena151.endoverhaul.registry.ModCreativeTab.HIDDEN.contains(key.getPath()))
                h.assertTrue(items.stream().anyMatch(s -> s.is(item)), key + " is missing from the creative tab");
        }
        for (String id : io.github.rowena151.endoverhaul.compat.EndInfo.ids())
            h.assertTrue(id.equals("guarded_vault") || net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(EndOverhaul.id(id)), "an info page names no item: " + id);
        h.succeed();
    }
}
