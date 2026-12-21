package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * One crystal tower ({@link CrystalTowers}): an obsidian shaft veined with crying obsidian, rooted in the ground by fins
 * on a plinth of void slate, its bedrock top crowned with an End Crystal, and built to be climbed: a caged ladder spire
 * (A), a ruined rune pillar with a spiral stair (B), or a watchtower with a guarded balcony (C). The origin is the
 * pillar's axis at the perch floor's height, so the top stands {@code height} over the perch floor, where the fight and
 * the resummon look for it.
 */
public class EyriePillarPiece extends BuildPiece {
    /** A base this low means the pillar's foot found no ground (it hangs; its sites are on land, so it should not). */
    public static final int UNGROUNDED = -64;
    private final int index, radius, height, base;
    private final CrystalTowers.Kind kind;
    /** The face toward the perch, {x, z}: the ladder side. */
    private final int[] face;

    public EyriePillarPiece(BlockPos origin, long seed, int index, DragonArena.Pillar p, int base, CrystalTowers.Kind kind) {
        super(ModDragon.EYRIE_PILLAR_PIECE.get(), origin, seed, box(origin, p.radius(), p.height(), base));
        this.index = index;
        this.radius = p.radius();
        this.height = p.height();
        this.kind = kind;
        this.face = CrystalTowers.faceTowardPerch(p.dx(), p.dz());
        this.base = base;
    }

    public EyriePillarPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModDragon.EYRIE_PILLAR_PIECE.get(), tag);
        this.index = tag.getInt("index");
        this.radius = tag.getInt("radius");
        this.height = tag.getInt("height");
        this.kind = CrystalTowers.Kind.byId(tag.getInt("kind"));
        int[] f = tag.getIntArray("face");
        this.face = f.length == 2 ? f : new int[] {1, 0};
        this.base = tag.getInt("base");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("index", index);
        tag.putInt("radius", radius);
        tag.putInt("height", height);
        tag.putInt("kind", kind.ordinal());
        tag.putIntArray("face", face);
        tag.putInt("base", base);
    }

    private static BoundingBox box(BlockPos o, int radius, int height, int base) {
        int r = radius + 3;
        return new BoundingBox(o.getX() - r, o.getY() + base - 8, o.getZ() - r, o.getX() + r, o.getY() + height + 5, o.getZ() + r);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        shaft();
        set(0, height, 0, Blocks.BEDROCK.defaultBlockState()); // the crystal's seat (no fire: climbers stand beside it)
        int[] back = {-face[0], -face[1]};
        switch (kind) {
            case CAGED_LADDER -> {
                ladder(face, height - 1);
                cage(face);
            }
            case RUINED_STAIR -> stair();
            case WATCHTOWER -> {
                int mid = Math.max(base + 6, (base + 4 + height) / 2); // halfway up from its foot
                ladder(face, mid);
                balcony(mid);
                ladderFrom(back, mid + 1, height - 1);
                guards(level, mid);
                cage(back);
            }
        }
        lights(back);
        if (inClip(0, height + 1, 0)) {
            EndCrystal crystal = EntityType.END_CRYSTAL.create(level.getLevel());
            if (crystal != null) {
                BlockPos at = at(0, height + 1, 0);
                crystal.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
                crystal.setShowBottom(true);
                level.addFreshEntity(crystal);
            }
        }
    }

    private void shaft() {
        int r = radius, h = height;
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState(), crying = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        boolean grounded = base > UNGROUNDED;
        int foot = base + 4;
        int vein = (int) (rand(7100 + index) * 4);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r + 1 || !inClip(x, 0, z)) continue;
                boolean rim = x * x + z * z > (r - 1) * (r - 1) + 1;
                // a vein runs up one face: crying obsidian in broken runs
                boolean onVein = rim && (vein == 0 ? x == r : vein == 1 ? x == -r : vein == 2 ? z == r : z == -r);
                for (int y = base; y < h; y++) {
                    boolean cry = onVein ? Math.floorMod(y * 7 + index, 11) < 4 : rim && rand(7200 + index * 977 + x * 131 + z * 17 + y * 3) < .04;
                    // a ruined pillar is banded with runes every six blocks, and its top rim is broken
                    boolean band = kind == CrystalTowers.Kind.RUINED_STAIR && rim && Math.floorMod(y - foot, 6) == 5;
                    if (kind == CrystalTowers.Kind.RUINED_STAIR && rim && y == h - 1 && (x != 0 || z != 0)
                            && Math.abs(x) + Math.abs(z) > 1 && rand(7250 + x * 31 + z) < .35) continue;
                    set(x, y, z, band ? ModGround.VOID_SLATE_TILES.get().defaultBlockState() : cry ? crying : obsidian);
                }
            }
        BlockState slateBricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        // The collar: void slate brick corbels under a polished ring two blocks below the top (a ruined pillar lost it).
        if (kind != CrystalTowers.Kind.RUINED_STAIR) for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 1) * (r + 1) + 1) continue;
                set(x, h - 2, z, polished);
                set(x, h - 3, z, ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                        .setValue(StairBlock.FACING, inwardOf(x, z)).setValue(StairBlock.HALF, Half.TOP));
            }
        if (!grounded) return;
        // The roots: four fins stepping out from the shaft (one per pillar may be broken off), on a plinth of void slate.
        int finTop = foot + Math.max(3, (h - foot) / 5);
        int broken = rand(7400 + index) < .5 ? (int) (rand(7410 + index) * 4) : -1;
        int d = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            boolean stub = d++ == broken;
            // no fin where a ladder or the stair's foot goes up
            if (dir.getStepX() == face[0] && dir.getStepZ() == face[1]
                    || kind == CrystalTowers.Kind.WATCHTOWER && dir.getStepX() == -face[0] && dir.getStepZ() == -face[1]) continue;
            for (int k = 1; k <= 2; k++) {
                int x = dir.getStepX() * (r + k), z = dir.getStepZ() * (r + k);
                if (!inClip(x, 0, z)) continue;
                BlockPos g = surface(x, foot + 3, z);
                // no fin over a drop: only where the ground is near the pillar's foot
                if (g == null || g.getY() - origin.getY() < foot - 5) continue;
                int top = stub ? foot + 1 : k == 1 ? finTop : foot + 2;
                int from = Math.min(foot, g.getY() - origin.getY() + 1);
                fill(x, from, z, x, top, z, obsidian);
                if (!stub) set(x, top + 1, z, ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, dir.getOpposite()));
            }
        }
        for (int x = -r - 2; x <= r + 2; x++)
            for (int z = -r - 2; z <= r + 2; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 2) * (r + 2) + 1 || !inClip(x, 0, z)) continue;
                BlockPos g = surface(x, foot + 3, z);
                if (g == null) continue;
                int y = g.getY() - origin.getY();
                if (y < foot - 4 || y > foot + 2) continue;
                if (!level().getBlockState(g.above()).isAir()) continue;
                boolean outer = d2 > (r + 1) * (r + 1) + 1;
                if (outer && rand(7500 + x * 31 + z) < .35) continue; // a ragged plinth, not a ring
                set(x, y + 1, z, outer
                        ? ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, inwardOf(x, z))
                        : rand(7300 + x * 31 + z) < .3 ? polished : slateBricks);
            }
    }

    /**
     * What makes a tower read from afar (Dec 21 audit): a band of Teal Void Froglights in the collar and lamps up the
     * climbing face ({@code towerLamps}, every {@code towerLampSpacing}), and on a standing tower a crenellated parapet
     * round the top with End Rod finials and an End Rod spike on the cage's roof ({@code towerCrown}). A ruined pillar
     * keeps only some of its face lamps and no crown, but its two highest rune bands glow at the four points. The cage's glowing corners are set by {@link #cage}.
     */
    private void lights(int[] back) {
        int r = radius, h = height;
        BlockState lamp = io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState();
        boolean ruined = kind == CrystalTowers.Kind.RUINED_STAIR;
        boolean lamps = io.github.rowena151.endoverhaul.config.CrystalTowerConfig.towerLamps();
        if (lamps) {
            // the climbing face: lamps either side of the ladder (or of the stair's foot), set into the rim
            int every = io.github.rowena151.endoverhaul.config.CrystalTowerConfig.towerLampSpacing();
            int[] side = {-face[1], face[0]};
            if (every > 0) for (int y = base + 4 + every; y < h - 3; y += every)
                for (int sgn = -1; sgn <= 1; sgn += 2) {
                    int x = face[0] * r + side[0] * sgn, z = face[1] * r + side[1] * sgn;
                    if (ruined && rand(7700 + y * 7 + sgn) < .5) continue; // a ruin's lamps are half gone
                    if (x * x + z * z > r * r + 1) { x -= face[0]; z -= face[1]; }
                    set(x, y, z, lamp);
                }
            // the collar's band: every other block of its polished ring
            if (!ruined) for (int x = -r - 1; x <= r + 1; x++)
                for (int z = -r - 1; z <= r + 1; z++) {
                    int d2 = x * x + z * z;
                    if (d2 <= r * r + 1 || d2 > (r + 1) * (r + 1) + 1 || Math.floorMod(x + z, 2) != 0) continue;
                    if (x == face[0] * (r + 1) && z == face[1] * (r + 1) || x == back[0] * (r + 1) && z == back[1] * (r + 1)) continue; // the ladders
                    set(x, h - 2, z, lamp);
                }
            // a ruin keeps its two highest rune bands lit at the four points, so its top still reads against the void
            if (ruined) {
                int lit = 0;
                for (int y = h - 2; y > base + 4 && lit < 2; y--) {
                    if (Math.floorMod(y - (base + 4), 6) != 5) continue;
                    lit++;
                    for (int[] d : new int[][] {{r, 0}, {-r, 0}, {0, r}, {0, -r}}) set(d[0], y, d[1], lamp);
                }
            }
        }
        if (ruined || !io.github.rowena151.endoverhaul.config.CrystalTowerConfig.towerCrown()) return;
        // the parapet: merlons on the top's rim (gaps left where a ladder comes up), End Rods on the four outermost
        BlockState merlon = ModGround.VOID_SLATE_BRICK_WALL.get().defaultBlockState();
        BlockState rod = Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                int d2 = x * x + z * z;
                if (d2 > r * r + 1 || d2 <= (r - 1) * (r - 1) + 1 || Math.max(Math.abs(x), Math.abs(z)) <= 2) continue;
                if (Math.abs(x - face[0] * r) + Math.abs(z - face[1] * r) <= 1 || Math.abs(x - back[0] * r) + Math.abs(z - back[1] * r) <= 1) continue;
                if (Math.floorMod(x * 3 + z, 2) != 0) continue;
                set(x, h, z, merlon);
                boolean tip = (x == 0 || z == 0) && Math.max(Math.abs(x), Math.abs(z)) == r;
                if (tip) set(x, h + 1, z, rod);
            }
        set(0, h + 4, 0, rod); // the spike on the cage's roof
    }

    /** A cage round the crystal on the top, one doorway on {@code door}'s side (bars elsewhere, so it is no target from the ground). */
    private void cage(int[] door) {
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean side = Math.abs(x) == 2 || Math.abs(z) == 2;
                    if (y < 2 && x == door[0] * 2 && z == door[1] * 2) continue; // the doorway
                    if (y == 3 && Math.abs(x) == 2 && Math.abs(z) == 2 && io.github.rowena151.endoverhaul.config.CrystalTowerConfig.towerLamps()) {
                        set(x, height + y, z, io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState()); // a glowing corner
                        continue;
                    }
                    if (y == 3 || side) {
                        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                                .setValue(IronBarsBlock.NORTH, z != -2 || y == 3).setValue(IronBarsBlock.SOUTH, z != 2 || y == 3)
                                .setValue(IronBarsBlock.WEST, x != -2 || y == 3).setValue(IronBarsBlock.EAST, x != 2 || y == 3);
                        set(x, height + y, z, bars);
                    }
                }
    }

    /** A ladder up face {@code f} from the ground to {@code top}. */
    private void ladder(int[] f, int top) {
        int lx = f[0] * (radius + 1), lz = f[1] * (radius + 1);
        BlockPos g = surface(lx, base + 7, lz);
        int from = g == null ? base + 4 : Math.max(base, g.getY() - origin.getY() + 1);
        ladderFrom(f, from, top);
    }

    /** A ladder on face {@code f} from {@code from} up to {@code top}, against the shaft (it replaces the collar there). */
    private void ladderFrom(int[] f, int from, int top) {
        int lx = f[0] * (radius + 1), lz = f[1] * (radius + 1);
        Direction facing = Direction.fromDelta(f[0], 0, f[1]);
        if (facing == null) return;
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, facing);
        for (int y = from; y <= top; y++) set(lx, y, lz, ladder);
    }

    /** The ruined pillar's spiral stair, from the ground at its face round and up to the ledge. */
    private void stair() {
        int lx = face[0] * (radius + 1), lz = face[1] * (radius + 1);
        // The ground under the stair's foot, read past this piece's own plinth and steps: the piece is built chunk by chunk
        // and each chunk works the stair out again, so every chunk must find the same foot (or the flights do not meet).
        BlockPos g = ground(lx, base + 7, lz);
        int from = g == null ? base + 4 : Math.max(base, g.getY() - origin.getY() + 1);
        BlockState step = Blocks.END_STONE_BRICK_STAIRS.defaultBlockState();
        for (int[] s : CrystalTowers.spiral(radius, face, from, height - 1, seedFor(7600 + index))) {
            Direction up = Direction.fromDelta(s[3], 0, s[4]);
            if (up == null) up = Direction.NORTH;
            set(s[0], s[1], s[2], step.setValue(StairBlock.FACING, up));
        }
    }

    /** The watchtower's balcony at {@code y}: a walkway round the shaft with a parapet, the ladder coming up through it. */
    private void balcony(int y) {
        int r = radius;
        BlockState floor = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(), wall = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        for (int x = -r - 2; x <= r + 2; x++)
            for (int z = -r - 2; z <= r + 2; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 2) * (r + 2) + 1) continue;
                boolean hatch = x == face[0] * (r + 1) && z == face[1] * (r + 1);
                if (!hatch) set(x, y, z, floor);
                if (d2 > (r + 1) * (r + 1) + 1) set(x, y + 1, z, wall);
            }
        // the hatch's ladder continues up through the floor, so the climber steps out onto the walkway
        Direction facing = Direction.fromDelta(face[0], 0, face[1]);
        if (facing != null) set(face[0] * (r + 1), y, face[1] * (r + 1),
                Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, facing));
    }

    /** The balcony's guards: shulkers sat on the walkway either side, so the way round to the upper ladder is fought for. */
    private void guards(WorldGenLevel level, int y) {
        int n = io.github.rowena151.endoverhaul.config.CrystalTowerConfig.watchtowerGuards();
        int[][] spots = CrystalTowers.guardSpots(radius, face);
        for (int i = 0; i < Math.min(n, spots.length); i++) {
            if (!inClip(spots[i][0], y + 1, spots[i][1])) continue;
            var guard = EntityType.SHULKER.create(level.getLevel());
            if (guard == null) continue;
            BlockPos at = at(spots[i][0], y + 1, spots[i][1]);
            guard.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
            guard.setPersistenceRequired();
            level.addFreshEntity(guard);
        }
    }

    /** A seed for one of this piece's own draws. */
    private long seedFor(int salt) {
        return Double.doubleToLongBits(rand(salt));
    }

    /** The horizontal side facing the axis from (x, z). */
    private static Direction inwardOf(int x, int z) {
        return Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
    }

    /** The surface block of column (x, z) at or below dy, scanning down through air; null if none within reach. */
    /** As {@link #surface}, but this piece's own plinth, steps and ladders count as air (the same answer in every chunk). */
    private BlockPos ground(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < 48 && own(level().getBlockState(p)); k++) p.move(0, -1, 0);
        return own(level().getBlockState(p)) ? null : p.immutable();
    }

    private static boolean own(BlockState s) {
        return s.isAir() || s.getBlock() instanceof StairBlock || s.is(Blocks.LADDER)
                || s.is(ModGround.VOID_SLATE_BRICKS.get()) || s.is(ModGround.POLISHED_VOID_SLATE.get());
    }

    private BlockPos surface(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < 48 && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
        return level().getBlockState(p).isAir() ? null : p.immutable();
    }
}
