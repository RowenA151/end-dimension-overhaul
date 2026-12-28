package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.prey.OwnLife;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntBiFunction;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
 * where nothing lives, {@code endermanShareAlive} where life is full (a dragon's, or the land's own), a straight line between. Only natural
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

    /** The monsters near one player that could go away again: Endermen, and the others that spawn beside them. */
    private static final class Near {
        int crowd, others;
    }

    @Nullable private static ServerLevel of;
    private static final Map<ServerPlayer, Near> NEAR = new IdentityHashMap<>(); // one who died and is back is another player, though equal to the last
    /** When each player in the End came to it, or came back from death (game time). */
    private static final Map<ServerPlayer, Long> SINCE = new IdentityHashMap<>();
    /** The life of each chunk asked about, for a while. */
    private static final Long2FloatOpenHashMap LIFE = new Long2FloatOpenHashMap();
    /** The most of the others near a player, for each chunk that offered some; 0 where only Endermen were on offer. */
    private static final Long2IntOpenHashMap OTHERS = new Long2IntOpenHashMap();
    /** The others that were ever on offer: only these count as such, not a city's Shulkers. */
    private static final Set<EntityType<?>> OFFERED = new HashSet<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EndermanCrowd::onTick);
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> { if (!came(e.getLevel(), e.getEntity())) count(e.getLevel(), e.getEntity(), 1); });
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent e) -> { if (!left(e.getEntity())) count(e.getLevel(), e.getEntity(), -1); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, EndermanCrowd::onList); // after other mods added theirs
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            forget(null);
            SINCE.clear();
        });
    }

    private static boolean came(Level level, Entity e) {
        if (!(e instanceof ServerPlayer p)) return false;
        if (level.dimension() == Level.END) SINCE.put(p, level.getGameTime());
        return true;
    }

    private static boolean left(Entity e) {
        if (!(e instanceof ServerPlayer p)) return false;
        SINCE.remove(p);
        NEAR.remove(p);
        return true;
    }

    private static void forget(@Nullable ServerLevel now) {
        of = now;
        NEAR.clear();
        LIFE.clear();
        OTHERS.clear();
        OFFERED.clear();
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
    private static boolean full(ServerLevel level, ChunkPos at, int most, ToIntBiFunction<ServerPlayer, Near> which) {
        look(level);
        boolean any = false;
        for (var e : NEAR.entrySet()) {
            if (!reaches(e.getKey(), at.getMiddleBlockX(), at.getMiddleBlockZ())) continue;
            if (which.applyAsInt(e.getKey(), e.getValue()) < most) return false;
            any = true;
        }
        return any;
    }

    private static boolean full(ServerLevel level, ChunkPos at) {
        double quiet = EndFolkConfig.endermanShareQuiet(), alive = EndFolkConfig.endermanShareAlive();
        int cap = MobCategory.MONSTER.getMaxInstancesPerChunk();
        if (quiet >= 1 && alive >= 1) return false;
        if (!full(level, at, most(quiet < alive ? 0 : 1, cap, quiet, alive), EndermanCrowd::crowd)) return false; // the usual answer while they are few
        return full(level, at, most(life(level, at), cap, quiet, alive), EndermanCrowd::crowd);
    }

    /**
     * Whether a try for monsters in {@code chunk} could only end in one too many, so that it can be left out. One tick in
     * {@link #RECOUNT} is always tried, for what another mod may add there ({@link #onList} remembers it).
     */
    public static boolean nothingElse(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Level.END || level.getGameTime() % RECOUNT == 0 || !full(level, chunk.getPos())) return false;
        int room = OTHERS.get(chunk.getPos().toLong());
        return room == 0 || full(level, chunk.getPos(), room, (p, n) -> n.others);
    }

    /**
     * Whether a {@code type} the game picked to spawn at {@code pos} is one too many. The pick comes first, so another
     * mod's monsters win as few of them as ever; they stop where vanilla's mix would hold no more.
     */
    public static boolean refuses(ServerLevel level, BlockPos pos, EntityType<?> type) {
        if (level.dimension() != Level.END) return false;
        ChunkPos at = new ChunkPos(pos);
        if (!full(level, at)) return false;
        return type.is(CROWD) || full(level, at, OTHERS.get(at.toLong()), (p, n) -> n.others);
    }

    /** What the crowd takes for life: a dragon's, or the land's own. */
    public static double landLife(ServerLevel level, double x, double z) {
        return Math.max(Domains.life(level, x, z), OwnLife.of(level, x, z));
    }

    private static float life(ServerLevel level, ChunkPos at) {
        long key = at.toLong();
        if (!LIFE.containsKey(key)) LIFE.put(key, (float) landLife(level, at.getMiddleBlockX(), at.getMiddleBlockZ()));
        return LIFE.get(key);
    }

    private static boolean reaches(ServerPlayer p, double x, double z) {
        double dx = p.getX() - x, dz = p.getZ() - z;
        return dx * dx + dz * dz < REACH * REACH;
    }

    private static void look(ServerLevel level) {
        if (of != level) recount(level);
        else for (ServerPlayer p : level.players()) if (!p.isSpectator() && !NEAR.containsKey(p)) { // one who just came
            recount(level);
            return;
        }
    }

    /** How many of the crowd are near {@code p}, counted now. */
    public static int near(ServerPlayer p) {
        recount(p.serverLevel());
        Near n = NEAR.get(p);
        return n == null ? 0 : n.crowd;
    }

    /** The Endermen near a player; no end of them for one who has only just come, as those already there are still being read from disk. */
    private static int crowd(ServerPlayer p, Near n) {
        return p.serverLevel().getGameTime() - SINCE.getOrDefault(p, Long.MIN_VALUE / 2) < EndFolkConfig.endermanSettleTicks() ? Integer.MAX_VALUE : n.crowd;
    }

    /** Test hook: {@code p} counts as one who has been here for long. */
    public static void settle(ServerPlayer p) {
        SINCE.put(p, Long.MIN_VALUE / 2);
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
        boolean one = m.getType().is(CROWD), other = !one && OFFERED.contains(m.getType());
        if (!one && !other) return;
        for (var n : NEAR.entrySet()) if (reaches(n.getKey(), m.getX(), m.getZ())) {
            if (one) n.getValue().crowd += by;
            else if (other) n.getValue().others += by;
        }
    }

    private static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % RECOUNT == 0) recount(level);
        if (level.getGameTime() % FORGET == 0) {
            LIFE.clear();
            OTHERS.clear();
        }
    }

    /** Notes what else is on offer in a chunk; the list stays as it is. */
    private static void onList(LevelEvent.PotentialSpawns e) {
        if (e.getMobCategory() != MobCategory.MONSTER || !(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        int crowd = 0, others = 0;
        look(level);
        for (var d : e.getSpawnerDataList()) {
            if (d.type.is(CROWD)) crowd += d.getWeight().asInt();
            else {
                others += d.getWeight().asInt();
                OFFERED.add(d.type);
            }
        }
        // with no Endermen on offer the others are nobody's to hold back
        if (others > 0) OTHERS.put(ChunkPos.asLong(e.getPos()), crowd == 0 ? Integer.MAX_VALUE : mostOthers(MobCategory.MONSTER.getMaxInstancesPerChunk(), crowd, others));
    }
}
