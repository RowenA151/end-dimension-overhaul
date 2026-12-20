package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.sky.SkyLore;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What players know of the sky lights: scans, names from a Name Tag, visits, and that it all saves. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SkyLoreGameTests {
    @GameTest(template = "empty")
    public static void aScanWithANamedTagInTheOtherHandNamesTheLightAndKeepsTheTag(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        SkyLore lore = SkyLore.get(h.getLevel().getServer());
        long id = h.getLevel().random.nextLong();
        SkyLore.read(p, id);
        h.assertTrue(lore.hasScanned(p.getUUID(), id), "a scan was not kept");
        h.assertTrue(lore.name(id) == null, "a scan without a tag named the light");
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Rowen's Lantern"));
        p.setItemInHand(InteractionHand.OFF_HAND, tag);
        // T22c: only someone who has been to its place names it (not an operator: mock players are not).
        h.assertFalse(p.hasPermissions(2), "the mock player is an operator");
        SkyLore.read(p, id);
        h.assertTrue(lore.name(id) == null, "a player who never visited its place named the light " + lore.name(id));
        lore.visit(p.getUUID(), id);
        SkyLore.read(p, id);
        h.assertTrue("Rowen's Lantern".equals(lore.name(id)), "the light is called " + lore.name(id));
        h.assertTrue(p.getOffhandItem().is(Items.NAME_TAG) && p.getOffhandItem().getCount() == 1, "the Name Tag was used up");
        // Spyglass Improvements raises the glass into the off hand: a tag in the main hand names it too.
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SPYGLASS));
        ItemStack other = new ItemStack(Items.NAME_TAG);
        other.set(DataComponents.CUSTOM_NAME, Component.literal("The Far Coil"));
        p.setItemInHand(InteractionHand.MAIN_HAND, other);
        SkyLore.read(p, id);
        h.assertTrue("The Far Coil".equals(lore.name(id)), "a tag in the main hand did not name it: " + lore.name(id));
        // A plain (unnamed) tag names nothing.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
        SkyLore.read(p, id);
        h.assertTrue("The Far Coil".equals(lore.name(id)), "an unnamed tag changed the name");
        // It all saves.
        var reg = h.getLevel().registryAccess();
        SkyLore back = SkyLore.load(lore.save(new net.minecraft.nbt.CompoundTag(), reg), reg);
        h.assertTrue("The Far Coil".equals(back.name(id)) && back.hasScanned(p.getUUID(), id), "names and scans did not save");
        lore.rename(id, "");
        h.succeed();
    }

    /** T22c: the server takes a scan only from a player looking through a spyglass that carries First-sight. */
    @GameTest(template = "empty")
    public static void theServerTakesAScanOnlyFromAPlayerLookingThroughAFirstSightSpyglass(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
        h.assertFalse(SkyLore.canScan(p), "a player holding (not raising) a spyglass may scan");
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isScoping(), "the spyglass was not raised");
        h.assertFalse(SkyLore.canScan(p), "a plain spyglass reads names (only First-sight does)");
        p.releaseUsingItem();
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        glass.enchant(h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getHolderOrThrow(io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.FIRST_SIGHT), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        h.assertFalse(SkyLore.canScan(p), "a First-sight spyglass only held may scan");
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isScoping() && SkyLore.canScan(p), "a player looking through a First-sight spyglass may not scan");
        p.releaseUsingItem();
        h.assertFalse(SkyLore.canScan(p), "a player who lowered the spyglass may still scan");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void beingNearALightsPlaceCountsAsVisitingIt(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        String dim = h.getLevel().dimension().location().toString();
        long near = h.getLevel().random.nextLong(), far = near + 1;
        SkyGraph.Node n1 = new SkyGraph.Node(0, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false, near);
        SkyGraph.Node n2 = new SkyGraph.Node(0, 0, SkyGraph.Kind.SATELLITE, SkyGraph.Tint.NONE, false, far);
        SkyLore.visits(h.getLevel().getServer(), List.of(new SkyGraph.Placed(n1, dim, p.getX() + 5, p.getZ()),
                new SkyGraph.Placed(n2, dim, p.getX() + 5000, p.getZ())));
        SkyLore lore = SkyLore.get(h.getLevel().getServer());
        h.assertTrue(lore.hasVisited(p.getUUID(), near), "a light five blocks away was not visited");
        h.assertFalse(lore.hasVisited(p.getUUID(), far), "a light far away was visited");
        h.succeed();
    }

    /**
     * Rowen, 2026-12-17: every constellation shows by default, explored or not. Every lattice link of the spawn
     * cluster is a light (dim while the registry has not lit it), worked out from the seed with no chunk generated;
     * the clusters shown are bounded to those round the players, so a cluster far from everyone shows nothing.
     */
    @GameTest(template = "empty")
    public static void everyLinkOfTheClustersRoundThePlayersShowsLitOrNot(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
        var net = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server);
        java.util.Map<Long, SkyGraph.Node> shown = new java.util.HashMap<>();
        for (SkyGraph.Placed p : io.github.rowena151.endoverhaul.sky.SkySync.placed(server)) shown.put(p.node().id(), p.node());
        var spawn = l.cluster(0, 0);
        h.assertTrue(!spawn.satellites().isEmpty(), "the spawn cluster has no satellites");
        for (var s : spawn.satellites()) {
            java.util.UUID pair = io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(l.seed(), s);
            for (int side = 0; side < 2; side++) {
                SkyGraph.Node n = shown.get(SkyGraph.halfId(pair, side));
                h.assertTrue(n != null, "satellite " + s.index() + "'s link (side " + side + ") is not in the sky");
                if (net.pair(pair).isEmpty() || net.pair(pair).get().chained())
                    h.assertTrue(n.tint() == SkyGraph.Tint.DORMANT, "an unlit link does not show dormant: " + n.tint());
            }
        }
        var far = l.cluster(400, -400);
        for (var s : far.satellites())
            h.assertFalse(shown.containsKey(SkyGraph.halfId(io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(l.seed(), s), 0)),
                    "a cluster far from every player shows in the sky");
        int viewers = server.getPlayerList().getPlayerCount() + 1;
        var view = io.github.rowena151.endoverhaul.sky.SkySync.clustersInView(server);
        h.assertTrue(view.stream().anyMatch(c -> c.cell().equals(spawn.cell())), "the spawn cluster is not in view");
        h.assertTrue(view.size() <= viewers * 49, "the sky shows " + view.size() + " clusters for " + viewers + " viewers");
        h.succeed();
    }
}
