package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A slain dragon's Grove visibly turns to dead chorus (change plan Dec 20, Chorus Grove): while players are about, a few
 * columns round each one in the End are tried every {@code chorusGrove.witherInterval} ticks; in a Chorus Grove whose live
 * life is under {@code witherLife}, the first plain or stabilised chorus (a plant, or a pith tree's fronds) found there turns Unstable, the whole plant
 * at once (up to {@code witherMaxBlocks}), with its litter. A Wyrm Clutch's life ({@link WyrmClutches}) keeps its patch
 * green. One way only: life coming back does not undo it. Server thread only; reads only loaded chunks.
 */
public final class GroveWither {
    private GroveWither() {}

    public static final ResourceKey<Biome> GROVE = ResourceKey.create(Registries.BIOME, EndOverhaul.id("chorus_grove"));

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || !GroveConfig.wither()) return;
        if (level.getGameTime() % GroveConfig.witherInterval() != 0) return;
        RandomSource r = level.random;
        int radius = GroveConfig.witherRadius();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            for (int i = 0; i < GroveConfig.witherTries(); i++) {
                int x = p.getBlockX() + r.nextInt(2 * radius + 1) - radius, z = p.getBlockZ() + r.nextInt(2 * radius + 1) - radius;
                if (!io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, new BlockPos(x, 0, z))) tryColumn(level, x, z);
            }
        }
    }

    /** Withers the first chorus found down column (x, z) if it is dead Grove; the number of blocks turned. Public for tests. */
    public static int tryColumn(ServerLevel level, int x, int z) {
        if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return 0;
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z);
        if (top <= level.getMinBuildHeight()) return 0;
        if (!level.getNoiseBiome(x >> 2, top >> 2, z >> 2).is(GROVE)) return 0;
        if (io.github.rowena151.endoverhaul.fen.FenLife.life(level, new BlockPos(x, top, z)) >= GroveConfig.witherLife()) return 0; // a Heart's zone keeps it too
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        for (int i = 0; i < 40 && p.getY() > level.getMinBuildHeight(); i++, p.move(Direction.DOWN)) {
            BlockState s = level.getBlockState(p);
            ChorusType t = ChorusType.living(s);
            if (t == ChorusType.UNSTABLE && s.getBlock() instanceof ChorusFrondsBlock) continue; // a turned crown: on to what stands under it
            if (t != null) return t == ChorusType.UNSTABLE ? 0 : wither(level, p.immutable());
            if (ChorusType.isLitter(s) && !s.is(ChorusType.UNSTABLE.litter())) {
                level.setBlock(p, ChorusType.UNSTABLE.litter().defaultBlockState(), Block.UPDATE_CLIENTS);
                return 1;
            }
            if (s.getBlock() instanceof GroveSproutBlock && !s.is(ChorusType.UNSTABLE.sprout())) {
                level.setBlock(p, ChorusType.UNSTABLE.sprout().defaultBlockState(), Block.UPDATE_CLIENTS);
                return 1;
            }
        }
        return 0;
    }

    /** Turns the whole joined plant at {@code start} (plain or stabilised stems and flowers) Unstable; the number turned. */
    public static int wither(ServerLevel level, BlockPos start) {
        return turn(level, start, ChorusType.UNSTABLE);
    }

    /**
     * Turns the whole joined plant at {@code start} to {@code to} (up to {@code witherMaxBlocks}): toward Unstable every
     * plain or stabilised stem and flower withers; toward plain or stable only Unstable ones recover (life catch-up,
     * {@link io.github.rowena151.endoverhaul.life.LifeRules}). Keeps the shape (stem joins, flower age). The number turned.
     */
    public static int turn(ServerLevel level, BlockPos start, ChorusType to) {
        return turn(level, start, to, s -> true);
    }

    /** {@link #turn(ServerLevel, BlockPos, ChorusType)}, spreading only through blocks {@code only} accepts. */
    public static int turn(ServerLevel level, BlockPos start, ChorusType to, java.util.function.Predicate<BlockState> only) {
        int max = GroveConfig.witherMaxBlocks();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start);
        seen.add(start);
        int n = 0;
        while (!todo.isEmpty() && n < max) {
            BlockPos at = todo.poll();
            BlockState s = level.getBlockState(at);
            ChorusType t = ChorusType.living(s);
            if (t == null || !only.test(s)) continue;
            if (t != to && (to == ChorusType.UNSTABLE || t == ChorusType.UNSTABLE)) {
                // No shape updates, since the whole plant turns together.
                level.setBlock(at, ChorusType.turned(s, to), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                n++;
            } else {
                continue; // the walk goes on only through blocks it turns
            }
            for (Direction d : Direction.values()) {
                BlockPos o = at.relative(d);
                if (seen.add(o) && level.isLoaded(o) && ChorusType.living(level.getBlockState(o)) != null) todo.add(o);
            }
        }
        if (n > 0) level.playSound(null, start, to == ChorusType.UNSTABLE ? ModSounds.CHORUS_WITHER.get() : ModSounds.CHORUS_GROW.get(),
                SoundSource.BLOCKS, 0.6F, to == ChorusType.UNSTABLE ? 0.7F : 1.1F);
        return n;
    }
}
