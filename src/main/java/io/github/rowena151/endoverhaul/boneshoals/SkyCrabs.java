package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Knucklebones on the sky's islands (Rowen 2026-12-23: "the sky biomes should have those little crab guys"; docs/22). They come through
 * the sky's own spawner, but unlike everything else it brings they need ground: of the spots tried round its patch of air, one with a dragon's
 * bones by it wins, for that is where their houses come from. So the High Roost and the Wyrm Cradle have most of them.
 */
public final class SkyCrabs {
    private SkyCrabs() {}

    public static void register() {
        SkySpawner.register(SkySpawner.kind("knucklebone", ModBoneShoals.KNUCKLEBONE).in(SkyLayout.Biome.HIGH_ROOST, KnuckleboneConfig::capRoost)
                .in(SkyLayout.Biome.WYRM_CRADLE, KnuckleboneConfig::capCradle).in(SkyLayout.Biome.MOULT, KnuckleboneConfig::capMoult)
                .in(SkyLayout.Biome.STARWARD_SHOALS, KnuckleboneConfig::capShoals).in(SkyLayout.Biome.HALO, KnuckleboneConfig::capHalo)
                .every(KnuckleboneConfig::skyInterval, KnuckleboneConfig::skyChance).distance(KnuckleboneConfig::skyNear, KnuckleboneConfig::skyFar, false)
                .count(() -> 1, KnuckleboneConfig::skyGroup).air(() -> 0.5, () -> 0.5)
                .placedBy((level, near, at, n) -> place(level, ModBoneShoals.KNUCKLEBONE.get(), at, n, SkyConfig.biomeBottom(), out(level, at))));
    }

    /** Ground a creature may turn up on: in the sky biome of {@code at}, where things tick, and not under a player's nose. */
    public static Predicate<BlockPos> out(ServerLevel level, Vec3 at) {
        SkyLayout.Biome biome = SkySpawner.skyBiome(level, BlockPos.containing(at));
        return p -> level.isPositionEntityTicking(p) && SkySpawner.skyBiome(level, p) == biome && level.getNearestPlayer(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, KnuckleboneConfig.skyNear(), false) == null;
    }

    /** Up to {@code n} of them on the ground round {@code at}, each on the best of its own tries. Public for tests. */
    public static List<Knucklebone> place(ServerLevel level, EntityType<? extends Knucklebone> type, Vec3 at, int n, int lowest, Predicate<BlockPos> fits) {
        List<Knucklebone> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            BlockPos spot = spot(level, at, lowest, fits);
            Knucklebone k = spot == null ? null : SkySpawner.add(level, type, Vec3.atBottomCenterOf(spot));
            if (k == null) continue;
            k.settle();
            out.add(k);
        }
        return out;
    }

    /** Ground with room to walk about on, by bones if any of the tries comes on some; null if there is none. Public for tests. */
    @Nullable
    public static BlockPos spot(ServerLevel level, Vec3 at, int lowest, Predicate<BlockPos> fits) {
        return spot(level, at, lowest, fits, p -> bones(level, p));
    }

    /** Ground as above, by what {@code wants} asks for if any of the tries comes on some. For all that walks the sky's islands. */
    @Nullable
    public static BlockPos spot(ServerLevel level, Vec3 at, int lowest, Predicate<BlockPos> fits, Predicate<BlockPos> wants) {
        RandomSource r = level.random;
        int reach = KnuckleboneConfig.skyReach();
        BlockPos plain = null;
        for (int i = KnuckleboneConfig.skyTries(); i > 0; i--) {
            BlockPos p = floor(level, (int) Math.floor(at.x) + r.nextInt(reach * 2 + 1) - reach, (int) Math.floor(at.z) + r.nextInt(reach * 2 + 1) - reach, lowest);
            if (p == null || !fits.test(p)) continue;
            if (wants.test(p)) return p;
            if (plain == null) plain = p;
        }
        return plain;
    }

    /** The top of column (x, z), if it is over {@code lowest} and three of its four neighbours can be stepped to; null if not, or if the chunk isn't there. */
    @Nullable
    public static BlockPos floor(ServerLevel level, int x, int z, int lowest) {
        int y = top(level, x, z);
        if (y <= lowest) return null;
        BlockPos p = new BlockPos(x, y, z);
        if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || !level.getFluidState(p).isEmpty()
                || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return null; // a chorus stem stands there
        int open = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (Math.abs(top(level, x + d.getStepX(), z + d.getStepZ()) - y) <= 1) open++;
        return open >= 3 ? p : null;
    }

    /** The first air over column (x, z). Never waits for a chunk: {@link Integer#MIN_VALUE} where there is none. */
    public static int top(ServerLevel level, int x, int z) {
        LevelChunk c = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        return c == null ? Integer.MIN_VALUE : c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
    }

    /** Whether the cube of 16 blocks it stands in holds bone: a look at the cube's list of blocks, not at each of them. */
    private static boolean bones(ServerLevel level, BlockPos p) {
        LevelChunk c = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(p.getX()), SectionPos.blockToSectionCoord(p.getZ()));
        return c != null && c.getSection(c.getSectionIndex(p.getY() - 1)).maybeHas(s -> s.is(Blocks.BONE_BLOCK));
    }
}
