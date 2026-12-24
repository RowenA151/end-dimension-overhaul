package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithPath;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.skylife.BroodWatch;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** How the sky's creatures meet (docs/22), filmed in the open air (see {@link FilmTour}): {@code scripts/film.sh sky-shelter sky-bow sky-mob}. */
final class FilmSky {
    private FilmSky() {}

    private static final Vec3 AIR = new Vec3(FilmTour.X, 380, FilmTour.Z);

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (wants(onlys, "shelter")) shelter(end, sink);
        if (wants(onlys, "bow")) bow(end, sink);
        if (wants(onlys, "mob")) mob(end, sink);
        if (wants(onlys, "train")) train(end, sink);
        if (wants(onlys, "slip")) slip(end, sink);
    }

    private static boolean wants(List<String> onlys, String name) {
        return onlys.stream().anyMatch(o -> ("film-sky-" + name + "-").startsWith(o));
    }

    private static String camera(double dx, double dy, double dz) {
        Vec3 at = AIR.add(dx, dy, dz);
        return FilmTour.END + "tp @s " + at.x + " " + at.y + " " + at.z + " 0 0";
    }

    private static <T extends Mob> T bring(ServerLevel end, String type, Vec3 at) {
        @SuppressWarnings("unchecked") T m = (T) FilmTour.bring(end, "endoverhaul:" + type, "", at.x, at.z, 0);
        m.moveTo(at.x, at.y, at.z, 0, 0);
        return m;
    }

    private static void clear(ServerLevel end) {
        FilmTour.cut();
        FilmTour.strike(end);
    }

    /** A dragon comes for a school of Moonfish: they hide under a giant Puffwisp, and it pulls out. */
    private static void shelter(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-sky-shelter-set", List.of("tick rate 20", "effect clear @s", camera(6, 2, -30)), 60, () -> clear(end));
        SkyDragon[] d = {null};
        sink.add("film-sky-shelter-roll", List.of("tick rate 10"), 20, () -> {
            Puffwisp giant = bring(end, "puffwisp", AIR.add(12, 0, 0));
            giant.makeGiant(7);
            giant.setSkyHome(io.github.rowena151.endoverhaul.skylife.SkyHome.at(giant.position(), 4, 4));
            Skyfish.place(end, Skyfish.type(Skyfish.Species.MOONFISH), Skyfish.Species.MOONFISH, AIR, 9);
            FilmTour.fixed = AIR.add(8, 1, 0);
            d[0] = bring(end, "sky_dragon", AIR.add(-70, 16, 20));
            d[0].keepTo(BlockPos.containing(AIR.subtract(0, 40, 0)), 0);
            d[0].soar();
        });
        sink.add("film-sky-shelter-play", List.of(), 40, () -> FilmTour.roll("sky-shelter"));
        sink.add("film-sky-shelter-hunt", List.of(), 260, () -> d[0].goFeed(end));
        sink.add("film-sky-shelter-cut", List.of("tick rate 20"), 5, FilmSky::done);
    }

    /** Skyrays before a Lith's bow, from its deck and from beside it. */
    private static void bow(ServerLevel end, VisualPassTour.Sink sink) {
        LithLanes.Lane[] lane = {null};
        Lith[] lith = {null};
        sink.add("film-sky-bow-set", List.of("tick rate 20", camera(0, 8, -20)), 60, () -> clear(end));
        sink.add("film-sky-bow-roll", List.of(), 260, () -> {
            long now = end.getGameTime();
            lane[0] = LithLanes.get(end).add(AIR.add(-60, 0, 0), AIR.add(90, 0, 0), LithVariant.BARE, (float) EndOverhaulConfig.lithHealth(), now - Lith.GROW_TICKS);
            lane[0].held = now - LithPath.clockFor(lane[0].length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.1, true);
            lith[0] = LithManager.spawn(end, lane[0], now, false);
            Skyfish.place(end, Skyfish.type(Skyfish.Species.SKYRAY), Skyfish.Species.SKYRAY, lith[0].position().add(14, 8, 20), 11);
        });
        for (int i = 0; i < 40; i++) {
            boolean deck = i < 24;
            int n = i;
            sink.add("film-sky-bow-play", List.of("tick rate 10"), 5, () -> {
                if (n == 0) FilmTour.roll("sky-bow");
                Vec3 l = lith[0].position(), at = deck ? l.add(-1.5, lith[0].getBbHeight() + 1.2, 0) : l.add(8, 9, -24);
                FilmTour.fixed = l.add(deck ? 20 : 9, 2, 0);
                for (var p : end.players()) p.teleportTo(end, at.x, at.y, at.z, 0, 0);
            });
        }
        sink.add("film-sky-bow-cut", List.of("tick rate 20"), 5, () -> {
            LithLanes.get(end).removeLane(lane[0].id);
            done();
        });
    }

    /** Wyrms fly at a Veilwing until it goes. */
    private static void mob(ServerLevel end, VisualPassTour.Sink sink) {
        SkyDragon[] d = {null};
        Wyrm[] w = new Wyrm[4];
        sink.add("film-sky-mob-set", List.of("tick rate 20", camera(0, 2, 0)), 60, () -> clear(end));
        sink.add("film-sky-mob-roll", List.of("tick rate 10"), 30, () -> {
            d[0] = bring(end, "sky_dragon", AIR.add(0, 8, 26));
            d[0].keepTo(BlockPos.containing(AIR.subtract(0, 10, 0)), 0);
            d[0].soar();
            for (int i = 0; i < w.length; i++) w[i] = bring(end, "wyrm", AIR.add(-16 + i * 9, -3, 8 + i * 3));
            FilmTour.follow(d[0]);
        });
        sink.add("film-sky-mob-play", List.of(), 420, () -> {
            FilmTour.roll("sky-mob");
            for (Wyrm x : w) BroodWatch.set(x, d[0]);
        });
        sink.add("film-sky-mob-cut", List.of("tick rate 20"), 5, FilmSky::done);
    }

    /** An Elder Wyrm on its rounds, and Wyrms that fall in beside it. */
    private static void train(ServerLevel end, VisualPassTour.Sink sink) {
        sink.add("film-sky-train-set", List.of("tick rate 20", camera(0, 6, -26)), 60, () -> clear(end));
        sink.add("film-sky-train-roll", List.of("tick rate 10"), 60, () -> {
            var elder = bring(end, "elder_wyrm", AIR);
            for (int i = 0; i < 5; i++) bring(end, "wyrm", AIR.add(-14 + i * 7, i % 2 * 3, 14 + i % 3 * 4));
            FilmTour.follow(elder);
        });
        sink.add("film-sky-train-play", List.of(), 400, () -> FilmTour.roll("sky-train"));
        sink.add("film-sky-train-cut", List.of("tick rate 20"), 5, FilmSky::done);
    }

    /** A hunting Veilwing rolls away from under an arrow. */
    private static void slip(ServerLevel end, VisualPassTour.Sink sink) {
        SkyDragon[] d = {null};
        sink.add("film-sky-slip-set", List.of("tick rate 20", camera(0, -8, 0)), 60, () -> clear(end));
        sink.add("film-sky-slip-roll", List.of("tick rate 10"), 30, () -> {
            var cow = bring(end, "scutter", AIR.add(0, -10, 0));
            cow.setNoAi(true);
            cow.setNoGravity(true);
            cow.setInvulnerable(true);
            d[0] = bring(end, "sky_dragon", AIR.add(0, 6, 24));
            d[0].keepTo(BlockPos.containing(AIR.subtract(0, 10, 0)), 0);
            d[0].soar();
            d[0].hunt(cow);
            FilmTour.follow(d[0]);
        });
        for (int i = 0; i < 12; i++) {
            int n = i;
            sink.add("film-sky-slip-play", List.of(), 25, () -> {
                if (n == 0) FilmTour.roll("sky-slip");
                var arrow = new net.minecraft.world.entity.projectile.Arrow(net.minecraft.world.entity.EntityType.ARROW, end);
                Vec3 from = AIR.add(0, -8, 0), mid = d[0].getBoundingBox().getCenter();
                arrow.setPos(from);
                arrow.setNoGravity(true);
                arrow.setDeltaMovement(mid.add(d[0].getDeltaMovement().scale(from.distanceTo(mid) / 3)).subtract(from).normalize().scale(3));
                end.addFreshEntity(arrow);
            });
        }
        sink.add("film-sky-slip-cut", List.of("tick rate 20"), 5, FilmSky::done);
    }

    private static void done() {
        FilmTour.fixed = null;
        FilmTour.cut();
    }
}
