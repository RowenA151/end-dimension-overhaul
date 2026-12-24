package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModQuarry;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A First quarry (w4 ticket C), from its {@link QuarryLayout}: terraces cut down into the island, their faces and
 * floors obsidian (crying obsidian at the Obsidian Wastes' own share for the seeded life) under a lip of the island's
 * End Stone, each bench edged in pale brick and a haul stair of it from the rim to the floor, a lift frame on the rim (a
 * tall mast whose boom still holds a cut block over the pit, its fellow fallen across a terrace), a finished pillar left
 * on its rollers, stacks of cut obsidian, spoil on the rim,
 * Fragment Rubble, a sculk scar on the floor where the First worked, and a Cracked Vault framed in pale brick in
 * the bottom face, facing the stair. One Peeled holds it. Built in code, clipped to each chunk (thread safe).
 */
public class ObsidianQuarryPiece extends BuildPiece {
    /** How far obsidian is laid under a floor down to the island; a site's floors must all meet it within this. */
    static final int FOUNDATION = 6;
    private static final int UP = 18;
    /** The left stone's block: only it and the slung block stand proud of the rim in plain obsidian. */
    private static final BlockState LEFT_STONE = Blocks.OBSIDIAN.defaultBlockState();

    public ObsidianQuarryPiece(BlockPos origin, long seed) {
        super(ModQuarry.QUARRY_PIECE.get(), origin, seed, box(origin));
    }

    public ObsidianQuarryPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModQuarry.QUARRY_PIECE.get(), tag);
    }

    /** Blocks from its middle a quarry may build. */
    static int reach() {
        return QuarryConfig.radius() + 5;
    }

    /** The place a quarry with its middle at {@code o} may build in. */
    static BoundingBox box(BlockPos o) {
        int s = reach(), deep = QuarryConfig.tiersMax() * QuarryConfig.stepHeight() + 8;
        return new BoundingBox(o.getX() - s, o.getY() - deep, o.getZ() - s, o.getX() + s, o.getY() + UP, o.getZ() + s);
    }

    /** The plan, from the piece's seed and the startup config. */
    public QuarryLayout layout() {
        return new QuarryLayout(seed ^ origin.asLong(), QuarryConfig.radius(), QuarryConfig.tiersMin(), QuarryConfig.tiersMax(), QuarryConfig.stepHeight());
    }

    /** Where the vault stands (absolute). */
    public BlockPos vaultPos() {
        QuarryLayout l = layout();
        QuarryLayout.Spot v = l.vault();
        return at(v.x(), -l.maxDepth + 1, v.z());
    }

    /** Whether this quarry keeps a dormant Lift Pad in its floor beside the lift's slung block ({@code quarry.liftPadChance}, seeded). */
    public boolean hasLiftPad() {
        return rand(4200) < QuarryConfig.liftPadChance();
    }

    /** The way the vault faces (toward the stair). */
    public Direction vaultFacing() {
        return facing(layout().dir);
    }

    public BlockPos origin() {
        return origin;
    }

    private static Direction facing(int dir) {
        int[] o = QuarryLayout.DIRS[dir];
        return Direction.fromDelta(o[0], 0, o[1]);
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        QuarryLayout l = layout();
        int span = l.span();
        double life = EndBiomes.potential(EndLattice.forSeed(seed), origin.getX(), origin.getZ());
        double crying = EndOverhaulConfig.obsidianCryingQuiet() + (EndOverhaulConfig.obsidianCryingAlive() - EndOverhaulConfig.obsidianCryingQuiet()) * life;
        int[] o = QuarryLayout.DIRS[l.dir];
        Direction up = facing(l.dir);
        // The cut: clear each column of the pit to its floor, lay the floor, then face every wall it opened.
        for (int x = -span; x <= span; x++)
            for (int z = -span; z <= span; z++) {
                if (!inClip(x, 0, z)) continue;
                int d = l.depth(x, z);
                int g = ground(x, z);
                if (d > 0) {
                    for (int y = -d + 1; y <= Math.min(UP, Math.max(g, 0) + 12); y++)
                        if (!level.getBlockState(at(x, y, z)).isAir()) set(x, y, z, b(Blocks.AIR));
                    set(x, -d, z, floor(l, x, z, d, crying, up, o));
                    foundation(x, -d - 1, z, b(Blocks.OBSIDIAN), FOUNDATION);
                }
                int dn = Math.max(Math.max(l.depth(x + 1, z), l.depth(x - 1, z)), Math.max(l.depth(x, z + 1), l.depth(x, z - 1)));
                if (dn <= d) {
                    if (d == 0 && g != Integer.MIN_VALUE && g >= -2 && l.shape(x, z) < 1.3 && rand(3000 + x * 41 + z) < QuarryConfig.spoilShare())
                        set(x, g, z, rand(3100 + x * 43 + z) < 0.7 ? stone(x, g, z, crying) : b(ModGround.COBBLED_VOID_SLATE.get())); // spoil on the rim
                    continue;
                }
                // A face: under the floor (or the ground's End Stone lip, outside) down to the deeper neighbour's floor.
                int top = d > 0 ? -d - 1 : (g == Integer.MIN_VALUE ? -1 : Math.min(g, 0) - 1);
                for (int y = top; y >= -dn + 1; y--) set(x, y, z, stone(x, y, z, crying));
            }
        vault(l);
        lift(l, crying);
        List<QuarryLayout.Spot> taken = new ArrayList<>();
        taken.add(l.liftPost());
        taken.addAll(leftStone(l, crying));
        for (QuarryLayout.Spot s : l.spots(QuarryConfig.stacks(), 1, taken)) stack(l, s, crying);
        taken.addAll(l.spots(QuarryConfig.stacks(), 1, taken));
        int rubble = (int) Math.round(rand(40) * QuarryConfig.rubble());
        for (QuarryLayout.Spot s : l.spots(rubble, 2, taken)) {
            int d = l.depth(s.x(), s.z());
            if (d > 0 && level.getBlockState(at(s.x(), -d + 1, s.z())).isAir()) set(s.x(), -d + 1, s.z(), b(ModCities.FRAGMENT_RUBBLE.get()));
        }
        sculk(l);
        guard(l);
    }

    /** The ground's top block at relative (x, z), relative y; MIN_VALUE where the column is open void or outside the clip. */
    private int ground(int x, int z) {
        return inClip(x, 0, z) ? groundNear(x, z) : Integer.MIN_VALUE;
    }

    /**
     * {@link #ground} for a column that may lie in a neighbouring chunk (within a chunk of the clip, which world gen may
     * read): it looks through the frame's and the left stone's own blocks, so it reads the same whichever chunk came first.
     */
    private int groundNear(int x, int z) {
        if (!nearClip(x, z, 15)) return Integer.MIN_VALUE;
        BlockPos p = at(x, 0, z);
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1;
        if (y <= level().getMinBuildHeight() + 1) return Integer.MIN_VALUE;
        while (y > level().getMinBuildHeight() + 1 && above(new BlockPos(p.getX(), y, p.getZ()))) y--;
        return y - origin.getY();
    }

    /** Whether the block at {@code p} is nothing of the ground: air, a plant, or a block of what the First stood on the rim. */
    private boolean above(BlockPos p) {
        BlockState s = level().getBlockState(p);
        // the left stone lies on rollers, so there is air a block or two under it (the ground here may be obsidian too)
        if (s.is(LEFT_STONE.getBlock())) return level().getBlockState(p.below()).isAir() || level().getBlockState(p.below(2)).isAir();
        return !s.isSolid() || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.END_STONE_BRICKS) || s.is(ModEndStone.CRACKED_END_STONE_BRICKS.get())
                || s.is(ModEndStone.CHISELED_END_STONE_BRICKS.get()) || s.is(Blocks.END_STONE_BRICK_STAIRS) || s.is(Blocks.END_STONE_BRICK_SLAB);
    }

    /**
     * Cut rock: obsidian, with crying obsidian in weeping streaks down the faces (whole columns, most of their
     * blocks), so that its share of the face matches the biome's without speckling it.
     */
    private BlockState stone(int x, int y, int z, double crying) {
        boolean streak = rand(1000 + x * 131 + z * 7) < crying * 1.25;
        return streak && rand(1050 + x * 131 + y * 17 + z * 7) < 0.8 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.OBSIDIAN);
    }

    /** A worked floor: obsidian with chips of void slate, the haul stair's End Stone Brick steps. */
    private BlockState floor(QuarryLayout l, int x, int z, int d, double crying, Direction up, int[] o) {
        if (l.stair(x, z)) {
            if (l.depth(x + o[0], z + o[1]) == d - 1)
                return Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
            return b(Blocks.END_STONE_BRICKS);
        }
        // Benches read apart from the faces: the floors are worn, chipped with void slate, and weep little.
        double r = rand(2000 + x * 37 + z * 3);
        // The brink of each bench is dressed in pale brick, a clean line that shows how the black pit steps down.
        int deeper = Math.max(Math.max(l.depth(x + 1, z), l.depth(x - 1, z)), Math.max(l.depth(x, z + 1), l.depth(x, z - 1)));
        if (deeper > d) return r < 0.75 ? b(Blocks.END_STONE_BRICKS) : b(ModEndStone.CRACKED_END_STONE_BRICKS.get());
        return r < 0.28 ? b(ModGround.COBBLED_VOID_SLATE.get()) : r < 0.28 + crying * 0.25 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.OBSIDIAN);
    }

    /** The Cracked Vault in the bottom face, framed in pale brick under a carved lintel, two end rods on the floor before it. */
    private void vault(QuarryLayout l) {
        var loot = QuarryConfig.vaultLoot();
        if (loot == null) return;
        QuarryLayout.Spot v = l.vault();
        int[] o = QuarryLayout.DIRS[l.dir];
        int px = -o[1], pz = o[0], y = -l.maxDepth + 1;
        for (int s = -1; s <= 1; s += 2)
            for (int k = 0; k <= 1; k++) set(v.x() + px * s, y + k, v.z() + pz * s, b(Blocks.END_STONE_BRICKS));
        set(v.x(), y + 1, v.z(), b(ModEndStone.CHISELED_END_STONE_BRICKS.get())); // the lintel
        if (inClip(v.x(), y, v.z())) {
            BlockPos p = at(v.x(), y, v.z());
            level().getChunk(p).removeBlockEntity(p);
            set(v.x(), y, v.z(), ModEnchanting.CRACKED_VAULT.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, facing(l.dir)));
            if (level().getBlockEntity(p) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity c) c.setLoot(loot);
        }
        for (int s = -1; s <= 1; s += 2) {
            int x = v.x() + o[0] + px * s * 2, z = v.z() + o[1] + pz * s * 2;
            if (l.depth(x, z) == l.maxDepth && !l.stair(x, z)) set(x, y, z, b(Blocks.END_ROD));
        }
    }

    /**
     * The First's lift frame: a tall mast on the rim with a long boom out over the pit, a cut block still slung from its
     * chain and a counterweight behind; its fellow lies fallen on a terrace. It shows from far off over the pit's lip.
     */
    private void lift(QuarryLayout l, double crying) {
        QuarryLayout.Spot post = l.liftPost();
        int g = groundNear(post.x(), post.z());
        int px = Integer.signum(post.x()), pz = Integer.signum(post.z()); // out from the middle
        if (g != Integer.MIN_VALUE && g > -l.maxDepth) { // on the rim, even where it falls away a little
            int h = QuarryConfig.mastHeight(), boom = QuarryConfig.boomReach(), x0 = post.x(), z0 = post.z(), top = g + h + 1;
            BlockState brick = b(Blocks.END_STONE_BRICKS), stair = Blocks.END_STONE_BRICK_STAIRS.defaultBlockState();
            Direction out = Direction.fromDelta(px, 0, pz);
            foundation(x0, g, z0, brick, FOUNDATION);
            for (int y = 1; y <= h; y++)
                set(x0, g + y, z0, y <= 2 ? brick : y == h ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : b(Blocks.PURPUR_PILLAR));
            // its foot: a stair against each side, never out over the pit
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = x0 + d.getStepX(), z = z0 + d.getStepZ();
                if (l.depth(x, z) > 0) continue;
                set(x, g + 1, z, stair.setValue(StairBlock.FACING, d.getOpposite()));
                foundation(x, g, z, brick, FOUNDATION);
            }
            // the boom, out over the pit and a little way back, thinning to its tip
            for (int k = -3; k <= boom; k++) {
                int x = x0 - px * k, z = z0 - pz * k;
                set(x, top, z, k == boom || k == -3 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : k <= 1 && k >= -1 ? brick
                        : Blocks.END_STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            }
            set(x0, top + 1, z0, Blocks.END_ROD.defaultBlockState());
            // braces under it, either side of the mast
            for (int s = -1; s <= 1; s += 2)
                set(x0 - px * s, top - 1, z0 - pz * s, stair.setValue(StairBlock.FACING, s > 0 ? out : out.getOpposite())
                        .setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
            // the counterweight
            set(x0 + px * 3, top - 1, z0 + pz * 3, b(Blocks.CHAIN));
            set(x0 + px * 3, top - 2, z0 + pz * 3, b(Blocks.OBSIDIAN));
            int cx = x0 - px * boom, cz = z0 - pz * boom, dc = l.depth(cx, cz);
            // the cut block it was lifting: two by two, two high, hung clear of the bench under it
            int slung = Math.max(-dc + 4, top - 5);
            for (int y = top - 1; y > slung; y--) set(cx, y, cz, b(Blocks.CHAIN));
            for (int a = 0; a <= 1; a++)
                for (int c = 0; c <= 1; c++)
                    for (int y = slung - 1; y <= slung; y++)
                        set(cx - px * a + pz * c, y, cz - pz * a + px * c, stone(cx + a, y, cz + c, crying));
            // Now and then the First's own Lift Pad is still set in the floor beside the slung block, dormant (unfed).
            if (hasLiftPad()) {
                QuarryLayout.Spot pad = liftPad(l);
                if (pad != null) set(pad.x(), -l.depth(pad.x(), pad.z()), pad.z(), b(io.github.rowena151.endoverhaul.registry.ModLift.LIFT_PAD.get()));
            }
        }
        // The fallen post: across the outermost terrace on the far side, its end crumbled, a broken chain beside it.
        int[] f = l.fallenSide();
        int[] o = QuarryLayout.DIRS[l.dir];
        int u = 0;
        while (u < l.span() && l.depth(f[0] * u, f[1] * u) > l.step) u++;
        int fx = f[0] * u, fz = f[1] * u, d = l.depth(fx, fz);
        if (d <= 0) return;
        Direction.Axis axis = o[0] != 0 ? Direction.Axis.X : Direction.Axis.Z;
        for (int k = -2; k <= 1; k++) {
            int x = fx + o[0] * k, z = fz + o[1] * k;
            if (l.depth(x, z) != d || l.stair(x, z)) continue;
            Block block = k == -2 ? ModCities.CRUMBLED_PURPUR_PILLAR.get() : k == 1 ? ModGround.VOID_SLATE_BRICKS.get() : Blocks.PURPUR_PILLAR;
            BlockState s = block == ModGround.VOID_SLATE_BRICKS.get() ? b(block) : block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            set(x, -d + 1, z, s);
        }
        for (int k = 2; k <= 3; k++) {
            int x = fx + o[0] * k, z = fz + o[1] * k;
            if (l.depth(x, z) == d && !l.stair(x, z)) set(x, -d + 1, z, b(Blocks.CHAIN).setValue(ChainBlock.AXIS, axis));
        }
    }

    /** Where a quarry's Lift Pad lies: the first pit column in from the boom's tip that is clear of the slung block, or null. */
    private static QuarryLayout.Spot liftPad(QuarryLayout l) {
        QuarryLayout.Spot post = l.liftPost();
        int px = Integer.signum(post.x()), pz = Integer.signum(post.z());
        for (int k = QuarryConfig.boomReach() + 2; k <= QuarryConfig.boomReach() + 6; k++) {
            int x = post.x() - px * k, z = post.z() - pz * k;
            if (l.depth(x, z) > 0 && !l.stair(x, z)) return new QuarryLayout.Spot(x, z, 0);
        }
        return null;
    }

    /**
     * The stone they left: a finished pillar of cut obsidian lying on purpur rollers on the rim behind the vault, one end
     * squared and carved, the other still rough. Returns the spots it takes.
     */
    private List<QuarryLayout.Spot> leftStone(QuarryLayout l, double crying) {
        int[] o = QuarryLayout.DIRS[l.dir];
        int cx = -o[1], cz = o[0], u = 0;
        while (u < l.span() && l.depth(-o[0] * u, -o[1] * u) > 0) u++;
        u += 2;
        List<QuarryLayout.Spot> taken = new ArrayList<>();
        int half = QuarryConfig.leftStoneLength() / 2;
        if (half < 2) return taken;
        for (int k = -half; k <= half; k += 2) taken.add(new QuarryLayout.Spot(-o[0] * u + cx * k, -o[1] * u + cz * k, 0));
        int g = groundNear(-o[0] * u, -o[1] * u);
        if (g == Integer.MIN_VALUE || Math.abs(g) > QuarryConfig.maxStep() + 1) return taken;
        Direction.Axis along = o[0] != 0 ? Direction.Axis.X : Direction.Axis.Z;
        for (int k = -half; k <= half; k++)
            for (int w = 0; w <= 1; w++) {
                int x = -o[0] * (u + w) + cx * k, z = -o[1] * (u + w) + cz * k;
                if (l.depth(x, z) > 0) continue;
                if (Math.abs(k) == half - 1) { // the rollers, on bearers down to the ground
                    set(x, g + 1, z, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along));
                    foundation(x, g, z, b(Blocks.END_STONE_BRICKS), FOUNDATION);
                } else for (int y = g + 1; y <= g + 3; y++) if (inClip(x, y, z) && !level().getBlockState(at(x, y, z)).isAir()) set(x, y, z, b(Blocks.AIR));
                for (int y = 2; y <= 3; y++) {
                    if (k == half && (y == 3 || w == 1)) continue; // the rough end
                    set(x, g + y, z, k == -half ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : k == 1 - half ? b(Blocks.END_STONE_BRICKS) : LEFT_STONE);
                }
            }
        return taken;
    }

    /** A stack of cut obsidian blocks, one to three high on a 1x2 or 2x2 footing, a crying block on top now and then. */
    private void stack(QuarryLayout l, QuarryLayout.Spot s, double crying) {
        int wide = s.roll() < 0.5 ? 1 : 2;
        int[] o = QuarryLayout.DIRS[l.dir];
        for (int a = 0; a <= 1; a++)
            for (int c = 0; c < wide; c++) {
                int x = s.x() + o[0] * a + -o[1] * c, z = s.z() + o[1] * a + o[0] * c;
                if (l.stair(x, z)) continue;
                int d = l.depth(x, z);
                int base = d > 0 ? -d : ground(x, z);
                if (base == Integer.MIN_VALUE || base < -l.maxDepth - 1 || d != l.depth(s.x(), s.z())) continue;
                int h = 1 + (int) (rand(4000 + x * 13 + z * 29) * 3);
                for (int y = 1; y <= h; y++)
                    set(x, base + y, z, y == h && rand(4100 + x * 7 + z) < 0.35 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.OBSIDIAN));
            }
    }

    /** Sculk on the floor where the First worked: a blotch of sculk with veins round it. */
    private void sculk(QuarryLayout l) {
        int r = QuarryConfig.sculkRadius();
        if (r <= 0) return;
        QuarryLayout.Spot c = l.sculk();
        QuarryLayout.Spot pad = hasLiftPad() ? liftPad(l) : null;
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int x = c.x() - r; x <= c.x() + r; x++)
            for (int z = c.z() - r; z <= c.z() + r; z++) {
                int d = l.depth(x, z);
                if (d != l.maxDepth || l.stair(x, z) || pad != null && pad.x() == x && pad.z() == z) continue; // never over the Lift Pad
                double dist = Math.hypot(x - c.x(), z - c.z()) + (rand(5000 + x * 19 + z) - 0.5) * 1.2;
                if (dist < r * 0.6) set(x, -d, z, b(Blocks.SCULK));
                else if (dist < r && rand(5100 + x * 23 + z) < 0.6 && inClip(x, -d + 1, z) && level().getBlockState(at(x, -d + 1, z)).isAir())
                    set(x, -d + 1, z, vein);
            }
    }

    /** One persistent Peeled on the floor, in the chunk that holds its spot. */
    private void guard(QuarryLayout l) {
        if (!QuarryConfig.guard()) return;
        int[] o = QuarryLayout.DIRS[l.dir];
        int x = -o[0] * 2, z = -o[1] * 2;
        if (l.depth(x, z) != l.maxDepth) x = z = 0;
        int y = -l.depth(x, z) + 1;
        if (!inClip(x, y, z)) return;
        var m = ModPeeled.PEELED.get().create(level().getLevel());
        if (m == null) return;
        BlockPos p = at(x, y, z);
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, (float) (rand(6000) * 360), 0);
        m.setPersistenceRequired();
        m.finalizeSpawn(level(), level().getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
        level().addFreshEntityWithPassengers(m);
    }
}
