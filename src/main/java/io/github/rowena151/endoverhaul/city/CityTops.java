package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enchant.VoidEnchanting;
import io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Each End City's one Void Altar stands on the roof of its tallest tower (Rowen 2026-12-22: "void altars go in the top
 * of end cities"), four lit posts round it so it shows from below. A Chorus Ladder leads out of the room under it
 * through a hatch, so it can be climbed to as well as flown to. In a Decaying City that one tower stands, and so
 * does the way to it from the city's foot: the houses, towers and bridges it was built onto. They crumble with the rest,
 * but none breaks off or leans, and no hole opens in the towers' steps or the bridges' floors. The tower is chosen as the
 * city is laid out, from its pieces alone; placing writes only inside the chunk being placed.
 */
public final class CityTops {
    private CityTops() {}

    /**
     * The roof of a tower's top, in the piece's own coordinates. {@code altar}: where the altar stands, on the roof. {@code ladder}:
     * the foot of the ladder out through the hatch, against the room's wall and over solid floor. {@code column}: the tower's middle.
     * {@code post}: the height of the four posts round the altar, each with an end rod on it; a wide roof hides more from below.
     */
    record Roof(BlockPos altar, BlockPos ladder, BlockPos column, int post) {
        /** The roof's own layer; the hatch is cut through it. */
        int y() {
            return altar.getY() - 1;
        }
    }

    private static final Roof SLIM = new Roof(new BlockPos(4, 5, 4), new BlockPos(3, 1, 3), new BlockPos(4, 0, 4), 3),
            WIDE = new Roof(new BlockPos(8, 5, 8), new BlockPos(3, 1, 3), new BlockPos(8, 0, 8), 5),
            HALL = new Roof(new BlockPos(10, CityHall.ROOF + 1, 11), CityHall.LADDER, CityHall.COLUMN, 5);

    /** The roof of a tower's top, or null for a piece that is no tower's top. */
    @javax.annotation.Nullable
    static Roof roof(String template) {
        return switch (template) {
            case "tower_top" -> SLIM;
            case "fat_tower_top" -> WIDE;
            case "hall" -> HALL;
            default -> null;
        };
    }

    /** Whether a template is a stretch of tower or bridge, where one hole can cut the way, as against a house. */
    static boolean narrow(String template) {
        return template.startsWith("tower_") || template.startsWith("fat_tower_") || template.startsWith("bridge_");
    }

    /** The boxes of the way to the altar, or only of its towers, its bridges and the stairs inside its houses, for the runtime decay, which works block by block. */
    static List<BoundingBox> sound(List<StructurePiece> pieces, boolean narrowOnly) {
        List<BoundingBox> out = new ArrayList<>();
        for (StructurePiece p : pieces) {
            if (!(p instanceof CityPiece cp) || !cp.endoverhaul$sound()) continue;
            if (!narrowOnly || narrow(name(p))) out.add(p.getBoundingBox());
            else if (p instanceof CityRoomPiece room) out.addAll(room.wayBoxes());
            else if (CityClimb.house(name(p))) out.add(CityClimb.inside(p.getBoundingBox())); // its stairs
        }
        return out;
    }

    /** The boxes of the towers on the way to the altar, with their winding steps. */
    static List<BoundingBox> shafts(List<StructurePiece> pieces) {
        List<BoundingBox> out = new ArrayList<>();
        for (StructurePiece p : pieces) if (p instanceof CityPiece cp && cp.endoverhaul$sound() && name(p).contains("tower_")) out.add(p.getBoundingBox());
        return out;
    }

    static boolean in(List<BoundingBox> boxes, BlockPos q) {
        for (BoundingBox b : boxes) if (b.isInside(q)) return true;
        return false;
    }

    /** What a piece of a city is called: the game's template, or one of the city's own rooms. */
    public static String name(StructurePiece p) {
        return p instanceof TemplateStructurePiece t ? ((TemplateStructurePieceAccessor) t).endoverhaul$templateName() : p instanceof CityRoomPiece r ? r.room().id : "";
    }

    static BlockPos corner(StructurePiece p) {
        return p instanceof CityRoomPiece r ? r.corner() : ((TemplateStructurePiece) p).templatePosition();
    }

    static StructurePlaceSettings settings(StructurePiece p) {
        return p instanceof CityRoomPiece r ? r.settings() : ((TemplateStructurePiece) p).placeSettings();
    }

    /** How high the roof of a tower's top lies, in the world. */
    private static int height(StructurePiece p) {
        return corner(p).getY() + roof(name(p)).y();
    }

    /** Picks the tallest tower's top to hold the altar, and marks the way to it from the city's foot as sound. */
    public static void choose(List<StructurePiece> pieces) {
        if (!EndOverhaulConfig.cityAltars()) return;
        StructurePiece top = null;
        for (StructurePiece p : pieces)
            if (p instanceof CityPiece && roof(name(p)) != null && (top == null || height(p) > height(top))) top = p;
        if (top == null) return;
        ((CityPiece) top).endoverhaul$setHoldsAltar();
        for (CityPiece p = (CityPiece) top; p != null; p = p.endoverhaul$builtOn()) p.endoverhaul$setSound();
        // A bridge's far end, the step into the house it leads to, is built onto the bridge after the house.
        for (StructurePiece p : pieces)
            if (p instanceof CityPiece cp && name(p).equals("bridge_end") && cp.endoverhaul$builtOn() instanceof StructurePiece on
                    && ((CityPiece) on).endoverhaul$sound() && name(on).startsWith("bridge_")) cp.endoverhaul$setSound();
    }

    /**
     * Sets the altar, its lights and the ladder up to it. A Domain City's altar names one enchantment from the
     * allow-list (weighted, rolled from the seed and position); a Decaying City's rune is worn away.
     */
    public static void place(WorldGenLevel level, String template, BlockPos templatePos, StructurePlaceSettings settings, CityState state) {
        Roof roof = roof(template);
        if (roof == null) return;
        BlockPos local = roof.altar(), rung = roof.ladder();
        BlockState ladder = ModChorusWood.CHORUS_LADDER.get().defaultBlockState().setValue(LadderBlock.FACING, settings.getRotation().rotate(Direction.SOUTH));
        for (int y = rung.getY(); y <= roof.y(); y++) set(level, at(templatePos, settings, rung.atY(y)), settings, state, ladder);
        // Moss that a ruin's roof grew before the hatch was cut would lie over it like a lid.
        for (int y = roof.y() + 1; y <= roof.y() + 2; y++) set(level, at(templatePos, settings, rung.atY(y)), settings, state, Blocks.AIR.defaultBlockState());
        boolean ruin = state == CityState.DECAYING;
        int whole = roof.post();
        // One post of a ruin's four always stands whole, lit, so the altar still shows from below.
        int kept = (int) (CityState.roll(level.getSeed(), templatePos.getX(), templatePos.getY(), templatePos.getZ(), 82) * 4), n = 0;
        for (int dx = -2; dx <= 2; dx += 4)
            for (int dz = -2; dz <= 2; dz += 4) {
                BlockPos foot = at(templatePos, settings, local.offset(dx, 0, dz));
                long seed = level.getSeed();
                int x = foot.getX(), y = foot.getY(), z = foot.getZ();
                // In a ruin some have broken off short, and those have lost their lights.
                int height = ruin && n++ != kept ? 1 + (int) (CityState.roll(seed, x, y, z, 80) * whole) : whole;
                for (int i = 0; i < height; i++) {
                    Block stone = !ruin ? Blocks.AMETHYST_BLOCK : CityState.roll(seed, x, y + i, z, 81) < EndOverhaulConfig.cityCrumble() ? ModCities.CRUMBLED_PURPUR_PILLAR.get() : Blocks.PURPUR_PILLAR;
                    set(level, foot.above(i), settings, state, stone.defaultBlockState());
                }
                if (height == whole) set(level, foot.above(height), settings, state, Blocks.END_ROD.defaultBlockState());
            }
        BlockPos at = at(templatePos, settings, local);
        if (!set(level, at, settings, state, ModEnchanting.VOID_ALTAR.get().defaultBlockState())) return;
        if (state != CityState.DOMAIN || !(level.getBlockEntity(at) instanceof VoidAltarBlockEntity altar)) return;
        List<Holder<Enchantment>> all = new ArrayList<>();
        int total = 0;
        for (var h : level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getTagOrEmpty(VoidEnchanting.ALLOWED)) {
            all.add(h);
            total += Math.max(1, h.value().getWeight());
        }
        int roll = (int) (CityState.roll(level.getSeed(), at.getX(), at.getY(), at.getZ(), 3) * total);
        for (var h : all) {
            roll -= Math.max(1, h.value().getWeight());
            if (roll < 0) {
                h.unwrapKey().ifPresent(altar::setRune);
                return;
            }
        }
    }

    /** A laid-out city's altar and the ladder up to it, from its foot to the hatch, and the tower's middle at the floor of its top. For checks and tours. */
    public record Spot(BlockPos altar, List<BlockPos> ladder, BlockPos column, BoundingBox top) {}

    /** Where the city made of {@code pieces} has its altar, or null when it has none. */
    @javax.annotation.Nullable
    public static Spot find(List<StructurePiece> pieces) {
        for (StructurePiece p : pieces) {
            if (!(p instanceof CityPiece cp) || !cp.endoverhaul$holdsAltar() || roof(name(p)) == null) continue;
            Roof roof = roof(name(p));
            List<BlockPos> ladder = new ArrayList<>();
            for (int y = roof.ladder().getY(); y <= roof.y(); y++) ladder.add(at(corner(p), settings(p), roof.ladder().atY(y)));
            return new Spot(at(corner(p), settings(p), roof.altar()), ladder, at(corner(p), settings(p), roof.column()), p.getBoundingBox());
        }
        return null;
    }

    static BlockPos at(BlockPos templatePos, StructurePlaceSettings settings, BlockPos local) {
        return templatePos.offset(StructureTemplate.calculateRelativePosition(settings, local));
    }

    /** Sets a block of a city's dressing, in the stone a city in {@code state} is built of ({@link CityStone}). */
    static boolean set(WorldGenLevel level, BlockPos at, StructurePlaceSettings settings, CityState state, BlockState s) {
        BoundingBox box = settings.getBoundingBox();
        return (box == null || box.isInside(at)) && level.setBlock(at, CityStone.of(state, s), 2);
    }
}
