package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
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
 * End Stone, a haul stair of polished void slate from the rim to the floor, a lift frame on the rim (a standing post
 * whose arm hangs chains over the pit, its fellow fallen across a terrace), stacks of cut obsidian, spoil on the rim,
 * Fragment Rubble, a sculk scar on the floor where the First worked, and a Cracked Vault framed in void slate bricks in
 * the bottom face, facing the stair. One Peeled holds it. Built in code, clipped to each chunk (thread safe).
 */
public class ObsidianQuarryPiece extends BuildPiece {
    /** How far obsidian is laid under a floor down to the island; a site's floors must all meet it within this. */
    static final int FOUNDATION = 6;
    private static final int UP = 14;

    public ObsidianQuarryPiece(BlockPos origin, long seed) {
        super(ModQuarry.QUARRY_PIECE.get(), origin, seed, box(origin));
    }

    public ObsidianQuarryPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModQuarry.QUARRY_PIECE.get(), tag);
    }

    private static BoundingBox box(BlockPos o) {
        int s = QuarryConfig.radius() + 3, deep = QuarryConfig.tiersMax() * QuarryConfig.stepHeight() + 8;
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

    /** Whether this quarry keeps a dormant Lift Pad in its floor under the lift frame's chains ({@code quarry.liftPadChance}, seeded). */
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
        if (!inClip(x, 0, z)) return Integer.MIN_VALUE;
        BlockPos p = at(x, 0, z);
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level(), Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - 1;
        if (y <= level().getMinBuildHeight() + 1) return Integer.MIN_VALUE;
        while (y > level().getMinBuildHeight() + 1 && !level().getBlockState(new BlockPos(p.getX(), y, p.getZ())).isSolid()) y--;
        return y - origin.getY();
    }

    /**
     * Cut rock: obsidian, with crying obsidian in weeping streaks down the faces (whole columns, most of their
     * blocks), so that its share of the face matches the biome's without speckling it.
     */
    private BlockState stone(int x, int y, int z, double crying) {
        boolean streak = rand(1000 + x * 131 + z * 7) < crying * 1.25;
        return streak && rand(1050 + x * 131 + y * 17 + z * 7) < 0.8 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.OBSIDIAN);
    }

    /** A worked floor: obsidian with chips of void slate, the haul stair's polished void slate steps. */
    private BlockState floor(QuarryLayout l, int x, int z, int d, double crying, Direction up, int[] o) {
        if (l.stair(x, z)) {
            if (l.depth(x + o[0], z + o[1]) == d - 1)
                return ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, up);
            return b(ModGround.POLISHED_VOID_SLATE.get());
        }
        // Benches read apart from the faces: the floors are worn, chipped with void slate, and weep little.
        double r = rand(2000 + x * 37 + z * 3);
        // The brink of each bench is dressed in void slate, a clean line that shows how the pit steps down.
        int deeper = Math.max(Math.max(l.depth(x + 1, z), l.depth(x - 1, z)), Math.max(l.depth(x, z + 1), l.depth(x, z - 1)));
        if (deeper > d) return b(r < 0.7 ? ModGround.VOID_SLATE_BRICKS.get() : ModGround.COBBLED_VOID_SLATE.get());
        return r < 0.28 ? b(ModGround.COBBLED_VOID_SLATE.get()) : r < 0.28 + crying * 0.25 ? b(Blocks.CRYING_OBSIDIAN) : b(Blocks.OBSIDIAN);
    }

    /** The Cracked Vault in the bottom face, framed in void slate bricks, two end rods on the floor before it. */
    private void vault(QuarryLayout l) {
        var loot = QuarryConfig.vaultLoot();
        if (loot == null) return;
        QuarryLayout.Spot v = l.vault();
        int[] o = QuarryLayout.DIRS[l.dir];
        int px = -o[1], pz = o[0], y = -l.maxDepth + 1;
        for (int s = -1; s <= 1; s += 2)
            for (int k = 0; k <= 1; k++) set(v.x() + px * s, y + k, v.z() + pz * s, b(ModGround.VOID_SLATE_BRICKS.get()));
        set(v.x(), y + 1, v.z(), b(ModGround.POLISHED_VOID_SLATE.get())); // the lintel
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

    /** The First's lift frame: a standing post on the rim whose arm hangs chains over the pit, and its fellow fallen on a terrace. */
    private void lift(QuarryLayout l, double crying) {
        QuarryLayout.Spot post = l.liftPost();
        int g = ground(post.x(), post.z());
        int px = Integer.signum(post.x()), pz = Integer.signum(post.z()); // out from the middle
        if (g != Integer.MIN_VALUE && g > -l.maxDepth) { // on the rim, even where it falls away a little
            int h = 5;
            set(post.x(), g, post.z(), b(ModGround.POLISHED_VOID_SLATE.get()));
            for (int y = 1; y <= h; y++) set(post.x(), g + y, post.z(), y == 1 ? b(ModGround.VOID_SLATE_BRICKS.get()) : b(Blocks.PURPUR_PILLAR));
            set(post.x(), g + h + 1, post.z(), b(ModGround.VOID_SLATE_BRICKS.get()));
            for (int k = 1; k <= 3; k++) {
                int x = post.x() - px * k, z = post.z() - pz * k;
                set(x, g + h + 1, z, k == 3 ? b(ModGround.VOID_SLATE_BRICKS.get())
                        : ModGround.VOID_SLATE_BRICK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            }
            // A brace under the arm, by the post.
            set(post.x() - px, g + h, post.z() - pz, ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.fromDelta(px, 0, pz)).setValue(StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
            int cx = post.x() - px * 3, cz = post.z() - pz * 3;
            int bottom = Math.max(-l.depth(cx, cz) + 2, g + h - 7);
            for (int y = g + h; y >= bottom; y--) set(cx, y, cz, b(Blocks.CHAIN));
            // Now and then the First's own Lift Pad is still set in the floor under the chains, dormant (unfed).
            int dc = l.depth(cx, cz);
            if (dc > 0 && hasLiftPad()) set(cx, -dc, cz, b(io.github.rowena151.endoverhaul.registry.ModLift.LIFT_PAD.get()));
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
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        for (int x = c.x() - r; x <= c.x() + r; x++)
            for (int z = c.z() - r; z <= c.z() + r; z++) {
                int d = l.depth(x, z);
                if (d != l.maxDepth || l.stair(x, z)) continue;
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
