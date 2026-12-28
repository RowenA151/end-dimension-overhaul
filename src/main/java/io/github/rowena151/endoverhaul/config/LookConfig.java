package io.github.rowena151.endoverhaul.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The polish pass (Dec 21, Rowen: "make sure things truly and genuinely look good"): the End's abyss-cyan sky and fog,
 * the glow that lets the dragons and the Void Drifter read in the dark, and the dragon's ground marks. Client values
 * except {@code marks} (the server sends the marks). In {@link EndOverhaulConfig}'s spec under {@code look}; its own
 * class so the big config file only gains a line. Colours are 0xRRGGBB.
 */
public final class LookConfig {
    private LookConfig() {}

    /** One number: its section, key, default, range and comment. */
    public static final class Num {
        final String section, key, comment;
        final double def, min, max;
        final boolean integer;
        ModConfigSpec.ConfigValue<? extends Number> value;

        Num(String section, String key, double def, double min, double max, boolean integer, String comment) {
            this.section = section;
            this.key = key;
            this.def = def;
            this.min = min;
            this.max = max;
            this.integer = integer;
            this.comment = comment;
        }

        public double get() {
            try {
                return value == null ? def : value.get().doubleValue();
            } catch (IllegalStateException e) {
                return def;
            }
        }

        public int i() {
            return (int) Math.round(get());
        }

        public float f() {
            return (float) get();
        }
    }

    private static final List<Num> ALL = new ArrayList<>();

    private static Num d(String section, String key, double def, double min, double max, String comment) {
        Num n = new Num(section, key, def, min, max, false, comment);
        ALL.add(n);
        return n;
    }

    private static Num t(String section, String key, int def, int min, int max, String comment) {
        Num n = new Num(section, key, def, min, max, true, comment);
        ALL.add(n);
        return n;
    }

    private static ModConfigSpec.BooleanValue SKY, GLOW;

    // ---- the End's sky and fog (client) ----
    public static final Num FOG_SCALE = d("endSky", "fogScale", 0.5, 0.0, 1.0,
            "The biome fog colour times this is the End's fog under the open sky (vanilla 0.15). Higher: a lighter haze at the horizon.");
    public static final Num FOG_SCALE_CAVE = d("endSky", "caveFogScale", 0.26, 0.0, 1.0, "The same inside a cave.");
    public static final Num SKY_BRIGHT = d("endSky", "skyBrightness", 1.0, 0.0, 4.0, "The sky dome's colour (the biome's sky colour) times this.");
    public static final Num CLOUD_LIGHT = t("clouds", "light", 1, 0, 1, "1: the storm clouds are lit by their own shape, fade with distance and are soft where they meet the land (the numbers below). 0: flat faces, as fast as can be (each block still has the light its place in the cloud gets).");
    public static final Num CLOUD_FOLDS = d("clouds", "foldShade", 0.45, 0.0, 1.0, "How dark the folds between a cloud's heaps are.");
    public static final Num CLOUD_CRESTS = d("clouds", "crestLight", 0.5, 0.0, 4.0, "How much light the crests of its heaps catch.");
    public static final Num CLOUD_CREST_COLOUR = t("clouds", "crestColour", 0xE6DCFF, 0, 0xFFFFFF, "That light's colour (0xRRGGBB).");
    public static final Num CLOUD_RELIEF_SIZE = d("clouds", "reliefSize", 14.0, 1.0, 64.0, "How broad the folds and crests are, blocks.");
    public static final Num CLOUD_BILLOWS = d("clouds", "patches", 0.05, 0.0, 1.0, "How much lighter and darker patches of a cloud are than the rest.");
    public static final Num CLOUD_BODY = d("clouds", "solidFrom", 0.95, 0.05, 1.0, "Where a cloud's blocks cover this much of what is behind, it is solid (1: only as solid as the blocks make it).");
    public static final Num CLOUD_AIR = d("clouds", "hazeDistance", 1300.0, 0.0, 16384.0, "How far off a cloud has mostly melted into the sky behind it, blocks (0: never).");
    public static final Num CLOUD_CONTACT = d("clouds", "contact", 7.0, 0.0, 64.0, "A cloud thins over this many blocks before the land it touches (0: cut off in a line).");
    public static final Num CLOUD_NEAR_LAND = d("clouds", "nearLand", 64.0, 0.0, 512.0, "Land and creatures up to half this many blocks from the eye show through the clouds before them, and less so out to the whole of it: so that a storm drifting through a dungeon does not hide a fight (0: clouds hide them; needs light 1).");
    public static final Num CLOUD_NEAR_LEFT = d("clouds", "nearLeft", 0.15, 0.0, 1.0, "How much of a cloud is left before what is that near.");
    public static final Num FAR_AIR = d("endSky", "farAir", 1.0, 0.0, 1.0,
            "With Distant Horizons: the End's own air over its far land, which fades with distance into the sky behind it in place of that mod's fog (0: that mod's own fog; between, thinner air).");
    public static final Num FAR_AIR_START = d("endSky", "farAirStart", 96, 0, 4096, "How far off that air starts, blocks.");
    public static final Num FAR_AIR_END = d("endSky", "farAirEnd", 2400, 64, 16384, "Where nothing but sky is left at the latest, blocks (sooner where the far land ends sooner).");
    public static final Num FAR_AIR_CURVE = d("endSky", "farAirCurve", 4.0, 0.1, 10, "How much of it lies in the nearer part (0.1: evenly spread).");
    public static final Num FAR_LAYERS = t("endSky", "farLayers", 1, 0, 1,
            "With Distant Horizons: 1 raises its Vertical Quality to High while in the End, if it is lower. The End stacks deep layer, land and sky islands over each other, and with fewer layers a spot it fills the air between them with thin columns (0: leave it be). That mod builds its picture of the land anew when this changes, so on entering and leaving the End.");
    public static final Num SKY_TEXTURE = d("endSky", "textureStrength", 0.55, 0.0, 1.0,
            "How much the End sky's grain shows over its colour (0: flat colour, 1: full grain).");
    public static final Num STORM_MOTTLE = d("endSky", "stormTexture", 0.8, 0.0, 2.0,
            "How much of the same grain shows in the violet sky seen from inside a storm's clouds (0: one flat colour).");
    public static final Num STORM_DARK = d("endSky", "stormZenith", 0.2, 0.0, 1.0,
            "How much darker that sky is straight up than at the horizon.");
    public static final Num HORIZON = d("endSky", "horizonGlow", 0.85, 0.0, 1.0,
            "How strongly the sky melts into the fog colour at the horizon.");
    public static final Num HORIZON_UP = d("endSky", "horizonHeightDeg", 28.0, 1.0, 90.0, "How high over the horizon the glow reaches, degrees.");
    public static final Num STARS = t("endSky", "stars", 900, 0, 6000, "Stars in the End sky.");
    public static final Num STAR_SIZE = d("endSky", "starSize", 0.55, 0.05, 4.0, "A star's size (sky units; the sky is 100 out).");
    public static final Num STAR_BRIGHT = d("endSky", "starBrightness", 0.75, 0.0, 1.0, "The brightest stars' brightness.");
    public static final Num STAR_GOLD = d("endSky", "starGoldShare", 0.22, 0.0, 1.0, "Share of the stars that are star-gold; the rest are pale cyan.");
    public static final Num STAR_TWINKLE = d("endSky", "starTwinkle", 0.35, 0.0, 1.0, "How much the stars twinkle.");
    public static final Num ALIVE_LIFT = d("endSky", "aliveLift", 0.35, 0.0, 2.0,
            "Where living dragons give life, the fog and sky are this much brighter and more cyan (0: no difference).");
    public static final Num ALIVE_TINT = t("endSky", "aliveTint", 0x2FB8AE, 0, 0xFFFFFF, "The colour a living domain's air leans to.");
    public static final Num QUIET_GREY = d("endSky", "quietGrey", 0.3, 0.0, 1.0,
            "Where there is no life, the fog and sky lose this much of their colour (toward a grey navy).");
    public static final Num SKY_MAX = d("endSky", "maxBrightness", 0.46, 0.05, 1.0,
            "The brightest the End's fog and sky may get (0..1 per colour channel), lightning flashes included.");
    public static final Num EASE = d("endSky", "easeSeconds", 3.0, 0.0, 60.0, "Seconds the sky takes to follow a change in life.");

    public static final Num SIDE_GLOW = d("endSky", "sideGlow", 0.9, 0.0, 4.0,
            "How much brighter the low sky is on the side the light comes from (south-east), as a share of the haze (0: the same all round).");
    public static final Num SIDE_GLOW_UP = d("endSky", "sideGlowHeightDeg", 50.0, 1.0, 90.0, "How high that glow reaches, degrees.");

    // ---- the End's light (client/EndLight); off with customSky ----
    public static final Num LIGHT_OPEN = t("light", "openColour", 0x8B827E, 0, 0xFFFFFF,
            "The light on open land where no lamp shines and nothing lives, before the brightness setting (vanilla's End: 0x3F4740, greenish).");
    public static final Num LIGHT_ALIVE = t("light", "aliveColour", 0xA29792, 0, 0xFFFFFF, "The same where living dragons give the land life.");
    public static final Num LIGHT_FREE = d("light", "coverDepth", 3.0, 0.5, 64.0,
            "Under more than this many blocks of rock it starts to be a cave, whose light stays vanilla's; from twice this it is one.");
    public static final Num LIGHT_MORE_DARKNESS = d("light", "moreDarkness", 0.4, 0.0, 1.0,
            "With the More Darkness mod: how much of its darkness the End takes (0: none, the End keeps its own light; 1: all of it, black wherever no lamp shines).");
    public static final Num LIGHT_EASE = d("light", "easeSeconds", 1.5, 0.0, 30.0, "Seconds the light takes to follow you into a cave or out.");
    public static final Num LIGHT_SIDED = d("light", "sided", 1.0, 0.0, 1.0,
            "How much the light comes from one side, on blocks and creatures (0: vanilla's even light). Blocks follow a change after F3+A.");
    public static final Num SHADE_SOUTH = d("light", "south", 0.9, 0.0, 1.0, "A south face's light, as a share of a top's (vanilla 0.8).");
    public static final Num SHADE_EAST = d("light", "east", 0.74, 0.0, 1.0, "An east face's (vanilla 0.6).");
    public static final Num SHADE_WEST = d("light", "west", 0.55, 0.0, 1.0, "A west face's (vanilla 0.6).");
    public static final Num SHADE_NORTH = d("light", "north", 0.48, 0.0, 1.0, "A north face's (vanilla 0.8).");
    public static final Num SHADE_DOWN = d("light", "underside", 0.42, 0.0, 1.0, "An underside's (vanilla 0.5).");
    public static final Num LIGHT_KEY = d("light", "creatureKey", 1.35, 0.0, 3.0, "How strong the light on a creature's lit side is.");
    public static final Num HAZE_START = d("light", "hazeStart", 0.3, 0.0, 1.0,
            "The air starts to thicken at this share of the view distance (1: only at its last few blocks, as in vanilla), so far islands stand back.");

    // ---- glow layers (client) ----
    public static final Num DRAGON_GLOW = d("glow", "dragon", 1.0, 0.0, 1.0, "Strength of the dragons' glow (eyes, heart plates, ridge, wing fingers).");
    public static final Num WYRM_GLOW = d("glow", "wyrm", 1.0, 0.0, 1.0, "Strength of the Wyrms' and Wyrm-shadows' glow (eyes, frills, whiskers, skirt lines).");
    public static final Num DRIFTER_GLOW = d("glow", "voidDrifter", 1.0, 0.0, 1.0, "Strength of the Void Drifter's glowing markings.");
    public static final Num DRIFTER_TRAIL = t("drifter", "trailTicks", 14, 0, 60, "Client: ticks the two thin trails behind a gliding Void Drifter's fins last (0: none).");
    public static final Num DRIFTER_TRAIL_OPACITY = d("drifter", "trailOpacity", 0.7, 0.0, 1.0, "Client: how solid those trails are at full speed.");
    public static final Num DRIFTER_SPARKS = d("drifter", "glideSparks", 0.35, 0.0, 4.0, "Client: sparks a gliding Void Drifter sheds from its tail each tick.");
    public static final Num DRIFTER_FLARE = d("drifter", "flareDegrees", 22.0, 0.0, 60.0, "Client: how far its fins flare as a glide opens, as it pulls up, and now and then on the way down.");
    public static final Num DRIFTER_WING = d("drifter", "wingSize", 1.0, 0.0, 2.0, "Client: size of the small wings a Void Drifter unfolds from under its fins as it glides (0: none).");
    public static final Num DRIFTER_RIDER_RISE = d("drifter", "riderRise", 0.3, 0.0, 1.0, "Client: how much of its rearing up you see from its back, in first person, as it leaps: at 1 its head covers what you leap at.");
    public static final Num DRIFTER_FED = t("drifter", "fedTicks", 34, 0, 200, "Client: ticks the light of a berry takes to run through a Void Drifter that was fed (0: none).");
    public static final Num CITY_GLOW = d("glow", "cityFolk", 1.0, 0.0, 1.0, "Strength of the light in the Wick's cage and lamp, and of its eyes and the Stilled's.");
    public static final Num BREWER_GLOW = d("glow", "brewer", 1.0, 0.0, 1.0, "Strength of the End Brewer's and the Ingestor's glints (eyes, stopper, buds, the shine on their glass).");
    public static final Num BREW_LIGHT = d("glow", "brewLight", 5.0, 0.0, 15.0, "The light a Brewer's or an Ingestor's brew gives itself, so it shows in the dark (light levels).");
    public static final Num BREW_LIGHT_BUSY = d("glow", "brewLightBusy", 10.0, 0.0, 15.0, "The same while a Brewer is brewing.");
    public static final Num CHANGE_FLASH = d("glow", "changeFlash", 0.65, 0.0, 1.0, "How white a Brewer goes at the moment it becomes an Ingestor, and back.");
    public static final Num GLOW_FAR = d("glow", "farBoost", 2.0, 0.0, 6.0,
            "Extra strength the dragons' glow gains with distance (none within 32 blocks, all of it from 96), so their shape still reads when the lines are thinner than a pixel.");
    public static final Num GLOW_FLARE = d("glow", "keeperFlare", 2.0, 0.0, 6.0, "How brightly the Threshold Keeper's chain, or its Eye, burns as it winds up a blow.");
    public static final Num DRAGON_FLARE = d("glow", "skyDragonFlare", 0.6, 0.0, 6.0, "How much a Sky Dragon's glow gains as it draws breath or rears to stoop.");
    public static final Num GLOW_GATHER = d("glow", "gather", 2.5, 0.0, 6.0, "Extra strength the dragon's glow builds up to as it gathers an attack.");
    public static final Num GLOW_SLAB = d("glow", "custodianSlab", 1.1, 0.0, 6.0, "How brightly the seams of a Custodian's slab shine when it is about to fall (past 1 is brighter still).");
    public static final Num GLOW_GAPS = d("glow", "custodianGaps", 0.8, 0.0, 1.0, "How bright the light is that pours from the gaps of a dying Custodian (0: none).");
    public static final Num GLOW_PACK = d("glow", "packBoost", 1.0, 1.0, 4.0, "How many times as strong the glows are drawn under a shader pack (each whole step is one more pass). Some packs dim them (Complementary: 2 looks as without a pack), others light them up themselves (BSL: leave it at 1).");
    public static final Num GLOW_BSL = d("glow", "underBsl", 0.6, 0.0, 1.0, "How much of the glows' strength is drawn under BSL, which makes them stronger itself: at all of it a Void Drifter was one flat block of light.");
    public static final Num GLOW_SOLAS = d("glow", "underSolas", 0.5, 0.0, 1.0, "The same under Solas.");
    public static final Num GLOW_BLISS = d("glow", "underBliss", 0.6, 0.0, 1.0, "The same under Bliss.");
    public static final Num GLOW_PULSE = d("glow", "pulse", 0.18, 0.0, 1.0, "How much the glows breathe (0: steady).");

    // ---- shader packs that trace every glowing block (client/SharedLamps) ----
    public static final Num LAMPS_SHARED = t("lamps", "shared", 1, 0, 1, "Under a shader pack that traces the light of every glowing block (Better Voxels, Rethinking Voxels): 1 lets one lamp stand for several of the End's crying obsidian or of this mod's glowing blocks, 0 gives each its own: a slightly stronger glow, and as little as a third of the frames where there are many. Reload the chunks (F3+A) after a change.");
    public static final Num LAMPS_LEAST = d("lamps", "groundLight", 40.0, 0.0, 1000.0, "With shared: how much a crying obsidian block must add to the light on the ground round it to shine. Lower: more of them shine, a stronger glow and fewer frames (0: every one that lights anything). Reload the chunks after a change of this or of obsidianCounts.");
    public static final Num LAMPS_DARK = d("lamps", "obsidianCounts", 0.03, 0.0, 1.0, "With shared: how much light on obsidian, which is almost too dark to show it, counts next to light on other ground.");
    public static final Num LAMPS_GATHER = t("lamps", "gatherCaps", 3, 0, 6, "With shared: one stronger lamp stands for those of a Duskcap's cap this many blocks round it (0: caps only share like other blocks, which costs many frames in a Duskcap Forest). Reload the chunks after a change.");
    public static final Num LAMPS_STRONGEST = t("lamps", "strongestCap", 18, 11, 20, "With gatherCaps: the strongest light a lamp that stands for several is told; it stands for as many as that light is worth. Higher: fewer lamps and more frames, but the step of a cap right beside one stands out white. Reload the chunks after a change.");

    // ---- the small sounds between a creature's calls (client/SmallSounds) ----
    public static final Num SMALL_VOLUME = d("smallSounds", "volume", 1.0, 0.0, 1.0, "How loud creatures breathe, stir and murmur between their calls (0: not at all).");
    public static final Num SMALL_VOICES = t("smallSounds", "creatures", 7, 0, 64, "Only this many creatures make them at once, the nearest.");
    public static final Num SMALL_PER_KIND = t("smallSounds", "ofOneKind", 3, 0, 64, "And only this many of one kind, so a herd never becomes a wall of noise.");
    public static final Num SMALL_HERD = d("smallSounds", "herdFade", 0.65, 0.0, 1.0, "The second of a kind is this much as loud as the nearest, the third this much again.");
    public static final Num SMALL_QUIET = t("smallSounds", "quietTicks", 30, 0, 400, "Ticks a creature doesn't breathe out loud or murmur after a call.");

    // ---- the long sound under them (client/LongSounds) ----
    public static final Num LONG_VOLUME = d("longSounds", "volume", 1.0, 0.0, 1.0, "How loud the long sound under some creatures' calls is: a dragon's furnace, a Drifter's water (0: not at all).");
    public static final Num LONG_VOICES = t("longSounds", "creatures", 5, 0, 32, "Only this many creatures have it at once, the nearest.");
    public static final Num LONG_PER_KIND = t("longSounds", "ofOneKind", 2, 0, 32, "And only this many of one kind.");
    public static final Num LONG_HERD = d("longSounds", "herdFade", 0.6, 0.0, 1.0, "The second of a kind is this much as loud as the nearest, the third this much again.");
    public static final Num LONG_UNDER_CALLS = d("longSounds", "underCalls", 0.6, 0.0, 1.0, "How much of it is left while the creature calls.");
    public static final Num LONG_FADE = d("longSounds", "fadeSeconds", 2.0, 0.1, 20.0, "Seconds it takes to come up from nothing, and to go.");
    public static final Num CALL_GAP = t("smallSounds", "callGapTicks", 8, 0, 200, "Creatures of one kind call at least this many ticks apart; one that would call at the same time waits its turn (0: all at once if they like).");

    // ---- the dragon's ground marks (server) ----
    public static final Num MARK_SCALE = d("marks", "scale", 1.6, 0.2, 6.0, "A glowing mote's size (a chain's gold), times the attack's own.");

    // ---- attacks that are beams, breath or waves (fx/Ray) ----
    public static final Num RAY_RANGE = d("rays", "range", 160.0, 16.0, 512.0, "A beam, a breath or a wave is shown to players within this many blocks of it.");
    public static final Num RAY_HOLD = t("rays", "glareTicks", 10, 1, 200, "Ticks an Eye's beam stands whole after it burns (the Shellward's and the Threshold Keeper's).");
    public static final Num RAY_FADE = t("rays", "fadeTicks", 5, 0, 200, "Ticks a beam or a breath takes to thin out.");
    public static final Num RAY_SHELLWARD = d("rays", "shellwardWidth", 0.09, 0.01, 2.0, "Half the width of the solid middle of the Shellward's beam, blocks.");
    public static final Num RAY_KEEPER = d("rays", "keeperWidth", 0.2, 0.01, 2.0, "Half the width of the solid middle of the Threshold Keeper's.");
    public static final Num RAY_BRIGHT = d("rays", "brightness", 1.0, 0.0, 2.0, "Client: how strongly beams, breath and waves glow round their solid parts.");

    // ---- what a creature's power does to the ground and air (fx/Stir) ----
    public static final Num STIR_RANGE = d("stir", "range", 128.0, 16.0, 512.0, "Stirred ground and drawn-in breath are sent to players within this many blocks.");
    public static final Num STIR_DENSITY = d("stir", "density", 0.28, 0.0, 2.0, "Client: bits of ground each burst lifts from a square block at full power.");
    public static final Num STIR_MOST = t("stir", "most", 140, 1, 1000, "Client: the most bits one burst may lift.");
    public static final Num STIR_SIZE = d("stir", "size", 0.34, 0.05, 1.0, "Client: the largest bit of shaken ground, blocks across.");
    public static final Num STIR_LIGHT = t("stir", "minLight", 9, 0, 15, "Client: bits of ground in the air are lit at least this much.");
    public static final Num STIR_DRAG = d("stir", "dragReach", 12.0, 1.0, 64.0, "Client: how far bits dragged off the ground fly before they are gone, blocks.");
    public static final Num STIR_MOTE = d("stir", "moteSize", 0.24, 0.02, 1.0, "Client: the size of a mote of breath being drawn in, blocks.");
    public static final Num STIR_MOTE_TICKS = d("stir", "moteTicksPerBlock", 0.7, 0.05, 10.0, "Client: how long such a mote takes for each block it flies, ticks.");

    public static final Num DUST_SIZE = d("stir", "dustSize", 0.55, 0.05, 4.0, "Client: a puff of dust off the ground, blocks.");
    public static final Num DUST_TICKS = t("stir", "dustTicks", 22, 2, 200, "Client: how long a puff of dust hangs, ticks, give or take a third.");
    public static final Num DUST_ALPHA = d("stir", "dustOpacity", 0.55, 0.0, 1.0, "Client: how solid a puff of dust is.");

    // ---- pools of Void Tears (client) ----
    public static final Num TEARS_LIT = t("tears", "litColour", 0x3FE6D2, 0, 0xFFFFFF, "The colour of Void Tears with a Teal Void Froglight under them or one block to the side of that, in any End biome (0: the biome's own water colour). Reload the chunks (F3+A) after a change.");

    // ---- the void at work: gates, wells, altars (client) ----
    public static final Num SPARK_SIZE = d("spark", "size", 0.11, 0.02, 1.0, "A void spark's size, blocks (vanilla's portal mote is about 0.09).");
    public static final Num SPARK_TICKS = t("spark", "ticks", 50, 5, 400, "How long a void spark lasts, ticks, give or take a quarter.");
    public static final Num SPARK_AMBIENT = t("spark", "ambient", 3, 0, 32, "Client: void sparks a Void Altar or a full Void Well lets off each time it stirs.");
    public static final Num SPARK_FROM = t("spark", "colourFrom", 0xA45CFF, 0, 0xFFFFFF, "Void sparks: one end of their colour range.");
    public static final Num SPARK_TO = t("spark", "colourTo", 0xE9D6FF, 0, 0xFFFFFF, "Void sparks: the other end of their colour range.");
    public static final Num SPARK_PINNED_RISE = d("spark", "pinnedRise", 0.02, 0.0, 0.5, "Client: how fast the sparks off someone Pinned drift up, blocks a tick.");

    public static final Num WELL_LIGHT = d("spark", "wellLight", 0.5, 0.0, 1.0, "How solid the shaft of light over a well is as it answers (0: none).");
    public static final Num WELL_LIGHT_HEIGHT = d("spark", "wellLightHeight", 11.0, 1.0, 64.0, "How high it stands, blocks.");
    public static final Num WELL_LIGHT_WIDTH = d("spark", "wellLightWidth", 1.3, 0.1, 8.0, "Its half width, blocks.");
    public static final Num WELL_LIGHT_TICKS = t("spark", "wellLightTicks", 70, 5, 1200, "How long it lasts, ticks.");

    // ---- what creatures do to the world round them (client/CreatureAir) ----
    public static final Num LITH_GRIT = d("creatureAir", "lithGrit", 0.35, 0.0, 10.0, "Grains of stone that fall from a Lith each tick (0: none).");
    public static final Num LITH_CRUMBLE = d("creatureAir", "lithCrumble", 14.0, 0.0, 100.0, "Chunks a dying Lith sheds each tick as it breaks up (0: none).");
    public static final Num DRIFTER_WAKE = d("creatureAir", "drifterWake", 5.0, 0.0, 20.0, "Spray a Void Drifter throws off its shoulders as it swims, drops a tick at a fair speed (0: none).");
    public static final Num DRIFTER_CROWN = d("creatureAir", "drifterCrown", 40.0, 0.0, 200.0, "Drops in the crown of tears where it breaks the surface, for each block of its width (0: none).");
    public static final Num WASH = d("creatureAir", "wingDust", 16.0, 0.0, 100.0, "Dust a dragon's wings raise off the land close under it, motes a tick (0: none).");
    public static final Num WASH_HEIGHT = d("creatureAir", "wingDustHeight", 16.0, 0.0, 64.0, "It raises none from higher than this over the land, blocks.");
    public static final Num KEEPER_STONES = d("creatureAir", "keeperStones", 3.0, 0.0, 20.0, "Loose stones that fly to a Threshold Keeper each tick as it wakes (0: none).");
    public static final Num KEEPER_STONE_TICKS = t("creatureAir", "keeperStoneTicks", 45, 0, 400, "How long they do, ticks.");

    // ---- a dragon's shadow on the land (client/DragonShade) ----
    public static final Num SHADE = d("dragonShade", "strength", 0.42, 0.0, 1.0, "How dark a dragon's shadow on the land is (0: none). None under a shader pack.");
    public static final Num SHADE_REACH = d("dragonShade", "height", 70.0, 1.0, 256.0, "A dragon this high over the land throws none; lower, it grows darker and sharper.");
    public static final Num SHADE_SLANT = d("dragonShade", "slant", 0.5, 0.0, 2.0, "How far to the side it falls, as a share of the End light's own slant (0: straight under the dragon).");
    public static final Num SHADE_SIGHT = d("dragonShade", "sight", 160.0, 16.0, 512.0, "It is seen from this far, blocks.");

    // ---- light shafts in air, under a Void Froglight (client/WaterShafts) ----
    public static final Num AIR_SHAFTS = d("airShafts", "strength", 0.2, 0.0, 1.0, "Strength of the shaft of light a Void Froglight casts down through open air, to the floor or as far as its length allows (0: none).");
    public static final Num AIR_SHAFT_LEAST = t("airShafts", "leastDrop", 4, 1, 64, "It casts one only with this much air under it, blocks.");
    public static final Num SHAFTS_PACK = d("airShafts", "underPack", 0.6, 0.0, 2.0, "The strength of these shafts and of those through water times this under a shader pack: its darker water and its glow make them stronger.");
    public static final Num AIR_SHAFT_LENGTH = t("airShafts", "length", 18, 2, 64, "The longest it can be, blocks.");

    // ---- the light round End Crystals (client/CrystalHalo) ----
    public static final Num HALO = d("crystalHalo", "strength", 0.6, 0.0, 2.0, "Strength of the light in the air round an End Crystal (0: none).");
    public static final Num HALO_SIZE = d("crystalHalo", "size", 3.6, 0.5, 16.0, "How far out from it that reaches, blocks (from afar a little more).");
    public static final Num HALO_PACK = d("crystalHalo", "underPack", 0.6, 0.0, 2.0, "The strength times this under a shader pack, which has a glow of its own.");
    public static final Num HALO_SOFT = d("crystalHalo", "soft", 1.5, 0.0, 8.0, "Over how many blocks it fades out before ground it would cut into (0: it ends there in a line).");

    // ---- the crystals' chain to the dragon (client) ----
    public static final Num TETHER_WIDTH = d("tether", "width", 0.6, 0.1, 4.0, "Width of the void crystal chain that heals the dragon, blocks.");
    public static final Num TETHER_SPEED = d("tether", "speed", 1.6, 0.0, 16.0, "How fast its links run toward the dragon, blocks a second.");
    public static final Num TETHER_GLOW = d("tether", "glow", 0.55, 0.0, 1.0, "Strength of the light round the chain (0: none).");

    // ---- dragon's breath (client) ----
    public static final Num BREATH_FROM = t("breath", "colourFrom", 0x3FE6D2, 0, 0xFFFFFF, "Dragon's breath, the dragon's own and every lingering cloud: one end of its colour range.");
    public static final Num BREATH_TO = t("breath", "colourTo", 0xC8FFF6, 0, 0xFFFFFF, "Dragon's breath: the other end of its colour range.");

    public static final Num BREATH_SIZE = d("breath", "puffSize", 0.6, 0.05, 4.0, "A billow of the dragon's burning breath: its size, blocks.");
    public static final Num BREATH_TICKS = t("breath", "puffTicks", 18, 2, 200, "How long such a billow lasts, ticks, give or take a third.");
    public static final Num HAZE_COLOUR = t("wellHaze", "colour", 0x12454C, 0, 0xFFFFFF, "The haze over a First's well, and the dark an Aberrant shrieks: its colour.");
    public static final Num HAZE_SIZE = d("wellHaze", "size", 0.6, 0.05, 4.0, "The haze over a First's well: the size of a puff, blocks.");
    public static final Num HAZE_THROWN = d("wellHaze", "thrownSize", 0.9, 0.05, 4.0, "The size of the puffs an Aberrant shrieks, blocks.");
    public static final Num HAZE_PUFFS = t("wellHaze", "puffs", 9, 0, 64, "Puffs over a well each time the game looks at it (0: none).");
    public static final Num HAZE_CLEAR = d("wellHaze", "clearNearCamera", 4.0, 0.0, 16.0, "They thin out closer to your eyes than this many blocks and are gone at a third of it (0: never).");
    public static final Num HAZE_TICKS = t("wellHaze", "ticks", 70, 2, 400, "How long such a puff hangs, ticks, give or take a third.");
    public static final Num HAZE_ALPHA = d("wellHaze", "opacity", 0.5, 0.0, 1.0, "How solid such a puff is at its thickest. The game draws nothing fainter than a tenth, so a low value leaves only specks.");
    public static final Num SPARKLE_CLEAR = d("endRodSparkles", "clearNearCamera", 1.5, 0.0, 16.0, "In the End, End Rod sparkles thin out closer to your eyes than this many blocks and are gone at a third of it (0: never).");

    // ---- the mist a slain dragon's breath storm leaves (client/StormMist; how deep, wide and long: kill.breathStormMist*) ----
    public static final Num MIST_COLOUR = t("stormMist", "colour", 0x6B4A9E, 0, 0xFFFFFF, "Its colour.");
    public static final Num MIST_PUFFS = t("stormMist", "puffs", 20, 0, 200, "Puffs of it that form each tick over the whole Eyrie, at its thickest (those out of sight are left out).");
    public static final Num MIST_SIZE = d("stormMist", "size", 2.7, 0.1, 8.0, "The size of a puff, blocks.");
    public static final Num MIST_TICKS = t("stormMist", "ticks", 110, 2, 1200, "How long a puff hangs, ticks, give or take a third.");
    public static final Num MIST_ALPHA = d("stormMist", "opacity", 0.4, 0.0, 1.0, "How solid a puff is at its thickest.");
    public static final Num MIST_CLEAR = d("stormMist", "clearNearCamera", 6.0, 0.0, 32.0, "Puffs thin out closer to your eyes than this many blocks and are gone at a third of it (0: never).");
    public static final Num MIST_SEEN = d("stormMist", "seenFrom", 72.0, 8.0, 256.0, "It is seen from this far, blocks.");
    public static final Num MIST_STEP = d("stormMist", "groundStep", 20.0, 1.0, 128.0, "Ground this many blocks higher or lower than the perch's foot has none.");
    public static final Num MIST_DRIFT = d("stormMist", "drift", 0.015, 0.0, 1.0, "Blocks a tick it runs outward from the perch.");
    public static final Num BREATH_ALPHA = d("breath", "puffOpacity", 0.7, 0.0, 1.0, "How solid such a billow is.");
    public static final Num BREATH_CLEAR = d("breath", "clearNearCamera", 3.5, 0.0, 16.0, "Client: burning breath closer to your eyes than this many blocks thins out, so you can see what breathes it (0: never).");

    static void define(ModConfigSpec.Builder b) {
        b.comment("How the End looks: its abyss-cyan sky and fog, glows that let dark creatures read, and attack warnings.").push("look");
        SKY = b.comment("Client: draw the End's own sky (abyss cyan, stars, a horizon glow) instead of vanilla's.").define("customSky", true);
        GLOW = b.comment("Client: draw the glow layers on the dragons and the Void Drifter.").define("glowLayers", true);
        Map<String, List<Num>> sections = new LinkedHashMap<>();
        for (Num n : ALL) sections.computeIfAbsent(n.section, k -> new ArrayList<>()).add(n);
        for (var e : sections.entrySet()) {
            b.push(e.getKey());
            for (Num n : e.getValue())
                n.value = n.integer ? b.comment(n.comment).defineInRange(n.key, (int) n.def, (int) n.min, (int) n.max)
                        : b.comment(n.comment).defineInRange(n.key, n.def, n.min, n.max);
            b.pop();
        }
        b.pop();
    }

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean endSky() { return safeB(SKY, true); }
    public static boolean glowLayers() { return safeB(GLOW, true); }
}
