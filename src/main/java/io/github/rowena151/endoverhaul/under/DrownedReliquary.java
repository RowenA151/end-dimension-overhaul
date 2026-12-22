package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlock;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Drowned Reliquary (plan Dec 21: "the Drowned Reliquary sits at the breach's landing, so the breach is its front
 * door"): the deep layer's dungeon, a sunken First reliquary. A round hall of radius {@code deepBreach.reliquary.radius}
 * sunk {@code sink} blocks into the landing slab's rim on the side away from the Throat's phase, its ruined wall standing
 * up to {@code wallHeight} over the slab, its door facing the catch pool with steps down; inside, a ring channel of Void
 * Tears bridged four times, puddles and Abyss Moss on a tiled floor, a ring of pillars (lamps on their tops when the
 * dragons above live, Crawler Sacs when they are gone), a dais in the middle holding a Trial Core and a Trial Vault
 * across from the door, facing it. The core's run takes its theme from the biome under it (the deep layer's, or the
 * breach's slab): {@code dungeon_themes/drowned_reliquary}. A lens of Void Slate under the hall carries it.
 *
 * <p>All of it is pure from the site ({@link #centre}, hashes of each column) and each chunk writes only its own
 * columns, so it is safe on any world-gen thread and never reads a neighbour.
 */
public final class DrownedReliquary {
    private DrownedReliquary() {}

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** A fresh roll in [0, 1) from column hash {@code h} and a salt (each salt an independent draw). */
    private static double roll(long h, int salt) {
        return frac(mix(h + salt * 0x9E3779B97F4A7C15L));
    }

    private static double frac(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    /** The hall's door bearing: from its middle toward the slab's (and the catch pool). */
    static double doorBearing(CaveSites.Site s) {
        return s.ph();
    }

    /** The hall's middle {x, z} and its floor y: past the slab's middle opposite the door's bearing, sunk into the rim. */
    public static int[] centre(CaveSites.Site s) {
        double[] c = CaveSites.slabCentre(s);
        double t = doorBearing(s) + Math.PI, d = CaveSites.slabRadius(s) + UnderConfig.reliquaryRadius() - 4;
        return new int[] {(int) Math.floor(c[0] + Math.cos(t) * d), (int) Math.floor(c[1] + Math.sin(t) * d), CaveSites.slabTop(s) - UnderConfig.reliquarySink()};
    }

    /** The Trial Core's place: the dais, just over the floor in the hall's middle. */
    public static BlockPos core(CaveSites.Site s) {
        int[] c = centre(s);
        return new BlockPos(c[0], c[2] + 1, c[1]);
    }

    /** The Trial Vault's place: across the dais from the door. */
    public static BlockPos vault(CaveSites.Site s) {
        int[] c = centre(s);
        double t = doorBearing(s) + Math.PI;
        return new BlockPos(c[0] + (int) Math.round(Math.cos(t) * 4), c[2] + 1, c[1] + (int) Math.round(Math.sin(t) * 4));
    }

    /** How far past the hall's middle its pieces reach (wall and lens). */
    public static int extent() {
        return UnderConfig.reliquaryRadius() + 3;
    }

    private static double angleOff(double a, double b) {
        return Math.abs(Math.atan2(Math.sin(a - b), Math.cos(a - b)));
    }

    /** Builds this chunk's share (x0, z0 its corner); {@code alive}: lit, else dark with Crawler Sacs. Returns whether it wrote anything. */
    public static boolean build(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive) {
        if (!UnderConfig.reliquaryEnabled()) return false;
        int[] c = centre(s);
        int R = UnderConfig.reliquaryRadius(), ext = extent();
        if (x0 + 16 <= c[0] - ext || x0 > c[0] + ext || z0 + 16 <= c[1] - ext || z0 > c[1] + ext) return false;
        int F = c[2], top = CaveSites.slabTop(s), sink = top - F, wall = UnderConfig.reliquaryWallHeight(), channel = UnderConfig.reliquaryChannelRadius();
        double door = doorBearing(s), moss = UnderConfig.reliquaryMossShare(), puddles = UnderConfig.reliquaryPuddleShare();
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), cobbled = ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(),
                tiles = ModGround.VOID_SLATE_TILES.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(),
                bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(),
                abyss = ModUnder.ABYSS_MOSS.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        double[] sc = CaveSites.slabCentre(s);
        double fall = s.rx() + 1.5; // under the Throat's lip a fall lands here: Abyss Moss there, never bare tile
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        java.util.Set<Long> lamps = panelLamps(door, R);
        for (int x = Math.max(x0, c[0] - ext); x <= Math.min(x0 + 15, c[0] + ext); x++)
            for (int z = Math.max(z0, c[1] - ext); z <= Math.min(z0 + 15, c[1] + ext); z++) {
                double dx = x + 0.5 - (c[0] + 0.5), dz = z + 0.5 - (c[1] + 0.5), d = Math.hypot(dx, dz), t = Math.atan2(dz, dx);
                long h = mix(s.seed() ^ 0x5E11C4L ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                if (d > R + 2.5) continue;
                // the lens under it all, thickest under the middle
                int lens = 2 + (int) Math.round((1 - (d / (R + 2.5)) * (d / (R + 2.5))) * 6) + (int) (h & 1);
                for (int y = F - 1; y >= F - lens; y--) {
                    BlockState b = level.getBlockState(m.set(x, y, z));
                    if (b.isAir() || b.is(Blocks.END_STONE) || b.getFluidState().isSource() && !b.is(ModFluids.VOID_TEARS_BLOCK.get()))
                        level.setBlock(m, y < F - 2 && roll(h, 3) < 0.3 ? cobbled : slate, Block.UPDATE_CLIENTS);
                }
                boolean doorway = angleOff(t, door) * Math.max(1, d) <= 1.6;
                if (d <= R + 0.5) {
                    // the floor
                    BlockState floor = d <= 1.6 ? polished : Math.abs(d - 3) < 0.5 ? polished : tiles;
                    boolean bridge = false;
                    for (int k = 0; k < 4; k++) if (angleOff(t, door + k * Math.PI / 2) * d <= 1.1) bridge = true;
                    boolean wet = channel > 0 && Math.abs(d - channel) < 0.55 && !bridge;
                    if (wet || d > 3.5 && roll(h, 9) < puddles && !doorway) {
                        level.setBlock(m.set(x, F - 1, z), slate, Block.UPDATE_CLIENTS);
                        floor = tears;
                    } else if (d > 2.2 && (roll(h, 17) < moss || Math.hypot(x + 0.5 - sc[0], z + 0.5 - sc[1]) <= fall)) floor = abyss;
                    level.setBlock(m.set(x, F, z), floor, Block.UPDATE_CLIENTS);
                    for (int y = F + 1; y <= top + wall + 4; y++) level.setBlock(m.set(x, y, z), air, Block.UPDATE_CLIENTS);
                    // the steps down from the door: each a block lower going in
                    if (doorway && d > R - sink - 0.5) {
                        int stepTop = Math.min(top, F + (int) Math.ceil(d - (R - sink + 0.5)));
                        Direction out = Direction.getNearest(Math.cos(door), 0, Math.sin(door));
                        for (int y = F; y < stepTop; y++) level.setBlock(m.set(x, y, z), slate, Block.UPDATE_CLIENTS);
                        if (stepTop > F) level.setBlock(m.set(x, stepTop, z), ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                                .setValue(StairBlock.FACING, out), Block.UPDATE_CLIENTS);
                    }
                } else if (d <= R + 1.6) {
                    // the ruined wall: up to wallHeight over the slab, broken down in places; open at the door
                    if (doorway) {
                        for (int y = F; y <= top; y++) level.setBlock(m.set(x, y, z), slate, Block.UPDATE_CLIENTS);
                        level.setBlock(m.set(x, top, z), polished, Block.UPDATE_CLIENTS);
                        for (int y = top + 1; y <= top + wall + 4; y++) level.setBlock(m.set(x, y, z), air, Block.UPDATE_CLIENTS);
                        // the gate: a lintel over the way in, so the hall has a front from the catch pool
                        level.setBlock(m.set(x, top + 5, z), polished, Block.UPDATE_CLIENTS);
                        level.setBlock(m.set(x, top + 6, z), roll(h, 33) < 0.35 ? ModGround.VOID_SLATE_BRICK_SLAB.get().defaultBlockState() : bricks, Block.UPDATE_CLIENTS);
                    } else {
                        int crown = top + wall - (int) Math.round(Math.max(0, Math.sin(3 * t + s.ph()) + 0.6 * Math.sin(7 * t)) * wall * 0.8) - (int) ((h >>> 21) & 1);
                        for (int y = F; y <= crown; y++)
                            level.setBlock(m.set(x, y, z), y > top && roll(h, 25 + (y & 7)) < 0.25 ? cobbled : y == top + 1 ? polished : bricks, Block.UPDATE_CLIENTS);
                        // the gate's jambs stand whole whatever the wall has lost
                        if (angleOff(t, door) * d <= 2.9) for (int y = top + 1; y <= top + 5; y++) level.setBlock(m.set(x, y, z), polished, Block.UPDATE_CLIENTS);
                        else reliquaryPanel(level, m, x, z, d, t, door, F, alive, lamps.contains(BlockPos.asLong(x - c[0], 0, z - c[1])));
                    }
                } else if (d <= R + 2.5) {
                    // a rubble apron round the wall's foot, flush with the slab where there is slab
                    if (level.getBlockState(m.set(x, top, z)).isAir() && roll(h, 29) < 0.35) level.setBlock(m, cobbled, Block.UPDATE_CLIENTS);
                }
                any = true;
            }
        any |= pillars(level, s, c, x0, z0, alive);
        BlockPos core = core(s), vault = vault(s);
        // The dais and its lights reach past the core's own block, and may lie in the next chunk.
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos q = core.offset(dx, -1, dz);
                if (in(q, x0, z0)) level.setBlock(q, alive && dx != 0 && dz != 0 ? ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState() : polished, Block.UPDATE_CLIENTS);
            }
        if (in(core, x0, z0)) {
            level.setBlock(core, ModDungeons.TRIAL_CORE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            DeepBreachFeature.RELIQUARIES.addFirst(core);
            while (DeepBreachFeature.RELIQUARIES.size() > 16) DeepBreachFeature.RELIQUARIES.pollLast();
        }
        if (in(vault, x0, z0)) {
            Direction face = Direction.getNearest(core.getX() - vault.getX(), 0, core.getZ() - vault.getZ());
            if (face.getAxis().isVertical()) face = Direction.NORTH;
            level.setBlock(vault.below(), polished, Block.UPDATE_CLIENTS);
            level.setBlock(vault, ModDungeons.TRIAL_VAULT.get().defaultBlockState().setValue(TrialVaultBlock.FACING, face), Block.UPDATE_CLIENTS);
        }
        return any;
    }

    /** The one wall column of each panel that holds its lamp (offsets from the hall's middle): nearest the panel's bearing, on the wall's inner side. */
    private static java.util.Set<Long> panelLamps(double door, int R) {
        java.util.Set<Long> out = new java.util.HashSet<>();
        int n = UnderConfig.reliquaryPillars();
        for (int i = 1; i < n; i++) {
            double a = door + i * Math.PI * 2 / n, best = Double.MAX_VALUE;
            int mx = (int) Math.round(Math.cos(a) * (R + 1)), mz = (int) Math.round(Math.sin(a) * (R + 1)), bx = 0, bz = 0;
            for (int x = mx - 2; x <= mx + 2; x++)
                for (int z = mz - 2; z <= mz + 2; z++) {
                    double d = Math.hypot(x, z), cost = angleOff(Math.atan2(z, x), a) * d + (d - R) * 0.5;
                    if (d <= R + 0.5 || d > R + 1.6 || cost >= best) continue;
                    best = cost;
                    bx = x;
                    bz = z;
                }
            if (best < Double.MAX_VALUE) out.add(BlockPos.asLong(bx, 0, bz));
        }
        return out;
    }

    /** Between each pair of pillars, a panel in the wall where a relic was kept: polished slate round a lamp, out where the breach is quiet. */
    private static void reliquaryPanel(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int z, double d, double t, double door, int F, boolean alive, boolean lampHere) {
        int n = UnderConfig.reliquaryPillars();
        if (n <= 0) return;
        double step = Math.PI * 2 / n, off = Math.abs(t - door - Math.round((t - door) / step) * step) * d;
        if (off > 1.5) return;
        for (int y = F + 1; y <= F + 4; y++) {
            boolean lamp = lampHere && y == F + 3;
            BlockState b = lamp ? alive ? ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState() : ModGround.VOID_SLATE_TILES.get().defaultBlockState()
                    : ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
            if (!level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, b, Block.UPDATE_CLIENTS);
        }
    }

    private static boolean in(BlockPos p, int x0, int z0) {
        return p.getX() >= x0 && p.getX() < x0 + 16 && p.getZ() >= z0 && p.getZ() < z0 + 16;
    }

    /** The ring of pillars inside the wall (none in the doorway), some broken; lamps on top when alive, Crawler Sacs when quiet. */
    private static boolean pillars(WorldGenLevel level, CaveSites.Site s, int[] c, int x0, int z0, boolean alive) {
        int n = UnderConfig.reliquaryPillars(), R = UnderConfig.reliquaryRadius(), top = CaveSites.slabTop(s), sacs = UnderConfig.reliquaryQuietSacs();
        if (n <= 0) return false;
        BlockState bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        boolean any = false;
        int placedSacs = 0;
        for (int i = 0; i < n; i++) {
            double t = doorBearing(s) + (i + 0.5) * Math.PI * 2 / n;
            if (angleOff(t, doorBearing(s)) < 0.45) continue;
            int x = c[0] + (int) Math.round(Math.cos(t) * (R - 1)), z = c[1] + (int) Math.round(Math.sin(t) * (R - 1));
            long h = mix(s.seed() ^ 0x9111A7L ^ i);
            boolean broken = frac(h) < 0.3;
            int height = top + UnderConfig.reliquaryWallHeight() + 2 + (int) ((h >>> 12) % 3) - (broken ? 3 + (int) ((h >>> 16) % 2) : 0);
            boolean sac = !alive && !broken && placedSacs < sacs;
            if (sac) placedSacs++;
            if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) continue;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int y = c[2] + 1; y <= height; y++) level.setBlock(m.set(x, y, z), y == height && !broken ? polished : bricks, Block.UPDATE_CLIENTS);
            if (!broken) level.setBlock(m.set(x, height + 1, z), alive ? ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState()
                    : sac ? ModCaves.CRAWLER_SAC.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            any = true;
        }
        return any;
    }
}
