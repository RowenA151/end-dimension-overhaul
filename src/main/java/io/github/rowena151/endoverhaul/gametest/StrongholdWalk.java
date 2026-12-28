package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.config.StructureLootConfig;
import io.github.rowena151.endoverhaul.structure.StrongholdKind;
import io.github.rowena151.endoverhaul.structure.StrongholdPlan;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;

/** What must be true of any Threshold Stronghold that stands, whichever kind and rooms: shared by the game test and the smoke test. */
final class StrongholdWalk {
    private StrongholdWalk() {}

    /** Every fault of the stronghold {@code piece} at {@code origin}: no way on foot to the frame, a room or the chart; the wrong things in it. */
    static List<String> faults(ServerLevel level, BlockPos origin, ThresholdStrongholdPiece piece) {
        List<String> bad = new ArrayList<>();
        String what = piece.kind() + " at " + origin.toShortString() + " with " + piece.rooms() + ": ";
        // In by the stair's top; a sealed one's lies under rubble, so from half way down it.
        FootPath feet = new FootPath(level);
        FootPath.Spot from = feet.standing(origin.offset(piece.kind() == StrongholdKind.SEALED ? new BlockPos(11, 6, 9) : new BlockPos(11, 14, 1)), 1);
        if (from == null) return List.of(what + "nowhere to stand on the stair");
        way(feet, from, origin.offset(ThresholdStrongholdPiece.FRAME_X, 2, ThresholdStrongholdPiece.FRAME_Z - 2), "the frame", what, bad);
        way(feet, from, origin.offset(piece.chest()), "the chart's chest", what, bad);
        for (StrongholdPlan.Placed p : piece.rooms()) {
            BlockPos in = switch (p.room()) {
                case GUARDROOM -> new BlockPos(-1, 1, 16);
                case CISTERN -> new BlockPos(-7, 1, 30);
                case MAP_ROOM -> new BlockPos(26, 1, 27);
                case CELLS -> new BlockPos(23, 1, 39); // in the open cell
            };
            if (p.room() == StrongholdPlan.Room.CELLS && piece.kind() == StrongholdKind.STUDY) in = new BlockPos(31, 1, 38);
            way(feet, from, origin.offset(p.x(in.getX()), in.getY(), p.z(in.getZ())), "the " + p.room(), what, bad);
        }
        if (!(level.getBlockEntity(origin.offset(piece.chest())) instanceof RandomizableContainerBlockEntity c) || !ThresholdStrongholdPiece.CHEST_LOOT.equals(c.getLootTable()))
            bad.add(what + "no chart chest");
        boolean study = false;
        for (BlockPos q : BlockPos.betweenClosed(origin.offset(7, 1, 32), origin.offset(15, 2, 36)))
            study |= level.getBlockEntity(q) instanceof RandomizableContainerBlockEntity c && StructureLootConfig.strongholdStudy() != null && StructureLootConfig.strongholdStudy().equals(c.getLootTable());
        if (study != (piece.kind() == StrongholdKind.STUDY)) bad.add(what + (study ? "an Evoker's stores" : "none of the Evoker's stores"));
        return bad;
    }

    private static void way(FootPath feet, FootPath.Spot from, BlockPos to, String name, String what, List<String> bad) {
        var way = feet.find(from, to, s -> Math.abs(s.x() - to.getX()) + Math.abs(s.z() - to.getZ()) <= 1 && Math.abs(s.y() - to.getY()) <= 1, 20_000);
        if (way.path() == null) bad.add(what + "no way on foot to " + name + ", only as far as " + way.best().block().toShortString());
    }

    /** The illagers in its rooms (a camp may have moved to right over them, so no higher than the tallest room). */
    static List<AbstractIllager> inside(ServerLevel level, BlockPos origin) {
        return level.getEntitiesOfClass(AbstractIllager.class, AABB.encapsulatingFullBlocks(origin.offset(-15, -4, -1), origin.offset(37, 9, 50)));
    }

    /** What is wrong with where {@code m} is: in a wall, in water or lava, on fire, hurt, free to leave. Null if nothing. */
    static String trouble(AbstractIllager m) {
        String at = m.getType().toShortString() + " at " + m.blockPosition().toShortString() + " ";
        if (m.isInWall()) return at + "is in a wall";
        if (m.isInLava() || m.isOnFire()) return at + "burns";
        if (m.getHealth() < m.getMaxHealth()) return at + "is hurt (" + m.getHealth() + ")";
        if (!m.isPersistenceRequired()) return at + "would despawn";
        if (!m.hasRestriction() || !m.isWithinRestriction()) return at + "has left its place";
        if (m.canJoinRaid()) return at + "would leave for a raid";
        return null;
    }
}
