package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Builds a Strayed Hall in the empty Dead Lattice, on the server thread: platforms torn out of the cave with their rock
 * still hanging under them, broken pillars, lamps, the doorways, small rocks adrift between, and the arenas' Trial Cores
 * and Vaults.
 */
final class StrayHallBuilder {
    private StrayHallBuilder() {}

    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Loot of the cracked vault in a side room. */
    private static final ResourceKey<LootTable> STORE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/trial_halls"));

    /** What is in the urns that stand about, and in the one beside whoever stayed at the edge. */
    private static final ResourceKey<LootTable> URNS = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/strayed_hall")), LAST = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/sunk_ring_went"));

    /** An urn with something in it; {@code last}: the one set down by the edge. */
    static void urn(ServerLevel level, BlockPos p, long seed, boolean last) {
        level.setBlock(p, ModEndStone.FIRST_URN.get().defaultBlockState(), QUIET);
        RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ p.asLong()), p, last ? LAST : URNS);
    }

    static void build(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, StraySkin skin, long seed) {
        for (int i = 0; i < plan.rooms().size(); i++) platform(level, middle, plan, i, skin, seed + i * 7919L);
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
        for (int i = plan.arena(); i <= plan.lastArena(); i++) trial(level, middle, plan, i, skin);
    }

    /** An arena's vault and core. */
    private static void trial(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, int room, StraySkin skin) {
        int[] v = plan.vault(room);
        BlockPos vault = middle.offset(v[0], v[1], v[2]);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setBlock(vault.offset(x, -1, z), skin.accent(), QUIET);
        level.setBlock(vault, ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
        StrayLayout.Room a = plan.rooms().get(room);
        BlockPos core = middle.offset(a.x(), a.y() + 1, a.z());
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

    private static void platform(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, int room, StraySkin skin, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        StrayLayout.Kind kind = r.kind();
        boolean arena = kind == StrayLayout.Kind.ARENA, round = arena || kind == StrayLayout.Kind.ROUND;
        BlockPos c = middle.offset(r.x(), r.y(), r.z());
        int reach = r.r() + 3;
        double p1 = hash(seed, 1, 0, 0) * Math.PI * 2, p2 = hash(seed, 2, 0, 0) * Math.PI * 2, thick = StrayLayout.thick(kind, r.r());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double d = Math.sqrt(x * x + z * z), t = Math.atan2(z, x), inside = StrayLayout.in(kind, r.r(), x, z);
                double rag = 1.1 * Math.sin(3 * t + p1) * 0.6 + 0.7 * Math.sin(7 * t + p2) + 0.8 * (hash(seed, x, 77, z) - 0.5);
                if (inside + (round ? rag : rag * 0.5) < 0 && !StrayLayout.neck(kind, x, z)) continue;
                double in = Math.clamp(inside / thick, 0, 1);
                // the floor: paved, a ring and spokes of the accent, crumbling to worn stone and bare rock at the edge
                boolean ring = switch (kind) {
                    case ROUND, ARENA -> Math.abs(d - r.r() * 0.55) < 0.55;
                    case STEPS -> z >= 1 && z <= 3;
                    default -> Math.abs(inside - 2) < 0.5;
                }, plate = arena ? d < 1.6 : kind == StrayLayout.Kind.ROUND && d < 1.2;
                double wear = patch(seed + 5, x, 0, z, 4) - in * 0.55;
                int lie = lie(r, skin, x, z, seed);
                BlockState top = plate || ring && wear < 0.45 ? skin.accent() : wear > 0.55 ? skin.rock() : wear > 0.32 ? skin.worn()
                        : patch(seed + 9, x, 0, z, 5) > 0.72 ? skin.vein() : skin.floor();
                level.setBlock(m.setWithOffset(c, x, lie, z), top, QUIET);
                // the rock torn out with it: a hanging root of stone, longest under the middle, in ragged fingers
                int deep = (int) Math.round(1 + Math.pow(in, 0.7) * Math.max(thick, 5) * 0.8 * (0.55 + 0.9 * patch(seed + 13, x, 0, z, 3)) + hash(seed, x, 3, z) * 1.6);
                for (int y = 1 - lie; y <= Math.max(deep, 2 - lie); y++)
                    level.setBlock(m.setWithOffset(c, x, -y, z), patch(seed + 17, x, y, z, 4) > 0.68 ? skin.vein() : skin.rock(), QUIET);
            }
        // lamps let into the floor, between the pillars and the middle: the dark here is whole
        for (int[] l : arena ? round(8, r.r() * 0.55) : StrayLayout.lamps(kind))
            level.setBlock(m.setWithOffset(c, l[0], lie(r, skin, l[0], l[1], seed), l[1]), skin.lamp(), QUIET);
        // broken pillars on the diagonals, clear of the doors: some keep a lamp
        int[][] posts = arena ? round(8, r.r() - 2.2) : StrayLayout.pillars(kind);
        for (int i = 0; i < posts.length; i++) {
            int x = posts[i][0], z = posts[i][1], lie = arena ? 0 : lie(r, skin, x, z, seed);
            // the one that stood where the wall tore away went with it, down to its foot
            if (!arena && StrayShell.gone(plan, room, x, z, seed)) {
                level.setBlock(m.setWithOffset(c, x, lie, z), skin.accent(), QUIET);
                continue;
            }
            boolean lit = arena ? i % 2 == 0 : (i + (int) (hash(seed, 4, 4, 4) * 2)) % 2 == 0;
            int h = lit ? 3 + (int) (hash(seed, i, 21, 0) * 2) : 1 + (int) (hash(seed, i, 22, 0) * 3);
            for (int y = 0; y <= h; y++) level.setBlock(m.setWithOffset(c, x, lie + y, z), y == 0 ? skin.accent() : skin.pillar(), QUIET);
            for (int y = 1; y <= 2; y++) level.setBlock(m.setWithOffset(c, x, lie - y, z), skin.rock(), QUIET);
            level.setBlock(m.setWithOffset(c, x, lie + h + 1, z), lit ? skin.lamp() : skin.wall(), QUIET);
            if (lit) StrayDressing.pillar(level, m.immutable(), x, z, skin);
            if (!lit && !arena) urn(level, c.offset(x - Integer.signum(x), lie + 1, z), seed, false);
        }
        if (kind == StrayLayout.Kind.STORE) store(level, c, middle, plan, room, skin, seed);
        shell(level, c, plan, room, skin, seed);
        StrayRooms.furnish(level, middle, plan, room, skin, seed);
        StrayDressing.dress(level, middle, plan, room, skin, seed);
    }

    /** The walls and the dome still standing round a platform, and the pieces that broke off them; nothing already there is built over. */
    private static void shell(ServerLevel level, BlockPos c, StrayLayout.Plan plan, int room, StraySkin skin, long seed) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (StrayShell.Bit b : StrayShell.of(plan, room, seed)) {
            if (!level.getBlockState(m.setWithOffset(c, b.x(), b.y(), b.z())).isAir()) continue;
            if (b.part() == StrayShell.Part.TIP) {
                StrayDressing.tip(level, m.immutable(), skin, hash(seed, b.x(), b.y() + 60, b.z()));
                continue;
            }
            level.setBlock(m, switch (b.part()) {
                case COURSE -> skin.accent();
                case WALL -> patch(seed + 57, b.x(), b.y(), b.z(), 3) > 0.7 ? skin.vein() : hash(seed, b.x(), b.y() + 50, b.z()) < 0.28 ? skin.worn() : skin.floor();
                case LAMP -> skin.lamp();
                case ROCK -> skin.rock();
                case RIB -> hash(seed, b.x(), b.y() + 50, b.z()) < 0.2 ? skin.worn() : skin.rib();
                default -> skin.pillar();
            }, QUIET);
            // down to the floor where it lies lower, and onto rock of its own where the edge has crumbled away
            if (b.foot()) for (int y = 0; y > -4 && level.getBlockState(m.move(Direction.DOWN)).isAir(); y--) level.setBlock(m, y == 0 ? skin.accent() : skin.rock(), QUIET);
        }
    }

    /** {@code n} columns round a middle, {@code d} off it, none straight ahead. */
    private static int[][] round(int n, double d) {
        int[][] out = new int[n][];
        for (int i = 0; i < n; i++) {
            double t = (i + 0.5) * Math.PI * 2 / n;
            out[i] = new int[] {(int) Math.round(Math.cos(t) * d), (int) Math.round(Math.sin(t) * d)};
        }
        return out;
    }

    /** How a platform's floor lies at a column. */
    static int lie(StrayLayout.Room r, StraySkin skin, int x, int z, long seed) {
        return r.kind() == StrayLayout.Kind.ARENA ? StrayGround.at(skin.lie, x, z, r.r(), StrayHallConfig.relief(), seed) : StrayLayout.lie(r.kind(), x, z);
    }

    /** A side room: what is left of a storeroom's walls stands round the far half, a cracked vault against them, urns in the corners. */
    private static void store(ServerLevel level, BlockPos c, BlockPos middle, StrayLayout.Plan plan, int room, StraySkin skin, long seed) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -4; x <= 4; x++)
            for (int z = -1; z <= 4; z++) {
                if (Math.abs(x) != 4 && z != 4) continue;
                boolean post = Math.abs(x) == 4 && (z == 4 || z == -1);
                int h = post ? 4 : 1 + (int) (patch(seed + 31, x, 0, z, 2.5) * 5) - (z < 2 && Math.abs(x) == 4 ? 1 : 0);
                for (int y = 1; y <= 2; y++) level.setBlock(m.setWithOffset(c, x, -y, z), skin.rock(), QUIET);
                for (int y = 0; y <= h; y++) level.setBlock(m.setWithOffset(c, x, y, z), post ? skin.pillar() : y == 0 ? skin.accent() : hash(seed, x, y + 40, z) < 0.3 ? skin.worn() : skin.floor(), QUIET);
                if (post) level.setBlock(m.setWithOffset(c, x, h + 1, z), z == 4 ? skin.lamp() : skin.wall(), QUIET);
            }
        // what they kept there down one side, their urns down the other
        int side = hash(seed, 1, 41, 0) < 0.5 ? -1 : 1;
        for (int z = 1; z <= 3; z++) if (z == 3 || hash(seed, z, 41, 0) < 0.5) urn(level, c.offset(-3 * side, 1, z), seed, false);
        StrayRooms.stock(level, c, side, skin);
        int[] v = plan.vault(room);
        BlockPos vault = middle.offset(v[0], v[1], v[2]);
        level.setBlock(vault, ModEnchanting.CRACKED_VAULT.get().defaultBlockState().setValue(CrackedVaultBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(vault) instanceof CrackedVaultBlockEntity be) be.setLoot(STORE_LOOT);
    }

    /** Small rocks adrift round the platforms, a few with a lamp still on them: the void has a size. */
    private static void rocks(ServerLevel level, BlockPos middle, StrayLayout.Plan plan, StraySkin skin, long seed) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        StrayLayout.Room a = plan.rooms().get(plan.lastArena());
        int length = a.z() + a.r() + 12;
        for (int i = 0; i < length / 5; i++) {
            int x = (int) ((hash(seed, i, 31, 0) - 0.5) * (StrayLayout.WIDTH * 2 - 12)), z = (int) (hash(seed, i, 32, 0) * length) - 10, y = (int) (hash(seed, i, 33, 0) * 34) - 18;
            double r = 1 + hash(seed, i, 34, 0) * 2.2;
            boolean clear = true;
            for (StrayLayout.Room o : plan.rooms()) clear &= Math.hypot(x - o.x(), z - o.z()) > o.r() + r + 4;
            if (!clear) continue;
            int k = (int) Math.ceil(r);
            for (int dx = -k; dx <= k; dx++)
                for (int dz = -k; dz <= k; dz++)
                    for (int dy = -k * 2; dy <= 0; dy++)
                        if (dx * dx + dz * dz + dy * dy * 0.45 <= r * r - 0.4 * hash(seed + i, dx, dy, dz) * r && level.getBlockState(m.setWithOffset(middle, x + dx, y + dy, z + dz)).isAir())
                            level.setBlock(m.setWithOffset(middle, x + dx, y + dy, z + dz), hash(seed + i, dx, dy + 50, dz) < 0.15 ? skin.vein() : skin.rock(), QUIET);
            if (i % 4 == 0 && level.getBlockState(m.setWithOffset(middle, x, y + 1, z)).isAir()) level.setBlock(m.setWithOffset(middle, x, y + 1, z), skin.lamp(), QUIET);
        }
    }
}
