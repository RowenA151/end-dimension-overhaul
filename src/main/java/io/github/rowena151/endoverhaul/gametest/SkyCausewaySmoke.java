package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The causeways of a generated High Roost (docs/22): each is crossed on foot both ways, in the real blocks. */
final class SkyCausewaySmoke {
    private SkyCausewaySmoke() {}

    static void check(ServerLevel end, ClusterLattice l, Cluster spawn) {
        SkyLayout.Roost r = SkyLayout.roost(l, SkyConfig.layout(), spawn);
        if (r.links().isEmpty()) throw new IllegalStateException("the spawn Roost has no causeways");
        List<String> shut = new ArrayList<>();
        for (SkyLayout.Link k : r.links()) {
            int x0 = Math.min(k.a().x() - k.a().radius(), k.b().x() - k.b().radius()) - 8, x1 = Math.max(k.a().x() + k.a().radius(), k.b().x() + k.b().radius()) + 8;
            int z0 = Math.min(k.a().z() - k.a().radius(), k.b().z() - k.b().radius()) - 8, z1 = Math.max(k.a().z() + k.a().radius(), k.b().z() + k.b().radius()) + 8;
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            FootPath feet = new FootPath(end);
            FootPath.Spot a = ground(end, k.a()), b = ground(end, k.b());
            if (a == null || b == null) shut.add("nowhere to stand on " + (a == null ? k.a() : k.b()));
            else {
                if (feet.find(a, b.block(), s -> s.block().distManhattan(b.block()) <= 1, 60_000).path() == null) shut.add("no way from " + a.block().toShortString() + " to " + b.block().toShortString());
                if (feet.find(b, a.block(), s -> s.block().distManhattan(a.block()) <= 1, 60_000).path() == null) shut.add("no way from " + b.block().toShortString() + " to " + a.block().toShortString());
            }
        }
        EndOverhaul.LOGGER.info("SMOKE causeways: {} of the spawn Roost walked both ways, shut: {}", r.links().size(), shut);
        if (!shut.isEmpty()) throw new IllegalStateException(shut.toString());
    }

    /** Open ground by a crag's middle: not the bones that may lie there, nor under them, nor the Elder Perch. */
    private static FootPath.Spot ground(ServerLevel end, SkyLayout.Crag c) {
        for (int d = 0; d < 49; d++) {
            int x = c.x() + d % 7 - 3, z = c.z() + d / 7 - 3, y = end.getMaxBuildHeight() - 1;
            while (y > c.top() - 8 && end.getBlockState(new BlockPos(x, y, z)).getCollisionShape(end, new BlockPos(x, y, z)).isEmpty()) y--;
            BlockState on = end.getBlockState(new BlockPos(x, y, z));
            if (Math.abs(y - c.top()) <= 6 && !on.is(Blocks.BONE_BLOCK) && on.isCollisionShapeFullBlock(end, new BlockPos(x, y, z))) return new FootPath.Spot(x, y + 1, z, false);
        }
        return null;
    }
}
