package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.CrystalTowerConfig;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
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
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * One crystal tower ({@link CrystalTowers}): an obsidian shaft veined with crying obsidian, rooted in the ground by fins
 * on a plinth of void slate, its bedrock top crowned with an End Crystal, and built to be climbed: a caged ladder spire
 * (A), a ruined rune pillar with a spiral stair (B), or a watchtower with a guarded balcony (C). A gravity crystal at its
 * foot carries players up beside it ({@link #lift}). The origin is the
 * pillar's axis at the perch floor's height, so the top stands {@code height} over the perch floor, where the fight and
 * the resummon look for it.
 */
public class EyriePillarPiece extends BuildPiece {
    /** A base this low means the pillar's foot found no ground (it hangs; its sites are on land, so it should not). */
    public static final int UNGROUNDED = -64;
    /** A {@code liftGround} of this means there is no ground for the gravity crystal: the tower has only its ladder or stair. */
    public static final int NO_LIFT = Integer.MIN_VALUE;
    private final int index, radius, height, base, liftGround;
    private final CrystalTowers.Kind kind;
    /** The face toward the perch, {x, z}: the ladder side. */
    private final int[] face;

    public EyriePillarPiece(BlockPos origin, long seed, int index, DragonArena.Pillar p, int base, int liftGround, CrystalTowers.Kind kind) {
        super(ModDragon.EYRIE_PILLAR_PIECE.get(), origin, seed, box(origin, p, base, liftGround));
        this.index = index;
        this.radius = p.radius();
        this.height = p.height();
        this.kind = kind;
        this.face = CrystalTowers.faceTowardPerch(p.dx(), p.dz());
        this.base = base;
        this.liftGround = liftGround;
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
        this.liftGround = tag.getInt("liftGround");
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
        tag.putInt("liftGround", liftGround);
    }

    private static BoundingBox box(BlockPos o, DragonArena.Pillar p, int base, int liftGround) {
        int r = p.radius() + CrystalTowers.LIFT_OUT + 2;
        int low = liftGround == NO_LIFT ? base - 8 : Math.min(base - 8, liftGround - 4);
        return new BoundingBox(o.getX() - r, o.getY() + low, o.getZ() - r, o.getX() + r, o.getY() + p.height() + 5, o.getZ() + r);
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        shaft();
        set(0, height, 0, Blocks.BEDROCK.defaultBlockState()); // the crystal's seat (no fire: climbers stand beside it)
        int[] back = {-face[0], -face[1]};
        switch (kind) {
            case CAGED_LADDER -> {
                landing(face);
                ladder(face, height - 1);
                cage(face);
                lift(face, liftGround, height);
            }
            case RUINED_STAIR -> {
                stair();
                lift(face, liftGround, height);
            }
            case WATCHTOWER -> {
                int mid = balconyAt();
                ladder(face, mid);
                balcony(mid, back);
                landing(back);
                ladderFrom(back, mid + 1, height - 1);
                guards(level, mid);
                cage(back);
                lift(face, liftGround, mid + 1);
                lift(back, mid, height);
            }
        }
        lights();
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

    /** The height of a watchtower's balcony: halfway up from its foot. */
    private int balconyAt() {
        return Math.max(base + 6, (base + 4 + height) / 2);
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
                int cased = rim && grounded ? foot + casing(x, z) : base;
                for (int y = base; y < h; y++) {
                    boolean cry = onVein ? Math.floorMod(y * 7 + index, 11) < 4 : rim && rand(7200 + index * 977 + x * 131 + z * 17 + y * 3) < .04;
                    // a ruined pillar is banded with runes every six blocks, and its top rim is broken
                    boolean band = kind == CrystalTowers.Kind.RUINED_STAIR && rim && Math.floorMod(y - foot, 6) == 5;
                    if (kind == CrystalTowers.Kind.RUINED_STAIR && rim && y == h - 1 && (x != 0 || z != 0)
                            && Math.abs(x) + Math.abs(z) > 1 && rand(7250 + x * 31 + z) < .35) continue;
                    boolean pale = rim && (y >= foot - 4 && y < cased || course(y, foot));
                    set(x, y, z, pale ? masonry(x, y, z) : band ? ModGround.VOID_SLATE_TILES.get().defaultBlockState() : cry ? crying : obsidian);
                }
            }
        BlockState slateBricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        // The collar: pale End Stone Brick corbels under a ring of the same two blocks below the top (a ruined pillar lost it).
        if (kind != CrystalTowers.Kind.RUINED_STAIR) for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 1) * (r + 1) + 1) continue;
                set(x, h - 2, z, masonry(x, h - 2, z));
                set(x, h - 3, z, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState()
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
     * How far up the rim's column (x, z) the builders' End Stone Brick casing still stands: most of the way on some sides,
     * nearly gone on others, stepping down from one to the next, so the foot reads as pale stone worn off a dark core.
     */
    private int casing(int x, int z) {
        int most = Math.min(CrystalTowerConfig.towerCasingHeight(), (height - base - 4) / 3);
        if (most <= 0) return 0;
        double turn = Math.atan2(z, x), at = rand(7800 + index) * Math.PI * 2;
        double side = .5 + .3 * Math.cos(turn - at) + .2 * Math.cos(3 * turn + at);
        return (int) Math.round(side * most + rand(7810 + x * 31 + z) * 2 - 1);
    }

    /**
     * Whether a pale course, two blocks tall, runs round the rim at {@code y}. A ruined pillar has none, so its pale stair
     * stays the one line to follow, and a watchtower none right by its balcony.
     */
    private boolean course(int y, int foot) {
        int every = CrystalTowerConfig.towerCourseSpacing();
        if (every <= 0 || kind == CrystalTowers.Kind.RUINED_STAIR || y <= foot || y >= height - 6) return false;
        if (kind == CrystalTowers.Kind.WATCHTOWER && Math.abs(y - balconyAt()) < 5) return false;
        return Math.floorMod(y - foot, every) >= every - 2;
    }

    /** The towers' pale stone: End Stone Bricks, cracked in places, with a carved one in the middle of each face. */
    private BlockState masonry(int x, int y, int z) {
        if ((x == 0 || z == 0) && Math.floorMod(y, 2) == 0) return ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState();
        return rand(7820 + x * 131 + z * 17 + y * 3) < .22 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
    }

    /**
     * A tower's few lamps, each set into the stone ({@code towerLamps}): Teal Void Froglights under the collar, one a
     * side; a ruined pillar keeps two in its highest rune band. The lamp over the caged crystal is {@link #cage}'s, and the
     * way up is lit by {@link #lift}'s own crystals. On a standing tower also a crenellated parapet round the top with End
     * Rod finials, and an End Rod spike on the cage's roof ({@code towerCrown}).
     */
    private void lights() {
        int r = radius, h = height;
        int[] back = {-face[0], -face[1]};
        BlockState lamp = lamp();
        boolean ruined = kind == CrystalTowers.Kind.RUINED_STAIR;
        if (CrystalTowerConfig.towerLamps()) {
            if (ruined) {
                int[] side = {-face[1], face[0]};
                for (int y = h - 2; y > base + 4; y--) {
                    if (Math.floorMod(y - (base + 4), 6) != 5) continue;
                    set(face[0] * r, y, face[1] * r, lamp);
                    set(side[0] * r, y, side[1] * r, lamp);
                    break;
                }
            } else {
                // in the shaft's rim just under the corbels, one a side
                for (int[] d : new int[][] {{r, 0}, {-r, 0}, {0, r}, {0, -r}}) set(d[0], h - 4, d[1], lamp);
            }
        }
        if (ruined || !CrystalTowerConfig.towerCrown()) return;
        // the parapet: merlons on the top's rim (gaps left where a ladder comes up), End Rods on the four outermost
        BlockState merlon = Blocks.END_STONE_BRICK_WALL.defaultBlockState();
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
                    if (y == 3 && x == 0 && z == 0 && CrystalTowerConfig.towerLamps()) {
                        set(x, height + y, z, lamp()); // hung over the crystal, so the whole cage glows like a lantern
                        continue;
                    }
                    if (Math.abs(x) == 2 && Math.abs(z) == 2) { // slate posts
                        set(x, height + y, z, y == 3 ? ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                                : ModGround.VOID_SLATE_BRICK_WALL.get().defaultBlockState());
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

    /** The column of the ladder on face {@code f}: a block to one side, so the landing and the doorway over it stay clear. */
    private int[] ladderColumn(int[] f) {
        return new int[] {f[0] * (radius + 1) - f[1], f[1] * (radius + 1) + f[0]};
    }

    /** A ladder up face {@code f} from the ground to {@code top}. */
    private void ladder(int[] f, int top) {
        int[] c = ladderColumn(f);
        BlockPos g = ground(c[0], base + 7, c[1]);
        int from = g == null ? base + 4 : Math.max(base, g.getY() - origin.getY() + 1);
        ladderFrom(f, from, top);
    }

    /** A Chorus Ladder on face {@code f} from {@code from} up to {@code top}, against the shaft (it replaces the collar there). */
    private void ladderFrom(int[] f, int from, int top) {
        int[] c = ladderColumn(f);
        BlockState ladder = ladderState(f);
        for (int y = from; y <= top; y++) set(c[0], y, c[1], ladder);
    }

    private static BlockState ladderState(int[] f) {
        Direction facing = Direction.fromDelta(f[0], 0, f[1]);
        return ModChorusWood.CHORUS_LADDER.get().defaultBlockState().setValue(LadderBlock.FACING, facing == null ? Direction.NORTH : facing);
    }

    private static BlockState lamp() {
        return ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState();
    }

    /** The ledge before the cage's doorway on face {@code f}, level with the top, where the lift's riders come down. */
    private void landing(int[] f) {
        BlockState floor = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        BlockState corbel = ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, inwardOf(f[0], f[1])).setValue(StairBlock.HALF, Half.TOP);
        for (int s = -1; s <= 1; s++) {
            for (int k = 1; k <= CrystalTowers.LANDING_OUT; k++) out(f, k, s, height - 1, floor);
            out(f, 2, s, height - 2, corbel);
        }
    }

    /** Sets the block {@code k} out from the shaft's rim on face {@code f} and {@code s} to its side. */
    private void out(int[] f, int k, int s, int y, BlockState state) {
        set(f[0] * (radius + k) - f[1] * s, y, f[1] * (radius + k) + f[0] * s, state);
    }

    /**
     * The way up (Rowen, 2026-12-22: gravity crystals "to shoot up to the top"): an Upfall Cluster pointing up, set on a
     * glowing Upfall Crystal in a slate floor at {@code ground}, out in front of face {@code f}. Its beam runs up beside the
     * tower and ends level with {@code feet}, where its riders coast over and drift down onto the landing.
     */
    private void lift(int[] f, int ground, int feet) {
        if (ground == NO_LIFT || !CrystalTowerConfig.towerLift()) return;
        int steps = CrystalTowers.beamSteps(ground + 1, feet, UpfallClusterBlock.SPAN_STEP, UpfallClusterBlock.SPAN_MAX, 4);
        if (steps == 0) return;
        BlockState bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState(), polished = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        boolean onGround = ground == liftGround;
        for (int k = -1; k <= 1; k++)
            for (int s = -1; s <= 1; s++) {
                boolean mid = k == 0 && s == 0;
                BlockState floor = mid ? ModGravity.UPFALL_CRYSTAL.get().defaultBlockState() : k == 0 || s == 0 ? polished : bricks;
                out(f, CrystalTowers.LIFT_OUT + k, s, ground, floor);
                if (onGround) for (int d = 1; d <= 3; d++) out(f, CrystalTowers.LIFT_OUT + k, s, ground - d, bricks);
            }
        // room to step in, and for the beam's foot where the ground rises beside it
        for (int k = -2; k <= 2; k++)
            for (int s = -2; s <= 2; s++)
                for (int d = Math.abs(k) == 2 || Math.abs(s) == 2 ? 2 : 1; d <= 6; d++)
                    if (Math.abs(k) + Math.abs(s) < 4) out(f, CrystalTowers.LIFT_OUT + k, s, ground + d, Blocks.AIR.defaultBlockState());
        // the way up is lit by Upfall Crystals set into the face beside the beam (a ruin has lost half of them)
        int every = CrystalTowerConfig.liftCrystalSpacing();
        if (every > 0) for (int y = ground + every; y < feet - 5; y += every)
            if (kind != CrystalTowers.Kind.RUINED_STAIR || rand(7700 + y * 7) < .5) out(f, 0, 0, y, ModGravity.UPFALL_CRYSTAL.get().defaultBlockState());
        out(f, CrystalTowers.LIFT_OUT, 0, ground + 1, ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.UP)
                .setValue(UpfallClusterBlock.NATURAL, true).setValue(UpfallClusterBlock.SPAN, steps));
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

    /**
     * The watchtower's balcony at {@code y}: a walkway round the shaft with a parapet, the lower ladder coming up through it,
     * open toward the lower lift, and with a jetty out to the upper lift's crystal on side {@code back}.
     */
    private void balcony(int y, int[] back) {
        int r = radius;
        BlockState floor = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(), wall = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        int[] hatchAt = ladderColumn(face);
        for (int x = -r - 2; x <= r + 2; x++)
            for (int z = -r - 2; z <= r + 2; z++) {
                int d2 = x * x + z * z;
                if (d2 <= r * r + 1 || d2 > (r + 2) * (r + 2) + 1) continue;
                boolean hatch = x == hatchAt[0] && z == hatchAt[1];
                if (!hatch) set(x, y, z, floor);
                // no parapet where the lower lift's riders come in, nor where the jetty leaves
                boolean open = Math.abs(x * face[1]) + Math.abs(z * face[0]) <= 1;
                if (d2 > (r + 1) * (r + 1) + 1 && !open) set(x, y + 1, z, masonry(x, y + 1, z));
            }
        set(hatchAt[0], y, hatchAt[1], ladderState(face)); // the climber steps out onto the walkway
        if (!CrystalTowerConfig.towerLift()) return;
        BlockState brace = ModGround.VOID_SLATE_BRICK_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, inwardOf(back[0], back[1])).setValue(StairBlock.HALF, Half.TOP);
        for (int s = -1; s <= 1; s++) out(back, 3, s, y, floor);
        for (int k = 1; k <= CrystalTowers.LIFT_OUT; k++) out(back, k, 0, y - 1, k == CrystalTowers.LIFT_OUT ? brace : wall);
        for (int k = 1; k <= 3; k++) out(back, k, 0, y - 2, k == 3 ? brace : wall);
        out(back, 1, 0, y - 3, brace);
    }

    /** The balcony's guards: shulkers sat on the walkway either side, so the way round to the upper ladder is fought for. */
    private void guards(WorldGenLevel level, int y) {
        int n = CrystalTowerConfig.watchtowerGuards();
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

    /** As {@link #surface}, but this piece's own plinth, steps and ladders count as air (the same answer in every chunk). */
    private BlockPos ground(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < 48 && own(level().getBlockState(p)); k++) p.move(0, -1, 0);
        return own(level().getBlockState(p)) ? null : p.immutable();
    }

    private static boolean own(BlockState s) {
        return s.isAir() || s.getBlock() instanceof StairBlock || s.is(ModChorusWood.CHORUS_LADDER.get())
                || s.is(ModGravity.UPFALL_CRYSTAL.get()) || s.is(ModGravity.UPFALL_CLUSTER.get())
                || s.is(ModGround.VOID_SLATE_BRICKS.get()) || s.is(ModGround.POLISHED_VOID_SLATE.get());
    }

    /** The surface block of column (x, z) at or below dy, scanning down through air; null if none within reach. */
    private BlockPos surface(int x, int dy, int z) {
        BlockPos.MutableBlockPos p = at(x, dy, z).mutable();
        for (int k = 0; k < 48 && level().getBlockState(p).isAir(); k++) p.move(0, -1, 0);
        return level().getBlockState(p).isAir() ? null : p.immutable();
    }
}
