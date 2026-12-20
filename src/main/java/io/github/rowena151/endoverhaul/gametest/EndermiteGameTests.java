package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mite.Endermites;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class EndermiteGameTests {
    @GameTest(template = "empty5")
    public static void endermitesDropAnEyeNowAndThenToPlayers(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Endermite m = h.spawn(EntityType.ENDERMITE, new BlockPos(2, 1, 2));
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(EntityType.ENDERMITE.getDefaultLootTable());
        LootParams byPlayer = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.THIS_ENTITY, m)
                .withParameter(LootContextParams.ORIGIN, m.position()).withParameter(LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().playerAttack(p))
                .withParameter(LootContextParams.ATTACKING_ENTITY, p).withParameter(LootContextParams.LAST_DAMAGE_PLAYER, p).create(LootContextParamSets.ENTITY);
        int eyes = 0;
        for (int i = 0; i < 4000; i++) eyes += table.getRandomItems(byPlayer).stream().filter(s -> s.is(Items.ENDER_EYE)).mapToInt(s -> s.getCount()).sum();
        h.assertTrue(eyes > 30 && eyes < 140, eyes + " eyes in 4000 kills, not about 2%");
        LootParams byFall = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.THIS_ENTITY, m)
                .withParameter(LootContextParams.ORIGIN, m.position()).withParameter(LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().fall())
                .create(LootContextParamSets.ENTITY);
        for (int i = 0; i < 2000; i++) h.assertTrue(table.getRandomItems(byFall).isEmpty(), "a mite that fell dropped something");
        m.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mite_residue")
    public static void travelLeavesAnEndermiteBehind(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer()); // the test server has mob spawning off
        Endermite m;
        try {
            m = Endermites.residue(h.getLevel(), at, 1.0);
            h.assertTrue(Endermites.residue(h.getLevel(), at.east(), 0.0) == null, "a zero chance left an Endermite");
        } finally {
            rule.set(was, h.getLevel().getServer());
        }
        h.assertTrue(m != null && m.blockPosition().equals(at), "a sure residue left no Endermite at " + at);
        h.assertTrue(Endermites.gateChance(3) > Endermites.gateChance(0), "a cracked gate draws no more mites than a whole one");
        h.assertTrue(Endermites.gateChance(100) <= 1.0, "the gate chance passes 1");
        boolean lured = m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof Endermites.PearlLure);
        h.assertTrue(lured, "an Endermite has no pearl lure");
        m.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mite_crowd")
    public static void aCrowdedSpotLeavesNoMoreResidue(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        java.util.List<Endermite> mites = new java.util.ArrayList<>();
        try {
            for (int i = 0; i < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.miteLocalCap() - 1; i++) {
                Endermite m = h.spawn(EntityType.ENDERMITE, new BlockPos(1 + i % 3, 1, 1 + i / 3));
                m.setNoAi(true);
                mites.add(m);
            }
            Endermite last = Endermites.residue(h.getLevel(), at, 1.0); // one below the cap: still drawn
            h.assertTrue(last != null, "a spot one below the cap drew no mite");
            mites.add(last);
            h.assertTrue(Endermites.residue(h.getLevel(), at, 1.0) == null, "a spot already crowded with mites drew another");
        } finally {
            rule.set(was, h.getLevel().getServer());
            mites.forEach(Endermite::discard);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200, batch = "mite_lure")
    public static void aThrownPearlDrawsEndermites(GameTestHelper h) {
        Endermite m = h.spawn(EntityType.ENDERMITE, new BlockPos(0, 1, 0));
        ThrownEnderpearl pearl = new ThrownEnderpearl(EntityType.ENDER_PEARL, h.getLevel());
        Vec3 spot = h.absoluteVec(new Vec3(4.5, 1.2, 4.5));
        pearl.moveTo(spot.x, spot.y, spot.z);
        pearl.setNoGravity(true);
        h.getLevel().addFreshEntity(pearl);
        double before = m.distanceToSqr(pearl);
        h.succeedWhen(() -> {
            // Its path leads to the pearl (a random stroll would not), and it closes in.
            var path = m.getNavigation().getPath();
            h.assertTrue(path != null && path.getTarget().closerToCenterThan(pearl.position(), 2.0), "the Endermite's path does not lead to the pearl");
            h.assertTrue(m.distanceToSqr(pearl) < before * 0.4, "the Endermite did not go after the pearl");
            pearl.discard();
            m.discard();
        });
    }

    /** A player-killed Endermite drops an Ender Pearl at the config chance (loot modifier); one that fell drops none (above). */
    @GameTest(template = "empty5")
    public static void playerKilledEndermitesDropAPearlNowAndThen(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Endermite m = h.spawn(EntityType.ENDERMITE, new BlockPos(2, 1, 2));
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(EntityType.ENDERMITE.getDefaultLootTable());
        LootParams byPlayer = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.THIS_ENTITY, m)
                .withParameter(LootContextParams.ORIGIN, m.position()).withParameter(LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().playerAttack(p))
                .withParameter(LootContextParams.ATTACKING_ENTITY, p).withParameter(LootContextParams.LAST_DAMAGE_PLAYER, p).create(LootContextParamSets.ENTITY);
        int kills = 2000, pearls = 0;
        for (long seed = 0; seed < kills; seed++) // fixed seeds: the same count every run
            pearls += table.getRandomItems(byPlayer, seed).stream().filter(s -> s.is(Items.ENDER_PEARL)).mapToInt(s -> s.getCount()).sum();
        double expected = kills * io.github.rowena151.endoverhaul.config.EndOverhaulConfig.mitePearlChance();
        h.assertTrue(Math.abs(pearls - expected) <= Math.max(10, expected * 0.25), pearls + " pearls in " + kills + " kills, expected about " + expected);
        m.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
