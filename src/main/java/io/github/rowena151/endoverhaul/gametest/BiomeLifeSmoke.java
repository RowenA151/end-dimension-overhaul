package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.biomelife.BiomeSpawns;
import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The smoke test's check for something to find and to fear in the thin biomes (docs/11, 2026-12-20): every urn biome
 * lists the urn feature, takes one on its ground with its own loot table (and natural urns met on the way are counted);
 * an Aberrant walks in on First Margin ground, a Shellless Shulker on Crystal Shelf ground, a Seam Crawler under a dim
 * Duskcap (a lit cap refuses it), a Peeled on a Ribbon strip, and a Tear Cube on an alive Breath Fen's pool.
 */
final class BiomeLifeSmoke {
    private BiomeLifeSmoke() {}

    private static void require(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    /** Whether no structure stands on the chunk at (x, z) or those round it: a city over a small patch leaves it little ground to grow on. */
    static boolean unbuilt(ServerLevel end, int x, int z) {
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++)
                if (!end.getChunk((x >> 4) + i, (z >> 4) + j, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().isEmpty()) return false;
        return true;
    }

    /**
     * Whether generated End (x, z) is mostly dry island: at least 6 of 9 columns 16 apart round it stand above the
     * void-tear sea. PatchSearch's island height is the islands' plan, before the sea and the rough terrain cut it, so a
     * spot it finds can be open sea. Loads the chunks it looks at (server thread).
     */
    static boolean dryLand(ServerLevel end, int x, int z) {
        int dry = 0;
        for (int dx = -16; dx <= 16; dx += 16)
            for (int dz = -16; dz <= 16; dz += 16) {
                end.getChunk((x + dx) >> 4, (z + dz) >> 4); // the level's height reads the floor in an unloaded chunk
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x + dx, z + dz);
                if (top > end.getMinBuildHeight() + 1 && end.getFluidState(new BlockPos(x + dx, top - 1, z + dz)).isEmpty()) dry++;
            }
        return dry >= 6;
    }

    private static String biome(ServerLevel end, BlockPos at) {
        return end.getBiome(at).unwrapKey().map(k -> k.location().getPath()).orElse("?");
    }

    /** A column in {@code zone} whose surface biome is {@code biome}, with ground under it; null if none in the tries. */
    private static int[] column(ServerLevel end, ClusterLattice l, EndZones.Zone zone, String biome, long seed, int minIsland) {
        var r = new java.util.Random(seed);
        int looked = 0;
        for (int i = 0; i < 200000 && looked < 40; i++) {
            int x = r.nextInt(400000) - 200000, z = r.nextInt(400000) - 200000;
            if (EndBiomes.zone(l, x, z) != zone) continue;
            if (minIsland > 0 && ClusterIslandsDensity.height(l, x, z) < minIsland) continue;
            looked++;
            end.getChunk(x >> 4, z >> 4);
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= 2 || !biome(end, new BlockPos(x, y, z)).equals(biome)) continue;
            return new int[] {x, z, y};
        }
        return null;
    }

    /** Places of a biome an urn is tried at before the check gives up. */
    private static final int URN_SPOTS = 4;

    static void check(ServerLevel end, ClusterLattice l) {
        var biomes = end.registryAccess().registryOrThrow(Registries.BIOME);
        var urnKey = ResourceKey.create(Registries.PLACED_FEATURE, EndOverhaul.id("wayfarer_urn"));
        Object[][] urnBiomes = {{"ribbons", EndZones.Zone.RIBBON, 0}, {"void_kelp_forest", EndZones.Zone.DEEP, 30},
                {"duskcap_forest", EndZones.Zone.MUSHROOM, 30}, {"first_margin", EndZones.Zone.MARGIN, 30}};
        int natural = 0;
        StringBuilder log = new StringBuilder();
        for (Object[] u : urnBiomes) {
            String b = (String) u[0];
            var holder = biomes.get(EndOverhaul.id(b));
            require(holder != null && holder.getGenerationSettings().features().stream().anyMatch(set -> set.stream().anyMatch(f -> f.is(urnKey))),
                    b + " has no wayfarer's urn feature");
            String id = "endoverhaul:" + b;
            // Several spots: caps close to each other in neighbouring chunks give way to whichever chunk is decorated first, so
            // one spot's open ground can be roofed over in one run and free in the next.
            BlockPos placed = null;
            StringBuilder looked = new StringBuilder();
            for (int spot = 0; spot < URN_SPOTS && placed == null; spot++) {
                int[] at = column(end, l, (EndZones.Zone) u[1], b, 31 + b.hashCode() + spot, (Integer) u[2]);
                if (at == null) break; // each vain search loads thousands of chunks
                looked.append(' ').append(at[0]).append(',').append(at[1]);
                // natural urns on the 3x3 chunks round the spot (logged: they are rare)
                for (int cx = -1; cx <= 1; cx++)
                    for (int cz = -1; cz <= 1; cz++)
                        for (var be : end.getChunk((at[0] >> 4) + cx, (at[1] >> 4) + cz).getBlockEntities().values())
                            if (be instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null && pot.getLootTable().location().getPath().startsWith("pots/wayfarer_"))
                                natural++;
                var rnd = net.minecraft.util.RandomSource.create(7);
                for (int dx = -12; dx <= 12 && placed == null; dx += 3)
                    for (int dz = -12; dz <= 12 && placed == null; dz += 3) {
                        int x = at[0] + dx, z = at[1] + dz;
                        if (!biome(end, new BlockPos(x, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z), z)).equals(b)) continue;
                        placed = WayfarerUrnFeature.placeAt(end, x, z, Heightmap.Types.WORLD_SURFACE, rnd, id);
                    }
            }
            require(!looked.isEmpty(), "found no " + b + " ground to look for urns on");
            require(placed != null, "no " + b + " ground near any of" + looked + " took an urn");
            require(end.getBlockState(placed).is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get()), "the urn at " + placed + " is " + end.getBlockState(placed));
            require(end.getBlockEntity(placed) instanceof DecoratedPotBlockEntity pot && pot.getLootTable() != null
                    && pot.getLootTable().equals(WayfarerUrnFeature.lootTable(id)), "the urn at " + placed + " has no " + b + " loot table");
            require(end.getServer().reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE).containsKey(WayfarerUrnFeature.lootTable(id).location()),
                    "no loot table " + WayfarerUrnFeature.lootTable(id).location());
            log.append(b).append(" urn at ").append(placed.toShortString()).append(" (spots tried:").append(looked).append("); ");
        }
        EndOverhaul.LOGGER.info("SMOKE wayfarers' urns: {}{} natural urns on the chunks looked at", log, natural);

        // Something to fear: each kind spawns on its own biome's ground.
        Object[][] kinds = {{BiomeSpawns.Kind.MARGIN_ABERRANT, EndZones.Zone.MARGIN, "first_margin"},
                {BiomeSpawns.Kind.SHELF_SHELLLESS, EndZones.Zone.SHELF, "crystal_shelf"}};
        for (Object[] k : kinds) {
            var kind = (BiomeSpawns.Kind) k[0];
            List<Mob> made = List.of();
            var r = new java.util.Random(53 + kind.ordinal());
            int tries = 0;
            for (int i = 0; i < 200000 && made.isEmpty() && tries < 60; i++) {
                int x = r.nextInt(400000) - 200000, z = r.nextInt(400000) - 200000;
                if (EndBiomes.zone(l, x, z) != k[1] || ClusterIslandsDensity.height(l, x, z) < 30) continue;
                tries++;
                end.getChunk(x >> 4, z >> 4);
                made = BiomeSpawns.trySpawnAt(end, kind, x, z, 64, false, 1);
            }
            require(!made.isEmpty(), "no " + kind + " could stand on " + tries + " " + k[2] + " spots");
            Mob m = made.get(0);
            require(biome(end, m.blockPosition()).equals(k[2]), kind + " spawned in " + biome(end, m.blockPosition()));
            EndOverhaul.LOGGER.info("SMOKE {} spawned at {} after {} spots", kind, m.blockPosition().toShortString(), tries);
            made.forEach(Entity::discard);
        }

        // Seam Crawlers under a dim Duskcap, never under a lit one.
        var c0 = l.cluster(0, 0);
        int es = l.settings().endScale();
        // A forest the seeded life leaves dim (world gen grows caps lit where the dragons give life, and they stay lit while they live).
        double glowLife = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.mushroomGlowLife();
        int[] mush = PatchSearch.nearest(l, c0.centerX() * es, c0.centerZ() * es, EndZones.Zone.MUSHROOM, 24000, 20,
                (x, z) -> !io.github.rowena151.endoverhaul.life.LifeLook.glows(EndBiomes.potential(l, x, z), glowLife) && dryLand(end, x, z));
        require(mush != null, "no dim Duskcap Forest within 24000 End blocks of the spawn Eyrie");
        List<Mob> crawlers = List.of();
        int shaded = 0;
        BlockPos litTest = null;
        for (int cx = -2; cx <= 2 && crawlers.isEmpty(); cx++)
            for (int cz = -2; cz <= 2 && crawlers.isEmpty(); cz++) {
                var ch = end.getChunk((mush[0] >> 4) + cx, (mush[1] >> 4) + cz);
                for (int bx = 0; bx < 16 && crawlers.isEmpty(); bx++)
                    for (int bz = 0; bz < 16 && crawlers.isEmpty(); bz++) {
                        int x = ch.getPos().getMinBlockX() + bx, z = ch.getPos().getMinBlockZ() + bz;
                        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                        var cap = end.getBlockState(new BlockPos(x, top - 1, z));
                        if (!(cap.getBlock() instanceof DuskcapBlock)) continue;
                        if (cap.getValue(DuskcapBlock.LIT)) {
                            require(BiomeSpawns.underCap(end, x, z, top) == null, "a lit Duskcap at " + x + ", " + z + " shades a crawler spot");
                            continue;
                        }
                        if (BiomeSpawns.underCap(end, x, z, top) == null) continue;
                        shaded++;
                        if (litTest == null) litTest = new BlockPos(x, top - 1, z);
                        if (shaded % 7 == 1) crawlers = BiomeSpawns.trySpawnAt(end, BiomeSpawns.Kind.DUSKCAP_CRAWLER, x, z, top, false, 1);
                    }
            }
        require(shaded > 0, "no shaded ground under a dim Duskcap near " + mush[0] + ", " + mush[1]);
        require(!crawlers.isEmpty(), "no Seam Crawler came up under " + shaded + " dim Duskcap spots near " + mush[0] + ", " + mush[1]);
        EndOverhaul.LOGGER.info("SMOKE Seam Crawler under a dim Duskcap at {} ({} shaded spots looked at)", crawlers.get(0).blockPosition().toShortString(), shaded);
        crawlers.forEach(Entity::discard);
        var was = end.getBlockState(litTest);
        end.setBlock(litTest, was.setValue(DuskcapBlock.LIT, true), 2);
        require(BiomeSpawns.underCap(end, litTest.getX(), litTest.getZ(), litTest.getY() + 1) == null, "a lit cap at " + litTest + " still shades a crawler spot");
        end.setBlock(litTest, was, 2);

        // The Peeled walk the Ribbons.
        io.github.rowena151.endoverhaul.peeled.Peeled peeled = null;
        var pr = new java.util.Random(61);
        int strips = 0;
        for (int i = 0; i < 400000 && peeled == null && strips < 80; i++) {
            int x = pr.nextInt(400000) - 200000, z = pr.nextInt(400000) - 200000;
            if (EndBiomes.zone(l, x, z) != EndZones.Zone.RIBBON) continue;
            end.getChunk(x >> 4, z >> 4);
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= 2 || !biome(end, new BlockPos(x, y, z)).equals("ribbons")) continue;
            strips++;
            peeled = io.github.rowena151.endoverhaul.peeled.PeeledSpawner.trySpawnAt(end, x, z, false);
        }
        require(peeled != null, "no Peeled could stand on " + strips + " Ribbon strip spots");
        EndOverhaul.LOGGER.info("SMOKE a Peeled on a Ribbon strip at {} after {} spots", peeled.blockPosition().toShortString(), strips);
        peeled.discard();

        // Tear Cubes in an alive Breath Fen's pools.
        require(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pondCubeBiomes().contains("endoverhaul:breath_fen"), "breath_fen is not a Tear Cube biome");
        int[] fen = FenSmoke.spot(l, 80000, true);
        if (fen == null) {
            EndOverhaul.LOGGER.info("SMOKE no alive Breath Fen within 80000: Tear Cube spawn there not checked");
            return;
        }
        Mob cube = null;
        int pools = 0;
        for (int cx = -2; cx <= 2 && cube == null; cx++)
            for (int cz = -2; cz <= 2 && cube == null; cz++) {
                var ch = end.getChunk((fen[0] >> 4) + cx, (fen[1] >> 4) + cz);
                for (int bx = 0; bx < 16 && cube == null; bx += 1)
                    for (int bz = 0; bz < 16 && cube == null; bz += 1) {
                        int x = ch.getPos().getMinBlockX() + bx, z = ch.getPos().getMinBlockZ() + bz;
                        BlockPos pool = io.github.rowena151.endoverhaul.pond.TearPondSpawner.poolSurface(end, x, z);
                        if (pool == null || !biome(end, pool).equals("breath_fen")) continue;
                        pools++;
                        cube = io.github.rowena151.endoverhaul.pond.TearPondSpawner.cubeAt(end, pool);
                    }
            }
        if (pools == 0) {
            EndOverhaul.LOGGER.info("SMOKE the alive Breath Fen at {}, {} has no open pool in reach: Tear Cube spawn there not checked", fen[0], fen[1]);
            return;
        }
        require(cube != null, "no Tear Cube on " + pools + " alive Breath Fen pool columns near " + fen[0] + ", " + fen[1]);
        EndOverhaul.LOGGER.info("SMOKE a Tear Cube on a Breath Fen pool at {} ({} pool columns)", cube.blockPosition().toShortString(), pools);
        cube.discard();
    }
}
