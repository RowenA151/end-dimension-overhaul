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
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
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
 * <p>Left to their own systems: Duskcap caps ({@link io.github.rowena151.endoverhaul.patchbiome.DuskcapGlow} switches
 * whole caps on chunk load and every {@code glowCheckInterval}), crying obsidian's share (light updates; its weeping
 * follows life instead) and Breathbloom power (the bloom's own scheduled tick, which a catch-up only wakes).
 */
public final class LifeRules {
    private LifeRules() {}

    /** What one column reads: its look, and when something in it is next due to change by itself (coral's bleach clock). */
    public static final class Spot {
        public int look;
        public boolean end;
        public long now;
        public long redoAt = Long.MAX_VALUE;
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
            if (where.inFen(pos)) return n + layDeadFenFloor(level, pos, Block.UPDATE_ALL);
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
                return n;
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
        ChorusType t = ChorusType.of(s);
        if (t != null) {
            if (!where.inGrove(pos)) return 0;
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
        // A Breathbloom re-reads its domain on its own tick: wake that tick when it shows the wrong state.
        if (b == ModBloom.BREATHBLOOM.get()) {
            if (s.getValue(BreathbloomBlock.SPENT) || s.getValue(BreathbloomBlock.OPEN) == fed || level.getBlockTicks().hasScheduledTick(pos, b)) return 0;
            level.scheduleTick(pos, b, 1);
            return 1;
        }
        return 0;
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
