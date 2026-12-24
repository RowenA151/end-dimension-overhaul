package io.github.rowena151.endoverhaul.life;

import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.GroveWither;
import io.github.rowena151.endoverhaul.config.LifeCatchupConfig;
import io.github.rowena151.endoverhaul.coral.DomainCoralBlock;
import io.github.rowena151.endoverhaul.coral.DomainCoralFanBlock;
import io.github.rowena151.endoverhaul.fen.AshenMossBlock;
import io.github.rowena151.endoverhaul.fen.FenSiltBlock;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The conversion rules: for each block whose look follows life, the state it takes at a look (moss and the fen's
 * floor, its pools, Grove chorus, coral, the deep layer's moss, spouts and vents, Breathblooms). Life catch-up
 * ({@link LifeCatchup}) applies them at once, column by column; random ticks reach the same states by chance; world gen
 * lays a dead fen's floor through {@link #layDeadFenFloor}, so a fen generated dead and one that died look alike.
 * Each rule is idempotent: a block already showing its look is left alone (0 changes). Server thread only, except
 * {@link #layDeadFenFloor}, which only touches the level it is given.
 *
 * <p>Duskcap caps switch a whole cap at once ({@link #settleCap}), by the live look at the cap's middle, so a cap
 * never shows half lit. Left to their own systems: crying obsidian's share (the design keeps it as placed, docs/11
 * Obsidian Wastes; its weeping follows life instead) and Breathbloom power (the bloom's own scheduled tick, which a
 * catch-up only wakes).
 */
public final class LifeRules {
    private LifeRules() {}

    /** What one column reads: its look, and when something in it is next due to change by itself (coral's bleach clock). */
    public static final class Spot {
        public int look;
        public boolean end;
        public long now;
        public long redoAt = Long.MAX_VALUE;
        /** The live look at any spot (a Duskcap cap's middle, which may lie outside this column); null: this column's look. */
        public ToIntFunction<BlockPos> lookAt;
        /** Cap blocks already settled in this catch-up (a cap is settled once, whole, not once per block); null: none kept. */
        public Set<BlockPos> capsDone;
    }

    /** Where in the world a block is, as the rules ask it: the biome flags. */
    public interface Where {
        boolean inFen(BlockPos pos);

        boolean inGrove(BlockPos pos);
    }

    private static volatile Set<Block> cares;

    private static Set<Block> caresSet() {
        Set<Block> c = cares;
        if (c != null) return c;
        Set<Block> s = Collections.newSetFromMap(new IdentityHashMap<>());
        s.add(ModBloom.BREATH_MOSS.get());
        s.add(ModFen.ASHEN_MOSS.get());
        s.add(ModFen.FEN_ASH.get());
        s.add(ModFen.FEN_SILT.get());
        for (ChorusType t : ChorusType.values()) {
            s.add(t.plant());
            s.add(t.flower());
            s.add(t.litter());
            s.add(t.sprout());
        }
        s.add(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_FRONDS.get());
        s.add(ModCoral.DOMAIN_CORAL.get());
        s.add(ModCoral.BLEACHED_DOMAIN_CORAL.get());
        s.add(ModCoral.DOMAIN_CORAL_FAN.get());
        s.add(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get());
        s.add(ModCoral.DOMAIN_CORAL_WALL_FAN.get());
        s.add(ModCoral.BLEACHED_DOMAIN_CORAL_WALL_FAN.get());
        s.add(ModUnder.ABYSS_MOSS.get());
        s.add(ModUnder.TEARSPOUT.get());
        s.add(ModUnder.BREATHING_SLATE.get());
        s.add(ModBloom.BREATHBLOOM.get());
        s.add(ModPatchBiomes.DUSKCAP.get());
        s.add(ModPatchBiomes.DUSKCAP_SPROUTS.get());
        cares = s;
        return s;
    }

    /** Whether a block is one some rule may change (the palette filter: sections holding none are never read). */
    public static boolean cares(BlockState s) {
        return caresSet().contains(s.getBlock());
    }

    /**
     * A dead fen's floor at {@code at} (a moss spot): bare End Stone on the spots that crumble ({@code crumbleShare}),
     * else Ashen Moss, with Fen Ash over it on the spots that gather ash ({@code ashShare}) where the air is free. The
     * same per-block hashes in world gen and at runtime. Returns the blocks changed.
     */
    public static int layDeadFenFloor(LevelAccessor level, BlockPos at, int flags) {
        int n = 0;
        BlockState here = level.getBlockState(at);
        if (AshenMossBlock.crumbles(at)) {
            Crumbled.add(level, at);
            if (!here.is(Blocks.END_STONE)) {
                level.setBlock(at, Blocks.END_STONE.defaultBlockState(), flags);
                n++;
            }
            return n;
        }
        if (!here.is(ModFen.ASHEN_MOSS.get())) {
            level.setBlock(at, ModFen.ASHEN_MOSS.get().defaultBlockState(), flags);
            n++;
        }
        if (AshenMossBlock.gathersAsh(at) && level.getBlockState(at.above()).isAir()) {
            level.setBlock(at.above(), ModFen.FEN_ASH.get().defaultBlockState(), flags);
            n++;
        }
        return n;
    }

    /**
     * Brings the crumbled moss at {@code pos} back, now that its spot is alive: Breath Moss again, dressed as a fen born
     * alive dresses it. A spot somebody has changed since (dug out, built on) stays as it is. Either way the chunk forgets
     * it. Returns the blocks changed.
     */
    public static int regrow(ServerLevel level, BlockPos pos, Where where) {
        Crumbled.forget(level.getChunkAt(pos), pos);
        BlockState up = level.getBlockState(pos.above());
        if (!level.getBlockState(pos).is(Blocks.END_STONE) || !up.isAir() && !up.is(ModFen.FEN_ASH.get())) return 0;
        level.setBlock(pos, ModBloom.BREATH_MOSS.get().defaultBlockState(), Block.UPDATE_ALL);
        int n = 1;
        if (!up.isAir()) {
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            n++;
        }
        return n + dress(level, pos, where);
    }

    /** What a fen born alive has over its moss at this spot, a Breath Moss Carpet or a Breathbloom bud, set back where the air is free. */
    public static int dress(ServerLevel level, BlockPos moss, Where where) {
        if (!where.inFen(moss) || !level.getBlockState(moss.above()).isAir()) return 0;
        BlockState s = io.github.rowena151.endoverhaul.fen.FenFeature.dressing(level.getSeed(), moss);
        if (s == null || !s.canSurvive(level, moss.above())) return 0;
        level.setBlock(moss.above(), s, Block.UPDATE_ALL);
        return 1;
    }

    /**
     * A deep-layer block (Abyss Moss, a Tearspout, a Breathing Slate vent) as world gen lays it at seeded life
     * {@code potential}: quiet below {@code deepLayer.aliveLife}, as the live rule puts it. Other states pass through.
     */
    public static BlockState deepLook(BlockState s, double potential) {
        boolean quiet = potential < io.github.rowena151.endoverhaul.config.UnderConfig.aliveLife();
        if (s.hasProperty(TearspoutBlock.QUIET)) return s.setValue(TearspoutBlock.QUIET, quiet);
        if (s.hasProperty(BreathingSlateBlock.QUIET)) return s.setValue(BreathingSlateBlock.QUIET, quiet);
        return s;
    }

    /** Whether Breath Moss here follows the moss look: in a fen always; elsewhere in the End when {@code mossGreysEverywhere}. */
    private static boolean mossFollows(Where where, BlockPos pos, Spot spot) {
        return where.inFen(pos) || spot.end && LifeCatchupConfig.mossGreysEverywhere();
    }

    /** A fen willow's frond: Stabilised, or withered. Plain fronds there were set down by a player and stay as they are, like any other chorus. */
    private static boolean willowFrond(BlockState s) {
        return s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock && ChorusType.living(s) != ChorusType.PLAIN;
    }

    /** Brings the block at {@code pos} to the look {@code spot} asks for, at once. Returns the blocks changed. */
    public static int settle(ServerLevel level, BlockPos pos, BlockState s, Spot spot, Where where) {
        Block b = s.getBlock();
        int moss = LifeLook.moss(spot.look), grove = LifeLook.grove(spot.look);
        boolean fed = LifeLook.fed(spot.look), quiet = !LifeLook.deep(spot.look);
        // Breath Moss and the fen's floor.
        if (b == ModBloom.BREATH_MOSS.get()) {
            if (moss != LifeLook.DEAD || !mossFollows(where, pos, spot)) return 0;
            int n = 0;
            BlockState up = level.getBlockState(pos.above());
            if (up.is(ModGround.BREATH_MOSS_CARPET.get())) {
                level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                n++;
            }
            if (where.inFen(pos)) {
                if (up.is(ModBloom.BREATHBLOOM.get())) level.destroyBlock(pos.above(), true); // a dead fen's floor is bare
                return n + layDeadFenFloor(level, pos, Block.UPDATE_ALL);
            }
            level.setBlock(pos, ModFen.ASHEN_MOSS.get().defaultBlockState(), Block.UPDATE_ALL);
            return n + 1;
        }
        if (b == ModFen.ASHEN_MOSS.get()) {
            if (moss == LifeLook.ALIVE) {
                int n = 1;
                level.setBlock(pos, ModBloom.BREATH_MOSS.get().defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockState(pos.above()).is(ModFen.FEN_ASH.get())) {
                    level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    n++;
                }
                return n + dress(level, pos, where);
            }
            return moss == LifeLook.DEAD && where.inFen(pos) ? layDeadFenFloor(level, pos, Block.UPDATE_ALL) : 0;
        }
        if (b == ModFen.FEN_ASH.get()) {
            if (moss != LifeLook.ALIVE) return 0;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return 1;
        }
        if (b == ModFen.FEN_SILT.get()) {
            if (s.getValue(FenSiltBlock.DEPTH) == 0) return 0; // set down by hand: the home pond's own rules
            boolean dry = s.getValue(FenSiltBlock.DRY);
            if (moss == LifeLook.DEAD && !dry || moss == LifeLook.ALIVE && dry) return FenSiltBlock.settle(level, pos, moss == LifeLook.DEAD).size();
            return 0;
        }
        // Grove chorus.
        ChorusType t = ChorusType.living(s);
        if (t != null) {
            if (!where.inGrove(pos)) {
                if (!where.inFen(pos) || !willowFrond(s)) return 0;
                if (grove == LifeLook.DEAD && t != ChorusType.UNSTABLE) return GroveWither.turn(level, pos, ChorusType.UNSTABLE, LifeRules::willowFrond);
                if (grove == LifeLook.ALIVE && t == ChorusType.UNSTABLE && LifeCatchupConfig.groveRevives()) return GroveWither.turn(level, pos, ChorusType.STABLE, LifeRules::willowFrond);
                return 0;
            }
            if (grove == LifeLook.DEAD && t != ChorusType.UNSTABLE) return GroveWither.turn(level, pos, ChorusType.UNSTABLE);
            if (grove == LifeLook.ALIVE && t == ChorusType.UNSTABLE && LifeCatchupConfig.groveRevives()) return GroveWither.turn(level, pos, ChorusType.PLAIN);
            return 0;
        }
        for (ChorusType k : ChorusType.values()) {
            boolean litter = s.is(k.litter()), sprout = !litter && s.is(k.sprout());
            if (!litter && !sprout) continue;
            if (!where.inGrove(pos)) return 0;
            ChorusType to = grove == LifeLook.DEAD && k != ChorusType.UNSTABLE ? ChorusType.UNSTABLE
                    : grove == LifeLook.ALIVE && k == ChorusType.UNSTABLE && LifeCatchupConfig.groveRevives() ? ChorusType.PLAIN : null;
            if (to == null) return 0;
            level.setBlock(pos, (litter ? to.litter() : to.sprout()).withPropertiesOf(s), Block.UPDATE_CLIENTS);
            return 1;
        }
        // Coral: bleaches unfed on its domain's clock, wakes fed.
        if (b instanceof DomainCoralBlock coral) {
            Block other = coral.living() ? ModCoral.BLEACHED_DOMAIN_CORAL.get() : ModCoral.DOMAIN_CORAL.get();
            return coralTurn(level, pos, coral.living(), other.defaultBlockState(), fed, spot);
        }
        if (b instanceof DomainCoralFanBlock fan) return coralTurn(level, pos, fan.living(), fan.counterpart().withPropertiesOf(s), fed, spot);
        // The deep layer.
        if (b == ModUnder.ABYSS_MOSS.get() || b == ModUnder.TEARSPOUT.get()) {
            if (s.getValue(TearspoutBlock.QUIET) == quiet) return 0;
            level.setBlock(pos, s.setValue(TearspoutBlock.QUIET, quiet), b == ModUnder.ABYSS_MOSS.get() ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS);
            return 1;
        }
        if (b == ModUnder.BREATHING_SLATE.get()) {
            if (s.getValue(BreathingSlateBlock.QUIET) == quiet) return 0;
            level.setBlock(pos, s.setValue(BreathingSlateBlock.QUIET, quiet), Block.UPDATE_CLIENTS);
            return 1;
        }
        // Duskcap caps: the whole cap at once, by the look at its middle.
        if (b == ModPatchBiomes.DUSKCAP.get()) {
            if (spot.capsDone != null && spot.capsDone.contains(pos)) return 0;
            int[] changed = {0};
            Set<BlockPos> cluster = settleCap(level, pos, spot.lookAt != null ? spot.lookAt : p -> spot.look, changed);
            if (spot.capsDone != null) spot.capsDone.addAll(cluster);
            return changed[0];
        }
        if (b == ModPatchBiomes.DUSKCAP_SPROUTS.get()) {
            boolean glow = LifeLook.glow(spot.look);
            if (s.getValue(DuskcapBlock.LIT) == glow) return 0;
            level.setBlock(pos, s.setValue(DuskcapBlock.LIT, glow), Block.UPDATE_CLIENTS);
            return 1;
        }
        // A Breathbloom re-reads its domain on its own tick: wake that tick when it shows the wrong state.
        if (b == ModBloom.BREATHBLOOM.get()) {
            if (s.getValue(BreathbloomBlock.SPENT) || s.getValue(BreathbloomBlock.OPEN) == fed || level.getBlockTicks().hasScheduledTick(pos, b)) return 0;
            level.scheduleTick(pos, b, 1);
            return 1;
        }
        return 0;
    }

    /** Most cap blocks one cap may hold (a giant's cap is a few hundred, the Elder's about a thousand). */
    private static final int MAX_CAP = 4096;

    /**
     * The Duskcap cap (cap blocks joined face, edge or corner, in loaded chunks) holding {@code start} takes the glow the
     * look at its middle asks for ({@link LifeLook#glow}), all of it at once. {@code changed[0]} gains the blocks turned.
     * Returns the cap's blocks. Server thread only.
     */
    public static Set<BlockPos> settleCap(ServerLevel level, BlockPos start, ToIntFunction<BlockPos> lookAt, int[] changed) {
        Block cap = ModPatchBiomes.DUSKCAP.get();
        Set<BlockPos> cluster = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        cluster.add(start);
        long sx = 0, sy = 0, sz = 0;
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            sx += p.getX();
            sy += p.getY();
            sz += p.getZ();
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        if (cluster.size() >= MAX_CAP) break;
                        BlockPos q = p.offset(dx, dy, dz);
                        if (cluster.contains(q) || !level.isLoaded(q) || !level.getBlockState(q).is(cap)) continue;
                        cluster.add(q);
                        open.add(q);
                    }
        }
        int n = cluster.size();
        boolean want = LifeLook.glow(lookAt.applyAsInt(BlockPos.containing((double) sx / n + 0.5, (double) sy / n, (double) sz / n + 0.5)));
        for (BlockPos q : cluster) {
            BlockState st = level.getBlockState(q);
            if (st.is(cap) && st.getValue(DuskcapBlock.LIT) != want) {
                level.setBlock(q, st.setValue(DuskcapBlock.LIT, want), Block.UPDATE_CLIENTS);
                changed[0]++;
            }
        }
        return cluster;
    }

    private static int coralTurn(ServerLevel level, BlockPos pos, boolean living, BlockState other, boolean fed, Spot spot) {
        if (living == fed) return 0;
        if (living) {
            long at = DomainCoralBlock.bleachAt(level, pos);
            if (spot.now < at) {
                spot.redoAt = Math.min(spot.redoAt, at); // its domain's grace has not run out here yet: look again then
                return 0;
            }
        }
        level.setBlock(pos, other, Block.UPDATE_ALL);
        return 1;
    }
}
