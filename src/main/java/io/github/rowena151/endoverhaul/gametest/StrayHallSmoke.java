package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.LocateDoorways;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModStray;
import io.github.rowena151.endoverhaul.stray.StrayLayout;
import io.github.rowena151.endoverhaul.stray.StraySkin;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's look at the stray doorways: how rare they are, the nearest of each cave as generated, and the hall behind it. */
final class StrayHallSmoke {
    private StrayHallSmoke() {}

    /** Doorways of each cave looked at ({@code -Dendoverhaul.strayDoors} for a wider look). */
    private static final int EACH = Integer.getInteger("endoverhaul.strayDoors", 3);

    static void check(ServerLevel end, ClusterLattice l) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), range = 16000;
        BlockPos from = new BlockPos(c0.centerX() * e, 80, c0.centerZ() * e);
        List<LocateDoorways.Place> all = LocateDoorways.find(sites, from, range, Integer.MAX_VALUE);
        List<String> bad = new ArrayList<>();
        int caves = 0, doors = 0;
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Kind kind = sites.kinds().get(k);
            if (StraySkin.of(kind.id()) == null) continue;
            int cell = kind.cell(), n = range / cell + 1, cx = Math.floorDiv(from.getX(), cell), cz = Math.floorDiv(from.getZ(), cell), here = 0;
            for (int i = cx - n; i <= cx + n; i++)
                for (int j = cz - n; j <= cz + n; j++) {
                    CaveSites.Site s = sites.site(k, i, j);
                    if (s != null && Math.hypot(s.x() - from.getX(), s.z() - from.getZ()) <= range) here++;
                }
            List<LocateDoorways.Place> own = all.stream().filter(p -> p.site().kind() == kind).toList();
            caves += here;
            doors += own.size();
            EndOverhaul.LOGGER.info("SMOKE stray doorways: {} of {} {} within {} hold one, the nearest {} away", own.size(), here, kind.id(), range,
                    own.isEmpty() ? "none" : (int) Math.sqrt(own.get(0).pos().distSqr(from)));
            if (own.isEmpty()) {
                if (here > 60) bad.add("none of " + here + " " + kind.id() + " holds a doorway");
                continue;
            }
            String why = null;
            for (LocateDoorways.Place p : own.subList(0, Math.min(EACH, own.size()))) {
                String w = look(end, p);
                EndOverhaul.LOGGER.info("SMOKE stray doorway in {} at {}: {}", kind.id(), p.pos().toShortString(), w == null ? "whole" : w);
                if (w != null) why = kind.id() + " at " + p.pos().toShortString() + ": " + w;
            }
            if (why != null) bad.add(why);
        }
        double share = doors / (double) Math.max(1, caves);
        EndOverhaul.LOGGER.info("SMOKE stray doorways: {} in {} caves within {} blocks ({}); the nearest at {}", doors, caves, range, share, all.isEmpty() ? null : all.get(0).pos());
        if (caves > 200 && (share < StrayHallConfig.chance() * 0.5 || share > StrayHallConfig.chance() * 1.3)) bad.add("a share of " + share + " of the caves hold a doorway, planned " + StrayHallConfig.chance());
        // the nearest as it was rolled, the next with everything a hall can have; -Dendoverhaul.strays=N for more of them, in turn
        for (int n = 0; n < Math.min(Integer.getInteger("endoverhaul.strays", 2), all.size()); n++) {
            LocateDoorways.Place p = all.get(n);
            for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) end.getChunk((p.pos().getX() >> 4) + cx, (p.pos().getZ() >> 4) + cz, ChunkStatus.FULL, true);
            BlockPos foot = foot(end, p);
            if (foot != null) {
                ServerPlayer fp = player(end);
                try {
                    long t = System.nanoTime();
                    if (n % 2 == 1) io.github.rowena151.endoverhaul.stray.StrayHalls.halls(end.getServer()).indexOf(end, foot,
                            new StrayLayout.Shape(StrayHallConfig.shape(0).arena(), StrayLayout.Shape.WAYS, StrayLayout.Shape.SIDES, StrayLayout.Shape.ARENAS));
                    int i = StrayHallChecks.walk(end, foot, fp);
                    StrayHallChecks.require(io.github.rowena151.endoverhaul.stray.StrayHalls.halls(end.getServer()).hall(i).skin() == StraySkin.of(p.site().kind().id()), "the hall is not of its cave");
                    EndOverhaul.LOGGER.info("SMOKE strayed hall {} walked from {} in {} ms", i, foot.toShortString(), (System.nanoTime() - t) / 1000000);
                } finally {
                    end.getServer().getPlayerList().remove(fp);
                }
            }
        }
        if (!bad.isEmpty()) throw new IllegalStateException(String.join("; ", bad));
    }

    private static ServerPlayer player(ServerLevel end) {
        var server = end.getServer();
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "strayed"), false);
        var fp = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, fp, cookie);
        fp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        return fp;
    }

    /** The foot of the generated doorway, or null. */
    private static BlockPos foot(ServerLevel end, LocateDoorways.Place p) {
        for (int y = p.pos().getY() - 7; y <= p.pos().getY() + 7; y++) if (end.getBlockState(p.pos().atY(y)).is(ModStray.STRAY_DOOR.get())) return p.pos().atY(y);
        return null;
    }

    /** What is wrong with a doorway as generated, or null. */
    private static String look(ServerLevel end, LocateDoorways.Place p) {
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) end.getChunk((p.pos().getX() >> 4) + cx, (p.pos().getZ() >> 4) + cz, ChunkStatus.FULL, true);
        BlockPos foot = foot(end, p);
        if (foot == null) return "no doorway was built";
        Direction face = p.door().face(), right = face.getClockWise();
        for (int side = -1; side <= 1; side++)
            for (int up = 0; up < 3; up++) {
                BlockPos at = foot.relative(right, side).above(up);
                if (!end.getBlockState(at).is(ModStray.STRAY_DOOR.get())) return "its opening is broken at " + at.toShortString() + " by " + end.getBlockState(at);
                if (!end.getBlockState(at.relative(face.getOpposite())).isSolid()) return "nothing behind it at " + at.toShortString() + " but " + end.getBlockState(at.relative(face.getOpposite())) + " (faces " + face + ")";
                for (int out = 1; out <= 2; out++)
                    if (up < 2 && !end.getBlockState(at.relative(face, out)).getCollisionShape(end, at.relative(face, out)).isEmpty())
                        return "the way in is shut at " + at.relative(face, out).toShortString() + " by " + end.getBlockState(at.relative(face, out));
            }
        for (int out = 1; out <= 3; out++) if (!end.getBlockState(foot.relative(face, out).below()).isSolid()) return "no floor before it at " + foot.relative(face, out).below().toShortString();
        // no crystal's field over the last steps: whoever walks to it would fall up past it (blocks, not points of interest: a chunk's come a tick later)
        int wide = (int) Math.ceil(Math.max(GravityConfig.grownWidth(true), GravityConfig.grownWidth(false))) + 5, deep = (int) Math.ceil(Math.max(GravityConfig.grownLength(true), GravityConfig.grownLength(false)));
        for (int cx = foot.getX() - wide >> 4; cx <= foot.getX() + wide >> 4; cx++) for (int cz = foot.getZ() - wide >> 4; cz <= foot.getZ() + wide >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        for (BlockPos q : BlockPos.betweenClosed(foot.offset(-wide, -(int) GravityConfig.ceilingReach(), -wide), foot.offset(wide, deep, wide))) {
            BlockState b = end.getBlockState(q);
            if (!b.is(ModGravity.UPFALL_CLUSTER.get())) continue;
            for (int out = 1; out <= 5; out++)
                if (Upfall.holds(end, q, b, foot.relative(face, out).getCenter())) return "the crystal at " + q.toShortString() + " pulls whoever walks to it off the ground, " + out + " blocks out";
        }
        int far = walk(end, foot.relative(face, 2), 9);
        return far < 9 ? "no way to walk to it from more than " + far + " blocks off" : null;
    }

    /** From how far off (blocks sideways, at most {@code enough}) one may walk to a spot: a block up, three down, no jumps over gaps. Found walking backwards. */
    private static int walk(ServerLevel end, BlockPos from, int enough) {
        var open = new java.util.ArrayDeque<BlockPos>(List.of(from));
        var seen = new java.util.HashSet<BlockPos>(open);
        int far = 0;
        while (!open.isEmpty() && seen.size() < 4000 && far < enough) {
            BlockPos p = open.poll();
            far = Math.max(far, (int) Math.hypot(p.getX() - from.getX(), p.getZ() - from.getZ()));
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int up = -1; up <= 3; up++) { // the step to p from q
                    BlockPos q = p.relative(d).above(up);
                    if (!free(end, q) || !free(end, q.above()) || up < 0 && !free(end, q.above(2)) || up > 0 && !clear(end, p, up)) continue;
                    if (free(end, q.below()) && end.getFluidState(q.below()).isEmpty()) continue;
                    if (seen.add(q)) open.add(q);
                }
        }
        return Math.min(far, enough);
    }

    /** Nothing in the way of a drop of {@code down} blocks to {@code p}, for a player two blocks tall. */
    private static boolean clear(ServerLevel end, BlockPos p, int down) {
        for (int y = 2; y < down + 2; y++) if (!free(end, p.above(y))) return false;
        return true;
    }

    private static boolean free(ServerLevel end, BlockPos p) {
        return end.getBlockState(p).getCollisionShape(end, p).isEmpty();
    }
}
