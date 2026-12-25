package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.CathedralConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.CathedralSites;
import io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The Crystal Cathedrals nearest the origin on their real land: each has its crown and urn, and a player on foot gets from the ground outside to both. */
final class CathedralSmoke {
    private CathedralSmoke() {}

    private static final int LOOK_AT = 12;

    static void check(ServerLevel end, ClusterLattice l) {
        int reach = 3200 / CathedralConfig.cell(), stood = 0, looked = 0;
        List<int[]> sites = new ArrayList<>();
        for (int i = -reach; i <= reach; i++) for (int j = -reach; j <= reach; j++) CathedralSites.site(l, i, j).ifPresent(sites::add);
        sites.sort(Comparator.comparingDouble(s -> Math.hypot(s[0], s[1])));
        List<String> bad = new ArrayList<>();
        for (int[] s : sites) {
            if (looked++ >= LOOK_AT) break;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) end.getChunk((s[0] >> 4) + dx, (s[1] >> 4) + dz);
            BlockPos urn = null, crown = null;
            for (BlockPos p : BlockPos.betweenClosed(s[0] - 5, end.getMinBuildHeight(), s[1] - 5, s[0] + 5, end.getMaxBuildHeight() - 1, s[1] + 5)) {
                var b = end.getBlockState(p);
                if (b.is(ModEndStone.FIRST_URN.get()) && end.getBlockEntity(p) instanceof RandomizableContainer c && CrystalCathedralFeature.URN_LOOT.equals(c.getLootTable())) urn = p.immutable();
                if (b.is(ModShelf.DRIFT_CRYSTAL.get()) && b.getValue(DriftCrystalBlock.NATURAL) && (crown == null || p.getY() > crown.getY())) crown = p.immutable();
            }
            String at = " at " + s[0] + ", " + s[1];
            if (urn == null) {
                EndOverhaul.LOGGER.info("SMOKE Cathedral: none stands{}", at);
                continue;
            }
            stood++;
            int floor = urn.getY() - 2;
            if (crown == null || crown.getY() < floor + 28) bad.add("no crown" + at);
            // from the open ground well outside the door: any of a few spots will do, since one alone may be a floating islet or a cave under it
            int ox = Integer.signum(s[0] - urn.getX()), oz = Integer.signum(s[1] - urn.getZ());
            FootPath feet = new FootPath(end);
            List<FootPath.Spot> starts = new ArrayList<>();
            for (int out = 17; out >= CrystalCathedralFeature.REACH + 1; out--)
                for (int side = -4; side <= 4; side += 2) {
                    int x = s[0] + ox * out - oz * side, z = s[1] + oz * out + ox * side;
                    int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    FootPath.Spot at0 = Math.abs(y - floor) > 12 ? null : feet.standing(new BlockPos(x, y, z), 1);
                    if (at0 != null && !starts.contains(at0)) starts.add(at0);
                }
            StringBuilder sb = new StringBuilder();
            for (int out = 17; out >= CrystalCathedralFeature.REACH + 1; out--) for (int side = -4; side <= 4; side += 2) {
                int x = s[0] + ox * out - oz * side, z = s[1] + oz * out + ox * side;
                int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                sb.append(y - floor).append(':').append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(end.getBlockState(new BlockPos(x, y - 1, z)).getBlock()).getPath()).append(' ');
            }
            EndOverhaul.LOGGER.info("SMOKE CATH{} floor {} dir {} {} starts {}: {}", at, floor, ox, oz, starts.size(), sb);
            if (starts.isEmpty()) {
                for (int up = 60; up >= -4; up--) {
                    StringBuilder row = new StringBuilder();
                    for (int out = 24; out >= 0; out -= 3) for (int side = -4; side <= 4; side += 4)
                        row.append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(end.getBlockState(new BlockPos(s[0] + ox * out - oz * side, floor + up, s[1] + oz * out + ox * side)).getBlock()).getPath()).append(' ');
                    if (row.toString().replace("air ", "").length() > 0) EndOverhaul.LOGGER.info("SMOKE CATHROW {} {}", up, row);
                }
                bad.add("nowhere to stand before the door" + at);
                continue;
            }
            for (BlockPos goal : crown == null ? List.of(urn) : List.of(urn, crown)) {
                boolean there = false;
                for (FootPath.Spot from : starts)
                    if (there = feet.find(from, goal, f -> goal.getCenter().distanceTo(new Vec3(f.x() + 0.5, f.y() + 1.62, f.z() + 0.5)) <= 4, 60000).path() != null) break;
                if (!there) bad.add("no way on foot to the " + (goal == urn ? "urn" : "crown") + at + " from any of " + starts.size() + " spots, the first " + starts.get(0).block().toShortString());
            }
        }
        EndOverhaul.LOGGER.info("SMOKE Cathedrals: {} stand of {} sites looked at", stood, Math.min(looked, LOOK_AT));
        SmokeTest.require(stood >= 3, "only " + stood + " Crystal Cathedrals stand");
        SmokeTest.require(bad.isEmpty(), "bad Cathedrals: " + bad);
    }
}
