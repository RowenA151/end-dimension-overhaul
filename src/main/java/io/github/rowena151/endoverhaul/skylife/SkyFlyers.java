package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The groups the sky spawner brings in the open air, each to a patch of its own: skyfish schools, Onlooker flocks, Puffwisp drifts. */
public final class SkyFlyers {
    private SkyFlyers() {}

    public static void register() {
        kind("skyray", ModSkyfish.SKYRAY, SkyFlyersConfig.SKYRAYS, 5, 3)
                .keepingUp().counting(SkyFlyers::resident).placedBy((level, near, at, n) -> Skyfish.place(level, ModSkyfish.SKYRAY.get(), Skyfish.Species.SKYRAY, at, n));
        kind("moonfish", ModSkyfish.MOONFISH, SkyFlyersConfig.MOONFISH, 5, 3)
                .keepingUp().counting(SkyFlyers::resident).placedBy((level, near, at, n) -> Skyfish.place(level, ModSkyfish.MOONFISH.get(), Skyfish.Species.MOONFISH, at, n));
        kind("skylance", ModSkyfish.SKYLANCE, SkyFlyersConfig.SKYLANCES, 5, 3)
                .keepingUp().counting(SkyFlyers::resident).placedBy((level, near, at, n) -> Skyfish.place(level, ModSkyfish.SKYLANCE.get(), Skyfish.Species.SKYLANCE, at, n));
        kind("onlooker_flock", ModOnlookers.ONLOOKER, SkyFlyersConfig.ONLOOKERS, 6, 3).counting(m -> m instanceof Onlooker o && o.skyHome() != null)
                .placedBy((level, near, at, n) -> flock(level, at, n));
        kind("puffwisp_drift", ModPuffwisps.PUFFWISP, SkyFlyersConfig.PUFFWISPS, 6, 7).counting(m -> m instanceof Puffwisp w && w.skyHome() != null && !w.isPersistenceRequired() && !w.isLeashed())
                .placedBy((level, near, at, n) -> drift(level, at, n));
    }

    /** A wild fish with a patch of its own: those passing on a migration (migration/) leave its room alone. */
    private static boolean resident(Mob m) {
        return !m.isPersistenceRequired() && m instanceof Skyfish f && !f.migrating();
    }

    private static SkySpawner.Kind kind(String id, Supplier<? extends EntityType<? extends Mob>> type, SkyFlyersConfig.Spawns s, double w, double h) {
        return SkySpawner.register(SkySpawner.kind(id, type).in(SkyLayout.Biome.STARWARD_SHOALS, s::capShoals).in(SkyLayout.Biome.HALO, s::capHalo)
                .in(SkyLayout.Biome.WYRM_CRADLE, s::capCradle).in(SkyLayout.Biome.HIGH_ROOST, s::capRoost).in(SkyLayout.Biome.MOULT, s::capMoult).every(s::interval, s::chance)
                .distance(s::min, s::max, false).count(s::countMin, s::countMax).air(() -> w, () -> h).clearOfPerch());
    }

    /** A flock of Onlookers round {@code at}: small eyes, and one full-size among them. Public for tests. */
    public static List<Onlooker> flock(ServerLevel level, Vec3 at, int n) {
        var r = level.random;
        SkyFlyersConfig.Spawns s = SkyFlyersConfig.ONLOOKERS;
        SkyHome home = SkyHome.at(at, s.radius(), s.height());
        double phase = r.nextDouble() * Math.PI * 2, lo = SkyFlyersConfig.eyeScaleMin(), hi = Math.max(lo, SkyFlyersConfig.eyeScaleMax());
        List<Onlooker> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            // The great eye in the middle, the small ones round it.
            double a = i * Math.PI * 2 / Math.max(1, n - 1), d = i == 0 ? 0 : 3.2 + r.nextDouble() * 2;
            Vec3 off = new Vec3(Math.cos(a) * d, i == 0 ? 0 : r.nextDouble() * 3 - 1.5, Math.sin(a) * d);
            Onlooker o = SkySpawner.add(level, ModOnlookers.ONLOOKER.get(), at.add(off));
            if (o == null) continue;
            o.setSkyHome(home, phase, off);
            var size = o.getAttribute(Attributes.SCALE);
            if (size != null && !out.isEmpty()) {
                size.setBaseValue(lo + r.nextDouble() * (hi - lo));
                o.refreshDimensions();
            }
            out.add(o);
        }
        return out;
    }

    /** A drift of Puffwisps round {@code at}, most with a giant or two. Public for tests. */
    public static List<Puffwisp> drift(ServerLevel level, Vec3 at, int n) {
        return drift(level, at, n, level.random.nextDouble() < SkyFlyersConfig.giantChance() ? 1 + level.random.nextInt(SkyFlyersConfig.giantsMax()) : 0);
    }

    /** {@code giants} of them giants, a second one and on only where there is open air for it beside the first. */
    public static List<Puffwisp> drift(ServerLevel level, Vec3 at, int n, int giants) {
        var r = level.random;
        SkyFlyersConfig.Spawns s = SkyFlyersConfig.PUFFWISPS;
        SkyHome home = SkyHome.at(at, s.radius(), s.height());
        List<Puffwisp> out = new ArrayList<>();
        double turn = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            // Plain ones anywhere in the group's air; round a giant, in a ring clear of its sac.
            double a = i * Math.PI * 2 / Math.max(1, n - 1), d = 7 + r.nextDouble() * 4;
            boolean giant = i < giants;
            Vec3 spot = giants == 0 ? SkySpawner.jitter(r, at, 6, 4) : i == 0 ? at.add(0, -4, 0) : at.add(Math.cos(a) * d, r.nextDouble() * 8 - 4, Math.sin(a) * d);
            if (giant && i > 0) {
                double b = turn + i * 2.4;
                Vec3 beside = at.add(Math.cos(b) * 20, r.nextDouble() * 12 - 10, Math.sin(b) * 20);
                var air = net.minecraft.world.phys.AABB.ofSize(beside.add(0, 6, 0), 12, 14, 12);
                giant = level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(beside)) && level.hasChunksAt(net.minecraft.core.BlockPos.containing(air.getMinPosition()), net.minecraft.core.BlockPos.containing(air.getMaxPosition())) && SkySpawner.clear(level, air);
                if (giant) spot = beside;
            }
            Puffwisp w = SkySpawner.add(level, ModPuffwisps.PUFFWISP.get(), spot);
            if (w == null) continue;
            w.setSkyHome(home);
            double lo = giant ? SkyFlyersConfig.giantScaleMin() : SkyFlyersConfig.wispScaleMin(), hi = Math.max(lo, giant ? SkyFlyersConfig.giantScaleMax() : SkyFlyersConfig.wispScaleMax());
            double scale = lo + r.nextDouble() * (hi - lo);
            var size = w.getAttribute(Attributes.SCALE);
            if (giant) w.makeGiant(scale);
            else if (size != null) {
                size.setBaseValue(scale);
                w.refreshDimensions();
            }
            out.add(w);
        }
        return out;
    }
}
