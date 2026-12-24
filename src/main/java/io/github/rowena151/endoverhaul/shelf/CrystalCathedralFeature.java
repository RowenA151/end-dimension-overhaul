package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.CathedralConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Crystal Cathedral (Dec 21, rebuilt Dec 23), the Crystal Shelf's landmark: zero or one per patch ({@link CathedralSites}),
 * on the patch's thickest island. The First built it round a crystal that already stood there, to learn to see by it
 * (docs/23): a round hall of pale brick with purpur ribs and tall crystal lights, the great crystal standing in its middle and
 * up through its roof, seats round its foot. They sat too long. Crystal has closed over some of the seats, and one side of
 * the wall has burst where another crystal grew out through it. Outside, a stair on arches winds up to the roof, and on
 * from there round the crystal to its crown, a grown Drift Crystal. Under the roof hangs another, so the buds inside
 * grow (a bud farm's start); the urn in the hall holds the prize.
 *
 * <p>The crystals never read the dragons' life. Built by the chunk holding the middle, which sits 6-9 blocks into it, so every
 * write stays in the chunks next door ({@link #REACH}).
 */
public class CrystalCathedralFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<LootTable> URN_LOOT = ResourceKey.create(Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/crystal_cathedral"));
    /** Farthest the Cathedral writes from its middle, sideways. */
    public static final int REACH = 14;

    public CrystalCathedralFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        var site = CathedralSites.inChunk(l, cx, cz);
        if (site.isEmpty()) return false;
        int x = site.get()[0], z = site.get()[1];
        int top = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        if (top <= level.getMinBuildHeight() + 8 || top + 48 >= level.getMaxBuildHeight()) return false;
        BlockState ground = level.getBlockState(new BlockPos(x, top, z));
        if (!ground.is(Blocks.END_STONE) && !ground.is(ModShelf.SHELF_CRYSTAL.get())) return false;
        // nor into anything that already has its place there
        var built = io.github.rowena151.endoverhaul.patchbiome.PatchLand.built(level, cx, cz);
        var room = new net.minecraft.world.level.levelgen.structure.BoundingBox(x - REACH, top - DEEP, z - REACH, x + REACH, top + 48, z + REACH);
        if (built == null || built.stream().anyMatch(room::intersects)) return false;
        // nor under a hill or an islet too high to cut back (Work.cut)
        for (int dx = -10; dx <= 10; dx++)
            for (int dz = -10; dz <= 10; dz++)
                if (SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) > top + ROOF + CUT) return false;
        // nor where every side falls away: nobody could walk in
        BlockPos at = new BlockPos(x, top, z);
        if (!wayUp(level, at, doorSide(level, at))) return false;
        build(level, RandomSource.create(seed ^ at.asLong()), at);
        return true;
    }

    /** The hall's wall (its middle), the ribs outside it, the stair's outer edge; the roof's height over the ground, and how far down a footing goes. */
    private static final double WALL = 6, RIB = 7, STAIR = 9.2;
    private static final int ROOF = 8, DEEP = 12;
    /** How far a hillside may rise over the roof and still be cut back for it. */
    private static final int CUT = 14;
    /** The great crystal's half width at its foot. */
    private static final double STEM = 2.4;
    /** How far round the hall the stair winds from beside the door, and how far apart the steps up the crystal are. */
    private static final double WIND = Math.toRadians(142), TURN = Math.toRadians(45);

    /** Builds the Cathedral with its hall's floor level with {@code at} (the island's top block). Public for tests. */
    public static void build(WorldGenLevel level, RandomSource r, BlockPos at) {
        new Work(level, r, at, doorSide(level, at)).build();
    }

    /** The side for the door: the way the ground falls away soonest (the open side), but one with no way up to it on foot only if no side has one. */
    private static Direction doorSide(WorldGenLevel level, BlockPos at) {
        Direction door = Direction.NORTH;
        int lowest = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int g = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, at.getX() + d.getStepX() * 11, at.getZ() + d.getStepZ() * 11) + (wayUp(level, at, d) ? 0 : 1000);
            if (g < lowest) {
                lowest = g;
                door = d;
            }
        }
        return door;
    }

    /** How far out from the middle the steps before the door begin, and how far out the ground must still be walkable. */
    private static final int STEPS = 9, WALK = REACH + 4;

    /** Whether someone could walk up to a door on side {@code d}: down its steps ({@link Work#landing}) and on over the ground, never more than a block up or down at a time. */
    private static boolean wayUp(WorldGenLevel level, BlockPos at, Direction d) {
        int h = at.getY();
        for (int out = STEPS; out <= WALK; out++) {
            int g = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, at.getX() + d.getStepX() * out, at.getZ() + d.getStepZ() * out) - 1;
            if (out <= STEPS + 1) g = Math.min(g, h); // cut back for the landing
            if (out <= REACH) g = Math.max(g, out == STEPS ? h : h - 1); // the landing, then a step at a time
            if (Math.abs(g - h) > 1) return false;
            h = g;
        }
        return true;
    }

    /** One Cathedral being built; angles are measured from the door, {@code hand} the way round the stair goes. */
    private static final class Work {
        final WorldGenLevel level;
        final RandomSource r;
        final int x, top, z, hand;
        final Direction door;
        final double doorAngle;
        /** Where the wall has burst: across the hall from the stair. */
        final double burst;
        final BlockState crystal = ModShelf.SHELF_CRYSTAL.get().defaultBlockState(), brick = Blocks.END_STONE_BRICKS.defaultBlockState(), purpur = Blocks.PURPUR_BLOCK.defaultBlockState();

        Work(WorldGenLevel level, RandomSource r, BlockPos at, Direction door) {
            this.level = level;
            this.r = r;
            this.door = door;
            x = at.getX();
            top = at.getY();
            z = at.getZ();
            hand = r.nextBoolean() ? 1 : -1;
            doorAngle = Math.atan2(door.getStepZ(), door.getStepX());
            burst = -Math.toRadians(100 + r.nextInt(30));
        }

        void build() {
            // the great crystal, leaning a little; its foot stands in the hall
            int h = CathedralConfig.spireMin() + r.nextInt(CathedralConfig.spireMax() - CathedralConfig.spireMin() + 1) + ROOF - 2;
            double lean = 0.05 * r.nextDouble(), la = r.nextDouble() * Math.PI * 2, lx = Math.cos(la) * lean, lz = Math.sin(la) * lean;
            cut();
            hall();
            landing();
            stair();
            splays();
            BlockPos tip = spire(level, x + 0.5, top, z + 0.5, h, STEM, lx, lz, crystal), crown = tip.above();
            set(crown, ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true));
            climb(h, lx, lz, crown);
            seats();
            furnish();
            java.util.List<BlockPos> all = new java.util.ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(x - REACH, top - DEEP, z - REACH, x + REACH, crown.getY(), z + REACH))
                if (level.getBlockState(p).is(ModShelf.SHELF_CRYSTAL.get())) all.add(p.immutable());
            CrystalShelfFeature.fit(level, all);
        }

        void set(BlockPos p, BlockState s) {
            level.setBlock(p, s, Block.UPDATE_CLIENTS);
        }

        void set(int dx, int y, int dz, BlockState s) {
            set(new BlockPos(x + dx, top + y, z + dz), s);
        }

        /** The column's bearing from the door, in (-pi, pi], positive the stair's way round. */
        double bearing(int dx, int dz) {
            return Math.toRadians(Mth.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx) - doorAngle))) * hand;
        }

        /** The column {@code d} blocks out at a bearing. */
        BlockPos column(double bearing, double d) {
            double a = doorAngle + bearing * hand;
            return new BlockPos((int) Math.round(Math.cos(a) * d), 0, (int) Math.round(Math.sin(a) * d));
        }

        /** How far bearing {@code b} is from the middle of the nearest of the hall's eight bays, in radians. */
        static double offBay(double b) {
            double bay = Math.PI / 4;
            return Math.abs(b - Math.rint(b / bay) * bay);
        }

        boolean torn(double b, double d, int y) {
            double off = Math.abs(Math.toRadians(Mth.wrapDegrees(Math.toDegrees(b - burst)))) * d;
            // ragged, and wider toward the top
            return off < 1.6 + y * 0.18 + r.nextDouble() * 1.2;
        }

        /** Where it stands against a hill, the hill was cut back for the roof and the stair, in a rough curve. */
        void cut() {
            for (int dx = -10; dx <= 10; dx++)
                for (int dz = -10; dz <= 10; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d >= STAIR + r.nextDouble() * 0.8) continue;
                    for (int y = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) - top; y > ROOF; y--)
                        if (!level.getBlockState(new BlockPos(x + dx, top + y, z + dz)).isAir()) set(dx, y, dz, Blocks.AIR.defaultBlockState());
                }
        }

        /** Footings, floor, wall with its ribs and lights, and the roof the crystal stands up through. */
        void hall() {
            BlockState rib = Blocks.PURPUR_PILLAR.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
            for (int dx = -8; dx <= 8; dx++)
                for (int dz = -8; dz <= 8; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz), b = bearing(dx, dz);
                    if (d >= WALL + 0.5) continue;
                    boolean wall = d >= WALL - 0.5;
                    foot(dx, -1, dz);
                    int side = Math.abs(dx * door.getStepZ() - dz * door.getStepX());
                    boolean way = dx * door.getStepX() + dz * door.getStepZ() > 0 && side <= 1;
                    // a paved floor, a purpur ring in it round the seats
                    set(dx, 0, dz, d >= 3.5 && d < 4.4 || wall ? purpur : worn());
                    boolean open = wall && !way && offBay(b) * d < 1.5, middle = offBay(b) * d < 0.5;
                    for (int y = 1; y < ROOF; y++) {
                        BlockState s = air;
                        if (wall && !(way && y <= 3) && !torn(b, d, y))
                            s = open && y >= 2 && y <= (middle ? 6 : 5) ? crystal : way && y == 4 ? purpur : worn();
                        set(dx, y, dz, s);
                    }
                    if (d > 3.4 && torn(b, d, ROOF)) {
                        set(dx, ROOF, dz, air);
                        continue;
                    }
                    set(dx, ROOF, dz, d < 3.4 && d >= STEM ? purpur : worn());
                    // the roof rises a little to a collar about the crystal
                    set(dx, ROOF + 1, dz, d < 4.4 && d >= STEM ? Blocks.PURPUR_SLAB.defaultBlockState() : d < 5.4 ? Blocks.END_STONE_BRICK_SLAB.defaultBlockState() : air);
                }
            // two posts beside the door, then the ribs between the bays
            for (int k = 0; k < 8; k++) {
                BlockPos c = column(Math.PI / 8 + k * Math.PI / 4, RIB);
                double b = bearing(c.getX(), c.getZ());
                boolean snapped = Math.abs(Mth.wrapDegrees(Math.toDegrees(b - burst))) < 30;
                int tall = snapped ? 2 + r.nextInt(3) : ROOF;
                foot(c.getX(), 0, c.getZ());
                for (int y = 1; y <= tall; y++) set(c.getX(), y, c.getZ(), rib);
                if (!snapped) set(c.getX(), ROOF + 1, c.getZ(), ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            }
            // what fell out of the burst wall
            for (int i = 0; i < 9; i++) {
                BlockPos c = column(burst + (r.nextDouble() - 0.5) * 0.9, 7.6 + r.nextDouble() * 4);
                int y = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x + c.getX(), z + c.getZ());
                BlockPos under = new BlockPos(x + c.getX(), y - 1, z + c.getZ());
                if (y > top - 4 && y <= top + 2 && level.getBlockState(under.above()).isAir() && level.getBlockState(under).isFaceSturdy(level, under, Direction.UP))
                    set(new BlockPos(x + c.getX(), y, z + c.getZ()), r.nextInt(4) == 0 ? purpur : r.nextBoolean() ? worn() : Blocks.END_STONE_BRICK_SLAB.defaultBlockState());
            }
        }

        BlockState worn() {
            return r.nextFloat() < 0.22F ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : brick;
        }

        /** Brick from {@code y} down to the ground. */
        void foot(int dx, int y, int dz) {
            for (int k = y; k > y - DEEP; k--) {
                BlockState was = level.getBlockState(new BlockPos(x + dx, top + k, z + dz));
                if (k < 0 && !was.isAir() && !was.is(ModShelf.SHELF_CRYSTAL.get())) return;
                set(dx, k, dz, brick);
            }
        }

        /** A paved landing before the door that the stair starts from, and steps from it down to the ground, however far that has fallen. */
        void landing() {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int dx = -10; dx <= 10; dx++)
                for (int dz = -10; dz <= 10; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d < WALL + 0.5 || d >= STAIR || Math.abs(bearing(dx, dz)) > Math.toRadians(32)) continue;
                    if (level.getBlockState(new BlockPos(x + dx, top + 1, z + dz)).is(Blocks.PURPUR_PILLAR)) continue;
                    foot(dx, -1, dz);
                    set(dx, 0, dz, d >= STAIR - 1 ? purpur : worn());
                    for (int y = 1; y <= 4; y++) set(dx, y, dz, air);
                }
            for (int side = -1; side <= 1; side++)
                for (int out = STEPS, down = 0; out <= REACH; out++) {
                    int dx = door.getStepX() * out - door.getStepZ() * side, dz = door.getStepZ() * out + door.getStepX() * side;
                    if (Math.sqrt(dx * dx + dz * dz) < STAIR) continue;
                    if (out <= STEPS + 1) for (int y = 1; y <= 4; y++) set(dx, y - down, dz, air);
                    // over the ground as it lies, and wherever it falls away, a step down
                    if (!level.getBlockState(new BlockPos(x + dx, top - down + 1, z + dz)).isAir()) down--;
                    else if (level.getBlockState(new BlockPos(x + dx, top - down, z + dz)).isAir()) {
                        down++;
                        if (!level.getBlockState(new BlockPos(x + dx, top - down, z + dz)).isAir()) continue; // the ground is that step
                        foot(dx, -down, dz);
                        set(dx, -down, dz, worn());
                    }
                }
        }

        /** The stair outside, on arches: half a block up at a time from beside the door to the roof. */
        void stair() {
            double from = Math.toRadians(24), arch = Math.toRadians(45);
            for (int dx = -10; dx <= 10; dx++)
                for (int dz = -10; dz <= 10; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz), b = bearing(dx, dz);
                    if (d < WALL + 0.5 || d >= STAIR || b < from || b > WIND + 0.12) continue;
                    if (level.getBlockState(new BlockPos(x + dx, top + 1, z + dz)).is(Blocks.PURPUR_PILLAR)) continue;
                    int half = Math.min(2 * ROOF, 1 + (int) ((b - from) / (WIND - 0.1 - from) * 2 * ROOF)), full = half / 2;
                    double p = ((b - from) % arch) / arch;
                    // the underside of an arch: open between piers once there is room to walk under it
                    int under = full - 2 - (int) Math.round(Math.pow(Math.abs(p - 0.5) * 2, 2) * 3);
                    boolean pier = p < 0.16 || p > 0.84 || under < 2;
                    if (pier) foot(dx, 0, dz);
                    for (int y = pier ? 1 : under + 1; y <= full; y++) set(dx, y, dz, d >= STAIR - 1 && y == full ? purpur : worn());
                    if (half % 2 == 1) set(dx, full + 1, dz, (d >= STAIR - 1 ? Blocks.PURPUR_SLAB : Blocks.END_STONE_BRICK_SLAB).defaultBlockState());
                    for (int y = full + half % 2 + 1; y <= full + 4; y++) set(dx, y, dz, Blocks.AIR.defaultBlockState());
                }
        }

        /** Lesser crystals splayed round the hall, clear of the door and the stair; the first has burst out through the wall. */
        void splays() {
            int n = CathedralConfig.splayMin() + r.nextInt(CathedralConfig.splayMax() - CathedralConfig.splayMin() + 1);
            for (int i = 0; i < n; i++) {
                // the open side runs from the stair's end round to the door
                double b = i == 0 ? burst : WIND + 0.45 + (2 * Math.PI - WIND - 1.0) * (i - 0.5) / Math.max(1, n - 1);
                double near = Math.abs(Mth.wrapDegrees(Math.toDegrees(b - burst)));
                if (i > 0 && near < 18) continue;
                double a = doorAngle + b * hand, out = i == 0 ? 4.6 : 8.6, w = i == 0 ? 1.5 : 1.2, tilt = i == 0 ? 0.42 : 0.26;
                int sh = i == 0 ? 15 : 8 + r.nextInt(6);
                double fx = x + 0.5 + Math.cos(a) * out, fz = z + 0.5 + Math.sin(a) * out;
                int fy = i == 0 ? top + 1 : SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, Mth.floor(fx), Mth.floor(fz));
                if (fy < top - 4) continue; // off the island's edge
                spire(level, fx, Math.min(fy, top + 1) - 1, fz, sh, w, Math.cos(a) * tilt, Math.sin(a) * tilt, crystal);
            }
        }

        /** Steps set into the great crystal from the roof to its crown: brick, then Suspended End Stone where the crown's field holds it. */
        void climb(int h, double lx, double lz, BlockPos crown) {
            double field = EndOverhaulConfig.shelfRadius() - 1;
            BlockState tread = Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), hung = ModShelf.SUSPENDED_END_STONE.get().defaultBlockState();
            for (int y = ROOF + 1, s = 0; top + y < crown.getY() - 1; y++, s++) {
                double w = width(y, h), cx = x + 0.5 + lx * y, cz = z + 0.5 + lz * y, a = doorAngle + (WIND + 0.5 + s * TURN) * hand;
                // each tread takes up where the last ends, and is widened outward where the crystal leaves it too little
                int laid = 0;
                for (double out = w; out <= w + 1.3 || laid < 2 && out < w + 3; out += 0.4)
                    for (double side = -TURN / 2; side <= TURN / 2 + 0.01; side += TURN / 4) {
                        BlockPos p = new BlockPos(Mth.floor(cx + Math.cos(a + side) * out), top + y, Mth.floor(cz + Math.sin(a + side) * out));
                        BlockState was = level.getBlockState(p);
                        // the first tread lies in the collar on the roof
                        // and a lesser crystal that leans into the way is cut back
                        if (!was.isAir() && !(was.getBlock() instanceof SlabBlock && y == ROOF + 1) && !(out > w + 0.8 && was.is(crystal.getBlock()))) continue;
                        set(p, p.distSqr(crown) <= field * field ? hung : tread);
                        for (int up = 1; up <= 3 && out > w + 0.8; up++)
                            if (level.getBlockState(p.above(up)).is(crystal.getBlock())) set(p.above(up), Blocks.AIR.defaultBlockState());
                        laid++;
                    }
            }
        }

        /** Seats round the crystal's foot, facing it. Whoever sat in the inner ones is under crystal now; those by the door were left in time. */
        void seats() {
            for (int k = 1; k < 8; k++) {
                double b = k * Math.PI / 4;
                BlockPos c = column(b, 4);
                BlockPos p = new BlockPos(x + c.getX(), top + 1, z + c.getZ());
                if (!level.getBlockState(p).isAir() || k == 4) continue; // the urn stands across from the door
                Direction out = Direction.getNearest(c.getX(), 0, c.getZ());
                boolean grown = k == 3 || k == 5 || (k == 2 || k == 6) && r.nextFloat() < 0.4F;
                set(p, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, out));
                if (!grown) continue;
                set(p, crystal);
                set(p.above(), crystal);
                if (level.getBlockState(p.above(2)).isAir()) set(p.above(2), ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP));
            }
        }

        /** The urn on its stand, the hanging crystal, lights and buds. */
        void furnish() {
            BlockPos c = column(Math.PI, 4), stand = new BlockPos(x + c.getX(), top + 1, z + c.getZ());
            set(stand, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            set(stand.above(), ModEndStone.FIRST_URN.get().defaultBlockState());
            net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, stand.above(), URN_LOOT);
            // over it a grown crystal hangs from the roof: its field grows the buds
            set(new BlockPos(stand.getX(), top + ROOF, stand.getZ()), brick);
            set(new BlockPos(stand.getX(), top + ROOF - 1, stand.getZ()), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true).setValue(DriftCrystalBlock.FACING, Direction.DOWN));
            // lamps let into the floor's ring
            for (int k = 0; k < 4; k++) {
                BlockPos lamp = column(Math.PI / 8 + k * Math.PI / 2, 4);
                set(lamp.getX(), 0, lamp.getZ(), ModTearPond.PALE_FROGLIGHT.get().defaultBlockState());
            }
            // buds on the inner wall and on the great crystal's foot
            double bud = CathedralConfig.budChance() * 0.5;
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -5; dz <= 5; dz++)
                    for (int y = 1; y <= 4; y++) {
                        BlockPos p = new BlockPos(x + dx, top + y, z + dz);
                        if (Math.sqrt(dx * dx + dz * dz) >= WALL - 0.5) continue;
                        for (Direction d : Direction.Plane.HORIZONTAL) {
                            if (!level.getBlockState(p).isAir()) break;
                            BlockState on = level.getBlockState(p.relative(d));
                            if (r.nextDouble() >= bud || !on.isFaceSturdy(level, p.relative(d), d.getOpposite()) || bearingIsWay(dx, dz)) continue;
                            set(p, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, d.getOpposite()));
                        }
                    }
        }

        /** The way in from the door is kept clear. */
        private boolean bearingIsWay(int dx, int dz) {
            return dx * door.getStepX() + dz * door.getStepZ() > 0 && Math.abs(dx * door.getStepZ() - dz * door.getStepX()) <= 1;
        }

        private static double width(int k, int h) {
            return CrystalCathedralFeature.width(k, h, STEM);
        }
    }

    /** A spire's half width {@code k} blocks up of {@code h}, from {@code r0} at its foot. */
    private static double width(int k, int h, double r0) {
        return 0.45 + (r0 - 0.45) * Math.pow(1 - k / (double) h, 1.3);
    }

    /**
     * A tapered crystal spire from (x, y, z), {@code h} high, its half width easing from {@code r0} to under half a
     * block, leaning {@code lx}, {@code lz} per block up; joined face to face where the lean steps over. Returns the top block.
     */
    static BlockPos spire(WorldGenLevel level, double x, int y, double z, int h, double r0, double lx, double lz, BlockState crystal) {
        int lastX = Integer.MIN_VALUE, lastZ = 0;
        BlockPos topBlock = new BlockPos(Mth.floor(x), y, Mth.floor(z));
        for (int k = 0; k < h; k++) {
            double cx = x + lx * k, cz = z + lz * k, w = width(k, h, r0);
            int px = Mth.floor(cx), pz = Mth.floor(cz);
            if (lastX != Integer.MIN_VALUE && (px != lastX || pz != lastZ)) {
                put(level, new BlockPos(px, y + k - 1, pz), crystal);
                put(level, new BlockPos(px, y + k - 1, lastZ), crystal);
            }
            lastX = px;
            lastZ = pz;
            int reach = (int) Math.ceil(w) + 1;
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++) {
                    double ox = px + dx + 0.5 - cx, oz = pz + dz + 0.5 - cz;
                    if ((dx != 0 || dz != 0) && ox * ox + oz * oz > w * w) continue;
                    put(level, new BlockPos(px + dx, y + k, pz + dz), crystal);
                }
            topBlock = new BlockPos(px, y + k, pz);
        }
        return topBlock;
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState s) {
        BlockState was = level.getBlockState(p);
        if (was.isAir() || was.is(Blocks.END_STONE) || was.is(ModShelf.SHELF_CRYSTAL.get()) || was.is(Blocks.END_STONE_BRICKS) || was.is(ModEndStone.CRACKED_END_STONE_BRICKS.get()) || was.is(Blocks.PURPUR_BLOCK))
            level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }
}
