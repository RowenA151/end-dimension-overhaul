package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** What {@link SkySpawner} brings to the dragons' sky: sky dragons, skeins of Wyrms and the odd Elder Wyrm. */
public final class SkyDragonkind {
    private SkyDragonkind() {}

    public static final SkySpawner.Kind
            DRAGON = SkySpawner.kind("sky_dragon", ModSkyLife.SKY_DRAGON).every(SkyLifeConfig::dragonInterval, SkyLifeConfig::dragonChance)
                    .countingOutTo(SkyLifeConfig::despawnDistance)
                    .distance(SkyLifeConfig::dragonSpawnMin, SkyLifeConfig::dragonSpawnMax, true)
                    .air(() -> 12 * SkyLifeConfig.scale(), () -> 8 * SkyLifeConfig.scale())
                    .placedBy((level, near, at, count) -> {
                        if (SkyDragon.shunned(level, near) || SkyHomes.bare(level, at.x, at.z)) return List.of();
                        // the one that lives round here, if it does; of a pair, the second at the other's shoulder
                        var home = SkyHomes.veilwing(level, at.x, at.z);
                        Vec3 from = fromHome(level, near, at, SkyHomes.whereabouts(level, home.key));
                        return BigHomes.bring(level, home, ModSkyLife.SKY_DRAGON.get(), i -> i == 0 ? from
                                : from.add(0, 6, 0).add(Vec3.directionFromRotation(0, level.random.nextFloat() * 360).scale(16 * SkyLifeConfig.scale())));
                    }),
            WYRM = SkySpawner.kind("sky_wyrm", ModWyrms.WYRM).every(SkyLifeConfig::wyrmInterval, () -> 1)
                    .distance(SkyLifeConfig::wyrmSpawnMin, SkyLifeConfig::wyrmSpawnMax, false).count(() -> 1, SkyLifeConfig::wyrmSkein).air(() -> 4, () -> 3)
                    // the wild, grown ones: a rock of hatchlings or a player's own never keeps the skeins away
                    .counting(m -> !(m instanceof Wyrm w && (w.isHatchling() || w.isTended())))
                    .shunning(Skein::shunned),
            ELDER = SkySpawner.kind("sky_elder_wyrm", ModElderWyrms.ELDER_WYRM).every(SkyLifeConfig::elderInterval, SkyLifeConfig::elderChance)
                    .distance(SkyLifeConfig::elderSpawnMin, SkyLifeConfig::elderSpawnMax, true).air(() -> 4, () -> 3)
                    .counting(m -> !(m instanceof ElderWyrm w && w.isTame()))
                    // the nearest Elder Perch's own
                    .placedBy((level, near, at, count) -> BigHomes.bring(level, SkyHomes.elderAbove(level, at.x, at.z), ModElderWyrms.ELDER_WYRM.get(), i -> at));

    /** As far from {@code near} as {@code at}, but on the side its nest is on, if there is clear air there: it flies in from home. */
    private static Vec3 fromHome(ServerLevel level, @Nullable ServerPlayer near, Vec3 at, @Nullable BlockPos nest) {
        if (near == null || nest == null) return at;
        double x = nest.getX() - near.getX(), z = nest.getZ() - near.getZ(), far = Math.hypot(x, z), off = Math.hypot(at.x - near.getX(), at.z - near.getZ());
        if (far < 1) return at;
        off = Math.min(off, far);
        if (off < SkyLifeConfig.dragonSpawnMin()) return at; // too near its nest to come from there
        Vec3 there = new Vec3(near.getX() + x / far * off, at.y, near.getZ() + z / far * off);
        return SkySpawner.fits(level, DRAGON, there) != null ? there : at;
    }

    public static void register() {
        for (SkyLayout.Biome b : SkyLayout.Biome.values()) {
            int i = b.ordinal();
            DRAGON.in(b, () -> SkyLifeConfig.dragonCap(i));
            WYRM.in(b, () -> SkyLifeConfig.wyrmCap(i));
            ELDER.in(b, () -> SkyLifeConfig.elderCap(i));
        }
        SkySpawner.register(DRAGON);
        SkySpawner.register(WYRM);
        SkySpawner.register(ELDER);
    }
}
