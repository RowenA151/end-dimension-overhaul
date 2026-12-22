package io.github.rowena151.endoverhaul.weather;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.EyrieLayout;
import io.github.rowena151.endoverhaul.dragon.Roost;
import io.github.rowena151.endoverhaul.ground.Scorching;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Domain weather (T14): each living domain has a weather of its own, rolled by the server ({@link WeatherMath}) while
 * someone stands in it, weighted by the domain's age, and synced to the players in it. Stored on the Overworld, beside
 * the domain registry. While a weather lasts, this also runs its server side: the Dragon Storm's purple lightning
 * (scorching End Stone) and its opened Breathblooms, the Ember Fall's quickened growth, and the Mote Swarm's few real
 * motes. Creatures ask {@link #kindAt} (the dragon, Grazers, Wyrms, Chorus Crawlers).
 */
public final class DomainWeather extends SavedData {
    public static final String NAME = "endoverhaul_weather";

    /** Blocks an Ember Fall quickens: chorus flowers, Grove Sprouts, Breath Moss, Domain Coral, Driftvine. */
    public static final TagKey<Block> EMBER_GROWABLES = TagKey.create(Registries.BLOCK, EndOverhaul.id("ember_growables"));

    private final Map<Long, WeatherMath.State> states = new HashMap<>();

    /** Game tests: a weather forced inside a box (the superflat test world has no domains). Safe across parallel tests. */
    public record TestZone(AABB box, WeatherKind kind) {}

    private static final List<TestZone> TEST_ZONES = new CopyOnWriteArrayList<>();

    /** Counts for tests and the smoke test. */
    public static final class Stats {
        public volatile int strikes, scorched, grown, opened, motes, rolls;
    }

    public static final Stats STATS = new Stats();

    /** The domains with a player in them at the last second's look, and their players. Server thread only. */
    private static Map<Long, Present> present = Map.of();
    /** Ticks to each storm domain's next strike. Server thread only. */
    private static final Map<Long, Integer> strikeIn = new HashMap<>();
    /** The weather each player was last told about. Server thread only. */
    private static final Map<UUID, Sync> sent = new HashMap<>();

    /** Storm strikes told to the players and not yet fallen. Server thread only. */
    private static final List<Pending> pending = new ArrayList<>();

    private record Pending(BlockPos at, long due) {}

    private record Present(io.github.rowena151.endoverhaul.lattice.Domain domain, List<ServerPlayer> players) {}

    public static DomainWeather get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DomainWeather::new, DomainWeather::load), NAME);
    }

    public WeatherMath.State state(CellPos cell) {
        return state(cell.key());
    }

    /** A domain's weather (main or wild: each domain has weather of its own). */
    public WeatherMath.State state(io.github.rowena151.endoverhaul.lattice.Domain d) {
        return state(d.key());
    }

    public WeatherMath.State state(long key) {
        return states.getOrDefault(key, WeatherMath.State.CLEAR);
    }

    public void set(CellPos cell, WeatherMath.State s) {
        set(cell.key(), s);
    }

    public void set(long key, WeatherMath.State s) {
        if (s.equals(states.get(key))) return;
        states.put(key, s);
        setDirty();
    }

    /** The weather a state shows at {@code now}: a weather past its end, or a Mote Swarm by day, is clear. */
    public static WeatherKind active(WeatherMath.State s, long now, boolean night) {
        if (s.kind() == WeatherKind.CLEAR || now >= s.until() || now < s.start()) return WeatherKind.CLEAR;
        return s.kind() == WeatherKind.MOTE_SWARM && !night ? WeatherKind.CLEAR : s.kind();
    }

    /** The weather at End block (x, z): its living domain's, or clear (outside one, the Wastes, a slain domain, not the End). */
    public static WeatherKind kindAt(ServerLevel level, double x, double z) {
        for (TestZone t : TEST_ZONES)
            if (x >= t.box().minX && x <= t.box().maxX && z >= t.box().minZ && z <= t.box().maxZ) return t.kind();
        if (level.dimension() != Level.END || !EndOverhaulConfig.weatherEnabled()) return WeatherKind.CLEAR;
        var c = Domains.livingAt(level, x, z);
        if (c == null) return WeatherKind.CLEAR;
        return active(get(level.getServer()).state(c), level.getGameTime(), WeatherMath.night(level.getDayTime()));
    }

    public static WeatherKind kindAt(ServerLevel level, BlockPos pos) {
        return kindAt(level, pos.getX() + 0.5, pos.getZ() + 0.5);
    }

    /** Tests: forces {@code kind} inside {@code box} until {@link #clearTest} (always in a finally). */
    public static TestZone testWeather(AABB box, WeatherKind kind) {
        TestZone z = new TestZone(box, kind);
        TEST_ZONES.add(z);
        return z;
    }

    public static void clearTest(TestZone z) {
        TEST_ZONES.remove(z);
    }

    /** The domain's age in days: since the world began, or since its resummon. */
    public static double ageDays(ServerLevel level, Cluster c) {
        return ageDays(level, c.main());
    }

    /** As {@link #ageDays(ServerLevel, Cluster)}, for any domain. */
    public static double ageDays(ServerLevel level, io.github.rowena151.endoverhaul.lattice.Domain c) {
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c);
        long now = level.getGameTime();
        long age = entry == null || entry.stateSince() == entry.firstSeen() ? now : now - entry.stateSince();
        return age / 24000.0;
    }

    /** Forces {@code kind} in domain {@code cell} for {@code ticks} (the admin command); clear ends it with no cooldown. */
    public static void force(ServerLevel end, CellPos cell, WeatherKind kind, int ticks) {
        force(end, cell.key(), kind, ticks);
    }

    /** As {@link #force(ServerLevel, CellPos, WeatherKind, int)}, by domain key (main or wild). */
    public static void force(ServerLevel end, long key, WeatherKind kind, int ticks) {
        get(end.getServer()).set(key, WeatherMath.force(kind, end.getGameTime(), ticks));
        strikeIn.remove(key);
        syncAll(end);
    }

    // ---- sync ----

    /**
     * What a client is told: the weather of the domain its player stands in, its times, the domain, and its perch; or,
     * for a player outside every domain, a Dragon Storm over the domain whose storm is seen from there.
     */
    public record Sync(int kind, long start, long until, int x, int z, int radius, int perchX, int perchZ) implements CustomPacketPayload {
        public static final Sync NONE = new Sync(0, 0, 0, 0, 0, 0, 0, 0);
        public static final Type<Sync> TYPE = new Type<>(EndOverhaul.id("domain_weather"));
        public static final StreamCodec<FriendlyByteBuf, Sync> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.kind());
            buf.writeLong(p.start());
            buf.writeLong(p.until());
            buf.writeInt(p.x());
            buf.writeInt(p.z());
            buf.writeVarInt(p.radius());
            buf.writeInt(p.perchX());
            buf.writeInt(p.perchZ());
        }, buf -> new Sync(buf.readVarInt(), buf.readLong(), buf.readLong(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readInt(), buf.readInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public WeatherKind weather() {
            return WeatherKind.byOrdinal(kind);
        }
    }

    /** A Dragon Storm's bolt will fall on {@code at} (the air over its column) in {@code ticks}. */
    public record StrikeWarning(BlockPos at, int ticks) implements CustomPacketPayload {
        public static final Type<StrikeWarning> TYPE = new Type<>(EndOverhaul.id("strike_warning"));
        public static final StreamCodec<FriendlyByteBuf, StrikeWarning> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBlockPos(p.at());
            buf.writeVarInt(p.ticks());
        }, buf -> new StrikeWarning(buf.readBlockPos(), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: what shows a coming strike (client/StormGround); nothing on a server. */
    public static volatile java.util.function.Consumer<StrikeWarning> clientWarn = w -> {};
    /** On the client: what shows a purple bolt landing on a spot; nothing on a server. */
    public static volatile java.util.function.Consumer<BlockPos> clientStruck = at -> {};

    /** On the client: the last weather the server sent. Plain data, no client classes. */
    public static volatile Sync clientSync = Sync.NONE;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
                .playToClient(Sync.TYPE, Sync.STREAM_CODEC, (payload, ctx) -> clientSync = payload)
                .playToClient(StrikeWarning.TYPE, StrikeWarning.STREAM_CODEC, (payload, ctx) -> clientWarn.accept(payload)));
        NeoForge.EVENT_BUS.addListener(DomainWeather::onLevelTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            present = Map.of();
            strikeIn.clear();
            pending.clear();
            sent.clear();
            brought.clear();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> sent.remove(e.getEntity().getUUID()));
        // Chorus Crawlers work at double speed in an Ember Fall.
        io.github.rowena151.endoverhaul.crawler.ChorusCrawler.WORK_RATE = c -> c.level() instanceof ServerLevel sl
                && kindAt(sl, c.getX(), c.getZ()) == WeatherKind.EMBER_FALL ? EndOverhaulConfig.emberCrawlerRate() : 1;
    }

    private static Sync syncFor(ServerLevel end, DomainWeather data, ServerPlayer p, long now, boolean night) {
        if (!EndOverhaulConfig.weatherEnabled() || end.dimension() != Level.END) return Sync.NONE;
        var c = Domains.livingAt(end, p.getX(), p.getZ());
        // Outside every domain, a Dragon Storm over the one whose storm can be seen from here is told too (only that:
        // its storm bank is seen from afar, its other weathers are not). The client knows by the domain's radius that
        // the player is outside it, and uses it for the far sky only.
        boolean outside = c == null;
        if (outside) c = Domains.layerNear(end, p.getX(), p.getZ());
        if (c == null) return Sync.NONE;
        WeatherMath.State s = data.state(c);
        WeatherKind k = active(s, now, night);
        if (k == WeatherKind.CLEAR || outside && k != WeatherKind.DRAGON_STORM) return Sync.NONE;
        int[] layer = Domains.layerOf(end, c);
        int[] perch = Domains.perch(end, c);
        // A Mote Swarm that dawn cuts short ends at dawn on the client too.
        long until = k == WeatherKind.MOTE_SWARM ? Math.min(s.until(), now + untilDawn(end.getDayTime())) : s.until();
        return new Sync(k.ordinal(), s.start(), until, layer[0], layer[1], layer[2], perch[0], perch[1]);
    }

    private static long untilDawn(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t < 23000L ? 23000L - t : 24000L - t + 23000L;
    }

    private static void send(ServerPlayer p, Sync s) {
        Sync last = sent.get(p.getUUID());
        if (s.equals(last)) return;
        sent.put(p.getUUID(), s);
        if (p.connection == null || !p.connection.hasChannel(Sync.TYPE)) return; // a test player, or a client without the mod
        PacketDistributor.sendToPlayer(p, s);
    }

    private static void syncAll(ServerLevel end) {
        DomainWeather data = get(end.getServer());
        long now = end.getGameTime();
        boolean night = WeatherMath.night(end.getDayTime());
        for (ServerPlayer p : end.getServer().getPlayerList().getPlayers())
            send(p, p.level() == end ? syncFor(end, data, p, now, night) : Sync.NONE);
    }

    // ---- the server's tick ----

    private static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        long now = level.getGameTime();
        if (now % 20 == 0) second(level, now);
        land(level, now);
        if (!EndOverhaulConfig.weatherEnabled()) return;
        DomainWeather data = get(level.getServer());
        boolean night = WeatherMath.night(level.getDayTime());
        for (Map.Entry<Long, Present> en : present.entrySet()) {
            WeatherKind k = active(data.state(en.getValue().domain()), now, night);
            if (k != WeatherKind.CLEAR) effects(level, en.getKey(), en.getValue(), k, now);
        }
    }

    /** Once a second: which domains have players, their weather's next step, and what each player is told. */
    private static void second(ServerLevel end, long now) {
        DomainWeather data = get(end.getServer());
        boolean night = WeatherMath.night(end.getDayTime());
        Map<Long, Present> here = new HashMap<>();
        if (EndOverhaulConfig.weatherEnabled())
            for (ServerPlayer p : end.players()) {
                if (!p.isAlive()) continue; // a spectator counts: the weather is seen, but it touches nothing round them
                var c = Domains.livingAt(end, p.getX(), p.getZ());
                if (c != null) here.computeIfAbsent(c.key(), k -> new Present(c, new ArrayList<>())).players().add(p);
            }
        present = here;
        boolean check = now % EndOverhaulConfig.weatherCheckTicks() < 20;
        for (Present p : here.values()) {
            WeatherMath.State s = data.state(p.domain());
            if (s.kind() == WeatherKind.CLEAR && !check) continue; // a weather is rolled only at a check; one under way may end any second
            boolean enhanced = false;
            for (ServerPlayer sp : p.players())
                if (!sp.isSpectator()) enhanced |= io.github.rowena151.endoverhaul.worldgen.EyrieGen.groveFactor(end.getSeed(), sp.getX(), sp.getZ(), 2.0) > 1.0;
            double ember = EyrieLayout.weatherWeight(WeatherKind.EMBER_FALL.id(), enhanced, EndOverhaulConfig.weatherEnhancedEmber());
            WeatherMath.State next = WeatherMath.step(s, now, night, ageDays(end, p.domain()), ember, end.random.nextDouble(), end.random.nextDouble(),
                    EndOverhaulConfig.weatherWeights(), EndOverhaulConfig.weatherTiming());
            if (next != s) {
                if (next.kind() != WeatherKind.CLEAR) STATS.rolls++;
                data.set(p.domain().key(), next);
                strikeIn.remove(p.domain().key());
                EndOverhaul.LOGGER.debug("Domain {} weather: {}", p.domain(), next.kind().id());
            }
        }
        for (ServerPlayer p : end.getServer().getPlayerList().getPlayers())
            send(p, p.level() == end ? syncFor(end, data, p, now, night) : Sync.NONE);
    }

    private static void effects(ServerLevel end, long key, Present p, WeatherKind k, long now) {
        switch (k) {
            case DRAGON_STORM -> {
                int left = strikeIn.getOrDefault(key, -1);
                if (left < 0) left = WeatherMath.strikeGap(end.random.nextDouble(), EndOverhaulConfig.stormStrikeMin(), EndOverhaulConfig.stormStrikeMax());
                if (--left <= 0) {
                    BlockPos at = strikeTarget(end, p.domain(), p.players());
                    if (at != null) warnOf(end, at, now);
                    left = WeatherMath.strikeGap(end.random.nextDouble(), EndOverhaulConfig.stormStrikeMin(), EndOverhaulConfig.stormStrikeMax());
                }
                strikeIn.put(key, left);
                touchBlocks(end, p.players(), k);
            }
            case EMBER_FALL -> touchBlocks(end, p.players(), k);
            case MOTE_SWARM -> {
                long start = get(end.getServer()).state(p.domain()).start();
                if (now % 20 == 0) for (ServerPlayer sp : p.players()) if (!sp.isSpectator()) topUpMotes(end, sp, start);
            }
            default -> {}
        }
    }

    /** One purple strike: on a pillar top or the perch, or on open ground near a player in the domain; it scorches End Stone. */
    public static BlockPos stormStrike(ServerLevel end, Cluster c, List<ServerPlayer> players) {
        return stormStrike(end, c.main(), players);
    }

    /** As {@link #stormStrike(ServerLevel, Cluster, List)} for any domain: a wild dragon's has no pillars, so its own strikes fall on its nest. */
    public static BlockPos stormStrike(ServerLevel end, io.github.rowena151.endoverhaul.lattice.Domain c, List<ServerPlayer> players) {
        BlockPos at = strikeTarget(end, c, players);
        if (at != null) strike(end, at);
        return at;
    }

    /** Where the storm's next strike falls, or null (nothing loaded or only void there). */
    private static BlockPos strikeTarget(ServerLevel end, io.github.rowena151.endoverhaul.lattice.Domain c, List<ServerPlayer> players) {
        BlockPos at = null;
        List<ServerPlayer> on = players.stream().filter(sp -> !sp.isSpectator()).toList();
        if (!on.isEmpty() && end.random.nextDouble() < EndOverhaulConfig.stormGroundShare()) {
            ServerPlayer p = on.get(end.random.nextInt(on.size()));
            double a = end.random.nextDouble() * Math.PI * 2;
            int lo = EndOverhaulConfig.stormGroundMin(), hi = EndOverhaulConfig.stormGroundMax();
            double d = lo + end.random.nextDouble() * (hi - lo);
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            if (Domains.livingAt(end, x + 0.5, z + 0.5) != null) at = Roost.ground(end, x, z);
        }
        if (at == null) {
            int[] perch = Domains.perch(end, c);
            at = c.isWild() ? Roost.ground(end, perch[0], perch[1]) : Roost.stormTarget(end, c.cell(), perch);
        }
        return at;
    }

    /** Tells the players near {@code at} that a bolt is coming, and strikes there once the warning has run (at once with none). */
    public static void warnOf(ServerLevel level, BlockPos at, long now) {
        int ticks = io.github.rowena151.endoverhaul.config.DomainSkyConfig.strikeWarnTicks();
        if (ticks <= 0) {
            strike(level, at);
            return;
        }
        pending.add(new Pending(at, now + ticks));
        StrikeWarning w = new StrikeWarning(at, ticks);
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(Vec3.atCenterOf(at)) <= 256.0 * 256.0 && p.connection != null && p.connection.hasChannel(StrikeWarning.TYPE))
                PacketDistributor.sendToPlayer(p, w);
    }

    /** Lets the warned strikes fall that are due (a chunk unloaded meanwhile is not struck). */
    private static void land(ServerLevel end, long now) {
        if (pending.isEmpty()) return;
        for (java.util.Iterator<Pending> it = pending.iterator(); it.hasNext();) {
            Pending s = it.next();
            if (now < s.due()) continue;
            it.remove();
            if (end.isLoaded(s.at())) strike(end, s.at());
        }
    }

    /** A purple bolt at {@code at} (the top of its column), and the End Stone round it scorched. Returns the blocks scorched. */
    public static int strike(ServerLevel level, BlockPos at) {
        Roost.strike(level, at, ModWeather.DRAGON_LIGHTNING.get());
        STATS.strikes++;
        int n = Scorching.scorch(level, Vec3.atBottomCenterOf(at).add(0, -0.5, 0), EndOverhaulConfig.stormScorchRadius());
        STATS.scorched += n;
        level.playSound(null, at, ModSounds.WEATHER_STRIKE.get(), net.minecraft.sounds.SoundSource.WEATHER, 2.0F,
                0.6F + level.random.nextFloat() * 0.2F);
        return n;
    }

    /** A few random blocks round each player: a storm opens Breathblooms, an Ember Fall quickens what grows. */
    private static void touchBlocks(ServerLevel level, List<ServerPlayer> players, WeatherKind k) {
        int n = EndOverhaulConfig.weatherBlocksPerTick(), r = EndOverhaulConfig.weatherBlockRange(), ry = Math.max(1, r / 2);
        RandomSource rand = level.random;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (ServerPlayer p : players)
            for (int i = 0; i < n && !p.isSpectator(); i++) {
                m.set(p.getBlockX() + rand.nextInt(2 * r + 1) - r, p.getBlockY() + rand.nextInt(2 * ry + 1) - ry, p.getBlockZ() + rand.nextInt(2 * r + 1) - r);
                if (!level.isLoaded(m)) continue;
                touch(level, m.immutable(), k);
            }
    }

    /** What the weather does to one block. Public for tests. Returns whether it did anything. */
    public static boolean touch(ServerLevel level, BlockPos pos, WeatherKind k) {
        BlockState s = level.getBlockState(pos);
        if (k == WeatherKind.DRAGON_STORM) {
            if (!s.is(ModBloom.BREATHBLOOM.get())) return false;
            boolean done = stormBloom(level, pos);
            if (done) STATS.opened++;
            return done;
        }
        if (k != WeatherKind.EMBER_FALL || !s.is(EMBER_GROWABLES)) return false;
        if (s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.GroveSproutBlock sprout) {
            if (level.random.nextDouble() >= EndOverhaulConfig.emberSproutChance()) return false;
            boolean grew = sprout.grow(level, pos, level.random);
            if (grew) STATS.grown++;
            return grew;
        }
        if (!s.isRandomlyTicking()) return false;
        s.randomTick(level, pos, level.random);
        STATS.grown++;
        level.sendParticles(ModWeather.EMBER_MOTE.get(), pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.0);
        return true;
    }

    /** A storm opens a Breathbloom wide: full power, and a spent one too. Returns whether it changed. */
    public static boolean stormBloom(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!s.is(ModBloom.BREATHBLOOM.get())) return false;
        if (s.getValue(BreathbloomBlock.OPEN) && s.getValue(BreathbloomBlock.POWER) == 15) return false;
        BlockState fresh = s.setValue(BreathbloomBlock.SPENT, false);
        if (fresh != s) {
            level.setBlock(pos, fresh, Block.UPDATE_ALL);
            // A spent bloom's day-long tick would keep the storm's power on it long after; its usual re-check takes over.
            level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos));
        }
        BreathbloomBlock.open(level, pos, fresh, 15);
        return true;
    }

    /** Swarm motes brought to each player in the swarm that started at [0]: [1] of them so far. Server thread only. */
    private static final Map<UUID, long[]> brought = new HashMap<>();

    /**
     * Brings a player in a Mote Swarm (that started at {@code swarmStart}) up to {@code weather.swarmMotesPerPlayer}
     * real swarm motes, at most that many over the whole swarm: a caught one is not replaced. Returns the ones it added.
     */
    public static int topUpMotes(ServerLevel level, ServerPlayer p, long swarmStart) {
        int want = EndOverhaulConfig.swarmMotesPerPlayer(), r = EndOverhaulConfig.swarmMoteRange();
        long[] b = brought.compute(p.getUUID(), (k, v) -> v == null || v[0] != swarmStart ? new long[] {swarmStart, 0} : v);
        if (want <= 0 || b[1] >= want) return 0;
        int have = level.getEntitiesOfClass(VoidMote.class, p.getBoundingBox().inflate(r), VoidMote::swarm).size();
        int added = 0;
        for (int i = 0; i < 4 && have + added < want && b[1] < want; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, d = 4 + level.random.nextDouble() * (r - 4);
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            BlockPos ground = Roost.ground(level, x, z);
            if (ground == null || Math.abs(ground.getY() - p.getY()) > r) continue;
            BlockPos at = ground.above(2 + level.random.nextInt(4));
            if (!VoidMote.openAt(level, at)) continue;
            VoidMote m = ModMotes.VOID_MOTE.get().create(level);
            if (m == null) continue;
            m.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 0, 0);
            m.setHome(at);
            m.setSwarm(true);
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            if (m.isSpawnCancelled()) continue;
            level.addFreshEntity(m);
            added++;
            b[1]++;
            STATS.motes++;
        }
        return added;
    }

    // ---- saving ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, WeatherMath.State> e : states.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putLong("cell", e.getKey());
            t.putString("kind", e.getValue().kind().id());
            t.putLong("start", e.getValue().start());
            t.putLong("until", e.getValue().until());
            t.putLong("next", e.getValue().nextAllowed());
            list.add(t);
        }
        tag.put("domains", list);
        return tag;
    }

    private static DomainWeather load(CompoundTag tag, HolderLookup.Provider registries) {
        DomainWeather w = new DomainWeather();
        for (Tag raw : tag.getList("domains", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            WeatherKind k = WeatherKind.byId(t.getString("kind"));
            w.states.put(t.getLong("cell"), new WeatherMath.State(k == null ? WeatherKind.CLEAR : k, t.getLong("start"), t.getLong("until"), t.getLong("next")));
        }
        return w;
    }
}
