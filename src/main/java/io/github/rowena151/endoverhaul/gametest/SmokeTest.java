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
    /** The checks all ran and the result is in the log. A run that dies before that has failed too (Dec 22: out of memory, and CI showed it as passed). */
    private static volatile boolean finished;

    private SmokeTest() {}

    public static void registerIfEnabled() {
        if (!Boolean.getBoolean("endoverhaul.smokeTest")) return;
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> run(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            if (failed || !finished) {
                EndOverhaul.LOGGER.error(finished ? "SMOKE TEST FAILED" : "SMOKE TEST FAILED: the server stopped before the checks were done");
                Runtime.getRuntime().halt(1);
            }
        });
        // a server that dies without a proper stop
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (failed || !finished) Runtime.getRuntime().halt(1);
        }, "smoke-exit"));
    }

    private record Check(String name, Runnable body) {}

    private static void run(MinecraftServer server) {
        // a flight on a ticking server, not a check inside this one tick: -PsmokeOnly=leakwalk
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("leakwalk")) {
            failed = true; // until it says otherwise, so that a crash or a full heap on the way fails too
            ChunkLeakWalk.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("lifewatch")) { // so is this one
            failed = true;
            LifeWatch.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("mournwatch")) { // this too
            failed = true;
            MournWatch.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("skywatch")) { // this too
            failed = true;
            SkyWatch.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("skyfollow")) { // and this
            failed = true;
            SkyFollow.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("brewerwatch")) { // and this
            failed = true;
            BrewerWatch.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("surfacemap")) { // pictures, no check
            failed = true; // a crash on the way must not read as a pass
            SurfaceSurvey.maps(server);
            failed = !(finished = true);
            server.halt(false);
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("surfacewatch")) { // and this
            failed = true;
            SurfaceWatch.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("deepwatch")) { // and this
            failed = true;
            DeepWatch.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("angrycrowd")) { // and this
            failed = true;
            AngryCrowd.start(server, () -> failed = !(finished = true));
            return;
        }
        if (System.getProperty("endoverhaul.smokeOnly", "").equals("longsession")) { // and this, for hours of game time
            failed = true;
            LongSession.start(server, () -> failed = !(finished = true));
            return;
        }
        List<Check> checks = new ArrayList<>();
        Consumer<Check> add = checks::add;
        ServerLevel end = server.getLevel(Level.END);
        ServerLevel ow = server.overworld();
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        Cluster spawn = l.cluster(0, 0);
        BlockPos[] post = new BlockPos[1];

        add.accept(new Check("no vanilla dragon fight", () -> require(end.getDragonFight() == null, "EndDragonFight exists")));
        add.accept(new Check("dead ends: a creature that remembers there is no way is never wrong", () -> DeadEndsSmoke.run(end)));
        add.accept(new Check("Endermen keep to their share, and to a smaller one where a dragon gives life", () -> EndermanCrowdSmoke.check(end, l)));
        add.accept(new Check("the Lattice: a traveller's hands do nothing", () -> LatticeStillSmoke.run(server)));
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
        add.accept(new Check("a wild nest stands on its own island in the Wastes and its wild dragon rises over it with a living domain", () -> {
            var w = WildDragonGameTests.someWildNest(l);
            require(w != null, "no cluster near spawn has a wild nest");
            int x = w.centerX() * e, z = w.centerZ() * e;
            int y = top(end, x, z);
            require(y > 40, "no island under wild nest " + w + " at " + x + "," + z + " (top y " + y + ")");
            require(l.cluster(w.cell()).main().pastEdge(w.centerX(), w.centerZ()) > 0, "the wild nest lies inside its cluster's own domain");
            var d = io.github.rowena151.endoverhaul.dragon.ClusterFights.ensureWild(end, w, true);
            try {
                require(d != null && d.isWild() && d.domainKey() == w.key(), "no wild dragon rose over " + w);
                require(w.equals(io.github.rowena151.endoverhaul.domain.Domains.activeAt(end, x + 0.5, z + 0.5)), "the nest is not in its active domain");
                double life = io.github.rowena151.endoverhaul.domain.Domains.life(end, x + 0.5, z + 0.5);
                require(life > 0.99, "life at the wild nest is " + life);
                EndOverhaul.LOGGER.info("SMOKE wild nest {} at {} {} {}, life {}", w, x, y, z, life);
            } finally {
                if (d != null) d.discard();
            }
        }));
        add.accept(new Check("a Ragwing's nest has a whole rim, a bare middle and its plunder", () -> DragonArrivalSmoke.nests(end, l)));
        add.accept(new Check("Brood Hearts lie in the nests of Veilwings and Elder Wyrms", () -> BroodHomesSmoke.check(end, l)));
        add.accept(new Check("a new dragon flies in clear of all land, waits to be seen and settles in its nest", () -> DragonArrivalSmoke.run(end, l)));
        add.accept(new Check("a dragon's fight has its rhythm: strings of attacks with rests, a roar as each phase begins", () -> DragonFightSmoke.run(server, end, l, false)));
        add.accept(new Check("a dragon's fight reaches a player on the First's stair", () -> DragonFightSmoke.run(server, end, l, true)));
        add.accept(new Check("a Breathbloom's power follows its distance from the centre of its living domain", () -> {
            int cx = spawn.centerX() * e, cz = spawn.centerZ() * e, rad = spawn.domainRadius() * e;
            int bonus = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.bloomTideBonus();
            int centre = io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.domainPower(end, new BlockPos(cx, 80, cz));
            int half = io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.domainPower(end, new BlockPos(cx + rad / 2, 80, cz));
            int edge = io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.domainPower(end, new BlockPos(cx + rad - 8, 80, cz));
            int out = io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.domainPower(end, new BlockPos(cx + rad + 64, 80, cz));
            require(centre == 15, "power " + centre + " at the domain's centre");
            require(half >= 8 && half <= 8 + bonus, "power " + half + " half way out");
            require(edge >= 1 && edge <= 1 + bonus, "power " + edge + " at the domain's edge");
            require(out == 0, "power " + out + " outside the domain");
            require(io.github.rowena151.endoverhaul.bloom.BreathbloomBlock.domainPower(ow, new BlockPos(spawn.centerX(), 80, spawn.centerZ())) == 0, "power in the Overworld");
        }));
        add.accept(new Check("Inside and near a domain the void-tear sea floor never breaks the surface: no shoals in the sea", () -> {
            int cx = spawn.centerX() * e, cz = spawn.centerZ() * e, rad = spawn.domainRadius() * e;
            var tears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get();
            int sl = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            int sea = 0, shoals = 0, flanks = 0, highestFloor = Integer.MIN_VALUE;
            String shoalAt = "", floorAt = "";
            for (int k = 0; k < 12; k++) {
                double a = k * Math.PI / 6, rr = rad * (k % 3 == 0 ? 0.7 : k % 3 == 1 ? 1.05 : 1.4);
                var ch = end.getChunk((cx + (int) (Math.cos(a) * rr)) >> 4, (cz + (int) (Math.sin(a) * rr)) >> 4);
                for (int bx = 0; bx < 16; bx += 3)
                    for (int bz = 0; bz < 16; bz += 3) {
                        int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                        var below = ch.getBlockState(new BlockPos(wx, sl - 1, wz));
                        var at = ch.getBlockState(new BlockPos(wx, sl, wz));
                        if (below.is(tears)) {
                            sea++;
                            int y = sl - 1;
                            while (y > end.getMinBuildHeight() && ch.getBlockState(new BlockPos(wx, y, wz)).is(tears)) y--;
                            // A tear spire is a cone wider under the tears than where it breaks them: the columns ringing
                            // it meet its flank a few blocks down. That is the spire, not the sea floor rising.
                            if (y > sl - 8 && spireNear(end, wx, wz)) {
                                flanks++;
                                continue;
                            }
                            if (y > highestFloor) floorAt = wx + "," + y + "," + wz + " " + ch.getBlockState(new BlockPos(wx, y, wz));
                            highestFloor = Math.max(highestFloor, y);
                        } else if (!below.isAir() && at.isAir() && spireBlock(below)) {
                            flanks++; // a tear spire's tip just at the surface: the spire, not the sea floor (only spires build with these)
                        } else if (!below.isAir() && at.isAir() && open(end, new BlockPos(wx, sl, wz))) {
                            // solid ground at the surface with open air all round over it: a shoal (a leaning tear spire
                            // steps sideways as it rises, so it has stone beside it)
                            shoals++;
                            if (shoalAt.isEmpty()) shoalAt = wx + "," + (sl - 1) + "," + wz + " " + below;
                        }
                    }
            }
            require(sea > 50, "only " + sea + " sea columns looked at round the spawn domain");
            require(sea - flanks > 40, "only " + (sea - flanks) + " sea columns clear of the crystals looked at round the spawn domain");
            require(shoals == 0, shoals + " shoal columns break the tears' surface near the spawn domain, e.g. " + shoalAt);
            require(highestFloor <= sl - 3, "the sea floor rises to y " + highestFloor + " near the spawn domain, at " + floorAt);
            EndOverhaul.LOGGER.info("SMOKE void sea: {} sea columns ({} on a tear spire's flank), highest floor y {}, no shoals", sea, flanks, highestFloor);
        }));
        add.accept(new Check("A living domain is lush toward its Eyrie and its grove flora stops at the edge", () -> {
            int cx = spawn.centerX() * e, cz = spawn.centerZ() * e, rad = spawn.domainRadius() * e;
            // Grove flora per land column in rings of chunks: inside near the centre, inside near the edge, and just outside.
            double[] at = {0.3, 0.85, 1.15};
            int[] land = new int[3], cover = new int[3], chorus = new int[3], soil = new int[3], slate = new int[3], hoard = new int[3], charges = new int[17], pinstone = new int[3];
            var tops0 = new java.util.TreeMap<String, Integer>();
            String[] outsideAt = {""};
            int[] deepGrove = {0}; // land columns near the centre deep in a Grove pocket (V1-D: the soil lies in pockets)
            int[] pocket = new int[3]; // land columns in a Grove pocket, per ring (Dec 21: pockets lie anywhere, the moss only in them)
            for (int ring = 0; ring < 3; ring++)
                for (int k = 0; k < 10 || ring == 0 && land[0] <= 200 && k < 40; k++) { // ten spots round the Eyrie can lie over the void
                    double a = k * Math.PI / 5 + 0.2 + k / 10 * 0.157;
                    var ch = end.getChunk((cx + (int) (Math.cos(a) * rad * at[ring])) >> 4, (cz + (int) (Math.sin(a) * rad * at[ring])) >> 4);
                    for (int bx = 0; bx < 16; bx++)
                        for (int bz = 0; bz < 16; bz++) {
                            int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, bx, bz);
                            if (top < 8) continue;
                            // Just past a big domain's edge can lie inside its neighbour's (seed 1): outside means outside every domain.
                            if (ring == 2 && io.github.rowena151.endoverhaul.lattice.EndZones.pastAnyEdge(l, wx / (double) e, wz / (double) e) <= 0) continue;
                            land[ring]++;
                            if (io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.inside(l, wx, wz) > 0) pocket[ring]++;
                            if (ring == 0 && io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.inside(l, wx, wz)
                                    > io.github.rowena151.endoverhaul.config.EndOverhaulConfig.groveSoilRamp()) deepGrove[0]++;
                            if (ring == 0) tops0.merge(ch.getBlockState(new BlockPos(wx, top, wz)).getBlock().getDescriptionId(), 1, Integer::sum);
                            for (int y = top; y > top - 3; y--) {
                                var st = ch.getBlockState(new BlockPos(wx, y, wz));
                                if (st.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get()) || st.is(io.github.rowena151.endoverhaul.registry.ModBloom.GROVE_SPROUT.get())) {
                                    cover[ring]++;
                                    if (ring == 2 && outsideAt[0].isEmpty()) outsideAt[0] = wx + "," + y + "," + wz + " " + st.getBlock().getDescriptionId();
                                }
                                if (st.is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER)) chorus[ring]++;
                                if ((st.is(io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get()) || st.is(io.github.rowena151.endoverhaul.registry.ModGround.PEBBLED_LOAM.get())
                                        || st.is(io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get()))
                                        // Dec 21 (biomes anywhere): out past the domain, soil belongs only to a Grove pocket there
                                        && (ring < 2 || !nearPocket(l, wx, wz))) soil[ring]++;
                            }
                            for (int y = top - 4; y > top - 40 && y > end.getMinBuildHeight(); y--)
                                if (ch.getBlockState(new BlockPos(wx, y, wz)).is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get())) { slate[ring]++; break; }
                            for (int y = top - 4; y > end.getMinBuildHeight(); y--) {
                                var bs = ch.getBlockState(new BlockPos(wx, y, wz));
                                if (bs.is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get())) {
                                    hoard[ring]++;
                                    charges[bs.getValue(io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.CHARGES)]++;
                                }
                                else if (bs.is(io.github.rowena151.endoverhaul.registry.ModPinstone.PINSTONE.get())) pinstone[ring]++;
                            }
                        }
                }
            EndOverhaul.LOGGER.info("SMOKE domain life: land {} {} {}, cover {} {} {}, chorus flowers {} {} {} (centre, edge, outside)",
                    land[0], land[1], land[2], cover[0], cover[1], cover[2], chorus[0], chorus[1], chorus[2]);
            EndOverhaul.LOGGER.info("SMOKE domain life: tops near the centre {}", tops0);
            EndOverhaul.LOGGER.info("SMOKE domain life: Grove pocket land {} {} {}", pocket[0], pocket[1], pocket[2]);
            require(land[0] > 200, "only " + land[0] + " land columns near the Eyrie");
            // The moss and sprouts lie in the Grove's pockets, which lie anywhere now (Dec 21): only pocket land must carry them.
            require(pocket[0] < 128 || cover[0] > 0, "no Breath Moss or Grove Sprouts in " + pocket[0] + " Grove pocket columns near the Eyrie");
            require(cover[2] == 0, cover[2] + " Breath Moss or Grove Sprouts outside the domain, e.g. at " + outsideAt[0]);
            if (pocket[0] > 200 && pocket[1] > 200)
                require(cover[0] / (double) pocket[0] > cover[1] / (double) pocket[1], "the domain's Grove pockets are no lusher near its Eyrie than at its edge");
            EndOverhaul.LOGGER.info("SMOKE ground: grove soil {} {} {}, void slate columns {} {} {}", soil[0], soil[1], soil[2], slate[0], slate[1], slate[2]);
            // The soil lies in small patches inside the Grove's pockets (the pocket walk below checks them); a chunk or two
            // of pocket here can miss every patch, so only a lot of pocket land with none is a fault.
            if (deepGrove[0] > 1500) require(soil[0] > 0, "no Chorus Loam, Pebbled Loam or Crusted End Stone near the Eyrie (" + deepGrove[0] + " land columns deep in a Grove pocket)");
            require(soil[2] == 0, soil[2] + " grove soil columns outside the domain, away from every Grove pocket");
            require(slate[0] + slate[1] + slate[2] > 0, "no Void Slate under any island looked at");
            EndOverhaul.LOGGER.info("SMOKE ground: hoard crystal blocks {} {} {}, by charges {}", hoard[0], hoard[1], hoard[2], java.util.Arrays.toString(charges));
            // how many have which charge is HoardChargesTest's; here only that world gen asks for it at each place
            require(hoard[0] + hoard[1] + hoard[2] < 8 || java.util.Arrays.stream(charges).filter(n -> n > 0).count() > 1, "every natural Hoard Crystal has the same charges");
            EndOverhaul.LOGGER.info("SMOKE ground: pinstone blocks {} {} {} (centre, edge, outside); {} placed by world gen so far in all chunks",
                    pinstone[0], pinstone[1], pinstone[2], io.github.rowena151.endoverhaul.pinstone.PinstoneFeature.PLACED.get());
            // Veins are thickest under the dragon's island: a domain with slate under it and no Pinstone at all means the pass is off.
            if (slate[0] > 3000 && io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pinstoneVeinTries() > 0
                    && io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pinstoneChanceCentre() > 0)
                require(pinstone[0] + pinstone[1] > 0 || io.github.rowena151.endoverhaul.pinstone.PinstoneFeature.PLACED.get() > 0,
                        "no Pinstone in the domain (" + slate[0] + " slate columns near its centre)");
            // Veins are rare and only in deep rock; a lot of slate with not one crystal means the vein pass is off.
            if (slate[0] + slate[1] + slate[2] > 3000 && io.github.rowena151.endoverhaul.config.EndOverhaulConfig.hoardCrystalChance() > 0)
                require(hoard[0] + hoard[1] + hoard[2] > 0, "no Hoard Crystal in " + (slate[0] + slate[1] + slate[2]) + " slate columns");
        }));
        add.accept(new Check("a walk across a Grove pocket stays mostly End Stone, with soil patches (Crusted, Pebbled, Loam) growing in", () -> {
            // Rays out from the spawn Eyrie: on each, the first deep Grove pocket over thick land (lattice maths), then a
            // column every 2 blocks across it; the top ground of each land column (through chorus, sprouts and moss to the soil).
            int cx = spawn.centerX() * e, cz = spawn.centerZ() * e;
            double ramp = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.groveSoilRamp();
            var crust = io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get();
            var pebble = io.github.rowena151.endoverhaul.registry.ModGround.PEBBLED_LOAM.get();
            var loam = io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get();
            var moss = io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get();
            // Per band: columns, and the sum of how far in they lie (for the mean).
            int[] count = new int[5];
            double[] sum = new double[5];
            // Growing in: the soil's share ramps up over groveSoilRamp from a pocket's edge (GroundMathTest checks the maths).
            // A line crosses too few patches to tell, so count every column of the chunks the walks load, bucketed by the
            // depth the soil pass itself reads (GroveCoverFeature.soilDepth, world-aligned, the same for every chunk):
            // the outer third of the ramp, the rest of it, and past it. More rays are walked until the outer third, a
            // narrow band, has land enough to judge by.
            int[] walked = new int[3], soiled = new int[3], byType = new int[12];
            int rays = 96, pockets = 0;
            var walkedChunks = new java.util.LinkedHashSet<Long>();
            for (int k = 0; k < rays && pockets < 24 && (pockets < 6 || walked[0] <= 400); k++) {
                // six turns of 16 rays, each of the first three offset by a third of a ray's spacing, the next three between those
                double a = (k % 16 + (k / 16 % 3) / 3.0 + k / 48 / 6.0) * Math.PI * 2 / 16 + 0.13;
                double hit = -1;
                for (double r = 160; r < spawn.domainRadius() * e * 0.7; r += 16) {
                    int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r);
                    if (io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.inside(l, x, z) > ramp * 1.2
                            && io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) > 40) {
                        hit = r;
                        break;
                    }
                }
                if (hit < 0) continue;
                pockets++;
                for (double r = hit - 160; r < hit + 160; r += 2) {
                    int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r);
                    double in = io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.inside(l, x, z);
                    if (in <= 0) continue;
                    if (walkedChunks.add(net.minecraft.world.level.ChunkPos.asLong(x >> 4, z >> 4))) {
                        int x0 = x >> 4 << 4, z0 = z >> 4 << 4;
                        for (int bx = x0; bx < x0 + 16; bx++)
                            for (int bz = z0; bz < z0 + 16; bz++) {
                                double d = io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.soilDepth(l, bx, bz);
                                // the nest and the Spire keep their own ground (the arena lays its own crust)
                                if (d <= 0 || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(end.getSeed(), bx, bz)) continue;
                                int band = groveGround(end, bx, bz, moss, crust, pebble, loam);
                                if (band < 0) continue;
                                int bucket = d < ramp / 3 ? 0 : d < ramp ? 1 : 2;
                                walked[bucket]++;
                                if (band >= 1 && band <= 3) {
                                    soiled[bucket]++;
                                    byType[bucket * 4 + band]++;
                                }
                            }
                    }
                    int band = groveGround(end, x, z, moss, crust, pebble, loam);
                    if (band < 0) continue;
                    count[band]++;
                    sum[band] += in;
                }
            }
            String[] names = {"End Stone", "Crusted", "Pebbled", "Loam", "other"};
            StringBuilder sb = new StringBuilder();
            for (int b = 0; b < 5; b++) sb.append(names[b]).append(' ').append(count[b]).append(" (mean ").append(count[b] > 0 ? (int) (sum[b] / count[b]) : -1).append(" in) ");
            EndOverhaul.LOGGER.info("SMOKE grove soil walk (ramp {}, {} pockets): {}", ramp, pockets, sb);
            require(pockets > 0, "no Grove pocket over land on any ray out of the spawn Eyrie");
            int soilCols = count[1] + count[2] + count[3];
            require(soilCols > 0 && count[3] > 0, "a walk across Grove pockets finds no soil patches: " + sb);
            require(count[0] > 3 * soilCols, "End Stone is not the Grove's main ground: " + sb);
            String[] buckets = {"outer third of the ramp", "rest of the ramp", "past it"};
            double[] share = new double[3];
            sb.append("; over ").append(walkedChunks.size()).append(" chunks (").append(pockets).append(" pockets), soil");
            for (int k = 0; k < 3; k++) {
                share[k] = soiled[k] / (double) Math.max(1, walked[k]);
                sb.append(' ').append(soiled[k]).append('/').append(walked[k]).append(String.format(" (%.3f, crusted/pebbled/loam %d/%d/%d) ", share[k],
                        byType[k * 4 + 1], byType[k * 4 + 2], byType[k * 4 + 3])).append(buckets[k]).append(k < 2 ? "," : "");
            }
            EndOverhaul.LOGGER.info("SMOKE grove soil ramp: {}", sb);
            for (int k = 0; k < 3; k++) require(walked[k] > 200, "only " + walked[k] + " land columns in the " + buckets[k] + " to judge the soil ramp by: " + sb);
            require(soiled[2] > 0, "no soil past the ramp: " + sb);
            require(share[0] < share[2] * 0.5, "the soil does not grow in from the Grove pockets' edges: " + sb);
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
            // 384 blocks across: one island in the middle (a First well stands on one 92 wide) must not count for the Wastes
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) if (top(end, x + dx * 48, z + dz * 48) >= 0) land++;
            require(land <= 40, land + " of 81 sampled columns are land");
        }));
        add.accept(new Check("Eyes of Ender lead to the nearest satellite stronghold", () -> {
            BlockPos found = ow.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, BlockPos.ZERO, 100, false);
            Satellite want = l.nearestSatellite(0, 0);
            require(found != null, "nothing found");
            require((found.getX() >> 4) == (want.x() >> 4) && (found.getZ() >> 4) == (want.z() >> 4),
                    "found " + found + ", nearest satellite " + want.x() + "," + want.z());
        }));
        add.accept(new Check("/locate finds the main stronghold at the cluster center", () -> {
            var reg = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = reg.getHolderOrThrow(io.github.rowena151.endoverhaul.structure.MainStronghold.key());
            var found = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, net.minecraft.core.HolderSet.direct(holder), BlockPos.ZERO, 100, false);
            require(found != null, "no stronghold");
            BlockPos p = found.getFirst();
            require((p.getX() >> 4) == (spawn.centerX() >> 4) && (p.getZ() >> 4) == (spawn.centerZ() >> 4), "stronghold at " + p);
        }));
        add.accept(new Check("satellite stronghold: frame on the satellite point, chart chest, pillagers camped at the stair", () -> {
            Satellite s = l.nearestSatellite(0, 0);
            ow.getChunk(s.x() >> 4, s.z() >> 4, ChunkStatus.FULL, true);
            int frames = 0, y = -1;
            for (int yy = ow.getMinBuildHeight(); yy < ow.getMaxBuildHeight() && y < 0; yy++)
                if (ow.getBlockState(new BlockPos(s.x() - 1, yy, s.z())).is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_FRAME.get())) y = yy;
            require(y >= 0, "no frame west of the satellite point " + s.x() + "," + s.z());
            for (BlockPos r : io.github.rowena151.endoverhaul.block.ThresholdFrameBlock.ring(new BlockPos(s.x(), y, s.z())))
                if (ow.getBlockState(r).is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_FRAME.get())) frames++;
            require(frames == 8, frames + " of 8 frame blocks");
            // With End Remastered (compat/EndRemastered): its eyes stand in every socket but the one left for the player, no two alike.
            if (io.github.rowena151.endoverhaul.compat.EndRemastered.active()) {
                int empty = 0, eyes = 0;
                java.util.Set<net.minecraft.resources.ResourceLocation> kinds = new java.util.HashSet<>();
                for (BlockPos r : io.github.rowena151.endoverhaul.block.ThresholdFrameBlock.ring(new BlockPos(s.x(), y, s.z()))) {
                    var f = ow.getBlockState(r);
                    if (!f.getValue(io.github.rowena151.endoverhaul.block.ThresholdFrameBlock.SOCKET)) continue;
                    if (!f.getValue(io.github.rowena151.endoverhaul.block.ThresholdFrameBlock.EYE)) empty++;
                    else {
                        eyes++;
                        if (ow.getBlockEntity(r) instanceof io.github.rowena151.endoverhaul.block.ThresholdFrameBlockEntity be && be.eye() != null) kinds.add(be.eye());
                    }
                }
                require(empty == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.strongholdEndRemasteredEmpty() && eyes >= 1 && kinds.size() == eyes,
                        "End Remastered: " + empty + " empty sockets, " + eyes + " eyes of kinds " + kinds);
            }
            int ox = s.x() - io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece.FRAME_X, oy = y - 1,
                    oz = s.z() - io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece.FRAME_Z;
            var strongholdStart = ow.getChunk(s.x() >> 4, s.z() >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(server.registryAccess()
                    .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getOrThrow(io.github.rowena151.endoverhaul.structure.ThresholdStrongholdStructure.KEY));
            require(strongholdStart != null && strongholdStart.isValid(), "no Threshold Stronghold start at the satellite point");
            var mainPiece = strongholdStart.getPieces().stream().filter(p -> p instanceof io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece)
                    .map(p -> (io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece) p).findFirst();
            require(mainPiece.isPresent(), "the stronghold has no main piece");
            BlockPos chest = new BlockPos(ox, oy, oz).offset(mainPiece.get().chest());
            ow.getChunk(chest.getX() >> 4, chest.getZ() >> 4, ChunkStatus.FULL, true);
            require(ow.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
                    && io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece.CHEST_LOOT.equals(c.getLootTable()), "no chart chest at " + chest + ": " + ow.getBlockState(chest));
            var loot = server.reloadableRegistries().getLootTable(io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece.CHEST_LOOT)
                    .getRandomItems(new net.minecraft.world.level.storage.loot.LootParams.Builder(ow)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, chest.getCenter())
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST));
            require(loot.stream().anyMatch(i -> i.is(net.minecraft.world.item.Items.FILLED_MAP)), "stronghold chest has no Cluster Chart: " + loot);
            // Structure audit ticket D: the storeroom's barrels roll supplies. No book with text stands in it (plan 2026-12-28): the library's table bears candles.
            var kind = mainPiece.get().kind();
            boolean study = kind == io.github.rowena151.endoverhaul.structure.StrongholdKind.STUDY;
            BlockPos barrel = chest.offset(0, 0, -2), table = new BlockPos(ox + 11, oy + 1, oz + 26);
            ow.getChunk(barrel.getX() >> 4, barrel.getZ() >> 4, ChunkStatus.FULL, true);
            ow.getChunk(table.getX() >> 4, table.getZ() >> 4, ChunkStatus.FULL, true);
            require(ow.getBlockEntity(barrel) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity br
                    && java.util.Objects.equals(study ? io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdStudy()
                            : io.github.rowena151.endoverhaul.config.StructureLootConfig.strongholdSupplies(), br.getLootTable()), "storeroom barrel has no loot table at " + barrel);
            require(study || ow.getBlockState(table).is(net.minecraft.world.level.block.Blocks.SPRUCE_SLAB), "no reading table in the library at " + table + ": " + ow.getBlockState(table));
            for (BlockPos q : BlockPos.betweenClosed(ox, oy, oz + 20, ox + 34, oy + 8, oz + 44))
                require(!ow.getBlockState(q).is(net.minecraft.world.level.block.Blocks.LECTERN), "a lectern in the Threshold Stronghold at " + q);
            if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.ruinOverchargeAltarChance() >= 1) {
                BlockPos altar = new BlockPos(ox, oy, oz).offset(mainPiece.get().altar());
                boolean found = false;
                for (BlockPos q : BlockPos.betweenClosed(altar.offset(-2, 0, -2), altar.offset(2, 0, 2))) found |= spentWholeAltar(ow, q);
                require(found, "no spent full-strength Void Altar in the stronghold's storeroom near " + altar);
            }
            boolean deep = kind == io.github.rowena151.endoverhaul.structure.StrongholdKind.SEALED;
            var keepBox = mainPiece.get().getBoundingBox();
            for (int cx = keepBox.minX() >> 4; cx <= keepBox.maxX() >> 4; cx++)
                for (int cz = keepBox.minZ() >> 4; cz <= keepBox.maxZ() >> 4; cz++) ow.getChunk(cx, cz, ChunkStatus.FULL, true);
            // Every way on foot is open: to the frame, the chart and each side room.
            var faults = StrongholdWalk.faults(ow, new BlockPos(ox, oy, oz), mainPiece.get());
            require(faults.isEmpty(), String.join("; ", faults));
            var inside = StrongholdWalk.inside(ow, new BlockPos(ox, oy, oz));
            // The stair (or its shaft) must open to the surface, not end under the ground; a deep one is sealed.
            int ex = s.x() - 1, ez = oz;
            ow.getChunk(ex >> 4, ez >> 4, ChunkStatus.FULL, true);
            int open = oy + io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece.DEPTH + 1;
            while (ow.getBlockState(new BlockPos(ex, open, ez)).isAir() && open < ow.getMaxBuildHeight()) open++;
            int ground = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ex, ez);
            if (deep) {
                require(open < ground - 8, "sealed stronghold at " + ex + "," + ez + " opens near the surface: air to y " + open + ", ground at " + ground);
                require(strongholdStart.getPieces().stream().noneMatch(p -> p instanceof io.github.rowena151.endoverhaul.structure.StrongholdCampPiece),
                        "a sealed stronghold has a camp");
                require(inside.isEmpty(), inside.size() + " illagers in a sealed stronghold");
                EndOverhaul.LOGGER.info("SMOKE sealed stronghold at {} {} {} (ground {})", ox, oy, oz, ground);
                return;
            }
            require(open >= ground, "stronghold entrance at " + ex + "," + ez + " is buried: air stops at y " + open + " ("
                    + ow.getBlockState(new BlockPos(ex, open, ez)) + "), ground at " + ground);
            require(inside.size() == mainPiece.get().garrison(), inside.size() + " illagers inside the " + kind + " at " + ox + "," + oy + "," + oz + ", not " + mainPiece.get().garrison());
            for (var m : inside) require(StrongholdWalk.trouble(m) == null, kind + ": " + StrongholdWalk.trouble(m));
            // The pillagers' camp: persistent pillagers round the stair's mouth (or on the nearest dry ground when water
            // lies there), on dry ground, no Keeper anywhere in the Overworld one.
            var campPiece = strongholdStart.getPieces().stream().filter(p -> p instanceof io.github.rowena151.endoverhaul.structure.StrongholdCampPiece)
                    .map(p -> (io.github.rowena151.endoverhaul.structure.StrongholdCampPiece) p).findFirst();
            require(campPiece.isPresent(), "the stronghold has no camp piece");
            var campBox = campPiece.get().getBoundingBox();
            int reach = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.strongholdCampSearch() + 32;
            require(Math.abs(campBox.getCenter().getX() - ex) <= reach && Math.abs(campBox.getCenter().getZ() - ez) <= reach,
                    "the camp at " + campBox + " is far from the stair at " + ex + "," + ez);
            for (int cx = (campBox.minX() >> 4) - 1; cx <= (campBox.maxX() >> 4) + 1; cx++)
                for (int cz = (campBox.minZ() >> 4) - 1; cz <= (campBox.maxZ() >> 4) + 1; cz++) ow.getChunk(cx, cz, ChunkStatus.FULL, true);
            var camp = net.minecraft.world.phys.AABB.of(campBox).inflate(4, 10, 4);
            var pillagers = ow.getEntitiesOfClass(net.minecraft.world.entity.monster.Pillager.class, camp);
            int want = Math.min(2, campPiece.get().camp().pillagers());
            // A stronghold out at sea with no dry, level ground within stronghold.campSearch: no post to stand on, so no
            // camp pillagers (none left in the water); the inside ones still guard it (Dec 21, seed 4: a sea stronghold).
            if (campPiece.get().atSea() && !campPiece.get().moved()) {
                // the piece's survey is the noise's: the world itself must be water there too
                int wet = 0, columns = 0;
                var dryTops = new java.util.TreeMap<String, Integer>();
                for (int wx = campBox.minX(); wx <= campBox.maxX(); wx += 3)
                    for (int wz = campBox.minZ(); wz <= campBox.maxZ(); wz += 3) {
                        columns++;
                        int floorY = ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, wx, wz);
                        if (!ow.getFluidState(new BlockPos(wx, floorY, wz)).isEmpty()
                                || ow.getBlockState(new BlockPos(wx, floorY - 1, wz)).is(net.minecraft.tags.BlockTags.ICE)) wet++; // a frozen sea is sea (seed 4)
                        else dryTops.merge(ow.getBlockState(new BlockPos(wx, floorY - 1, wz)).getBlock().builtInRegistryHolder().key().location().getPath() + "@" + (floorY - 1), 1, Integer::sum);
                    }
                require(wet * 10 >= columns * 9, "the camp's survey says sea, but only " + wet + " of " + columns + " columns are under water (dry tops " + dryTops + "): " + campPiece.get().describe());
                require(pillagers.isEmpty(), pillagers.size() + " pillagers at a camp with no dry ground: " + campPiece.get().describe());
                require(ow.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.ThresholdKeeper.class, camp.minmax(new net.minecraft.world.phys.AABB(ox - 8, oy - 10, oz - 28, ox + 30, oy + 80, oz + 4)).inflate(0, 0, 60)).isEmpty(), "a Keeper in the Overworld stronghold");
                EndOverhaul.LOGGER.info("SMOKE stronghold camp at {} {} {} is at sea, no dry ground in reach: {}", ox, oy, oz, campPiece.get().describe());
                return;
            }
            if (pillagers.size() < want) {
                StringBuilder near = new StringBuilder();
                for (var q : ow.getEntitiesOfClass(net.minecraft.world.entity.monster.Pillager.class, camp.inflate(96, 64, 96)))
                    near.append(' ').append(q.blockPosition().toShortString()).append(q.isPersistenceRequired() ? "" : "(free)");
                require(false, pillagers.size() + " pillagers camped at the stronghold near " + ox + "," + oz + " (camp " + campBox
                        + (campPiece.get().moved() ? ", moved" : "") + "; " + campPiece.get().describe() + "; pillagers within 96:" + near + ")");
            }
            require(pillagers.stream().noneMatch(p -> p.isInWater()), "a camp pillager stands in water");
            require(pillagers.stream().allMatch(p -> p.isPersistenceRequired()), "a camp pillager would despawn");
            require(pillagers.stream().allMatch(p -> p.getPersistentData().getIntArray(io.github.rowena151.endoverhaul.structure.StrongholdCampPiece.HOME_KEY).length == 4
                    && p.hasRestriction()), "a camp pillager has no saved home to come back to");
            // Rowen, 2026-12-19: no scaffolding at the camp.
            for (var q : BlockPos.betweenClosed(campBox.minX(), campBox.minY(), campBox.minZ(), campBox.maxX(), campBox.maxY(), campBox.maxZ()))
                require(!ow.getBlockState(q).is(net.minecraft.world.level.block.Blocks.SCAFFOLDING), "scaffolding at the stronghold camp, " + q.toShortString());
            require(ow.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.ThresholdKeeper.class, camp.minmax(new net.minecraft.world.phys.AABB(ox - 8, oy - 10, oz - 28, ox + 30, oy + 80, oz + 4)).inflate(0, 0, 60)).isEmpty(), "a Keeper in the Overworld stronghold");
            int banners = 0;
            for (BlockPos q : BlockPos.betweenClosed(campBox.minX(), campBox.minY(), campBox.minZ(), campBox.maxX(), campBox.maxY(), campBox.maxZ()))
                if (ow.getBlockState(q).is(net.minecraft.world.level.block.Blocks.WHITE_BANNER)) banners++;
            require(banners >= 1 || study, "no Illager banner at the camp");
            EndOverhaul.LOGGER.info("SMOKE stronghold camp at {} {} {}: {} pillagers, {} banners, camp {}{}", ox, oy, oz, pillagers.size(), banners, campBox, campPiece.get().moved() ? " (moved to dry ground)" : "");
        }));
        add.accept(new Check("each kind of satellite stronghold on its land: who holds it, and a way on foot to its frame, its chart and every room",
                () -> StrongholdSmoke.check(ow, l)));
        add.accept(new Check("arrival room with a lit return frame on the satellite island; frames land inside it", () -> {
            Satellite s = l.nearestSatellite(0, 0);
            int x = s.x() * e, z = s.z() * e;
            end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            int portals = 0;
            for (int dx = 0; dx <= 5; dx++)
                for (int dz = -3; dz <= 2; dz++)
                    for (int y = 0; y < 200; y++)
                        if (end.getBlockState(new BlockPos(x + dx, y, z + dz)).is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_PORTAL.get())) portals++;
            require(portals == 4, portals + " return portal blocks near " + x + "," + z);
            var t = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(ow, end, net.minecraft.world.entity.EntityType.ARMOR_STAND.create(ow),
                    new net.minecraft.world.phys.Vec3(s.x() + 1.5, 40, s.z() + 1.5), 1.0, true).orElseThrow();
            require(Math.abs(t.pos().x - x) < 6 && Math.abs(t.pos().z - z) < 6, "frame landed at " + t.pos() + ", room at " + x + "," + z);
        }));

        add.accept(new Check("every spawn-cluster satellite has its stronghold frame and its arrival room", () -> {
            List<String> missing = new ArrayList<>();
            for (Satellite s : spawn.satellites()) {
                if (frameY(ow, s.x(), s.z()) < 0) missing.add("ruin " + s.index() + " at " + s.x() + "," + s.z());
                int n = returnPortals(end, s.x() * e, s.z() * e);
                if (n != 4) missing.add("arrival room " + s.index() + " at " + s.x() * e + "," + s.z() * e + " (" + n + " portal blocks)");
            }
            require(missing.isEmpty(), "missing: " + missing);
        }));
        add.accept(new Check("the Eyrie has a lit return frame where the stronghold's portal lands", () -> {
            int x = spawn.centerX() * e, z = spawn.centerZ() * e;
            int n = eyriePortals(end, x, z);
            require(n == 9, n + " of 9 portal blocks in the Eyrie's 3x3 portal at " + x + "," + z);
            var t = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(ow, end, net.minecraft.world.entity.EntityType.ARMOR_STAND.create(ow),
                    new net.minecraft.world.phys.Vec3(spawn.centerX() + 3.5, 30, spawn.centerZ() - 2.5), 1.0, true).orElseThrow();
            require(Math.abs(t.pos().x - x) < 6 && Math.abs(t.pos().z - z) < 6, "stronghold portal landed at " + t.pos() + ", Eyrie room at " + x + "," + z);
        }));
        add.accept(new Check("the stronghold's real portal room and a Threshold frame land on the Eyrie and the satellite", () -> {
            require(io.github.rowena151.endoverhaul.structure.MainStronghold.start(ow, spawn) != null, "no stronghold start");
            var room = io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, spawn).getCenter();
            var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(ow);
            stand.moveTo(room.getX() + 0.5, room.getY(), room.getZ() + 0.5);
            var t = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(ow, stand, room);
            int ex = spawn.centerX() * e, ez = spawn.centerZ() * e;
            require(t != null && t.newLevel() == end && Math.abs(t.pos().x - ex) < 6 && Math.abs(t.pos().z - ez) < 6,
                    "portal room at " + room + " (" + Math.round(Math.sqrt(room.distSqr(new BlockPos(spawn.centerX(), room.getY(), spawn.centerZ()))))
                            + " from the center) landed at " + (t == null ? null : t.pos()) + ", Eyrie " + ex + "," + ez);
            Satellite s = l.nearestSatellite(0, 0);
            int fy = frameY(ow, s.x(), s.z());
            BlockPos portal = null;
            for (BlockPos q : BlockPos.betweenClosed(s.x() - 2, fy - 1, s.z() - 2, s.x() + 3, fy + 1, s.z() + 3))
                if (ow.getBlockState(q).getBlock() instanceof io.github.rowena151.endoverhaul.block.ThresholdPortalBlock) portal = q.immutable();
            BlockPos at = portal != null ? portal : new BlockPos(s.x(), fy, s.z());
            if (portal == null) ow.setBlock(at, io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_PORTAL.get().defaultBlockState(), 3);
            var t2 = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(ow, stand, at);
            require(t2 != null && Math.abs(t2.pos().x - s.x() * e) < 6 && Math.abs(t2.pos().z - s.z() * e) < 6,
                    "Threshold frame landed at " + (t2 == null ? null : t2.pos()) + ", satellite " + s.x() * e + "," + s.z() * e);
            // and back: the satellite's End frame brings a player out standing on this frame, down in the ruin, not
            // on the surface, and lights it (every socket gets its Eye, the opening fills), Eyes or not.
            var traveller = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(ow);
            traveller.moveTo(s.x() * e + 0.5, 60, s.z() * e + 0.5);
            var back = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(end, traveller, new BlockPos(s.x() * e, 60, s.z() * e));
            BlockPos landed = back == null ? null : BlockPos.containing(back.pos());
            require(landed != null && ow.getBlockState(landed.below()).is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_FRAME.get())
                            && ow.getBlockState(landed).getCollisionShape(ow, landed).isEmpty() && ow.getBlockState(landed.above()).getCollisionShape(ow, landed.above()).isEmpty(),
                    "End frame back did not land standing on the ruin frame: " + landed + (landed == null ? "" : " over " + ow.getBlockState(landed.below())));
            require(back.newLevel() == ow && Math.abs(back.pos().y - (fy + 1)) <= 1 && Math.abs(back.pos().x - at.getX()) < 6 && Math.abs(back.pos().z - at.getZ()) < 6,
                    "End frame back landed at " + back.pos() + ", Overworld frame " + at);
            var pairFrame = io.github.rowena151.endoverhaul.travel.PortalFrame.at(ow, landed.below());
            require(pairFrame != null && pairFrame.lit(ow), "the ruin frame was not lit by the trip back");
        }));
        add.accept(new Check("an arrival in the End stays where the portal or the command led", () -> {
            // Real players and real trips: another mod may move whoever arrives (End's Phantasm does).
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "arrival"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, ow, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            try {
                var room = io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, spawn).getCenter();
                var in = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(ow, fp, room);
                require(in != null && in.newLevel() == end, "the stronghold's portal leads nowhere");
                fp.changeDimension(in);
                require(fp.level() == end && fp.position().distanceTo(in.pos()) < 3, "the portal led to " + in.pos() + " but the player is at " + fp.position() + " in " + fp.level().dimension().location());
                fp.teleportTo(ow, room.getX() + 0.5, room.getY(), room.getZ() + 0.5, 0, 0);
                var to = new net.minecraft.world.phys.Vec3(spawn.centerX() * e + 60.5, 150, spawn.centerZ() * e + 60.5);
                fp.teleportTo(end, to.x, to.y, to.z, 0, 0);
                require(fp.level() == end && fp.position().distanceTo(to) < 3, "sent to " + to + " but the player is at " + fp.position());
            } finally {
                server.getPlayerList().remove(fp);
            }
            // The platform an arrival without ground gets stands where it is asked for.
            BlockPos open = new BlockPos(spawn.centerX() * e + 60, 230, spawn.centerZ() * e + 60);
            io.github.rowena151.endoverhaul.travel.PositionalTravel.platform(end, open);
            boolean built = end.getBlockState(open.below()).is(net.minecraft.world.level.block.Blocks.OBSIDIAN) && end.isEmptyBlock(open);
            for (BlockPos q : BlockPos.betweenClosed(open.offset(-2, -1, -2), open.offset(2, -1, 2))) end.removeBlock(q, false); // no ground left up here for later checks
            require(built, "no platform under " + open);
        }));
        add.accept(new Check("the Eyrie portal and the stronghold's portal room are a pair both ways", () -> {
            net.minecraft.world.level.levelgen.structure.BoundingBox room = io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, spawn);
            require(room != null, "no stronghold portal room");
            int[] corner = io.github.rowena151.endoverhaul.structure.EyriePortal.corner(spawn, e);
            var eyrie = io.github.rowena151.endoverhaul.travel.PortalFrame.find(end, corner[0], corner[1], 4, null);
            require(eyrie != null && eyrie.size() == 3 && eyrie.lit(end), "no lit 3x3 Eyrie portal at " + corner[0] + "," + corner[1]);
            var traveller = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(ow);
            BlockPos inPortal = eyrie.opening().get(4);
            var back = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(end, traveller, inPortal);
            require(back != null && back.newLevel() == ow, "Eyrie portal led nowhere");
            BlockPos landed = BlockPos.containing(back.pos());
            require(room.isInside(landed.below()) && ow.getBlockState(landed.below()).is(net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME),
                    "Eyrie portal back landed at " + landed + " over " + ow.getBlockState(landed.below()) + ", portal room " + room);
            var pair = io.github.rowena151.endoverhaul.travel.PortalFrame.at(ow, landed.below());
            require(pair != null && pair.lit(ow), "the stronghold portal was not lit by the trip back");
            // and in: the stronghold portal brings a player out standing on the Eyrie portal's frame
            var in = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(ow, traveller, pair.opening().get(4));
            BlockPos on = in == null ? null : BlockPos.containing(in.pos());
            require(on != null && in.newLevel() == end && eyrie.ring().contains(on.below()), "stronghold portal landed at " + on + ", not on the Eyrie frame");
        }));
        add.accept(new Check("a First quarry: terraces cut into an Obsidian Wastes island within locate reach, its Cracked Vault and a Peeled guard", () -> {
            BlockPos from = new BlockPos(spawn.centerX() * e, 64, spawn.centerZ() * e);
            var holder = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .getHolderOrThrow(io.github.rowena151.endoverhaul.structure.ObsidianQuarryStructure.KEY);
            var hits = io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, from, 1, 12000);
            require(!hits.isEmpty(), "no First quarry within 12000 of " + from);
            BlockPos at = hits.get(0).pos();
            var chunk = end.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
            require(start != null && start.isValid() && start.getPieces().get(0) instanceof io.github.rowena151.endoverhaul.structure.ObsidianQuarryPiece, "no quarry start at " + at);
            var piece = (io.github.rowena151.endoverhaul.structure.ObsidianQuarryPiece) start.getPieces().get(0);
            var box = piece.getBoundingBox();
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            BlockPos mid = piece.origin();
            EndOverhaul.LOGGER.info("SMOKE First quarry at {} ({} blocks from the spawn Eyrie, start chunk {})", mid, Math.round(hits.get(0).distance()), at.toShortString());
            require(end.getBiome(mid).is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.OBSIDIAN_WASTES), "the quarry at " + mid + " is not in the Obsidian Wastes");
            var plan = piece.layout();
            BlockPos floor = mid.offset(0, -plan.maxDepth, 0);
            int cut = 0, obsidian = 0, worked = 0;
            for (int x = -plan.radius; x <= plan.radius; x++)
                for (int z = -plan.radius; z <= plan.radius; z++) {
                    int d = plan.depth(x, z);
                    if (d == 0 || plan.stair(x, z)) continue;
                    if (end.getBlockState(mid.offset(x, -d + 1, z)).isAir() || !end.getBlockState(mid.offset(x, -d + 1, z)).isCollisionShapeFullBlock(end, mid.offset(x, -d + 1, z))) cut++;
                    var fl = end.getBlockState(mid.offset(x, -d, z));
                    if (fl.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || fl.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN) || fl.is(net.minecraft.world.level.block.Blocks.SCULK)) obsidian++;
                    // chips of void slate, and the brick along each bench's brink
                    else if (fl.is(io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get()) || fl.is(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS)
                            || fl.is(io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get())) worked++;
                }
            // On real ground: no floor hangs over the void (its foundation ran out before it met the island), no face stands in the open.
            int hanging = 0, openFaces = 0;
            for (int x = -plan.span(); x <= plan.span(); x++)
                for (int z = -plan.span(); z <= plan.span(); z++) {
                    int d = plan.depth(x, z);
                    if (d > 0) {
                        boolean met = false;
                        for (int k = 1; k <= 7 && !met; k++) met = !end.getBlockState(mid.offset(x, -d - k, z)).isAir();
                        if (!met || end.getBlockState(mid.offset(x, -d - 7, z)).isAir()) hanging++;
                    } else if (Math.max(Math.max(plan.depth(x + 1, z), plan.depth(x - 1, z)), Math.max(plan.depth(x, z + 1), plan.depth(x, z - 1))) > 0
                            && end.getBlockState(mid.offset(x, -2, z)).isAir() && end.getBlockState(mid.offset(x, -4, z)).isAir()) openFaces++;
                }
            EndOverhaul.LOGGER.info("SMOKE First quarry ground: {} floor columns hang over air, {} rim columns open", hanging, openFaces);
            require(hanging <= 2 && openFaces <= 2, "the quarry at " + mid + " is not on solid ground: " + hanging + " floor columns hang, " + openFaces + " rim columns open");
            require(cut >= 60, "the quarry at " + mid + " is barely cut: " + cut + " open columns");
            require(obsidian >= cut * 0.4 && obsidian + worked >= cut * 0.85, "the quarry's floors are not worked obsidian: " + obsidian + " obsidian and " + worked + " slate or brick of " + cut);
            BlockPos v = piece.vaultPos();
            require(end.getBlockState(v).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get()), "no Cracked Vault at " + v + ": " + end.getBlockState(v));
            require(end.getBlockState(floor).isSolid() || end.getBlockState(floor).is(net.minecraft.world.level.block.Blocks.SCULK), "the quarry's floor at " + floor + " is open");
            var guards = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.peeled.Peeled.class, net.minecraft.world.phys.AABB.of(box).inflate(8));
            require(!guards.isEmpty(), "no Peeled holds the quarry at " + mid);
            int furniture = 0;
            for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                var st = end.getBlockState(q);
                if (st.is(OVERWORLD_FURNITURE) && !EndOverhaul.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace())) furniture++;
            }
            require(furniture == 0, furniture + " Overworld furniture blocks in the quarry at " + mid);
            require(io.github.rowena151.endoverhaul.structure.QuarryGuard.near(end, mid.getX(), mid.getZ()), "the Peeled spawner does not see the quarry at " + mid);
        }));
        add.accept(new Check("a Waypost: a stair tower where two Ribbon strips cross, its kept anchor, open doors, /locate finds it", () -> {
            var l2 = EndLattice.get(server);
            double sx = spawn.centerX() * (double) e, sz = spawn.centerZ() * (double) e;
            long t0 = System.nanoTime();
            // The Ribbons lie out past the domains (8,000 to 9,500 End blocks from the spawn Eyrie on the CI seeds): widen until one shows.
            int reach = 9000;
            var sites = io.github.rowena151.endoverhaul.worldgen.WaypostSites.near(l2, sx, sz, reach);
            while (sites.isEmpty() && reach < 24000) sites = io.github.rowena151.endoverhaul.worldgen.WaypostSites.near(l2, sx, sz, reach += 5000);
            EndOverhaul.LOGGER.info("SMOKE Waypost sites within {} of the spawn Eyrie: {} ({} ms)", reach, sites.size(), (System.nanoTime() - t0) / 1_000_000);
            require(!sites.isEmpty(), "no Waypost within " + reach + " of the spawn Eyrie");
            var site = sites.get(0);
            var holder = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .getHolderOrThrow(io.github.rowena151.endoverhaul.structure.WaypostStructure.KEY);
            var chunk = end.getChunk(site.chunkX(), site.chunkZ(), ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
            require(start != null && start.isValid() && start.getPieces().get(0) instanceof io.github.rowena151.endoverhaul.structure.WaypostPiece, "no Waypost start at " + site);
            var piece = (io.github.rowena151.endoverhaul.structure.WaypostPiece) start.getPieces().get(0);
            var box = piece.getBoundingBox();
            for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++)
                for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            BlockPos o = piece.origin();
            var plan = piece.layout();
            EndOverhaul.LOGGER.info("SMOKE Waypost at {} (lower walk {}, upper walk {}, {} blocks from the spawn Eyrie, well {})", o, site.floor(), site.upper(),
                    Math.round(site.distance(sx, sz)), site.hasWell() ? site.wellX() + "," + site.wellZ() : "none");
            require(end.getBiome(o).is(io.github.rowena151.endoverhaul.entity.DrifterSpawner.RIBBONS), "the Waypost at " + o + " is not on the Ribbons: " + end.getBiome(o));
            var anchor = end.getBlockState(piece.anchorPos());
            require(anchor.is(io.github.rowena151.endoverhaul.registry.ModFirst.END_RESPAWN_ANCHOR.get()) && anchor.getValue(io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock.FIXED),
                    "no kept anchor at " + piece.anchorPos() + ": " + anchor);
            int steps = 0;
            for (int k = 0; k < plan.steps(); k++) {
                int[] c = plan.cell(k);
                if (end.getBlockState(o.offset(c[0], plan.stepY(k), c[1])).is(net.minecraft.world.level.block.Blocks.END_STONE_BRICK_STAIRS)
                        && end.getBlockState(o.offset(c[0], plan.stepY(k) + 1, c[1])).isAir()) steps++;
            }
            require(steps == plan.steps(), "only " + steps + " of " + plan.steps() + " steps are clear");
            int[] lo = plan.lowerDoor(), up = plan.upperDoor();
            int sill = plan.upperSill() + 1;
            // both doors open onto ground: the lower strip under the bottom landing, the upper strip by the top one
            require(end.getBlockState(o.offset(lo[0] * 2, 1, lo[1] * 2)).isAir() && end.getBlockState(o.offset(lo[0] * 4, -2, lo[1] * 4)).isSolid(),
                    "the bottom door does not open onto the lower strip");
            // the upper strip's walk may lie up to waypost.maxStep under the sill (WaypostSites takes a strip that near): a step down, not a fall
            boolean upperGround = false;
            for (int y = sill - 2; y >= sill - 2 - io.github.rowena151.endoverhaul.config.WaypostConfig.maxStep() && !upperGround; y--)
                upperGround = end.getBlockState(o.offset(up[0] * 4, y, up[1] * 4)).isSolid();
            if (!(end.getBlockState(o.offset(up[0] * 2, sill + 1, up[1] * 2)).isAir() && upperGround)) {
                StringBuilder col = new StringBuilder();
                for (int y = sill + 3; y >= sill - 10; y--) {
                    var b = end.getBlockState(o.offset(up[0] * 4, y, up[1] * 4));
                    col.append(' ').append(o.getY() + y).append('=').append(b.isAir() ? "air" : b.getBlock().builtInRegistryHolder().key().location().getPath());
                }
                var r2 = new io.github.rowena151.endoverhaul.terrain.Ribbons.Column();
                io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.ribbonColumn(l2, o.getX() + up[0] * 4, o.getZ() + up[1] * 4, r2);
                col.append("; ribbon layers ").append(r2.layers);
                for (int k = 0; k < r2.layers; k++) col.append(String.format(" [%.1f..%.1f]", r2.bottom[k], r2.top[k]));
                require(false, "the upper door does not open onto the upper strip: door " + end.getBlockState(o.offset(up[0] * 2, sill + 1, up[1] * 2)) + " at y " + (o.getY() + sill + 1)
                        + ", upper walk " + site.upper() + ", column 4 out (dir " + up[0] + "," + up[1] + "):" + col);
            }
            // under the tower's footing (y - 1): the strip's rock or the piece's foundation, not the void
            int hanging = 0;
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) if (end.getBlockState(o.offset(x, -2, z)).isAir()) hanging++;
            require(hanging <= 2, hanging + " columns of the Waypost's footing hang over air");
            var hits = io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, o, 1, 800);
            require(!hits.isEmpty() && hits.get(0).pos().getX() >> 4 == site.chunkX() && hits.get(0).pos().getZ() >> 4 == site.chunkZ(), "/locate does not find the Waypost at " + o);
        }));
        add.accept(new Check("a Keeper dungeon: underground in an End island past the domains, Keeper in its hall, vault and spawner", () -> {
            int dr = spawn.domainRadius() * e;
            BlockPos from = new BlockPos(spawn.centerX() * e + dr + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperDungeonDomainDistance(), 64, spawn.centerZ() * e);
            var holder = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .getHolderOrThrow(io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure.KEY);
            var hits = io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, from, 3, 24000);
            require(!hits.isEmpty(), "no Keeper dungeon within 24000 of " + from);
            EndOverhaul.LOGGER.info("SMOKE keeper dungeons near {}: {}", from, hits.stream().map(h -> h.pos() + " (" + Math.round(h.distance()) + ")").toList());
            BlockPos at = hits.get(0).pos();
            var chunk = end.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
            require(start != null && start.isValid(), "no dungeon start at " + at);
            var piece = (io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece) start.getPieces().get(0);
            var box = piece.getBoundingBox();
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            require(io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure.farFromDomains(l, box.getCenter().getX(), box.getCenter().getZ()), "dungeon at " + box.getCenter() + " is near a domain");
            BlockPos hallPost = piece.post();
            int over = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, hallPost.getX(), hallPost.getZ());
            require(over > hallPost.getY() + io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece.CEILING + 1, "the hall at " + hallPost + " is not under the island: surface " + over);
            int solid = 0;
            for (int dx = -6; dx <= 6; dx += 3)
                for (int dz = -5; dz <= 5; dz += 5)
                    if (!end.getBlockState(hallPost.offset(dx, io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece.CEILING + 1, dz)).isAir()) solid++;
            require(solid >= 13, solid + " of 15 blocks over the hall's ceiling are stone");
            var keepers = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.ThresholdKeeper.class, net.minecraft.world.phys.AABB.of(box));
            require(keepers.size() == 1 && keepers.get(0).isPersistenceRequired(), keepers.size() + " Keepers in the dungeon at " + hallPost);
            BlockPos v = new BlockPos(box.minX(), hallPost.getY() - 1, box.minZ() + 2).offset(io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece.VAULT);
            require(end.getBlockState(v).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.RUIN_VAULT.get()), "no vault at " + v + ": " + end.getBlockState(v));
            // The reward room: urns, never chests or barrels.
            int urns = 0;
            for (BlockPos q : BlockPos.betweenClosed(v.offset(-4, 0, -2), v.offset(4, 0, 0))) {
                var bs = end.getBlockState(q);
                require(!bs.is(net.minecraft.world.level.block.Blocks.CHEST) && !bs.is(net.minecraft.world.level.block.Blocks.BARREL), "Overworld furniture in the Keeper's vault room at " + q);
                if (bs.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) urns++;
            }
            require(urns == 4, urns + " urns round the Keeper's vault at " + v);
            for (BlockPos q : BlockPos.betweenClosed(hallPost.offset(-9, 0, -7), hallPost.offset(9, 7, 7)))
                require(!end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.CALCITE) && !end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
                        && !end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.SMOOTH_BASALT), "a geode has grown into the Keeper's hall at " + q);
            // The binders' cell off the corridor: its two urns, and a way in from the corridor.
            BlockPos o = new BlockPos(box.minX(), hallPost.getY() - 1, box.minZ() + 2);
            for (BlockPos q : new BlockPos[] {o.offset(3, 1, 6), o.offset(3, 1, 10)})
                require(end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()), "no urn in the binders' cell at " + q + ": " + end.getBlockState(q));
            for (int x = 4; x <= 10; x++) require(end.getBlockState(o.offset(x, 1, 8)).isAir() && end.getBlockState(o.offset(x, 2, 8)).isAir(), "the way into the binders' cell is blocked at " + o.offset(x, 1, 8));
            if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.keeperDungeonSpawner()) {
                BlockPos sp = new BlockPos(box.minX(), hallPost.getY() - 1, box.minZ() + 2).offset(io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece.COCOON);
                require(end.getBlockState(sp).is(io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.BOUND_COCOON.get()), "no Bound Cocoon at " + sp);
            }
            BlockPos mouth = piece.mouth();
            require(end.getBlockState(mouth).isAir()
                    && end.getBlockState(new BlockPos(mouth.getX(), mouth.getY() - 2, mouth.getZ() - 1)).is(net.minecraft.world.level.block.Blocks.LADDER),
                    "the shaft does not open on the island at " + mouth);
            var arrival = io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure.arrival(start);
            require(arrival.isPresent() && end.getBlockState(arrival.get()).isAir() && end.getBlockState(arrival.get().below()).isSolid(), "no standing room at the arrival " + arrival);
            // The vault: a Rift Gate for each player who fought its Keeper (once each), the key back and a survey for everyone.
            var table = server.reloadableRegistries().getLootTable(io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece.VAULT_LOOT);
            var fighter = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("smoke-fighter".getBytes()), "smoke_fighter"));
            var bystander = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            io.github.rowena151.endoverhaul.entity.KeeperVictors.get(end).record(keepers.get(0).post(), java.util.List.of(fighter.getUUID()));
            java.util.function.Function<net.minecraft.world.entity.player.Player, net.minecraft.world.level.storage.loot.LootParams> params = p ->
                    new net.minecraft.world.level.storage.loot.LootParams.Builder(end)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(v))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, p)
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.VAULT);
            var won = table.getRandomItems(params.apply(fighter));
            require(won.stream().anyMatch(i -> i.is(io.github.rowena151.endoverhaul.registry.ModItems.RIFT_GATE.get())), "the Keeper's fighter got no Rift Gate: " + won);
            require(won.stream().anyMatch(i -> i.is(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get())), "the fighter's key did not come back: " + won);
            require(won.stream().anyMatch(i -> i.is(net.minecraft.world.item.Items.FILLED_MAP)), "the End vault gave no survey or chart: " + won);
            var other = table.getRandomItems(params.apply(bystander));
            require(other.stream().noneMatch(i -> i.is(io.github.rowena151.endoverhaul.registry.ModItems.RIFT_GATE.get())), "a player who never fought got a gate: " + other);
            // The Keeper's Survey: from where the search started it marks this dungeon or a nearer one, and the vault's leads on.
            var found = io.github.rowena151.endoverhaul.structure.KeeperSurvey.nearest(end, from.getX(), from.getZ(), 0);
            require(found.isPresent(), "no Keeper's Survey target near " + from);
            BlockPos marked = found.get().hall();
            require(Math.hypot(marked.getX() - from.getX(), marked.getZ() - from.getZ()) <= Math.hypot(hallPost.getX() - from.getX(), hallPost.getZ() - from.getZ()) + 192,
                    "the survey marks " + marked + ", farther than the dungeon at " + hallPost);
            var sc = end.getChunk(found.get().start().x, found.get().start().z, ChunkStatus.STRUCTURE_STARTS);
            var sStart = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(sc), holder.value(), sc);
            require(sStart != null && sStart.isValid() && sStart.getBoundingBox().isInside(new BlockPos(marked.getX(), sStart.getBoundingBox().minY(), marked.getZ())),
                    "the survey's X at " + marked + " is not in a dungeon");
            var onward = io.github.rowena151.endoverhaul.structure.KeeperSurvey.nearest(end, v.getX(), v.getZ(), io.github.rowena151.endoverhaul.config.KeeperCombatConfig.surveySkipOwn());
            require(onward.isEmpty() || onward.get().hall().distSqr(hallPost) > 160 * 160, "the vault's survey points back at its own dungeon");
            EndOverhaul.LOGGER.info("SMOKE keeper survey from {}: {}; onward from the vault: {}", from, marked, onward.map(f -> f.hall()).orElse(null));
            EndOverhaul.LOGGER.info("SMOKE keeper dungeon: hallPost {}, mouth {}, box {}", hallPost, mouth, box);
        }));
        add.accept(new Check("the Threshold Stronghold has no dragon heads (the head is the dragon's drop)", () -> {
            Satellite s = l.nearestSatellite(0, 0);
            int fy = frameY(ow, s.x(), s.z());
            int heads = 0;
            for (BlockPos q : BlockPos.betweenClosed(s.x() - 30, fy - 10, s.z() - 50, s.x() + 30, fy + 40, s.z() + 10)) {
                var st = ow.getBlockState(q);
                if (st.is(net.minecraft.world.level.block.Blocks.DRAGON_HEAD) || st.is(net.minecraft.world.level.block.Blocks.DRAGON_WALL_HEAD)) heads++;
            }
            require(heads == 0, heads + " dragon heads in the stronghold");
        }));
        add.accept(new Check("Cluster Chart is centered on the stronghold and marks it and every satellite", () -> {
            Satellite s = l.nearestSatellite(0, 0);
            Cluster c = l.nearestCluster(s.x(), s.z());
            var chart = io.github.rowena151.endoverhaul.loot.ClusterChartFunction.chart(ow, s.x(), s.z());
            var data = net.minecraft.world.item.MapItem.getSavedData(chart, ow);
            require(data != null && data.centerX == c.centerX() && data.centerZ == c.centerZ(),
                    "chart centered at " + (data == null ? "nothing" : data.centerX + "," + data.centerZ) + ", stronghold at " + c.centerX() + "," + c.centerZ());
            var decorations = chart.getOrDefault(net.minecraft.core.component.DataComponents.MAP_DECORATIONS,
                    net.minecraft.world.item.component.MapDecorations.EMPTY).decorations();
            require(decorations.size() == c.satellites().size() + 1, decorations.size() + " markers for " + c.satellites().size() + " satellites + stronghold");
            // Markers vanilla can draw: within 63 map pixels (×16 blocks at scale 4) of the center.
            for (var d : decorations.values())
                require(Math.abs(d.x() - c.centerX()) <= 63 * 16 && Math.abs(d.z() - c.centerZ()) <= 63 * 16, "marker off the chart at " + d.x() + "," + d.z());
        }));

        add.accept(new Check("every spawn satellite's Rift Gate is open out to a half on the Eyrie that is chained on the dragon's side", () -> {
            List<String> bad = new ArrayList<>();
            long seed = ow.getSeed();
            var chained = io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED;
            var bound = io.github.rowena151.endoverhaul.block.RiftGateBlock.BOUND;
            for (Satellite s : spawn.satellites()) {
                java.util.UUID id = io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(seed, s);
                int[] sat = io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(s, e);
                int[] eyr = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(spawn, s, e);
                BlockPos a = riftHalf(end, sat[0], sat[1], id), b = riftHalf(end, eyr[0], eyr[1], id);
                if (a == null) bad.add("satellite " + s.index() + " half at " + sat[0] + "," + sat[1]);
                else {
                    // Sealed (shows chains) until a dragon portal key opens it, with dragonPortal.lock on.
                    if (end.getBlockState(a).getValue(chained) != io.github.rowena151.endoverhaul.config.DragonPortalConfig.lock()
                            || !end.getBlockState(a).getValue(bound)) bad.add("satellite " + s.index() + " half " + end.getBlockState(a));
                    if (end.getBlockState(a.above()).is(net.minecraft.world.level.block.Blocks.CHAIN)) bad.add("chains over satellite " + s.index() + "'s half");
                }
                if (b == null) bad.add("Eyrie half for satellite " + s.index() + " at " + eyr[0] + "," + eyr[1]);
                else if (!end.getBlockState(b).getValue(chained)) bad.add("Eyrie half for satellite " + s.index() + " unchained");
            }
            require(bad.isEmpty(), "missing or wrong: " + bad);
        }));
        add.accept(new Check("a keyless player crosses a satellite's gate to the Eyrie, is held there by the chains with the lit portal home in reach, and a Trial Key frees the way back", () -> {
            Satellite s = l.nearestSatellite(0, 0);
            java.util.UUID id = io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(ow.getSeed(), s);
            int[] sat = io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(s, e);
            int[] eyr = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(spawn, s, e);
            BlockPos a = riftHalf(end, sat[0], sat[1], id), b = riftHalf(end, eyr[0], eyr[1], id);
            require(a != null && b != null, "halves not found");
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            player.setPos(a.getX() + 1.5, a.getY(), a.getZ() + 0.5);
            if (io.github.rowena151.endoverhaul.config.DragonPortalConfig.lock()) {
                // The arrival room's seal: the way to the dragon waits for a dragon portal key (from the dungeons).
                require(!io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, a, player), "the sealed gate to the dragon let a player through");
                require(io.github.rowena151.endoverhaul.rift.RiftGates.openDragonPortal(end, a, player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK)),
                        "a dragon portal key did not open the seal");
                require(!end.getBlockState(a).getValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED), "the opened gate still shows its seal");
            }
            require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, a, player), "a player with the seal open could not cross out to the Eyrie");
            var links = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server);
            var pair = links.pair(id).orElseThrow();
            // A fake player's network handler ignores teleports, so check the journey the gate recorded and where it lands.
            require(pair.travelled(0) && pair.chained(), "the outward crossing was not recorded, or it freed the chains");
            var land = io.github.rowena151.endoverhaul.rift.RiftGates.standNear(end, b);
            require(land.distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(b)) < 3, "would land at " + land + ", Eyrie half at " + b);
            BlockPos feet = BlockPos.containing(land);
            require(!end.getBlockState(feet).is(net.minecraft.world.level.block.Blocks.CHAIN) && !end.getBlockState(feet.above()).is(net.minecraft.world.level.block.Blocks.CHAIN),
                    "would land in the Eyrie half's chains at " + feet);
            // Whoever steps out looks at the dragon's hill.
            int[] nest = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(spawn, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
            var hill = new net.minecraft.world.phys.Vec3(nest[0], land.y, nest[1]).subtract(land).normalize();
            var look = io.github.rowena151.endoverhaul.rift.ArrivalView.yaw(end, b, land, pair, 1);
            require(look.isPresent() && hill.dot(net.minecraft.world.phys.Vec3.directionFromRotation(0, (float) look.getAsDouble())) > 0.95, "arrives with the hill out of sight: " + look);
            player.setPos(land.x, land.y, land.z);
            require(!io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, b, player), "crossed back from the Eyrie while chained");
            // Never stranded: the Eyrie's own portal (lit, two-way, checked above) stands in reach of every Eyrie half.
            int[] corner = io.github.rowena151.endoverhaul.structure.EyriePortal.corner(spawn, e);
            var home = io.github.rowena151.endoverhaul.travel.PortalFrame.find(end, corner[0], corner[1], 4, null);
            require(home != null && home.lit(end), "no lit Eyrie portal home at " + corner[0] + "," + corner[1]);
            double far = Math.hypot(land.x - corner[0], land.z - corner[1]);
            require(far < 200, "the Eyrie half lands " + Math.round(far) + " blocks from the portal home");
            var back = io.github.rowena151.endoverhaul.travel.PositionalTravel.frame(end, player, home.opening().get(4));
            require(back != null && back.newLevel() == ow, "the Eyrie portal does not lead home");
            var key = new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get());
            io.github.rowena151.endoverhaul.rift.RiftGates.unlock(end, b, player, key);
            var chained = io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED;
            var bound = io.github.rowena151.endoverhaul.block.RiftGateBlock.BOUND;
            require(!end.getBlockState(a).getValue(chained) && !end.getBlockState(b).getValue(chained)
                    && !end.getBlockState(a).getValue(bound) && !end.getBlockState(b).getValue(bound), "not both freed");
            require(!end.getBlockState(b.above()).is(net.minecraft.world.level.block.Blocks.CHAIN), "chains left over the freed Eyrie half");
            require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, b, player), "travel back refused after the key");
            require(links.pair(id).orElseThrow().permanent(), "travelled both ways but not permanent");
        }));
        add.accept(new Check("every spawn satellite's extra Rift Gates stand lit on their waystones and at their shrines or crypts, and a pearl hops out to one", () -> {
            List<String> bad = new ArrayList<>();
            long seed = ow.getSeed();
            int gates = 0, crypts = 0, shrines = 0, targets = 0, dungeons = 0;
            io.github.rowena151.endoverhaul.rift.RiftExtras.Extra hop = null;
            BlockPos hopA = null, hopB = null;
            for (Satellite s : spawn.satellites()) {
                var xs = io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, s);
                if (xs.stream().filter(x -> x.n() == 1).count() != 1 || xs.size() > 2) bad.add("satellite " + s.index() + " has the gates " + xs);
                for (var x : xs) {
                    gates++;
                    java.util.UUID id = x.pair(seed);
                    BlockPos a = riftHalf(end, x.nearX(), x.nearZ(), id);
                    if (a == null) bad.add(x.ref() + " waystone at " + x.nearX() + "," + x.nearZ());
                    else if (end.getBlockState(a).getValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED)) bad.add(x.ref() + " waystone chained");
                    if (x.kind().setOnUse()) { // a Keeper's or a well's: its far half is set when first used (checked below)
                        targets++;
                        continue;
                    }
                    BlockPos b = riftHalf(end, x.farX(), x.farZ(), id);
                    if (b == null) bad.add(x.ref() + " " + x.kind() + " half at " + x.farX() + "," + x.farZ() + " (" + column(end, x.farX(), x.farZ()) + ")");
                    else if (x.kind() == io.github.rowena151.endoverhaul.rift.RiftExtras.Kind.DUNGEON) {
                        // An offshoot dungeon's island: its Trial Core and Trial Vault stand in the arena beside the gate.
                        dungeons++;
                        boolean core = false, vault = false;
                        var halls = io.github.rowena151.endoverhaul.structure.TrialHallsPiece.in(end, x.farX() >> 4, x.farZ() >> 4);
                        for (var room : halls)
                            if (room.core() != null) {
                                for (BlockPos q : new BlockPos[] {room.core(), room.vault()}) end.getChunk(q.getX() >> 4, q.getZ() >> 4, ChunkStatus.FULL, true);
                                core |= end.getBlockState(room.core()).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_CORE.get());
                                vault |= end.getBlockState(room.vault()).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_VAULT.get());
                            }
                        if (!halls.isEmpty()) {
                            String wrong = TrialHallsSmoke.wrong(end, x.ref(), halls.get(0).style().ground(), true, halls);
                            if (wrong != null) bad.add(wrong);
                        } else for (BlockPos q : BlockPos.betweenClosed(b.offset(-24, -6, -24), b.offset(24, 4, 24))) {
                            core |= end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_CORE.get());
                            vault |= end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_VAULT.get());
                        }
                        // The gate names the dungeon it was planned as, and whoever steps out looks at its way in.
                        var named = io.github.rowena151.endoverhaul.structure.DungeonIslandPlan.beyond(end, x);
                        if (!halls.isEmpty() && halls.get(0).style() != named) bad.add(x.ref() + " says it leads to " + named + " and leads to " + halls.get(0).style());
                        var stand = io.github.rowena151.endoverhaul.rift.RiftGates.standNear(end, b);
                        var pair = io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> n.ensureExtra(id, x.ref(), true));
                        var yaw = io.github.rowena151.endoverhaul.rift.ArrivalView.yaw(end, b, stand, pair, 1);
                        if (yaw.isEmpty()) bad.add(x.ref() + " turns nobody toward its dungeon");
                        else for (var room : halls) {
                            if (room.kind() != io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind.FLIGHT && room.kind() != io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind.WELL) continue;
                            var way = net.minecraft.world.phys.Vec3.atCenterOf(room.inside().getCenter()).subtract(stand).multiply(1, 0, 1).normalize();
                            if (way.dot(net.minecraft.world.phys.Vec3.directionFromRotation(0, (float) yaw.getAsDouble())) < 0.95) bad.add(x.ref() + ": the stair is not in sight on arrival");
                        }
                        if (!core || !vault) bad.add(x.ref() + " dungeon at " + b + " has core " + core + ", vault " + vault);
                        double out = Math.hypot(x.farX() - s.x() * (double) e, x.farZ() - s.z() * (double) e);
                        if (out < 1300) bad.add(x.ref() + " dungeon only " + (int) out + " blocks from its satellite");
                        if (hop == null && a != null) {
                            hop = x;
                            hopA = a;
                            hopB = b;
                        }
                        EndOverhaul.LOGGER.info("SMOKE extra gate {} DUNGEON far half at {} ({} blocks out, {} rooms)", x.ref(), b, (int) out, halls.size());
                    } else {
                        boolean crypt = end.getBlockState(b.below(2)).is(io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get());
                        if (crypt) crypts++;
                        else shrines++;
                        if (hop == null && a != null) {
                            hop = x;
                            hopA = a;
                            hopB = b;
                        }
                        EndOverhaul.LOGGER.info("SMOKE extra gate {} {} ({}) far half at {}", x.ref(), x.kind(), crypt ? "crypt" : "shrine", b);
                    }
                }
            }
            EndOverhaul.LOGGER.info("SMOKE extra gates round the spawn cluster: {} ({} dungeons, {} crypts, {} shrines, {} to targets)", gates, dungeons, crypts, shrines, targets);
            require(!io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraSettings().dungeons() || crypts + shrines == 0,
                    "with dungeons on, " + (crypts + shrines) + " offshoot gates still lead to a shrine or crypt");
            require(spawn.satellites().size() >= 3 && spawn.satellites().size() <= 7, "the spawn cluster has " + spawn.satellites().size() + " satellites (want 3-7)");
            require(bad.isEmpty(), "missing or wrong: " + bad);
            require(hop != null, "no extra gate with a far half to hop to");
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            player.setPos(hopA.getX() + 0.5, hopA.getY() + 1, hopA.getZ() + 0.5);
            require(!io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, hopA, player), "a sleeping waystone let somebody through");
            require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, hopB, player), "the far end did not wake the gate");
            require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, hopA, player), "the waystone refused the hop");
            var pair = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server).pair(hop.pair(seed)).orElseThrow();
            require(pair.travelled(0) && !pair.chained() && hop.ref().equals(pair.extra()), "the hop was not recorded on a lit extra pair");
            var land = io.github.rowena151.endoverhaul.rift.RiftGates.standNear(end, hopB);
            require(land.distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(hopB)) < 3, "would land at " + land + ", far half at " + hopB);
            java.util.Set<Long> ids = new java.util.HashSet<>();
            for (var st : io.github.rowena151.endoverhaul.sky.SkySync.placed(server)) ids.add(st.node().id());
            require(ids.contains(io.github.rowena151.endoverhaul.sky.SkyGraph.halfId(hop.pair(seed), 1)), "the far half is not a star");
        }));
        add.accept(new Check("an extra gate to a target leads into the Keeper's dungeon", () -> {
            long seed = ow.getSeed();
            io.github.rowena151.endoverhaul.rift.RiftExtras.Extra t = null;
            for (int r = 0; r <= 1 && t == null; r++)
                for (Cluster c : l.clustersAround(spawn.centerX(), spawn.centerZ(), r))
                    for (Satellite s : c.satellites())
                        for (var x : io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, s))
                            if (t == null && x.kind() == io.github.rowena151.endoverhaul.rift.RiftExtras.Kind.TARGET) t = x;
            require(t != null, "no target gate in the clusters round spawn");
            java.util.UUID id = t.pair(seed);
            BlockPos a = riftHalf(end, t.nearX(), t.nearZ(), id);
            require(a != null, "the target gate's waystone is missing at " + t.nearX() + "," + t.nearZ());
            // The Keeper's waystone reads apart (soul lanterns, no end rods) and says where it leads.
            int lanterns = 0, rods = 0;
            for (BlockPos q : BlockPos.betweenClosed(a.offset(-4, -2, -4), a.offset(4, 7, 4))) {
                if (end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.SOUL_LANTERN)) lanterns++;
                if (end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.END_ROD)) rods++;
            }
            require(lanterns >= 4 && rods == 0, "the Keeper's waystone at " + a + " has " + lanterns + " soul lanterns and " + rods + " end rods");
            require("keeper".equals(io.github.rowena151.endoverhaul.rift.RiftGates.leads(server, t.ref(), 0)), "the Keeper's waystone does not say where it leads");
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            player.setPos(a.getX() + 0.5, a.getY() + 1, a.getZ() + 0.5);
            wakeFromAfar(end, a, player, id, t);
            require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, a, player), "the target gate refused the hop");
            var at = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server).pair(id).orElseThrow().half(1).placed();
            require(at != null, "the far half was not set");
            var saved = io.github.rowena151.endoverhaul.rift.RiftRegistry.target(server, t.ref());
            require(saved != null && saved.found(), "the target lookup was not saved: " + saved);
            BlockPos b = new BlockPos(at.x(), at.y(), at.z());
            // The dungeon the lookup saved: its start may sit up to a few chunks off its placement chunk (it looks for
            // ground, and keeps off First wells), so ask the start itself where it receives travellers.
            var keeperSet = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .getOrThrow(io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure.KEY);
            var keeperStart = end.getChunk(saved.chunkX(), saved.chunkZ(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(keeperSet);
            var keeper = io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure.arrival(keeperStart);
            require(keeper.isPresent() && Math.hypot(keeper.get().getX() - b.getX(), keeper.get().getZ() - b.getZ()) < 32,
                    "the far half at " + b + " is not at a Keeper's dungeon (its arrival: " + keeper + ")");
            EndOverhaul.LOGGER.info("SMOKE target gate {} leads to {} (dungeon at {})", t.ref(), b, keeper.get());
        }));
        add.accept(new Check("the way out of the domain: the Eyrie's eye finds a well, and a Well gate's far half lands on a standing well's rim", () -> {
            long seed = ow.getSeed();
            int ex = spawn.centerX() * e, ez = spawn.centerZ() * e;
            var eye = io.github.rowena151.endoverhaul.item.DriftingEyeItem.target(end, ex, ez);
            require(eye != null, "the Eyrie's Drifting Ender Eye hangs still: no well within " + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellLocateFar());
            EndOverhaul.LOGGER.info("SMOKE the Eyrie's eye drifts to the well at {}, {} ({} blocks)", eye.x(), eye.z(), (int) eye.distance(ex, ez));
            io.github.rowena151.endoverhaul.rift.RiftExtras.Extra w = null;
            for (int r = 0; r <= 1 && w == null; r++)
                for (Cluster c : l.clustersAround(spawn.centerX(), spawn.centerZ(), r))
                    for (Satellite s : c.satellites())
                        for (var x : io.github.rowena151.endoverhaul.rift.RiftExtraGates.plan(l, s))
                            if (w == null && x.kind() == io.github.rowena151.endoverhaul.rift.RiftExtras.Kind.WELL) w = x;
            require(w != null, "no Well gate in the clusters round spawn");
            java.util.UUID id = w.pair(seed);
            BlockPos a = riftHalf(end, w.nearX(), w.nearZ(), id);
            require(a != null, "the Well gate's waystone is missing at " + w.nearX() + "," + w.nearZ());
            int sculk = 0;
            for (BlockPos q : BlockPos.betweenClosed(a.offset(-2, -3, -2), a.offset(2, 0, 2)))
                if (end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.SCULK)) sculk++;
            require(sculk >= 8, "the Well waystone at " + a + " has " + sculk + " sculk, not a ring");
            require("well".equals(io.github.rowena151.endoverhaul.rift.RiftGates.leads(server, w.ref(), 0)), "the Well waystone does not say where it leads");
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            player.setPos(a.getX() + 0.5, a.getY() + 1, a.getZ() + 0.5);
            wakeFromAfar(end, a, player, id, w);
            require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, a, player), "the Well gate refused the hop");
            var at = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server).pair(id).orElseThrow().half(1).placed();
            require(at != null, "the Well gate's far half was not set");
            BlockPos b = new BlockPos(at.x(), at.y(), at.z());
            BlockPos heart = null;
            for (BlockPos q : BlockPos.betweenClosed(b.offset(-6, -3, -6), b.offset(6, 3, 6)))
                if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModFirst.WELL_HEART.get())) heart = q.immutable();
            require(heart != null, "no Well Heart within 6 blocks of the far half at " + b);
            require(Math.abs(b.getX() - heart.getX()) > 1 || Math.abs(b.getZ() - heart.getZ()) > 1, "the far half at " + b + " is in the basin");
            var site = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(seed).siteInChunk(heart.getX() >> 4, heart.getZ() >> 4);
            require(site.isPresent() && io.github.rowena151.endoverhaul.first.Wells.stands(end, site.get()), "the far half's well at " + heart + " is no standing site");
            Cluster home = l.cluster(w.sat().cell());
            require(!home.inDomain(b.getX() / (double) e, b.getZ() / (double) e), "the Well gate's far half at " + b + " is inside its domain");
            EndOverhaul.LOGGER.info("SMOKE Well gate {} leads out to {} (Heart {}, {} blocks from its satellite)", w.ref(), b, heart,
                    (int) Math.hypot(b.getX() - w.nearX(), b.getZ() - w.nearZ()));
        }));
        add.accept(new Check("the main stronghold's portal room has a chest with a Rift Gate", () -> {
            require(io.github.rowena151.endoverhaul.structure.MainStronghold.start(ow, spawn) != null, "no stronghold start at the cluster center");
            var box = io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, spawn);
            require(box != null, "stronghold has no portal room");
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) ow.getChunk(cx, cz, ChunkStatus.FULL, true);
            BlockPos chest = null;
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                if (ow.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                        && io.github.rowena151.endoverhaul.structure.MainStronghold.PORTAL_ROOM_LOOT.equals(c.getLootTable())) chest = p.immutable();
            require(chest != null, "no Rift Gate chest in the portal room " + box);
            require(ow.getBlockState(chest.above()).isAir() && ow.getBlockState(chest.below()).isSolid(), "the Rift Gate chest at " + chest + " is shut in or hangs in the air");
        }));
        add.accept(new Check("every main stronghold round the spawn cluster stands at its cluster's center and has a portal room", () -> {
            int reach = Integer.getInteger("endoverhaul.strongholds", 1), without = 0, all = 0; // -PsmokeJvmArgs=-Dendoverhaul.strongholds=8 for 289
            StringBuilder where = new StringBuilder();
            for (int i = -reach; i <= reach; i++)
                for (int j = -reach; j <= reach; j++) {
                    Cluster c = l.cluster(i, j);
                    all++;
                    require(io.github.rowena151.endoverhaul.structure.MainStronghold.start(ow, c) != null, "no stronghold start at the center of cluster " + i + "," + j);
                    // However big a mod makes it, it keeps off its satellites (a Threshold Stronghold reaches at most 46 blocks from its frame).
                    var whole = io.github.rowena151.endoverhaul.structure.MainStronghold.start(ow, c).getBoundingBox();
                    for (var s : c.satellites())
                        require(!whole.intersects(s.x() - 46, s.z() - 46, s.x() + 46, s.z() + 46), "the main stronghold " + whole + " of cluster " + i + "," + j + " reaches its satellite at " + s.x() + "," + s.z());
                    if (io.github.rowena151.endoverhaul.structure.MainStronghold.portalRoom(ow, c) != null) continue;
                    without++;
                    where.append(' ').append(i).append(',').append(j);
                }
            require(without == 0, without + " of " + all + " main strongholds have no portal room: clusters" + where);
            // Better Strongholds' own spread is shut off: its strongholds stand only here.
            require(ow.getChunkSource().getGeneratorState().getPlacementsForStructure(server.registryAccess()
                    .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(io.github.rowena151.endoverhaul.structure.MainStronghold.key())).size() == 1,
                    "strongholds are placed by more than one structure set");
        }));

        add.accept(new Check("a Dungeons and Taverns stronghold has one great library, with a Threshold Key only where the config asks for it", () -> {
            int libraries = 0, reach = Integer.getInteger("endoverhaul.strongholds", 1);
            for (int i = -reach; i <= reach; i++)
                for (int j = -reach; j <= reach; j++) {
                    var start = io.github.rowena151.endoverhaul.structure.MainStronghold.start(ow, l.cluster(i, j));
                    require(start != null, "no stronghold start at the center of cluster " + i + "," + j);
                    if (start.getPieces().stream().noneMatch(io.github.rowena151.endoverhaul.compat.TavernStrongholds::isPortalRoom)) continue;
                    var rooms = start.getPieces().stream().filter(io.github.rowena151.endoverhaul.compat.TavernStrongholds::isLibrary).toList();
                    require(rooms.size() == 1, rooms.size() + " great libraries in the stronghold of cluster " + i + "," + j);
                    libraries++;
                    if (Math.abs(i) + Math.abs(j) > 1) continue; // Built and looked into: the spawn cluster's and its four neighbours'.
                    BlockPos p = io.github.rowena151.endoverhaul.compat.TavernStrongholds.keyChest((net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece) rooms.getFirst());
                    ow.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.FULL, true);
                    require(ow.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c
                            && io.github.rowena151.endoverhaul.config.KeeperCombatConfig.tavernLibraryKey() == io.github.rowena151.endoverhaul.compat.TavernStrongholds.KEY_LOOT.equals(c.getLootTable()),
                            "the wrong chest for tavernLibraryKey at " + p + ": " + ow.getBlockState(p));
                    var front = p.relative(ow.getBlockState(p).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING));
                    require(ow.getBlockState(p.above()).getCollisionShape(ow, p.above()).isEmpty() && ow.getBlockState(front).getCollisionShape(ow, front).isEmpty(),
                            "the key chest at " + p + " is shut in: " + ow.getBlockState(p.above()) + ", " + ow.getBlockState(front));
                    var loot = server.reloadableRegistries().getLootTable(io.github.rowena151.endoverhaul.compat.TavernStrongholds.KEY_LOOT)
                            .getRandomItems(new net.minecraft.world.level.storage.loot.LootParams.Builder(ow)
                                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.getCenter())
                                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST));
                    int keys = loot.stream().filter(s -> s.is(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get())).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
                    require(keys == 1, keys + " Threshold Keys in the key chest's loot");
                }
            boolean overhaul = net.neoforged.fml.ModList.get().isLoaded("mr_dungeons_andtavernsstrongholdoverhaul") && !io.github.rowena151.endoverhaul.compat.BetterStrongholds.loaded();
            require(overhaul == (libraries > 0), libraries + " Dungeons and Taverns strongholds stand" + (overhaul ? "" : " without the mod"));
        }));

        add.accept(new Check("no XP Altar generates in the Overworld (crafted only, Rowen 2026-12-18)", () -> {
            require(io.github.rowena151.endoverhaul.command.LocateStructures.structuresIn(ow).stream()
                    .noneMatch(h -> h.key().location().getPath().equals("xp_altar")), "the Overworld offers an XP Altar");
            var reg = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var altar = reg.getHolderOrThrow(io.github.rowena151.endoverhaul.structure.XpAltarStructure.KEY);
            var found = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, net.minecraft.core.HolderSet.direct(altar), BlockPos.ZERO, 150, false);
            require(found == null, "an XP Altar generated at " + (found == null ? null : found.getFirst()));
        }));

        add.accept(new Check("a Lith lane is found between two islands in the Wastes, and its Lith rides it", () -> {
            Cluster other = l.cluster(1, 0);
            int x = (spawn.centerX() + other.centerX()) / 2 * e, z = (spawn.centerZ() + other.centerZ()) / 2 * e;
            for (int cx = -6; cx <= 6; cx++)
                for (int cz = -6; cz <= 6; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz, ChunkStatus.FULL, true);
            var lanes = io.github.rowena151.endoverhaul.lith.LithLanes.get(end);
            io.github.rowena151.endoverhaul.lith.LithLanes.Lane lane = null;
            var r = net.minecraft.util.RandomSource.create(7);
            for (int i = 0; i < 600 && lane == null; i++)
                lane = io.github.rowena151.endoverhaul.lith.LithManager.findLane(end, new BlockPos(x, 64, z), r, false);
            require(lane != null, "no Lith lane near " + x + " " + z);
            EndOverhaul.LOGGER.info("SMOKE Lith lane {} {}: {} to {}, {} blocks", lane.id, lane.variant.id(), lane.a, lane.b, (int) lane.length());
            // Its ends sit off two shores with open sea under them, and the way between is clear for its body.
            for (boolean atB : new boolean[] {false, true}) {
                var end2 = atB ? lane.b : lane.a;
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, net.minecraft.util.Mth.floor(end2.x), net.minecraft.util.Mth.floor(end2.z));
                require(top < end2.y, "a lane end at " + end2 + " sits in the ground (surface " + top + ")");
                // Its back is flush with the shore beside it, where a rider steps off.
                var shore = lane.shore(atB, 2.0);
                int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, net.minecraft.util.Mth.floor(shore.x), net.minecraft.util.Mth.floor(shore.z));
                require(Math.abs(ground - shore.y) <= 2, "the shore beside " + end2 + " is at y " + ground + ", the Lith's back at " + shore.y);
            }
            var lith = io.github.rowena151.endoverhaul.lith.LithManager.spawn(end, lane, end.getGameTime(), false);
            require(lith != null && lith.laneId() == lane.id, "no Lith was put on lane " + lane.id);
            var at = io.github.rowena151.endoverhaul.lith.Lith.where(lane, end.getGameTime());
            require(lith.position().distanceTo(at) < 0.01, "the Lith is at " + lith.position() + ", its lane puts it at " + at);
            require(!lith.shouldBeSaved(), "a Lith would be saved in its chunk");
            lith.discard();
            require(lane.entity == null, "a removed Lith still holds its lane");
            // A Mooring built on the shore at end A: its frame's comparator output reads 15 while the Lith waits there.
            var shoreA = lane.shore(false, 2.0);
            BlockPos m = BlockPos.containing(shoreA.x, shoreA.y - 1, shoreA.z);
            end.setBlockAndUpdate(m, net.minecraft.world.level.block.Blocks.LODESTONE.defaultBlockState());
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
                end.setBlockAndUpdate(m.relative(d), io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState());
            require(io.github.rowena151.endoverhaul.lith.LithMoorings.isMooring(end, m), "no Mooring at " + m.toShortString());
            lane.mooringA = m.asLong();
            long savedHeld = lane.held;
            lane.held = end.getGameTime(); // waiting at A
            var frame = m.relative(net.minecraft.core.Direction.EAST);
            int signal = end.getBlockState(frame).getAnalogOutputSignal(end, frame);
            require(signal == 15, "the Mooring frame reads " + signal + " with its Lith docked");
            lane.held = end.getGameTime() - io.github.rowena151.endoverhaul.lith.LithPath.clockFor(lane.length(),
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lithSpeed(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lithPause(), 0.5, true);
            signal = end.getBlockState(frame).getAnalogOutputSignal(end, frame);
            require(signal == 0, "the Mooring frame reads " + signal + " with its Lith away");
            lane.mooringA = 0;
            lane.held = savedHeld;
        }));
        add.accept(new Check("void tears ocean fills the End below its low sea level, over an alien sea floor", () -> {
            int sl = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL;
            Cluster other = l.cluster(1, 0);
            int x = (spawn.centerX() + other.centerX()) / 2 * e, z = (spawn.centerZ() + other.centerZ()) / 2 * e;
            end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            for (int y : new int[] {sl - 1, sl - 2}) {
                var fluid = end.getFluidState(new BlockPos(x, y, z));
                require(fluid.is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS.get()), "no void tears at y " + y + ": " + fluid);
            }
            // The sea floor: tears down to it, then obsidian, amethyst or crying obsidian, somewhere above the bottom of the world.
            int floor = Integer.MIN_VALUE;
            for (int y = sl - 3; y >= end.getMinBuildHeight(); y--) {
                var st = end.getBlockState(new BlockPos(x, y, z));
                if (st.getFluidState().is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS.get())) continue;
                if (st.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || st.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
                        || st.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN) || st.getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock) {
                    floor = y;
                    break;
                }
                require(false, "the sea at " + x + " " + z + " ends at y " + y + " in " + st + ", not on its floor");
            }
            require(floor > end.getMinBuildHeight(), "no sea floor under the tears at " + x + " " + z);
            EndOverhaul.LOGGER.info("SMOKE sea floor at {} {}: y {}", x, z, floor);
            require(end.getBlockState(new BlockPos(x, sl + 2, z)).isAir(), "ocean above the sea level");
            // The tears' crystals grow in beds, with bare sea between so it still reads as void: count the chunks with one 3 blocks above the
            // tears round the middle of the nearest bed. Shoals and Tearspouts keep them off in places, so the search widens ring by ring until it has one.
            int[] bed = io.github.rowena151.endoverhaul.worldgen.TearSpireFeature.nearestBed(end.registryAccess(), l, x, z, (bx, bz) -> true);
            require(bed != null, "no crystal bed in the sea round " + x + " " + z);
            int spires = 0, rings = 0;
            for (; rings <= 8 && (rings <= 4 || spires == 0); rings++)
            for (int cx = -rings; cx <= rings; cx++)
                for (int cz = -rings; cz <= rings; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) != rings) continue;
                    var ch = end.getChunk((bed[0] >> 4) + cx, (bed[1] >> 4) + cz, ChunkStatus.FULL, true);
                    boolean found = false;
                    for (int bx = 0; bx < 16 && !found; bx++)
                        for (int bz = 0; bz < 16 && !found; bz++) {
                            var st = ch.getBlockState(new BlockPos(ch.getPos().getMinBlockX() + bx, sl + 3, ch.getPos().getMinBlockZ() + bz));
                            found = st.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || st.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK)
                                    || st.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
                        }
                    if (found) spires++;
                }
            EndOverhaul.LOGGER.info("SMOKE tear spires: {} within {} chunks of {} {}", spires, rings - 1, bed[0], bed[1]);
            require(spires > 0, "no tear spires break the sea in the bed at " + bed[0] + " " + bed[1]);
        }));
        add.accept(new Check("falling into void tears at End (8000, 8000) lands in the Overworld at (1000, 1000)", () -> {
            var t = io.github.rowena151.endoverhaul.travel.PositionalTravel.to(end, ow,
                    net.minecraft.world.entity.EntityType.ARMOR_STAND.create(end), new net.minecraft.world.phys.Vec3(8000.5, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL - 2, 8000.5), 1.0).orElseThrow();
            require(t.newLevel() == ow && (int) Math.floor(t.pos().x) == 1000 && (int) Math.floor(t.pos().z) == 1000, "landed at " + t.pos());
            require(t.pos().y > ow.getSeaLevel() - 20, "landed underground at " + t.pos());
        }));

        // M3: one dragon and one fight per cluster.
        int[] perch = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(spawn, e,
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
        add.accept(new Check("the Eyrie has a nest with a bedrock socket in its hollow and scattered pillars with End Crystals", () -> {
            int ring = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarRingMax() + 8;
            for (int cx = (perch[0] - 24) >> 4; cx <= (perch[0] + 24) >> 4; cx++)
                for (int cz = (perch[1] - 24) >> 4; cz <= (perch[1] + 24) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
            // Each pillar's chunk is held (forced) while its crystal is counted: the pillars scatter far, and a chunk
            // loaded only once lets its entities go again.
            for (var pl : io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(ow.getSeed(), spawn)) {
                end.setChunkForced((perch[0] + pl.dx()) >> 4, (perch[1] + pl.dz()) >> 4, true);
                end.getChunk((perch[0] + pl.dx()) >> 4, (perch[1] + pl.dz()) >> 4, ChunkStatus.FULL, true);
            }
            // The server has not ticked yet: let the pillars' chunks finish loading their entities (the crystals) before
            // counting, so the count doesn't depend on which checks ran first.
            var pillarChunks = io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(ow.getSeed(), spawn)
                    .stream().map(p -> net.minecraft.world.level.ChunkPos.asLong((perch[0] + p.dx()) >> 4, (perch[1] + p.dz()) >> 4)).distinct().toList();
            var em = ((io.github.rowena151.endoverhaul.mixin.ServerLevelEntitiesAccessor) end).endoverhaul$entityManager();
            long deadline = System.currentTimeMillis() + 60000;
            server.managedBlock(() -> {
                // A freshly generated pillar chunk is promoted to full (and so loads its entities) by a chunk task.
                while (end.getChunkSource().pollTask()) {}
                em.tick();
                return System.currentTimeMillis() > deadline || pillarChunks.stream().allMatch(end::areEntitiesLoaded);
            });
            require(pillarChunks.stream().allMatch(end::areEntitiesLoaded), "the perch pillars' chunk entities did not load: "
                    + pillarChunks.stream().filter(k -> !end.areEntitiesLoaded(k)).map(k -> new net.minecraft.world.level.ChunkPos(k).toString()).toList());
            int y = top(end, perch[0], perch[1]);
            require(end.getBlockState(new BlockPos(perch[0], y, perch[1])).is(net.minecraft.world.level.block.Blocks.BEDROCK)
                            && !end.getBlockState(new BlockPos(perch[0], y - 1, perch[1])).is(net.minecraft.world.level.block.Blocks.BEDROCK),
                    "no one-block bedrock socket on the perch at " + perch[0] + "," + y + "," + perch[1]);
            // The socket lies in a hollow: the nest's ground round it stands higher on every side.
            int rimmed = 0;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
                int lip = Integer.MIN_VALUE;
                for (int k = 4; k <= 12; k++) lip = Math.max(lip, top(end, perch[0] + d[0] * k, perch[1] + d[1] * k));
                if (lip > y + 1) rimmed++;
            }
            require(rimmed >= 6, "the socket at y " + y + " is not in a hollow (" + rimmed + " of 8 sides higher)");
            // The hollow holds the dragon's hoard and is ringed by ribs, and the air it lands through stays open.
            int bones = 0, hoard = 0, urns = 0;
            for (BlockPos p : BlockPos.betweenClosed(perch[0] - 14, y, perch[1] - 14, perch[0] + 14, y + 16, perch[1] + 14)) {
                var st = end.getBlockState(p);
                boolean over = p.getY() > y && Math.abs(p.getX() - perch[0]) <= 1 && Math.abs(p.getZ() - perch[1]) <= 1;
                require(!over || st.isAir() || !st.isCollisionShapeFullBlock(end, p) || p.getY() == y + 1, "a block over the socket: " + st + " at " + p);
                if (st.is(net.minecraft.world.level.block.Blocks.BONE_BLOCK) && p.getY() > y + 4) bones++;
                if (st.is(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL.get())) hoard++;
                if (st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) {
                    urns++;
                    require(end.getBlockEntity(p) instanceof net.minecraft.world.RandomizableContainer u
                            && io.github.rowena151.endoverhaul.structure.EyrieArenaPiece.URN_LOOT.equals(u.getLootTable()), "the hoard's urn at " + p + " is empty");
                }
            }
            require(bones >= 20 && hoard >= 2 && urns >= 1, "the nest is bare: " + bones + " blocks of rib, " + hoard + " Hoard Crystals, " + urns + " urns");
            // The pillars scatter: not all on one ring, none nearer than pillarRingRadius, none past pillarRingMax.
            var ps = io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(ow.getSeed(), spawn);
            double near = Double.MAX_VALUE, far = 0;
            for (var pl : ps) {
                double r = Math.hypot(pl.dx(), pl.dz());
                near = Math.min(near, r);
                far = Math.max(far, r);
                require(r >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarRing() - 1 && r <= ring, "a pillar " + Math.round(r) + " from the perch");
                int g = top(end, perch[0] + pl.dx() + pl.radius() + 2, perch[1] + pl.dz());
                require(g > end.getMinBuildHeight() + 5, "the pillar at " + pl + " stands over the void");
            }
            require(ps.isEmpty() || far - near >= 12, "the pillars stand on one ring (" + Math.round(near) + " to " + Math.round(far) + ")");
            EndOverhaul.LOGGER.info("SMOKE pillars {} to {} blocks from the perch", Math.round(near), Math.round(far));
            int crystals = end.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class,
                    new net.minecraft.world.phys.AABB(perch[0], end.getMinBuildHeight(), perch[1], perch[0], end.getMaxBuildHeight(), perch[1])
                            .inflate(ring, 0, ring)).size();
            int want = ps.size(); // a pillar with no site anywhere is left out
            require(want >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.resummonCrystals(), "only " + want + " pillars: too few to resummon");
            require(crystals == want, crystals + " crystals around the perch, expected " + want);
        }));
        add.accept(new Check("the breath zone round the perch is lifeless and scoured, and refuses natural spawns", () -> {
            long seed = end.getSeed();
            int nest = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.nestClearRadius();
            int reach = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.breathZoneMaxRadius();
            int land = 0, scoured = 0, life = 0;
            String lifeAt = "";
            for (int x = perch[0] - reach; x <= perch[0] + reach; x += 3)
                for (int z = perch[1] - reach; z <= perch[1] + reach; z += 3) {
                    double dx = x - perch[0], dz = z - perch[1];
                    if (dx * dx + dz * dz <= (nest + 2) * (nest + 2) || io.github.rowena151.endoverhaul.worldgen.EyrieGen.breathDepth(seed, x + 0.5, z + 0.5) < 1
                            || io.github.rowena151.endoverhaul.worldgen.EyrieGen.inSpire(seed, x + 0.5, z + 0.5, 10)) continue;
                    var ch = end.getChunk(x >> 4, z >> 4);
                    int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                    if (y < 8) continue;
                    land++;
                    var topState = ch.getBlockState(new BlockPos(x, y, z));
                    if (topState.is(io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get())
                            || topState.is(io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get())) scoured++;
                    for (int k = y + 1; k > y - 3; k--) {
                        var st = ch.getBlockState(new BlockPos(x, k, z));
                        if (st.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get()) || st.is(io.github.rowena151.endoverhaul.registry.ModBloom.GROVE_SPROUT.get())
                                || st.is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT) || st.is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER)
                                || st.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATHBLOOM.get())) {
                            life++;
                            if (lifeAt.isEmpty()) lifeAt = x + "," + k + "," + z + " " + st.getBlock().getDescriptionId();
                        }
                    }
                }
            EndOverhaul.LOGGER.info("SMOKE breath zone: {} land columns sampled deep in it, {} scoured, {} with life", land, scoured, life);
            require(land > 50, "only " + land + " land columns deep in the breath zone round " + perch[0] + "," + perch[1]);
            require(life == 0, life + " living blocks deep in the breath zone, e.g. at " + lifeAt);
            require(scoured * 3 > land, "only " + scoured + " of " + land + " columns deep in the breath zone are scorched or worn");
            require(io.github.rowena151.endoverhaul.dragon.BreathZoneLife.refused(end, perch[0] + 30.5, perch[1] + 0.5), "a spawn 30 blocks from the perch is not refused");
            require(!io.github.rowena151.endoverhaul.dragon.BreathZoneLife.refused(end, perch[0] + reach + 60.5, perch[1] + 0.5), "a spawn well outside the breath zone is refused");
        }));
        add.accept(new Check("domain weather (T14): a forced Dragon Storm reaches the Roost, strikes a pillar or the perch, and clears", () -> {
            io.github.rowena151.endoverhaul.weather.DomainWeather.force(end, spawn.cell(), io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM, 400);
            require(io.github.rowena151.endoverhaul.weather.DomainWeather.kindAt(end, perch[0] + 0.5, perch[1] + 0.5)
                    == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM, "no storm at the perch after forcing one");
            // A strike picks a pillar or the perch at random and skips a column that is not loaded: load them all, as round a
            // player at the Roost (earlier checks' chunks may have been let go: a random pick failed on two seeds, Dec 21).
            end.getChunk(perch[0] >> 4, perch[1] >> 4);
            for (var pl : io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(end.getSeed(), spawn))
                end.getChunk((perch[0] + pl.dx()) >> 4, (perch[1] + pl.dz()) >> 4);
            BlockPos hit = io.github.rowena151.endoverhaul.weather.DomainWeather.stormStrike(end, spawn, java.util.List.of());
            require(hit != null, "the storm found nowhere to strike");
            require(Math.hypot(hit.getX() - perch[0], hit.getZ() - perch[1]) <= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarRingMax() + 8,
                    "the strike at " + hit + " is not on the pillar ring round " + perch[0] + ", " + perch[1]);
            io.github.rowena151.endoverhaul.weather.DomainWeather.force(end, spawn.cell(), io.github.rowena151.endoverhaul.weather.WeatherKind.CLEAR, 0);
            require(io.github.rowena151.endoverhaul.weather.DomainWeather.kindAt(end, perch[0] + 0.5, perch[1] + 0.5)
                    == io.github.rowena151.endoverhaul.weather.WeatherKind.CLEAR, "forcing clear left the storm");
            EndOverhaul.LOGGER.info("SMOKE weather: storm strike at {}, domain age {} days", hit,
                    String.format(java.util.Locale.ROOT, "%.2f", io.github.rowena151.endoverhaul.weather.DomainWeather.ageDays(end, spawn)));
        }));
        Cluster other = l.cluster(1, 0);
        // The far cluster's arena has no ticket here, so its dragon is not visible by UUID yet: keep the references.
        var dragons = new io.github.rowena151.endoverhaul.dragon.ClusterDragon[2];
        add.accept(new Check("two clusters have two dragons, each flying around its own perch", () -> {
            var a = io.github.rowena151.endoverhaul.dragon.ClusterFights.ensureDragon(end, spawn, true);
            var b = io.github.rowena151.endoverhaul.dragon.ClusterFights.ensureDragon(end, other, true);
            require(a != null && b != null && a != b && !a.getUUID().equals(b.getUUID()), "dragons " + a + " / " + b);
            dragons[0] = a;
            dragons[1] = b;
            require(a.cell().equals(spawn.cell()) && b.cell().equals(other.cell()), "cells " + a.cell() + " / " + b.cell());
            // out on its circle its chunk may have no ticket either: then it is not visible, and the second call finds none, but makes none
            var again = io.github.rowena151.endoverhaul.dragon.ClusterFights.ensureDragon(end, spawn, false);
            require((again == null || again == a) && a.getUUID().equals(io.github.rowena151.endoverhaul.dragon.DragonData.get(end.getServer()).dragon(spawn.cell())),
                    "a second call made another dragon: " + again);
            for (var d : List.of(a, b)) {
                d.findClosestNode();
                var o = d.getFightOrigin();
                for (var n : ((io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor) d).endoverhaul$nodes()) {
                    double dx = n.x - o.getX(), dz = n.z - o.getZ();
                    require(Math.sqrt(dx * dx + dz * dz) <= 61, "node " + n + " is " + Math.round(Math.sqrt(dx * dx + dz * dz)) + " from perch " + o);
                    require(n.y > o.getY(), "node " + n + " below the perch " + o);
                }
            }
            int[] p2 = io.github.rowena151.endoverhaul.dragon.DragonArena.perch(other, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
            require(a.getFightOrigin().getX() == perch[0] && a.getFightOrigin().getZ() == perch[1], "spawn dragon origin " + a.getFightOrigin());
            require(b.getFightOrigin().getX() == p2[0] && b.getFightOrigin().getZ() == p2[1], "other dragon origin " + b.getFightOrigin());
        }));
        add.accept(new Check("Chain Posts stand on the domain's land, none in the Wastes, and hold fliers only under the cloud", () -> {
            var postBlock = io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST.get();
            int cx = spawn.centerX() * e, cz = spawn.centerZ() * e;
            List<BlockPos> found = postsAround(end, cx, cz, 6, postBlock);
            require(!found.isEmpty(), "no Chain Post within 6 chunks of the Eyrie center " + cx + "," + cz);
            Cluster next = l.cluster(1, 0);
            int wx = (spawn.centerX() + next.centerX()) / 2 * e, wz = (spawn.centerZ() + next.centerZ()) / 2 * e;
            if (!l.nearestCluster((double) wx / e, (double) wz / e).inDomain((double) wx / e, (double) wz / e))
                require(postsAround(end, wx, wz, 2, postBlock).isEmpty(), "a Chain Post in the Wastes at " + wx + "," + wz);
            post[0] = found.get(0);
            // Points of interest placed during world gen are registered by tasks queued for the server thread.
            server.managedBlock(() -> server.getPendingTasksCount() == 0);
            double cloud = io.github.rowena151.endoverhaul.domain.Domains.cloudHeight(end);
            var under = new net.minecraft.world.phys.Vec3(post[0].getX() + 20.5, cloud - 10, post[0].getZ() + 0.5);
            var over = new net.minecraft.world.phys.Vec3(post[0].getX() + 20.5, cloud + 5, post[0].getZ() + 0.5);
            require(io.github.rowena151.endoverhaul.domain.Domains.activeAt(end, under.x, under.z) != null, "no active domain at " + under);
            require(io.github.rowena151.endoverhaul.domain.Grounding.nearestPost(end, under, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.postRange()).isPresent(), "post " + post[0] + " is not a point of interest");
            require(io.github.rowena151.endoverhaul.domain.Grounding.holdingPost(end, under).isPresent(), "post " + post[0] + " does not hold a flier at " + under);
            require(io.github.rowena151.endoverhaul.domain.Grounding.holdingPost(end, over).isEmpty(), "post " + post[0] + " holds a flier above the cloud at " + over);
        }));
        add.accept(new Check("the Eyrie Spire stands between the portal and the perch, off the hill and out of the pillar ring, its lift spanning the break", () -> {
            BlockPos v = eyrieVault(end, spawn, e);
            require(v != null, "no Eyrie Vault in the Spire's pod");
            BlockPos origin = v.subtract(io.github.rowena151.endoverhaul.structure.SpireBlueprint.VAULT);
            int[] sp = io.github.rowena151.endoverhaul.dragon.EyrieLayout.spire(spawn.centerX() * e, spawn.centerZ() * e,
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spireOffset());
            require(origin.getX() == sp[0] && origin.getZ() == sp[1], "the vault at " + v + " is not where the Spire centred at " + sp[0] + "," + sp[1] + " puts it");
            var pad = io.github.rowena151.endoverhaul.registry.ModLift.LIFT_PAD.get();
            BlockPos lower = origin.offset(io.github.rowena151.endoverhaul.structure.SpireBlueprint.LOWER_PAD), upper = origin.offset(io.github.rowena151.endoverhaul.structure.SpireBlueprint.UPPER_PAD);
            require(end.getBlockState(lower).is(pad) && end.getBlockState(upper).is(pad), "lift pads missing: " + end.getBlockState(lower) + " / " + end.getBlockState(upper));
            for (int y = lower.getY() + 1; y < upper.getY(); y++)
                require(end.getBlockState(new BlockPos(lower.getX(), y, lower.getZ())).getCollisionShape(end, new BlockPos(lower.getX(), y, lower.getZ())).isEmpty(),
                        "the lift column is blocked at y " + y);
            BlockPos chest = origin.offset(io.github.rowena151.endoverhaul.structure.SpireBlueprint.CACHE);
            require(end.getBlockState(chest).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get())
                    && end.getBlockEntity(chest) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity cache
                    && cache.loot().equals(io.github.rowena151.endoverhaul.structure.EyrieSpirePiece.CHEST_LOOT),
                    "no Cracked Vault holding the Spire's loot in the lower tower at " + chest + ": " + end.getBlockState(chest));
            if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spireOverchargeAltar()) {
                BlockPos altar = origin.offset(io.github.rowena151.endoverhaul.structure.EyrieSpirePiece.ALTAR);
                require(spentWholeAltar(end, altar), "no spent full-strength Void Altar on the forecourt at " + altar + ": " + end.getBlockState(altar));
            }
            var spire = (io.github.rowena151.endoverhaul.structure.EyrieSpirePiece) end.structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(origin),
                    x -> x instanceof io.github.rowena151.endoverhaul.structure.EyrieSpireStructure).get(0).getPieces().get(0);
            var yard = spire.yard();
            require(yard != null, "no room for the Spire's yard");
            var laid = io.github.rowena151.endoverhaul.structure.SpireStory.yard(io.github.rowena151.endoverhaul.structure.SpireBlueprint.variant(end.getSeed(), origin.getX(), origin.getZ()), yard);
            for (var b : laid.entrySet()) {
                BlockPos at = origin.offset(BlockPos.of(b.getKey())).above(spire.yardDy());
                require(end.getBlockState(at).is(b.getValue().getBlock()), "the yard at " + yard + " has " + end.getBlockState(at) + " at " + at + ", not " + b.getValue());
            }
            int[] portal = io.github.rowena151.endoverhaul.structure.EyriePortal.corner(spawn, e);
            require(portal[1] < origin.getZ() && origin.getZ() < perch[1], "the Spire is not between the portal " + portal[1] + " and the perch " + perch[1]);
            for (var pl : io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(ow.getSeed(), spawn))
                require(Math.hypot(perch[0] + pl.dx() - origin.getX(), perch[1] + pl.dz() - origin.getZ()) > 14, "a pillar stands at the Spire: " + pl);
            EndOverhaul.LOGGER.info("SMOKE Eyrie Spire at {}, vault {}, portal corner {},{}, perch {},{}", origin, v, portal[0], portal[1], perch[0], perch[1]);
        }));
        add.accept(new Check("the Eyrie Vault sits sealed in the Spire's pod, keyed to a Dragon Scale", () -> {
            BlockPos v = eyrieVault(end, spawn, e);
            require(v != null, "no Eyrie Vault in the Spire's pod");
            require(end.getBlockEntity(v) instanceof net.minecraft.world.level.block.entity.vault.VaultBlockEntity vb
                    && vb.getConfig().keyItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get())
                    && vb.getConfig().lootTable().equals(io.github.rowena151.endoverhaul.dragon.EyrieRewards.VAULT_LOOT), "vault at " + v + " is not keyed to a scale");
            require(io.github.rowena151.endoverhaul.dragon.EyrieRewards.sealed(end, v), "vault at " + v + " opens while the dragon lives");
            var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            fake.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()));
            var ev = net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(fake, net.minecraft.world.InteractionHand.MAIN_HAND, v,
                    new net.minecraft.world.phys.BlockHitResult(v.getCenter(), net.minecraft.core.Direction.SOUTH, v, false));
            fake.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            require(ev.isCanceled(), "a scale on the sealed vault was not refused");
        }));
        add.accept(new Check("killing a cluster's dragon slays only its domain and lights every Eyrie link", () -> {
            var seen = io.github.rowena151.endoverhaul.dragon.ClusterFights.find(end, spawn.cell());
            var a = seen != null ? seen : dragons[0]; // out on its circle it may not be visible by UUID
            require(a != null && !a.isRemoved(), "spawn dragon missing");
            // the halves loaded at the kill must drop their chains by it, with no chunk load to help
            var loadedAtKill = new java.util.HashSet<Satellite>();
            for (Satellite s : spawn.satellites()) {
                int[] xz = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(spawn, s, e);
                if (end.getChunkSource().getChunkNow(xz[0] >> 4, xz[1] >> 4) != null) loadedAtKill.add(s);
            }
            a.kill();
            io.github.rowena151.endoverhaul.dragon.ClusterFights.flushSnaps(end);
            var domains = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server);
            long now = end.getGameTime();
            require(domains.touch(spawn.cell(), now).state() == io.github.rowena151.endoverhaul.domain.DomainState.SLAIN, "spawn domain not slain");
            require(domains.touch(other.cell(), now).state() == io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, "other domain changed");
            require(dragons[1] != null && dragons[1].isAlive() && !dragons[1].isRemoved(), "other dragon gone");
            require(io.github.rowena151.endoverhaul.dragon.ClusterFights.ensureDragon(end, spawn, false) == null, "a slain domain kept a dragon");
            var net = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server);
            for (Satellite s : spawn.satellites()) {
                var id = io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(ow.getSeed(), s);
                require(net.pair(id).map(p -> !p.chained()).orElse(false), "link of satellite " + s + " still chained");
                int[] xz = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(spawn, s, e);
                BlockPos half = riftHalf(end, xz[0], xz[1], id);
                // a half whose chunk was away at the kill (only those) drops its chains on the tick after its chunk loads (a queued
                // server task, which never runs inside this one tick): run that task's work here
                if (half != null && !loadedAtKill.contains(s)) io.github.rowena151.endoverhaul.dragon.ClusterFights.syncLoadedGates(end, end.getChunkAt(half));
                require(half != null && !end.getBlockState(half).getValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED),
                        "Eyrie half of satellite " + s + " still shows chains");
            }
        }));
        add.accept(new Check("the perch stands on its hill", () -> {
            BlockPos p = io.github.rowena151.endoverhaul.dragon.EyrieRewards.perch(end, spawn.cell());
            BlockPos fl = io.github.rowena151.endoverhaul.dragon.EyrieRewards.floor(end, p.getX(), p.getZ());
            int rise = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchRise();
            int held = 0, ground = 0;
            StringBuilder seen = new StringBuilder();
            for (int[] d : new int[][] {{12, 0}, {-12, 0}, {0, 12}, {0, -12}, {9, 9}, {-9, 9}, {9, -9}, {-9, -9}}) {
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, fl.getX() + d[0], fl.getZ() + d[1]) - 1;
                if (top <= end.getMinBuildHeight() + 1) continue; // void beside an island edge: no hill there to find
                ground++;
                seen.append(' ').append(top - fl.getY());
                if (top >= fl.getY() - 7) held++;
            }
            require(held * 2 >= ground && held > 0, "the hill under the perch is missing (slope tops relative to the floor:" + seen + ")");
            // Just past the hill's own foot (the massif's skirt and benches reach out to it; HILL_TOP + rise + 8, the
            // old cone's foot, lies on the flank), all round, skipping void past an island's edge.
            int foot = io.github.rowena151.endoverhaul.structure.EyrieArenaPiece.foot(rise) + 3;
            java.util.List<Integer> beyond = new java.util.ArrayList<>();
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                        fl.getX() + (int) Math.round(foot * Math.cos(a)), fl.getZ() + (int) Math.round(foot * Math.sin(a))) - 1;
                if (top > end.getMinBuildHeight() + 1) beyond.add(top);
            }
            // The middle of the ground round it (a gully or the sea on one side doesn't make a hill); void all round: over nothing.
            java.util.Collections.sort(beyond);
            int low = beyond.isEmpty() ? end.getMinBuildHeight() : beyond.get(beyond.size() / 2);
            EndOverhaul.LOGGER.info("SMOKE perch hill: floor y {}, ground beyond the foot (middle) {} of {}, slope{}", fl.getY(), low, beyond, seen);
            require(low <= fl.getY() - rise / 2, "the perch is not up high: floor " + fl.getY() + ", ground beyond the hill " + low);
        }));
        add.accept(new Check("Eyries: the First's stair climbs the dragon's hill to the breach, a block a step, with room overhead", () -> {
            BlockPos fl = io.github.rowena151.endoverhaul.dragon.EyrieRewards.floor(end, perch[0], perch[1]);
            int rows = 0, last = Integer.MIN_VALUE, lastX = 0, lastZ = 0, lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
            for (int z = fl.getZ() - 7; z >= fl.getZ() - 28; z--) {
                // the treads of this row: whatever is laid in brick there, all at one height
                java.util.Map<Integer, Integer> heights = new java.util.TreeMap<>(), across = new java.util.HashMap<>();
                for (int x = fl.getX() - 6; x <= fl.getX() + 6; x++)
                    // never the Spire's broken bridge, which ends over the stair
                    for (int y = last == Integer.MIN_VALUE ? fl.getY() + 8 : last + 1; y >= fl.getY() - 40; y--) {
                        var b = end.getBlockState(new BlockPos(x, y, z));
                        if (!b.is(net.minecraft.world.level.block.Blocks.END_STONE_BRICK_STAIRS) && !b.is(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS) && !b.is(io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get())) continue;
                        if (end.getBlockState(new BlockPos(x, y + 1, z)).isAir() && end.getBlockState(new BlockPos(x, y + 2, z)).isAir()) {
                            heights.merge(y, 1, Integer::sum);
                            if (Math.abs(x - fl.getX()) < Math.abs(across.getOrDefault(y, 99) - fl.getX())) across.put(y, x);
                        }
                        break;
                    }
                var most = heights.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).orElse(null);
                if (most == null || most.getValue() < 2) continue;
                int y = most.getKey();
                if (last != Integer.MIN_VALUE && lastZ == z + 1) require(Math.abs(y - last) <= 1, "the stair jumps from " + last + " to " + y + " at z " + z);
                last = y;
                lastX = across.get(y);
                lastZ = z;
                rows++;
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }
            EndOverhaul.LOGGER.info("SMOKE nest stair: {} rows of treads, from y {} up to {}, the socket at {}", rows, lowest, highest, fl.getY());
            require(rows >= 8 && highest >= fl.getY() + 2 && highest - lowest >= 5, "only " + rows + " rows of treads, from " + lowest + " to " + highest + ", the socket at " + fl.getY());
            // and all of it on foot, from the lowest tread to the socket, never leaving the stair for the hill's side
            var feet = new FootPath(end);
            var foot = feet.standing(new BlockPos(lastX, last + 1, lastZ), 1);
            require(foot != null, "nowhere to stand on the lowest tread at " + lastX + " " + last + " " + lastZ);
            var way = feet.find(foot, fl, s -> Math.hypot(s.x() - fl.getX(), s.z() - fl.getZ()) <= 5, 20000).path();
            require(way != null, "no way on foot from the lowest tread at " + foot.block().toShortString() + " to the socket at " + fl.toShortString());
            require(way.stream().allMatch(s -> Math.abs(s.x() - fl.getX()) <= 7), "the way up from " + foot.block().toShortString() + " leaves the stair");
            EndOverhaul.LOGGER.info("SMOKE nest stair: {} steps on foot from {} to the socket", way.size(), foot.block().toShortString());
        }));
        add.accept(new Check("the kill drops Heart, Head, Wings and scales on the perch and unseals the Eyrie Vault", () -> {
            BlockPos p = io.github.rowena151.endoverhaul.dragon.EyrieRewards.perch(end, spawn.cell());
            var items = end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p).inflate(4, 8, 4));
            for (var item : new net.minecraft.world.item.Item[] {io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_HEART.get(),
                    net.minecraft.world.item.Items.DRAGON_HEAD, net.minecraft.world.item.Items.DRAGON_EGG, io.github.rowena151.endoverhaul.registry.ModItems.WING_MEMBRANE.get(),
                    io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()}) {
                require(items.stream().anyMatch(i -> i.getItem().is(item)), "no " + item + " on the perch at " + p);
            }
            BlockPos fl = io.github.rowena151.endoverhaul.dragon.EyrieRewards.floor(end, p.getX(), p.getZ());
            require(portalCells(end, fl) == 0, "the dragon's death made " + portalCells(end, fl) + " exit portal blocks around the socket");
            BlockPos v = eyrieVault(end, spawn, e);
            require(v != null && !io.github.rowena151.endoverhaul.dragon.EyrieRewards.sealed(end, v), "vault still sealed after the kill");
            // Vanilla rules: a scale opens it once per player.
            var fake = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
            var hit = new net.minecraft.world.phys.BlockHitResult(v.getCenter(), net.minecraft.core.Direction.SOUTH, v, false);
            var active = end.getBlockState(v).setValue(net.minecraft.world.level.block.VaultBlock.STATE,
                    net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE);
            var scales = new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get(), 2);
            fake.setItemInHand(hand, scales);
            end.setBlock(v, active, 3);
            require(!net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(fake, hand, v, hit).isCanceled(), "the unsealed vault refused the scale");
            end.getBlockState(v).useItemOn(fake.getItemInHand(hand), end, fake, hand, hit);
            require(fake.getItemInHand(hand).getCount() == 1, "the vault took " + (2 - fake.getItemInHand(hand).getCount()) + " scales, not 1");
            var vb = (net.minecraft.world.level.block.entity.vault.VaultBlockEntity) end.getBlockEntity(v);
            require(((io.github.rowena151.endoverhaul.mixin.VaultServerDataInvoker) vb.getServerData()).endoverhaul$rewardedPlayers().contains(fake.getUUID()),
                    "the opener was not recorded");
            end.setBlock(v, active, 3);
            end.getBlockState(v).useItemOn(fake.getItemInHand(hand), end, fake, hand, hit);
            require(fake.getItemInHand(hand).getCount() == 1, "the vault opened twice for one player");
            fake.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
            require(!io.github.rowena151.endoverhaul.domain.Breath.nearby(end, p, 48).isEmpty(), "no breath storm over the Eyrie");
        }));
        add.accept(new Check("the lit links appear in the sky graph sent to every player", () -> {
            var g = io.github.rowena151.endoverhaul.sky.SkySync.graph(server);
            for (Satellite s : spawn.satellites()) {
                int[] xz = io.github.rowena151.endoverhaul.rift.RiftLattice.satelliteHalf(s, e);
                require(g.stream().anyMatch(n -> Math.abs(n.x() - xz[0] - 0.5) < 1 && Math.abs(n.z() - xz[1] - 0.5) < 1),
                        "no light at satellite " + s + "'s half " + xz[0] + " " + xz[1]);
                int[] ey = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(spawn, s, e);
                require(g.stream().anyMatch(n -> n.kind() == io.github.rowena151.endoverhaul.sky.SkyGraph.Kind.EYRIE
                                && Math.abs(n.x() - ey[0] - 0.5) < 1 && Math.abs(n.z() - ey[1] - 0.5) < 1),
                        "no Eyrie light at satellite " + s + "'s Eyrie half " + ey[0] + " " + ey[1]);
            }
            // Every star whose other end shows is joined to it by a line (Rowen, 2026-12-28).
            var sky = io.github.rowena151.endoverhaul.sky.SkyStars.of(g, 0, 6000);
            java.util.Map<Long, Integer> star = new java.util.HashMap<>();
            for (int i = 0; i < sky.stars().size(); i++) star.put(sky.stars().get(i).id(), i);
            java.util.Set<Integer> joined = new java.util.HashSet<>();
            for (int[] line : sky.lines()) for (int i : line) joined.add(i);
            int bare = 0, single = 0;
            for (int i = 0; i < sky.stars().size(); i++) {
                if (sky.stars().get(i).partner() == 0) single++;
                else if (star.containsKey(sky.stars().get(i).partner()) && !joined.contains(i)) bare++;
            }
            EndOverhaul.LOGGER.info("SMOKE stars: {}, {} lines, {} know no other end, {} show with it but have no line", sky.stars().size(), sky.lines().length, single, bare);
            require(single == 0 && bare == 0, single + " stars know no other end, " + bare + " have no line to the one they show with");
            io.github.rowena151.endoverhaul.sky.SkySync.tick(server);
            require(!io.github.rowena151.endoverhaul.sky.SkySync.tick(server), "an unchanged graph was sent again");
            // A change is sent: a new pair placed, then taken away again.
            java.util.UUID probe = new java.util.UUID(0x5ce1L, 0x5ce1L);
            io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server,
                    n -> n.create(probe, new io.github.rowena151.endoverhaul.rift.RiftNetwork.Place("minecraft:overworld", 123, 64, 456)));
            require(io.github.rowena151.endoverhaul.sky.SkySync.tick(server), "a newly placed Anchor was not sent");
            io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> {
                n.forget(probe, 0);
                return null;
            });
            require(io.github.rowena151.endoverhaul.sky.SkySync.tick(server), "a removed Anchor was not sent");
        }));
        add.accept(new Check("a slain domain's Chain Posts hold no one", () -> {
            require(post[0] != null, "no post found earlier");
            double cloud = io.github.rowena151.endoverhaul.domain.Domains.cloudHeight(end);
            var under = new net.minecraft.world.phys.Vec3(post[0].getX() + 20.5, cloud - 10, post[0].getZ() + 0.5);
            require(io.github.rowena151.endoverhaul.domain.Grounding.holdingPost(end, under).isEmpty(), "a slain domain's post still holds at " + under);
            end.getChunk(post[0]); // found by an earlier check, whose chunks may since have been let go
            int crumbled = io.github.rowena151.endoverhaul.domain.Destabilisation.crumblePosts(end, net.minecraft.world.phys.Vec3.atCenterOf(post[0]));
            require(crumbled > 0 && !end.getBlockState(post[0]).is(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST.get()),
                    "the slain domain's post at " + post[0] + " did not crumble");
        }));
        add.accept(new Check("creatures in a slain domain are destabilised and meet their fate; the Wastes' are spared; a Heart shelters", () -> {
            var effect = io.github.rowena151.endoverhaul.registry.ModPotions.DESTABILISED;
            BlockPos at = io.github.rowena151.endoverhaul.dragon.EyrieRewards.perch(end, spawn.cell()).above().east(3);
            var doomed = net.minecraft.world.entity.EntityType.SHULKER.create(end);
            doomed.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            end.addFreshEntity(doomed);
            Cluster next = l.cluster(1, 0);
            int wx = (spawn.centerX() + next.centerX()) / 2 * e, wz = (spawn.centerZ() + next.centerZ()) / 2 * e;
            boolean wastes = !l.nearestCluster((double) wx / e, (double) wz / e).inDomain((double) wx / e, (double) wz / e);
            var spared = net.minecraft.world.entity.EntityType.SHULKER.create(end);
            end.getChunk(wx >> 4, wz >> 4);
            spared.moveTo(wx + 0.5, 90, wz + 0.5);
            if (wastes) end.addFreshEntity(spared);
            long now = end.getGameTime();
            io.github.rowena151.endoverhaul.domain.Destabilisation.tick(end, now);
            require(doomed.hasEffect(effect), "a shulker in the slain domain is not destabilised");
            // The sky over it is still the dragons' own (docs/22): a Wyrm up there is spared, one down in the domain is not.
            for (int wy : new int[] {io.github.rowena151.endoverhaul.config.SkyConfig.biomeBottom() + 20, at.getY() + 12}) {
                var wyrm = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get().create(end);
                wyrm.moveTo(at.getX() + 0.5, wy, at.getZ() + 0.5);
                end.addFreshEntity(wyrm);
                io.github.rowena151.endoverhaul.domain.Destabilisation.tick(end, now);
                boolean aloft = io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(end, wyrm.position());
                require(wyrm.hasEffect(effect) != aloft, "a Wyrm at y " + wy + " over the slain domain: destabilised " + wyrm.hasEffect(effect));
                wyrm.discard();
            }
            if (wastes) require(!spared.hasEffect(effect), "a shulker in the Wastes is destabilised with no domain dead");
            end.setBlock(at.west(), io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get().defaultBlockState(), 3);
            io.github.rowena151.endoverhaul.domain.Destabilisation.tick(end, now);
            require(!doomed.hasEffect(effect), "a Heart beside it did not restore it");
            end.setBlock(at.west(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            var entry = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).peek(spawn.cell());
            long due = entry.stateSince() + io.github.rowena151.endoverhaul.domain.Destabilisation.fates().get("minecraft:shulker").grace() + 1;
            io.github.rowena151.endoverhaul.domain.Destabilisation.tick(end, due);
            require(doomed.isRemoved(), "the shulker outlived its grace");
            var bodies = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, doomed.getBoundingBox().inflate(2));
            require(!bodies.isEmpty(), "the shed shulker left no Shellless Shulker");
            bodies.forEach(net.minecraft.world.entity.Entity::discard);
            if (wastes) {
                // Out in the Wastes a shulker may shed now and then (a small chance per check), but never by a domain's fate.
                require(!spared.hasEffect(effect), "the Wastes' shulker was destabilised");
                require(spared.isAlive() || !end.getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class,
                        spared.getBoundingBox().inflate(2)).isEmpty(), "the Wastes' shulker vanished without shedding");
                spared.discard();
                end.getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, spared.getBoundingBox().inflate(2))
                        .forEach(net.minecraft.world.entity.Entity::discard);
            }
        }));

        add.accept(new Check("the First colonise a slain domain only after colonyDays, one more per day, and keep to the cap", () -> {
            var entry = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server).peek(spawn.cell());
            require(entry != null && entry.state() != io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, "the spawn domain is not dead");
            BlockPos near = io.github.rowena151.endoverhaul.dragon.EyrieRewards.perch(end, spawn.cell());
            long ready = entry.stateSince() + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.colonyDays() * 24000L;
            require(io.github.rowena151.endoverhaul.first.Colonies.tryArrive(end, near, ready - 1, false) == null, "a colonist came before colonyDays");
            int r = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.colonyRadius();
            var box = new net.minecraft.world.phys.AABB(near).inflate(r, 64, r);
            var already = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.TheFirst.class, box);
            already.forEach(net.minecraft.world.entity.Entity::discard); // none should be here; start clean either way
            // Load the ground around the perch, as a player standing there would.
            for (int cx = -5; cx <= 5; cx++)
                for (int cz = -5; cz <= 5; cz++) end.getChunk((near.getX() >> 4) + cx, (near.getZ() >> 4) + cz);
            io.github.rowena151.endoverhaul.entity.TheFirst came = null;
            for (int i = 0; i < 40 && came == null; i++) came = io.github.rowena151.endoverhaul.first.Colonies.tryArrive(end, near, ready, false);
            require(came != null, "no colonist arrived around " + near + " (" + colonySpots(end, near, r) + ")");
            require(came.getPersistentData().getBoolean(io.github.rowena151.endoverhaul.first.Colonies.COLONIST), "the colonist is not marked");
            require(io.github.rowena151.endoverhaul.domain.Destabilisation.deadDomain(end, came.getX(), came.getZ()) != null, "the colonist arrived outside the dead domain at " + came.position());
            for (int i = 0; i < 40; i++)
                require(io.github.rowena151.endoverhaul.first.Colonies.tryArrive(end, near, ready, false) == null, "a second colonist came on the first day");
            io.github.rowena151.endoverhaul.entity.TheFirst second = null;
            for (int i = 0; i < 40 && second == null; i++) second = io.github.rowena151.endoverhaul.first.Colonies.tryArrive(end, near, ready + 24000L, false);
            require(second != null, "no second colonist on the second day");
            EndOverhaul.LOGGER.info("SMOKE colonists at {} and {}", came.blockPosition(), second.blockPosition());
            require(io.github.rowena151.endoverhaul.first.Colonies.arrivals(end).count(((long) spawn.cell().i() << 32) | (spawn.cell().j() & 0xFFFFFFFFL), entry.stateSince()) == 2,
                    "the domain's colonist count is not 2");
            came.discard();
            second.discard();
        }));
        add.accept(new Check("a Heart on the pedestal and crystals on the pillars resummon the dragon; untravelled links re-chain", () -> {
            BlockPos floor = io.github.rowena151.endoverhaul.dragon.EyrieRewards.perch(end, spawn.cell());
            BlockPos pedestal = io.github.rowena151.endoverhaul.dragon.EyrieRewards.pedestal(end, floor);
            require(pedestal.equals(floor.above(2)), "the pedestal " + pedestal + " is not on a one-block socket over " + floor);
            // The fight's own crystals may still stand after a kill; they never pay for a resummon.
            var fates = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server);
            // One link travelled both ways stays lit for good.
            var links = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server);
            Satellite kept = spawn.satellites().get(0);
            var keptId = io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(ow.getSeed(), kept);
            io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> {
                n.noteTravel(keptId, 0);
                n.noteTravel(keptId, 1);
                return null;
            });
            var shulker = net.minecraft.world.entity.EntityType.SHULKER.create(end);
            // Beyond the Heart's shelter, so only the resummon can save it.
            int sx = floor.getX() + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.heartRadius() + 16, sz = floor.getZ();
            end.getChunk(sx >> 4, sz >> 4);
            shulker.moveTo(sx + 0.5, top(end, sx, sz) + 1, sz + 0.5);
            end.addFreshEntity(shulker);
            io.github.rowena151.endoverhaul.domain.Destabilisation.tick(end, end.getGameTime());
            require(shulker.hasEffect(io.github.rowena151.endoverhaul.registry.ModPotions.DESTABILISED), "no destabilised shulker to recover");
            require(!io.github.rowena151.endoverhaul.dragon.ClusterFights.tryResummon(end, spawn), "resummoned with nothing on the perch");
            // One of the First had settled the dead domain (docs/07).
            var settler = io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get().create(end);
            settler.moveTo(sx + 2.5, top(end, sx + 2, sz) + 1, sz + 0.5);
            require(end.addFreshEntity(settler), "could not set down a First");
            // A Hollow drifts through a dead domain, not a living one (docs/13).
            BlockPos drift = null;
            for (int k = 0; k < 24 && drift == null; k++) { // a well or a ward may keep them from some spots
                int far = 140 + 40 * (k / 8), hx = floor.getX() + (int) (Math.cos(k * Math.PI / 4) * far), hz = floor.getZ() + (int) (Math.sin(k * Math.PI / 4) * far);
                end.getChunk(hx >> 4, hz >> 4);
                BlockPos q = new BlockPos(hx, top(end, hx, hz) + 24, hz);
                var hollow = io.github.rowena151.endoverhaul.hollow.HollowSpawner.trySpawnAt(end, q, false);
                if (hollow == null) continue;
                drift = q;
                hollow.discard();
            }
            require(drift != null, "no Hollow could appear anywhere over the dead domain");
            // and for some days after the death it is far likelier to
            require(io.github.rowena151.endoverhaul.domain.Domains.latelySlainAt(end, drift.getX(), drift.getZ()) != null
                    && io.github.rowena151.endoverhaul.hollow.HollowSpawner.chance(end, drift.getX(), drift.getZ()) == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.hollowAfterKillChance(),
                    "a kill does not show its cost at " + drift);
            // in the deep below it as well, where no sky is open
            BlockPos deep = null;
            for (int k = 0; k < 72 && deep == null; k++) {
                int hx = floor.getX() + (int) (Math.cos(k * Math.PI / 4) * (60 + 40 * (k / 8 % 3))), hz = floor.getZ() + (int) (Math.sin(k * Math.PI / 4) * (60 + 40 * (k / 8 % 3)));
                end.getChunk(hx >> 4, hz >> 4);
                BlockPos q = new BlockPos(hx, new int[] {-20, -8, -40}[k / 24], hz);
                if (top(end, hx, hz) <= q.getY()) continue; // open sky: the rule above would do
                var hollow = io.github.rowena151.endoverhaul.hollow.HollowSpawner.trySpawnAt(end, q, false);
                if (hollow == null) continue;
                deep = q;
                hollow.discard();
            }
            require(deep != null, "no Hollow could drift past in the deep below the dead domain");
            var dead = fates.peek(io.github.rowena151.endoverhaul.domain.Domains.at(end, drift.getX(), drift.getZ()));
            long today = end.getGameTime();
            var time = (net.minecraft.world.level.storage.ServerLevelData) server.getWorldData().overworldData();
            time.setGameTime(dead.stateSince() + (long) (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.hollowAfterKillDays() * 24000) + 1);
            boolean still = io.github.rowena151.endoverhaul.domain.Domains.latelySlainAt(end, drift.getX(), drift.getZ()) != null;
            var late = io.github.rowena151.endoverhaul.hollow.HollowSpawner.trySpawnAt(end, deep, false);
            if (late != null) late.discard();
            time.setGameTime(today);
            require(late == null, "a Hollow still drifts under a domain long dead, at " + deep);
            require(!still, "a kill shows its cost for ever");
            // The egg and the compass find a living dragon: not this slain cluster's.
            var sensed = io.github.rowena151.endoverhaul.dragon.DragonSense.nearestLiving(end, floor.getX(), floor.getY(), floor.getZ());
            require(sensed != null && Math.hypot(sensed.getX() - floor.getX(), sensed.getZ() - floor.getZ()) > 1000, "the egg senses the slain dragon at " + sensed);
            require(sensed.equals(io.github.rowena151.endoverhaul.dragon.DragonSense.nearestLiving(end, floor.getX(), floor.getY() + 50, floor.getZ())),
                    "the sensed target moves with the holder's height");
            var compass = new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRACONIC_COMPASS.get());
            io.github.rowena151.endoverhaul.dragon.DragonSense.point(compass, end, floor.getX(), floor.getY(), floor.getZ());
            require(compass.has(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER), "the compass found no dragon");
            require(!io.github.rowena151.endoverhaul.dragon.DragonSense.point(compass, end, floor.getX(), floor.getY() + 3, floor.getZ()),
                    "the compass was rewritten with no change of target");
            require(io.github.rowena151.endoverhaul.dragon.DragonSense.tell(end, floor.getX(), floor.getZ()).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents told
                    && !told.getKey().endsWith("none") && told.getArgs().length == 3, "the compass has nothing to tell of the dragon");
            io.github.rowena151.endoverhaul.dragon.DragonSense.point(compass, ow, 0, 64, 0);
            require(!compass.has(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER), "the compass points in the Overworld");
            end.setBlock(pedestal, io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get().defaultBlockState(), 3);
            require(io.github.rowena151.endoverhaul.dragon.EyrieRewards.floor(end, perch[0], perch[1]).equals(floor), "the Heart on the pedestal fooled the floor lookup");
            // The public preset: only the dragon's killer may lift its Heart off the pedestal.
            {
                var data = io.github.rowena151.endoverhaul.dragon.DragonData.get(server);
                var killedBy = data.killer(spawn.cell());
                java.util.UUID slayer = java.util.UUID.randomUUID();
                var stranger = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "smoke_other"));
                var killer = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(slayer, "smoke_slayer"));
                stranger.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                killer.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                var presetWas = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.serverPreset();
                try {
                    data.setKiller(spawn.cell(), slayer);
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.presetForTests(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.Preset.PUBLIC);
                    require(io.github.rowena151.endoverhaul.preset.PresetGuards.pedestal(end, pedestal), "the perch pedestal at " + pedestal + " is not recognised");
                    require(!io.github.rowena151.endoverhaul.preset.PresetGuards.mayLiftHeart(end, pedestal, stranger), "on a public server a stranger may take the Heart");
                    require(io.github.rowena151.endoverhaul.preset.PresetGuards.mayLiftHeart(end, pedestal, killer), "on a public server the killer may not take the Heart");
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.presetForTests(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.Preset.PRIVATE);
                    require(io.github.rowena151.endoverhaul.preset.PresetGuards.mayLiftHeart(end, pedestal, stranger), "on a private server a stranger may not take the Heart");
                } finally {
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.presetForTests(presetWas);
                    data.setKiller(spawn.cell(), killedBy);
                }
            }
            var pillars = io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(ow.getSeed(), spawn);
            int need = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.resummonCrystals();
            require(!io.github.rowena151.endoverhaul.dragon.ClusterFights.tryResummon(end, spawn), "the fight's own crystals paid for a resummon");
            java.util.function.BiFunction<Integer, Integer, net.minecraft.world.entity.boss.enderdragon.EndCrystal> place = (pi, off) -> {
                // As a player sets one with the item: base hidden.
                var p = pillars.get(pi);
                BlockPos top = new BlockPos(perch[0] + p.dx(), floor.getY() + p.height(), perch[1] + p.dz());
                require(end.getBlockState(top).is(net.minecraft.world.level.block.Blocks.BEDROCK), "no pillar top at " + top);
                var c = net.minecraft.world.entity.EntityType.END_CRYSTAL.create(end);
                c.setShowBottom(false);
                c.moveTo(top.getX() + 0.5 + off, top.getY() + 1, top.getZ() + 0.5 + off);
                end.addFreshEntity(c);
                return c;
            };
            var crowded = new java.util.ArrayList<net.minecraft.world.entity.boss.enderdragon.EndCrystal>();
            for (int i = 0; i < need; i++) crowded.add(place.apply(0, i % 2 == 0 ? 1 : -1));
            require(!io.github.rowena151.endoverhaul.dragon.ClusterFights.tryResummon(end, spawn), need + " crystals crowded on one pillar paid for a resummon");
            for (var c : crowded) c.discard();
            for (int i = 0; i < need; i++) {
                place.apply(i, 0);
                if (i == need - 2) require(!io.github.rowena151.endoverhaul.dragon.ClusterFights.tryResummon(end, spawn), "resummoned with too few crystals");
            }
            // The server has not ticked yet: let the pillars' entity sections finish loading, as they would in play.
            var em = ((io.github.rowena151.endoverhaul.mixin.ServerLevelEntitiesAccessor) end).endoverhaul$entityManager();
            long deadline = System.currentTimeMillis() + 10000;
            server.managedBlock(() -> {
                em.tick();
                return System.currentTimeMillis() > deadline || pillars.stream().allMatch(p -> end.areEntitiesLoaded(
                        net.minecraft.world.level.ChunkPos.asLong((perch[0] + p.dx()) >> 4, (perch[1] + p.dz()) >> 4)));
            });
            for (var p : pillars) { int px = perch[0] + p.dx(), pz = perch[1] + p.dz(); require(end.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(px >> 4, pz >> 4)), "pillar chunk entities not loaded at " + px + " " + pz); }
            // Break a post near the perch while the domain is slain: nothing replants it until the dragon returns.
            BlockPos broken = end.getPoiManager().getInSquare(h -> h.is(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST_POI), pedestal, 72,
                    net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(net.minecraft.world.entity.ai.village.poi.PoiRecord::getPos)
                    .filter(q -> io.github.rowena151.endoverhaul.worldgen.ChainPostFeature.holdsPost(end.getSeed(), l, q.getX() >> 4, q.getZ() >> 4)).findFirst().orElse(null);
            if (broken != null) {
                end.getChunkAt(broken);
                io.github.rowena151.endoverhaul.block.PendingBlockEntities.settle(end, broken); // as a ticking chunk a player breaks it in would be
                end.setBlock(broken, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                server.managedBlock(() -> server.getPendingTasksCount() == 0);
                require(io.github.rowena151.endoverhaul.domain.PostReplant.lostPost(end, spawn, broken.getX() >> 4, broken.getZ() >> 4), "the broken post's chunk does not count as lost: " + broken + ", loaded " + end.hasChunk(broken.getX() >> 4, broken.getZ() >> 4) + ", posts left there " + end.getPoiManager().getInChunk(h -> h.is(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST_POI), new net.minecraft.world.level.ChunkPos(broken), net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(q -> q.getPos() + " " + end.getBlockState(q.getPos())).toList());
                require(io.github.rowena151.endoverhaul.domain.PostReplant.tick(end, broken) == null, "a post was replanted in a slain domain");
            } else EndOverhaul.LOGGER.warn("SMOKE no Chain Post within 72 blocks of the perch; the replant-on-resummon case is skipped on this seed");
            require(io.github.rowena151.endoverhaul.dragon.ClusterFights.tryResummon(end, spawn), "no resummon with the Heart and " + need + " crystals");
            require(portalCells(end, io.github.rowena151.endoverhaul.dragon.EyrieRewards.floor(end, perch[0], perch[1])) == 0, "the exit portal stayed open for the new dragon");
            server.managedBlock(() -> server.getPendingTasksCount() == 0);
            require(broken == null || !io.github.rowena151.endoverhaul.domain.PostReplant.lostPost(end, spawn, broken.getX() >> 4, broken.getZ() >> 4),
                    "the post broken at " + broken + " was not replanted by the resummon");
            io.github.rowena151.endoverhaul.dragon.ClusterFights.flushSnaps(end);
            require(fates.touch(spawn.cell(), end.getGameTime()).state() == io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, "domain not active again");
            var d = io.github.rowena151.endoverhaul.dragon.ClusterFights.find(end, spawn.cell());
            require(d != null, "no dragon rose");
            var closedOver = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.aberrant.Aberrant.class, settler.getBoundingBox().inflate(3));
            require(settler.isRemoved() && !closedOver.isEmpty(), "the First who settled the dead domain is no Aberrant after the dragon came back");
            closedOver.forEach(net.minecraft.world.entity.Entity::discard);
            require(io.github.rowena151.endoverhaul.hollow.HollowSpawner.trySpawnAt(end, drift, false) == null, "a Hollow appeared in a living domain");
            require(io.github.rowena151.endoverhaul.domain.Domains.latelySlainAt(end, drift.getX(), drift.getZ()) == null, "a domain whose dragon lives counts as lately slain");
            require(d.getFightOrigin().getY() == pedestal.getY(), "the dragon lands at y " + d.getFightOrigin().getY() + ", not on the socket at " + pedestal.getY());
            d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING);
            d.getPhaseManager().getCurrentPhase().doServerTick();
            var target = d.getPhaseManager().getCurrentPhase().getFlyTargetLocation();
            require(target != null && (int) Math.floor(target.y) == pedestal.getY(), "the landing aims at " + target + ", not the socket at y " + pedestal.getY());
            d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
            require(end.getBlockState(pedestal).is(io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get()), "the Heart left the pedestal");
            var found = io.github.rowena151.endoverhaul.dragon.DragonSense.nearestLiving(end, floor.getX(), floor.getY(), floor.getZ());
            require(found != null && found.getX() == d.getBlockX() && found.getZ() == d.getBlockZ(), "the egg senses " + found + ", not the risen dragon at " + d.blockPosition());
            var holder = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(end);
            holder.moveTo(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 2.5);
            holder.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DRAGON_EGG));
            io.github.rowena151.endoverhaul.dragon.DragonSense.tickEgg(holder);
            long near = io.github.rowena151.endoverhaul.dragon.DragonSense.nextPulse(holder) - end.getGameTime();
            require(near == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pulseFastest(), "the egg pulses every " + near + " ticks beside a dragon");
            holder.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            // Pillars scatter out to pillarRingMax (190 by default), past any fixed box round the floor: count at each top.
            int fresh = 0, index = 0;
            for (var p : pillars) {
                BlockPos top = new BlockPos(perch[0] + p.dx(), floor.getY() + p.height(), perch[1] + p.dz());
                var here = end.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class, new net.minecraft.world.phys.AABB(top.above()).inflate(2.5, 1.0, 2.5));
                for (var c : here) if (!c.showsBottom()) fresh++;
                require(here.size() == 1, "pillar #" + index + " (top " + top + ") holds " + here.size() + " crystals after the resummon, not 1");
                index++;
            }
            require(fresh == 0, fresh + " player crystals left after paying for the resummon");
            int rechained = 0;
            for (Satellite s : spawn.satellites()) {
                var id = io.github.rowena151.endoverhaul.rift.RiftLattice.pairId(ow.getSeed(), s);
                // Lit for good: travelled both ways (the kept one), lit with a Trial Key earlier in this run, or taken up.
                boolean want = links.pair(id).map(p -> !p.permanent() && !p.keyed() && !p.taken()).orElse(true);
                if (id.equals(keptId)) require(!want, "the link travelled both ways is not permanent");
                if (want) rechained++;
                require(links.pair(id).map(p -> p.chained() == want).orElse(false), "link of satellite " + s + (want ? " not re-chained" : " re-chained though travelled both ways"));
                int[] xz = io.github.rowena151.endoverhaul.rift.RiftLattice.eyrieHalf(spawn, s, e);
                BlockPos half = riftHalf(end, xz[0], xz[1], id);
                // as at the kill: a half loaded after the resummon takes its chains on the next tick's queued task
                if (half != null) io.github.rowena151.endoverhaul.dragon.ClusterFights.syncLoadedGates(end, end.getChunkAt(half));
                require(half != null && end.getBlockState(half).getValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.CHAINED) == want,
                        "Eyrie half of satellite " + s + " shows the wrong chains");
                if (want) require(end.getBlockState(half.above()).is(net.minecraft.world.level.block.Blocks.CHAIN), "no chains hung again over " + half);
            }
            require(rechained > 0, "no link re-chained at all");
            // The resummoned domain's posts hold again: loaded chunks that should hold a post have one (bar bare void).
            int owed = 0, held = 0;
            for (int cx = (pedestal.getX() - 256) >> 4; cx <= (pedestal.getX() + 256) >> 4; cx++)
                for (int cz = (pedestal.getZ() - 256) >> 4; cz <= (pedestal.getZ() + 256) >> 4; cz++) {
                    if (!end.hasChunk(cx, cz) || !io.github.rowena151.endoverhaul.worldgen.ChainPostFeature.holdsPost(end.getSeed(), l, cx, cz)
                            || !l.nearestCluster((cx * 16 + 8.0) / e, (cz * 16 + 8.0) / e).cell().equals(spawn.cell())) continue;
                    if (io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, cx * 16 + 8, cz * 16 + 8) <= end.getMinBuildHeight() + 1) continue;
                    owed++;
                    if (end.getPoiManager().getInChunk(h -> h.is(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST_POI),
                            new net.minecraft.world.level.ChunkPos(cx, cz), net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).findAny().isPresent()) held++;
                }
            // Chunks the arena or chorus cover may have no bare ground; every chunk that has some holds its post again.
            require(io.github.rowena151.endoverhaul.domain.PostReplant.burst(end, spawn, pedestal) == 0, "the resummon left plantable posts unplanted");
            require(owed > 0 && held * 2 >= owed, "only " + held + " of " + owed + " post chunks near the perch hold a post after the resummon");
            EndOverhaul.LOGGER.info("SMOKE {} of {} post chunks near the perch hold a post after the resummon", held, owed);
            // The dragon replants in person: flying over a chunk that lost its post, it drives a new one in, and the
            // domain's timer then leaves the domain to it.
            if (broken != null) {
                var poi = end.getPoiManager();
                var chunk = new net.minecraft.world.level.ChunkPos(broken);
                poi.getInChunk(q -> q.is(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST_POI), chunk,
                        net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(net.minecraft.world.entity.ai.village.poi.PoiRecord::getPos)
                        .toList().forEach(q -> {
                            end.getChunkAt(q);
                            io.github.rowena151.endoverhaul.block.PendingBlockEntities.settle(end, q);
                            end.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        });
                server.managedBlock(() -> server.getPendingTasksCount() == 0);
                require(io.github.rowena151.endoverhaul.domain.PostReplant.lostPost(end, spawn, chunk.x, chunk.z), "the post at " + broken + " did not break again");
                var home = d.position();
                d.moveTo(broken.getX() + 0.5, broken.getY() + 30, broken.getZ() + 0.5);
                BlockPos replanted = d.replantBelow(end);
                require(replanted != null && !io.github.rowena151.endoverhaul.domain.PostReplant.lostPost(end, spawn, chunk.x, chunk.z),
                        "the dragon flying over " + broken + " did not replant its post");
                require(d.replantedWithin(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonReplantInterval()), "the replant was not recorded");
                // The timer stands aside only while the dragon keeps at it: with a second post lost in its reach, it
                // skips while the dragon's replant is recent and replants once that replant has aged past its interval.
                int reachChunks = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.postReplantChunks();
                BlockPos second = poi.getInSquare(q -> q.is(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST_POI), broken, reachChunks * 16 - 16,
                        net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).map(net.minecraft.world.entity.ai.village.poi.PoiRecord::getPos)
                        .filter(q -> !new net.minecraft.world.level.ChunkPos(q).equals(chunk))
                        .filter(q -> io.github.rowena151.endoverhaul.worldgen.ChainPostFeature.holdsPost(end.getSeed(), l, q.getX() >> 4, q.getZ() >> 4))
                        .findFirst().orElse(null);
                require(second != null, "no second Chain Post within " + reachChunks + " chunks of " + broken + " to break");
                end.getChunkAt(second); // loaded first: a chunk only known by its POI
                io.github.rowena151.endoverhaul.block.PendingBlockEntities.settle(end, second); // as a ticking chunk a player breaks it in would be
                end.setBlock(second, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                server.managedBlock(() -> server.getPendingTasksCount() == 0);
                require(io.github.rowena151.endoverhaul.domain.PostReplant.lostPost(end, spawn, second.getX() >> 4, second.getZ() >> 4),
                        "the second post at " + second + " did not count as lost");
                require(io.github.rowena151.endoverhaul.domain.PostReplant.tick(end, broken) == null, "the timer replanted beside a dragon that just did");
                d.ageReplant(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.postReplantInterval());
                require(io.github.rowena151.endoverhaul.domain.PostReplant.tick(end, broken) != null,
                        "the timer did not replant once the dragon's replant was " + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.postReplantInterval() + " ticks old");
                // Its patrol loop stays inside its own living domain, above the ground.
                // the smallest loop, planned from the perch over land loaded all round it (the smoke run's own loaded
                // land is in pieces out there, and a patrol never crosses a gap)
                d.moveTo(home.x, home.y, home.z);
                BlockPos fo = d.getFightOrigin();
                int rmin = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonPatrolRadiusMin();
                for (int cx = (fo.getX() - rmin - 16) >> 4; cx <= (fo.getX() + rmin + 16) >> 4; cx++)
                    for (int cz = (fo.getZ() - rmin - 16) >> 4; cz <= (fo.getZ() + rmin + 16) >> 4; cz++) {
                        double cd = Math.hypot((cx << 4) + 8 - fo.getX(), (cz << 4) + 8 - fo.getZ());
                        if (cd >= 40 && cd <= rmin + 16) end.getChunk(cx, cz);
                    }
                var plan = d.planPatrol(end, q -> end.hasChunk(q.getX() >> 4, q.getZ() >> 4),
                        io.github.rowena151.endoverhaul.config.EndOverhaulConfig.dragonPatrolRadiusMin());
                require(!plan.isEmpty(), "no patrol waypoint in the loaded land around the perch");
                var last = plan.get(plan.size() - 1);
                require(Math.hypot(last.x - d.getFightOrigin().getX(), last.z - d.getFightOrigin().getZ()) < 66, "the patrol does not end on its outer ring: " + last);
                for (var wp : plan) {
                    var at = io.github.rowena151.endoverhaul.domain.Domains.activeAt(end, wp.x, wp.z);
                    require(at != null && at.cell().equals(spawn.cell()), "patrol waypoint " + wp + " outside its domain");
                    require(wp.y > io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(wp.x), (int) Math.floor(wp.z)),
                            "patrol waypoint " + wp + " under the ground");
                }
                EndOverhaul.LOGGER.info("SMOKE the dragon replanted a post at {}; its patrol plan has {} waypoints in loaded land", replanted, plan.size());
                d.moveTo(home.x, home.y, home.z);
            }
            io.github.rowena151.endoverhaul.domain.Destabilisation.tick(end, end.getGameTime());
            require(!shulker.hasEffect(io.github.rowena151.endoverhaul.registry.ModPotions.DESTABILISED), "the shulker did not recover");
            require(!io.github.rowena151.endoverhaul.dragon.ClusterFights.tryResummon(end, spawn), "resummoned an active domain");
            shulker.discard();
        }));
        add.accept(new Check("End structures hold no Overworld furniture or wood (chests, barrels, lecterns, bookshelves, carpets, planks, logs)", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            BlockPos centre = new BlockPos(spawn.centerX() * e, 64, spawn.centerZ() * e);
            List<String> bad = new ArrayList<>();
            int scanned = 0;
            for (String id : END_STRUCTURES) {
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, net.minecraft.resources.ResourceLocation.parse(id));
                var holder = structures.getHolder(key);
                if (holder.isEmpty()) continue;
                var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(holder.get()), centre, 64, false);
                if (found == null) continue;
                var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), holder.get().value(),
                        end.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS));
                if (start == null || !start.isValid()) continue;
                var box = start.getBoundingBox();
                for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                    for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz);
                scanned++;
                String first = null;
                int n = 0;
                for (var piece : start.getPieces())
                    for (BlockPos q : BlockPos.betweenClosed(piece.getBoundingBox().minX(), piece.getBoundingBox().minY(), piece.getBoundingBox().minZ(),
                            piece.getBoundingBox().maxX(), piece.getBoundingBox().maxY(), piece.getBoundingBox().maxZ())) {
                        var st = end.getBlockState(q);
                        if (!st.is(OVERWORLD_FURNITURE) || EndOverhaul.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace())) continue;
                        n++;
                        if (first == null) first = st.getBlock().getDescriptionId() + " at " + q.toShortString();
                    }
                if (n > 0) bad.add(id + ": " + n + " blocks, e.g. " + first);
                EndOverhaul.LOGGER.info("SMOKE furniture: {} at {} scanned, {} Overworld furniture blocks", id, found.getFirst().toShortString(), n);
            }
            require(scanned >= 3, "only " + scanned + " End structures found near " + centre + " to look over");
            require(bad.isEmpty(), "Overworld furniture in End structures: " + bad);
        }));
        add.accept(new Check("A standing Domain City decays where it stands once its domain has been dead for decayDays, once per chunk", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var city = structures.getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
            var reg = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server);
            Cluster c = l.cluster(spawn.cell().i() + 2, spawn.cell().j() + 2);
            BlockPos centre = new BlockPos(c.centerX() * e, 64, c.centerZ() * e);
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(city), centre, 64, false);
            require(found != null, "no End City near the domain at " + centre);
            // that one, and one of its domain with a hall for its Custodian
            var cities = new java.util.LinkedHashSet<net.minecraft.world.level.ChunkPos>(java.util.List.of(new net.minecraft.world.level.ChunkPos(found.getFirst())));
            for (var s : CityLoadSmoke.laidOut(end, l, c, 144))
                if (cities.size() < 2 && s.getPieces().size() < 80 && s.getPieces().stream().anyMatch(io.github.rowena151.endoverhaul.city.CityRoomPiece.class::isInstance)
                        && ((io.github.rowena151.endoverhaul.city.CityPiece) s.getPieces().get(0)).endoverhaul$cityState() == io.github.rowena151.endoverhaul.city.CityState.DOMAIN) cities.add(s.getChunkPos());
            // all laid out while the domain lives: the first one's end is no time for the second one's beginning
            for (var here : cities) end.getChunk(here.x, here.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
            for (var here : cities) {
            BlockPos at = here.getMiddleBlockPosition(0);
            var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), city.value(),
                    end.getChunk(here.x, here.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS));
            require(start != null && start.isValid(), "no city start at " + at);
            var box = start.getBoundingBox();
            java.util.List<net.minecraft.world.level.chunk.LevelChunk> chunks = new java.util.ArrayList<>();
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) chunks.add(end.getChunk(cx, cz));
            require(start.getPieces().get(0) instanceof io.github.rowena151.endoverhaul.city.CityPiece p0
                    && p0.endoverhaul$cityState() == io.github.rowena151.endoverhaul.city.CityState.DOMAIN, "the city near " + centre + " wasn't laid out as a Domain City");
            long now = end.getGameTime();
            int alive = 0;
            for (var ch : chunks) alive += Math.max(0, io.github.rowena151.endoverhaul.city.CityRuntimeDecay.decayChunk(end, ch, now));
            require(alive == 0, "a living domain's city decayed " + alive + " blocks");
            require(chunks.stream().noneMatch(ch -> ch.hasData(io.github.rowena151.endoverhaul.registry.ModCities.CITY_DECAYED.get())), "a living city's chunk was marked done");
            reg.setState(c.cell(), io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    now - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L);
            try {
                int changed = 0, again = 0, crumbled = 0;
                // The ship's cocoon keeps its wall: count them before and after.
                java.util.function.IntSupplier cocoons = () -> {
                    int n = 0;
                    for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                        if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModUnder.MOTH_COCOON.get())) n++;
                    return n;
                };
                int wings = cocoons.getAsInt();
                java.util.List<BlockPos> bales = new java.util.ArrayList<>();
                for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                    if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_MAT.get()) && !end.getBlockState(q.below()).isAir()) bales.add(q.immutable());
                java.util.List<BlockPos> aloft = new java.util.ArrayList<>(); // what stood on its roofs and bridges
                for (var piece : start.getPieces())
                    if (piece instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t)
                        for (BlockPos q : io.github.rowena151.endoverhaul.city.CityTerraces.cells(end.getSeed(), t, ((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) t).endoverhaul$templateName(), start.getPieces()))
                            if (!end.getBlockState(q).isAir()) aloft.add(q);
                for (var ch : chunks) changed += Math.max(0, io.github.rowena151.endoverhaul.city.CityRuntimeDecay.decayChunk(end, ch, now));
                altarOnTop(end, start.getPieces(), at); // its tower outlives the city's decay, steps and all
                java.util.List<String> cut = new java.util.ArrayList<>();
                EndOverhaul.LOGGER.info("SMOKE runtime decay: {} beams were laid out, {} still run; {}", io.github.rowena151.endoverhaul.city.CityBeamPiece.crystals(start.getPieces()).size(),
                        io.github.rowena151.endoverhaul.city.CityBeamPiece.crystals(start.getPieces()).stream().filter(q -> !end.getBlockState(q).isAir()).count(),
                        CityLoadSmoke.climb(end, start.getPieces(), io.github.rowena151.endoverhaul.city.CityTops.find(start.getPieces()).altar(), cut));
                require(cut.isEmpty(), "after the decay: " + cut);
                for (var piece : start.getPieces()) {
                    if (!(piece instanceof io.github.rowena151.endoverhaul.city.CityRoomPiece)) continue;
                    var b = piece.getBoundingBox();
                    var held = io.github.rowena151.endoverhaul.city.CityRuntimeDecay.held(end, b); // what a Shulker or a frame sits on stays, whatever falls round it
                    for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                        if (!end.getBlockState(q).isAir() && !held.contains(q)) require(java.util.Arrays.stream(net.minecraft.core.Direction.values()).anyMatch(d -> !end.getBlockState(q.relative(d)).isAir()), end.getBlockState(q) + " at " + q.toShortString() + " hangs in the air after its city decayed");
                }
                for (var ch : chunks) again += Math.max(0, io.github.rowena151.endoverhaul.city.CityRuntimeDecay.decayChunk(end, ch, now));
                require(cocoons.getAsInt() == wings, "a ship's cocoon fell as its city decayed");
                for (BlockPos q : bales) require(end.getBlockState(q).isAir() || !end.getBlockState(q.below()).isAir(), "a bale at " + q + " hangs in the air after its city decayed");
                for (BlockPos q : aloft) require(end.getBlockState(q).isAir() || !end.getBlockState(q.below()).isAir(), end.getBlockState(q) + " at " + q + " hangs over a roof after its city decayed");
                EndOverhaul.LOGGER.info("SMOKE runtime decay: {} blocks on roofs and bridges, {} still there, none left hanging", aloft.size(), aloft.stream().filter(q -> !end.getBlockState(q).isAir()).count());
                EndOverhaul.LOGGER.info("SMOKE runtime decay: {} bales in the city, none left hanging", bales.size());
                for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                    if (io.github.rowena151.endoverhaul.registry.ModCities.isCrumbled(end.getBlockState(q))) crumbled++;
                EndOverhaul.LOGGER.info("SMOKE runtime decay of the city at {}: {} blocks changed, {} crumbled", at, changed, crumbled);
                require(changed > 50 && crumbled > 20, "the dead domain's city barely decayed: " + changed + " changed, " + crumbled + " crumbled");
                require(again == 0, "a decayed chunk decayed again (" + again + " blocks)");
                for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                    require(!end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.GUARDED_VAULT.get())
                            && !end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.TOP_VAULT.get()), "a Guarded Vault at " + q + " outlived its city's decay");
            } finally {
                reg.setState(c.cell(), io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, now);
            }
            }
        }));
        add.accept(new Check("End Cities are common in domains, more than outside, and clear of the other structures", () -> CityCensus.run(end, l, spawn)));
        add.accept(new Check("An End Ship's Elytra hangs in an open Moth Cocoon on a wall that holds, with no item frame, in a Domain City and in a decaying one", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var city = structures.getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
            int whole = 0, worn = 0, ships = 0;
            // Starts are cheap: look round the domains for cities with a ship, and build only the ships' own chunks.
            java.util.Set<BlockPos> seen = new java.util.HashSet<>();
            for (int n = 0; n < 60 && (whole == 0 || worn == 0); n++) {
                Cluster c = l.cluster(spawn.cell().i() + 3 + n % 4, spawn.cell().j() - 3 - n / 16);
                double t = n / 4 % 4 * Math.PI / 2, far = c.domainRadius() * e * (n % 8 < 4 ? 1.0 : 1.6);
                BlockPos from = new BlockPos((int) (c.centerX() * e + Math.cos(t) * far), 64, (int) (c.centerZ() * e + Math.sin(t) * far));
                var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(city), from, 32, false);
                if (found == null || !seen.add(found.getFirst())) continue;
                BlockPos at = found.getFirst();
                var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), city.value(),
                        end.getChunk(at.getX() >> 4, at.getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS));
                if (start == null) continue;
                for (var piece : start.getPieces()) {
                    if (!(piece instanceof io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor t0 && "ship".equals(t0.endoverhaul$templateName()))) continue;
                    boolean domain = ((io.github.rowena151.endoverhaul.city.CityPiece) piece).endoverhaul$cityState() == io.github.rowena151.endoverhaul.city.CityState.DOMAIN;
                    if (domain ? whole > 0 : worn > 0) continue;
                    ships++;
                    var box = piece.getBoundingBox();
                    for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz);
                    require(end.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, net.minecraft.world.phys.AABB.of(box)).isEmpty(), "an item frame on the ship at " + box.getCenter());
                    int here = 0;
                    for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                        var s = end.getBlockState(q);
                        if (!s.is(io.github.rowena151.endoverhaul.registry.ModUnder.MOTH_COCOON.get())) continue;
                        here++;
                        require(s.getValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.STAGE) == io.github.rowena151.endoverhaul.moth.MothCocoonBlock.OPEN, "a ship's cocoon is not open at " + q);
                        require(s.canSurvive(end, q), "a ship's cocoon at " + q + " has no wall");
                        require(s.getValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.WORN) != domain, "wrong wear on the wings at " + q + " (domain city: " + domain + ")");
                        EndOverhaul.LOGGER.info("SMOKE ship's wings at {} facing {} (domain city: {})", q.toShortString(), s.getValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.FACING), domain);
                    }
                    require(domain ? here == 1 : here <= 1, "the ship at " + box.getCenter() + " has " + here + " cocoons (domain city: " + domain + ")");
                    if (domain) whole += here;
                    else worn += here;
                }
            }
            EndOverhaul.LOGGER.info("SMOKE ships: {} cities, {} ships built, {} whole wings, {} worn", seen.size(), ships, whole, worn);
            require(whole > 0, "no Domain City ship among " + seen.size() + " cities");
        }));
        add.accept(new Check("End Cities made all at once have whole lifts and altars, and a way up to them on foot", () -> CityLoadSmoke.check(end, l)));
        add.accept(new Check("End Cities laid out side by side keep their own ships", () -> CityLoadSmoke.sideBySide(end, l)));
        add.accept(new Check("End Cities take their state from the domain registry when laid out: Domain in a living domain, Decaying in a long-dead one, kept after", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var city = structures.getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
            var reg = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server);
            // Clusters no other check touches: one never recorded (alive), one marked long dead before its cities exist.
            Cluster living = l.cluster(spawn.cell().i(), spawn.cell().j() + 1);
            Cluster dead = l.cluster(spawn.cell().i() - 1, spawn.cell().j());
            long now = end.getGameTime();
            reg.setState(dead.cell(), io.github.rowena151.endoverhaul.domain.DomainState.SLAIN,
                    now - (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityDecayDays() + 1) * 24000L);
            try {
                int domainShulkers = 0, cityVaults = 0, lootRooms = 0;
                for (Cluster c : java.util.List.of(living, dead)) {
                    boolean alive = c == living;
                    BlockPos centre = new BlockPos(c.centerX() * e, 64, c.centerZ() * e);
                    var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(city), centre, 64, false);
                    require(found != null, "no End City near the domain at " + centre);
                    BlockPos at = found.getFirst();
                    var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(at), city.value(),
                            end.getChunk(at.getX() >> 4, at.getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS));
                    require(start != null && start.isValid(), "no city start at " + at);
                    var box = start.getBoundingBox();
                    require(io.github.rowena151.endoverhaul.city.EndCities.allowedAt(end.getSeed(), at.getX(), at.getZ()),
                            "an End City started at " + at + ", inside its domain's inner ring or by a satellite");
                    var want = alive ? io.github.rowena151.endoverhaul.city.CityState.DOMAIN : io.github.rowena151.endoverhaul.city.CityState.DECAYING;
                    // Vanilla's loot chests (now vaults) sit only in fat tower tops and ships; a small city has neither.
                    var ctx = net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(end);
                    int fatTops = 0;
                    for (var piece : start.getPieces()) {
                        String t = piece.createTag(ctx).getString("Template");
                        if (t.contains("fat_tower_top") || t.equals("hall") || t.contains("ship")) lootRooms++;
                        if (t.contains("fat_tower_top") || t.equals("hall")) fatTops++; // the city's own hall, or the game's low top room
                    }
                    for (var piece : start.getPieces())
                        require(piece instanceof io.github.rowena151.endoverhaul.city.CityPiece cp && cp.endoverhaul$cityState() == want,
                                "a piece of the city at " + at + " was laid out " + (piece instanceof io.github.rowena151.endoverhaul.city.CityPiece cp2 ? cp2.endoverhaul$cityState() : "unstamped") + ", not " + want);
                    // The state is the city's for good: the domain changing before its chunks finish does not split it.
                    if (!alive) reg.setState(dead.cell(), io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, now);
                    // Freshly generated here, so the shulkers the city spawned are in the level as the chunks finish.
                    for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                        for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++)
                            require(end.getChunkSource().getChunkNow(cx, cz) == null, "the city's chunk " + cx + " " + cz + " was already generated");
                    for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                        for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz);
                    int purpur = 0, crumbled = 0, chests = 0, vaults = 0, tops = 0, cracked = 0, altars = 0, rubble = 0, pools = 0, cages = 0, roomAltars = 0, ladders = 0;
                    altarOnTop(end, start.getPieces(), at);
                    // One over the pieces: the altar stands on the tallest one's roof.
                    for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY() + 1, box.maxZ())) {
                        var st = end.getBlockState(q);
                        require(!st.is(net.minecraft.world.level.block.Blocks.LADDER), "an Overworld ladder is left in the city at " + q);
                        if (st.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LADDER.get())) ladders++;
                        require(!(alive && st.is(net.minecraft.world.level.block.Blocks.PURPUR_PILLAR)), "a Domain City at " + q + " kept a purpur pillar (they are amethyst)");
                        if (st.is(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.PURPUR_PILLAR)) purpur++;
                        else if (io.github.rowena151.endoverhaul.registry.ModCities.isCrumbled(st)) crumbled++;
                        else if (st.is(io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get())) {
                            rubble++;
                            require(end.getBlockState(q.below()).isFaceSturdy(end, q.below(), net.minecraft.core.Direction.UP), "Fragment Rubble at " + q + " lies on nothing");
                        } else if (st.is(io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get())) {
                            // a Weeping Grotto under the city drips by itself
                            if (end.getBiome(q).unwrapKey().map(b -> b.location().getPath()).orElse("").equals("weeping_grotto")) continue;
                            // the undercroft's forge under a living city keeps its quenching trough full: no decay
                            BlockPos w = q.immutable();
                            if (!alive || start.getPieces().stream().noneMatch(p -> p instanceof io.github.rowena151.endoverhaul.structure.CityUndercroftPiece && p.getBoundingBox().isInside(w))) pools++;
                            if (alive && pools == 1) EndOverhaul.LOGGER.info("SMOKE tears in the Domain City at {}", q);
                            require(st.getFluidState().isSource(), "a city tear pool at " + q + " is flowing: it spilled");
                        } else if (st.is(net.minecraft.world.level.block.Blocks.CHEST)) chests++;
                        else if (st.is(net.minecraft.world.level.block.Blocks.ENDER_CHEST)) require(false, "an ender chest survived in the city at " + q);
                        else if (st.is(net.minecraft.world.level.block.Blocks.BREWING_STAND)) require(false, "a brewing stand survived in the city at " + q + " (its Brewer's cage belongs there)");
                        else if (st.is(io.github.rowena151.endoverhaul.registry.ModBrewer.BREWER_CAGE.get())) {
                            cages++;
                            require(st.getValue(io.github.rowena151.endoverhaul.brewer.BrewerCageBlock.BROKEN) != alive, "the Brewer's cage at " + q + " should be " + (alive ? "whole" : "broken"));
                            var brewers = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.EndBrewer.class, new net.minecraft.world.phys.AABB(q).inflate(alive ? 0 : 1, 1, alive ? 0 : 1));
                            require(brewers.size() == 1 && brewers.get(0).feral() != alive, "the Brewer's cage at " + q + " holds " + brewers.size() + " Brewers (" + (alive ? "caged" : "feral") + " expected)");
                        }
                        else if (st.is(net.minecraft.world.level.block.Blocks.VAULT)) require(false, "a vanilla (shell-keyed) vault is left in the city at " + q);
                        else if (st.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.GUARDED_VAULT.get())) {
                            vaults++;
                            require(st.getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "the Guarded Vault at " + q + " generated open");
                            require(end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity,
                                    "the Guarded Vault at " + q + " has no block entity");
                            require(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guards(end, q.immutable()) != 0, "the Guarded Vault at " + q + " has no shulker guarding it (it would open at once)");
                        } else if (st.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.TOP_VAULT.get())) {
                            tops++;
                            require(alive, "a Decaying City kept a top vault at " + q);
                            require(st.getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "the top vault at " + q + " generated open");
                            require(end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.TopVaultBlockEntity, "the top vault at " + q + " has no block entity");
                            require(io.github.rowena151.endoverhaul.block.TopVaultBlockEntity.topGuards(end, q.immutable()) != 0, "the top vault at " + q + " has no guard (it would open at once)");
                            // Its Custodian (docs/19): placed with it, bound to it, standing on its floors, every plate on.
                            if (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.custodianEnabled()) {
                                var tv = (io.github.rowena151.endoverhaul.block.TopVaultBlockEntity) end.getBlockEntity(q);
                                var keepers = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.custodian.Custodian.class, new net.minecraft.world.phys.AABB(q).inflate(4));
                                require(keepers.size() == 1, "the top vault at " + q + " has " + keepers.size() + " Custodians by it, not one");
                                var keeper = keepers.get(0);
                                require(end.noCollision(keeper) && keeper.getBbHeight() > 3 && start.getPieces().stream().anyMatch(p -> p instanceof io.github.rowena151.endoverhaul.city.CityRoomPiece hall && q.equals(hall.heart())
                                        && hall.getBoundingBox().isInside(keeper.blockPosition())), "the top vault's Custodian at " + keeper.blockPosition() + " does not stand upright in its hall");
                                require(keeper.getUUID().equals(tv.custodian()), "the top vault at " + q + " is not bound to the Custodian by it");
                                require(q.equals(keeper.home()) && keeper.shed() == 0 && keeper.isPersistenceRequired(),
                                        "the top vault's Custodian at " + keeper.blockPosition() + " has the wrong home, or plates off, or may despawn");
                                require(tv.guardCount(end) == 1, "the top vault at " + q + " does not wait on its Custodian");
                                require(io.github.rowena151.endoverhaul.city.EndCities.domainKey(end.getSeed(), q.getX() + 0.5, q.getZ() + 0.5) != io.github.rowena151.endoverhaul.city.EndCities.NO_DOMAIN,
                                        "the top vault at " + q + " stands in no domain its Custodian could come loose with");
                                EndOverhaul.LOGGER.info("SMOKE custodian at {} keeps the top vault at {}", keeper.blockPosition(), q);
                            }
                        } else if (st.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get())) {
                            // a storeroom of the undercroft holds one under a living city too
                            BlockPos v = q.immutable();
                            if (start.getPieces().stream().noneMatch(p -> p instanceof io.github.rowena151.endoverhaul.structure.CityUndercroftPiece && p.getBoundingBox().isInside(v))) cracked++;
                        } else if (st.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get()) && st.getValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT)) {
                            // A room's spent altar (Overcharge's point of interest, T16): beside a vault, whole in a Domain City.
                            roomAltars++;
                            boolean byVault = false;
                            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL)
                                byVault |= end.getBlockState(q.relative(d)).getBlock() instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlock
                                        || end.getBlockState(q.relative(d)).hasProperty(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING);
                            require(byVault, "the room altar at " + q + " stands by no vault");
                            require(end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity ra && ra.whole() == alive,
                                    "the room altar at " + q + " should " + (alive ? "" : "not ") + "charge at full strength");
                        } else if (st.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get())) {
                            altars++;
                            require(end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity va
                                    && va.rune().isPresent() == alive && !st.getValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT),
                                    "the altar at " + q + " should " + (alive ? "name a rune" : "be worn") + " and be unspent");
                            require(end.getBlockState(q.below()).isSolid() || !alive, "the Domain City altar at " + q + " stands on nothing");
                        }
                    }
                    require(altars == (io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityAltars() ? 1 : 0), "the city at " + at + " has " + altars + " altars, not one");
                    EndOverhaul.LOGGER.info("SMOKE {} Chorus Ladders in the city at {}", ladders, at);
                    require(chests == 0, chests + " chests left in the city at " + at + " (no screens in the End)");
                    int wantTops = alive && io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityTopVault() ? fatTops : 0;
                    require(tops == wantTops, "the city at " + at + " has " + tops + " top vaults for " + fatTops + " fat tower tops (" + wantTops + " expected)");
                    require(alive ? cracked == 0 : vaults == 0, "the " + (alive ? "Domain" : "Decaying") + " City has the other state's vaults");
                    cityVaults += alive ? vaults : cracked;
                    var shulkerList = end.getEntitiesOfClass(net.minecraft.world.entity.monster.Shulker.class, net.minecraft.world.phys.AABB.of(box).inflate(2));
                    int shulkers = shulkerList.size();
                    int shellless = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, net.minecraft.world.phys.AABB.of(box).inflate(2)).size();
                    long crackedShells = shulkerList.stream().filter(io.github.rowena151.endoverhaul.shellless.CrackedShells::cracked).count();
                    require(alive ? crackedShells == 0 && shellless == 0 : crackedShells == shulkers,
                            "the " + (alive ? "Domain" : "Decaying") + " City's shulkers: " + crackedShells + " of " + shulkers + " cracked, " + shellless + " shellless");
                    EndOverhaul.LOGGER.info("SMOKE city near {} domain at {}: {} purpur, {} crumbled, {} shulkers, {} vaults, {} top vaults (of {} fat tower tops), {} cracked vaults, {} altars ({} room altars), {} rubble, {} tear pool blocks, {} Brewer cages", alive ? "living" : "dead", at, purpur, crumbled, shulkers, vaults, tops, fatTops, cracked, altars, roomAltars, rubble, pools, cages);
                    // Its people (city/CityFolk): one of the Stilled at most to a room, held while the dragon lives, free in the ruins.
                    var stilled = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.stilled.Stilled.class, net.minecraft.world.phys.AABB.of(box).inflate(2));
                    int rooms = 0;
                    for (var piece : start.getPieces()) if (piece.createTag(ctx).getString("Template").matches(".*(base|second|third)_floor.*")) rooms++;
                    // and those who belong in its own rooms
                    for (var piece : start.getPieces())
                        if (piece instanceof io.github.rowena151.endoverhaul.city.CityRoomPiece r) rooms += switch (r.room()) {
                            case WORKSHOP -> io.github.rowena151.endoverhaul.config.CityRoomsConfig.workshopStilled();
                            case LAMP -> 1;
                            default -> 0;
                        };
                    EndOverhaul.LOGGER.info("SMOKE {} Stilled in the {} rooms of the {} City at {}: {}", stilled.size(), rooms, alive ? "Domain" : "Decaying", at, stilled.stream().map(s -> s.blockPosition().toShortString()).toList());
                    // Shellwards, shut, each touching the vault it was left by.
                    var wards = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.Shellward.class, net.minecraft.world.phys.AABB.of(box).inflate(2));
                    EndOverhaul.LOGGER.info("SMOKE {} Shellwards in the {} City: {}", wards.size(), alive ? "Domain" : "Decaying", wards.stream().map(w -> w.blockPosition().toShortString()).toList());
                    for (var w : wards) {
                        int by = 0;
                        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (end.getBlockState(w.blockPosition().relative(d)).is(io.github.rowena151.endoverhaul.endfolk.ShulkerKin.MINDS)) by++;
                        require(by > 0, "the Shellward at " + w.blockPosition() + " guards no vault");
                        require(!w.isAwake() && w.isPersistenceRequired() && w.hasRestriction(), "the Shellward at " + w.blockPosition() + " is awake, has no post or may despawn");
                        require(end.noCollision(w), "the Shellward at " + w.blockPosition() + " stands in " + end.getBlockStates(w.getBoundingBox()).filter(b -> !b.isAir()).toList());
                    }
                    var wicks = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.wick.Wick.class, net.minecraft.world.phys.AABB.of(box).inflate(2));
                    EndOverhaul.LOGGER.info("SMOKE {} Wicks in the {} City: {}", wicks.size(), alive ? "Domain" : "Decaying", wicks.stream().map(w -> w.blockPosition().toShortString()).toList());
                    require(stilled.size() + wicks.size() <= rooms, stilled.size() + " Stilled and " + wicks.size() + " Wicks in " + rooms + " rooms");
                    for (var w : wicks) {
                        require(w.isOpen() != alive && w.isPersistenceRequired(), "the Wick at " + w.blockPosition() + " is " + (w.isOpen() ? "open" : "caged") + ", or may despawn");
                        require(!alive || w.domainKey() == c.cell().key(), "the Wick at " + w.blockPosition() + " is kept by " + w.domainKey() + ", not by its city's domain");
                        require(end.noCollision(w), "the Wick at " + w.blockPosition() + " stands in " + end.getBlockStates(w.getBoundingBox()).filter(b -> !b.isAir()).toList());
                    }
                    var yoked = end.getEntitiesOfClass(io.github.rowena151.endoverhaul.yoked.Yoked.class, net.minecraft.world.phys.AABB.of(box).inflate(20));
                    EndOverhaul.LOGGER.info("SMOKE {} Yoked at the foot of the {} City: {}", yoked.size(), alive ? "Domain" : "Decaying", yoked.stream().map(y -> y.blockPosition().toShortString()).toList());
                    // a yard of the city's own has its own
                    long afoot = yoked.stream().filter(y -> start.getPieces().stream().noneMatch(p -> p instanceof io.github.rowena151.endoverhaul.city.CityRoomPiece && p.getBoundingBox().isInside(y.blockPosition()))).count();
                    require(afoot <= 1, afoot + " Yoked at the foot of one city");
                    for (var y : yoked) {
                        y.settle(); // its first tick does this
                        require(y.isOpen() != alive && y.hasIrons() == alive && y.isPersistenceRequired(), "the Yoked at " + y.blockPosition() + " is " + (y.isOpen() ? "free" : "held") + ", or may despawn");
                        require(!alive || y.domainKey() == c.cell().key(), "the Yoked at " + y.blockPosition() + " is kept by " + y.domainKey() + ", not by its city's domain");
                        require(end.noCollision(y), "the Yoked at " + y.blockPosition() + " stands in " + end.getBlockStates(y.getBoundingBox()).filter(b -> !b.isAir()).toList() + " and " + end.getEntities(y, y.getBoundingBox()));
                    }
                    for (var s : stilled) {
                        require(s.isFree() != alive && s.isPersistenceRequired() && s.blockPosition().equals(s.home()), "the Stilled at " + s.blockPosition() + " is " + (s.isFree() ? "free" : "held") + ", or off its place, or may despawn");
                        require(!alive || s.domainKey() == c.cell().key(), "the Stilled at " + s.blockPosition() + " is held by " + s.domainKey() + ", not by its city's domain");
                        require(end.noCollision(s), "the Stilled at " + s.blockPosition() + " stands in " + end.getBlockStates(s.getBoundingBox()).filter(b -> !b.isAir()).toList());
                    }
                    if (alive) {
                        require(purpur > 100 && crumbled == 0 && rubble == 0 && pools == 0, "the Domain City is not intact: " + purpur + " purpur, " + crumbled + " crumbled, " + rubble + " rubble, " + pools + " tears");
                        domainShulkers = shulkers;
                    } else {
                        require(crumbled > 20, "the Decaying City is not decayed: " + purpur + " purpur, " + crumbled + " crumbled");
                        require(shulkers + shellless > 0, "the Decaying City has no shulkers, cracked or shellless");
                        EndOverhaul.LOGGER.info("SMOKE Decaying City guards: {} cracked-shell shulkers, {} Shellless", shulkers, shellless);
                        require(rubble > 0, "the Decaying City has no Fragment Rubble");
                        if (pools == 0) EndOverhaul.LOGGER.warn("SMOKE no void tears seep through this Decaying City's base floor (a chance roll; game tests cover the rule)");
                    }
                }
                require(domainShulkers > 0, "the Domain City has no shulkers");
                require(lootRooms == 0 || cityVaults > 0, "neither city has a vault, with " + lootRooms + " loot rooms between them");
                if (lootRooms == 0) EndOverhaul.LOGGER.info("SMOKE neither city has a fat tower or a ship; vault check skipped");
            } finally {
                reg.setState(dead.cell(), io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, now);
            }
        }));
        add.accept(new Check("Ender Relays: shrines stand on End land; two players in one domain share a pool, outside they don't; a fallen domain's Relays turn personal and give back what was left", () -> {
            Cluster c = l.cluster(spawn.cell().i() + 1, spawn.cell().j() + 1);
            var reg = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(server);
            long now = end.getGameTime();
            reg.setState(c.cell(), io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, now);
            // A shrine near the living cluster, with its Relay on solid ground.
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var relay = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "ender_relay")));
            BlockPos centre = new BlockPos(c.centerX() * e, 64, c.centerZ() * e);
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(relay), centre, 48, false);
            require(found != null, "no Relay shrine near the domain at " + centre);
            BlockPos shrine = null;
            BlockPos f0 = found.getFirst();
            end.getChunk(f0.getX() >> 4, f0.getZ() >> 4); // the locate position is the start chunk's corner; the shrine is at its middle
            for (BlockPos q : BlockPos.betweenClosed(f0.getX() + 5, end.getMinBuildHeight(), f0.getZ() + 5, f0.getX() + 11, end.getMaxBuildHeight() - 1, f0.getZ() + 11))
                if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY.get())) shrine = q.immutable();
            require(shrine != null, "the shrine at " + f0 + " has no Relay");
            require(end.getBlockState(shrine.below()).is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "the Relay at " + shrine + " is not on its dais");
            // The way in stays open from the steps to the Relay, with floor under it all along, whatever its shape.
            var in = end.getBlockState(shrine).getValue(io.github.rowena151.endoverhaul.block.EnderRelayBlock.FACING);
            for (int k = 1; k <= io.github.rowena151.endoverhaul.config.RelayShrineConfig.floorRadius() + 1; k++) {
                for (int a = -1; a <= 1; a++) {
                    BlockPos under = shrine.relative(in, k).relative(in.getClockWise(), a).below();
                    require(!end.getBlockState(under).getCollisionShape(end, under).isEmpty(), "a pit in the way in to the Relay at " + shrine + ", at " + under);
                }
                if (k > 4) continue; // ground may rise a little over the steps
                for (int up = 0; up <= 1; up++)
                    require(end.getBlockState(shrine.relative(in, k).above(up)).getCollisionShape(end, shrine.relative(in, k).above(up)).isEmpty(),
                            "the way in to the Relay at " + shrine + " is blocked " + k + " out by " + end.getBlockState(shrine.relative(in, k).above(up)));
            }
            EndOverhaul.LOGGER.info("SMOKE Relay shrine at {} ({} blocks from the Eyrie)", shrine, (int) Math.sqrt(shrine.distSqr(centre.atY(shrine.getY()))));
            // Two Relays in one living domain, far apart, share a pool.
            int r = c.domainRadius() * e / 2;
            BlockPos a = new BlockPos(c.centerX() * e + r, 80, c.centerZ() * e), b = new BlockPos(c.centerX() * e, 80, c.centerZ() * e - r);
            var scope = io.github.rowena151.endoverhaul.relay.EnderRelays.scopeAt(end, a);
            require(scope.scope() == io.github.rowena151.endoverhaul.relay.EnderRelays.Scope.COMMUNAL && scope.equals(io.github.rowena151.endoverhaul.relay.EnderRelays.scopeAt(end, b)),
                    "Relays in one living domain do not share: " + scope);
            var p1 = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "relay_one"));
            var p2 = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "relay_two"));
            var pool = io.github.rowena151.endoverhaul.relay.CommunalRelays.get(server).store(c.cell());
            pool.clear();
            try {
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.deposit(end, a, p1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 5)) == 5, "the domain's Relay refused");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.sharedFill(end, b) > 0 && io.github.rowena151.endoverhaul.relay.RelayView.fillOf(p1) == 0,
                        "the domain's other Relays do not show what is in the shared store");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.retrieve(end, b, p2) == 5 && p2.getMainHandItem().is(net.minecraft.world.item.Items.DIAMOND),
                        "a second player at another Relay in the domain did not get the diamonds");
                p2.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                // The full pool refuses, visibly, and keeps the stack in hand.
                int cap = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.relayCommunalItems();
                for (int i = 0; i < cap; i += 64)
                    io.github.rowena151.endoverhaul.relay.EnderRelays.deposit(end, a, p1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE, Math.min(64, cap - i)));
                require(pool.total() == cap, "the domain store holds " + pool.total() + ", not its cap " + cap);
                var extra = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA);
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.deposit(end, a, p1, extra) == 0 && extra.getCount() == 1, "a full domain store took more");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.sharedFill(end, b) == io.github.rowena151.endoverhaul.relay.RelayFill.FULL, "a full domain store does not look full");
                pool.clear();
                // Out in the Wastes a Relay is personal.
                Cluster beyond = l.cluster(spawn.cell().i() + 2, spawn.cell().j() + 1);
                BlockPos w = new BlockPos((c.centerX() + beyond.centerX()) / 2 * e, 80, (c.centerZ() + beyond.centerZ()) / 2 * e);
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.scopeAt(end, w).scope() == io.github.rowena151.endoverhaul.relay.EnderRelays.Scope.PERSONAL, "a Wastes Relay is not personal");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.sharedFill(end, w) == io.github.rowena151.endoverhaul.block.EnderRelayBlockEntity.OWN, "a Wastes Relay shows a shared store");
                io.github.rowena151.endoverhaul.relay.EnderRelays.deposit(end, w, p1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 3));
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.retrieve(end, w, p2) == 0, "another player took from a personal Relay");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.retrieve(end, w, p1) == 3, "the owner could not take back their emeralds");
                p1.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                // The dragon dies: the domain's Relays turn personal and hand out what was left in common first.
                io.github.rowena151.endoverhaul.relay.EnderRelays.deposit(end, a, p1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 7));
                reg.setState(c.cell(), io.github.rowena151.endoverhaul.domain.DomainState.SLAIN, now);
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.scopeAt(end, a).scope() == io.github.rowena151.endoverhaul.relay.EnderRelays.Scope.FALLEN, "the slain domain's Relay is still communal");
                io.github.rowena151.endoverhaul.relay.EnderRelays.deposit(end, b, p2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 2));
                require(pool.indexOf(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT)) < 0
                        && io.github.rowena151.endoverhaul.relay.EnderRelays.personal(p2).total() == 2,
                        "a deposit in a fallen domain went to the common pool");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.retrieve(end, b, p2) == 7 && p2.getMainHandItem().is(net.minecraft.world.item.Items.GOLD_INGOT),
                        "the fallen domain's Relay did not give back what was left in common");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.sharedFill(end, b) == io.github.rowena151.endoverhaul.block.EnderRelayBlockEntity.OWN, "an emptied fallen store still shows as shared");
                require(io.github.rowena151.endoverhaul.relay.EnderRelays.retrieve(end, b, p2) == 2, "after the common pool emptied, the player's own did not answer");
            } finally {
                pool.clear();
                reg.setState(c.cell(), io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, now);
            }
        }));
        add.accept(new Check("spawn-cluster arrival rooms get an arrival court (the old gate ruins' stones) with a Wayfinder stone that never points up, nor does a rod set there again, and an urn, and no portal of any kind", () -> {
            var reg = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var room = reg.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "arrival_room")));
            require(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.arrivalCourt(), "arrivalCourt.enabled is off in the smoke world");
            int courts = 0;
            List<String> bad = new ArrayList<>();
            for (Satellite s : spawn.satellites()) {
                int x = s.x() * e, z = s.z() * e;
                var start = end.getChunk(x >> 4, z >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(room.value());
                if (start == null) continue;
                var court = start.getPieces().stream().filter(p -> p instanceof io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece)
                        .map(p -> (io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece) p).findFirst().orElse(null);
                if (court == null) continue;
                courts++;
                var box = court.getBoundingBox();
                for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                    for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
                int portals = 0, rods = 0, pots = 0, ground = 0, up = 0;
                for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                    var st = end.getBlockState(q);
                    if (st.is(net.minecraft.tags.BlockTags.PORTALS) || st.is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_PORTAL.get())
                            || st.is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get())) portals++;
                    if (st.is(net.minecraft.world.level.block.Blocks.END_ROD) && end.getBlockState(q.below()).is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)
                            && end.getBlockState(q.below(2)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN)) {
                        rods++;
                        if (st.getValue(net.minecraft.world.level.block.EndRodBlock.FACING) == net.minecraft.core.Direction.UP) up++;
                        // broken and set again, the rod finds the way too (it looked less far, and pointed up)
                        BlockPos rod = q.immutable();
                        end.setBlock(rod, net.minecraft.world.level.block.Blocks.END_ROD.defaultBlockState(), 2);
                        var well = io.github.rowena151.endoverhaul.lift.EndRodUses.orient(end, rod);
                        var again = end.getBlockState(rod).getValue(net.minecraft.world.level.block.EndRodBlock.FACING);
                        if (well == null || again == net.minecraft.core.Direction.UP) up++;
                        else require(again == st.getValue(net.minecraft.world.level.block.EndRodBlock.FACING), "the court's rod at " + rod + " was made pointing " + st.getValue(net.minecraft.world.level.block.EndRodBlock.FACING) + ", but the nearest standing well is " + again + ": " + well);
                        EndOverhaul.LOGGER.info("SMOKE arrival rod at {}: made {}, set again {} to {}", rod.toShortString(), st.getValue(net.minecraft.world.level.block.EndRodBlock.FACING), again, well);
                    }
                    if (st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) pots++;
                }
                BlockPos o = court.originForTest();
                for (int dy = 1; dy <= 14; dy++) if (end.getBlockState(o.below(dy)).isSolid()) ground++;
                if (portals != 0 || rods != 1 || up != 0 || pots != 1 || ground < 8)
                    bad.add("court " + s.index() + " at " + o.toShortString() + ": " + portals + " portal blocks, " + rods + " Wayfinder stones (" + up + " pointing up), "
                            + pots + " urns, " + ground + " solid under");
                EndOverhaul.LOGGER.info("SMOKE arrival court {} at {} (form {})", s.index(), o.toShortString(), court.formForTest());
            }
            // and no Crystal Cathedral is laid out over any (seed 5 had one built into a court)
            int cathedrals = 0;
            for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) for (Satellite s : l.cluster(spawn.cell().i() + i, spawn.cell().j() + j).satellites()) {
                var start = end.getChunk(s.x() * e >> 4, s.z() * e >> 4, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(room.value());
                if (start == null || !start.isValid()) continue;
                cathedrals++;
                if (io.github.rowena151.endoverhaul.shelf.CathedralSites.meets(end.getSeed(), start.getPieces())) bad.add("a Crystal Cathedral in the arrival room at " + s.x() * e + ", " + s.z() * e);
            }
            EndOverhaul.LOGGER.info("SMOKE arrival rooms checked for a Cathedral: {}", cathedrals);
            require(courts >= 1, "no spawn-cluster arrival room has an arrival court");
            require(bad.isEmpty(), "bad courts: " + bad);
        }));
        add.accept(new Check("/endoverhaul locate finds the nearest First wells in order, no farther than vanilla's nearest, and its teleport lands on End ground", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var village = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well")));
            var hits = io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, village, BlockPos.ZERO, 3, Integer.MAX_VALUE / 2);
            require(hits.size() == 3, "found " + hits.size() + " of 3 First wells");
            require(hits.get(0).distance() <= hits.get(1).distance() && hits.get(1).distance() <= hits.get(2).distance(), "hits out of order: " + hits);
            var vanilla = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(village), BlockPos.ZERO, 100, false);
            require(vanilla != null && hits.get(0).distance() <= Math.hypot(vanilla.getFirst().getX(), vanilla.getFirst().getZ()) + 1,
                    "nearest " + hits.get(0).pos() + " is farther than vanilla's " + (vanilla == null ? null : vanilla.getFirst()));
            BlockPos at = hits.get(0).pos().offset(8, 0, 8);
            var ground = io.github.rowena151.endoverhaul.command.LocateStructures.findGround(end, at.getX(), at.getZ(), io.github.rowena151.endoverhaul.command.LocateStructures.GROUND_RADIUS);
            require(ground.isPresent(), "no ground to land on at the village " + at);
            require(!end.getBlockState(ground.get().below()).isAir() && end.getBlockState(ground.get()).getCollisionShape(end, ground.get()).isEmpty(),
                    "bad landing spot " + ground.get());
            require(io.github.rowena151.endoverhaul.command.LocateStructures.structuresIn(end).stream().noneMatch(h -> h.key().location().getPath().equals("xp_altar")),
                    "the End offers an Overworld structure");
            EndOverhaul.LOGGER.info("SMOKE locate: First wells at {}, landing {}", hits.stream().map(h -> h.pos().toShortString()).toList(), ground.get());
        }));
        add.accept(new Check("First wells stand in the Wastes with a Void Well round its Heart; the cloud fills a bottle without draining the well, a bottle on the well drains it, and it refills in a day", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var village = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well")));
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(village), BlockPos.ZERO, 100, false);
            require(found != null, "no First well within reach of the origin");
            BlockPos f0 = found.getFirst();
            end.getChunk(f0.getX() >> 4, f0.getZ() >> 4);
            BlockPos heart = null;
            for (BlockPos q : BlockPos.betweenClosed(f0.getX() + 8, end.getMinBuildHeight(), f0.getZ() + 8, f0.getX() + 8, end.getMaxBuildHeight() - 1, f0.getZ() + 8))
                if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModFirst.WELL_HEART.get())) heart = q.immutable();
            require(heart != null, "the village at " + f0 + " has no Well Heart");
            int wells = 0;
            for (BlockPos q : BlockPos.betweenClosed(heart.offset(-1, 0, -1), heart.offset(1, 0, 1)))
                if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModFirst.VOID_WELL.get())) wells++;
            require(wells == 8, "the Heart at " + heart + " has " + wells + " of 8 well blocks round it");
            require(!io.github.rowena151.endoverhaul.domain.Domains.isActive(end, heart.getX(), heart.getZ())
                    && io.github.rowena151.endoverhaul.structure.FirstWellStructure.inWastes(l, heart.getX(), heart.getZ(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.villageClearance()),
                    "the village at " + heart + " is in or beside a domain");
            EndOverhaul.LOGGER.info("SMOKE First well at {} ({} blocks from the origin)", heart, (int) Math.hypot(heart.getX(), heart.getZ()));
            // A well site (1.0.0): the site API names it, it is a well piece with no houses, and its starter cairns stand.
            var site = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed()).siteInChunk(heart.getX() >> 4, heart.getZ() >> 4);
            require(site.isPresent() && site.get().x() == heart.getX() && site.get().z() == heart.getZ(), "the site API does not name the well at " + heart + ": " + site);
            require(io.github.rowena151.endoverhaul.first.Wells.stands(end, site.get()), "the API says no well stands at " + heart);
            var start = end.structureManager().getStructureWithPieceAt(heart, village.value());
            require(start.isValid() && start.getPieces().size() == 1 && start.getPieces().get(0) instanceof io.github.rowena151.endoverhaul.structure.FirstWellPiece,
                    "the structure at " + heart + " is not one well piece");
            var piece = (io.github.rowena151.endoverhaul.structure.FirstWellPiece) start.getPieces().get(0);
            int starters = 0;
            for (var st : piece.starters()) {
                BlockPos col = heart.offset(st.dx(), 0, st.dz());
                end.getChunk(col.getX() >> 4, col.getZ() >> 4);
                var want = io.github.rowena151.endoverhaul.first.Cairns.blockFor(st.kind(), 0, io.github.rowena151.endoverhaul.first.Cairns.targetHeight(st.kind()), col.getX(), col.getZ());
                for (int dy = -6; dy <= 7; dy++)
                    if (end.getBlockState(col.above(dy)).equals(want) && end.getBlockState(col.above(dy + 1)).equals(io.github.rowena151.endoverhaul.first.Cairns.blockFor(st.kind(), 1,
                            io.github.rowena151.endoverhaul.first.Cairns.targetHeight(st.kind()), col.getX(), col.getZ()))) {
                        starters++;
                        break;
                    }
            }
            require(starters >= 1, "the well at " + heart + " shows none of its " + piece.starters().size() + " starter cairns");
            EndOverhaul.LOGGER.info("SMOKE First well at {} ({}, {} of {} starter cairns)", heart, piece.islet() ? "on an islet" : "on the ground", starters, piece.starters().size());
            var be = (io.github.rowena151.endoverhaul.block.WellHeartBlockEntity) end.getBlockEntity(heart);
            require(be != null && be.full(), "the well at " + heart + " is not full");
            be.settle(end);
            var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "well_visitor"));
            p.moveTo(heart.getX() + 3.5, heart.getY() + 1, heart.getZ() + 0.5);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE, 4));
            try {
                for (int i = 0; i < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellCloudPasses(); i++) {
                    io.github.rowena151.endoverhaul.first.WellCloud.resetPasses();
                    require(io.github.rowena151.endoverhaul.first.WellCloud.gather(end, p, net.minecraft.world.InteractionHand.MAIN_HAND), "not in the well's cloud");
                }
                require(p.getInventory().countItem(io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get()) == 1, "the cloud filled no bottle");
                require(be.full(), "bottling from the cloud drained the well");
                require(be.drain(end) && !be.full() && !end.getBlockState(heart.east()).getValue(io.github.rowena151.endoverhaul.block.VoidWellBlock.FULL), "a bottle on the well did not drain it");
                be.rewind(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellRefillTicks());
                be.update(end);
                require(be.full() && end.getBlockState(heart.east()).getValue(io.github.rowena151.endoverhaul.block.VoidWellBlock.FULL), "the well did not refill");
            } finally {
                p.getInventory().clearContent();
                p.setData(io.github.rowena151.endoverhaul.registry.ModFirst.CLOUD_GATHERED, 0);
            }
        }));
        add.accept(new Check("the land round the wells: the three standing wells nearest the origin have an island under them, rings worn into it and chorus on their crest", () -> {
            var cl = io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(end.getSeed());
            int reach = io.github.rowena151.endoverhaul.config.MarginConfig.wellIslandRadius() * 3 / 4;
            if (reach < 30 || io.github.rowena151.endoverhaul.config.MarginConfig.ripples().rings() < 3) return;
            int wells = 0, plants = 0;
            for (var site : io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed()).near(0, 0, 12000)) {
                if (wells == 3) break;
                if (!io.github.rowena151.endoverhaul.first.Wells.stands(end, site)) continue;
                wells++;
                for (int cx = site.x() - reach >> 4; cx <= site.x() + reach >> 4; cx++) for (int cz = site.z() - reach >> 4; cz <= site.z() + reach >> 4; cz++) end.getChunk(cx, cz);
                var rings = io.github.rowena151.endoverhaul.worldgen.WellLandFeature.ripples(cl, site);
                var start = end.structureManager().getAllStructuresAt(new BlockPos(site.x(), 64, site.z()));
                require(!start.isEmpty(), "no structure at the well " + site.x() + ", " + site.z());
                int land = 0, all = 0, slabs = 0, here = 0, onCrest = 0, loose = 0;
                for (int dx = -reach; dx <= reach; dx++)
                    for (int dz = -reach; dz <= reach; dz++) {
                        if (dx * dx + dz * dz > reach * reach) continue;
                        all++;
                        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, site.x() + dx, site.z() + dz) - 1;
                        if (y <= end.getMinBuildHeight() + 30) continue;
                        land++;
                        BlockPos p = new BlockPos(site.x() + dx, y, site.z() + dz);
                        if (rings.halves(dx, dz) % 2 == 1 && end.getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModEndStone.END_STONE_SLAB.get())) slabs++;
                        for (int k = 0; k < 24; k++)
                            if (end.getBlockState(p.below(k)).is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT) && !end.getBlockState(p.below(k)).canSurvive(end, p.below(k))) {
                                loose++;
                                EndOverhaul.LOGGER.info("SMOKE well land: loose chorus at {} (ring {})", p.below(k), String.format("%.2f", rings.ring(dx, dz)));
                            }
                        for (int k = 0; k < 24; k++)
                            if (end.getBlockState(p.below(k)).is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT) && end.getBlockState(p.below(k + 1)).is(net.minecraft.world.level.block.Blocks.END_STONE)) {
                                here++;
                                if (Math.abs(rings.ring(dx, dz) - 1.5) < 0.15) onCrest++;
                                break;
                            }
                    }
                EndOverhaul.LOGGER.info("SMOKE well land: well {},{} land {}% of {} columns, {} ring slabs, {} chorus plants, {} on the crest, {} loose blocks", site.x(), site.z(), 100 * land / all, all, slabs, here, onCrest, loose);
                require(land > 0.75 * all, "the well at " + site.x() + ", " + site.z() + " has land under only " + 100 * land / all + "% of the ground round it");
                require(slabs > 40, "the well at " + site.x() + ", " + site.z() + " has " + slabs + " slabs in the rings round it");
                int slots = io.github.rowena151.endoverhaul.worldgen.WellLandFeature.chorusSlots();
                require(onCrest <= slots + 4, "the well at " + site.x() + ", " + site.z() + " has " + onCrest + " chorus plants on its ring, which has places for " + slots); // a stray one of the biome's own may stand there too
                plants += onCrest;
            }
            require(wells > 0, "no standing well within 12000 of the origin");
            require(plants > 0 || io.github.rowena151.endoverhaul.config.MarginConfig.ringChorusShare() < 0.4, "no chorus round " + wells + " wells");
        }));
        add.accept(new Check("the First's causeways: the standing well nearest the origin has a chain of stepping stones, End Stone at a stone's centre near the islet's height", () -> {
            var cl = io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(end.getSeed());
            var cw = io.github.rowena151.endoverhaul.worldgen.CausewayStones.of(cl);
            if (cw == null) return;
            var sites = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed());
            io.github.rowena151.endoverhaul.lattice.WellCauseways.Link[] links = null;
            io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site site = null;
            for (var st : sites.near(0, 0, 12000))
                if (io.github.rowena151.endoverhaul.first.Wells.stands(end, st) && cw.links(st.ri(), st.rj()).length > 0) {
                    site = st;
                    links = cw.links(st.ri(), st.rj());
                    break;
                }
            require(site != null, "no standing well with a causeway within 12000 of the origin");
            java.util.List<io.github.rowena151.endoverhaul.lattice.WellCauseways.Stone> stones = new java.util.ArrayList<>();
            for (var k : links) stones.addAll(java.util.List.of(k.stones()));
            require(!stones.isEmpty(), "the well at " + site.x() + ", " + site.z() + " has links but no stones");
            stones.sort((a, b) -> Double.compare(b.r(), a.r()));
            int islet = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellIsletY();
            // The road: over the biggest stones at least one span of the First's paving is left.
            int paved = 0;
            for (int k = 0; k < Math.min(6, stones.size()) && paved == 0; k++) {
                int x = (int) Math.floor(stones.get(k).x()), z = (int) Math.floor(stones.get(k).z());
                end.getChunk(x >> 4, z >> 4);
                for (BlockPos p : BlockPos.betweenClosed(x - 1, islet - 12, z - 1, x + 1, islet + 12, z + 1)) {
                    var st = end.getBlockState(p);
                    if (st.is(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS) || st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get())) paved++;
                }
            }
            require(paved > 0 || io.github.rowena151.endoverhaul.config.MarginConfig.causewayRoadShare() < 0.5, "no paving on the biggest stones of the well's causeways");
            String seen = "";
            for (int k = 0; k < Math.min(4, stones.size()); k++) {
                var s = stones.get(k);
                int x = (int) Math.floor(s.x()), z = (int) Math.floor(s.z());
                end.getChunk(x >> 4, z >> 4);
                int top = -1;
                for (int y = islet + 12; y >= islet - 12 && top < 0; y--)
                    if (end.getBlockState(new BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.END_STONE)) top = y;
                if (top >= 0) {
                    EndOverhaul.LOGGER.info("SMOKE causeway: well {},{} has {} links, {} stones; stone at {},{} r {} tops at y {}", site.x(), site.z(),
                            links.length, stones.size(), x, z, String.format("%.1f", s.r()), top);
                    return;
                }
                seen += " " + x + "," + z + " (r " + String.format("%.1f", s.r()) + ")";
            }
            require(false, "no End Stone within " + islet + " +-12 at the biggest causeway stones of the well at " + site.x() + ", " + site.z() + ":" + seen);
        }));
        add.accept(new Check("Waymark Arches: collars, a lamp hung clear in the opening, an arrow in the paving, a seat and its urn", () -> WaymarkArchSmoke.check(end, l)));
        add.accept(new Check("Crystal Cathedrals on their land: crown, urn, and a way on foot from the ground outside to both", () -> CathedralSmoke.check(end, l)));
        add.accept(new Check("the First's causeways: every span is laid and no block of one hangs alone", () -> CausewaySmoke.check(end, l)));
        add.accept(new Check("the stone roads from the arrival rooms to their dungeons: no gap too wide, and a lit stop with an urn halfway", () -> CausewaySmoke.roads(end, l, spawn)));
        add.accept(new Check("wells of three ages: the nearest old well to the origin has its Cracked Vault and columns and the nearest border well its full basin and rubble", () -> {
            var sites = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed());
            var ages = io.github.rowena151.endoverhaul.config.WellAgeConfig.ages();
            if (!io.github.rowena151.endoverhaul.config.WellAgeConfig.enabled()) return;
            for (var want : new io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age[] {io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.OLD,
                    io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.BORDER}) {
                io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site site = null;
                for (var st : sites.near(0, 0, 12000))
                    if (sites.age(st, ages) == want && io.github.rowena151.endoverhaul.first.Wells.stands(end, st)
                            && (want != io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.OLD || hasNiche(end, st))) {
                        site = st;
                        break;
                    }
                require(site != null, "no standing " + want + " well within 12000 of the origin");
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) end.getChunk(site.chunkX() + dx, site.chunkZ() + dz);
                BlockPos heart = wellHeart(end, site.x(), site.z());
                require(heart != null, "the " + want + " well at " + site.x() + ", " + site.z() + " has no Heart");
                int wells = 0;
                for (BlockPos q : BlockPos.betweenClosed(heart.offset(-1, 0, -1), heart.offset(1, 0, 1)))
                    if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModFirst.VOID_WELL.get())) wells++;
                require(wells == 8, "the " + want + " well at " + heart + " has " + wells + " of 8 well blocks");
                var village = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                        .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well"));
                var start = end.structureManager().getStructureWithPieceAt(heart, village);
                require(start.isValid() && start.getPieces().get(0) instanceof io.github.rowena151.endoverhaul.structure.FirstWellPiece fp && fp.age() == want,
                        "the well at " + heart + " is not built as " + want);
                var piece = (io.github.rowena151.endoverhaul.structure.FirstWellPiece) start.getPieces().get(0);
                var plan = piece.layout();
                int rubble = 0, rods = 0;
                for (BlockPos q : BlockPos.betweenClosed(heart.offset(-14, -4, -14), heart.offset(14, 8, 14))) {
                    var bs = end.getBlockState(q);
                    if (bs.is(io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get())) rubble++;
                    if (bs.is(net.minecraft.world.level.block.Blocks.END_ROD) && end.getBlockState(q.below()).is(net.minecraft.world.level.block.Blocks.PURPUR_PILLAR)) rods++;
                }
                if (want == io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.OLD) {
                    BlockPos v = piece.vaultPos();
                    require(v != null && end.getBlockEntity(v) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity c
                            && c.loot().equals(io.github.rowena151.endoverhaul.config.WellAgeConfig.oldVaultLoot()), "the old well at " + heart + " has no vault at " + v);
                    require(rods >= 2, "the old well at " + heart + " stands " + rods + " of its " + plan.columns().size() + " columns");
                } else require(rubble >= 1, "the border well at " + heart + " has no rubble");
                EndOverhaul.LOGGER.info("SMOKE {} well at {} ({} blocks from the origin): {} columns, {} rubble, vault {}", want, heart,
                        (int) Math.hypot(heart.getX(), heart.getZ()), rods, rubble, piece.vaultPos());
            }
        }));
        add.accept(new Check("a generated well is a way in: its liquid gives underfoot, a player in it is in its basin, it leads to another well, and the trip lands on that well's rim", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var village = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well")));
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(village), BlockPos.ZERO, 100, false);
            require(found != null, "no First well within reach of the origin");
            BlockPos heart = wellHeart(end, found.getFirst().getX() + 8, found.getFirst().getZ() + 8);
            require(heart != null, "the village at " + found.getFirst() + " has no Well Heart");
            var be = (io.github.rowena151.endoverhaul.block.WellHeartBlockEntity) end.getBlockEntity(heart);
            require(be != null && be.full(), "the well at " + heart + " is not full");
            var surface = end.getBlockState(heart.east());
            require(surface.getCollisionShape(end, heart.east()).max(net.minecraft.core.Direction.Axis.Y) <= 0.26, "the full well's liquid does not give underfoot at " + heart.east());
            var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(end, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("smoke-well-diver".getBytes()), "well_diver"));
            p.moveTo(heart.getX() + 1.5, heart.getY() + 0.25, heart.getZ() + 0.5);
            require(io.github.rowena151.endoverhaul.first.WellSink.basin(p) == be, "a player standing in the well at " + heart + " is not in its basin");
            io.github.rowena151.endoverhaul.sky.StarLock.clear(p);
            p.setYRot(-90); // facing east: a Sealed First Liquid's well road
            var to = io.github.rowena151.endoverhaul.first.SealedFirstLiquidItem.target(end, p);
            require(to.isPresent(), "a Sealed First Liquid drunk at the well at " + heart + " leads nowhere (no other standing well in reach)");
            io.github.rowena151.endoverhaul.first.KnownWells.learn(p, heart.getX(), heart.getZ());
            io.github.rowena151.endoverhaul.first.KnownWells.learn(p, to.get()[0], to.get()[1]);
            require(io.github.rowena151.endoverhaul.first.WellSink.target(end, p, heart).map(x -> x[0] == to.get()[0] && x[1] == to.get()[1]).orElse(false),
                    "the well does not lead to the one other well they know");
            int tx = to.get()[0], tz = to.get()[1];
            require(Math.hypot(tx - heart.getX(), tz - heart.getZ()) >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.sealedDrinkIgnoreWithin(), "the well leads to itself");
            BlockPos next = wellHeart(end, tx, tz);
            require(next != null, "the well the way leads to has no Heart at " + tx + "," + tz);
            BlockPos land = io.github.rowena151.endoverhaul.travel.LatticeTravel.besideWell(end,
                    io.github.rowena151.endoverhaul.travel.PositionalTravel.endLanding(end, tx, tz), heart.getX() + 0.5, heart.getZ() + 0.5);
            int off = Math.max(Math.abs(land.getX() - next.getX()), Math.abs(land.getZ() - next.getZ()));
            require(off >= 2 && off <= 12 && Math.abs(land.getY() - next.getY()) <= 6, "the trip from " + heart + " lands at " + land + ", not on the rim of the well at " + next);
            EndOverhaul.LOGGER.info("SMOKE well entry: the well at {} leads to the well at {} ({} blocks), landing {}", heart, next,
                    (int) Math.hypot(tx - heart.getX(), tz - heart.getZ()), land);
        }));
        add.accept(new Check("Void Motes gather by a First well's well, and a shaken bottle feels the well from 100 blocks off", () -> {
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var village = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well")));
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(village), BlockPos.ZERO, 100, false);
            require(found != null, "no First well within reach of the origin");
            BlockPos f0 = found.getFirst();
            end.getChunk(f0.getX() >> 4, f0.getZ() >> 4);
            server.managedBlock(() -> server.getPendingTasksCount() == 0);
            var well = io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem.nearestWell(end, f0.offset(8, 64, 8), 128);
            require(well.isPresent(), "the village at " + f0 + " has no Void Well point of interest");
            BlockPos w = well.get();
            var far = io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem.nearestWell(end, w.offset(100, 0, 0), 256);
            require(far.isPresent() && far.get().distSqr(w) < 25, "100 blocks off, the nearest well felt is " + far + " not by " + w);
            var motes = new java.util.ArrayList<io.github.rowena151.endoverhaul.mote.VoidMote>();
            for (int i = 0; i < 20 && motes.size() < 3; i++) motes.addAll(io.github.rowena151.endoverhaul.mote.MoteSpawner.trySpawn(end, w, false));
            try {
                require(motes.size() >= 3, "only " + motes.size() + " motes gathered by the well at " + w + " in 20 tries");
                for (var m : motes) require(m.distanceToSqr(w.getCenter()) < 100, "a mote spawned " + Math.sqrt(m.distanceToSqr(w.getCenter())) + " blocks from the well");
            } finally {
                motes.forEach(net.minecraft.world.entity.Entity::discard);
            }
        }));
        add.accept(new Check("A Hollow can drift into open Wastes far from any well, but not into a First well", () -> {
            var hl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            var hr = new java.util.Random(5);
            io.github.rowena151.endoverhaul.hollow.Hollow made = null;
            int tries = 0;
            for (int i = 0; i < 4000 && made == null && tries < 40; i++) {
                int x = hr.nextInt(400000) - 200000, z = hr.nextInt(400000) - 200000;
                if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(hl, x, z)
                        != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.WASTES) continue;
                tries++;
                end.getChunk(x >> 4, z >> 4);
                made = io.github.rowena151.endoverhaul.hollow.HollowSpawner.trySpawnAt(end, new BlockPos(x, 90, z), false);
            }
            require(made != null, "no Hollow could appear at " + tries + " Wastes spots");
            made.discard();
            // By a village well: never.
            var structures = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var village = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "first_well")));
            var found = end.getChunkSource().getGenerator().findNearestMapStructure(end, net.minecraft.core.HolderSet.direct(village), BlockPos.ZERO, 100, false);
            require(found != null, "no First well within reach of the origin");
            BlockPos f0 = found.getFirst();
            end.getChunk(f0.getX() >> 4, f0.getZ() >> 4);
            server.managedBlock(() -> server.getPendingTasksCount() == 0);
            var well = io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem.nearestWell(end, f0.offset(8, 64, 8), 128);
            require(well.isPresent(), "no well at the village at " + f0);
            // A spot by the well that passes every other rule, so only the well can refuse it.
            BlockPos spot = null;
            for (BlockPos q : BlockPos.betweenClosed(well.get().offset(-12, 4, -12), well.get().offset(12, 12, 12))) {
                if (!end.getBiome(q).is(io.github.rowena151.endoverhaul.hollow.HollowSpawner.END_WASTES)) continue;
                var probe = io.github.rowena151.endoverhaul.registry.ModHollow.HOLLOW.get().create(end);
                probe.moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                boolean clear = end.noCollision(probe);
                probe.discard();
                if (clear) {
                    spot = q.immutable();
                    break;
                }
            }
            if (spot == null) {
                EndOverhaul.LOGGER.info("SMOKE the village well at {} is not in the Wastes; its rule is checked by the game tests only", well.get());
                return;
            }
            var near = io.github.rowena151.endoverhaul.hollow.HollowSpawner.trySpawnAt(end, spot, false);
            if (near != null) near.discard();
            require(near == null, "a Hollow appeared beside the well at " + well.get());
        }));
        add.accept(new Check("The Peeled stand alone on Wastes islands, and in a domain only by its rare roll", () -> {
            var pl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            var pr = new java.util.Random(9);
            io.github.rowena151.endoverhaul.peeled.Peeled made = null;
            int tries = 0;
            for (int i = 0; i < 20000 && made == null && tries < 60; i++) {
                int x = pr.nextInt(400000) - 200000, z = pr.nextInt(400000) - 200000;
                if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(pl, x, z)
                        != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.WASTES) continue;
                if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(pl, x, z) < 40) continue;
                tries++;
                end.getChunk(x >> 4, z >> 4);
                made = io.github.rowena151.endoverhaul.peeled.PeeledSpawner.trySpawnAt(end, x, z, false);
            }
            require(made != null, "no Peeled could stand on " + tries + " Wastes island spots");
            BlockPos at = made.blockPosition();
            made.discard();
            require(!end.getBlockState(at.below()).isAir(), "the Peeled at " + at + " is not standing on anything");
            // The Eyrie's island is inside a domain: never there.
            var gc = pl.cluster(0, 0);
            int ge = pl.settings().endScale();
            int[] spot = eyrieLifeSpot(server, end, gc, ge); // out of the perch's breath zone, where nothing spawns anyway
            int ex = spot[0], ez = spot[1];
            end.getChunk(ex >> 4, ez >> 4);
            var inDomain = io.github.rowena151.endoverhaul.peeled.PeeledSpawner.trySpawnAt(end, ex, ez, false);
            if (inDomain != null) inDomain.discard();
            require(inDomain == null, "a Peeled appeared inside the spawn cluster's domain");
            // ...unless the domain roll allows it: rarely, a Peeled does walk a dragon's domain.
            io.github.rowena151.endoverhaul.peeled.Peeled rare = null;
            for (int i = 0; i < 25 && rare == null; i++) {
                int dx = ex + (i % 5 - 2) * 6, dz = ez + (i / 5 - 2) * 6;
                end.getChunk(dx >> 4, dz >> 4);
                if (io.github.rowena151.endoverhaul.domain.Domains.isActive(end, dx, dz))
                    rare = io.github.rowena151.endoverhaul.peeled.PeeledSpawner.trySpawnAt(end, dx, dz, false, true);
            }
            if (rare != null) rare.discard();
            require(rare != null, "no Peeled could stand anywhere near " + ex + ", " + ez + " inside the domain even when allowed");
        }));
        add.accept(new Check("A First deep inside an active domain, with nowhere to phase to, becomes an Aberrant Enderman", () -> {
            var al = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            var ac = al.cluster(0, 0);
            int ae = al.settings().endScale();
            int x = ac.centerX() * ae + 24, z = ac.centerZ() * ae;
            end.getChunk(x >> 4, z >> 4);
            require(io.github.rowena151.endoverhaul.domain.Domains.isActive(end, x, z), "the spot is not in an active domain");
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            var deep = io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get().create(end);
            deep.moveTo(x + 0.5, y, z + 0.5);
            end.addFreshEntity(deep);
            io.github.rowena151.endoverhaul.aberrant.Aberrant made = null;
            try {
                for (int i = 0; i < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.firstCaughtChecks() && made == null; i++) made = deep.domainCheck(end);
                require(made != null && deep.isRemoved() && made.isPersistenceRequired(),
                        "a First deep in the domain stayed a First (now at " + deep.blockPosition() + ")");
            } finally {
                deep.discard();
                if (made != null) made.discard();
            }
        }));
        add.accept(new Check("the sky layer's Elder Aerie (docs/22): core, vault, urns and eggs in place, the Roost's own themes", () -> SkyAerieSmoke.check(end, l, spawn)));
        add.accept(new Check("the sky layer's causeways (docs/22): every one of the spawn Roost's crossed on foot both ways", () -> SkyCausewaySmoke.check(end, l, spawn)));
        add.accept(new Check("the sky layer's Moult (docs/22): its needles and skins as planned, urns, biome, a Veilwing growing cut skins back", () -> SkyMoultSmoke.check(end, l, spawn)));
        add.accept(new Check("the sky layer's Knucklebones (docs/22): ground for them on a High Roost and a brood rock, and by the bones", () -> SkyCrabsSmoke.check(end, l, spawn)));
        add.accept(new Check("variants of the sky and the deep (docs/12): ground for them on the Starward Shoals' islets and the Hushed Shoals' sculk", () -> VariantSmoke.check(end, l, spawn)));
        add.accept(new Check("the sky layer's ruins (docs/22): a Torn Tower, a Slipped Mooring and a Stranded Ship with their loot and shulkers", () -> SkyRuinsSmoke.check(end, l)));
        add.accept(new Check("the sky layer's Starward Observatory (docs/22): core, vault and urns in place, the Halo's own theme", () -> SkyObservatorySmoke.check(end, l)));
        add.accept(new Check("the sky layer (docs/22): top y 447, the High Roost's crags and Elder Perch over the Eyrie, a Halo's Fixed Star, sky biomes by height", () -> {
            require(end.getMaxBuildHeight() == 448 && end.getMinBuildHeight() == -64, "End build range " + end.getMinBuildHeight() + ".." + end.getMaxBuildHeight());
            var p = io.github.rowena151.endoverhaul.config.SkyConfig.layout();
            int ceiling = io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling();
            java.util.function.Function<BlockPos, String> biome = q -> end.getBiome(q).unwrapKey().map(k -> k.location().getPath()).orElse("?");
            var roost = io.github.rowena151.endoverhaul.skylayer.SkyLayout.roost(l, p, spawn);
            var main = roost.crags().get(0);
            end.getChunk(main.x() >> 4, main.z() >> 4, ChunkStatus.FULL, true);
            int cragTop = Integer.MIN_VALUE, cragLow = Integer.MAX_VALUE;
            for (int y = end.getMaxBuildHeight() - 1; y > ceiling; y--)
                if (end.getBlockState(new BlockPos(main.x(), y, main.z())).is(net.minecraft.world.level.block.Blocks.END_STONE)
                        || end.getBlockState(new BlockPos(main.x(), y, main.z())).is(net.minecraft.world.level.block.Blocks.OBSIDIAN)) {
                    cragTop = Math.max(cragTop, y);
                    cragLow = Math.min(cragLow, y);
                }
            require(cragTop >= p.cragTopMin() - 1 && cragTop <= p.cragTopMax() + 2, "the main crag's top at " + main.x() + "," + main.z() + " is y " + cragTop);
            require(cragLow >= p.biomeBottom(), "the main crag hangs below the sky layer, to y " + cragLow);
            require("high_roost".equals(biome.apply(new BlockPos(main.x(), cragTop, main.z()))), "the crag stands in " + biome.apply(new BlockPos(main.x(), cragTop, main.z())));
            require(!biome.apply(new BlockPos(main.x(), 80, main.z())).equals("high_roost"), "the Roost's biome reaches the islands");
            int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, main.x(), main.z());
            require(ground <= ceiling + 1, "the ground under the crag reads as y " + ground);
            int[] nest = roost.nest();
            end.getChunk(nest[0] >> 4, nest[2] >> 4, ChunkStatus.FULL, true);
            int bricks = 0, glass = 0, bones = 0;
            for (BlockPos q : BlockPos.betweenClosed(nest[0] - 6, nest[1] - 1, nest[2] - 6, nest[0] + 6, nest[1] + 2, nest[2] + 6))
                if (end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS)) bricks++;
            int scales = 0;
            for (BlockPos q : BlockPos.betweenClosed(nest[0] - 6, nest[1], nest[2] - 6, nest[0] + 6, nest[1] + 2, nest[2] + 6)) {
                end.getChunk(q.getX() >> 4, q.getZ() >> 4, ChunkStatus.FULL, true);
                if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModDragon.SCALE_PILE.get())) scales++;
            }
            require(scales == p.nestScalePiles(), "the Elder Perch's nest holds " + scales + " Scale Piles");
            // the client is told of every Breath Thermal
            var living = io.github.rowena151.endoverhaul.skylayer.ThermalSync.view(end, main.x(), main.z());
            require(living.columns().length == roost.thermals().size() * 4, "the client is told of " + living.columns().length / 4 + " of " + roost.thermals().size() + " thermals");
            // a brood rock's eggs have their clocks running
            io.github.rowena151.endoverhaul.skylayer.SkyLayout.Rock brood = null;
            int bi = Math.floorDiv(roost.x() + roost.radius() + 200, p.cradleCell()), bj = Math.floorDiv(roost.z(), p.cradleCell());
            for (int i = 0; i < 12 && brood == null; i++)
                for (int j = -6; j <= 6 && brood == null; j++) brood = io.github.rowena151.endoverhaul.skylayer.SkyLayout.cradleRock(l, p, bi + i, bj + j);
            require(brood != null, "no Wyrm Cradle rock near the Roost");
            int eggs = 0;
            for (BlockPos q : BlockPos.betweenClosed(brood.x() - 2, brood.top() - 3, brood.z() - 2, brood.x() + 2, brood.top(), brood.z() + 2)) {
                end.getChunk(q.getX() >> 4, q.getZ() >> 4, ChunkStatus.FULL, true);
                if (!end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get())) continue;
                eggs++;
                require(end.getBlockTicks().hasScheduledTick(q, io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get()), "an egg of the brood rock will never hatch, at " + q);
            }
            require(eggs == brood.extra(), "the brood rock at " + brood.x() + "," + brood.z() + " has " + eggs + " eggs");
            require(bricks > 40, "no Elder Perch nest at " + nest[0] + "," + nest[1] + "," + nest[2] + " (" + bricks + " bricks)");
            for (int cx = (main.x() - 32) >> 4; cx <= (main.x() + 32) >> 4; cx++)
                for (int cz = (main.z() - 32) >> 4; cz <= (main.z() + 32) >> 4; cz++) {
                    var ch = end.getChunk(cx, cz, ChunkStatus.FULL, true);
                    for (BlockPos q : BlockPos.betweenClosed(cx << 4, p.biomeBottom(), cz << 4, (cx << 4) + 15, end.getMaxBuildHeight() - 1, (cz << 4) + 15)) {
                        var st = ch.getBlockState(q);
                        if (st.is(io.github.rowena151.endoverhaul.registry.ModSky.STORMGLASS.get())) glass++;
                        else if (st.is(net.minecraft.world.level.block.Blocks.BONE_BLOCK)) bones++;
                    }
                }
            require(glass > 0 && bones > 20, "the main crag has " + glass + " Stormglass and " + bones + " Old Bones blocks");
            // nothing in the veil band, and the Eyrie's own sky clear
            for (BlockPos q : BlockPos.betweenClosed(main.x() - 8, ceiling + 1, main.z() - 8, main.x() + 8, p.biomeBottom() - 1, main.z() + 8))
                require(end.getBlockState(q).isAir(), "a block in the veil band at " + q);
            int ex = spawn.centerX() * e, ez = spawn.centerZ() * e;
            end.getChunk(ex >> 4, ez >> 4, ChunkStatus.FULL, true);
            require(end.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, ex, ez) <= ceiling + 1, "something in the sky over the Eyrie");
            // a Halo near the spawn cluster: its Fixed Star, in the Halo biome
            io.github.rowena151.endoverhaul.skylayer.SkyLayout.Halo halo = null;
            int ci = Math.floorDiv(ex, p.haloCell()), cj = Math.floorDiv(ez, p.haloCell());
            for (int r = 1; r <= 8 && halo == null; r++)
                for (int i = ci - r; i <= ci + r && halo == null; i++)
                    for (int j = cj - r; j <= cj + r && halo == null; j++) halo = io.github.rowena151.endoverhaul.skylayer.SkyLayout.halo(l, p, i, j);
            require(halo != null, "no Halo within 8 cells of the spawn Eyrie");
            int[] star = io.github.rowena151.endoverhaul.skylayer.SkyShapes.fixedStar(halo);
            end.getChunk(star[0] >> 4, star[2] >> 4, ChunkStatus.FULL, true);
            BlockPos sp = new BlockPos(star[0], star[1], star[2]);
            require(end.getBlockState(sp).is(io.github.rowena151.endoverhaul.registry.ModSky.FIXED_STAR.get()), "no Fixed Star at " + sp + ": " + end.getBlockState(sp));
            require("halo".equals(biome.apply(sp)), "the Fixed Star stands in " + biome.apply(sp));
            require(!biome.apply(sp.atY(80)).equals("halo"), "the Halo's biome reaches the ground");
            // the top band over the domain past the Roost is the Wyrm Cradle
            int ox = ex + roost.radius() + 300;
            end.getChunk(ox >> 4, ez >> 4, ChunkStatus.FULL, true);
            require("wyrm_cradle".equals(biome.apply(new BlockPos(ox, p.cradleBottom() + 8, ez))), "no Wyrm Cradle at " + ox + "," + ez);
            require("starward_shoals".equals(biome.apply(new BlockPos(ox, p.biomeBottom() + 8, ez))), "no Starward Shoals at " + ox + "," + ez);
            EndOverhaul.LOGGER.info("SMOKE sky layer: main crag {} {} top {} keel {}, nest {} {} {}, {} Stormglass, {} bones, Fixed Star at {}",
                    main.x(), main.z(), cragTop, cragLow, nest[0], nest[1], nest[2], glass, bones, sp);
            // cost: fresh 6 x 6 chunk blocks generated under a satellite crag and in the same domain's open sky, timed
            var sat = roost.crags().get(roost.crags().size() - 1);
            java.util.function.BiFunction<Integer, Integer, Double> genMs = (bx, bz) -> {
                long t0 = System.nanoTime();
                for (int i = -3; i < 3; i++)
                    for (int j = -3; j < 3; j++) end.getChunk((bx >> 4) + i, (bz >> 4) + j, ChunkStatus.FULL, true);
                return (System.nanoTime() - t0) / 1e6 / 36;
            };
            var st = io.github.rowena151.endoverhaul.skylayer.SkyLayerFeature.STATS;
            long c0 = st.get(0), n0 = st.get(1), s0 = st.get(2), sn0 = st.get(3), b0 = st.get(4);
            double under = genMs.apply(sat.x(), sat.z());
            long c1 = st.get(0), n1 = st.get(1), s1 = st.get(2), sn1 = st.get(3), b1 = st.get(4);
            double open = genMs.apply(ex - roost.radius() - 200, ez);
            EndOverhaul.LOGGER.info("SMOKE sky layer cost: chunk gen {} ms/chunk under a crag ({} sky chunks, sky feature {} ms each, {} blocks each), {} ms/chunk in open sky;"
                    + " sky feature over all {} chunks so far: {} ms each, {} with a shape at {} ms each",
                    String.format("%.1f", under), s1 - s0, String.format("%.2f", (sn1 - sn0) / 1e6 / Math.max(1, s1 - s0)), (b1 - b0) / Math.max(1, s1 - s0),
                    String.format("%.1f", open), st.get(0), String.format("%.3f", st.get(1) / 1e6 / Math.max(1, st.get(0))), st.get(2),
                    String.format("%.2f", st.get(3) / 1e6 / Math.max(1, st.get(2))));
        }));
        add.accept(new Check("rough terrain runs first in the Margin, Wastes, Shelf and deep Wastes, never in a domain's grove", () -> {
            var biomes = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PLACED_FEATURE, EndOverhaul.id("rough_wastes"));
            for (String b : new String[] {"first_margin", "end_wastes", "crystal_shelf", "void_kelp_forest", "chorus_grove"}) {
                var biome = biomes.get(EndOverhaul.id(b));
                require(biome != null, "no biome " + b);
                var steps = biome.getGenerationSettings().features();
                boolean first = !steps.isEmpty() && steps.get(0).size() > 0 && steps.get(0).get(0).is(key);
                boolean any = steps.stream().anyMatch(set -> set.stream().anyMatch(f -> f.is(key)));
                if (b.equals("chorus_grove")) require(!any, "the grove is roughened");
                else require(first, b + " does not roughen its islands first");
            }
            var st = io.github.rowena151.endoverhaul.worldgen.RoughWastesFeature.STATS;
            EndOverhaul.LOGGER.info("SMOKE rough terrain so far: {} chunks sheared, {} stepped, {} craters, {} spires", st.get(0), st.get(1), st.get(2), st.get(3));
            EndOverhaul.LOGGER.info("SMOKE standalone tear pools so far (T11), by zone {}: {}; nests in pith trunks: {}",
                    java.util.Arrays.toString(io.github.rowena151.endoverhaul.lattice.EndZones.Zone.values()), io.github.rowena151.endoverhaul.worldgen.TearPoolFeature.STATS,
                    io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.TRUNK_NESTS.get());
        }));
        add.accept(new Check("a big spire is part of its Wastes island's terrain, and no structure starts near it", () -> {
            var bl = EndLattice.get(server);
            var bc = bl.cluster(0, 0);
            int be = bl.settings().endScale();
            int bx = (int) ((bc.centerX() + bc.domainRadius() + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.biomeMargin() + 100) * be), bz = bc.centerZ() * be;
            var spire = io.github.rowena151.endoverhaul.worldgen.BigSpireDensity.nearest(bl, bx, bz, 24);
            require(spire != null, "no big spire within 24 cells of " + bx + ", " + bz);
            int my = spire.baseY() + (int) (spire.height() / 2);
            var mid = new BlockPos((int) Math.round(spire.x() + spire.leanX() / 2), my, (int) Math.round(spire.z() + spire.leanZ() / 2));
            require(end.getBlockState(mid).is(net.minecraft.world.level.block.Blocks.END_STONE), "no end stone halfway up the spire at " + mid + ": " + end.getBlockState(mid));
            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, mid.getX(), mid.getZ());
            require(top > my, "the height map does not see the spire at " + mid + " (top " + top + ")");
            // Solid all the way down into the island: built in, not floating over it.
            for (int y = my; y >= spire.baseY() - 4; y--)
                require(!end.getBlockState(new BlockPos(spire.x(), y, spire.z())).isAir() || y > spire.baseY(), "a gap under the spire at y " + y);
            for (int i = -4; i <= 4; i++)
                for (int j = -4; j <= 4; j++) {
                    var ch = end.getChunk((spire.x() >> 4) + i, (spire.z() >> 4) + j, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
                    if (Math.hypot(i * 16, j * 16) > 64) continue; // inside every clearance, whatever the spire's place in its chunk
                    require(ch.getAllStarts().values().stream().noneMatch(st -> st.isValid()), "a structure starts " + i + ", " + j + " chunks from the spire at " + spire.x() + ", " + spire.z() + ": "
                            + ch.getAllStarts().keySet().stream().map(k -> end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(k)).toList());
                }
            EndOverhaul.LOGGER.info("SMOKE big spire at {} {} (radius {}, height {}), top of the column at its middle {}", spire.x(), spire.z(), (int) spire.radius(), (int) spire.height(), top);
        }));
        add.accept(new Check("an Anchored item dropped in the End never despawns, rises through void tears, and comes back from the void", () -> {
            // out over the void-tear sea, far from any island: the first open sea column out from (8000, 8000) (the deep
            // layer's slabs and the islands may stand at that very spot on some seeds)
            int x = 8000, z = 8000;
            var seaTears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_TYPE.get();
            find:
            for (int ring = 0; ring <= 40; ring++)
                for (int i = -ring; i <= ring; i++)
                    for (int j = -ring; j <= ring; j++) {
                        if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                        int qx = 8000 + i * 32, qz = 8000 + j * 32;
                        end.getChunk(qx >> 4, qz >> 4);
                        boolean open = true;
                        for (int y = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL - 3; y <= io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL - 1 && open; y++)
                            open = end.getFluidState(new BlockPos(qx, y, qz)).getFluidType() == seaTears;
                        for (int y = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL; y < 120 && open; y += 4) open = end.getBlockState(new BlockPos(qx, y, qz)).isAir();
                        if (open) {
                            x = qx;
                            z = qz;
                            break find;
                        }
                    }
            end.getChunk(x >> 4, z >> 4);
            var stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
            stack = io.github.rowena151.endoverhaul.enhance.EnhanceRecipe.enhance(stack, io.github.rowena151.endoverhaul.enhance.Enhancement.ANCHORED);
            var item = new net.minecraft.world.entity.item.ItemEntity(end, x + 0.5, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL - 2, z + 0.5, stack);
            end.addFreshEntity(item);
            var expire = new net.neoforged.neoforge.event.entity.item.ItemExpireEvent(item);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(expire);
            require(expire.getExtraLife() > 0, "an Anchored item in the End would despawn");
            require(end.getFluidState(item.blockPosition()).getFluidType() == io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_TYPE.get(),
                    "no void tears at " + item.blockPosition() + " to test floating");
            io.github.rowena151.endoverhaul.anchored.AnchoredItems.keep(item);
            require(item.getDeltaMovement().y > 0, "an Anchored item is not rising through the tears");
            item.teleportTo(x + 0.5, end.getMinBuildHeight() - 10, z + 0.5);
            io.github.rowena151.endoverhaul.anchored.AnchoredItems.keep(item);
            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
            require(Math.abs(item.getY() - (top + 0.5)) < 0.01, "an Anchored item in the void came back to " + item.getY() + ", not the surface at " + top);
            item.discard();
            var plain = new net.minecraft.world.entity.item.ItemEntity(end, x + 0.5, 70, z + 0.5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
            end.addFreshEntity(plain);
            var plainExpire = new net.neoforged.neoforge.event.entity.item.ItemExpireEvent(plain);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(plainExpire);
            require(plainExpire.getExtraLife() == 0, "a plain item never despawns");
            plain.discard();
            // Every recipe must cross the wire: a recipe codec that can't encode keeps players off a dedicated server.
            for (var holder : server.getRecipeManager().getRecipes()) {
                if (!holder.id().getNamespace().equals(EndOverhaul.MODID)) continue;
                var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), server.registryAccess());
                try {
                    net.minecraft.world.item.crafting.RecipeHolder.STREAM_CODEC.encode(buf, holder);
                    var back = net.minecraft.world.item.crafting.RecipeHolder.STREAM_CODEC.decode(buf);
                    require(back.id().equals(holder.id()), "recipe " + holder.id() + " came back as " + back.id());
                } catch (RuntimeException ex) {
                    throw new IllegalStateException("recipe " + holder.id() + " can't be sent to a client: " + ex, ex);
                } finally {
                    buf.release();
                }
            }
        }));
        add.accept(new Check("A Potion of Spatial Anchoring drunk 200,000 blocks out in the End arrives 200,000 out in the Overworld", () -> {
            int far = 200000;
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "anchored_traveller"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            try {
                fp.teleportTo(end, far + 0.5, 80, far + 0.5, 0, 0);
                // Drunk, sneaking (down a dimension): the drink path, not the helper.
                fp.setShiftKeyDown(true);
                io.github.rowena151.endoverhaul.registry.ModPotions.ANCHORING.value().applyInstantenousEffect(fp, fp, fp, 0, 1.0);
                server.managedBlock(() -> server.getPendingTasksCount() == 0 || fp.level() == ow);
                require(fp.level() == ow, "the drinker is still in " + fp.level().dimension().location());
                BlockPos feet = fp.blockPosition();
                // A surface: free to stand in, on something to stand on (a canopy counts) or the sea's top (Phase's arrival rules).
                var below = ow.getBlockState(feet.below());
                require(ow.getBlockState(feet).getCollisionShape(ow, feet).isEmpty() && (!below.getCollisionShape(ow, feet.below()).isEmpty() || !below.getFluidState().isEmpty()
                        || !ow.getFluidState(feet).isEmpty()), "the arrival at " + feet + " is not a surface: " + ow.getBlockState(feet) + " over " + below);
                require(Math.abs(fp.getX() - far) < 2 && Math.abs(fp.getZ() - far) < 2, "arrived at " + fp.getX() + ", " + fp.getZ() + " not " + far);
                EndOverhaul.LOGGER.info("SMOKE Anchored arrival at {}", fp.blockPosition());
            } finally {
                server.getPlayerList().remove(fp);
            }
        }));
        add.accept(new Check("A ridden Void Drifter crosses the void tears without the tears carrying its rider home (unless it takes them under), and Drifters spawn on the tears", () -> {
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "drifter_rider"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            io.github.rowena151.endoverhaul.entity.VoidDrifter d = null;
            try {
                BlockPos top = null;
                for (int k = 0; k < 16 && top == null; k++) {
                    int x = 120000 + k * 37, z = 120000;
                    end.getChunk(x >> 4, z >> 4);
                    top = io.github.rowena151.endoverhaul.entity.DrifterSpawner.surface(end, x, z);
                }
                require(top != null, "found no open void-tear ocean");
                // The spawner tries 12 to 48 blocks out: load the chunks around for it.
                for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) end.getChunk((top.getX() >> 4) + cx, (top.getZ() >> 4) + cz);
                fp.teleportTo(end, top.getX() + 0.5, top.getY() + 3, top.getZ() + 0.5, 0, 0);
                fp.hasChangedDimension(); // the client's acknowledgement: until then the tears leave a player alone
                d = io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get().create(end);
                d.setLarge(true);
                d.moveTo(top.getX() + 0.5, top.getY() + 0.5, top.getZ() + 0.5, 0, 0);
                end.addFreshEntity(d);
                require(fp.startRiding(d, true), "could not mount the Drifter");
                // Both the rider and the mount touch the tears: neither carries the rider home.
                end.getBlockState(top).entityInside(end, top, fp);
                end.getBlockState(top).entityInside(end, top, d);
                server.managedBlock(() -> server.getPendingTasksCount() == 0); // a trip home waits in the queue
                require(fp.level() == end && fp.getVehicle() == d, "the tears carried a Drifter's rider to " + fp.level().dimension().location());
                // A rider on a mount that rides the Drifter is kept too.
                var pig = net.minecraft.world.entity.EntityType.PIG.create(end);
                pig.moveTo(d.getX(), d.getY() + 1, d.getZ(), 0, 0);
                end.addFreshEntity(pig);
                fp.stopRiding();
                require(pig.startRiding(d, true) && fp.startRiding(pig, true), "could not stack a pig on the Drifter");
                end.getBlockState(top).entityInside(end, top, pig);
                end.getBlockState(top).entityInside(end, top, fp);
                server.managedBlock(() -> server.getPendingTasksCount() == 0); // a trip home waits in the queue
                require(fp.level() == end, "the tears carried home a rider whose mount rides a Drifter");
                fp.stopRiding();
                pig.discard();
                require(fp.startRiding(d, true), "could not remount the Drifter");
                io.github.rowena151.endoverhaul.entity.VoidDrifter spawned = null;
                for (int i = 0; i < 64 && spawned == null; i++) spawned = io.github.rowena151.endoverhaul.entity.DrifterSpawner.trySpawnNear(end, fp, false);
                require(spawned != null, "64 spawn attempts on the tears made no Drifter");
                require(!Double.isNaN(spawned.tearsSurface()), "a Drifter spawned off the tears at " + spawned.blockPosition());
                require(!spawned.shouldBeSaved(), "a wild Drifter would be saved with its chunk");
                spawned.discard();
                // Off the Drifter, the tears take the player home as before.
                fp.stopRiding();
                end.getBlockState(top).entityInside(end, top, fp);
                server.managedBlock(() -> server.getPendingTasksCount() == 0 || fp.level() != end);
                require(fp.level() != end, "a dismounted player in the tears stayed in the End");
                // Back on the Drifter, but taken under: the tears spare a rider on its back, not one below the surface.
                fp.teleportTo(end, top.getX() + 0.5, top.getY() + 3, top.getZ() + 0.5, 0, 0);
                fp.hasChangedDimension();
                require(fp.level() == end && fp.startRiding(d, true), "could not remount the Drifter after coming back");
                // The sea is shallow over its floor: a Drifter 3 down has its rider's head under the surface.
                d.setPos(top.getX() + 0.5, top.getY() - 3, top.getZ() + 0.5);
                fp.setPos(d.getX(), d.getY() + 1, d.getZ());
                require(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.submerged(fp), "a rider 2 blocks under the tears is not submerged");
                end.getBlockState(top.below(2)).entityInside(end, top.below(2), d); // the mount's touch is the one the server sees
                server.managedBlock(() -> server.getPendingTasksCount() == 0 || fp.level() != end);
                require(fp.level() != end, "a rider taken under the tears on a Drifter stayed in the End");
            } finally {
                if (d != null) d.discard();
                server.getPlayerList().remove(fp);
            }
        }));
        add.accept(new Check("Breath Grazers spawn in herds over the land of an active domain, ethereal", () -> {
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "grazer_watcher"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            java.util.List<io.github.rowena151.endoverhaul.entity.BreathGrazer> all = new java.util.ArrayList<>();
            try {
                var gl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
                var gc = gl.cluster(0, 0);
                int ge = gl.settings().endScale();
                // The Eyrie's island: land for certain, inside the domain, but out of the perch's lifeless breath zone.
                int[] spot = eyrieLifeSpot(server, end, gc, ge);
                int x = spot[0], z = spot[1];
                for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
                fp.teleportTo(end, x + 0.5, 120, z + 0.5, 0, 0);
                require(io.github.rowena151.endoverhaul.domain.Domains.activeAt(end, x, z) != null, "the spot is not in an active domain");
                for (int i = 0; i < 64 && all.isEmpty(); i++) all.addAll(io.github.rowena151.endoverhaul.entity.GrazerSpawner.trySpawnNear(end, fp, false));
                require(!all.isEmpty(), "64 attempts in an active domain made no Grazer");
                for (var g : all) {
                    require(!g.shouldBeSaved(), "a wild Grazer would be saved");
                    int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, g.getBlockX(), g.getBlockZ());
                    require(g.getY() > ground && g.getY() < ground + 12, "a Grazer spawned at y " + g.getY() + ", ground " + ground);
                }
            } finally {
                all.forEach(net.minecraft.world.entity.Entity::discard);
                if (server.getPlayerList().getPlayer(fp.getUUID()) != null) server.getPlayerList().remove(fp);
            }
        }));
        add.accept(new Check("a wild Elder Wyrm carrying a rider climbs to the breath layer, where it can be tamed", () -> {
            var gl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            int[] spot = eyrieLifeSpot(server, end, gl.cluster(0, 0), gl.settings().endScale());
            int x = spot[0], z = spot[1];
            for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
            var w = io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get().create(end);
            var rider = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(end);
            try {
                double from = top(end, x, z) + 15;
                w.moveTo(x + 0.5, from, z + 0.5, 0, 0);
                rider.moveTo(w.position());
                end.addFreshEntity(w);
                end.addFreshEntity(rider);
                require(rider.startRiding(w, true), "nothing could ride it");
                int t = 0;
                while (t < 6000 && !w.inBreath(end)) {
                    w.tick();
                    t++;
                }
                EndOverhaul.LOGGER.info("SMOKE Elder Wyrm carried its rider from y {} to {} in {} ticks", from, w.getY(), t);
                require(w.inBreath(end), "after " + t + " ticks it is at y " + w.getY() + " (from " + from + "), the layer at " + io.github.rowena151.endoverhaul.domain.Domains.cloudHeight(end));
            } finally {
                rider.discard();
                w.discard();
            }
        }));
        add.accept(new Check("Domain Coral grows in patches on the End Stone around the Eyrie", () -> {
            var gl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            var gc = gl.cluster(0, 0);
            int ge = gl.settings().endScale();
            int x0 = gc.centerX() * ge, z0 = gc.centerZ() * ge;
            int coral = 0, patches = 0;
            var block = io.github.rowena151.endoverhaul.registry.ModCoral.DOMAIN_CORAL.get();
            for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) {
                var ch = end.getChunk((x0 >> 4) + cx, (z0 >> 4) + cz);
                int before = coral;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                    var at = new BlockPos(ch.getPos().getMinBlockX() + x, y, ch.getPos().getMinBlockZ() + z);
                    if (ch.getBlockState(at).is(block)) {
                        coral++;
                        require(end.getBlockState(at.below()).is(net.minecraft.world.level.block.Blocks.END_STONE), "coral off End Stone at " + at);
                    }
                }
                if (coral > before) patches++;
            }
            require(patches >= 3, "only " + patches + " coral patches (" + coral + " coral) in the 81 chunks around the Eyrie");
        }));
        add.accept(new Check("Stabilised Chorus stands grown in its symmetric shape around the Eyrie", () -> {
            var gl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            var gc = gl.cluster(0, 0);
            int ge = gl.settings().endScale();
            int x0 = gc.centerX() * ge, z0 = gc.centerZ() * ge;
            var flower = io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_FLOWER.get();
            var stem = io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_PLANT.get();
            int plants = 0;
            int trunk = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.stabilisedTrunk();
            // Round the Eyrie, reaching further north: the perch's breath zone to the south grows none (T13).
            for (int cx = -6; cx <= 6; cx++) for (int cz = -8; cz <= 4; cz++) {
                var ch = end.getChunk((x0 >> 4) + cx, (z0 >> 4) + cz);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                    var at = new BlockPos(ch.getPos().getMinBlockX() + x, top, ch.getPos().getMinBlockZ() + z);
                    // A ripe arm tip: count the plant by its north arm, and check that arm's crown has all four.
                    if (!end.getBlockState(at).is(flower)) continue;
                    BlockPos crown = at.below(2).south();
                    if (!end.getBlockState(crown).is(stem) || !end.getBlockState(crown.below(trunk)).is(stem)) continue;
                    for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
                        require(end.getBlockState(crown.relative(d).above(2)).is(flower), "a stabilised crown at " + crown + " lacks its " + d + " arm");
                    plants++;
                }
            }
            require(plants >= 1, "no grown Stabilised Chorus in the 169 chunks around the Eyrie");
        }));
        add.accept(new Check("A large amethyst-cored chorus tree stands in the living domain's Chorus Grove: a Chorus Pith trunk round an amethyst geode", () -> {
            var gc = l.cluster(0, 0);
            int x0 = gc.centerX() * e, z0 = gc.centerZ() * e;
            var pith = io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get();
            int looked = 0;
            BlockPos found = null;
            // Only chunks in a Grove's pocket, nearest the Eyrie first (the coral check has loaded most of them).
            search:
            for (int ring = 0; ring <= 64; ring++) // out past the Eyrie's own Wastes to the Grove's pockets (V1-D)
                for (int cx = -ring; cx <= ring; cx++) for (int cz = -ring; cz <= ring; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) != ring) continue;
                    int ccx = (x0 >> 4) + cx, ccz = (z0 >> 4) + cz;
                    if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.groveDepth(l, ccx * 16 + 8.0, ccz * 16 + 8.0) <= 0) continue;
                    if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.breathDepth(end.getSeed(), ccx * 16 + 8.5, ccz * 16 + 8.5) > 0) continue; // the perch's breath zone grows none (T13)
                    var ch = end.getChunk(ccx, ccz);
                    // A tree needs dry island ground: a chunk under the void-tear sea or over the void grows none, so
                    // it is not counted. Most trees are slim, with no geode (slimShare), so look at enough dry chunks.
                    int dry = 0;
                    for (int x = 4; x < 12; x++) for (int z = 4; z < 12; z++) {
                        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                        var ground = new BlockPos(ch.getPos().getMinBlockX() + x, top, ch.getPos().getMinBlockZ() + z);
                        if (top > end.getMinBuildHeight() + 1 && ch.getFluidState(ground).isEmpty() && ch.getFluidState(ground.below()).isEmpty()) dry++;
                    }
                    if (dry < 32) continue;
                    if (looked++ >= 80) break search;
                    // A trunk stands anywhere in its chunk; its geode's cluster sits two above the base.
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                        for (int y = top; y > top - 48 && y > end.getMinBuildHeight(); y--) {
                            var at = new BlockPos(ch.getPos().getMinBlockX() + x, y, ch.getPos().getMinBlockZ() + z);
                            if (!ch.getBlockState(at).is(net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER)) continue;
                            boolean sealed = ch.getBlockState(at.below()).is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK), budding = false;
                            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                                // The great tree's trunk: Pith (or Budding Amethyst) on every side of the hollow.
                                var wall = end.getBlockState(at.relative(d));
                                sealed &= wall.is(pith) || wall.is(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST);
                                budding |= end.getBlockState(at.relative(d)).is(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST);
                            }
                            if (!sealed) continue;
                            // An Elder Pith has a geode too, but its limbs are whole Pith logs: its own check covers it.
                            int[] elder = io.github.rowena151.endoverhaul.chorus.ElderPith.site(l, ccx, ccz);
                            if (elder != null && elder[0] == at.getX() && elder[1] == at.getZ()) continue;
                            require(budding, "the chorus tree at " + at + " has no Budding Amethyst beside its geode's cluster");
                            found = at;
                            break search;
                        }
                    }
                }
            require(found != null, "no large chorus tree in the first " + looked + " dry tree chunks round the Eyrie");
            // World gen sends no shape updates, so the tree itself must have set every limb's arms.
            int limbs = 0;
            for (BlockPos q : BlockPos.betweenClosed(found.offset(-8, 4, -8), found.offset(8, 24, 8))) {
                var limb = end.getBlockState(q);
                if (!(limb.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.PithLimbBlock)) continue;
                limbs++;
                require(limb == io.github.rowena151.endoverhaul.chorus.PithLimbBlock.joined(end, q, limb), "the Pith Limb at " + q.toShortString() + " is missing an arm: " + limb);
            }
            require(limbs > 0, "the chorus tree at " + found + " has no Pith Limbs");
            EndOverhaul.LOGGER.info("SMOKE Large chorus tree with its geode at {} ({} tree chunks looked at, {} limbs)", found, looked, limbs);
        }));
        add.accept(new Check("Chorus Grove rework: an Elder Pith stands over a pocket, and a Wyrm Clutch's brood eggs hold life on a domain's rim", () -> {
            var gc = l.cluster(0, 0);
            int x0 = gc.centerX() * e, z0 = gc.centerZ() * e;
            BlockPos elder = null;
            int sites = 0;
            StringBuilder elderWhy = new StringBuilder();
            search:
            for (int ring = 0; ring <= 96; ring++)
                for (int cx = -ring; cx <= ring; cx++) for (int cz = -ring; cz <= ring; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) != ring) continue;
                    int[] site = io.github.rowena151.endoverhaul.chorus.ElderPith.site(l, (x0 >> 4) + cx, (z0 >> 4) + cz);
                    if (site == null) continue;
                    if (sites++ >= 8) break search;
                    var ch = end.getChunk(site[0] >> 4, site[1] >> 4);
                    int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, site[0] & 15, site[1] & 15);
                    // why a site grew none (in the failure message): ElderPith.place's own conditions, read back
                    if (elderWhy.length() < 1500) {
                        int g = ch.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, site[0] & 15, site[1] & 15);
                        elderWhy.append(" [").append(site[0]).append(',').append(site[1]).append(" top ").append(top).append(' ')
                                .append(end.getBlockState(new BlockPos(site[0], top, site[1])).getBlock().builtInRegistryHolder().key().location().getPath())
                                .append(" wg ").append(g).append(" biome ").append(end.getBiome(new BlockPos(site[0], top, site[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?"))
                                .append(io.github.rowena151.endoverhaul.worldgen.EyrieGen.inSpire(end.getSeed(), site[0], site[1], 10) ? " inSpire" : "")
                                .append(io.github.rowena151.endoverhaul.worldgen.EyrieGen.clearForChorus(end.getSeed(), site[0], site[1], 10) ? "" : " breath")
                                .append(" zone ").append(io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, site[0], site[1]));
                        if (top > 0)
                            for (int y = top + 3; y >= top - 4; y--) {
                                var b = end.getBlockState(new BlockPos(site[0], y, site[1]));
                                elderWhy.append(' ').append(y).append('=').append(b.isAir() ? "air" : b.getBlock().builtInRegistryHolder().key().location().getPath());
                            }
                        elderWhy.append(']');
                    }
                    for (int y = top; y > top - 12; y--) {
                        BlockPos at = new BlockPos(site[0], y, site[1]);
                        if (io.github.rowena151.endoverhaul.entity.WyrmNests.isCrown(end, at) && io.github.rowena151.endoverhaul.entity.WyrmNests.isElderCrown(end, at)) {
                            elder = at;
                            break search;
                        }
                    }
                }
            require(elder != null, "no Elder Pith grew at any of the first " + sites + " Elder sites round the Eyrie:" + elderWhy);
            EndOverhaul.LOGGER.info("SMOKE Elder Pith crown at {} ({} sites looked at)", elder, sites);
            var cs = io.github.rowena151.endoverhaul.config.GroveConfig.clutchSites();
            int looked = 0;
            var clutches = new java.util.ArrayList<io.github.rowena151.endoverhaul.lattice.ClutchSites.Site>();
            int ci0 = io.github.rowena151.endoverhaul.lattice.ClutchSites.cell(x0, cs.spacing()), cj0 = io.github.rowena151.endoverhaul.lattice.ClutchSites.cell(z0, cs.spacing());
            search2:
            for (int ring = 0; ring <= 12; ring++)
                for (int i = -ring; i <= ring; i++) for (int j = -ring; j <= ring; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != ring) continue;
                    var site = io.github.rowena151.endoverhaul.lattice.ClutchSites.inCell(l, ci0 + i, cj0 + j, cs);
                    if (site == null) continue;
                    if (looked++ >= 30) break search2;
                    end.getChunk(site.x() >> 4, site.z() >> 4);
                    io.github.rowena151.endoverhaul.chorus.WyrmClutches.clear();
                    if (io.github.rowena151.endoverhaul.chorus.WyrmClutches.eggs(end, site) > 0) {
                        clutches.add(site);
                        if (clutches.size() == 4) break search2;
                    }
                }
            require(!clutches.isEmpty(), "no Wyrm Clutch with brood eggs at the first " + looked + " clutch sites");
            // On crowded or uneven ground little of a bed fits, so several are judged together.
            var beds = new java.util.ArrayList<String>();
            int poor = 0, most = 0;
            for (var clutch : clutches) {
                double life = io.github.rowena151.endoverhaul.domain.Domains.life(end, clutch.x() + 10.5, clutch.z() + 0.5);
                require(life >= io.github.rowena151.endoverhaul.config.GroveConfig.clutchLife() - 1e-9, "a clutch's ground has life " + life);
                BlockPos nest = io.github.rowena151.endoverhaul.chorus.WyrmClutches.find(end, clutch);
                int bed = 0;
                for (BlockPos q : BlockPos.betweenClosed(nest.offset(-11, -6, -11), nest.offset(11, 5, 11)))
                    if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get()) && end.getBlockState(q.above()).isAir()) bed++;
                beds.add(bed + " blocks at " + nest.toShortString());
                if (bed < 15) poor++;
                most = Math.max(most, bed);
            }
            EndOverhaul.LOGGER.info("SMOKE Wyrm Clutches with brood eggs, and how much of their beds shows: {} ({} sites looked at)", beds, looked);
            require(most >= (clutches.size() > 1 ? 25 : 15) && poor * 2 <= clutches.size(), "the clutches lie in no Wyrms' beds: " + beds);
        }));
        add.accept(new Check("Chorus Nests with Crawlers inside hang on chorus in the living domain's Chorus Grove", () -> {
            var gc = l.cluster(0, 0);
            int x0 = gc.centerX() * e, z0 = gc.centerZ() * e;
            int looked = 0;
            BlockPos found = null, trunk = null;
            search:
            for (int ring = 0; ring <= 64; ring++) // out past the Eyrie's own Wastes to the Grove's pockets
                for (int cx = -ring; cx <= ring; cx++) for (int cz = -ring; cz <= ring; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) != ring) continue;
                    int ccx = (x0 >> 4) + cx, ccz = (z0 >> 4) + cz;
                    if (!io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.rollsNest(l.seed(), l, ccx, ccz)) continue;
                    if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, ccx * 16 + 8.5, ccz * 16 + 8.5)
                            != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.GROVE) continue;
                    if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.breathDepth(end.getSeed(), ccx * 16 + 8.5, ccz * 16 + 8.5) > 0) continue; // the perch's breath zone grows none (T13)
                    if (looked++ >= 80) break search; // about one in thirteen has one by some Eyries (2026-12-25)
                    var ch = end.getChunk(ccx, ccz);
                    for (var be : ch.getBlockEntities().values())
                        if (be instanceof io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity nest && nest.natural()) {
                            require(nest.occupants() >= 1, "a Chorus Nest at " + be.getBlockPos() + " has no Crawlers");
                            if (end.getBlockState(be.getBlockPos()).getValue(io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.STALK)
                                    == io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.Stalk.NONE) {
                                // A nest in a pith trunk's hollow (ChorusNestFeature.inTrunk): pith above and below, a side
                                // out of the trunk (air when the tree grew; later chorus may have grown into it). Valid, but
                                // not the offshoot this check looks for.
                                var pith = io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get();
                                boolean open = false;
                                for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) open |= !end.getBlockState(be.getBlockPos().relative(d)).is(pith);
                                require(end.getBlockState(be.getBlockPos().above()).is(pith) && end.getBlockState(be.getBlockPos().below()).is(pith) && open,
                                        "a stalkless Chorus Nest at " + be.getBlockPos() + " is in no pith trunk's hollow");
                                trunk = be.getBlockPos();
                                continue;
                            }
                            boolean onChorus = false;
                            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
                                onChorus |= end.getBlockState(be.getBlockPos().relative(d)).getBlock() instanceof net.minecraft.world.level.block.ChorusPlantBlock;
                            require(onChorus, "a Chorus Nest at " + be.getBlockPos() + " hangs on no chorus stem");
                            var hung = end.getBlockState(be.getBlockPos()).getValue(io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock.STALK).dir();
                            require(hung != null && end.getBlockState(be.getBlockPos().relative(hung)).getBlock() instanceof net.minecraft.world.level.block.ChorusPlantBlock
                                    && end.getBlockState(be.getBlockPos().relative(hung)).canSurvive(end, be.getBlockPos().relative(hung)),
                                    "a Chorus Nest at " + be.getBlockPos() + " is no offshoot of a chorus stem (stalk " + hung + ")");
                            require(end.getBlockState(be.getBlockPos().below()).isAir(), "a Chorus Nest at " + be.getBlockPos() + " sits on the ground");
                            found = be.getBlockPos();
                            break search;
                        }
                }
            require(found != null, "no Chorus Nest in the first " + looked + " nest chunks of the Grove round the Eyrie");
            EndOverhaul.LOGGER.info("SMOKE Chorus Nest at {} ({} nest chunks looked at; last trunk-hollow nest passed on the way: {})", found, looked, trunk);
        }));
        add.accept(new Check("Wyrms spawn at mid-height over the land of an active domain, ethereal", () -> {
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "wyrm_watcher"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            java.util.List<io.github.rowena151.endoverhaul.entity.Wyrm> all = new java.util.ArrayList<>();
            try {
                var gl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
                var gc = gl.cluster(0, 0);
                int ge = gl.settings().endScale();
                int[] spot = eyrieLifeSpot(server, end, gc, ge);
                int x = spot[0], z = spot[1];
                for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz);
                fp.teleportTo(end, x + 0.5, 120, z + 0.5, 0, 0);
                for (int i = 0; i < 64 && all.isEmpty(); i++) all.addAll(io.github.rowena151.endoverhaul.entity.WyrmSpawner.trySpawnNear(end, fp, false));
                require(!all.isEmpty(), "64 attempts in an active domain made no Wyrm");
                for (var w : all) {
                    require(!w.shouldBeSaved(), "a wild Wyrm would be saved");
                    int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, w.getBlockX(), w.getBlockZ());
                    // Its height is measured over its own column (not the spawn column's), so the configured band holds.
                    int lo = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wyrmHeightMin(), hi = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wyrmHeightMax();
                    require(w.getY() >= ground + lo && w.getY() <= ground + hi, "a Wyrm spawned at y " + w.getY() + ", ground " + ground + " (band +" + lo + "..+" + hi + ")");
                }
            } finally {
                all.forEach(net.minecraft.world.entity.Entity::discard);
                server.getPlayerList().remove(fp);
            }
        }));
        add.accept(new Check("A Rift Gate pair tuned with an Echo Shard opens a private void room of its own, one per tuned pair", () -> {
            var dl = server.getLevel(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_LATTICE);
            require(dl != null, "no Dead Lattice dimension");
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pocket_keeper"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            java.util.UUID[] ids = new java.util.UUID[2];
            BlockPos[][] halves = new BlockPos[2][2];
            try {
                for (int k = 0; k < 2; k++) {
                    java.util.UUID id = java.util.UUID.randomUUID();
                    ids[k] = id;
                    BlockPos a = new BlockPos(40 + k * 8, 150, 40), b = new BlockPos(40 + k * 8, 150, 60);
                    halves[k] = new BlockPos[] {a, b};
                    end.getChunk(a);
                    end.getChunk(b);
                    var t = io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> n.create(id, io.github.rowena151.endoverhaul.rift.RiftRegistry.place(end, a)));
                    io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> n.place(t, io.github.rowena151.endoverhaul.rift.RiftRegistry.place(end, b)));
                    io.github.rowena151.endoverhaul.rift.RiftGates.setHalf(end, a, id, 0, 0, false);
                    io.github.rowena151.endoverhaul.rift.RiftGates.setHalf(end, b, id, 1, 0, false);
                }
                // Untuned, a pearl at the half goes to its partner as ever.
                fp.teleportTo(end, 40.5, 151, 38.5, 0, 0);
                require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, halves[0][0], fp) && fp.level() == end && fp.getZ() > 55, "an untuned pair did not carry the traveller to its partner");
                // Tuned with an Echo Shard (the fork's material table), each pair opens its own pocket.
                String dead = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftTuning().get("minecraft:echo_shard");
                require(io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM.equals(dead), "an Echo Shard tunes to " + dead);
                for (var id : ids) io.github.rowena151.endoverhaul.rift.RiftRegistry.edit(server, n -> n.tune(id, dead));
                int[] pocket = new int[2];
                int sp = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.pockets(server).spacing();
                for (int k = 0; k < 2; k++) {
                    fp.teleportTo(end, halves[k][1].getX() + 0.5, 151, halves[k][1].getZ() + 2.5, 0, 0);
                    require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, halves[k][1], fp), "the pearl at a tuned half went nowhere");
                    require(fp.level() == dl, "the traveller is in " + fp.level().dimension().location() + ", not the Dead Lattice");
                    pocket[k] = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.indexAt(fp.blockPosition(), sp);
                    BlockPos c = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.centre(pocket[k], sp);
                    require(dl.getBlockState(c).is(net.minecraft.world.level.block.Blocks.REINFORCED_DEEPSLATE), "no room at pocket " + pocket[k]);
                    require(dl.getBlockState(fp.blockPosition().below()).isSolid() && dl.getBlockState(fp.blockPosition()).isAir() && dl.getBlockState(fp.blockPosition().above()).isAir(),
                            "the traveller does not stand in the room: " + fp.blockPosition());
                    require(io.github.rowena151.endoverhaul.deadlattice.DeadLattice.sideAt(fp.blockPosition(), sp) == 1, "came in by side 1 but stands by side 0's door");
                    // Side 0's door leads to side 0's half.
                    BlockPos door = c.offset(0, 1, -(io.github.rowena151.endoverhaul.deadlattice.DeadLattice.LENGTH + 1));
                    require(dl.getBlockState(door).is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get()), "no door at " + door);
                    require(dl.getBlockState(door.north()).is(net.minecraft.world.level.block.Blocks.REINFORCED_DEEPSLATE), "nothing behind the door but the void");
                    // Walk into the doorway and stand there as a player would, ticking, until it lets them out.
                    fp.teleportTo(dl, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 180, 0);
                    fp.setPortalCooldown(0);
                    for (int t = 0; t < 200 && fp.level() == dl; t++) {
                        dl.getBlockState(fp.blockPosition()).entityInside(dl, fp.blockPosition(), fp);
                        fp.doTick();
                    }
                    require(fp.level() == end && fp.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(halves[k][0])) < 3,
                            "the side 0 door let the traveller out at " + fp.position() + " in " + fp.level().dimension().location() + ", not by " + halves[k][0]);
                }
                require(pocket[0] != pocket[1], "two tuned pairs share pocket " + pocket[0]);
                // Going in again, by either half, is the same room.
                fp.teleportTo(end, halves[0][0].getX() + 0.5, 151, halves[0][0].getZ() - 1.5, 0, 0);
                require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, halves[0][0], fp) && fp.level() == dl
                        && io.github.rowena151.endoverhaul.deadlattice.DeadLattice.indexAt(fp.blockPosition(), sp) == pocket[0], "the first pair's other half opened a different room");
                // Shifting down by Phase from a pocket lands in the Overworld under where the traveller came in (End-tier).
                fp.setShiftKeyDown(true);
                require(io.github.rowena151.endoverhaul.effect.DimensionalPhaseEffect.shift(dl, fp, -1, 1.0), "Phase fizzled in a pocket");
                server.managedBlock(() -> server.getPendingTasksCount() == 0 || fp.level() == ow);
                require(fp.level() == ow, "Phase from a pocket did not reach the Overworld: " + fp.level().dimension().location());
                EndOverhaul.LOGGER.info("SMOKE Dead Lattice pockets {} and {}; Phase out landed at {}", pocket[0], pocket[1], fp.blockPosition());
            } finally {
                server.getPlayerList().remove(fp);
                for (var hs : halves) for (var h : hs) if (h != null) end.removeBlock(h, false);
            }
        }));
        add.accept(new Check("An Ancient City has the First's small frame in its lower hall; it leads to the city's own cold room and back", () -> {
            var dl = server.getLevel(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_LATTICE);
            var reg = ow.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var city = reg.getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.ANCIENT_CITY);
            var found = ow.getChunkSource().getGenerator().findNearestMapStructure(ow, net.minecraft.core.HolderSet.direct(city), BlockPos.ZERO, 100, false);
            require(found != null, "no Ancient City within 100 chunks");
            BlockPos start = found.getFirst();
            BlockPos portal = null;
            for (int cx = -4; cx <= 4 && portal == null; cx++)
                for (int cz = -4; cz <= 4 && portal == null; cz++) {
                    var ch = ow.getChunk((start.getX() >> 4) + cx, (start.getZ() >> 4) + cz);
                    var pos = new BlockPos.MutableBlockPos();
                    for (int x = 0; x < 16 && portal == null; x++)
                        for (int z = 0; z < 16 && portal == null; z++)
                            for (int y = -60; y < 0; y++) {
                                pos.set(ch.getPos().getMinBlockX() + x, y, ch.getPos().getMinBlockZ() + z);
                                if (ch.getBlockState(pos).is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get())) {
                                    portal = pos.immutable();
                                    break;
                                }
                            }
                }
            require(portal != null, "no First frame in the Ancient City at " + start);
            require(ow.getBlockState(portal.above()).is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get())
                    && ow.getBlockState(portal.below()).is(net.minecraft.world.level.block.Blocks.REINFORCED_DEEPSLATE), "the frame at " + portal + " is not whole");
            if (net.neoforged.fml.ModList.get().isLoaded("mr_dungeons_andtavernsancientcityoverhaul"))
                require(BlockPos.betweenClosedStream(portal.offset(-3, -1, -3), portal.offset(3, 2, 3)).anyMatch(q -> ow.getBlockState(q).is(net.minecraft.world.level.block.Blocks.CHEST)),
                        "the frame at " + portal + " took the loot chest Dungeons and Taverns keeps in the bay");
            // The bay's lamp post and its target still stand beside it (vanilla's contraption is left alone).
            boolean lamp = false, target = false;
            for (BlockPos q : BlockPos.betweenClosed(portal.offset(-3, -2, -3), portal.offset(3, 3, 3))) {
                lamp |= ow.getBlockState(q).is(net.minecraft.world.level.block.Blocks.REDSTONE_LAMP);
                target |= ow.getBlockState(q).is(net.minecraft.world.level.block.Blocks.TARGET);
            }
            require(lamp && target, "the frame broke the bay's lamp post (lamp " + lamp + ", target " + target + ")");
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "city_wanderer"), false);
            var fp = new net.minecraft.server.level.ServerPlayer(server, ow, cookie.gameProfile(), cookie.clientInformation());
            var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(conn);
            server.getPlayerList().placeNewPlayer(conn, fp, cookie);
            try {
                fp.teleportTo(ow, portal.getX() + 0.5, portal.getY(), portal.getZ() + 0.5, 0, 0);
                var in = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.enterCity(ow, fp, portal);
                require(in != null, "the frame leads nowhere");
                fp.changeDimension(in);
                require(fp.level() == dl, "the wanderer is in " + fp.level().dimension().location());
                int sp = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.pockets(server).spacing();
                int idx = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.indexAt(fp.blockPosition(), sp);
                BlockPos c = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.centre(idx, sp);
                require(dl.getBlockState(c.offset(0, 1, io.github.rowena151.endoverhaul.deadlattice.DeadLattice.LENGTH - 1)).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get()), "the city room has no vault");
                require(dl.getBlockEntity(c.offset(0, 1, io.github.rowena151.endoverhaul.deadlattice.DeadLattice.LENGTH - 1)) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity,
                        "the city room's vault has no loot holder");
                require(!dl.getBlockState(c.offset(0, 1, io.github.rowena151.endoverhaul.deadlattice.DeadLattice.LENGTH + 1)).is(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get()),
                        "a city room has a second door");
                // Walk out through its one door: back at the city's frame.
                BlockPos door = c.offset(0, 1, -(io.github.rowena151.endoverhaul.deadlattice.DeadLattice.LENGTH + 1));
                fp.teleportTo(dl, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 180, 0);
                fp.setPortalCooldown(0);
                for (int t = 0; t < 200 && fp.level() == dl; t++) {
                    dl.getBlockState(fp.blockPosition()).entityInside(dl, fp.blockPosition(), fp);
                    fp.doTick();
                }
                require(fp.level() == ow && fp.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(portal)) < 3,
                        "the door let the wanderer out at " + fp.position() + " in " + fp.level().dimension().location() + ", not by the frame at " + portal);
                // The same frame is the same room; and Phase down from it lands in the Overworld above the city.
                var again = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.enterCity(ow, fp, portal.above());
                fp.changeDimension(again);
                require(io.github.rowena151.endoverhaul.deadlattice.DeadLattice.indexAt(fp.blockPosition(), sp) == idx, "the frame opened a different room the second time");
                require(io.github.rowena151.endoverhaul.effect.DimensionalPhaseEffect.shift(dl, fp, -1, 1.0), "Phase fizzled in a city room");
                server.managedBlock(() -> server.getPendingTasksCount() == 0 || fp.level() == ow);
                require(fp.level() == ow && Math.abs(fp.getX() - portal.getX()) < 4 && Math.abs(fp.getZ() - portal.getZ()) < 4,
                        "Phase from a city room landed at " + fp.position() + " in " + fp.level().dimension().location() + ", not by the city at " + portal);
                EndOverhaul.LOGGER.info("SMOKE First frame at {} (city start {}), room {}; Phase out at {}", portal, start, idx, fp.blockPosition());
            } finally {
                server.getPlayerList().remove(fp);
            }
        }));
        add.accept(new Check("the terrain and biome rules know where this world's structure sets put End Cities and Ender Relays", () -> {
            var sets = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
            var state = end.getChunkSource().getGeneratorState();
            var cities = sets.getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructureSets.END_CITIES);
            var relays = sets.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE_SET, EndOverhaul.id("ender_relay")));
            var at = new java.util.Random(11);
            int nearCity = 0, nearRelay = 0;
            for (int i = 0; i < 3000; i++) {
                int cx = at.nextInt(20000) - 10000, cz = at.nextInt(20000) - 10000;
                boolean city = state.hasStructureChunkInRange(cities, cx, cz, 3), relay = state.hasStructureChunkInRange(relays, cx, cz, 2);
                require(city == io.github.rowena151.endoverhaul.worldgen.StructureSpots.nearEndCity(l.seed(), cx, cz, 3), "End City near chunk " + cx + "," + cz + ": " + city + ", the rules say otherwise");
                // a relay's own exclusion zone can only take spots away
                require(!relay || io.github.rowena151.endoverhaul.worldgen.StructureSpots.nearRelay(l.seed(), cx, cz, 2), "an Ender Relay near chunk " + cx + "," + cz + " the rules don't know");
                if (city) nearCity++;
                if (relay) nearRelay++;
            }
            require(nearCity > 0 && nearRelay > 0, "no End City or no Ender Relay near any of 3000 chunks: " + nearCity + ", " + nearRelay);
        }));
        add.accept(new Check("End biomes follow noise and rules: Wastes most, Grove, Shelf and Kelp Forest patches anywhere (never a whole domain), Margin round First sites", () -> {
            int es = l.settings().endScale();
            // The biome source agrees with the rules wherever it is asked (away from a zone's edges).
            var gen = end.getChunkSource().getGenerator();
            var sampler = end.getChunkSource().randomState().sampler();
            var rnd0 = new java.util.Random(3);
            int agree = 0, asked = 0;
            StringBuilder off = new StringBuilder();
            int[] zones = new int[io.github.rowena151.endoverhaul.lattice.EndZones.Zone.values().length];
            for (int i = 0; i < 4000; i++) {
                int x = rnd0.nextInt(400000) - 200000, z = rnd0.nextInt(400000) - 200000;
                var zone = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, (x & ~3) + 2, (z & ~3) + 2);
                zones[zone.ordinal()]++;
                if (i % 10 != 0) continue;
                asked++;
                String b = gen.getBiomeSource().getNoiseBiome(x >> 2, 16, z >> 2, sampler).unwrapKey().map(k -> k.location().getPath()).orElse("?");
                String want = switch (zone) {
                    case GROVE -> "chorus_grove";
                    case MARGIN -> "first_margin";
                    case WASTES -> "end_wastes";
                    case SHELF -> "crystal_shelf";
                    case DEEP -> "void_kelp_forest";
                    case RIBBON -> "ribbons";
                    case OBSIDIAN -> "obsidian_wastes";
                    case MUSHROOM -> "duskcap_forest";
                    case INVERTED -> "inverted_shelf";
                    case FEN -> "breath_fen";
                };
                // over a cave biome's way in the cave is the biome, up to the open sky
                if (b.equals(want) || io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.roofsMouth(l, x, z, 0)
                        && io.github.rowena151.endoverhaul.config.UnderConfig.caveKinds().stream().anyMatch(k -> k.id().endsWith(":" + b))) agree++;
                else off.append(' ').append(b).append(" for ").append(want).append(" at ").append(x).append(' ').append(z);
            }
            EndOverhaul.LOGGER.info("SMOKE biome shares over 4000 random columns (Grove, Margin, Wastes, Shelf, Kelp, Ribbon, Obsidian, Mushroom, Inverted, Fen): {}", java.util.Arrays.toString(zones));
            require(agree == asked, "the biome source disagrees with the rules at " + (asked - agree) + " of " + asked + " columns:" + off);
            require(zones[2] > zones[0] && zones[2] > zones[3] && zones[2] > zones[4] && zones[2] > zones[1], "End Wastes is not the commonest biome: " + java.util.Arrays.toString(zones));
            require(zones[0] > 0 && zones[3] > 0 && zones[4] > 0, "a biome never turns up: " + java.util.Arrays.toString(zones));
            // Every Eyrie and its arrival stay End Wastes, the vanilla look.
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++) {
                    var c = l.cluster(i, j);
                    require(io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, c.centerX() * es + 20, c.centerZ() * es - 30) == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.WASTES,
                            "the Eyrie of cluster " + i + "," + j + " is not End Wastes");
                }
            // Grove pockets (Dec 21: biomes anywhere): part of the spawn domain, never all of it, and out past it too.
            var c = l.cluster(0, 0);
            int inner = 0, innerGrove = 0, beyond = 0, beyondGrove = 0;
            for (int i = 0; i < 3000; i++) {
                double a = rnd0.nextDouble() * Math.PI * 2, f = 0.1 + rnd0.nextDouble() * 2.9;
                double ox = c.centerX() + Math.cos(a) * f * c.domainRadius(), oz = c.centerZ() + Math.sin(a) * f * c.domainRadius();
                if (io.github.rowena151.endoverhaul.lattice.EndZones.nearEyrie(l, ox * es, oz * es, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.biomeRules().eyrieClear())) continue;
                boolean grove = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, ox * es, oz * es) == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.GROVE;
                if (l.domainAt(ox, oz).isPresent()) {
                    inner++;
                    if (grove) innerGrove++;
                } else {
                    beyond++;
                    if (grove) beyondGrove++;
                }
            }
            double innerShare = innerGrove / (double) Math.max(1, inner), beyondShare = beyondGrove / (double) Math.max(1, beyond);
            EndOverhaul.LOGGER.info("SMOKE Grove share round the spawn cluster: {} in a domain, {} out past it", innerShare, beyondShare);
            require(innerGrove > 0 && beyondGrove > 0, "Grove pockets lie only " + (innerGrove > 0 ? "in" : "out past") + " the domains (" + innerShare + " in, " + beyondShare + " out)");
            require(innerShare < 0.5, "the Grove covers " + innerShare + " of the spawn domain (pockets, never the whole)");
            // The First Margin rings every standing First well, and the pure stand test agrees with the well set's own.
            int ringed = 0, sites = 0, kept = 0;
            for (int i = 0; i <= 120 && sites < 20; i += 3) // out toward the Wastes between clusters, where the First live
                for (int j = 0; j <= 120 && sites < 20; j += 3) {
                    var site = io.github.rowena151.endoverhaul.worldgen.FirstSites.wells(l).site(i, j);
                    if (site.isEmpty()) continue;
                    boolean pure = io.github.rowena151.endoverhaul.worldgen.FirstSites.stands(l.seed(), site.get());
                    require(pure == io.github.rowena151.endoverhaul.first.Wells.stands(end, site.get()),
                            "well " + site.get() + ": the biome layer says stands=" + pure + " but the well set's exclusion zone disagrees");
                    require(pure == io.github.rowena151.endoverhaul.worldgen.FirstSites.standing(l, i, j).isPresent(), "standing() disagrees at " + site.get());
                    if (!pure) {
                        kept++;
                        continue;
                    }
                    sites++;
                    if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, site.get().x() + 0.5, site.get().z() + 0.5)
                            == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.MARGIN) ringed++;
                }
            EndOverhaul.LOGGER.info("SMOKE First Margin: {} of {} standing wells ringed ({} kept off by End Cities)", ringed, sites, kept);
            require(sites > 0 && ringed == sites, ringed + " of " + sites + " First wells lie in a First Margin");
            java.util.List<String> seen = java.util.List.of(java.util.Arrays.toString(zones));
            // Tendrils hang under deep-Wastes islands.
            var rnd = new java.util.Random(7);
            int tendrils = 0, tried = 0;
            for (int i = 0; i < 4000 && tried < 24 && tendrils == 0; i++) {
                int x = rnd.nextInt(400000) - 200000, z = rnd.nextInt(400000) - 200000;
                if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x, z) != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.DEEP) continue;
                if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) < 20) continue;
                tried++;
                var ch = end.getChunk(x >> 4, z >> 4);
                for (BlockPos q : BlockPos.betweenClosed(ch.getPos().getMinBlockX(), end.getMinBuildHeight(), ch.getPos().getMinBlockZ(),
                        ch.getPos().getMaxBlockX(), 120, ch.getPos().getMaxBlockZ()))
                    if (ch.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModWorldgen.VOID_TENDRIL.get())) tendrils++;
            }
            require(tried > 0, "found no deep-Wastes island to look under");
            require(tendrils > 0, "no tendrils under " + tried + " deep-Wastes island chunks");
            EndOverhaul.LOGGER.info("SMOKE Biomes walking out: {}; {} tendril blocks found after {} island chunks", seen, tendrils, tried);
        }));
        add.accept(new Check("Young dragons (docs/20) settle on real islands at the rim of an old wild nest's domain, clear of every other dragon's", () -> {
            var reg = io.github.rowena151.endoverhaul.domain.DomainRegistry.get(end.getServer());
            int es = l.settings().endScale();
            long old = io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageStepTicks() * Math.max(1, io.github.rowena151.endoverhaul.config.YoungDragonConfig.ageSteps()) + 1;
            int nests = 0, settled = 0;
            for (int i = -2; i <= 2 && settled == 0; i++)
                for (int j = -2; j <= 2 && settled == 0; j++)
                    for (var w : l.cluster(i, j).wild()) {
                        if (settled > 0 || nests >= 6) break;
                        nests++;
                        var before = reg.peek(w.key());
                        long now = end.getGameTime();
                        reg.restore(w.key(), new io.github.rowena151.endoverhaul.domain.DomainRegistry.Entry(
                                io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, now - old - 10, now - old));
                        reg.clearBrood(w.key());
                        try {
                            var young = io.github.rowena151.endoverhaul.young.YoungDragons.settle(end, w);
                            EndOverhaul.LOGGER.info("SMOKE young dragons round {}: {}", w, young.size());
                            for (var y : young) {
                                settled++;
                                var d = y.domain();
                                double dist = w.distance(d.centerX(), d.centerZ());
                                require(dist >= w.radius() * 0.3 && dist <= w.radius() * 3.0, "young " + d + " settled " + dist + " from its nest");
                                for (var o : io.github.rowena151.endoverhaul.domain.Domains.around(l, d.centerX(), d.centerZ())) {
                                    if (o.key() == d.key() || o.key() == w.key()) continue;
                                    require(Math.hypot(o.centerX() - d.centerX(), o.centerZ() - d.centerZ()) >= d.radius() + o.radius(), "young " + d + " overlaps " + o);
                                }
                                // the island the noise promised is there once the chunk is made
                                int x = d.centerX() * es, z = d.centerZ() * es;
                                end.getChunk(x >> 4, z >> 4);
                                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                                BlockPos ground = io.github.rowena151.endoverhaul.young.YoungDragons.ground(end, new BlockPos(x, top, z));
                                require(ground != null, "no island under young " + d + " at " + x + " " + z + " (top " + top + ")");
                                require(d.equals(io.github.rowena151.endoverhaul.domain.Domains.at(end, x + 0.5, z + 0.5)), "the domain questions do not see young " + d);
                                require(io.github.rowena151.endoverhaul.domain.Domains.life(end, x + 0.5, z + 0.5) > 0.99, "no life at young " + d);
                            }
                        } finally {
                            for (var y : reg.youngOf(w.key())) reg.removeYoung(y.key());
                            reg.clearBrood(w.key());
                            reg.restore(w.key(), before != null ? before : new io.github.rowena151.endoverhaul.domain.DomainRegistry.Entry(
                                    io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE, end.getGameTime(), end.getGameTime()));
                        }
                    }
            require(nests > 0, "no wild nest near the origin");
            require(settled > 0, "no young dragon found an island round " + nests + " old wild nests");
        }));
        add.accept(new Check("The Obsidian Wastes and the Duskcap Forest (V1-I) turn up near spawn and grow their obsidian and their Duskcaps", () -> {
            var c0 = l.cluster(0, 0);
            int es = l.settings().endScale();
            double sx = c0.centerX() * es, sz = c0.centerZ() * es;
            var obsZone = io.github.rowena151.endoverhaul.lattice.EndZones.Zone.OBSIDIAN;
            var mushZone = io.github.rowena151.endoverhaul.lattice.EndZones.Zone.MUSHROOM;
            int[] obs = io.github.rowena151.endoverhaul.patchbiome.PatchSearch.nearest(l, sx, sz, obsZone, 16000, 20);
            int[] mush = io.github.rowena151.endoverhaul.patchbiome.PatchSearch.nearest(l, sx, sz, mushZone, 24000, 20, (x, z) -> BiomeLifeSmoke.dryLand(end, x, z) && BiomeLifeSmoke.unbuilt(end, x, z));
            require(obs != null, "no Obsidian Wastes island within 16000 End blocks of the spawn Eyrie");
            require(mush != null, "no Duskcap Forest island within 24000 End blocks of the spawn Eyrie");
            EndOverhaul.LOGGER.info("SMOKE nearest Obsidian Wastes island {} ({} blocks out), Duskcap Forest island {} ({} blocks out)",
                    java.util.Arrays.toString(obs), (int) Math.hypot(obs[0] - sx, obs[1] - sz), java.util.Arrays.toString(mush), (int) Math.hypot(mush[0] - sx, mush[1] - sz));
            String ob = end.getBiome(new BlockPos(obs[0], 64, obs[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?");
            String mb = end.getBiome(new BlockPos(mush[0], 64, mush[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?");
            require(ob.equals("obsidian_wastes"), "an Obsidian-zone island at " + obs[0] + ", " + obs[1] + " has biome " + ob);
            require(mb.equals("duskcap_forest"), "a Mushroom-zone island at " + mush[0] + ", " + mush[1] + " has biome " + mb);
            // What grows there: obsidian on the island tops (End Stone still the most), Duskcaps on pale stems.
            int tops = 0, obsTops = 0, endTops = 0, obsidian = 0, caps = 0, stems = 0, mycelium = 0;
            for (int pass = 0; pass < 2; pass++) {
                int[] at = pass == 0 ? obs : mush;
                int by = pass == 0 ? 3 : 1; // one scorched patch can fill a chunk or two: the ground is judged wider
                for (int cdx = -by; cdx <= by; cdx++)
                    for (int cdz = -by; cdz <= by; cdz++) {
                        var ch = end.getChunk((at[0] >> 4) + cdx, (at[1] >> 4) + cdz);
                        for (int bx = 0; bx < 16; bx++)
                            for (int bz = 0; bz < 16; bz++) {
                                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, bx, bz);
                                if (top < 8) continue;
                                int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                                for (int y = top; y > top - 30 && y > 8; y--) {
                                    var st = ch.getBlockState(new BlockPos(wx, y, wz));
                                    if (pass == 0 && (st.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || st.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN))) obsidian++;
                                    if (pass == 1 && st.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP.get())) caps++;
                                    if (pass == 1 && st.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP_STEM.get())) stems++;
                                    if (pass == 1 && st.is(net.minecraft.world.level.block.Blocks.MYCELIUM)) mycelium++;
                                }
                                if (pass == 0 && ch.getNoiseBiome(wx >> 2, top >> 2, wz >> 2).is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.OBSIDIAN_WASTES)) {
                                    var st = ch.getBlockState(new BlockPos(wx, top, wz));
                                    if (st.is(net.minecraft.world.level.block.Blocks.END_STONE)) { tops++; endTops++; }
                                    else if (st.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || st.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)) { tops++; obsTops++; }
                                }
                            }
                    }
            }
            EndOverhaul.LOGGER.info("SMOKE Obsidian Wastes: {} obsidian blocks, tops {} End Stone / {} obsidian; Duskcap Forest: {} caps, {} stems, {} mycelium",
                    obsidian, endTops, obsTops, caps, stems, mycelium);
            require(obsidian > 20, "only " + obsidian + " obsidian blocks on the Obsidian Wastes island chunks at " + java.util.Arrays.toString(obs));
            require(endTops > obsTops, "obsidian (" + obsTops + ") outnumbers End Stone (" + endTops + ") on the Obsidian Wastes' tops: End Stone must stay the ground");
            require(caps > 0 && stems > 0, "no Duskcaps (" + caps + " caps, " + stems + " stems) on the Duskcap Forest island chunks at " + java.util.Arrays.toString(mush));
            require(mycelium > 0, "no mycelium patches in the Duskcap Forest at " + java.util.Arrays.toString(mush));
        }));
        add.accept(new Check("Duskcap Forest rework: an Elder Duskcap with its urn stands in the patch, and Spore Puffs grow on its mycelium", () -> {
            var c0 = l.cluster(0, 0);
            int es = l.settings().endScale();
            int[] mush = io.github.rowena151.endoverhaul.patchbiome.PatchSearch.nearest(l, c0.centerX() * es, c0.centerZ() * es,
                    io.github.rowena151.endoverhaul.lattice.EndZones.Zone.MUSHROOM, 24000, 20, (x, z) -> BiomeLifeSmoke.dryLand(end, x, z));
            require(mush != null, "no Duskcap Forest island within 24000 End blocks of the spawn Eyrie");
            int holders = 0, elders = 0, puffs = 0;
            double deepest = -1;
            int mcx = mush[0] >> 4, mcz = mush[1] >> 4, reach = 16;
            for (int cdx = -reach; cdx <= reach; cdx++)
                for (int cdz = -reach; cdz <= reach; cdz++) {
                    int cx = mcx + cdx, cz = mcz + cdz;
                    deepest = Math.max(deepest, io.github.rowena151.endoverhaul.worldgen.EndBiomes.patchDepth(l, cx * 16 + 8.0, cz * 16 + 8.0,
                            io.github.rowena151.endoverhaul.lattice.EndZones.Zone.MUSHROOM));
                    boolean holds = io.github.rowena151.endoverhaul.patchbiome.ElderDuskcap.holdsElder(l, cx, cz);
                    boolean near = Math.abs(cdx) <= 2 && Math.abs(cdz) <= 2;
                    if (!holds && !near) continue;
                    var ch = end.getChunk(cx, cz);
                    if (holds) holders++;
                    boolean found = false;
                    for (int bx = 0; bx < 16; bx++)
                        for (int bz = 0; bz < 16; bz++) {
                            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, bx, bz);
                            if (top < 8) continue;
                            int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                            for (int y = top; y > top - 40 && y > 8; y--) {
                                var st = ch.getBlockState(new BlockPos(wx, y, wz));
                                if (st.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.SPORE_PUFF.get())) puffs++;
                                if (holds && !found && st.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())
                                        && ch.getBlockState(new BlockPos(wx, y - 1, wz)).is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP.get())) {
                                    found = true;
                                    EndOverhaul.LOGGER.info("SMOKE Elder Duskcap urn at {} {} {}", wx, y, wz);
                                }
                            }
                        }
                    if (found) elders++;
                    else if (holds) EndOverhaul.LOGGER.info("SMOKE Elder chunk {} {} has no Elder: biome {}, top {}", cx, cz,
                            end.getBiome(new BlockPos(cx * 16 + 8, 64, cz * 16 + 8)).unwrapKey().map(k -> k.location().getPath()).orElse("?"),
                            io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, 8, 8));
                }
            EndOverhaul.LOGGER.info("SMOKE Duskcap Forest at {}: {} Elders built of {} Elder chunks, {} Spore Puffs within 2 chunks, deepest chunk middle {}", java.util.Arrays.toString(mush), elders, holders,
                    puffs, deepest);
            require(holders > 0, "no Elder chunk within 16 chunks of the Duskcap Forest at " + java.util.Arrays.toString(mush));
            require(elders > 0, "no Elder Duskcap stood in any of " + holders + " Elder chunks near " + java.util.Arrays.toString(mush));
            require(puffs > 0, "no Spore Puffs within 2 chunks of the Duskcap Forest at " + java.util.Arrays.toString(mush));
        }));
        add.accept(new Check("Chorus Grove floor (Dec 23): young Parasols stand and old ones lie between its trees", () -> GroveFloorSmoke.check(end, l)));
        add.accept(new Check("Obsidian Wastes (Dec 23): waves of frozen glass stand there, open underneath", () -> GlassWaveSmoke.check(end, l)));
        add.accept(new Check("Duskcap Forest floor (Dec 23): fallen giants and fairy rings lie in the groves", () -> DuskcapFloorSmoke.check(end, l)));
        add.accept(new Check("The Crystal Shelf grows crystal spires, and a Drift Crystal there holds a low-gravity field", () -> {
            var rnd = new java.util.Random(17);
            int crystals = 0, tried = 0;
            BlockPos drift = null;
            for (int i = 0; i < 60000 && tried < 40 && drift == null; i++) {
                int x = rnd.nextInt(400000) - 200000, z = rnd.nextInt(400000) - 200000;
                if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x, z)
                        != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.SHELF) continue;
                if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) < 20) continue;
                boolean inner = true; // away from the band's edges, where biome blending may differ
                for (int dx = -16; dx <= 16 && inner; dx += 32)
                    for (int dz = -16; dz <= 16 && inner; dz += 32)
                        inner = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x + dx, z + dz)
                                == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.SHELF;
                if (!inner) continue;
                String b = end.getBiome(new BlockPos(x, 64, z)).unwrapKey().map(k -> k.location().getPath()).orElse("?");
                require(b.equals("crystal_shelf"), "a Shelf-zone column at " + x + ", " + z + " has biome " + b);
                tried++;
                // one crystal in ten bears one: the chunks round it too, which cost little once this one is made
                for (int nb = 0; nb < 9 && drift == null; nb++) {
                    var ch = end.getChunk((x >> 4) + nb % 3 - 1, (z >> 4) + nb / 3 - 1);
                    for (BlockPos q : BlockPos.betweenClosed(ch.getPos().getMinBlockX(), end.getMinBuildHeight(), ch.getPos().getMinBlockZ(),
                            ch.getPos().getMaxBlockX(), 160, ch.getPos().getMaxBlockZ())) {
                        var st = ch.getBlockState(q);
                        if (st.is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL.get())) crystals++;
                        // Shelf patches lie in domains too (Dec 21), where a grown crystal holds no field: look for one out past them
                        else if (st.is(io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get())
                                && io.github.rowena151.endoverhaul.shelf.DriftFields.activeAt(end, q)) drift = q.immutable();
                    }
                }
            }
            require(tried > 0, "found no Crystal Shelf island");
            require(crystals > 0, "no crystal spires on " + tried + " Shelf island chunks");
            require(drift != null, "no Drift Crystal on " + tried + " Shelf island chunks");
            server.managedBlock(() -> server.getPendingTasksCount() == 0);
            final BlockPos d = drift;
            require(io.github.rowena151.endoverhaul.shelf.DriftFields.activeAt(end, d), "a Shelf Drift Crystal at " + d + " is inactive");
            require(io.github.rowena151.endoverhaul.shelf.DriftFields.fieldAt(end, d.offset(3, 2, 0)).filter(d::equals).isPresent(),
                    "no field 3 blocks from the Drift Crystal at " + d);
            // Inside a domain a Drift Crystal does nothing: the Eyrie is the heart of one.
            var c0 = l.cluster(0, 0);
            require(!io.github.rowena151.endoverhaul.shelf.DriftFields.activeAt(end, BlockPos.containing(c0.centerX() * l.settings().endScale(), 80, c0.centerZ() * l.settings().endScale())),
                    "a Drift Crystal at the Eyrie would make a field");
            EndOverhaul.LOGGER.info("SMOKE Crystal Shelf: {} crystal blocks, Drift Crystal at {} after {} island chunks", crystals, d, tried);
        }));
        add.accept(new Check("Wherever the biome is Crystal Shelf the islands are shelf: crystal on nearly every island chunk, the scattered islets too", () -> {
            var rnd = new java.util.Random(23);
            int islandChunks = 0, withShelf = 0, crust = 0, looked = 0;
            String bare = "";
            var otherBiomes = new java.util.TreeMap<String, Integer>();
            for (int i = 0; i < 60000 && looked < 14; i++) {
                int x = rnd.nextInt(400000) - 200000, z = rnd.nextInt(400000) - 200000;
                boolean inner = true; // the whole 3x3 chunks looked at lie in the Shelf zone
                for (int dx = -40; dx <= 40 && inner; dx += 40)
                    for (int dz = -40; dz <= 40 && inner; dz += 40)
                        inner = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x + dx, z + dz)
                                == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.SHELF;
                // Not the lattice's own big islands: the ordinary scattered ones, where the shelf used to be missing.
                if (!inner || io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) >= 20) continue;
                looked++;
                for (int cdx = -1; cdx <= 1; cdx++)
                    for (int cdz = -1; cdz <= 1; cdz++) {
                        var ch = end.getChunk((x >> 4) + cdx, (z >> 4) + cdz);
                        int land = 0, shelf = 0;
                        for (int bx = 0; bx < 16; bx++)
                            for (int bz = 0; bz < 16; bz++) {
                                int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, bx, bz);
                                if (top < 8) continue; // open sea
                                var topState = ch.getBlockState(new BlockPos(wx, top, wz));
                                if (!topState.is(net.minecraft.world.level.block.Blocks.END_STONE) && !topState.is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL.get())) continue;
                                // The biome is 3D (sky and deep biomes by height, cave biomes): the rule is the biome at the island's top.
                                var biome = end.getBiome(new BlockPos(wx, top, wz));
                                if (!biome.is(io.github.rowena151.endoverhaul.shelf.DriftFields.SHELF_BIOME)) {
                                    otherBiomes.merge(biome.unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
                                    continue;
                                }
                                land++;
                                for (int y = top; y > top - 40 && y > 4; y--) {
                                    var st = ch.getBlockState(new BlockPos(wx, y, wz));
                                    if (st.is(io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL.get())) { shelf++; if (y == top) crust++; }
                                }
                            }
                        if (land < 12) continue; // a sliver of an island's rim
                        islandChunks++;
                        if (shelf > 0) withShelf++;
                        else if (bare.isEmpty()) bare = ch.getPos() + " (" + land + " land columns)";
                    }
            }
            require(islandChunks >= 6, "only " + islandChunks + " Shelf island chunks found in " + looked + " places");
            require(withShelf * 10 >= islandChunks * 9, "only " + withShelf + " of " + islandChunks + " Shelf island chunks hold Shelf Crystal; bare: " + bare + "; other biomes on Shelf-zone tops " + otherBiomes);
            require(crust > 0, "no island top is crusted with Shelf Crystal");
            EndOverhaul.LOGGER.info("SMOKE Shelf islands: {} of {} island chunks hold crystal ({} crusted tops) over {} places; land tops in the Shelf zone but another biome: {}",
                    withShelf, islandChunks, crust, looked, otherBiomes);
        }));
        add.accept(new Check("Shulkers lose their aim outside a living domain: some bullets lose their lock in the Wastes, none in a domain or when named", () -> {
            var gl = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
            int ge = gl.settings().endScale();
            Cluster home = gl.cluster(0, 0), next = gl.cluster(1, 0);
            int hx = home.centerX() * ge + 24, hz = home.centerZ() * ge;
            int wx = (home.centerX() + next.centerX()) / 2 * ge, wz = (home.centerZ() + next.centerZ()) / 2 * ge;
            require(io.github.rowena151.endoverhaul.domain.Domains.isActive(end, hx, hz), "the home spot is not in an active domain");
            require(!io.github.rowena151.endoverhaul.domain.Domains.isActive(end, wx, wz), "the Wastes spot is in a domain");
            end.getChunk(hx >> 4, hz >> 4);
            end.getChunk(wx >> 4, wz >> 4);
            java.util.List<net.minecraft.world.entity.Entity> made = new java.util.ArrayList<>();
            try {
                int[] lost = new int[3];
                int n = 60;
                for (int k = 0; k < 3; k++) {
                    boolean inWastes = k != 0;
                    int x = inWastes ? wx : hx, z = inWastes ? wz : hz;
                    var shulker = net.minecraft.world.entity.EntityType.SHULKER.create(end);
                    shulker.moveTo(x + 0.5, 150, z + 0.5);
                    shulker.setNoAi(true);
                    if (k == 2) shulker.setCustomName(net.minecraft.network.chat.Component.literal("Steady"));
                    end.addFreshEntity(shulker);
                    made.add(shulker);
                    var target = net.minecraft.world.entity.EntityType.PIG.create(end);
                    target.moveTo(x + 6.5, 150, z + 0.5);
                    target.setNoAi(true);
                    end.addFreshEntity(target);
                    made.add(target);
                    require(io.github.rowena151.endoverhaul.shellless.ShulkerAim.unsteady(end, shulker) == (k == 1),
                            "shulker " + k + " unsteady is " + io.github.rowena151.endoverhaul.shellless.ShulkerAim.unsteady(end, shulker));
                    for (int i = 0; i < n; i++) {
                        var bullet = new net.minecraft.world.entity.projectile.ShulkerBullet(end, shulker, target, net.minecraft.core.Direction.Axis.Y);
                        end.addFreshEntity(bullet);
                        made.add(bullet);
                        if (((io.github.rowena151.endoverhaul.mixin.ShulkerBulletAccessor) bullet).endoverhaul$target() == null) lost[k]++;
                    }
                }
                require(lost[0] == 0, lost[0] + " bullets lost their lock inside a living domain");
                require(lost[2] == 0, lost[2] + " bullets from a named shulker lost their lock");
                require(lost[1] > 0 && lost[1] < n, lost[1] + " of " + n + " Wastes bullets lost their lock");
                EndOverhaul.LOGGER.info("SMOKE {} of {} Wastes shulker bullets lost their lock", lost[1], n);
            } finally {
                made.forEach(net.minecraft.world.entity.Entity::discard);
            }
        }));
        add.accept(new Check("A Drifting Ender Eye drifts toward the nearest First well and never shatters", () -> {
            // Widening searches: one 200,000-block search built and cached millions of well regions (a quarter
            // of the heap), and the server ran out of memory saving the world after the checks.
            java.util.Optional<io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site> some = java.util.Optional.empty();
            for (int reach = 4096; reach <= 65536 && some.isEmpty(); reach *= 4)
                some = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed()).near(0, 0, reach)
                        .stream().filter(w -> io.github.rowena151.endoverhaul.first.Wells.stands(end, w)).findFirst();
            require(some.isPresent(), "no First well near the origin");
            int qx = some.get().x() + 200, qz = some.get().z(); // where the eye is thrown from
            var near = io.github.rowena151.endoverhaul.lattice.EndLattice.wells(end.getSeed()).near(qx, qz, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellWayfinderRange())
                    .stream().filter(w -> io.github.rowena151.endoverhaul.first.Wells.stands(end, w)).toList();
            require(!near.isEmpty(), "no First well within reach of " + qx + ", " + qz);
            var first = near.get(0);
            var aimed = io.github.rowena151.endoverhaul.item.DriftingEyeItem.target(end, qx, qz);
            require(first.equals(aimed), "the eye seeks " + aimed + ", not the nearest " + first);
            var eye = io.github.rowena151.endoverhaul.item.DriftingEyeItem.launch(end, qx + 0.5, 120, qz + 0.5,
                    new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRIFTING_ENDER_EYE.get(), 5), first, null);
            try {
                var acc = (io.github.rowena151.endoverhaul.mixin.EyeOfEnderAccessor) eye;
                require(acc.endoverhaul$survives(), "a Drifting Ender Eye can shatter");
                require(eye.getItem().getCount() == 1 && eye.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRIFTING_ENDER_EYE.get()),
                        "the thrown eye carries " + eye.getItem());
                double gx = first.x() - 0.5 - qx, gz = first.z() - 0.5 - qz, tx = acc.endoverhaul$tx() - 0.5 - qx, tz = acc.endoverhaul$tz() - 0.5 - qz;
                double cos = (gx * tx + gz * tz) / (Math.hypot(gx, gz) * Math.hypot(tx, tz));
                require(cos > 0.999, "the eye heads " + tx + ", " + tz + " rather than toward " + first);
            } finally {
                eye.discard();
            }
            // Over the void with no thrower near, its flight ends with the eye hanging where it stopped, not lost.
            BlockPos voidAt = new BlockPos(first.x() + 300, 100, first.z());
            end.getChunk(voidAt.getX() >> 4, voidAt.getZ() >> 4);
            var lost = io.github.rowena151.endoverhaul.item.DriftingEyeItem.launch(end, voidAt.getX() + 0.5, 100, voidAt.getZ() + 0.5,
                    new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRIFTING_ENDER_EYE.get()), first, null);
            var held = io.github.rowena151.endoverhaul.item.DriftingEyeItem.land(lost);
            require(lost.isRemoved() && held != null && !held.isRemoved() && held.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRIFTING_ENDER_EYE.get()),
                    "the eye's flight over the void left nothing behind");
            boolean overVoid = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, voidAt.getX(), voidAt.getZ()) <= end.getMinBuildHeight();
            require(!overVoid || held.isNoGravity(), "an eye set down over the void would fall out of the world");
            held.discard();
            var loot = server.reloadableRegistries().getLootTable(io.github.rowena151.endoverhaul.dragon.EyrieRewards.VAULT_LOOT)
                    .getRandomItems(new net.minecraft.world.level.storage.loot.LootParams.Builder(end)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.VAULT));
            require(loot.stream().anyMatch(i -> i.is(io.github.rowena151.endoverhaul.registry.ModItems.DRIFTING_ENDER_EYE.get())), "the Eyrie Vault gives no Drifting Ender Eye: " + loot);
        }));
        // Last, so the chunks it generates can't change what the earlier checks see (the perch check waits for its own
        // chunks' entities, so this one could run anywhere).
        add.accept(new Check("the Eyrie has End caves: air under a solid roof, never near the surface", () -> {
            // Measured in the generated world: columns on a grid around the Eyrie, clear of the arrival room at its
            // center. In each, the island runs from its lowest end stone (at or above Y 0, so not the void floor far
            // below) to its highest; air between them is enclosed, and it is cave air when at least roofThickness under
            // that top. Enclosed air nearer the top must be the island's own shape (an overhang, a structure), never a
            // cave: the room function, which every cave needs, is shut there. Geode hollows are left out.
            int roof = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cavesRoof();
            io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Room[] room = {null};
            end.getChunkSource().randomState().router().finalDensity().mapAll(f -> {
                if (f instanceof io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Room r) room[0] = r;
                return f;
            });
            require(room[0] != null, "the End's noise router has no cave room function");
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> geodeBlock = st -> st.is(net.minecraft.tags.BlockTags.CRYSTAL_SOUND_BLOCKS)
                    || st.is(net.minecraft.world.level.block.Blocks.CALCITE) || st.is(net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER)
                    || st.is(net.minecraft.world.level.block.Blocks.LARGE_AMETHYST_BUD) || st.is(net.minecraft.world.level.block.Blocks.MEDIUM_AMETHYST_BUD)
                    || st.is(net.minecraft.world.level.block.Blocks.SMALL_AMETHYST_BUD);
            int cx = spawn.centerX() * e, cz = spawn.centerZ() * e, cols = 0, caveCols = 0, caveAir = 0, enclosed = 0, shallow = 0, geodeAir = 0, minRoof = Integer.MAX_VALUE;
            String[] nearTop = {null};
            for (int dx = -120; dx <= 120; dx += 12)
                for (int dz = -120; dz <= 120; dz += 12) {
                    if (dx * dx + dz * dz < 32 * 32) continue;
                    int x = cx + dx + 3, z = cz + dz + 5;
                    if (top(end, x, z) < 40) continue;
                    // a Deep Breach holes the surface on purpose (plan Dec 21): its shaft, mouth and rim are not caves, nor
                    // is its Throat or keel; above the keel, round the shaft, the island is checked as any other
                    int breachUpTo = breachCeiling(l, x, z);
                    if (breachUpTo == Integer.MAX_VALUE) continue;
                    var chunk = end.getChunk(x >> 4, z >> 4);
                    BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, 0, z);
                    int hi = Integer.MIN_VALUE, lo = Integer.MAX_VALUE;
                    for (int y = 0; y <= io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling(); y++)
                        if (chunk.getBlockState(m.setY(y)).is(net.minecraft.world.level.block.Blocks.END_STONE)) {
                            lo = Math.min(lo, y);
                            hi = y;
                        }
                    if (hi < 40) continue;
                    // A structure built on the island (an obsidian pillar's foot, a ruin floor) replaces its top end
                    // stone: the roof is measured to the highest solid block sitting on the island, not to end stone.
                    while (chunk.getBlockState(m.setY(hi + 1)).isSolidRender(chunk, m)) hi++;
                    cols++;
                    boolean any = false;
                    for (int y = lo + 1; y < hi; y++) {
                        if (y <= breachUpTo || !chunk.getBlockState(m.setY(y)).isAir()) continue;
                        // a geode's hollow (amethyst and calcite round it) is the geode feature's, not a cave
                        int up = y, down = y;
                        while (chunk.getBlockState(m.setY(up)).isAir()) up++;
                        boolean geode = geodeBlock.test(chunk.getBlockState(m));
                        while (chunk.getBlockState(m.setY(down)).isAir()) down--;
                        geode |= geodeBlock.test(chunk.getBlockState(m));
                        if (geode) {
                            geodeAir++;
                            continue;
                        }
                        enclosed++;
                        if (hi - y >= roof) {
                            caveAir++;
                            any = true;
                        }
                        double r = room[0].compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, y, z));
                        if (r > 0) minRoof = Math.min(minRoof, hi - y);
                        else if (hi - y < roof) shallow++;
                        if (r > 0 && hi - y < roof && nearTop[0] == null) {
                            StringBuilder col = new StringBuilder();
                            for (int q = y - 2; q <= hi + 1; q++) col.append(q).append('=').append(chunk.getBlockState(m.setY(q)).getBlock().getDescriptionId().replace("block.minecraft.", "")).append(' ');
                            nearTop[0] = "enclosed air at " + x + " " + y + " " + z + ", " + (hi - y) + " under the top, where caves may be (room " + r + "): " + col;
                        }
                    }
                    if (any) caveCols++;
                }
            EndOverhaul.LOGGER.info("SMOKE End caves under the Eyrie: {} of {} island columns hold cave air, {} cave air blocks at least {} under the top (thinnest roof over air in a cave room {}); {} enclosed air blocks in all, {} of them nearer the top and outside any cave room; {} in geodes",
                    caveCols, cols, caveAir, roof, minRoof, enclosed, shallow, geodeAir);
            require(caveCols > 0 && caveAir > 0, "no cave air under any of " + cols + " Eyrie columns");
            require(nearTop[0] == null, String.valueOf(nearTop[0]));
        }));
        add.accept(new Check("seams worth the dark (w6): a seam mouth opens a chamber to the sky and a sealed cache sits behind its void-slate mark near spawn", () -> {
            // The caves check above generated the Eyrie's island; if it holds no mouth or cache yet, generate chunks
            // outward from spawn (a ring at a time, at most seamSearch chunks) until both have turned up.
            var st = io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.STATS;
            int cx = (spawn.centerX() * e) >> 4, cz = (spawn.centerZ() * e) >> 4, loaded = 0;
            for (int ring = 8; ring <= 40 && (st.get(0) == 0 || st.get(1) == 0) && loaded < 1200; ring += 2)
                for (int i = -ring; i <= ring && (st.get(0) == 0 || st.get(1) == 0); i += 2)
                    for (int j : new int[] {-ring, ring}) {
                        end.getChunk(cx + i, cz + j);
                        end.getChunk(cx + j, cz + i);
                        loaded += 2;
                    }
            EndOverhaul.LOGGER.info("SMOKE seams: {} mouths and {} caches cut so far ({} extra chunks generated to find them)", st.get(0), st.get(1), loaded);
            require(st.get(0) > 0, "no seam mouth within " + loaded + " chunks of spawn");
            require(st.get(1) > 0, "no seam cache within " + loaded + " chunks of spawn");
            String bad = null;
            int mouthsOk = 0;
            for (BlockPos m : io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.MOUTHS) {
                var chunk = end.getChunk(m.getX() >> 4, m.getZ() >> 4);
                BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(m.getX(), m.getY(), m.getZ());
                int shut = Integer.MIN_VALUE;
                for (int y = m.getY(); y <= io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() && shut == Integer.MIN_VALUE; y++) if (chunk.getBlockState(q.setY(y)).isSolidRender(chunk, q)) shut = y;
                if (shut == Integer.MIN_VALUE) mouthsOk++;
                else {
                    String why = "the seam mouth at " + m.toShortString() + " is closed above its chamber by " + chunk.getBlockState(q.setY(shut)) + " at y " + shut
                            + " (top " + top(end, m.getX(), m.getZ()) + ")";
                    EndOverhaul.LOGGER.info("SMOKE seams: {}", why);
                    if (bad == null) bad = why;
                }
            }
            require(mouthsOk > 0, String.valueOf(bad));
            int cachesOk = 0;
            for (BlockPos c : io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES) {
                if (!end.getBlockState(c).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())
                        || !io.github.rowena151.endoverhaul.crawler.SeamCaches.isCache(end.getBlockEntity(c))) {
                    if (bad == null) bad = "no sealed pot at the cache " + c.toShortString() + ": " + end.getBlockState(c);
                    continue;
                }
                boolean mark = false;
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL)
                    mark |= end.getBlockState(c.relative(d)).is(io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get());
                if (mark) cachesOk++;
                else if (bad == null) bad = "the cache at " + c.toShortString() + " has no void-slate mark";
            }
            EndOverhaul.LOGGER.info("SMOKE seams: {} of {} recent mouths open to the sky, {} of {} recent caches sealed behind their mark; first mouth {}, first cache {}",
                    mouthsOk, io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.MOUTHS.size(), cachesOk, io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES.size(),
                    io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.MOUTHS.peekLast(), io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature.CACHES.peekLast());
            require(cachesOk > 0, String.valueOf(bad));
        }));
        add.accept(new Check("Ribbons (V1-J): a strip of End Stone stands where the maths puts it, in the Ribbon biome", () -> VerticalTerrainSmoke.ribbonsStand(end, l)));
        add.accept(new Check("wind fins (Dec 22): the Ribbons' nearest fins stand whole on their strips, none over air", () -> WindFinSmoke.check(end, l)));
        add.accept(new Check("Ribbon chorus (Dec 23): the Ribbons' chorus leans with the wind and holds together", () -> WindFinSmoke.chorus(end, l)));
        add.accept(new Check("Alex's Mobs (only with it): a Mysterious Worm in the tear sea calls its Void Worm, and its End creatures live here", () -> {
            Cluster next = l.cluster(1, 0);
            AlexsMobsSmoke.check(end, (spawn.centerX() + next.centerX()) / 2 * e, (spawn.centerZ() + next.centerZ()) / 2 * e);
        }));
        add.accept(new Check("kelp groves (Dec 23): the Void Kelp Forest nearest spawn has tall kelp in its groves, each with a way up", () -> KelpGroveSmoke.check(end, l)));
        add.accept(new Check("wind ridges (Dec 22): the End Wastes' ridges nearest spawn are carved whole over every chunk they cross", () -> WindRidgeSmoke.check(end, l)));
        add.accept(new Check("vertical terrain (V1-J): a lifted island stands as tall as the maths says", () -> VerticalTerrainSmoke.liftedIslandsStand(end, l)));
        add.accept(new Check("Inverted Shelf (1.0.0): a big island there hangs its range of spires and shelves, dressed with vines and lanterns", () -> InvertedShelfSmoke.hangs(end, l)));
        add.accept(new Check("Deep: Hanging Waters (2026-12-22): a cairn lake hangs where the maths puts it and holds, with its fall and fish", () -> HangingWatersSmoke.check(end, l)));
        add.accept(new Check("stray tendrils (2026-12-22): a few Void Tendrils hang under ordinary End islands, and only a few", () -> StrayTendrilsSmoke.check(end, l)));
        add.accept(new Check("Deep: Bone Shoals (2026-12-22): a dragon's skeleton lies whole on its broken ground, with its find, plumes and breath", () -> BoneShoalsSmoke.check(end, l)));
        add.accept(new Check("Deep: Hushed Shoals (2026-12-22): sculk covers a shoal in their biome", () -> HushedShoalsSmoke.check(end, l)));
        add.accept(new Check("crystal beds (2026-12-23): the Onlookers find room for one beside most First wells, and sculk to feed on", () -> CrystalBedSmoke.check(end)));
        add.accept(new Check("crystal beds (2026-12-28): an Onlooker with gathered XP flies out of a living domain, any other fades", () -> CrystalBedSmoke.flyOut(end, spawn.centerX() * e, spawn.centerZ() * e)));
        add.accept(new Check("Deep: fallen crags lie on the shoals, whole, with chorus, urns or crystal", () -> DeepLayerSmoke.crags(end, l)));
        add.accept(new Check("Deep: the Peeled and Tear Frogs come to the shoals", () -> DeepLayerSmoke.life(end, l)));
        add.accept(new Check("Deep layer (plan Dec 21): a Void Slate slab stands where the maths puts it, in a biome of the deep, and a spout rises through its hole", () -> DeepLayerSmoke.check(end, l)));
        add.accept(new Check("Cave biomes (Rowen, Dec 22: no longer rare): the ones nearest the spawn Eyrie are cut whole, each with a way in open to the sky", () -> CaveSitesSmoke.check(end, l)));
        add.accept(new Check("Weeping Grotto (plan Dec 21): the nearest grotto is hollow, in its biome, with sealed tear pools on Void Slate", () -> WeepingGrottoSmoke.check(end, l)));
        add.accept(new Check("Lantern Hollow (plan Dec 21): the nearest hollow is a dome in its biome, with Moth Roosts, a chorus garden and an open flue", () -> LanternHollowSmoke.check(end, l)));
        add.accept(new Check("Crystal Hollow (plan Dec 21): the nearest hollow is a chamber in its biome, with the Choir Tree, Chime Nests and an open vent", () -> CrystalHollowSmoke.check(end, l)));
        add.accept(new Check("Deep: Drowned Reliquary (2026-12-23): one with each floor stands whole, and every room is reached on foot from the catch pool", () -> DeepBreachSmoke.reliquaries(end, l)));
        add.accept(new Check("Deep Breach (plan Dec 21): the nearest breach is open mouth to Throat, in its biome, with ledge vents and a catch pool", () -> DeepBreachSmoke.check(end, l)));
        add.accept(new Check("Heart Hollow (plan Dec 21): the nearest hollow holds the Heart Tree with a cradled natural Heart, and gives life over it", () -> HeartHollowSmoke.check(end, l)));
        add.accept(new Check("Some End Cities have a trial undercroft: whole, closed off, its stair climbable, its core on the city's own themes", () -> CityUndercroftSmoke.check(end, l)));
        add.accept(new Check("Stray doorways (Rowen, 2026-12-22): about one cave in eight holds one, whole and open, and its hall can be walked from end to end", () -> StrayHallSmoke.check(end, l)));
        add.accept(new Check("Trial halls (Rowen, Dec 22): the dungeons nearest spawn are whole, and every chamber and vault is reached on foot", () -> TrialHallsSmoke.check(end, l)));
        add.accept(new Check("Free-standing dungeons and quarries keep off each other and off the arrival rooms", () -> WildDungeonSmoke.apart(end, l)));
        add.accept(new Check("Free-standing arenas (gallery round 2): every dungeon theme within 15000 blocks of spawn, the nearest whole and on their own theme", () -> WildDungeonSmoke.check(end, l)));
        add.accept(new Check("teleport landings (Rowen, Dec 22): a found biome or structure puts you well inside it, at its own height, on ground", () -> LandingSmoke.check(end, l)));
        add.accept(new Check("Breath Fen (docs/20): the nearest dead fen is hollowed and grey, the nearest alive one green", () -> FenSmoke.check(end, l)));
        add.accept(new Check("Life catch-up (Dec 21): the nearest alive fen greys in place when its dragon is slain and greens when it returns", () -> LifeSmoke.check(end, l)));
        add.accept(new Check("Thin biomes (w3-biomes): wayfarers' urns on their ground; Aberrants in the Margin, Shellless on the Shelf, Crawlers under dim Duskcaps, Peeled on the Ribbons, Tear Cubes in an alive Fen", () -> BiomeLifeSmoke.check(end, l)));
        add.accept(new Check("dragon domains (Rowen, Dec 21): Endermen, Grazers and Wyrms spawn in a living domain, Endermen in a quiet one, none in the breath zone", () -> DomainSpawnSmoke.check(end, l)));
        add.accept(new Check("terrain stack (perf, Dec 22): the End's shapes laid over whole noise cells give what they give block by block", () -> TerrainStackSmoke.check(end, l)));
        add.accept(new Check("land columns (perf, Dec 24): what dungeons and quarries read of land to be is what the game's own columns say", () -> TerrainStackSmoke.columns(end, l)));
        add.accept(new Check("idle spawns (perf, Dec 23): only what no biome or structure of the End spawns is left out, and a mod that adds some brings it back", () -> IdleSpawnsSmoke.check(end)));
        add.accept(new Check("world-gen timing (logged only)", () -> {
            int[] rib = VerticalTerrainSmoke.ribbonSpot(l), lift = VerticalTerrainSmoke.liftedSpot(l);
            // fresh chunks beside (not on) the spots the checks above generated
            WorldgenTiming.run(end, l, rib == null ? new int[] {0, 0} : new int[] {rib[0] + 400, rib[1]},
                    lift == null ? new int[] {0, 0} : new int[] {lift[0] + 300, lift[1] + 300});
        }));
        int pass = 0;
        String only = System.getProperty("endoverhaul.smokeOnly", "");
        // the world-gen benchmark (perf pass) runs only when asked for: -PsmokeOnly=benchmark
        if (only.contains("Overworld landings")) add.accept(new Check("Overworld landings (only when asked for)", () -> LandingSmoke.overworld(ow)));
        if (only.contains("benchmark")) add.accept(new Check("world-gen benchmark (logged only)", () -> WorldgenBenchmark.run(end, l)));
        if (!only.isEmpty()) checks.removeIf(c -> java.util.Arrays.stream(only.split("\\|")).noneMatch(c.name()::contains));
        if (checks.isEmpty()) {
            failed = true;
            EndOverhaul.LOGGER.error("SMOKE FAIL: no check's name holds \"{}\"", only);
        }
        for (Check c : checks) {
            it.unimi.dsi.fastutil.longs.LongSet before = fullChunks(end);
            int heldBefore = end.getChunkSource().chunkMap.size();
            long started = System.nanoTime();
            Thread watch = watch(c.name());
            try {
                c.body().run();
                pass++;
                EndOverhaul.LOGGER.info("SMOKE PASS: {}", c.name());
            } catch (Throwable t) {
                failed = true;
                EndOverhaul.LOGGER.error("SMOKE FAIL: {}: {}", c.name(), t.getMessage());
            }
            long ms = (System.nanoTime() - started) / 1_000_000;
            if (ms > 15_000) EndOverhaul.LOGGER.info("SMOKE slow check ({} s, {} chunks loaded): {}", ms / 1000, end.getChunkSource().chunkMap.size() - heldBefore, c.name());
            releaseScan(end, before, heldBefore, c.name());
            watch.interrupt();
        }
        EndOverhaul.LOGGER.info("SMOKE pinstone: {} blocks placed by world gen in this run", io.github.rowena151.endoverhaul.pinstone.PinstoneFeature.PLACED.get());
        EndOverhaul.LOGGER.info("SMOKE RESULT: {}/{} passed (seed {})", pass, checks.size(), ow.getSeed());
        EndOverhaul.LOGGER.info("SMOKE heap at the end: {} ({} End chunks held)", heapUsed(true), end.getChunkSource().chunkMap.size());
        logHistogram(25);
        finished = true;
        if (!Boolean.parseBoolean(System.getProperty("endoverhaul.smokeSave", "true"))) {
            // Nobody wants the world: end here. Saving 45,000 held chunks in what is left of the heap ran out of it, and the
            // server then hung until the CI job was cut off (2026-12-23: all four shards, their results long printed).
            if (failed) EndOverhaul.LOGGER.error("SMOKE TEST FAILED");
            org.apache.logging.log4j.LogManager.shutdown();
            Runtime.getRuntime().halt(failed ? 1 : 0);
        }
        server.halt(false);
    }

    /**
     * Chunks (of any status) one check may load and keep: a check that loads more scanned terrain, and lets them go
     * after. Low, so the full chunks of a small check do not pile up as kept (every release keeps every full chunk
     * loaded before it, Dec 21: 46,000 chunks held by the end, and the heap ran out).
     */
    private static final int SCAN_CHUNKS = 256;
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> KEEP =
            net.minecraft.server.level.TicketType.create("endoverhaul_smoke_keep", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    /** The full chunks loaded in {@code level}. */
    private static it.unimi.dsi.fastutil.longs.LongSet fullChunks(ServerLevel level) {
        it.unimi.dsi.fastutil.longs.LongSet out = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        for (var h : ((io.github.rowena151.endoverhaul.mixin.ChunkMapHoldersInvoker) level.getChunkSource().chunkMap).endoverhaul$getChunks())
            if (h.getTicketLevel() <= net.minecraft.server.level.ChunkLevel.byStatus(net.minecraft.server.level.FullChunkStatus.FULL)) out.add(h.getPos().toLong());
        return out;
    }

    /**
     * Every check runs inside one server tick, so nothing unloads between them: the terrain scans (lush groves, the
     * Crystal Shelf, the sea floor...) piled up some 85,000 chunks and the server ran out of heap saving them at the
     * stop (most of them part-generated chunks round each full one). After a check that loaded more than
     * {@link #SCAN_CHUNKS} chunks, the chunks it loaded are saved and let go, as an idle tick would, without ticking any
     * chunk, entity or block. Every full chunk loaded before it is kept (with its entities: the spawn dragon, the
     * breath clouds, the posts later checks look at), held by a ticket of its own.
     * <p>
     * A chunk out of the holder map is not yet gone: it waits in the unload queue until its save runs, and its save
     * waits on tasks of the main thread, which never runs them inside the tick (Dec 21: the chunks the checks let go
     * stayed in the heap, 105,000 chunks for 46,000 held). So the release ticks and runs the main thread's tasks until
     * the unload queues are empty, then waits for the region files to be written.
     */
    private static void releaseScan(ServerLevel level, it.unimi.dsi.fastutil.longs.LongSet before, int heldBefore, String check) {
        int held = level.getChunkSource().chunkMap.size();
        if (held - heldBefore <= SCAN_CHUNKS) return;
        var source = level.getChunkSource();
        for (long p : before) {
            var pos = new net.minecraft.world.level.ChunkPos(p);
            source.addRegionTicket(KEEP, pos, 0, pos);
        }
        // and every chunk an entity stands in, whichever check loaded it: a check that brought the spawn dragon or the
        // breath clouds in leaves them for the checks after it (Dec 21: released with a small check's chunks, the dragon
        // was gone and the kill checks after it failed)
        it.unimi.dsi.fastutil.longs.LongSet withEntities = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        for (var en : level.getAllEntities()) if (en != null && !en.isRemoved()) withEntities.add(en.chunkPosition().toLong());
        for (long p : withEntities)
            if (!before.contains(p)) {
                var pos = new net.minecraft.world.level.ChunkPos(p);
                source.addRegionTicket(KEEP, pos, 0, pos);
            }
        var map = (io.github.rowena151.endoverhaul.mixin.ChunkMapHoldersInvoker) source.chunkMap;
        long t0 = System.nanoTime(), deadline = t0 + 120_000_000_000L;
        // A getChunk ticket lives one ticket tick, so it takes two purges to lapse; the third pass runs the queued saves.
        int passes = 0;
        do {
            source.tick(() -> true, false);
            while (System.nanoTime() < deadline && source.pollTask()) {}
            passes++;
        } while ((passes < 3 || !map.endoverhaul$pendingUnloads().isEmpty() || !map.endoverhaul$unloadQueue().isEmpty()) && System.nanoTime() < deadline);
        source.chunkMap.flushWorker();
        EndOverhaul.LOGGER.info("SMOKE let go of {} chunks after \"{}\" ({} still held, {} still unloading after {} passes, {} ms; heap {})", held - source.chunkMap.size(), check,
                source.chunkMap.size(), map.endoverhaul$pendingUnloads().size(), passes, (System.nanoTime() - t0) / 1_000_000, heapUsed(false));
    }

    /** Minutes one check (and the release after it) may take: the slowest takes about five. */
    private static final int STUCK_MINUTES = 12;

    /** Watches one check from its own thread: past {@link #STUCK_MINUTES} it logs what every thread is doing and stops the run as failed. */
    private static Thread watch(String check) {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(STUCK_MINUTES * 60_000L);
            } catch (InterruptedException done) {
                return;
            }
            EndOverhaul.LOGGER.error("SMOKE FAIL: stuck for {} minutes in \"{}\"; heap {}", STUCK_MINUTES, check, heapUsed(false));
            for (var e : Thread.getAllStackTraces().entrySet()) {
                StringBuilder b = new StringBuilder();
                for (var f : e.getValue()) b.append("\n    at ").append(f);
                EndOverhaul.LOGGER.error("SMOKE STUCK {} ({}){}", e.getKey().getName(), e.getKey().getState(), b);
            }
            try {
                Thread.sleep(3000); // let the log out
            } catch (InterruptedException ignored) {
            }
            Runtime.getRuntime().halt(1);
        }, "smoke-watch");
        t.setDaemon(true);
        t.start();
        return t;
    }

    /** Heap in use (after a full collection with {@code gc}), "used of max" in MB (diagnostics for the smoke server's heap). */
    private static String heapUsed(boolean gc) {
        if (gc) System.gc();
        Runtime rt = Runtime.getRuntime();
        return ((rt.totalMemory() - rt.freeMemory()) >> 20) + " of " + (rt.maxMemory() >> 20) + " MB";
    }

    /** The top {@code lines} classes by live heap (what fills the heap when the smoke server runs short). */
    private static void logHistogram(int lines) {
        String[] rows = histogramRows();
        for (int i = 0; i < Math.min(rows.length, lines + 3); i++) EndOverhaul.LOGGER.info("SMOKE heap histogram {}", rows[i]);
    }

    /** The JVM's class histogram (it runs a full collection first), a row a class. */
    static String[] histogramRows() {
        try {
            Object out = java.lang.management.ManagementFactory.getPlatformMBeanServer().invoke(
                    new javax.management.ObjectName("com.sun.management:type=DiagnosticCommand"), "gcClassHistogram",
                    new Object[] {new String[0]}, new String[] {String[].class.getName()});
            return String.valueOf(out).split("\n");
        } catch (Exception e) {
            return new String[] {"unavailable: " + e};
        }
    }

    /** Live objects by class name, after a full collection. */
    static java.util.Map<String, Long> histogram() {
        java.util.Map<String, Long> out = new java.util.HashMap<>();
        for (String row : histogramRows()) {
            String[] f = row.trim().split("\\s+"); // "12:   3456   78901  a.b.C (module)"
            if (f.length >= 4 && f[0].endsWith(":")) out.merge(f[3], Long.parseLong(f[1]), Long::sum);
        }
        return out;
    }

    /** Y of the Threshold Frame just west of Overworld lattice point (x, z), or -1. */
    private static int frameY(ServerLevel ow, int x, int z) {
        ow.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int y = ow.getMinBuildHeight(); y < ow.getMaxBuildHeight(); y++)
            if (ow.getBlockState(new BlockPos(x - 1, y, z)).is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_FRAME.get())) return y;
        return -1;
    }

    /**
     * Why colonists may find no spot round {@code near}: the columns within {@code r} counted by the first rule of
     * {@code Colonies.tryArrive} each fails (so a failed check says which), and the ones that pass every rule.
     */
    private static String colonySpots(ServerLevel end, BlockPos near, int r) {
        int unloaded = 0, live = 0, heart = 0, voids = 0, ground = 0, ok = 0;
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                int x = near.getX() + dx, z = near.getZ() + dz;
                if (!end.hasChunk(x >> 4, z >> 4)) { unloaded++; continue; }
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos at = new BlockPos(x, y, z);
                if (io.github.rowena151.endoverhaul.domain.Destabilisation.deadDomain(end, x, z) == null) live++;
                else if (io.github.rowena151.endoverhaul.domain.Destabilisation.inHeartZone(end, net.minecraft.world.phys.Vec3.atBottomCenterOf(at))) heart++;
                else if (y <= end.getMinBuildHeight() + 1) voids++;
                else if (!(end.getBlockState(at.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND) || end.getBlockState(at.below()).is(net.minecraft.world.level.block.Blocks.SCULK))) ground++;
                else ok++;
            }
        var entry = io.github.rowena151.endoverhaul.domain.Destabilisation.deadDomain(end, near.getX(), near.getZ());
        return "columns: " + unloaded + " unloaded, " + live + " not dead, " + heart + " in a Heart's zone, " + voids + " void, " + ground + " not End ground, " + ok
                + " open; colonists here " + end.getEntitiesOfClass(io.github.rowena151.endoverhaul.entity.TheFirst.class, new net.minecraft.world.phys.AABB(near).inflate(r, 400, r),
                        f -> f.getPersistentData().getBoolean(io.github.rowena151.endoverhaul.first.Colonies.COLONIST)).size()
                + ", dead domain " + (entry == null ? "none" : entry.state() + " since " + entry.stateSince());
    }

    /** What stands in the End column at (x, z): runs of the same block, bottom to top, air left out (for a failed check). */
    private static String column(ServerLevel end, int x, int z) {
        StringBuilder col = new StringBuilder();
        String last = null;
        int from = 0;
        for (int y = end.getMinBuildHeight(); y <= end.getMaxBuildHeight(); y++) {
            String n = y == end.getMaxBuildHeight() ? "" : end.getBlockState(new BlockPos(x, y, z)).getBlock().getDescriptionId().replace("block.", "");
            if (n.equals(last)) continue;
            if (last != null && !last.endsWith("air")) col.append(from).append("..").append(y - 1).append(' ').append(last).append("; ");
            last = n;
            from = y;
        }
        return col.length() == 0 ? "empty column" : col.toString();
    }

    /** Gets to the far end of Keeper's or Well gate {@code x} as a player would on their own, and wakes it there (docs/06, "Only where you have been"). */
    private static void wakeFromAfar(ServerLevel end, BlockPos near, net.minecraft.server.level.ServerPlayer player, java.util.UUID id,
            io.github.rowena151.endoverhaul.rift.RiftExtras.Extra x) {
        var server = end.getServer();
        require(!io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, near, player), "the sleeping gate " + x.ref() + " let somebody through");
        String led = io.github.rowena151.endoverhaul.rift.RiftExtraGates.setAsReached(end, x);
        require(led != null, "the gate " + x.ref() + " leads nowhere");
        var at = io.github.rowena151.endoverhaul.rift.RiftRegistry.network(server).pair(id).orElseThrow().half(1).placed();
        require(at != null, "the far half of " + x.ref() + " was not set as somebody got to " + led);
        require(io.github.rowena151.endoverhaul.rift.RiftGates.travel(end, new BlockPos(at.x(), at.y(), at.z()), player), "the far end of " + x.ref() + " did not wake it");
    }

    /** The Rift Gate half of {@code pair} in the End column at (x, z), or null. */
    private static BlockPos riftHalf(ServerLevel end, int x, int z, java.util.UUID pair) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight(); y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (end.getBlockEntity(p) instanceof io.github.rowena151.endoverhaul.block.RiftGateBlockEntity be && pair.equals(be.pair())) return p;
        }
        return null;
    }

    /** Lit return-frame portal blocks around End point (x, z), where an arrival room's frame sits. */
    private static int returnPortals(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        end.getChunk((x + 5) >> 4, (z - 3) >> 4, ChunkStatus.FULL, true);
        int portals = 0;
        for (int dx = 0; dx <= 5; dx++)
            for (int dz = -3; dz <= 2; dz++)
                for (int y = 0; y < 200; y++)
                    if (end.getBlockState(new BlockPos(x + dx, y, z + dz)).is(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_PORTAL.get())) portals++;
        return portals;
    }

    /** End portal blocks in the Eyrie's 3x3 portal around End point (x, z) (see EyriePortal). */
    private static int eyriePortals(ServerLevel end, int x, int z) {
        int[] o = io.github.rowena151.endoverhaul.structure.EyriePortal.offset();
        int cx = x + o[0], cz = z + o[1];
        end.getChunk(cx >> 4, cz >> 4, ChunkStatus.FULL, true);
        end.getChunk((cx + 2) >> 4, (cz + 2) >> 4, ChunkStatus.FULL, true);
        int portals = 0;
        for (int dx = 0; dx < 3; dx++)
            for (int dz = 0; dz < 3; dz++)
                for (int y = 0; y < 200; y++)
                    if (end.getBlockState(new BlockPos(cx + dx, y, cz + dz)).is(net.minecraft.world.level.block.Blocks.END_PORTAL)) portals++;
        return portals;
    }

    /** End portal blocks around a perch floor: none, the dragon makes no exit portal. */
    private static int portalCells(ServerLevel end, BlockPos floor) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(floor.offset(-3, 0, -3), floor.offset(3, 0, 3)))
            if (end.getBlockState(q).is(net.minecraft.world.level.block.Blocks.END_PORTAL)) n++;
        return n;
    }

    /**
     * How high a Deep Breach owns End column (x, z): {@link Integer#MAX_VALUE} in its shaft, mouth and rim (skip the
     * column); its Throat and keel's top within its reach (air at or below it is the breach's); {@link Integer#MIN_VALUE}
     * clear of any breach. Real roof holes round a breach, above its keel, are still caught.
     */
    private static int breachCeiling(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int x, int z) {
        var sites = io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.sites(l);
        int k = io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.kindIndex(sites, io.github.rowena151.endoverhaul.under.UnderBiomes.DEEP_BREACH);
        if (k < 0) return Integer.MIN_VALUE;
        var s = sites.near(k, x, z);
        if (s == null || s.kind().breach() == null || Math.hypot(x - s.x(), z - s.z()) >= s.kind().reach()) return Integer.MIN_VALUE;
        var b = s.kind().breach();
        double shaft = Math.max(s.kind().shaftR(), s.kind().mouthR()) * 1.3 + b.wander() + b.ledgeWidth()
                + io.github.rowena151.endoverhaul.config.UnderConfig.breachRimCracks() + 4;
        if (Math.hypot(x + 0.5 - s.sx() - 0.5, z + 0.5 - s.sz() - 0.5) < shaft) return Integer.MAX_VALUE;
        return s.top() + b.keelUp() + 1;
    }

    /** The city's altar stands on its tallest tower's roof, and the ladder up through the hatch is whole, or the beam that runs in its place. */
    private static void altarOnTop(ServerLevel end, java.util.List<net.minecraft.world.level.levelgen.structure.StructurePiece> pieces, BlockPos city) {
        if (!io.github.rowena151.endoverhaul.config.EndOverhaulConfig.cityAltars()) return;
        var spot = io.github.rowena151.endoverhaul.city.CityTops.find(pieces);
        require(spot != null, "the city at " + city + " has no tower top for its altar");
        EndOverhaul.LOGGER.info("SMOKE the altar of the city at {} stands at {}", city, spot.altar());
        require(end.getBlockState(spot.altar()).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get()), "no altar at " + spot.altar() + ": " + end.getBlockState(spot.altar()));
        require(!end.getBlockState(spot.altar().below()).isAir(), "the altar at " + spot.altar() + " stands on nothing");
        for (var p : pieces) {
            String t = p.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(end)).getString("Template");
            require(!t.contains("tower_top") && !t.equals("hall") || p.getBoundingBox().minY() < spot.altar().getY() - 4, "a taller tower than the altar's stands at " + p.getBoundingBox());
        }
        var first = end.getBlockState(spot.ladder().get(0));
        boolean beam = first.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get());
        if (beam) {
            double[] stops = io.github.rowena151.endoverhaul.gravity.Shaft.stops(end, spot.ladder().get(0), 16);
            require(io.github.rowena151.endoverhaul.gravity.Push.shaft(first) && stops[stops.length - 1] == spot.altar().getY(), "the beam to the altar runs to " + java.util.Arrays.toString(stops));
        } else for (BlockPos q : spot.ladder()) {
            var s = end.getBlockState(q);
            require(s.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LADDER.get()) && s.canSurvive(end, q), "the ladder to the altar is broken at " + q + ": " + s);
        }
        BlockPos out = spot.ladder().get(spot.ladder().size() - 1).above();
        require(end.getBlockState(out).getCollisionShape(end, out).isEmpty() && end.getBlockState(out.above()).getCollisionShape(end, out.above()).isEmpty(), "the hatch at " + out + " is blocked");
        // The steps up its tower: a slab or ladder on every level of the round shaft below the top.
        BlockPos mid = spot.column();
        // The way there from the city's foot: whole pieces, each against the next, and a floor all along its bridges.
        var way = new java.util.ArrayList<net.minecraft.world.level.levelgen.structure.BoundingBox>();
        int bridges = 0;
        for (var p : pieces) {
            if (!(p instanceof io.github.rowena151.endoverhaul.city.CityPiece cp) || !cp.endoverhaul$sound() || p instanceof io.github.rowena151.endoverhaul.city.CityLiftPiece || p instanceof io.github.rowena151.endoverhaul.city.CityBeamPiece) continue;
            var b = p.getBoundingBox();
            way.add(b);
            if (!p.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(end)).getString("Template").equals("bridge_piece")) continue;
            bridges++;
            boolean alongX = b.getXSpan() < b.getZSpan(); // 5 wide, 4 long
            for (int i = 0; i < (alongX ? b.getXSpan() : b.getZSpan()); i++) {
                boolean floor = false;
                for (int k = 1; k <= 3; k++) floor |= !end.getBlockState(alongX ? new BlockPos(b.minX() + i, b.minY(), b.minZ() + k) : new BlockPos(b.minX() + k, b.minY(), b.minZ() + i)).isAir();
                require(floor, "the bridge to the altar's tower is broken in " + b);
            }
        }
        var reached = new java.util.ArrayDeque<>(java.util.List.of(pieces.get(0).getBoundingBox()));
        boolean there = false;
        way.remove(pieces.get(0).getBoundingBox());
        while (!reached.isEmpty()) {
            var at = reached.poll().inflatedBy(1);
            there |= at.intersects(spot.top());
            for (var it = way.iterator(); it.hasNext(); ) {
                var b = it.next();
                if (!at.intersects(b)) continue;
                reached.add(b);
                it.remove();
            }
        }
        require(there && way.isEmpty(), "the altar's tower at " + spot.altar() + " is cut off from the city's foot");
        EndOverhaul.LOGGER.info("SMOKE the way to that altar crosses {} spans of bridge", bridges);
        for (var p : pieces) {
            var b = p.getBoundingBox();
            if (!(p instanceof io.github.rowena151.endoverhaul.city.CityPiece cp) || !cp.endoverhaul$sound() || !b.isInside(new BlockPos(mid.getX(), b.minY(), mid.getZ()))
                    || !p.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(end)).getString("Template").endsWith("tower_piece")) continue;
            // where its beam runs the winding steps may give way to it
            if (pieces.stream().anyMatch(q -> q instanceof io.github.rowena151.endoverhaul.city.CityBeamPiece up && up.foot().getX() == mid.getX() && up.foot().getZ() == mid.getZ()
                    && end.getBlockState(up.foot()).is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get()))) break;
            for (int y = b.minY(); y <= b.maxY(); y++) {
                boolean step = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++)
                        step |= !end.getBlockState(new BlockPos(b.getCenter().getX() + dx, y, b.getCenter().getZ() + dz)).isAir();
                require(step, "the altar's tower has lost its step at height " + y + " in " + b);
            }
        }
    }

    private static boolean spentWholeAltar(ServerLevel level, BlockPos at) {
        var st = level.getBlockState(at);
        return st.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get()) && st.getValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT)
                && level.getBlockEntity(at) instanceof io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity a && a.whole();
    }

    private static BlockPos eyrieVault(ServerLevel end, Cluster c, int e) {
        int[] s = io.github.rowena151.endoverhaul.dragon.EyrieLayout.spire(c.centerX() * e, c.centerZ() * e,
                io.github.rowena151.endoverhaul.config.EndOverhaulConfig.spireOffset());
        for (int dx = -16; dx <= 16; dx += 16)
            for (int dz = -16; dz <= 16; dz += 16) end.getChunk((s[0] + dx) >> 4, (s[1] + dz) >> 4, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -16; dx <= 16; dx++)
            for (int dz = -16; dz <= 16; dz++)
                for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight(); y++)
                    if (end.getBlockState(q.set(s[0] + dx, y, s[1] + dz)).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.EYRIE_VAULT.get())) return q.immutable();
        return null;
    }

    /** Chain Posts on the surface of the chunks within {@code r} chunks of End block (x, z). */
    private static List<BlockPos> postsAround(ServerLevel level, int x, int z, int r, net.minecraft.world.level.block.Block postBlock) {
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                ChunkAccess chunk = level.getChunk((x >> 4) + dx, (z >> 4) + dz, ChunkStatus.FULL, true);
                for (int bx = 0; bx < 16; bx++)
                    for (int bz = 0; bz < 16; bz++) {
                        int wx = chunk.getPos().getMinBlockX() + bx, wz = chunk.getPos().getMinBlockZ() + bz;
                        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(chunk, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, bx, bz);
                        for (int dy = 1; dy >= -3; dy--) {
                            BlockPos p = new BlockPos(wx, y + dy, wz);
                            if (chunk.getBlockState(p).is(postBlock)) out.add(p);
                        }
                    }
            }
        return out;
    }

    /** No solid block in the 3x3 around {@code p} at its height and the one above. */
    /** Whether a tear spire (its blocks through the tears' surface) stands within {@code SPIRE_REACH} blocks of column (x, z). */
    private static boolean spireNear(ServerLevel level, int x, int z) {
        for (int dx = -SPIRE_REACH; dx <= SPIRE_REACH; dx++)
            for (int dz = -SPIRE_REACH; dz <= SPIRE_REACH; dz++)
                if (dx * dx + dz * dz <= SPIRE_REACH * SPIRE_REACH && spireBlock(level.getBlockState(new BlockPos(x + dx, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL, z + dz)))
                        && spireBlock(level.getBlockState(new BlockPos(x + dx, io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL - 1, z + dz)))) return true;
        return false;
    }

    /** What TearSpireFeature builds with (only a spire puts these through the tears' surface; islands are End Stone). */
    private static boolean spireBlock(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(net.minecraft.world.level.block.Blocks.OBSIDIAN) || s.is(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN)
                || s.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST);
    }

    /** How far from a stand's crystal, where it breaks the tears, its others and its foot may lie under them. */
    private static final int SPIRE_REACH = 13;

    private static boolean open(ServerLevel level, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 1, 1)))
            if (level.getBlockState(q).isSolid()) return false;
        return true;
    }

    /** Highest non-air block in the column after full generation, or -1 if the column is empty. */
    /**
     * Land on the Eyrie's island for spawn checks: the old spot 24 blocks east of the centre, walked away from the perch
     * until it is clear of the breath zone (where nothing spawns) and still high island ground.
     */
    private static int[] eyrieLifeSpot(net.minecraft.server.MinecraftServer server, ServerLevel end, io.github.rowena151.endoverhaul.lattice.Cluster gc, int ge) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
        int x = gc.centerX() * ge + 24, z = gc.centerZ() * ge;
        for (int i = 0; i < 40; i++, z -= 4)
            if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.breathDepth(end.getSeed(), x + 0.5, z + 0.5) <= 0
                    && io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z) >= 40)
                return new int[] {x, z};
        return new int[] {gc.centerX() * ge + 24, gc.centerZ() * ge};
    }

    /**
     * The Grove ground at End (x, z), through chorus, sprouts and moss to the soil: 0 End Stone, 1 Crusted, 2 Pebbled,
     * 3 Chorus Loam, 4 anything else; -1 where there is no land.
     */
    /** Whether End column (x, z) lies in or beside a Chorus Grove pocket as the soil pass reads it (one 16-block grid step round). */
    private static boolean nearPocket(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int x, int z) {
        for (int dx = -16; dx <= 16; dx += 16)
            for (int dz = -16; dz <= 16; dz += 16)
                if (io.github.rowena151.endoverhaul.bloom.GroveCoverFeature.soilDepth(l, x + dx, z + dz) > 0) return true;
        return false;
    }

    private static int groveGround(ServerLevel end, int x, int z, net.minecraft.world.level.block.Block moss, net.minecraft.world.level.block.Block crust,
            net.minecraft.world.level.block.Block pebble, net.minecraft.world.level.block.Block loam) {
        var ch = end.getChunk(x >> 4, z >> 4);
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        if (y < 8) return -1;
        var st = ch.getBlockState(new BlockPos(x, y, z));
        while (y > 8 && (st.isAir() || st.is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT) || st.is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER)
                || st.is(moss) || !st.isCollisionShapeFullBlock(end, new BlockPos(x, y, z)))) st = ch.getBlockState(new BlockPos(x, --y, z));
        return st.is(net.minecraft.world.level.block.Blocks.END_STONE) ? 0 : st.is(crust) ? 1 : st.is(pebble) ? 2 : st.is(loam) ? 3 : 4;
    }

    private static int top(ServerLevel level, int x, int z) {
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        // the ground: the sky layer's islands (docs/22) stand over groundCeiling and are checked on their own
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Math.min(level.getMaxBuildHeight() - 1, io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()), z);
        for (; p.getY() >= level.getMinBuildHeight(); p.move(0, -1, 0))
            if (!chunk.getBlockState(p).isAir()) return p.getY();
        return -1;
    }

    /**
     * Every End structure the furniture rule covers: no Overworld furniture or wood in any of them (Rowen, round 3).
     */
    private static final String[] END_STRUCTURES = {"minecraft:end_city", "endoverhaul:first_well", "endoverhaul:arrival_room",
            "endoverhaul:ender_relay", "endoverhaul:eyrie_landing", "endoverhaul:eyrie_arena", "endoverhaul:eyrie_spire", "endoverhaul:keeper_dungeon", "endoverhaul:rift_outpost", "endoverhaul:wild_dungeon"};
    /** Fails if a chest, a barrel or any other furniture of the Overworld stands in the box (docs/10: nothing of the End's is kept in one). */
    static void noOverworldFurniture(ServerLevel end, String what, BlockPos from, BlockPos to) {
        for (BlockPos q : BlockPos.betweenClosed(from, to)) {
            var st = end.getBlockState(q);
            require(!st.is(OVERWORLD_FURNITURE) || EndOverhaul.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace()),
                    "Overworld furniture in " + what + ": " + st + " at " + q.toShortString());
        }
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> OVERWORLD_FURNITURE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, EndOverhaul.id("overworld_furniture"));

    /** The Well Heart in the column (x, z) of the End (its chunk loaded), or null. */
    /**
     * Whether the old well at {@code st} planned its reliquary niche: off an islet, a well with no ground out on any
     * axis has none (it would hang over the edge), so the smoke looks for the nearest one that does.
     */
    private static boolean hasNiche(ServerLevel end, io.github.rowena151.endoverhaul.lattice.FirstWellSites.Site st) {
        var start = end.getChunk(st.chunkX(), st.chunkZ(), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream()
                .filter(x -> x.isValid() && x.getPieces().get(0) instanceof io.github.rowena151.endoverhaul.structure.FirstWellPiece).findFirst();
        if (start.isEmpty()) return true; // not here: the check below says so
        var piece = (io.github.rowena151.endoverhaul.structure.FirstWellPiece) start.get().getPieces().get(0);
        if (piece.layout().vault() != null) return true;
        EndOverhaul.LOGGER.info("SMOKE old well at {}, {} has no ground for its niche; trying the next", st.x(), st.z());
        return false;
    }

    private static BlockPos wellHeart(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4);
        for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight(); y--) {
            BlockPos q = new BlockPos(x, y, z);
            if (end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModFirst.WELL_HEART.get())) return q;
        }
        return null;
    }

    static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
