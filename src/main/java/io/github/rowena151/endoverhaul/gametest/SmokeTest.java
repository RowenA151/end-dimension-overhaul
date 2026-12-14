package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Headless checks that need a real, normally generated world (the game-test server uses a superflat preset and
 * ignores data-pack dimensions). Enabled with {@code -Dendoverhaul.smokeTest=true}: the server generates the
 * chunks it needs, logs PASS/FAIL per check, stops, and exits non-zero on any failure.
 * Run with {@code ./gradlew runSmokeTest}.
 */
public final class SmokeTest {
    private static volatile boolean failed;

    private SmokeTest() {}

    public static void registerIfEnabled() {
        if (!Boolean.getBoolean("endoverhaul.smokeTest")) return;
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> run(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            if (failed) {
                EndOverhaul.LOGGER.error("SMOKE TEST FAILED");
                Runtime.getRuntime().halt(1);
            }
        });
    }

    private record Check(String name, Runnable body) {}

    private static void run(MinecraftServer server) {
        List<Check> checks = new ArrayList<>();
        Consumer<Check> add = checks::add;
        ServerLevel end = server.getLevel(Level.END);
        ServerLevel ow = server.overworld();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);

        add.accept(new Check("no vanilla dragon fight", () -> require(end.getDragonFight() == null, "EndDragonFight exists")));
        add.accept(new Check("no exit portal or pillars at the End origin", () -> {
            // Debris may sit at the origin (it can lie in the spawn cluster's domain); vanilla's fight setup may not.
            for (int[] p : new int[][] {{0, 0}, {42, 0}, {0, 42}, {-42, 0}, {0, -42}, {30, 30}}) {
                int y = top(end, p[0], p[1]);
                require(y < 100, "something tall at " + p[0] + "," + p[1] + " (top y " + y + ")");
                if (y >= 0) {
                    var state = end.getBlockState(new BlockPos(p[0], y, p[1]));
                    require(!state.is(net.minecraft.world.level.block.Blocks.BEDROCK)
                            && !state.is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "vanilla block " + state + " at " + p[0] + "," + p[1]);
                }
            }
        }));
        add.accept(new Check("Eyrie at 8x the spawn cluster", () -> {
            int y = top(end, spawn.centerX() * e, spawn.centerZ() * e);
            require(y > 40, "Eyrie top y " + y + " at " + spawn.centerX() * e + "," + spawn.centerZ() * e);
        }));
        add.accept(new Check("every satellite of the spawn cluster has an island", () -> {
            for (Satellite s : spawn.satellites()) {
                int y = top(end, s.x() * e, s.z() * e);
                require(y > 30, "satellite #" + s.index() + " top y " + y + " at " + s.x() * e + "," + s.z() * e);
            }
        }));
        add.accept(new Check("Wastes midway between clusters are mostly void", () -> {
            Cluster other = l.cluster(1, 0);
            int x = (spawn.centerX() + other.centerX()) / 2 * e, z = (spawn.centerZ() + other.centerZ()) / 2 * e;
            int land = 0;
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) if (top(end, x + dx * 16, z + dz * 16) >= 0) land++;
            require(land < 13, land + " of 25 sampled columns are land");
        }));
        add.accept(new Check("Eye of Ender target is the spawn cluster's stronghold", () -> {
            BlockPos found = ow.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, BlockPos.ZERO, 100, false);
            require(found != null, "nothing found");
            require((found.getX() >> 4) == (spawn.centerX() >> 4) && (found.getZ() >> 4) == (spawn.centerZ() >> 4),
                    "found " + found + ", cluster center " + spawn.centerX() + "," + spawn.centerZ());
        }));

        add.accept(new Check("void tears ocean fills the End below y 0", () -> {
            Cluster other = l.cluster(1, 0);
            int x = (spawn.centerX() + other.centerX()) / 2 * e, z = (spawn.centerZ() + other.centerZ()) / 2 * e;
            end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            for (int y : new int[] {-1, -20, -47}) {
                var fluid = end.getFluidState(new BlockPos(x, y, z));
                require(fluid.is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS.get()), "no void tears at y " + y + ": " + fluid);
            }
            require(end.getBlockState(new BlockPos(x, 2, z)).isAir(), "ocean above y 0");
        }));
        add.accept(new Check("falling into void tears at End (8000, 8000) lands in the Overworld at (1000, 1000)", () -> {
            var t = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(end, ow,
                    net.minecraft.world.entity.EntityType.ARMOR_STAND.create(end), new net.minecraft.world.phys.Vec3(8000.5, -2, 8000.5), 1.0).orElseThrow();
            require(t.newLevel() == ow && (int) Math.floor(t.pos().x) == 1000 && (int) Math.floor(t.pos().z) == 1000, "landed at " + t.pos());
            require(t.pos().y > ow.getSeaLevel() - 20, "landed underground at " + t.pos());
        }));

        int pass = 0;
        for (Check c : checks) {
            try {
                c.body().run();
                pass++;
                EndOverhaul.LOGGER.info("SMOKE PASS: {}", c.name());
            } catch (Throwable t) {
                failed = true;
                EndOverhaul.LOGGER.error("SMOKE FAIL: {}: {}", c.name(), t.getMessage());
            }
        }
        EndOverhaul.LOGGER.info("SMOKE RESULT: {}/{} passed", pass, checks.size());
        server.halt(false);
    }

    /** Highest non-air block in the column after full generation, or -1 if the column is empty. */
    private static int top(ServerLevel level, int x, int z) {
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getMaxBuildHeight() - 1, z);
        for (; p.getY() >= level.getMinBuildHeight(); p.move(0, -1, 0))
            if (!chunk.getBlockState(p).isAir()) return p.getY();
        return -1;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
