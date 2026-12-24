package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.domain.StormBreak;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How a domain's storm breaks when its dragon dies and gathers when one returns ({@link StormBreak}): {@code domain.stormBreak};
 * and a Dragon Storm's wind and strikes on the ground: {@code weather.stormGround}.
 */
public final class DomainSkyConfig {
    private DomainSkyConfig() {}

    private static ModConfigSpec.IntValue BREAK, GATHER, EDGE, WARN, DUST;
    private static ModConfigSpec.DoubleValue CROWD, SCRAPS, FLASH, WIND, STRIKE;

    static void define(ModConfigSpec.Builder b) {
        StormBreak.Params d = StormBreak.Params.DEFAULT;
        CROWD = b.comment("Client: the storm's cells all drift in to the Eyrie; over it they are thinned out until they stand at most this many times as close as",
                "on average over the domain, so the cloud boxes there are (deckMaxBlocks) reach across the sky.").defineInRange("deckCrowd", 1.6, 0.5, 100.0);
        b.comment("The storm over a domain comes apart when its dragon dies: a hole opens over the Eyrie and widens past the rim, leaving scraps",
                "that thin as the domain's life fades (life.fadeDays). A dragon that rises again closes it from the rim in.").push("stormBreak");
        BREAK = b.comment("Seconds the hole takes from the Eyrie to past the rim (0: the storm is gone at once).").defineInRange("breakSeconds", d.breakTicks() / 20, 0, 36000);
        GATHER = b.comment("Seconds a new dragon's storm takes to close in from the rim (0: at once).").defineInRange("gatherSeconds", d.gatherTicks() / 20, 0, 36000);
        EDGE = b.comment("Blocks over which the deck thins at the hole's edge.").defineInRange("edge", (int) d.edge(), 1, 2048);
        SCRAPS = b.comment("Strength of the storm left behind the hole (0: a clear sky).").defineInRange("scraps", d.scraps(), 0.0, 1.0);
        FLASH = b.comment("Client: chance every two seconds that a storm cell on the hole's torn edge lights from inside.").defineInRange("edgeFlashChance", 0.35, 0.0, 1.0);
        b.pop();
    }

    static void defineGround(ModConfigSpec.Builder b) {
        b.comment("A Dragon Storm down on the ground: dust blown toward the Eyrie in gusts, and the sparks and flash of its lightning.").push("stormGround");
        WARN = b.comment("Ticks before a storm strike lands that sparks climb from the spot and the cloud over it lights up (0: no warning).").defineInRange("strikeWarnTicks", 30, 0, 200);
        DUST = b.comment("Client: most streaks of dust the storm's wind lifts round the player each tick, at the height of a gust (0: none).").defineInRange("dustPerTick", 40, 0, 400);
        WIND = b.comment("Client: how fast the dust blows in a gust, blocks a tick.").defineInRange("windSpeed", 0.55, 0.0, 3.0);
        STRIKE = b.comment("Client: how much violet light a strike throws over the dark land (0: none; the accessibility setting Hide Lightning Flashes turns it off too).").defineInRange("strikeFlash", 0.4, 0.0, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double deckCrowd() { return get(CROWD, 1.6); }
    public static int strikeWarnTicks() { return get(WARN, 30); }
    public static int stormDust() { return get(DUST, 40); }
    public static double stormWindSpeed() { return get(WIND, 0.55); }
    public static double strikeFlash() { return get(STRIKE, 0.4); }

    public static double edgeFlashChance() { return get(FLASH, 0.35); }

    public static StormBreak.Params params() {
        StormBreak.Params d = StormBreak.Params.DEFAULT;
        return new StormBreak.Params(get(BREAK, d.breakTicks() / 20) * 20, get(GATHER, d.gatherTicks() / 20) * 20, EndOverhaulConfig.lifeFadeTicks(), get(SCRAPS, d.scraps()),
                get(EDGE, (int) d.edge()));
    }
}
