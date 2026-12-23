package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.IdleSpawnConfig;
import io.github.rowena151.endoverhaul.entity.IdleSpawns;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LocalMobCapCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.LevelEvent;

/** {@link IdleSpawns}: monsters are always tried for, and another mod's bats bring bats back. */
final class IdleSpawnsSmoke {
    private IdleSpawnsSmoke() {}

    static void check(ServerLevel end) {
        Set<MobCategory> idle = EnumSet.copyOf(IdleSpawns.idle(end));
        EndOverhaul.LOGGER.info("SMOKE idle spawns: {}", idle);
        if (idle.contains(MobCategory.MONSTER) || !idle.contains(MobCategory.AMBIENT)) throw new IllegalStateException("idle in the End: " + idle);
        for (var biome : end.getChunkSource().getGenerator().getBiomeSource().possibleBiomes())
            for (MobCategory c : idle)
                if (!biome.value().getMobSettings().getMobs(c).isEmpty()) throw new IllegalStateException(biome + " spawns " + c + ", which is left out");
        ServerLevelData clock = end.getServer().getWorldData().overworldData();
        long now = clock.getGameTime(), before = IdleSpawns.leftOut;
        try {
            clock.setGameTime(IdleSpawnConfig.lookEvery());
            if (IdleSpawns.skip(end, MobCategory.AMBIENT)) throw new IllegalStateException("no tick ever tries for bats");
            clock.setGameTime(IdleSpawnConfig.lookEvery() + 1);
            if (IdleSpawnConfig.lookEvery() > 1) {
                var state = NaturalSpawner.createState(1, List.of(), (chunk, then) -> {}, new LocalMobCapCalculator(end.getChunkSource().chunkMap));
                NaturalSpawner.spawnForChunk(end, end.getChunk(2600 >> 4, -1500 >> 4), state, true, true, true);
                if (IdleSpawns.leftOut - before != idle.size()) throw new IllegalStateException("the game's spawning left out " + (IdleSpawns.leftOut - before) + " tries, not " + idle.size());
            }
            if (IdleSpawns.skip(end, MobCategory.MONSTER)) throw new IllegalStateException("monsters are left out");
        } finally {
            clock.setGameTime(now);
        }
        BlockPos at = new BlockPos(2600, 80, -1500);
        EventHooks.getPotentialSpawns(end, MobCategory.AMBIENT, at, WeightedRandomList.create());
        if (!IdleSpawns.idle(end).contains(MobCategory.AMBIENT)) throw new IllegalStateException("a try that found nothing brought bats back");
        Consumer<LevelEvent.PotentialSpawns> bats = e -> {
            if (e.getMobCategory() == MobCategory.AMBIENT) e.addSpawnerData(new MobSpawnSettings.SpawnerData(EntityType.BAT, 1, 1, 1));
        };
        NeoForge.EVENT_BUS.addListener(LevelEvent.PotentialSpawns.class, bats);
        try {
            EventHooks.getPotentialSpawns(end, MobCategory.AMBIENT, at, WeightedRandomList.create());
        } finally {
            NeoForge.EVENT_BUS.unregister(bats);
        }
        if (IdleSpawns.idle(end).contains(MobCategory.AMBIENT) || IdleSpawns.skip(end, MobCategory.AMBIENT)) throw new IllegalStateException("another mod's bats are left out");
    }
}
