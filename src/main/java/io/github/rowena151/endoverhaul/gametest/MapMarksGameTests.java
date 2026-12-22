package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.compat.maps.PortalKind;
import io.github.rowena151.endoverhaul.compat.maps.PortalScan;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModRift;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Portal icons for the map mods (compat/maps): what a look round finds, and that every kind and biome has its art. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class MapMarksGameTests {
    private MapMarksGameTests() {}

    private static boolean exists(String path) {
        return EndOverhaul.class.getResource(path) != null;
    }

    private static JsonObject lang() {
        try (InputStream in = EndOverhaul.class.getResourceAsStream("/assets/endoverhaul/lang/en_us.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A new kind of portal or End biome needs its art: add it to {@code scripts/map-icons.py} and run that. */
    @GameTest(template = "empty")
    public static void everyPortalKindAndBiomeHasItsMapArt(GameTestHelper h) {
        List<String> missing = new ArrayList<>();
        for (PortalKind k : PortalKind.values())
            for (String path : List.of("/assets/endoverhaul/textures/map/decorations/" + k.id() + ".png",
                    "/data/endoverhaul/moonlight/map_marker/" + k.id() + ".json",
                    "/assets/endoverhaul/textures/atlas/marker/portal/" + k.id() + ".png",
                    "/assets/endoverhaul/textures/atlas/marker/portal/" + k.id() + "_accent.png"))
                if (!exists(path)) missing.add(path);
        for (var id : h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).keySet()) {
            if (!id.getNamespace().equals(EndOverhaul.MODID)) continue;
            for (String path : List.of("/assets/endoverhaul/atlas/biome/" + id.getPath() + ".json", "/assets/endoverhaul/textures/atlas/tile/" + id.getPath() + "_1.png"))
                if (!exists(path)) missing.add(path);
        }
        JsonObject lang = lang();
        for (String key : List.of("rift_gate", "threshold_portal", "eyrie_portal", "cold_doorway", "stray_doorway", "void_well", "gate.dragon", "gate.back",
                "gate.keeper", "gate.well", "gate.shrine", "gate.crypt", "gate.dungeon"))
            if (!lang.has("map.endoverhaul." + key)) missing.add("map.endoverhaul." + key);
        h.assertTrue(missing.isEmpty(), "missing for the map mods: " + missing);
        h.succeed();
    }

    private static ServerPlayer viewer(GameTestHelper h, BlockPos at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 v = h.absoluteVec(Vec3.atBottomCenterOf(at));
        p.teleportTo(h.getLevel(), v.x, v.y, v.z, 0, 0);
        return p;
    }

    /** The portal a look finds at {@code at}, or null. Other tests' portals may be in reach too. */
    private static PortalScan.Portal at(GameTestHelper h, PortalScan scan, BlockPos at) {
        return scan.portals().get(h.absolutePos(at));
    }

    private static void expect(GameTestHelper h, ServerPlayer p, BlockPos at, BlockState portal, PortalKind kind, String name) {
        h.setBlock(at, portal);
        PortalScan.Portal found = at(h, PortalScan.around(p, 24, 4), at);
        h.assertTrue(found != null && found.kind() == kind, portal + " was marked as " + found + ", not " + kind);
        String key = found.name().getContents() instanceof TranslatableContents t ? t.getKey() : "";
        h.assertTrue(key.equals("map.endoverhaul." + name), portal + " is called " + key);
        h.setBlock(at, Blocks.AIR);
    }

    @GameTest(template = "empty5")
    public static void aLookTellsThePortalsApart(GameTestHelper h) {
        ServerPlayer p = viewer(h, new BlockPos(0, 1, 0));
        BlockPos at = new BlockPos(3, 1, 3);
        BlockState gate = ModRift.RIFT_GATE.get().defaultBlockState();
        expect(h, p, at, gate.setValue(RiftGateBlock.CHAINED, false), PortalKind.RIFT_GATE, "rift_gate");
        expect(h, p, at, gate.setValue(RiftGateBlock.CHAINED, true), PortalKind.CHAINED_RIFT_GATE, "rift_gate");
        expect(h, p, at, ModBlocks.THRESHOLD_PORTAL.get().defaultBlockState(), PortalKind.THRESHOLD_PORTAL, "threshold_portal");
        expect(h, p, at, Blocks.END_PORTAL.defaultBlockState(), PortalKind.EYRIE_PORTAL, "eyrie_portal");
        expect(h, p, at, ModDeadLattice.DEAD_PORTAL.get().defaultBlockState(), PortalKind.COLD_DOORWAY, "cold_doorway");
        expect(h, p, at, ModFirst.WELL_HEART.get().defaultBlockState(), PortalKind.VOID_WELL, "void_well");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A 3x3 portal is one mark in its middle; once broken, a later look covers the spot and finds nothing there. */
    @GameTest(template = "empty5")
    public static void aWidePortalIsOneMarkAndGoesWhenBroken(GameTestHelper h) {
        ServerPlayer p = viewer(h, new BlockPos(0, 2, 0));
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_PORTAL);
        PortalScan scan = PortalScan.around(p, 24, 4);
        BlockPos middle = new BlockPos(2, 1, 2);
        for (int x = 1; x <= 3; x++)
            for (int z = 1; z <= 3; z++) {
                BlockPos cell = new BlockPos(x, 1, z);
                h.assertTrue((at(h, scan, cell) != null) == cell.equals(middle), "a 3x3 portal is marked at " + cell);
            }
        h.assertTrue(scan.seen().contains(h.absolutePos(middle)), "a portal beside the player was not seen");
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
        scan = PortalScan.around(p, 24, 4);
        h.assertTrue(at(h, scan, middle) == null && scan.covers(h.absolutePos(middle)), "a broken portal would keep its mark");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A portal behind a wall is known to be there but not seen, so it gets no new mark until the player finds it. */
    @GameTest(template = "empty27")
    public static void aPortalBehindAWallIsNotGivenAway(GameTestHelper h) {
        ServerPlayer p = viewer(h, new BlockPos(3, 2, 13));
        BlockPos at = new BlockPos(20, 2, 13);
        h.setBlock(at, ModFirst.WELL_HEART.get());
        h.assertTrue(PortalScan.around(p, 24, 4).seen().contains(h.absolutePos(at)), "a well in plain sight was not seen");
        h.assertFalse(PortalScan.around(p, 12, 4).seen().contains(h.absolutePos(at)), "a well past the sight range was seen");
        for (int z = 8; z <= 18; z++) for (int y = 1; y <= 8; y++) h.setBlock(new BlockPos(12, y, z), Blocks.END_STONE);
        PortalScan scan = PortalScan.around(p, 24, 4);
        h.assertTrue(at(h, scan, at) != null && !scan.seen().contains(h.absolutePos(at)), "a well behind a wall was seen");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
