package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.IdleSpawnConfig;
import java.util.EnumSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Natural spawning that can make nothing. The End's biomes have only monsters to spawn, so vanilla never reaches its caps
 * of bats, squid, fish and axolotls there, and tries for each of them in every chunk near a player on every tick: 40% of
 * the server's work in a quiet domain. A kind that no biome or structure of the End has is now tried for only once in a
 * while ({@link IdleSpawnConfig}); should another mod add some of it as a try is made, every tick counts again. The
 * End's own creatures of those kinds come by {@code skylife/SkySpawner} and the like, not by this.
 */
public final class IdleSpawns {
    private IdleSpawns() {}

    @Nullable private static ServerLevel of;
    /** Tries left out so far, for the test. */
    public static long leftOut;
    private static final Set<MobCategory> IDLE = EnumSet.noneOf(MobCategory.class);

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, IdleSpawns::onList);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> of = null);
    }

    /** May this tick's tries for {@code kind} in {@code level} be left out? */
    public static boolean skip(ServerLevel level, MobCategory kind) {
        if (level.dimension() != Level.END || !idle(level).contains(kind) || level.getGameTime() % IdleSpawnConfig.lookEvery() == 0) return false;
        leftOut++;
        return true;
    }

    /** The kinds nothing in this End can spawn, as far as is known yet. */
    public static Set<MobCategory> idle(ServerLevel level) {
        if (of != level) {
            of = level;
            IDLE.clear();
            for (MobCategory c : MobCategory.values()) if (c != MobCategory.MISC && !c.isPersistent() && none(level, c)) // animals: only every 400 ticks as it is
                IDLE.add(c);
        }
        return IDLE;
    }

    private static boolean none(ServerLevel level, MobCategory kind) {
        var biomes = level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        for (var biome : biomes)
            if (!biome.value().getMobSettings().getMobs(kind).isEmpty()) return false;
        for (var structure : level.registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            var own = structure.spawnOverrides().get(kind);
            if (own != null && !own.spawns().isEmpty() && biomes.stream().anyMatch(structure.biomes()::contains)) return false;
        }
        return true;
    }

    /** What a try could choose from, after every other mod has had its say. */
    private static void onList(LevelEvent.PotentialSpawns e) {
        if (e.getLevel() == of && !e.getSpawnerDataList().isEmpty() && IDLE.remove(e.getMobCategory()))
            EndOverhaul.LOGGER.info("Another mod spawns {} in the End: tried for every tick from now on", e.getMobCategory().getName());
    }
}
