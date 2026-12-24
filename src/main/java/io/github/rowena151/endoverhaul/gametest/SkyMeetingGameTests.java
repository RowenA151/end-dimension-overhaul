package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylife.BroodWatch;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.SkyFlyers;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Sky creatures of different kinds meet (docs/22): each act once, in the open air over its test. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SkyMeetingGameTests {
    private static <T extends Mob> T add(GameTestHelper h, T m, Vec3 at) {
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.setPersistenceRequired();
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static SkyDragon dragon(GameTestHelper h, Vec3 at) {
        SkyDragon d = add(h, ModSkyLife.SKY_DRAGON.get().create(h.getLevel()), at);
        d.keepTo(BlockPos.containing(at.subtract(0, 40, 0)), 0); // it keeps over what it circles
        d.soar();
        return d;
    }

    private static void clear(List<? extends Entity> all) {
        List.copyOf(all).forEach(Entity::discard);
    }

    private static Vec3 middle(List<? extends Entity> all) {
        return all.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / all.size());
    }

    @GameTest(template = "empty5", batch = "skymeet_shelter", timeoutTicks = 1200)
    public static void moonfishHideUnderAGiantFromADragon(GameTestHelper h) {
        TestChunks.force(h, 128);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 50, 2.5));
        Puffwisp giant = add(h, ModPuffwisps.PUFFWISP.get().create(h.getLevel()), at.add(22, 0, 0));
        giant.makeGiant(7);
        List<Skyfish> school = Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.MOONFISH), Skyfish.Species.MOONFISH, at, 8);
        school.forEach(Mob::setPersistenceRequired);
        List<Entity> all = new ArrayList<>(school);
        all.add(giant);
        h.runAfterDelay(20, () -> {
            SkyDragon w = dragon(h, middle(school).add(-15, 0, 0));
            w.setNoAi(true);
            all.add(w);
            h.runAfterDelay(40, w::discard);
        });
        h.runAfterDelay(140, () -> {
            long in = school.stream().filter(Skyfish::sheltered).count();
            h.assertTrue(in == school.size(), "only " + in + " of " + school.size() + " are among its tendrils");
            // wild again, so a dragon would take them; it has only the one try
            SkyDragon d = dragon(h, giant.position().add(-50, 14, 0));
            all.add(d);
            var kept = school.getFirst();
            h.assertTrue(kept.shelter() == giant, "hidden under another giant");
        });
        h.runAfterDelay(700, () -> {
            h.assertTrue(school.stream().allMatch(Entity::isAlive), "a fish under the giant was taken");
            all.stream().filter(e -> e instanceof SkyDragon).forEach(Entity::discard);
        });
        h.runAfterDelay(1100, () -> {
            h.assertTrue(school.stream().allMatch(f -> f.shelter() == null), "they never came out again: " + school.getFirst().hideForTests());
            double off = school.stream().mapToDouble(Skyfish::astray).average().orElse(99);
            h.assertTrue(off < 4, "they have not formed up again: " + off + " blocks from their places");
            clear(all);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_catch", timeoutTicks = 700)
    public static void aDragonPullsOutBeforeAGiantsTendrils(GameTestHelper h) {
        TestChunks.force(h, 128);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 50, 2.5));
        List.copyOf(h.getLevel().players()).forEach(Entity::discard); // or the wild fish are gone, too far from them
        Puffwisp giant = add(h, ModPuffwisps.PUFFWISP.get().create(h.getLevel()), at.add(8, 0, 0));
        giant.makeGiant(7);
        List<Skyfish> school = Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.MOONFISH), Skyfish.Species.MOONFISH, at, 6);
        SkyDragon w = dragon(h, at.add(-15, 0, 0)); // it sends them there first
        w.setNoAi(true);
        SkyDragon[] dragon = {null};
        boolean[] went = {false};
        h.runAfterDelay(80, () -> {
            w.discard();
            dragon[0] = dragon(h, at.add(-45, 12, 0));
        });
        for (int t = 85; t <= 400; t += 5)
            h.runAfterDelay(t, () -> {
                if (!went[0]) went[0] = dragon[0].goFeed(h.getLevel());
            });
        h.runAfterDelay(500, () -> {
            SkyDragon d = dragon[0];
            h.assertTrue(went[0], "it never went after them");
            h.assertTrue(d.missesForTests() > 0, "its jaws never shut on nothing: " + d.mode());
            h.assertTrue(school.stream().allMatch(Entity::isAlive) && !d.isVehicle(), "it took one from under the giant");
            clear(school);
            giant.discard();
            d.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_bow", timeoutTicks = 900)
    public static void skyraysPlayBeforeALithsBow(GameTestHelper h) {
        TestChunks.force(h, 128);
        Vec3 a = h.absoluteVec(new Vec3(-40, 50, 2.5)), b = h.absoluteVec(new Vec3(60, 50, 2.5));
        long now = h.getLevel().getGameTime();
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(a, b, LithVariant.BARE, (float) EndOverhaulConfig.lithHealth(), now - Lith.GROW_TICKS);
        lane.held = now - io.github.rowena151.endoverhaul.lith.LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.15, true);
        Lith lith = LithManager.spawn(h.getLevel(), lane, now, false);
        List<Skyfish> school = Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, lith.position().add(10, 8, 24), 10); // wild: a kept school stays in its patch
        List.copyOf(h.getLevel().players()).forEach(Entity::discard); // mock players other tests left far off, for whom they would be gone
        double[] seen = {0, 0};
        int[] looks = {0};
        for (int t = 200; t < 400; t += 10)
            h.runAfterDelay(t, () -> {
                Vec3 off = middle(school).subtract(lith.position());
                looks[0]++;
                if (off.x > 4 && off.x < 30 && Math.abs(off.z) < 16 && Math.abs(off.y) < 10) seen[0]++;
                seen[1] = Math.max(seen[1], Math.abs(off.z));
            });
        h.runAfterDelay(420, () -> {
            String how = "before its bow at " + (int) seen[0] + " of " + looks[0] + " looks, " + seen[1] + " to its side at most, now " + middle(school).subtract(lith.position()) + ", moved " + lith.position().subtract(a);
            EndOverhaul.LOGGER.info("SKYMEET bow: {}", how);
            clear(school);
            lith.discard();
            LithLanes.get(h.getLevel()).removeLane(lane.id);
            h.assertTrue(seen[0] > looks[0] * 0.8 && seen[1] > 3, how);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_mob", timeoutTicks = 900)
    public static void wyrmsDriveAVeilwingOff(GameTestHelper h) {
        TestChunks.force(h, 128);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 60, 2.5));
        SkyDragon d = dragon(h, at);
        List<Wyrm> wyrms = new ArrayList<>();
        for (int i = 0; i < 3; i++) wyrms.add(add(h, ModWyrms.WYRM.get().create(h.getLevel()), at.add(15 + i * 4, -6, i * 6)));
        BlockPos was = d.island();
        h.runAfterDelay(5, () -> wyrms.forEach(w -> h.assertTrue(BroodWatch.set(w, d), "a Wyrm minds no brood")));
        int[] ticks = {0};
        h.onEachTick(() -> {
            // one that gave up or was called away comes back at it, as by a brood rock
            if (ticks[0]++ % 40 == 39 && d.canBeMobbed()) wyrms.stream().filter(w -> !BroodWatch.at(w, d)).forEach(w -> BroodWatch.set(w, d));
        });
        h.succeedWhen(() -> {
            h.assertTrue(ticks[0] > 10 && !d.canBeMobbed() && d.island().distSqr(was) > 60 * 60, "not driven off after " + ticks[0] + " ticks: " + d.mobbedBy() + " at it, " + wyrms.stream().map(w -> (int) w.distanceTo(d)).toList() + " off");
            h.assertTrue(d.getHealth() == d.getMaxHealth() && wyrms.stream().allMatch(w -> w.getHealth() == w.getMaxHealth()), "somebody was hurt");
            h.assertTrue(d.mobbedBy() == 0, "they are still at it");
            EndOverhaul.LOGGER.info("SKYMEET mob: driven off after {} ticks", ticks[0]);
            clear(wyrms);
            d.discard();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_eyes", timeoutTicks = 200)
    public static void aFlockOfOnlookersFollowsADragonWithItsEyes(GameTestHelper h) {
        TestChunks.force(h, 128);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 60, 2.5));
        List<Onlooker> flock = SkyFlyers.flock(h.getLevel(), at, 4);
        flock.forEach(Mob::setPersistenceRequired);
        SkyDragon d = dragon(h, at.add(30, 5, 0));
        h.succeedWhen(() -> {
            h.assertTrue(!flock.isEmpty() && flock.stream().allMatch(o -> o.lookTarget() == d && o.state() == Onlooker.WATCH), "their eyes are elsewhere");
            clear(flock);
            d.discard();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_train")
    public static void aWyrmFallsInBesideAnElder(GameTestHelper h) {
        TestChunks.force(h, 96);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 50, 2.5));
        var elder = add(h, io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get().create(h.getLevel()), at);
        elder.setNoAi(true);
        Wyrm near = add(h, ModWyrms.WYRM.get().create(h.getLevel()), at.add(15, 0, 0)), far = add(h, ModWyrms.WYRM.get().create(h.getLevel()), at.add(35, 0, 0));
        near.setNoAi(true);
        far.setNoAi(true);
        h.runAfterDelay(20, () -> {
            Vec3 n = near.besideElder(h.getLevel(), 20), f = far.besideElder(h.getLevel(), 20);
            h.assertTrue(n != null && n.distanceTo(elder.position()) < 10 && n.x > elder.getX(), "not at its side: " + n);
            h.assertTrue(f != null && f.distanceTo(far.position()) < 20.1 && f.distanceTo(elder.position()) < 20, "not on its way there: " + f);
            elder.discard();
            h.assertTrue(near.besideElder(h.getLevel(), 20) == null, "beside nobody");
            near.discard();
            far.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_kin")
    public static void struckWyrmsAreHelpedByTheirKin(GameTestHelper h) {
        List.copyOf(h.getLevel().players()).forEach(net.minecraft.world.entity.Entity::discard); // one left by another test, far off, would have wild Wyrms despawn
        TestChunks.force(h, 96);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 50, 2.5));
        List<Wyrm> wyrms = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Wyrm w = ModWyrms.WYRM.get().create(h.getLevel());
            w.moveTo(at.x + i * 5, at.y, at.z, 0, 0);
            w.setNoGravity(true);
            h.getLevel().addFreshEntity(w);
            wyrms.add(w);
        }
        Wyrm tended = wyrms.get(1);
        tended.setTended(BlockPos.containing(at));
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        p.moveTo(at.x, at.y - 10, at.z);
        h.runAfterDelay(5, () -> {
            wyrms.getFirst().provoke(p);
            int came = io.github.rowena151.endoverhaul.skylife.Skein.answer(h.getLevel(), wyrms.getFirst(), p);
            int most = io.github.rowena151.endoverhaul.config.SkyLifeConfig.wyrmKin();
            h.assertTrue(came == most - 1, came + " came to help");
            h.assertFalse(tended.isAfter(p), "a tended Wyrm turned on a player");
            h.assertTrue(io.github.rowena151.endoverhaul.skylife.Skein.answer(h.getLevel(), wyrms.getFirst(), p) == 0, "more came at the next blow");
            h.assertTrue(wyrms.stream().filter(w -> w.isAfter(p)).count() == most, "not " + most + " are after them");
            Wyrm apart = add(h, ModWyrms.WYRM.get().create(h.getLevel()), at.add(0, 0, 70)), by = add(h, ModWyrms.WYRM.get().create(h.getLevel()), at.add(5, 0, 70));
            wyrms.addAll(List.of(apart, by));
            io.github.rowena151.endoverhaul.skylife.Skein.answer(h.getLevel(), apart, p);
            h.assertFalse(by.isAfter(p), "one far from the others was struck, and more than " + most + " came");
            h.assertFalse(io.github.rowena151.endoverhaul.skylife.Skein.shunned(h.getLevel(), p), "shunned with none killed");
            io.github.rowena151.endoverhaul.skylife.Skein.slain(h.getLevel(), wyrms.getFirst(), p);
            h.assertTrue(io.github.rowena151.endoverhaul.skylife.Skein.shunned(h.getLevel(), p), "more would come at once after a kill");
            clear(wyrms);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "skymeet_slip", timeoutTicks = 400)
    public static void aHuntingVeilwingRollsAwayFromAnArrow(GameTestHelper h) {
        TestChunks.force(h, 128);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 50, 2.5));
        SkyDragon d = dragon(h, at);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        p.moveTo(at.x, at.y - 14, at.z);
        d.hunt(p);
        float[] health = {d.getHealth()};
        long[] shot = {-100}, rolled = {0};
        h.onEachTick(() -> {
            if (rolled[0] > 0) return;
            if (d.slipsForTests() > 0) rolled[0] = h.getTick();
            // now and then, for it takes whatever comes while it draws breath
            else if (h.getTick() > 10 && h.getTick() - shot[0] > 25 && d.distanceTo(p) > 20) {
                shot[0] = h.getTick();
                health[0] = d.getHealth();
                var arrow = new net.minecraft.world.entity.projectile.Arrow(net.minecraft.world.entity.EntityType.ARROW, h.getLevel());
                Vec3 mid = d.getBoundingBox().getCenter(), from = p.getEyePosition(), to = mid.add(d.getDeltaMovement().scale(from.distanceTo(mid) / 3)).subtract(from);
                arrow.setOwner(p);
                arrow.setNoGravity(true);
                arrow.setPos(from);
                arrow.setDeltaMovement(to.normalize().scale(3));
                h.getLevel().addFreshEntity(arrow);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(rolled[0] > 0, "it flew on under every arrow: mode " + d.mode() + ", " + d.distanceTo(p) + " off");
            h.assertTrue(h.getTick() - rolled[0] > 20, "wait for the arrow to go by");
            h.assertTrue(d.getHealth() >= health[0], "it rolled, and the arrow struck it all the same");
            d.discard();
        });
    }
}
