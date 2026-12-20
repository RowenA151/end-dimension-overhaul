package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.firstsight.FirstSight;
import io.github.rowena151.endoverhaul.firstsight.GateLine;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import io.github.rowena151.endoverhaul.first.TrinketOffer;
import io.github.rowena151.endoverhaul.sky.Spyglasses;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** First-sight (docs/20): the First's gift, its gate lines, and the End Crystal that powers a placed Drift Crystal. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FirstSightGameTests {

    /**
     * A First Trinket handed to one of the First with a spyglass in the other hand enchants that spyglass with First-sight
     * instead of giving a gift (and the First then rests as after any gift); an Amethyst Spyglass takes it too, and a glass
     * that already has it gets an ordinary gift.
     */
    @GameTest(template = "empty5")
    public static void aFirstEnchantsASpyglassForATrinket(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setNoAi(true);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFirst.FIRST_TRINKET.get(), 3));
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        p.setItemInHand(InteractionHand.OFF_HAND, glass);
        int before = p.getInventory().items.stream().mapToInt(ItemStack::getCount).sum();
        var r = TrinketOffer.offer(f, p, InteractionHand.MAIN_HAND, 0);
        h.assertTrue(r == InteractionResult.SUCCESS, "the First refused a trinket with a spyglass: " + r);
        h.assertTrue(Spyglasses.firstSight(p, p.getOffhandItem()), "the spyglass was not given First-sight");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "the trinket was not taken");
        h.assertTrue(p.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() == before - 1, "a gift came with the enchant");
        h.assertTrue(f.trinketReadyAt() == h.getLevel().getGameTime() + EndOverhaulConfig.trinketGiftCooldownTicks(), "the First did not rest after enchanting");
        // Another First, an Amethyst Spyglass.
        TheFirst g = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(3, 1, 3));
        g.setNoAi(true);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.AMETHYST_SPYGLASS.get()));
        h.assertTrue(TrinketOffer.offer(g, p, InteractionHand.MAIN_HAND, 0) == InteractionResult.SUCCESS
                && Spyglasses.firstSight(p, p.getOffhandItem()), "an Amethyst Spyglass was not given First-sight");
        // A glass that already has it: an ordinary gift, the glass unchanged.
        TheFirst k = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(3, 1, 1));
        k.setNoAi(true);
        p.setItemInHand(InteractionHand.OFF_HAND, glass);
        var gift = TrinketOffer.giftStack(io.github.rowena151.endoverhaul.first.TrinketGifts.pick(EndOverhaulConfig.trinketGifts(), 0));
        int had = p.getInventory().countItem(gift.getItem());
        h.assertTrue(TrinketOffer.offer(k, p, InteractionHand.MAIN_HAND, 0) == InteractionResult.SUCCESS, "a First refused a trinket");
        h.assertTrue(p.getInventory().countItem(gift.getItem()) == had + gift.getCount(), "a First-sight glass held out got no gift");
        h.assertTrue(p.getOffhandItem().getEnchantmentLevel(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(RareVoidEnchants.FIRST_SIGHT)) == 1, "the glass changed");
        // The other way round: a spyglass in the main hand (asked first) and the trinket in the off hand.
        TheFirst m = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 3));
        m.setNoAi(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModFirst.FIRST_TRINKET.get(), 2));
        h.assertTrue(TrinketOffer.offer(m, p, InteractionHand.MAIN_HAND, 0) == InteractionResult.SUCCESS
                && Spyglasses.firstSight(p, p.getMainHandItem()), "a spyglass in the main hand was not given First-sight");
        h.assertTrue(p.getOffhandItem().getCount() == 1, "the off hand's trinket was not taken once");
        f.discard();
        g.discard();
        k.discard();
        m.discard();
        h.succeed();
    }

    /**
     * Gate lines: a Rift Gate whose pair stands in this dimension points toward it (at most firstSight.lineLength, right
     * to it when nearer, and then the pair draws one line, not two); one whose pair stands in another dimension, and an End frame, point straight up; a gate with a
     * loose Tether has none. Only a player carrying a First-sight glass is sent any.
     */
    @GameTest(template = "empty5")
    public static void gatesDrawLinesTowardTheirPairs(GameTestHelper h) {
        var l = h.getLevel();
        // A vanilla End frame round (1..3, 1..3): its line goes up from the opening's middle.
        BlockPos corner = new BlockPos(1, 1, 1);
        for (int i = 0; i < 3; i++) {
            h.setBlock(corner.offset(-1, 0, i), Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.EAST));
            h.setBlock(corner.offset(3, 0, i), Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.WEST));
            h.setBlock(corner.offset(i, 0, -1), Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.SOUTH));
            h.setBlock(corner.offset(i, 0, 3), Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.NORTH));
        }
        // A pair in this dimension (corners of the template), a pair whose other half is in the End, and a loose one.
        BlockPos a = h.absolutePos(new BlockPos(0, 2, 0)), b = h.absolutePos(new BlockPos(4, 2, 4)), c = h.absolutePos(new BlockPos(0, 2, 4)),
                d = h.absolutePos(new BlockPos(4, 2, 0));
        UUID near = UUID.randomUUID(), far = UUID.randomUUID(), loose = UUID.randomUUID();
        RiftRegistry.edit(l.getServer(), n -> {
            n.place(n.create(near, RiftRegistry.place(l, a)), RiftRegistry.place(l, b));
            n.place(n.create(far, RiftRegistry.place(l, c)), new RiftNetwork.Place(RiftNetwork.END, 100, 70, 100));
            n.create(loose, RiftRegistry.place(l, d));
            return null;
        });
        RiftGates.setHalf(l, a, near, 0, 0, false);
        RiftGates.setHalf(l, b, near, 1, 0, false);
        RiftGates.setHalf(l, c, far, 0, 0, false);
        RiftGates.setHalf(l, d, loose, 0, 0, false);
        BlockPos mid = h.absolutePos(new BlockPos(2, 1, 2));
        List<GateLine> lines = FirstSight.lines(l, mid.getX() + 0.5, mid.getY(), mid.getZ() + 0.5);
        GateLine fromA = at(lines, a), fromB = at(lines, b), fromC = at(lines, c), fromD = at(lines, d);
        // Halves within reach of each other draw one line between them, not two on top of each other.
        h.assertTrue((fromA == null) != (fromB == null), "a near pair should draw exactly one line: " + lines);
        GateLine one = fromA != null ? fromA : fromB;
        double[] end = one.end();
        BlockPos to = fromA != null ? b : a;
        double dist = Math.sqrt(a.distSqr(b));
        h.assertTrue(!one.up() && Math.abs(one.length() - Math.min(dist, EndOverhaulConfig.firstSightLineLength())) < 1e-6
                && (dist > EndOverhaulConfig.firstSightLineLength() || Math.abs(end[0] - (to.getX() + 0.5)) < 1e-4 && Math.abs(end[2] - (to.getZ() + 0.5)) < 1e-4),
                "the line does not run from one half to the other: " + one);
        h.assertTrue(fromC != null && fromC.up() && fromC.dy() == 1, "a pair in the End did not point straight up: " + fromC);
        h.assertTrue(fromD == null, "a gate with a loose Tether drew a line");
        BlockPos fc = h.absolutePos(corner);
        h.assertTrue(lines.stream().anyMatch(g -> g.kind() == GateLine.FRAME && g.up() && Math.abs(g.x() - (fc.getX() + 1.5)) < 1e-6
                && Math.abs(g.z() - (fc.getZ() + 1.5)) < 1e-6), "the End frame drew no line straight up: " + lines);
        // Only frames in this test's box: the search reaches past it, into neighbouring tests' frames on the grid.
        var box = h.getBounds();
        h.assertTrue(lines.stream().filter(g -> g.kind() == GateLine.FRAME && box.contains(g.x(), box.minY, g.z())).count() == 1,
                "one frame drew more than one line: " + lines);
        // Only a First-sight glass carried counts.
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        p.getInventory().add(new ItemStack(Items.SPYGLASS));
        h.assertFalse(FirstSight.carries(p), "a plain spyglass counts as First-sight");
        ItemStack sight = new ItemStack(Items.SPYGLASS);
        sight.enchant(l.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(RareVoidEnchants.FIRST_SIGHT), 1);
        p.getInventory().add(sight);
        h.assertTrue(FirstSight.carries(p), "a First-sight spyglass carried does not count");
        h.succeed();
    }

    private static GateLine at(List<GateLine> lines, BlockPos p) {
        for (GateLine g : lines)
            if (g.kind() == GateLine.RIFT && Math.abs(g.x() - (p.getX() + 0.5)) < 1e-6 && Math.abs(g.y() - (p.getY() + 0.5)) < 1e-6
                    && Math.abs(g.z() - (p.getZ() + 0.5)) < 1e-6) return g;
        return null;
    }

    /**
     * A player-placed End Crystal within shelf.endCrystalRange of a placed Drift Crystal powers its field for free (its
     * XP is not touched), for as long as it stands; a crystal further off, or a world-gen one (with its bedrock base),
     * does not.
     */
    @GameTest(template = "empty5", batch = "end_crystal_drift", timeoutTicks = 200)
    public static void anEndCrystalPowersAPlacedDriftCrystal(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get());
        BlockPos abs = h.absolutePos(at);
        if (DriftFields.heartPowered(l, abs)) { h.succeed(); return; } // another batch's Heart is near: nothing to show here
        var be = (DriftCrystalBlockEntity) l.getBlockEntity(abs);
        h.assertTrue(be != null && !DriftFields.holdsField(l, abs, l.getBlockState(abs)), "an unfed placed crystal made a field");
        double range = EndOverhaulConfig.driftEndCrystalRange();
        if (range <= 0) { h.succeed(); return; }
        // A world-gen crystal (bottom shown) right beside it does nothing.
        EndCrystal wild = EntityType.END_CRYSTAL.create(l);
        wild.moveTo(abs.getX() + 1.5, abs.getY(), abs.getZ() + 0.5);
        l.addFreshEntity(wild);
        h.assertFalse(DriftFields.endCrystalPowered(l, abs), "a world-gen End Crystal powered a Drift Crystal");
        wild.discard();
        EndCrystal placed = EntityType.END_CRYSTAL.create(l);
        placed.setShowBottom(false);
        placed.moveTo(abs.getX() + 0.5 + Math.min(range, 2.0), abs.getY(), abs.getZ() + 0.5);
        l.addFreshEntity(placed);
        be.recheckHeart();
        h.runAfterDelay(3, () -> {
            h.assertTrue(be.endCrystalPowered(), "a placed End Crystal beside it did not power the Drift Crystal");
            h.assertTrue(l.getBlockState(abs).getValue(DriftCrystalBlock.FUELED), "an End Crystal-powered crystal is not marked as running");
            h.assertTrue(DriftFields.holdsField(l, abs, l.getBlockState(abs)) && DriftFields.fieldAt(l, abs.above()).isPresent(),
                    "an End Crystal-powered crystal made no field");
            h.assertTrue(be.storedXp() == 0, "the field took XP it never had");
            // Beyond the range: nothing.
            placed.moveTo(abs.getX() + 0.5 + range + 1.5, abs.getY(), abs.getZ() + 0.5);
            h.assertFalse(DriftFields.endCrystalPowered(l, abs), "an End Crystal past shelf.endCrystalRange powered it");
            placed.discard();
            be.recheckHeart();
            h.runAfterDelay(3, () -> {
                h.assertFalse(be.endCrystalPowered() || l.getBlockState(abs).getValue(DriftCrystalBlock.FUELED), "the field outlived its End Crystal");
                h.assertFalse(DriftFields.holdsField(l, abs, l.getBlockState(abs)), "the field outlived its End Crystal");
                h.succeed();
            });
        });
    }
}
