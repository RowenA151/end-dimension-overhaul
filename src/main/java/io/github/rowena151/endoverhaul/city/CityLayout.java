package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.CityRoomsConfig;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Puts a city's own rooms ({@link CityRoomPiece}) in the places of the game's, once the game has laid the city out and before
 * anything is decided about its towers. From the pieces and the seed alone, on the thread that lays out structures.
 */
public final class CityLayout {
    private CityLayout() {}

    /** Rolls of the seed at the piece a room takes the place of. */
    private static final int HALL = 160, HALL_KIND = 161, HALL_TURN = 162, HOUSE = 165, HOUSE_KIND = 166, LAMP = 167, LAMP_KIND = 168, YARD = 169, YARD_KIND = 173;

    /** What is added once the towers are chosen and everything else lies: its lamp rooms and its yard. Before the lifts, which keep clear of them. */
    public static void add(List<StructurePiece> pieces, CityState state, Structure.GenerationContext ctx, Consumer<StructurePiece> add) {
        lamps(pieces, ctx.chunkPos(), ctx.seed(), state, add);
        yard(pieces, state, ctx, add);
    }

    /** Gives the city its rooms; false: one it should have found no place, so it had better be laid out anew. */
    public static boolean furnish(List<StructurePiece> pieces, StructureTemplateManager templates, long seed, CityState state) {
        boolean all = true;
        // a tower's beam comes up from the middle of the room it stands on, where this one has the head of its stair: the other storey the game has takes its place
        for (int i = 0; i < pieces.size(); i++)
            if (pieces.get(i) instanceof TemplateStructurePiece t && CityTops.name(t).equals("second_floor_2") && carriesTower(pieces, t))
                swap(pieces, i, new EndCityPieces.EndCityPiece(templates, "second_floor_1", t.templatePosition(), t.placeSettings().getRotation(), false));
        for (int i = 0; i < pieces.size(); i++)
            if (pieces.get(i) instanceof TemplateStructurePiece t && CityTops.name(t).equals("fat_tower_top") && roll(seed, t, HALL) < CityRoomsConfig.custodianHall()) all &= hall(pieces, i, t, seed, state);
        for (StructurePiece p : List.copyOf(pieces)) if (p instanceof TemplateStructurePiece t) house(pieces, t, seed, state);
        return all;
    }

    /** Whether a tower stands on the roof right over this storey. */
    private static boolean carriesTower(List<StructurePiece> pieces, StructurePiece storey) {
        for (StructurePiece roof : pieces)
            if (roof instanceof CityPiece r && r.endoverhaul$builtOn() == storey && CityTops.name(roof).equals("second_roof"))
                for (StructurePiece p : pieces) if (p instanceof CityPiece c && c.endoverhaul$builtOn() == roof && CityTops.name(p).equals("tower_base")) return true;
        return false;
    }

    private static double roll(long seed, TemplateStructurePiece t, int salt) {
        BlockPos q = t.templatePosition();
        return CityState.roll(seed, q.getX(), q.getY(), q.getZ(), salt);
    }

    /** The two upper storeys of a house of three made one high room: the workshop in the city's first house, the gallery in one past a bridge. */
    private static void house(List<StructurePiece> pieces, TemplateStructurePiece third, long seed, CityState state) {
        String name = CityTops.name(third);
        CityRoomPiece.Room room = name.equals("third_floor_1") ? CityRoomPiece.Room.WORKSHOP : name.equals("third_floor_2") ? CityRoomPiece.Room.GALLERY : null;
        if (room == null || roll(seed, third, HOUSE) >= (room == CityRoomPiece.Room.WORKSHOP ? CityRoomsConfig.workshop() : CityRoomsConfig.gallery())) return;
        if (!(((CityPiece) third).endoverhaul$builtOn() instanceof StructurePiece second) || !CityTops.name(second).startsWith("second_floor")) return;
        BlockPos corner = third.templatePosition();
        Rotation turn = third.placeSettings().getRotation();
        int fit = 0;
        for (StructurePiece p : pieces) // the tower on its roof, whose shaft comes down into it
            if (CityTops.name(p).equals("tower_base") && ((CityPiece) p).endoverhaul$builtOn() instanceof CityPiece roof && roof.endoverhaul$builtOn() == third)
                for (int i = 0; i < 4; i++) {
                    BlockPos shaft = CityTops.at(CityTops.corner(p), CityTops.settings(p), new BlockPos(3, 0, 3)), at = CityRoomPiece.at(corner, turn, CityHouse.post(i));
                    if (shaft.getX() == at.getX() && shaft.getZ() == at.getZ()) fit = i;
                }
        CityRoomPiece now = new CityRoomPiece(room, (int) (roll(seed, third, HOUSE_KIND) * room.kinds), fit, corner, turn, state);
        swap(pieces, pieces.indexOf(third), now);
        now.endoverhaul$setBuiltOn(((CityPiece) second).endoverhaul$builtOn());
        for (StructurePiece p : pieces) if (p instanceof CityPiece c && c.endoverhaul$builtOn() == second) c.endoverhaul$setBuiltOn(now);
        pieces.remove(second);
    }

    /**
     * What hangs on a city already laid out: a Wick's lamp room round a slim tower, at most one to each, wherever nothing else of the
     * city comes near. In a ruin only on the tower that stands whole.
     */
    static void lamps(List<StructurePiece> pieces, ChunkPos start, long seed, CityState state, Consumer<StructurePiece> add) {
        for (StructurePiece base : pieces) {
            if (!CityTops.name(base).equals("tower_base")) continue;
            for (StructurePiece p = above(pieces, base); p != null; p = above(pieces, p)) {
                StructurePiece over = above(pieces, p);
                if (over == null || !(p instanceof TemplateStructurePiece t) || roll(seed, t, LAMP) >= CityRoomsConfig.lampRoom()) continue;
                if (state == CityState.DECAYING && !((CityPiece) over).endoverhaul$sound()) continue;
                Rotation turn = t.placeSettings().getRotation();
                BlockPos corner = CityTops.at(t.templatePosition(), t.placeSettings(), new BlockPos(-3, 0, -3));
                CityRoomPiece lamp = new CityRoomPiece(CityRoomPiece.Room.LAMP, (int) (roll(seed, t, LAMP_KIND) * CityLampRoom.KINDS), 0, corner, turn, state);
                BlockPos column = CityTops.at(t.templatePosition(), t.placeSettings(), new BlockPos(3, 0, 3));
                BoundingBox round = lamp.getBoundingBox().inflatedBy(1, 0, 1);
                if (!EndCities.withinReach(start, List.of(lamp)) || pieces.stream().anyMatch(q -> !(CityTops.name(q).startsWith("tower_") && q.getBoundingBox().isInside(column.atY(q.getBoundingBox().minY())))
                        && (q.getBoundingBox().intersects(round) || onRoof(q, round, seed, state)))) continue;
                lamp.endoverhaul$setBuiltOn((CityPiece) p);
                if (((CityPiece) p).endoverhaul$sound()) lamp.endoverhaul$setSound();
                add.accept(lamp);
                break;
            }
        }
    }

    private static BlockPos far(BlockPos corner, Rotation turn) {
        return CityRoomPiece.at(corner, turn, new BlockPos(CityYard.WIDE - 1, 0, CityYard.LONG - 1));
    }

    /** Whether anything of the city lies where a yard would, whose footing goes {@code under} down. Its first row lies under the house's eaves. */
    private static boolean meets(List<StructurePiece> pieces, BlockPos corner, Rotation turn, int under) {
        BoundingBox lies = BoundingBox.fromCorners(CityRoomPiece.at(corner, turn, new BlockPos(0, -under, 2)), far(corner, turn).above(CityYard.HIGH));
        return pieces.stream().anyMatch(p -> p.getBoundingBox().intersects(lies));
    }

    /** Whether something stands within {@code box} on this piece's roof ({@link CityTerraces}). */
    private static boolean onRoof(StructurePiece p, BoundingBox box, long seed, CityState state) {
        if (!(p instanceof TemplateStructurePiece t) || !CityTerraces.has(CityTops.name(p))) return false;
        String name = CityTops.name(p);
        for (var part : CityTerraces.plan(seed, name, t.templatePosition(), t.placeSettings(), CityTerraces.kind(seed, name, t.templatePosition()), state == CityState.DECAYING))
            if (box.isInside(CityTops.at(t.templatePosition(), t.placeSettings(), new BlockPos(part.x(), part.y(), part.z())))) return true;
        return false;
    }

    @Nullable
    private static StructurePiece above(List<StructurePiece> pieces, StructurePiece p) {
        for (StructurePiece q : pieces) if (q instanceof CityPiece c && c.endoverhaul$builtOn() == p && CityTops.name(q).startsWith("tower_")) return q;
        return null;
    }

    /** The yard of the Yoked before the door of a city just laid out, where the ground is near enough level for it and nothing lies there. */
    static void yard(List<StructurePiece> pieces, CityState state, Structure.GenerationContext ctx, Consumer<StructurePiece> add) {
        if (pieces.isEmpty() || !(pieces.get(0) instanceof TemplateStructurePiece base) || !CityTops.name(base).equals("base_floor") || roll(ctx.seed(), base, YARD) >= CityRoomsConfig.yokedYard()) return;
        Rotation turn = base.placeSettings().getRotation();
        BlockPos corner = CityTops.at(base.templatePosition(), base.placeSettings(), new BlockPos(-3, 0, 10));
        // what lies there first: how high the ground is takes longer to work out
        if (meets(pieces, corner, turn, 1)) return;
        int low = 0, end = 0;
        for (int z : new int[] {2, 8, 14, 17, CityYard.LONG - 1})
            for (int x : new int[] {1, 5, 10, 14}) {
                if (z > 14 && (x == 1 || x == 14)) continue;
                BlockPos w = CityRoomPiece.at(corner, turn, new BlockPos(x, 0, z));
                int ground = ctx.chunkGenerator().getFirstOccupiedHeight(w.getX(), w.getZ(), Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()) - corner.getY();
                if (ground < 1 - CityYard.UNDER || ground > CityYard.RAMP) return;
                low = Math.min(low, ground);
                if (z == CityYard.LONG - 1) end = x == 5 ? ground : Math.min(end, ground);
            }
        if (end < -CityYard.RAMP) return; // its ramp would end in the air
        int under = 1 - low;
        if (meets(pieces, corner, turn, under) || io.github.rowena151.endoverhaul.worldgen.EyrieGen.onWildNest(ctx.seed(), Math.min(corner.getX(), far(corner, turn).getX()), Math.min(corner.getZ(), far(corner, turn).getZ()),
                Math.max(corner.getX(), far(corner, turn).getX()), Math.max(corner.getZ(), far(corner, turn).getZ()), 2)) return;
        CityRoomPiece yard = new CityRoomPiece(CityRoomPiece.Room.YARD, (int) (roll(ctx.seed(), base, YARD_KIND) * CityYard.KINDS), CityYard.fit(end, under), corner, turn, state);
        if (!EndCities.withinReach(ctx.chunkPos(), List.of(yard))) return;
        yard.endoverhaul$setBuiltOn((CityPiece) base);
        yard.endoverhaul$setSound();
        ((CityPiece) base).endoverhaul$setYard();
        add.accept(yard);
    }

    /** The Custodian's hall on the wide tower, thrown out over whichever side of it is clear. */
    private static boolean hall(List<StructurePiece> pieces, int index, TemplateStructurePiece top, long seed, CityState state) {
        BlockPos column = CityTops.at(top.templatePosition(), top.placeSettings(), new BlockPos(8, 0, 8));
        int kind = (int) (roll(seed, top, HALL_KIND) * CityHall.KINDS), from = (int) (roll(seed, top, HALL_TURN) * 4);
        for (int i = 0; i < 4; i++) {
            Rotation turn = Rotation.values()[(from + i) & 3];
            BlockPos corner = column.subtract(CityRoomPiece.at(BlockPos.ZERO, turn, CityHall.COLUMN));
            if (!clear(pieces, corner, turn, column)) continue;
            // the tower's own ladder, up the corner it has there
            BlockPos rung = CityTops.at(top.templatePosition(), top.placeSettings(), CityClimb.SHAFT_TOP);
            int quarter = 0;
            for (int q = 0; q < 4; q++) if (CityRoomPiece.at(corner, turn, CityHall.fromBelow(q)).atY(0).equals(rung.atY(0))) quarter = q;
            swap(pieces, index, new CityRoomPiece(CityRoomPiece.Room.HALL, kind, quarter, corner, turn, state));
            return true;
        }
        return false;
    }

    /** Whether nothing of the city but the tower itself comes within a block of a hall there. */
    private static boolean clear(List<StructurePiece> pieces, BlockPos corner, Rotation turn, BlockPos column) {
        BoundingBox over = BoundingBox.fromCorners(CityRoomPiece.at(corner, turn, new BlockPos(-1, 0, -1)), CityRoomPiece.at(corner, turn, new BlockPos(CityHall.WIDE, CityHall.ROOF + 8, CityHall.LONG)));
        BoundingBox keel = BoundingBox.fromCorners(CityRoomPiece.at(corner, turn, new BlockPos(1, -CityHall.KEEL - 1, 15)), CityRoomPiece.at(corner, turn, new BlockPos(CityHall.WIDE - 2, 0, CityHall.LONG)));
        for (StructurePiece p : pieces) {
            BoundingBox b = p.getBoundingBox();
            if (CityTops.name(p).startsWith("fat_tower_") && b.isInside(new BlockPos(column.getX(), b.minY(), column.getZ()))) continue; // the tower
            if (b.intersects(over) || b.intersects(keel)) return false;
        }
        return true;
    }

    /** Puts {@code in} where a piece was, built onto what that was built onto, with everything built onto that built onto it. */
    private static void swap(List<StructurePiece> pieces, int index, StructurePiece now) {
        CityPiece old = (CityPiece) pieces.get(index), in = (CityPiece) now;
        in.endoverhaul$setBuiltOn(old.endoverhaul$builtOn());
        now.setGenDepth(pieces.get(index).getGenDepth());
        pieces.set(index, now);
        for (StructurePiece p : pieces) if (p instanceof CityPiece c && c.endoverhaul$builtOn() == old) c.endoverhaul$setBuiltOn(in);
    }
}
