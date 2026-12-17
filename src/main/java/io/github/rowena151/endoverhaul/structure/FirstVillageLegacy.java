package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The First village as it was built before the houses, camps and gateway (2026-12-16): kept for villages whose start
 * was saved before then, so their chunks still generated go on building the same village rather than splicing the new
 * one onto it at a chunk seam. New villages never come here (see {@link FirstVillagePiece#postProcess}).
 */
final class FirstVillageLegacy {
    private FirstVillageLegacy() {}

    private static final int SITE = FirstVillagePiece.SITE, NO_SITE = FirstVillagePiece.NO_SITE, MENDER = FirstVillagePiece.MENDER,
            GATHERER = FirstVillagePiece.GATHERER, WAYFINDER = FirstVillagePiece.WAYFINDER;
    private static final int[][] OUT = FirstVillagePiece.OUT;
    private static final BlockPos CATALYST = FirstVillagePiece.CATALYST, ALTAR = FirstVillagePiece.ALTAR;

    static void build(FirstVillagePiece p, WorldGenLevel level, int[] sites, int gateDir) {
        // The well: rim, surface, heart, and a floor under it.
        p.fill(-2, -2, -2, 2, -1, 2, Blocks.END_STONE.defaultBlockState());
        p.fill(-1, -1, -1, 1, -1, 1, Blocks.OBSIDIAN.defaultBlockState());
        p.fill(-2, 0, -2, 2, 0, 2, Blocks.END_STONE_BRICKS.defaultBlockState());
        p.fill(-1, 0, -1, 1, 0, 1, ModFirst.VOID_WELL.get().defaultBlockState());
        p.fill(-2, 1, -2, 2, 4, 2, Blocks.AIR.defaultBlockState());
        // The Wellkeeper's court: a ring of paving round the rim.
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 2.9 || d > 3.9 || Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;
                p.fill(x, -2, z, x, -1, z, Blocks.END_STONE.defaultBlockState());
                double pave = p.rand(800 + x * 17 + z);
                p.set(x, 0, z, pave < 0.12 ? Blocks.END_STONE.defaultBlockState() : pave < 0.34 ? Blocks.PURPUR_BLOCK.defaultBlockState()
                        : pave < 0.5 ? ModLith.WORN_END_STONE.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState());
                p.fill(x, 1, z, x, 3, z, Blocks.AIR.defaultBlockState());
            }
        BlockPos heart = p.at(0, 0, 0);
        if (p.inClip(0, 0, 0)) {
            level.getChunk(heart).removeBlockEntity(heart); // a proto chunk keeps a stale block entity otherwise
            p.set(0, 0, 0, ModFirst.WELL_HEART.get().defaultBlockState());
        }
        // Standing stones.
        int stones = 3 + (int) (p.rand(1) * 2);
        for (int i = 0; i < stones; i++) {
            double a = (i + p.rand(10 + i) * 0.6) * Math.PI * 2 / stones;
            int r = 6 + (int) (p.rand(20 + i) * 2);
            int sx = (int) Math.round(Math.cos(a) * r), sz = (int) Math.round(Math.sin(a) * r);
            int top = surface(p, sx, sz);
            if (top < -100) continue;
            int h = 2 + (int) (p.rand(30 + i) * 2);
            for (int y = 0; y < h; y++) p.set(sx, top + 1 + y, sz, (y == h - 1 && p.rand(40 + i) < 0.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState());
        }
        // Sculk where the First have stood.
        for (int i = 0; i < 18; i++) {
            double a = p.rand(100 + i) * Math.PI * 2, d = 3 + p.rand(200 + i) * 5;
            int sx = (int) Math.round(Math.cos(a) * d), sz = (int) Math.round(Math.sin(a) * d);
            int top = surface(p, sx, sz);
            if (top < -100) continue;
            if (p.rand(300 + i) < 0.4) p.set(sx, top, sz, Blocks.SCULK.defaultBlockState());
            else p.set(sx, top + 1, sz, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
        }
        // The roles' places, and the paths the First walk out to them.
        int[] roles = p.roles();
        for (int k = 0; k < 4; k++) {
            if (sites[k] == NO_SITE) continue;
            for (int f = 4; f <= SITE - 3; f++) {
                if (p.rand(900 + k * 31 + f) < 0.35) continue;
                int sx = OUT[k][0] * f, sz = OUT[k][1] * f;
                int top = surface(p, sx, sz);
                if (top > -100) p.set(sx, top + 1, sz, Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true));
            }
            if (roles[k] == WAYFINDER) wayfinder(p, k, sites[k], gateDir);
            else shelter(p, k, sites[k], roles[k]);
        }
        // Sometimes an End Respawn Anchor, uncharged, at the way in: between the first two stones.
        if (p.rand(500) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.anchorVillageChance()) {
            double a = (p.rand(10) * 0.6 + 1 + p.rand(11) * 0.6) / 2 * Math.PI * 2 / stones;
            int ax = (int) Math.round(Math.cos(a) * 6), az = (int) Math.round(Math.sin(a) * 6);
            int top = surface(p, ax, az);
            if (top > -100) p.set(ax, top + 1, az, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState());
        }
        // The court's Sculk Catalyst (T19): it drinks the XP the First pour into the well and spreads sculk (first/VillageSculk).
        if (p.inClip(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ())
                && p.rand(1400) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.villageCatalystChance()) {
            BlockPos cat = p.at(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ());
            level.getChunk(cat).removeBlockEntity(cat); // a proto chunk keeps a stale block entity otherwise
            p.set(CATALYST.getX(), CATALYST.getY(), CATALYST.getZ(), Blocks.SCULK_CATALYST.defaultBlockState());
        }
        // Sometimes a spent Void Altar on the court, off the paths (Overcharge's point of interest). Last, so nothing
        // grows over it.
        if (p.inClip(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ())
                && p.rand(1300) < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.villageOverchargeAltarChance())
            io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.placeSpent(level, p.at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ()), false);
    }

    /** Piece-relative (x, z) of site {@code k}'s local (f outward, s sideways). */
    private static int[] local(FirstVillagePiece p, int k, int f, int s) {
        int ox = OUT[k][0], oz = OUT[k][1];
        return new int[] {ox * (SITE + f) - oz * s, oz * (SITE + f) + ox * s};
    }

    private static void lset(FirstVillagePiece p, int k, int f, int y, int s, BlockState state) {
        int[] q = local(p, k, f, s);
        p.set(q[0], y, q[1], state);
    }

    /**
     * A low shelter, 5×5, standing on the surface: {@code g} is the first air over the ground at its door, so the floor
     * is the ground's top block (g - 1), the sill is level with the ground outside, and a foundation fills down under
     * it. Obsidian-footed purpur pillars at the corners, walls of end stone bricks patched with purpur and Worn End
     * Stone, a Worn End Stone floor round an amethyst block, an open doorway facing the well under a purpur lintel, a
     * slab roof open to the sky at its middle, and an End Rod on each corner beside the door.
     */
    private static void shelter(FirstVillagePiece p, int k, int g, int role) {
        BlockState bricks = Blocks.END_STONE_BRICKS.defaultBlockState(), stone = Blocks.END_STONE.defaultBlockState(),
                obsidian = Blocks.OBSIDIAN.defaultBlockState(), air = Blocks.AIR.defaultBlockState(),
                slab = Blocks.END_STONE_BRICK_SLAB.defaultBlockState(), purpur = Blocks.PURPUR_BLOCK.defaultBlockState(),
                pillar = Blocks.PURPUR_PILLAR.defaultBlockState(), purpurSlab = Blocks.PURPUR_SLAB.defaultBlockState(),
                worn = ModLith.WORN_END_STONE.get().defaultBlockState();
        for (int f = -2; f <= 2; f++)
            for (int s = -2; s <= 2; s++) {
                boolean corner = Math.abs(f) == 2 && Math.abs(s) == 2, wall = Math.abs(f) == 2 || Math.abs(s) == 2;
                int[] q = local(p, k, f, s);
                p.foundation(q[0], g - 2, q[1], wall ? bricks : stone, 8);
                lset(p, k, f, g - 1, s, corner ? obsidian : wall ? bricks : f == 0 && s == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                        : p.rand(1200 + k * 97 + f * 13 + s * 7) < 0.3 ? purpur : worn);
                for (int y = g; y <= g + 3; y++) {
                    BlockState st = air;
                    if (corner) st = y == g ? obsidian : pillar;
                    else if (wall) {
                        double roll = p.rand(1000 + k * 97 + f * 13 + s * 7 + y);
                        st = roll < 0.1 ? air : roll < 0.3 ? purpur : roll < 0.4 ? worn : bricks;
                    }
                    lset(p, k, f, y, s, st);
                }
                lset(p, k, f, g + 4, s, corner ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : f == 0 && s == 0 ? air : wall ? slab : purpurSlab);
                for (int y = g + 5; y <= g + 6; y++) lset(p, k, f, y, s, air);
            }
        // The way in, facing the well: no door, the sill level with the ground outside, a purpur lintel over it.
        for (int y = g; y <= g + 2; y++) lset(p, k, -2, y, 0, air);
        lset(p, k, -2, g + 3, 0, pillar.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, OUT[k][0] != 0 ? Direction.Axis.Z : Direction.Axis.X));
        int[] step = local(p, k, -3, 0);
        p.foundation(step[0], g - 1, step[1], bricks, 6); // where the ground outside falls away
        for (int y = g; y <= g + 2; y++) lset(p, k, -3, y, 0, air);
        for (int s = -2; s <= 2; s += 4) lset(p, k, -2, g + 5, s, Blocks.END_ROD.defaultBlockState());
        switch (role) {
            case MENDER -> {
                // The Mender's bench along the back wall, a crystal growing on it.
                for (int s = -1; s <= 1; s++) lset(p, k, 1, g, s, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                lset(p, k, 1, g + 1, 0, Blocks.AMETHYST_CLUSTER.defaultBlockState());
            }
            case GATHERER -> {
                // Gathered orbs glow in the back wall; the floor is grown over where they are tended.
                for (int s = -1; s <= 1; s++) lset(p, k, 2, g + 1, s, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
                for (int f = -1; f <= 1; f++)
                    for (int s = -1; s <= 1; s++) if (p.rand(1100 + f * 5 + s) < 0.6) lset(p, k, f, g - 1, s, Blocks.SCULK.defaultBlockState());
            }
            default -> {
                // A bare shelter keeps what the First welcome: bleached coral, set in end stone at the back.
                for (int s = -1; s <= 1; s += 2) {
                    lset(p, k, 1, g - 1, s, stone);
                    lset(p, k, 1, g, s, io.github.rowena151.endoverhaul.registry.ModCoral.BLEACHED_DOMAIN_CORAL.get().defaultBlockState());
                }
            }
        }
    }

    /**
     * The Wayfinder's marker, on the surface: a footing of bricks and purpur in the ground's top layer, then an obsidian
     * stone, a purpur pillar, crying obsidian and an End Rod pointing to the nearest Lattice Gate (up, if none is near).
     */
    private static void wayfinder(FirstVillagePiece p, int k, int g, int gateDir) {
        for (int f = -1; f <= 1; f++)
            for (int s = -1; s <= 1; s++) {
                int[] q = local(p, k, f, s);
                p.foundation(q[0], g - 2, q[1], Blocks.END_STONE.defaultBlockState(), 8);
                lset(p, k, f, g - 1, s, (f == 0 || s == 0 ? Blocks.END_STONE_BRICKS : Blocks.PURPUR_BLOCK).defaultBlockState());
                for (int y = g; y <= g + 4; y++) lset(p, k, f, y, s, Blocks.AIR.defaultBlockState());
            }
        lset(p, k, 0, g, 0, Blocks.OBSIDIAN.defaultBlockState());
        lset(p, k, 0, g + 1, 0, Blocks.PURPUR_PILLAR.defaultBlockState());
        lset(p, k, 0, g + 2, 0, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        Direction to = gateDir < 0 ? Direction.UP : Direction.from2DDataValue(gateDir);
        lset(p, k, 0, g + 3, 0, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, to));
    }

    /** Relative y of the ground at relative (x, z) if it is in this chunk and near the well's level, else -1 sentinel (negative). */
    private static int surface(FirstVillagePiece p, int x, int z) {
        BlockPos c = p.at(x, 0, z);
        if (!p.inClip(x, 0, z)) return -1000;
        int y = p.level().getHeight(Heightmap.Types.OCEAN_FLOOR, c.getX(), c.getZ()) - 1 - p.origin.getY();
        return Math.abs(y) <= 4 && p.level().getBlockState(p.at(x, y, z)).is(Blocks.END_STONE) ? y : -1000;
    }
}
