package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * What the First make round their wells (1.0.0, "The First"): cairns and totems they raise a block at a time from
 * what they gather nearby, and the chorus they plant. Kept per well in the level's saved data, so a cairn goes on
 * growing over in-game days and is never forgotten when its chunk unloads. A new cairn or crop goes only on one of the
 * well's plots: seeded columns of the well structure's own ground, taken once when the well is first seen (so never on
 * End Stone a player set down later), and only while that ground still stands there with air over it. Nothing is ever
 * built outside {@code firstWells.cairnRadius} of the well, over a block the First did not set themselves, or where a
 * claim (a cancelled place or destroy event) or the mobGriefing rule says no; {@code firstWells.cairns} and
 * {@code firstWells.crops} turn it off.
 */
public final class Cairns extends SavedData {
    public static final String NAME = "endoverhaul_first_cairns";

    /** One stack: its base (the first block's position, on the ground), its kind, the height it grows to, and how many blocks stand. */
    public static final class Stack {
        public final BlockPos base;
        public final int kind;
        public int target, built;
        /** Times its next spot was found blocked (not saved): at {@code firstWells.stackTries} it is left as it stands. */
        int blocked;

        Stack(BlockPos base, int kind, int target, int built) {
            this.base = base.immutable();
            this.kind = kind;
            this.target = target;
            this.built = built;
        }

        public boolean grown() {
            return built >= target;
        }

        /** Where its next block goes. */
        public BlockPos next() {
            return base.above(built);
        }

        /** The block on top. */
        public BlockPos top() {
            return base.above(Math.max(0, built - 1));
        }
    }

    /** One well's makings: its stacks, its crops (each a chorus root's position), its last rite, and the blocks set today. */
    public static final class Well {
        public final List<Stack> stacks = new ArrayList<>();
        public final List<BlockPos> crops = new ArrayList<>();
        /** The well's plots: each the spot just over its natural ground, the only places a new stack or crop goes. */
        public final List<BlockPos> plots = new ArrayList<>();
        public boolean plotted;
        public long lastRite = Long.MIN_VALUE / 2;
        public long day = -1;
        public int setToday;
        public boolean seeded;
    }

    private final Map<Long, Well> wells = new HashMap<>();

    public static Cairns get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Cairns::new, Cairns::load, null), NAME);
    }

    /** The makings of the well whose Heart is at {@code heart}. */
    public Well well(BlockPos heart) {
        return wells.computeIfAbsent(heart.asLong(), k -> new Well());
    }

    @Nullable
    public Well wellIfAny(BlockPos heart) {
        return wells.get(heart.asLong());
    }

    // ---- what each stack is made of ----

    /**
     * The block at level {@code i} (0 at the ground) of a stack of {@code kind} growing to {@code height} at column
     * (x, z): End Stone, obsidian and purpur for a cairn (sometimes topped with a withered chorus flower where it stands
     * on End Stone), obsidian, purpur pillars and bone for a totem, End Stone and bone for a grave cairn. The world
     * generator's starter cairns and the First's own building share it. Thread safe.
     */
    public static BlockState blockFor(int kind, int i, int height, int x, int z) {
        double r = hash(x, z, i);
        boolean top = i == height - 1;
        return switch (kind) {
            case FirstWellSites.TOTEM -> switch (i % 4) {
                case 0 -> Blocks.OBSIDIAN.defaultBlockState();
                case 1, 3 -> Blocks.PURPUR_PILLAR.defaultBlockState();
                default -> Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, r < 0.5 ? Direction.Axis.X : Direction.Axis.Z);
            };
            case FirstWellSites.GRAVE -> i == 0 ? Blocks.END_STONE.defaultBlockState() : top && height > 2
                    ? Blocks.BONE_BLOCK.defaultBlockState() : (r < 0.5 ? Blocks.BONE_BLOCK : Blocks.END_STONE).defaultBlockState();
            default -> {
                if (top && i > 0 && blockFor(kind, i - 1, height, x, z).is(Blocks.END_STONE) && r < 0.6)
                    yield Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
                yield i == 0 ? Blocks.END_STONE.defaultBlockState() : r < 0.35 ? Blocks.OBSIDIAN.defaultBlockState()
                        : r < 0.6 ? Blocks.PURPUR_BLOCK.defaultBlockState() : Blocks.END_STONE.defaultBlockState();
            }
        };
    }

    /** The height a stack of {@code kind} grows to. */
    public static int targetHeight(int kind) {
        return switch (kind) {
            case FirstWellSites.TOTEM -> EndOverhaulConfig.totemHeight();
            case FirstWellSites.GRAVE -> Math.min(3, EndOverhaulConfig.cairnHeight());
            default -> EndOverhaulConfig.cairnHeight();
        };
    }

    private static double hash(int x, int z, int i) {
        long h = x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + i * 0x165667B19E3779F9L + 0xCA1F;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** How many blocks of a starter the generator raises: its seeded height, short of the height it grows to (so the First have work). */
    public static int starterHeight(FirstWellSites.Starter s) {
        return Math.max(1, Math.min(s.height(), targetHeight(s.kind()) - 1));
    }

    /** Whether {@code s} is something the First set in a stack (so they may build on it). */
    public static boolean stackBlock(BlockState s) {
        return s.is(Blocks.END_STONE) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.BONE_BLOCK)
                || s.is(Blocks.CHORUS_FLOWER);
    }

    // ---- the well's census of its makings ----

    /**
     * Learns a new well's starter cairns, once: the generator raised them at offsets seeded by the site; any it found
     * standing are taken on as this well's (a starter that failed to stand, over the void, is not).
     */
    public void seed(ServerLevel level, BlockPos heart) {
        Well w = well(heart);
        plot(level, heart, w);
        if (w.seeded) return;
        w.seeded = true;
        var site = new FirstWellSites.Site(0, 0, heart.getX(), heart.getZ());
        int n = FirstWellSites.starterCount(level.getSeed(), site, EndOverhaulConfig.wellStarterCairns());
        for (FirstWellSites.Starter s : FirstWellSites.starters(level.getSeed(), site, n, 5, 9)) {
            int x = heart.getX() + s.dx(), z = heart.getZ() + s.dz();
            if (!level.isLoaded(new BlockPos(x, heart.getY(), z))) continue;
            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            int target = targetHeight(s.kind()), h = starterHeight(s);
            int built = 0;
            BlockPos base = null;
            for (int y = top; y > top - h && y > level.getMinBuildHeight(); y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (!level.getBlockState(p).equals(blockFor(s.kind(), y - (top - h + 1), target, x, z))) break;
                built++;
                base = p;
            }
            if (built == h && base != null) w.stacks.add(new Stack(base, s.kind(), target, built));
        }
        setDirty();
    }

    /**
     * Takes the well's plots once, when all of them are loaded: each seeded column ({@link FirstWellSites#plots}) whose
     * top is natural End ground near the well's level, inside the well structure's own piece, with air over it and no
     * block entity (a player's chest, sign, anything placed) within two blocks. Ground a player sets down later is never
     * a plot; a plot is used only while its ground still stands at the same height.
     */
    void plot(ServerLevel level, BlockPos heart, Well w) {
        if (w.plotted) return;
        int reach = Math.max(EndOverhaulConfig.cairnRadius(), EndOverhaulConfig.cropRadius());
        if (!level.isAreaLoaded(heart, reach + 2)) return;
        w.plotted = true;
        var site = new FirstWellSites.Site(0, 0, heart.getX(), heart.getZ());
        for (int[] d : FirstWellSites.plots(level.getSeed(), site, EndOverhaulConfig.wellPlots(), 3.5, reach)) {
            int x = heart.getX() + d[0], z = heart.getZ() + d[1];
            BlockPos at = new BlockPos(x, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (natural(level, heart, at)) w.plots.add(at);
        }
        setDirty();
    }

    /**
     * Whether {@code feet} is over something of the well's that sculk would spoil: a cairn or totem (a vein on it, or its
     * top stone turned to sculk, and they could never build on), a crop's ground, or a plot kept for the next one.
     */
    public boolean keepsBare(BlockPos heart, BlockPos feet) {
        Well w = wellIfAny(heart);
        if (w == null) return false;
        for (Stack s : w.stacks) if (over(s.base, feet, s.built)) return true;
        for (BlockPos c : w.crops) if (over(c, feet, 0)) return true;
        for (BlockPos p : w.plots) if (over(p, feet, 0)) return true;
        return false;
    }

    private static boolean over(BlockPos base, BlockPos feet, int high) {
        return base.getX() == feet.getX() && base.getZ() == feet.getZ() && feet.getY() >= base.getY() && feet.getY() <= base.getY() + high;
    }

    /** Whether {@code at} (the spot over a column's top) stands on the well's own natural ground. */
    static boolean natural(ServerLevel level, BlockPos heart, BlockPos at) {
        if (Math.abs(at.getY() - heart.getY()) > 4 || !level.getBlockState(at.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) return false;
        if (!level.getBlockState(at).isAir()) return false;
        if (!level.structureManager().getStructureWithPieceAt(at.below(), h -> h.value() instanceof io.github.rowena151.endoverhaul.structure.FirstWellStructure).isValid())
            return false;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 3, 2)))
            if (level.getBlockEntity(p) != null) return false;
        return true;
    }

    /** Takes {@code at} as a plot of the well (a test's, or a command's). */
    public void addPlot(BlockPos heart, BlockPos at) {
        Well w = well(heart);
        w.plotted = true;
        w.plots.add(at.immutable());
        setDirty();
    }

    /** Leaves {@code s} as it stands: an empty one is forgotten, a begun one counts as grown at its height. */
    void leave(Well w, Stack s) {
        if (s.built == 0) w.stacks.remove(s);
        else s.target = s.built;
        setDirty();
    }

    /** Counts a blocked try at {@code s}; at {@code firstWells.stackTries} it is left as it stands. */
    void blocked(Well w, Stack s) {
        if (++s.blocked >= EndOverhaulConfig.stackTries()) leave(w, s);
    }

    /** Forgets stacks a player has taken apart or built over, and crops that are gone; counts each stack's standing blocks again. */
    public void check(ServerLevel level, BlockPos heart) {
        Well w = wellIfAny(heart);
        if (w == null) return;
        boolean changed = w.stacks.removeIf(s -> {
            if (!level.isLoaded(s.base)) return false;
            int standing = 0;
            while (standing < s.built && level.getBlockState(s.base.above(standing)).equals(blockFor(s.kind, standing, s.target, s.base.getX(), s.base.getZ())))
                standing++;
            if (s.built == 0) return !level.getBlockState(s.base).isAir() || !level.getBlockState(s.base.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND);
            if (standing == 0) return true; // taken down: they let it go
            if (standing < s.built) {
                s.built = standing;
                if (!level.getBlockState(s.next()).isAir()) return true; // something else stands on it now: never theirs to build on
            }
            if (!s.grown() && !level.getBlockState(s.next()).isAir()) s.target = s.built; // capped by something: left as it stands
            return false;
        });
        changed |= w.crops.removeIf(c -> level.isLoaded(c) && !level.getBlockState(c.below()).is(Blocks.END_STONE));
        if (changed) setDirty();
    }

    /** Today's allowance: whether the First of this well may still set a block today, and counts one if {@code use}. */
    public boolean allowance(Well w, long now, boolean use) {
        long day = now / 24000L;
        if (w.day != day) {
            w.day = day;
            w.setToday = 0;
        }
        if (w.setToday >= EndOverhaulConfig.cairnBlocksPerDay()) return false;
        if (use) {
            w.setToday++;
            setDirty();
        }
        return true;
    }

    /**
     * The stack a First of {@code role} works on next: an unfinished one of its role's kind (a Mourner's grave, an
     * Elder's totem, a cairn for the rest), else any unfinished one, else a new one where there is room; null if none.
     */
    @Nullable
    public Stack pick(ServerLevel level, BlockPos heart, FirstRole role, RandomSource random) {
        Well w = well(heart);
        int want = role == FirstRole.MOURNER ? FirstWellSites.GRAVE : role == FirstRole.ELDER ? FirstWellSites.TOTEM : FirstWellSites.CAIRN;
        Stack any = null;
        for (Stack s : List.copyOf(w.stacks)) {
            if (s.grown() || !level.isLoaded(s.base)) continue;
            if (!level.getBlockState(s.next()).isAir()) {
                blocked(w, s); // never stalls the well on a stack it can no longer raise
                continue;
            }
            if (s.kind == want) return s;
            if (any == null) any = s;
        }
        if (any != null) return any;
        if (w.stacks.size() >= EndOverhaulConfig.cairnMax()) return null;
        // A Mourner raises one grave and the well one totem, unless it has none; the rest are cairns.
        int kind = want;
        for (Stack s : w.stacks) if (s.kind == want && want != FirstWellSites.CAIRN) kind = FirstWellSites.CAIRN;
        boolean hasTotem = w.stacks.stream().anyMatch(s -> s.kind == FirstWellSites.TOTEM);
        if (!hasTotem) kind = FirstWellSites.TOTEM;
        BlockPos base = findGround(level, heart, w, random, EndOverhaulConfig.cairnRadius(), targetHeight(kind) + 1);
        if (base == null) return null;
        Stack s = new Stack(base, kind, targetHeight(kind), 0);
        w.stacks.add(s);
        setDirty();
        return s;
    }

    /**
     * A free plot for something new near the well: one of the well's plots 3 to {@code radius} out from the Heart whose
     * natural ground still stands there with {@code clear} blocks of air over it, two blocks from every stack and crop.
     * Picked at random; null if none is free.
     */
    @Nullable
    public static BlockPos findGround(ServerLevel level, BlockPos heart, Well w, RandomSource random, int radius, int clear) {
        if (w.plots.isEmpty()) return null;
        int start = random.nextInt(w.plots.size());
        for (int i = 0; i < w.plots.size(); i++) {
            BlockPos at = w.plots.get((start + i) % w.plots.size());
            int x = at.getX(), z = at.getZ();
            if (Math.hypot(x - heart.getX(), z - heart.getZ()) > radius || !level.isLoaded(at)) continue;
            if (!level.getBlockState(at.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) continue;
            boolean free = true;
            for (int k = 0; k < clear && free; k++) free = level.getBlockState(at.above(k)).isAir();
            for (Stack s : w.stacks) if (Math.abs(s.base.getX() - x) <= 2 && Math.abs(s.base.getZ() - z) <= 2) free = false;
            for (BlockPos c : w.crops) if (Math.abs(c.getX() - x) <= 1 && Math.abs(c.getZ() - z) <= 1) free = false;
            if (free) return at;
        }
        return null;
    }

    /**
     * Sets the next block of {@code s}, by {@code builder} (null in tests and commands). Only into air, only on the
     * block the First set below it (or on natural ground for its first), only where the mobGriefing rule and any claim
     * allow; true if it was set.
     */
    public boolean place(ServerLevel level, BlockPos heart, Stack s, @Nullable Entity builder) {
        if (!EndOverhaulConfig.cairnsOn() || s.grown()) return false;
        BlockPos at = s.next();
        if (!level.isLoaded(at)) return false;
        Well w = well(heart);
        if (!level.getBlockState(at).isAir()) {
            blocked(w, s);
            return false;
        }
        if (Math.abs(at.getX() - heart.getX()) > EndOverhaulConfig.cairnRadius() || Math.abs(at.getZ() - heart.getZ()) > EndOverhaulConfig.cairnRadius()) return false;
        BlockState below = level.getBlockState(at.below());
        boolean ok = s.built == 0 ? below.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)
                : below.equals(blockFor(s.kind, s.built - 1, s.target, s.base.getX(), s.base.getZ()));
        if (!ok) {
            blocked(w, s);
            return false;
        }
        if (builder != null && !net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, builder)) return false;
        BlockState state = blockFor(s.kind, s.built, s.target, at.getX(), at.getZ());
        if (!setAs(level, at, state, builder)) {
            blocked(w, s);
            return false;
        }
        s.blocked = 0;
        s.built++;
        level.playSound(null, at, state.getSoundType(level, at, builder).getPlaceSound(), SoundSource.NEUTRAL, 0.8F, 0.7F);
        level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, at, Block.getId(state));
        setDirty();
        return true;
    }

    /** The well's totem, if it has one. */
    @Nullable
    public Stack totem(BlockPos heart) {
        Well w = wellIfAny(heart);
        if (w == null) return null;
        for (Stack s : w.stacks) if (s.kind == FirstWellSites.TOTEM) return s;
        return null;
    }

    /** Whether the well's totem stands at its full height (an answered ask there rolls {@code margin.totemBonusRolls} more). */
    public boolean totemGrown(BlockPos heart) {
        Stack t = totem(heart);
        return t != null && t.grown() && t.target >= targetHeight(FirstWellSites.TOTEM);
    }

    /**
     * An ask answered at the well (Dec 21): the First set a block on its totem for it, by {@code builder} (the Wellkeeper;
     * mobGriefing and claims as for any block they set). Not counted against the day's allowance. True if one was set.
     */
    public boolean answered(ServerLevel level, BlockPos heart, @Nullable Entity builder) {
        Stack t = totem(heart);
        return t != null && !t.grown() && place(level, heart, t, builder);
    }

    /**
     * Sets {@code state} at {@code at} as {@code by} would (null: unchecked, for tests and commands): a claim mod (or
     * anything else) that cancels the place event has the last word, and the block is put back. True if it stands.
     */
    private static boolean setAs(ServerLevel level, BlockPos at, BlockState state, @Nullable Entity by) {
        if (by == null) return level.setBlock(at, state, Block.UPDATE_ALL);
        var snap = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, at);
        level.setBlock(at, state, Block.UPDATE_ALL);
        if (net.neoforged.neoforge.event.EventHooks.onBlockPlace(by, snap, Direction.UP)) {
            snap.restore(Block.UPDATE_ALL);
            return false;
        }
        return true;
    }

    /** Whether {@code by} may take the block at {@code at} down: mobGriefing and the destroy event (claims) for a living mob. */
    private static boolean mayBreak(ServerLevel level, BlockPos at, @Nullable Entity by) {
        if (by == null) return true;
        if (by instanceof net.minecraft.world.entity.LivingEntity le) return net.neoforged.neoforge.common.CommonHooks.canEntityDestroy(level, at, le);
        return net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, by);
    }

    /** The well's tallest grown-enough totem (its top block), for a rite; null if it has none. */
    @Nullable
    public Stack riteTotem(ServerLevel level, BlockPos heart) {
        Well w = wellIfAny(heart);
        if (w == null) return null;
        Stack best = null;
        for (Stack s : w.stacks)
            if (s.kind == FirstWellSites.TOTEM && s.built >= EndOverhaulConfig.riteMinTotem() && level.isLoaded(s.base) && (best == null || s.built > best.built)) best = s;
        return best;
    }

    // ---- crops ----

    /** Chorus blocks standing from a crop's root up (0: it is gone). */
    public static int cropHeight(ServerLevel level, BlockPos root) {
        int h = 0;
        while (h < 32 && (level.getBlockState(root.above(h)).is(Blocks.CHORUS_PLANT) || level.getBlockState(root.above(h)).is(Blocks.CHORUS_FLOWER))) h++;
        return h;
    }

    /**
     * Tends the well's crops once: plants a new chorus flower on End Stone if there are fewer than {@code cropMax}, or
     * replants one that is gone, or harvests one grown past {@code cropHeight} (its fruit left where it fell) and plants
     * it again. Returns the crop it worked on, or null.
     */
    @Nullable
    public BlockPos tend(ServerLevel level, BlockPos heart, @Nullable Entity mender, RandomSource random) {
        if (!EndOverhaulConfig.cropsOn()) return null;
        if (mender != null && !net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, mender)) return null;
        Well w = well(heart);
        for (BlockPos c : w.crops) {
            if (!level.isLoaded(c)) continue;
            int h = cropHeight(level, c);
            if (h == 0 && level.getBlockState(c).isAir()) return plant(level, c, mender) ? c : null;
            if (h > EndOverhaulConfig.cropHeight()) {
                // The plant's own stem only (k < h: never the block over it, a roof or anything else), and only where
                // every block of it may be taken (mobGriefing, a claim's destroy event).
                for (int k = 0; k < h; k++) if (!mayBreak(level, c.above(k), mender)) return null;
                for (int k = h - 1; k >= 0; k--) {
                    BlockState st = level.getBlockState(c.above(k));
                    if (st.is(Blocks.CHORUS_PLANT) || st.is(Blocks.CHORUS_FLOWER)) level.destroyBlock(c.above(k), true, mender); // its fruit with it
                }
                plant(level, c, mender);
                return c;
            }
        }
        if (w.crops.size() >= EndOverhaulConfig.cropMax()) return null;
        for (int tries = 0; tries < 4; tries++) {
            BlockPos at = findGround(level, heart, w, random, EndOverhaulConfig.cropRadius(), 3);
            if (at == null || !level.getBlockState(at.below()).is(Blocks.END_STONE)) continue;
            if (plant(level, at, mender)) {
                w.crops.add(at.immutable());
                setDirty();
                return at;
            }
        }
        return null;
    }

    private static boolean plant(ServerLevel level, BlockPos at, @Nullable Entity mender) {
        if (!level.getBlockState(at).isAir() || !level.getBlockState(at.below()).is(Blocks.END_STONE)) return false;
        if (!setAs(level, at, Blocks.CHORUS_FLOWER.defaultBlockState(), mender)) return false;
        level.playSound(null, at, ModSounds.CHORUS_GROW.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0);
        return true;
    }

    // ---- saving ----

    public static Cairns load(CompoundTag tag, HolderLookup.Provider registries) {
        Cairns c = new Cairns();
        for (Tag t : tag.getList("Wells", Tag.TAG_COMPOUND)) {
            CompoundTag wt = (CompoundTag) t;
            Well w = new Well();
            w.lastRite = wt.contains("LastRite") ? wt.getLong("LastRite") : Long.MIN_VALUE / 2;
            w.day = wt.getLong("Day");
            w.setToday = wt.getInt("SetToday");
            w.seeded = wt.getBoolean("Seeded");
            for (Tag st : wt.getList("Stacks", Tag.TAG_COMPOUND)) {
                CompoundTag s = (CompoundTag) st;
                w.stacks.add(new Stack(BlockPos.of(s.getLong("Base")), s.getInt("Kind"), s.getInt("Target"), s.getInt("Built")));
            }
            for (long p : wt.getLongArray("Crops")) w.crops.add(BlockPos.of(p));
            for (long p : wt.getLongArray("Plots")) w.plots.add(BlockPos.of(p));
            w.plotted = wt.getBoolean("Plotted");
            c.wells.put(wt.getLong("Heart"), w);
        }
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (var e : wells.entrySet()) {
            CompoundTag wt = new CompoundTag();
            Well w = e.getValue();
            wt.putLong("Heart", e.getKey());
            wt.putLong("LastRite", w.lastRite);
            wt.putLong("Day", w.day);
            wt.putInt("SetToday", w.setToday);
            wt.putBoolean("Seeded", w.seeded);
            ListTag stacks = new ListTag();
            for (Stack s : w.stacks) {
                CompoundTag st = new CompoundTag();
                st.putLong("Base", s.base.asLong());
                st.putInt("Kind", s.kind);
                st.putInt("Target", s.target);
                st.putInt("Built", s.built);
                stacks.add(st);
            }
            wt.put("Stacks", stacks);
            wt.putLongArray("Crops", w.crops.stream().mapToLong(BlockPos::asLong).toArray());
            wt.putLongArray("Plots", w.plots.stream().mapToLong(BlockPos::asLong).toArray());
            wt.putBoolean("Plotted", w.plotted);
            list.add(wt);
        }
        tag.put("Wells", list);
        return tag;
    }

    /** Forgets a well (its Heart is gone). */
    public void forget(BlockPos heart) {
        if (wells.remove(heart.asLong()) != null) setDirty();
    }

    /** The well's stacks, for tests and Jade. */
    public List<Stack> stacks(BlockPos heart) {
        Well w = wellIfAny(heart);
        return w == null ? List.of() : java.util.Collections.unmodifiableList(w.stacks);
    }

    /** Takes on a stack someone else raised (a test's, or a command's), as this well's. */
    public Stack adopt(BlockPos heart, BlockPos base, int kind, int target, int built) {
        Stack s = new Stack(base, kind, target, built);
        well(heart).stacks.add(s);
        setDirty();
        return s;
    }
}
