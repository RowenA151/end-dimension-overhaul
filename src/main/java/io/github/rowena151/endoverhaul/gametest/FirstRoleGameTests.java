package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First's roles: one Wellkeeper per village, the well quiet without it, a successor, a Mourner leading. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FirstRoleGameTests {
    private static final BlockPos HEART = new BlockPos(2, 1, 2);

    static WellHeartBlockEntity village(GameTestHelper h) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity be = (WellHeartBlockEntity) h.getBlockEntity(HEART);
        be.settle(h.getLevel());
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        be.count(h.getLevel());
        return be;
    }

    @GameTest(template = "empty5")
    public static void aVillageHasOneWellkeeperAndItsOtherRoles(GameTestHelper h) {
        WellHeartBlockEntity be = village(h);
        List<TheFirst> fs = be.first(h.getLevel());
        h.assertTrue(fs.size() == be.population() && !fs.isEmpty(), "the census placed " + fs.size() + " of " + be.population());
        long keepers = fs.stream().filter(f -> f.role() == FirstRole.WELLKEEPER).count();
        h.assertTrue(keepers == 1, keepers + " Wellkeepers");
        h.assertTrue(fs.stream().noneMatch(f -> f.role() == FirstRole.NONE), "a village First has no role");
        h.assertTrue(fs.stream().filter(f -> f.role() == FirstRole.WELLKEEPER).allMatch(f -> f.getUUID().equals(be.keeper())), "the heart does not know its Wellkeeper");
        // Distinct roles until the pool runs out.
        long distinct = fs.stream().map(TheFirst::role).distinct().count();
        boolean elder = fs.stream().anyMatch(f -> f.role() == FirstRole.ELDER);
        h.assertTrue(distinct == Math.min(fs.size(), elder ? 6 : 5), "roles repeat too soon: " + fs.stream().map(TheFirst::role).toList());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anyOfTheFirstHearAnOfferingButTheWellMournsItsWellkeeper(GameTestHelper h) {
        WellHeartBlockEntity be = village(h);
        List<TheFirst> fs = be.first(h.getLevel());
        long now = h.getLevel().getGameTime();
        TheFirst keeper = fs.stream().filter(f -> f.role() == FirstRole.WELLKEEPER).findFirst().orElseThrow();
        List<TheFirst> without = fs.stream().filter(f -> f != keeper).toList();
        h.assertTrue(be.heard(now, fs) && be.heard(now, without) == !without.isEmpty() && !be.heard(now, List.of()), "the well does not hear with any of its First there");
        keeper.kill();
        h.assertTrue(be.quiet(h.getLevel().getGameTime()) && be.keeper() == null, "the well is not quiet after its Wellkeeper died");
        h.assertFalse(be.heard(h.getLevel().getGameTime(), without), "a mourning well heard an offering");
        be.promote(h.getLevel());
        h.assertTrue(be.keeper() == null, "a successor came while the well was quiet");
        be.rewind(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperQuietTicks());
        be.promote(h.getLevel());
        List<TheFirst> left = be.first(h.getLevel());
        if (left.isEmpty()) {
            h.succeed(); // a village of one: nobody to take the role
            return;
        }
        h.assertTrue(be.keeper() != null && left.stream().anyMatch(f -> f.getUUID().equals(be.keeper()) && f.role() == FirstRole.WELLKEEPER),
                "no successor took the Wellkeeper's role");
        h.succeed();
    }

    // Its own batch: a First here would also see the other tests' Aberrants.
    @GameTest(template = "empty5", batch = "aberrant_mourner", timeoutTicks = 400)
    public static void aMournerStartsTheHuntOfAnAberrant(GameTestHelper h) {
        TheFirst follower = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        follower.setRole(FirstRole.MENDER);
        TheFirst mourner = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(3, 1, 3));
        mourner.setRole(FirstRole.MOURNER);
        var aberrant = h.spawn(io.github.rowena151.endoverhaul.registry.ModAberrant.ABERRANT.get(), new BlockPos(2, 1, 4));
        follower.setPersistenceRequired();
        mourner.setPersistenceRequired();
        aberrant.setPersistenceRequired();
        h.succeedWhen(() -> {
            h.assertTrue(mourner.getTarget() == aberrant, "the Mourner has not taken up the hunt");
            h.assertTrue(follower.getTarget() == aberrant, "the others did not follow the Mourner");
            follower.discard();
            mourner.discard();
            aberrant.discard();
        });
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty5", batch = "wayfinder", timeoutTicks = 600)
    public static void aWayfinderWalksItsPlayerToTheGateThenGoesHome(GameTestHelper h) {
        for (int x = 0; x <= 9; x++)
            for (int z = 0; z <= 4; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        net.minecraft.world.phys.Vec3 at = h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 1, 2.5));
        p.moveTo(at.x, at.y, at.z);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 2));
        f.setPersistenceRequired();
        f.setRole(FirstRole.WAYFINDER);
        f.restrictTo(f.blockPosition(), 16); // settled here, as a colonist
        // Outside the End (no wells here) the mote is kept.
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModMotes.BOTTLED_VOID_MOTE.get()));
        f.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(io.github.rowena151.endoverhaul.registry.ModMotes.BOTTLED_VOID_MOTE.get()) && !f.escorting(),
                "a Wayfinder took a mote with no gate to lead to");
        f.escort(p, h.absolutePos(new BlockPos(9, 1, 2)));
        h.assertTrue(f.escorting() && !f.hasRestriction(), "the escort did not let it leave its well");
        h.succeedWhen(() -> {
            h.assertFalse(f.escorting(), "still leading: at " + f.blockPosition());
            h.assertTrue(f.getX() > h.absoluteVec(net.minecraft.world.phys.Vec3.ZERO).x + 3, "it never walked toward the gate");
            h.assertTrue(f.hasRestriction(), "it was not given back its home after the walk");
            f.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty5", batch = "gatherer", timeoutTicks = 600)
    public static void aGathererCarriesStrayOrbsToTheWell(GameTestHelper h) {
        for (int x = 0; x <= 4; x++)
            for (int z = 0; z <= 4; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        WellHeartBlockEntity be = village(h);
        List<TheFirst> fs = be.first(h.getLevel());
        for (TheFirst f : fs) if (f.role() != FirstRole.WELLKEEPER) f.discard();
        TheFirst g = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        g.setPersistenceRequired();
        be.adopt(g);
        g.setRole(FirstRole.GATHERER);
        // A stray orb (old enough, no player near), and a death drop that is never taken.
        var orb = new net.minecraft.world.entity.ExperienceOrb(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 0.5)).x,
                h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 0.5)).y, h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 0.5)).z, 7);
        var old = orb.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        old.putShort("Age", (short) (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.gathererOrbAge() + 1));
        orb.load(old);
        h.getLevel().addFreshEntity(orb);
        var drop = new net.minecraft.world.entity.ExperienceOrb(h.getLevel(), orb.getX(), orb.getY(), orb.getZ() - 0.0, 5);
        drop.load(old);
        drop.getPersistentData().putBoolean(io.github.rowena151.endoverhaul.first.Gatherer.DEATH_DROP, true);
        h.assertFalse(io.github.rowena151.endoverhaul.first.Gatherer.stray(h.getLevel(), drop), "a player's death drop counts as stray");
        h.assertTrue(io.github.rowena151.endoverhaul.first.Gatherer.stray(h.getLevel(), orb), "an old orb with nobody near is not stray: age " + io.github.rowena151.endoverhaul.first.Gatherer.age(orb) + ", nearest player " + h.getLevel().getNearestPlayer(orb, 8)
                + ", alive " + orb.isAlive() + ", its death drop " + orb.getPersistentData());
        long before = be.gatheredTotal();
        h.succeedWhen(() -> {
            h.assertTrue(orb.isRemoved(), "the Gatherer has not taken the orb yet: it is at " + h.relativeVec(g.position()) + ", the orb at " + h.relativeVec(orb.position()) + ", stray "
                    + io.github.rowena151.endoverhaul.first.Gatherer.stray(h.getLevel(), orb) + ", doing " + g.goalSelector.getAvailableGoals().stream().filter(x -> x.isRunning()).map(x -> x.getGoal().getClass().getSimpleName()).toList());
            h.assertTrue(be.gatheredTotal() - before >= 7 && g.carried() == 0, "it has not poured the orb into the well yet");
            g.discard();
        });
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty5", batch = "well_coral")
    public static void bleachedCoralAndLivingCoralBothFloatBack(GameTestHelper h) {
        village(h);
        var l = h.getLevel();
        var thrower = h.makeMockServerPlayerInLevel();
        BlockPos well = h.absolutePos(HEART.east());
        var bleached = new net.minecraft.world.entity.item.ItemEntity(l, well.getX() + 0.5, well.getY() + 0.5, well.getZ() + 0.5,
                new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModCoral.BLEACHED_DOMAIN_CORAL_ITEM.get()));
        bleached.setThrower(thrower);
        l.addFreshEntity(bleached);
        io.github.rowena151.endoverhaul.first.FirstWell.offer(l, well, bleached);
        h.assertTrue(bleached.isAlive() && bleached.getItem().getCount() == 1 && io.github.rowena151.endoverhaul.first.FirstWell.isAnswered(bleached), "bleached coral was taken");
        bleached.discard();
        var living = new net.minecraft.world.entity.item.ItemEntity(l, well.getX() + 0.5, well.getY() + 0.5, well.getZ() + 0.5,
                new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModCoral.DOMAIN_CORAL_ITEM.get()));
        living.setThrower(thrower);
        l.addFreshEntity(living);
        io.github.rowena151.endoverhaul.first.FirstWell.offer(l, well, living);
        h.assertTrue(living.isAlive() && living.getItem().getCount() == 1 && io.github.rowena151.endoverhaul.first.FirstWell.isAnswered(living),
                "living coral was not refused");
        living.discard();
        l.getServer().getPlayerList().remove(thrower);
        h.succeed();
    }

    /** A mote given to the Wellkeeper: another of its First sets off, the Wayfinder before the rest, and it stays by its well. */
    @GameTest(template = "empty5", batch = "wayfinder")
    public static void theWellkeeperSendsAnotherToLeadTheWay(GameTestHelper h) {
        WellHeartBlockEntity be = village(h);
        List<TheFirst> fs = be.first(h.getLevel());
        TheFirst keeper = fs.stream().filter(f -> f.role() == FirstRole.WELLKEEPER).findFirst().orElseThrow();
        TheFirst sent = io.github.rowena151.endoverhaul.first.Wayfinder.guide(h.getLevel(), keeper);
        h.assertTrue(fs.size() == 1 || sent != keeper, "the Wellkeeper would leave its well");
        h.assertTrue(fs.stream().noneMatch(f -> f.role() == FirstRole.WAYFINDER) || sent.role() == FirstRole.WAYFINDER, "a Wayfinder was passed over for a " + sent.role());
        for (TheFirst f : fs) h.assertTrue(f == keeper || io.github.rowena151.endoverhaul.first.Wayfinder.guide(h.getLevel(), f) == f, "a " + f.role() + " sent someone else");
        h.succeed();
    }
}
