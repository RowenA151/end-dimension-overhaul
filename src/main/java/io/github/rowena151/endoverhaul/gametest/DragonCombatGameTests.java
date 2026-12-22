package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DragonCombatConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.EyrieRewards;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Dragons fight fair (audit 2b, ticket A): a bed, dispenser TNT or a dispenser's arrow wakes a sleeping dragon and is
 * blamed on the player beside it, who holds the kill; unowned blasts hit at half strength; health scales with the
 * fighters; an Eyrie dragon's kill pays more than a wild one's.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonCombatGameTests {
    private DragonCombatGameTests() {}

    /** A calm dragon curled up asleep on its perch, with no AI (no flight to wreck the neighbouring tests). */
    private static ClusterDragon asleep(GameTestHelper h, BlockPos rel) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), rel);
        d.setNoAi(true);
        d.setPersistenceRequired();
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)));
        d.neverStirForTests();
        d.restNow();
        return d;
    }

    /** A survival player standing at {@code at} (absolute). */
    private static ServerPlayer playerAt(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.moveTo(at.x, at.y, at.z);
        return p;
    }

    private static void done(GameTestHelper h, Entity d, ServerPlayer... players) {
        d.discard();
        for (ServerPlayer p : players) h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** The bed exploit: a bed going off by a sleeping dragon wakes it, the bomber joins the fight, and the kill is theirs. */
    @GameTest(template = "empty5")
    public static void aBedBlastWakesASleepingDragonAndCountsAsTheBombersKill(GameTestHelper h) {
        ClusterDragon d = asleep(h, new BlockPos(2, 2, 2));
        h.assertTrue(d.isResting() && d.calm(), "the dragon is not asleep and calm to begin with");
        Vec3 bed = d.position();
        ServerPlayer p = playerAt(h, bed.add(1, 0, 0));
        float before = d.getHealth();
        d.hurt(d.head, h.getLevel().damageSources().badRespawnPointExplosion(bed), 10.0F);
        h.assertFalse(d.isResting(), "a bed blast did not wake it");
        h.assertFalse(d.calm(), "a bed blast did not provoke it");
        h.assertTrue(d.fighters().has(p.getUUID()), "the bomber is not in its fight");
        float share = (float) DragonCombatConfig.unownedExplosionShare();
        h.assertTrue(Math.abs(before - d.getHealth() - 10.0F * share) < 0.01F,
                "an unowned blast took " + (before - d.getHealth()) + ", not " + 10.0F * share);
        d.invulnerableTime = 0;
        d.hurt(d.head, h.getLevel().damageSources().badRespawnPointExplosion(bed), 10000.0F);
        h.assertTrue(d.isDeadOrDying(), "the dragon survived a huge blast");
        h.assertTrue(p.getUUID().equals(d.slayer()), "the bomber is not its slayer: " + d.slayer());
        done(h, d, p);
    }

    /** Dispenser TNT and a dispenser's arrow: no owner, still an attack. TNT hurts at the unowned share; the arrow only wakes it. */
    @GameTest(template = "empty5")
    public static void dispenserTntAndArrowsProvokeAndBlameTheNearestPlayer(GameTestHelper h) {
        var level = h.getLevel();
        ClusterDragon d = asleep(h, new BlockPos(2, 2, 2));
        Vec3 at = d.position();
        ServerPlayer p = playerAt(h, at.add(0, 1, 0));
        Arrow arrow = new Arrow(EntityType.ARROW, level);
        arrow.setPos(at);
        float before = d.getHealth();
        d.hurt(level.damageSources().arrow(arrow, null), 6.0F);
        h.assertFalse(d.isResting() || d.calm(), "a dispenser's arrow did not provoke it");
        h.assertTrue(d.fighters().has(p.getUUID()), "the arrow was not blamed on the player beside it");
        h.assertTrue(d.getHealth() == before, "an arrow no player shot hurt it");
        arrow.discard();

        ClusterDragon d2 = asleep(h, new BlockPos(2, 2, 2));
        PrimedTnt tnt = new PrimedTnt(level, at.x, at.y, at.z, null);
        before = d2.getHealth();
        d2.hurt(d2.head, level.damageSources().explosion(tnt, null), 8.0F);
        h.assertFalse(d2.isResting() || d2.calm(), "dispenser TNT did not provoke it");
        h.assertTrue(d2.fighters().has(p.getUUID()), "the TNT was not blamed on the player beside it");
        h.assertTrue(Math.abs(before - d2.getHealth() - 8.0F * (float) DragonCombatConfig.unownedExplosionShare()) < 0.01F,
                "dispenser TNT took " + (before - d2.getHealth()));
        // its own breath or the void are no attack
        ClusterDragon d3 = asleep(h, new BlockPos(2, 2, 2));
        d3.hurt(level.damageSources().indirectMagic(d3, d3), 1.0F);
        d3.hurt(level.damageSources().magic(), 1.0F);
        h.assertTrue(d3.isResting() && d3.calm() && d3.fighters().isEmpty(), "its own breath or plain magic provoked it");
        d2.discard();
        d3.discard();
        done(h, d, p);
    }

    /** Co-op: everyone in the fight frees the End when an Eyrie dragon dies, whoever strikes last; a bystander does not. */
    @GameTest(template = "empty5")
    public static void everyFighterFreesTheEnd(GameTestHelper h) {
        var level = h.getLevel();
        ClusterDragon d = asleep(h, new BlockPos(2, 2, 2));
        Vec3 at = d.position();
        ServerPlayer a = playerAt(h, at), b = playerAt(h, at.add(1, 0, 0)), c = playerAt(h, at.add(0, 0, 1));
        d.hurt(d.head, level.damageSources().playerAttack(a), 1.0F);
        d.invulnerableTime = 0;
        d.hurt(d.head, level.damageSources().playerAttack(b), 1.0F);
        d.setHealth(0);
        d.die(level.damageSources().playerAttack(a));
        var free = level.getServer().getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end/kill_dragon"));
        h.assertTrue(a.getAdvancements().getOrStartProgress(free).isDone(), "the slayer did not free the End");
        h.assertTrue(b.getAdvancements().getOrStartProgress(free).isDone(), "the other fighter did not free the End");
        h.assertFalse(c.getAdvancements().getOrStartProgress(free).isDone(), "a bystander freed the End");
        done(h, d, a, b, c);
    }

    /** Co-op: a second fighter grows its max health by healthPerFighter, keeping its share; a save keeps it; a fight that is over gives it back. */
    @GameTest(template = "empty5")
    public static void healthScalesWithTheFighters(GameTestHelper h) {
        var level = h.getLevel();
        ClusterDragon d = asleep(h, new BlockPos(2, 2, 2));
        float base = d.getMaxHealth();
        Vec3 at = d.position();
        ServerPlayer a = playerAt(h, at), b = playerAt(h, at.add(1, 0, 0));
        d.hurt(d.head, level.damageSources().playerAttack(a), 20.0F);
        h.assertTrue(d.getMaxHealth() == base && d.fightSize() == 1, "one fighter changed its health: " + d.getMaxHealth());
        float share = d.getHealth() / d.getMaxHealth();
        d.invulnerableTime = 0;
        d.hurt(d.head, level.damageSources().playerAttack(b), 0.0F);
        double want = base * (1.0 + DragonCombatConfig.healthPerFighter());
        h.assertTrue(d.fightSize() == 2 && Math.abs(d.getMaxHealth() - want) < 0.01, "two fighters: max " + d.getMaxHealth() + ", want " + want);
        h.assertTrue(Math.abs(d.getHealth() / d.getMaxHealth() - share) < 0.01, "its share of health changed: " + share + " to " + d.getHealth() / d.getMaxHealth());

        var tag = d.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        ClusterDragon back = ModDragon.CLUSTER_DRAGON.get().create(level);
        back.load(tag);
        h.assertTrue(back.fightSize() == 2 && Math.abs(back.getMaxHealth() - want) < 0.01, "a save lost its scaled health: " + back.getMaxHealth());
        h.assertTrue(back.rewardFighters() == 2, "its kill would pay for " + back.rewardFighters() + " fighters");

        for (int i = 0; i < DragonCombatConfig.maxFighters() + 2; i++) {
            ServerPlayer extra = playerAt(h, at.add(0, 0, 1));
            d.hurt(d.head, level.damageSources().playerAttack(extra), 0.0F);
            level.getServer().getPlayerList().remove(extra);
        }
        h.assertTrue(d.fightSize() == DragonCombatConfig.maxFighters(), "fighters past maxFighters counted: " + d.fightSize());

        share = d.getHealth() / d.getMaxHealth();
        d.fighters().clear();
        d.calmNowForTests();
        d.fightOverTick(level);
        h.assertTrue(d.fightSize() == 1 && d.getMaxHealth() == base, "an ended fight kept its scaled health: " + d.getMaxHealth());
        h.assertTrue(Math.abs(d.getHealth() / d.getMaxHealth() - share) < 0.01, "its share of health changed as the fight ended");
        back.discard();
        done(h, d, a, b);
    }

    /** A machine's fake player is no one: its blow is blamed on the real player beside it, who joins the fight and holds the kill. */
    @GameTest(template = "empty5")
    public static void aFakePlayersBlowIsBlamedOnTheRealPlayerNearby(GameTestHelper h) {
        var level = h.getLevel();
        ClusterDragon d = asleep(h, new BlockPos(2, 2, 2));
        ServerPlayer p = playerAt(h, d.position().add(1, 0, 0));
        var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("6c1d5a0e-3f7b-4f7e-9a51-d6c0ffee0b1e"), "[endoverhaul-test-machine]"));
        fake.moveTo(d.getX(), d.getY(), d.getZ());
        d.hurt(d.head, level.damageSources().playerAttack(fake), 5.0F);
        h.assertFalse(d.isResting() || d.calm(), "a machine's blow did not provoke it");
        h.assertFalse(d.fighters().has(fake.getUUID()), "the fake player joined its fight");
        h.assertTrue(d.fighters().has(p.getUUID()), "the machine's blow was not blamed on the player beside it");
        d.invulnerableTime = 0;
        d.hurt(d.head, level.damageSources().playerAttack(fake), 100000.0F);
        h.assertTrue(d.isDeadOrDying(), "the dragon survived a huge blow");
        h.assertTrue(p.getUUID().equals(d.slayer()), "the real player is not its slayer: " + d.slayer());
        done(h, d, p);
    }

    /** The XP a kill leaves: an Eyrie dragon's repeat kill pays more than a wild one, and either pays more with more fighters. */
    @GameTest(template = "empty5")
    public static void anEyrieDragonPaysMoreThanAWildOneAndCoopPaysMore(GameTestHelper h) {
        var level = h.getLevel();
        int eyrie1 = eyrieXp(h, 1), eyrie3 = eyrieXp(h, 3), wild1 = wildXp(h, 1), wild3 = wildXp(h, 3);
        h.assertTrue(eyrie1 == EndOverhaulConfig.repeatKillXp() && wild1 == EndOverhaulConfig.wildXp(),
                "alone: Eyrie " + eyrie1 + " wild " + wild1);
        h.assertTrue(eyrie1 > wild1, "a wild dragon pays " + wild1 + ", an Eyrie dragon " + eyrie1);
        h.assertTrue(eyrie3 > wild3, "three fighters: a wild dragon pays " + wild3 + ", an Eyrie dragon " + eyrie3);
        h.assertTrue(eyrie3 > eyrie1 && wild3 > wild1, "co-op paid no more: Eyrie " + eyrie1 + "/" + eyrie3 + " wild " + wild1 + "/" + wild3);
        h.assertTrue(level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT), "mob loot is off");
        h.succeed();
    }

    private static int eyrieXp(GameTestHelper h, int fighters) {
        EyrieRewards.drop(h.getLevel(), h.absolutePos(new BlockPos(2, 0, 0)), false, 0L, false, fighters);
        return collectXp(h);
    }

    private static int wildXp(GameTestHelper h, int fighters) {
        EyrieRewards.dropWild(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2)), fighters);
        return collectXp(h);
    }

    /** Sums and clears the XP orbs (and the drops) in the test's box. */
    private static int collectXp(GameTestHelper h) {
        AABB box = h.getBounds().inflate(2);
        int xp = 0;
        for (ExperienceOrb orb : h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box)) {
            xp += orb.getValue();
            orb.discard();
        }
        h.getLevel().getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
        return xp;
    }
}
