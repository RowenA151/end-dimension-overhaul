package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Hanging Waters ({@link HangingWaters}, Rowen 2026-12-22): their shape, what grows and lives in them, their look. STARTUP, {@code deepLayer.hangingWaters}. */
public final class HangingWatersConfig {
    private HangingWatersConfig() {}

    private static ModConfigSpec.BooleanValue ON, HELD;
    private static ModConfigSpec.IntValue LEVEL, FALL_CELL, HEAD_CELL, CAIRN_CELL, BELL_CELL, BOTTOM, TENDRIL_MAX, FOG_COLOR, FOG_END, SHAFT_LENGTH, SHAFT_LAMPS, SHADE_COLOR, SQUID_CAP, SQUID_GROUP, FISH_CAP, FISH_GROUP, INTERVAL, TRIES, RANGE;
    private static ModConfigSpec.DoubleValue SHARE, SCALE, SWING, LAKE_SHARE, LAKE_SCALE, LAKE_DEPTH, LANE_SCALE, LANE_WIDTH, LANE_DEPTH, UPPER_SHARE, UPPER_RISE, LOWER_DROP,
            UPPER_WIDTH, UPPER_DEPTH, UPPER_FALLS, VOID_FALLS, REEFS, HEAD_CHANCE, HEAD_RADIUS, HEAD_RINGS, BELL_CHANCE, BELL_RADIUS, BELL_GLOW, BELL_URN, DRIFT_LAMPS, SHAFT_GLOW, TENDRILS, TUFTS, HANGING, MOSS, GLOW, HOARD, STANDS, SHADE, SHEEN, FALL_GLOW, FALL_SPEED, FALL_SPRAY, SHEEN_SPEED, SHEEN_SIZE;

    static void define(ModConfigSpec.Builder b) {
        HangingWaters.Settings d = HangingWaters.Settings.DEFAULT;
        b.comment("The Hanging Waters (2026-12-22): stretches of the deep layer where real water hangs in the air round the shoals: lakes joined by lanes, in places",
                "on two levels with falls between them, and the bare void under it all.").push("hangingWaters");
        ON = b.comment("Whether they generate.").define("enabled", d.enabled());
        HELD = b.comment("Whether that water stays where it hangs (off: it pours out as soon as something disturbs it).").define("holdWater", true);
        SHARE = b.comment("Share of the deep layer in reach of them; the rest is open void.").defineInRange("share", d.share(), 0.0, 1.0);
        SCALE = b.comment("Size of one stretch with them, blocks.").defineInRange("scale", d.scale(), 64.0, 4096.0);
        LEVEL = b.comment("Middle height of the surface, y.").defineInRange("level", d.level(), -40, -20);
        SWING = b.comment("How far the surface drifts up and down from it, blocks.").defineInRange("levelSwing", d.levelSwing(), 0.0, 10.0);
        LAKE_SHARE = b.comment("Share of a stretch that is lake.").defineInRange("lakeShare", d.lakeShare(), 0.0, 1.0);
        LAKE_SCALE = b.comment("Size of the lakes, blocks.").defineInRange("lakeScale", d.lakeScale(), 32.0, 1024.0);
        LAKE_DEPTH = b.comment("Depth of a lake's middle, blocks.").defineInRange("lakeDepth", d.lakeDepth(), 3.0, 24.0);
        LANE_SCALE = b.comment("How far apart the lanes run, blocks.").defineInRange("laneScale", d.laneScale(), 32.0, 1024.0);
        LANE_WIDTH = b.comment("Half the width of a lane, blocks.").defineInRange("laneHalfWidth", d.laneWidth(), 2.0, 32.0);
        LANE_DEPTH = b.comment("Depth of a lane's middle, blocks.").defineInRange("laneDepth", d.laneDepth(), 2.0, 20.0);
        UPPER_SHARE = b.comment("Share of the deep layer where a second level of rivers may run over the first (0: never).").defineInRange("upperShare", d.upperShare(), 0.0, 1.0);
        UPPER_RISE = b.comment("How high the upper level lies over the middle height, blocks.").defineInRange("upperRise", d.upperRise(), 0.0, 12.0);
        LOWER_DROP = b.comment("How far the main water sinks under it, blocks.").defineInRange("lowerDrop", d.lowerDrop(), 0.0, 16.0);
        UPPER_WIDTH = b.comment("Half the width of an upper river, blocks.").defineInRange("upperHalfWidth", d.upperWidth(), 2.0, 48.0);
        UPPER_DEPTH = b.comment("Depth of an upper river's middle, blocks.").defineInRange("upperDepth", d.upperDepth(), 2.0, 16.0);
        FALL_CELL = b.comment("Grid that may hold one fall per cell, blocks.").defineInRange("fallCell", d.fallCell(), 12, 256);
        UPPER_FALLS = b.comment("Chance a cell under an upper river holds a fall.").defineInRange("upperFallChance", d.upperFalls(), 0.0, 1.0);
        VOID_FALLS = b.comment("Chance a cell under a lake or lane holds a fall into the void.").defineInRange("voidFallChance", d.voidFalls(), 0.0, 1.0);
        REEFS = b.comment("How readily slate reefs hang in the deep parts (0: none).").defineInRange("reefs", d.reefs(), 0.0, 1.0);
        HEAD_CELL = b.comment("Grid that may hold one reef head (shelves of slate round a stem, or a ring to swim through) in deep water, blocks. Keep it over 2.5 times headRadius plus 6, or large heads find no room.").defineInRange("headCell", d.headCell(), 20, 1024);
        HEAD_CHANCE = b.comment("Chance a cell with room for a reef head holds one (0: none).").defineInRange("headChance", d.headChance(), 0.0, 1.0);
        HEAD_RADIUS = b.comment("A reef head's middle radius, blocks.").defineInRange("headRadius", d.headRadius(), 3.0, 12.0);
        HEAD_RINGS = b.comment("Share of the reef heads with room for it that are a ring to swim through.").defineInRange("ringShare", d.ringShare(), 0.0, 1.0);
        CAIRN_CELL = b.comment("Grid that may hold one drowned cairn of the First, on a reef in a deep lake, blocks.").defineInRange("cairnCell", d.cairnCell(), 48, 4096);
        BELL_CELL = b.comment("Grid that may hold one air bell, a hollow rock in a lake with air inside, blocks.").defineInRange("bellCell", d.bellCell(), 32, 4096);
        BELL_CHANCE = b.comment("Chance a cell with room for one holds an air bell (0: none).").defineInRange("bellChance", d.bellChance(), 0.0, 1.0);
        BELL_RADIUS = b.comment("Middle radius of an air bell, blocks (each is up to a fifth smaller or larger).").defineInRange("bellRadius", d.bellRadius(), 5.0, 10.0);
        BELL_GLOW = b.comment("Chance a block of the rock over a bell's air is a Teal Void Froglight.").defineInRange("bellGlowChance", 0.1, 0.0, 1.0);
        BELL_URN = b.comment("Chance an urn stands on a bell's ledge.").defineInRange("bellUrnChance", 0.6, 0.0, 1.0);
        DRIFT_LAMPS = b.comment("Chance a chunk with deep water has a few Teal Void Froglights adrift on its surface, whose light falls down through it.").defineInRange("driftLampChance", 0.3, 0.0, 1.0);
        BOTTOM = b.comment("Lowest y the water reaches (its falls go on to the sea at -56).").defineInRange("bottomMin", d.bottomMin(), -54, -30);
        TENDRILS = b.comment("Chance a rock top inside a stand of Void Tendrils grows a tall one.").defineInRange("tendrilChance", 0.2, 0.0, 1.0);
        STANDS = b.comment("Share of the water's rock inside a stand; between stands only the odd tuft grows.").defineInRange("tendrilStands", 0.3, 0.0, 1.0);
        TENDRIL_MAX = b.comment("Longest Void Tendril in the water, blocks (it stops short of the surface).").defineInRange("tendrilMax", 10, 1, 25);
        TUFTS = b.comment("Chance any other rock top grows a short one.").defineInRange("tuftChance", 0.03, 0.0, 1.0);
        HANGING = b.comment("Chance a block of rock hangs one down into the water, inside a stand.").defineInRange("hangingChance", 0.1, 0.0, 1.0);
        MOSS = b.comment("Share of the rock in the water under Abyss Moss, in patches (twice that on reefs): the water's light.").defineInRange("mossCover", 0.28, 0.0, 1.0);
        GLOW = b.comment("Chance a block of rock in the water is a Teal Void Froglight.").defineInRange("froglightChance", 0.012, 0.0, 1.0);
        HOARD = b.comment("Chance a block of a reef's underside is Hoard Crystal: the reason to dive under one.").defineInRange("reefHoardChance", 0.03, 0.0, 1.0);
        INTERVAL = b.comment("Ticks between spawn attempts for the fish and Glow Squid.").defineInRange("lifeInterval", 40, 1, 24000);
        TRIES = b.comment("Spots tried in one attempt.").defineInRange("lifeTries", 10, 1, 64);
        RANGE = b.comment("How far from a player they appear, blocks.").defineInRange("lifeRange", 56, 16, 128);
        SQUID_CAP = b.comment("Most Glow Squid near one player.").defineInRange("glowSquidCap", 8, 0, 64);
        SQUID_GROUP = b.comment("Most Glow Squid in a group.").defineInRange("glowSquidGroupMax", 3, 1, 16);
        FISH_CAP = b.comment("Most Tropical Fish near one player (in the End's own colours).").defineInRange("fishCap", 18, 0, 128);
        FISH_GROUP = b.comment("Most Tropical Fish in a shoal.").defineInRange("fishGroupMax", 6, 1, 32);
        FOG_COLOR = b.comment("Client: colour of the far water while you swim in it, 0xRRGGBB.").defineInRange("waterFogColor", 0x125F6B, 0, 0xFFFFFF);
        FOG_END = b.comment("Client: how far you see in it, blocks.").defineInRange("waterFogEnd", 60, 8, 256);
        SHAFT_GLOW = b.comment("Client: brightness of the shafts of light a Void Froglight casts down through the water under it, in any world (0: none).").defineInRange("lightShaftGlow", 0.6, 0.0, 1.0);
        SHAFT_LENGTH = b.comment("Client: how far down those shafts reach at most, blocks.").defineInRange("lightShaftLength", 18, 4, 48);
        SHAFT_LAMPS = b.comment("Client: lamps that cast shafts at once, the nearest ones.").defineInRange("lightShaftLamps", 64, 1, 1024);
        SHADE = b.comment("Client: how much its open faces are darkened, seen from the air (0: vanilla's water).").defineInRange("shade", 0.35, 0.0, 1.0);
        SHADE_COLOR = b.comment("Client: the colour they are darkened with, 0xRRGGBB.").defineInRange("shadeColor", 0x0E3640, 0, 0xFFFFFF);
        SHEEN = b.comment("Client: brightness of the slow ripples of light on its surface and underside (0: none).").defineInRange("sheen", 0.18, 0.0, 1.0);
        FALL_GLOW = b.comment("Client: brightness of the streaks of light that run down the falls (0: none).").defineInRange("fallGlow", 0.7, 0.0, 1.0);
        FALL_SPEED = b.comment("Client: how fast those streaks run, blocks a tick.").defineInRange("fallGlowSpeed", 0.35, 0.0, 4.0);
        FALL_SPRAY = b.comment("Client: chance a tick, for each side of a falling column near you, of a drop of spray at its foot.").defineInRange("fallSpray", 0.2, 0.0, 1.0);
        SHEEN_SPEED = b.comment("Client: how fast those ripples drift, blocks a tick.").defineInRange("sheenSpeed", 0.02, 0.0, 1.0);
        SHEEN_SIZE = b.comment("Client: size of one repeat of the ripple pattern, blocks.").defineInRange("sheenSize", 40.0, 4.0, 512.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static volatile HangingWaters.Settings cache;

    /** The waters' shape, off when the deep layer is. */
    public static HangingWaters.Settings waters() {
        var c = cache;
        if (c != null) return c;
        HangingWaters.Settings d = HangingWaters.Settings.DEFAULT;
        c = new HangingWaters.Settings(get(ON, d.enabled()) && UnderConfig.deepOn(), get(SHARE, d.share()), get(SCALE, d.scale()), get(LEVEL, d.level()), get(SWING, d.levelSwing()),
                get(LAKE_SHARE, d.lakeShare()), get(LAKE_SCALE, d.lakeScale()), get(LAKE_DEPTH, d.lakeDepth()), get(LANE_SCALE, d.laneScale()), get(LANE_WIDTH, d.laneWidth()),
                get(LANE_DEPTH, d.laneDepth()), get(UPPER_SHARE, d.upperShare()), get(UPPER_RISE, d.upperRise()), get(LOWER_DROP, d.lowerDrop()), get(UPPER_WIDTH, d.upperWidth()),
                get(UPPER_DEPTH, d.upperDepth()), get(FALL_CELL, d.fallCell()), get(UPPER_FALLS, d.upperFalls()), get(VOID_FALLS, d.voidFalls()), get(REEFS, d.reefs()),
                get(HEAD_CELL, d.headCell()), get(HEAD_CHANCE, d.headChance()), get(HEAD_RADIUS, d.headRadius()), get(HEAD_RINGS, d.ringShare()),
                get(CAIRN_CELL, d.cairnCell()), get(BELL_CELL, d.bellCell()), get(BELL_CHANCE, d.bellChance()), get(BELL_RADIUS, d.bellRadius()), get(BOTTOM, d.bottomMin()), VoidTearsBlock.SEA_LEVEL);
        if (EndOverhaulConfig.STARTUP_SPEC.isLoaded()) cache = c;
        return c;
    }

    public static boolean holdWater() { return get(HELD, true); }
    public static double tendrilChance() { return get(TENDRILS, 0.2); }
    public static double tendrilStands() { return get(STANDS, 0.3); }
    public static int tendrilMax() { return get(TENDRIL_MAX, 10); }
    public static double tuftChance() { return get(TUFTS, 0.03); }
    public static double hangingChance() { return get(HANGING, 0.1); }
    public static double mossCover() { return get(MOSS, 0.28); }
    public static double froglightChance() { return get(GLOW, 0.012); }
    public static double reefHoardChance() { return get(HOARD, 0.03); }
    public static double bellGlowChance() { return get(BELL_GLOW, 0.1); }
    public static double bellUrnChance() { return get(BELL_URN, 0.6); }
    public static double driftLampChance() { return get(DRIFT_LAMPS, 0.3); }
    public static double shaftGlow() { return get(SHAFT_GLOW, 0.6); }
    public static int shaftLength() { return get(SHAFT_LENGTH, 18); }
    public static int shaftLamps() { return get(SHAFT_LAMPS, 64); }
    public static int lifeInterval() { return get(INTERVAL, 40); }
    public static int lifeTries() { return get(TRIES, 10); }
    public static int lifeRange() { return get(RANGE, 56); }
    public static int glowSquidCap() { return get(SQUID_CAP, 8); }
    public static int glowSquidGroupMax() { return get(SQUID_GROUP, 3); }
    public static int fishCap() { return get(FISH_CAP, 18); }
    public static int fishGroupMax() { return get(FISH_GROUP, 6); }
    public static int waterFogColor() { return get(FOG_COLOR, 0x125F6B); }
    public static int waterFogEnd() { return get(FOG_END, 60); }
    public static double sheenShade() { return get(SHADE, 0.35); }
    public static int sheenShadeColor() { return get(SHADE_COLOR, 0x0E3640); }
    public static double sheen() { return get(SHEEN, 0.18); }
    public static double fallGlow() { return get(FALL_GLOW, 0.7); }
    public static double fallGlowSpeed() { return get(FALL_SPEED, 0.35); }
    public static double fallSpray() { return get(FALL_SPRAY, 0.2); }
    public static double sheenSpeed() { return get(SHEEN_SPEED, 0.02); }
    public static double sheenSize() { return get(SHEEN_SIZE, 40.0); }
}
