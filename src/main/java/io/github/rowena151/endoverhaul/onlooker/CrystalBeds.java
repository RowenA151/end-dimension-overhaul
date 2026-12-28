package io.github.rowena151.endoverhaul.onlooker;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.hoard.HoardCharges;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.hoard.HoardSteeping;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The crystal beds the Onlookers make by the First's wells (docs/19, Rowen's pick 2026-12-23): a few eyes belong to each.
 * They hang over their bed; now and then all of them go down to the sculk round the well and draw XP out of it; then a
 * First picks a stone and an eye fills it until it sets into a Hoard Crystal. Once the bed has all its crystals they go on
 * adding charges to those, so a bed left alone grows richer and brighter. Whoever mines the bed in their sight is
 * fired on ({@link Onlooker#provoke}); while they feed they see nothing.
 *
 * <p>Drawing XP out of sculk never changes a block (Rowen 2026-12-23): the spot has nothing to give for
 * {@code sculkRecoverTicks} and then recovers ({@link #drain}).
 *
 * <p>Kept per well in the level's saved data. The Heart of the well drives it ({@link #tick}), so nothing runs unloaded.
 */
public final class CrystalBeds extends SavedData {
    public static final String NAME = "endoverhaul_crystal_beds";

    /** What the eyes of a bed are about: over their crystals, down at the sculk, or filling a stone. */
    public enum Phase { WATCH, FEED, FILL }

    public static final class Bed {
        public final BlockPos well;
        /** The middle of the bed, just over the ground; null until it is founded. */
        @Nullable
        public BlockPos centre;
        /** Its stones: Hoard Crystals, the one being filled, and stones that keep what a beam took. */
        public final List<BlockPos> stones = new ArrayList<>();
        public final List<UUID> eyes = new ArrayList<>();
        /** When another eye may come in place of one lost. */
        public long nextEye;
        // Not saved: a loaded bed starts out watching.
        public Phase phase = Phase.WATCH;
        public long until;
        /** The stone being filled, who fills it, and from when (a First has walked over by then). */
        @Nullable
        public BlockPos filling;
        @Nullable
        public UUID filler;
        /** The stone being filled is a crystal already, and gets more charges. */
        public boolean charging;
        public long fillFrom;
        /** Charges poured into crystals already there since the last trip to the sculk. */
        public int added;
        /** The sculk within reach, as last looked for. */
        public final List<BlockPos> sculk = new ArrayList<>();

        Bed(BlockPos well) {
            this.well = well.immutable();
        }

        /** Its eyes that are loaded and alive. */
        public List<Onlooker> live(ServerLevel level) {
            List<Onlooker> out = new ArrayList<>();
            for (UUID id : eyes) if (level.getEntity(id) instanceof Onlooker o && o.isAlive()) out.add(o);
            return out;
        }
    }

    private final Map<Long, Bed> beds = new LinkedHashMap<>();

    public static CrystalBeds get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(CrystalBeds::new, CrystalBeds::load, null), NAME);
    }

    public Bed bed(BlockPos well) {
        return beds.computeIfAbsent(well.asLong(), k -> new Bed(well));
    }

    @Nullable
    public Bed bedIfAny(@Nullable BlockPos well) {
        return well == null ? null : beds.get(well.asLong());
    }

    /** The bed that holds the stone at {@code pos}; null if none does. */
    @Nullable
    public Bed holding(BlockPos pos) {
        for (Bed b : beds.values()) if (b.stones.contains(pos)) return b;
        return null;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, CrystalBeds::onBreak);
        NeoForge.EVENT_BUS.addListener(CrystalBeds::onDig);
    }

    // ---- robbed ----

    private static boolean stone(BlockState s) {
        return s.is(ModHoard.HOARD_CRYSTAL.get()) || s.is(ModHoard.STEEPED_END_STONE.get());
    }

    private static void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !stone(e.getState()) || !(e.getLevel() instanceof ServerLevel level)) return;
        CrystalBeds all = get(level);
        Bed bed = all.holding(e.getPos());
        if (bed == null) return;
        bed.stones.remove(e.getPos());
        all.setDirty();
        if (e.getPlayer() instanceof ServerPlayer p && !(p instanceof FakePlayer)) robbed(level, bed, p);
    }

    /** Every eye of the bed that sees {@code p} turns on them; those down feeding see nothing. Returns how many turned. */
    public static int robbed(ServerLevel level, Bed bed, ServerPlayer p) {
        int n = 0;
        for (Onlooker o : watching(level, bed, p)) if (o.provoke(p)) n++;
        return n;
    }

    private static List<Onlooker> watching(ServerLevel level, Bed bed, ServerPlayer p) {
        double r = OnlookerConfig.guardRange();
        List<Onlooker> out = new ArrayList<>();
        for (Onlooker o : bed.live(level)) if (!o.feeding() && o.distanceToSqr(p) <= r * r && o.sees(p)) out.add(o);
        return out;
    }

    /** Someone starts on a stone of a bed: the eyes that see it glare, before they fire. */
    private static void onDig(PlayerInteractEvent.LeftClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof ServerPlayer p) || p.isCreative() || !stone(level.getBlockState(e.getPos()))) return;
        Bed bed = get(level).holding(e.getPos());
        if (bed != null) for (Onlooker o : watching(level, bed, p)) o.glare(p);
    }

    // ---- sculk: drawn on, never eaten ----

    /** By level: until when each drained spot of sculk has nothing to give. In memory only: sculk is full after a restart. */
    private static final Map<ServerLevel, Long2LongOpenHashMap> DRAINED = new WeakHashMap<>();

    /** Whether the block at {@code pos} is sculk open to the air above with XP to give. */
    public static boolean fresh(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(Blocks.SCULK) || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return false;
        var m = DRAINED.get(level);
        return m == null || m.get(pos.asLong()) <= level.getGameTime();
    }

    /** Draws the XP out of the sculk at {@code pos}: points gained, 0 if it has none now. The block stays as it is. */
    public static int drain(ServerLevel level, BlockPos pos) {
        if (!fresh(level, pos)) return 0;
        long now = level.getGameTime();
        var m = DRAINED.computeIfAbsent(level, k -> new Long2LongOpenHashMap());
        if (m.size() > 4096) m.values().removeIf((long t) -> t <= now);
        m.put(pos.asLong(), now + OnlookerConfig.sculkRecoverTicks());
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 8, 0.3, 0.05, 0.3, 0.02);
        return OnlookerConfig.sculkXp();
    }

    /** Fresh sculk at the ground within {@code r} of {@code at}. */
    private static void look(ServerLevel level, Bed bed) {
        bed.sculk.clear();
        int r = OnlookerConfig.feedRange();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                int x = bed.well.getX() + dx, z = bed.well.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - bed.well.getY()) > r) y = bed.well.getY() + 1; // an island of the sky over it
                for (int dy = 0; dy < 3; dy++)
                    if (fresh(level, p.set(x, y - 1 - dy, z))) {
                        bed.sculk.add(p.immutable());
                        break;
                    }
            }
    }

    // ---- a bed's life ----

    /** Once a second from the Heart of the well at {@code well}, while somebody is near. */
    public static void tick(ServerLevel level, BlockPos well) {
        if (OnlookerConfig.makers() <= 0 || level.dimension() != Level.END) return;
        double r = OnlookerConfig.bedWakeRange();
        if (level.getNearestPlayer(well.getX(), well.getY(), well.getZ(), r, false) == null) return;
        CrystalBeds all = get(level);
        Bed bed = all.bed(well);
        long now = level.getGameTime();
        if (bed.centre == null) {
            if (now < bed.nextEye || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
            bed.nextEye = now + 1200; // no room for one here: look again in a while
            if (!found(level, well)) return;
        }
        if (bed.eyes.size() < OnlookerConfig.makers() && now >= bed.nextEye && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            if (arrive(level, bed, 24) == null) bed.nextEye = now + 200;
            else bed.nextEye = now + OnlookerConfig.makerReturnTicks();
            all.setDirty();
        }
        step(level, bed);
    }

    /** Lays out a bed by the well at {@code well}, with its first crystals already in it, and brings its eyes. Public for tests. */
    public static boolean found(ServerLevel level, BlockPos well) {
        CrystalBeds all = get(level);
        Bed bed = all.bed(well);
        if (bed.centre != null) return true;
        BlockPos best = null;
        double most = 0;
        double turn = level.random.nextDouble() * Math.PI * 2;
        for (int d = OnlookerConfig.bedNear(); d <= OnlookerConfig.bedFar(); d += 3)
            for (int i = 0; i < 12; i++) {
                double a = turn + i * Math.PI / 6;
                BlockPos c = ground(level, well.offset((int) Math.round(Math.cos(a) * d), 0, (int) Math.round(Math.sin(a) * d)), OnlookerConfig.bedRise());
                if (c == null) continue;
                int room = open(level, bed, c).size();
                double n = Math.min(room, 16) - d / 5.0 - Math.abs(c.getY() - well.getY()) / 4.0 + 30; // near, and level with the well, before roomy
                if (room >= 6 && n > most) {
                    most = n;
                    best = c;
                }
            }
        if (best == null) return false;
        bed.centre = best;
        for (int i = 0; i < OnlookerConfig.bedStart(); i++) {
            BlockPos s = pick(level, bed);
            if (s == null) break;
            level.setBlock(s, HoardSteeping.made(), Block.UPDATE_ALL);
            bed.stones.add(s);
        }
        for (int i = 0; i < OnlookerConfig.makers(); i++) arrive(level, bed, 6);
        bed.until = level.getGameTime() + OnlookerConfig.bedWatchTicks() / 4; // the first trip comes soon
        all.setDirty();
        return true;
    }

    /** The open spot just over the ground in {@code near}'s column, or null over the void or more than {@code rise} off its level. */
    @Nullable
    private static BlockPos ground(ServerLevel level, BlockPos near, int rise) {
        if (!level.isLoaded(near)) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ());
        return y <= level.getMinBuildHeight() + 1 || Math.abs(y - near.getY()) > rise ? null : new BlockPos(near.getX(), y, near.getZ());
    }

    /** End Stone lying open round {@code centre}, where a crystal can be made. */
    private static List<BlockPos> open(ServerLevel level, Bed bed, BlockPos centre) {
        List<BlockPos> out = new ArrayList<>();
        int r = OnlookerConfig.bedRadius();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r + 1) continue;
                BlockPos g = ground(level, centre.offset(dx, 0, dz), 2);
                if (g == null) continue;
                BlockPos s = g.below();
                if (level.getBlockState(s).is(Blocks.END_STONE) && level.getBlockState(g).isAir() && !bed.stones.contains(s)) out.add(s);
            }
        return out;
    }

    /** The next stone to fill: beside the crystals already there, so they grow into a cluster. */
    @Nullable
    private static BlockPos pick(ServerLevel level, Bed bed) {
        List<BlockPos> open = open(level, bed, bed.centre);
        if (open.isEmpty()) return null;
        if (bed.stones.isEmpty()) return open.stream().min(Comparator.comparingDouble(p -> p.distSqr(bed.centre))).orElse(null);
        return open.stream().min(Comparator.comparingDouble(p -> bed.stones.stream().mapToDouble(p::distSqr).min().orElse(0) + level.random.nextDouble() * 3)).orElse(null);
    }

    /** One more eye for {@code bed}, {@code off} blocks from it in the air; null if there is no room for it. */
    @Nullable
    private static Onlooker arrive(ServerLevel level, Bed bed, double off) {
        for (int i = 0; i < 12; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double x = bed.centre.getX() + 0.5 + Math.cos(a) * off, z = bed.centre.getZ() + 0.5 + Math.sin(a) * off, y = bed.centre.getY() + 6 + level.random.nextInt(4);
            if (!level.isLoaded(BlockPos.containing(x, y, z))) continue;
            Onlooker o = ModOnlookers.ONLOOKER.get().create(level);
            if (o == null) return null;
            o.moveTo(x, y, z, level.random.nextFloat() * 360F, 0);
            if (!level.noCollision(o)) continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(o, level, level.getCurrentDifficultyAt(o.blockPosition()), MobSpawnType.STRUCTURE, null);
            if (o.isSpawnCancelled()) return null;
            join(level, bed, o);
            if (level.addFreshEntity(o)) return o;
            bed.eyes.remove(o.getUUID());
            return null;
        }
        return null;
    }

    /** Makes {@code o} one of the eyes of {@code bed}. */
    public static void join(ServerLevel level, Bed bed, Onlooker o) {
        if (!bed.eyes.contains(o.getUUID())) bed.eyes.add(o.getUUID());
        o.setBed(bed.well);
        get(level).setDirty();
    }

    /** Its Heart is gone: no bed any more, and its eyes go wild. */
    static void forget(ServerLevel level, BlockPos well) {
        CrystalBeds all = get(level);
        if (all.beds.remove(well.asLong()) != null) all.setDirty();
    }

    /** One of its eyes is gone for good: another comes in time. */
    static void left(ServerLevel level, BlockPos well, UUID id) {
        Bed bed = get(level).bedIfAny(well);
        if (bed == null || !bed.eyes.remove(id)) return;
        bed.nextEye = level.getGameTime() + OnlookerConfig.makerReturnTicks();
        get(level).setDirty();
    }

    /** Moves the bed's day along. Public for tests. */
    public static void step(ServerLevel level, Bed bed) {
        if (bed.centre == null) return;
        long now = level.getGameTime();
        if (bed.stones.removeIf(s -> level.isLoaded(s) && !stone(level.getBlockState(s)) && !s.equals(bed.filling))) get(level).setDirty();
        List<Onlooker> eyes = bed.live(level);
        if (eyes.isEmpty()) return;
        if (eyes.stream().anyMatch(Onlooker::angry)) {
            if (bed.phase != Phase.WATCH) watch(level, bed, 200);
            else bed.until = Math.max(bed.until, now + 200);
            return;
        }
        switch (bed.phase) {
            case WATCH -> {
                if (now >= bed.until) feed(level, bed);
            }
            case FEED -> {
                boolean all = eyes.stream().allMatch(Onlooker::full);
                if (now < bed.until && !all && !(bed.sculk.isEmpty() && eyes.stream().noneMatch(Onlooker::drawing))) return;
                if (eyes.stream().mapToInt(Onlooker::stray).sum() <= 0 || !fill(level, bed, eyes)) watch(level, bed, OnlookerConfig.bedWatchTicks());
            }
            case FILL -> {
                int least = bed.charging ? EndOverhaulConfig.hoardCrystalChargeXp() : 1; // a charge goes in whole
                boolean set = bed.filling == null || (bed.charging ? !chargeable(level, bed, bed.filling) : level.getBlockState(bed.filling).is(ModHoard.HOARD_CRYSTAL.get()));
                if (!set && now < bed.until && eyes.stream().anyMatch(o -> o.stray() >= least)) {
                    if (!(level.getEntity(bed.filler) instanceof Onlooker f) || !f.isAlive() || f.stray() < least) bed.filler = fullest(eyes).getUUID();
                    return;
                }
                watch(level, bed, OnlookerConfig.bedWatchTicks());
            }
        }
    }

    private static Onlooker fullest(List<Onlooker> eyes) {
        return eyes.stream().max(Comparator.comparingInt(Onlooker::stray)).orElseThrow();
    }

    private static void watch(ServerLevel level, Bed bed, int ticks) {
        bed.phase = Phase.WATCH;
        bed.until = level.getGameTime() + ticks;
        bed.filling = null;
        bed.filler = null;
        bed.charging = false;
    }

    /** A crystal that still takes a charge on this trip. */
    private static boolean chargeable(ServerLevel level, Bed bed, BlockPos at) {
        BlockState s = level.getBlockState(at);
        return bed.added < OnlookerConfig.bedTripCharges() && s.is(ModHoard.HOARD_CRYSTAL.get()) && s.getValue(HoardCrystalBlock.CHARGES) < HoardCharges.MAX;
    }

    /** The crystal of a full bed that has the least in it; null if all are full, or none of the eyes carries a charge's worth. */
    @Nullable
    private static BlockPos poorest(ServerLevel level, Bed bed, List<Onlooker> eyes) {
        if (fullest(eyes).stray() < EndOverhaulConfig.hoardCrystalChargeXp()) return null;
        return bed.stones.stream().filter(s -> chargeable(level, bed, s)).min(Comparator.comparingInt(s -> level.getBlockState(s).getValue(HoardCrystalBlock.CHARGES))).orElse(null);
    }

    /** All of them go down to the sculk at once, and leave the bed alone. Public for tests. */
    public static void feed(ServerLevel level, Bed bed) {
        look(level, bed);
        if (bed.sculk.isEmpty()) {
            watch(level, bed, OnlookerConfig.bedWatchTicks());
            return;
        }
        bed.phase = Phase.FEED;
        bed.until = level.getGameTime() + OnlookerConfig.bedFeedTicks();
    }

    /** A stone is picked and a First goes to it: a new one, or in a full bed the crystal with the least in it. False when there is nothing to fill. */
    private static boolean fill(ServerLevel level, Bed bed, List<Onlooker> eyes) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return false;
        bed.added = 0;
        BlockPos at = bed.stones.stream().filter(s -> level.getBlockState(s).is(ModHoard.STEEPED_END_STONE.get()) && !KeptXp.kept(level, s)).findFirst().orElse(null);
        if (at == null) {
            long crystals = bed.stones.stream().filter(s -> level.getBlockState(s).is(ModHoard.HOARD_CRYSTAL.get())).count();
            at = crystals >= OnlookerConfig.bedMost() ? null : pick(level, bed);
            if (at == null) at = poorest(level, bed, eyes);
        }
        if (at == null) return false;
        long now = level.getGameTime();
        bed.phase = Phase.FILL;
        bed.filling = at;
        bed.charging = level.getBlockState(at).is(ModHoard.HOARD_CRYSTAL.get());
        bed.filler = fullest(eyes).getUUID();
        bed.until = now + 1200;
        bed.fillFrom = now + (first(level, bed, at) ? OnlookerConfig.firstWalkTicks() : 40);
        return true;
    }

    /** The nearest free First of the well walks over and bends to the stone; true if one goes. */
    private static boolean first(ServerLevel level, Bed bed, BlockPos at) {
        if (!(level.getBlockEntity(bed.well) instanceof io.github.rowena151.endoverhaul.block.WellHeartBlockEntity heart)) return false;
        TheFirst f = heart.first(level).stream().filter(TheFirst::idle).min(Comparator.comparingDouble(x -> x.distanceToSqr(at.getCenter()))).orElse(null);
        if (f == null || Math.abs(at.getY() - f.getBlockY()) > 6) return false; // another islet: no way there on foot
        BlockPos beside = null;
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos g = ground(level, at.above().relative(d), 1);
            if (g != null && (beside == null || g.distSqr(f.blockPosition()) < beside.distSqr(f.blockPosition()))) beside = g;
        }
        if (beside == null) return false;
        f.attend(at.getCenter().add(0, 0.5, 0), beside, OnlookerConfig.firstWalkTicks() + 160, TheFirst.Doing.FORAGE);
        return true;
    }

    /** Another charge for the crystal being filled, for an eye that has paid {@code hoardCrystalChargeXp}; false if it takes none. */
    public static boolean charge(ServerLevel level, Bed bed) {
        BlockPos at = bed.filling;
        if (at == null || !chargeable(level, bed, at) || !HoardCrystalBlock.addCharge(level, at)) return false;
        bed.added++;
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 8, 0.4, 0.2, 0.4, 0);
        return true;
    }

    /** Pours {@code points} into the stone being filled; once it holds enough it sets. Returns the points it took. */
    public static int pour(ServerLevel level, Bed bed, int points) {
        BlockPos at = bed.filling;
        if (at == null || points <= 0) return 0;
        if (KeptXp.kept(level, at)) { // a player fell here meanwhile, and the stone keeps their XP now
            bed.filling = null;
            return 0;
        }
        BlockState s = level.getBlockState(at);
        boolean steeped = s.is(ModHoard.STEEPED_END_STONE.get());
        if (!steeped && !s.is(Blocks.END_STONE)) {
            bed.filling = null;
            return 0;
        }
        int need = HoardSteeping.need();
        int held = steeped && level.getBlockEntity(at) instanceof SteepedEndStoneBlockEntity be ? be.points() : 0;
        int took = Math.min(points, need - held);
        if (!bed.stones.contains(at)) bed.stones.add(at);
        get(level).setDirty();
        if (held + took >= need) {
            if (level.getBlockEntity(at) instanceof SteepedEndStoneBlockEntity be) be.setPoints(0); // spent: nothing spills
            level.setBlock(at, HoardSteeping.made(), Block.UPDATE_ALL);
            level.playSound(null, at, ModSounds.HOARD_CRYSTAL_FORM.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 20, 0.4, 0.2, 0.4, 0);
        } else {
            int stage = Math.max(1, Math.min(3, 1 + (held + took) * 3 / need));
            if (!steeped || s.getValue(SteepedEndStoneBlock.STAGE) != stage)
                level.setBlock(at, ModHoard.STEEPED_END_STONE.get().defaultBlockState().setValue(SteepedEndStoneBlock.STAGE, stage), Block.UPDATE_ALL);
            if (level.getBlockEntity(at) instanceof SteepedEndStoneBlockEntity be) be.setPoints(held + took);
        }
        return took;
    }

    // ---- saved ----

    public static CrystalBeds load(CompoundTag tag, HolderLookup.Provider registries) {
        CrystalBeds out = new CrystalBeds();
        for (Tag t : tag.getList("Beds", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Bed b = out.bed(BlockPos.of(c.getLong("Well")));
            if (c.contains("Centre")) b.centre = BlockPos.of(c.getLong("Centre"));
            for (long s : c.getLongArray("Stones")) b.stones.add(BlockPos.of(s));
            for (Tag e : c.getList("Eyes", Tag.TAG_INT_ARRAY)) b.eyes.add(NbtUtils.loadUUID(e));
            b.nextEye = c.getLong("NextEye");
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Bed b : beds.values()) {
            CompoundTag c = new CompoundTag();
            c.putLong("Well", b.well.asLong());
            if (b.centre != null) c.putLong("Centre", b.centre.asLong());
            c.put("Stones", new LongArrayTag(b.stones.stream().map(BlockPos::asLong).toList()));
            ListTag eyes = new ListTag();
            for (UUID id : b.eyes) eyes.add(NbtUtils.createUUID(id));
            c.put("Eyes", eyes);
            c.putLong("NextEye", b.nextEye);
            list.add(c);
        }
        tag.put("Beds", list);
        return tag;
    }
}
