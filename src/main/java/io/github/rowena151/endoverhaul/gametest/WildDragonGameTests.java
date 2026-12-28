package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonData;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * V1-A: wild dragons and the life value. A wild nest's domain is a full domain (registered, ACTIVE, with life), its
 * dragon is the cluster dragon in its wild form, life is high at the nest and nothing far out in the Wastes, and after
 * the wild dragon is killed its domain is slain and its life fades over {@code life.fadeDays}, not at once.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WildDragonGameTests {
    private WildDragonGameTests() {}

    /** The first wild nest of the clusters round the origin (about half of all clusters have one). */
    static Domain someWildNest(ClusterLattice l) {
        for (int r = 0; r <= 4; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    Cluster c = l.cluster(i, j);
                    if (!c.wild().isEmpty()) return c.wild().get(0);
                }
        return null;
    }

    /** Raises the nest's wild dragon. The game-test End has no terrain (the smoke test checks the nest's island): a pad of End Stone stands in for it. */
    static ClusterDragon raise(ServerLevel end, Domain w, int e) {
        int bx = w.centerX() * e, bz = w.centerZ() * e;
        end.getChunk(bx >> 4, bz >> 4);
        if (end.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) <= end.getMinBuildHeight() + 10)
            for (int dx = -8; dx <= 8; dx++)
                for (int dz = -8; dz <= 8; dz++)
                    end.setBlock(new net.minecraft.core.BlockPos(bx + dx, 60, bz + dz), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), 2);
        return ClusterFights.ensureWild(end, w, true);
    }

    /**
     * A wild dragon is no boss: its slayer earns no Free the End, and it drops none of vanilla's death XP while it dies
     * (only its nest's {@code wildDragons.xp}, when it is gone).
     */
    @GameTest(template = "empty5", timeoutTicks = 400, batch = "wildDragonXp")
    public static void aWildDragonGivesNoFreeTheEndAndNoVanillaXp(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(h.getLevel().getServer());
        int e = l.settings().endScale();
        Domain w = someWildNest(l);
        h.assertTrue(w != null, "no cluster near the origin has a wild nest");
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        ClusterDragon d = raise(end, w, e);
        try {
            h.assertTrue(d != null, "no wild dragon rose over the nest");
            d.setNoAi(true);
            var box = new net.minecraft.world.phys.AABB(w.centerX() * e - 64, end.getMinBuildHeight(), w.centerZ() * e - 64,
                    w.centerX() * e + 64, end.getMaxBuildHeight(), w.centerZ() * e + 64);
            for (var orb : end.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box)) orb.discard();
            net.minecraft.server.level.ServerPlayer p = h.makeMockServerPlayerInLevel();
            d.setHealth(0);
            d.die(end.damageSources().playerAttack(p));
            h.assertTrue(p.getUUID().equals(d.slayer()), "the killing blow was not credited");
            var kill = end.getServer().getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end/kill_dragon"));
            h.assertTrue(kill != null && !p.getAdvancements().getOrStartProgress(kill).isDone(), "a wild dragon's slayer was given Free the End");
            // Vanilla drops its death XP from tick 155 to 200 of the death; none of it falls from a wild one.
            for (int i = 0; i < 400 && d.dragonDeathTime < 199 && !d.isRemoved(); i++) d.tick();
            h.assertTrue(d.dragonDeathTime >= 199 && !d.isRemoved(), "the death ran " + d.dragonDeathTime + " ticks");
            h.assertTrue(end.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).isEmpty(), "a dying wild dragon dropped vanilla's XP");
            for (int i = 0; i < 10 && !d.isRemoved(); i++) d.tick();
            h.assertTrue(d.isRemoved() && reg.peek(w).state() == DomainState.SLAIN, "the dying wild dragon did not end its fight");
            int xp = 0;
            for (var orb : end.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box)) xp += orb.getValue();
            h.assertTrue(xp == EndOverhaulConfig.wildXp(), "the wild dragon left " + xp + " XP, not wildDragons.xp " + EndOverhaulConfig.wildXp());
            h.succeed();
        } finally {
            reg.setState(w, DomainState.ACTIVE, end.getGameTime());
            if (d != null && !d.isRemoved()) d.discard();
        }
    }

    /**
     * Every wild nest has a breath zone of its own, as the Eyrie's perch does: world gen's lists of nests (flora, scour)
     * hold it, the ground round it is lifeless out to past {@code breathZoneMinRadius} - {@code breathZoneEdge}, and
     * natural spawns there are refused; halfway to the next cluster is outside every zone.
     */
    @GameTest(template = "empty5")
    public static void aWildNestHasItsOwnBreathZone(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(h.getLevel().getServer());
        int e = l.settings().endScale();
        Domain w = someWildNest(l);
        h.assertTrue(w != null, "no cluster near the origin has a wild nest");
        long seed = end.getSeed();
        int nx = w.centerX() * e, nz = w.centerZ() * e;
        var nests = io.github.rowena151.endoverhaul.worldgen.EyrieGen.nests(seed, nx + 0.5, nz + 0.5);
        h.assertTrue(nests.stream().anyMatch(p -> p[0] == nx && p[1] == nz), "the wild nest is not among the nests round it");
        int min = EndOverhaulConfig.breathZoneMinRadius(), edge = EndOverhaulConfig.breathZoneEdge();
        h.assertTrue(min - edge > 8, "breathZoneMinRadius is too small for this test");
        // Not the Eyrie's zone reaching out: the main perch alone does not cover the nest.
        int[] perch = nests.get(0);
        h.assertTrue(io.github.rowena151.endoverhaul.dragon.BreathZone.depth(seed, java.util.List.of(perch), nx + 0.5, nz + 0.5, min,
                EndOverhaulConfig.breathZoneAverageRadius(), EndOverhaulConfig.breathZoneMaxRadius(), edge) == 0, "the Eyrie's own zone reaches the wild nest");
        double in = min - edge;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4, x = nx + 0.5 + Math.cos(a) * in, z = nz + 0.5 + Math.sin(a) * in;
            h.assertTrue(io.github.rowena151.endoverhaul.worldgen.EyrieGen.breathDepth(seed, x, z) >= 1, "not deep in the wild nest's zone at " + x + "," + z);
            h.assertTrue(io.github.rowena151.endoverhaul.worldgen.EyrieGen.inNest(seed, x, z), "flora may grow in the wild nest's zone at " + x + "," + z);
            h.assertTrue(io.github.rowena151.endoverhaul.dragon.BreathZoneLife.refused(end, x, z), "a natural spawn is allowed in the wild nest's zone at " + x + "," + z);
        }
        Cluster a = l.cluster(w.cell().i(), w.cell().j()), b = l.cluster(w.cell().i() + 1, w.cell().j());
        double mx = (a.centerX() + b.centerX()) / 2.0 * e, mz = (a.centerZ() + b.centerZ()) / 2.0 * e;
        h.assertTrue(io.github.rowena151.endoverhaul.worldgen.EyrieGen.breathDepth(seed, mx, mz) == 0, "the Wastes halfway between clusters are in a breath zone");
        h.assertFalse(io.github.rowena151.endoverhaul.dragon.BreathZoneLife.refused(end, mx, mz), "a natural spawn out in the Wastes is refused");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aWildNestIsAnActiveDomainFullOfLife(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(h.getLevel().getServer());
        int e = l.settings().endScale();
        Domain w = someWildNest(l);
        h.assertTrue(w != null, "no cluster near the origin has a wild nest");
        double nx = w.centerX() * e + 0.5, nz = w.centerZ() * e + 0.5;
        Domain at = Domains.activeAt(end, nx, nz);
        h.assertTrue(w.equals(at), "the nest is not in its own active domain: " + at);
        h.assertTrue(DomainRegistry.get(end.getServer()).peek(w).state() == DomainState.ACTIVE, "the wild domain is not recorded ACTIVE");
        h.assertTrue(Domains.life(end, nx, nz) > 0.99, "life at the nest is " + Domains.life(end, nx, nz));
        // Halfway between two neighbouring clusters is always the open Wastes, out of every dragon's reach.
        Cluster a = l.cluster(w.cell().i(), w.cell().j()), b = l.cluster(w.cell().i() + 1, w.cell().j());
        double mx = (a.centerX() + b.centerX()) / 2.0 * e, mz = (a.centerZ() + b.centerZ()) / 2.0 * e;
        h.assertTrue(Domains.life(end, mx, mz) < 0.02, "life far out in the Wastes is " + Domains.life(end, mx, mz));
        h.assertTrue(Domains.life(h.getLevel(), nx, nz) == 0, "the Overworld has life");
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 400)
    public static void aWildDragonRisesOnItsNestAndItsLifeFadesAfterTheKill(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(h.getLevel().getServer());
        int e = l.settings().endScale();
        Domain w = someWildNest(l);
        h.assertTrue(w != null, "no cluster near the origin has a wild nest");
        double nx = w.centerX() * e + 0.5, nz = w.centerZ() * e + 0.5;
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        ClusterDragon d = raise(end, w, e);
        try {
            h.assertTrue(d != null, "no wild dragon rose over the nest (no island under it?)");
            d.setNoAi(true);
            h.assertTrue(d.isWild() && d.wild() == w.wild() && d.domainKey() == w.key(), "the dragon is not the nest's wild dragon");
            h.assertTrue(Math.abs(d.getMaxHealth() - EndOverhaulConfig.wildDragonHealth()) < 0.01, "a wild dragon has " + d.getMaxHealth() + " health");
            h.assertTrue(d.cell().equals(w.cell()) && ClusterFights.find(end, w.key()) == d, "the wild dragon is not recorded for its domain");
            h.assertTrue(ClusterFights.find(end, w.cell()) != d, "the wild dragon took the portal dragon's place");

            long now = end.getGameTime();
            d.remove(Entity.RemovalReason.KILLED);
            DomainRegistry.Entry dead = reg.peek(w);
            h.assertTrue(dead != null && dead.state() == DomainState.SLAIN && dead.stateSince() == now, "the kill did not slay the wild domain");
            h.assertTrue(DragonData.get(end.getServer()).killedBefore(w.key()), "the kill was not recorded");
            h.assertFalse(Domains.isActive(end, nx, nz), "the slain wild domain is still active");
            // At the kill its life is all still there; it fades over the days after, not at once.
            h.assertTrue(Domains.life(end, nx, nz) > 0.99, "life vanished at the kill: " + Domains.life(end, nx, nz));
            long fade = EndOverhaulConfig.lifeFadeTicks();
            reg.setState(w, DomainState.ACTIVE, now);
            reg.setState(w, DomainState.SLAIN, now - fade / 2);
            double half = Domains.life(end, nx, nz);
            h.assertTrue(Math.abs(half - 0.5) < 0.02, "life half way through the fade is " + half);
            reg.setState(w, DomainState.ACTIVE, now);
            reg.setState(w, DomainState.SLAIN, now - fade - 1);
            h.assertTrue(Domains.life(end, nx, nz) < 0.001, "life is still there after the fade: " + Domains.life(end, nx, nz));
            h.succeed();
        } finally {
            reg.setState(w, DomainState.ACTIVE, end.getGameTime());
            if (d != null && !d.isRemoved()) d.discard();
        }
    }

    /**
     * Slain wild domains recover (docs/04, wildDragons.returns): before {@code returnDays} have passed since the kill the
     * domain stays slain; after (time skipped by back-dating the kill), with no one near the nest, it lives again with
     * fresh life, and the nest raises a new dragon. Off, it stays dead. The nest's place is kept in the registry's save.
     */
    @GameTest(template = "empty5", timeoutTicks = 400, batch = "wildDragonReturn")
    public static void aSlainWildDomainGetsANewDragonAfterReturnDays(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(h.getLevel().getServer());
        int e = l.settings().endScale();
        Domain w = someWildNest(l);
        h.assertTrue(w != null, "no cluster near the origin has a wild nest");
        double nx = w.centerX() * e + 0.5, nz = w.centerZ() * e + 0.5;
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        ClusterDragon d = raise(end, w, e);
        ClusterDragon next = null;
        try {
            h.assertTrue(d != null, "no wild dragon rose over the nest");
            d.setNoAi(true);
            d.remove(Entity.RemovalReason.KILLED);
            h.assertTrue(reg.peek(w).state() == DomainState.SLAIN, "the kill did not slay the wild domain");
            h.assertTrue(w.equals(l.cluster(w.cell()).domain(reg.wilds().get(w.key()).wild())), "the slain wild domain's nest was not noted");
            var saved = reg.save(new net.minecraft.nbt.CompoundTag(), end.registryAccess());
            h.assertTrue(saved.getList("wilds", net.minecraft.nbt.Tag.TAG_COMPOUND).stream()
                    .anyMatch(t -> ((net.minecraft.nbt.CompoundTag) t).getLong("key") == w.key()), "the noted nest is not saved");
            long now = end.getGameTime(), back = EndOverhaulConfig.wildReturnTicks();
            // not yet: a little short of returnDays since the kill
            reg.setState(w, DomainState.ACTIVE, now);
            reg.setState(w, DomainState.SLAIN, now - back + 200);
            ClusterFights.tickReturns(end);
            h.assertTrue(reg.peek(w).state() == DomainState.SLAIN, "the wild domain came back before returnDays");
            h.assertTrue(ClusterFights.ensureWild(end, w, false) == null, "a slain nest raised a dragon");
            // returnDays later (the kill back-dated past them), no one near the nest: a new dragon takes it
            reg.setState(w, DomainState.ACTIVE, now);
            reg.setState(w, DomainState.SLAIN, now - back - 1);
            h.assertTrue(Domains.life(end, nx, nz) < 0.01, "the slain domain's life has not faded: " + Domains.life(end, nx, nz));
            int back1 = ClusterFights.tickReturns(end);
            DomainRegistry.Entry alive = reg.peek(w);
            h.assertTrue(back1 >= 1 && alive.state() == DomainState.ACTIVE && alive.stateSince() == end.getGameTime(),
                    "the wild domain did not come back: " + alive);
            h.assertTrue(Domains.isActive(end, nx, nz) && Domains.life(end, nx, nz) > 0.99, "the returned domain is not alive: life " + Domains.life(end, nx, nz));
            next = ClusterFights.ensureWild(end, w, false);
            h.assertTrue(next != null && next != d && next.domainKey() == w.key(), "the nest raised no new dragon");
            next.setNoAi(true);
            // with returns off a slain wild domain stays dead
            next.discard();
            DragonData.get(end.getServer()).setDragon(w.key(), null);
            reg.setState(w, DomainState.SLAIN, now - back - 1);
            h.assertTrue(io.github.rowena151.endoverhaul.lattice.DomainLife.wildReturnDue(true, back + 1, back, false), "the rule says no return");
            h.assertFalse(io.github.rowena151.endoverhaul.lattice.DomainLife.wildReturnDue(false, back + 1, back, false), "returns off still return");
            h.succeed();
        } finally {
            reg.setState(w, DomainState.ACTIVE, end.getGameTime());
            if (d != null && !d.isRemoved()) d.discard();
            if (next != null && !next.isRemoved()) next.discard();
        }
    }

    /** A wild dragon sheds a scale at its nest now and then, and stops when enough lie there. */
    @GameTest(template = "empty5", batch = "wild_dragon_scales")
    public static void aWildDragonShedsScalesAtItsNest(GameTestHelper h) {
        var level = h.getLevel();
        var at = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        int r = EndOverhaulConfig.roostRadius();
        var box = new net.minecraft.world.phys.AABB(at).inflate(r, 400, r);
        java.util.function.Supplier<java.util.List<net.minecraft.world.entity.item.ItemEntity>> scales = () -> level.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, box, i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()));
        var before = scales.get();
        ClusterDragon d = io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get().create(level);
        d.moveTo(at.getX() + 0.5, at.getY() + 40, at.getZ() + 0.5, 0, 0);
        d.setWild(1);
        int[] nest = {at.getX(), at.getZ()};
        var t = new io.github.rowena151.endoverhaul.dragon.Roost.Timers();
        try {
            io.github.rowena151.endoverhaul.dragon.Roost.shedOverTime(level, nest, d, t, EndOverhaulConfig.scaleShedMin() - 1);
            h.assertTrue(scales.get().size() == before.size(), "it shed a scale at once");
            for (int i = 0; i < EndOverhaulConfig.maxLooseScales() + 4; i++)
                io.github.rowena151.endoverhaul.dragon.Roost.shedOverTime(level, nest, d, t, EndOverhaulConfig.scaleShedMax() + 1);
            h.assertTrue(scales.get().size() == Math.max(before.size(), EndOverhaulConfig.maxLooseScales()), scales.get().size() + " scales lie at its nest");
        } finally {
            var mine = scales.get();
            mine.removeAll(before);
            mine.forEach(net.minecraft.world.entity.Entity::discard);
            d.discard();
        }
        h.succeed();
    }

    /**
     * A wild dragon's hit boxes are its model's size: its own box and every part (head, neck, body, legs, tail, wings) are
     * its model's times {@code wildDragons.renderScale}, and in flight its wings sit at vanilla's offsets times it, so
     * melee and arrows hit what is drawn. Where each box lies in each pose, DragonBoxesTest checks.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aWildDragonsHitBoxesAreScaledToItsModel(GameTestHelper h) {
        float s = (float) EndOverhaulConfig.wildDragonScale();
        ClusterDragon wild = h.spawn(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), new net.minecraft.core.BlockPos(2, 40, 2));
        ClusterDragon eyrie = h.spawn(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), new net.minecraft.core.BlockPos(2, 70, 2));
        for (ClusterDragon d : new ClusterDragon[] {wild, eyrie}) {
            d.setPersistenceRequired();
            d.setFightOrigin(h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2)));
            d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
        }
        wild.setWild(1);
        h.assertTrue(Math.abs(wild.renderScale() - s) < 1e-4F && eyrie.renderScale() == 1.0F, "the scales are " + wild.renderScale() + " and " + eyrie.renderScale());
        h.assertTrue(Math.abs(wild.getBbWidth() - 16.0F * s) < 1e-3F && Math.abs(wild.getBbHeight() - 8.0F * s) < 1e-3F,
                "the wild dragon's own box is " + wild.getBbWidth() + " x " + wild.getBbHeight());
        h.assertTrue(eyrie.getBbWidth() == 16.0F && eyrie.getBbHeight() == 8.0F, "the portal dragon's box changed");
        h.runAfterDelay(3, () -> {
            var wp = wild.getSubEntities();
            var ep = eyrie.getSubEntities();
            // each dragon's boxes are measured from its own model, so they differ a little besides the scale
            for (int i = 0; i < wp.length; i++) {
                double w = wp[i].getBbWidth() / (ep[i].getBbWidth() * s), t = wp[i].getBbHeight() / (ep[i].getBbHeight() * s);
                h.assertTrue(w > 0.6 && w < 1.6 && t > 0.6 && t < 1.6,
                        "the wild " + wp[i].name + " " + i + " is " + wp[i].getBbWidth() + " x " + wp[i].getBbHeight() + ", far from " + s + " of " + ep[i].getBbWidth() + " x " + ep[i].getBbHeight());
            }
            // Vanilla's wings sit 4.5 blocks out to either side and 2 up, whatever the heading.
            for (var w : new net.minecraft.world.entity.boss.EnderDragonPart[] {wp[6], wp[7]}) {
                double out = Math.hypot(w.getX() - wild.getX(), w.getZ() - wild.getZ()), up = w.getY() - wild.getY();
                h.assertTrue(Math.abs(out - 4.5 * s) < 0.05 && Math.abs(up - 2.0 * s) < 0.05, "a wild wing sits " + out + " out and " + up + " up");
            }
            double eout = Math.hypot(ep[6].getX() - eyrie.getX(), ep[6].getZ() - eyrie.getZ());
            h.assertTrue(Math.abs(eout - 4.5) < 0.05, "the portal dragon's wing sits " + eout + " out");
            // Nothing of the wild dragon reaches past its scaled span: no part box pokes out further than a full-sized dragon's times the scale.
            double reach = 0;
            for (var part : wp) reach = Math.max(reach, part.getBoundingBox().getCenter().subtract(wild.position()).horizontalDistance());
            h.assertTrue(reach <= 9.0 * s + 0.1, "a wild part sits " + reach + " blocks out");
            // A hit on a part reaches the dragon.
            float hp = wild.getHealth();
            var p = h.makeMockServerPlayerInLevel();
            wp[2].hurt(h.getLevel().damageSources().playerAttack(p), 4.0F);
            p.discard();
            h.assertTrue(wild.getHealth() < hp, "a hit on its scaled body did not hurt it");
            wild.discard();
            eyrie.discard();
            h.succeed();
        });
    }

    /**
     * Both dragons have a box for each leg, and it is a blow at the body to strike one; standing, the legs' boxes reach from the ground up to the
     * body's and the head's is well over them (playtest 2026-12-27: its hitbox missed the legs). The boxes' ids follow its own, so clients hit the same ones.
     */
    @GameTest(template = "empty5", timeoutTicks = 160)
    public static void aStandingDragonsLegsCanBeHit(GameTestHelper h) {
        ClusterDragon[] two = new ClusterDragon[2];
        for (int i = 0; i < 2; i++) {
            ClusterDragon d = two[i] = h.spawn(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), new net.minecraft.core.BlockPos(2, 40 + 30 * i, 2));
            d.setPersistenceRequired();
            d.setFightOrigin(h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2)));
            if (i == 1) d.setWild(1);
            d.provoke(); // on its feet: a calm one may lie down
            d.neverStirForTests();
            d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        }
        h.runAfterDelay(40, () -> {
            var p = h.makeMockServerPlayerInLevel();
            for (ClusterDragon d : two) {
                String who = d.isWild() ? "the Ragwing" : "the Sovereign";
                float s = d.renderScale();
                var parts = d.getSubEntities();
                h.assertTrue(parts.length == io.github.rowena151.endoverhaul.dragon.DragonBoxes.Part.values().length, who + " has " + parts.length + " boxes");
                for (int i = 0; i < parts.length; i++) {
                    h.assertTrue(parts[i].getId() == d.getId() + 1 + i, who + "'s box " + i + " has the id " + parts[i].getId() + ", itself " + d.getId());
                    h.assertTrue(h.getLevel().getPartEntities().contains(parts[i]), who + "'s box " + i + " is not in the level");
                }
                var body = parts[2].getBoundingBox();
                for (int i = 8; i < 12; i++) {
                    var leg = parts[i].getBoundingBox();
                    h.assertTrue(Math.abs(leg.minY - d.getY()) < 0.4 && leg.maxY > body.minY, who + "'s leg " + i + " goes from " + (leg.minY - d.getY()) + " to " + (leg.maxY - d.getY())
                            + " up, its body from " + (body.minY - d.getY()) + ", " + d.stance() + " in " + d.getPhaseManager().getCurrentPhase().getPhase() + (d.calm() ? ", calm" : ", fighting"));
                }
                h.assertTrue(parts[0].getY(0.5) - d.getY() > 1.2 * s, who + "'s head box is " + (parts[0].getY(0.5) - d.getY()) + " up");
                // a leg is struck as the body is
                float hp = d.getHealth();
                parts[9].hurt(d.damageSources().playerAttack(p), 8.0F);
                float leg = hp - d.getHealth();
                d.invulnerableTime = 0;
                hp = d.getHealth();
                parts[2].hurt(d.damageSources().playerAttack(p), 8.0F);
                h.assertTrue(leg > 0 && Math.abs(leg - (hp - d.getHealth())) < 0.01F, who + " lost " + leg + " by its leg and " + (hp - d.getHealth()) + " by its body");
                d.discard();
            }
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }
}
