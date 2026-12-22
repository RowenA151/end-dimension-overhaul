package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds a Strayed Hall in the empty Dead Lattice, on the server thread: platforms torn out of the cave with their rock
 * still hanging under them, broken pillars, lamps, the doorways, small rocks adrift between, and the arena's Trial Core
 * and Vault. The core goes in last, so a hall with its core is a whole one.
 */
final class StrayHallBuilder {
    private StrayHallBuilder() {}

    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static BlockPos core(BlockPos middle, StrayLayout.Plan plan) {
        StrayLayout.Room a = plan.rooms().get(StrayLayout.ARENA);
        return middle.offset(a.x(), a.y() + 1, a.z());
    }

    static boolean built(ServerLevel level, BlockPos middle, StrayLayout.Plan plan) {
        return level.getBlockState(core(middle, plan)).is(ModDungeons.TRIAL_CORE.get());
    }

    static void build(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, StraySkin skin, long seed) {
        for (int i = 0; i < plan.rooms().size(); i++) platform(level, middle, plan.rooms().get(i), i == StrayLayout.ARENA, skin, seed + i * 7919L);
        rocks(level, middle, plan, skin, seed);
        for (StrayLayout.Door d : plan.doors()) {
            BlockPos foot = middle.offset(d.x(), d.y(), d.z());
            Direction face = Direction.fromDelta(d.fx(), 0, d.fz());
            StrayFrame.build(level, foot, face, skin, d.draws());
            // a threshold before it, on rock whatever the edge did here
            for (int s = -StrayFrame.SIDE; s <= StrayFrame.SIDE; s++)
                for (int out = -1; out <= 1; out++) {
                    if (out == 1 && Math.abs(s) <= 1) level.setBlock(StrayFrame.at(foot, face, s, -1, out), skin.accent(), QUIET);
                    for (int y = -2; y >= -3; y--) level.setBlock(StrayFrame.at(foot, face, s, y, out), skin.rock(), QUIET);
                }
        }
        int[] v = plan.vault();
        BlockPos vault = middle.offset(v[0], v[1], v[2]);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setBlock(vault.offset(x, -1, z), skin.accent(), QUIET);
        level.setBlock(vault, ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
        BlockPos core = core(middle, plan);
        level.setBlock(core, ModDungeons.TRIAL_CORE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(core) instanceof TrialCoreBlockEntity be) {
            be.setGround(skin.ground());
            be.setWild();
        }
    }

    static double hash(long seed, int x, int y, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return ((h ^ (h >>> 33)) >>> 11) * 0x1.0p-53;
    }

    /** Smooth noise in 0..1 with features about {@code scale} blocks wide. */
    static double patch(long seed, double x, double y, double z, double scale) {
        double fx = x / scale, fy = y / scale, fz = z / scale;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy), iz = (int) Math.floor(fz);
        double u = fade(fx - ix), v = fade(fy - iy), w = fade(fz - iz), out = 0;
        for (int i = 0; i < 8; i++)
            out += hash(seed, ix + (i & 1), iy + (i >> 1 & 1), iz + (i >> 2)) * ((i & 1) == 0 ? 1 - u : u) * ((i >> 1 & 1) == 0 ? 1 - v : v) * ((i >> 2) == 0 ? 1 - w : w);
        return out;
    }

    private static double fade(double t) {
        return t * t * (3 - 2 * t);
    }

    private static void platform(ServerLevel level, BlockPos middle, StrayLayout.Room r, boolean arena, StraySkin skin, long seed) {
        BlockPos c = middle.offset(r.x(), r.y(), r.z());
        int reach = r.r() + 3;
        double p1 = hash(seed, 1, 0, 0) * Math.PI * 2, p2 = hash(seed, 2, 0, 0) * Math.PI * 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double d = Math.sqrt(x * x + z * z), t = Math.atan2(z, x);
                double edge = r.r() + 0.8 + 1.1 * Math.sin(3 * t + p1) * 0.6 + 0.7 * Math.sin(7 * t + p2) + 0.8 * (hash(seed, x, 77, z) - 0.5);
                if (d > edge) continue;
                double in = 1 - d / edge;
                // the floor: paved, a ring and spokes of the accent, crumbling to worn stone and bare rock at the edge
                boolean ring = Math.abs(d - r.r() * 0.55) < 0.55, plate = arena ? d < 1.6 : d < 1.2;
                double wear = patch(seed + 5, x, 0, z, 4) - in * 0.55;
                int lie = arena ? StrayGround.at(skin.lie, x, z, r.r(), StrayHallConfig.relief(), seed) : 0;
                BlockState top = plate || ring && wear < 0.45 ? skin.accent() : wear > 0.55 ? skin.rock() : wear > 0.32 ? skin.worn()
                        : patch(seed + 9, x, 0, z, 5) > 0.72 ? skin.vein() : skin.floor();
                level.setBlock(m.setWithOffset(c, x, lie, z), top, QUIET);
                // the rock torn out with it: a hanging root of stone, longest under the middle, in ragged fingers
                int deep = (int) Math.round(1 + Math.pow(in, 0.7) * r.r() * 0.85 * (0.55 + 0.9 * patch(seed + 13, x, 0, z, 3)) + hash(seed, x, 3, z) * 1.6);
                for (int y = 1 - lie; y <= Math.max(deep, 2 - lie); y++)
                    level.setBlock(m.setWithOffset(c, x, -y, z), patch(seed + 17, x, y, z, 4) > 0.68 ? skin.vein() : skin.rock(), QUIET);
            }
        // lamps let into the ring, between the pillars and the middle: the dark here is whole
        for (int i = 0; i < (arena ? 8 : 4); i++) {
            double t = arena ? (i + 0.5) * Math.PI / 4 : (i + 0.5) * Math.PI / 2, d = r.r() * 0.55;
            int x = (int) Math.round(Math.cos(t) * d), z = (int) Math.round(Math.sin(t) * d);
            level.setBlock(m.setWithOffset(c, x, arena ? StrayGround.at(skin.lie, x, z, r.r(), StrayHallConfig.relief(), seed) : 0, z), skin.lamp(), QUIET);
        }
        // broken pillars on the diagonals, clear of the doors: some keep a lamp
        int n = arena ? 8 : 4;
        for (int i = 0; i < n; i++) {
            double t = arena ? (i + 0.5) * Math.PI / 4 : (i + 0.5) * Math.PI / 2;
            double d = arena ? r.r() - 2.2 : r.r() - 2.0;
            int x = (int) Math.round(Math.cos(t) * d), z = (int) Math.round(Math.sin(t) * d);
            boolean lit = arena ? i % 2 == 0 : (i + (int) (hash(seed, 4, 4, 4) * 2)) % 2 == 0;
            int h = lit ? 3 + (int) (hash(seed, i, 21, 0) * 2) : 1 + (int) (hash(seed, i, 22, 0) * 3);
            for (int y = 0; y <= h; y++) level.setBlock(m.setWithOffset(c, x, y, z), y == 0 ? skin.accent() : skin.pillar(), QUIET);
            for (int y = 1; y <= 2; y++) level.setBlock(m.setWithOffset(c, x, -y, z), skin.rock(), QUIET);
            level.setBlock(m.setWithOffset(c, x, h + 1, z), lit ? skin.lamp() : skin.wall(), QUIET);
            if (lit) StrayDressing.pillar(level, m.immutable(), x, z, skin);
            if (!lit && !arena) level.setBlock(m.setWithOffset(c, x - Integer.signum(x), 1, z), ModEndStone.FIRST_URN.get().defaultBlockState(), QUIET);
        }
        StrayDressing.dress(level, c, r, arena, skin, seed);
    }

    /** Small rocks adrift round the platforms, a few with a lamp still on them: the void has a size. */
    private static void rocks(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, StraySkin skin, long seed) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        StrayLayout.Room a = plan.rooms().get(StrayLayout.ARENA);
        for (int i = 0; i < 26; i++) {
            int x = (int) ((hash(seed, i, 31, 0) - 0.5) * 76), z = (int) (hash(seed, i, 32, 0) * (a.z() + a.r() + 12)) - 10, y = (int) (hash(seed, i, 33, 0) * 34) - 18;
            double r = 1 + hash(seed, i, 34, 0) * 2.2;
            boolean clear = true;
            for (StrayLayout.Room o : plan.rooms()) clear &= Math.hypot(x - o.x(), z - o.z()) > o.r() + r + 4;
            if (!clear) continue;
            int k = (int) Math.ceil(r);
            for (int dx = -k; dx <= k; dx++)
                for (int dz = -k; dz <= k; dz++)
                    for (int dy = -k * 2; dy <= 0; dy++)
                        if (dx * dx + dz * dz + dy * dy * 0.45 <= r * r - 0.4 * hash(seed + i, dx, dy, dz) * r)
                            level.setBlock(m.setWithOffset(middle, x + dx, y + dy, z + dz), hash(seed + i, dx, dy + 50, dz) < 0.15 ? skin.vein() : skin.rock(), QUIET);
            if (i % 4 == 0) level.setBlock(m.setWithOffset(middle, x, y + 1, z), skin.lamp(), QUIET);
        }
    }
}
