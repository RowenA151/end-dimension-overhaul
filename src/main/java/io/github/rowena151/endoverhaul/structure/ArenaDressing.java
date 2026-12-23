package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.chorus.ChorusPithBlock;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaGround;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.under.MothRoostBlock;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What makes each offshoot dungeon's arena its own place (gallery finding 6, Dec 21: the Lantern Crypt and the Hollow
 * Pith were the same mossy disc): a floor, a layout and a dressing per {@link ArenaStyle}, laid over
 * {@link DungeonIslandPiece}'s island. The creatures' ring round the core stays open (nothing under head height within
 * {@code spawnRadiusMax}), as does the way in from the gate; the rest of the arena, its rim and the air over it up to
 * {@code dungeons.arenaDressingHeight} are the look's to fill.
 *
 * <p>Built through the piece's clipped setter from the piece's seeded numbers alone: every chunk builds its own share and
 * reads no other (C2ME safe).
 */
final class ArenaDressing {
    private final DungeonIslandPiece p;
    private final ArenaStyle style;
    private final boolean alive;
    private final int gateX, gateZ, top;
    /** The bearing away from the way in (where the vault stands, and each look's great piece behind it), and its unit. */
    private final double back, bx, bz;
    private final double open = DungeonConfig.spawnRadiusMax() + 0.4;
    private final double lit;
    private final ArenaGround.Lay lay;

    ArenaDressing(DungeonIslandPiece piece, ArenaStyle style, boolean alive, int gateX, int gateZ) {
        this.p = piece;
        this.style = style;
        this.alive = alive;
        this.gateX = gateX;
        this.gateZ = gateZ;
        this.top = DungeonConfig.arenaDressingHeight();
        this.back = Math.atan2(-gateZ, -gateX);
        this.bx = Math.cos(back);
        this.bz = Math.sin(back);
        this.lit = DungeonConfig.arenaLights(alive);
        int[] v = DungeonIslandPiece.vaultSpot(gateX, gateZ);
        this.lay = new ArenaGround.Lay(bx, bz, v[0], v[1], gateX, gateZ, DungeonConfig.arenaRelief(), piece::rand);
    }

    // ---------------------------------------------------------------- stone

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState axis(BlockState s, Direction.Axis a) {
        return s.hasProperty(RotatedPillarBlock.AXIS) ? s.setValue(RotatedPillarBlock.AXIS, a) : s;
    }

    /** The abyss-cyan lamp of the dark looks. */
    private static BlockState glow() {
        return b(ModTearPond.TEAL_FROGLIGHT.get());
    }

    /** Pith as world gen's own (it must not count as placed by a player). */
    private static BlockState pith(Block block, Direction.Axis a) {
        return axis(b(block), a);
    }

    /** Floor, accent (rings and dais) and pillar stone; null: the biome palette's. */
    BlockState[] stones() {
        return switch (style) {
            case LANTERN_CRYPT -> new BlockState[] {b(ModGround.VOID_SLATE_TILES.get()), b(Blocks.END_STONE_BRICKS), b(ModGround.VOID_SLATE_BRICKS.get())};
            case CHIME_WARREN -> new BlockState[] {b(Blocks.CALCITE), b(Blocks.AMETHYST_BLOCK), b(Blocks.AMETHYST_BLOCK)};
            case HOLLOW_PITH -> new BlockState[] {b(ModChorusWood.STRIPPED_CHORUS_PITH.get()), b(ModChorusWood.CHORUS_PLANKS.get()), b(ModChorusWood.CHORUS_WOOD.get())};
            case SPOREHALL -> new BlockState[] {b(ModGround.CHORUS_LOAM.get()), b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), b(ModPatchBiomes.DUSKCAP_STEM.get())};
            case CHAIN_FORGE -> new BlockState[] {b(ModGround.POLISHED_VOID_SLATE.get()), b(Blocks.OBSIDIAN), b(Blocks.OBSIDIAN)};
            case DROWNED_CISTERN -> new BlockState[] {b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), b(ModGround.VOID_SLATE_BRICKS.get()), b(ModUnder.WEEPING_STONE.get())};
            case DROWNED_CURTAIN -> new BlockState[] {b(ModGround.VOID_SLATE_BRICKS.get()), b(ModWorldgen.TENDRIL_MAT.get()), b(ModGround.VOID_SLATE.get())};
            case FALLEN_SPIRE -> new BlockState[] {b(Blocks.END_STONE_BRICKS), b(Blocks.PURPUR_BLOCK), b(Blocks.PURPUR_PILLAR)};
            case HIVE_SPIRE -> new BlockState[] {b(Blocks.PURPUR_BLOCK), b(ModShelf.SHELF_CRYSTAL.get()), b(Blocks.PURPUR_PILLAR)};
            case LONG_ROAD -> new BlockState[] {b(ModEndStone.END_COBBLESTONE.get()), b(Blocks.END_STONE_BRICKS), b(Blocks.END_STONE_BRICKS)};
            case SUNKEN_RELIQUARY -> new BlockState[] {b(Blocks.END_STONE_BRICKS), b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), b(Blocks.PURPUR_PILLAR)};
            case UPTURNED -> new BlockState[] {b(ModShelf.SUSPENDED_END_STONE.get()), b(Blocks.PURPUR_BLOCK), b(Blocks.PURPUR_PILLAR)};
            default -> null;
        };
    }

    /** What the floor wears into; null: the biome palette's. */
    BlockState[] worn() {
        BlockState end = b(Blocks.END_STONE);
        return switch (style) {
            case LANTERN_CRYPT -> new BlockState[] {b(ModGround.COBBLED_VOID_SLATE.get()), b(ModChorus.PLAIN_LITTER_SET.block().get()), end};
            case CHIME_WARREN -> new BlockState[] {b(Blocks.SMOOTH_BASALT), b(Blocks.AMETHYST_BLOCK), b(Blocks.CALCITE)};
            case HOLLOW_PITH -> new BlockState[] {b(ModGround.CHORUS_LOAM.get()), b(ModGround.PEBBLED_LOAM.get()), b(ModGround.CHORUS_LOAM.get())};
            case SPOREHALL -> new BlockState[] {b(Blocks.MYCELIUM), b(Blocks.MYCELIUM), b(ModEndStone.MOSSY_END_COBBLESTONE.get())};
            case CHAIN_FORGE -> new BlockState[] {b(ModGround.COBBLED_VOID_SLATE.get()), b(ModGround.COBBLED_VOID_SLATE.get()), b(ModGround.VOID_SLATE.get())};
            case DROWNED_CISTERN -> new BlockState[] {b(ModEndStone.MOSSY_END_COBBLESTONE.get()), b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), end};
            case DROWNED_CURTAIN -> new BlockState[] {b(ModGround.COBBLED_VOID_SLATE.get()), b(ModWorldgen.TENDRIL_MAT.get()), end};
            case FALLEN_SPIRE -> new BlockState[] {b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), b(ModCities.CRUMBLED_PURPUR.get()), end};
            case HIVE_SPIRE -> new BlockState[] {b(ModCities.CRUMBLED_PURPUR.get()), b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), end};
            case LONG_ROAD -> new BlockState[] {end, b(ModEndStone.MOSSY_END_COBBLESTONE.get()), end};
            case SUNKEN_RELIQUARY -> new BlockState[] {b(ModEndStone.CRACKED_END_STONE_BRICKS.get()), b(ModEndStone.MOSSY_END_STONE_BRICKS.get()), end};
            case UPTURNED -> new BlockState[] {b(Blocks.PURPUR_BLOCK), end, end};
            default -> null;
        };
    }

    /** Whether the plain ring of lamp pillars stands (only where the look has no layout of its own). */
    boolean pillars() {
        return style == ArenaStyle.WAYFARER;
    }

    /** The least radius the look's floor needs. */
    double leastEdge() {
        return switch (style) {
            case WAYFARER -> 0;
            case DROWNED_CISTERN, SUNKEN_RELIQUARY -> 13.2;
            case HOLLOW_PITH -> 12.6;
            default -> 11.6;
        };
    }

    /** The floor block a look lays at (x, z) before wear, or null for its stone and accent rings as they come. */
    BlockState floorAt(int x, int z, double d, double t) {
        double along = x * bx + z * bz, across = -x * bz + z * bx;
        return switch (style) {
            // a tree cut across: rings of pith, end grain up
            case HOLLOW_PITH -> pith(((int) Math.round(d + p.rand2(x, z, 3) * 0.6)) % 3 == 0 ? ModChorusWood.CHORUS_WOOD.get() : ModChorusWood.STRIPPED_CHORUS_PITH.get(), Direction.Axis.Y);
            // the vault's ribs drawn on the crypt's floor under them, and a bier path to the core
            case LANTERN_CRYPT -> d > 3.5 && (Math.abs(Math.abs(along) - Math.abs(across)) < 0.8 || Math.abs(across) < 0.6 || Math.abs(d - 7) < 0.5) ? b(Blocks.END_STONE_BRICKS)
                    : d > 9 ? b(ModGround.VOID_SLATE_BRICKS.get()) : null;
            // the road through: five wide between kerbs, the rest left rough
            case LONG_ROAD -> Math.abs(across) < 2.5 ? (((int) Math.floor(along)) % 4 == 0 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : b(Blocks.END_STONE_BRICKS))
                    : Math.abs(across) < 3.5 ? b(Blocks.PURPUR_BLOCK) : d < 3.6 ? b(Blocks.END_STONE_BRICKS)
                    : p.patches(x, z, 3.0, 1702) < 0.45 ? b(ModEndStone.MOSSY_END_COBBLESTONE.get()) : b(ModEndStone.END_COBBLESTONE.get());
            // plates of the forge: slate in an obsidian grid, a star of crying obsidian out from the core
            // with cyan lamps sunk where its lines cross
            case CHAIN_FORGE -> d > 5.5 && d < 7 && Math.floorMod(x, 4) == 2 && Math.floorMod(z, 4) == 2 ? glow() : d > 2 && d < 9.6 && (x == 0 || z == 0) ? b(Blocks.CRYING_OBSIDIAN) : Math.floorMod(x, 4) == 2 || Math.floorMod(z, 4) == 2 ? b(Blocks.OBSIDIAN) : null;
            // facets, not rings
            case CHIME_WARREN -> d < 3.6 ? null : Math.floorMod((int) Math.floor(along * 0.6 + Math.abs(across) * 0.5 + 40), 5) == 0 ? b(Blocks.AMETHYST_BLOCK) : b(Blocks.CALCITE);
            case HIVE_SPIRE -> d < 3.6 ? null : hex(x, z) ? b(ModShelf.SHELF_CRYSTAL.get()) : b(Blocks.PURPUR_BLOCK);
            case SPOREHALL -> d < 3.6 ? null : p.patches(x, z, 3.0, 1700) < 0.5 ? b(Blocks.MYCELIUM) : b(ModGround.CHORUS_LOAM.get());
            case FALLEN_SPIRE -> d > 3.6 && Math.abs(d - 7) >= 0.5 && (Math.floorMod(x, 6) < 3) == (Math.floorMod(z, 6) < 3) ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : null;
            // a ring of cyan lamps in the floor, as though the sea still shone up through it
            case DROWNED_CURTAIN -> Math.abs(d - 7) < 0.5 && Math.abs(Math.sin(t * 4)) < 0.075 ? glow() : null;
            case UPTURNED -> d > 3.6 && Math.abs(d - 7) >= 0.5 ? (p.patches(x, z, 3.5, 1701) < 0.4 ? b(Blocks.PURPUR_BLOCK) : b(ModShelf.SUSPENDED_END_STONE.get())) : null;
            default -> null;
        };
    }

    /** How far the floor stands over or under the core's own at (x, z) ({@link ArenaGround}). */
    int lie(int x, int z) {
        return ArenaGround.at(style, x, z, lay);
    }

    /** What the floor is laid in where it is sunk or raised by {@code h}, or null for what it is elsewhere. */
    BlockState lieAt(int x, int z, int h) {
        double u = p.rand2(x, z, 4100);
        return switch (style) {
            case DROWNED_CISTERN -> h < -1 ? u < 0.05 * lit ? glow() : u < 0.45 ? b(ModUnder.WEEPING_STONE.get()) : b(ModEndStone.MOSSY_END_STONE_BRICKS.get()) : b(ModGround.VOID_SLATE_BRICKS.get());
            case DROWNED_CURTAIN -> h < -1 ? u < 0.04 * lit ? glow() : b(ModWorldgen.TENDRIL_MAT.get()) : null;
            case CHAIN_FORGE -> h == 1 ? b(Blocks.OBSIDIAN) : b(ModGround.POLISHED_VOID_SLATE.get());
            case CHIME_WARREN -> h > 1 && u < 0.6 ? b(Blocks.AMETHYST_BLOCK) : b(Blocks.CALCITE);
            case FALLEN_SPIRE -> h < -1 ? u < 0.4 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(ModEndStone.END_COBBLESTONE.get()) : b(ModEndStone.CRACKED_END_STONE_BRICKS.get());
            case LANTERN_CRYPT -> h == -1 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : b(ModChorus.PLAIN_LITTER_SET.block().get());
            case LONG_ROAD -> h < -1 ? u < 0.5 ? b(ModEndStone.MOSSY_END_COBBLESTONE.get()) : b(ModGround.CHORUS_LOAM.get()) : null;
            case SPOREHALL -> u < 0.12 * lit && h > 1 ? b(ModTearPond.PALE_FROGLIGHT.get()) : b(Blocks.MYCELIUM);
            case UPTURNED -> h < 0 ? h < -2 ? b(ModGravity.UPFALL_CRYSTAL.get()) : b(Blocks.END_STONE) : b(ModShelf.SUSPENDED_END_STONE.get());
            case WAYFARER -> h < -1 ? b(ModEndStone.END_COBBLESTONE.get()) : null;
            default -> null;
        };
    }

    /** The edges of a honeycomb, cells about six across. */
    private static boolean hex(int x, int z) {
        double best = 1e9, next = 1e9;
        double u = x / 6.0, v = z / 5.2;
        int j0 = (int) Math.floor(v);
        for (int j = j0 - 1; j <= j0 + 2; j++)
            for (int i = (int) Math.floor(u) - 1; i <= (int) Math.floor(u) + 2; i++) {
                double cx = (i + (Math.floorMod(j, 2) == 0 ? 0 : 0.5)) * 6.0, cz = j * 5.2, d = Math.hypot(x - cx, z - cz);
                if (d < best) {
                    next = best;
                    best = d;
                } else next = Math.min(next, d);
            }
        return next - best < 1.1;
    }

    /** Whether nothing of the look may stand at (x, y, z): the fight's ring under head height, and round the way in. */
    private boolean kept(int x, int y, int z) {
        if (y > top) return true;
        if (y >= 1 && y <= 5 && Math.hypot(x, z) < open) return true;
        double g = Math.hypot(x - gateX, z - gateZ);
        // the way from the gate to the core, wide enough to walk and head high
        double len = Math.max(1, Math.hypot(gateX, gateZ)), al = (x * gateX + z * gateZ) / len, ac = Math.abs(-x * gateZ + z * gateX) / len;
        return y >= 1 && y <= 7 && (g < 4.2 || al > 0 && ac < 2.6);
    }

    private void put(int x, int y, int z, BlockState s) {
        if (!kept(x, y, z)) p.set(x, y, z, s);
    }

    /** A column of the look from y0 up to y1, footed down through air to the ground where it stands on the broken rim. */
    private void column(int x, int z, int y0, int y1, BlockState s) {
        if (kept(x, Math.max(1, y0), z)) return;
        for (int y = y0; y <= y1; y++) put(x, y, z, s);
        if (y0 <= 1 && Math.hypot(x, z) > open) p.foundation(x, 0, z, s, 9);
    }

    private boolean lamp(int salt) {
        return p.rand(salt) < lit;
    }

    private void chain(int x, int z, int from, int to) {
        for (int y = from; y >= to; y--) put(x, y, z, b(Blocks.CHAIN));
    }

    private int[] polar(double a, double r) {
        return new int[] {(int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r)};
    }

    /** Smallest angle between bearings. */
    private static double turn(double a, double c) {
        return Math.abs(Math.atan2(Math.sin(a - c), Math.cos(a - c)));
    }

    // ---------------------------------------------------------------- layouts

    void build() {
        switch (style) {
            case LANTERN_CRYPT -> crypt();
            case CHIME_WARREN -> warren();
            case HOLLOW_PITH -> trunk();
            case SPOREHALL -> spores();
            case CHAIN_FORGE -> forge();
            case DROWNED_CISTERN -> cistern();
            case DROWNED_CURTAIN -> curtain();
            case FALLEN_SPIRE -> spire();
            case HIVE_SPIRE -> hive();
            case LONG_ROAD -> road();
            case SUNKEN_RELIQUARY -> reliquary();
            case UPTURNED -> upturned();
            default -> {
            }
        }
    }

    /** Lantern Crypt: two ribs of a fallen vault cross over the core, hung with moth roosts; biers between their feet. */
    private void crypt() {
        BlockState rib = b(ModGround.VOID_SLATE_BRICKS.get()), key = b(ModEndStone.CHISELED_END_STONE_BRICKS.get());
        double rr = 11.4;
        int peak = Math.min(top, 14);
        for (int k = 0; k < 2; k++) {
            double a = back + Math.PI / 4 + k * Math.PI / 2, ca = Math.cos(a), sa = Math.sin(a);
            for (int i = -140; i <= 140; i++) {
                double s = i / 140.0;
                int x = (int) Math.round(ca * rr * s), z = (int) Math.round(sa * rr * s);
                int y = (int) Math.round((peak - 1) * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(s), 2.6)))) + 1;
                // one rib has lost a length of itself
                if (k == 1 && s > 0.28 && s < 0.5) continue;
                put(x, y, z, rib);
                put(x, y - 1, z, rib);
                if (Math.abs(s) > 0.93) for (int yy = 0; yy < y; yy++) put(x, yy, z, rib);
            }
            for (int side = -1; side <= 1; side += 2) {
                int[] f = polar(a + (side < 0 ? Math.PI : 0), rr);
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) if (Math.abs(dx) + Math.abs(dz) < 2) column(f[0] + dx, f[1] + dz, 1, dx == 0 && dz == 0 ? 5 : 3, rib);
                // roosts strung down each half, lower toward the feet
                for (int n = 0; n < 3; n++) {
                    double s = side * (0.24 + 0.23 * n);
                    if (k == 1 && s > 0.2 && s < 0.55) continue;
                    int x = (int) Math.round(ca * rr * s), z = (int) Math.round(sa * rr * s);
                    int y = (int) Math.round((peak - 1) * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(s), 2.6)))) - 1;
                    int drop = 1 + (int) (p.rand(1800 + k * 16 + n + side * 5) * 3), hang = Math.max(6, y - drop);
                    chain(x, z, y, hang + 1);
                    put(x, hang, z, roost(1840 + k * 16 + n + side * 5));
                }
            }
        }
        // the keystone and the great cluster under it, over the core
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(dx, peak, dz, key);
        chain(0, 0, peak - 2, peak - 3);
        put(0, peak - 4, 0, roost(1880));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            chain(d.getStepX(), d.getStepZ(), peak - 1, peak - 1);
            put(d.getStepX(), peak - 2, d.getStepZ(), roost(1881 + d.get2DDataValue()));
        }
        // biers round the back and sides, a lid askew on some, a blue lamp at each head
        for (int i = 0; i < 5; i++) {
            double a = back + (i - 2) * 0.62 + (Math.abs(i - 2) == 1 ? 0.12 * (i - 2) : 0);
            if (turn(a, back + Math.PI / 4) < 0.2 || turn(a, back - Math.PI / 4) < 0.2) continue;
            boolean alongX = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a));
            for (int n = 0; n < 3; n++) {
                int[] q = polar(a, 10.6);
                int x = q[0] + (alongX ? (int) Math.signum(q[0]) * n : 0), z = q[1] + (alongX ? 0 : (int) Math.signum(q[1]) * n);
                column(x, z, 1, 1, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
                if (n < 2 || p.rand(1890 + i) < 0.5) put(x, 2, z, b(ModGround.POLISHED_VOID_SLATE_SLAB.get()));
                else put(x, 2, z, b(Blocks.SOUL_LANTERN));
            }
        }
    }

    private BlockState roost(int salt) {
        return b(ModUnder.MOTH_ROOST.get()).setValue(MothRoostBlock.MOTHS, lamp(salt) ? 3 : 0);
    }

    /**
     * Part of a cracked geode standing behind the arena: a shell from its rim curving up and over, {@code outer} without,
     * {@code mid} between, {@code inner} within, its crystals pointing at the core.
     */
    private void shell(double half, double lift, BlockState outer, BlockState mid, BlockState inner, Block crystal, double crystals) {
        for (int x = -17; x <= 17; x++)
            for (int z = -17; z <= 17; z++) {
                if (!p.inClip(x, 0, z)) continue;
                double d = Math.hypot(x, z), off = turn(Math.atan2(z, x), back);
                if (d < 4 || off > half) continue;
                double jag = p.patches(x, z, 2.6, 1900);
                double high = (lift * Math.pow(Math.max(0, 1 - off / half), 0.55)) + jag * 4 - 1.5;
                for (int y = 1; y <= Math.min(top, high); y++) {
                    double rr = Math.sqrt(d * d + (y - 3) * (y - 3) * 0.9) + (jag - 0.5) * 0.9;
                    if (rr < 11.6 || rr > 14.4) continue;
                    put(x, y, z, rr < 12.6 ? inner : rr < 13.5 ? mid : outer);
                    if (rr < 12.2 && p.rand(1910 + x * 31 + z * 1031 + y * 7919) < crystals) {
                        Direction in = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
                        int nx = x + in.getStepX(), nz = z + in.getStepZ();
                        double nd = Math.sqrt(nx * nx + nz * nz + (y - 3) * (y - 3) * 0.9) + (p.patches(nx, nz, 2.6, 1900) - 0.5) * 0.9;
                        if (nd < 11.6) put(nx, y, nz, b(crystal).setValue(AmethystClusterBlock.FACING, in));
                    }
                }
                if (d > 11.6 && d < 14.4) p.foundation(x, 0, z, outer, 9);
            }
    }

    /** A tapering spike of crystal, leaning, from (x, z) up {@code h}. */
    private void spike(double x, double z, double base, int h, double leanX, double leanZ, BlockState body, BlockState tip, Block cluster) {
        int r = (int) Math.ceil(base);
        for (int y = 0; y <= h; y++) {
            double f = y / (double) h, rad = base * (1 - f) + 0.35, cx = x + leanX * f, cz = z + leanZ * f;
            for (int dx = -r - 1; dx <= r + 1; dx++)
                for (int dz = -r - 1; dz <= r + 1; dz++) {
                    int px = (int) Math.round(cx) + dx, pz = (int) Math.round(cz) + dz;
                    if (Math.hypot(px - cx, pz - cz) > rad) continue;
                    if (y == 0) p.foundation(px, 0, pz, body, 9);
                    else put(px, y, pz, f > 0.62 ? tip : body);
                }
        }
        if (cluster != null) put((int) Math.round(x + leanX), h + 1, (int) Math.round(z + leanZ), b(cluster).setValue(AmethystClusterBlock.FACING, Direction.UP));
    }

    /** Chime Warren: half a geode standing open behind the arena, spikes of amethyst leaning in, the Crawlers' mounds. */
    private void warren() {
        shell(1.25, 13, b(Blocks.SMOOTH_BASALT), b(Blocks.CALCITE), b(Blocks.AMETHYST_BLOCK), Blocks.AMETHYST_CLUSTER, 0.3);
        for (int i = 0; i < 6; i++) {
            double a = back + 1.55 + i * 0.36 * (i % 2 == 0 ? 1 : -1) + (i % 2 == 0 ? 0 : Math.PI * 2 - 3.1);
            int h = 3 + (int) (p.rand(1950 + i) * 5);
            double r = 11.6 + p.rand(1960 + i) * 1.5;
            spike(Math.cos(a) * r, Math.sin(a) * r, 0.8 + h * 0.13, h, -Math.cos(a) * h * 0.3, -Math.sin(a) * h * 0.3, b(Blocks.CALCITE), b(Blocks.AMETHYST_BLOCK), Blocks.AMETHYST_CLUSTER);
        }
        // two mounds with a nest in each mouth
        for (int side = -1; side <= 1; side += 2) {
            int[] c = polar(back + side * 2.15, 12);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    double d = Math.hypot(dx, dz);
                    int h = (int) Math.round(3.1 - d * 1.05);
                    if (h > 0) column(c[0] + dx, c[1] + dz, 1, h, d < 1.2 ? b(Blocks.CALCITE) : b(Blocks.SMOOTH_BASALT));
                }
            put(c[0], 3, c[1], b(ModUnder.CHIME_NEST.get()));
        }
    }

    /** Hollow Pith: the arena is the inside of a dead giant's trunk: a ring wall of bark and pith, torn open, with roots and one limb. */
    private void trunk() {
        double r = 11.5;
        BlockState bark = pith(ModChorusWood.CHORUS_WOOD.get(), Direction.Axis.Y), wood = pith(ModChorusWood.STRIPPED_CHORUS_PITH.get(), Direction.Axis.Y);
        double g1 = back + 1.15 + p.rand(2000) * 0.4, g2 = back - 1.35 - p.rand(2001) * 0.4;
        for (int x = -17; x <= 17; x++)
            for (int z = -17; z <= 17; z++) {
                if (!p.inClip(x, 0, z)) continue;
                double t = Math.atan2(z, x), d = Math.hypot(x, z);
                double w = r + 0.7 * Math.sin(5 * t + p.rand(2002) * 6) + 0.35 * Math.sin(11 * t);
                double thick = 2.1 + 0.8 * Math.sin(4 * t + 1);
                if (d < w || d > w + thick) continue;
                double jag = 0.5 + 0.5 * Math.sin(3 * t + p.rand(2003) * 6), tooth = p.patches(x, z, 2.0, 2004);
                int h = (int) Math.round(4 + jag * 7 + tooth * 4 + 2 * Math.cos(turn(t, back)));
                // the splits: tall slots the void shows through
                double split = Math.min(turn(t, g1), turn(t, g2)) * d;
                if (split < 1.9) h = (int) Math.min(h, split < 1.1 ? 0 : 2);
                for (int y = 1; y <= Math.min(top, h); y++) {
                    BlockState s = d > w + thick - 1.1 ? bark : wood;
                    // knots that still hold a little light
                    if (d < w + 1 && y > 1 && y < 7 && p.rand(2010 + x * 131 + z * 17 + y * 1543) < 0.045) s = lamp(2100 + x * 7 + z + y * 53) ? b(ModTearPond.PALE_FROGLIGHT.get()) : bark;
                    put(x, y, z, s);
                }
                if (h > 0) p.foundation(x, 0, z, bark, 9);
            }
        // roots over the rim, down into the island
        for (int i = 0; i < 7; i++) {
            double a = back + Math.PI + 0.75 + i * (Math.PI * 2 - 1.5) / 6;
            for (int n = 0; n < 9; n++) {
                double rr = 13.4 + n * 0.8, aa = a + 0.05 * n * (p.rand(2200 + i) - 0.5) * 2;
                int[] q = polar(aa, rr);
                int y = 3 - n / 2;
                Direction.Axis ax = Math.abs(q[0]) > Math.abs(q[1]) ? Direction.Axis.X : Direction.Axis.Z;
                put(q[0], y, q[1], pith(ModChorusWood.CHORUS_WOOD.get(), ax));
                if (n < 5) put(q[0], y - 1, q[1], pith(ModChorusWood.CHORUS_WOOD.get(), ax));
            }
        }
        // the one limb left, across the top from the back, broken short, its last flowers open
        double la = back + 0.35;
        for (int n = 0; n < 34; n++) {
            double f = n / 33.0, rr = 12.5 - 15 * f;
            int[] q = polar(la, Math.abs(rr));
            if (rr < 0) q = new int[] {-q[0], -q[1]};
            int y = (int) Math.round(Math.min(top - 2, 9 + 4 * Math.sin(f * 2.2)));
            Direction.Axis ax = Math.abs(Math.cos(la)) > Math.abs(Math.sin(la)) ? Direction.Axis.X : Direction.Axis.Z;
            for (int dy = 0; dy <= (f < 0.6 ? 1 : 0); dy++) put(q[0], y + dy, q[1], pith(ModChorusWood.CHORUS_WOOD.get(), ax));
            if (f < 0.45) put(q[0] + (ax == Direction.Axis.X ? 0 : 1), y, q[1] + (ax == Direction.Axis.X ? 1 : 0), pith(ModChorusWood.CHORUS_WOOD.get(), ax));
            if (n % 11 == 8) {
                put(q[0], y - 1, q[1], b(Blocks.CHAIN));
                put(q[0], y - 2, q[1], roost(2300 + n));
            }
        }
    }

    /** Sporehall: a ring of giant Duskcaps whose caps close over the arena like a hall's roof. */
    private void spores() {
        BlockState stem = b(ModPatchBiomes.DUSKCAP_STEM.get());
        for (int i = 0; i < 7; i++) {
            double a = back + Math.PI + 0.62 + i * (Math.PI * 2 - 1.24) / 6 + (p.rand(2400 + i) - 0.5) * 0.12;
            double r = 11.3 + p.rand(2410 + i) * 1.4;
            int h = 6 + (i % 2) * 3 + (int) (p.rand(2420 + i) * 2.5);
            double lean = 1.8 + p.rand(2430 + i) * 1.4, cap = 3.4 + (i % 2) * 1.0 + p.rand(2440 + i);
            boolean on = lamp(2450 + i);
            for (int y = 0; y <= h; y++) {
                double f = y / (double) h, rr = r - lean * f * f;
                int[] q = polar(a, rr);
                if (y == 0) p.foundation(q[0], 0, q[1], stem, 9);
                else put(q[0], y, q[1], stem);
                if (y <= 2) for (Direction d : Direction.Plane.HORIZONTAL) if (p.rand(2460 + i * 8 + d.get2DDataValue()) < 0.6) column(q[0] + d.getStepX(), q[1] + d.getStepZ(), 1, y == 0 ? 1 : 0, stem);
            }
            int[] c = polar(a, r - lean);
            int cr = (int) Math.ceil(cap);
            for (int dx = -cr; dx <= cr; dx++)
                for (int dz = -cr; dz <= cr; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > cap) continue;
                    double f = d / cap;
                    int y = h + 1 + (int) Math.round(2.2 * Math.sqrt(1 - f * f) - 0.6);
                    BlockState s = b(ModPatchBiomes.DUSKCAP.get()).setValue(DuskcapBlock.LIT, on);
                    put(c[0] + dx, y, c[1] + dz, s);
                    if (f > 0.72) put(c[0] + dx, y - 1, c[1] + dz, s);
                }
        }
        for (int i = 0; i < 14; i++) {
            int[] q = polar(p.rand(2500 + i) * Math.PI * 2, 9.8 + p.rand(2520 + i) * 1.6);
            put(q[0], 1, q[1], b(ModPatchBiomes.SPORE_PUFF.get()));
        }
    }

    /** Chain Forge: obsidian posts at the arena's quarters, chains slung from them to a ring hung over the core, soul-fire hearths. */
    private void forge() {
        BlockState ob = b(Blocks.OBSIDIAN), cry = b(Blocks.CRYING_OBSIDIAN), slate = b(ModGround.POLISHED_VOID_SLATE.get());
        int ring = 9, high = Math.min(top, 13);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = d.getStepX(), z = d.getStepZ(), px = x * 12, pz = z * 12;
            boolean way = turn(Math.atan2(z, x), back + Math.PI) < 0.45;
            boolean broken = !way && p.rand(2600 + d.get2DDataValue()) < 0.3 && d != Direction.getNearest(bx, 0, bz);
            int h = broken ? 5 : high;
            if (!way) {
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean corner = dx != 0 && dz != 0;
                        column(px + dx, pz + dz, 1, corner ? 3 : dx == 0 && dz == 0 ? h : Math.min(h, 7), corner ? slate : ob);
                    }
                // a beacon on each post, seen from the next island: a broken one burns lower
                put(px, h, pz, glow());
                if (!broken) put(px, h - 1, pz, cry);
                put(px - x * 1, 4, pz - z * 1, cry);
            }
            // the chain in to the ring, sagging; from a broken post it hangs loose
            BlockState link = b(Blocks.CHAIN).setValue(ChainBlock.AXIS, d.getAxis());
            int last = ring;
            for (int r = 3; r <= 11; r++) {
                double f = (r - 3) / 8.0;
                int y = ring + (int) Math.round((high - 1 - ring) * f * f);
                if (way || broken) {
                    if (r > 5) break;
                    if (r == 5) for (int yy = ring - 1; yy >= 7; yy--) put(x * r, yy, z * r, b(Blocks.CHAIN));
                }
                put(x * r, y, z * r, link);
                for (int yy = last + 1; yy < y; yy++) put(x * r, yy, z * r, b(Blocks.CHAIN));
                last = y;
            }
        }
        // the hung ring, its lamps, and chains on up into nothing
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != 2) continue;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                put(dx, ring, dz, corner ? glow() : ob);
                if (corner) {
                    put(dx, ring - 1, dz, b(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true));
                    chain(dx, dz, top, ring + 1);
                }
            }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            int[] q = polar(a, 11);
            for (int dx = 0; dx <= 1; dx++)
                for (int dz = 0; dz <= 1; dz++) {
                    int x = q[0] + dx * (q[0] > 0 ? 1 : -1), z = q[1] + dz * (q[1] > 0 ? 1 : -1);
                    column(x, z, 1, 1, dx + dz == 0 ? b(Blocks.SOUL_SOIL) : slate);
                    if (dx + dz == 0) put(x, 2, z, lamp(2650 + i) ? b(Blocks.SOUL_FIRE) : b(Blocks.AIR));
                    else if (dx + dz == 2) put(x, 2, z, b(ModGround.POLISHED_VOID_SLATE_SLAB.get()));
                }
        }
    }

    /** Drowned Cistern: a channel of water runs round the arena, lit from below, under a colonnade of weeping stone. */
    private void cistern() {
        BlockState brick = b(ModGround.VOID_SLATE_BRICKS.get()), weep = b(ModUnder.WEEPING_STONE.get());
        for (int x = -13; x <= 13; x++)
            for (int z = -13; z <= 13; z++) {
                double d = Math.hypot(x, z);
                if (d < 9.6 || d >= 11.2) continue;
                double t = Math.atan2(z, x), len = Math.max(1, Math.hypot(gateX, gateZ));
                if (x * gateX + z * gateZ > 0 && Math.abs(-x * gateZ + z * gateX) / len < 3.1) continue; // the way in stays dry
                boolean light = Math.floorMod((int) Math.round(t / (Math.PI * 2) * 16), 2) == 0 && d > 10 && d < 10.9 && lamp(2700 + (int) Math.round(t * 5));
                p.set(x, -1, z, light ? b(ModTearPond.TEAL_FROGLIGHT.get()) : brick);
                p.set(x, 0, z, b(Blocks.WATER));
            }
        int n = 10;
        for (int i = 0; i < n; i++) {
            double a = back + i * Math.PI * 2 / n;
            boolean broken = p.rand(2720 + i) < 0.25;
            int[] q = polar(a, 12.4);
            int h = broken ? 2 + (int) (p.rand(2730 + i) * 2) : 6;
            column(q[0], q[1], 1, h, weep);
            if (broken) continue;
            boolean next = p.rand(2720 + (i + 1) % n) >= 0.25;
            for (int k = 0; k <= 20; k++) {
                double f = k / 20.0 * (next ? 1 : 0.35);
                int[] c = polar(a + f * Math.PI * 2 / n, 12.4);
                put(c[0], 7, c[1], brick);
                if (f > 0.12 && f < 0.3 || f > 0.7 && f < 0.88) put(c[0], 6, c[1], brick);
            }
            // a tear hanging over the channel from each lintel's middle
            if (next) {
                int[] c = polar(a + Math.PI / n, 11.6);
                put(c[0], 7, c[1], weep);
                put(c[0], 6, c[1], weep);
                if (p.rand(2740 + i) < 0.6) put(c[0], 5, c[1], weep);
            }
        }
    }

    /** Drowned Curtain: a crown of slate over the arena hung all round with tendrils, strands trailing in over the core. */
    private void curtain() {
        BlockState slate = b(ModGround.VOID_SLATE.get()), mat = b(ModWorldgen.TENDRIL_MAT.get());
        int y = Math.min(top - 1, 12);
        double rr = 12;
        for (int i = 0; i < 6; i++) {
            double a = back + Math.PI / 6 + i * Math.PI / 3;
            int[] q = polar(a, 12.6);
            for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) column(q[0] + dx, q[1] + dz, 1, dx + dz == 2 ? y - 5 : y, axis(slate, Direction.Axis.Y));
            // ribs in to the hub
            for (int n = 0; n < 24; n++) {
                int[] c = polar(a, 12.5 - n * 0.5);
                if (n == 0) { // a lamp in each post, under the crown and at its foot
                    put(q[0], y - 1, q[1], glow());
                    put(q[0], 3, q[1], glow());
                }
                put(c[0], y + (n > 14 ? 1 : 0), c[1], axis(slate, Math.abs(Math.cos(a)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
        for (int x = -15; x <= 15; x++)
            for (int z = -15; z <= 15; z++) {
                if (!p.inClip(x, 0, z)) continue;
                double d = Math.hypot(x, z), t = Math.atan2(z, x);
                boolean crown = Math.abs(d - rr) < 0.9, hub = d < 2.3;
                if (!crown && !hub) continue;
                int cy = hub ? y + 1 : y;
                boolean lamp = hub ? d < 1.2 : Math.abs(d - rr) < 0.5 && Math.abs(Math.sin(t * 6)) < 0.2 && lamp(2790 + (int) Math.round(t * 6 / Math.PI));
                put(x, cy, z, lamp ? glow() : p.rand(2800 + x * 37 + z * 101) < 0.45 ? mat : slate);
                double drape = p.patches(x, z, 2.2, 2801);
                // the curtain is drawn back over the way in
                double way = turn(t, back + Math.PI);
                if (p.rand(2802 + x * 71 + z * 13) > (hub ? 0.5 : 0.8)) continue;
                int len = hub ? 2 + (int) (drape * 4) : (int) Math.round((3 + drape * 8) * Math.min(1, 0.25 + way * 0.9));
                strand(x, z, cy - 1, Math.max(hub ? 6 : 1, cy - len));
            }
        // strands off the ribs too
        for (int i = 0; i < 18; i++) {
            double a = back + Math.PI / 6 + (i % 6) * Math.PI / 3;
            int[] c = polar(a, 4 + p.rand(2850 + i) * 6);
            strand(c[0], c[1], y - 1, y - 2 - (int) (p.rand(2870 + i) * 4));
        }
    }

    private void strand(int x, int z, int from, int to) {
        for (int y = from; y >= to; y--) {
            if (kept(x, y, z)) return;
            p.set(x, y, z, b(ModWorldgen.VOID_TENDRIL.get()).setValue(VoidTendrilBlock.PODS, p.rand(2900 + x * 131 + z * 7 + y * 977) < 0.3 * lit));
        }
    }

    /** Fallen Spire: a city tower came down across the arena's back: its stump on one side, its length broken along the rim. */
    private void spire() {
        BlockState wall = b(Blocks.PURPUR_BLOCK), worn = b(ModCities.CRUMBLED_PURPUR.get()), band = b(Blocks.PURPUR_PILLAR);
        double sa = back + 1.25;
        int[] s = polar(sa, 13);
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 3.4) continue;
                int x = s[0] + dx, z = s[1] + dz;
                if (d < 2.4) {
                    for (int y = 1; y <= 9; y++) put(x, y, z, b(Blocks.AIR));
                    continue;
                }
                int h = 5 + (int) (p.patches(x, z, 2.2, 2950) * 7);
                for (int y = 1; y <= h; y++) put(x, y, z, y == 1 || y == 5 ? band : p.rand(2951 + x * 7 + z * 171 + y * 31) < 0.3 ? worn : wall);
                p.foundation(x, 0, z, wall, 9);
            }
        // the length that fell: a tube of radius 3 lying across the back, snapped in the middle
        double fa = back - 0.35, ux = -Math.sin(fa), uz = Math.cos(fa), nx = Math.cos(fa), nz = Math.sin(fa);
        for (int x = -20; x <= 20; x++)
            for (int z = -20; z <= 20; z++) {
                if (!p.inClip(x, 0, z)) continue;
                double al = x * ux + z * uz, ac = x * nx + z * nz - 13.4;
                if (al < -11 || al > 9 || Math.abs(ac) > 3.6) continue;
                boolean rear = al > 0.8;
                double drop = rear ? 0 : 1.2; // the near half rolled and sank
                if (Math.abs(al - 0.3 + p.rand(2960 + x * 3 + z) * 1.6 - 0.8) < 1.1) continue; // the break
                double endJag = p.rand(2961 + x * 13 + z * 7);
                if (al > 7.5 + endJag * 1.5 || al < -9.5 - endJag * 1.5) continue;
                for (int y = 1; y <= 8; y++) {
                    double rr = Math.hypot(ac, y - 3.6 + drop);
                    if (rr > 3.45) continue;
                    if (rr < 2.5) {
                        put(x, y, z, b(Blocks.AIR));
                        continue;
                    }
                    boolean hoop = Math.floorMod((int) Math.round(al), 5) == 0;
                    boolean window = Math.floorMod((int) Math.round(al), 5) == 2 && Math.abs(y - 3.6 + drop) < 1.1;
                    if (window && ac < 0) {
                        put(x, y, z, b(Blocks.MAGENTA_STAINED_GLASS));
                        continue;
                    }
                    put(x, y, z, hoop ? axis(band, Math.abs(ux) > Math.abs(uz) ? Direction.Axis.X : Direction.Axis.Z) : p.rand(2970 + x * 7 + z * 171 + y * 31) < 0.28 ? worn : wall);
                }
                p.foundation(x, 0, z, b(ModEndStone.END_COBBLESTONE.get()), 9);
            }
        // lamps still burning inside the tube, and its rods strewn about
        for (int i = -2; i <= 1; i++) {
            double al = i * 4 + 2.2;
            int x = (int) Math.round(ux * al + nx * 13.4), z = (int) Math.round(uz * al + nz * 13.4);
            if (lamp(2980 + i)) put(x, i < 0 ? 1 : 2, z, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        }
        for (int i = 0; i < 16; i++) {
            double a = back + (p.rand(3000 + i) - 0.5) * 4.6;
            int[] q = polar(a, 9.8 + p.rand(3020 + i) * 2);
            put(q[0], 1, q[1], i % 3 == 0 ? worn : i % 3 == 1 ? b(ModCities.CRUMBLED_PURPUR_SLAB.get()) : b(Blocks.PURPUR_SLAB));
        }
    }

    /** Shulker Hive: purpur combs grown over with Shelf Crystal; in the quiet End, a hollow geode of it. */
    private void hive() {
        BlockState crystal = b(ModShelf.SHELF_CRYSTAL.get()), purpur = b(Blocks.PURPUR_BLOCK);
        if (!alive) {
            shell(1.35, 11, purpur, b(Blocks.END_STONE), crystal, ModShelf.SHELF_CRYSTAL_CLUSTER.get(), 0.22);
            for (int side = -1; side <= 1; side += 2) {
                double a = back + side * 2.0;
                spike(Math.cos(a) * 12, Math.sin(a) * 12, 1.5, 6, -Math.cos(a) * 2, -Math.sin(a) * 2, crystal, crystal, ModShelf.SHELF_CRYSTAL_CLUSTER.get());
            }
            return;
        }
        for (int i = 0; i < 5; i++) {
            double a = back + (i - 2) * 0.78;
            int h = Math.min(top - 1, i == 2 ? 14 : i % 2 == 1 ? 10 : 7);
            double r = 12.6 + (i == 2 ? 1 : 0), base = i == 2 ? 3.1 : 2.3;
            double cx = Math.cos(a) * r, cz = Math.sin(a) * r;
            int R = (int) Math.ceil(base) + 1;
            for (int dx = -R; dx <= R; dx++)
                for (int dz = -R; dz <= R; dz++) {
                    int x = (int) Math.round(cx) + dx, z = (int) Math.round(cz) + dz;
                    double d = Math.hypot(x - cx, z - cz);
                    if (d < base) p.foundation(x, 0, z, purpur, 9);
                    for (int y = 1; y <= h; y++) {
                        // a comb swells in rings, a cell between each
                        double f = y / (double) h, rad = base * Math.pow(1 - f, 0.6) * (Math.floorMod(y, 3) == 0 ? 1.12 : 0.92) + 0.3;
                        if (d > rad) continue;
                        double facing = turn(Math.atan2(z - cz, x - cx), a + Math.PI);
                        boolean cell = Math.floorMod(y, 3) == 1 && f < 0.7 && d > rad - 1.1 && Math.floorMod((int) Math.round(facing * 2.2), 2) == 0;
                        put(x, y, z, cell ? crystal : f > 0.72 ? crystal : Math.floorMod(y, 3) == 0 ? b(Blocks.PURPUR_PILLAR) : purpur);
                    }
                }
            put((int) Math.round(cx), h + 1, (int) Math.round(cz), b(ModShelf.SHELF_CRYSTAL_CLUSTER.get()).setValue(AmethystClusterBlock.FACING, Direction.UP));
        }
    }

    /** The Long Road: the arena is a stretch of paved way: gateways over it at the back, an arcade down either side, the road running on out past the rim. */
    private void road() {
        BlockState brick = b(Blocks.END_STONE_BRICKS), chis = b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), kerb = b(Blocks.PURPUR_BLOCK);
        // it runs on past the rim, falling to pieces
        for (int n = 20; n <= 44; n++) {
            double al = n * 0.5;
            for (int c = -7; c <= 7; c++) {
                double ac = c * 0.5;
                int x = (int) Math.round(bx * al - bz * ac), z = (int) Math.round(bz * al + bx * ac);
                if (al > 15 && p.rand(3100 + x * 91 + z * 17) < (al - 15) * 0.13) continue;
                p.set(x, 0, z, Math.abs(ac) > 2.6 ? kerb : p.rand(3101 + x * 7 + z * 53) < 0.25 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : brick);
                p.set(x, -1, z, brick);
                for (int y = 1; y <= 5; y++) p.set(x, y, z, b(Blocks.AIR));
                if (Math.abs(ac) > 2.6 && n % 8 == 4) p.foundation(x, -2, z, brick, 14);
            }
        }
        for (double al : new double[] {11, 17}) {
            boolean broken = al > 12;
            for (int side = -1; side <= 1; side += 2) {
                int x = (int) Math.round(bx * al - bz * 4 * side), z = (int) Math.round(bz * al + bx * 4 * side);
                int h = broken && side > 0 ? 4 : 8;
                column(x, z, 0, h, brick);
                column(x + (int) Math.signum(bx), z + (int) Math.signum(bz), 0, Math.min(h, 3), brick);
                put(x, 4, z, chis);
                if (h == 8) put(x, 9, z, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            }
            for (int c = -8; c <= 8; c++) {
                double ac = c * 0.5;
                if (broken && ac > 0.5) continue;
                int x = (int) Math.round(bx * al - bz * ac), z = (int) Math.round(bz * al + bx * ac);
                put(x, 8, z, brick);
                if (Math.abs(ac) > 2.4) put(x, 7, z, brick);
                if (c == 0) {
                    put(x, 9, z, chis);
                    if (!broken) put(x, 7, z, b(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true));
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) arcade(side, brick, chis, kerb);
    }

    /**
     * One of the two arcades the Long Road ran between: piers, round arches with a lantern under a crown here and there, and a
     * walkway with a parapet on top. A span or two of each has come down, its stones lying under the gap.
     */
    private void arcade(int side, BlockState brick, BlockState chis, BlockState kerb) {
        double out = 11.6, bay = 6, half = 2.1;
        int fallen = (int) (p.rand(3160 + side) * 2) * 2 - 1; // the span short of the core or the one past it
        for (int n = -24; n <= 24; n++)
            for (int c = 0; c <= 4; c++) {
                double al = n * 0.5, deep = c * 0.5, ac = side * (out + deep);
                int x = (int) Math.round(bx * al - bz * ac), z = (int) Math.round(bz * al + bx * ac);
                int span = (int) Math.floor((al + bay * 1.5) / bay) - 1; // -2 .. 2, 0 the middle one
                double in = Math.floorMod((int) Math.round((al + bay * 1.5) * 2), 12) / 2.0 - bay / 2; // from the span's middle
                boolean pier = Math.abs(in) > half;
                boolean gone = Math.abs(span) > 1 || span == fallen;
                double crumble = p.rand(3165 + x * 71 + z * 29);
                if (pier) {
                    int h = gone ? 3 + (int) (crumble * 5) : 8;
                    for (int y = 1; y <= h; y++) column(x, z, y, y, y == 1 || y == 6 ? kerb : crumble < 0.2 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : brick);
                    p.foundation(x, 0, z, brick, 9);
                } else if (gone) {
                    // what came down
                    if (crumble < 0.45 && p.solid(x, 0, z)) put(x, 1, z, crumble < 0.15 ? brick : crumble < 0.3 ? b(ModEndStone.END_COBBLESTONE.get()) : b(Blocks.END_STONE_BRICK_SLAB));
                    continue;
                } else {
                    int spring = 5 + (int) Math.round(Math.sqrt(Math.max(0, half * half - in * in)));
                    for (int y = spring + 1; y <= 8; y++) put(x, y, z, brick);
                    if (Math.abs(in) < 0.3 && c == 2 && lamp(3170 + span + side * 5)) put(x, spring, z, b(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true));
                }
                if (gone) continue;
                put(x, 9, z, kerb);
                if ((c == 0 || c == 4) && crumble < 0.8) put(x, 10, z, Math.abs(in) > 2.6 ? chis : b(Blocks.END_STONE_BRICK_WALL));
            }
    }

    /** Sunken Reliquary: the First's hall, sunk in its own steps: two tiers round the floor and a colonnade lit cyan on them. */
    private void reliquary() {
        BlockState brick = b(Blocks.END_STONE_BRICKS), pillar = b(Blocks.PURPUR_PILLAR), chis = b(ModEndStone.CHISELED_END_STONE_BRICKS.get());
        for (int x = -17; x <= 17; x++)
            for (int z = -17; z <= 17; z++) {
                if (!p.inClip(x, 0, z)) continue;
                double d = Math.hypot(x, z);
                if (d < 10.2 || d > 15.2) continue;
                int h = d < 11.7 ? 1 : 2;
                if (d > 14.2 && p.rand(3200 + x * 19 + z * 301) < 0.35) continue;
                boolean broken = p.patches(x, z, 3.0, 3201) < 0.16;
                BlockState s = p.rand(3202 + x * 3 + z * 77) < 0.22 ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : brick;
                if (kept(x, 1, z)) continue;
                for (int y = 1; y <= h; y++) put(x, y, z, broken && y == h ? b(Blocks.END_STONE_BRICK_SLAB) : s);
                if (!broken && d >= 11.7 && d < 12.4) put(x, h, z, chis);
                p.foundation(x, 0, z, brick, 9);
            }
        int n = 10;
        for (int i = 0; i < n; i++) {
            double a = back + i * Math.PI * 2 / n;
            int[] q = polar(a, 13.4);
            boolean broken = p.rand(3250 + i) < 0.3 && i != 0;
            int h = broken ? 3 + (int) (p.rand(3260 + i) * 3) : 8;
            for (int y = 3; y <= h; y++) put(q[0], y, q[1], pillar);
            if (broken) continue;
            put(q[0], 9, q[1], lamp(3270 + i) ? b(ModTearPond.TEAL_FROGLIGHT.get()) : chis);
            put(q[0], 10, q[1], chis);
            boolean next = !(p.rand(3250 + (i + 1) % n) < 0.3 && (i + 1) % n != 0) && turn(a + Math.PI / n, back + Math.PI) > 0.4;
            if (next && (i < 3 || i > 6)) for (int k = 0; k <= 16; k++) {
                int[] c = polar(a + k / 16.0 * Math.PI * 2 / n, 13.4);
                put(c[0], 10, c[1], brick);
                if (k % 4 == 0) put(c[0], 11, c[1], b(Blocks.END_STONE_BRICK_SLAB));
            }
        }
        // the shrine behind the vault: a tear-cyan pane between two of the columns
        double w = 0.17;
        for (int k = -4; k <= 4; k++) {
            int[] c = polar(back + k * w / 4, 14.4);
            for (int y = 3; y <= 7; y++) put(c[0], y, c[1], Math.abs(k) == 4 || y == 7 || y == 3 ? chis : b(Blocks.CYAN_STAINED_GLASS));
            int[] c2 = polar(back + k * w / 4, 15.4);
            // on a sill, so that they light the pane and cast nothing down the back
            if (Math.abs(k) < 3) for (int y = 3; y <= 6; y++) put(c2[0], y, c2[1], y == 3 ? chis : b(ModTearPond.TEAL_FROGLIGHT.get()));
        }
    }

    /** The Upturned: slabs of island hang the wrong way up over the arena, pillars growing down from them, Upfall crystal everywhere. */
    private void upturned() {
        BlockState stone = b(ModShelf.SUSPENDED_END_STONE.get()), end = b(Blocks.END_STONE), white = b(ModGravity.UPFALL_CRYSTAL.get());
        // thin beams, one a slab: a way up to dodge by, with most of the floor left to fight on (mobs never flip)
        BlockState beam = b(ModGravity.UPFALL_CLUSTER.get()).setValue(UpfallClusterBlock.FACING, Direction.DOWN).setValue(UpfallClusterBlock.NATURAL, true).setValue(UpfallClusterBlock.SPAN, 4);
        for (int i = 0; i < 6; i++) {
            boolean mid = i == 5;
            double a = back + Math.PI + 0.7 + i * (Math.PI * 2 - 1.4) / 4 + (p.rand(3300 + i) - 0.5) * 0.3, r = mid ? 0 : 10.8 + p.rand(3310 + i) * 2.5;
            double size = mid ? 3.6 : 2.6 + p.rand(3320 + i) * 1.8;
            int y0 = mid ? Math.min(top - 3, 11) : 7 + (int) (p.rand(3330 + i) * 4);
            int[] q = polar(a, r);
            int R = (int) Math.ceil(size) + 1;
            for (int dx = -R; dx <= R; dx++)
                for (int dz = -R; dz <= R; dz++) {
                    int x = q[0] + dx, z = q[1] + dz;
                    double d = Math.hypot(dx, dz) + (p.patches(x, z, 2.0, 3340) - 0.5) * 1.6;
                    if (d > size) continue;
                    int up = 1 + (int) Math.round((1 - d / size) * 3.4);
                    for (int y = y0; y < y0 + up; y++) put(x, y, z, y == y0 ? stone : end);
                    double u = p.rand(3350 + i * 7 + x * 31 + z * 531);
                    if (!mid && dx == 1 && dz == 1) put(x, y0 - 1, z, beam);
                    else if (u < 0.13 && d < size - 0.6 && (dx != 0 || dz != 0)) put(x, y0 - 1, z, white);
                }
            // its pillar, standing on the wrong ground
            int len = mid ? 0 : 3 + (int) (p.rand(3360 + i) * 3);
            for (int k = 1; k <= len; k++) put(q[0], y0 - k, q[1], b(Blocks.PURPUR_PILLAR));
            put(q[0], y0 - len - 1, q[1], mid ? white : b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.DOWN));
            if (mid) put(0, y0 - 2, 0, beam);
        }
        for (int i = 0; i < 7; i++) {
            double a = back + 0.45 + i * 0.86;
            int h = 2 + (int) (p.rand(3400 + i) * 4);
            spike(Math.cos(a) * 11.4, Math.sin(a) * 11.4, 0.5 + h * 0.13, h, Math.cos(a) * -0.8, Math.sin(a) * -0.8, white, white, null);
        }
    }
}
