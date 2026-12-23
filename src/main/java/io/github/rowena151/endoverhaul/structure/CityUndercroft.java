package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.config.UndercroftConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The undercroft some End Cities have (Rowen 2026-12-22: "one repeatable vault room with a trial chamber they can have
 * sometimes", then of all such dungeons: "small jigsaw dungeons that can spawn with 1 to 2 chambers, generally one"): a stair
 * winds down from the middle of the base floor to a few rooms grown door to door ({@link TrialHalls}), with a Trial chamber
 * at their end. Its rooms, the stair's first.
 */
public record CityUndercroft(List<CityUndercroftPiece> rooms) {
    /** The base floor's middle, where the stair comes up (local to its template). */
    private static final BlockPos STAIR_LOCAL = new BlockPos(4, 0, 4);
    /** Salt of the seed's roll for this (CityState.roll). */
    private static final int CHANCE = 90;

    /** Adds the undercroft to a city being laid out at {@code start} if the seed gives it one and its island can hold it. */
    @javax.annotation.Nullable
    public static CityUndercroft plan(BlockPos start, Rotation rotation, CityState state, Structure.GenerationContext context, Consumer<StructurePiece> add) {
        if (!(context.chunkGenerator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource)) return null; // a city placed elsewhere stays vanilla
        if (CityState.roll(context.seed(), start.getX(), start.getY(), start.getZ(), CHANCE) >= UndercroftConfig.chance()) return null;
        CityUndercroft made = TrialHallsPlan.undercroft(context, start.offset(STAIR_LOCAL.rotate(rotation)), state);
        if (made != null) made.rooms.forEach(add);
        return made;
    }

    static CityUndercroft of(BlockPos start, long seed, List<TrialHalls.Room> rooms, CityState state) {
        List<BoundingBox> opens = TrialHallsPiece.opens(start, rooms);
        return new CityUndercroft(rooms.stream().map(r -> new CityUndercroftPiece(start, seed, r, opens, state)).toList());
    }

    /** The undercroft of the city that starts here, or null. */
    public static CityUndercroft in(StructureStart start) {
        List<CityUndercroftPiece> rooms = new ArrayList<>();
        for (StructurePiece p : start.getPieces()) if (p instanceof CityUndercroftPiece u) rooms.add(u);
        return rooms.isEmpty() ? null : new CityUndercroft(rooms);
    }

    /** Whether this cell lies inside one of its rooms or doorways. */
    public boolean open(BlockPos p) {
        return rooms.stream().anyMatch(r -> r.inside().isInside(p) || r.kind() != TrialHalls.Kind.STAIR && r.door().isInside(p));
    }

    public CityState state() {
        return rooms.get(0).endoverhaul$cityState();
    }

    /** The Trial chamber its way leads to first. */
    public CityUndercroftPiece chamber() {
        return rooms.stream().filter(r -> r.chamber() != null).findFirst().orElseThrow();
    }

    /** Where the first Trial Core stands. */
    public BlockPos core() {
        return chamber().core();
    }

    /** Where that core's Trial Vault stands. */
    public BlockPos vault() {
        return chamber().vault();
    }

    /** The foot of the stair, just past the first doorway. */
    public BlockPos foot() {
        return rooms.get(1).doorway();
    }

    /** On top of the stair's post, level with the base floor's room: a light, or the city's Void Altar. */
    public BlockPos post() {
        return rooms.get(0).at(0, 1, 1);
    }

    /** The base floor beside the stair's head. */
    public BlockPos head() {
        return rooms.get(0).at(2, 1, 0);
    }
}
