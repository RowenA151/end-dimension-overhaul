package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.HeartHollowFeature;
import io.github.rowena151.endoverhaul.under.HeartHollows;
import io.github.rowena151.endoverhaul.under.HeartveinBlock;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's Heart Hollow check (plan Dec 21): the nearest hollow holds the Heart Tree with a cradled Heart, and gives life. */
public final class HeartHollowSmoke {
    private HeartHollowSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        var sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.HEART_HOLLOW);
        require(k >= 0, "no heart_hollow cave kind");
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = sites.kinds().get(k).cell();
        int ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        CaveSites.Site s = null;
        for (int r = 0; r < 32 && s == null; r++)
            for (int dx = -r; dx <= r && s == null; dx++)
                for (int dz = -r; dz <= r && s == null; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) s = sites.site(k, ox + dx, oz + dz);
        require(s != null, "no Heart Hollow within 32 cells of the spawn Eyrie");
        for (int cx = (s.x() - 32) >> 4; cx <= (s.x() + 32) >> 4; cx++)
            for (int cz = (s.z() - 32) >> 4; cz <= (s.z() + 32) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        BlockPos cradle = HeartHollows.cradle(s);
        var biome = end.getBiome(cradle.above(2));
        require(biome.is(ResourceKey.create(Registries.BIOME, EndOverhaul.id("heart_hollow"))), "the hollow at " + cradle + " is in " + biome.unwrapKey().orElse(null));
        if (!end.getBlockState(cradle).is(ModDomain.DRAGON_HEART.get())) {
            StringBuilder col = new StringBuilder();
            for (int y = s.floor() - 1; y <= s.top() + 3; y++)
                col.append(y).append('=').append(end.getBlockState(new BlockPos(s.x(), y, s.z())).getBlock().getDescriptionId().replace("block.minecraft.", "").replace("block.endoverhaul.", "")).append(' ');
            require(false, "no Dragon Heart in the cradle at " + cradle + " (shaft over it: " + CaveSites.inShaft(s, s.x(), s.top(), s.z(), 0) + "): " + col);
        }
        require(HeartHollows.cradled(end, cradle), "the Heart at " + cradle + " is not cradled: " + end.getBlockState(cradle.below()));
        require(HeartHollows.hearts(end).contains(cradle), "the Heart at " + cradle + " is not among those that beat and give life");
        int veins = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = s.floor(); y <= s.top(); y++) if (end.getBlockState(m.set(s.x() + 1, y, s.z())).is(ModUnder.HEARTVEIN.get())) veins++;
        require(veins >= 8, "no Heart Tree trunk at " + cradle + " (" + veins + " veins)");
        // the hollow's own veins past veinReach (limbs, roots, walls) are fed by its cradled Heart: they must not go spent
        BlockPos far = null;
        int reach = io.github.rowena151.endoverhaul.config.UnderConfig.veinReach(), limbs = 0;
        for (BlockPos q : BlockPos.betweenClosed(s.x() - (int) s.rx(), s.floor() + 1, s.z() - (int) s.rz(), s.x() + (int) s.rx(), s.top(), s.z() + (int) s.rz())) {
            if (q.distSqr(cradle) <= (double) (reach + 1) * (reach + 1) || !end.getBlockState(q).is(ModUnder.HEARTVEIN.get())) continue;
            limbs++;
            if (far == null) far = q.immutable();
        }
        require(limbs >= 40, "the Heart Tree has only " + limbs + " veins past " + reach + " blocks: no limbs or roots");
        for (int i = 0; i < 400; i++) end.getBlockState(far).randomTick(end, far, end.random);
        require(!end.getBlockState(far).getValue(HeartveinBlock.SPENT), "a vein of the hollow at " + far + " went spent with its Heart in the cradle");
        double life = HeartHollows.life(end, s.x() + 0.5, s.z() + 0.5);
        require(life >= 0.49, "the hollow's Heart gives life " + life + " over it");
        require(HeartHollows.life(end, s.x() + 200.5, s.z() + 0.5) < life, "the hollow's life reaches 200 blocks");
        EndOverhaul.LOGGER.info("SMOKE heart hollow at {} (r {}, floor {}, top {}): trunk {}, life {}, {} dressed", cradle, (int) s.rx(), s.floor(), s.top(), veins, life,
                HeartHollowFeature.DRESSED.size());
    }
}
