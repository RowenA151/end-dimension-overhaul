package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The breaths of Breath Bones that breathe by themselves. Only those in the middle of a breath are kept here (a second or two each), so a
 * bone at rest costs nothing. Server thread only.
 */
public final class BreathBones {
    private BreathBones() {}

    private static final Map<ServerLevel, Map<BlockPos, Long>> BREATHS = new WeakHashMap<>();

    public static void onStopped(ServerStoppedEvent e) {
        BREATHS.clear();
    }

    static boolean breathing(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Long> m = BREATHS.get(level);
        return m != null && m.containsKey(pos);
    }

    /** The bone at {@code pos} draws breath and blows; {@code own}: by itself, not for a signal. Nothing while it still rests from its last. */
    static void breathe(ServerLevel level, BlockPos pos, boolean own) {
        if (breathing(level, pos)) return;
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof BreathBoneBlock)) return;
        BREATHS.computeIfAbsent(level, k -> new HashMap<>()).put(pos.immutable(), level.getGameTime());
        level.setBlock(pos, s.setValue(BreathBoneBlock.BREATHING, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.playSound(null, pos, ModSounds.BONE_INHALE.get(), SoundSource.BLOCKS, 0.6F, 1.5F);
        marrow(level, pos, own);
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Map<BlockPos, Long> m = BREATHS.get(level);
        if (m == null || m.isEmpty() || !level.tickRateManager().runsNormally()) return;
        long now = level.getGameTime();
        for (var b : List.copyOf(m.entrySet())) if (!tick(level, b.getKey(), (int) (now - b.getValue()))) m.remove(b.getKey());
    }

    /** One tick of a breath; false once it is over, its rest too. */
    private static boolean tick(ServerLevel level, BlockPos pos, int t) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        BlockState s = chunk == null ? null : chunk.getBlockState(pos);
        if (s == null || !(s.getBlock() instanceof BreathBoneBlock)) return false;
        int inhale = BoneShoalsConfig.boneInhale(), blow = BoneShoalsConfig.boneBlow();
        Direction d = s.getValue(BreathBoneBlock.FACING);
        Vec3 way = Vec3.atLowerCornerOf(d.getNormal()), end = pos.getCenter().add(way.scale(0.6));
        if (t < inhale) {
            if (t % 3 == 0) Stir.inhale(level, end.add(way.scale(1.5)), 2, (t + 1) / (double) inhale, end);
        } else if (t < inhale + blow) {
            if (t == inhale) level.playSound(null, pos, ModSounds.BONE_BREATH.get(), SoundSource.BLOCKS, 0.8F, 1.3F + level.random.nextFloat() * 0.1F);
            double reach = open(level, pos, d, BoneShoalsConfig.boneReach());
            BoneBreath.blow(level, end, way, 1 - (t - inhale) / (double) blow, reach, BoneShoalsConfig.bonePush(), 3, 0.7);
        } else {
            if (s.getValue(BreathBoneBlock.BREATHING)) level.setBlock(pos, s.setValue(BreathBoneBlock.BREATHING, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return t < inhale + blow + BoneShoalsConfig.boneRest();
        }
        return true;
    }

    /** Blocks of open air before the bone's end, up to {@code most}. */
    private static int open(ServerLevel level, BlockPos pos, Direction d, int most) {
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 0; i < most; i++) {
            BlockState s = BoneBreath.state(level, m.move(d));
            if (s == null || s.isCollisionShapeFullBlock(level, m)) return i;
        }
        return most;
    }

    /** Its breath runs through the bones that touch it, block to block: their marrow lights, and now and then one swells full. */
    private static void marrow(ServerLevel level, BlockPos from, boolean own) {
        int most = BoneShoalsConfig.boneMarrow();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        List<BlockPos> lit = new ArrayList<>();
        int reached = 0;
        seen.add(from);
        next.add(from);
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction d : Direction.values()) {
                BlockPos p = at.relative(d);
                BlockState s = seen.add(p) ? BoneBreath.state(level, p) : null; // never holds the tick up for a chunk still being made
                if (s == null || !s.is(Blocks.BONE_BLOCK) && !(s.getBlock() instanceof MarrowBoneBlock) && !(s.getBlock() instanceof BreathBoneBlock)) continue;
                if (reached++ >= most) {
                    next.clear();
                    break;
                }
                next.add(p);
                if (s.getBlock() instanceof MarrowBoneBlock && s.getValue(MarrowBoneBlock.MARROW) != MarrowBoneBlock.FULL) lit.add(p);
            }
        }
        BlockPos full = own && !lit.isEmpty() && level.random.nextDouble() < BoneShoalsConfig.boneFullChance() ? lit.get(level.random.nextInt(lit.size())) : null;
        for (BlockPos p : lit) {
            BlockState s = level.getBlockState(p);
            level.setBlock(p, s.setValue(MarrowBoneBlock.MARROW, p.equals(full) ? MarrowBoneBlock.FULL : MarrowBoneBlock.LIT), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (!p.equals(full)) level.scheduleTick(p, s.getBlock(), BoneShoalsConfig.boneGlow());
        }
    }
}
