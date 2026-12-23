package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityRooms;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.city.CityStone;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What stands on an End City's roofs and bridges ({@code city/CityTerraces}): it holds, it is whole across a chunk's edge, and a bridge can still be walked. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CityTerracesGameTests {
    private CityTerracesGameTests() {}

    @GameTest(template = "empty27", batch = "cityterraces")
    public static void everyCityRoofAndBridgeHoldsWhatStandsOnIt(GameTestHelper h) {
        for (String name : new String[]{"base_roof", "second_roof", "third_roof", "bridge_piece"})
            for (int kind = 0; kind < (name.equals("bridge_piece") ? 2 : 3); kind++)
                for (Rotation turn : Rotation.values())
                    for (CityState state : new CityState[]{CityState.DOMAIN, CityState.DECAYING}) one(h, name, kind, turn, state);
        h.succeed();
    }

    private static void one(GameTestHelper h, String name, int kind, Rotation turn, CityState state) {
        ServerLevel level = h.getLevel();
        String what = name + " " + kind + " " + turn + " " + state;
        StructureTemplate t = level.getStructureManager().get(ResourceLocation.withDefaultNamespace("end_city/" + name)).orElseThrow();
        StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(turn);
        BlockPos at = h.absolutePos(new BlockPos(13, 2, 13)).subtract(new BlockPos(t.getBoundingBox(turned, BlockPos.ZERO).getCenter().getX(), 0, t.getBoundingBox(turned, BlockPos.ZERO).getCenter().getZ()));
        BoundingBox piece = t.getBoundingBox(turned, at), all = new BoundingBox(piece.minX(), piece.minY(), piece.minZ(), piece.maxX(), piece.minY() + 11, piece.maxZ());
        Map<BlockPos, BlockState> bare = bare(level, t, at, turn, all);
        // with room round it: nothing may lie outside the piece, where another chunk would never be asked for it
        CityRooms.terrace(level, name, kind, at, new StructurePlaceSettings().setRotation(turn).setBoundingBox(all.inflatedBy(2)), state);
        for (BlockPos p : BlockPos.betweenClosed(all.minX() - 2, all.minY(), all.minZ() - 2, all.maxX() + 2, all.maxY() + 2, all.maxZ() + 2))
            h.assertTrue(all.isInside(p) || level.getBlockState(p).isAir(), what + ": " + level.getBlockState(p) + " lies outside its piece at " + p.subtract(at));
        Map<BlockPos, BlockState> whole = read(level, all);
        bare(level, t, at, turn, all);
        int cut = all.getCenter().getX();
        CityRooms.terrace(level, name, kind, at, new StructurePlaceSettings().setRotation(turn).setBoundingBox(new BoundingBox(cut, all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())), state);
        CityRooms.terrace(level, name, kind, at, new StructurePlaceSettings().setRotation(turn).setBoundingBox(new BoundingBox(all.minX(), all.minY(), all.minZ(), cut - 1, all.maxY(), all.maxZ())), state);
        h.assertTrue(whole.equals(read(level, all)), what + ": made in two halves it is another");
        int set = 0;
        for (var e : whole.entrySet()) {
            BlockPos p = e.getKey();
            BlockState s = e.getValue();
            if (bare.get(p).equals(s)) continue;
            set++;
            h.assertTrue(bare.get(p).isAir(), what + ": " + bare.get(p) + " gave way to " + s);
            h.assertTrue(s.canSurvive(level, p), what + ": " + s + " cannot stay at " + p.subtract(at));
            h.assertTrue(s == CityStone.of(state, s), what + ": " + s + " is not what this city is built of");
            boolean held = !level.getBlockState(p.below()).isAir();
            if (state == CityState.DOMAIN) for (Direction d : Direction.values()) held |= !level.getBlockState(p.relative(d)).isAir();
            h.assertTrue(held, what + ": " + s + " hangs in the air at " + p.subtract(at));
        }
        h.assertTrue(set >= (name.equals("bridge_piece") ? state == CityState.DOMAIN ? 4 : 0 : state == CityState.DOMAIN ? 20 : 5), what + ": only " + set + " blocks");
        if (name.equals("bridge_piece")) for (int x = 1; x <= 3; x++) for (int z = 0; z < 4; z++) for (int y = 2; y <= 4; y++) {
            BlockPos p = at.offset(StructureTemplate.calculateRelativePosition(turned, new BlockPos(x, y, z)));
            h.assertTrue(level.getBlockState(p).isAir(), what + ": " + level.getBlockState(p) + " is in the way over the bridge");
        }
        clear(level, all);
    }

    private static Map<BlockPos, BlockState> bare(ServerLevel level, StructureTemplate t, BlockPos at, Rotation turn, BoundingBox all) {
        clear(level, all);
        t.placeInWorld(level, at, at, new StructurePlaceSettings().setRotation(turn).setIgnoreEntities(true), RandomSource.create(1), 2);
        return read(level, all);
    }

    private static void clear(ServerLevel level, BoundingBox all) {
        for (BlockPos p : BlockPos.betweenClosed(all.minX() - 2, all.minY(), all.minZ() - 2, all.maxX() + 2, all.maxY() + 2, all.maxZ() + 2)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    private static Map<BlockPos, BlockState> read(ServerLevel level, BoundingBox all) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) out.put(p.immutable(), level.getBlockState(p));
        return out;
    }
}
