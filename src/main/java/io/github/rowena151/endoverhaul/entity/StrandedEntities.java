package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StrandedConfig;
import io.github.rowena151.endoverhaul.mixin.EntityManagerAccessor;
import io.github.rowena151.endoverhaul.mixin.ServerLevelEntitiesAccessor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.Visibility;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Wild creatures of ours that were left behind in memory. Wyrms, most Onlookers, Grazers and their like are never saved
 * ({@code shouldBeSaved}). When a chunk unloads the game writes its creatures down and lets those go; the ones it is told
 * not to save it forgets about, and they stay in memory until the server stops: 1,400 Wyrms after five hours of play. This
 * looks for them now and then ({@link StrandedConfig}) and lets them go as the game does the rest.
 */
public final class StrandedEntities {
    private StrandedEntities() {}

    /** Who was stranded at the last look: only what still is at the next one goes, its land may just be on its way in or out. */
    private static Set<UUID> before = Set.of();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            int every = StrandedConfig.sweepEvery();
            if (every > 0 && e.getLevel() instanceof ServerLevel l && l.dimension() == Level.END && l.getGameTime() % every == 0) before = sweep(l, before);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> before = Set.of());
    }

    /** Lets go what is stranded now and was {@code before}; returns who is stranded for the first time. */
    public static Set<UUID> sweep(ServerLevel level, Set<UUID> before) {
        Set<UUID> first = new HashSet<>();
        for (Entity e : stranded(level)) {
            if (before.contains(e.getUUID())) e.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            else first.add(e.getUUID());
        }
        return first;
    }

    /** Our creatures in memory that nobody will save, in chunks that are loaded for nobody. */
    public static List<Entity> stranded(ServerLevel level) {
        List<Entity> out = new ArrayList<>();
        if (!(((ServerLevelEntitiesAccessor) level).endoverhaul$entityManager() instanceof EntityManagerAccessor<?> all)) return out;
        for (long chunk : all.endoverhaul$sections().getAllChunksWithExistingSections()) {
            if (all.endoverhaul$visibility().get(chunk) != Visibility.HIDDEN) continue;
            all.endoverhaul$sections().getExistingSectionsInChunk(chunk).flatMap(s -> s.getEntities()).forEach(x -> {
                // one that rides goes with what carries it; a player's mount is saved with the player, not with its chunk
                if (x instanceof Entity e && !e.shouldBeSaved() && !e.isPassenger() && !carriesPlayer(e) && !e.isAlwaysTicking()
                        && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(EndOverhaul.MODID)) out.add(e);
            });
        }
        return out;
    }

    private static boolean carriesPlayer(Entity e) {
        for (Entity p : e.getIndirectPassengers()) if (p instanceof Player) return true;
        return false;
    }
}
