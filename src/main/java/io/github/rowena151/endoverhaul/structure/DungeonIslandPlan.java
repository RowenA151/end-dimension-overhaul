package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.DungeonCaves;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/**
 * Plans a dungeon's arena island ({@link DungeonIslandPiece}) at world gen: its floor's height, the ground round it and
 * its look. From the seed, the biome source and the generator's noise columns alone (no chunk is read), so it is safe on
 * any world-gen thread.
 */
public final class DungeonIslandPlan {
    private DungeonIslandPlan() {}

    /** The far end of a satellite's dungeon gate: the arena's middle a little past the gate's planned far point (straight on from the waystone), so the gate stands on the near rim. */
    static List<? extends StructurePiece> atGate(Structure.GenerationContext ctx, RiftExtras.Extra x, long seed) {
        int[] c = middle(x);
        return plan(ctx, seed, c[0], c[1], x, x.farX() - c[0], x.farZ() - c[1], null);
    }

    /** A free-standing arena ({@link WildDungeonSites}), its way in on its seeded bearing. */
    static List<? extends StructurePiece> wild(Structure.GenerationContext ctx, WildDungeonSites.Site s, long seed) {
        int r = DungeonConfig.islandRadius();
        return plan(ctx, seed, s.x(), s.z(), null, (int) Math.round(Math.cos(s.bearing()) * (r - 2)), (int) Math.round(Math.sin(s.bearing()) * (r - 2)), s.style());
    }

    /** {@code style} null: the look of the ground there, or of a cave near it for {@code dungeons.caveThemeShare} of the islands that have one. */
    private static List<? extends StructurePiece> plan(Structure.GenerationContext ctx, long seed, int cx, int cz, RiftExtras.Extra gate, int gateX, int gateZ, ArenaStyle style) {
        int r = DungeonConfig.islandRadius();
        Look look = look(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState(), seed, cx, cz, style);
        BlockPos origin = new BlockPos(cx, look.y(), cz);
        boolean alive = EndBiomes.potential(EndLattice.forSeed(seed), cx, cz) >= DungeonConfig.aliveLife();
        List<TrialHallsPiece> halls = TrialHallsPlan.plan(ctx, seed, gate == null ? cx : gate.farX(), gate == null ? cz : gate.farZ(), gate, look.style(), alive);
        if (halls != null) return halls;
        // The island's own ground round the arena, so its rim can step down into it.
        var ground = DungeonIslandPiece.Ground.sample(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState(), cx, cz, DungeonIslandPiece.reach(r), DungeonConfig.arenaGroundStep());
        return List.of(new DungeonIslandPiece(origin, seed, gate, r, gateX, gateZ, look.floating(), DungeonIslandPiece.Palette.of(look.biome()), ground, look.style(), alive));
    }

    /** What a dungeon at a place is built like: from noise and the seed alone, so a gate can ask before the land is made. */
    private record Look(ArenaStyle style, String biome, int y, boolean floating) {}

    private static Look look(ChunkGenerator gen, LevelHeightAccessor heights, RandomState random, long seed, int cx, int cz, ArenaStyle style) {
        int r = DungeonConfig.islandRadius();
        int min = heights.getMinBuildHeight(), top = Integer.MIN_VALUE, grounds = 0, groundFloor = RiftOutpostStructure.groundFloor(heights);
        for (int i = 0; i <= 8; i++) {
            int sx = cx, sz = cz;
            if (i > 0) {
                double a = i * Math.PI / 4;
                sx += (int) Math.round(Math.cos(a) * r);
                sz += (int) Math.round(Math.sin(a) * r);
            }
            int y = gen.getFirstOccupiedHeight(sx, sz, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
            if (y > groundFloor) {
                grounds++;
                top = Math.max(top, y);
            }
        }
        boolean floating = grounds < 5;
        int y = floating ? EndOverhaulConfig.riftExtraHangY() : top;
        y = Math.max(min + 30, Math.min(heights.getMaxBuildHeight() - DungeonConfig.arenaDressingHeight() - 2, y));
        BlockPos origin = new BlockPos(cx, y, cz);
        String biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(cx), QuartPos.fromBlock(y), QuartPos.fromBlock(cz), random.sampler())
                .unwrapKey().map(k -> k.location().toString()).orElse("");
        if (style == null) {
            style = ArenaStyle.of(biome);
            long h = (seed ^ origin.asLong() * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
            if (((h >>> 20) & 0xFFFF) / 65536.0 < DungeonConfig.caveThemeShare()) {
                ArenaStyle cave = ArenaStyle.cave(DungeonCaves.near(gen.getBiomeSource(), random.sampler(), min, origin.above()));
                if (cave != null) style = cave;
            }
        }
        if (!DungeonConfig.arenaDressing()) style = ArenaStyle.WAYFARER;
        return new Look(style, biome, y, floating);
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, ArenaStyle> BEYOND = new java.util.concurrent.ConcurrentHashMap<>();

    /** The look of the dungeon a satellite's gate leads to, without making it: about 5 ms the first time, then remembered. */
    public static ArenaStyle beyond(ServerLevel end, RiftExtras.Extra x) {
        if (BEYOND.size() > 4096) BEYOND.clear();
        return BEYOND.computeIfAbsent(end.getSeed() + "/" + x.ref(), k -> {
            int[] c = middle(x);
            return look(end.getChunkSource().getGenerator(), end, end.getChunkSource().randomState(), end.getSeed(), c[0], c[1], null).style();
        });
    }

    /** Forgets the looks ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        BEYOND.clear();
    }

    /** The middle of the arena a gate leads to: a little past its planned far point, straight on from the waystone. */
    private static int[] middle(RiftExtras.Extra x) {
        int r = DungeonConfig.islandRadius();
        double dx = x.farX() - x.nearX(), dz = x.farZ() - x.nearZ(), len = Math.max(1, Math.hypot(dx, dz));
        return new int[] {x.farX() + (int) Math.round(dx / len * (r - 2)), x.farZ() + (int) Math.round(dz / len * (r - 2))};
    }
}
