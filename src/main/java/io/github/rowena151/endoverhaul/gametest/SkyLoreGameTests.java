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

    /** T22c: the server takes a scan only from a player looking through a spyglass (or with Starsight). */
    @GameTest(template = "empty")
    public static void theServerTakesAScanOnlyFromAPlayerLookingThroughASpyglass(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
        h.assertFalse(SkyLore.canScan(p), "a player holding (not raising) a spyglass may scan");
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isScoping() && SkyLore.canScan(p), "a player looking through a spyglass may not scan");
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
}
