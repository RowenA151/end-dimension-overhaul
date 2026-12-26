package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.MigrationConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithPath;
import io.github.rowena151.endoverhaul.lith.LithRoute;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.migration.MigrationMap;
import io.github.rowena151.endoverhaul.migration.MigrationRoute;
import io.github.rowena151.endoverhaul.migration.Migrations;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkyFlyers;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.skylife.Slipstream;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The life of the sky's open air (docs/22): skyfish schools, Onlooker flocks, Puffwisp drifts and giants, wandering Liths. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SkyFlyersGameTests {
    /** Keeps the sky three chunks round the test ticking while it runs (a school swims well past its template), then calls {@code then}. */
    private static void inOpenSky(GameTestHelper h, Runnable then) {
        // Test ticks run far faster than chunks generate: make them here and now, then wait the few ticks they take to wake.
        var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(net.minecraft.core.BlockPos.ZERO));
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) h.getLevel().getChunk(c.x + x, c.z + z);
        hold(h, true);
        whenTicking(h, then, 0);
    }

    private static void whenTicking(GameTestHelper h, Runnable then, int tries) {
        var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(net.minecraft.core.BlockPos.ZERO));
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++)
                if (!h.getLevel().isPositionEntityTicking(new net.minecraft.world.level.ChunkPos(c.x + x, c.z + z).getMiddleBlockPosition(0))) {
                    h.assertTrue(tries < 100, "the sky round the test never loaded");
                    h.runAfterDelay(1, () -> whenTicking(h, then, tries + 1));
                    return;
                }
        then.run();
    }

    /** Runs {@code each} every {@code step} ticks, {@code times} times, then {@code end}. One at a time: many at once, added from a running step, break the test's own list of them. */
    private static void every(GameTestHelper h, int step, int times, Runnable each, Runnable end) {
        h.runAfterDelay(step, () -> {
            each.run();
            if (times > 1) every(h, step, times - 1, each, end);
            else end.run();
        });
    }

    /** Keeps the land round the test loaded, or lets it go: a test's neighbour in the same batch would freeze with it, so each has a batch of its own. */
    private static void hold(GameTestHelper h, boolean on) {
        var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(net.minecraft.core.BlockPos.ZERO));
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) h.getLevel().setChunkForced(c.x + x, c.z + z, on);
    }

    private static void done(GameTestHelper h) {
        hold(h, false);
        h.succeed();
    }

    /** Kept though another test's player stands far off, which would despawn them. */
    private static <T extends net.minecraft.world.entity.Mob> List<T> keep(List<T> all) {
        all.forEach(net.minecraft.world.entity.Mob::setPersistenceRequired);
        return all;
    }

    private static Vec3 middle(List<? extends Entity> all) {
        Vec3 c = Vec3.ZERO;
        for (Entity e : all) c = c.add(e.position());
        return c.scale(1.0 / all.size());
    }

    private static double farthest(List<? extends Entity> all, Vec3 from) {
        return all.stream().mapToDouble(e -> e.position().distanceTo(from)).max().orElse(0);
    }

    private static double nearest(List<? extends Entity> all, Vec3 from) {
        return all.stream().mapToDouble(e -> e.position().distanceTo(from)).min().orElse(0);
    }

    @GameTest(template = "empty5")
    public static void everySkyBiomeHasItsFlyers(GameTestHelper h) {
        for (String id : List.of("skyray", "moonfish", "onlooker_flock", "puffwisp_drift", "knucklebone")) {
            SkySpawner.Kind k = SkySpawner.byId(id);
            h.assertTrue(k != null, id + " is not registered with the sky's spawner");
            int in = 0;
            for (SkyLayout.Biome b : SkyLayout.Biome.values()) if (k.cap(b) > 0) in++;
            h.assertTrue(in >= 2, id + " lives in only " + in + " sky biomes");
        }
        h.succeed();
    }

    private static void keepsTogether(GameTestHelper h, Skyfish.Species species) {
        inOpenSky(h, () -> {
            Vec3 at = h.absoluteVec(new Vec3(2.5, 40, 2.5));
            List<Skyfish> school = keep(Skyfish.place(h.getLevel(), Skyfish.type(species), species, at, 12));
            h.assertTrue(school.size() == 12, "only " + school.size() + " of 12 were placed");
            double[] gone = {0};
            Vec3[] was = {middle(school)};
            every(h, 20, 10, () -> {
                Vec3 now = middle(school);
                gone[0] += now.distanceTo(was[0]);
                was[0] = now;
            }, () -> {
                h.assertTrue(school.stream().allMatch(Entity::isAlive), "a fish died on its own");
                Vec3 c = middle(school);
                // By their places, not by how far apart: a wedge of twelve is 20 blocks wide when every ray is where it belongs.
                h.assertTrue(strayed(school) < TOGETHER, "the school strung out: " + strayed(school) + " blocks from their places");
                // And none lost: a wedge in place reaches 13.7 at most.
                h.assertTrue(farthest(school, c) < 18, "a fish is " + farthest(school, c) + " blocks from the school's middle");
                h.assertTrue(gone[0] > species.speed() * 200 * 0.35, "the school swam only " + gone[0] + " blocks in ten seconds");
                h.assertTrue(school.get(0).home().out(c) < 1.4, "it left its patch");
                school.forEach(Entity::discard);
                done(h);
            });
        });
    }

    @GameTest(template = "empty5", batch = "skyray", timeoutTicks = 400)
    public static void skyraysSchoolInTheirPatch(GameTestHelper h) {
        keepsTogether(h, Skyfish.Species.SKYRAY);
    }

    /** As in the design book's film: one wedge, every ray in its place, and back in it after a loss. */
    @GameTest(template = "empty5", batch = "skypack", timeoutTicks = 500)
    public static void skyraysPackUpInOneWedge(GameTestHelper h) {
        inOpenSky(h, () -> {
            List<Skyfish> pack = keep(new java.util.ArrayList<>(Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, h.absoluteVec(new Vec3(2.5, 40, 2.5)), 15)));
            h.assertTrue(pack.size() == 15, "only " + pack.size() + " of 15 were placed");
            h.runAfterDelay(160, () -> {
                inPlace(h, pack, "formed up");
                for (int i : new int[] {6, 3}) pack.remove(i).discard();
            });
            h.runAfterDelay(300, () -> {
                inPlace(h, pack, "closed up");
                pack.forEach(Entity::discard);
                done(h);
            });
        });
    }

    /** Two of a school at their game swim on with it. */
    @GameTest(template = "empty5", batch = "skygame", timeoutTicks = 1000)
    public static void twoOfASchoolPlayOnTheWay(GameTestHelper h) {
        inOpenSky(h, () -> {
            List<Skyfish> school = keep(Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, h.absoluteVec(new Vec3(2.5, 40, 2.5)), 8));
            school.forEach(f -> f.setBaby(false)); // some are born young, and those don't play
            Skyfish a = school.get(1), b = school.get(3);
            boolean[] seen = {false, false};
            double[] far = {0};
            h.runAfterDelay(100, () -> io.github.rowena151.endoverhaul.alive.Encounters.ask(a, "trail", b));
            every(h, 5, 160, () -> { // time enough for another two to finish their game first
                if (!io.github.rowena151.endoverhaul.alive.Encounters.at(a, "trail")) return;
                double ahead = a.position().subtract(b.position()).dot(Vec3.directionFromRotation(0, b.getYRot()));
                seen[0] |= ahead < -0.5;
                seen[1] |= seen[0] && ahead > 0.5;
                far[0] = Math.max(far[0], Math.max(a.astray(), b.astray()));
            }, () -> {
                h.assertTrue(seen[0], "the one that was asked never got behind the other");
                h.assertTrue(seen[1], "it never came past the other again");
                h.assertTrue(far[0] < 9, "one was " + far[0] + " blocks from its place");
                h.assertTrue(strayed(school) < TOGETHER, "the school strung out: " + strayed(school) + " blocks from their places");
                school.forEach(Entity::discard);
                done(h);
            });
        });
    }

    /** Blocks the fish of a school may be from their places on average: in 240 schools a tight turn took them to 1.7 at most. */
    private static final double TOGETHER = 2.5;

    private static double strayed(List<Skyfish> school) {
        return school.stream().mapToDouble(Skyfish::astray).average().orElse(99);
    }

    private static void inPlace(GameTestHelper h, List<Skyfish> pack, String what) {
        double mean = strayed(pack), wide = 0;
        for (Skyfish a : pack) for (Skyfish b : pack) wide = Math.max(wide, a.distanceTo(b));
        h.assertTrue(mean < TOGETHER, "the rays have not " + what + ": " + mean + " blocks from their places");
        h.assertTrue(wide > (pack.size() - 1) * SkyFlyersConfig.skyraySpacing() * 0.6, "the wedge is only " + wide + " wide");
    }

    @GameTest(template = "empty5", batch = "moonfish", timeoutTicks = 400)
    public static void moonfishSchoolInTheirPatch(GameTestHelper h) {
        keepsTogether(h, Skyfish.Species.MOONFISH);
    }

    @GameTest(template = "empty5", batch = "skyflee", timeoutTicks = 440)
    public static void aSchoolScattersFromAWyrmAndFormsUpAgain(GameTestHelper h) {
        inOpenSky(h, () -> {
            Vec3 at = h.absoluteVec(new Vec3(2.5, 40, 2.5));
            List<Skyfish> school = keep(Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, at, 10));
            h.runAfterDelay(30, () -> {
                var wyrm = ModWyrms.WYRM.get().create(h.getLevel());
                Vec3 c = middle(school);
                wyrm.moveTo(c.x + 6, c.y, c.z);
                wyrm.setNoAi(true);
                wyrm.setNoGravity(true);
                wyrm.setPersistenceRequired();
                h.getLevel().addFreshEntity(wyrm);
                h.runAfterDelay(35, () -> {
                    h.assertTrue(school.stream().allMatch(Skyfish::darting), "the school did not take fright");
                    h.assertTrue(nearest(school, wyrm.position()) > 9, "a fish is still " + nearest(school, wyrm.position()) + " from the Wyrm");
                    wyrm.discard();
                });
            });
            h.runAfterDelay(290, () -> {
                h.assertTrue(school.stream().noneMatch(Skyfish::darting), "it never calmed down");
                h.assertTrue(farthest(school, middle(school)) < 16, "it did not form up again: " + farthest(school, middle(school)));
                school.forEach(Entity::discard);
                done(h);
            });
        });
    }

    @GameTest(template = "empty5")
    public static void aSchoolCarriesAGlider(GameTestHelper h) {
        Vec3 v = new Vec3(0.5, -0.1, 0), look = new Vec3(1, 0, 0);
        int n = SkyFlyersConfig.draftFish();
        h.assertTrue(Slipstream.carried(v, look, n - 1, n - 1, n - 1).equals(v), "too few fish carried a glider");
        Vec3 ray = Slipstream.carried(v, look, n, 0, 0), moon = Slipstream.carried(v, look, 0, n, 0);
        h.assertTrue(ray.x > v.x && ray.y == v.y, "Skyrays did not speed the glider on");
        h.assertTrue(moon.y > v.y && moon.x == v.x, "Moonfish did not lift the glider");
        Vec3 fast = new Vec3(SkyFlyersConfig.skyrayPushMax() + 0.1, SkyFlyersConfig.moonfishLiftMax() + 0.1, 0);
        Vec3 up = Vec3.directionFromRotation(-40, 0), slow = up.scale(0.3);
        h.assertTrue(Slipstream.carried(slow, up, 0, 0, n).y > slow.y && Slipstream.carried(v, new Vec3(look.x, -0.2, look.z), 0, 0, n).equals(v), "Skylances should help a climb and nothing else");
        h.assertTrue(Slipstream.carried(fast, look, n, n, n).equals(fast), "they push past their limit");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "skyflock", timeoutTicks = 400)
    public static void aFlockOfOnlookersCirclesTogether(GameTestHelper h) {
        inOpenSky(h, () -> {
            Vec3 at = h.absoluteVec(new Vec3(2.5, 40, 2.5));
            List<Onlooker> flock = keep(SkyFlyers.flock(h.getLevel(), at, 6));
            h.assertTrue(flock.size() == 6, "only " + flock.size() + " of 6 were placed");
            h.assertTrue(flock.get(0).getScale() == 1.0F, "the great eye is not full size");
            for (Onlooker o : flock.subList(1, 6)) h.assertTrue(o.getScale() < 0.8F && o.getBbWidth() < flock.get(0).getBbWidth(), "a small eye is " + o.getScale());
            h.runAfterDelay(240, () -> {
                h.assertTrue(flock.stream().allMatch(o -> o.isAlive() && !o.isRemoved()), "an Onlooker left the sky");
                Vec3 c = middle(flock);
                h.assertTrue(farthest(flock, c) < 14, "the flock strung out to " + farthest(flock, c));
                h.assertTrue(Math.abs(c.y - at.y) < SkyFlyersConfig.ONLOOKERS.height() + 6, "the flock sank to " + c.y + " from " + at.y);
                flock.forEach(Entity::discard);
                done(h);
            });
        });
    }

    @GameTest(template = "empty5", batch = "skygiant", timeoutTicks = 200)
    public static void aGiantPuffwispThrowsWhatLandsOnIt(GameTestHelper h) {
        Vec3 at = h.absoluteVec(new Vec3(2.5, 30, 2.5));
        Puffwisp w = keep(SkyFlyers.drift(h.getLevel(), at, 1, 1)).get(0);
        w.setNoAi(true);
        h.assertTrue(w.giant() && w.getBbWidth() > 3, "the giant is only " + w.getBbWidth() + " wide");
        h.assertTrue(!w.canBeLeashed(), "a giant took a lead");
        var pig = EntityType.PIG.create(h.getLevel());
        pig.moveTo(w.getX(), w.getBoundingBox().maxY + 12, w.getZ());
        h.getLevel().addFreshEntity(pig);
        boolean[] thrown = {false};
        h.onEachTick(() -> {
            if (pig.getDeltaMovement().y > 0.6) thrown[0] = true;
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(thrown[0], "the pig was not thrown back up: it is " + (pig.getY() - w.getBoundingBox().maxY) + " over the giant");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the landing hurt it");
            pig.discard();
            Vec3 c = w.position();
            w.setNoAi(false);
            w.hurt(h.getLevel().damageSources().generic(), 1000);
            int gel = h.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(c, 30, 60, 30), e -> e.getItem().is(ModMaterials.BREATH_GEL.get())).stream().mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, AABB.ofSize(c, 30, 60, 30), e -> e.getItem().is(ModMaterials.BREATH_GEL.get())).stream().allMatch(Entity::isNoGravity), "its gel falls into the void");
            h.assertTrue(gel >= SkyFlyersConfig.giantGel(), "a giant popped into only " + gel + " gel");
            h.succeed();
        });
    }

    /** Three rays or Moonfish by a glider give them the effect that carries them on past the school; two give none, nor do they on foot. */
    @GameTest(template = "empty5", batch = "skycarry", timeoutTicks = 60)
    public static void aSchoolGivesAGliderItsEffect(GameTestHelper h) {
        var effects = java.util.Map.of(Skyfish.Species.SKYRAY, io.github.rowena151.endoverhaul.registry.ModPotions.SLIPSTREAM, Skyfish.Species.MOONFISH, io.github.rowena151.endoverhaul.registry.ModPotions.BUOYANCY);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 40, 2.5));
        effects.forEach((kind, effect) -> {
            var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            p.setPos(at);
            List<Skyfish> school = keep(new java.util.ArrayList<>(Skyfish.place(h.getLevel(), Skyfish.type(kind), kind, at, SkyFlyersConfig.draftFish())));
            Slipstream.give(p, kind, effect);
            h.assertTrue(p.hasEffect(effect) && p.getEffect(effect).showIcon() && p.getEffect(effect).getDuration() == SkyFlyersConfig.carryTicks(), kind + " gave no effect that shows");
            p.removeEffect(effect);
            school.remove(0).discard();
            Slipstream.give(p, kind, effect);
            h.assertTrue(!p.hasEffect(effect), "too few " + kind + " gave their effect");
            school.forEach(Entity::discard);
        });
        h.succeed();
    }

    /** A pack in its own air goes its own way: a glider who hangs about beside its patch does not draw it to them (Rowen 2026-12-22). */
    @GameTest(template = "empty5", batch = "skyown", timeoutTicks = 500)
    public static void aPackDoesNotFollowAGlider(GameTestHelper h) {
        inOpenSky(h, () -> {
            Vec3 at = h.absoluteVec(new Vec3(2.5, 40, 2.5));
            List<Skyfish> pack = keep(new java.util.ArrayList<>(Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, at, 12)));
            var p = h.makeMockServerPlayerInLevel();
            p.setPos(at);
            int[] near = {0};
            double[] gone = {0};
            Vec3[] was = {middle(pack)};
            h.runAfterDelay(90, () -> every(h, 10, 31, () -> {
                p.setPos(at);
                p.startFallFlying();
                Vec3 now = middle(pack);
                gone[0] += now.distanceTo(was[0]);
                was[0] = now;
                if (now.distanceTo(at) < 8) near[0]++;
            }, () -> {
                h.assertTrue(near[0] < 20, "the pack hung round the glider in " + near[0] + " of 31 looks");
                h.assertTrue(gone[0] > 30, "it went only " + gone[0] + " blocks on its way");
                pack.forEach(Entity::discard);
                p.discard();
                done(h);
            }));
        });
    }

    /** Glide into a giant from the side or from over it, and it throws you up with your wings still open; sneak and you pass. */
    @GameTest(template = "empty5", batch = "skygiant2", timeoutTicks = 100)
    public static void aGiantPuffwispThrowsAGliderBackUp(GameTestHelper h) {
        Puffwisp w = keep(SkyFlyers.drift(h.getLevel(), h.absoluteVec(new Vec3(2.5, 30, 2.5)), 1, 1)).get(0);
        w.setNoAi(true);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        AABB b = w.getBoundingBox();
        for (double[] at : new double[][] {{b.minX - 0.1, b.minY + b.getYsize() * 0.7}, {w.getX(), b.maxY - 0.2}}) {
            p.setPos(at[0], at[1], w.getZ());
            p.setYRot(-90);
            p.setDeltaMovement(0.7, -0.1, 0);
            p.startFallFlying();
            p.setShiftKeyDown(false);
            h.assertTrue(w.bounces(p), "a glider at " + p.position().subtract(w.position()) + " passes through");
            Vec3 v = Puffwisp.thrown(p);
            h.assertTrue(v.y >= 1.2 && v.x >= SkyFlyersConfig.glideBounceSpeed() - 1e-6 && Math.abs(v.z) < 1e-3, "it is thrown " + v);
            p.setDeltaMovement(v);
            h.assertTrue(!w.bounces(p) && p.isFallFlying(), "it is caught again on its way out, or its wings closed");
            // Hands off, the throw takes them well over the sac.
            double up = 0, most = 0;
            for (int t = 0; t < 100; t++) {
                v = glide(v, new Vec3(1, 0, 0));
                most = Math.max(most, up += v.y);
            }
            h.assertTrue(most > 15, "it lifts a glider only " + most + " blocks");
            p.setDeltaMovement(0.7, -0.1, 0);
            p.setShiftKeyDown(true);
            h.assertTrue(!w.bounces(p), "sneaking does not let a glider through");
        }
        w.discard();
        h.succeed();
    }

    // ---- migration ----

    /** Two straight stretches of route, end to end, running east from the test, {@code up} over it. */
    private static MigrationRoute stretch(GameTestHelper h, int which, double length, double up) {
        double[][] pts = new double[6][];
        Vec3 c = h.absoluteVec(new Vec3(-8, up, 2.5));
        for (int i = 0; i < pts.length; i++) pts[i] = new double[] {c.x + (which + i / 5.0) * length, c.y, c.z};
        return new MigrationRoute(pts, false);
    }

    @GameTest(template = "empty5", batch = "migration", timeoutTicks = 300)
    public static void aMigratingSchoolFollowsItsRouteFromLegToLeg(GameTestHelper h) {
        inOpenSky(h, () -> {
            var a = stretch(h, 0, 20, 30);
            var b = stretch(h, 1, 40, 30);
            // the second starts where the first ends
            double[][] on = b.points();
            for (double[] p : on) p[0] -= 20;
            List<Skyfish> all = keep(Skyfish.migrate(h.getLevel(), Skyfish.Species.SKYRAY, leg -> leg == 3 ? a : leg == 4 ? b : null, 3.3, 0.4, 12));
            h.assertTrue(all.size() == 12 && all.stream().allMatch(Skyfish::migrating), "only " + all.size() + " set out");
            Vec3 from = middle(all);
            h.runAfterDelay(80, () -> {
                Vec3 to = middle(all);
                h.assertTrue(to.x - from.x > 0.4 * 80 * 0.6, "in 80 ticks it went only " + (to.x - from.x) + " blocks along its route");
                h.assertTrue(Math.abs(to.y - from.y) < 3 && Math.abs(to.z - from.z) < 3, "it strayed from its route to " + to.subtract(from));
                h.assertTrue(farthest(all, to) < 16, "the skein is " + farthest(all, to) + " blocks wide");
                all.forEach(Entity::discard);
                done(h);
            });
        });
    }

    @GameTest(template = "empty5", batch = "migration2", timeoutTicks = 300)
    public static void aMigratingSchoolIsLetGoWhereTheTickingWorldEnds(GameTestHelper h) {
        inOpenSky(h, () -> {
            var a = stretch(h, 0, 400, 30);
            List<Skyfish> all = Skyfish.migrate(h.getLevel(), Skyfish.Species.SKYRAY, leg -> a, 0.05, 1.5, 6);
            h.assertTrue(all.size() == 6, "only " + all.size() + " set out");
            all.get(0).setPersistenceRequired();
            h.succeedWhen(() -> {
                h.assertTrue(all.stream().skip(1).allMatch(Entity::isRemoved), "wild rays are left at the edge of the world");
                h.assertTrue(!all.get(0).isRemoved() && !all.get(0).migrating(), "the kept one went with them");
                all.get(0).discard();
                hold(h, false);
            });
        });
    }

    /** Its players gone (teleported off, logged out), none of a school ticks any more: it must not stay in memory for good. */
    @GameTest(template = "empty5", batch = "migration3", timeoutTicks = 400)
    public static void aSchoolWhoseChunksUnloadIsLetGo(GameTestHelper h) {
        inOpenSky(h, () -> {
            var a = stretch(h, 0, 400, 30);
            List<Skyfish> all = Skyfish.migrate(h.getLevel(), Skyfish.Species.SKYRAY, leg -> a, 0.11, 0.01, 6); // off the test's own chunk, which stays loaded
            h.assertTrue(all.size() == 6, "only " + all.size() + " set out");
            hold(h, false);
            h.succeedWhen(() -> h.assertTrue(all.stream().allMatch(Entity::isRemoved), all.stream().filter(f -> !f.isRemoved()).count() + " are left in the unloaded sky"));
        });
    }

    /** Where a line has no way on, its schools don't hang at the waypoint for good. */
    @GameTest(template = "empty5", batch = "migration4", timeoutTicks = 300)
    public static void aSchoolIsLetGoWhereItsLineEnds(GameTestHelper h) {
        inOpenSky(h, () -> {
            var a = stretch(h, 0, 20, 30);
            List<Skyfish> all = Skyfish.migrate(h.getLevel(), Skyfish.Species.SKYRAY, new Migrations.Track() {
                @Override
                public MigrationRoute leg(long leg) {
                    return leg == 0 ? a : null;
                }

                @Override
                public boolean ends(long leg) {
                    return leg == 1;
                }
            }, 0.5, 0.5, 6);
            h.assertTrue(all.size() == 6, "only " + all.size() + " set out");
            h.succeedWhen(() -> {
                h.assertTrue(all.stream().allMatch(Entity::isRemoved), "they hang at the end of the line");
                hold(h, false);
            });
        });
    }

    /** Vanilla's own glide with the current on top: hands off, it bears a player along level; looking away lets them go. */
    @GameTest(template = "empty5")
    public static void aCurrentCarriesAGlider(GameTestHelper h) {
        var lane = MigrationConfig.lane(MigrationMap.Kind.FLYWAY);
        Vec3 way = new Vec3(1, 0, 0), at = new Vec3(0, -4, 3), v = new Vec3(0.3, -0.2, 0);
        for (float pitch : new float[] {0, 10, -10}) {
            at = new Vec3(0, -4, 3);
            v = new Vec3(0.3, -0.2, 0);
            Vec3 look = Vec3.directionFromRotation(pitch, -90);
            for (int t = 0; t < 400; t++) {
                v = Slipstream.borne(glide(v, look), look, way, new Vec3(0, -at.y, -at.z), lane);
                at = at.add(v);
                h.assertTrue(Math.hypot(at.y, at.z) < lane.radius(), "looking " + pitch + " down, after " + t + " ticks they fell out of the current, at " + at);
            }
            h.assertTrue(at.x > 300, "in 20 seconds it carried them only " + at.x + " blocks");
            h.assertTrue(v.length() <= SkyFlyersConfig.skyrayPushMax(), "it is faster than flying with the rays: " + v.length());
        }
        for (Vec3 look : List.of(new Vec3(-1, 0, 0), new Vec3(0, 0, 1), Vec3.directionFromRotation(60, -90)))
            h.assertTrue(Slipstream.borne(v, look, way, Vec3.ZERO, lane).equals(v), "it holds a player who looks " + look);
        h.succeed();
    }

    /** The current of a Skylance climb takes a glider up it, however steep it gets. */
    @GameTest(template = "empty5")
    public static void aClimbCarriesAGliderUp(GameTestHelper h) {
        var lane = MigrationConfig.lane(MigrationMap.Kind.CLIMB);
        double slope = 0.45, l = Math.hypot(1, slope);
        Vec3 way = new Vec3(1 / l, slope / l, 0), look = Vec3.directionFromRotation(-15, -90), at = new Vec3(0, -3, 2), v = new Vec3(0.4, -0.1, 0);
        for (int t = 0; t < 300; t++) {
            double along = at.dot(way);
            v = Slipstream.borne(glide(v, look), look, way, way.scale(along).subtract(at), lane);
            at = at.add(v);
            h.assertTrue(at.subtract(way.scale(at.dot(way))).length() < lane.radius(), "after " + t + " ticks they fell out of the climb, at " + at);
        }
        h.assertTrue(at.y > 60, "in 15 seconds it took them up only " + at.y + " blocks");
        h.succeed();
    }

    /** Whoever falls into an undertow at any speed is caught, borne along it, and let down gently when they sneak. */
    @GameTest(template = "empty5")
    public static void anUndertowCatchesAFallingPlayer(GameTestHelper h) {
        var lane = MigrationConfig.lane(MigrationMap.Kind.UNDERTOW);
        Vec3 way = new Vec3(1, 0, 0);
        for (double fall : new double[] {0.5, 1.5, 3, 3.9}) {
            Vec3 at = new Vec3(0, lane.radius() - 0.1, 0), v = new Vec3(0, -fall, 0);
            for (int t = 0; t < 200; t++) {
                v = Slipstream.swept(v.add(0, -0.08, 0).multiply(0.91, 0.98, 0.91), way, new Vec3(0, -at.y, 0), lane);
                at = at.add(v);
                h.assertTrue(Math.abs(at.y) < lane.radius(), "falling at " + fall + " they went through it, to " + at);
            }
            h.assertTrue(at.x > 60, "in 10 seconds it bore them only " + at.x + " blocks");
            for (int t = 0; t < 40; t++) v = Slipstream.ease(v.add(0, -0.08, 0).multiply(0.91, 0.98, 0.91));
            h.assertTrue(v.y < -0.1 && v.y > -0.4, "let go, they fall at " + v.y);
        }
        h.succeed();
    }

    /** On a shoal an undertow passes over, a jump or a step down is the player's own; a real fall is caught and held till they land. */
    @GameTest(template = "empty5")
    public static void anUndertowLeavesAJumperAlone(GameTestHelper h) {
        for (double down : new double[] {0, 1, 1.5}) {
            double y = 0;
            for (double v = 0.42; y > -down || v > 0; v = (v - 0.08) * 0.98) {
                h.assertTrue(!Slipstream.caught(false, new Vec3(0, v, 0)), "a jump that lands " + down + " lower is taken at " + v);
                y += v;
            }
        }
        double y = 0, v = 0;
        while (!Slipstream.caught(false, new Vec3(0, v, 0))) {
            v = (v - 0.08) * 0.98;
            y += v;
            h.assertTrue(y > -8, "a fall of " + -y + " blocks is not caught");
        }
        h.assertTrue(Slipstream.caught(true, Vec3.ZERO), "once caught they are let slip");
        h.succeed();
    }

    /** LivingEntity.travel's elytra flight (1.21.1), with gravity 0.08. */
    private static Vec3 glide(Vec3 v, Vec3 look) {
        double pitch = -Math.asin(look.y), flat = look.horizontalDistance(), speed = v.horizontalDistance(), c = Math.cos(pitch);
        c = c * c * Math.min(1, look.length() / 0.4);
        v = v.add(0, 0.08 * (-1 + c * 0.75), 0);
        if (v.y < 0 && flat > 0) {
            double d = v.y * -0.1 * c;
            v = v.add(look.x * d / flat, d, look.z * d / flat);
        }
        if (pitch < 0 && flat > 0) {
            double d = speed * -Math.sin(pitch) * 0.04;
            v = v.add(-look.x * d / flat, d * 3.2, -look.z * d / flat);
        }
        if (flat > 0) v = v.add((look.x / flat * speed - v.x) * 0.1, 0, (look.z / flat * speed - v.z) * 0.1);
        return v.multiply(0.99, 0.98, 0.99);
    }

    @GameTest(template = "empty5")
    public static void routesReachTheClientWhole(GameTestHelper h) {
        var route = stretch(h, 0, 300, 90);
        var v = new Migrations.View(List.of(
                new Migrations.Shown(MigrationMap.Kind.FLYWAY, route)));
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        Migrations.View.STREAM_CODEC.encode(buf, v);
        var back = Migrations.View.STREAM_CODEC.decode(buf).routes().get(0);
        h.assertTrue(!back.route().closed() && Math.abs(back.route().length() - 300) < 1, "it came out " + back.route().length() + " blocks long");
        h.assertTrue(Migrations.vec(back.route().point(0.5)).distanceTo(Migrations.vec(route.point(0.5))) < 0.3, "it came out elsewhere");
        h.succeed();
    }

    // ---- wandering Liths ----

    /** A ring round the test, 24 blocks up, with two stops. */
    private static LithRoute ring(GameTestHelper h) {
        double[][] pts = new double[24][];
        Vec3 c = h.absoluteVec(new Vec3(2.5, 24, 2.5));
        for (int i = 0; i < pts.length; i++) {
            double a = i * Math.PI * 2 / pts.length;
            pts[i] = new double[] {c.x + Math.cos(a) * 7, c.y, c.z + Math.sin(a) * 7};
        }
        return new LithRoute(pts, List.of(new LithRoute.Stop(0, c.x + 3.5, c.y + 2, c.z), new LithRoute.Stop(12, c.x - 3.5, c.y + 2, c.z)));
    }

    private static LithLanes.Lane wanderer(GameTestHelper h, int cell, double share) {
        LithRoute route = ring(h);
        long now = h.getLevel().getGameTime();
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).addWanderer(route, LithLanes.cellKey(7000 + cell, 7000), LithVariant.BARE, 60, now - Lith.GROW_TICKS);
        long cross = LithPath.crossTicks(route.length(), SkyFlyersConfig.lithSpeed());
        lane.held = now - (SkyFlyersConfig.lithPause() + Math.round(cross * share));
        return lane;
    }

    @GameTest(template = "empty5", batch = "skylith", timeoutTicks = 300)
    public static void aWanderingLithCarriesItsRiderRoundItsLoop(GameTestHelper h) {
        inOpenSky(h, () -> {
            LithLanes.Lane lane = wanderer(h, 1, 0.1);
            Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
            h.assertTrue(lith != null && lane.wanders(), "no wanderer was put down");
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            h.assertTrue(p.startRiding(lith, true), "nobody can ride it");
            Vec3 from = lith.position();
            h.runAfterDelay(60, () -> {
                h.assertTrue(lith.isAlive() && p.getVehicle() == lith, "the rider fell off");
                double gone = lith.position().distanceTo(from);
                h.assertTrue(gone > SkyFlyersConfig.lithSpeed() * 60 * 0.6, "it drifted only " + gone + " blocks");
                h.assertTrue(lith.position().distanceTo(Lith.where(lane, h.getLevel().getGameTime())) < 0.5, "it is off its loop");
                h.assertTrue(lith.jadeState() == 3, "it says " + lith.jadeState() + ", not wandering");
                p.stopRiding();
                lith.discard();
                LithLanes.get(h.getLevel()).removeLane(lane.id);
                h.getLevel().getServer().getPlayerList().remove(p);
                done(h);
            });
        });
    }

    @GameTest(template = "empty5", batch = "skylith2", timeoutTicks = 600)
    public static void aWandererBroughtDownCarriesItsRiderToItsNextIsland(GameTestHelper h) {
        inOpenSky(h, () -> {
            LithLanes.Lane lane = wanderer(h, 2, 0.3);
            Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.startRiding(lith, true);
            lith.hurt(h.getLevel().damageSources().generic(), 100000.0F);
            h.assertTrue(lith.isAlive() && lane.dying && p.getVehicle() == lith, "it dropped its rider in the open sky");
            LithRoute.Stop next = lane.route.stops().get(1);
            h.succeedWhen(() -> {
                h.assertTrue(!lith.isAlive(), "it is still limping");
                h.assertTrue(p.getVehicle() == null, "the rider still rides it");
                h.assertTrue(p.position().distanceTo(new Vec3(next.x(), next.y(), next.z())) < 4, "the rider was set down at " + p.position() + ", not at " + next);
                LithLanes.get(h.getLevel()).removeLane(lane.id);
                hold(h, false);
            });
        });
    }

    @GameTest(template = "empty5")
    public static void aWandererKeepsItsLoopThroughASave(GameTestHelper h) {
        LithLanes.Lane lane = wanderer(h, 3, 0.5);
        var reg = h.getLevel().registryAccess();
        CompoundTag tag = LithLanes.get(h.getLevel()).save(new CompoundTag(), reg);
        LithLanes.Lane back = LithLanes.load(tag, reg).wanderer(lane.cell);
        LithLanes.get(h.getLevel()).removeLane(lane.id);
        h.assertTrue(back != null && back.wanders(), "the loop was not saved");
        h.assertTrue(back.route.stops().equals(lane.route.stops()), "its stops changed");
        long now = h.getLevel().getGameTime();
        h.assertTrue(Lith.where(back, now).distanceTo(Lith.where(lane, now)) < 0.1, "it came back " + Lith.where(back, now).distanceTo(Lith.where(lane, now)) + " blocks off");
        h.succeed();
    }

    /** A loop that leads out of the ticking chunks and back: the Lith left frozen out there is set down where its clock has it. */
    @GameTest(template = "empty5", batch = "skylith3", timeoutTicks = 300)
    public static void aWandererFrozenAtTheEdgeOfTheTickingWorldComesBack(GameTestHelper h) {
        inOpenSky(h, () -> {
            var level = h.getLevel();
            LithLanes.Lane lane = wanderer(h, 4, 0.2);
            Lith lith = LithManager.spawn(level, lane, level.getGameTime(), false);
            // Where it would stand had its loop led it out: in a chunk that is loaded but doesn't tick.
            var c = new net.minecraft.world.level.ChunkPos(lith.blockPosition());
            net.minecraft.core.BlockPos out = null;
            for (int d = 1; d < 12 && out == null; d++) {
                var at = new net.minecraft.world.level.ChunkPos(c.x + d, c.z).getMiddleBlockPosition((int) lith.getY());
                level.getChunk(c.x + d, c.z);
                if (!level.isPositionEntityTicking(at)) out = at;
            }
            h.assertTrue(out != null, "every chunk ticks");
            lith.setPos(out.getX() + 0.5, lith.getY(), out.getZ() + 0.5);
            long now = level.getGameTime();
            LithManager.wake(level, lane, lith, now);
            h.assertTrue(lith.position().distanceTo(Lith.where(lane, now)) < 0.1, "it is still frozen " + lith.position().distanceTo(Lith.where(lane, now)) + " blocks off its loop");
            Vec3 from = lith.position();
            h.runAfterDelay(30, () -> {
                h.assertTrue(lith.isAlive() && lith.position().distanceTo(from) > 1, "it does not drift on");
                lith.discard();
                LithLanes.get(level).removeLane(lane.id);
                done(h);
            });
        });
    }

    @GameTest(template = "empty5", batch = "skylith4", timeoutTicks = 300)
    public static void aSecondRiderWhoLogsOutWaitsAtAnIsland(GameTestHelper h) {
        inOpenSky(h, () -> {
            var level = h.getLevel();
            LithLanes.Lane lane = wanderer(h, 5, 0.2);
            Lith lith = LithManager.spawn(level, lane, level.getGameTime(), false);
            ServerPlayer p = h.makeMockServerPlayerInLevel(), q = h.makeMockServerPlayerInLevel();
            for (ServerPlayer r : List.of(p, q)) {
                r.setGameMode(GameType.SURVIVAL);
                h.assertTrue(r.startRiding(lith, true), "a rider did not get on");
            }
            level.getServer().getPlayerList().remove(q);
            h.assertTrue(lane.route.stops().stream().anyMatch(s -> q.position().distanceTo(new Vec3(s.x(), s.y(), s.z())) < 0.1), "they were saved in the open sky at " + q.position());
            h.assertTrue(p.getVehicle() == lith, "the other rider was put off");
            p.stopRiding();
            level.getServer().getPlayerList().remove(p);
            lith.discard();
            LithLanes.get(level).removeLane(lane.id);
            done(h);
        });
    }

    /** Starts a game and looks who plays two seconds later; again a little later if some were in the middle of something of their own. */
    private static void playTogether(GameTestHelper h, List<Skyfish> all, int tries) {
        int joins = all.get(0).company().game(h.getLevel());
        h.runAfterDelay(40, () -> {
            long play = all.stream().filter(f -> f.company().playing()).count();
            if (joins > 0 && play > joins) {
                all.forEach(Skyfish::discard);
                done(h);
                return;
            }
            h.assertTrue(tries > 1, joins == 0 ? "nobody joined in" : "only " + play + " played, " + joins + " were to join in");
            h.runAfterDelay(35, () -> playTogether(h, all, tries - 1));
        });
    }

    /** A game one Moonfish starts goes round those beside it; and a school's fish point their noses up and down as they swim. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "skygame_round")
    public static void aGameGoesRoundASchool(GameTestHelper h) {
        inOpenSky(h, () -> {
            List<Skyfish> all = Skyfish.place(h.getLevel(), Skyfish.type(Skyfish.Species.MOONFISH), Skyfish.Species.MOONFISH, h.absoluteVec(new Vec3(2.5, 40, 2.5)), 5);
            all.forEach(Skyfish::setPersistenceRequired);
            boolean[] tilted = {false};
            every(h, 1, 100, () -> tilted[0] |= all.stream().anyMatch(f -> Math.abs(f.getXRot()) > 4), () -> {
                h.assertTrue(tilted[0], "none of them ever pitched up or down");
                playTogether(h, all, 5);
            });
        });
    }
}
