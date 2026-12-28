package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.SkySpawnConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Natural spawns in the open air of the sky biomes (docs/22): one spawner for everything that lives up there. Vanilla's
 * spawner needs a floor and stops at the ground ceiling; this one only asks for clear air, in the right sky biome at that
 * very height, in a ticking chunk near a player who is up there too. A {@link Kind} says where it lives, how often it
 * comes and how it is placed; {@link #register} adds one. Server thread only: it never runs during world gen.
 */
public final class SkySpawner {
    private SkySpawner() {}

    /** Puts {@code count} of a kind in the clear air round {@code at}; returns those added to the level. */
    @FunctionalInterface
    public interface Placer {
        List<? extends Mob> place(ServerLevel level, @Nullable ServerPlayer near, Vec3 at, int count);
    }

    /** One kind of sky life. Every number is a supplier, so it comes from the config. */
    public static final class Kind {
        final String id;
        final Supplier<? extends EntityType<? extends Mob>> type;
        final Map<SkyLayout.Biome, IntSupplier> caps = new EnumMap<>(SkyLayout.Biome.class);
        IntSupplier interval = () -> 200, min = () -> 24, max = () -> 64, countMin = () -> 1, countMax = () -> 1;
        DoubleSupplier chance = () -> 1, halfWidth = () -> 1, halfHeight = () -> 1;
        boolean farFirst, clearOfPerch, keepsUp;
        Placer placer;
        java.util.function.Predicate<Mob> counts = m -> true;
        java.util.function.BiPredicate<ServerLevel, ServerPlayer> shuns = (level, p) -> false;
        /** Null: {@code skySpawns.capRange}, and only those in chunks that tick. */
        @Nullable
        IntSupplier countRange;

        private Kind(String id, Supplier<? extends EntityType<? extends Mob>> type) {
            this.id = id;
            this.type = type;
            this.placer = (level, near, at, count) -> {
                List<Mob> out = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    Mob m = add(level, type.get(), i == 0 ? at : jitter(level.random, at, halfWidth.getAsDouble(), halfHeight.getAsDouble()));
                    if (m != null) out.add(m);
                }
                return out;
            };
        }

        /** It lives in sky biome {@code b}, at most {@code cap} near one player there (single creatures, not groups). */
        public Kind in(SkyLayout.Biome b, IntSupplier cap) {
            caps.put(b, cap);
            return this;
        }

        /** Tried every {@code ticks} near each player, coming with {@code chance}. */
        public Kind every(IntSupplier ticks, DoubleSupplier chance) {
            this.interval = ticks;
            this.chance = chance;
            return this;
        }

        /** How far sideways from the player it appears; {@code farFirst}: the farthest ticking spot of those tried wins. */
        public Kind distance(IntSupplier min, IntSupplier max, boolean farFirst) {
            this.min = min;
            this.max = max;
            this.farFirst = farFirst;
            return this;
        }

        /** How many come at once (never past the cap). */
        public Kind count(IntSupplier min, IntSupplier max) {
            this.countMin = min;
            this.countMax = max;
            return this;
        }

        /** The clear air it needs round the spot: half its width and half its height, blocks. */
        public Kind air(DoubleSupplier halfWidth, DoubleSupplier halfHeight) {
            this.halfWidth = halfWidth;
            this.halfHeight = halfHeight;
            return this;
        }

        /** Which of its type count toward the cap (all by default); one in a chunk that does not tick never does. */
        public Kind counting(java.util.function.Predicate<Mob> which) {
            this.counts = which;
            return this;
        }

        /** All of its type out to {@code range} count toward the cap, those in chunks that no longer tick too: for the few big ones seen from afar. */
        public Kind countingOutTo(IntSupplier range) {
            this.countRange = range;
            return this;
        }

        /** Players it stays away from for now. */
        public Kind shunning(java.util.function.BiPredicate<ServerLevel, ServerPlayer> whom) {
            this.shuns = whom;
            return this;
        }

        /** It leaves the air round the Elder Perch ({@code skySpawns.perchClear}) to the dragons. */
        public Kind clearOfPerch() {
            this.clearOfPerch = true;
            return this;
        }

        /** It keeps up with a flyer ({@link Heading}): tried more often the faster they go, mostly ahead of them, and those left behind no longer take up its room. */
        public Kind keepingUp() {
            this.keepsUp = true;
            return this;
        }

        /** Its own way of placing a group; by default each is added at the spot, spread through the clear air. */
        public Kind placedBy(Placer p) {
            this.placer = p;
            return this;
        }

        public int cap(SkyLayout.Biome b) {
            IntSupplier c = caps.get(b);
            return c == null ? 0 : c.getAsInt();
        }
    }

    private static final List<Kind> KINDS = new CopyOnWriteArrayList<>();

    public static Kind kind(String id, Supplier<? extends EntityType<? extends Mob>> type) {
        return new Kind(id, type);
    }

    /** Adds a kind (at mod construction). */
    public static Kind register(Kind k) {
        KINDS.add(k);
        return k;
    }

    /** The registered kind {@code id}; null if none. */
    @Nullable
    public static Kind byId(String id) {
        for (Kind k : KINDS) if (k.id.equals(id)) return k;
        return null;
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        long t = level.getGameTime();
        Heading.Params flight = SkySpawnConfig.flight();
        follow(level);
        int parts = Math.max(1, (int) Math.ceil(flight.tries()));
        for (int i = 0; i < KINDS.size(); i++) {
            Kind k = KINDS.get(i);
            int every = k.interval.getAsInt();
            // Each kind on its own tick, so they never all search at once.
            // For one on the move, more tries between those everybody gets.
            boolean mine = every > 0 && (t + i * 7L) % every == 0, more = k.keepsUp && !mine && every > 0 && (t + i * 7L) % Math.max(1, every / parts) == 0;
            if (!mine && !more || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) continue;
            for (ServerPlayer p : List.copyOf(level.players()))
                if (!p.isSpectator() && inSky(p.getY()) && !k.shuns.test(level, p) && level.random.nextDouble() < k.chance.getAsDouble()
                        * (mine ? 1 : (heading(p).tries(flight) - 1) / Math.max(1, parts - 1))) trySpawnNear(level, k, p);
        }
    }

    private record Flight(Vec3 at, Heading way) {}

    /** How each player in the End moves, by id: only those who are there now. */
    private static Map<java.util.UUID, Flight> flights = Map.of();

    /** Once a tick: a client moves its own player, so the server knows the way only by where they were. */
    private static void follow(ServerLevel level) {
        Map<java.util.UUID, Flight> now = new java.util.HashMap<>();
        for (ServerPlayer p : level.players()) {
            Flight was = flights.get(p.getUUID());
            Vec3 at = p.position();
            now.put(p.getUUID(), new Flight(at, was == null ? Heading.STILL : was.way.step(at.x - was.at.x, at.z - was.at.z, SkySpawnConfig.jump())));
        }
        flights = now;
    }

    static Heading heading(ServerPlayer p) {
        Flight f = flights.get(p.getUUID());
        return f == null ? Heading.STILL : f.way;
    }

    /** Whether a player at height {@code y} is up in the sky layer (or just under it, coming through the veil). */
    static boolean inSky(double y) {
        return y >= SkyConfig.biomeBottom() - SkySpawnConfig.playerBelow();
    }

    /** The sky biome at {@code at}; null outside them. */
    @Nullable
    public static SkyLayout.Biome skyBiome(ServerLevel level, BlockPos at) {
        Holder<Biome> h = level.getBiome(at);
        for (SkyLayout.Biome b : SkyLayout.Biome.values())
            if (h.is(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(b.id)))) return b;
        return null;
    }

    /** One group of {@code k} near {@code p} if a spot fits and the biome there has room under the cap. No chance roll. */
    public static List<? extends Mob> trySpawnNear(ServerLevel level, Kind k, ServerPlayer p) {
        return trySpawnNear(level, k, p, k.keepsUp ? heading(p) : Heading.STILL);
    }

    /** As above for a player who goes {@code way}. Public for tests. */
    public static List<? extends Mob> trySpawnNear(ServerLevel level, Kind k, ServerPlayer p, Heading way) {
        Heading.Params flight = SkySpawnConfig.flight();
        int range = k.countRange != null ? k.countRange.getAsInt() : SkySpawnConfig.capRange();
        AABB box = new AABB(p.getX() - range, SkyConfig.biomeBottom() - 16, p.getZ() - range, p.getX() + range, level.getMaxBuildHeight() + 16, p.getZ() + range);
        List<? extends Mob> about = level.getEntities(k.type.get(), box, m -> m.isAlive() && k.counts.test(m) && (k.countRange != null || level.isPositionEntityTicking(m.blockPosition())));
        int near = (int) about.stream().filter(m -> way.counts(flight, m.getX() - p.getX(), m.getZ() - p.getZ())).count();
        int most = 0;
        for (SkyLayout.Biome b : k.caps.keySet()) most = Math.max(most, k.cap(b));
        // Those left behind count again once there are many: flying in rings never fills the sky.
        if (near >= most || about.size() >= most * SkySpawnConfig.behind()) return List.of();
        RandomSource r = level.random;
        double lo = k.min.getAsInt(), hi = Math.max(lo, k.max.getAsInt());
        double[] dist = new double[SkySpawnConfig.tries()];
        for (int i = 0; i < dist.length; i++) dist[i] = lo + r.nextDouble() * (hi - lo);
        if (k.farFirst) Arrays.sort(dist);
        for (int i = dist.length - 1; i >= 0; i--) {
            double a = way.bearing(flight, r.nextDouble(), r.nextDouble());
            Vec3 at = new Vec3(p.getX() + Math.cos(a) * dist[i], height(level, k, p.getY(), r), p.getZ() + Math.sin(a) * dist[i]);
            SkyLayout.Biome b = fits(level, k, at);
            if (b == null) continue;
            int room = k.cap(b) - near;
            int cMin = Math.max(1, k.countMin.getAsInt());
            if (room < Math.min(cMin, k.cap(b))) continue; // it waits for room for a whole group, never a school of one
            int cMax = Math.max(cMin, k.countMax.getAsInt());
            List<? extends Mob> out = k.placer.place(level, p, at, Math.min(room, cMin + r.nextInt(cMax - cMin + 1)));
            if (!out.isEmpty()) return out;
        }
        return List.of();
    }

    /** A height near the player's, with the kind's clear air inside the sky biomes and under the build top. */
    private static double height(ServerLevel level, Kind k, double playerY, RandomSource r) {
        double hh = k.halfHeight.getAsDouble();
        double bottom = SkyConfig.biomeBottom() + hh + 1, top = Math.max(bottom, level.getMaxBuildHeight() - hh - 2);
        return Mth.clamp(playerY + (r.nextDouble() * 2 - 1) * SkySpawnConfig.upDown(), bottom, top);
    }

    /** The sky biome at {@code at} if {@code k} may spawn there: a ticking chunk, its biome, clear air; null if not. */
    @Nullable
    public static SkyLayout.Biome fits(ServerLevel level, Kind k, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        double w = k.halfWidth.getAsDouble(), hh = k.halfHeight.getAsDouble();
        // The whole box in ticking chunks: the clear-air check below never loads one.
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2)
                if (!level.isPositionEntityTicking(BlockPos.containing(at.x + sx * w, at.y, at.z + sz * w))) return null;
        if (!level.isPositionEntityTicking(pos)) return null;
        SkyLayout.Biome b = skyBiome(level, pos);
        if (b == null || k.cap(b) <= 0) return null;
        if (k.clearOfPerch && b == SkyLayout.Biome.HIGH_ROOST && nearPerch(level, at)) return null;
        return clear(level, new AABB(at.x - w, at.y - hh, at.z - w, at.x + w, at.y + hh, at.z + w)) ? b : null;
    }

    /** Whether nothing solid or liquid stands in {@code box}. */
    public static boolean clear(ServerLevel level, AABB box) {
        return level.noBlockCollision(null, box) && !level.containsAnyLiquid(box);
    }

    /** Whether {@code at} is within {@code skySpawns.perchClear} of an Elder Perch's nest. */
    public static boolean nearPerch(ServerLevel level, Vec3 at) {
        int d = SkySpawnConfig.perchClear();
        if (d <= 0 || level.dimension() != Level.END) return false;
        SkyLayout.Roost r = SkyLayout.roostAt(EndLattice.get(level.getServer()), SkyConfig.layout(), at.x, at.z);
        return r != null && r.nest() != null && at.distanceToSqr(r.nest()[0] + 0.5, r.nest()[1], r.nest()[2] + 0.5) < (double) d * d;
    }

    static Vec3 jitter(RandomSource r, Vec3 at, double w, double h) {
        return at.add((r.nextDouble() * 2 - 1) * w, (r.nextDouble() * 2 - 1) * h, (r.nextDouble() * 2 - 1) * w);
    }

    /** Adds one {@code type} at {@code at} as a natural spawn; null if it does not fit or something refused it. */
    @Nullable
    public static <T extends Mob> T add(ServerLevel level, EntityType<T> type, Vec3 at) {
        T m = type.create(level);
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360F, 0);
        if (!level.noCollision(m) || !EventHooks.checkSpawnPosition(m, level, MobSpawnType.NATURAL)) return null;
        EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.NATURAL, null);
        if (m.isSpawnCancelled()) return null;
        return level.addFreshEntity(m) ? m : null;
    }
}
