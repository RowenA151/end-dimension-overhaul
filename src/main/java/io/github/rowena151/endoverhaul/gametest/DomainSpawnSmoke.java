package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.BreathZoneLife;
import io.github.rowena151.endoverhaul.entity.GrazerSpawner;
import io.github.rowena151.endoverhaul.entity.WyrmSpawner;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The smoke test's check that dragon domains are not empty of life (Rowen, Dec 21: "mobs definitely need to be able to
 * spawn inside dragon domains"). Land columns across the spawn cluster's living domain, outside the breath zone, are put
 * through vanilla's natural-spawn gates for an Enderman (the biome's list, the ground, the light and placement checks,
 * the position check); nearly all must pass, Breath Moss ground too (its glow shut them out before {@code domainEndermanLight}). Grazers and Wyrms must come to a player standing in the
 * domain. Then the domain is marked slain and the Endermen must still spawn (a quiet domain is not lifeless); the
 * breath zone round the perch keeps refusing them (T13, kept on purpose). The registry entry is restored after.
 */
final class DomainSpawnSmoke {
    private DomainSpawnSmoke() {}

    private static void require(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    /** Why an Enderman could not spawn at a spot, or null if it could. */
    static String enderman(ServerLevel end, BlockPos at) {
        var list = end.getBiome(at).value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap();
        if (list.stream().noneMatch(d -> d.type == EntityType.ENDERMAN)) return "biome";
        if (!SpawnPlacements.isSpawnPositionOk(EntityType.ENDERMAN, end, at)) return "ground";
        if (!SpawnPlacements.checkSpawnRules(EntityType.ENDERMAN, end, MobSpawnType.NATURAL, at, end.random))
            return end.getBrightness(LightLayer.BLOCK, at) > end.dimensionType().monsterSpawnBlockLightLimit() ? "light " + end.getBrightness(LightLayer.BLOCK, at) : "placement";
        EnderMan m = EntityType.ENDERMAN.create(end);
        if (m == null) return "create";
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        try {
            if (!end.noCollision(m)) return "room";
            if (!EventHooks.checkSpawnPosition(m, end, MobSpawnType.NATURAL)) return "position";
        } finally {
            m.discard();
        }
        return null;
    }

    /**
     * Land spots across a domain, outside the breath zone; at most {@code max}. Each is the highest place in its column a
     * mob could stand, as vanilla's natural spawner finds one (it tries every height up to the surface): a sturdy top
     * with three blocks clear over it. So under a Chorus Grove's Pith Canopy the spot is the grove floor (or an open
     * branch), not the top of a pith trunk whose chorus crown leaves no room (Dec 21: the canopy's tops were counted as
     * refusals, though the floor under them spawns).
     */
    static java.util.List<BlockPos> spots(ServerLevel end, ClusterLattice l, Cluster c, int max) {
        int e = l.settings().endScale();
        int cx = c.centerX() * e, cz = c.centerZ() * e;
        double rad = c.domainRadius() * e;
        var out = new java.util.ArrayList<BlockPos>();
        for (int k = 0; k < 64 && out.size() < max; k++) {
            double a = k * 25 % 64 * Math.PI * 2 / 64 + 0.07; // 25: the first few rays already point all round the domain
            for (double r = 120; r < rad * 0.85 && out.size() < max; r += SPOT_STEP) {
                int x = cx + (int) Math.round(Math.cos(a) * r), z = cz + (int) Math.round(Math.sin(a) * r);
                if (BreathZoneLife.refused(end, x + 0.5, z + 0.5) || Domains.at(end, x + 0.5, z + 0.5) == null) continue;
                end.getChunk(x >> 4, z >> 4);
                BlockPos at = standable(end, x, z);
                if (at == null) continue;
                out.add(at);
            }
        }
        return out;
    }

    /** Blocks between two spots of a ray. Close together, so the 160 spots lie on a few rays: 240 at 40 blocks brought in up to 37,000 chunks. */
    private static final int SPOT_STEP = 20;

    /** Blocks down from the surface a spot is looked for (deeper is a cave, not the island's top). */
    static final int SPOT_DEPTH = 40;

    /** The highest spot in column (x, z) a mob could stand on: sturdy, dry ground with three blocks clear over it; null if none near the top. */
    static BlockPos standable(ServerLevel end, int x, int z) {
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
        if (top <= end.getMinBuildHeight() + 2) return null;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = top; y > top - SPOT_DEPTH && y > end.getMinBuildHeight() + 2; y--) {
            BlockPos below = new BlockPos(x, y - 1, z);
            if (!end.getFluidState(below).isEmpty()) return null; // the void-tear sea: not land
            if (!end.getBlockState(below).isFaceSturdy(end, below, net.minecraft.core.Direction.UP)) continue;
            boolean clear = true;
            for (int k = 0; k < 3 && clear; k++) {
                p.set(x, y + k, z);
                clear = end.getBlockState(p).getCollisionShape(end, p).isEmpty() && end.getFluidState(p).isEmpty();
            }
            if (clear) return new BlockPos(x, y, z);
        }
        return null;
    }

    /** Biomes that list no Endermen on purpose: the sky layer's, the small cave biomes and the Hanging Waters (water burns them). A land biome that loses them still fails. */
    private static final java.util.Set<String> NO_ENDERMEN = java.util.Set.of("starward_shoals", "moult", "wyrm_cradle", "halo", "high_roost",
            "weeping_grotto", "lantern_hollow", "crystal_hollow", "heart_hollow", "deep_breach", "hanging_waters");
    /** Most spots that may be left out as their biome's design: past this the check would say nothing about the domain. */
    private static final double MAX_EXCUSED = 0.25;

    /** Endermen over the spots: passes, Breath Moss spots, Breath Moss passes, and the reasons refused (logged). */
    static int[] endermen(ServerLevel end, java.util.List<BlockPos> spots, String label) {
        var why = new java.util.TreeMap<String, Integer>();
        int pass = 0, moss = 0, mossPass = 0, excused = 0;
        for (BlockPos p : spots) {
            boolean onMoss = end.getBlockState(p.below()).is(ModBloom.BREATH_MOSS.get());
            String r = enderman(end, p);
            if (onMoss) moss++;
            if (r == null) {
                pass++;
                if (onMoss) mossPass++;
                continue;
            }
            String biome = end.getBiome(p).unwrapKey().map(k -> k.location().getPath()).orElse("?");
            why.merge(r + "@" + biome, 1, Integer::sum);
            // Since biomes lie anywhere by noise (PR 385) a domain can hold ground that refuses Endermen by its own design:
            // a sky, cave or deep biome's quart over the land (NO_ENDERMEN: they list none), or the glow of a giant Duskcap's cap
            // (light 11, over domainEndermanLight) over the floor of a Duskcap Forest. Those spots are not counted.
            // Nor is Worn End Stone, which nothing spawns on wherever it lies (a wind stack's beds, a causeway).
            if (r.equals("placement") && end.getBlockState(p.below()).is(io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get()) || r.equals("biome") && NO_ENDERMEN.contains(biome) || r.startsWith("light ") && biome.equals("duskcap_forest")) excused++;
        }
        EndOverhaul.LOGGER.info("SMOKE Endermen in a {} domain: {} of {} land spots pass ({} of {} on Breath Moss, {} refused by their biome's design); refused: {}", label, pass, spots.size(),
                mossPass, moss, excused, why);
        return new int[] {pass, moss, mossPass, excused};
    }

    static void check(ServerLevel end, ClusterLattice l) {
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale();
        var reg = DomainRegistry.get(end.getServer());
        Domain d = Domains.at(end, c.centerX() * e + 200.5, c.centerZ() * e + 0.5);
        require(d != null, "no domain 200 blocks from the spawn Eyrie");
        var before = reg.touch(d, end.getGameTime());
        require(before.state() == DomainState.ACTIVE, "the spawn domain is " + before.state() + " at the start");
        var spots = spots(end, l, c, 160);
        require(spots.size() >= 40, "only " + spots.size() + " land spots in the spawn domain");

        // A living domain: Endermen on its ground, Breath Moss included.
        int[] living = endermen(end, spots, "living");
        require(living[3] <= spots.size() * MAX_EXCUSED, living[3] + " of " + spots.size() + " land spots in a living domain are in biomes that refuse Endermen");
        require(living[0] >= (spots.size() - living[3]) * 0.9, "Endermen pass on only " + living[0] + " of " + (spots.size() - living[3]) + " land spots in a living domain ("
                    + living[3] + " more refused by their biome's design)");
        require(living[2] * 2 >= living[1], "Endermen pass on only " + living[2] + " of " + living[1] + " Breath Moss spots in a living domain");

        // The domain's own creatures come to a player standing in it.
        var p = FakePlayerFactory.getMinecraft(end);
        int grazers = 0, wyrms = 0;
        for (int i = 0; i < spots.size() && (grazers == 0 || wyrms == 0); i += 3) {
            BlockPos s = spots.get(i);
            if (Domains.life(end, s.getX() + 0.5, s.getZ() + 0.5) < 0.5) continue;
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -5; dz <= 5; dz++) end.getChunk((s.getX() >> 4) + dx, (s.getZ() >> 4) + dz);
            p.moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
            for (int t = 0; t < 8 && grazers == 0; t++) {
                var g = GrazerSpawner.trySpawnNear(end, p, false);
                grazers += g.size();
                g.forEach(Entity::discard);
            }
            for (int t = 0; t < 8 && wyrms == 0; t++) {
                var w = WyrmSpawner.trySpawnNear(end, p, false);
                wyrms += w.size();
                w.forEach(Entity::discard);
            }
        }
        EndOverhaul.LOGGER.info("SMOKE domain creatures near a player in the living domain: {} Grazers, {} Wyrms", grazers, wyrms);
        require(grazers > 0, "no Grazer herd came to a player in the living spawn domain");
        require(wyrms > 0, "no Wyrm came to a player in the living spawn domain");

        // A quiet domain still has Endermen.
        try {
            reg.setState(d, DomainState.SLAIN, end.getGameTime());
            int[] quiet = endermen(end, spots, "quiet");
            require(quiet[0] >= (spots.size() - quiet[3]) * 0.9, "Endermen pass on only " + quiet[0] + " of " + (spots.size() - quiet[3]) + " land spots in a quiet domain ("
                    + quiet[3] + " more refused by their biome's design)");
        } finally {
            reg.restore(d.key(), before);
        }

        // The breath zone round the perch stays lifeless (T13, on purpose).
        int[] perch = Domains.perch(end, d);
        BlockPos nest = new BlockPos(perch[0] + 30, 0, perch[1]);
        if (BreathZoneLife.refused(end, nest.getX() + 0.5, nest.getZ() + 0.5)) {
            end.getChunk(nest.getX() >> 4, nest.getZ() >> 4);
            BlockPos at = nest.atY(io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, nest.getX(), nest.getZ()));
            String r = enderman(end, at);
            require(r != null, "an Enderman can spawn in the breath zone at " + at);
            EndOverhaul.LOGGER.info("SMOKE breath zone at {} refuses an Enderman ({})", at.toShortString(), r);
        }
    }
}
