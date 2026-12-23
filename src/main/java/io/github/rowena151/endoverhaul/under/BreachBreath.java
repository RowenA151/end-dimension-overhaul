package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * A Deep Breach breathes (docs/21). Every {@code breathEvery} ticks it draws breath, dust running down the shaft, and lets
 * it go: whoever is in the air in the shaft is carried up, unless they crouch. A block set on one of its natural vents
 * stops that vent, which hisses round it, and the breaths grow harder. With all of them stopped it holds its breath,
 * shudders, and blows: the stoppers fly off, everyone in the shaft is thrown out of its mouth and let down softly, and what
 * the breach had swallowed ({@link #SWALLOWED}) rains down round the rim. Then it is spent for {@code blowRest}.
 *
 * <p>Server thread only. Each phase is told to the players near with the shaft's shape, since a client has no seed to work
 * it out from; {@code client/BreachAir} draws it and moves its own player, the server the items.
 */
public final class BreachBreath {
    private BreachBreath() {}

    public static final ResourceKey<LootTable> SWALLOWED = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("gameplay/breach_swallowed"));

    public enum Phase { STILL, IN, OUT, STRAIN, BLOW }

    /** The open shaft from {@code bottom} up: x, z and radius for each block of height. {@code mouth} is the ground's height round its top. */
    public record Shape(int bottom, float[] rows, int mouth) {
        int height() {
            return rows.length / 3;
        }

        /** The row at height {@code y}; over or under the shaft, its end's. */
        int row(double y) {
            return Mth.clamp(Mth.floor(y) - bottom, 0, height() - 1) * 3;
        }

        public Vec3 axis(double y) {
            int i = row(y);
            return new Vec3(rows[i], y, rows[i + 1]);
        }

        public double radius(double y) {
            return rows[row(y) + 2];
        }

        /** Whether {@code p} is in the shaft, or in the air within {@code over} blocks above its mouth. */
        public boolean holds(Vec3 p, double over) {
            if (p.y < bottom || p.y > mouth + over) return false;
            int i = row(p.y);
            return Math.hypot(p.x - rows[i], p.z - rows[i + 1]) <= rows[i + 2] + 0.8;
        }
    }

    /** One phase of a breach's breath, {@code ticks} long; {@code power} 1 is an ordinary breath. It lifts at {@code speed}, up to {@code over} blocks over the mouth: the server's numbers, whatever this client's config says. */
    public record Breath(Shape shape, Phase phase, int ticks, float power, float speed, float over) implements CustomPacketPayload {
        public static final Type<Breath> TYPE = new Type<>(EndOverhaul.id("breach_breath"));
        private static final int MOST_ROWS = 1024;
        public static final StreamCodec<FriendlyByteBuf, Breath> STREAM_CODEC = StreamCodec.of((buf, b) -> {
            buf.writeVarInt(b.shape.bottom);
            buf.writeVarInt(b.shape.rows.length);
            for (float f : b.shape.rows) buf.writeFloat(f);
            buf.writeVarInt(b.shape.mouth);
            buf.writeEnum(b.phase);
            buf.writeVarInt(b.ticks);
            buf.writeFloat(b.power);
            buf.writeFloat(b.speed);
            buf.writeFloat(b.over);
        }, buf -> {
            int bottom = buf.readVarInt(), n = buf.readVarInt();
            if (n < 3 || n > MOST_ROWS * 3 || n % 3 != 0) throw new io.netty.handler.codec.DecoderException("a shaft of " + n + " numbers");
            float[] rows = new float[n];
            for (int i = 0; i < n; i++) rows[i] = buf.readFloat();
            return new Breath(new Shape(bottom, rows, buf.readVarInt()), buf.readEnum(Phase.class), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat());
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: what draws a breath and moves the player by it (set by {@code client/BreachAir}). */
    public static volatile Consumer<Breath> client = b -> {};

    /** A breach with someone near it. */
    public static final class Breach {
        final Shape shape;
        final List<BlockPos> vents;
        final BlockPos key;
        final Set<UUID> told = new HashSet<>();
        private Phase phase = Phase.STILL;
        private long until;
        private int stopped;
        private boolean blows;
        private List<ItemStack> swallowed = List.of();
        private int thrown;

        public Breach(Shape shape, List<BlockPos> vents, long now) {
            this.shape = shape;
            this.vents = List.copyOf(vents);
            key = BlockPos.containing(shape.rows[0], shape.bottom, shape.rows[1]);
            until = now + UnderConfig.breathEvery() / 4;
        }

        public Phase phase() {
            return phase;
        }

        public int vents() {
            return vents.size();
        }

        public Shape shape() {
            return shape;
        }

        /** What the last blow threw out, for tests. */
        public List<ItemStack> thrownOut() {
            return swallowed.subList(0, thrown);
        }

        /** The vents, for tests and the tour. */
        public List<BlockPos> ventSpots() {
            return vents;
        }
    }

    /** Until when each breach is spent after a blow, by {@link Breach#key}. */
    public static final class Spent extends SavedData {
        private static final String NAME = "endoverhaul_breach_breath";
        private final Map<Long, Long> until = new HashMap<>();

        public static Spent get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Spent::new, Spent::load), NAME);
        }

        public boolean is(Breach b, long now) {
            return until.getOrDefault(b.key.asLong(), 0L) > now;
        }

        void blown(Breach b, long now) {
            until.values().removeIf(t -> t <= now);
            until.put(b.key.asLong(), now + UnderConfig.blowRest());
            setDirty();
        }

        void forget(Breach b) {
            if (until.remove(b.key.asLong()) != null) setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag t = new CompoundTag();
            until.forEach((k, v) -> t.putLong(Long.toString(k), v));
            tag.put("spent", t);
            return tag;
        }

        public static Spent load(CompoundTag tag, HolderLookup.Provider registries) {
            Spent s = new Spent();
            CompoundTag t = tag.getCompound("spent");
            for (String k : t.getAllKeys()) s.until.put(Long.parseLong(k), t.getLong(k));
            return s;
        }
    }

    private static final Map<Level, Map<BlockPos, Breach>> KNOWN = new WeakHashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Breath.TYPE, Breath.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> client.accept(payload))));
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level) tick(level);
        });
    }

    private static Map<BlockPos, Breach> known(ServerLevel level) {
        return KNOWN.computeIfAbsent(level, k -> new HashMap<>());
    }

    /** Makes a shaft no site planned breathe. For tests: it stays until {@link #close}. */
    public static Breach open(ServerLevel level, Breach b) {
        known(level).put(b.key, b);
        return b;
    }

    public static void close(ServerLevel level, Breach b) {
        known(level).remove(b.key);
        Spent.get(level).forget(b);
    }

    /** The shaft of a site as a client is told of it. */
    static Shape shape(CaveSites.Site s, int mouth) {
        int bottom = CaveSites.slabTop(s) + 1, n = Math.max(1, mouth - bottom + 1);
        float[] rows = new float[n * 3];
        double[] lip = CaveSites.axis(s, s.floor());
        for (int i = 0; i < n; i++) {
            int y = bottom + i;
            double[] a = y < s.floor() ? lip : CaveSites.axis(s, y);
            rows[i * 3] = (float) a[0];
            rows[i * 3 + 1] = (float) a[1];
            rows[i * 3 + 2] = (float) (y < s.floor() ? s.rx() : y <= s.top() ? CaveSites.throatRadius(s, y) : CaveSites.shaftWidth(s, y));
        }
        return new Shape(bottom, rows, mouth);
    }

    /** The breach whose shaft is within {@code reach} blocks of {@code pos}, if its chunks are here to be read; null if none. */
    @Nullable
    public static Breach at(ServerLevel level, BlockPos pos, double reach) {
        var l = EndLattice.activeOrNull();
        if (l == null || level.dimension() != Level.END) return null;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        CaveSites.Site s = k < 0 ? null : sites.near(k, pos.getX(), pos.getZ());
        if (s == null || Math.hypot(pos.getX() - s.sx(), pos.getZ() - s.sz()) > reach) return null;
        double[] lip = CaveSites.axis(s, s.floor());
        BlockPos key = BlockPos.containing((float) lip[0], CaveSites.slabTop(s) + 1, (float) lip[1]);
        Breach have = known(level).get(key);
        if (have != null) return have;
        int r = (int) Math.ceil(s.kind().mouthR() * 1.3) + 4;
        if (!level.hasChunksAt(s.sx() - r, s.sz() - r, s.sx() + r, s.sz() + r)) return null;
        // the ground round the mouth: the middle one of a ring of heights, so neither a fang nor a gully counts for it
        int[] ground = new int[16];
        double[] a = CaveSites.axis(s, s.kind().breach().mouthFromY() + 10);
        for (int i = 0; i < ground.length; i++) {
            double t = i * Math.PI * 2 / ground.length;
            ground[i] = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(a[0] + Math.cos(t) * (r - 2)), Mth.floor(a[1] + Math.sin(t) * (r - 2)));
        }
        Arrays.sort(ground);
        int mouth = Math.max(s.top() + 4, ground[ground.length / 2]);
        List<BlockPos> vents = new ArrayList<>();
        for (int i = 1; i <= DeepBreachFeature.ledgeCount(s); i++) {
            BlockPos v = DeepBreachFeature.ventSpot(s, s.top() + i * Math.max(1, s.kind().ledgeStep()));
            if (vent(level, v)) vents.add(v);
        }
        for (int[] c : DeepBreachFeature.rimSpots(s))
            for (int y = s.kind().breach().mouthFromY() - 6; y <= mouth + 24; y++) {
                BlockPos v = new BlockPos(c[0], y, c[1]);
                if (!vent(level, v)) continue;
                vents.add(v);
                break;
            }
        Breach b = new Breach(shape(s, mouth), vents, level.getGameTime());
        known(level).put(b.key, b);
        return b;
    }

    private static boolean vent(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState b = level.getBlockState(pos);
        return b.is(ModUnder.BREATHING_SLATE.get()) && b.getValue(BreathingSlateBlock.NATURAL);
    }

    /** Whether a full block sits on the vent at {@code pos}: more slate only carries the draft on, and nothing that holds things is ever blown off. */
    private static boolean stopped(ServerLevel level, BlockPos pos) {
        BlockPos up = pos.above();
        BlockState b = level.getBlockState(up);
        return !b.is(ModUnder.BREATHING_SLATE.get()) && !b.hasBlockEntity() && b.getDestroySpeed(level, up) >= 0 && b.isCollisionShapeFullBlock(level, up);
    }

    private static void tick(ServerLevel level) {
        long now = level.getGameTime();
        if (level.dimension() == Level.END && now % 10 == 3 && UnderConfig.breathEvery() > 0)
            for (ServerPlayer p : level.players()) at(level, p.blockPosition(), UnderConfig.breathHeard());
        Map<BlockPos, Breach> known = KNOWN.get(level);
        if (known == null || known.isEmpty()) return;
        for (Breach b : List.copyOf(known.values())) {
            if (now % 10 == 3) {
                tell(level, b, now);
                if (b.told.isEmpty() && level.dimension() == Level.END && b.phase != Phase.BLOW) {
                    known.remove(b.key);
                    continue;
                }
                feel(level, b, now);
            }
            if (now >= b.until) next(level, b, now);
            if (b.phase == Phase.STRAIN && now % 4 == 0) strain(level, b, now);
            else if (b.stopped > 0 && now % 8 == 0) for (BlockPos v : b.vents) if (vent(level, v) && stopped(level, v)) hiss(level, v, 1);
            if (b.phase == Phase.OUT || b.phase == Phase.BLOW) carry(level, b, now);
        }
    }

    /** Keeps who is near, and shows someone who has just come what the breach is doing. */
    private static void tell(ServerLevel level, Breach b, long now) {
        Set<UUID> here = new HashSet<>();
        for (ServerPlayer p : level.players()) {
            if (!near(b, p)) continue;
            here.add(p.getUUID());
            if (!b.told.contains(p.getUUID()) && b.phase != Phase.STILL) send(p, b, (int) (b.until - now), power(level, b, now));
        }
        b.told.clear();
        b.told.addAll(here);
    }

    private static boolean near(Breach b, ServerPlayer p) {
        Vec3 a = b.shape.axis(p.getY());
        return Math.hypot(p.getX() - a.x, p.getZ() - a.z) <= UnderConfig.breathHeard();
    }

    private static void send(ServerPlayer p, Breach b, int ticks, float power) {
        if (ticks > 0 && p.connection != null && p.connection.hasChannel(Breath.TYPE)) PacketDistributor.sendToPlayer(p, new Breath(b.shape, b.phase, ticks, power, (float) speed(b.phase, power), (float) over(b.phase)));
    }

    /** How hard it breathes: harder with each stopped vent, faintly while it is spent. */
    private static float power(ServerLevel level, Breach b, long now) {
        if (Spent.get(level).is(b, now)) return (float) UnderConfig.breathSpent();
        return b.vents.isEmpty() ? 1 : 1 + (float) UnderConfig.breathHarder() * b.stopped / b.vents.size();
    }

    /** Looks at the vents: a newly stopped one hisses, higher the more there are; the last one makes it draw breath at once. */
    private static void feel(ServerLevel level, Breach b, long now) {
        int open = 0, stopped = 0;
        for (BlockPos v : b.vents) {
            if (!level.isLoaded(v)) return;
            if (!vent(level, v)) continue;
            if (stopped(level, v)) stopped++;
            else open++;
        }
        if (stopped > b.stopped) for (BlockPos v : b.vents) if (vent(level, v) && stopped(level, v)) {
            level.playSound(null, v.above(), ModSounds.BREACH_HISS.get(), SoundSource.BLOCKS, 0.9F, 0.7F + 0.8F * stopped / (stopped + open));
            hiss(level, v, 3);
        }
        b.stopped = stopped;
        boolean full = open == 0 && stopped >= UnderConfig.blowLeastVents() && !Spent.get(level).is(b, now);
        if (full && b.phase == Phase.STILL) b.until = Math.min(b.until, now + 20);
        if (!full && b.phase == Phase.STRAIN) enter(level, b, Phase.OUT, now); // let go: it only sighs
        b.blows = full;
    }

    private static void next(ServerLevel level, Breach b, long now) {
        switch (b.phase) {
            case STILL -> enter(level, b, Phase.IN, now);
            case IN -> enter(level, b, b.blows ? Phase.STRAIN : Phase.OUT, now);
            case STRAIN -> enter(level, b, Phase.BLOW, now);
            case OUT, BLOW -> enter(level, b, Phase.STILL, now);
        }
    }

    private static void enter(ServerLevel level, Breach b, Phase phase, long now) {
        float power = power(level, b, now);
        if (phase == Phase.STILL && b.phase == Phase.BLOW) throwOut(level, b, Integer.MAX_VALUE);
        b.phase = phase;
        int ticks = switch (phase) {
            case STILL -> Math.max(20, UnderConfig.breathEvery());
            case IN -> UnderConfig.breathInTicks();
            case OUT -> UnderConfig.breathOutTicks();
            case STRAIN -> UnderConfig.blowStrainTicks();
            case BLOW -> UnderConfig.blowTicks();
        };
        b.until = now + ticks;
        if (phase == Phase.BLOW) blow(level, b, now);
        if (phase == Phase.STILL) return;
        for (ServerPlayer p : level.players()) if (near(b, p)) send(p, b, ticks, power);
    }

    /** Breath forced out round the foot of what stops a vent. */
    private static void hiss(ServerLevel level, BlockPos vent, int much) {
        Vec3 c = Vec3.atBottomCenterOf(vent.above());
        for (int i = 0; i < 2 * much; i++) {
            double t = level.random.nextDouble() * Math.PI * 2;
            level.sendParticles(ModWeather.ABYSS_BREATH.get(), c.x + Math.cos(t) * 0.75, c.y + 0.1, c.z + Math.sin(t) * 0.75, 0, Math.cos(t), 0.25, Math.sin(t), 0.12);
        }
    }

    /** It holds its breath: the stoppers jump on their vents and the rim shakes, harder and harder. */
    private static void strain(ServerLevel level, Breach b, long now) {
        double grown = 1 - (b.until - now) / (double) Math.max(1, UnderConfig.blowStrainTicks());
        for (BlockPos v : b.vents) {
            if (!vent(level, v) || !stopped(level, v)) continue;
            hiss(level, v, 2);
            Stir.shake(level, Vec3.atBottomCenterOf(v.above(2)), 1.5, 0.3 + 0.7 * grown);
        }
        Vec3 a = b.shape.axis(b.shape.mouth);
        Stir.shake(level, a, b.shape.radius(b.shape.mouth) + 4, 0.2 + 0.8 * grown);
    }

    private static void blow(ServerLevel level, Breach b, long now) {
        Spent.get(level).blown(b, now);
        b.blows = false;
        b.stopped = 0;
        for (BlockPos v : b.vents) if (vent(level, v) && stopped(level, v)) flyOff(level, v.above());
        Vec3 a = b.shape.axis(b.shape.mouth);
        double r = b.shape.radius(b.shape.mouth);
        Stir.burst(level, a, r, r + 3, 1);
        Stir.blow(level, a, r + 10, 1);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(SWALLOWED);
        b.swallowed = table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY), level.random.nextLong());
        b.thrown = 0;
        for (ServerPlayer p : level.players()) if (Math.hypot(p.getX() - a.x, p.getZ() - a.z) <= r + 32) ModAdvancements.moment(p, Moment.BREACH_BLOWN);
    }

    /** Knocks a stopper off its vent whole, whatever it is made of (glass too). */
    private static void flyOff(ServerLevel level, BlockPos pos) {
        ItemStack tool = new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
        tool.enchant(level.registryAccess().holderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        BlockState b = level.getBlockState(pos);
        List<ItemStack> drops = Block.getDrops(b, level, pos, null, null, tool);
        level.destroyBlock(pos, false);
        if (drops.isEmpty()) drops = List.of(new ItemStack(b.getBlock()));
        for (ItemStack d : drops) Block.popResource(level, pos, d);
    }

    /** Throws out what the breach had swallowed, up to the first {@code to} things of it: they come down round the rim. */
    private static void throwOut(ServerLevel level, Breach b, int to) {
        Vec3 a = b.shape.axis(b.shape.mouth);
        double r = b.shape.radius(b.shape.mouth);
        for (; b.thrown < Math.min(to, b.swallowed.size()); b.thrown++) {
            double t = b.thrown * 2.399963 + level.random.nextDouble() * 0.5, out = 0.28 + 0.12 * level.random.nextDouble();
            ItemEntity e = new ItemEntity(level, a.x + Math.cos(t) * r, b.shape.mouth + 4, a.z + Math.sin(t) * r, b.swallowed.get(b.thrown).copy(), Math.cos(t) * out, 0.45, Math.sin(t) * out);
            e.setDefaultPickUpDelay();
            level.addFreshEntity(e);
        }
    }

    /** One tick of a breath let go, on the server: items ride a blow out, and nobody in it is hurt by the height it takes them to. */
    private static void carry(ServerLevel level, Breach b, long now) {
        boolean blow = b.phase == Phase.BLOW;
        double over = over(b.phase);
        if (blow) {
            throwOut(level, b, (int) ((UnderConfig.blowTicks() - (b.until - now)) / 2));
            Vec3 lo = b.shape.axis(b.shape.bottom);
            double wide = b.shape.radius(b.shape.bottom) + 8;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(lo.x - wide, b.shape.bottom, lo.z - wide, lo.x + wide, b.shape.mouth + over, lo.z + wide), e -> b.shape.holds(e.position(), over))) {
                push(e, b.shape, Phase.BLOW, speed(Phase.BLOW, 1), over);
                if (e.getY() > b.shape.mouth + 3) { // over the rim it goes to the ground round it, not back down
                    Vec3 out = e.position().subtract(b.shape.axis(e.getY())).multiply(1, 0, 1);
                    double t = out.lengthSqr() < 0.01 ? level.random.nextDouble() * Math.PI * 2 : Math.atan2(out.z, out.x);
                    e.setDeltaMovement(Math.cos(t) * 0.5, 0.4, Math.sin(t) * 0.5);
                }
                e.hurtMarked = true;
            }
        }
        for (ServerPlayer p : level.players()) {
            Entity e = p.getRootVehicle();
            if (p.isSpectator() || p.getAbilities().flying || !b.shape.holds(e.position(), over) || !blow && (e.onGround() || crouching(e))) continue;
            e.resetFallDistance();
            p.resetFallDistance();
            if (p.connection != null) {
                var c = (io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) p.connection;
                c.endoverhaul$setAboveGroundTickCount(0);
                c.endoverhaul$setAboveGroundVehicleTickCount(0);
            }
            // a breath only guards a rider's next landing; a mount's own fall asks nobody, so it always comes down slowly
            Upfall.soften(level, p, blow ? UnderConfig.blowSlowFall() : 0);
            if (e != p) Upfall.soften(level, e, UnderConfig.blowSlowFall());
        }
    }

    /**
     * One tick of a breath on something in the shaft, on the side that moves it. An ordinary breath lifts only what is in the
     * air already and doesn't crouch; a blow takes everything. Both draw toward the middle, past the ledges.
     */
    public static void push(Entity e, Shape s, Phase phase, double fast, double over) {
        boolean blow = phase == Phase.BLOW;
        if (fast <= 0 || !blow && (phase != Phase.OUT || e.onGround() || crouching(e)) || !s.holds(e.position(), over)) return;
        double step = blow ? 0.4 : 0.12, in = blow ? 0.12 : 0.03;
        Vec3 v = e.getDeltaMovement(), a = s.axis(e.getY() + 2 * fast).subtract(e.position());
        boolean inside = e.getY() < s.mouth;
        e.setDeltaMovement(inside ? v.x * 0.9 + a.x * in : v.x, Math.max(v.y, Math.min(fast, v.y + step)), inside ? v.z * 0.9 + a.z * in : v.z);
        e.hasImpulse = true;
    }

    /** How fast a phase carries you up, blocks a tick. */
    public static double speed(Phase phase, double power) {
        return phase == Phase.BLOW ? UnderConfig.blowSpeed() : phase == Phase.OUT ? UnderConfig.breathLift() * power : 0;
    }

    private static double over(Phase phase) {
        return phase == Phase.BLOW ? UnderConfig.blowOver() : 0;
    }

    private static boolean crouching(Entity e) {
        return e.isShiftKeyDown() || e.getControllingPassenger() instanceof Player p && p.isShiftKeyDown();
    }
}
