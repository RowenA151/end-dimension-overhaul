package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.config.ReliquaryConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.life.LifeRules;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.Fang;
import java.util.ArrayDeque;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Lays out one Drowned Reliquary, whole, in memory, from its {@link ReliquaryPlan}: every chunk it reaches copies its own
 * columns out of it. What it tells: the First who stayed on a sinking island kept a niche, a patch of their sculk and a
 * light for each of them that faded. They began round their well in pale stone from the island's top, worked outward,
 * went over to the dark rock when the pale ran out, and each niche was made by fewer hands, until one was cut that
 * nobody was left to be put in. The last seven sat down in a room off the well. Pure: the site and the config.
 */
final class ReliquaryBuild {
    /** Which way a face or a stair looks, in the plan's frame. */
    private enum Way { FRONT, RIGHT, BACK, LEFT }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final CaveSites.Site site;
    final ReliquaryPlan p;
    private final boolean alive;
    private final int wide, deep, high = ReliquaryPlan.UP - ReliquaryPlan.DOWN + 1;
    private final BlockState[] blocks;
    /** The rock it stands on: gives way to anything solid that is there already. */
    private final BitSet soft;
    private final BlockState slate = b(ModGround.VOID_SLATE.get()), cobbled = b(ModGround.COBBLED_VOID_SLATE.get()), tiles = b(ModGround.VOID_SLATE_TILES.get()),
            polished = b(ModGround.POLISHED_VOID_SLATE.get()), bricks = b(ModGround.VOID_SLATE_BRICKS.get()), pale = b(Blocks.END_STONE_BRICKS),
            crackedPale = b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), mossyPale = b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), chiseled = b(ModEndStone.CHISELED_END_STONE_BRICKS.get()),
            pillar = b(Blocks.PURPUR_PILLAR), sculk = b(Blocks.SCULK), tears = b(ModFluids.VOID_TEARS_BLOCK.get()), lamp = b(ModTearPond.TEAL_FROGLIGHT.get()),
            urn = b(ModEndStone.FIRST_URN.get()), moss;
    private int sacs;

    ReliquaryBuild(CaveSites.Site site, ReliquaryPlan p, double potential) {
        this.site = site;
        this.p = p;
        alive = potential >= UnderConfig.breachAlivePotential();
        moss = LifeRules.deepLook(b(ModUnder.ABYSS_MOSS.get()), potential);
        wide = p.left() + p.right() + 1;
        deep = p.front() - ReliquaryPlan.BACK + 1;
        blocks = new BlockState[wide * deep * high];
        soft = new BitSet(blocks.length);
        sacs = alive ? 0 : ReliquaryConfig.quietSacs();
        rock();
        gallery();
        hall();
        last();
        carvers();
        door();
        breachedEnd();
    }

    // ---------------------------------------------------------------- the frame

    private static BlockState b(Block b) {
        return b.defaultBlockState();
    }

    private int index(int u, int y, int v) {
        int a = u + p.left(), c = v - ReliquaryPlan.BACK, h = y - ReliquaryPlan.DOWN;
        return a < 0 || a >= wide || c < 0 || c >= deep || h < 0 || h >= high ? -1 : (a * deep + c) * high + h;
    }

    /** What stands at (u, y, v), or null where the reliquary leaves the world alone. */
    BlockState get(int u, int y, int v) {
        int i = index(u, y, v);
        return i < 0 ? null : blocks[i];
    }

    boolean rock(int u, int y, int v) {
        int i = index(u, y, v);
        return i >= 0 && soft.get(i);
    }

    private void set(int u, int y, int v, BlockState s) {
        int i = index(u, y, v);
        if (i < 0) return;
        blocks[i] = s;
        soft.clear(i);
    }

    private boolean solid(int u, int y, int v) {
        BlockState s = get(u, y, v);
        return s != null && s.canOcclude();
    }

    private boolean open(int u, int y, int v) {
        BlockState s = get(u, y, v);
        return s == null || s.isAir();
    }

    private Direction world(Way w) {
        int d = switch (w) {
            case FRONT -> p.dir();
            case BACK -> p.dir() + 2;
            case RIGHT -> p.dir() + p.side();
            case LEFT -> p.dir() - p.side();
        };
        return new Direction[] {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}[d & 3];
    }

    private double roll(int u, int y, int v, int salt) {
        return p.roll(u, y, v, salt);
    }

    /** Smooth noise in about [-1, 1] over the plan's columns. */
    private double noise(int u, int y, int v, double scale, int layer) {
        return CaveWalls.n(site, p.wx(u, v), y, p.wz(u, v), scale, 40 + layer);
    }

    // ---------------------------------------------------------------- the stuff it is made of

    private BlockState stair(Block block, Way rises, boolean top) {
        return b(block).setValue(StairBlock.FACING, world(rises)).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return b(block).setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private BlockState candles(int n, boolean lit) {
        return b(Blocks.CYAN_CANDLE).setValue(CandleBlock.CANDLES, Math.max(1, Math.min(4, n))).setValue(CandleBlock.LIT, lit && alive);
    }

    /** Whether the work here is of the pale stone they brought down with them: all of it round the well, less and less outward, a few courses at a time. */
    private boolean pale(int u, int y, int v) {
        double a = p.age(v) + 0.16 * (roll(u >> 2, y >> 1, v >> 1, 3) - 0.5) + 0.12 * (roll(u, y, v, 4) - 0.5);
        return a < 0.42;
    }

    private BlockState wall(int u, int y, int v) {
        double r = roll(u, y, v, 5);
        if (pale(u, y, v)) return r < 0.1 ? crackedPale : r < 0.17 && y < 3 ? mossyPale : pale;
        return r < 0.12 + 0.35 * Math.max(0, p.age(v) - 0.7) / 0.3 ? cobbled : bricks;
    }

    private BlockState trim(int u, int y, int v) {
        return pale(u, y, v) ? chiseled : polished;
    }

    private BlockState floor(int u, int v) {
        double r = roll(u, 0, v, 6);
        if (p.age(v) > 0.86) return r < 0.6 ? slate : cobbled;
        return r < 0.09 ? cobbled : tiles;
    }

    private void urn(int u, int y, int v) {
        set(u, y, v, urn);
    }

    private void sac(int u, int y, int v) {
        if (sacs <= 0 || !solid(u, y, v)) return;
        sacs--;
        set(u, y, v, b(ModCaves.CRAWLER_SAC.get()));
    }

    // ---------------------------------------------------------------- the rock it sank with

    /** Whether column (u, v) lies under something they built. */
    private boolean built(int u, int v) {
        int w = v - p.hall(), r = p.r();
        if (v >= ReliquaryPlan.BACK && v < 0) return Math.abs(u) <= 3;
        if (v >= 0 && w <= 0 && Math.abs(u) <= 6) return true;
        if (Math.hypot(u, w) <= r + 3.6 || Math.abs(u) <= 4 && w > 0 && w <= r + 6) return true;
        if (Math.hypot(u - p.last(), w) <= 7.2 || u < 0 && u > p.last() && Math.abs(w) <= 3) return true;
        if (u > 0 && u <= r + 12 && Math.abs(w) <= 5) return true;
        int c = p.carvers();
        return u > 0 && u <= 13 && v >= c - 1 && v <= c + 9;
    }

    /** What is left of the island: a tilted, broken shelf round the walls and an upturned mountain under them, deepest under the well. */
    private void rock() {
        int[] edge = new int[wide * deep];
        java.util.Arrays.fill(edge, Integer.MAX_VALUE / 2);
        int grown = 5;
        // the noise's level that leaves about that share of the skin over it
        double share = ReliquaryConfig.moss(), bare = share <= 0 ? 9 : 0.3 * Math.log((1.0001 - share) / share);
        // chamfer distances (3 straight, 4 across) from the built columns outward, then from the shelf's rim inward
        for (int a = 0; a < wide; a++) for (int c = 0; c < deep; c++) if (built(a - p.left(), c + ReliquaryPlan.BACK)) edge[a * deep + c] = 0;
        spread(edge);
        boolean[] land = new boolean[edge.length];
        for (int a = 0; a < wide; a++)
            for (int c = 0; c < deep; c++) {
                int u = a - p.left(), v = c + ReliquaryPlan.BACK;
                land[a * deep + c] = edge[a * deep + c] / 3.0 <= (v < 0 ? 0 : grown - 2 + 2.4 * noise(u, 0, v, 7, 1)) && a > 0 && c > 0 && a < wide - 1 && c < deep - 1;
            }
        int[] in = new int[edge.length];
        java.util.Arrays.fill(in, Integer.MAX_VALUE / 2);
        for (int i = 0; i < in.length; i++) if (!land[i]) in[i] = 0;
        // the frame's own edge by the catch pool is no rim: the landing slab goes on there
        spread(in);
        for (int a = 0; a < wide; a++)
            for (int c = 0; c < deep; c++) {
                int i = a * deep + c, u = a - p.left(), v = c + ReliquaryPlan.BACK;
                if (!land[i]) continue;
                double e = Math.min(14, in[i] / 3.0), n = noise(u, 0, v, 5, 2);
                int top = p.sink() - (v < 2 ? 0 : (int) Math.round(Math.max(0, 2.6 - e) * 0.9 + Math.max(0, n) * 1.2));
                double keel = 1.5 + e * 1.05 + 2.5 * noise(u, 0, v, 9, 3);
                if (roll(u, 0, v, 7) < 0.05) keel += 2 + 4 * roll(u, 0, v, 8); // drip spikes
                if (v < 0) keel = 2 + (v + 9) * 0.3;
                int bottom = Math.max(ReliquaryPlan.DOWN, Math.max(-52 - p.floor(), (int) Math.round(-keel)));
                for (int y = bottom; y <= top; y++) {
                    int k = index(u, y, v);
                    boolean skin = y == top || y == bottom;
                    boolean mossy = skin && noise(u, y == top ? 0 : 50, v, 6, 4) > bare;
                    blocks[k] = mossy ? moss : y == top && n > 0.35 ? cobbled : slate;
                    soft.set(k);
                }
            }
    }

    private void spread(int[] d) {
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < wide * deep; i++) {
                int k = pass == 0 ? i : wide * deep - 1 - i, a = k / deep, c = k % deep, s = pass == 0 ? -1 : 1, best = d[k];
                if (a + s >= 0 && a + s < wide) {
                    best = Math.min(best, d[k + s * deep] + 3);
                    if (c > 0) best = Math.min(best, d[k + s * deep - 1] + 4);
                    if (c < deep - 1) best = Math.min(best, d[k + s * deep + 1] + 4);
                }
                if (c + s >= 0 && c + s < deep) best = Math.min(best, d[k + s] + 3);
                d[k] = best;
            }
    }

    // ---------------------------------------------------------------- the gallery of niches

    /** The long hall: a bay every four blocks, two rows of niches a side, a corbelled roof under a ridge. */
    private void gallery() {
        int end = p.hall();
        for (int v = 0; v < end; v++) {
            if (Math.hypot(4, v - end) <= p.r() + 1.6) continue; // the well hall's wall takes over
            boolean pier = v % ReliquaryPlan.BAY == 0;
            for (int u = -5; u <= 5; u++) {
                int a = Math.abs(u);
                Way in = u < 0 ? Way.RIGHT : Way.LEFT, out = u < 0 ? Way.LEFT : Way.RIGHT;
                set(u, -1, v, slate);
                set(u, 0, v, a <= 3 ? floor(u, v) : wall(u, 0, v));
                for (int y = 1; y <= 9; y++) {
                    BlockState s;
                    if (a >= 4) s = y <= 7 ? wall(u, y, v) : y == 8 && a == 4 ? wall(u, y, v) : y == 8 ? stair(ModGround.VOID_SLATE_TILE_STAIRS.get(), in, false) : AIR;
                    else if (y <= 5) s = pier && a == 3 ? pilaster(u, y, v) : AIR;
                    else if (y == 6) s = a == 3 ? stair(pale(u, y, v) ? Blocks.END_STONE_BRICK_STAIRS : ModGround.VOID_SLATE_BRICK_STAIRS.get(), out, true) : AIR;
                    else if (y == 7) s = a == 3 ? wall(u, y, v) : a == 2 && pier ? trim(u, y, v) : AIR;
                    else if (y == 8) s = wall(u, y, v);
                    else s = a == 3 ? stair(ModGround.VOID_SLATE_TILE_STAIRS.get(), in, false) : bricks;
                    set(u, y, v, s);
                }
                if (a <= 2) set(u, 10, v, a == 2 ? stair(ModGround.VOID_SLATE_TILE_STAIRS.get(), in, false) : bricks);
                if (a <= 1) set(u, 11, v, a == 1 ? stair(ModGround.VOID_SLATE_TILE_STAIRS.get(), in, false) : slab(ModGround.VOID_SLATE_TILE_SLAB.get(), false));
            }
            // the outer skin behind the niches, under a sloped course, and a buttress at every pier
            for (int s = -1; s <= 1; s += 2) {
                BlockState slope = stair(pale(6 * s, 6, v) ? Blocks.END_STONE_BRICK_STAIRS : ModGround.VOID_SLATE_BRICK_STAIRS.get(), s < 0 ? Way.RIGHT : Way.LEFT, false);
                for (int y = -1; y <= 6; y++) set(6 * s, y, v, y == 6 ? slope : wall(6 * s, y, v));
                if (pier) for (int y = -1; y <= 5; y++) set(7 * s, y, v, y == 5 ? slope : wall(7 * s, y, v));
            }
        }
        for (int s = -1; s <= 1; s += 2)
            for (int v = 1; v < p.bays() * ReliquaryPlan.BAY; v++) {
                if (v % 2 == 0) continue;
                for (int y : new int[] {2, 4}) niche(4 * s, y, v, s < 0 ? Way.LEFT : Way.RIGHT);
            }
        // the runner of worn stone their feet left down the middle, older and deeper toward the well
        for (int v = 3; v < end - p.r(); v++) for (int u = -1; u <= 1; u++) if (roll(u, 0, v, 9) < (u == 0 ? 0.85 : 0.35)) set(u, 0, v, p.age(v) < 0.5 ? polished : p.age(v) < 0.86 ? tiles : slate);
        roofFall();
        sac(3, 7, p.bays() * 2 + 1);
        sac(-3, 7, p.bays() * 3 - 1);
    }

    private BlockState pilaster(int u, int y, int v) {
        if (!pale(u, 2, v)) return y == 1 || y == 5 ? polished : bricks;
        return y == 1 || y == 5 ? chiseled : pillar;
    }

    /**
     * One niche, cut into the wall at (u, y, v) and lying {@code behind} it, as new as its place: the oldest have a carved
     * sill, sculk where one of them lay down and a cluster of candles; then a candle or two; then an urn someone meant to
     * come back to; the newest are cut and empty; and the last are only marked out.
     */
    private void niche(int u, int y, int v, Way behind) {
        int du = behind == Way.LEFT ? -1 : 1;
        double a = p.age(v) + 0.08 * (roll(u, y, v, 10) - 0.5), r = roll(u, y, v, 11);
        if (a > 0.93) { // marked out, never cut
            set(u, y, v, polished);
            return;
        }
        boolean kept = a < 0.68;
        set(u, y, v, AIR);
        set(u, y - 1, v, a > 0.8 ? cobbled : trim(u, y - 1, v));
        set(u + du, y, v, kept ? sculk : a > 0.8 ? slate : wall(u + du, y, v));
        if (a < 0.4) set(u, y, v, candles(3 + (int) (r * 2), roll(u, y, v, 12) < ReliquaryConfig.lit()));
        else if (kept) set(u, y, v, r < 0.12 ? AIR : candles(1 + (int) (r * 2), roll(u, y, v, 12) < ReliquaryConfig.lit() * 0.55));
        else if (r < 0.2) urn(u, y, v);
        // what faded there has begun to creep out over the wall
        if (kept && a > 0.2 && y == 2 && r > 0.7) {
            set(u, 1, v, sculk);
            if (roll(u, 0, v, 13) < 0.6) set(u - du, 0, v, sculk);
        }
        if (!kept && y == 2 && roll(u, y, v, 14) < ReliquaryConfig.carriedStones()) set(u - du, 1, v, b(Blocks.END_STONE));
    }

    /** One bay's roof lying on its floor along one side, with the way past it open, and moss where the damp comes in. */
    private void roofFall() {
        if (roll(0, 0, 0, 15) >= ReliquaryConfig.roofFall()) return;
        int mid = p.fallenBay() * ReliquaryPlan.BAY + 2, s = roll(0, 0, 0, 16) < 0.5 ? -1 : 1;
        for (int v = mid - 3; v <= mid + 3; v++)
            for (int u = -5; u <= 5; u++) {
                double d = Math.hypot(u - 1.2 * s, (v - mid) * 1.1) + 0.9 * noise(u, 0, v, 3, 5);
                if (d < 3.2) for (int y = 6; y <= 11; y++) if (get(u, y, v) != null) set(u, y, v, AIR);
                if (u * s < 1 || u * s > 3) continue;
                int h = (int) Math.round(3.1 - Math.hypot((u - 3 * s) * 0.9, v - mid) + 0.6 * roll(u, 0, v, 17));
                for (int y = 1; y <= Math.min(3, h); y++) set(u, y, v, roll(u, y, v, 18) < 0.4 ? cobbled : roll(u, y, v, 18) < 0.7 ? wall(u, y, v) : bricks);
                if (h <= 0 && get(u, 1, v).isAir()) set(u, 0, v, moss);
                else if (h > 0 && h <= 3 && roll(u, 0, v, 19) < 0.4) set(u, h, v, moss);
            }
    }

    /** The end the breach broke open: no roof, walls torn down to the ground, a fang from the Throat standing in the floor, rubble to walk down. */
    private void breachedEnd() {
        for (int v = -2; v <= 9; v++)
            for (int u = -7; u <= 7; u++) {
                int a = Math.abs(u);
                double torn = p.sink() + 0.4 + 0.72 * v + 1.5 * noise(u, 0, v, 3.5, 6) + 0.6 * roll(u, 0, v, 20);
                for (int y = p.sink() + 1; y <= 11; y++) {
                    BlockState s = get(u, y, v);
                    if (s == null || rock(u, y, v)) continue;
                    if (y > torn) set(u, y, v, AIR);
                }
                if (a > 3) continue;
                int g = p.gallery(v);
                for (int y = 0; y <= g; y++) set(u, y, v, y == g ? roll(u, y, v, 21) < 0.45 ? cobbled : slate : slate);
                for (int y = g + 1; y <= p.sink() + 1; y++) if (!open(u, y, v) && (a < 3 || v < 2)) set(u, y, v, AIR);
                // loose stone along the walls
                if (a >= 2 && v >= 0 && roll(u, 0, v, 22) < 0.35) set(u, g + 1, v, roll(u, 1, v, 22) < 0.5 ? cobbled : slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
            }
        // and one that fell clear through
        int s = roll(0, 0, 0, 23) < 0.5 ? -1 : 1;
        Fang f = new Fang(2.6 * s + 0.5, 6.5, 10, 1.9, 0.72, -2.2 * s, 1.5);
        for (int u = -5; u <= 5; u++)
            for (int v = 3; v <= 11; v++)
                for (int k = 0; k < f.height(); k++) if (f.in(u, k, v) && u * s > (k < 3 ? 0 : -3)) set(u, k, v, k == f.height() - 1 ? moss : slate);
    }

    // ---------------------------------------------------------------- the well hall

    /** The round hall they began with: the well in its middle (the core stands where its heart was), eight ribs over it and what is left of the dome. */
    private void hall() {
        int c = p.hall(), r = p.r(), ext = r + 4;
        for (int u = -ext; u <= ext; u++)
            for (int w = -ext; w <= ext; w++) {
                double d = Math.hypot(u, w);
                int v = c + w;
                if (d <= r + 0.5) {
                    int f = p.hallFloor(u, w);
                    boolean wet = f == Integer.MIN_VALUE;
                    if (wet) f = 0;
                    for (int y = -3; y < f; y++) set(u, y, v, slate);
                    boolean lane = Math.abs(u) <= 1 || Math.abs(w) <= 1;
                    // laid in pale stone, and mended with the dark in patches, a course of the seats at a time
                    double worn = roll(u, 0, v, 24), dark = noise(u, f > 0 ? 6 * f : 0, v, 4.5, 14);
                    set(u, f, v, wet ? tears : d < 3.4 ? chiseled : lane ? worn < 0.2 ? tiles : polished : dark > 0.3 ? worn < 0.2 ? cobbled : tiles : dark < -0.45 && worn < 0.6 ? mossyPale : worn < 0.12 ? crackedPale : pale);
                    if (f == -2 && p.ground() == ReliquaryPlan.Ground.SUNK && Math.abs(w) > 1 && noise(u, 0, v, 3, 7) > 0.15) set(u, f, v, tears);
                    for (int y = f + 1; y <= 7; y++) set(u, y, v, AIR);
                } else if (d <= r + 3.6) {
                    boolean inner = d <= r + 1.6;
                    for (int y = -3; y <= (d <= r + 2.7 ? 7 : 5); y++) set(u, y, v, y < 0 ? slate : y == 6 && inner ? trim(u, y, v) : y == 7 && !inner ? AIR : wall(u, y, v));
                }
            }
        dome();
        well();
        // where the first of them were put: a tall niche between each pair of ribs that has no door
        for (int su = -1; su <= 1; su += 2) for (int sw = -1; sw <= 1; sw += 2) elder(su, sw);
        ring();
        doorway(0, -1);
        doorway(1, 0);
        doorway(-1, 0);
        apse();
    }

    private void dome() {
        int c = p.hall(), r = p.r(), top = 16;
        double left = ReliquaryConfig.domeLeft();
        // the room under it, whatever rock hangs there
        for (int u = -r - 2; u <= r + 2; u++)
            for (int w = -r - 2; w <= r + 2; w++)
                for (int y = 8; y < top; y++) {
                    double q = (y - 7) / (double) (top - 6);
                    if (Math.hypot(u, w) <= (r + 1.3) * Math.sqrt(1 - q * q) + 0.75) set(u, y, c + w, AIR);
                }
        // the shell, thinner and more broken the higher
        for (int u = -r - 2; u <= r + 2; u++)
            for (int w = -r - 2; w <= r + 2; w++)
                for (int y = 8; y < top; y++) {
                    double q = (y - 7) / (double) (top - 6), at = (r + 1.3) * Math.sqrt(1 - q * q), d = Math.hypot(u, w);
                    if (Math.abs(d - at) > 0.75 || noise(u, y, c + w, 5, 8) * 0.5 + 0.5 > left * (1.35 - 0.95 * q)) continue;
                    set(u, y, c + w, roll(u, y, c + w, 25) < 0.15 ? crackedPale : pale);
                }
        int whole = (int) (roll(0, 0, 0, 26) * 8);
        for (int i = 0; i < 8; i++) {
            double t = (i + 0.5) * Math.PI / 4;
            boolean stands = Math.floorMod(i - whole, 8) % 3 == 0;
            double until = stands ? 1 : 0.35 + 0.35 * roll(i, 0, 0, 27);
            for (double q = 0; q <= until; q += 0.02) {
                double y = 7 + q * (top - 7), at = (r + 1.2) * Math.sqrt(1 - q * q * 0.94);
                rib(t, at, (int) Math.round(y), y);
            }
            for (int y = p.ground() == ReliquaryPlan.Ground.SUNK ? -1 : 0; y <= 7; y++) rib(t, r + 0.6, y, y);
        }
        // the ring they all leaned on, a beam across it and the lamp over the well
        for (int u = -5; u <= 5; u++)
            for (int w = -5; w <= 5; w++) {
                double d = Math.hypot(u, w);
                if (d > 1.9 && d < 3.7) set(u, top, c + w, chiseled);
            }
        dropLoose(top);
        for (int u = -2; u <= 2; u++) set(u, top, c, pillar.setValue(RotatedPillarBlock.AXIS, world(Way.RIGHT).getAxis()));
        for (int y = top - 1; y > top - 5; y--) set(0, y, c, b(Blocks.CHAIN).setValue(ChainBlock.AXIS, Direction.Axis.Y));
        set(0, top - 5, c, alive ? lamp : tiles);
        set(0, top - 6, c, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true));
    }

    /** Takes out the pieces of the shell that no longer hold on to the wall, a rib or the ring. */
    private void dropLoose(int top) {
        int c = p.hall(), n = p.r() + 2, side = 2 * n + 1;
        BitSet held = new BitSet(side * side * (top + 1));
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int u = -n; u <= n; u++) for (int w = -n; w <= n; w++) for (int y = 7; y <= top; y++) if (solid(u, y, c + w) && (y == 7 || !shell(u, y, c + w))) {
            held.set(((u + n) * side + w + n) * (top + 1) + y);
            open.add(new int[] {u, y, w});
        }
        while (!open.isEmpty()) {
            int[] at = open.poll();
            for (Direction d : Direction.values()) {
                int u = at[0] + d.getStepX(), y = at[1] + d.getStepY(), w = at[2] + d.getStepZ();
                if (Math.abs(u) > n || Math.abs(w) > n || y < 7 || y > top || !solid(u, y, c + w)) continue;
                int i = ((u + n) * side + w + n) * (top + 1) + y;
                if (held.get(i)) continue;
                held.set(i);
                open.add(new int[] {u, y, w});
            }
        }
        for (int u = -n; u <= n; u++) for (int w = -n; w <= n; w++) for (int y = 8; y <= top; y++)
            if (shell(u, y, c + w) && !held.get(((u + n) * side + w + n) * (top + 1) + y)) set(u, y, c + w, AIR);
    }

    private boolean shell(int u, int y, int v) {
        BlockState s = get(u, y, v);
        return s == pale || s == crackedPale;
    }

    private void rib(double t, double at, int y, double exact) {
        double u = Math.cos(t) * at, w = Math.sin(t) * at;
        for (int i = (int) Math.floor(u - 1); i <= u + 1; i++)
            for (int j = (int) Math.floor(w - 1); j <= w + 1; j++)
                if (Math.hypot(i - u, j - w) < 0.85) set(i, y, p.hall() + j, exact > 5.5 && exact < 6.6 ? chiseled : pillar);
    }

    /** The well: its rim, its last tears, and the core where the heart was. Offerings still stand on the rim. */
    private void well() {
        int c = p.hall();
        for (int u = -3; u <= 3; u++)
            for (int w = -3; w <= 3; w++) {
                double d = Math.hypot(u, w);
                if (d < 0.5) {
                    set(u, 0, c + w, alive ? lamp : polished);
                    set(u, 1, c + w, b(ModDungeons.TRIAL_CORE.get()));
                } else if (d < 1.6) {
                    set(u, -1, c + w, alive && u != 0 && w != 0 ? lamp : slate);
                    set(u, 0, c + w, tears);
                } else if (d < 2.4 && u != 0 && w != 0) set(u, 1, c + w, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false)); // a gap in the rim toward each way
            }
    }

    /** One of the four oldest, standing in a niche of their own: sculk to a First's height, lights at its foot. */
    private void elder(int su, int sw) {
        int c = p.hall();
        double at = (p.r() + 1.2) * Math.sqrt(0.5);
        int m = (int) Math.round(at);
        for (int k = -1; k <= 1; k++) { // across the diagonal
            int u = su * (m + k), w = sw * (m - k), floor = p.ground() == ReliquaryPlan.Ground.SUNK ? -2 : 0;
            for (int y = floor; y <= 5; y++) {
                boolean mid = k == 0;
                set(u, y, c + w, y <= 2 ? chiseled : mid && y <= 5 ? sculk : y == 3 ? candles(3 + (int) (2 * roll(u, y, w, 28)), roll(u, y, w, 29) < ReliquaryConfig.lit()) : AIR);
                set(u + su, y, c + w, y <= 2 ? pale : sculk);
                set(u, y, c + w + sw, y <= 2 ? pale : sculk);
            }
            set(u, 6, c + w, chiseled);
        }
    }

    /** A row of small niches round the wall, over head height, at every other block. */
    private void ring() {
        int c = p.hall(), r = p.r();
        for (int u = -r - 2; u <= r + 2; u++)
            for (int w = -r - 2; w <= r + 2; w++) {
                double d = Math.hypot(u, w);
                if (d <= r + 0.5 || d > r + 1.6 || (u + w & 1) != 0 || Math.abs(u) <= 2 || Math.abs(w) <= 2 || !solid(u, 4, c + w) || get(u, 4, c + w).is(Blocks.SCULK) || get(u, 4, c + w).is(Blocks.PURPUR_PILLAR)) continue;
                boolean seen = false;
                for (int[] q : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) seen |= Math.hypot(u + q[0], w + q[1]) <= r + 0.5;
                if (!seen) continue;
                set(u, 4, c + w, candles(1 + (int) (4 * roll(u, 4, w, 30)), roll(u, 4, w, 31) < ReliquaryConfig.lit() * 0.8));
                for (int[] q : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (Math.hypot(u + q[0], w + q[1]) > d && solid(u + q[0], 4, c + w + q[1])) set(u + q[0], 4, c + w + q[1], sculk);
            }
    }

    /** An arch through the hall's wall, three wide and five high, toward ({@code du}, {@code dw}); the gallery's is as wide as the gallery. */
    private void doorway(int du, int dw) {
        int c = p.hall(), r = p.r();
        for (int out = r - 1; out <= r + 4; out++)
            for (int k = -3; k <= 3; k++) {
                int u = du * out + (du == 0 ? k : 0), w = dw * out + (dw == 0 ? k : 0), a = Math.abs(k);
                if (Math.hypot(u, w) <= r + 0.5) continue;
                int half = du == 0 ? 2 : 1, f = du < 0 ? p.lastFloor(u) : 0;
                if (a > half + 1) continue;
                if (a == half + 1) {
                    for (int y = Math.min(0, f); y <= 6; y++) if (solid(u, y, c + w) || out <= r + 2) set(u, y, c + w, y == 6 || y <= 1 ? chiseled : pillar);
                    continue;
                }
                set(u, f - 1, c + w, slate);
                set(u, f, c + w, polished);
                for (int y = f + 1; y <= 5; y++) set(u, y, c + w, AIR);
                if (out <= r + 2) set(u, 6, c + w, chiseled);
                if (out <= r + 2 && a == half) set(u, 5, c + w, stair(Blocks.END_STONE_BRICK_STAIRS, du == 0 ? k < 0 ? Way.LEFT : Way.RIGHT : k < 0 ? Way.BACK : Way.FRONT, true));
            }
    }

    /** Across the well from the gallery: the first niche of all, where the vault is. */
    private void apse() {
        int c = p.hall(), r = p.r();
        for (int w = r - 1; w <= r + 5; w++)
            for (int u = -4; u <= 4; u++) {
                int a = Math.abs(u), v = c + w;
                if (Math.hypot(u, w) <= r + 0.5) continue;
                if (w <= r + 4 && a <= 2) {
                    set(u, -1, v, slate);
                    set(u, 0, v, pale);
                    set(u, 1, v, w == r + 1 ? stair(Blocks.END_STONE_BRICK_STAIRS, Way.FRONT, false) : w > r + 1 ? chiseled : AIR);
                    for (int y = 2; y <= 5; y++) set(u, y, v, AIR);
                    set(u, 6, v, a == 2 ? chiseled : pale);
                } else for (int y = -1; y <= 7; y++) {
                    if (w <= r + 1 && a > 3) continue;
                    set(u, y, v, a == 3 && w <= r + 1 ? pillar : y == 7 ? a == 4 || w == r + 5 ? AIR : bricks : w == r + 5 && a <= 1 && y >= 2 && y <= 5 ? sculk : wall(u, y, v));
                }
            }
        set(0, 2, c + r + 3, b(ModDungeons.TRIAL_VAULT.get()).setValue(TrialVaultBlock.FACING, world(Way.BACK)));
        set(0, 4, c + r + 5, alive ? lamp : tiles);
        for (int s = -1; s <= 1; s += 2) {
            urn(2 * s, 2, c + r + 2);
            set(2 * s, 2, c + r + 4, candles(4, true));
            set(s, 2, c + r + 4, candles(2, true));
        }
    }

    // ---------------------------------------------------------------- the last of them

    /**
     * A round room cut out of the bare rock, since by then nobody built. Seven of them sat down in a ring in it: seven low
     * seats, and on six of them sculk as high as one of the First sitting. Nobody was left to carry these to a niche. The
     * seventh seat is empty.
     */
    private void last() {
        int c = p.hall(), m = p.last(), r = p.r();
        for (int u = m - 8; u <= -r - 1; u++)
            for (int w = -8; w <= 8; w++) {
                int v = c + w, f = p.lastFloor(u);
                double d = Math.hypot(u - m, w) + 0.7 * noise(u, 0, v, 3, 9);
                boolean way = Math.abs(w) <= 1 && u > m, room = d < 5.6;
                if (Math.hypot(u, w) <= r + 3.6) continue;
                if (!way && d > 7.4 && !(u > m && Math.abs(w) <= 3)) continue;
                double mound = (u > m ? Math.max(3.6, 6.4 - 0.05 * d * d) : 6.4 - 0.05 * d * d) + 1.1 * noise(u, 0, v, 3.5, 15) - 0.7 * Math.max(0, d - 5.6) * (Math.abs(w) <= 1 ? 0 : 1);
                double roof = room ? f + 5.4 - 0.09 * d * d + 0.6 * noise(u, 9, v, 3, 10) : f + 4;
                for (int y = -4; y <= 8; y++) {
                    boolean in = (room || way) && y > f && y <= roof;
                    if (in) set(u, y, v, AIR);
                    else if (y <= p.sink() || y <= Math.max(mound, room || way ? roof + 1 : 0)) set(u, y, v, y > mound - 1 && noise(u, 60, v, 5, 4) > 0.25 ? moss : y == f && room ? noise(u, 0, v, 4, 11) > -0.35 ? sculk : slate : roll(u, y, v, 32) < 0.2 ? cobbled : slate);
                }
            }
        int empty = (int) (roll(0, 0, 0, 33) * 7);
        for (int k = 0; k < 7; k++) {
            double t = Math.PI * 2 * (k + 0.5) / 7; // the way in lies at bearing 0: between two seats
            int u = m + (int) Math.round(Math.cos(t) * 3.4), v = c + (int) Math.round(Math.sin(t) * 3.4);
            set(u, -2, v, slate);
            set(u, -1, v, k == empty ? slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false) : polished);
            if (k == empty) continue;
            set(u, 0, v, sculk);
            if (roll(k, 0, 0, 34) < 0.6) set(u, 1, v, veil(Direction.DOWN));
        }
        set(m, -2, c, b(Blocks.SCULK_CATALYST));
        urn(m, -1, c);
        urn(m + 1, -1, c + 1);
        set(m - 1, -1, c, candles(3, false));
        set(m, -1, c - 1, candles(2, false));
        set(m - 1, -1, c + 1, candles(1, false));
        // the vault is what they had with them
        int back = m - 5;
        set(back, -2, c, polished);
        set(back, -1, c, b(ModEnchanting.CRACKED_VAULT.get()).setValue(CrackedVaultBlock.FACING, world(Way.RIGHT)));
        for (int y = 0; y <= 1; y++) set(back, y, c, AIR);
        for (int u = back; u < m - 3; u++) set(u, -2, c, polished);
        for (int y = -1; y <= 1; y++) set(back - 1, y, c, y == 1 ? alive ? lamp : tiles : sculk);
        set(m + 2, -1, c + 4, b(Blocks.SCULK_SENSOR));
        set(m + 2, -2, c + 4, sculk);
        set(m - 2, -1, c - 4, b(Blocks.SCULK_SHRIEKER).setValue(SculkShriekerBlock.CAN_SUMMON, false));
        set(m - 2, -2, c - 4, sculk);
    }

    private static BlockState veil(Direction on) {
        return b(Blocks.SCULK_VEIN).setValue(MultifaceBlock.getFaceProperty(on), true);
    }

    // ---------------------------------------------------------------- the carvers' room

    /** Where the niches were cut: the last of the pale stone in a stack, sills ready and never set, one block half carved, and the things of those who worked here. */
    private void carvers() {
        int c = p.carvers(), mid = c + 4;
        for (int u = 5; u <= 13; u++)
            for (int v = c - 1; v <= c + 9; v++) {
                boolean in = u >= 7 && u <= 12 && v >= c && v <= c + 8;
                for (int y = -1; y <= 6; y++) {
                    if (u <= 5 && y > -1) continue; // the gallery's own wall
                    if (in && y >= 1 && y <= 4) set(u, y, v, AIR);
                    else set(u, y, v, y == -1 ? slate : y == 0 && in ? roll(u, 0, v, 35) < 0.3 ? cobbled : tiles : y == 6 ? in ? slab(ModGround.VOID_SLATE_TILE_SLAB.get(), false) : AIR : wall(u, y, v));
                }
            }
        for (int u = 3; u <= 6; u++)
            for (int v = mid - 2; v <= mid + 2; v++) {
                int a = Math.abs(v - mid);
                if (u == 3 && a < 2) for (int y = 1; y <= 3; y++) set(u, y, v, AIR);
                if (u == 3) continue;
                for (int y = 0; y <= 4; y++) set(u, y, v, a == 2 || y == 4 ? polished : y == 0 ? tiles : AIR);
            }
        // the bench along the far wall, a niche front half cut on it
        for (int v = c + 1; v <= c + 5; v++) set(12, 1, v, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), true));
        set(12, 2, c + 3, chiseled);
        set(12, 2, c + 5, candles(2, true));
        set(12, 2, c + 1, candles(1, false));
        // the last pale stone, and sills stacked for niches nobody cut
        for (int[] q : new int[][] {{7, 1, 0}, {8, 1, 0}, {7, 1, 1}, {7, 2, 0}}) set(q[0], q[1], c + q[2], q[1] == 2 ? crackedPale : pale);
        for (int k = 0; k < 3; k++) set(9 + k, 1, c, k == 1 ? polished : slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        // the rough block they were working on, and the chips round it
        set(9, 1, mid, slate);
        set(9, 2, mid, polished);
        for (int u = 8; u <= 11; u++) for (int v = mid - 2; v <= mid + 2; v++) if (open(u, 1, v) && !open(u, 0, v) && roll(u, 1, v, 36) < 0.28) set(u, 1, v, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
        // shelves with the lights and urns meant for the niches
        for (int u = 7; u <= 11; u++) {
            set(u, 2, c + 9, AIR);
            set(u, 1, c + 9, polished);
            set(u, 3, c + 9, polished);
            double k = roll(u, 2, c, 37);
            if (u == 9) set(u, 2, c + 9, b(ModEnchanting.CRACKED_VAULT.get()).setValue(CrackedVaultBlock.FACING, world(Way.BACK)));
            else if (k < 0.5) urn(u, 2, c + 9);
            else set(u, 2, c + 9, candles(1 + (int) (k * 4), false));
        }
        for (int u = 7; u <= 11; u++) for (int y = 1; y <= 3; y++) set(u, y, c + 10, wall(u, y, c + 10));
        set(13, 3, c + 6, alive ? lamp : tiles);
        sac(10, 5, c + 2);
        sac(8, 5, c + 7);
    }

    // ---------------------------------------------------------------- the old front door

    /** The door they came in by, from the top of their island: a court with its pylons, and a stair that climbs out over the void to nowhere. */
    private void door() {
        int c = p.hall(), r = p.r(), from = r + 5, to = r + 11;
        for (int u = r + 3; u <= to + 1; u++)
            for (int w = -5; w <= 5; w++) {
                if (Math.hypot(u, w) <= r + 3.6 || u < from && Math.abs(w) > 1) continue;
                int v = c + w;
                boolean in = Math.abs(w) <= 3 && u >= from || Math.abs(w) <= 1;
                if (!in && Math.abs(w) == 5) continue;
                if (in) {
                    set(u, -1, v, slate);
                    set(u, 0, v, roll(u, 0, v, 38) < 0.25 ? cobbled : Math.abs(w) <= 1 ? polished : tiles);
                    for (int y = 1; y <= 9; y++) set(u, y, v, AIR);
                } else {
                    int h = 5 + (int) Math.round(1.8 * noise(u, 0, v, 3, 12));
                    for (int y = -1; y <= h; y++) set(u, y, v, wall(u, y, v));
                }
            }
        // the stair: five wide, a broken arch under it, its outer end torn off
        for (int u = r + 7; u <= r + 20; u++)
            for (int w = -2; w <= 2; w++) {
                int h = u - r - 7;
                if (h > 9 + noise(u, 0, c + w, 2.5, 13) * 2.6) continue;
                int under = Math.max(1, u <= to + 1 ? 1 : h - 1 + (Math.abs(w) == 2 ? 0 : -1) - (u - to <= 3 ? 3 - (u - to) : 0));
                for (int y = under; y <= h; y++) set(u, y, c + w, wall(u, y, c + w));
                set(u, h + 1, c + w, Math.abs(w) == 2 ? h % 3 == 0 ? pillar : chiseled : stair(Blocks.END_STONE_BRICK_STAIRS, Way.RIGHT, false));
                for (int y = h + 2; y <= h + 6; y++) set(u, y, c + w, AIR);
            }
        // the pylons, taller than anything here but the ribs, a light on the one that is whole
        int broken = roll(0, 0, 0, 39) < 0.5 ? -1 : 1;
        for (int s = -1; s <= 1; s += 2) {
            int h = s == broken ? 6 : 12;
            for (int u = to; u <= to + 1; u++) for (int w = 3; w <= 4; w++) for (int y = -1; y <= h - (s == broken ? (int) (3 * roll(u, 0, w, 40)) : 0); y++) set(u, y, c + w * s, y % 5 == 4 ? chiseled : pillar);
            if (s != broken) for (int u = to; u <= to + 1; u++) for (int w = 3; w <= 4; w++) set(u, h + 1, c + w * s, u == to && w == 3 ? alive ? lamp : tiles : slab(Blocks.END_STONE_BRICK_SLAB, false));
        }
        // a basin where whoever came down washed their hands of the island's dust
        set(from + 1, 0, c - 3, tears);
        set(from + 1, 0, c - 2, tears);
        urn(from, 1, c + 3);
        urn(from + 1, 1, c + 3);
        sac(from, 3, c + 4);
    }
}
