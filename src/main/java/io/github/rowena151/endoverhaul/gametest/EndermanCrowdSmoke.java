package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.endfolk.EndermanCrowd;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.EnderMan;
import net.neoforged.neoforge.event.EventHooks;

/** {@link EndermanCrowd}: the End's biomes offer Endermen until there are as many as the land's life allows, and other monsters all the same. */
final class EndermanCrowdSmoke {
    private EndermanCrowdSmoke() {}

    private static boolean offered(ServerLevel end, BlockPos at, EntityType<?> type) {
        var biome = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("end_wastes")));
        var with = new ArrayList<>(biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap());
        with.add(new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(EntityType.ENDERMITE, 1, 1, 1));
        return EventHooks.getPotentialSpawns(end, MobCategory.MONSTER, at, net.minecraft.util.random.WeightedRandomList.create(with)).unwrap().stream().anyMatch(d -> d.type == type);
    }

    static void check(ServerLevel end, ClusterLattice l) {
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        BlockPos alive = new BlockPos(c.centerX() * e + 200, 80, c.centerZ() * e), quiet = null;
        for (int r = 2000; r < 20000 && quiet == null; r += 500)
            for (int k = 0; k < 16 && quiet == null; k++) {
                BlockPos p = BlockPos.containing(Math.cos(k * Math.PI / 8) * r, 80, Math.sin(k * Math.PI / 8) * r);
                if (Domains.life(end, p.getX(), p.getZ()) == 0) quiet = p;
            }
        if (quiet == null || Domains.life(end, alive.getX(), alive.getZ()) < 0.9) throw new IllegalStateException("no place to look at: alive " + alive + ", quiet " + quiet);
        double few = EndFolkConfig.endermanShareAlive(), many = EndFolkConfig.endermanShareQuiet();
        int atAlive = EndermanCrowd.most(1, 289, many, few), atQuiet = EndermanCrowd.most(0, 289, many, few);
        List<EnderMan> men = new ArrayList<>();
        end.getChunk(alive);
        try {
            int refusedAlive = -1, refusedQuiet = -1;
            for (int n = 0; n <= 80 && refusedQuiet < 0; n++) {
                if (refusedAlive < 0 && !offered(end, alive, EntityType.ENDERMAN)) refusedAlive = n;
                if (!offered(end, quiet, EntityType.ENDERMAN)) refusedQuiet = n;
                EnderMan m = EntityType.ENDERMAN.create(end);
                m.moveTo(alive.getX() + 0.5, 150, alive.getZ() + 0.5, 0, 0);
                if (!end.addFreshEntity(m)) throw new IllegalStateException("could not set down an Enderman");
                men.add(m);
            }
            // a few may live in the land the checks before this one made
            if (refusedAlive < 0 || refusedAlive > atAlive || refusedQuiet - refusedAlive != atQuiet - atAlive)
                throw new IllegalStateException("Endermen stopped at " + refusedAlive + " in a living domain (" + atAlive + ") and " + refusedQuiet + " in quiet land (" + atQuiet + ")");
            if (!offered(end, alive, EntityType.ENDERMITE)) throw new IllegalStateException("other monsters are held back too");
        } finally {
            men.forEach(EnderMan::discard);
        }
    }
}
