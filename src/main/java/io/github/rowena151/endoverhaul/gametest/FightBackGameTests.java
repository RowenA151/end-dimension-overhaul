package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Peaceful creatures that strike back (2026-12-23): each warns, answers once, can be dodged, and leaves off. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class FightBackGameTests {
    private FightBackGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 1; x <= 25; x++) for (int z = 1; z <= 25; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static void tank(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 18, 10, 18)) {
            boolean wall = p.getX() == 0 || p.getZ() == 0 || p.getX() == 18 || p.getZ() == 18;
            h.setBlock(p, p.getY() == 1 ? Blocks.END_STONE : wall ? Blocks.GLASS : p.getY() < 10 ? Blocks.WATER : Blocks.AIR);
        }
    }

    /** Somebody who struck it: stays where it is unless thrown. */
    private static Mob you(GameTestHelper h, EntityType<? extends Mob> type, double x, double y, double z) {
        Mob m = put(h, type, x, y, z);
        m.goalSelector.removeAllGoals(g -> true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.setHealth(1000);
        return m;
    }

    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T m = type.create(h.getLevel());
        m.setPersistenceRequired();
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        m.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    /** A school over the middle of the room, and no Wyrm left over from another test in sight of it (they'd scatter). */
    private static List<Skyfish> school(GameTestHelper h, int n) {
        Vec3 at = h.absoluteVec(new Vec3(13.5, 8, 13.5));
        h.getLevel().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 160, 160, 160), e -> e.getType().is(Skyfish.FLEE)).forEach(Entity::discard);
        List<Skyfish> all = Skyfish.place(h.getLevel(), ModSkyfish.SKYLANCE.get(), Skyfish.Species.SKYLANCE, at, n);
        all.forEach(Skyfish::setPersistenceRequired); // other tests' mock players stand far off, and wild ones would be gone at once
        return all;
    }

    private static void strike(LivingEntity who, LivingEntity by) {
        who.hurt(by.damageSources().mobAttack(by), 1);
    }

    private static double lost(Mob m) {
        return 1000 - m.getHealth();
    }

    @GameTest(template = "empty27", batch = "fightback_butt", timeoutTicks = 300)
    public static void aStruckVaulterArchesThenButtsOnceAndRuns(GameTestHelper h) {
        floor(h);
        Vaulter v = put(h, ModVaulters.VAULTER.get(), 13.5, 1, 9.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 1, 13.5);
        Vec3 stood = pig.position();
        int[] warned = {0}, nubs = {0}, hit = {0};
        h.startSequence().thenExecuteAfter(5, () -> strike(v, pig)).thenExecuteFor(150, () -> {
            if (hit[0] == 0) {
                nubs[0] = Math.max(nubs[0], v.litNubs());
                if (v.charge() > 0) warned[0]++; // arching, not in the air
                if (lost(pig) > 0) hit[0] = 1;
            }
            h.assertTrue(lost(pig) <= FightBackConfig.vaulterDamage() + 0.1, "it butted more than once: " + lost(pig));
        }).thenExecute(() -> {
            h.assertTrue(hit[0] == 1, "no butt");
            h.assertTrue(warned[0] >= FightBackConfig.vaulterWindup() - 1, "a warning of only " + warned[0] + " ticks");
            h.assertTrue(nubs[0] == Vaulter.NUBS, "only " + nubs[0] + " nubs lit");
            h.assertTrue(pig.position().distanceTo(stood) > 2, "thrown only " + pig.position().distanceTo(stood));
            h.assertTrue(v.getTarget() == null && !WindUp.of(v), "it holds a grudge");
        }).thenSucceed();
    }

    @GameTest(template = "empty27", batch = "fightback_dodge", timeoutTicks = 200)
    public static void whoStepsAsideLeavesTheVaulterFlat(GameTestHelper h) {
        floor(h);
        Vaulter v = put(h, ModVaulters.VAULTER.get(), 13.5, 1, 9.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 1, 13.5);
        boolean[] stepped = {false};
        int[] wound = {0};
        h.runAfterDelay(5, () -> strike(v, pig));
        h.onEachTick(() -> {
            if (WindUp.of(v)) wound[0]++;
            if (!stepped[0] && wound[0] > FightBackConfig.vaulterWindup() - FightBackConfig.vaulterLock() + 1) {
                stepped[0] = true;
                pig.moveTo(h.absoluteVec(new Vec3(18.5, 1, 13.5)));
            }
            h.assertTrue(lost(pig) == 0, "butted all the same");
            if (v.isWinded()) h.succeed();
        });
    }

    /** On a ledge with two blocks behind it, the pig is still on it afterwards. */
    @GameTest(template = "empty27", batch = "fightback_ledge", timeoutTicks = 200)
    public static void aButtNeverThrowsAnyoneOverAnEdge(GameTestHelper h) {
        for (int x = 11; x <= 16; x++) for (int z = 5; z <= 15; z++) h.setBlock(new BlockPos(x, 8, z), Blocks.STONE);
        Vaulter v = put(h, ModVaulters.VAULTER.get(), 13.5, 9, 8.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 9, 13.5);
        h.runAfterDelay(5, () -> strike(v, pig));
        h.runAfterDelay(120, () -> {
            h.assertTrue(lost(pig) > 0, "no butt");
            h.assertTrue(pig.getY() >= h.absoluteVec(new Vec3(0, 9, 0)).y - 0.1, "it was thrown over the edge");
            h.succeed();
        });
    }

    /** Whom nobody answers, and who answers nobody. */
    @GameTest(template = "empty27", batch = "fightback_may", timeoutTicks = 40)
    public static void onlyWildOnesAnswerAndNeverACreativePlayer(GameTestHelper h) {
        floor(h);
        Vaulter wild = put(h, ModVaulters.VAULTER.get(), 5.5, 1, 9.5), tame = put(h, ModVaulters.VAULTER.get(), 10.5, 1, 9.5), led = put(h, ModVaulters.VAULTER.get(), 15.5, 1, 9.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 1, 13.5);
        tame.setTame(true, false);
        led.setLeashedTo(pig, true);
        h.assertTrue(FightBack.may(wild, pig), "a wild one doesn't");
        h.assertFalse(FightBack.may(tame, pig), "a tame one does");
        h.assertFalse(FightBack.may(led, pig), "one on a lead does");
        h.assertFalse(FightBack.may(wild, h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE)), "it goes for a creative player");
        h.succeed();
    }

    /** One somebody named never does; a calf's cry brings the grown one. */
    @GameTest(template = "empty27", batch = "fightback_mercy", timeoutTicks = 200)
    public static void keptVaultersNeverStrikeBackButTheirElderComesToACalf(GameTestHelper h) {
        floor(h);
        Vaulter named = put(h, ModVaulters.VAULTER.get(), 4.5, 1, 9.5), calf = put(h, ModVaulters.VAULTER.get(), 19.5, 1, 9.5), old = put(h, ModVaulters.VAULTER.get(), 21.5, 1, 9.5);
        named.setCustomName(Component.literal("Loop"));
        calf.setBaby(true);
        Mob one = you(h, EntityType.PIG, 4.5, 1, 13.5), two = you(h, EntityType.PIG, 20.5, 1, 14.5);
        h.runAfterDelay(5, () -> {
            strike(named, one);
            strike(calf, two);
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(lost(one) == 0, "a named one struck back");
            h.assertTrue(lost(two) > 0, "nobody came to the calf");
            h.assertFalse(old.isDeadOrDying(), "gone");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "fightback_lances", timeoutTicks = 900)
    public static void aSchoolOfSkylancesChargesOneByOneThenScatters(GameTestHelper h) {
        floor(h);
        Mob cow = you(h, EntityType.COW, 13.5, 1, 13.5);
        List<Skyfish> all = school(h, 5);
        int[] warned = {1000}, blows = {0}, quiet = {0};
        int[] wound = new int[all.size()]; // two can be at it at once, their blows a little apart
        float[] was = {1000};
        boolean[] fled = {false};
        h.runAfterDelay(5, () -> strike(all.get(0), cow));
        h.onEachTick(() -> {
            boolean up = all.stream().anyMatch(Skyfish::windingUp);
            if (cow.getHealth() < was[0]) {
                blows[0]++;
                h.assertTrue(was[0] - cow.getHealth() <= FightBackConfig.skylanceDamage() + 0.1, "one lance did " + (was[0] - cow.getHealth()));
                was[0] = cow.getHealth();
            }
            for (int i = 0; i < wound.length; i++) {
                if (all.get(i).poised()) wound[i]++;
                else if (wound[i] > 0) {
                    warned[0] = Math.min(warned[0], wound[i]);
                    wound[i] = 0;
                }
            }
            fled[0] |= blows[0] > 0 && all.stream().allMatch(Skyfish::darting);
            quiet[0] = up || all.stream().anyMatch(Skyfish::stuck) ? 0 : quiet[0] + 1;
            if (blows[0] == 0 || quiet[0] < 200) return;
            h.assertTrue(blows[0] > 1 && blows[0] <= all.size(), blows[0] + " blows from " + all.size());
            h.assertTrue(warned[0] >= FightBackConfig.skylancePoise() - 1, "a lance after only " + warned[0] + " ticks");
            h.assertTrue(fled[0], "they never scattered");
            all.forEach(Skyfish::discard);
            h.succeed();
        });
    }

    /** Two are too few: they only scatter. */
    @GameTest(template = "empty27", batch = "fightback_few", timeoutTicks = 200)
    public static void twoSkylancesOnlyFlee(GameTestHelper h) {
        floor(h);
        Mob cow = you(h, EntityType.COW, 13.5, 1, 13.5);
        List<Skyfish> all = school(h, 2);
        h.runAfterDelay(5, () -> strike(all.get(0), cow));
        h.onEachTick(() -> h.assertTrue(all.stream().noneMatch(Skyfish::windingUp), "it took aim"));
        h.runAfterDelay(120, () -> {
            all.forEach(Skyfish::discard);
            h.succeed();
        });
    }

    /** A lance that misses goes into the wall or the ground behind, and is stuck there a while. */
    @GameTest(template = "empty27", batch = "fightback_stuck", timeoutTicks = 900)
    public static void aLanceThatMissesIsStuckByItsBill(GameTestHelper h) {
        floor(h);
        Mob cow = you(h, EntityType.COW, 13.5, 1, 13.5);
        for (int x = 9; x <= 18; x++) for (int z = 9; z <= 18; z++) if (x == 9 || x == 18 || z == 9 || z == 18) for (int y = 1; y <= 2; y++) h.setBlock(new BlockPos(x, y, z), Blocks.END_STONE);
        List<Skyfish> all = school(h, 8);
        boolean[] side = {false};
        int[] up = new int[all.size()];
        h.runAfterDelay(5, () -> strike(all.get(0), cow));
        h.onEachTick(() -> {
            boolean comes = false;
            for (int i = 0; i < up.length; i++) {
                up[i] = all.get(i).poised() ? up[i] + 1 : 0;
                comes |= up[i] == FightBackConfig.skylancePoise() - 1; // it has stopped turning
            }
            if (comes) {
                side[0] = !side[0];
                cow.moveTo(h.absoluteVec(new Vec3(side[0] ? 11 : 16, 1, side[0] ? 16 : 11)));
            }
            if (all.stream().noneMatch(Skyfish::stuck)) return;
            all.forEach(Skyfish::discard);
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "fightback_reed", timeoutTicks = 300)
    public static void aStruckReedlanceCoilsAndBitesOnce(GameTestHelper h) {
        tank(h);
        answers(h, put(h, ModWaterKin.REEDLANCE.get(), 9, 5, 9), FightBackConfig.reedlanceCoil(), FightBackConfig.reedlanceDamage(), false);
    }

    /** The rock behind them is no shelter: it used to turn aside for it in mid-strike. */
    @GameTest(template = "empty27", batch = "fightback_reed_shore", timeoutTicks = 300)
    public static void aReedlanceBitesWhoeverStandsByTheShore(GameTestHelper h) {
        tank(h);
        WaterKin reed = put(h, ModWaterKin.REEDLANCE.get(), 9, 5, 13);
        Mob you = you(h, EntityType.SQUID, 9, 5, 16.4);
        you.setNoGravity(true);
        Vec3 stood = you.position();
        h.runAfterDelay(5, () -> strike(reed, you));
        h.onEachTick(() -> {
            if (lost(you) == 0) {
                you.setDeltaMovement(Vec3.ZERO);
                you.moveTo(stood);
            }
            h.assertTrue(h.getTick() < 5 || reed.isInWater(), "it left the water at " + h.relativeVec(reed.position()) + ", tick " + h.getTick());
        });
        h.succeedWhen(() -> h.assertTrue(lost(you) > 0, "it never bit them"));
    }

    @GameTest(template = "empty27", batch = "fightback_ray", timeoutTicks = 300)
    public static void aStruckTiderayRaisesItsTailAndStingsOnce(GameTestHelper h) {
        tank(h);
        answers(h, put(h, ModWaterKin.TIDERAY.get(), 9, 5, 9), FightBackConfig.tiderayWindup() - 1, FightBackConfig.tiderayDamage(), true);
    }

    private static void answers(GameTestHelper h, WaterKin k, int warning, double damage, boolean poisons) {
        Mob you = you(h, EntityType.SQUID, 9, 5, 11.2);
        you.setNoGravity(true);
        int[] warned = {0}, before = {0};
        boolean[] poisoned = {false};
        h.startSequence().thenExecuteAfter(5, () -> {
            you.moveTo(k.position().add(0, 0, 2));
            strike(k, you);
        }).thenExecuteFor(150, () -> {
            you.setDeltaMovement(Vec3.ZERO);
            if (lost(you) == 0 && k.windingUp()) warned[0]++;
            if (lost(you) > 0 && before[0]++ == 0) h.assertTrue(Math.abs(lost(you) - damage) < 0.1, "it did " + lost(you));
            poisoned[0] |= you.hasEffect(MobEffects.POISON);
            h.assertTrue(k.isInWater(), "it left the water");
        }).thenExecute(() -> {
            h.assertTrue(lost(you) > 0, "it never struck back (warned " + warned[0] + ")");
            h.assertTrue(warned[0] >= warning, "a warning of only " + warned[0] + " ticks");
            h.assertTrue(poisoned[0] == poisons, "poison: " + poisoned[0]);
            h.assertTrue(lost(you) <= damage + (poisons ? 5 : 0.1), "it struck more than once: " + lost(you));
            h.assertFalse(k.windingUp(), "it is still at it");
        }).thenSucceed();
    }

    /** A wild Elder Wyrm, flying if a Heart's breath is there. */
    private static ElderWyrm elder(GameTestHelper h, double x, double y, double z) {
        ElderWyrm w = put(h, ModElderWyrms.ELDER_WYRM.get(), x, y, z);
        w.refreshAirworthy();
        return w;
    }

    @GameTest(template = "empty27", batch = "fightback_elder", timeoutTicks = 500)
    public static void aStruckElderWyrmBreathesInAndBlowsYouAwayOnce(GameTestHelper h) {
        floor(h);
        BlockPos heart = h.absolutePos(new BlockPos(13, 0, 13));
        String dim = h.getLevel().dimension().location().toString();
        var hearts = HeartRegistry.get(h.getLevel().getServer());
        hearts.add(dim, heart);
        ElderWyrm w = elder(h, 13.5, 4, 5.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 1, 13.5);
        Vec3 stood = pig.position();
        int[] warned = {0};
        double[] thrown = {0};
        var shot = new net.minecraft.world.entity.projectile.Projectile[1];
        Vec3[] aimed = {null};
        boolean[] back = {false};
        h.startSequence().thenExecuteAfter(12, () -> {
            h.assertTrue(w.flying(), "it isn't flying");
            var guard = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get().create(h.getLevel());
            h.assertTrue(io.github.rowena151.endoverhaul.fray.Frays.kin(w, guard), "its breath would strike the Wyrms that stand by it");
            strike(w, pig);
        }).thenExecuteFor(400, () -> {
            if (lost(pig) == 0 && w.windingUp()) warned[0]++;
            if (lost(pig) > 0 && shot[0] == null) { // shot into its breath: it comes back
                Vec3 from = pig.position().add(0, 0.6, 0), to = w.getEyePosition().subtract(from).normalize();
                shot[0] = EntityType.ARROW.create(h.getLevel());
                shot[0].setPos(from);
                shot[0].setDeltaMovement(to.scale(0.4));
                aimed[0] = to;
                h.getLevel().addFreshEntity(shot[0]);
            } else if (shot[0] != null && shot[0].getDeltaMovement().dot(aimed[0]) < -0.2) back[0] = true;
            thrown[0] = Math.max(thrown[0], pig.position().distanceTo(stood));
            h.assertTrue(lost(pig) <= FightBackConfig.elderDamage() + 0.1, "it did " + lost(pig));
        }).thenExecute(() -> {
            hearts.remove(dim, heart);
            h.assertTrue(lost(pig) > 0, "it never blew (warned " + warned[0] + ")");
            h.assertTrue(warned[0] >= 34, "a warning of only " + warned[0] + " ticks");
            h.assertTrue(thrown[0] > 3, "blown only " + thrown[0]);
            h.assertFalse(w.windingUp(), "it is still at it");
            h.assertTrue(back[0], "an arrow flew through its breath");
            w.discard();
        }).thenSucceed();
    }

    /** A pool of tears 23 wide over the room's floor, and a stone edge at its south end. */
    private static void tears(GameTestHelper h) {
        MobLifeGameTests.dismiss(h);
        for (int x = 1; x <= 25; x++) for (int z = 1; z <= 25; z++) {
            boolean rim = x == 1 || x == 25 || z == 1 || z >= 21;
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 2; y++) h.setBlock(new BlockPos(x, y, z), rim ? Blocks.STONE : ModFluids.VOID_TEARS_BLOCK.get());
        }
    }

    private static VoidDrifter drifter(GameTestHelper h, boolean large, double x, double z) {
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()); // not persistent, which would make it somebody's
        Vec3 at = h.absoluteVec(new Vec3(x, 1.6, z));
        d.moveTo(at.x, at.y, at.z, 0, 0);
        d.getRandom().setSeed(20261223L); // left to chance, it now and then leaps just before the blow, and one in the air stands up to nobody
        h.getLevel().addFreshEntity(d);
        d.setLarge(large);
        return d;
    }

    @GameTest(template = "empty27", batch = "fightback_pod", timeoutTicks = 400)
    public static void aLargeDrifterStandsUpForItsPodAndTheRestMakeOff(GameTestHelper h) {
        tears(h);
        VoidDrifter big = drifter(h, true, 13.5, 8.5), small = drifter(h, false, 13.5, 14.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 3, 21.8);
        int[] warned = {0}, stood = {0};
        h.startSequence().thenExecuteAfter(10, () -> {
            strike(small, pig);
            h.assertTrue(small.pod().bolting(), "the struck one stays");
            h.assertTrue(big.pod().guard().busy() && !big.pod().bolting(), "the large one doesn't stand up to it");
        }).thenExecuteFor(230, () -> {
            if (lost(pig) == 0 && big.windingUp()) warned[0]++;
            h.assertTrue(lost(pig) <= FightBackConfig.drifterDamage() + 0.1, "it did " + lost(pig));
        }).thenExecute(() -> {
            h.assertTrue(lost(pig) > 0, "it never slammed (warned " + warned[0] + ", " + big.distanceTo(pig) + " off)");
            h.assertTrue(warned[0] >= 21, "a warning of only " + warned[0] + " ticks");
            h.assertFalse(big.windingUp() || big.pod().guard().busy(), "it is still at it");
            big.discard();
            small.discard();
        }).thenSucceed();
    }

    /** No blow throws anybody into open tears: the shove counts them as no ground. */
    @GameTest(template = "empty27", batch = "fightback_tears", timeoutTicks = 40)
    public static void aShoveStopsShortOfOpenTears(GameTestHelper h) {
        tears(h);
        Vec3 on = h.absoluteVec(new Vec3(13.5, 3, 23.5));
        double room = io.github.rowena151.endoverhaul.entity.GrazerPack.footing(h.getLevel(), on, new Vec3(0, 0, -1), 12);
        h.assertTrue(room > 1 && room <= 3, "it counts " + room + " blocks of ground, there are 2.5");
        h.succeed();
    }

    /** One somebody rode or fed is theirs: it never stands up to them. Mounted in the middle of it, it leaves off for good. */
    @GameTest(template = "empty27", batch = "fightback_mine", timeoutTicks = 60)
    public static void aKeptDrifterStandsUpToNobody(GameTestHelper h) {
        tears(h);
        VoidDrifter big = drifter(h, true, 13.5, 8.5), small = drifter(h, false, 13.5, 14.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 3, 21.8);
        h.runAfterDelay(10, () -> {
            strike(small, pig);
            h.assertTrue(big.pod().guard().busy(), "a wild one doesn't");
            big.pod().guard().cancel();
            h.assertFalse(big.pod().guard().busy() || big.windingUp(), "it is still at it");
            big.setPersistenceRequired();
            big.tickCount += 1000; // rested
            small.invulnerableTime = 0;
            strike(small, pig);
            h.assertFalse(big.pod().guard().busy(), "one somebody kept does");
            big.discard();
            small.discard();
            h.succeed();
        });
    }

    /** Alone, a Drifter only flees. */
    @GameTest(template = "empty27", batch = "fightback_lone", timeoutTicks = 60)
    public static void aLoneDrifterOnlyFlees(GameTestHelper h) {
        tears(h);
        VoidDrifter one = drifter(h, true, 13.5, 13.5);
        Mob pig = you(h, EntityType.PIG, 13.5, 3, 21.8);
        h.runAfterDelay(10, () -> {
            strike(one, pig);
            h.assertTrue(one.pod().bolting() && !one.pod().guard().busy(), "it stood its ground alone");
            one.discard();
            h.succeed();
        });
    }
}
