package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftHalfData;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftNetwork.Refusal;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M2: Rift Gates (increments 11–15) driven through the real items and blocks. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class RiftGameTests {
    private RiftGameTests() {}

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, BlockPos at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 v = h.absoluteVec(Vec3.atBottomCenterOf(at));
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, 0, 0);
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Use the held item on the top face of {@code onto} (relative); returns the absolute position placed. */
    private static BlockPos useOnTop(GameTestHelper h, ServerPlayer p, BlockPos onto) {
        BlockPos abs = h.absolutePos(onto);
        ItemStack held = p.getMainHandItem();
        held.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        return abs.above();
    }

    private static ItemStack findLoose(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (s.has(ModRift.RIFT_HALF.get())) return s;
        return ItemStack.EMPTY;
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(x, 0, z, Blocks.STONE);
    }

    /** Pair in this test's Overworld spot, tuned to the Overworld, halves at relative (0,1,0) and (4,1,4). */
    private static UUID tunedPair(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        UUID id = UUID.randomUUID();
        BlockPos a = h.absolutePos(new BlockPos(0, 1, 0)), b = h.absolutePos(new BlockPos(4, 1, 4));
        RiftNetwork.Loose t = RiftRegistry.edit(l.getServer(), n -> n.create(id, RiftRegistry.place(l, a)));
        RiftRegistry.edit(l.getServer(), n -> n.place(t, RiftRegistry.place(l, b)));
        RiftRegistry.edit(l.getServer(), n -> n.tune(id, Level.OVERWORLD.location().toString()));
        RiftGates.setHalf(l, a, id, 0, 0, false);
        RiftGates.setHalf(l, b, id, 1, 0, false);
        return id;
    }

    @GameTest(template = "empty5")
    public static void placeCarryTuneRecallNoDupes(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RIFT_GATE.get()));
        BlockPos anchor = useOnTop(h, p, new BlockPos(0, 0, 0));
        h.assertTrue(h.getLevel().getBlockState(anchor).is(ModRift.RIFT_GATE.get()), "Anchor not placed");
        ItemStack tether = findLoose(p);
        h.assertTrue(tether.is(ModItems.RIFT_TETHER.get()), "no Tether handed over");
        RiftHalfData d = tether.get(ModRift.RIFT_HALF.get());
        ItemStack copy = tether.copy();

        p.setItemInHand(InteractionHand.MAIN_HAND, tether);
        BlockPos second = useOnTop(h, p, new BlockPos(4, 0, 4));
        h.assertTrue(h.getLevel().getBlockState(second).is(ModRift.RIFT_GATE.get()), "Tether not placed");
        RiftNetwork n = RiftRegistry.network(h.getLevel().getServer());
        h.assertTrue(n.canTravel(d.pair(), 0) == Refusal.NOT_TUNED, "untuned pair worked in the Overworld");

        // A duplicated Tether cannot place the same side again.
        p.setItemInHand(InteractionHand.MAIN_HAND, copy);
        BlockPos dupe = useOnTop(h, p, new BlockPos(2, 0, 0));
        h.assertFalse(h.getLevel().getBlockState(dupe).is(ModRift.RIFT_GATE.get()), "a copied Tether placed a second half");

        // Tune with the fork and a diamond in the off hand.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TUNING_FORK.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND));
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
        h.assertTrue(p.getOffhandItem().isEmpty(), "tuning material not spent");
        h.assertTrue(n.canTravel(d.pair(), 0) == Refusal.NONE, "tuned pair still refused: " + n.canTravel(d.pair(), 0));

        // Mine the second half: back in the inventory as a loose half; then recall from the Anchor severs it.
        p.getInventory().clearContent();
        RiftGates.mined(h.getLevel(), second, p);
        h.getLevel().removeBlock(second, false);
        ItemStack carried = findLoose(p);
        h.assertTrue(carried.is(ModItems.RIFT_TETHER.get()), "mining did not return the half");
        RiftGates.recall(h.getLevel(), anchor, p);
        h.assertTrue(n.check(carried.get(ModRift.RIFT_HALF.get()).loose()) == Refusal.SEVERED, "old Tether not severed by recall");
        done(h, p);
    }

    /** Every translation key in a message, in order (the game-test server has no mod language to compare text with). */
    private static java.util.List<String> keys(net.minecraft.network.chat.Component c) {
        java.util.List<String> out = new java.util.ArrayList<>();
        collect(c, out);
        return out;
    }

    private static void collect(net.minecraft.network.chat.Component c, java.util.List<String> out) {
        if (c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
            out.add(t.getKey());
            for (Object a : t.getArgs()) if (a instanceof net.minecraft.network.chat.Component ac) collect(ac, out);
        }
        for (var s : c.getSiblings()) collect(s, out);
    }

    /** Rowen: the fork, struck empty-handed on a gate, says on the action bar what the gate still lacks, or that it is complete. */
    @GameTest(template = "empty5")
    public static void forkSaysWhatAGateLacks(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RIFT_GATE.get()));
        BlockPos anchor = useOnTop(h, p, new BlockPos(0, 0, 0));
        ItemStack tether = findLoose(p);
        UUID pair = tether.get(ModRift.RIFT_HALF.get()).pair();
        // Only the Anchor, in the Overworld: its Tether, and tuning to the Overworld with a Diamond.
        var first = keys(io.github.rowena151.endoverhaul.item.RiftItems.TuningFork.reading(h.getLevel(), anchor));
        h.assertTrue(first.get(0).equals("message.endoverhaul.rift.fork_missing"), "not a missing reading: " + first);
        h.assertTrue(first.contains("message.endoverhaul.rift.need.partner_unplaced"), "Tether not named: " + first);
        h.assertTrue(first.contains("message.endoverhaul.rift.need.tuning") && first.contains("item.minecraft.diamond"), "tuning not named: " + first);
        // Struck with the fork and nothing else in hand, the reading is what the player sees (and the click is used).
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TUNING_FORK.get()));
        var r = p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
        h.assertTrue(r.consumesAction(), "the fork's reading did not take the click: " + r);
        // The Tether placed: only the tuning is left; tuned: complete.
        p.setItemInHand(InteractionHand.MAIN_HAND, tether);
        useOnTop(h, p, new BlockPos(4, 0, 4));
        var second = keys(io.github.rowena151.endoverhaul.item.RiftItems.TuningFork.reading(h.getLevel(), anchor));
        h.assertFalse(second.contains("message.endoverhaul.rift.need.partner_unplaced"), "Tether still missing: " + second);
        h.assertTrue(second.contains("message.endoverhaul.rift.need.tuning"), "tuning no longer missing: " + second);
        RiftRegistry.edit(h.getLevel().getServer(), n -> n.tune(pair, Level.OVERWORLD.location().toString()));
        var done = keys(io.github.rowena151.endoverhaul.item.RiftItems.TuningFork.reading(h.getLevel(), anchor));
        h.assertTrue(done.equals(java.util.List.of("message.endoverhaul.rift.fork_complete")), "a tuned, placed pair is not complete: " + done);
        // Its tooltip lists every tuning material.
        var tip = keys(io.github.rowena151.endoverhaul.item.RiftItems.TuningFork.materials());
        h.assertTrue(tip.contains("item.minecraft.diamond") && tip.contains("block.minecraft.ancient_debris") && tip.contains("item.minecraft.echo_shard"),
                "materials missing from the tooltip: " + tip);
        done(h, p);
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void pearlCarriesPlayerAndLeashedMob(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        ServerPlayer p = player(h, new BlockPos(1, 1, 0));
        p.getInventory().add(new ItemStack(Items.ENDER_PEARL, 1));
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(2, 1, 1));
        pig.setLeashedTo(p, true);
        BlockPos gate = h.absolutePos(new BlockPos(0, 1, 0));
        boolean went = RiftGates.travel(h.getLevel(), gate, p);
        h.assertTrue(went, "travel refused");
        BlockPos dest = h.absolutePos(new BlockPos(4, 1, 4));
        h.assertTrue(p.blockPosition().distManhattan(dest) <= 2, "player at " + p.blockPosition() + ", partner at " + dest);
        h.assertTrue(pig.blockPosition().distManhattan(dest) <= 2, "pig left behind at " + pig.blockPosition());
        h.assertTrue(pig.getLeashHolder() == p, "pig no longer leashed");
        h.assertTrue(p.getInventory().countItem(Items.ENDER_PEARL) == 0, "leashed pig did not cost a pearl");
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void rightClickWithAPearlCrossesAndOtherItemsAreNotSwallowed(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        ServerPlayer p = player(h, new BlockPos(1, 1, 0));
        BlockPos gate = h.absolutePos(new BlockPos(0, 1, 0));
        var state = h.getLevel().getBlockState(gate);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(gate), net.minecraft.core.Direction.UP, gate, false);
        ItemStack fork = new ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.TUNING_FORK.get());
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fork);
        var r = state.useItemOn(fork, h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertTrue(r == net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION, "fork click swallowed by the gate: " + r);
        ItemStack pearls = new ItemStack(Items.ENDER_PEARL, 2);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pearls);
        state.useItemOn(pearls, h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        BlockPos dest = h.absolutePos(new BlockPos(4, 1, 4));
        h.assertTrue(p.blockPosition().distManhattan(dest) <= 2, "player at " + p.blockPosition() + ", partner at " + dest);
        h.assertTrue(pearls.getCount() == 1, "pearls left " + pearls.getCount());
        BlockPos partner = h.absolutePos(new BlockPos(4, 1, 4));
        var hit2 = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(partner), net.minecraft.core.Direction.UP, partner, false);
        h.getLevel().getBlockState(partner).useItemOn(pearls, h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hit2);
        h.assertTrue(pearls.getCount() == 1 && p.blockPosition().distManhattan(dest) <= 2, "crossed again during the pearl cooldown");
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void pearlUsePaysForThePlayerFirstAndARefusalKeepsIt(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        ServerPlayer p = player(h, new BlockPos(1, 1, 0));
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(2, 1, 1));
        pig.setLeashedTo(p, true);
        BlockPos gate = h.absolutePos(new BlockPos(0, 1, 0));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(gate), net.minecraft.core.Direction.UP, gate, false);
        ItemStack one = new ItemStack(Items.ENDER_PEARL, 1);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, one);
        h.getLevel().getBlockState(gate).useItemOn(one, h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertTrue(one.isEmpty(), "pearl not spent");
        h.assertFalse(pig.getLeashHolder() == p && pig.blockPosition().distManhattan(h.absolutePos(new BlockPos(4, 1, 4))) <= 2,
                "the pig crossed on the player's only pearl");
        // A half that leads nowhere refuses, and the pearl stays in hand.
        BlockPos lone = h.absolutePos(new BlockPos(2, 1, 4));
        h.getLevel().setBlock(lone, ModRift.RIFT_GATE.get().defaultBlockState(), 3);
        ItemStack two = new ItemStack(Items.ENDER_PEARL, 2);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, two);
        var hitLone = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(lone), net.minecraft.core.Direction.UP, lone, false);
        h.getLevel().getBlockState(lone).useItemOn(two, h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hitLone);
        h.assertTrue(two.getCount() == 2, "refused crossing kept " + two.getCount() + " of 2 pearls");
        done(h, p);
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void thrownPearlUsesTheGate(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        ServerPlayer p = player(h, new BlockPos(2, 1, 0));
        var pearl = new net.minecraft.world.entity.projectile.ThrownEnderpearl(h.getLevel(), p);
        Vec3 above = h.absoluteVec(new Vec3(0.5, 3.5, 0.5));
        pearl.setPos(above.x, above.y, above.z);
        pearl.setDeltaMovement(0, -0.6, 0);
        h.getLevel().addFreshEntity(pearl);
        BlockPos dest = h.absolutePos(new BlockPos(4, 1, 4));
        h.succeedWhen(() -> {
            h.assertTrue(p.blockPosition().distManhattan(dest) <= 2, "player not at the partner yet: " + p.blockPosition());
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty5")
    public static void aMenderMendsABrokenGateForABottleOfFirstLiquid(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        ServerLevel l = h.getLevel();
        BlockPos b = h.absolutePos(new BlockPos(4, 1, 4));
        for (int move = 1; move <= EndOverhaulConfig.riftMoveLimit() + 1; move++) {
            p.getInventory().clearContent();
            RiftGates.mined(l, b, p);
            l.removeBlock(b, false);
            ItemStack half = findLoose(p);
            if (half.is(ModItems.BROKEN_RIFT_GATE.get())) break;
            p.setItemInHand(InteractionHand.MAIN_HAND, half);
            useOnTop(h, p, new BlockPos(4, 0, 4));
        }
        ItemStack broken = p.getMainHandItem().is(ModItems.BROKEN_RIFT_GATE.get()) ? p.getMainHandItem() : findLoose(p);
        h.assertTrue(broken.is(ModItems.BROKEN_RIFT_GATE.get()), "the gate never broke: " + broken);
        p.setItemInHand(InteractionHand.MAIN_HAND, broken);
        var mender = h.spawn(io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(), new BlockPos(2, 1, 3));
        mender.setRole(io.github.rowena151.endoverhaul.first.FirstRole.MENDER);
        // No First Liquid: it waits.
        mender.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModItems.BROKEN_RIFT_GATE.get()), "the Mender mended it for nothing");
        p.getInventory().add(new ItemStack(io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get(), 2));
        // Another role does not mend.
        mender.setRole(io.github.rowena151.endoverhaul.first.FirstRole.GATHERER);
        mender.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModItems.BROKEN_RIFT_GATE.get()), "a Gatherer mended a gate");
        mender.setRole(io.github.rowena151.endoverhaul.first.FirstRole.MENDER);
        mender.interact(p, InteractionHand.MAIN_HAND);
        ItemStack mended = p.getMainHandItem();
        h.assertTrue(mended.is(ModItems.RIFT_TETHER.get()), "the Mender did not mend it: " + mended);
        h.assertTrue(mended.get(ModRift.RIFT_HALF.get()).moves() == 0, "wear not cleared");
        h.assertTrue(p.getInventory().countItem(io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get()) == 1, "not one bottle spent");
        h.assertTrue(p.getInventory().countItem(Items.GLASS_BOTTLE) >= 1, "the empty bottle was not given back");
        mender.discard();
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void sixthMoveCracksSeventhBreaksAltarRepairs(GameTestHelper h) {
        floor(h);
        UUID id = tunedPair(h);
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        ServerLevel l = h.getLevel();
        BlockPos b = h.absolutePos(new BlockPos(4, 1, 4));
        int limit = EndOverhaulConfig.riftMoveLimit();
        for (int move = 1; move <= limit; move++) {
            p.getInventory().clearContent();
            RiftGates.mined(l, b, p);
            l.removeBlock(b, false);
            ItemStack half = findLoose(p);
            h.assertTrue(half.is(ModItems.RIFT_TETHER.get()), "move " + move + ": broke early");
            p.setItemInHand(InteractionHand.MAIN_HAND, half);
            useOnTop(h, p, new BlockPos(4, 0, 4));
            int cracks = l.getBlockState(b).getValue(RiftGateBlock.CRACKS);
            h.assertTrue(cracks == RiftNetwork.crackStage(move, limit), "move " + move + " shows " + cracks + " cracks");
        }
        h.assertTrue(l.getBlockState(b).getValue(RiftGateBlock.CRACKS) == 3, "last move not fully cracked");
        p.getInventory().clearContent();
        RiftGates.mined(l, b, p);
        l.removeBlock(b, false);
        ItemStack broken = findLoose(p);
        h.assertTrue(broken.is(ModItems.BROKEN_RIFT_GATE.get()), "the move past the limit did not break it: " + broken);

        // XP Altar with exactly enough sculk.
        BlockPos altar = new BlockPos(2, 1, 2);
        h.setBlock(altar, ModRift.XP_ALTAR.get());
        int cost = EndOverhaulConfig.altarSculkCost();
        for (int i = 0; i < cost; i++) h.setBlock(new BlockPos(i % 5, 0, i / 5 == 0 ? 0 : 1), Blocks.SCULK);
        p.setItemInHand(InteractionHand.MAIN_HAND, broken);
        BlockPos aAbs = h.absolutePos(altar);
        l.getBlockState(aAbs).useItemOn(broken, l, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(aAbs), Direction.UP, aAbs, false));
        ItemStack mended = p.getMainHandItem();
        h.assertTrue(mended.is(ModItems.RIFT_TETHER.get()), "altar did not mend it: " + mended);
        h.assertTrue(mended.get(ModRift.RIFT_HALF.get()).moves() == 0, "wear not cleared");
        h.assertTrue(RiftRegistry.network(l.getServer()).check(mended.get(ModRift.RIFT_HALF.get()).loose()) == Refusal.NONE, "mended half not live");
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void firstLiquidSeepsIntoSculkOnlyNearAnAltar(GameTestHelper h) {
        floor(h);
        ServerLevel l = h.getLevel();
        ServerPlayer p = player(h, new BlockPos(4, 1, 4));
        BlockPos onto = h.absolutePos(new BlockPos(2, 0, 2));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(onto), Direction.UP, onto, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get(), 2));
        if (io.github.rowena151.endoverhaul.first.FirstLiquidItem.altarNear(l, onto) == null) { // another batch's altar may be in reach
            p.gameMode.useItemOn(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            h.assertTrue(l.getBlockState(onto).is(Blocks.STONE) && p.getMainHandItem().getCount() == 2, "First Liquid seeped with no altar near");
        }
        BlockPos altar = h.absolutePos(new BlockPos(0, 1, 0));
        l.setBlock(altar, ModRift.XP_ALTAR.get().defaultBlockState(), 3);
        int before = io.github.rowena151.endoverhaul.block.XpAltarBlock.fuelAround(l, altar).size();
        int per = Math.min(EndOverhaulConfig.altarSeepedPerBottle(), 12); // the floor holds 25
        if (EndOverhaulConfig.altarRadius() < 4 || EndOverhaulConfig.altarSeepedPerBottle() > 12) { done(h, p); return; }
        p.gameMode.useItemOn(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(l.getBlockState(onto).is(ModRift.SEEPED_SCULK.get()), "the block poured on did not seep");
        h.assertTrue(io.github.rowena151.endoverhaul.block.XpAltarBlock.fuelAround(l, altar).size() - before == per, "one bottle did not grow " + per + " Seeped Sculk");
        h.assertTrue(p.getMainHandItem().getCount() == 1 && p.getInventory().countItem(net.minecraft.world.item.Items.GLASS_BOTTLE) == 1, "the bottle was not spent and handed back");
        p.gameMode.useItemOn(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(io.github.rowena151.endoverhaul.block.XpAltarBlock.fuelAround(l, altar).size() - before == 2 * per, "a second bottle did not grow the patch on");
        // Never an ore or a build: a diamond block in reach stays.
        BlockPos gem = h.absolutePos(new BlockPos(4, 0, 0));
        l.setBlock(gem, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get(), 4));
        for (int i = 0; i < 3; i++) p.gameMode.useItemOn(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(l.getBlockState(gem).is(Blocks.DIAMOND_BLOCK), "First Liquid ate a diamond block");
        // Seeped Sculk drops nothing, even mined by hand.
        h.assertTrue(net.minecraft.world.level.block.Block.getDrops(l.getBlockState(onto), l, onto, null).isEmpty(), "Seeped Sculk dropped something");
        done(h, p);
    }

    /** A lattice pair as world gen leaves it, in the End at {@code sat} (satellite side) and {@code eyrie}; registered. */
    private static UUID latticePairInTheEnd(ServerLevel end, BlockPos sat, BlockPos eyrie) {
        UUID id = UUID.randomUUID();
        for (BlockPos pos : new BlockPos[] {sat, eyrie}) {
            end.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            end.setBlock(pos.below(), Blocks.OBSIDIAN.defaultBlockState(), 3);
            for (int dy = 1; dy <= 3; dy++) end.setBlock(pos.above(dy), Blocks.AIR.defaultBlockState(), 3);
            boolean eyrieSide = pos == eyrie;
            end.setBlock(pos, ModRift.RIFT_GATE.get().defaultBlockState().setValue(RiftGateBlock.CHAINED, eyrieSide).setValue(RiftGateBlock.BOUND, true), 3);
            ((RiftGateBlockEntity) end.getBlockEntity(pos)).set(id, eyrieSide ? RiftNetwork.EYRIE_SIDE : RiftNetwork.SATELLITE_SIDE, "0,0,0");
            if (eyrieSide) RiftGates.hangChains(end, pos);
        }
        RiftGates.resolve(end, sat);
        RiftGates.resolve(end, eyrie);
        return id;
    }

    private static void clearPair(ServerLevel end, BlockPos... at) {
        for (BlockPos pos : at) {
            RiftGates.dropChains(end, pos);
            end.removeBlock(pos, false);
            end.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 3);
        }
    }

    /**
     * w3-portals (Rowen: "locked only from the End on the dragon's side"): a fresh player with no Trial Key crosses a
     * chained lattice link from the satellite out to the Eyrie; the Eyrie half will not send them back while the link
     * is chained (only bound, neither half can be mined), and the dragon's death frees it both ways.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aKeylessPlayerCrossesOutToTheEyrieButNotBackUntilTheDragonDies(GameTestHelper h) {
        floor(h);
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        BlockPos sat = new BlockPos(-300, 90, 420), eyrie = new BlockPos(-290, 90, 420);
        UUID id = latticePairInTheEnd(end, sat, eyrie);
        RiftNetwork n = RiftRegistry.network(end.getServer());
        h.assertTrue(end.getBlockState(sat).getValue(RiftGateBlock.BOUND), "the satellite half is not bound: " + end.getBlockState(sat));
        // The arrival room's seal (dragonPortal.lock, on by default): the way out to the dragon waits for a dragon portal key.
        ServerPlayer early = player(h, new BlockPos(2, 1, 2));
        if (io.github.rowena151.endoverhaul.config.DragonPortalConfig.lock()) {
            h.assertTrue(end.getBlockState(sat).getValue(RiftGateBlock.CHAINED), "the sealed satellite half does not show its seal");
            h.assertFalse(RiftGates.travel(end, sat, early), "the sealed gate to the dragon let a player through");
            h.assertTrue(RiftGates.openDragonPortal(end, sat, early, new ItemStack(Items.STICK)), "a dragon portal key did not open the seal");
        }
        h.getLevel().getServer().getPlayerList().remove(early);
        h.assertTrue(!end.getBlockState(sat).getValue(RiftGateBlock.CHAINED) && end.getBlockState(sat).getValue(RiftGateBlock.BOUND),
                "the satellite half does not read open and bound: " + end.getBlockState(sat));
        h.assertFalse(end.getBlockState(sat.above()).is(Blocks.CHAIN), "the seal's chains stayed over the opened half");
        h.assertTrue(end.getBlockState(eyrie).getValue(RiftGateBlock.CHAINED), "the Eyrie half does not show its chains");
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        h.assertTrue(p.getInventory().countItem(ModItems.TRIAL_KEY.get()) == 0, "the player has a key");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        float open = end.getBlockState(sat).setValue(RiftGateBlock.BOUND, false).getDestroyProgress(p, end, sat);
        for (BlockPos half : new BlockPos[] {sat, eyrie}) {
            float held = end.getBlockState(half).getDestroyProgress(p, end, half);
            h.assertTrue(held > 0 && held < open, "a chained link's half mines at " + held + " next to a free one's " + open);
        }
        h.assertTrue(RiftGates.travel(end, sat, p), "a keyless player could not cross from the satellite to the Eyrie");
        h.assertTrue(p.level() == end && p.blockPosition().distManhattan(eyrie) <= 2, "player at " + p.level().dimension() + " " + p.blockPosition());
        h.assertTrue(n.pair(id).orElseThrow().chained(), "crossing outward freed the chains");
        h.assertFalse(RiftGates.travel(end, eyrie, p), "crossed back from the dragon's side while chained");
        h.assertTrue(p.blockPosition().distManhattan(eyrie) <= 2, "a refused crossing moved the player");
        // Mobs never use a chained link, even outward.
        Pig pig = EntityType.PIG.create(end);
        pig.setPersistenceRequired();
        pig.moveTo(sat.getX() + 0.5, sat.getY() + 1, sat.getZ() + 0.5);
        end.addFreshEntity(pig);
        h.assertFalse(RiftGates.carryMob(end, sat, pig), "a mob crossed a chained link");
        pig.discard();
        // The dragon's death: the pair is unchained and each half's blocks follow (ClusterFights.lightAllLinks and its snaps).
        RiftRegistry.edit(end.getServer(), net -> net.unchain(id));
        RiftGates.syncChains(end, sat, id);
        RiftGates.syncChains(end, eyrie, id);
        h.assertTrue(!end.getBlockState(eyrie).getValue(RiftGateBlock.CHAINED) && !end.getBlockState(eyrie).getValue(RiftGateBlock.BOUND)
                && !end.getBlockState(sat).getValue(RiftGateBlock.BOUND), "the freed halves still read chained or bound");
        h.assertFalse(end.getBlockState(eyrie.above()).is(Blocks.CHAIN), "chains left over the freed Eyrie half");
        h.assertTrue(RiftGates.travel(end, eyrie, p), "the freed link would not carry back from the Eyrie");
        h.assertTrue(p.blockPosition().distManhattan(sat) <= 2, "player at " + p.blockPosition() + " after crossing back");
        h.assertTrue(n.pair(id).orElseThrow().permanent(), "travelled both ways but not permanent");
        clearPair(end, sat, eyrie);
        done(h, p);
    }

    /**
     * The arrival room's gate to the dragon (change plan 2026-12-20): sealed until a dragon portal key opens it, the key
     * spent; a second key does nothing; and once a link has been lit (the dragon's death) a resummon never seals it again.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void theGateToTheDragonIsSealedUntilAPortalKey(GameTestHelper h) {
        floor(h);
        if (!io.github.rowena151.endoverhaul.config.DragonPortalConfig.lock()) {
            h.succeed();
            return;
        }
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        BlockPos sat = new BlockPos(-300, 90, 500), eyrie = new BlockPos(-290, 90, 500);
        UUID id = latticePairInTheEnd(end, sat, eyrie);
        RiftNetwork n = RiftRegistry.network(end.getServer());
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        h.assertTrue(RiftGates.sealed(n.pair(id).orElseThrow(), RiftNetwork.SATELLITE_SIDE), "a fresh link's satellite half is not sealed");
        h.assertFalse(RiftGates.sealed(n.pair(id).orElseThrow(), RiftNetwork.EYRIE_SIDE), "the Eyrie half reads sealed");
        h.assertFalse(RiftGates.travel(end, sat, p), "the sealed gate let a player through");
        ItemStack key = new ItemStack(Items.STICK, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        h.assertTrue(RiftGates.openDragonPortal(end, sat, p, key), "the key did not open the seal");
        h.assertTrue(key.getCount() == 1, "the key was not spent: " + key.getCount());
        h.assertFalse(RiftGates.openDragonPortal(end, sat, p, key), "a second key opened it again");
        h.assertTrue(key.getCount() == 1, "a key spent on an open gate");
        h.assertTrue(n.pair(id).orElseThrow().chained(), "the key freed the dragon's chains too");
        // Lit by the dragon's death, then re-chained by a resummon: the seal stays broken.
        UUID id2 = latticePairInTheEnd(end, sat.south(4), eyrie.south(4));
        RiftRegistry.edit(end.getServer(), net -> net.unchain(id2));
        RiftRegistry.edit(end.getServer(), net -> net.chain(id2));
        h.assertTrue(n.pair(id2).orElseThrow().chained(), "the resummon did not re-chain");
        h.assertFalse(RiftGates.sealed(n.pair(id2).orElseThrow(), RiftNetwork.SATELLITE_SIDE), "a resummon sealed a lit link again");
        clearPair(end, sat, eyrie, sat.south(4), eyrie.south(4));
        done(h, p);
    }

    /** A satellite's Trial Key frees its link early, from either half: the Eyrie half then sends a player back. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aTrialKeyFreesTheWayBackFromTheEyrie(GameTestHelper h) {
        floor(h);
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        BlockPos sat = new BlockPos(-300, 90, 460), eyrie = new BlockPos(-290, 90, 460);
        UUID id = latticePairInTheEnd(end, sat, eyrie);
        RiftNetwork n = RiftRegistry.network(end.getServer());
        h.assertTrue(n.canTravel(id, RiftNetwork.EYRIE_SIDE) == Refusal.CHAINED, "pre-placed pair not chained on the Eyrie side");
        h.assertTrue(n.canTravel(id, RiftNetwork.SATELLITE_SIDE) == Refusal.NONE, "pre-placed pair shut on the satellite side");
        ServerPlayer p = player(h, new BlockPos(2, 1, 2));
        ItemStack wrong = new ItemStack(ModItems.TRIAL_KEY.get());
        wrong.set(ModRift.KEY_SATELLITE.get(), "9,9,0");
        p.setItemInHand(InteractionHand.MAIN_HAND, wrong);
        RiftGates.unlock(end, eyrie, p, wrong);
        h.assertFalse(wrong.isEmpty(), "another island's key was spent");
        h.assertTrue(n.canTravel(id, RiftNetwork.EYRIE_SIDE) == Refusal.CHAINED, "another island's key freed the link");
        h.assertFalse(AdvancementGameTests.done(h, p, "the_chains_come_off"), "a refused key earned The Chains Come Off");
        ItemStack key = new ItemStack(ModItems.TRIAL_KEY.get());
        key.set(ModRift.KEY_SATELLITE.get(), "0,0,0");
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        // Used at the Eyrie half, where the player stands held by the chains.
        RiftGates.unlock(end, eyrie, p, key);
        h.assertTrue(key.isEmpty(), "key not spent");
        h.assertTrue(AdvancementGameTests.done(h, p, "the_chains_come_off"), "freeing the link with a key did not earn The Chains Come Off");
        h.assertTrue(end.getBlockState(eyrie.above()).isAir(), "chains left hanging over the freed half");
        h.assertFalse(end.getBlockState(eyrie).getValue(RiftGateBlock.CHAINED), "keyed half still chained");
        h.assertFalse(end.getBlockState(sat).getValue(RiftGateBlock.BOUND), "partner half still bound");
        h.assertTrue(n.canTravel(id, RiftNetwork.EYRIE_SIDE) == Refusal.NONE && n.pair(id).orElseThrow().keyed(), "registry still chained, or not keyed");
        h.assertTrue(RiftGates.travel(end, eyrie, p), "the keyed link would not carry back from the Eyrie");
        h.assertFalse(n.chain(id), "a resummon would re-chain a keyed link");
        clearPair(end, sat, eyrie);
        done(h, p);
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void baseToEndLinkWithOverworldTuning(GameTestHelper h) {
        floor(h);
        ServerLevel ow = h.getLevel();
        ServerLevel end = ow.getServer().getLevel(Level.END);
        BlockPos e = new BlockPos(100, 80, 100);
        end.getChunk(e.getX() >> 4, e.getZ() >> 4);
        end.setBlock(e.below(), Blocks.OBSIDIAN.defaultBlockState(), 3);
        UUID id = UUID.randomUUID();
        BlockPos a = h.absolutePos(new BlockPos(0, 1, 0));
        RiftNetwork.Loose t = RiftRegistry.edit(ow.getServer(), n -> n.create(id, RiftRegistry.place(ow, a)));
        RiftRegistry.edit(ow.getServer(), n -> n.place(t, RiftRegistry.place(end, e)));
        RiftGates.setHalf(ow, a, id, 0, 0, false);
        RiftGates.setHalf(end, e, id, 1, 0, false);
        ServerPlayer p = player(h, new BlockPos(1, 1, 0));
        h.assertFalse(RiftGates.travel(ow, a, p), "untuned pair crossed out of the End");
        RiftRegistry.edit(ow.getServer(), n -> n.tune(id, Level.OVERWORLD.location().toString()));
        h.assertTrue(RiftGates.travel(ow, a, p), "tuned pair refused");
        h.assertTrue(p.level() == end && p.blockPosition().distManhattan(e) <= 2, "player at " + p.level().dimension() + " " + p.blockPosition());
        end.removeBlock(e, false);
        done(h, p);
    }

    @GameTest(template = "empty5")
    public static void witherAndDragonCannotBreakTheModsPortals(GameTestHelper h) {
        for (var b : new net.minecraft.world.level.block.Block[] {ModRift.RIFT_GATE.get(), ModRift.XP_ALTAR.get(),
                io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_FRAME.get(), io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_PORTAL.get()}) {
            var st = b.defaultBlockState();
            h.assertFalse(net.minecraft.world.entity.boss.wither.WitherBoss.canDestroy(st), b + " can be broken by a Wither");
            h.assertTrue(st.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE), b + " can be broken by a dragon");
        }
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aMobWalksThroughALitHalfForFree(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(0, 2, 0));
        BlockPos dest = h.absolutePos(new BlockPos(4, 1, 4));
        h.assertTrue(io.github.rowena151.endoverhaul.registry.ModEntities.THRESHOLD_KEEPER.get().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES),
                "the Keeper is not tagged as a boss, so it could walk off with the ruin's key");
        h.succeedWhen(() -> {
            h.assertTrue(pig.blockPosition().distManhattan(dest) <= 2, "pig still at " + pig.blockPosition());
            h.assertFalse(h.getLevel().getBlockState(pig.blockPosition().below()).is(ModRift.RIFT_GATE.get()), "pig landed on the partner half");
        });
    }

    @GameTest(template = "empty5")
    public static void phaseOnlyMovesItsOwnUser(GameTestHelper h) {
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(2, 1, 2));
        Pig thrower = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        var phase = io.github.rowena151.endoverhaul.registry.ModPotions.PHASE.get();
        var thrown = new net.minecraft.world.entity.projectile.ThrownPotion(h.getLevel(), thrower);
        phase.applyInstantenousEffect(thrown, thrower, pig, 0, 1.0); // another's splash
        phase.applyInstantenousEffect(null, null, pig, 0, 1.0);
        h.runAfterDelay(3, () -> {
            h.assertTrue(pig.isAlive() && pig.level() == h.getLevel() && !pig.isRemoved(), "another's splash or an ownerless drink moved the pig");
            // Its own splash moves the thrower.
            phase.applyInstantenousEffect(thrown, thrower, thrower, 0, 1.0);
            h.runAfterDelay(3, () -> {
                h.assertTrue(thrower.isRemoved() || thrower.level() != h.getLevel(), "the thrower's own splash did not move it");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty5")
    public static void aMonsterDoesNotWalkThroughByDefault(GameTestHelper h) {
        floor(h);
        tunedPair(h);
        BlockPos half = h.absolutePos(new BlockPos(0, 1, 0));
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        h.assertFalse(io.github.rowena151.endoverhaul.rift.RiftGates.carryMob(h.getLevel(), half, zombie), "a zombie crossed the gate");
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(0, 2, 0));
        h.assertTrue(io.github.rowena151.endoverhaul.rift.RiftGates.carryMob(h.getLevel(), half, pig), "a pig did not cross the gate");
        h.succeed();
    }

    /** The XP Altar mends a worn iron pickaxe with nearby sculk, one block per altarDurabilityPerSculk; a sound one is left alone. */
    @GameTest(template = "empty5")
    public static void theXpAltarMendsAWornPickaxeWithSculk(GameTestHelper h) {
        floor(h);
        ServerLevel l = h.getLevel();
        ServerPlayer p = player(h, new BlockPos(4, 1, 4));
        int per = EndOverhaulConfig.altarDurabilityPerSculk();
        if (per <= 0 || EndOverhaulConfig.altarRadius() < 4) { done(h, p); return; }
        BlockPos altar = h.absolutePos(new BlockPos(2, 1, 2));
        l.setBlock(altar, ModRift.XP_ALTAR.get().defaultBlockState(), 3);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (x != 2 || z != 2) h.setBlock(x, 0, z, Blocks.SCULK);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        int damage = Math.min(pick.getMaxDamage() - 1, 3 * per + per / 2); // needs four sculk blocks
        pick.setDamageValue(damage);
        p.setItemInHand(InteractionHand.MAIN_HAND, pick);
        int before = io.github.rowena151.endoverhaul.block.XpAltarBlock.fuelAround(l, altar).size();
        int need = io.github.rowena151.endoverhaul.block.XpAltarBlock.sculkFor(damage, per);
        h.assertTrue(before >= need, "too little sculk round the altar: " + before + " for " + need);
        var r = l.getBlockState(altar).useItemOn(pick, l, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(altar), Direction.UP, altar, false));
        h.assertTrue(r.consumesAction(), "the altar did not take the pickaxe: " + r);
        ItemStack held = p.getMainHandItem();
        h.assertTrue(held.is(Items.IRON_PICKAXE) && held.getDamageValue() == 0, "the pickaxe was not mended: damage " + held.getDamageValue());
        int after = io.github.rowena151.endoverhaul.block.XpAltarBlock.fuelAround(l, altar).size();
        h.assertTrue(before - after == need, "the altar burnt " + (before - after) + " sculk, not " + need);
        // A sound pickaxe costs nothing.
        var again = l.getBlockState(altar).useItemOn(held, l, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(altar), Direction.UP, altar, false));
        h.assertFalse(again.consumesAction(), "the altar worked on a sound pickaxe");
        h.assertTrue(io.github.rowena151.endoverhaul.block.XpAltarBlock.fuelAround(l, altar).size() == after, "a sound pickaxe burnt sculk");
        // Short of sculk, it mends as far as the sculk goes.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(Math.min(sword.getMaxDamage() - 1, (after + 3) * per));
        int swordDamage = sword.getDamageValue();
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        l.getBlockState(altar).useItemOn(sword, l, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(altar), Direction.UP, altar, false));
        if (io.github.rowena151.endoverhaul.block.XpAltarBlock.sculkFor(swordDamage, per) > after)
            h.assertTrue(p.getMainHandItem().getDamageValue() == swordDamage - after * per, "partly mended to " + p.getMainHandItem().getDamageValue());
        done(h, p);
    }
}
