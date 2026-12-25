package io.github.rowena151.endoverhaul.anim.life;

import io.github.rowena151.endoverhaul.anim.life.creatures.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Every creature's life profile by model name (the GeckoLib model's file name). Pure data. */
public final class Lives {
    private Lives() {}

    private static final Map<String, LifeProfile> BY_MODEL = new LinkedHashMap<>();

    static {
        for (LifeProfile p : new LifeProfile[] {GrazerLife.profile(), ChorusCrawlerLife.profile(), ClusterDragonLife.profile(), WildDragonLife.profile(), SkyDragonLife.profile(), YoungDragonLife.profile(), EndBrewerLife.profile(), OverfullLife.profile(),
                CustodianLife.profile(), HollowLife.profile(), IngestorLife.profile(), LithLife.profile(), PeeledLife.profile(), PuffwispLife.profile(), OnlookerLife.profile(), SkyrayLife.profile(), MoonfishLife.profile(), SkylanceLife.profile(), GloamfishLife.profile(), RaspLife.profile(), ScutterLife.profile(), ChorusMothLife.profile(), ShardmoleLife.profile(), SeamCrawlerLife.profile(), ChimeCrawlerLife.profile(), ChainboundCrawlerLife.profile(),
                TiderayLife.profile(), BellfishLife.profile(), DeepwispLife.profile(), ReedlanceLife.profile(),
                StilledLife.profile(), WickLife.profile(), YokedLife.profile(), ShelllessLife.profile(), ShellwardLife.profile(), TearCubeLife.profile(), TearFrogLife.profile(), TheFirstLife.profile(), ThresholdKeeperLife.profile(),
                KnuckleboneLife.profile(), GreatCrabLife.profile(), TheGatheredLife.profile(), TrueWyrmLife.profile(),
                VaulterLife.profile(), VoidDrifterLife.profile(), VoidMoteLife.profile(), WyrmLife.profile(), WyrmShadowLife.profile(), ElderWyrmLife.profile()})
            BY_MODEL.put(p.model, p);
    }

    /** The profile for a model, or null if it has none. */
    public static LifeProfile get(String model) {
        return BY_MODEL.get(model);
    }

    public static Map<String, LifeProfile> all() {
        return java.util.Collections.unmodifiableMap(BY_MODEL);
    }
}
