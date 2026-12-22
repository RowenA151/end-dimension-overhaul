package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;

/** What {@link SkySpawner} brings to the dragons' sky: sky dragons, skeins of Wyrms and the odd Elder Wyrm. */
public final class SkyDragonkind {
    private SkyDragonkind() {}

    public static final SkySpawner.Kind
            DRAGON = SkySpawner.kind("sky_dragon", ModSkyLife.SKY_DRAGON).every(SkyLifeConfig::dragonInterval, () -> 1)
                    .distance(SkyLifeConfig::dragonSpawnMin, SkyLifeConfig::dragonSpawnMax, true)
                    .air(() -> 12 * SkyLifeConfig.scale(), () -> 8 * SkyLifeConfig.scale()),
            WYRM = SkySpawner.kind("sky_wyrm", ModWyrms.WYRM).every(SkyLifeConfig::wyrmInterval, () -> 1)
                    .distance(SkyLifeConfig::wyrmSpawnMin, SkyLifeConfig::wyrmSpawnMax, false).count(() -> 1, SkyLifeConfig::wyrmSkein).air(() -> 4, () -> 3),
            ELDER = SkySpawner.kind("sky_elder_wyrm", ModElderWyrms.ELDER_WYRM).every(SkyLifeConfig::elderInterval, SkyLifeConfig::elderChance)
                    .distance(SkyLifeConfig::elderSpawnMin, SkyLifeConfig::elderSpawnMax, true).air(() -> 4, () -> 3);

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
