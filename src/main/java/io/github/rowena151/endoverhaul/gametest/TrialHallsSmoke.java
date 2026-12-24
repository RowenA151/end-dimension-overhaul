package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The smoke test's trial halls: the free-standing dungeons nearest the spawn Eyrie ({@code -Dendoverhaul.halls=N}, 4), and the nearest Upturned, are as
 * they were planned, their creatures' ring is floor, and one can walk from the court to every core and vault.
 */
final class TrialHallsSmoke {
    private TrialHallsSmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        if (!DungeonConfig.wildEnabled()) return;
        int want = Integer.getInteger("endoverhaul.halls", 4), built = 0, sites = 0, open = 0, two = 0;
        Cluster c0 = l.cluster(0, 0);
        double e = l.settings().endScale();
        boolean upturned = false;
        List<String> bad = new ArrayList<>();
        String cave = besideCaves(end, l, c0.centerX() * e, c0.centerZ() * e);
        if (cave != null) bad.add(cave);
        Map<TrialHalls.Chamber, Integer> kinds = new EnumMap<>(TrialHalls.Chamber.class);
        for (WildDungeonSites.Site s : WildDungeonSites.near(l, c0.centerX() * e, c0.centerZ() * e, 40_000)) {
            // the nearest few, and one that lies the wrong way up: no other look builds its rooms so
            boolean flipped = s.style() == ArenaStyle.UPTURNED;
            if (built >= want && upturned) break;
            if (built >= want && !flipped) continue;
            sites++;
            List<TrialHallsPiece> halls = TrialHallsPiece.in(end, s.chunkX(), s.chunkZ());
            if (halls.isEmpty()) {
                open++;
                continue;
            }
            built++;
            upturned |= flipped;
            int chambers = 0;
            for (TrialHallsPiece p : halls) if (p.chamber() != null) {
                chambers++;
                kinds.merge(p.chamber(), 1, Integer::sum);
            }
            if (chambers > 1) two++;
            long t = System.nanoTime();
            String wrong = wrong(end, s.style().toString(), s.style().ground(), false, halls);
            if (wrong != null) bad.add(wrong);
            EndOverhaul.LOGGER.info("SMOKE trial halls {} at {}: {} in {} ms: {}", s.style(), halls.get(0).court().toShortString(),
                    halls.stream().map(p -> p.chamber() == null ? p.kind().name() : p.chamber().name()).toList(), (System.nanoTime() - t) / 1_000_000, wrong == null ? "whole" : wrong);
        }
        EndOverhaul.LOGGER.info("SMOKE trial halls: {} of {} dungeons have halls, {} stay open arenas, {} have two chambers; chambers {}", built, sites, open, two, kinds);
        if (built == 0 || open > 2 + sites / 2) throw new IllegalStateException("only " + built + " of " + sites + " free-standing dungeons have halls");
        if (!bad.isEmpty()) throw new IllegalStateException(bad.size() + " of " + built + " trial halls are not whole: " + bad);
    }

    /** Dungeons looked at for how they lie beside the cave biomes (planned only, so this is quick). */
    private static final int BESIDE = 60;

    /** The first of the nearest dungeons with a room in a cave biome's room, its way in or what stands over that; null if every one keeps clear. */
    private static String besideCaves(ServerLevel end, ClusterLattice l, double x, double z) {
        CaveSites sites = CaveBiomeDensity.sites(l);
        int looked = 0, near = 0;
        double least = Double.MAX_VALUE;
        String wrong = null;
        for (WildDungeonSites.Site s : WildDungeonSites.near(l, x, z, 40_000)) {
            if (looked >= BESIDE) break;
            List<TrialHallsPiece> halls = TrialHallsPiece.in(end, s.chunkX(), s.chunkZ());
            if (halls.isEmpty()) continue;
            looked++;
            boolean close = false;
            for (TrialHallsPiece p : halls) {
                var b = p.getBoundingBox();
                for (int k = 0; k < sites.kinds().size(); k++) {
                    CaveSites.Site c = sites.nearest(k, b.getCenter().getX(), b.getCenter().getZ(), 128);
                    if (c == null) continue;
                    double dx = Math.max(0, Math.max(b.minX() - c.sx(), c.sx() - b.maxX())), dz = Math.max(0, Math.max(b.minZ() - c.sz(), c.sz() - b.maxZ()));
                    double gap = Math.hypot(dx, dz) - c.kind().mouthR() * 1.3;
                    least = Math.min(least, gap);
                    close |= gap < 48;
                    String at = "the " + (p.chamber() == null ? p.kind() : p.chamber()) + " at " + b.getCenter().toShortString() + " and the " + c.kind().id() + " at " + c.sx() + " " + c.sz();
                    if (p == halls.get(0) && gap < CLEAR) wrong = at + " lie only " + (int) gap + " blocks apart";
                    for (int qx = b.minX(); qx <= b.maxX() && wrong == null; qx += 2)
                        for (int qz = b.minZ(); qz <= b.maxZ() && wrong == null; qz += 2)
                            for (int qy = b.minY(); qy <= b.maxY(); qy += 2) if (sites.at(qx, qy, qz, 1) != null) {
                                wrong = at + " run into each other at " + qx + " " + qy + " " + qz;
                                break;
                            }
                }
            }
            if (close) near++;
        }
        EndOverhaul.LOGGER.info("SMOKE trial halls: of {} dungeons {} lie within 48 blocks of a cave biome's way in, the nearest {} blocks from its rim", looked, near, (int) least);
        return looked == 0 ? "no dungeon to look at" : wrong;
    }

    /** Blocks between a court and the rim of a cave biome's way in: what stands over that has its foot in them. */
    private static final int CLEAR = 10;

    /** What is wrong with one dungeon of {@code ground}'s themes ({@code keys}: whether its first core pays Threshold Keys), or null. */
    static String wrong(ServerLevel end, String name, String ground, boolean keys, List<TrialHallsPiece> halls) {
        return wrong(end, name, ground, keys, halls, halls.get(0).court());
    }

    /** The same for halls whose way in is walked from {@code court}. */
    static String wrong(ServerLevel end, String name, String ground, boolean keys, List<? extends TrialHallsPiece> halls, BlockPos court) {
        for (TrialHallsPiece p : halls) {
            var b = p.getBoundingBox();
            for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) end.getChunk(x, z, ChunkStatus.FULL, true);
        }
        String at = name + " at " + court.toShortString();
        FootPath feet = new FootPath(end);
        var from = feet.standing(court, 1); // on the carpet, where one has grown
        if (from == null) return at + ": nowhere to stand at its way in";
        for (TrialHallsPiece p : halls) {
            List<BlockPos> goals = new ArrayList<>();
            if (p != halls.get(0)) goals.add(p.doorway());
            if (p.before() != null) goals.add(p.before());
            if (p.core() != null) {
                if (!end.getBlockState(p.core()).is(ModDungeons.TRIAL_CORE.get()) || !(end.getBlockEntity(p.core()) instanceof TrialCoreBlockEntity core)) return at + ": no core in the " + p.chamber();
                if (!core.ground().equals(ground) || core.paysKeys() != keys) return at + ": the core is told " + core.ground() + ", keys " + core.paysKeys();
                keys = DungeonConfig.wildPaysKeys();
                if (core.nearestVault(end) == null || !core.nearestVault(end).getBlockPos().equals(p.vault())) return at + ": the " + p.chamber() + "'s core at " + p.core() + " finds " + (core.nearestVault(end) == null ? "no vault" : "the vault at " + core.nearestVault(end).getBlockPos()) + ", not its own at " + p.vault() + " (" + end.getBlockState(p.vault()) + ")";
                int r = p.chamber().reach, all = 0, floor = 0;
                for (int dx = -r; dx <= r; dx++)
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.hypot(dx, dz) > r || Math.hypot(dx, dz) < 3) continue;
                        all++;
                        if (stands(end, p.core().offset(dx, 0, dz))) floor++;
                    }
                if (floor < all * 0.7) return at + ": only " + floor + " of " + all + " columns round the " + p.chamber() + "'s core are floor";
                goals.add(p.core().offset(1, 0, 0));
            }
            if (p.lesserVault() != null && !end.getBlockState(p.lesserVault()).is(ModEnchanting.CRACKED_VAULT.get())) return at + ": no Cracked Vault in the " + p.kind();
            // a Shellward minding its vault stands shut beside it, in open air
            if (p.lesserVault() != null) for (var w : end.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.Shellward.class, new net.minecraft.world.phys.AABB(p.lesserVault()).inflate(1.5))) {
                EndOverhaul.LOGGER.info("SMOKE Shellward at {} minds the vault in the {} of {}", w.blockPosition().toShortString(), p.kind(), at);
                if (w.isAwake() || w.blockPosition().distManhattan(p.lesserVault()) != 1 || !end.noCollision(w)) return at + ": the Shellward at " + w.blockPosition() + " in the " + p.kind() + " is awake or stands badly";
            }
            for (BlockPos g : goals) {
                var way = feet.find(from, g, q -> q.block().distManhattan(g) <= 1, 60_000);
                if (way.path() == null) return at + ": no way on foot to " + g.toShortString() + " in the " + (p.chamber() == null ? p.kind() : p.chamber()) + ", nearest " + way.best()
                        + " (" + end.getBlockState(g) + " on " + end.getBlockState(g.below()) + ")";
            }
        }
        return null;
    }

    private static boolean stands(ServerLevel end, BlockPos p) {
        for (int y = 4; y >= -4; y--) {
            BlockPos q = p.above(y);
            if (end.getBlockState(q).isAir() && end.getBlockState(q.above()).isAir() && !end.getBlockState(q.below()).isAir() && !end.getBlockState(q.below()).is(Blocks.CHAIN)) return true;
        }
        return false;
    }
}
