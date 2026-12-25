package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.dragon.RagwingNest;
import io.github.rowena151.endoverhaul.home.BroodGifts;
import io.github.rowena151.endoverhaul.home.BroodHeartBlock;
import io.github.rowena151.endoverhaul.home.HomeKind;
import io.github.rowena151.endoverhaul.home.Homes;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModHomes;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** The nests of Veilwings and Elder Wyrms on real land: each has its place, its boughs and its Brood Heart. */
final class BroodHomesSmoke {
    private BroodHomesSmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        int all = 0, bare = 0;
        for (int i = -10; i < 10; i++)
            for (int j = -10; j < 10; j++) {
                all++;
                if (SkyHomes.islands(end, i, j).isEmpty()) bare++;
            }
        long from = System.nanoTime();
        for (int i = 40; i < 43; i++) for (int j = 40; j < 43; j++) SkyHomes.islands(end, i, j);
        long found = System.nanoTime();
        for (int k = 0; k < 1000; k++) for (int i = 40; i < 43; i++) for (int j = 40; j < 43; j++) SkyHomes.layVeilwing(end, i, j);
        EndOverhaul.LOGGER.info("SMOKE homes: a player's look round, once a second, takes {} microseconds, the first one over new sky {}", (System.nanoTime() - found) / 1000000, (found - from) / 1000);
        EndOverhaul.LOGGER.info("SMOKE homes: {} of {} stretches of sky have no island for a Veilwing's nest", bare, all);
        SmokeTest.require(bare * 10 <= all, bare + " of " + all + " stretches of sky have no island for a Veilwing's nest");
        // what comes home by itself must be let in: an animal's own rule asks for light, and there is none out here
        for (var type : java.util.List.of(io.github.rowena151.endoverhaul.registry.ModSkyLife.SKY_DRAGON.get(), io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get(), io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get())) {
            var m = type.create(end);
            m.moveTo(0.5, 400, 0.5, 0, 0);
            SmokeTest.require(m.checkSpawnRules(end, net.minecraft.world.entity.MobSpawnType.NATURAL), m.getType().toShortString() + " refuses to come into the End's dark");
        }
        int seen = 0, moved = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1 && seen < 5; j++) {
                var islands = SkyHomes.islands(end, i, j);
                BlockPos nest = null;
                for (int k = 0; k < islands.size() && nest == null; k++) {
                    int[] s = islands.get(k);
                    int r = HomesConfig.veilwingNest() + RagwingNest.SPREAD;
                    for (int cx = s[0] - r >> 4; cx <= s[0] + r >> 4; cx++) for (int cz = s[2] - r >> 4; cz <= s[2] + r >> 4; cz++) end.getChunk(cx, cz);
                    nest = SkyHomes.layVeilwing(end, i, j);
                    if (nest == null) {
                        moved++;
                        EndOverhaul.LOGGER.info("SMOKE homes: passed over {} {} {} radius {}", s[0], s[1], s[2], s[3]);
                    }
                }
                if (islands.isEmpty()) continue;
                SmokeTest.require(nest != null, "no nest in the stretch of sky " + i + "," + j + " with " + islands.size() + " islands");
                heart(end, SkyHomes.veilwing(end, nest.getX(), nest.getZ()), HomeKind.VEILWING);
                int laid = 0;
                for (BlockPos p : BlockPos.betweenClosed(nest.offset(-16, -5, -16), nest.offset(16, 12, 16)))
                    if (end.getBlockState(p).is(Blocks.BONE_BLOCK) || end.getBlockState(p).is(ModChorusWood.CHORUS_WOOD.get())) laid++;
                SmokeTest.require(laid > 60, "only " + laid + " boughs and bones in the nest at " + nest);
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                    for (int up = 3; up < 9; up++) SmokeTest.require(end.getBlockState(nest.offset(dx, up, dz)).isAir(), "over the nest at " + nest + " hangs " + end.getBlockState(nest.offset(dx, up, dz)));
                EndOverhaul.LOGGER.info("SMOKE homes: a Veilwing's nest at {} ({} blocks)", nest, laid);
                if (seen == 0) eyas(end, SkyHomes.veilwing(end, nest.getX(), nest.getZ()));
                seen++;
            }
        SmokeTest.require(seen > 0, "no Veilwing's nest near the origin");
        EndOverhaul.LOGGER.info("SMOKE homes: {} nests, {} islands passed over", seen, moved);
        int e = l.settings().endScale(), perches = 0;
        for (int i = 0; i < 2; i++) {
            var c = l.cluster(i, 0);
            var r = io.github.rowena151.endoverhaul.skylayer.SkyLayout.roost(l, io.github.rowena151.endoverhaul.config.SkyConfig.layout(), c);
            if (r.crags().isEmpty()) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) end.getChunk((r.nest()[0] >> 4) + dx, (r.nest()[2] >> 4) + dz);
            SkyHomes.layPerch(end, c.centerX() * (double) e, c.centerZ() * (double) e);
            heart(end, SkyHomes.elderAbove(end, c.centerX() * (double) e, c.centerZ() * (double) e), HomeKind.ELDER_WYRM);
            perches++;
        }
        SmokeTest.require(perches > 0, "no Elder Perch over the first two clusters");
    }

    private static void heart(ServerLevel end, Homes.Home h, HomeKind kind) {
        SmokeTest.require(h.heart() != null, "no heart in the nest at " + h.nest());
        var s = end.getBlockState(h.heart());
        SmokeTest.require(s.is(ModHomes.BROOD_HEART.get()) && s.getValue(BroodHeartBlock.KIND) == kind, "at the heart of " + h.key + " is " + s);
        SmokeTest.require(!end.getBlockState(h.heart().below()).isAir(), "the heart at " + h.heart() + " hangs in the air");
    }

    /** The Eyas of a fed Veilwing's heart lives on its island and comes down there, not on the land or in the void below it. */
    private static void eyas(ServerLevel end, Homes.Home h) {
        BlockPos at = h.heart();
        for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) end.getChunk((at.getX() >> 4) + i, (at.getZ() >> 4) + j);
        var food = new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModFoods.VOIDFISH.get(), 64);
        for (int i = 0; i < io.github.rowena151.endoverhaul.config.FamilyConfig.heartFood(); i++)
            SmokeTest.require(BroodGifts.offer(end, at, food, null), "the heart at " + at + " takes no food");
        BroodGifts.hasten(end, at);
        for (int i = 0; i < 3 && "due".equals(BroodGifts.says(end, at).key()); i++) end.getBlockState(at).tick(end, at, end.random);
        YoungDragon d = null;
        for (var e : end.getEntities().getAll()) if (e instanceof YoungDragon y && at.equals(y.heart())) d = y;
        SmokeTest.require(d != null && d.isVeil(), "no Eyas came to the Veilwing's nest at " + at + ", which says " + BroodGifts.says(end, at));
        int sat = 0;
        for (int i = 0; i < 6000 && sat < 100; i++) {
            d.tickCount++;
            d.tick();
            SmokeTest.require(!d.isRemoved() && d.getY() > at.getY() - 40, "after " + i + " ticks the Eyas is at " + d.position() + ", its nest at " + at);
            if (i > 200 && d.isPerched()) sat++;
        }
        EndOverhaul.LOGGER.info("SMOKE homes: an Eyas raised at {} sits at {}", at, d.position());
        d.discard();
        BroodGifts.gone(end, d);
        SmokeTest.require(sat == 100, "it never came down on its island");
    }
}
