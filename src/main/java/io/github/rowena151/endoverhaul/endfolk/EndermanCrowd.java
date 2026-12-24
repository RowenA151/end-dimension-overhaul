package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * How many Endermen the End holds (2026-12-24). They are the only monsters its biomes spawn, so vanilla filled its whole
 * monster cap with them, 70 to a player, wherever that player stood: four creatures in five near anyone were Endermen, in
 * a Grove full of Grazers as in the dead Wastes. Now they come up to a share of that cap: {@code endermanShareQuiet} of it
 * where nothing lives, {@code endermanShareAlive} where a dragon's life is full, a straight line between. Only natural
 * spawns are held back; those that are there stay as long as vanilla lets them, and other monsters keep vanilla's cap.
 */
public final class EndermanCrowd {
    private EndermanCrowd() {}

    /** Whoever counts as one of the crowd: vanilla's, and another mod's that stand in for them. */
    public static final TagKey<EntityType<?>> CROWD = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("enderman_crowd"));

    private static final int RECOUNT = 20, FORGET = 600;
    @Nullable private static ServerLevel of;
    private static int count;
    /** The life of each chunk asked about, for a while. */
    private static final Long2FloatOpenHashMap LIFE = new Long2FloatOpenHashMap();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EndermanCrowd::onTick);
        NeoForge.EVENT_BUS.addListener(EndermanCrowd::onJoin);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, EndermanCrowd::onList); // after other mods added theirs
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            of = null;
            LIFE.clear();
        });
    }

    /** The most Endermen at a spot of {@code life} (0..1) while {@code chunks} chunks spawn creatures: vanilla's cap (70 for the 289 round one player) by the share. */
    public static int most(double life, int chunks, double quiet, double alive) {
        double l = Math.max(0, Math.min(1, life));
        return (int) Math.ceil((quiet + (alive - quiet) * l) * 70 * chunks / 289);
    }

    /** Whether the End has as many as this chunk allows. */
    public static boolean full(ServerLevel level, ChunkPos at) {
        if (level.dimension() != Level.END) return false;
        double quiet = EndFolkConfig.endermanShareQuiet(), alive = EndFolkConfig.endermanShareAlive();
        int n = count(level), chunks = level.getChunkSource().getLastSpawnState() instanceof NaturalSpawner.SpawnState s ? s.getSpawnableChunkCount() : 289;
        if (n < Math.min(most(0, chunks, quiet, alive), most(1, chunks, quiet, alive))) return false; // the usual answer while they are few
        return n >= most(life(level, at), chunks, quiet, alive);
    }

    /** Whether a try for monsters in {@code chunk} could only end in an Enderman too many, so that it can be left out. One tick in {@link #RECOUNT} is always tried, for what another mod may add. */
    public static boolean nothingElse(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Level.END || level.getGameTime() % RECOUNT == 0 || !chunk.getAllReferences().isEmpty()) return false;
        var pos = chunk.getPos();
        if (!full(level, pos)) return false;
        // by the End's surface: a chunk that mixes biomes with other monsters is found on the ticks that try
        for (var d : chunk.getNoiseBiome(pos.getMiddleBlockX() >> 2, 16, pos.getMiddleBlockZ() >> 2).value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap())
            if (!d.type.is(CROWD)) return false;
        return true;
    }

    private static float life(ServerLevel level, ChunkPos at) {
        long key = at.toLong();
        if (!LIFE.containsKey(key)) LIFE.put(key, (float) Domains.life(level, at.getMiddleBlockX(), at.getMiddleBlockZ()));
        return LIFE.get(key);
    }

    private static int count(ServerLevel level) {
        if (of != level) recount(level);
        return count;
    }

    private static void recount(ServerLevel level) {
        if (of != level) LIFE.clear();
        of = level;
        count = 0;
        for (var e : level.getAllEntities()) if (counts(e)) count++;
    }

    /** As vanilla counts for its caps: not those that never leave. */
    private static boolean counts(net.minecraft.world.entity.Entity e) {
        return e != null && e.getType().is(CROWD) && !(e instanceof Mob m && (m.isPersistenceRequired() || m.requiresCustomPersistence()));
    }

    private static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % RECOUNT == 0) recount(level);
        if (level.getGameTime() % FORGET == 0) LIFE.clear();
    }

    private static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel() == of && counts(e.getEntity())) count++;
    }

    private static void onList(LevelEvent.PotentialSpawns e) {
        if (e.getMobCategory() != MobCategory.MONSTER || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (e.getSpawnerDataList().stream().noneMatch(d -> d.type.is(CROWD)) || !full(level, new ChunkPos(e.getPos()))) return;
        for (var d : List.copyOf(e.getSpawnerDataList())) if (d.type.is(CROWD)) e.removeSpawnerData(d);
    }
}
