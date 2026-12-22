package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The Crystal Hollow's voices (docs/21): every giant crystal rings a note of its own, the longest the lowest. Touch one, or
 * hit it with an arrow, and light runs out through it from that spot and stays for {@code choirHold}. While
 * {@code choirShare} of a hollow's crystals ring together the Choir Tree sings: the crystals sound in turn, lowest first,
 * and the tree takes up the chord. Its crawlers fall still, its nests don't answer a broken cache, and every bud in the
 * hollow opens. Then the tree rests. Left alone, a crystal now and then hums by itself and its neighbour answers.
 *
 * <p>The crystals are planned from the seed ({@link CrystalHollowFeature#crystals}); what still stands of one is read from
 * the world each time. Server thread only. {@code client/CrystalSong} draws the light.
 */
public final class CrystalChoir {
    private CrystalChoir() {}

    /** Light running out from {@code from} through {@code cells}, then staying for {@code hold} ticks; {@code glow} scales it. */
    public record Sing(BlockPos from, long[] cells, int hold, float glow) implements CustomPacketPayload {
        public static final Type<Sing> TYPE = new Type<>(EndOverhaul.id("crystal_song"));
        public static final StreamCodec<FriendlyByteBuf, Sing> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeBlockPos(s.from());
            buf.writeLongArray(s.cells());
            buf.writeVarInt(s.hold());
            buf.writeFloat(s.glow());
        }, buf -> new Sing(buf.readBlockPos(), buf.readLongArray(null, MOST_CELLS), buf.readVarInt(), buf.readFloat()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** On the client: what draws a song (set by {@code client/CrystalSong}). */
    public static volatile Consumer<Sing> client = s -> {};

    /** Bounds on the work, not on the look: blocks lit for one voice, and how far out the tree's boughs are followed. */
    private static final int MOST_CELLS = 2048, TREE_REACH = 16;
    /** A crystal dug down to fewer blocks than this has lost its voice. */
    private static final int LEAST_CELLS = 4;
    /** Semitones over the lowest note: a scale in which any crystals sound well together. */
    private static final int[] SCALE = {0, 2, 4, 7, 9, 12, 14, 16, 19, 21};
    private static final double LOWEST = 0.55;
    /** In the song a crystal is brighter than one that was only touched. */
    private static final float SONG_GLOW = 1.5F;
    private static final int OPENING_TICKS = 60, SEEN_FROM = 72;

    /** One hollow's crystals, longest first, and the foot of its Choir Tree. */
    public static final class Hollow {
        final List<CaveShapes.Crystal> voices;
        final BlockPos trunk;
        final double reach;
        final int low, high;
        final long[] ringing;
        long rest = Long.MIN_VALUE / 2, song = -1, quiet = Long.MIN_VALUE / 2, answerAt = -1;
        int answer;
        /** What the song still has to open: buds, and bare faces for new ones. */
        List<BlockPos> opening = List.of();
        int opened;

        public Hollow(List<CaveShapes.Crystal> crystals, BlockPos trunk, double reach, int low, int high) {
            voices = crystals.stream().sorted(Comparator.comparingDouble(CaveShapes.Crystal::length).reversed()).toList();
            this.trunk = trunk;
            this.reach = reach;
            this.low = low;
            this.high = high;
            ringing = new long[voices.size()];
        }

        boolean holds(double x, double y, double z) {
            return y >= low && y <= high && Math.hypot(x - trunk.getX(), z - trunk.getZ()) <= reach;
        }

        public int size() {
            return voices.size();
        }

        /** A block in the middle of its {@code i}th crystal, longest first. */
        public BlockPos middle(int i) {
            return CrystalChoir.middle(voices.get(i));
        }

        public boolean singing() {
            return song >= 0;
        }

        /** How many of its crystals ring at {@code now}. */
        public int ringing(long now) {
            int n = 0;
            for (long until : ringing) if (until > now) n++;
            return n;
        }
    }

    /** A giant crystal of a hollow. */
    public record Voice(Hollow hollow, int index) {
        CaveShapes.Crystal crystal() {
            return hollow.voices.get(index);
        }

        /** One block that stands for the whole crystal. */
        BlockPos key() {
            return middle(crystal());
        }
    }

    private static final Map<Level, Map<BlockPos, Hollow>> HOLLOWS = new WeakHashMap<>();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Sing.TYPE, Sing.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> client.accept(payload))));
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level) tick(level);
        });
    }

    private static Map<BlockPos, Hollow> known(ServerLevel level) {
        return HOLLOWS.computeIfAbsent(level, k -> new HashMap<>());
    }

    /** Makes a hollow of crystals that no site planned. For tests. */
    public static Hollow open(ServerLevel level, Hollow h) {
        known(level).put(h.trunk, h);
        return h;
    }

    public static void close(ServerLevel level, Hollow h) {
        known(level).remove(h.trunk);
    }

    /** The hollow whose room holds {@code pos}, or null. */
    @Nullable
    public static Hollow at(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Hollow> known = known(level);
        for (Hollow h : known.values()) if (h.holds(pos.getX(), pos.getY(), pos.getZ())) return h;
        if (level.dimension() != Level.END) return null;
        var l = EndLattice.activeOrNull();
        if (l == null) return null;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.CRYSTAL_HOLLOW);
        CaveSites.Site s = k < 0 ? null : sites.near(k, pos.getX(), pos.getZ());
        if (s == null) return null;
        Hollow h = new Hollow(CrystalHollowFeature.crystals(s), new BlockPos(s.x(), s.floor(), s.z()), Math.max(s.rx(), s.rz()) * 1.2 + 4, s.floor() - 4, s.top() + 6);
        if (!h.holds(pos.getX(), pos.getY(), pos.getZ())) return null;
        known.put(h.trunk, h);
        return h;
    }

    /** The giant crystal that the amethyst at {@code pos} is part of or grows on, or null. */
    @Nullable
    public static Voice voice(ServerLevel level, BlockPos pos) {
        BlockState b = level.getBlockState(pos);
        if (b.getBlock() instanceof AmethystClusterBlock) pos = pos.relative(b.getValue(AmethystClusterBlock.FACING).getOpposite());
        Hollow h = at(level, pos);
        if (h == null) return null;
        int best = -1;
        double least = 0.5; // a block's half: what lies further off belongs to the tree or the wall
        for (int i = 0; i < h.voices.size(); i++) {
            var c = h.voices.get(i);
            double[] m = c.measure(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            double past = m[0] - Math.max(0.5, c.radiusAt(m[1]));
            if (m[1] < -1 || m[1] > c.length() + 1 || past >= least) continue;
            least = past;
            best = i;
        }
        return best < 0 ? null : new Voice(h, best);
    }

    private static BlockPos middle(CaveShapes.Crystal c) {
        return BlockPos.containing(c.x() + c.ux() * c.length() / 2, c.y() + c.uy() * c.length() / 2, c.z() + c.uz() * c.length() / 2);
    }

    /** What still stands of a crystal. */
    private static long[] cells(ServerLevel level, CaveShapes.Crystal c) {
        LongArrayList out = new LongArrayList();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double r = c.radius() + 1, ex = c.x() + c.ux() * c.length(), ez = c.z() + c.uz() * c.length();
        for (int cx = (int) Math.floor(Math.min(c.x(), ex) - r) >> 4; cx <= (int) Math.ceil(Math.max(c.x(), ex) + r) >> 4; cx++)
            for (int cz = (int) Math.floor(Math.min(c.z(), ez) - r) >> 4; cz <= (int) Math.ceil(Math.max(c.z(), ez) + r) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                c.visit(0, cx << 4, cz << 4, (x, y, z, t, d) -> {
                    if (out.size() < MOST_CELLS && level.getBlockState(m.set(x, y, z)).is(Blocks.AMETHYST_BLOCK)) out.add(m.asLong());
                });
            }
        return out.toLongArray();
    }

    /** The Choir Tree: the amethyst joined to its trunk, but for what belongs to the giant crystals. */
    private static long[] tree(ServerLevel level, Hollow h, LongOpenHashSet crystals) {
        LongArrayList out = new LongArrayList();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        LongOpenHashSet seen = new LongOpenHashSet(crystals);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), at = new BlockPos.MutableBlockPos();
        for (int y = h.low; y <= h.high; y++)
            if (level.isLoaded(m.set(h.trunk.getX(), y, h.trunk.getZ())) && level.getBlockState(m).is(Blocks.AMETHYST_BLOCK) && seen.add(m.asLong())) queue.enqueue(m.asLong());
        while (!queue.isEmpty() && out.size() < MOST_CELLS) {
            at.set(queue.dequeueLong());
            out.add(at.asLong());
            for (Direction d : Direction.values()) {
                m.setWithOffset(at, d);
                if (Math.abs(m.getX() - h.trunk.getX()) > TREE_REACH || Math.abs(m.getZ() - h.trunk.getZ()) > TREE_REACH || !level.isLoaded(m)) continue;
                if (level.getBlockState(m).is(Blocks.AMETHYST_BLOCK) && seen.add(m.asLong())) queue.enqueue(m.asLong());
            }
        }
        return out.toLongArray();
    }

    /** How high voice {@code i} rings, as a sound's pitch. */
    public static float pitch(int i) {
        return (float) Math.min(2, LOWEST * Math.pow(2, SCALE[Math.min(i, SCALE.length - 1)] / 12.0));
    }

    private static void note(ServerLevel level, BlockPos at, int i, float volume) {
        level.playSound(null, at, ModSounds.CRYSTAL_NOTE.get(), SoundSource.BLOCKS, volume, pitch(i));
    }

    private static void light(ServerLevel level, BlockPos from, long[] cells, int hold, float glow) {
        if (cells.length == 0) return;
        Sing s = new Sing(from, cells, hold, glow);
        for (ServerPlayer p : level.players())
            if (p.connection != null && p.connection.hasChannel(Sing.TYPE) && p.distanceToSqr(from.getCenter()) < SEEN_FROM * SEEN_FROM) PacketDistributor.sendToPlayer(p, s);
    }

    /** Rings a crystal from the spot touched, and wakes the Choir Tree when enough of them ring. */
    public static void ring(ServerLevel level, Voice v, BlockPos from) {
        Hollow h = v.hollow();
        long now = level.getGameTime();
        h.ringing[v.index()] = now + UnderConfig.choirHold();
        light(level, from, cells(level, v.crystal()), UnderConfig.choirHold(), 1);
        note(level, from, v.index(), 1.5F);
        if (h.singing()) return;
        int standing = 0;
        for (var c : h.voices) if (cells(level, c).length >= LEAST_CELLS) standing++;
        if (standing < UnderConfig.choirLeast() || h.ringing(now) < Math.ceil(standing * UnderConfig.choirShare())) return;
        if (now < h.rest) level.playSound(null, h.trunk.above(2), ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 1.0F, 0.5F); // it has sung and rests: a dull knock
        else h.song = now + UnderConfig.choirBeat() * 2L;
    }

    /** Whether the hollow round {@code pos} was sung to sleep: its nests let a broken cache go by. */
    public static boolean quiet(ServerLevel level, BlockPos pos) {
        Hollow h = at(level, pos);
        return h != null && h.quiet > level.getGameTime();
    }

    private static void tick(ServerLevel level) {
        Map<BlockPos, Hollow> known = HOLLOWS.get(level);
        long now = level.getGameTime();
        if (known != null) for (Hollow h : known.values()) {
            if (h.singing()) sing(level, h, now);
            if (h.answerAt == now) murmur(level, h, h.answer);
            if (h.opened < h.opening.size()) openSome(level, h);
        }
        if (now % 20 != 7 || level.dimension() != Level.END && known == null) return;
        List<Hollow> done = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            Hollow h = at(level, p.blockPosition());
            if (h == null || done.contains(h) || h.voices.isEmpty()) continue;
            done.add(h);
            if (h.singing() || level.random.nextDouble() >= UnderConfig.choirMurmur()) continue;
            int i = level.random.nextInt(h.voices.size());
            murmur(level, h, i);
            BlockPos at = middle(h.voices.get(i));
            for (int k = 0, best = -1; k < h.voices.size(); k++) {
                if (k == i || best >= 0 && middle(h.voices.get(k)).distSqr(at) >= middle(h.voices.get(best)).distSqr(at)) continue;
                h.answer = best = k;
                h.answerAt = now + 14 + level.random.nextInt(12);
            }
        }
    }

    /** A crystal hums by itself: a faint light through it, and gone. One that is ringing already is let be. */
    private static void murmur(ServerLevel level, Hollow h, int i) {
        if (h.ringing[i] > level.getGameTime()) return;
        long[] cells = cells(level, h.voices.get(i));
        if (cells.length < LEAST_CELLS) return;
        BlockPos from = BlockPos.of(cells[level.random.nextInt(cells.length)]);
        light(level, from, cells, 0, (float) UnderConfig.choirMurmurGlow());
        note(level, from, i, 0.35F);
    }

    /** One tick of the song: the crystals in turn, lowest first, then the tree with all their notes. */
    private static void sing(ServerLevel level, Hollow h, long now) {
        if (!level.isLoaded(h.trunk)) {
            h.song = -1;
            return;
        }
        long t = now - h.song;
        int beat = UnderConfig.choirBeat();
        if (t < 0 || t % beat != 0) return;
        int i = (int) (t / beat), n = h.voices.size();
        if (i < n) {
            long[] cells = cells(level, h.voices.get(i));
            if (cells.length < LEAST_CELLS) return;
            BlockPos from = BlockPos.of(cells[0]);
            light(level, from, cells, (n - i) * beat + OPENING_TICKS * 2, SONG_GLOW);
            note(level, from, i, 2.0F);
            return;
        }
        h.song = -1;
        h.rest = now + UnderConfig.choirRest();
        h.quiet = now + UnderConfig.choirSleep();
        LongOpenHashSet all = new LongOpenHashSet();
        for (var c : h.voices) all.addAll(new LongArrayList(cells(level, c)));
        long[] tree = tree(level, h, all);
        light(level, h.trunk, tree, OPENING_TICKS * 2, SONG_GLOW);
        for (int k = 0; k < n; k += 2) note(level, h.trunk.above(3), k, 1.2F);
        for (long c : tree) all.add(c);
        for (ChimeCrawler c : level.getEntitiesOfClass(ChimeCrawler.class, new net.minecraft.world.phys.AABB(h.trunk).inflate(h.reach), c -> c.isAlive() && h.holds(c.getX(), c.getY(), c.getZ())))
            c.hush(UnderConfig.choirSleep());
        h.opening = toOpen(level, all, level.random);
        h.opened = 0;
        for (ServerPlayer p : level.players()) if (h.holds(p.getX(), p.getY(), p.getZ()))
            io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.CHOIR_SUNG);
    }

    /** Every bud on the hollow's crystals and tree, and {@code choirBuds} of their bare faces, in no order. */
    private static List<BlockPos> toOpen(ServerLevel level, LongOpenHashSet amethyst, RandomSource r) {
        List<BlockPos> buds = new ArrayList<>(), bare = new ArrayList<>();
        for (long c : amethyst)
            for (Direction d : Direction.values()) {
                BlockPos q = BlockPos.of(c).relative(d);
                if (!level.isLoaded(q)) continue;
                BlockState b = level.getBlockState(q);
                if (bud(b) && b.getValue(AmethystClusterBlock.FACING) == d) buds.add(q);
                else if (b.isAir()) bare.add(q);
            }
        Collections.shuffle(bare, new java.util.Random(r.nextLong()));
        buds.addAll(bare.subList(0, Math.min(bare.size(), UnderConfig.choirBuds())));
        Collections.shuffle(buds, new java.util.Random(r.nextLong()));
        return buds;
    }

    private static boolean bud(BlockState b) {
        return b.is(Blocks.SMALL_AMETHYST_BUD) || b.is(Blocks.MEDIUM_AMETHYST_BUD) || b.is(Blocks.LARGE_AMETHYST_BUD);
    }

    /** A bud opens into a cluster; a bare face of amethyst grows a bud for the next song. */
    private static void openSome(ServerLevel level, Hollow h) {
        for (int k = Math.max(1, h.opening.size() / OPENING_TICKS); k > 0 && h.opened < h.opening.size(); k--) {
            BlockPos p = h.opening.get(h.opened++);
            if (!level.isLoaded(p)) continue;
            BlockState b = level.getBlockState(p);
            if (bud(b)) level.setBlockAndUpdate(p, Blocks.AMETHYST_CLUSTER.withPropertiesOf(b));
            else if (b.isAir()) {
                for (Direction d : Direction.values())
                    if (level.getBlockState(p.relative(d.getOpposite())).is(Blocks.AMETHYST_BLOCK)) {
                        level.setBlockAndUpdate(p, Blocks.MEDIUM_AMETHYST_BUD.defaultBlockState().setValue(AmethystClusterBlock.FACING, d));
                        break;
                    }
            } else continue;
            level.sendParticles(ParticleTypes.WAX_OFF, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.25, 0.25, 0.25, 0);
            if (level.random.nextInt(4) == 0) level.playSound(null, p, ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 0.25F, 1.2F + level.random.nextFloat() * 0.5F);
        }
    }
}
