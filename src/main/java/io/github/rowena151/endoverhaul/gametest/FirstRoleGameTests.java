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
    public static void offeringsCountOnlyWithTheWellkeeperAndTheWellMournsIt(GameTestHelper h) {
        WellHeartBlockEntity be = village(h);
        List<TheFirst> fs = be.first(h.getLevel());
        long now = h.getLevel().getGameTime();
        TheFirst keeper = fs.stream().filter(f -> f.role() == FirstRole.WELLKEEPER).findFirst().orElseThrow();
        h.assertTrue(be.heard(now, fs), "the well does not hear with its Wellkeeper there");
        List<TheFirst> without = fs.stream().filter(f -> f != keeper).toList();
        h.assertFalse(be.heard(now, without), "the well heard an offering without its Wellkeeper");
        keeper.kill();
        h.assertTrue(be.quiet(h.getLevel().getGameTime()) && be.keeper() == null, "the well is not quiet after its Wellkeeper died");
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
}
