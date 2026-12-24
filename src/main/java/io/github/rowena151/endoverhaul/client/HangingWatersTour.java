package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gametest.HangingWatersSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Screenshot stops for the Hanging Waters (2026-12-22): the cairn lake from the air, below and inside, and two levels with a fall. Run with {@code scripts/tour.sh waters}. */
final class HangingWatersTour {
    private HangingWatersTour() {}

    private static HangingWaters.Cairn cairn;
    private static HangingWaters.Bell bell;
    private static BlockPos fall;
    private static int fallTop, fallBottom;

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        sink.add("waters-go", List.of("gamerule doDaylightCycle false", "gamemode spectator @s", "effect clear @s"), 40,
                () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("waters-load", List.of(), 1200, () -> {
            ClusterLattice l = EndLattice.get(server);
            cairn = HangingWatersSmoke.nearestCairn(l);
            fall = HangingWatersSmoke.nearest(l, 2, c -> c.falls() && c.upperDepth > 5 && c.depth > 4);
            HangingWaters.Column c = new HangingWaters.Column();
            io.github.rowena151.endoverhaul.worldgen.HangingWatersSource.waters(l).column(fall.getX(), fall.getZ(), c);
            fallTop = c.fallTop;
            fallBottom = c.fallBottom;
            look(server, end, cairn.x(), cairn.floor() + 8, cairn.z(), 40, -12);
        });
        sink.add("waters-fish", List.of(), 40, () -> {
            for (int i = 0; i < 60; i++) io.github.rowena151.endoverhaul.under.HangingWatersLife.trySpawnNear(end, new BlockPos(cairn.x(), cairn.floor() + 5, cairn.z()), i % 3 == 0, true);
            count(end, "spawned");
        });
        sink.add("waters-lake", List.of(), 200, () -> look(server, end, cairn.x(), cairn.floor() + 8, cairn.z(), 46, -11));
        sink.add("waters-near", List.of(), 200, () -> look(server, end, cairn.x(), cairn.floor() + 9, cairn.z(), 22, -15));
        sink.add("waters-below", List.of(), 200, () -> look(server, end, cairn.x(), cairn.floor() - 2, cairn.z(), 34, -53));
        sink.add("waters-cairn", List.of(), 200, () -> look(server, end, cairn.x(), cairn.floor() + 2, cairn.z(), 11, cairn.floor() + 6));
        sink.add("waters-cairn-urns", List.of(), 120, () -> look(server, end, cairn.x(), cairn.floor() + 1, cairn.z(), 3.5, cairn.floor() + 4));
        sink.add("waters-swim", List.of(), 200, () -> look(server, end, cairn.x() + 8, cairn.floor() + 3, cairn.z() + 8, 24, cairn.floor() + 4));
        sink.add("waters-life", List.of(), 40, () -> {
            count(end, "after the lake's stops");
            var near = end.getEntitiesOfClass(net.minecraft.world.entity.animal.WaterAnimal.class, new net.minecraft.world.phys.AABB(new BlockPos(cairn.x(), cairn.floor(), cairn.z())).inflate(90, 40, 90));
            if (!near.isEmpty()) {
                var f = near.get(0);
                int most = -1;
                for (var a : near) {
                    int n = (int) near.stream().filter(b -> b.distanceTo(a) < 7).count();
                    if (n > most) {
                        most = n;
                        f = a;
                    }
                }
                look(server, end, f.getX(), f.getY(), f.getZ(), 5, f.getY() + 0.7);
            }
        });
        // froglights adrift on the lake: their light falling down through it, from the side and from right below
        for (int k = 0; k < 2; k++) {
            boolean under = k == 1;
            sink.add(under ? "waters-lamp-under" : "waters-lamp", List.of(), 200, () -> {
                BlockPos at = null;
                for (BlockPos p : BlockPos.betweenClosed(cairn.x() - 60, cairn.floor() + 6, cairn.z() - 60, cairn.x() + 60, cairn.floor() + 12, cairn.z() + 60))
                    if (end.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get()) && end.getBlockState(p.above()).isAir() && end.getFluidState(p.below(5)).isSource()
                            && (at == null || p.distSqr(new BlockPos(cairn.x(), p.getY(), cairn.z())) < at.distSqr(new BlockPos(cairn.x(), p.getY(), cairn.z())))) at = p.immutable();
                EndOverhaul.LOGGER.info("TOUR waters lamp {}", at);
                if (at != null) look(server, end, at.getX() + 0.5, at.getY() - 4, at.getZ() + 0.5, under ? 4 : 13, at.getY() - (under ? 8 : 5));
            });
        }
        // an air bell: from the air, from the water before its door, from under it, and from its ledge
        sink.add("waters-bell-load", List.of(), 900, () -> {
            bell = HangingWatersSmoke.nearestBell(EndLattice.get(server));
            look(server, end, bell.x(), bell.air(), bell.z(), 26, bell.crown() + 9);
        });
        sink.add("waters-bell-out", List.of(), 200, () -> look(server, end, bell.x(), bell.air(), bell.z(), 22, bell.crown() + 7));
        sink.add("waters-bell-door", List.of(), 200, () -> from(server, end, Math.cos(bell.door() + 0.3) * 16, bell.air() - 3, Math.sin(bell.door() + 0.3) * 16, bell.air() - 2));
        sink.add("waters-bell-under", List.of(), 200, () -> from(server, end, Math.cos(bell.door()) * 3, bell.mouth() - 1, Math.sin(bell.door()) * 3, bell.air() + 3));
        sink.add("waters-bell-in", List.of(), 200, () -> from(server, end, Math.cos(bell.door()) * 3, bell.air() + 0.6, Math.sin(bell.door()) * 3, bell.air() + 0.4));
        // reef heads: two with shelves and two rings, from the open water beside them
        HangingWaters.Head[] heads = new HangingWaters.Head[4];
        for (int k = 0; k < heads.length; k++) {
            int n = k;
            sink.add("waters-head-" + (k < 2 ? "shelves" : "ring") + k % 2, List.of(), 500, () -> {
                if (heads[n] == null) heads(EndLattice.get(server), heads);
                HangingWaters.Head h = heads[n];
                if (h == null) return;
                EndOverhaul.LOGGER.info("TOUR waters {}", h);
                double a = h.turn() + Math.PI / 2, mid = (h.low() + h.high() + 1) / 2.0;
                if (h.ring()) aim(server, end, h.x() + 0.5 + Math.cos(a) * 13, mid + 0.5, h.z() + 0.5 + Math.sin(a) * 13, h.x() + 0.5, mid, h.z() + 0.5);
                else look(server, end, h.x() + 0.5, mid, h.z() + 0.5, 14, mid + 1);
            });
        }
        // the water kin: each called up where it can be seen, then looked at from close by
        for (var kind : io.github.rowena151.endoverhaul.waterkin.WaterKinSpawner.kinds()) {
            String name = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(kind.type()).getPath();
            sink.add("waters-kin-" + name + "-go", List.of("effect give @s night_vision infinite 0 true"), 60, () -> {
                for (int i = 0; i < 80; i++) io.github.rowena151.endoverhaul.waterkin.WaterKinSpawner.trySpawnNear(end, new BlockPos(cairn.x(), cairn.floor() + 5, cairn.z()), kind, true);
                close(server, end, kind.type());
            });
            sink.add("waters-kin-" + name, List.of(), 40, () -> close(server, end, kind.type()));
            sink.add("waters-kin-" + name + "-later", List.of("effect clear @s"), 140, () -> close(server, end, kind.type()));
        }
        sink.add("waters-kin-count", List.of(), 40, () -> count(end, "with the kin"));
        sink.add("waters-fall-load", List.of(), 900, () -> look(server, end, fall.getX(), (fallTop + fallBottom) / 2.0, fall.getZ(), 22, (fallTop + fallBottom) / 2.0));
        sink.add("waters-fall", List.of(), 200, () -> look(server, end, fall.getX(), (fallTop + fallBottom) / 2.0, fall.getZ(), 16, (fallTop + fallBottom) / 2.0 + 1));
        sink.add("waters-two", List.of(), 200, () -> look(server, end, fall.getX(), -32, fall.getZ(), 60, -11));
    }

    private static void heads(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, HangingWaters.Head[] at) {
        HangingWaters w = io.github.rowena151.endoverhaul.worldgen.HangingWatersSource.waters(l);
        HangingWaters.Bell near = HangingWatersSmoke.nearestBell(l);
        int q = w.settings().headCell(), ox = Math.floorDiv(near.x(), q), oz = Math.floorDiv(near.z(), q);
        for (int r = 0; r < 30; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    HangingWaters.Head h = Math.max(Math.abs(dx), Math.abs(dz)) == r ? w.head(ox + dx, oz + dz) : null;
                    if (h == null) continue;
                    int i = h.ring() ? 2 : 0;
                    if (at[i] == null) at[i] = h;
                    else if (at[i + 1] == null) at[i + 1] = h;
                }
    }

    private static void aim(MinecraftServer server, ServerLevel end, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        server.getPlayerList().getPlayers().get(0).teleportTo(end, x, y - 1.62, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    /** Looks at one of {@code type} near the cairn from a few blocks off; the same one each time. */
    private static void close(MinecraftServer server, ServerLevel end, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Entity> type) {
        var all = end.getEntities(type, new net.minecraft.world.phys.AABB(new BlockPos(cairn.x(), cairn.floor(), cairn.z())).inflate(100, 50, 100), net.minecraft.world.entity.Entity::isAlive);
        EndOverhaul.LOGGER.info("TOUR waters {}: {}, {} in water", type, all.size(), all.stream().filter(net.minecraft.world.entity.Entity::isInWater).count());
        // the one with the most open water round it holds still for its picture
        net.minecraft.world.entity.Entity star = null;
        long most = -1;
        for (var e : all) {
            long open = BlockPos.betweenClosedStream(e.blockPosition().offset(-4, -2, -4), e.blockPosition().offset(4, 3, 4)).filter(p -> end.getBlockState(p).is(net.minecraft.world.level.block.Blocks.WATER)).count();
            if (((net.minecraft.world.entity.Mob) e).isNoAi()) open += 10000;
            if (open > most) {
                most = open;
                star = e;
            }
        }
        if (star == null) return;
        ((net.minecraft.world.entity.Mob) star).setNoAi(true);
        look(server, end, star.getX(), star.getY() + star.getBbHeight() / 2, star.getZ(), 2.6 + star.getBbHeight(), star.getY() + star.getBbHeight() / 2 + 0.7);
    }

    /** The few Void Tendrils under ordinary islands: each clump from close by and its island from further off. Run with {@code scripts/tour.sh stray}. */
    static void stray(MinecraftServer server, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        List<BlockPos> clumps = new java.util.concurrent.CopyOnWriteArrayList<>();
        sink.add("stray-go", List.of("gamerule doDaylightCycle false", "gamemode spectator @s", "effect clear @s"), 40, () -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true);
            clumps.addAll(io.github.rowena151.endoverhaul.gametest.StrayTendrilsSmoke.find(end, EndLattice.get(server), 80, new int[1]));
        });
        for (int i = 0; i < 3; i++) {
            int k = i;
            sink.add("stray-far-" + i, List.of(), 700, () -> at(server, end, clumps, k, 55, 14));
            sink.add("stray-near-" + i, List.of(), 100, () -> at(server, end, clumps, k, 13, 7));
        }
    }

    private static void at(MinecraftServer server, ServerLevel end, List<BlockPos> clumps, int k, double r, double below) {
        if (k >= clumps.size()) return;
        BlockPos p = clumps.get(k);
        look(server, end, p.getX() + 0.5, p.getY() - 2, p.getZ() + 0.5, r, p.getY() - below);
    }

    /** How many of the lake's fish and squid there are, and how many swim in water: they should stay in it. */
    private static void count(ServerLevel end, String when) {
        var all = end.getEntitiesOfClass(net.minecraft.world.entity.animal.WaterAnimal.class, new net.minecraft.world.phys.AABB(new BlockPos(cairn.x(), cairn.floor(), cairn.z())).inflate(120, 60, 120));
        EndOverhaul.LOGGER.info("TOUR waters {}: {} fish and squid, {} in water", when, all.size(), all.stream().filter(net.minecraft.world.entity.Entity::isInWater).count());
    }

    /** Looks at (x, y, z) from {@code r} blocks off at height {@code eyeY}, from the bearing with the longest clear view. */
    private static void look(MinecraftServer server, ServerLevel end, double x, double y, double z, double r, double eyeY) {
        double best = -1, bx = x + r, bz = z;
        for (int k = 0; k < 48; k++) {
            double a = k * Math.PI / 24, ex = x + Math.cos(a) * r, ez = z + Math.sin(a) * r, seen = 0;
            for (int s = -3; s <= 3; s++)
                for (double t = 0; t < 1.6; t += 0.04) {
                    double b = a + Math.PI + s * 0.12, px = ex + Math.cos(b) * r * t, pz = ez + Math.sin(b) * r * t;
                    if (end.getBlockState(BlockPos.containing(px, eyeY + (y - eyeY) * t, pz)).isSolidRender(end, BlockPos.ZERO)) break;
                    seen += t < 1 ? 1 : 0.3;
                }
            if (seen > best) {
                best = seen;
                bx = ex;
                bz = ez;
            }
        }
        double dx = x - bx, dy = y - eyeY, dz = z - bz;
        EndOverhaul.LOGGER.info("TOUR waters eye {} {} {}", (int) bx, (int) eyeY, (int) bz);
        server.getPlayerList().getPlayers().get(0).teleportTo(end, bx, eyeY - 1.62, bz, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    /** From a point beside the bell's middle, looking at the middle at height {@code atY}. */
    private static void from(MinecraftServer server, ServerLevel end, double dx, double eyeY, double dz, double atY) {
        server.getPlayerList().getPlayers().get(0).teleportTo(end, bell.x() + 0.5 + dx, eyeY - 1.62, bell.z() + 0.5 + dz,
                (float) Math.toDegrees(Math.atan2(dx, -dz)), (float) -Math.toDegrees(Math.atan2(atY - eyeY, Math.hypot(dx, dz))));
    }
}
