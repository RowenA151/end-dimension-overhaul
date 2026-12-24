package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * How many Endermen the End holds (2026-12-24). They are the only monsters its biomes spawn, so vanilla filled its whole
 * monster cap with them, 70 to a player, wherever that player stood: four creatures in five near anyone were Endermen, in
 * a Grove full of Grazers as in the dead Wastes. Now they come up to a share of that cap: {@code endermanShareQuiet} of it
 * where nothing lives, {@code endermanShareAlive} where a dragon's life is full, a straight line between. Only natural
 * spawns are held back; those that are there stay as long as vanilla lets them. Another mod's monsters come as often as before
 * and up to the number vanilla's own mix would hold.
 */
public final class EndermanCrowd {
    private EndermanCrowd() {}

    /** Whoever counts as one of the crowd: vanilla's, and another mod's that stand in for them. */
    public static final TagKey<EntityType<?>> CROWD = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("enderman_crowd"));

    private static final int RECOUNT = 20, FORGET = 600;
    /** How near a player a chunk must be for that player to bring creatures to it, as in vanilla: blocks, level. */
    private static final double REACH = 128;

    /** The monsters near one player that could go away again: Endermen, and all others. */
    private static final class Near {
        int crowd, others;
    }

    @Nullable private static ServerLevel of;
    private static final Map<ServerPlayer, Near> NEAR = new HashMap<>();
    /** The life of each chunk asked about, for a while. */
    private static final Long2FloatOpenHashMap LIFE = new Long2FloatOpenHashMap();
    /** Whether anything but Endermen was ever on offer here: then no try is left out. */
    private static boolean mixed;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EndermanCrowd::onTick);
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> count(e.getLevel(), e.getEntity(), 1));
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent e) -> count(e.getLevel(), e.getEntity(), -1));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, EndermanCrowd::onList); // after other mods added theirs
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> forget(null));
    }

    private static void forget(@Nullable ServerLevel now) {
        of = now;
        NEAR.clear();
        LIFE.clear();
        mixed = false;
    }

    /** The most Endermen near a player at a spot of {@code life} (0..1), of the {@code cap} vanilla would allow. */
    public static int most(double life, int cap, double quiet, double alive) {
        double l = Math.max(0, Math.min(1, life));
        return (int) Math.ceil((quiet + (alive - quiet) * l) * cap);
    }

    /** As many of the others as vanilla's own mix would hold when its cap is full, so that they don't fill the room the Endermen leave. */
    public static int mostOthers(int cap, int weightCrowd, int weightOthers) {
        return weightOthers <= 0 ? 0 : (int) Math.ceil((double) cap * weightOthers / (weightCrowd + weightOthers));
    }

    /** Whether every player near enough to bring creatures to {@code at} has {@code most} of them already. */
    private static boolean full(ServerLevel level, ChunkPos at, int most, ToIntFunction<Near> which) {
        look(level);
        boolean any = false;
        for (var e : NEAR.entrySet()) {
            if (!reaches(e.getKey(), at.getMiddleBlockX(), at.getMiddleBlockZ())) continue;
            if (which.applyAsInt(e.getValue()) < most) return false;
            any = true;
        }
        return any;
    }

    private static boolean full(ServerLevel level, ChunkPos at) {
        double quiet = EndFolkConfig.endermanShareQuiet(), alive = EndFolkConfig.endermanShareAlive();
        int cap = MobCategory.MONSTER.getMaxInstancesPerChunk();
        if (quiet >= 1 && alive >= 1) return false;
        if (!full(level, at, most(quiet < alive ? 0 : 1, cap, quiet, alive), n -> n.crowd)) return false; // the usual answer while they are few
        return full(level, at, most(life(level, at), cap, quiet, alive), n -> n.crowd);
    }

    /** Whether a try for monsters in {@code chunk} could only end in an Enderman too many, so that it can be left out. One tick in {@link #RECOUNT} is always tried, for what another mod may add. */
    public static boolean nothingElse(ServerLevel level, LevelChunk chunk) {
        return level.dimension() == Level.END && !(mixed && of == level) && level.getGameTime() % RECOUNT != 0 && full(level, chunk.getPos());
    }

    private static float life(ServerLevel level, ChunkPos at) {
        long key = at.toLong();
        if (!LIFE.containsKey(key)) LIFE.put(key, (float) Domains.life(level, at.getMiddleBlockX(), at.getMiddleBlockZ()));
        return LIFE.get(key);
    }

    private static boolean reaches(ServerPlayer p, double x, double z) {
        double dx = p.getX() - x, dz = p.getZ() - z;
        return dx * dx + dz * dz < REACH * REACH;
    }

    private static void look(ServerLevel level) {
        if (of != level) recount(level);
    }

    /** How many of the crowd are near {@code p}, counted now. */
    public static int near(ServerPlayer p) {
        recount(p.serverLevel());
        Near n = NEAR.get(p);
        return n == null ? 0 : n.crowd;
    }

    private static void recount(ServerLevel level) {
        if (of != level) forget(level);
        NEAR.clear();
        for (ServerPlayer p : level.players()) if (!p.isSpectator()) NEAR.put(p, new Near());
        if (NEAR.isEmpty()) return;
        for (Entity e : level.getAllEntities()) if (e != null) count(level, e, 1);
    }

    /** As vanilla counts for its caps: not those that never leave. */
    private static void count(Level level, Entity e, int by) {
        if (level != of || !(e instanceof Mob m) || m.getClassification(true) != MobCategory.MONSTER || m.isPersistenceRequired() || m.requiresCustomPersistence()) return;
        boolean one = m.getType().is(CROWD);
        for (var n : NEAR.entrySet()) if (reaches(n.getKey(), m.getX(), m.getZ())) {
            if (one) n.getValue().crowd += by;
            else n.getValue().others += by;
        }
    }

    private static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % RECOUNT == 0) recount(level);
        if (level.getGameTime() % FORGET == 0) LIFE.clear();
    }

    private static void onList(LevelEvent.PotentialSpawns e) {
        if (e.getMobCategory() != MobCategory.MONSTER || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int crowd = 0, others = 0;
        for (var d : e.getSpawnerDataList()) {
            if (d.type.is(CROWD)) crowd += d.getWeight().asInt();
            else others += d.getWeight().asInt();
        }
        look(level);
        if (others > 0) mixed = true;
        ChunkPos at = new ChunkPos(e.getPos());
        if (crowd == 0 || !full(level, at)) return;
        boolean enough = full(level, at, mostOthers(MobCategory.MONSTER.getMaxInstancesPerChunk(), crowd, others), n -> n.others);
        for (var d : List.copyOf(e.getSpawnerDataList())) if (enough || d.type.is(CROWD)) e.removeSpawnerData(d);
    }
}
