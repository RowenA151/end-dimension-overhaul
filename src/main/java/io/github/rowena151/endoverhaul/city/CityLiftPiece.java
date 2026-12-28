package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.dragon.CrystalTowers;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A gravity lift in an End City (Rowen, 2026-12-22: "sometimes use the gravvity lifts to push you up or out to the boat"),
 * in some cities only. One kind stands on the ground beside the altar's tower and its beam runs up past the roof. The
 * other is built on the end of the bridge an End Ship lies off, in a Domain City: a jetty whose crystal lifts you to the
 * height of the ship's deck, and a mast over the bridge's arch whose crystal lies on its side and carries you across
 * ({@link io.github.rowena151.endoverhaul.gravity.Push}), to set you down on the ship's stern.
 *
 * <p>Laid out with the city from its pieces, the seed and the generator's land height, and only where nothing of the city is
 * in the beam's way; trees, crystals and floating islets keep clear of it ({@link LiftBeams}).
 */
public class CityLiftPiece extends StructurePiece implements CityPiece {
    /** Feet height on a bridge over its template's foot, on an End Ship's stern deck over the ship's, and a beam's to clear the stern's rail. */
    private static final int BRIDGE_FEET = 2, DECK_FEET = 10, MAST = 12;
    /** Where over the stern deck (the ship template's z) the beam sets riders down: the deck runs from 20 to 27. */
    private static final int STERN = 24;
    /** The up beam on a jetty, in {@link UpfallClusterBlock#SPAN_STEP}s: past the middle of the beam that takes over. */
    private static final int JETTY_SPAN = 3;
    /** How far out from the bridge's end the jetty's crystal stands, and how far the jetty reaches. */
    private static final int JETTY_CRYSTAL = 5, JETTY_END = 7;
    /** Blocks out from the tower's roof the lift beside it stands: clear of the eaves by the beam's radius. */
    private static final int BESIDE = 4;

    private final boolean toShip;
    /** Of a tower lift: its crystal's place in the floor. Of a ship lift: the middle of the bridge's end, at its template's foot. */
    private final BlockPos at;
    /** The way to the tower, or out to the ship. */
    private final Direction way;
    private final int span;
    private final CityState state;

    private CityLiftPiece(boolean toShip, BlockPos at, Direction way, int span, CityState state) {
        super(ModCities.LIFT_PIECE.get(), 0, box(toShip, at, way));
        this.toShip = toShip;
        this.at = at;
        this.way = way;
        this.span = span;
        this.state = state;
    }

    public CityLiftPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModCities.LIFT_PIECE.get(), tag);
        toShip = tag.getBoolean("ship");
        at = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        Direction d = Direction.from2DDataValue(tag.getInt("way"));
        way = d;
        span = Math.clamp(tag.getInt("span"), 0, UpfallClusterBlock.SPAN_MAX);
        CityState s = EndCities.read(tag);
        state = s == null ? CityState.DOMAIN : s;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putBoolean("ship", toShip);
        tag.putInt("x", at.getX());
        tag.putInt("y", at.getY());
        tag.putInt("z", at.getZ());
        tag.putInt("way", way.get2DDataValue());
        tag.putInt("span", span);
        EndCities.write(tag, state);
    }

    private static BoundingBox box(boolean toShip, BlockPos at, Direction way) {
        if (!toShip) return new BoundingBox(at.getX() - 2, at.getY() - 6, at.getZ() - 2, at.getX() + 2, at.getY() + 4, at.getZ() + 2);
        Direction side = way.getClockWise();
        return BoundingBox.fromCorners(at.relative(side, -2), at.relative(way, JETTY_END).relative(side, 2).above(MAST + 2));
    }

    @Override
    public CityState endoverhaul$cityState() {
        return state;
    }

    @Override
    public void endoverhaul$setCityState(CityState s) {}

    @Override
    public boolean endoverhaul$holdsAltar() {
        return false;
    }

    /** It outlasts its city's fall: worn, but never broken off from under its crystals. */
    @Override
    public boolean endoverhaul$sound() {
        return true;
    }

    /** Whether this one goes out to the ship (else up the altar's tower). */
    public boolean toShip() {
        return toShip;
    }

    /** The crystal a rider steps up to. */
    public BlockPos foot() {
        return toShip ? at.relative(way, JETTY_CRYSTAL).above(BRIDGE_FEET) : at.above();
    }

    /** The way the tower or the ship lies. */
    public Direction way() {
        return way;
    }

    /** Where the beam on its side lets go, over the ship's stern; null of a tower lift. */
    @Nullable
    public BlockPos end() {
        return toShip ? at.above(MAST).relative(way, 2 + span * UpfallClusterBlock.SPAN_STEP) : null;
    }

    // ---------------------------------------------------------------- laying out

    /** Adds the lifts a city just laid out has. {@link CityTops#choose} has picked the altar's tower. */
    public static void plan(List<StructurePiece> pieces, CityState state, Structure.GenerationContext ctx, Consumer<StructurePiece> add) {
        long seed = ctx.seed();
        List<BoundingBox> taken = new java.util.ArrayList<>(); // by the lifts so far
        for (StructurePiece p : pieces) {
            if (p instanceof CityPiece cp && cp.endoverhaul$holdsAltar()) {
                CityTops.Spot top = CityTops.find(pieces);
                BlockPos a = top.altar();
                CityLiftPiece lift = CityState.roll(seed, a.getX(), a.getY(), a.getZ(), 86) < EndOverhaulConfig.cityTowerLifts() ? upTower(pieces, taken, top, state, ctx) : null;
                if (lift == null) continue;
                add.accept(lift);
                taken.add(lift.getBoundingBox());
                taken.add(lift.beam());
                continue;
            }
            if (!(p instanceof TemplateStructurePiece t)) continue;
            BlockPos q = t.templatePosition();
            CityLiftPiece lift = null;
            // a Decaying City's ship has crashed or is gone
            if (name(t).equals("ship") && state == CityState.DOMAIN && CityState.roll(seed, q.getX(), q.getY(), q.getZ(), 85) < EndOverhaulConfig.cityShipLifts())
                lift = toShip(pieces, taken, t, state);
            if (lift == null) continue;
            add.accept(lift);
            taken.add(lift.getBoundingBox());
            taken.add(lift.beam());
        }
    }

    private static boolean blocked(List<StructurePiece> pieces, List<BoundingBox> taken, BoundingBox b) {
        return pieces.stream().anyMatch(p -> filled(p).intersects(b)) || taken.stream().anyMatch(b::intersects);
    }

    /** A piece's box, a roof's with what may stand on it. */
    static BoundingBox filled(StructurePiece p) {
        BoundingBox b = p.getBoundingBox();
        return p instanceof TemplateStructurePiece t && CityTerraces.roof(name(t)) ? new BoundingBox(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY() + CityTerraces.HEIGHT, b.maxZ()) : b;
    }

    /** What its long beam fills. */
    public BoundingBox beam() {
        int r = (int) Math.ceil(GravityConfig.beamFieldWidth()), reach = span * UpfallClusterBlock.SPAN_STEP;
        BlockPos from = toShip ? at.above(MAST).relative(way, 2) : at.above(), to = toShip ? from.relative(way, reach) : from.above(reach);
        return BoundingBox.fromCorners(from, to).inflatedBy(r);
    }

    /** The lift from the bridge the ship {@code s} lies off, or null when something is in its way. */
    @Nullable
    private static CityLiftPiece toShip(List<StructurePiece> pieces, List<BoundingBox> taken, TemplateStructurePiece s, CityState state) {
        Rotation turn = s.placeSettings().getRotation();
        Direction way = turn.rotate(Direction.NORTH), side = turn.rotate(Direction.EAST);
        for (StructurePiece p : pieces) {
            if (!(p instanceof TemplateStructurePiece e) || !name(e).equals("bridge_end") || e.placeSettings().getRotation() != turn.getRotated(Rotation.CLOCKWISE_180)) continue;
            // As the vanilla layout sets them: the bridge's end at x 4 of the bridge, the ship at x -8 to -1 and 61 to 70 blocks out.
            BlockPos d = s.templatePosition().subtract(e.templatePosition());
            int out = d.getX() * way.getStepX() + d.getZ() * way.getStepZ(), over = d.getX() * side.getStepX() + d.getZ() * side.getStepZ();
            if (d.getY() != 0 || out < 61 || out > 70 || over < -12 || over > -5) continue;
            BlockPos at = e.templatePosition().relative(side, -2);
            int span = Math.round((out - STERN - 2) / (float) UpfallClusterBlock.SPAN_STEP);
            if (span > UpfallClusterBlock.SPAN_MAX) return null;
            int r = (int) Math.ceil(GravityConfig.beamFieldWidth());
            BoundingBox jetty = BoundingBox.fromCorners(at.relative(way, 2).relative(side, -r), at.relative(way, JETTY_END).relative(side, r).above(MAST + r));
            BoundingBox beam = BoundingBox.fromCorners(at.relative(way, 2).relative(side, -r).above(MAST - r), at.relative(way, 2 + span * UpfallClusterBlock.SPAN_STEP).relative(side, r).above(MAST + r));
            for (StructurePiece q : pieces)
                if (q != s && q != e && (filled(q).intersects(jetty) || filled(q).intersects(beam))) return null;
            if (taken.stream().anyMatch(b -> b.intersects(jetty) || b.intersects(beam))) return null;
            return new CityLiftPiece(true, at, way, span, state);
        }
        return null;
    }

    /** The lift beside the altar's tower, on the first side of it with ground below and nothing between; null: none. */
    @Nullable
    private static CityLiftPiece upTower(List<StructurePiece> pieces, List<BoundingBox> taken, CityTops.Spot top, CityState state, Structure.GenerationContext ctx) {
        BoundingBox roof = top.top();
        BlockPos q = top.altar(), mid = roof.getCenter();
        int feet = q.getY(), r = (int) Math.ceil(GravityConfig.beamFieldWidth());
        int from = (int) (CityState.roll(ctx.seed(), q.getX(), q.getY(), q.getZ(), 87) * 4);
        ChunkGenerator gen = ctx.chunkGenerator();
        for (int i = 0; i < 12; i++) {
            Direction d = Direction.from2DDataValue((from + i) & 3);
            int half = (d.getAxis() == Direction.Axis.X ? roof.getXSpan() : roof.getZSpan()) / 2, slide = i < 4 ? 0 : i < 8 ? half - 1 : 1 - half;
            BlockPos column = mid.relative(d, half + BESIDE).relative(d.getClockWise(), slide);
            // what shuts the beam's top shuts it out, whatever the ground: asked first, as heights are slow to work out
            BoundingBox upper = new BoundingBox(column.getX() - r, feet - 4, column.getZ() - r, column.getX() + r, feet + 10, column.getZ() + r);
            if (blocked(pieces, taken, upper)) continue;
            int ground = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int h = gen.getFirstOccupiedHeight(column.getX() + dx, column.getZ() + dz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                    ground = Math.min(ground, h);
                    high = Math.max(high, h);
                }
            if (ground < EndOverhaulConfig.cityMinSurface() - 16 || high - ground > 3) continue;
            int span = CrystalTowers.beamSteps(high + 1, feet, UpfallClusterBlock.SPAN_STEP, UpfallClusterBlock.SPAN_MAX, 4);
            if (span == 0) continue;
            BoundingBox beam = new BoundingBox(column.getX() - r, high - 1, column.getZ() - r, column.getX() + r, feet + 10, column.getZ() + r);
            CityLiftPiece lift = new CityLiftPiece(false, column.atY(high), d.getOpposite(), span, state);
            // its footing too, which may reach down to a hall under the city
            if (blocked(pieces, taken, beam) || blocked(pieces, taken, lift.getBoundingBox())) continue;
            return lift;
        }
        return null;
    }

    private static String name(TemplateStructurePiece p) {
        return ((TemplateStructurePieceAccessor) p).endoverhaul$templateName();
    }

    // ---------------------------------------------------------------- building

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos pos, BlockPos pivot) {
        if (toShip) jetty(level, chunk);
        else pad(level, chunk);
    }

    private static final BlockState CRYSTAL = ModGravity.UPFALL_CRYSTAL.get().defaultBlockState();

    private static BlockState cluster(Direction d, int span) {
        return ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, d).setValue(UpfallClusterBlock.NATURAL, true).setValue(UpfallClusterBlock.SPAN, span);
    }

    /** What the city's pillars are made of. */
    private BlockState pillar() {
        return CityStone.of(state, Blocks.PURPUR_PILLAR.defaultBlockState());
    }

    private static BlockState lying(BlockState pillar, Direction along) {
        return pillar.hasProperty(RotatedPillarBlock.AXIS) ? pillar.setValue(RotatedPillarBlock.AXIS, along.getAxis()) : pillar;
    }

    /** The purpur floor with its crystal beside the altar's tower. */
    private void pad(WorldGenLevel level, BoundingBox chunk) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int far = Math.max(Math.abs(dx), Math.abs(dz));
                for (int y = 1; y <= 4; y++) if (far < 2 || y > 1) put(level, chunk, at.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                if (far == 2) continue;
                put(level, chunk, at.offset(dx, 0, dz), dx == 0 && dz == 0 ? CRYSTAL : dx == 0 || dz == 0 ? pillar() : Blocks.PURPUR_BLOCK.defaultBlockState());
                for (int y = 1; y <= 5; y++) put(level, chunk, at.offset(dx, -y, dz), Blocks.END_STONE_BRICKS.defaultBlockState());
            }
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dz = -1; dz <= 1; dz += 2)
                if (state != CityState.DECAYING || CityState.roll(level.getSeed(), at.getX() + dx, at.getY(), at.getZ() + dz, 6) >= EndOverhaulConfig.cityLightsLost())
                    put(level, chunk, at.offset(dx, 1, dz), Blocks.END_ROD.defaultBlockState());
        put(level, chunk, at.above(), cluster(Direction.UP, span));
    }

    /** The jetty past the bridge's end, and the mast over its arch. */
    private void jetty(WorldGenLevel level, BoundingBox chunk) {
        Direction side = way.getClockWise();
        BlockState block = Blocks.PURPUR_BLOCK.defaultBlockState(), pillar = pillar();
        for (int k = 2; k <= JETTY_END; k++)
            for (int s = -2; s <= 2; s++) {
                BlockPos q = at.relative(way, k).relative(side, s);
                boolean rim = Math.abs(s) == 2 || k == JETTY_END;
                Direction in = Math.abs(s) == 2 ? s > 0 ? side.getOpposite() : side : way.getOpposite();
                // as the bridges are made: purpur, their eaves' stairs upside down along the edge
                put(level, chunk, q.above(1), k == JETTY_CRYSTAL && s == 0 ? CRYSTAL : !rim ? block
                        : Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, in).setValue(StairBlock.HALF, Half.TOP));
                if (s == 0 && k < JETTY_END) put(level, chunk, q, lying(pillar, way));
                if (Math.abs(s) == 2 && (k == 2 || k == JETTY_END)) put(level, chunk, q.above(2), Blocks.END_ROD.defaultBlockState());
            }
        put(level, chunk, at.relative(way, JETTY_CRYSTAL).above(BRIDGE_FEET), cluster(Direction.UP, JETTY_SPAN));
        // the mast, up from the arch over the bridge's end, braced on both sides
        BlockPos foot = at.relative(way, 1);
        for (int y = 6; y <= MAST + 1; y++) put(level, chunk, foot.above(y), y == MAST ? CRYSTAL : pillar);
        for (int s = -1; s <= 1; s += 2) {
            put(level, chunk, foot.relative(side, s).above(6), block);
            put(level, chunk, foot.relative(side, s).above(7), Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, s > 0 ? side.getOpposite() : side));
            put(level, chunk, foot.relative(side, s).above(MAST), lying(pillar, side));
        }
        put(level, chunk, foot.above(MAST + 2), Blocks.END_ROD.defaultBlockState());
        put(level, chunk, foot.relative(way).above(MAST), cluster(way, span));
    }

    private void put(WorldGenLevel level, BoundingBox chunk, BlockPos q, BlockState s) {
        if (chunk.isInside(q)) level.setBlock(q, CityStone.of(state, s), 2);
    }
}
