package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.mixin.StructureTemplatePalettesAccessor;
import io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor;
import io.github.rowena151.endoverhaul.registry.ModCities;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * A Decaying City tower's broken top that did not simply vanish (docs/10): it still stands on its stump, leaning out
 * at an angle, or it has toppled and lies beside the tower across a roof, a bridge or the ground, ringed by rubble.
 *
 * <p>The tower's own pieces lose everything above their break as they always did ({@link CityDecayProcessor}); this
 * piece, laid out with the city and placed after all of its pieces, draws the same blocks again tipped by a
 * {@link CityLean}. It is drawn backward: each block of this piece's box (clipped to the chunk being generated) asks
 * which block of the upright top lands on it, from the tower's templates and the seed alone, so each chunk writes
 * only its own blocks, every chunk agrees, and no chunk reads another. Where it came to rest was worked out once,
 * when the city was laid out, from the land's height and the city's other pieces. It only fills open space: nothing
 * of the city is overwritten, and furniture, vaults, markers and shulkers stay with the city's own pieces.
 */
public class CityLeanPiece extends StructurePiece implements CityPiece {
    /** One template piece of the tower: its name (end_city/...), where it was placed and how it was turned. */
    record Part(String name, BlockPos pos, Rotation rotation) {}

    private final List<Part> parts;
    private final List<StructureTemplate> templates;
    private final CityLean lean;
    private final boolean fallen;
    private final long seed;
    private final int baseY;
    /** The height the tower was cut at: from about here up its own pieces leave it out and this piece draws it. */
    private final int cut;
    /** The moved blocks and the tipped top's footprint, worked out on first use (any thread; the same every time). */
    private volatile Moved moved;

    private record Moved(Long2ObjectOpenHashMap<BlockState> blocks, Long2IntOpenHashMap foot, List<Marker> markers) {}

    /** A data marker of the moved top (a shulker's post), where the upright tower held it. */
    record Marker(BlockPos pos, String name) {}

    private CityLeanPiece(List<Part> parts, List<StructureTemplate> templates, CityLean lean, boolean fallen, long seed, int baseY, int cut, BoundingBox box) {
        super(ModCities.LEAN_PIECE.get(), 0, box);
        this.parts = parts;
        this.templates = templates;
        this.lean = lean;
        this.fallen = fallen;
        this.seed = seed;
        this.baseY = baseY;
        this.cut = cut;
    }

    public CityLeanPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModCities.LEAN_PIECE.get(), tag);
        List<Part> ps = new ArrayList<>();
        List<StructureTemplate> ts = new ArrayList<>();
        for (Tag t : tag.getList("parts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Rotation rot;
            try {
                rot = Rotation.valueOf(c.getString("rot"));
            } catch (IllegalArgumentException ex) {
                rot = Rotation.NONE;
            }
            Part p = new Part(c.getString("name"), new BlockPos(c.getInt("x"), c.getInt("y"), c.getInt("z")), rot);
            ps.add(p);
            ts.add(template(ctx.structureTemplateManager(), p.name()));
        }
        this.parts = ps;
        this.templates = ts;
        int dx = tag.getInt("dx"), dz = tag.getInt("dz");
        if (Math.abs(dx) + Math.abs(dz) != 1) dx = 1;
        this.lean = new CityLean(tag.getDouble("px"), tag.getDouble("py"), tag.getDouble("pz"), dx, Math.abs(dx) == 1 ? 0 : dz,
                tag.getDouble("angle"), tag.getInt("drop"));
        this.fallen = tag.getBoolean("fallen");
        this.seed = tag.getLong("seed");
        this.baseY = tag.getInt("base_y");
        this.cut = tag.getInt("cut");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        ListTag list = new ListTag();
        for (Part p : parts) {
            CompoundTag c = new CompoundTag();
            c.putString("name", p.name());
            c.putInt("x", p.pos().getX());
            c.putInt("y", p.pos().getY());
            c.putInt("z", p.pos().getZ());
            c.putString("rot", p.rotation().name());
            list.add(c);
        }
        tag.put("parts", list);
        tag.putDouble("px", lean.px());
        tag.putDouble("py", lean.py());
        tag.putDouble("pz", lean.pz());
        tag.putInt("dx", lean.dx());
        tag.putInt("dz", lean.dz());
        tag.putDouble("angle", lean.angle());
        tag.putInt("drop", lean.drop());
        tag.putBoolean("fallen", fallen);
        tag.putLong("seed", seed);
        tag.putInt("base_y", baseY);
        tag.putInt("cut", cut);
        EndCities.write(tag, CityState.DECAYING);
    }

    @Override
    public CityState endoverhaul$cityState() {
        return CityState.DECAYING;
    }

    @Override
    public void endoverhaul$setCityState(CityState state) {}

    @Override
    public boolean endoverhaul$holdsAltar() {
        return false;
    }

    /** How the top tipped. */
    public CityLean lean() {
        return lean;
    }

    /** Whether this top lies fallen beside its tower (else it leans on its stump). */
    public boolean fallen() {
        return fallen;
    }

    private static StructureTemplate template(StructureTemplateManager manager, String name) {
        return manager.getOrCreate(ResourceLocation.withDefaultNamespace("end_city/" + name));
    }

    // ---------------------------------------------------------------- what moved

    /**
     * Whether a block of a tower cut at {@code cut} is above the cut: the cut is ragged, a block or two up or down
     * from column to column, so the stump's top reads as broken stone. Never with {@link CityPiece#NO_CUT}.
     */
    public static boolean above(long seed, int cut, int x, int y, int z) {
        return cut != CityPiece.NO_CUT && y >= cut + (int) (CityState.roll(seed, x, 0, z, 65) * 3);
    }

    /** What a tower's parts hold at the moment it is cut: the blocks, and the markers (shulkers' posts). */
    private record Upright(Long2ObjectOpenHashMap<BlockState> blocks, List<Marker> markers) {}

    /**
     * The blocks of the tower's parts that {@code keep} picks, as the upright tower held them (later parts over
     * earlier, as they are placed), and the data markers among them. Never a block with data (banners, chests).
     */
    private static Upright upright(List<Part> parts, List<StructureTemplate> templates, java.util.function.BiPredicate<Part, BlockPos> keep) {
        Long2ObjectOpenHashMap<BlockState> out = new Long2ObjectOpenHashMap<>();
        List<Marker> markers = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            var palettes = ((StructureTemplatePalettesAccessor) templates.get(i)).endoverhaul$palettes();
            if (palettes.isEmpty()) continue;
            StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(part.rotation());
            for (var info : palettes.get(0).blocks()) {
                BlockState s = info.state();
                if (s.isAir() || s.is(Blocks.STRUCTURE_VOID) || s.is(Blocks.JIGSAW)) continue;
                BlockPos w = StructureTemplate.calculateRelativePosition(settings, info.pos()).offset(part.pos());
                if (!keep.test(part, w)) continue;
                if (s.is(Blocks.STRUCTURE_BLOCK)) {
                    if (info.nbt() != null && "DATA".equals(info.nbt().getString("mode"))) markers.add(new Marker(w, info.nbt().getString("metadata")));
                    continue;
                }
                if (info.nbt() != null) continue;
                if (s.is(Blocks.LADDER)) s = io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LADDER.get().withPropertiesOf(s);
                out.put(w.asLong(), s.rotate(part.rotation()));
            }
        }
        return new Upright(out, markers);
    }

    /** The blocks a tower cut at {@code cut} lost from its stump: all of its parts' blocks above the cut. */
    private static Upright moving(List<Part> parts, List<StructureTemplate> templates, long seed, int cut) {
        return upright(parts, templates, (p, w) -> above(seed, cut, w.getX(), w.getY(), w.getZ()));
    }

    /** The lowest block of the tipped top in each column it covers (column key: x, z as a BlockPos at y 0). */
    static Long2IntOpenHashMap foot(Long2ObjectOpenHashMap<BlockState> moving, CityLean lean) {
        Long2IntOpenHashMap foot = new Long2IntOpenHashMap();
        foot.defaultReturnValue(Integer.MAX_VALUE);
        for (long k : moving.keySet()) {
            double[] t = lean.forward(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k));
            long col = BlockPos.asLong(CityLean.floor(t[0]), 0, CityLean.floor(t[2]));
            int y = CityLean.floor(t[1]);
            if (y < foot.get(col)) foot.put(col, y);
        }
        return foot;
    }

    private Moved moved() {
        Moved m = moved;
        if (m == null) {
            var up = moving(parts, templates, seed, cut);
            m = new Moved(up.blocks(), foot(up.blocks(), lean), up.markers());
            moved = m;
        }
        return m;
    }

    // ---------------------------------------------------------------- laying out

    /**
     * Adds a leaning or fallen top for each broken tower of a Decaying City just laid out (a share of them by the
     * config; the rest are simply gone). Runs on the structure-start thread: reads only the city's pieces, their
     * templates, the seed and the generator's land height.
     */
    public static void plan(List<StructurePiece> pieces, Structure.GenerationContext ctx, Consumer<StructurePiece> add) {
        if (pieces.isEmpty()) return;
        double leanShare = EndOverhaulConfig.cityLeaningTowers(), fallShare = EndOverhaulConfig.cityFallenTops();
        double collapse = EndOverhaulConfig.cityCollapse();
        if (leanShare <= 0 && fallShare <= 0) return;
        long seed = ctx.seed();
        int baseY = pieces.get(0).getBoundingBox().minY();
        Long2IntOpenHashMap land = new Long2IntOpenHashMap();
        ChunkGenerator gen = ctx.chunkGenerator();
        int floorY = ctx.heightAccessor().getMinBuildHeight();
        Site site = new Site(pieces, seed, baseY, collapse, new ArrayList<>());
        for (StructurePiece p : pieces) {
            if (!(p instanceof TemplateStructurePiece top) || !"tower_top".equals(name(top))) continue;
            if (p instanceof CityPiece cp && cp.endoverhaul$sound()) continue; // the altar's tower stands
            BoundingBox tb = top.getBoundingBox();
            List<Part> parts = new ArrayList<>();
            List<StructureTemplate> temps = new ArrayList<>();
            List<StructurePiece> own = new ArrayList<>();
            BoundingBox stem = null;
            int foot = Integer.MAX_VALUE, sound = Integer.MIN_VALUE; // sound: up to here the tower is on the way to the altar, and stands
            for (StructurePiece q : pieces) {
                if (!(q instanceof TemplateStructurePiece t)) continue;
                String n = name(t);
                BoundingBox b = t.getBoundingBox();
                boolean part = q == top || ("tower_piece".equals(n) || "tower_base".equals(n)) && b.maxY() <= tb.minY() + 1
                        && inside(b.getCenter().getX(), b.getCenter().getZ(), tb);
                if (!part) continue;
                parts.add(new Part(n, t.templatePosition(), t.placeSettings().getRotation()));
                temps.add(t.template());
                own.add(q);
                foot = Math.min(foot, b.minY());
                if (q instanceof CityPiece cp && cp.endoverhaul$sound()) sound = Math.max(sound, b.maxY());
                if ("tower_piece".equals(n)) stem = b;
            }
            if (stem == null) continue;
            // What broke: the blocks over the ruin's break, and all of a top the city lost.
            int stands = sound;
            var broken = upright(parts, temps, (part, w) -> w.getY() > stands && (EndCities.dropsPiece(part.name(), seed, part.pos())
                    || CityRuin.collapsed(seed, baseY, w.getX(), w.getY(), w.getZ(), collapse))).blocks();
            if (broken.size() < 24) continue;
            int low = Integer.MAX_VALUE;
            for (long k : broken.keySet()) low = Math.min(low, BlockPos.getY(k));
            // Never the whole tower: a stump of a few blocks stays. Where the ruin broke it lower than that, what is
            // left over the stump can't lean on it (it would hang in the air), only lie fallen.
            int cut = Math.max(low, foot + 4);
            boolean canLean = cut == low;
            var moving = moving(parts, temps, seed, cut).blocks();
            if (moving.size() < 24) continue;
            BlockPos tp = top.templatePosition();
            double r = CityState.roll(seed, tp.getX(), tp.getY(), tp.getZ(), 60);
            boolean fall = r < fallShare;
            if (!fall && r >= fallShare + leanShare) continue;
            int turn = (int) (CityState.roll(seed, tp.getX(), tp.getY(), tp.getZ(), 61) * 4);
            double tilt = CityState.roll(seed, tp.getX(), tp.getY(), tp.getZ(), 62);
            CityLean chosen = null;
            boolean fell = false;
            // The side it was meant to go first, then the others; a top that can't lie anywhere leans if it can.
            for (int pass = fall ? 0 : 1; pass < 2 && chosen == null; pass++)
                for (int i = 0; i < 4 && chosen == null; i++) {
                    Direction d = Direction.from2DDataValue((turn + i) & 3);
                    int dx = d.getStepX(), dz = d.getStepZ();
                    double px = dx > 0 ? stem.maxX() + 1 : dx < 0 ? stem.minX() : (stem.minX() + stem.maxX() + 1) / 2.0;
                    double pz = dz > 0 ? stem.maxZ() + 1 : dz < 0 ? stem.minZ() : (stem.minZ() + stem.maxZ() + 1) / 2.0;
                    if (pass == 1) {
                        if (!canLean) break;
                        CityLean lean = new CityLean(px, cut, pz, dx, dz, 15 + 13 * tilt, 0);
                        if (site.blocked(moving, lean, own) <= moving.size() / 20) chosen = lean;
                        continue;
                    }
                    CityLean flat = new CityLean(px, cut, pz, dx, dz, 84 + 14 * tilt, 0);
                    Integer drop = rest(moving, flat, site, own, cut, land, gen, ctx, floorY);
                    if (drop == null) continue;
                    CityLean down = new CityLean(px, cut, pz, dx, dz, flat.angle(), drop);
                    // Where it lands, not only where it tipped, must be clear of the rest of the city.
                    if (site.blocked(moving, down, own) > moving.size() / 10) continue;
                    chosen = down;
                    fell = true;
                }
            if (chosen == null) continue;
            for (StructurePiece q : own) if (q instanceof CityPiece cp) cp.endoverhaul$setLeanCut(cut);
            BoundingBox box = bounds(moving, chosen, fell ? 3 : 1);
            site.planned().add(box);
            add.accept(new CityLeanPiece(parts, temps, chosen, fell, seed, baseY, cut, box));
        }
    }

    private static String name(TemplateStructurePiece p) {
        return ((TemplateStructurePieceAccessor) p).endoverhaul$templateName();
    }

    private static boolean inside(int x, int z, BoundingBox b) {
        return x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ();
    }

    /** The city as laid out, for fitting tipped tops into it: its pieces, its ruin, and the tops planned so far. */
    private record Site(List<StructurePiece> pieces, long seed, int baseY, double collapse, List<BoundingBox> planned) {
        /** How high a piece still stands over column (x, z): its box, cut down by the ruin's break; MIN_VALUE if lost. */
        int top(StructurePiece q, int x, int z) {
            if (q instanceof TemplateStructurePiece t && EndCities.dropsPiece(name(t), seed, t.templatePosition())) return Integer.MIN_VALUE;
            int top = q.getBoundingBox().maxY();
            double h = CityRuin.breakHeight(seed, x, z, collapse);
            if (baseY != CityRuin.NO_BASE && h != Double.POSITIVE_INFINITY) top = Math.min(top, baseY + (int) Math.floor(h));
            return top;
        }

        /** How many blocks of a top tipped by {@code lean} would land inside another standing piece, or a top planned before. */
        int blocked(Long2ObjectOpenHashMap<BlockState> moving, CityLean lean, List<StructurePiece> own) {
            int n = 0;
            for (long k : moving.keySet()) {
                double[] t = lean.forward(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k));
                int x = CityLean.floor(t[0]), y = CityLean.floor(t[1]), z = CityLean.floor(t[2]);
                boolean hit = false;
                for (BoundingBox b : planned) hit |= b.isInside(x, y, z);
                for (int i = 0; i < pieces.size() && !hit; i++) {
                    StructurePiece q = pieces.get(i);
                    if (own.contains(q) || !q.getBoundingBox().isInside(x, y, z)) continue;
                    if (q instanceof TemplateStructurePiece tq && "ship".equals(name(tq))) continue;
                    hit = y <= top(q, x, z);
                }
                if (hit) n++;
            }
            return n;
        }
    }

    /**
     * How far a top tipped flat by {@code lean} drops before it rests: onto the highest thing under it (the land, or a
     * lower roof or bridge of the city where it still stands), so nothing of it sinks in. Null when it can't lie that
     * way: it would rest higher than it broke off, or mostly hang over the void.
     */
    @javax.annotation.Nullable
    private static Integer rest(Long2ObjectOpenHashMap<BlockState> moving, CityLean lean, Site site, List<StructurePiece> own,
            int pivotY, Long2IntOpenHashMap land, ChunkGenerator gen, Structure.GenerationContext ctx, int floorY) {
        Long2IntOpenHashMap foot = foot(moving, lean);
        int drop = Integer.MIN_VALUE, held = 0;
        for (var e : foot.long2IntEntrySet()) {
            int x = BlockPos.getX(e.getLongKey()), z = BlockPos.getZ(e.getLongKey());
            long cell = BlockPos.asLong(x & ~1, 0, z & ~1);
            int ground = land.computeIfAbsent(cell, c -> gen.getBaseHeight(x & ~1, z & ~1, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()));
            int support = ground > floorY + 1 ? ground : Integer.MIN_VALUE;
            for (StructurePiece q : site.pieces()) {
                BoundingBox b = q.getBoundingBox();
                if (own.contains(q) || b.maxY() >= pivotY - 1 || !inside(x, z, b)) continue;
                if (q instanceof TemplateStructurePiece t && "ship".equals(name(t))) continue;
                int top = site.top(q, x, z);
                if (top != Integer.MIN_VALUE) support = Math.max(support, top + 1);
            }
            if (support == Integer.MIN_VALUE) continue;
            held++;
            drop = Math.max(drop, support - e.getIntValue());
        }
        if (held * 4 < foot.size() || drop > 0) return null;
        return drop;
    }

    private static BoundingBox bounds(Long2ObjectOpenHashMap<BlockState> moving, CityLean lean, int margin) {
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (long k : moving.keySet()) {
            double[] t = lean.forward(BlockPos.getX(k), BlockPos.getY(k), BlockPos.getZ(k));
            int x = CityLean.floor(t[0]), y = CityLean.floor(t[1]), z = CityLean.floor(t[2]);
            x0 = Math.min(x0, x);
            y0 = Math.min(y0, y);
            z0 = Math.min(z0, z);
            x1 = Math.max(x1, x);
            y1 = Math.max(y1, y);
            z1 = Math.max(z1, z);
        }
        // A block or so of slack for the nearest-block drawing, and room round a fallen top for its rubble.
        return new BoundingBox(x0 - margin - 1, y0 - 2 - margin, z0 - margin - 1, x1 + margin + 1, y1 + 2, z1 + margin + 1);
    }

    // ---------------------------------------------------------------- placing

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox,
            ChunkPos chunkPos, BlockPos pivot) {
        // Only where the city's own pieces decay (a city placed by command outside the End keeps its tops).
        if (level.getLevel().dimension() != net.minecraft.world.level.Level.END) return;
        BoundingBox b = boundingBox;
        int x0 = Math.max(b.minX(), chunkBox.minX()), x1 = Math.min(b.maxX(), chunkBox.maxX());
        int y0 = Math.max(b.minY(), chunkBox.minY()), y1 = Math.min(b.maxY(), chunkBox.maxY());
        int z0 = Math.max(b.minZ(), chunkBox.minZ()), z1 = Math.min(b.maxZ(), chunkBox.maxZ());
        if (x0 > x1 || y0 > y1 || z0 > z1) return;
        Moved m = moved();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = y0; y <= y1; y++) {
                    int[] s = lean.source(x, y, z);
                    BlockState from = m.blocks().get(BlockPos.asLong(s[0], s[1], s[2]));
                    if (from == null) continue;
                    BlockState to = wear(from, s[0], s[1], s[2]);
                    if (to == null) continue;
                    at.set(x, y, z);
                    if (!open(level.getBlockState(at))) continue;
                    level.setBlock(at, to, 2);
                }
        if (fallen) rubble(level, m.foot(), x0, x1, z0, z1, y0, y1);
        // The top's shulkers ride it down (its own pieces leave out the ones above the cut).
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(parts.isEmpty() ? Rotation.NONE : parts.get(0).rotation());
        for (Marker mk : m.markers()) {
            double[] t = lean.forward(mk.pos().getX(), mk.pos().getY(), mk.pos().getZ());
            BlockPos to = BlockPos.containing(t[0], t[1], t[2]);
            if (!chunkBox.isInside(to) || !level.getBlockState(to).isAir()) continue;
            EndCities.decayingMarker(mk.name(), to, level, random, chunkBox, settings);
        }
    }

    /** Open space a tipped block may fill: air, or a plant or the like, never a fluid or the city's own stone. */
    private static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    /**
     * What a block of the top looks like after its fall: harder worn than the stump (more crumbled, more holes, its
     * lights mostly gone), and a fallen one turned with it (pillars lie along the fall, rods point out of it). Null
     * where nothing of it is left.
     */
    @javax.annotation.Nullable
    private BlockState wear(BlockState s, int x, int y, int z) {
        boolean lamp = s.is(Blocks.END_ROD) || s.is(Blocks.MAGENTA_STAINED_GLASS) || s.is(Blocks.MAGENTA_STAINED_GLASS_PANE);
        if (lamp && (fallen && s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)
                || CityRuin.lightLost(seed, baseY, x, y, z, Math.min(1, EndOverhaulConfig.cityLightsLost() * (fallen ? 1.35 : 1.15))))) return null;
        if (fallen && (s.getBlock() instanceof net.minecraft.world.level.block.LadderBlock || s.is(net.minecraft.tags.BlockTags.BANNERS))) return null;
        boolean stone = s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR), trim = s.is(Blocks.PURPUR_STAIRS) || s.is(Blocks.PURPUR_SLAB);
        if (stone || trim) {
            double crumble = Math.min(1, EndOverhaulConfig.cityCrumble() * (fallen ? 2.0 : 1.5));
            double holes = Math.min(1, EndOverhaulConfig.cityHoles() * (fallen ? 1.8 : 1.2));
            switch (CityRuin.fate(seed, baseY, x, y, z, crumble, holes, 0, trim ? EndOverhaulConfig.cityTrimHoles() : 1)) {
                case GONE -> {
                    return null;
                }
                case CRUMBLE -> s = ModCities.crumbledShape(s);
                case KEEP -> {}
            }
        }
        return fallen ? turned(s) : s;
    }

    /** Turns a block's facing and axis the way the top turned as it fell. */
    private BlockState turned(BlockState s) {
        if (s.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis a = s.getValue(BlockStateProperties.AXIS), along = lean.dx() != 0 ? Direction.Axis.X : Direction.Axis.Z;
            if (a == Direction.Axis.Y) s = s.setValue(BlockStateProperties.AXIS, along);
            else if (a == along) s = s.setValue(BlockStateProperties.AXIS, Direction.Axis.Y);
        }
        if (s.hasProperty(BlockStateProperties.FACING)) s = s.setValue(BlockStateProperties.FACING, turn(s.getValue(BlockStateProperties.FACING)));
        if (s.getBlock() instanceof StairBlock && s.hasProperty(StairBlock.FACING)) {
            // Stairs can't face up or down: one that now would is a broken block of stone.
            Direction f = turn(s.getValue(StairBlock.FACING));
            if (f.getAxis() == Direction.Axis.Y) return ModCities.CRUMBLED_PURPUR.get().defaultBlockState();
            s = s.setValue(StairBlock.FACING, f);
        }
        if (s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) != SlabType.DOUBLE)
            return ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        return s;
    }

    private Direction turn(Direction d) {
        Direction along = Direction.fromDelta(lean.dx(), 0, lean.dz());
        if (along == null) return d;
        if (d == Direction.UP) return along;
        if (d == Direction.DOWN) return along.getOpposite();
        if (d == along) return Direction.DOWN;
        if (d == along.getOpposite()) return Direction.UP;
        return d;
    }

    /**
     * Rubble round a fallen top, heaped highest against it: Crumbled Purpur, its slabs and stairs, and Fragment Rubble
     * on top. Lies on the ground (or a roof) of this chunk's own columns, read in this chunk only.
     */
    private void rubble(WorldGenLevel level, Long2IntOpenHashMap foot, int x0, int x1, int z0, int z1, int y0, int y1) {
        BlockState block = ModCities.CRUMBLED_PURPUR.get().defaultBlockState();
        BlockState slab = ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState bits = ModCities.FRAGMENT_RUBBLE.get().defaultBlockState();
        double debris = Math.max(0.2, EndOverhaulConfig.cityDebris());
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                if (foot.containsKey(BlockPos.asLong(x, 0, z))) continue;
                double near = 9;
                int ref = Integer.MAX_VALUE;
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++) {
                        int fy = foot.get(BlockPos.asLong(x + dx, 0, z + dz));
                        if (fy == Integer.MAX_VALUE) continue;
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (d < near) {
                            near = d;
                            ref = fy;
                        }
                    }
                if (near > 3.2) continue;
                double r = CityState.roll(seed, x, 0, z, 63);
                double chance = Math.min(0.95, debris * (near < 1.5 ? 1.5 : near < 2.5 ? 0.85 : 0.35));
                if (r >= chance) continue;
                // The ground beside it: the first sturdy top a little above or below where the top lies.
                int ground = Integer.MIN_VALUE;
                for (int y = Math.min(y1, ref + 3); y >= Math.max(y0, ref - 12); y--) {
                    at.set(x, y, z);
                    BlockState s = level.getBlockState(at);
                    if (s.isAir()) continue;
                    if (s.getFluidState().isEmpty() && s.isFaceSturdy(level, at, Direction.UP) && level.getBlockEntity(at) == null) ground = y;
                    break;
                }
                if (ground == Integer.MIN_VALUE) continue;
                double h = (near < 1.5 ? 2.6 : near < 2.5 ? 1.7 : 1.0) * (0.5 + r / chance);
                int layers = Math.max(1, (int) h);
                for (int i = 1; i <= layers && ground + i <= y1; i++) {
                    at.set(x, ground + i, z);
                    if (!level.getBlockState(at).isAir()) break;
                    boolean last = i == layers;
                    double q = CityState.roll(seed, x, ground + i, z, 64);
                    BlockState put = !last ? block : q < 0.3 ? block : q < 0.6 ? slab : q < 0.82 ? bits
                            : ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue((int) (q * 97) & 3));
                    level.setBlock(at, put, 2);
                }
            }
    }
}
