package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's config. Lattice and scale values are STARTUP config: read once at launch, before any world loads,
 * because world generation depends on them and changing them under an existing world would move every cluster.
 */
public final class EndOverhaulConfig {
    private EndOverhaulConfig() {}

    public static final ModConfigSpec STARTUP_SPEC;
    private static final ModConfigSpec.BooleanValue COURT_ON;
    private static final ModConfigSpec.IntValue COURT_DISTANCE, COURT_STEP, COURT_WELL_SEARCH;
    private static final ModConfigSpec.BooleanValue DOME_EDGE;
    private static final ModConfigSpec.BooleanValue POST_ANIMATE, POST_STIR, POST_STRAIN, POST_MOTES;
    private static final ModConfigSpec.DoubleValue POST_SWAY, POST_CLINK;
    private static final ModConfigSpec.IntValue POST_STIR_RANGE, POST_RENDER_DISTANCE;
    private static final ModConfigSpec.DoubleValue DOME_STRENGTH, DOME_INSIDE, DECK_CALM_OPACITY, DECK_CHURN, DECK_TOWERS, DECK_BOX_STEP, DECK_BOX_THICK, DECK_BOX_THIN, DECK_GREEN_TINT, DECK_LAYER_OPACITY, PACK_WATER_TINT, PACK_DEEP_HUSH, PACK_DEEP_LIGHT;
    private static final ModConfigSpec.IntValue DOME_BOTTOM, DOME_CURVE;
    private static final ModConfigSpec.BooleanValue VOID_SURFACE;
    private static final ModConfigSpec.DoubleValue VOID_SURFACE_TINT, VOID_SURFACE_FOG_DIM, VOID_STAR_SIZE, VOID_STAR_BRIGHT, VOID_STAR_TWINKLE, VOID_STAR_TWINKLE_SPEED;
    private static final ModConfigSpec.IntValue VOID_STARS, VOID_STAR_RANGE, VOID_SURFACE_REACH, DECK_MAX_PUFFS;
    private static final ModConfigSpec.DoubleValue DECK_BUILD_HEADROOM;
    private static final ModConfigSpec.DoubleValue GROVE_EASE, GROVE_SPREAD, STORM_FOG_EASE;
    private static final ModConfigSpec.BooleanValue DECK, DECK_CACHED_MESH, DECK_OFF_THREAD, DECK_TIMING_LOG, PACK_POST_EFFECTS;
    private static final ModConfigSpec.IntValue DECK_FOG_NEAR, DECK_SWIRL_CORE;
    private static final ModConfigSpec.IntValue DECK_MAX_CELLS, DECK_CYCLE, DECK_EYE, DECK_EYE_FADE, DECK_RIM_FADE, DECK_VIEW, DECK_REBUILD, DECK_FOG;
    private static final ModConfigSpec.IntValue DECK_WALL_INNER, DECK_WALL_REACH, DECK_WALL_SPACING, DECK_WALL_HEIGHT, DECK_WALL_HEAP_IN;
    private static final ModConfigSpec.DoubleValue DECK_WALL_OPACITY, DECK_WALL_RISE, DECK_WALL_FLASH, DECK_WALL_HAZE;
    private static final ModConfigSpec.DoubleValue DECK_SPACING, DECK_CURVE, DECK_SPIRAL, DECK_CALM, DECK_FAST, DECK_FLASH, DECK_OPACITY;

    private static final ModConfigSpec.IntValue CLUSTER_SPACING;
    private static final ModConfigSpec.DoubleValue JITTER;
    private static final ModConfigSpec.IntValue SPAWN_MIN;
    private static final ModConfigSpec.IntValue SPAWN_MAX;
    private static final ModConfigSpec.IntValue SAT_MIN;
    private static final ModConfigSpec.IntValue SAT_PEAK, SAT_PEAK_WIDTH, WILD_MAX, WILD_RADIUS;
    private static final ModConfigSpec.DoubleValue SAT_FALLOFF, WILD_CHANCE;
    private static final ModConfigSpec.DoubleValue LIFE_FULL, LIFE_HALF_STEP, LIFE_CUTOFF, LIFE_FADE_DAYS, LIFE_HAZE_MIN, LIFE_ADDITIONS_MIN, LIFE_LOOP_FLOOR, LIFE_SPAWN_MIN, LIFE_MUSIC_MIN, LIFE_SEED_DAYS;
    private static final ModConfigSpec.IntValue LIFE_SEED_INTERVAL;
    private static final ModConfigSpec.DoubleValue WILD_HEALTH, WILD_SCALE, WILD_NEST_BONES, WILD_NEST_BURN;
    private static final ModConfigSpec.IntValue WILD_SCALES_MIN, WILD_SCALES_MAX, WILD_MEMBRANES, WILD_XP, WILD_NEST_RADIUS, WILD_NEST_SPOILS, WILD_NEST_LANDINGS, WILD_ISLAND_RADIUS, WILD_ARENA;
    private static final ModConfigSpec.IntValue SAT_MAX;
    private static final ModConfigSpec.IntValue SAT_DIST_MIN;
    private static final ModConfigSpec.IntValue SAT_DIST_MAX;
    private static final ModConfigSpec.IntValue DOMAIN_MARGIN;
    private static final ModConfigSpec.IntValue END_SCALE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DIMENSION_LEVELS;

    public static final ModConfigSpec.IntValue EYRIE_RADIUS;
    public static final ModConfigSpec.IntValue SATELLITE_ISLAND_RADIUS;
    public static final ModConfigSpec.IntValue STEPPING_STONE_SPACING;
    public static final ModConfigSpec.BooleanValue CAUSEWAYS_ENABLED;
    public static final ModConfigSpec.IntValue CAUSEWAY_LINKS, CAUSEWAY_CITY_CLEAR;
    public static final ModConfigSpec.DoubleValue CAUSEWAY_MAX_LENGTH, CAUSEWAY_SPACING, CAUSEWAY_COURT_GAP, CAUSEWAY_STRAY, CAUSEWAY_BOW,
            CAUSEWAY_RADIUS_MIN, CAUSEWAY_RADIUS_MAX, CAUSEWAY_GAP_CHANCE, CAUSEWAY_STRETCH, CAUSEWAY_PEBBLE_CHANCE, CAUSEWAY_PEAK_MIN;
    public static final ModConfigSpec.DoubleValue SMALL_DEBRIS_SHARE;
    public static final ModConfigSpec.IntValue FRAME_RETURN_SEARCH;
    private static final ModConfigSpec.BooleanValue LIGHT_PAIRS, KEEP_ARRIVALS;
    private static final ModConfigSpec.IntValue PAIR_SEARCH;
    private static final ModConfigSpec.IntValue PAIR_REACH;
    public static final ModConfigSpec.DoubleValue DOMAIN_DEBRIS_THRESHOLD;
    public static final ModConfigSpec.DoubleValue WASTES_DEBRIS_THRESHOLD;
    private static final ModConfigSpec.BooleanValue ROUGH_TERRAIN, BIG_SPIRES;
    private static final ModConfigSpec.DoubleValue BIG_SPIRE_CHANCE, BIG_SPIRE_CENTRE, BIG_SPIRE_RIM;
    private static final ModConfigSpec.IntValue BIG_SPIRE_CELL, BIG_SPIRE_BASE_Y, BIG_SPIRE_MIN_RADIUS, BIG_SPIRE_MAX_RADIUS, BIG_SPIRE_MIN_HEIGHT, BIG_SPIRE_MAX_HEIGHT,
            BIG_SPIRE_CLEARANCE;
    private static final ModConfigSpec.DoubleValue ROUGH_MARGIN, ROUGH_WASTES, ROUGH_DEEP, ROUGH_SHEAR_CHANCE, ROUGH_TERRACE_SHARE, ROUGH_TERRACE_EDGE, ROUGH_SHEAR_WAVER, ROUGH_SPIRE_CHANCE,
            ROUGH_HANGING_CHANCE, ROUGH_CRATER_CHANCE;
    private static final ModConfigSpec.IntValue ROUGH_SHEAR_CELL, ROUGH_SHEAR_RADIUS, ROUGH_SHEAR_MIN, ROUGH_SHEAR_MAX, ROUGH_TERRACE_STEP, ROUGH_FADE, ROUGH_STRUCTURE_CLEAR,
            ROUGH_SPIRE_MIN, ROUGH_SPIRE_MAX, ROUGH_CRATER_DEPTH;

    private static final ModConfigSpec.IntValue END_SEARCH_RADIUS, FRAME_SNAP, END_PLATFORM_Y, NETHER_SCAN_TOP;
    private static final ModConfigSpec.DoubleValue HALF_CHARGE, DOUBLE_CHARGE, TRIPLE_CHARGE;
    private static final ModConfigSpec.DoubleValue KEEPER_HEALTH, KEEPER_ATTACK, KEEPER_ARMOR, KEEPER_SPEED;
    private static final ModConfigSpec.IntValue LITH_XP_MIN, LITH_XP_MAX, WYRM_XP;
    private static final ModConfigSpec.DoubleValue KEEPER_PHASE2, KEEPER_PHASE3, KEEPER_PROJECTILE_MULT, KEEPER_SLAM_RADIUS, KEEPER_SLAM_DAMAGE,
            KEEPER_GLARE_DAMAGE, KEEPER_GLARE_RANGE, KEEPER_AWAKEN_RANGE, KEEPER_P3_SPEED;
    private static final ModConfigSpec.IntValue KEEPER_AWAKEN_TICKS, KEEPER_SHIFT_TICKS, KEEPER_SLAM_WINDUP, KEEPER_SLAM_COOLDOWN, KEEPER_GLARE_WINDUP,
            KEEPER_GLARE_COOLDOWN, KEEPER_RESET_TICKS;
    private static final ModConfigSpec.DoubleValue KEEPER_PULL_MIN, KEEPER_PULL_MAX, KEEPER_SWEEP_RADIUS, KEEPER_SWEEP_DAMAGE, KEEPER_VULNERABLE_MULT;
    private static final ModConfigSpec.IntValue RIFT_MOVE_LIMIT, RIFT_LEASH_RADIUS, ALTAR_SCULK_COST, ALTAR_RADIUS, ALTAR_SEEPED, ALTAR_MEND;
    private static final ModConfigSpec.IntValue DRAGON_REST_AFTER, DRAGON_WAKE_RADIUS;
    private static final ModConfigSpec.IntValue DRAGON_CHARGE_WINDUP, DRAGON_STRAFE_AIM, DRAGON_PERCH_MIN, DRAGON_PERCH_MAX;
    private static final ModConfigSpec.IntValue HEAL_SPILL_XP, HEAL_SPILL_INTERVAL, WILD_RETURN_CHECK;
    private static final ModConfigSpec.DoubleValue HEAL_SPILL_RADIUS, WILD_RETURN_DAYS;
    private static final ModConfigSpec.BooleanValue WILD_RETURNS;
    private static final ModConfigSpec.BooleanValue DRAGON_PATROL, STORM_FOG;
    private static final ModConfigSpec.IntValue PATROL_MIN, PATROL_MAX, PATROL_RADIUS_MIN, PATROL_RADIUS_MAX, PATROL_WAYPOINTS, PATROL_HEIGHT,
            PATROL_MARGIN, PATROL_MAX_TICKS, DRAGON_REPLANT_REACH, DRAGON_REPLANT_INTERVAL, DRAGON_REPLANT_RETRY, STORM_FOG_DISTANCE, STORM_FOG_MIN, STORM_FOG_BAND, STORM_FOG_FADE;
    private static final ModConfigSpec.DoubleValue STORM_FOG_PER_DAY;
    private static final ModConfigSpec.IntValue CITY_EYRIE_CLEAR, CITY_MIN_SURFACE, CITY_SAT_CLEAR;
    private static final ModConfigSpec.IntValue ARRIVAL_HEIGHT, ARRIVAL_WATCH, ARRIVAL_CLOUD, GLIDE_CLEARANCE, OVERHANG_REACH, LIFT_OFF, DEATH_FLIGHT;
    private static final ModConfigSpec.DoubleValue ARRIVAL_RADIUS, ARRIVAL_SPEED, SETTLE_SPEED;
    private static final ModConfigSpec.IntValue PERCH_OFFSET, PERCH_RISE, PILLAR_COUNT, PILLAR_RING, ARENA_RADIUS, DRAGON_LINK_DELAY,
            DRAGON_SEEK_SECONDS, DRAGON_BAR_RANGE;
    private static final ModConfigSpec.IntValue CLOUD_MEAN, TIDE_AMPLITUDE, LAYER_VIEW, POST_RANGE, GROUNDING_DELAY, DRAG_TICKS;
    private static final ModConfigSpec.IntValue ROOST_RADIUS, XP_TRAIL_INTERVAL, XP_TRAIL_VALUE, SCALE_SHED_MIN, SCALE_SHED_MAX, STORM_CALM,
            STORM_WILD, MAX_LOOSE_SCALES;
    private static final ModConfigSpec.IntValue KILL_SCALES_MIN, KILL_SCALES_MAX, FIRST_KILL_XP, REPEAT_KILL_XP, STORM_CLOUDS, STORM_CLOUDS_PER_DAY,
            STORM_CLOUDS_MAX, STORM_DURATION, KILL_MEMBRANES, VAULT_REACH, STORM_SPREAD, HEART_RADIUS, DESTABILISE_INTERVAL,
            RESUMMON_CRYSTALS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> DESTABILISE_FATES;
    private static final ModConfigSpec.DoubleValue DESTABILISED_SLOW;
    private static final ModConfigSpec.IntValue SENSE_CELLS, PULSE_NEAR, PULSE_FAR, PULSE_FASTEST, PULSE_SLOWEST, EYRIE_SYNC_TICKS;
    private static final ModConfigSpec.BooleanValue COMPASS_FINDS_EYRIE, CLOCK_IN_END;
    private static final ModConfigSpec.BooleanValue FIRST_KILL_EGG;
    private static final ModConfigSpec.DoubleValue SKY_VISIT_RADIUS;
    private static final ModConfigSpec.BooleanValue SKY_RENAME_VISIT;
    private static final ModConfigSpec.DoubleValue EO_QUIET_SPAWN, EO_LIFE_EDGE;
    private static final ModConfigSpec.BooleanValue EO_CALM, EO_SPARE_FIRST;
    private static final ModConfigSpec.IntValue STARE_TICKS, STARE_NOTICE, STARE_RANGE, STARE_GRACE, SKY_MAX_NODES, SKY_HALFWAY, SKY_SPYGLASS_TICKS, SKY_AMETHYST_TICKS;
    private static final ModConfigSpec.DoubleValue SKY_EYE_RANGE, SKY_SPYGLASS_RANGE, SKY_AMETHYST_RANGE, SKY_RANGE_FADE, SKY_EYE_BRIGHTNESS, SKY_SPYGLASS, SKY_LIGHT_SCALE;
    private static final ModConfigSpec.IntValue SKY_STAR_GROWTH_MAX;
    private static final ModConfigSpec.DoubleValue SKY_STAR_MERGE, SKY_CONSTELLATION, SKY_STAR_GROWTH, SKY_FIGURE_LINES, SKY_FIGURE_SCOPED_LINES, SKY_FIGURE_NEAR;
    private static final ModConfigSpec.IntValue CITY_DECAY_DAYS;
    private static final ModConfigSpec.BooleanValue CITY_ALTARS, CITY_TOP_VAULT;
    private static final ModConfigSpec.IntValue CITY_RUNTIME_INTERVAL, CITY_RUNTIME_CHUNKS, CITY_RUNTIME_RADIUS;
    private static final ModConfigSpec.DoubleValue CITY_RUBBLE, CITY_TEAR_POOLS, CITY_GUARD_RADIUS;

    /** The First's wells (1.0.0): sites, cairns and totems, crops, rites, hunting. */
    private static final ModConfigSpec.IntValue WELL_REGION, WELL_MARGIN, WELL_ISLET_Y, WELL_STARTERS, WELL_FRAGMENTS, WELL_MARKERS,
            WELL_WAYFINDER_RANGE, CAIRN_RADIUS, CAIRN_MAX, CAIRN_HEIGHT, TOTEM_HEIGHT, CAIRN_INTERVAL, CAIRN_PER_DAY, CROP_RADIUS, CROP_MAX, CROP_INTERVAL,
            CROP_HEIGHT, RITE_INTERVAL, RITE_TICKS, RITE_MIN_TOTEM, MOTE_EAT_INTERVAL, WELL_RETURN_DISTANCE, WELL_EDGE_INTERVAL,
            WELL_PLOTS, STACK_TRIES, WELL_FEATURE_CLEARANCE, WELL_LOCATE_FAR;
    private static final ModConfigSpec.DoubleValue WELL_CHANCE, MOTE_EAT_CHANCE;
    private static final ModConfigSpec.BooleanValue WELL_PATHS, CAIRNS_ON, CROPS_ON, RITES_ON, HUNT_BEASTS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> RITE_OUTPUTS;
    private static final List<String> DEFAULT_RITE_OUTPUTS = List.of("endoverhaul:void_mote=5", "endoverhaul:bleached_domain_coral=3",
            "endoverhaul:bleached_domain_coral_fan=2", "endoverhaul:first_trinket=1");
    private static final ModConfigSpec.IntValue LATTICE_PORTAL_TICKS;
    private static final ModConfigSpec.DoubleValue LATTICE_FLIGHT_MIN, LATTICE_FLIGHT_MAX, LATTICE_FLIGHT_PER_THOUSAND, LATTICE_HOLD;
    private static final ModConfigSpec.IntValue LATTICE_LEAVE_TICKS, SKY_MIN_STARS, SKY_MAX_STARS, SKY_FIELD;
    private static final ModConfigSpec.DoubleValue SKY_BAND, SKY_SIZE, SKY_APPARENT, SKY_MIN_RADIUS, SKY_MAX_RADIUS, SKY_MARKER_HEIGHT,
            SKY_MARKER_SIZE, SKY_MARKER_MIN, SKY_MARKER_MAX;
    private static final ModConfigSpec.IntValue FIRST_WELL_RADIUS, FIRST_SPAWN_SWEEP, FIRST_REACH, FIRST_FOLLOW, FIRST_STAND, FIRST_OFFER_RADIUS, FIRST_MOURN, FIRST_BOTTLE_COOLDOWN, FIRST_PHASE_RANGE, FIRST_DOMAIN_CHECK, FIRST_CAUGHT, FIRST_ABERRANT_MOURN, VILLAGE_MIN, VILLAGE_MAX, WELL_REFILL, WELL_DRAIN_MEMORY, WELL_INSISTENT, WELL_SHRINK, SHRIEK_DARKNESS, SHRIEK_DISTANCE, CLOUD_PASSES, CLOUD_COOLDOWN, VILLAGE_CLEARANCE, CLOUD_BOTTLES, CLOUD_REGEN, STABLE_CHORUS_REACH,
            ANCHOR_MAX, ANCHOR_DEATH, ANCHOR_XP, ANCHOR_MOTES, DEAD_SPACING, BIOME_MARGIN, GROVE_FOG, GROVE_CLEAR;
    private static final ModConfigSpec.DoubleValue ANCHOR_VILLAGE;
    private static final ModConfigSpec.IntValue DRIFTER_INTERVAL, DRIFTER_CAP, DRIFTER_KELP_CAP, DRIFTER_RIBBON_CAP, DRIFTER_RANGE, DRIFTER_GLIDE;
    private static final ModConfigSpec.DoubleValue DRIFTER_LARGE, DRIFTER_SPEED, DRIFTER_SPRINT, DRIFTER_LEAP, DRIFTER_LEAP_FORWARD, DRIFTER_LEAP_GRAVITY, DRIFTER_SHADOW, DRIFTER_RIDDEN;
    private static final ModConfigSpec.DoubleValue LITH_FIND, LITH_SPEED, LITH_HEALTH, LITH_OTHER_DAMAGE, LITH_REGROW, LITH_RICH_SHARE;
    private static final ModConfigSpec.IntValue LITH_RICH_CAP, LITH_RICH_GAP;
    private static final ModConfigSpec.IntValue POND_INTERVAL, POND_RANGE, POND_TRIES, POND_FROG_CAP, POND_FROG_GROUP_MIN, POND_FROG_GROUP_MAX, POND_CUBE_CAP,
            POND_MERGE_CAP, POND_MERGE_COOLDOWN, POND_SPLIT_COOLDOWN, POND_BREED_RANGE, POND_RIM_REACH;
    private static final ModConfigSpec.DoubleValue POND_FROG_CHANCE, POND_CUBE_CHANCE, POND_BOTTLE_CHANCE, POND_FIELD_BOUNCE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> POND_FROG_BIOMES, POND_CUBE_BIOMES;
    private static final List<String> DEFAULT_FROG_BIOMES = List.of("endoverhaul:end_wastes", "endoverhaul:void_kelp_forest", "endoverhaul:chorus_grove", "endoverhaul:crystal_shelf",
            "endoverhaul:breath_fen");
    private static final List<String> DEFAULT_CUBE_BIOMES = List.of("endoverhaul:end_wastes", "endoverhaul:void_kelp_forest", "endoverhaul:breath_fen");
    private static final ModConfigSpec.BooleanValue CAVES_ENABLED;
    private static final ModConfigSpec.IntValue CAVES_MIN_Y, CAVES_MAX_Y, CAVES_ROOF, CAVES_FLOOR, CAVES_EDGE, CAVES_DECOR_TRIES, CAVES_DEEP_Y, CAVES_ROOF_REACH;
    private static final ModConfigSpec.DoubleValue CAVES_MIN_HEIGHT, CAVES_FISSURE_SCALE, CAVES_FISSURE_WIDTH, CAVES_FISSURE_STRETCH, CAVES_FISSURE_SHARE,
            CAVES_CHAMBER_SCALE, CAVES_CHAMBER_THRESHOLD, CAVES_ROUGHNESS, CAVES_EDGE_SOFTNESS, CAVES_POOL_CHANCE, CAVES_CARVING_CHANCE, CAVES_SAC_CHANCE;
    // w6 ticket C: seam mouths, sealed caches and the crawlers that answer them
    private static final ModConfigSpec.DoubleValue CAVES_MOUTH_CHANCE, CAVES_MOUTH_RUBBLE, CAVES_MOUTH_LIP, CAVES_CACHE_SHARE;
    private static final ModConfigSpec.IntValue CAVES_MOUTH_MIN, CAVES_MOUTH_MAX, CAVES_MOUTH_CLEAR, CAVES_CACHE_SACS_MIN, CAVES_CACHE_SACS_MAX, CAVES_CACHE_SAC_REACH,
            CRAWLER_ALARM_RANGE, CRAWLER_SAC_STRING_MIN, CRAWLER_SAC_STRING_MAX, CRAWLER_SAC_SHEAR_MIN, CRAWLER_SAC_SHEAR_MAX, CRAWLER_SAC_BURN;
    private static final ModConfigSpec.IntValue CRAWLER_LIGHT, CRAWLER_INTERVAL, CRAWLER_RANGE, CRAWLER_TRIES, CRAWLER_CAP, CRAWLER_DEPTH, CRAWLER_BURST,
            CRAWLER_FREEZE, CRAWLER_SAFE_FALL, CRAWLER_GROW, CRAWLER_HATCH_RANGE, CRAWLER_HATCH_CAP, CRAWLER_FLEE_RANGE;
    private static final ModConfigSpec.DoubleValue CRAWLER_HEALTH, CRAWLER_DAMAGE, CRAWLER_SPEED, CRAWLER_DROP_REACH, CRAWLER_HATCH_CHANCE, CRAWLER_HATCHLING_HEALTH,
            CRAWLER_HATCHLING_SCALE;
    private static final ModConfigSpec.DoubleValue LITH_SWAY, LITH_TURN;
    private static final ModConfigSpec.IntValue LITH_SWAY_PERIOD, LITH_EGG_LANE;
    private static final ModConfigSpec.IntValue LITH_PAUSE, LITH_REGION, LITH_PER_REGION, LITH_MIN_GAP, LITH_MAX_GAP, LITH_CLIMB, LITH_HOME, LITH_VIEW;
    private static final ModConfigSpec.DoubleValue MITE_GATE, MITE_CRACK, MITE_POTION, MITE_PEARL;
    private static final ModConfigSpec.IntValue MITE_LURE, MITE_LOCAL_CAP, GRAZER_BREED_CAP;
    // T10: Grazer and Wyrm behaviour.
    private static final ModConfigSpec.IntValue GB_CRUISE_MIN, GB_CRUISE_MAX, GB_SWOOP_MIN, GB_SWOOP_MAX, GB_FLOWER_RANGE, GB_GRAZE_TICKS, GB_ROOST_RANGE;
    private static final ModConfigSpec.DoubleValue GB_SWOOP_SPEED, GB_ORB_HITBOX, GB_BOB, GB_GROVE_LAV, GB_GROVE_ROSE, GB_ROOST_ROSE, GB_MARGIN_LAV, GB_MARGIN_ROSE;
    private static final ModConfigSpec.IntValue WB_REST_CHECK, WB_REST_MIN, WB_REST_MAX, WB_NOOK_RANGE, WB_ANGER_TICKS, WB_AGGRO_TICKS, WB_ATTACK_COOLDOWN;
    private static final ModConfigSpec.DoubleValue WB_REST_CHANCE, WB_ATTACK_DAMAGE, WB_SWOOP_CHANCE;
    private static final ModConfigSpec.IntValue GRAZER_EXHALE, GRAZER_ORB_REGROW, GRAZER_FLEE_TICKS, GRAZER_SEEK, GRAZER_INTERVAL, GRAZER_BASE_CAP,
            GRAZER_MAX_CAP, GRAZER_RANGE, GRAZER_HERD, GRAZER_LAYER_TICKS, GRAZER_NEST_TICKS;
    private static final ModConfigSpec.DoubleValue GRAZER_PER_DAY, GRAZER_FLEE_SPEED;
    private static final ModConfigSpec.IntValue WYRM_SHED_MIN, WYRM_SHED_MAX, WYRM_BURST_COOLDOWN, WYRM_SEEK, WYRM_HEIGHT_MIN, WYRM_HEIGHT_MAX,
            WYRM_INTERVAL, WYRM_BASE_CAP, WYRM_MAX_CAP, WYRM_RANGE, SHADOW_INTERVAL, SHADOW_CAP, SHADOW_RANGE, SHADOW_CAT_RADIUS;
    private static final ModConfigSpec.IntValue CORAL_BLEACH, CORAL_BLEACH_SPREAD, CORAL_PATCH, CORAL_BREATH_GROWTH, CORAL_MEMBRANE_GROWTH, CORAL_CROWD;
    private static final ModConfigSpec.DoubleValue CORAL_SPREAD, CORAL_REGROW, CORAL_BREATH_FACTOR, CORAL_CHANCE_CENTER, CORAL_CHANCE_EDGE, CORAL_CHARGE;
    private static final ModConfigSpec.IntValue CORAL_FAN_LIGHT, CORAL_WALL_FAN_TRIES;
    private static final ModConfigSpec.DoubleValue CORAL_FAN_GEN, CORAL_FAN_SPREAD;
    private static final ModConfigSpec.IntValue STAB_TRUNK, BREWER_TICKS, BREWER_CLUMPS, BREWER_BREWING_DROP, BREWER_EMPTY_DROP, BREWER_BUD_COOLDOWN, BREWER_GROW, INGESTOR_GEL, INGESTOR_GROW, INGESTOR_STOCK, INGESTOR_POUR_RANGE, INGESTOR_POUR_INTERVAL, INGESTOR_WILD_CAP, INGESTOR_WILD_DAYS, INGESTOR_INTERVAL;
    private static final ModConfigSpec.DoubleValue BREWER_DOMAIN_SPEED, BREWER_FERAL_FLEE;
    private static final ModConfigSpec.DoubleValue BREWER_WILD, BREWER_BOTTLE;
    private static final ModConfigSpec.IntValue BREWER_WILD_EVERY, BREWER_WILD_REST;
    private static final ModConfigSpec.DoubleValue STAB_GROW, STAB_CHANCE_CENTER, STAB_CHANCE_EDGE;
    private static final ModConfigSpec.IntValue TREE_HEIGHT_MIN, TREE_HEIGHT_MAX, TREE_CORE,
            TREE_LITTER, LITTER_BURN;
    private static final ModConfigSpec.DoubleValue TREE_CHANCE_CENTER, TREE_CHANCE_EDGE, TREE_BUDDING, LITTER_DROP, LITTER_DROP_DOMAIN, LITTER_GEN_GROVE,
            LITTER_GEN_ELSEWHERE;
    private static final ModConfigSpec.IntValue GEL_BLOCK_LIGHT;
    private static final ModConfigSpec.DoubleValue GEL_BLOCK_BOUNCE, FURNACE_CHORUS_BURN, FURNACE_FAST_COOK;
    private static final ModConfigSpec.IntValue DISH_JELLY_FLOAT, DISH_STEW_COMFORT, DISH_SEARED_NOURISH, DISH_FEAST_NOURISH, DISH_DUSKCAP_NIGHT_VISION, POPPED_CHORUS_BURN;
    private static final ModConfigSpec.IntValue HARVEST_RESET, HARVEST_MIN, HARVEST_MAX, UNSTABLE_EFFECT_TICKS, UNSTABLE_SPREAD, SPROUT_SPREAD, TREE_VINE_LENGTH, DRIFTVINE_MAX, DRIFTVINE_LIGHT, DRIFTBERRY_SLOWFALL;
    private static final ModConfigSpec.DoubleValue UNSTABLE_GROW, UNSTABLE_SURGE, UNSTABLE_BLINK, UNSTABLE_REACH, UNSTABLE_REACH_MIN, UNSTABLE_BLINK_REACH, UNSTABLE_EDGE_START, UNSTABLE_EDGE_SHARE, UNSTABLE_DEAD_SHARE, UNSTABLE_BEYOND, UNSTABLE_PLANTS, STABLE_SHARE, SPROUT_BONEMEAL, DRIFTVINE_GROW, DRIFTVINE_RIPEN, DRIFTVINE_GEN_BERRIES;
    private static final ModConfigSpec.DoubleValue WYRM_BURST_RANGE, WYRM_BURST_PUSH, WYRM_PER_DAY, SHADOW_CHANCE, SHADOW_MEMBRANE;
    private static final ModConfigSpec.IntValue BLOOM_TIDE_BONUS, BLOOM_LIGHT, BLOOM_RECHECK, BLOOM_SPENT, BLOOM_PLANT_RADIUS, BLOOM_PATCH_TRIES, BLOOM_XP_TICKS, BLOOM_XP_AMOUNT, BLOOM_XP_STORE, BLOOM_CROWD_RADIUS, BLOOM_CROWD_HEIGHT, BLOOM_CROWD_SHARE;
    private static final ModConfigSpec.DoubleValue BLOOM_GRAZER_REACH, BLOOM_XP_RELEASE, BLOOM_PATCH_CENTER, BLOOM_PATCH_EDGE;
    private static final ModConfigSpec.DoubleValue GROVE_LUSH_EDGE, GROVE_MOSS_PATCHES, GROVE_SPROUTS;
    private static final ModConfigSpec.IntValue GROVE_MOSS_SIZE, BREATH_MOSS_LIGHT;
    private static final ModConfigSpec.BooleanValue VOID_SLATE;
    private static final ModConfigSpec.IntValue HOARD_CELL, HOARD_LIGHT, HOARD_XP_MIN, HOARD_XP_MAX, HOARD_FORTUNE_XP, HOARD_STEEP_XP;
    private static final ModConfigSpec.DoubleValue HOARD_CHANCE, HOARD_RADIUS, HOARD_FILL;
    private static final ModConfigSpec.IntValue SLATE_DEPTH, SLATE_JITTER, SOIL_PATCH_SCALE, LOAM_DEPTH,
            MOSS_MEAL_RADIUS, MOSS_MEAL_TRIES, MOSS_CORAL_RANGE;
    private static final ModConfigSpec.DoubleValue SOIL_RAMP, SOIL_COVER, FIREBALL_SCORCH, MOSS_SPREAD, MOSS_CORAL_BOOST,
            MOSS_CARPET, MOSS_SPROUT;
    private static final ModConfigSpec.IntValue EGG_DOMAIN_DAYS, EGG_CHECK, EGG_TREE_RANGE, EGG_TREE_DEPTH, EGG_PAIR_RANGE, EGG_TREE_COOLDOWN,
            EGG_AREA_RADIUS, EGG_AREA_CAP, EGG_MIN_TRUNK, EGG_NEST_REACH, EGG_HATCH, EGG_HATCH_MIN, EGG_HATCH_MAX, HATCHLING_GROW, HATCHLING_LEASH, EGG_NO_TREE;
    private static final ModConfigSpec.DoubleValue EGG_CHANCE, HATCHLING_SCALE;
    private static final ModConfigSpec.DoubleValue CRAWLER_SEED_UNSTABLE, CHARGED_EAT_SHARE;
    private static final ModConfigSpec.IntValue CHARGED_COOLDOWN;
    private static final ModConfigSpec.IntValue CRAWLER_CAPACITY, CRAWLER_HOP, CRAWLER_FEEDS_WEAVE, CRAWLER_UNTENDED_DAYS, CRAWLER_FILL_LEVELS,
            CRAWLER_SCATTER, CRAWLER_FIRST_RANGE, CRAWLER_FEEDS_FULL, CRAWLER_FEED_TICKS, CRAWLER_FEED_INTERVAL, CRAWLER_STALK_REST, CRAWLER_REST, CRAWLER_SHEAR_MIN,
            CRAWLER_SHEAR_MAX, CRAWLER_KILL_MIN, CRAWLER_KILL_MAX, CRAWLER_BOOST_TICKS, CRAWLER_BOOST_FACTOR, CRAWLER_NEST_PLAYER, CRAWLER_NEST_REGROW,
            CRAWLER_DRAW_RANGE, CRAWLER_NYMPH_TICKS, CRAWLER_NEST_MIN, CRAWLER_NEST_MAX, CRAWLER_NEST_HANG_MIN, CRAWLER_NEST_HANG_MAX, CRAWLER_NEST_THICKET, CRAWLER_SCAN_SAMPLES,
            CRAWLER_WEAVE_TICKS, CRAWLER_TEND_RANGE, CRAWLER_STUCK_TICKS, CRAWLER_STUCK_LAST, POND_MITE_XP, TEAR_POOL_DEPTH;
    private static final ModConfigSpec.DoubleValue CRAWLER_TELEPORT_GAP, CRAWLER_STUCK_RISE, CRAWLER_CLIMB_SPEED, CRAWLER_TRUNK_NEST, TEAR_POOL_GROVE, TEAR_POOL_WASTES;
    private static final ModConfigSpec.DoubleValue CRAWLER_NEST_GROVE, CRAWLER_NEST_WASTES, CRAWLER_LITTER;
    private static final ModConfigSpec.DoubleValue FIRST_TRAIL, OFFER_NOTHING, OFFER_SOMETIMES, OFFER_SWING, FIRST_NIGHT, FIRST_MOON, OFFER_BOTTLE, FIRST_SCULK_GROUND, FIRST_REACH_SPEED, FIRST_FOLLOW_SPEED, CLOUD_RADIUS, WELL_DRAIN_GENEROSITY;
    private static final ModConfigSpec.IntValue RELAY_COMMUNAL_ITEMS, RELAY_PERSONAL_ITEMS;
    private static final ModConfigSpec.DoubleValue SCULK_RECEDE;
    private static final ModConfigSpec.IntValue RELAY_EYRIE_CLEARANCE;
    private static final ModConfigSpec.IntValue RELAY_SATELLITE_CLEARANCE;
    private static final ModConfigSpec.IntValue KEEPER_DUNGEON_SPACING, KEEPER_DUNGEON_DOMAIN_DISTANCE, KEEPER_DUNGEON_WELL_CLEARANCE, KEEPER_DUNGEON_COVER, STRONGHOLD_PILLAGERS, STRONGHOLD_CAMP_RADIUS,
            STRONGHOLD_CAMP_SEARCH, STRONGHOLD_CAMP_STEP, STRONGHOLD_INSIDE_PILLAGERS, STRONGHOLD_INSIDE_RADIUS, STRONGHOLD_DEEP_DEPTH, STRONGHOLD_ENDREM_EMPTY;
    private static final ModConfigSpec.DoubleValue STRONGHOLD_DEEP_CHANCE;
    private static final ModConfigSpec.BooleanValue KEEPER_DUNGEON_SPAWNER, STRONGHOLD_CAPTAIN, STRONGHOLD_SILVERFISH;
    private static final ModConfigSpec.ConfigValue<String> KEEPER_DUNGEON_SPAWNER_MOB;
    private static final ModConfigSpec.DoubleValue CB_HEALTH, CB_DAMAGE, CB_SPEED, CB_ARMOR, CB_LASH_MIN, CB_LASH_MAX, CB_LASH_PULL, CB_LASH_SLACK, CB_ASSIST, SW_SPEED, SW_GLARE_MIN;
    private static final ModConfigSpec.IntValue CB_LASH_COOLDOWN, CB_LASH_SLOW, CB_LASH_WINDUP, CB_LASH_MISS;
    private static final ModConfigSpec.DoubleValue SW_HEALTH, SW_ARMOR, SW_SHUT_DAMAGE, SW_BASH, SW_GLARE_RANGE, SW_GLARE_DAMAGE, SW_WAKE, SW_RELEASE;
    private static final ModConfigSpec.IntValue SW_GLARE_WINDUP, SW_GLARE_COOLDOWN, SW_OPEN_AFTER, SW_COUNT, SW_LEASH, SW_REST;
    private static final ModConfigSpec.IntValue BUNDLE_STACKS;
    private static final ModConfigSpec.IntValue MOTE_INTERVAL, MOTE_CAP, MOTE_RANGE, MOTE_LIFETIME, MOTE_RECEPTIVE, MOTE_SENSE,
            MOTE_CAP_RADIUS, MOTE_RELEASE_RANGE, MOTE_SHAKE_COOLDOWN;
    private static final ModConfigSpec.IntValue HOLLOW_INTERVAL, HOLLOW_DEEP, HOLLOW_FADE, HOLLOW_WINDOW, HOLLOW_WELL_DISTANCE, HOLLOW_RESTORE, HOLLOW_WITNESS, HOLLOW_STEADY_RANGE;
    private static final ModConfigSpec.DoubleValue HOLLOW_CHANCE, HOLLOW_AFTER_CHANCE, HOLLOW_AFTER_DAYS, HOLLOW_DRIFT, HOLLOW_FOLLOW, PEELED_CHANCE, PEELED_DOMAIN_CHANCE, PEELED_OVERWORLD;
    private static final ModConfigSpec.DoubleValue TEAR_CHANCE, TEAR_SKIP;
    private static final ModConfigSpec.IntValue TEAR_CORRECT;
    private static final ModConfigSpec.BooleanValue VISITS_ON;
    private static final ModConfigSpec.DoubleValue VISITS_CHANCE, VISITS_WALK_SPEED, VISITS_PATCH_SHARE;
    private static final ModConfigSpec.IntValue VISITS_ROLL, VISITS_CITY_RANGE, VISITS_PORTAL_RANGE, VISITS_RELAY_RANGE, VISITS_ALONE, VISITS_STAY,
            VISITS_FADE, VISITS_GAZE_EVERY, VISITS_GAZE_TICKS, VISITS_PATCH_RADIUS, VISITS_MIN_DIST, VISITS_MAX_DIST, VISITS_SCULK_RANGE, VISITS_ARRIVE, VISITS_DESPAWN;
    private static final ModConfigSpec.IntValue PEELED_INTERVAL, PEELED_AWAY, PEELED_ALONE, PEELED_WELL_RANGE, PEELED_SUPERCHARGE, PEELED_OVERFLOW, PEELED_STARE, PEELED_LOOK_BACK;
    private static final ModConfigSpec.BooleanValue SHELLLESS_FROM_SHED;
    private static final ModConfigSpec.DoubleValue SHELLLESS_SHELL_CHANCE;
    private static final ModConfigSpec.IntValue PEELED_VILLAGE_CAP, PEELED_STEP_OUT;
    private static final ModConfigSpec.IntValue PIN_RADIUS, PIN_TRIES, PIN_VEIN_MIN, PIN_VEIN_MAX, PIN_FIRST_CHECK, PIN_HIVE_SLOWDOWN;
    /** The Custodian (docs/19): a First its End City set rigid, keeping the top vault. */
    private static final ModConfigSpec.BooleanValue CUSTODIAN_ON;
    private static final ModConfigSpec.IntValue CUSTODIAN_WATCH_RANGE, CUSTODIAN_ATTACK_COOLDOWN, CUSTODIAN_WINDUP, CUSTODIAN_OPEN, CUSTODIAN_BLINK_COOLDOWN,
            CUSTODIAN_HOME_RADIUS, CUSTODIAN_HOME_BELOW, CUSTODIAN_HOME_ABOVE, CUSTODIAN_TOWER_DEPTH, CUSTODIAN_LEASH, CUSTODIAN_XP, CUSTODIAN_CHECK,
            CUSTODIAN_REACH_CHECK, CUSTODIAN_TEND, CUSTODIAN_MAX_FIGHTERS, CUSTODIAN_SWING;
    private static final ModConfigSpec.DoubleValue CUSTODIAN_TEND_VOLUME;
    private static final ModConfigSpec.BooleanValue CUSTODIAN_ANY_WATCHER;
    private static final ModConfigSpec.DoubleValue CUSTODIAN_PER_FIGHTER;
    private static final ModConfigSpec.DoubleValue CUSTODIAN_HEALTH, CUSTODIAN_SPEED, CUSTODIAN_WATCHED_SPEED, CUSTODIAN_SHUT_DAMAGE, CUSTODIAN_DAMAGE,
            CUSTODIAN_KNOCKBACK, CUSTODIAN_REACH, CUSTODIAN_BLINK_MIN, CUSTODIAN_HEAL;
    private static final ModConfigSpec.DoubleValue PIN_CENTRE, PIN_EDGE, PIN_WASTES;
    private static final ModConfigSpec.IntValue COLONY_DAYS, COLONY_INTERVAL, COLONY_CAP, COLONY_RADIUS, COLONY_DOMAIN_CAP, COLONY_MIN_DISTANCE;
    /** The First's roles (research/end-ecosystem-blocks-v2-2026-12-15.md). */
    private static final ModConfigSpec.IntValue WELLKEEPER_RADIUS, MOURNER_LEAD_RANGE, KEEPER_QUIET, ELDER_MIN_POPULATION;
    private static final ModConfigSpec.DoubleValue ELDER_CHANCE, ELDER_GENEROSITY, TRINKET_GENEROSITY;
    private static final ModConfigSpec.IntValue SEALED_LIQUID_YIELD, TRINKET_GIFT_COOLDOWN, SKY_LOCK_MINUTES;
    private static final ModConfigSpec.DoubleValue SEALED_DRINK_IGNORE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TRINKET_GIFTS;
    private static final List<String> DEFAULT_TRINKET_GIFTS = List.of("minecraft:diamond=3", "minecraft:emerald*4=5", "minecraft:ender_pearl*4=5",
            "minecraft:golden_apple=4", "minecraft:experience_bottle*4=5", "minecraft:end_rod*4=4", "endoverhaul:sealed_first_liquid=3",
            "endoverhaul:architectural_fragment=4");
    private static final ModConfigSpec.IntValue WAYFINDER_ESCORT, GATHERER_RADIUS, GATHERER_ORB_AGE, CORAL_WELCOME_TICKS, RECOIL_TICKS;
    private static final ModConfigSpec.DoubleValue CORAL_WELCOME, RECOIL_COOLING;
    private static final ModConfigSpec.DoubleValue COLONY_CHANCE, FIRST_TEAR_PULL, DRAGONWING_MEMBRANE, DRAGONWING_SCALE, ANCHORED_RISE, ANCHORED_DRAG;
    private static final ModConfigSpec.IntValue ANCHORED_LIFE;
    private static final ModConfigSpec.IntValue DRAGONWING_DURABILITY, DRAGONWING_BURN;
    private static final ModConfigSpec.IntValue FIRST_TEAR_RANGE;
    private static final ModConfigSpec.DoubleValue SHELLLESS_WASTES_CHANCE, SHULKER_MISS, DECAYING_SHELLLESS;
    private static final ModConfigSpec.DoubleValue MOTE_ROAM, MOTE_GENEROSITY;
    private static final ModConfigSpec.IntValue BIOME_EYRIE_CLEAR, GROVE_SCALE, SHELF_SCALE, KELP_SCALE;
    private static final ModConfigSpec.DoubleValue GROVE_COVER, MARGIN_WOBBLE, SHELF_COVER, KELP_COVER, QUIET_GROVE_SPAWNS;
    private static final ModConfigSpec.IntValue SHELF_RADIUS, SHELF_HEART_CRYSTALS;
    private static final ModConfigSpec.DoubleValue SHELF_GRAVITY, SHELF_HEART_SCALE;
    private static final ModConfigSpec.DoubleValue SHELF_DRIFT_CHANCE;
    private static final ModConfigSpec.DoubleValue CITY_FIRST_GROWTH, CITY_FIRST_OBSIDIAN, CITY_FIRST_CRYING, CITY_FIRST_VEINS;
    private static final ModConfigSpec.DoubleValue CITY_COLLAPSE, CITY_SAG, CITY_DEBRIS, CITY_OVERGROWTH, CITY_LEAN, CITY_FALLEN;
    private static final ModConfigSpec.IntValue SHELF_SPIRES, SHELF_CLUSTER_DROPS, SHELF_SUSPENDED_CLUSTERS, SHELF_SMALL_ISLAND;
    private static final ModConfigSpec.DoubleValue SHELF_CRUST_SMALL, SHELF_CRUST_LARGE, SHELF_HANG_CHANCE;
    private static final ModConfigSpec.DoubleValue SHELF_BUD_GROWTH, SHELF_BUD_CHANCE;
    private static final ModConfigSpec.DoubleValue KELP_LURE_RANGE, KELP_POD_CHANCE, KELP_MAT_CHANCE, KELP_MAT_FALL;
    private static final ModConfigSpec.DoubleValue SHELF_PROJECTILE_GRAVITY;
    private static final ModConfigSpec.IntValue SHELF_PROJECTILE_CHECK, SHELF_FUEL_MAX, SHELF_FUEL_DRAIN, SHELF_FUEL_FEED;
    private static final ModConfigSpec.DoubleValue SHELLLESS_SPEED, SHELLLESS_LITH_RANGE, SHELLLESS_LODGED_DAMAGE, SHELLLESS_LODGED_LEAVE, SHELLLESS_LODGED_REACH;
    private static final ModConfigSpec.IntValue SHELLLESS_LITH_PITS, SHELLLESS_RELODGE;
    private static final ModConfigSpec.IntValue BUNDLE_COOLDOWN;
    private static final ModConfigSpec.IntValue CITY_LAYOUT_TRIES;
    private static final ModConfigSpec.DoubleValue CITY_TOWER_LIFTS, CITY_SHIP_LIFTS, CITY_EDGE, CITY_TOPS, CITY_BRIDGES, CITY_CRUMBLE, CITY_HOLES, CITY_SHIP, CITY_ELYTRA, CITY_ELYTRA_LEFT, CITY_TRIM, CITY_LIGHTS, CITY_ELYTRA_SPREAD, CITY_ROOMS, CITY_STILLS, CITY_ROOFS, CITY_BRIDGES_DRESSED, CITY_ROOM_URN;
    private static final ModConfigSpec.DoubleValue STARE_HOLD_WIDTH, DRAGON_HEAD_VISIBILITY;
    private static final ModConfigSpec.IntValue ASCENT_DURATION, ASCENT_ABOVE, ASCENT_CLOUD, ASCENT_LIFT, ASCENT_MAX_LAUNCH, ASCENT_STALL, ASCENT_LANDING,
            ASCENT_GRACE;
    private static final List<String> DEFAULT_FATES = List.of("minecraft:shulker=168000:shed", "endoverhaul:breath_grazer=6000:die",
            "endoverhaul:wyrm=24000:fall", "endoverhaul:ingestor=48000:shrink");
    private static final ModConfigSpec.DoubleValue POST_CHANCE_CENTER, POST_CHANCE_EDGE, DRAG_SPEED;
    private static final ModConfigSpec.IntValue POST_REPLANT_INTERVAL, POST_REPLANT_CHUNKS, DRAGON_ROAR_RANGE;
    private static final ModConfigSpec.EnumValue<MobsPass> RIFT_MOBS_PASS;
    // V1-F: a satellite's extra Rift Gates, and Dragon Hearts breathing clouds.
    private static final ModConfigSpec.BooleanValue EXTRA_GATES, HEART_CLOUDS, EXTRA_DUNGEONS;
    private static final ModConfigSpec.ConfigValue<List<? extends Double>> EXTRA_CHANCES;
    private static final ModConfigSpec.IntValue EXTRA_DISTANCE, EXTRA_STEP, EXTRA_RING, EXTRA_CLEARANCE, EXTRA_TRIES, EXTRA_TARGET_SEARCH, EXTRA_SHULKERS,
            EXTRA_MITES, EXTRA_TARGET_BEYOND, EXTRA_WELL_CLEARANCE, EXTRA_ARRIVAL_SPOTS, EXTRA_TARGET_CHECKS, EXTRA_TARGET_RETRY,
            EXTRA_HANG_Y, EXTRA_CRYPT_COVER, EXTRA_WELL_BEYOND, EXTRA_WELL_SEARCH, HEART_CLOUD_JOBS, DECK_JOBS, HEART_CLOUD_RADIUS, HEART_CLOUD_CELLS, HEART_CLOUD_HEIGHT, HEART_CLOUD_MAX, HEART_CLOUD_CYCLE;
    private static final ModConfigSpec.DoubleValue EXTRA_SPREAD, EXTRA_TARGET_CHANCE, EXTRA_LAND_SOLID, HEART_CLOUD_DENSITY, HEART_CLOUD_FEED, EXTRA_SHRINE_ALTAR, EXTRA_WELL_CHANCE, WAYSTONE_URN, WAYSTONE_RUIN;
    private static final ModConfigSpec.IntValue OC_CAP, OC_USES, OC_DEPTH, OC_PERMANENT_CAP;
    private static final ModConfigSpec.IntValue PW_AURA_TICKS, PW_AURA_AMP, PW_LEASH_AMP, PW_PULSE, PW_INTERVAL, PW_CAP, PW_RANGE,
            PW_CRUISE_MIN, PW_CRUISE_MAX, PW_ROAM, PW_BREED_CAP, PW_EDGE;
    private static final ModConfigSpec.DoubleValue PW_AURA_RADIUS, PW_LIFT, PW_LIFT_WIDTH, PW_CHANCE, PW_SPEED;
    private static final ModConfigSpec.IntValue PREY_RANGE, PREY_FIRST_HUNT, SC_INTERVAL, SC_CAP, SC_GROUP, SC_BREED_CAP, SC_CURL_TICKS, SC_SCARE,
            SC_FORAGE, SC_LOVE_CHANCE, SC_LOVE_COOLDOWN, MOTH_INTERVAL, MOTH_CAP, MOTH_GROUP, MOTH_FLOWER_RANGE, MOTH_PERCH_MIN, MOTH_PERCH_MAX, MOTH_STARTLE_COOLDOWN, MOTH_PUFF_DELAY, MOTH_CAVE_SETTLE, MOTH_FLOOR_SEARCH, MOTH_CAVE_HEIGHT, MOLE_INTERVAL, MOLE_CAP, MOLE_GROUP, MOLE_RANGE,
            MOLE_EMERGE;
    private static final ModConfigSpec.DoubleValue PREY_LIFE_FULL, PREY_LIFE_HALF, PREY_LIFE_CUTOFF, SC_CHANCE, SC_WILD, SC_CURL_DAMAGE, MOTH_CHANCE,
            MOTH_WILD, MOTH_POLLINATE, MOTH_STARTLE_RANGE, MOLE_CHANCE, MOLE_WILD, MOLE_DAMAGE, MOLE_OBSIDIAN;
    // First-sight (docs/20): the spyglass enchant the First give.
    private static final ModConfigSpec.IntValue FS_SCAN_TICKS, FS_GATE_RANGE, FS_SYNC_TICKS, FS_MAX_LINES, FS_LINE_LENGTH, FS_UP_LENGTH;
    private static final ModConfigSpec.DoubleValue FS_LINE_WIDTH, FS_WIDTH_PER_BLOCK, FS_GRADE, FS_FOG_TINT, FS_WASH, FS_LINE_ALPHA, FS_PULSE_SPEED;
    private static final ModConfigSpec.BooleanValue FS_FROM_TRINKET;
    private static final ModConfigSpec.DoubleValue SHELF_END_CRYSTAL_RANGE;
    private static final ModConfigSpec.DoubleValue OC_BOOST, OC_DECAYING;
    private static final ModConfigSpec.EnumValue<OverchargeMode> OC_MODE;
    private static final ModConfigSpec.BooleanValue RIFT_RECIPE;
    private static final ModConfigSpec.EnumValue<Preset> SERVER_PRESET;
    private static final ModConfigSpec.EnumValue<Choice> RIFT_RECALL_OTHERS, RELAY_COMMUNAL;
    private static final ModConfigSpec.EnumValue<HeartRemoval> HEART_REMOVAL;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> RIFT_TUNING;
    private static final List<String> DEFAULT_TUNING = List.of("minecraft:ancient_debris=minecraft:the_nether",
            "minecraft:diamond=minecraft:overworld", "minecraft:ender_eye=minecraft:the_end", "minecraft:echo_shard=endoverhaul:dead_lattice");
    private static final ModConfigSpec.IntValue KEEPER_PULL_COOLDOWN, KEEPER_SWEEP_COOLDOWN, KEEPER_SWEEP_WINDUP, KEEPER_VULNERABLE_TICKS, KEEPER_LEASH, KEEPER_BAR_RANGE, KEEPER_BAR_VERTICAL, RIFT_PEARL_COOLDOWN, RIFT_MOB_COOLDOWN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Server presets (docs/14): one switch for the settings that differ between a private and a public server.").push("presets");
        SERVER_PRESET = b.comment("PRIVATE (default): a Tether can be recalled while another player holds it, anyone may lift a",
                "Dragon Heart off its pedestal, and Relays in a living domain share a communal pool. PUBLIC: none of those.",
                "Each of those settings can still be set by hand (rift.recallFromOtherPlayers, dragon.heartRemoval, relay.communal).")
                .defineEnum("serverPreset", Preset.PRIVATE);
        b.pop();
        b.comment("Cluster lattice. Overworld blocks; the End sees every distance multiplied by endScale.",
                "Changing these under an existing world moves every cluster.").push("lattice");
        LatticeSettings d = LatticeSettings.DEFAULT;
        CLUSTER_SPACING = b.comment("Distance between neighbouring clusters (Overworld). 4000 by default; 6000 is the alternative for a sparser world.")
                .defineInRange("clusterSpacing", d.clusterSpacing(), 2000, 100_000);
        JITTER = b.comment("How far a cluster may move off its grid point, as a fraction of the spacing.")
                .defineInRange("jitter", d.jitter(), 0.0, 0.4);
        SPAWN_MIN = b.comment("The spawn cluster's center is at least this far from (0, 0).")
                .defineInRange("spawnMinDistance", d.spawnMinDistance(), 0, 10_000);
        SPAWN_MAX = b.comment("...and at most this far.").defineInRange("spawnMaxDistance", d.spawnMaxDistance(), 0, 20_000);
        SAT_MIN = b.comment("Fewest satellites per cluster.").defineInRange("minSatellites", d.minSatellites(), 0, 16);
        SAT_MAX = b.comment("Most satellites per cluster.").defineInRange("maxSatellites", d.maxSatellites(), 0, 16);
        SAT_DIST_MIN = b.comment("Closest a satellite sits to its stronghold.").defineInRange("satelliteMinDistance", d.satelliteMinDistance(), 0, 10_000);
        SAT_DIST_MAX = b.comment("Farthest a satellite sits from its stronghold.").defineInRange("satelliteMaxDistance", d.satelliteMaxDistance(), 0, 10_000);
        DOMAIN_MARGIN = b.comment("Domain radius is the farthest satellite plus this.").defineInRange("domainMargin", d.domainMargin(), 0, 10_000);
        END_SCALE = b.comment("End blocks per Overworld block. The design is built on 8.").defineInRange("endScale", d.endScale(), 1, 64);
        SAT_PEAK = b.comment("The satellite count clusters are weighted toward.").defineInRange("satellitePeak", d.satellitePeak(), 0, 16);
        SAT_PEAK_WIDTH = b.comment("Counts within this many of satellitePeak weigh fully (1: 3..5 around a peak of 4).")
                .defineInRange("satellitePeakWidth", d.satellitePeakWidth(), 0, 16);
        SAT_FALLOFF = b.comment("Each satellite count further out than the peak band weighs this times the one inside it.")
                .defineInRange("satelliteFalloff", d.satelliteFalloff(), 0.0, 1.0);
        WILD_CHANCE = b.comment("Share of clusters that hold wild dragon nests besides the Eyrie (each wild dragon has a smaller domain of its own).")
                .defineInRange("wildChance", d.wildChance(), 0.0, 1.0);
        WILD_MAX = b.comment("Most wild nests in one cluster (a cluster with any has 1..wildMax).").defineInRange("wildMax", d.wildMax(), 0, 4);
        WILD_RADIUS = b.comment("A wild dragon's domain radius (Overworld blocks; the End sees it times endScale).")
                .defineInRange("wildRadius", d.wildRadius(), 0, 1000);
        b.pop();

        b.comment("The life value (0..1) living dragons give the End round them: haze, breath, ambience, growth and spawns follow it.").push("life");
        LIFE_FULL = b.comment("Life is full out to this fraction of a domain's radius.").defineInRange("full", 0.70, 0.0, 2.0);
        LIFE_HALF_STEP = b.comment("Past that it halves every this fraction of the radius.").defineInRange("halfStep", 0.05, 0.001, 1.0);
        LIFE_CUTOFF = b.comment("And is nothing past this fraction of the radius.").defineInRange("cutoff", 1.05, 0.0, 3.0);
        LIFE_FADE_DAYS = b.comment("In-game days a slain dragon's life takes to fade out of its domain (0: at once).")
                .defineInRange("fadeDays", 3.0, 0.0, 100.0);
        LIFE_HAZE_MIN = b.comment("Below this life the Grove's haze is gone (client); it thickens with life above it.").defineInRange("hazeMin", 0.05, 0.0, 1.0);
        LIFE_ADDITIONS_MIN = b.comment("Below this life a domain's ambient additions (far wingbeats, chain creaks) stay quiet (client).")
                .defineInRange("additionsMin", 0.25, 0.0, 1.0);
        LIFE_LOOP_FLOOR = b.comment("The domain's ambient loop plays at this share of its volume where life is 0, full where life is 1 (client).")
                .defineInRange("loopFloor", 0.35, 0.0, 1.0);
        LIFE_SPAWN_MIN = b.comment("Domain creatures (Breath Grazers, Wyrms, Ingestors) spawn only where life is at least this; their chance scales with it.")
                .defineInRange("spawnMin", 0.1, 0.0, 1.0);
        LIFE_MUSIC_MIN = b.comment("The domain's music plays where life round the player is at least this (client).")
                .defineInRange("musicMin", 0.25, 0.0, 1.0);
        LIFE_SEED_DAYS = b.comment("In-game days a Dragon Egg on a placed Dragon Heart takes to bring a slain domain's life from nothing back to full (no dragon, no fight).")
                .defineInRange("seedDays", 5.0, 0.05, 100.0);
        LIFE_SEED_INTERVAL = b.comment("Ticks between the server's checks of eggs seeding slain domains (progress is counted per tick between them).")
                .defineInRange("seedIntervalTicks", 20, 1, 1200);
        b.pop();

        b.comment("Wild dragons: smaller dragons on their own nests out past a cluster's domain, each with a domain of its own.").push("wildDragons");
        WILD_HEALTH = b.comment("A wild dragon's health (the portal dragon has 200).").defineInRange("health", 120.0, 1.0, 1024.0);
        WILD_SCALE = b.comment("How big a wild dragon is drawn, as a share of the portal dragon (client).").defineInRange("renderScale", 0.6, 0.1, 1.0);
        WILD_SCALES_MIN = b.comment("Fewest Dragon Scales a wild dragon drops.").defineInRange("scalesMin", 1, 0, 64);
        WILD_SCALES_MAX = b.comment("Most Dragon Scales a wild dragon drops.").defineInRange("scalesMax", 3, 0, 64);
        WILD_MEMBRANES = b.comment("Wing Membranes a wild dragon drops.").defineInRange("membranes", 1, 0, 16);
        WILD_XP = b.comment("XP a wild dragon drops on its nest (less than an Eyrie dragon's repeat kill, kill.repeatKillXp; grows with dragonCombat.xpPerFighter).").defineInRange("xp", 400, 0, 100_000);
        WILD_NEST_RADIUS = b.comment("From the middle of a Ragwing's nest to the middle of its rim, End blocks.").defineInRange("nestRadius", 8, 6, 16);
        WILD_NEST_BONES = b.comment("Share of the rim's chorus boughs that are bones instead.").defineInRange("nestBones", 0.18, 0.0, 1.0);
        WILD_NEST_SPOILS = b.comment("Things a Ragwing carried home to its nest: Hoard Crystals, pillars from the cities, an urn.").defineInRange("nestSpoils", 5, 0, 5);
        WILD_NEST_BURN = b.comment("How far the burnt ground round a Ragwing's nest reaches, as a share of an Eyrie's (eyrie.burn*; world gen). It is longest before the nest's low side, where the dragon comes in.").defineInRange("nestBurn", 0.5, 0.0, 1.0);
        WILD_NEST_LANDINGS = b.comment("Sets of three claw furrows a Ragwing tore before its nest's low side as it came down (world gen).").defineInRange("nestLandings", 2, 0, 5);
        WILD_ISLAND_RADIUS = b.comment("Radius of the island a wild nest stands on, End blocks.").defineInRange("islandRadius", 56, 16, 300);
        WILD_ARENA = b.comment("A wild dragon rises over its nest when a player comes within this many blocks of it.")
                .defineInRange("wakeDistance", 256, 32, 2048);
        WILD_RETURNS = b.comment("A slain wild domain recovers: returnDays after the kill, with no player within wakeDistance of the nest,",
                "a new wild dragon takes the nest and the domain lives again. Off: a slain wild domain stays dead.").define("returns", true);
        WILD_RETURN_DAYS = b.comment("In-game days after a wild dragon's kill before a new one may return to its nest.")
                .defineInRange("returnDays", 7.0, 0.0, 3650.0);
        WILD_RETURN_CHECK = b.comment("Ticks between the server's checks for slain wild domains a dragon may return to.")
                .defineInRange("returnCheckTicks", 200, 1, 72000);
        b.pop();

        b.comment("Dimension hierarchy. Each step up multiplies coordinates by endScale.").push("scale");
        DIMENSION_LEVELS = b.comment("dimension=level. Add modded dimensions at any level, fractions allowed.")
                .defineListAllowEmpty("dimensionLevels",
                        List.of(DimensionScale.NETHER + "=-1", DimensionScale.OVERWORLD + "=0", DimensionScale.END + "=1"),
                        () -> "modid:dimension=0", o -> o instanceof String s && s.contains("="));
        b.pop();

        b.comment("End terrain.").push("terrain");
        EYRIE_RADIUS = b.comment("Radius of the Eyrie (dragon island) in End blocks.").defineInRange("eyrieRadius", 180, 32, 1000);
        SATELLITE_ISLAND_RADIUS = b.comment("Radius of a satellite island in End blocks.").defineInRange("satelliteIslandRadius", 96, 16, 500);
        DOMAIN_DEBRIS_THRESHOLD = b.comment("Chance that a 16x16 cell inside a domain seeds a small debris island.")
                .defineInRange("domainDebrisChance", 0.008, 0.0, 1.0);
        WASTES_DEBRIS_THRESHOLD = b.comment("Chance that a 16x16 cell in the Wastes between domains seeds a debris island.")
                .defineInRange("wastesDebrisChance", 0.0015, 0.0, 1.0);
        SMALL_DEBRIS_SHARE = b.comment("Share of debris islands that are small (radius 16-38); the rest keep vanilla's outer-island size (38-89).")
                .defineInRange("smallDebrisShare", 0.6, 0.0, 1.0);
        STEPPING_STONE_SPACING = b.comment("Blocks between the small stepping-stone islands from an Eyrie out to each satellite (0 = none).")
                .defineInRange("steppingStoneSpacing", 64, 0, 512);
        b.comment("The First's causeways: chains of small stepping-stone islands joining each standing First well to its nearest neighbours",
                "across the Wastes (new chunks only).").push("causeways");
        CAUSEWAYS_ENABLED = b.comment("Raise the causeways at all.").define("enabled", true);
        CAUSEWAY_LINKS = b.comment("Nearest standing neighbour wells each well links to (a link exists if either end picks the other).")
                .defineInRange("links", 2, 0, 6);
        CAUSEWAY_MAX_LENGTH = b.comment("Longest link, Heart to Heart, End blocks.").defineInRange("maxLength", 400.0, 0.0, 1024.0);
        CAUSEWAY_SPACING = b.comment("Blocks between stones along a link.").defineInRange("spacing", 24.0, 4.0, 256.0);
        CAUSEWAY_COURT_GAP = b.comment("Blocks a stone's ragged edge keeps from either well's Heart (the court and islet stay clear).")
                .defineInRange("courtGap", 18.0, 0.0, 128.0);
        CAUSEWAY_STRAY = b.comment("Most a stone is pushed off its chain sideways, as a share of the spacing.").defineInRange("stray", 0.2, 0.0, 4.0);
        CAUSEWAY_BOW = b.comment("Most a chain bows to one side at its middle, as a share of the link's length.").defineInRange("bow", 0.1, 0.0, 0.5);
        CAUSEWAY_RADIUS_MIN = b.comment("Least stone radius, blocks.").defineInRange("radiusMin", 6.0, 1.0, 64.0);
        CAUSEWAY_RADIUS_MAX = b.comment("Greatest stone radius, blocks.").defineInRange("radiusMax", 12.0, 1.0, 64.0);
        CAUSEWAY_GAP_CHANCE = b.comment("Chance a stone is left out, a break to pearl or bridge.").defineInRange("gapChance", 0.08, 0.0, 1.0);
        CAUSEWAY_STRETCH = b.comment("Greatest ratio of a stone's long axis to its short one (1: round stones).").defineInRange("stretch", 1.8, 1.0, 4.0);
        CAUSEWAY_PEBBLE_CHANCE = b.comment("Chance a stone has a small pebble island beside it.").defineInRange("pebbleChance", 0.35, 0.0, 1.0);
        CAUSEWAY_PEAK_MIN = b.comment("Least peak of a stone's island value (80: a full flat-topped plateau; lower: a thinner, domed stone).")
                .defineInRange("peakMin", 45.0, 1.0, 80.0);
        CAUSEWAY_CITY_CLEAR = b.comment("Chunks a stone keeps from an End City placement chunk (so no city ever starts on a stone).").defineInRange("cityClear", 3, 0, 32);
        b.pop();
        VOID_SURFACE = b.comment("Shade the void-tear sea near-black from above, so from the islands it reads as the vanilla void (client side).",
                "Off: the bare tears. Never drawn from inside the tears.").define("voidSurface", true);
        VOID_SURFACE_TINT = b.comment("Opacity of the near-black shade laid over the void tears (0: none, 1: hides the tears).").defineInRange("voidSurfaceShade", 0.94, 0.0, 1.0);
        VOID_STARS = b.comment("Faint stars lying on each chunk of the void-tear sea (0: none, the plain void).").defineInRange("voidSurfaceStars", 0, 0, 128);
        VOID_STAR_RANGE = b.comment("Stars are drawn over the sea out to this many chunks.").defineInRange("voidStarRange", 8, 1, 32);
        VOID_SURFACE_REACH = b.comment("Blocks out from the camera that the void-tear shade reaches, past the loaded chunks, so it meets the horizon with no edge (capped by the view's far plane).").defineInRange("voidSurfaceReach", 1024, 64, 8192);
        VOID_STAR_SIZE = b.comment("Largest star's size, blocks.").defineInRange("voidStarSize", 0.32, 0.02, 4.0);
        VOID_STAR_BRIGHT = b.comment("Brightness of the brightest stars (0..1).").defineInRange("voidStarBrightness", 0.8, 0.0, 1.0);
        VOID_STAR_TWINKLE = b.comment("How much a star dims as it twinkles (0: steady).").defineInRange("voidStarTwinkle", 0.45, 0.0, 1.0);
        VOID_STAR_TWINKLE_SPEED = b.comment("How fast the stars twinkle, radians a tick (slow: they never seem to move).").defineInRange("voidStarTwinkleSpeed", 0.02, 0.0, 1.0);
        VOID_SURFACE_FOG_DIM = b.comment("Brightness of the fog colour the void-tear surface fades into with distance (1: the fog's own colour, the same as the sky at the horizon; less leaves a dark ring between sea and sky).").defineInRange("voidSurfaceFogDim", 1.0, 0.0, 1.0);
        b.comment("Rough terrain (dragons stabilise space: the further from a domain, the less the islands hold together).",
                "Domains stay smooth; each zone's roughness multiplies the chances below.").push("rough");
        ROUGH_TERRAIN = b.comment("Shear, step, spire and pock the islands outside the domains.").define("enabled", true);
        ROUGH_MARGIN = b.comment("Roughness in the First Margin (0 = smooth, 1 = as rough as the deep Wastes).").defineInRange("marginRoughness", 0.25, 0.0, 1.0);
        ROUGH_WASTES = b.comment("Roughness in the End Wastes and the Crystal Shelf.").defineInRange("wastesRoughness", 0.6, 0.0, 1.0);
        ROUGH_DEEP = b.comment("Roughness in the deep Wastes (Void Kelp Forest). Only here do craters appear.").defineInRange("deepRoughness", 1.0, 0.0, 1.0);
        ROUGH_SHEAR_CELL = b.comment("Grid cell, in End blocks, that may hold one shear.").defineInRange("shearCell", 96, 32, 512);
        ROUGH_SHEAR_CHANCE = b.comment("Chance per cell of a shear at full roughness.").defineInRange("shearChance", 0.45, 0.0, 1.0);
        ROUGH_SHEAR_RADIUS = b.comment("Reach of a shear from its centre, End blocks (at most the cell size).").defineInRange("shearRadius", 72, 8, 512);
        ROUGH_SHEAR_MIN = b.comment("Least rise of the slipped side, blocks.").defineInRange("shearMinRise", 2, 1, 16);
        ROUGH_SHEAR_MAX = b.comment("Greatest rise of the slipped side, blocks.").defineInRange("shearMaxRise", 6, 1, 16);
        ROUGH_FADE = b.comment("Blocks over which shears and steps die away toward a structure, a domain, a lifted island or a hanging range.").defineInRange("fade", 24, 1, 32);
        ROUGH_STRUCTURE_CLEAR = b.comment("Blocks round a structure whose ground is neither sheared nor stepped.").defineInRange("structureClear", 8, 0, 32);
        ROUGH_TERRACE_STEP = b.comment("Height of a step where slopes come out stepped.").defineInRange("terraceStep", 3, 2, 8);
        ROUGH_TERRACE_SHARE = b.comment("Share of the land with stepped slopes at full roughness.").defineInRange("terraceShare", 0.5, 0.0, 1.0);
        ROUGH_TERRACE_EDGE = b.comment("How softly stepped land begins: how far its noise runs past the edge before the steps are whole (0.01: a wall, more: a longer slope).").defineInRange("terraceEdge", 0.08, 0.01, 1.0);
        ROUGH_SHEAR_WAVER = b.comment("How far a shear's cut strays from a straight line, blocks (0: ruler-straight).").defineInRange("shearWaver", 2.6, 0.0, 16.0);
        ROUGH_SPIRE_CHANCE = b.comment("Chance per chunk of a wind-worn stack (and at times a hanging spire under it) at full roughness; more in a stack field, less outside (openLand.stacks).").defineInRange("spireChance", 0.25, 0.0, 1.0);
        ROUGH_SPIRE_MIN = b.comment("Shortest stack or spire, blocks.").defineInRange("spireMinHeight", 7, 2, 64);
        ROUGH_SPIRE_MAX = b.comment("Tallest stack or spire, blocks.").defineInRange("spireMaxHeight", 20, 2, 64);
        ROUGH_HANGING_CHANCE = b.comment("Chance a spire's island also grows a hanging spire underneath.").defineInRange("hangingSpireChance", 0.6, 0.0, 1.0);
        ROUGH_CRATER_CHANCE = b.comment("Chance per chunk of a crater with a void-tear pool, deep Wastes only, at full roughness.").defineInRange("craterChance", 0.2, 0.0, 1.0);
        ROUGH_CRATER_DEPTH = b.comment("Depth of a crater at its centre, blocks.").defineInRange("craterDepth", 4, 2, 8);
        BIG_SPIRES = b.comment("Big spires that are part of the island's shape (terrain, not decoration), in the Wastes, the Crystal Shelf and the deep Wastes.",
                "Never near a spot where a city, First well or relay could start.").define("bigSpires", true);
        BIG_SPIRE_CELL = b.comment("Grid cell, in End blocks, that may raise one big spire on its thickest land.").defineInRange("bigSpireCell", 192, 128, 1024);
        BIG_SPIRE_CHANCE = b.comment("Chance per cell of a big spire at full roughness (cells without thick land have none).").defineInRange("bigSpireChance", 0.8, 0.0, 1.0);
        BIG_SPIRE_BASE_Y = b.comment("Height a big spire starts narrowing from (about the islands' surface).").defineInRange("bigSpireBaseY", 54, 32, 70);
        BIG_SPIRE_MIN_RADIUS = b.comment("Least base radius of a big spire, blocks.").defineInRange("bigSpireMinRadius", 7, 4, 20);
        BIG_SPIRE_MAX_RADIUS = b.comment("Greatest base radius of a big spire, blocks.").defineInRange("bigSpireMaxRadius", 13, 4, 20);
        BIG_SPIRE_MIN_HEIGHT = b.comment("Shortest big spire, blocks above its base height.").defineInRange("bigSpireMinHeight", 34, 12, 68);
        BIG_SPIRE_MAX_HEIGHT = b.comment("Tallest big spire, blocks above its base height.").defineInRange("bigSpireMaxHeight", 62, 12, 68);
        BIG_SPIRE_CENTRE = b.comment("Island height (0: the shore, 80: a plateau) a big spire's middle needs.").defineInRange("bigSpireCentreLand", 55.0, 1.0, 80.0);
        BIG_SPIRE_RIM = b.comment("The same all round its foot.").defineInRange("bigSpireRimLand", 22.0, 1.0, 80.0);
        BIG_SPIRE_CLEARANCE = b.comment("Blocks kept between a big spire and any spot a structure could start.").defineInRange("bigSpireClearance", 80, 32, 256);
        b.pop();
        TerrainShapeConfig.define(b); // V1-J: terrain.vertical and terrain.ribbons
        b.pop();

        b.comment("Positional travel.").push("travel");
        END_SEARCH_RADIUS = b.comment("Arriving in the End, look this far (End blocks) for island ground before building a platform.")
                .defineInRange("endLandingSearchRadius", 64, 0, 512);
        FRAME_RETURN_SEARCH = b.comment("Leaving the End by a frame, come out beside a lit Overworld frame within this many blocks of the mapped point, at any depth (0 = always the surface).")
                .defineInRange("frameReturnSearch", 24, 0, 32);
        LIGHT_PAIRS = b.comment("Going through a frame lights its pair on the other side (Eyes set, opening filled) and you arrive standing on one of that frame's blocks.")
                .define("lightPairs", true);
        KEEP_ARRIVALS = b.comment("With End's Phantasm installed, whoever enters the End stays where the portal or trip led. Off: it moves everybody to 1280 65 0.")
                .define("keepArrivals", true);
        PAIR_SEARCH = b.comment("Arriving in the End by a frame, look this far (End blocks) around the Eyrie portal or satellite point for the frame to arrive on.")
                .defineInRange("pairSearch", 12, 0, 32);
        PAIR_REACH = b.comment("An End frame within this many End blocks of an Eyrie portal or satellite point is that point's frame, paired with its stronghold or Threshold Ruin.")
                .defineInRange("pairReach", 48, 0, 512);
        FRAME_SNAP = b.comment("A frame arrival in the End within this many End blocks of an Eyrie or satellite point lands on it.")
                .defineInRange("frameSnapDistance", 1024, 0, 16_384);
        END_PLATFORM_Y = b.comment("Height of the obsidian platform built when an End arrival finds no ground.")
                .defineInRange("endPlatformY", 49, -56, 250);
        NETHER_SCAN_TOP = b.comment("Arriving in the Nether, scan down from this height for open floor.")
                .defineInRange("netherScanTop", 120, 8, 250);
        HALF_CHARGE = b.comment("Potion of Ascent: duration multiplier of the half charge (Sugar).")
                .defineInRange("halfCharge", 0.5, 0.01, 1.0);
        DOUBLE_CHARGE = b.comment("...of the double charge (Glowstone).").defineInRange("doubleCharge", 2.0, 1.0, 64.0);
        TRIPLE_CHARGE = b.comment("...of the triple charge (Amethyst Shard).").defineInRange("tripleCharge", 3.0, 1.0, 64.0);
        b.pop();

        b.comment("Threshold Keeper, the guardian of the dungeons in the End's Wastes. Times are in ticks.").push("keeper");
        KEEPER_HEALTH = b.comment("The Keeper's health points.").defineInRange("health", 400.0, 1.0, 2048.0);
        KEEPER_ATTACK = b.comment("Damage of its melee blow.").defineInRange("attackDamage", 16.0, 0.0, 256.0);
        KEEPER_ARMOR = b.comment("Its armor points.").defineInRange("armor", 8.0, 0.0, 30.0);
        KEEPER_SPEED = b.comment("Its movement speed (a zombie is 0.23).").defineInRange("movementSpeed", 0.22, 0.0, 2.0);
        KEEPER_LEASH = b.comment("How far the Keeper strays from its hall.").defineInRange("leashRadius", 10, 1, 64);
        KEEPER_PULL_MIN = b.comment("Chain pull reaches targets between pullMinRange and pullMaxRange blocks.").defineInRange("pullMinRange", 6.0, 0.0, 64.0);
        KEEPER_PULL_MAX = b.comment("Farthest reach of the chain pull.").defineInRange("pullMaxRange", 16.0, 0.0, 64.0);
        KEEPER_PULL_COOLDOWN = b.comment("Ticks between chain pulls.").defineInRange("pullCooldown", 100, 0, 6000);
        KEEPER_SWEEP_RADIUS = b.comment("Telegraphed ground sweep.").defineInRange("sweepRadius", 4.5, 0.5, 32.0);
        KEEPER_SWEEP_DAMAGE = b.comment("Damage of the ground sweep.").defineInRange("sweepDamage", 10.0, 0.0, 256.0);
        KEEPER_SWEEP_WINDUP = b.comment("Ticks the sweep is telegraphed before it lands. Its spin is drawn for 24.").defineInRange("sweepWindup", 24, 0, 600);
        KEEPER_SWEEP_COOLDOWN = b.comment("Ticks between sweeps.").defineInRange("sweepCooldown", 160, 0, 6000);
        KEEPER_VULNERABLE_TICKS = b.comment("After a sweep the Keeper takes extra damage for this long.").defineInRange("vulnerableTicks", 60, 0, 6000);
        KEEPER_VULNERABLE_MULT = b.comment("Damage multiplier while it is open after a sweep.").defineInRange("vulnerableDamageMultiplier", 2.0, 1.0, 16.0);
        KEEPER_BAR_RANGE = b.comment("Players who have attacked the Keeper see its boss bar while within this many blocks of it (and 8 above or below).")
                .defineInRange("bossBarRange", 24, 4, 128);
        KEEPER_AWAKEN_RANGE = b.comment("The Keeper stands dormant at its post until a player comes this close or hurts it.")
                .defineInRange("awakenRange", 8.0, 1.0, 64.0);
        KEEPER_AWAKEN_TICKS = b.comment("It rises for this long (invulnerable) before it fights.").defineInRange("awakenTicks", 40, 0, 400);
        KEEPER_PHASE2 = b.comment("Health fraction at which it sheds its chains: double sweep and the Chain Slam.").defineInRange("phase2Health", 0.6, 0.0, 1.0);
        KEEPER_PHASE3 = b.comment("Health fraction at which its Eye is bared: faster, the Eye's Glare, longer openings.").defineInRange("phase3Health", 0.25, 0.0, 1.0);
        KEEPER_SHIFT_TICKS = b.comment("Invulnerable pause when it changes phase.").defineInRange("phaseShiftTicks", 20, 0, 400);
        KEEPER_PROJECTILE_MULT = b.comment("Projectiles do this share of their damage except while the Keeper is exposed.")
                .defineInRange("projectileDamageMultiplier", 0.5, 0.0, 1.0);
        KEEPER_SLAM_RADIUS = b.comment("Chain Slam (phase 2): radius of the shockwave.").defineInRange("slamRadius", 5.0, 0.5, 32.0);
        KEEPER_SLAM_DAMAGE = b.comment("Damage of the Chain Slam.").defineInRange("slamDamage", 9.0, 0.0, 256.0);
        KEEPER_SLAM_WINDUP = b.comment("Ticks the slam is telegraphed before it lands.").defineInRange("slamWindup", 20, 0, 600);
        KEEPER_SLAM_COOLDOWN = b.comment("Ticks between slams.").defineInRange("slamCooldown", 140, 0, 6000);
        KEEPER_GLARE_RANGE = b.comment("How far the Eye's Glare reaches, blocks: it only lands if the target is still in sight.").defineInRange("glareRange", 20.0, 1.0, 64.0);
        KEEPER_GLARE_DAMAGE = b.comment("Damage of the Glare.").defineInRange("glareDamage", 8.0, 0.0, 256.0);
        KEEPER_GLARE_WINDUP = b.comment("Ticks the Glare charges before it fires.").defineInRange("glareWindup", 30, 0, 600);
        KEEPER_GLARE_COOLDOWN = b.comment("Ticks between Glares.").defineInRange("glareCooldown", 120, 0, 6000);
        KEEPER_P3_SPEED = b.comment("Movement speed multiplier once the Eye is bared.").defineInRange("phase3SpeedMultiplier", 1.25, 1.0, 4.0);
        KEEPER_RESET_TICKS = b.comment("With no target in its hall for this long it walks home and heals to the top of its current phase.")
                .defineInRange("resetTicks", 200, 20, 12000);
        KEEPER_BAR_VERTICAL = b.comment("...and within this many blocks above or below it.").defineInRange("bossBarVerticalRange", 8, 2, 64);
        b.comment("The Keeper's companions (2026-12-17): the Chainbound Crawlers of its dungeon's spawner and the Shellwards of its hall.").push("companions");
        CB_HEALTH = b.comment("Chainbound Crawler: health (a Seam Crawler the builders plated and yoked; not afraid of light).").defineInRange("chainboundHealth", 20.0, 1.0, 1024.0);
        CB_DAMAGE = b.comment("Chainbound Crawler: bite damage.").defineInRange("chainboundDamage", 3.0, 0.0, 256.0);
        CB_SPEED = b.comment("Chainbound Crawler: movement speed (steady, with no bursts and freezes).").defineInRange("chainboundSpeed", 0.27, 0.0, 2.0);
        CB_ARMOR = b.comment("Chainbound Crawler: armour from its plate.").defineInRange("chainboundArmor", 4.0, 0.0, 30.0);
        CB_LASH_MIN = b.comment("Chainbound Crawler: the chain lash reaches targets at least this far...").defineInRange("lashMinRange", 3.0, 0.0, 32.0);
        CB_LASH_MAX = b.comment("...and at most this far, in sight.").defineInRange("lashMaxRange", 8.0, 1.0, 32.0);
        CB_LASH_PULL = b.comment("Chainbound Crawler: how hard the lash yanks its target toward it.").defineInRange("lashPull", 0.8, 0.0, 4.0);
        CB_LASH_COOLDOWN = b.comment("Chainbound Crawler: ticks between lashes.").defineInRange("lashCooldown", 100, 1, 6000);
        CB_LASH_SLOW = b.comment("Chainbound Crawler: ticks of Slowness the lash leaves.").defineInRange("lashSlowTicks", 40, 0, 1200);
        CB_LASH_WINDUP = b.comment("Chainbound Crawler: ticks it rears and swings its chain before the lash lands (0: at once).").defineInRange("lashWindup", 8, 0, 100);
        CB_LASH_SLACK = b.comment("Chainbound Crawler: blocks past lashMaxRange a target may have stepped during the wind-up and still be hit (the chain is already swinging).").defineInRange("lashReachSlack", 1.0, 0.0, 8.0);
        CB_LASH_MISS = b.comment("Chainbound Crawler: ticks before it may try again when a wound-up lash misses (out of reach, out of sight, or the target changed).").defineInRange("lashMissCooldown", 50, 0, 6000);
        CB_ASSIST = b.comment("The Keeper's companions within this many blocks of it answer it: Chainbound Crawlers and Shellwards turn on whoever hurts it, its rising wakes its Shellwards and its death breaks them.")
                .defineInRange("companionRange", 24.0, 0.0, 128.0);
        SW_HEALTH = b.comment("Shellward: health (a Shellless Shulker housed in the Keeper's stone).").defineInRange("shellwardHealth", 24.0, 1.0, 1024.0);
        SW_SPEED = b.comment("Shellward: movement speed.").defineInRange("shellwardSpeed", 0.2, 0.0, 2.0);
        SW_REST = b.comment("Shellward: ticks with no one to fight before it walks back to its post and shuts.").defineInRange("restTicks", 200, 20, 12000);
        SW_GLARE_MIN = b.comment("Shellward: it Glares only at targets farther than this (closer, it shoves).").defineInRange("glareMinRange", 2.5, 0.0, 16.0);
        SW_ARMOR = b.comment("Shellward: armour.").defineInRange("shellwardArmor", 4.0, 0.0, 30.0);
        SW_SHUT_DAMAGE = b.comment("Shellward: share of damage it takes while its lid is shut.").defineInRange("shutDamageTaken", 0.2, 0.0, 1.0);
        SW_BASH = b.comment("Shellward: damage of its shell bash up close.").defineInRange("bashDamage", 5.0, 0.0, 256.0);
        SW_GLARE_RANGE = b.comment("Shellward: its small Glare reaches this far, and only lands if the target is still in sight.").defineInRange("glareRange", 16.0, 1.0, 64.0);
        SW_GLARE_DAMAGE = b.comment("Shellward: damage of its Glare.").defineInRange("glareDamage", 4.0, 0.0, 256.0);
        SW_GLARE_WINDUP = b.comment("Shellward: ticks its Glare charges (lid open) before it fires.").defineInRange("glareWindup", 30, 1, 600);
        SW_GLARE_COOLDOWN = b.comment("Shellward: ticks between Glares.").defineInRange("glareCooldown", 80, 0, 6000);
        SW_OPEN_AFTER = b.comment("Shellward: ticks its lid stays open after a Glare (it takes full damage while open).").defineInRange("openAfterGlare", 30, 0, 600);
        SW_WAKE = b.comment("Shellward: it stands shut at its post until a player comes this close, hurts it, or the Keeper wakes.").defineInRange("wakeRange", 6.0, 1.0, 64.0);
        SW_LEASH = b.comment("Shellward: blocks it strays from its post.").defineInRange("leash", 8, 1, 64);
        SW_COUNT = b.comment("Shellwards guarding each Keeper's hall (0 to 3: of its four posts, the one by the fallen corner is buried).").defineInRange("perHall", 2, 0, 3);
        SW_RELEASE = b.comment("Chance the Shellless Shulker inside crawls out when a Shellward breaks (the Keeper's death breaks every Shellward of its hall).")
                .defineInRange("releaseChance", 0.5, 0.0, 1.0);
        b.pop();
        b.comment("The Keeper's dungeon: cut into an End island far out in the Wastes. Distances are End blocks.").push("dungeon");
        KEEPER_DUNGEON_SPACING = b.comment("At most one dungeon per square region this wide (they need a thick island near the region's pick, so many regions have none).")
                .defineInRange("spacing", 1536, 256, 100000);
        KEEPER_DUNGEON_WELL_CLEARANCE = b.comment("A dungeon's footprint keeps at least this far from a First well's Heart.").defineInRange("wellClearance", 24, 0, 1024);
        KEEPER_DUNGEON_DOMAIN_DISTANCE = b.comment("No dungeon closer than this to the edge of any dragon's domain.").defineInRange("domainDistance", 384, 0, 100000);
        KEEPER_DUNGEON_COVER = b.comment("Blocks of island stone left over the Keeper's hall at least.").defineInRange("cover", 4, 1, 64);
        KEEPER_DUNGEON_SPAWNER = b.comment("Whether a dungeon has a Bound Cocoon (or a mob spawner, see spawnerMob) in an alcove off its corridor.").define("spawner", true);
        KEEPER_DUNGEON_SPAWNER_MOB = b.comment("An entity id puts a spawner of that mob there; empty hangs a Bound Cocoon, which hatches Chainbound Crawlers.").define("spawnerMob", "");
        b.pop();
        b.pop();
        b.comment("The Threshold Stronghold: the Overworld satellite entrance, and the pillagers camped at it.").push("stronghold");
        STRONGHOLD_PILLAGERS = b.comment("Pillagers spawned with each stronghold's camp (persistent).").defineInRange("pillagers", 4, 0, 8);
        STRONGHOLD_CAPTAIN = b.comment("Whether one of them is a captain carrying the Illager banner.").define("captain", true);
        STRONGHOLD_CAMP_RADIUS = b.comment("How far the camp's pillagers stray from the camp.").defineInRange("campRadius", 20, 4, 128);
        STRONGHOLD_CAMP_SEARCH = b.comment("How far the camp may move from the stair's mouth to find dry ground (the nearest shore), when water lies",
                "where it would stand. It never moves more than 7 chunks from the satellite point's chunk.").defineInRange("campSearch", 96, 0, 112);
        STRONGHOLD_CAMP_STEP = b.comment("Grid step of that search, blocks.").defineInRange("campSearchStep", 8, 2, 32);
        STRONGHOLD_SILVERFISH = b.comment("Whether the portal room has a silverfish spawner, as old strongholds do.").define("silverfishSpawner", true);
        STRONGHOLD_INSIDE_PILLAGERS = b.comment("Pillagers spawned inside each stronghold's rooms (persistent), besides the camp's.").defineInRange("insidePillagers", 4, 0, 8);
        STRONGHOLD_INSIDE_RADIUS = b.comment("How far the pillagers inside stray from the stronghold's middle.").defineInRange("insideRadius", 32, 4, 128);
        STRONGHOLD_DEEP_CHANCE = b.comment("Chance a stronghold is the deep kind the pillagers never found: sealed far underground, unlit and decayed,",
                "with no camp and no pillagers.").defineInRange("deepChance", 0.25, 0.0, 1.0);
        STRONGHOLD_DEEP_DEPTH = b.comment("How far below the surface a deep stronghold's floor lies (blocks; never below the world's floor + 8).")
                .defineInRange("deepDepth", 56, 24, 256);
        STRONGHOLD_ENDREM_EMPTY = b.comment("With End Remastered installed: how many of the 2x2 frame's sockets are left empty for the player. The rest",
                "hold random eyes of that mod, each a different one (world gen).").defineInRange("endRemasteredEmpty", 1, 1, 4);
        b.pop();

        b.comment("Rift Gates (player portal pairs) and the XP Altar.").push("rift");
        RIFT_MOVE_LIMIT = b.comment("Moves (placements after the first) a half survives; mining it after that many breaks it.")
                .defineInRange("moveLimit", 6, 1, 64);
        RIFT_RECALL_OTHERS = b.comment("Allow recalling an Anchor while another player holds the Tether: PRESET (yes on private servers), YES or NO.")
                .defineEnum("recallFromOtherPlayers", Choice.PRESET);
        RIFT_RECIPE = b.comment("Enable the crafting recipe (Nether Star, two Lodestones, two Shulker Shells, four Crying Obsidian).")
                .define("recipeEnabled", true);
        RIFT_LEASH_RADIUS = b.comment("Leashed mobs this close to a player travel with them, one ender pearl each.")
                .defineInRange("leashRadius", 10, 0, 64);
        RIFT_TUNING = b.comment("Tuning Fork materials: item=dimension. A pair works in the End and in the dimension it is tuned to.")
                .defineListAllowEmpty("tuningMaterials", DEFAULT_TUNING, () -> "minecraft:item=minecraft:dimension", o -> o instanceof String s && s.contains("="));
        RIFT_PEARL_COOLDOWN = b.comment("Ticks before a pearl can be used on a gate again, like a thrown pearl's cooldown.")
                .defineInRange("pearlUseCooldown", 20, 0, 200);
        RIFT_MOB_COOLDOWN = b.comment("Ticks before a mob that walked through a gate can pass again.").defineInRange("mobCooldown", 100, 1, 6000);
        RIFT_MOBS_PASS = b.comment("Which mobs walk through a lit gate on their own: ALL, PASSIVE (not monsters) or NONE. Leashed mobs follow their player either way.")
                .defineEnum("mobsPass", MobsPass.PASSIVE);
        ALTAR_SCULK_COST = b.comment("Sculk blocks the XP Altar absorbs per repair.").defineInRange("altarSculkCost", 8, 0, 256);
        ALTAR_RADIUS = b.comment("How far around the XP Altar it draws sculk from.").defineInRange("altarRadius", 6, 1, 16);
        ALTAR_SEEPED = b.comment("Seeped Sculk one bottle of First Liquid grows when poured within an XP Altar's reach.").defineInRange("altarSeepedPerBottle", 8, 1, 64);
        ALTAR_MEND = b.comment("Durability the XP Altar mends on a worn tool, weapon or armour piece used on it for each sculk block it absorbs (0: it mends only Rift Gates).").defineInRange("altarDurabilityPerSculk", 32, 0, 100000);
        b.pop();

        b.comment("A satellite's extra Rift Gates (V1-F): lit gates on waystones round its arrival room, each hopping straight to a small",
                "shrine or crypt further out from the Eyrie, or now and then to the Keeper's dungeon or out to a First well. Distances are End blocks.").push("riftExtras");
        EXTRA_GATES = b.comment("Whether satellites send out extra gates at all (world gen).").define("enabled", true);
        EXTRA_CHANCES = b.comment("Chance of a satellite's 1st, 2nd, 3rd and 4th extra gate; each needs the one before it (world gen).")
                .defineListAllowEmpty("chances", List.of(1.0, 0.55, 0.3, 0.15), () -> 0.5, o -> o instanceof Number n && n.doubleValue() >= 0 && n.doubleValue() <= 1);
        EXTRA_DISTANCE = b.comment("End blocks from the satellite to its first extra gate's far end (world gen).").defineInRange("distance", 1000, 64, 8192);
        EXTRA_STEP = b.comment("End blocks further out for each extra gate after the first (world gen).").defineInRange("step", 160, 16, 8192);
        EXTRA_DUNGEONS = b.comment("Whether the extra gates that would reach a small shrine or crypt reach a repeatable dungeon island instead (change plan,",
                "Dec 21: an arena with a Trial Core and a Trial Vault; see the dungeons section; world gen).").define("dungeons", true);
        EXTRA_SPREAD = b.comment("How far (radians, either way) a far end may stray from straight out from the Eyrie (world gen).").defineInRange("spread", 0.8, 0.0, 3.14);
        EXTRA_TARGET_CHANCE = b.comment("Chance that a satellite's farthest extra gate (a lone one too) leads to the nearest #endoverhaul:rift_gate_targets",
                "structure (the Keeper's dungeon) instead of a shrine or crypt of its own; its waystone is the Keeper's, banded and lit blue.")
                .defineInRange("targetChance", 0.35, 0.0, 1.0);
        EXTRA_TARGET_SEARCH = b.comment("How far from its planned far end such a gate looks for its target structure, End blocks (worked out once per gate",
                "from the seed and the structure's placement, then saved).").defineInRange("targetSearch", 8192, 256, 65536);
        EXTRA_TARGET_CHECKS = b.comment("Most candidate target sites (nearest first) whose structure starts are generated to confirm one, per lookup.")
                .defineInRange("targetChecks", 8, 1, 256);
        EXTRA_TARGET_RETRY = b.comment("Ticks before a target gate that found no target looks again (the miss is saved meanwhile).")
                .defineInRange("targetRetryTicks", 24000, 20, 10000000);
        EXTRA_ARRIVAL_SPOTS = b.comment("Spots beside a Keeper's dungeon arrival (west and east of it, stepping south) a target gate's far half may stand on.")
                .defineInRange("arrivalSpots", 6, 1, 16);
        EXTRA_TARGET_BEYOND = b.comment("Overworld blocks past its domain's edge where such a gate starts looking (the Keeper's dungeons lie past every domain).").defineInRange("targetBeyond", 96, 0, 2048);
        EXTRA_WELL_CHANCE = b.comment("Chance that a satellite whose farthest extra gate is not a Keeper's makes it a Well gate instead: its waystone has a sculk",
                "ring, a fragment cairn and an End Rod pointing out, and its far end is set on the rim of a First well out past the domain's edge",
                "the first time it is used (world gen).").defineInRange("wellChance", 0.5, 0.0, 1.0);
        EXTRA_WELL_BEYOND = b.comment("Overworld blocks past its domain's edge where a Well gate's planned far end lies; its well is the standing one nearest there.")
                .defineInRange("wellBeyond", 40, 0, 2048);
        EXTRA_WELL_SEARCH = b.comment("How far (End blocks) from its planned far end a Well gate looks for a standing First well (seeded sites only; a miss",
                "is saved and looked for again after targetRetryTicks).").defineInRange("wellSearch", 3000, 64, 65536);
        EXTRA_RING = b.comment("End blocks from a satellite's centre to its waystones (outside its arrival room; world gen).").defineInRange("waystoneRing", 15, 12, 40);
        EXTRA_CLEARANCE = b.comment("A far end keeps at least this far from any satellite's point (and three times this from an Eyrie; world gen).").defineInRange("clearance", 96, 0, 2048);
        EXTRA_LAND_SOLID = b.comment("Island height (vanilla density units, 80 a full plateau) a far end's site and a satellite's own point need to count",
                "as ground; a satellite without it gets no extra gates, since its arrival room may not generate (world gen).").defineInRange("landSolid", 12.0, 0.0, 80.0);
        EXTRA_WELL_CLEARANCE = b.comment("A far end keeps at least this far from any First well's Heart (world gen).").defineInRange("wellClearance", 64, 0, 2048);
        EXTRA_HANG_Y = b.comment("Height a far end's shrine hangs at where there is no ground under it (world gen).").defineInRange("hangY", 62, 0, 250);
        EXTRA_CRYPT_COVER = b.comment("Rock a far end's crypt needs over its chamber's ceiling, else it is a shrine (world gen).").defineInRange("cryptCover", 3, 0, 32);
        EXTRA_TRIES = b.comment("Sites tried for each far end for island ground; with none it hangs its shrine over the void (world gen).").defineInRange("tries", 24, 1, 64);
        EXTRA_SHULKERS = b.comment("Shulkers lurking in each extra gate's crypt (world gen).").defineInRange("cryptShulkers", 2, 0, 8);
        EXTRA_MITES = b.comment("Endermites lurking in each extra gate's crypt (world gen).").defineInRange("cryptEndermites", 3, 0, 8);
        EXTRA_SHRINE_ALTAR = b.comment("Chance an extra gate's far shrine keeps a spent Void Altar on its plinth beside its builders' urn (world gen).")
                .defineInRange("shrineAltarChance", 0.3, 0.0, 1.0);
        WAYSTONE_URN = b.comment("Chance a waystone by an arrival room keeps an urn with a few Ender Pearls (world gen).").defineInRange("waystoneUrnChance", 0.35, 0.0, 1.0);
        WAYSTONE_RUIN = b.comment("Share of waystones that have partly come down: a fallen lintel, a snapped pier, a broken rib (world gen).")
                .defineInRange("waystoneRuinShare", 0.45, 0.0, 1.0);
        b.pop();

        b.comment("The arrival court (docs/03): beside each satellite's arrival room, the First's old landing, built from the cut Lattice Gates'",
                "stones: a paved court on a ledge of its own, a ceremonial arch, henge or fallen arch over its avenue, the old frame laid flat in the",
                "paving, and a cairn with a builders' urn. Nothing in it takes anyone anywhere. Distances are End blocks (world gen).").push("arrivalCourt");
        COURT_ON = b.comment("Whether satellites' arrival rooms have their court.").define("enabled", true);
        COURT_DISTANCE = b.comment("From the arrival room's centre to the court's centre, beyond the waystones (riftExtras.waystoneRing).").defineInRange("distance", 30, 22, 64);
        COURT_STEP = b.comment("Most blocks the court's ground may lie above or below the room's floor; with no side that close, no court.").defineInRange("maxStep", 6, 0, 24);
        COURT_WELL_SEARCH = b.comment("How far (End blocks) the court's Wayfinder stone looks for a First well to turn its rod toward; with none that",
                "close it points toward its cluster's Eyrie instead (never straight up).").defineInRange("wellSearch", 12288, 256, 100000);
        b.pop();

        b.comment("Each cluster's dragon and its fight.").push("dragon");
        HEART_REMOVAL = b.comment("Who may lift a Dragon Heart off its perch pedestal: PRESET (anyone on private servers, the killer on public), ANYONE or KILLER_ONLY.")
                .defineEnum("heartRemoval", HeartRemoval.PRESET);
        DRAGON_ROAR_RANGE = b.comment("Blocks a cluster dragon's death roar carries (vanilla's dragon is heard everywhere).").defineInRange("deathRoarRange", 512, 16, 4096);
        PERCH_OFFSET = b.comment("The perch sits this many End blocks south of the Eyrie center, clear of the arrival room.")
                .defineInRange("perchOffset", 56, 32, 80);
        PERCH_RISE = b.comment("The perch stands on a hill of end stone this many blocks above the ground around it (0: on the ground).")
                .defineInRange("perchRise", 16, 0, 22);
        PILLAR_COUNT = b.comment("Obsidian pillars with End Crystals around the perch.").defineInRange("pillarCount", 10, 0, 20);
        PILLAR_RING = b.comment("Nearest a crystal pillar stands to the perch (pushed out from 30 in T13, so the pillars stand off the nest's hill).").defineInRange("pillarRingRadius", 38, 16, 64);
        PILLAR_RING_MAX = b.comment("Farthest a crystal pillar stands from the perch: each pillar is scattered between pillarRingRadius and this (nearer likelier), walked inward off void and other structures. Rowen: up to 5x the old ring.")
                .defineInRange("pillarRingMax", 190, 16, 320);
        ARENA_RADIUS = b.comment("A player this close to a perch keeps the arena loaded and wakes its dragon.")
                .defineInRange("arenaRadius", 256, 64, 1024);
        DRAGON_LINK_DELAY = b.comment("Ticks between each Eyrie link snapping its chains after a kill.").defineInRange("linkDelay", 10, 0, 200);
        ARRIVAL_HEIGHT = b.comment("A new dragon appears in the open sky this many blocks above its perch, circling, and stays there until a player",
                "has it in sight; then it comes down and settles in its nest.").defineInRange("arrivalHeight", 80, 20, 200);
        ARRIVAL_RADIUS = b.comment("The radius of that circle, blocks.").defineInRange("arrivalRadius", 56.0, 24.0, 64.0);
        ARRIVAL_WATCH = b.comment("A player this close (blocks across, and never beyond the server's view distance) with nothing in the way counts as seeing it.")
                .defineInRange("arrivalWatchRange", 144, 16, 512);
        ARRIVAL_CLOUD = b.comment("It circles at least this far under the breath cloud layer, so it is seen from below.").defineInRange("arrivalUnderCloud", 14, 0, 128);
        ARRIVAL_SPEED = b.comment("Its speed on that circle, and gliding in to land, blocks a tick.").defineInRange("arrivalSpeed", 0.8, 0.1, 3.0);
        SETTLE_SPEED = b.comment("How fast it sinks the last way down onto its perch, blocks a tick.").defineInRange("settleSpeed", 0.3, 0.05, 2.0);
        LIFT_OFF = b.comment("Getting up off its perch it rises this many blocks straight up, out of its nest, before it flies off.").defineInRange("liftOffHeight", 12, 0, 64);
        DEATH_FLIGHT = b.comment("A dragon killed in the air flies home to die over its nest. One that has not got there in this many ticks dies where it is.")
                .defineInRange("deathFlightTicks", 300, 1, 6000);
        GLIDE_CLEARANCE = b.comment("It keeps at least this many blocks over every hill and tower on its circle and its way in.").defineInRange("glideClearance", 6, 1, 64);
        OVERHANG_REACH = b.comment("Landing from under an overhang, it slides up to this many blocks aside to find open sky before it climbs.").defineInRange("overhangReach", 32, 0, 64);
        DRAGON_REST_AFTER = b.comment("Ticks with no player near before the dragon lands on its perch and curls up to rest.").defineInRange("restAfter", 900, 20, 72000);
        DRAGON_WAKE_RADIUS = b.comment("A player this close (blocks, around the perch) keeps the dragon awake, or wakes it.").defineInRange("wakeRadius", 96, 8, 512);
        DRAGON_SEEK_SECONDS = b.comment("A dragon missing this long while players are at its perch has its last chunk loaded to fetch it.")
                .defineInRange("seekSeconds", 10, 1, 600);
        DRAGON_BAR_RANGE = b.comment("Its boss bar and fight music show only to players who have attacked it. One who dies or goes further",
                "than this many blocks from it must attack it again to see them. The Threshold Keeper uses the same range.").defineInRange("barRange", 200, 16, 2048);
        DRAGON_CHARGE_WINDUP = b.comment("Ticks the dragon rears up off its perch, growling, before it charges a player: it hangs in the air,",
                "gathering itself. 0 charges at once, as vanilla.").defineInRange("chargeWindup", 28, 0, 200);
        DRAGON_STRAFE_AIM = b.comment("Ticks the dragon must hold its line on a player, breath gathering at its jaws, before it spits a fireball",
                "(vanilla 5).").defineInRange("strafeAim", 20, 1, 200);
        DRAGON_PERCH_MIN = b.comment("Its perch cycle: an awake dragon lands on its perch at least this often (ticks; vanilla's random landings",
                "still happen between).").defineInRange("perchEveryMin", 6000, 200, 72000);
        DRAGON_PERCH_MAX = b.comment("The longest an awake dragon flies before its perch cycle brings it down (ticks).")
                .defineInRange("perchEveryMax", 9600, 200, 72000);
        HEAL_SPILL_XP = b.comment("XP a healing End Crystal spills round its pillar's base each time it mends the dragon (0: none).")
                .defineInRange("healSpillXp", 3, 0, 1000);
        HEAL_SPILL_INTERVAL = b.comment("Fewest ticks between two heal spills of one dragon (vanilla's crystal heals 1 health every 10 ticks).")
                .defineInRange("healSpillInterval", 40, 1, 72000);
        HEAL_SPILL_RADIUS = b.comment("How far from the healing crystal the spilled XP orbs land round its pillar's foot, blocks (3/4 of it to all of it).")
                .defineInRange("healSpillRadius", 8.0, 0.0, 64.0);
        DRAGON_PATROL = b.comment("With players in its domain and none in its Roost, the dragon now and then flies a wide patrol loop out over",
                "its domain (waking from rest for it), then returns to its circle.").define("patrol", true);
        PATROL_MIN = b.comment("Fewest ticks between the dragon's patrols.").defineInRange("patrolEveryMin", 3600, 200, 72000);
        PATROL_MAX = b.comment("Most ticks between the dragon's patrols.").defineInRange("patrolEveryMax", 7200, 200, 72000);
        PATROL_RADIUS_MIN = b.comment("Smallest radius of a patrol loop around the perch (blocks; pulled inside the domain).").defineInRange("patrolRadiusMin", 120, 40, 1024);
        PATROL_RADIUS_MAX = b.comment("Largest radius of a patrol loop around the perch.").defineInRange("patrolRadiusMax", 200, 40, 1024);
        PATROL_WAYPOINTS = b.comment("Waypoints around a patrol loop.").defineInRange("patrolWaypoints", 8, 3, 32);
        PATROL_HEIGHT = b.comment("A patrol flies this many blocks above the ground under each waypoint.").defineInRange("patrolHeight", 28, 8, 128);
        PATROL_MARGIN = b.comment("A patrol keeps this many blocks inside its domain's edge.").defineInRange("patrolMargin", 24, 0, 256);
        PATROL_MAX_TICKS = b.comment("A patrol that has not come round in this many ticks gives up and goes home.").defineInRange("patrolMaxTicks", 4800, 200, 72000);
        DRAGON_REPLANT_REACH = b.comment("Flying over its domain, the dragon replants a lost Chain Post in a chunk this close (blocks, horizontal).")
                .defineInRange("replantReach", 32, 0, 128);
        DRAGON_REPLANT_INTERVAL = b.comment("The dragon replants at most one Chain Post this often (ticks). The domain's own timed replant",
                "(domain.postReplantInterval) skips a domain whose dragon replanted within that interval; domain.postReplantInterval = 0 stops both.")
                .defineInRange("replantInterval", 2400, 20, 72000);
        DRAGON_REPLANT_RETRY = b.comment("After a look for a lost Chain Post below it finds none it can replant, the dragon waits this many ticks before",
                "looking again.").defineInRange("replantRetry", 200, 20, 72000);
        b.pop();

        b.comment("The dragon's domain: the breath cloud layer, its tide, and the Chain Posts that ground fliers under it.").push("domain");
        CLOUD_MEAN = b.comment("Mean height of the breath cloud layer.").defineInRange("cloudMean", 160, 64, 300);
        TIDE_AMPLITUDE = b.comment("The cloud rises this far above the mean at full moon and sinks as far below it at new moon.")
                .defineInRange("tideAmplitude", 16, 0, 64);
        LAYER_VIEW = b.comment("The breath cloud layer over a living domain is drawn for players within this many blocks of its edge, outside it too.")
                .defineInRange("layerViewDistance", 2048, 0, 8192);
        POST_RANGE = b.comment("Horizontal reach of a Chain Post, in blocks.").defineInRange("postRange", 48, 4, 128);
        POST_CHANCE_CENTER = b.comment("Chance per chunk of land of a Chain Post at the Eyrie.").defineInRange("postChanceCenter", 0.25, 0.0, 1.0);
        POST_CHANCE_EDGE = b.comment("Chance per chunk of land of a Chain Post at the domain's edge.").defineInRange("postChanceEdge", 0.06, 0.0, 1.0);
        POST_REPLANT_INTERVAL = b.comment("Ticks between replanting attempts around each player in a living domain (0 = never: neither the domain nor its dragon",
                "replants lost Chain Posts, save on a resummon).").defineInRange("postReplantInterval", 6000, 0, 1728000);
        POST_REPLANT_CHUNKS = b.comment("How many chunks from the player a replanting attempt reaches.").defineInRange("postReplantChunks", 6, 0, 32);
        GROUNDING_DELAY = b.comment("Ticks a player may fall-fly within a post's reach under the cloud before it grounds them (short bursts are allowed).")
                .defineInRange("groundingDelay", 40, 0, 400);
        DRAG_TICKS = b.comment("Longest a grounding drag lasts, in ticks.").defineInRange("dragTicks", 100, 10, 600);
        DRAG_SPEED = b.comment("Downward speed of a grounding drag, in blocks per tick.").defineInRange("dragSpeed", 1.2, 0.2, 4.0);
        DOME_EDGE = b.comment("Draw the dome: a faint shimmering wall at a living domain's edge, rising to the breath layer and curving in over it (client side).")
                .define("domeEdge", true);
        DOME_STRENGTH = b.comment("Opacity of the dome at its strongest, seen from outside (0 hides it).").defineInRange("domeStrength", 0.22, 0.0, 1.0);
        DOME_INSIDE = b.comment("How strong the dome looks from inside the domain, as a share of domeStrength.").defineInRange("domeInside", 0.4, 0.0, 1.0);
        DOME_BOTTOM = b.comment("Height the dome's wall rises from (it fades in over the first 48 blocks).").defineInRange("domeBottom", 0, -64, 256);
        DOME_CURVE = b.comment("How far over the breath layer the dome curves inward, blocks.").defineInRange("domeCurve", 48, 0, 256);
        POST_ANIMATE = b.comment("Chain Posts' chains sway, pulse with light and the heart crystal beats (client side; off: they hang still).")
                .define("postAnimate", true);
        POST_SWAY = b.comment("How far a Chain Post's chains sway at rest (1 = default, 0 = still; client side).").defineInRange("postSway", 1.0, 0.0, 3.0);
        POST_STIR = b.comment("A Chain Post's chains perk up and lean toward a player who comes near (client side).").define("postStir", true);
        POST_STIR_RANGE = b.comment("How close (blocks) a player comes before a Chain Post stirs (client side).").defineInRange("postStirRange", 10, 1, 32);
        POST_STRAIN = b.comment("A Chain Post's chains strain toward a player fall-flying within its reach (domain.postRange), every link lit: the warning",
                "before grounding (client side).").define("postStrain", true);
        POST_MOTES = b.comment("Portal motes drift up from Chain Posts (client side).").define("postMotes", true);
        POST_CLINK = b.comment("Chance per ambient tick of a quiet chain clink from a Chain Post (0 = never; the default is about once a minute nearby; client side).")
                .defineInRange("postClink", 0.04, 0.0, 1.0);
        POST_RENDER_DISTANCE = b.comment("Chain Posts' chains and heart crystal are drawn within this many blocks (client side).")
                .defineInRange("postRenderDistance", 96, 16, 256);
        DECK = b.comment("Draw the breath storm over a living domain as bodies of cloud drifting in to its centre (client side). The vanilla Clouds setting also applies: Off hides them (not with Distant Horizons, which turns it Off by itself: use this), Fast draws fewer.")
                .define("deck", true);
        DECK_SPACING = b.comment("Blocks between the storm's cells in a full storm (their number is the domain's area over this squared).").defineInRange("deckSpacing", 56.0, 24.0, 512.0);
        DECK_MAX_CELLS = b.comment("Most storm cells over one domain (only those near you are worked out each time).").defineInRange("deckMaxCells", 80000, 0, 400000);
        DECK_CYCLE = b.comment("Ticks a storm cell takes to drift from the domain's rim to its centre (renamed from deckCycle when it slowed down).").defineInRange("deckDriftTicks", 72000, 200, 480000);
        DECK_CURVE = b.comment("1: a cell drifts in at one even speed; lower: it speeds up as it nears the centre.").defineInRange("deckInwardCurve", 1.0, 0.1, 1.0);
        DECK_SWIRL_CORE = b.comment("Inside this radius, blocks, the storm's spiral turns no faster (the clouds near the centre never whip round).").defineInRange("deckSwirlCore", 220, 1, 4096);
        DECK_SPIRAL = b.comment("A cell's sideways speed as a share of its inward speed (0: straight in).").defineInRange("deckSpiral", 0.35, -2.0, 2.0);
        DECK_EYE = b.comment("Radius of a clear eye at the storm's centre, blocks (0: none; a clear eye reads as a black hole from below).").defineInRange("deckEyeRadius", 0, 0, 1024);
        DECK_EYE_FADE = b.comment("A cell thins to nothing over this many blocks before the centre (or the eye).").defineInRange("deckCentreFade", 30, 1, 1024);
        DECK_RIM_FADE = b.comment("A cell gathers over this many blocks in from the rim.").defineInRange("deckRimFade", 110, 1, 1024);
        DomainSkyConfig.define(b);
        DECK_CALM = b.comment("The storm's strength at the lowest tide (new moon); at the highest (full moon) it is 1. 0: clear sky at new moon.").defineInRange("deckCalm", 0.25, 0.0, 1.0);
        DECK_VIEW = b.comment("The storm is drawn out to this far at most, blocks (also limited by the far plane, about four times the render distance, and never under 256).").defineInRange("deckDrawDistance", 1536, 64, 2048);
        DECK_FOG_NEAR = b.comment("Where the fog ends nearer than this (a grove's haze, a storm's), the storm is drawn only a little past it, blocks.").defineInRange("deckFogNear", 120, 0, 1024);
        DECK_OFF_THREAD = b.comment("Work out the storm's boxes on a thread of their own, so a rebuild never holds up a frame (client).").define("deckOffThread", true);
        DECK_REBUILD = b.comment("Ticks between rebuilds of the storm's mesh (it glides in between).").defineInRange("deckRebuildTicks", 3, 1, 40);
        DECK_FAST = b.comment("Share of the storm's cells drawn with Clouds: Fast.").defineInRange("deckFastShare", 0.5, 0.05, 1.0);
        DECK_FLASH = b.comment("Chance every two seconds that a storm cell glows from inside, in the strongest storm (0: never).").defineInRange("deckFlashChance", 0.05, 0.0, 1.0);
        DECK_OPACITY = b.comment("Opacity of the storm's bodies.").defineInRange("deckOpacity", 0.97, 0.05, 1.0);
        DECK_CALM_OPACITY = b.comment("Share of the storm's opacity left in calm air (new moon): calm cloud is thin and pale (client).").defineInRange("deckCalmOpacity", 0.35, 0.0, 1.0);
        DECK_TOWERS = b.comment("Share of the storm's cells that raise a tower out of the cloud deck in a full storm (client).").defineInRange("deckTowerShare", 0.4, 0.0, 1.0);
        DECK_CHURN = b.comment("How much a full storm's puffs heave and swell (share of a puff's size; calm air churns a sixth as much; client).").defineInRange("deckChurn", 0.12, 0.0, 1.0);
        DECK_MAX_PUFFS = b.comment("Most cloud blocks drawn in the storm at once (the nearest are kept; the more storm is in view, the nearer in its blocks grow bigger).").defineInRange("deckMaxBlocks", 30000, 100, 100000);
        DECK_BUILD_HEADROOM = b.comment("A rebuild of the storm makes at most this many times deckMaxBlocks blocks, nearest cells first, before it keeps the nearest (more only costs time; client).").defineInRange("deckBuildHeadroom", 1.25, 1.0, 64.0);
        DECK_BOX_STEP = b.comment("How far apart the small blocks stand that a cloud is built of, blocks (each is about half as wide again, so they overlap; client).").defineInRange("deckBlockSize", 6.0, 3.0, 24.0);
        DECK_BOX_THICK = b.comment("How opaque one of them is where the cloud is thick (they are see-through and add up; client).").defineInRange("deckBlockOpacity", 0.65, 0.05, 1.0);
        DECK_BOX_THIN = b.comment("The same where the cloud thins out: single blocks show at its rim (client).").defineInRange("deckRimOpacity", 0.3, 0.05, 1.0);
        DECK_LAYER_OPACITY = b.comment("How opaque the storm's clouds are where they are thickest (client).").defineInRange("deckCloudOpacity", 0.92, 0.05, 1.0);
        DECK_CACHED_MESH = b.comment("Upload the storm's boxes to the graphics card once per rebuild and let it heave and swell them each frame (false: build them again every frame, slower, and the faintest blocks at a cloud's rim are left out; client).")
                .define("deckCachedMesh", true);
        DECK_TIMING_LOG = b.comment("Debug: log how long drawing the storm takes per frame, every few seconds (client).").define("deckTimingLog", false);
        PACK_POST_EFFECTS = b.comment("With an Iris shader pack: draw the storm and breath deck, the void sea's shade, the deep layer's veil and the dome's edge after the pack has finished the frame, against its depth, as without a pack (inside its pipeline a real pack fogs and darkens them out of sight; false: leave them to the pack, and the deep veil is not drawn; client).")
                .define("shaderPackPostEffects", true);
        PACK_WATER_TINT = b.comment("Under a shader pack: how far the deep layer's water, seen from in it, turns from the pack's colour to the End's teal (0: not at all; client).").defineInRange("shaderPackWaterTint", 0.8, 0.0, 1.0);
        PACK_DEEP_HUSH = b.comment("Under the Bliss shader pack: how far the hot pink of its lightning on the deep layer's land and water turns to the End's own colour there (0: not at all; client).").defineInRange("shaderPackDeepHush", 0.9, 0.0, 1.0);
        PACK_DEEP_LIGHT = b.comment("Under a shader pack: how much night vision it is told of in the deep layer, so that land without light is dim there, as without a pack, and not wholly black (0: none; client).").defineInRange("shaderPackDeepLight", 0.6, 0.0, 1.0);
        DECK_GREEN_TINT = b.comment("How green the crowns are that stand in the light: whole ones here and there lean from pale violet to the End's pale green (0: all violet; client).").defineInRange("deckCrownGreen", 0.8, 0.0, 1.0);
        DECK_WALL_OPACITY = b.comment("Opacity of the storm's far wall: the storm past where its cells are drawn, seen from a domain's edge or from outside it (0: none; client).").defineInRange("deckWallOpacity", 0.9, 0.0, 1.0);
        DECK_WALL_INNER = b.comment("The far wall shows within this many blocks of a domain's rim and outside it (deep inside, the cells fill the sky; client).").defineInRange("deckWallInner", 700, 0, 8192);
        DECK_WALL_REACH = b.comment("The far wall is drawn out to this far, blocks (client).").defineInRange("deckWallReach", 3000, 256, 16384);
        DECK_WALL_SPACING = b.comment("Blocks between the far wall's nearest cloud masses (each band farther out doubles it; client).").defineInRange("deckWallSpacing", 28, 16, 512);
        DECK_WALL_HEIGHT = b.comment("How high the storm heaps over the deck at a domain's heart in a full storm, seen from afar, blocks (client).").defineInRange("deckWallHeight", 260, 0, 512);
        DECK_WALL_HEAP_IN = b.comment("Blocks in from the rim over which the far storm heaps to its full height (client).").defineInRange("deckWallHeapIn", 450, 1, 8192);
        DECK_WALL_RISE = b.comment("How much taller than its true height the far wall stands where it is pulled in from past the drawing distance: 0 true height, 1 as tall on screen as at the deck's edge (client).").defineInRange("deckWallTowering", 0.45, 0.0, 1.0);
        DECK_WALL_FLASH = b.comment("Chance every two seconds that a patch of the far wall lights from inside, in the strongest storm (0: never; client).").defineInRange("deckWallFlashChance", 0.12, 0.0, 1.0);
        DECK_WALL_HAZE = b.comment("How far the farthest part of the wall fades toward the sky's colour (0: not at all; client).").defineInRange("deckWallHaze", 0.35, 0.0, 1.0);
        STORM_FOG_EASE = b.comment("Seconds the storm's fog takes to settle as you move in or out of it (eased every frame).").defineInRange("stormFogEaseSeconds", 1.5, 0.0, 30.0);
        DECK_FOG = b.comment("How far you can see inside the storm's deck in the strongest storm, blocks (0: no haze inside it).").defineInRange("deckFogDistance", 96, 0, 1024);
        b.pop();

        b.comment("Placed Dragon Hearts breathe out breath clouds (V1-F): the server sends every player the Hearts placed in their dimension",
                "and the client gathers storm cells round each, feeding the storm deck (inside a domain they join its deck).").push("heartClouds");
        HEART_CLOUDS = b.comment("Whether placed Dragon Hearts breathe clouds.").define("enabled", true);
        HEART_CLOUD_RADIUS = b.comment("How far out from a Heart its clouds drift before they thin away, blocks.").defineInRange("radius", 96, 16, 1024);
        HEART_CLOUD_CELLS = b.comment("Storm cells round each Heart at once (client).").defineInRange("cells", 9, 1, 64);
        HEART_CLOUD_DENSITY = b.comment("How thick a Heart's clouds are, 0..1: their weight, and the storm strength they are shaped at (client).").defineInRange("density", 0.7, 0.0, 1.0);
        HEART_CLOUD_FEED = b.comment("Inside a domain, how much a Heart's breath thickens the deck's storm near it (added to its strength, fading out to the radius; client).")
                .defineInRange("deckFeed", 0.35, 0.0, 1.0);
        HEART_CLOUD_HEIGHT = b.comment("Outside a domain's deck, how high over a Heart its clouds gather, blocks.").defineInRange("height", 28, 4, 256);
        HEART_CLOUD_CYCLE = b.comment("Ticks a breath cloud takes from the Heart out to the radius.").defineInRange("cycleTicks", 2400, 100, 72000);
        HEART_CLOUD_JOBS = b.comment("Most Heart cloud cells built at once (the nearest kept), a share of their own beside the deck's (client).")
                .defineInRange("cellCap", 512, 0, 8192);
        DECK_JOBS = b.comment("Most storm deck cells built at once (the nearest kept; client).").defineInRange("deckCellCap", 4096, 64, 65536);
        HEART_CLOUD_MAX = b.comment("Most Hearts sent to each player (the nearest to them are kept).").defineInRange("maxHearts", 64, 0, 1024);
        b.pop();

        b.comment("The Roost: the inner zone around a living dragon's perch, its storm and what falls there.").push("roost");
        ROOST_RADIUS = b.comment("Radius of the Roost around the perch, and of a wild dragon's nest for its shed scales.").defineInRange("roostRadius", 80, 32, 160);
        XP_TRAIL_INTERVAL = b.comment("Ticks between the XP orbs a dragon trails while flying over the Roost.").defineInRange("xpTrailInterval", 100, 10, 2400);
        XP_TRAIL_VALUE = b.comment("Experience in each trailed orb (4: about 290 XP an hour under a flying dragon, the best steady pay in the End, for standing in its most dangerous part).").defineInRange("xpTrailValue", 4, 1, 100);
        SCALE_SHED_MIN = b.comment("Fewest ticks between shed Dragon Scales, at the Roost or a wild dragon's nest, while the dragon and a player are both there.").defineInRange("scaleShedMin", 6000, 200, 72000);
        SCALE_SHED_MAX = b.comment("Most ticks between shed Dragon Scales.").defineInRange("scaleShedMax", 9600, 200, 72000);
        STORM_CALM = b.comment("Ticks between storm strikes while every crystal stands.").defineInRange("stormCalm", 600, 20, 12000);
        STORM_WILD = b.comment("Ticks between storm strikes once every crystal has fallen.").defineInRange("stormWild", 100, 10, 12000);
        MAX_LOOSE_SCALES = b.comment("No scale is shed while this many lie loose in the Roost or the nest.").defineInRange("maxLooseScales", 16, 1, 256);
        b.pop();

        b.comment("What a dragon's death gives.").push("kill");
        KILL_SCALES_MIN = b.comment("Fewest Dragon Scales dropped by a kill.").defineInRange("scalesMin", 4, 0, 64);
        KILL_SCALES_MAX = b.comment("Most Dragon Scales dropped by a kill.").defineInRange("scalesMax", 8, 0, 64);
        FIRST_KILL_XP = b.comment("Experience for a cluster's first kill (vanilla's first dragon: 12000).").defineInRange("firstKillXp", 12000, 0, 100000);
        REPEAT_KILL_XP = b.comment("Experience for each later kill of a cluster's dragon (vanilla: 500).").defineInRange("repeatKillXp", 500, 0, 100000);
        STORM_CLOUDS = b.comment("Breath clouds the breath storm leaves over the Eyrie when a young domain dies.").defineInRange("breathStormClouds", 12, 0, 128);
        STORM_CLOUDS_PER_DAY = b.comment("Extra breath-storm clouds per in-game day the domain lived: older domains collapse harder.")
                .defineInRange("breathStormCloudsPerDay", 1, 0, 32);
        STORM_CLOUDS_MAX = b.comment("Most breath-storm clouds.").defineInRange("breathStormCloudsMax", 40, 0, 256);
        STORM_DURATION = b.comment("Ticks the breath storm's clouds hang.").defineInRange("breathStormDuration", 6000, 200, 72000);
        STORM_SPREAD = b.comment("The breath storm's clouds settle this far around the perch.").defineInRange("breathStormSpread", 32, 4, 96);
        STORM_FOG = b.comment("While the breath storm hangs, players inside it see a thick violet fog (only there, only then). On a client, false",
                "hides the fog for that player even where the server sends it.").define("breathStormFog", true);
        STORM_FOG_DISTANCE = b.comment("How far you can see in a young domain's breath storm (blocks).").defineInRange("breathStormFogDistance", 48, 8, 512);
        STORM_FOG_PER_DAY = b.comment("Blocks less visibility per in-game day the domain lived: older domains collapse harder.")
                .defineInRange("breathStormFogPerDay", 2.0, 0.0, 64.0);
        STORM_FOG_MIN = b.comment("The thickest the storm's fog gets (blocks of visibility).").defineInRange("breathStormFogMin", 16, 4, 512);
        STORM_FOG_BAND = b.comment("The fog thins to nothing over this many blocks beyond the storm's spread.").defineInRange("breathStormFogBand", 24, 1, 256);
        STORM_FOG_FADE = b.comment("Ticks the fog takes to gather at the storm's start and to clear at its end.").defineInRange("breathStormFogFade", 200, 1, 6000);
        KILL_MEMBRANES = b.comment("Wing Membranes dropped by a kill.").defineInRange("wingMembranes", 2, 0, 16);
        VAULT_REACH = b.comment("A vault this close to a perch is that cluster's Eyrie Vault, sealed while its dragon lives.")
                .defineInRange("vaultReach", 16, 4, 64);
        RESUMMON_CRYSTALS = b.comment("Pillars of a slain cluster that must each carry an End Crystal a player placed, with a Dragon Heart on the perch's post, to resummon its dragon.")
                .defineInRange("resummonCrystals", 4, 1, 32);
        b.pop();

        b.comment("Destabilised: what a dead domain does to the creatures that need it, and the Heart's shelter.").push("destabilised");
        HEART_RADIUS = b.comment("Radius of the mini-domain a placed Dragon Heart projects.").defineInRange("heartRadius", 48, 8, 128);
        DESTABILISE_INTERVAL = b.comment("Ticks between checks of Sphere 3 creatures and of Chain Posts in dead domains.")
                .defineInRange("checkInterval", 100, 20, 1200);
        DESTABILISED_SLOW = b.comment("How much slower a Destabilised creature moves (0.3 = 30%).").defineInRange("slow", 0.3, 0.0, 0.9);
        DESTABILISE_FATES = b.comment("Entity type = grace in ticks : fate (die, shed, fall). Only creatures in a dead domain are destabilised; the clock starts when the domain died.")
                .defineListAllowEmpty("fates", DEFAULT_FATES, () -> "minecraft:shulker=168000:shed", o -> o instanceof String s && s.contains("=") && s.contains(":"));
        b.pop();

        b.comment("The dragon egg: dropped by the first kill, it pulses in the offhand and makes the Draconic Compass.").push("egg");
        FIRST_KILL_EGG = b.comment("A cluster's first kill drops a dragon egg with the rest of its rewards.").define("firstKillEgg", true);
        SENSE_CELLS = b.comment("How many lattice cells around you the egg and the compass search for a living dragon.").defineInRange("senseCells", 2, 1, 16);
        PULSE_NEAR = b.comment("Within this many blocks of a living dragon the egg pulses at its fastest.").defineInRange("pulseNear", 64, 8, 4096);
        PULSE_FAR = b.comment("Beyond this many blocks the egg pulses at its slowest (about half a cell, so it quickens over a whole journey).").defineInRange("pulseFar", 16000, 64, 262144);
        PULSE_FASTEST = b.comment("Ticks between pulses at its fastest.").defineInRange("pulseFastest", 8, 2, 200);
        PULSE_SLOWEST = b.comment("Ticks between pulses at its slowest.").defineInRange("pulseSlowest", 80, 2, 1200);
        COMPASS_FINDS_EYRIE = b.comment("In the End a plain (not lodestone-bound) vanilla Compass points to the nearest Eyrie whose dragon lives, instead of spinning.")
                .define("compassFindsEyrie", true);
        EYRIE_SYNC_TICKS = b.comment("Ticks between the server's checks of the nearest living Eyrie for each player in the End (sent only when it changes).")
                .defineInRange("eyrieSyncTicks", 40, 5, 1200);
        CLOCK_IN_END = b.comment("In the End a vanilla Clock shows the Overworld's time of day, instead of spinning.").define("clockInEnd", true);
        b.pop();

        b.comment("Endermen everywhere: eye contact is a threshold, and a dragon head hides you.").push("endermen");
        STARE_TICKS = b.comment("Ticks of eye contact before an Enderman takes offence (vanilla: at once).").defineInRange("stareHoldTicks", 30, 1, 1200);
        STARE_NOTICE = b.comment("Ticks of eye contact before an Enderman stops and looks back at you, the warning before it takes offence.").defineInRange("stareNoticeTicks", 5, 1, 1200);
        STARE_HOLD_WIDTH = b.comment("How many times wider than vanilla's narrow gaze a stare may drift once it has begun and still hold.").defineInRange("stareHoldWidth", 2.0, 1.0, 5.0);
        STARE_RANGE = b.comment("How far away a stare is tracked: match it to the Enderman follow range (vanilla 64) if a pack changes that.").defineInRange("stareRange", 64, 8, 256);
        STARE_GRACE = b.comment("Ticks a stare may slip off an Enderman's eyes and still count as unbroken.").defineInRange("stareSlipTicks", 10, 0, 40);
        DRAGON_HEAD_VISIBILITY = b.comment("How visible a player wearing or holding a dragon head is to Endermen (vanilla invisibility without armour: 0.07).")
                .defineInRange("dragonHeadVisibility", 0.07, 0.0, 1.0);
        b.comment("Enderman Overhaul (optional): its End variants in our domains.").push("endermanOverhaul");
        EO_QUIET_SPAWN = b.comment("Share of its End variants' natural spawns kept where there is no life (the Wastes, a slain domain); full life keeps them all, and between the two it scales with how alive the spot is.")
                .defineInRange("quietSpawnShare", 0.25, 0.0, 1.0);
        EO_LIFE_EDGE = b.comment("How alive a living domain's edge counts for those spawns (its centre is 1).").defineInRange("domainEdgeLife", 0.4, 0.0, 1.0);
        EO_CALM = b.comment("Whether its always-hostile End variants keep the stare rule inside living domains: they turn on a player only after a held stare (stareHoldTicks) or a blow.")
                .define("calmInLivingDomains", true);
        EO_SPARE_FIRST = b.comment("Whether its Endermen never turn on the First.").define("spareTheFirst", true);
        b.pop();
        b.pop();

        b.comment("The network in the Overworld night sky.").push("sky");
        SKY_MAX_NODES = b.comment("Most lights the server sends (every gate within the Amethyst Spyglass's range of a player shows, lit or not). The gates the registry holds come first, then the untouched ones nearest a player; those within sky.spyglassRange of a player always show, even past this cap.").defineInRange("maxNodes", 4096, 0, 65536);
        SKY_HALFWAY = b.comment("End blocks away at which a light sits halfway down the sky (45 degrees); nearer is higher.").defineInRange("halfway", 8000, 100, 1000000);
        SKY_EYE_RANGE = b.comment("End blocks from where you stand in End space (Overworld x8) out to which the naked eye sees lights; past it a light is below the horizon. Kept short so the horizon stays sparse now that every gate shows (32000: about one cluster out, at least 14 degrees up).")
                .defineInRange("eyeRange", 32000.0, 1000.0, 10000000.0);
        SKY_SPYGLASS_RANGE = b.comment("The same while a spyglass is held or raised (40000: at least 11 degrees up).").defineInRange("spyglassRange", 40000.0, 1000.0, 10000000.0);
        SKY_AMETHYST_RANGE = b.comment("The same while an Amethyst Spyglass is held (56000: at least 8 degrees up). The server sends every gate of the clusters within this of a player.")
                .defineInRange("amethystSpyglassRange", 56000.0, 1000.0, 10000000.0);
        SKY_RANGE_FADE = b.comment("Lights fade out over this share of the range nearest its end, so the sky thins toward the horizon instead of ending on a ring (0: a hard edge).")
                .defineInRange("rangeFade", 0.3, 0.0, 1.0);
        SKY_EYE_BRIGHTNESS = b.comment("How bright the lights (and their lines) are to the naked eye, against looking through a spyglass (1): faint, but there on a clear night.")
                .defineInRange("nakedEyeBrightness", 0.22, 0.0, 1.0);
        SKY_STAR_MERGE = b.comment("Every Rift Gate is one star. Gates within this many End blocks of each other (Overworld gates at x8) are one star, larger and brighter the more it holds (0: every gate its own star).")
                .defineInRange("starMergeBlocks", 256.0, 0.0, 100000.0);
        SKY_CONSTELLATION = b.comment("Constellation lines: one faint line per real pair of gates (each satellite to its own Eyrie), drawn when its two stars stand within this many End blocks of each other (0: no lines).")
                .defineInRange("constellationBlocks", 6000.0, 0.0, 1000000.0);
        SKY_STAR_GROWTH = b.comment("How much larger and brighter a star grows each time the number of gates it holds doubles.").defineInRange("starGrowth", 0.3, 0.0, 2.0);
        SKY_STAR_GROWTH_MAX = b.comment("A star stops growing past this many gates.").defineInRange("starGrowthMaxGates", 32, 1, 4096);
        SKY_SPYGLASS = b.comment("How close (degrees) a spyglass must hold on a light to name it.").defineInRange("spyglassDegrees", 1.5, 0.1, 10.0);
        SKY_SPYGLASS_TICKS = b.comment("Ticks a spyglass must hold on a light before it is named.").defineInRange("spyglassTicks", 20, 1, 200);
        SKY_LOCK_MINUTES = b.comment("Minutes a star read through a First-sight spyglass stays locked as your travel target (a Potion of Dimensional Phase drunk in the Overworld, or a Sealed First Liquid drunk in the End, takes you there). Locking another replaces it.")
                .defineInRange("lockMinutes", 10, 1, 1440);
        SKY_AMETHYST_TICKS = b.comment("Ticks an Amethyst Spyglass must hold on a light before it is named.").defineInRange("amethystSpyglassTicks", 10, 1, 200);
        SKY_VISIT_RADIUS = b.comment("Blocks from a light's place (in its own dimension) within which a player has visited it: its spyglass name then says what and where it is, not only its name (0: never).").defineInRange("visitRadius", 32.0, 0.0, 1024.0);
        SKY_RENAME_VISIT = b.comment("Whether only a player who has visited a light's place (been within visitRadius of it) may name it with a Name Tag; operators always may. Off, or visitRadius 0: anyone may name any light.").define("renameNeedsVisit", true);
        SKY_LIGHT_SCALE = b.comment("Size multiplier for every light in the sky.").defineInRange("lightScale", 1.0, 0.1, 5.0);
        SKY_FIGURE_LINES = b.comment("Opacity of the lines joining a constellation's stars to the naked eye.").defineInRange("constellationLines", 0.22, 0.0, 1.0);
        SKY_FIGURE_SCOPED_LINES = b.comment("Opacity of those lines through a spyglass (those of the star held on are brighter still).").defineInRange("constellationScopedLines", 0.4, 0.0, 1.0);
        SKY_FIGURE_NEAR = b.comment("How much brighter a star overhead is than one at its halfway distance (and dimmer one far off).").defineInRange("starNear", 0.35, 0.0, 1.0);
        b.pop();

        b.comment("End Cities in two states: Domain Cities in living domains, Decaying Cities in the Wastes.").push("cities");
        CITY_EYRIE_CLEAR = b.comment("No End City starts within this many End blocks of a cluster's centre, so none stands on or over its Eyrie; the rest of a domain is theirs.").defineInRange("eyrieClearance", 500, 0, 10000);
        CITY_MIN_SURFACE = b.comment("Lowest ground, by its Y, an End City may start on. Vanilla's 60 rules out most of a domain's land, which lies just under it.").defineInRange("minSurface", 56, 0, 60);
        CITY_SAT_CLEAR = b.comment("No End City starts within this many End blocks of a satellite's or a wild nest's island edge.").defineInRange("satelliteClearance", 200, 0, 4000);
        CITY_EDGE = b.comment("A city within the domain radius times this is a Domain City (the domain's edge counts).").defineInRange("domainEdge", 1.15, 0.0, 4.0);
        CITY_DECAY_DAYS = b.comment("In-game days after a dragon's death before cities generating in its domain are Decaying.").defineInRange("decayDays", 10, 0, 1000);
        CITY_TOPS = b.comment("Chance a Decaying City tower loses its top.").defineInRange("topsLost", 0.6, 0.0, 1.0);
        CITY_BRIDGES = b.comment("Chance each span of a Decaying City bridge is gone.").defineInRange("bridgeGaps", 0.3, 0.0, 1.0);
        CITY_CRUMBLE = b.comment("Share of a Decaying City's purpur that is Crumbled Purpur.").defineInRange("crumble", 0.35, 0.0, 1.0);
        CITY_HOLES = b.comment("Share of a Decaying City's purpur that has fallen away.").defineInRange("holes", 0.07, 0.0, 1.0);
        CITY_TRIM = b.comment("Holes in purpur stairs and slabs, as a multiple of the holes in purpur blocks.").defineInRange("trimHolesFactor", 2.0, 0.0, 10.0);
        CITY_LIGHTS = b.comment("Share of a Decaying City's end rods and magenta glass that is gone.").defineInRange("lightsLost", 0.7, 0.0, 1.0);
        CITY_SHIP = b.comment("Decay multiplier on a Decaying City's ship.").defineInRange("shipDecay", 1.8, 0.0, 10.0);
        CITY_ELYTRA = b.comment("Chance a Decaying City ship still holds its (damaged) elytra.").defineInRange("elytraChance", 0.5, 0.0, 1.0);
        CITY_LAYOUT_TRIES = b.comment("Layouts tried for an End City until one keeps within 8 chunks of its start: the game builds no structure further out, and cuts it off there.").defineInRange("layoutTries", 12, 1, 100);
        CITY_ROOMS = b.comment("Chance a room of an End City still shows what the First were doing in it: stock for walls, standing places, a chorus bed, a ship's rigging.").defineInRange("roomsFurnished", 0.9, 0.0, 1.0);
        CITY_STILLS = b.comment("Chance a furnished top room of an End City has a Brewer's cage on its table instead of a model of the next tower (in a Decaying City some of those are gone).").defineInRange("stillRooms", 0.6, 0.0, 1.0);
        CITY_ROOFS = b.comment("Chance a house's roof in an End City shows what the First did up there: chorus beds, an unfinished storey under its crane, or a mooring mast.").defineInRange("roofsUsed", 0.85, 0.0, 1.0);
        CITY_BRIDGES_DRESSED = b.comment("Chance a level stretch of an End City's bridge carries an arch, whole or never closed.").defineInRange("bridgesDressed", 0.8, 0.0, 1.0);
        CITY_ROOM_URN = b.comment("Chance the urn in such a room holds something.").defineInRange("roomUrnChance", 0.5, 0.0, 1.0);
        CITY_ELYTRA_LEFT = b.comment("Average durability left on a Decaying City elytra (0 to 1).").defineInRange("elytraDurability", 0.2, 0.01, 1.0);
        CITY_ALTARS = b.comment("Each End City holds a one-time enchanting altar on the roof of its tallest tower, which still stands in a Decaying City.").define("altars", true);
        CITY_TOWER_LIFTS = b.comment("Chance an End City has a gravity lift on the ground beside its altar's tower, up to the roof (where a side of it is clear).").defineInRange("towerLifts", 1.0, 0.0, 1.0);
        CITY_SHIP_LIFTS = b.comment("Chance the bridge an End Ship lies off, in a Domain City, ends in a gravity lift that carries you out to the ship.").defineInRange("shipLifts", 0.6, 0.0, 1.0);
        CITY_TOP_VAULT = b.comment("A Domain City's fat tower keeps its top vault in its top room: the best table and a guaranteed Void Enchantment, chained while its guards live.").define("topVault", true);
        CITY_ELYTRA_SPREAD = b.comment("How far the durability left varies either way, as a share of the average.").defineInRange("elytraSpread", 0.5, 0.0, 1.0);
        CITY_GUARD_RADIUS = b.comment("A Domain City's Guarded Vault stays chained while a shulker lives this close to it (shellless ones count).").defineInRange("vaultGuardRadius", 12.0, 2.0, 48.0);
        CITY_RUBBLE = b.comment("Chance each open spot on a Decaying City floor holds Fragment Rubble, which breaks into the city's leftovers.").defineInRange("rubble", 0.01, 0.0, 1.0);
        CITY_RUNTIME_INTERVAL = b.comment("Ticks between checks for standing Domain Cities whose domain has been dead decayDays, near players (0 turns runtime decay off).").defineInRange("runtimeInterval", 200, 0, 72000);
        CITY_RUNTIME_CHUNKS = b.comment("Chunks of such a city decayed per check.").defineInRange("runtimeChunks", 2, 1, 64);
        CITY_RUNTIME_RADIUS = b.comment("Chunks around each player in the End looked at per check.").defineInRange("runtimeRadius", 4, 0, 16);
        CITY_TEAR_POOLS = b.comment("Chance each 2x2 patch of a Decaying City's base floor has void tears seeping up through it (only where the floor holds them in).").defineInRange("tearPools", 0.12, 0.0, 1.0);
        CITY_FIRST_GROWTH = b.comment("Share of a Decaying City's purpur, in 4-block patches, that First architecture has grown over (docs/10).").defineInRange("firstGrowth", 0.15, 0.0, 1.0);
        CITY_FIRST_OBSIDIAN = b.comment("Share of First architecture that is obsidian posts (a quarter at most: every fourth column is a post, the rest of them chiselled); the rest is End Stone Bricks.").defineInRange("firstObsidian", 0.07, 0.0, 1.0);
        CITY_FIRST_CRYING = b.comment("Share of First architecture that is crying obsidian (accents).").defineInRange("firstCrying", 0.02, 0.0, 1.0);
        CITY_FIRST_VEINS = b.comment("Chance each open floor spot inside a First patch has sculk veins along it, where the First walked.").defineInRange("firstVeins", 0.3, 0.0, 1.0);
        CITY_COLLAPSE = b.comment("How far a Decaying City's ruined quarters have fallen: towers there break off along a slanting line, lower the more ruined the quarter (0: every tower keeps its full height; sheltered quarters always do).").defineInRange("collapse", 1.0, 0.0, 2.0);
        CITY_LEAN = b.comment("Share of a Decaying City's broken towers (snapped in a ruined quarter, or missing their top) whose top still stands on the stump, leaning out at an angle.").defineInRange("leaningTowers", 0.3, 0.0, 1.0);
        CITY_FALLEN = b.comment("Share of a Decaying City's broken towers whose top lies fallen beside it, across a roof, a bridge or the ground, with rubble round it (leaningTowers plus this at most 1; the rest are simply gone).").defineInRange("fallenTops", 0.45, 0.0, 1.0);
        CITY_SAG = b.comment("Chance a weathered purpur block over a hole has followed it down, so breaches open downward the way masonry falls.").defineInRange("sag", 0.45, 0.0, 1.0);
        CITY_DEBRIS = b.comment("Share of a Decaying City's fallen purpur that lies in heaps (Crumbled Purpur, slabs, Fragment Rubble) on the floor under where it fell.").defineInRange("debris", 0.55, 0.0, 2.0);
        CITY_OVERGROWTH = b.comment("How overgrown a Decaying City's open floors and broken ceilings are: Breath Moss, Chorus Litter and hanging Driftvine where light comes in (0: none).").defineInRange("overgrowth", 0.5, 0.0, 1.0);
        b.pop();

        b.comment("Overcharge (End gear progression): a spent Void Altar pushes a tool, weapon or armour piece past its max for a while, paid in XP levels.").push("voidAltars");
        OC_CAP = b.comment("Most XP levels one charge takes; the charge scales with the levels spent up to this.").defineInRange("overchargeCap", 30, 1, 50);
        OC_USES = b.comment("Uses a full charge gives (each would-be point of durability spent is one use).").defineInRange("overchargeUses", 500, 1, 100000);
        OC_DEPTH = b.comment("Levels every allow-listed enchantment counts above its own while Overcharged (0: no enchantment boost).").defineInRange("overchargeDepth", 1, 0, 3);
        OC_BOOST = b.comment("Extra mining speed and attack damage while Overcharged, as a share (0.2 = +20%).").defineInRange("overchargeBoost", 0.2, 0.0, 2.0);
        OC_DECAYING = b.comment("Share of the uses a Decaying City's altar (its rune worn away) gives.").defineInRange("decayingShare", 0.5, 0.0, 1.0);
        OC_MODE = b.comment("TEMPORARY: the boost lasts the charge. PERMANENT: a charge used up in full leaves one allow-listed enchantment (the altar's rune, or the item's highest) one level higher, up to permanentCap above its max.")
                .defineEnum("overchargeMode", OverchargeMode.TEMPORARY);
        OC_PERMANENT_CAP = b.comment("In PERMANENT mode, the most levels above an enchantment's max it can reach (Void Enchantments count toward it).").defineInRange("permanentCap", 2, 1, 5);
        b.pop();
        b.comment("First-sight (docs/20): the spyglass enchant only the First give (a First Trinket handed over with a spyglass in the other hand). "
                + "Looking through it: the violet grade, a line from every gate in view toward its pair (straight up when the pair is in another dimension), and the Overworld sky's lights named and aimed at.").push("firstSight");
        FS_SCAN_TICKS = b.comment("Ticks a First-sight spyglass must hold on a sky light to read its distance, lock it as your travel target (and take a Name Tag's name); the lights in its view are named at once.").defineInRange("scanTicks", 10, 1, 200);
        FS_FROM_TRINKET = b.comment("Whether one of the First, handed a First Trinket while you hold a spyglass in your other hand, enchants that spyglass with First-sight (instead of a gift). The only way to get it.").define("fromTrinket", true);
        FS_GATE_RANGE = b.comment("Blocks round a player carrying a First-sight spyglass within which gates (Rift Gates, End frames, Threshold frames) get lines; loaded chunks only.").defineInRange("gateRange", 160, 8, 256);
        FS_SYNC_TICKS = b.comment("Ticks between the server's looks for gates round a player carrying a First-sight spyglass.").defineInRange("syncTicks", 20, 5, 200);
        FS_MAX_LINES = b.comment("Most gate lines sent to one player (the nearest gates first).").defineInRange("maxLines", 48, 1, 512);
        FS_LINE_LENGTH = b.comment("Most blocks a gate line runs toward a pair in the same dimension (a nearer pair: right to it).").defineInRange("lineLength", 64, 4, 512);
        FS_UP_LENGTH = b.comment("Blocks a gate line runs straight up when the gate's pair is in another dimension.").defineInRange("upLength", 192, 4, 1024);
        FS_LINE_WIDTH = b.comment("A gate line's width near the eye, blocks, in an unzoomed view (through the glass it narrows with the zoom, so it stays a thin thread on screen) (client).").defineInRange("lineWidth", 0.2, 0.01, 2.0);
        FS_WIDTH_PER_BLOCK = b.comment("How much wider a gate line draws per block it is from the eye, so far lines stay readable (client).").defineInRange("widthPerBlock", 0.006, 0.0, 0.1);
        FS_LINE_ALPHA = b.comment("A gate line's opacity at its brightest (client).").defineInRange("lineAlpha", 0.85, 0.05, 1.0);
        FS_PULSE_SPEED = b.comment("Blocks a second the pulses run out along a gate line toward its pair (client).").defineInRange("pulseSpeed", 12.0, 0.0, 200.0);
        FS_GRADE = b.comment("Strength of the violet grade through a First-sight spyglass (sky deep violet, End Stone dark olive, chorus and crystal cold teal); 0 turns it off (client).").defineInRange("gradeStrength", 1.0, 0.0, 1.0);
        FS_FOG_TINT = b.comment("With an Iris shader pack drawing the world the grade cannot run: the fog is tinted violet this much instead (client).").defineInRange("fallbackFogTint", 0.6, 0.0, 1.0);
        FS_WASH = b.comment("With an Iris shader pack drawing the world: a violet wash this opaque is laid over the frame (under the HUD) in place of the grade, which the fog tint alone barely shows in the End; 0 turns it off (client).").defineInRange("fallbackWash", 0.35, 0.0, 1.0);
        TripConfig.define(b); // the First-sight trip (2026-12-21): trip, tripChargeTicks, tripBaseLevels, ...
        b.pop();
        b.comment("The Puffwisp (T20): a drifting gas sac that lowers gravity round it (the Floating effect), more for whoever holds its lead.").push("puffwisp");
        PW_AURA_RADIUS = b.comment("Blocks round a Puffwisp within which living things get Floating.").defineInRange("auraRadius", 4.0, 0.0, 16.0);
        PW_AURA_TICKS = b.comment("Ticks of Floating each refresh gives (refreshed every 10 ticks while in range).").defineInRange("auraTicks", 40, 11, 1200);
        PW_AURA_AMP = b.comment("Floating amplifier near a Puffwisp (0 = Floating I, -45% gravity).").defineInRange("auraAmplifier", 0, 0, 4);
        PW_LEASH_AMP = b.comment("Floating amplifier for whoever holds a Puffwisp's lead (1 = Floating II, a slow fall).").defineInRange("leashAmplifier", 1, 0, 4);
        PW_PULSE = b.comment("Ticks between the pulses that lift small creatures under it.").defineInRange("pulseTicks", 100, 10, 12000);
        PW_LIFT = b.comment("Upward push a pulse gives each small creature in range (blocks/tick).").defineInRange("liftSpeed", 0.3, 0.0, 2.0);
        PW_LIFT_WIDTH = b.comment("Widest creature (blocks) a pulse lifts: chickens, rabbits, Endermites, cats; not pigs or players.").defineInRange("liftMaxWidth", 0.8, 0.0, 4.0);
        PW_SPEED = b.comment("Flying speed attribute (it drifts slowly: 0.07 is about a block a second).").defineInRange("flyingSpeed", 0.07, 0.01, 1.0);
        PW_CRUISE_MIN = b.comment("Lowest height above the ground under it a Puffwisp drifts at.").defineInRange("cruiseMin", 6, 1, 64);
        PW_CRUISE_MAX = b.comment("Highest height above the ground under it a Puffwisp drifts at.").defineInRange("cruiseMax", 18, 1, 128);
        PW_ROAM = b.comment("Blocks a Puffwisp wanders from where it is with each drift.").defineInRange("roam", 12, 1, 64);
        PW_BREED_CAP = b.comment("No breeding with this many Puffwisps within 48 blocks.").defineInRange("breedCap", 8, 2, 64);
        PW_INTERVAL = b.comment("Ticks between natural spawn tries near each player in the End (0 turns them off).").defineInRange("spawnInterval", 600, 0, 72000);
        PW_CHANCE = b.comment("Chance each try spawns one (they are rare).").defineInRange("spawnChance", 0.2, 0.0, 1.0);
        PW_CAP = b.comment("Most Puffwisps within spawnRange of a player before no more spawn.").defineInRange("spawnCap", 3, 0, 64);
        PW_RANGE = b.comment("Blocks round a player spawns land in (and the cap counts).").defineInRange("spawnRange", 48, 16, 128);
        PW_EDGE = b.comment("A Grove spot counts as its edge when a point this many blocks away in some direction is not Grove.").defineInRange("groveEdge", 24, 4, 128);
        b.pop();
        b.comment("Prey (2026-12-17): the Scutter of the Wastes, the Chorus Moth of the Grove and the Shardmole of the Crystal Shelf, small creatures the First hunt.",
                "They are commonest where a dragon's domain is alive: a spot's life is full out to lifeFull of the way from a living domain's centre to its edge,",
                "then halves every lifeHalfStep, and is nothing past lifeCutoff. Each kind spawns at its wildShare of its chance where there is no life at all.").push("prey");
        PREY_RANGE = b.comment("Blocks round a player prey spawns land in (and the caps count).").defineInRange("spawnRange", 40, 16, 128);
        PREY_LIFE_FULL = b.comment("Share of a living domain's radius out to which life is full.").defineInRange("lifeFull", 0.7, 0.0, 2.0);
        PREY_LIFE_HALF = b.comment("Life halves every this much of the radius past lifeFull.").defineInRange("lifeHalfStep", 0.05, 0.001, 1.0);
        PREY_LIFE_CUTOFF = b.comment("Past this share of a living domain's radius there is no life.").defineInRange("lifeCutoff", 1.05, 0.0, 4.0);
        PREY_FIRST_HUNT = b.comment("A First (not an Elder or a Mourner) looks for prey to hunt about once in this many ticks (0: the First never hunt prey).").defineInRange("firstHuntInterval", 400, 0, 72000);
        SC_INTERVAL = b.comment("Scutter: ticks between spawn tries near each player in the End (0 turns them off).").defineInRange("scutterSpawnInterval", 400, 0, 72000);
        SC_CHANCE = b.comment("Scutter: chance each try spawns a group, at full life.").defineInRange("scutterSpawnChance", 0.35, 0.0, 1.0);
        SC_WILD = b.comment("Scutter: share of its spawn chance where there is no life (it is the hardy one).").defineInRange("scutterWildShare", 0.6, 0.0, 1.0);
        SC_CAP = b.comment("Scutter: most within spawnRange of a player before no more spawn.").defineInRange("scutterSpawnCap", 6, 0, 64);
        SC_GROUP = b.comment("Scutter: largest group that spawns together.").defineInRange("scutterGroup", 4, 1, 16);
        SC_BREED_CAP = b.comment("Scutter: no breeding with this many Scutters within 32 blocks.").defineInRange("scutterBreedCap", 12, 2, 64);
        SC_CURL_TICKS = b.comment("Scutter: ticks it stays rolled up after being hurt.").defineInRange("scutterCurlTicks", 80, 0, 1200);
        SC_CURL_DAMAGE = b.comment("Scutter: share of damage it takes while rolled up.").defineInRange("scutterCurlDamage", 0.4, 0.0, 1.0);
        SC_SCARE = b.comment("Scutter: blocks within which a player who is not sneaking, or a First, sends it scuttling away.").defineInRange("scutterScareRange", 6, 0, 32);
        SC_FORAGE = b.comment("Scutter: about once in this many ticks a resting Scutter stops to nose the dust.").defineInRange("scutterForageInterval", 160, 1, 72000);
        SC_LOVE_CHANCE = b.comment("Scutter: in love, about once in this many ticks it does its little courting dance (animation only).").defineInRange("scutterLoveDanceInterval", 60, 1, 72000);
        SC_LOVE_COOLDOWN = b.comment("Scutter: fewest ticks between two courting dances (the dance lasts 40, so less would cut it short).").defineInRange("scutterLoveDanceCooldown", 60, 40, 72000);
        MOTH_INTERVAL = b.comment("Chorus Moth: ticks between spawn tries near each player in the End (0 turns them off).").defineInRange("mothSpawnInterval", 300, 0, 72000);
        MOTH_CHANCE = b.comment("Chorus Moth: chance each try spawns a flutter, at full life.").defineInRange("mothSpawnChance", 0.35, 0.0, 1.0);
        MOTH_WILD = b.comment("Chorus Moth: share of its spawn chance where there is no life.").defineInRange("mothWildShare", 0.2, 0.0, 1.0);
        MOTH_CAP = b.comment("Chorus Moth: most within spawnRange of a player before no more spawn.").defineInRange("mothSpawnCap", 6, 0, 64);
        MOTH_GROUP = b.comment("Chorus Moth: largest flutter that spawns together.").defineInRange("mothGroup", 3, 1, 16);
        MOTH_FLOWER_RANGE = b.comment("Chorus Moth: blocks it looks for a chorus flower (or an End Rod) to settle on.").defineInRange("mothFlowerRange", 10, 0, 24);
        MOTH_PERCH_MIN = b.comment("Chorus Moth: fewest ticks it rests on a flower.").defineInRange("mothPerchMin", 100, 1, 12000);
        MOTH_PERCH_MAX = b.comment("Chorus Moth: most ticks it rests on a flower.").defineInRange("mothPerchMax", 300, 1, 12000);
        MOTH_POLLINATE = b.comment("Chorus Moth: chance each rest on a chorus flower makes the flower grow a step (as a random tick would).").defineInRange("mothPollinateChance", 0.25, 0.0, 1.0);
        MOTH_STARTLE_RANGE = b.comment("Chorus Moth: blocks within which a player startles a resting moth into flashing its eye spots (0: never).").defineInRange("mothStartleRange", 2.5, 0.0, 16.0);
        MOTH_STARTLE_COOLDOWN = b.comment("Chorus Moth: fewest ticks between two startles (the startle lasts 24).").defineInRange("mothStartleCooldown", 160, 24, 12000);
        MOTH_PUFF_DELAY = b.comment("Chorus Moth: ticks after it lands on a flower it pollinates that its dust puff plays (at least 17, the landing clip, so its wings are folded).").defineInRange("mothPuffDelay", 20, 17, 200);
        MOTH_CAVE_SETTLE = b.comment("Chorus Moth: in a Lantern Hollow it looks for a flower to rest on this many times less often than outside, so most are seen in the air.").defineInRange("mothCaveSettle", 5, 1, 100);
        MOTH_FLOOR_SEARCH = b.comment("Chorus Moth: blocks down it looks for a floor to flutter over when under a roof (a cave, a Lantern Hollow).").defineInRange("mothFloorSearch", 40, 1, 128);
        MOTH_CAVE_HEIGHT = b.comment("Chorus Moth: most blocks over the floor it flutters under a roof.").defineInRange("mothCaveHeight", 12, 1, 32);
        MOLE_INTERVAL = b.comment("Shardmole: ticks between spawn tries near each player in the End (0 turns them off).").defineInRange("shardmoleSpawnInterval", 600, 0, 72000);
        MOLE_CHANCE = b.comment("Shardmole: chance each try spawns one or two, at full life.").defineInRange("shardmoleSpawnChance", 0.3, 0.0, 1.0);
        MOLE_WILD = b.comment("Shardmole: share of its spawn chance where there is no life.").defineInRange("shardmoleWildShare", 0.4, 0.0, 1.0);
        MOLE_CAP = b.comment("Shardmole: most within spawnRange of a player before no more spawn.").defineInRange("shardmoleSpawnCap", 3, 0, 64);
        MOLE_GROUP = b.comment("Shardmole: largest group that spawns together.").defineInRange("shardmoleGroup", 2, 1, 16);
        MOLE_OBSIDIAN = b.comment("Shardmole: share of its spawn chance on the Obsidian Wastes, round the Shard Crowns (the Crystal Shelf is its home).").defineInRange("shardmoleObsidianShare", 0.5, 0.0, 1.0);
        MOLE_RANGE = b.comment("Shardmole: blocks within which a player who is not sneaking, or a First, makes it dig in.").defineInRange("shardmoleBurrowRange", 7, 0, 32);
        MOLE_EMERGE = b.comment("Shardmole: ticks with nothing near before it climbs back out.").defineInRange("shardmoleEmergeTicks", 120, 1, 12000);
        MOLE_DAMAGE = b.comment("Shardmole: share of damage it takes while dug in.").defineInRange("shardmoleBurrowedDamage", 0.25, 0.0, 1.0);
        b.pop();
        b.comment("Overcharge, more (T16): the shimmer and sparks of Overcharged gear, spent altars in points of interest, and the Golden Chorus Fruit.").push("overchargeMore");
        OCM_PARTICLES = b.comment("Chance a tick that an Overcharged item held in a hand throws off a spark (client).").defineInRange("heldParticleChance", 0.12, 0.0, 1.0);
        OCM_CITY = b.comment("Chance each vault room of an End City also holds a spent Void Altar beside its vault. 0 since the change plan (2026-12-21, Rowen: too many",
                "altars in cities): each city keeps just its one altar, which serves Overcharge once spent. Raise it for the old room altars (0.35).").defineInRange("cityAltarChance", 0.0, 0.0, 1.0);
        OCM_VILLAGE = b.comment("Chance a First well has a spent Void Altar in its court.").defineInRange("villageAltarChance", 0.5, 0.0, 1.0);
        OCM_RUIN = b.comment("Chance a Threshold Stronghold has a spent Void Altar in its storeroom.").defineInRange("ruinAltarChance", 1.0, 0.0, 1.0);
        OCM_SPIRE = b.comment("Whether the Eyrie Spire's forecourt holds a spent Void Altar.").define("spireAltar", true);
        OCM_BLINK = b.comment("Most blocks eating a Golden Chorus Fruit blinks you along your look (to the furthest clear spot short of a wall).").defineInRange("goldenBlinkDistance", 8.0, 0.0, 32.0);
        OCM_ABSORB_TICKS = b.comment("Ticks of Absorption from eating a Golden Chorus Fruit.").defineInRange("goldenAbsorptionTicks", 1200, 0, 72000);
        OCM_ABSORB_AMP = b.comment("Absorption amplifier from a Golden Chorus Fruit (0 = Absorption I).").defineInRange("goldenAbsorptionAmplifier", 0, 0, 9);
        OCM_COOLDOWN = b.comment("Ticks before another Golden Chorus Fruit can be eaten.").defineInRange("goldenCooldownTicks", 20, 0, 1200);
        OCM_SATURATION = b.comment("Extra saturation an Overcharged food gives when eaten (capped at the food level, as in vanilla).").defineInRange("foodExtraSaturation", 6.0, 0.0, 20.0);
        OCM_FOOD_EFFECT = b.comment("Bonus effect an Overcharged food gives when eaten (an effect id).").define("foodBonusEffect", "minecraft:regeneration");
        OCM_FOOD_TICKS = b.comment("Ticks of the Overcharged food's bonus effect.").defineInRange("foodBonusTicks", 200, 0, 72000);
        OCM_FOOD_AMP = b.comment("Amplifier of the Overcharged food's bonus effect (0 = level I).").defineInRange("foodBonusAmplifier", 0, 0, 9);
        OCM_POTION = b.comment("What overcharging a potion does: AMPLIFIER raises each effect's level by potionAmplifier; DURATION stretches each lasting effect by potionDurationFactor (instant effects get the level instead).")
                .defineEnum("potionBoost", PotionBoost.AMPLIFIER);
        OCM_POTION_AMP = b.comment("Levels an Overcharged potion's effects gain in AMPLIFIER mode.").defineInRange("potionAmplifier", 1, 1, 5);
        OCM_POTION_DUR = b.comment("Factor an Overcharged potion's lasting effects are stretched by in DURATION mode.").defineInRange("potionDurationFactor", 1.5, 1.0, 10.0);
        b.pop();

        b.comment("Potion of Ascent: a launch above the cloud layer and phantom wings.").push("ascent");
        ASCENT_DURATION = b.comment("Ticks a standard Potion of Ascent lasts; charges scale it (half, double, triple).").defineInRange("duration", 1800, 100, 72000);
        ASCENT_ABOVE = b.comment("Blocks above the cloud layer the drinker is launched to.").defineInRange("above", 40, 0, 256);
        ASCENT_CLOUD = b.comment("The cloud layer outside the End (vanilla's Overworld clouds sit at 192). The End uses the breath tide.")
                .defineInRange("cloudHeight", 192, 0, 2000);
        ASCENT_LIFT = b.comment("Strength of the launch, as a Levitation level (30 = about 30 blocks a second).").defineInRange("lift", 30, 1, 100);
        ASCENT_MAX_LAUNCH = b.comment("The launch gives up after this many ticks.").defineInRange("maxLaunchTicks", 400, 20, 2400);
        ASCENT_STALL = b.comment("The launch gives up after this many ticks without climbing (a roof overhead).").defineInRange("stallTicks", 20, 2, 200);
        ASCENT_GRACE = b.comment("Ticks a launch may wait for the player to start climbing (lag) before a stall counts.").defineInRange("graceTicks", 40, 0, 400);
        ASCENT_LANDING = b.comment("Most ticks of Slow Falling when Ascent ends in the air; it ends on touchdown.").defineInRange("landingTicks", 1200, 20, 12000);
        b.pop();

        b.comment("Ender Relays: generated drop points, one in and one out, no screen at the Relay.").push("relay");
        RELAY_COMMUNAL = b.comment("Relays inside a living domain share one communal pool (NO: every Relay is personal): PRESET (yes on private servers), YES or NO.")
                .defineEnum("communal", Choice.PRESET);
        RELAY_COMMUNAL_ITEMS = b.comment("Items a domain's communal Relay store holds, all kinds together (a Relay stores items, not stacks).").defineInRange("communalItems", 1728, 1, 1000000);
        RELAY_PERSONAL_ITEMS = b.comment("Items a player's own Relay store holds (the Relay panel beside their ender chest shows it).").defineInRange("personalItems", 1728, 1, 1000000);
        RELAY_EYRIE_CLEARANCE = b.comment("End blocks from a cluster's centre (the Eyrie) inside which no Relay shrine generates.").defineInRange("eyrieClearance", 256, 0, 100000);
        RELAY_SATELLITE_CLEARANCE = b.comment("End blocks from a satellite's point (its arrival room) inside which no Relay shrine generates: clear of the room, its arrival court and its waystones.")
                .defineInRange("satelliteClearance", 64, 0, 100000);
        BUNDLE_STACKS = b.comment("The Ender Bundle puts items into its owner's own Relay store only while it holds fewer than this many; it can always take out.")
                .defineInRange("bundleItems", 1152, 1, 1000000);
        BUNDLE_COOLDOWN = b.comment("Ticks between two uses of an Ender Bundle.").defineInRange("bundleCooldownTicks", 10, 0, 1200);
        b.pop();

        b.comment("The Lattice (docs/07): the trip a Sealed First Liquid opens, and the Cold Doorways. Distances are End blocks.",
                "The Lattice Gates were cut (their stones stand beside satellites' arrival rooms now: arrivalCourt).").push("latticeTravel");
        LATTICE_PORTAL_TICKS = b.comment("Ticks a player stands in a Cold Doorway (an Ancient City's First frame, a Dead Lattice room's door) before stepping through (creative: instant).").defineInRange("portalTicks", 20, 0, 200);
        LATTICE_HOLD = b.comment("Seconds a traveller hangs still under the constellations, once their game has loaded the Lattice, before the flight begins.")
                .defineInRange("holdSeconds", 2.0, 0.0, 60.0);
        LATTICE_FLIGHT_MIN = b.comment("Seconds the shortest flight through the Lattice lasts (a Sealed First Liquid drunk, a First well walked into).")
                .defineInRange("flightMinSeconds", 8.0, 1.0, 600.0);
        LATTICE_FLIGHT_PER_THOUSAND = b.comment("Seconds a flight gains for every 1,000 End blocks of the way.").defineInRange("flightSecondsPerThousand", 0.25, 0.0, 60.0);
        LATTICE_FLIGHT_MAX = b.comment("Seconds the longest flight lasts, however far the way.").defineInRange("flightMaxSeconds", 16.0, 1.0, 600.0);
        LATTICE_LEAVE_TICKS = b.comment("Ticks of crouching that take a traveller back out the way they came.").defineInRange("leaveTicks", 60, 1, 1200);
        SKY_BAND = b.comment("Constellations sit within this many degrees of the horizon.")
                .defineInRange("skyBand", 30.0, 0.0, 80.0);
        SKY_SIZE = b.comment("A constellation's radius is atan(skySize / apparent distance).").defineInRange("skySize", 1500.0, 1.0, 1000000.0);
        SKY_APPARENT = b.comment("True distance is divided by this to give apparent distance (the Lattice's secret scale).").defineInRange("skyApparent", 8.0, 1.0, 64.0);
        SKY_MIN_RADIUS = b.comment("Smallest constellation radius, degrees.").defineInRange("skyMinRadius", 1.2, 0.1, 45.0);
        SKY_MAX_RADIUS = b.comment("Largest constellation radius, degrees.").defineInRange("skyMaxRadius", 18.0, 0.1, 45.0);
        SKY_MIN_STARS = b.comment("Fewest stars in a Lattice figure that is not a gate (a gate's figure has 1 + its real links).").defineInRange("skyMinStars", 4, 1, 16);
        SKY_MAX_STARS = b.comment("Most stars in a Lattice figure that is not a gate (a gate's figure has 1 + its real links).").defineInRange("skyMaxStars", 7, 1, 16);
        SKY_MARKER_HEIGHT = b.comment("Height above the End's origin of what is above.").defineInRange("skyMarkerHeight", 60000.0, 1.0, 10000000.0);
        SKY_MARKER_SIZE = b.comment("Its size: angular radius is atan(skyMarkerSize / distance).").defineInRange("skyMarkerSize", 9000.0, 1.0, 10000000.0);
        SKY_MARKER_MIN = b.comment("Its smallest angular radius, degrees.").defineInRange("skyMarkerMin", 2.5, 0.1, 45.0);
        SKY_MARKER_MAX = b.comment("Its largest angular radius, degrees.").defineInRange("skyMarkerMax", 14.0, 0.1, 45.0);
        SKY_FIELD = b.comment("Faint fixed stars in the Lattice sky.").defineInRange("skyFieldStars", 900, 0, 5000);
        b.pop();
        b.comment("The Lattice shows the road (docs/07): passing wells, a glimpse of the far end, turning aside to a passing well.").push("latticeSky");
        LatticeSkyConfig.define(b); // wellRange, maxWells, glimpseRange, divertCone, divertsPerTrip, ...
        b.pop();

        b.comment("The First and their wells (docs/07).").push("first");
        OFFER_BOTTLE = b.comment("Chance a Bottle o' Enchanting brings First Liquid rather than nothing.").defineInRange("bottleChance", 0.25, 0.0, 1.0);
        FIRST_SCULK_GROUND = b.comment("Of the sculk a First leaves, the share that turns End Stone to Sculk rather than a vein.").defineInRange("sculkGroundShare", 0.3, 0.0, 1.0);
        SCULK_RECEDE = b.comment("Chance per random tick that a sculk vein inside a resummoned domain loses one face (the First Margin recedes; 1 = every tick).").defineInRange("sculkRecedeChance", 1.0, 0.0, 1.0);
        FIRST_REACH_SPEED = b.comment("Speed multiplier through the reach of a stride.").defineInRange("reachSpeed", 0.3, 0.01, 10.0);
        FIRST_FOLLOW_SPEED = b.comment("Speed multiplier as the body follows.").defineInRange("followSpeed", 2.4, 0.01, 10.0);
        FIRST_PHASE_RANGE = b.comment("A First hurt by a player phases up to this many blocks away.").defineInRange("phaseRange", 16, 2, 64);
        VILLAGE_MIN = b.comment("Fewest First at a well.").defineInRange("villageMin", 2, 0, 16);
        VILLAGE_MAX = b.comment("Most First at a well.").defineInRange("villageMax", 5, 0, 16);
        VILLAGE_CLEARANCE = b.comment("A well stands at least this many End blocks outside every domain (never inside or adjacent to one).").defineInRange("villageClearance", 256, 0, 100000);
        WELL_REFILL = b.comment("Ticks a drained well takes to fill again (one in-game day).").defineInRange("wellRefillTicks", 24000, 20, 1000000);
        WELL_DRAIN_MEMORY = b.comment("Ticks after which the First forget one draining.").defineInRange("drainMemoryTicks", 72000, 20, 10000000);
        WELL_INSISTENT = b.comment("Drainings remembered at once that make the First drift toward a nearby player.").defineInRange("insistentDrains", 2, 1, 100);
        WELL_SHRINK = b.comment("Drainings remembered at once from which each further draining costs the well one First for good.").defineInRange("shrinkDrains", 4, 1, 100);
        WELL_DRAIN_GENEROSITY = b.comment("Generosity lost for each draining remembered.").defineInRange("drainGenerosity", 0.15, 0.0, 1.0);
        SHRIEK_DARKNESS = b.comment("Ticks of Darkness the shriek gives an attacker.").defineInRange("shriekDarknessTicks", 200, 0, 12000);
        SHRIEK_DISTANCE = b.comment("The shriek phases an attacker about this far from the well.").defineInRange("shriekDistance", 32, 0, 256);
        CLOUD_RADIUS = b.comment("Radius of the thin cloud around a well.").defineInRange("cloudRadius", 5.0, 1.0, 32.0);
        STABLE_CHORUS_REACH = b.comment("Stabilised Chorus Fruit takes you up to this many blocks straight ahead.").defineInRange("stabilisedChorusReach", 8, 2, 64);
        CLOUD_BOTTLES = b.comment("Most bottles a well's cloud holds at once.").defineInRange("cloudBottles", 2, 0, 64);
        CLOUD_REGEN = b.comment("Ticks for a well's cloud to gather one bottle's worth again (half a day).").defineInRange("cloudRegenTicks", 12000, 1, 1000000);
        CLOUD_PASSES = b.comment("Passes of a glass bottle through the cloud to fill it.").defineInRange("cloudPasses", 8, 1, 1000);
        CLOUD_COOLDOWN = b.comment("Ticks between passes of a bottle through the cloud.").defineInRange("cloudCooldown", 20, 0, 1200);
        FIRST_DOMAIN_CHECK = b.comment("Ticks between a First checking it has not ended up inside an active domain.").defineInRange("domainCheckTicks", 100, 1, 24000);
        FIRST_CAUGHT = b.comment("Domain checks in a row a First can spend held inside an active domain (leashed, or with nowhere to go) before it becomes an Aberrant Enderman.").defineInRange("caughtChecks", 3, 1, 100);
        FIRST_ABERRANT_MOURN = b.comment("Ticks the First stand in silence on first seeing an Aberrant, before they hunt it.").defineInRange("aberrantMournTicks", 100, 0, 1200);
        FIRST_TEAR_PULL = b.comment("Chance that a First's wander heads to a Dimensional Tear in range instead of anywhere (0 turns the pull off).").defineInRange("tearPull", 0.3, 0.0, 1.0);
        FIRST_TEAR_RANGE = b.comment("Blocks within which a First notices a Dimensional Tear.").defineInRange("tearRange", 32, 1, 128);
        COLONY_DAYS = b.comment("Days (24000 ticks) after a domain dies before the First begin to colonise it.").defineInRange("colonyDays", 3, 0, 1000);
        COLONY_INTERVAL = b.comment("Ticks between colonist rolls per player standing in a dead domain.").defineInRange("colonyInterval", 2400, 20, 240000);
        COLONY_CHANCE = b.comment("Chance per roll that a colonist First arrives (0 turns colonising off).").defineInRange("colonyChance", 0.5, 0.0, 1.0);
        COLONY_CAP = b.comment("Most colonists around one spot; one more is allowed for each day past colonyDays, up to this.").defineInRange("colonyCap", 4, 0, 64);
        COLONY_RADIUS = b.comment("Radius around a player in which colonists are counted, and within which they arrive.").defineInRange("colonyRadius", 64, 8, 256);
        COLONY_DOMAIN_CAP = b.comment("Most colonists that ever arrive in one dead domain (until it is resummoned and dies again); one more per day past colonyDays, up to this.").defineInRange("colonyDomainCap", 16, 0, 1024);
        COLONY_MIN_DISTANCE = b.comment("Colonists arrive no nearer a player than this.").defineInRange("colonyMinDistance", 24, 0, 256);
        FIRST_WELL_RADIUS = b.comment("The First keep within this many blocks of their well.").defineInRange("wellRadius", 16, 2, 128);
        FIRST_SPAWN_SWEEP = b.comment("When a census finds no random spot for a new First, it looks for the nearest free one at most this many blocks out (once a census).").defineInRange("spawnSweep", 8, 3, 64);
        FIRST_REACH = b.comment("Ticks of the slow reach in each stretch-phase step.").defineInRange("reachTicks", 20, 1, 200);
        FIRST_FOLLOW = b.comment("Ticks of the body following fast in each step.").defineInRange("followTicks", 6, 1, 200);
        FIRST_STAND = b.comment("Average ticks a First stands considering between walks.").defineInRange("standTicks", 240, 1, 24000);
        FIRST_TRAIL = b.comment("Chance each moving tick that a First leaves sculk where it steps.").defineInRange("trailChance", 0.04, 0.0, 1.0);
        FIRST_OFFER_RADIUS = b.comment("A well answers only with a First this close.").defineInRange("offerRadius", 24, 1, 128);
        FIRST_BOTTLE_COOLDOWN = b.comment("Ticks a well refuses Bottles o' Enchanting after one has been answered with First Liquid (refused bottles float back): XP farms can't make First Liquid without limit. 0 turns it off.").defineInRange("bottleCooldownTicks", 24000, 0, 7200000);
        FIRST_MOURN = b.comment("Ticks the First stand mourning after an Echo Shard is offered.").defineInRange("mournTicks", 200, 1, 24000);
        OFFER_NOTHING = b.comment("Chance an accepted offering brings nothing back.").defineInRange("nothingChance", 0.05, 0.0, 1.0);
        OFFER_SOMETIMES = b.comment("Base chance of an offering's rarer answer.").defineInRange("sometimesChance", 0.2, 0.0, 1.0);
        OFFER_SWING = b.comment("How far generosity moves the rarer answer's chance.").defineInRange("generositySwing", 0.15, 0.0, 1.0);
        FIRST_NIGHT = b.comment("Generosity added at night (Overworld time).").defineInRange("nightGenerosity", 0.3, -1.0, 1.0);
        FIRST_MOON = b.comment("Generosity from the moon: full adds this much, new takes it away.").defineInRange("moonGenerosity", 0.2, 0.0, 1.0);
        WELLKEEPER_RADIUS = b.comment("A Wellkeeper keeps within this many blocks of its well.").defineInRange("wellkeeperRadius", 5, 1, 128);
        KEEPER_QUIET = b.comment("Ticks a well stays quiet (offerings float back) after its Wellkeeper dies or turns Aberrant, before another First takes the role.")
                .defineInRange("keeperQuietTicks", 24000, 0, 7200000);
        MOURNER_LEAD_RANGE = b.comment("With a Mourner this close, the other First wait for it to start the hunt of an Aberrant.").defineInRange("mournerLeadRange", 24, 0, 128);
        ELDER_MIN_POPULATION = b.comment("Only wells with at least this many First may have an Elder.").defineInRange("elderMinPopulation", 5, 1, 64);
        WAYFINDER_ESCORT = b.comment("Most ticks a Wayfinder spends walking a player to the next First well before it gives up and goes home.").defineInRange("wayfinderEscortTicks", 48000, 20, 1000000);
        GATHERER_RADIUS = b.comment("A Gatherer gathers stray XP orbs within this many blocks of its well.").defineInRange("gathererRadius", 32, 1, 128);
        GATHERER_ORB_AGE = b.comment("Ticks an XP orb must have lain before a Gatherer takes it as stray (orbs vanish at 6000).").defineInRange("gathererOrbAge", 2400, 0, 6000);
        CORAL_WELCOME = b.comment("Generosity bleached coral in a well adds while the First are pleased (a domain died; their space came back).").defineInRange("bleachedCoralGenerosity", 0.25, 0.0, 1.0);
        CORAL_WELCOME_TICKS = b.comment("Ticks the First stay pleased after bleached coral is offered.").defineInRange("bleachedCoralTicks", 12000, 0, 1000000);
        RECOIL_COOLING = b.comment("Generosity lost while the First are cool after recoiling from living coral or a Breathbloom.").defineInRange("recoilGenerosity", 0.4, 0.0, 2.0);
        RECOIL_TICKS = b.comment("Ticks a well stays cool after recoiling from living coral or a Breathbloom.").defineInRange("recoilTicks", 12000, 0, 1000000);
        ELDER_CHANCE = b.comment("Chance a well with enough First has an Elder.").defineInRange("elderChance", 0.4, 0.0, 1.0);
        ELDER_GENEROSITY = b.comment("Generosity an Elder adds to its well's offerings (one step kinder).").defineInRange("elderGenerosity", 0.3, 0.0, 2.0);
        TRINKET_GENEROSITY = b.comment("Generosity a First Trinket adds to the offerings of the player who carries it (anywhere in their inventory).")
                .defineInRange("trinketGenerosity", 0.5, 0.0, 2.0);
        SEALED_LIQUID_YIELD = b.comment("Bottles of First Liquid a Sealed First Liquid gives when unsealed (sneak-use; used on an End Respawn Anchor it charges it fully instead).")
                .defineInRange("sealedLiquidYield", 4, 1, 16);
        SEALED_DRINK_IGNORE = b.comment("A Sealed First Liquid drunk in the End with no star locked carries you through the Lattice to the nearest First well at least this many blocks away (so not the one you stand at).")
                .defineInRange("sealedDrinkIgnoreWithin", 128.0, 0.0, 100000.0);
        TRINKET_GIFTS = b.comment("What one of the First gives back for a First Trinket handed to it, id*count=weight (count optional, default 1).")
                .defineListAllowEmpty("trinketGifts", DEFAULT_TRINKET_GIFTS, () -> "minecraft:item=1", o -> o instanceof String s && s.contains("="));
        TRINKET_GIFT_COOLDOWN = b.comment("Ticks one of the First waits after taking a First Trinket before it takes another.")
                .defineInRange("trinketGiftCooldownTicks", 6000, 0, 10000000);
        b.pop();
        b.comment("The First's wells (1.0.0): each well of First Liquid is their portal; they live around it, raise cairns and totems,",
                "tend small crops, hold rites and hunt. Distances in blocks unless said.").push("firstWells");
        WELL_REGION = b.comment("At most one well per square region this many End blocks wide (whole chunks).").defineInRange("region", 256, 64, 100000);
        WELL_MARGIN = b.comment("Chunks at each region's far edges a well never takes (so wells stand at least this far apart).").defineInRange("margin", 6, 0, 1000);
        WELL_CHANCE = b.comment("Chance a region in the Wastes holds a well.").defineInRange("chance", 0.55, 0.0, 1.0);
        WELL_FEATURE_CLEARANCE = b.comment("Margin chorus and floating islets never generate within this many blocks of a well's Heart.")
                .defineInRange("featureClearance", 18, 0, 256);
        WELL_ISLET_Y = b.comment("Where a well's site has no ground, it stands on a small islet raised at this height.").defineInRange("isletY", 62, 0, 250);
        WELL_STARTERS = b.comment("Most cairns a new well starts with (one to this many; the first is its totem).").defineInRange("starterCairns", 3, 0, 8);
        WELL_FRAGMENTS = b.comment("Most weathered ruin fragments round a new well.").defineInRange("ruinFragments", 4, 0, 12);
        WELL_MARKERS = b.comment("Small markers a new well starts with besides its cairns (low stone piles, a bone-capped stone, an End Rod waymark),",
                "so even a lone well reads as lived in.").defineInRange("groundMarkers", 3, 0, 8);
        WELL_PATHS = b.comment("Whether a new well has worn footpaths from its rim out to its cairns and markers.").define("wornPaths", true);
        WELL_WAYFINDER_RANGE = b.comment("A Wayfinder (the First's, an End Rod on a Wayfinder stone, or a Drifting Ender Eye) points to the nearest well within this many End blocks.")
                .defineInRange("wayfinderRange", 4096, 0, 100000);
        WELL_LOCATE_FAR = b.comment("With no well within wayfinderRange, a Drifting Ender Eye and an unaimed Sealed First Liquid look on outward (in widening",
                "rings, seeded sites only) to this many End blocks, so the dragon's reward still finds the First from deep in a domain.",
                "The End Rod Wayfinder keeps the short range, but for the arrival court's own stone.").defineInRange("locateFar", 12288, 0, 100000);
        WELL_RETURN_DISTANCE = b.comment("A First idle farther than this from its well walks back to it.").defineInRange("returnDistance", 10, 2, 128);
        WELL_EDGE_INTERVAL = b.comment("Average ticks between a Wayfinder's walks to the edge of its well's ground, to look out toward the next well.").defineInRange("wayfinderEdgeTicks", 1200, 20, 240000);
        CAIRNS_ON = b.comment("Whether the First raise cairns and totems round their wells (off: never place a block).").define("cairns", true);
        CAIRN_RADIUS = b.comment("Cairns and totems are raised only within this many blocks of the well, on natural ground.").defineInRange("cairnRadius", 11, 3, 64);
        CAIRN_MAX = b.comment("Most cairns and totems round one well.").defineInRange("cairnMax", 7, 0, 64);
        WELL_PLOTS = b.comment("Plots a well has: seeded spots on its own generated ground, taken when the well is first seen, the only places",
                "the First raise a new cairn or plant a crop (never on ground a player set down later).").defineInRange("plots", 24, 0, 128);
        STACK_TRIES = b.comment("A cairn or totem whose next spot is blocked (or refused by a claim) this many times is left as it stands.").defineInRange("stackTries", 3, 1, 100);
        CAIRN_HEIGHT = b.comment("Height a cairn (or grave cairn) grows to.").defineInRange("cairnHeight", 4, 1, 16);
        TOTEM_HEIGHT = b.comment("Height a totem grows to.").defineInRange("totemHeight", 6, 1, 16);
        CAIRN_INTERVAL = b.comment("Average ticks between one First's building trips (gather a block, set it on a stack).").defineInRange("buildIntervalTicks", 2400, 20, 1000000);
        CAIRN_PER_DAY = b.comment("Most blocks the First of one well set in a day (24000 ticks): their cairns grow over days.").defineInRange("blocksPerDay", 4, 0, 1000);
        CROPS_ON = b.comment("Whether the First (a Mender first) plant and tend chorus round their wells.").define("crops", true);
        CROP_RADIUS = b.comment("Crops grow within this many blocks of the well.").defineInRange("cropRadius", 8, 3, 64);
        CROP_MAX = b.comment("Most crops round one well.").defineInRange("cropMax", 5, 0, 64);
        CROP_INTERVAL = b.comment("Average ticks between one First's visits to the crops.").defineInRange("cropIntervalTicks", 3000, 20, 1000000);
        CROP_HEIGHT = b.comment("A chorus crop taller than this is harvested (its fruit left on the ground) and planted again.").defineInRange("cropHeight", 3, 1, 16);
        RITES_ON = b.comment("Whether the First hold rites at a grown totem.").define("rites", true);
        RITE_INTERVAL = b.comment("Ticks between a well's rites (half a day).").defineInRange("riteIntervalTicks", 12000, 20, 10000000);
        RITE_TICKS = b.comment("Ticks a rite lasts before it brings something.").defineInRange("riteTicks", 160, 1, 6000);
        RITE_MIN_TOTEM = b.comment("A totem must stand at least this high for a rite.").defineInRange("riteMinTotem", 3, 1, 16);
        RITE_OUTPUTS = b.comment("What a rite brings, id=weight: an entity id is summoned, an item id is set down at the totem.")
                .defineListAllowEmpty("riteOutputs", DEFAULT_RITE_OUTPUTS, () -> "minecraft:item=1", o -> o instanceof String s && s.contains("="));
        HUNT_BEASTS = b.comment("Whether the First also hunt wild Breath Grazers and Void Drifters (never a baby, or one a player has named, leashed, ridden, "
                + "saddled, fed, bred, bucketed or owns).").define("huntBeasts", true);
        MOTE_EAT_INTERVAL = b.comment("Average ticks between a First looking for a Void Mote to eat.").defineInRange("moteEatIntervalTicks", 2400, 20, 1000000);
        MOTE_EAT_CHANCE = b.comment("Chance a First that sees a Void Mote nearby goes and eats it.").defineInRange("moteEatChance", 0.35, 0.0, 1.0);
        WellEntryConfig.define(b); // walking into a well (2026-12-20): entry, entrySinkTicks, entryCooldownTicks, ...
        b.pop();
        b.comment("Sculk in the First's places (T19): a well's Sculk Catalyst drinks the XP its First pour into the well, and a",
                "sculk shrieker near a well calls its Wellkeeper rather than a Warden.").push("sculk");
        VILLAGE_CATALYST = b.comment("Chance a new First well has a Sculk Catalyst set in its court.").defineInRange("villageCatalystChance", 1.0, 0.0, 1.0);
        CATALYST_RADIUS = b.comment("A Sculk Catalyst within this many blocks of a well blooms with the XP its First pour in (Gatherers' orbs, answered Bottles o' Enchanting).").defineInRange("catalystRadius", 12, 1, 32);
        CATALYST_PER_XP = b.comment("Sculk charge a catalyst takes for each XP point poured into the well (a mob's death gives its XP, as vanilla).").defineInRange("catalystChargePerXp", 1.0, 0.0, 10.0);
        CATALYST_OFFERING = b.comment("Sculk charge an answered Bottle o' Enchanting gives the well's catalyst.").defineInRange("catalystOfferingCharge", 8, 0, 1000);
        CATALYST_MAX = b.comment("Most sculk charge one pour gives a catalyst.").defineInRange("catalystMaxCharge", 200, 1, 1000);
        SHRIEK_CALL_RADIUS = b.comment("A sculk shrieker within this many blocks of a well calls its Wellkeeper when it shrieks (0: never).").defineInRange("shriekCallRadius", 24, 0, 64);
        SHRIEK_CALL_COOLDOWN = b.comment("Ticks before the same well's Wellkeeper answers another shriek.").defineInRange("shriekCallCooldown", 400, 0, 72000);
        SHRIEK_CALL_WATCH = b.comment("Ticks a called Wellkeeper stands and watches whoever set the shrieker off.").defineInRange("shriekCallWatchTicks", 100, 0, 1200);
        b.pop();
        b.comment("End Respawn Anchor (docs/08)").push("anchor");
        ANCHOR_MAX = b.comment("Most charges an anchor holds.").defineInRange("maxCharges", 4, 1, 4);
        ANCHOR_DEATH = b.comment("Charges one death spends to bring your items back (an anchor with fewer left still does it, and is empty after).").defineInRange("chargesPerDeath", 1, 1, 4);
        ANCHOR_XP = b.comment("Experience points a sneaking empty-handed use pours in for one charge.").defineInRange("xpPerCharge", 100, 1, 100000);
        ANCHOR_MOTES = b.comment("Bottles of First Liquid for one charge (the low-efficiency fuel; sculk is one block a charge).").defineInRange("liquidPerCharge", 4, 1, 4);
        ANCHOR_VILLAGE = b.comment("Chance a First well has an anchor at its edge.").defineInRange("villageChance", 0.35, 0.0, 1.0);
        b.pop();
        b.comment("The biome layer (docs/11, V1-D): biomes by seeded noise and rules, fixed at world gen. End Wastes is the default;",
                "the First Margin round the First's sites, Chorus Grove, Crystal Shelf and Void Kelp Forest patches anywhere past the Eyrie's clearing",
                "(alive or quiet by the live life value, never by placement). Changing any of these seams existing worlds.")
                .push("biomes");
        BIOME_MARGIN = b.comment("Radius of the First Margin round a First site, End blocks.").defineInRange("firstMarginRadius", 112, 0, 4096);
        MARGIN_WOBBLE = b.comment("How ragged the First Margin's edge is, as a share of its radius.").defineInRange("firstMarginWobble", 0.3, 0.0, 0.9);
        BIOME_EYRIE_CLEAR = b.comment("Round every Eyrie (a cluster's centre) the biome stays End Wastes, the vanilla look: radius in End blocks.").defineInRange("eyrieWastesRadius", 128, 0, 4096);
        GROVE_SCALE = b.comment("Rough size of a Chorus Grove pocket, End blocks (the pocket noise's grid).").defineInRange("grovePocketScale", 224, 16, 4096);
        GROVE_COVER = b.comment("Share of the land (past the Eyrie's clearing and the Margins) in Chorus Grove pockets, the same in a domain and out past it",
                "(Dec 21: biomes anywhere; a pocket's look follows the live life value).")
                .defineInRange("groveCover", io.github.rowena151.endoverhaul.lattice.EndZones.GROVE_COVER_DEFAULT, 0.0, 0.95);
        SHELF_SCALE = b.comment("Rough size of a Crystal Shelf patch, End blocks.").defineInRange("shelfPatchScale", 320, 16, 4096);
        SHELF_COVER = b.comment("Share of the land (past the Eyrie's clearing, Margins, Grove pockets, Ribbons, Inverted Shelf and Fen patches) in Crystal Shelf patches,",
                "the same in a domain and out past it.").defineInRange("shelfCover", io.github.rowena151.endoverhaul.lattice.EndZones.SHELF_COVER_DEFAULT, 0.0, 0.95);
        KELP_SCALE = b.comment("Rough size of a Void Kelp Forest patch, End blocks.").defineInRange("kelpPatchScale", 384, 16, 4096);
        KELP_COVER = b.comment("Share of the land left after the Crystal Shelf in Void Kelp Forest patches, the same in a domain and out past it.")
                .defineInRange("kelpCover", io.github.rowena151.endoverhaul.lattice.EndZones.KELP_COVER_DEFAULT, 0.0, 0.95);
        QUIET_GROVE_SPAWNS = b.comment("Share of the Chorus Grove's own creatures (Vaulters, wild Brewers) that still spawn where its dragon is slain (life 0); full life spawns them all.").defineInRange("quietGroveSpawnShare", 0.3, 0.0, 1.0);
        GROVE_FOG = b.comment("How far you can see down among the chorus of a Chorus Grove, blocks (reduced visibility). It thins to nothing groveHazeClear blocks above the ground.").defineInRange("groveHazeDistance", 128, 8, 1024);
        GROVE_CLEAR = b.comment("Blocks above the ground beneath you at which the Chorus Grove haze is gone.").defineInRange("groveHazeClear", 24, 1, 256);
        GROVE_EASE = b.comment("Seconds the Chorus Grove haze takes to settle as you climb, drop or fly off an island's edge (eased every frame).").defineInRange("groveHazeEaseSeconds", 2.5, 0.0, 30.0);
        GROVE_SPREAD = b.comment("The haze looks for ground this many blocks round you as well as under you, so it thins gradually as you leave an island's edge.").defineInRange("groveHazeSpread", 8.0, 0.0, 64.0);
        b.pop();
        b.comment("Crystal Shelf (docs/11): crystal spires and low-gravity pockets, bounded fields around Drift Crystals, never in a domain").push("shelf");
        SHELF_RADIUS = b.comment("Radius of a Drift Crystal's low-gravity field, blocks.").defineInRange("fieldRadius", 12, 1, 48);
        SHELF_GRAVITY = b.comment("Gravity inside a field, as a fraction of normal (0.25: a quarter).").defineInRange("fieldGravity", 0.25, 0.05, 1.0);
        SHELF_HEART_CRYSTALS = b.comment("Placed Drift Crystals one placed Dragon Heart powers (the nearest to it); 0 turns player-made fields off.").defineInRange("heartCrystals", 3, 0, 32);
        SHELF_HEART_SCALE = b.comment("A Heart-powered crystal's field radius, as a fraction of fieldRadius.").defineInRange("heartFieldScale", 0.5, 0.1, 1.0);
        SHELF_DRIFT_CHANCE = b.comment("Chance a Shelf chunk with spires crowns one with a Drift Crystal.").defineInRange("driftChance", 0.1, 0.0, 1.0);
        SHELF_SPIRES = b.comment("Most crystal clusters a Shelf chunk tries to grow (their shape: openLand.shelf).").defineInRange("spiresPerChunk", 2, 0, 16);
        SHELF_SMALL_ISLAND = b.comment("A Shelf island with at most this many land columns in a chunk (of 256) counts as small and is crusted most heavily (world gen).").defineInRange("smallIslandColumns", 110, 0, 256);
        SHELF_CRUST_SMALL = b.comment("Share of a small Shelf island's top that is crusted with Shelf Crystal (world gen).").defineInRange("crustShareSmall", 0.3, 0.0, 1.0);
        SHELF_CRUST_LARGE = b.comment("Share of the top crusted where a whole chunk is Shelf land; chunks between ease from the small share to this.").defineInRange("crustShareLarge", 0.12, 0.0, 1.0);
        SHELF_HANG_CHANCE = b.comment("Chance a Shelf island column grows a tooth of Shelf Crystal from its underside (doubled on a small island; world gen).").defineInRange("hangChance", 0.12, 0.0, 0.5);
        SHELF_BUD_GROWTH = b.comment("Chance per random tick that a Shelf Crystal Bud inside a natural Drift field grows a stage (outside one it never grows).").defineInRange("budGrowthChance", 0.2, 0.0, 1.0);
        SHELF_BUD_CHANCE = b.comment("Chance each open face of a crystal spire gets a Shelf Crystal Bud (world gen).").defineInRange("budChance", 0.04, 0.0, 1.0);
        SHELF_CLUSTER_DROPS = b.comment("Shelf Crystal blocks a full Shelf Crystal Cluster drops when mined without Silk Touch.").defineInRange("clusterDrops", 1, 0, 64);
        SHELF_SUSPENDED_CLUSTERS = b.comment("Loose clusters of Suspended End Stone hung in each natural Drift field (world gen).").defineInRange("suspendedClusters", 4, 0, 32);
        SHELF_PROJECTILE_GRAVITY = b.comment("Gravity of arrows and thrown items (snowballs, eggs, pearls, potions, bottles) inside a field, as a fraction of their normal (1 turns it off).")
                .defineInRange("projectileGravityScale", 0.25, 0.0, 1.0);
        SHELF_PROJECTILE_CHECK = b.comment("Ticks between field checks for one arrow or thrown item in flight.").defineInRange("projectileCheckTicks", 4, 1, 40);
        SHELF_FUEL_MAX = b.comment("Most XP points a placed Drift Crystal stores to hold its field outside a Dragon Heart's zone (crouch-use with an empty hand feeds it).").defineInRange("placedMaxStoredXp", 1000, 1, 1000000);
        SHELF_FUEL_DRAIN = b.comment("Ticks of field outside a Heart's zone that use up one XP point a placed Drift Crystal stores (0: free; a redstone signal stops the drain).").defineInRange("placedDrainTicks", 100, 0, 72000);
        SHELF_FUEL_FEED = b.comment("XP levels one crouch-use with an empty hand feeds a placed Drift Crystal.").defineInRange("placedFeedLevels", 1, 1, 100);
        SHELF_END_CRYSTAL_RANGE = b.comment("Blocks from a placed Drift Crystal within which a player-placed End Crystal powers its field for free, for as long as it stands (as a Dragon Heart does); 0 turns that off.").defineInRange("endCrystalRange", 4.0, 0.0, 16.0);
        b.pop();
        b.comment("Void Motes (bestiary sphere 1): drifting lights that mark First territory").push("motes");
        MOTE_INTERVAL = b.comment("Ticks between mote spawn attempts per player in the End.").defineInRange("spawnInterval", 60, 1, 72000);
        MOTE_CAP = b.comment("Most motes within capRadius of a Void Well (0 turns spawning off).").defineInRange("cap", 8, 0, 64);
        MOTE_CAP_RADIUS = b.comment("Radius round a Void Well, blocks, within which motes count toward its cap.").defineInRange("capRadius", 32, 4, 128);
        MOTE_RANGE = b.comment("Blocks from a player within which a Void Well can gather motes.").defineInRange("spawnRange", 48, 8, 128);
        MOTE_LIFETIME = b.comment("Ticks a mote drifts before it fades (unless bottled).").defineInRange("lifetime", 6000, 200, 240000);
        MOTE_ROAM = b.comment("How far a mote drifts from where it appeared, blocks.").defineInRange("roam", 6.0, 1.0, 32.0);
        MOTE_GENEROSITY = b.comment("Generosity a mote released by a well adds to its offerings while the First are receptive.").defineInRange("releaseGenerosity", 0.25, 0.0, 1.0);
        MOTE_RECEPTIVE = b.comment("Ticks the First stay receptive after a mote is released by their well.").defineInRange("receptiveTicks", 2400, 0, 72000);
        MOTE_SENSE = b.comment("Blocks a shaken Bottled Void Mote can sense the nearest Void Well.").defineInRange("senseRange", 256, 16, 1024);
        MOTE_RELEASE_RANGE = b.comment("Blocks from a Void Well within which a released mote makes its First receptive.").defineInRange("releaseRange", 16, 1, 64);
        MOTE_SHAKE_COOLDOWN = b.comment("Ticks between shakes of a Bottled Void Mote.").defineInRange("shakeCooldown", 20, 0, 1200);
        b.pop();
        b.comment("The Hollow (bestiary sphere 1): a First that lost its well, fading").push("hollow");
        HOLLOW_INTERVAL = b.comment("Ticks between Hollow spawn rolls per player in the End.").defineInRange("spawnInterval", 1200, 20, 72000);
        HOLLOW_CHANCE = b.comment("Chance per roll that a Hollow drifts in near a player in the Wastes (0 turns them off).").defineInRange("spawnChance", 0.05, 0.0, 1.0);
        HOLLOW_AFTER_CHANCE = b.comment("The same chance in a domain whose dragon died within afterKillDays: what it held is coming loose.").defineInRange("afterKillChance", 0.25, 0.0, 1.0);
        HOLLOW_AFTER_DAYS = b.comment("Game days after a dragon's death in which Hollows are that much likelier in its domain (0: never).").defineInRange("afterKillDays", 3.0, 0.0, 365.0);
        HOLLOW_DEEP = b.comment("Below this y one needs no open sky over it, while a dead domain still shows its cost: it drifts past in the deep (-64: never).").defineInRange("deepBelow", 8, -64, 320);
        HOLLOW_WELL_DISTANCE = b.comment("Hollows appear only this many blocks or more from any Void Well (wells in chunks not loaded are not seen).").defineInRange("wellDistance", 96, 0, 512);
        HOLLOW_FADE = b.comment("Ticks a Hollow takes to fade from whole to gone.").defineInRange("fadeTicks", 12000, 200, 240000);
        HOLLOW_WINDOW = b.comment("Ticks a released Bottled Void Mote steadies a Hollow (it fades back, slowly, meanwhile).").defineInRange("steadyTicks", 1200, 20, 72000);
        HOLLOW_STEADY_RANGE = b.comment("Blocks from a released Bottled Void Mote within which a Hollow is steadied.").defineInRange("steadyRange", 16, 1, 64);
        HOLLOW_RESTORE = b.comment("Blocks from a Void Well at which a steadied Hollow becomes a First again.").defineInRange("restoreRange", 4, 1, 16);
        HOLLOW_WITNESS = b.comment("A player within this many blocks when a Hollow fades is left an Echo Shard.").defineInRange("witnessRange", 32, 1, 128);
        HOLLOW_DRIFT = b.comment("Blocks per tick a Hollow drifts on its own.").defineInRange("driftSpeed", 0.04, 0.0, 1.0);
        HOLLOW_FOLLOW = b.comment("Blocks per tick a steadied Hollow follows the player who freed the mote.").defineInRange("followSpeed", 0.12, 0.0, 1.0);
        b.pop();
        b.comment("The Peeled (bestiary sphere 2): Endermen unwinding toward the First, far out in the Wastes").push("peeled");
        PEELED_INTERVAL = b.comment("Ticks between Peeled spawn rolls per player in the End.").defineInRange("spawnInterval", 1200, 20, 72000);
        PEELED_CHANCE = b.comment("Chance per roll that a Peeled appears near a player deep in the Wastes (0 turns them off).").defineInRange("spawnChance", 0.12, 0.0, 1.0);
        PEELED_DOMAIN_CHANCE = b.comment("Chance per roll that a Peeled appears when the spot picked is inside a dragon domain: rarer than the Wastes (0 keeps them out).").defineInRange("domainSpawnChance", 0.02, 0.0, 1.0);
        PEELED_OVERWORLD = b.comment("Chance that a natural Overworld Enderman spawn is a Peeled instead (0 turns it off).").defineInRange("overworldChance", 0.02, 0.0, 1.0);
        PEELED_STARE = b.comment("Ticks a player must hold a Peeled's eyes before it notices and looks back.").defineInRange("stareTicks", 60, 1, 1200);
        PEELED_LOOK_BACK = b.comment("Ticks a Peeled holds the look back, frozen, before it attacks.").defineInRange("lookBackTicks", 30, 0, 400);
        PEELED_AWAY = b.comment("Peeled appear only this many blocks or more from any Void Well (in the Wastes and, rarely, in domains).").defineInRange("wellDistance", 128, 0, 512);
        PEELED_ALONE = b.comment("No Peeled appears within this many blocks of another.").defineInRange("aloneRadius", 96, 0, 512);
        PEELED_WELL_RANGE = b.comment("Blocks from a First well at which a leashed Peeled steps in.").defineInRange("wellRange", 3, 1, 16);
        PEELED_SUPERCHARGE = b.comment("Ticks a well stays supercharged after a Peeled steps in.").defineInRange("superchargeTicks", 6000, 20, 240000);
        PEELED_OVERFLOW = b.comment("Bottles of First Liquid a supercharged well gives without emptying.").defineInRange("overflowBottles", 6, 1, 64);
        PEELED_VILLAGE_CAP = b.comment("A well's ceiling for First that step out of it after a Peeled steps in (docs/19). At this many First the well still supercharges but no First comes out. A restored Hollow is always taken in.").defineInRange("villageCap", 8, 0, 64);
        PEELED_STEP_OUT = b.comment("Ticks between a Peeled stepping into the well and the full First stepping out of it.").defineInRange("stepOutTicks", 60, 0, 1200);
        b.pop();
        b.comment("Pinstone (docs/19): rock mined under domain islands; nothing teleports near a block of it").push("pinstone");
        PIN_RADIUS = b.comment("Blocks round a Pinstone block within which nothing teleports, in or out (a redstone signal turns a block's field off).").defineInRange("radius", 6, 0, 32);
        PIN_TRIES = b.comment("Spots in each chunk's cave band tried for a Pinstone vein (world gen; each try then rolls the chance for where it is).").defineInRange("veinTries", 4, 0, 64);
        PIN_CENTRE = b.comment("Chance per try that a vein sets at a domain's centre (its dragon's own island; world gen).").defineInRange("chanceCentre", 0.5, 0.0, 1.0);
        PIN_EDGE = b.comment("Chance per try at a domain's edge (it falls off evenly from the centre; world gen).").defineInRange("chanceEdge", 0.08, 0.0, 1.0);
        PIN_WASTES = b.comment("Chance per try in the Wastes outside any domain; none at all in the deep Wastes (world gen).").defineInRange("chanceWastes", 0.01, 0.0, 1.0);
        PIN_VEIN_MIN = b.comment("Fewest blocks in a Pinstone vein (world gen).").defineInRange("veinMin", 3, 1, 64);
        PIN_VEIN_MAX = b.comment("Most blocks in a Pinstone vein (world gen).").defineInRange("veinMax", 9, 1, 64);
        PIN_FIRST_CHECK = b.comment("Ticks between a First's checks for a Pinstone field round it (it leaves one by the shortest way).").defineInRange("firstCheckTicks", 10, 1, 200);
        PIN_HIVE_SLOWDOWN = b.comment("A Chorus Crawler hive inside a Pinstone field works this many times slower.").defineInRange("hiveSlowdown", 2, 1, 16);
        b.pop();
        b.comment("The Custodian (docs/19): a First its Domain End City set rigid. One in each Domain City's tallest tower; slow and armoured while watched, it blinks and opens when not").push("custodian");
        CUSTODIAN_ON = b.comment("Whether a Domain End City's top vault is kept by a Custodian (world gen; off, the top vault waits on its shulkers as before).").define("enabled", true);
        CUSTODIAN_HEALTH = b.comment("Its health. Not a boss: no bar, no phases.").defineInRange("health", 80.0, 1.0, 1024.0);
        CUSTODIAN_SPEED = b.comment("Its walking speed (movement speed attribute) when nobody is watching it.").defineInRange("speed", 0.28, 0.0, 2.0);
        CUSTODIAN_WATCHED_SPEED = b.comment("Its speed while watched, as a share of its walking speed: the slow walk.").defineInRange("watchedSpeed", 0.35, 0.0, 1.0);
        CUSTODIAN_WATCH_RANGE = b.comment("Blocks within which a player's crosshair on it (with a clear line) counts as watching it.").defineInRange("watchRange", 32, 1, 128);
        CUSTODIAN_SHUT_DAMAGE = b.comment("Share of damage it takes while its plates are shut (watched, Pinned, or healing); open after a blink it takes it all.").defineInRange("shutDamage", 0.3, 0.0, 1.0);
        CUSTODIAN_DAMAGE = b.comment("Damage of a hit from its slab arm.").defineInRange("attackDamage", 11.0, 0.0, 200.0);
        CUSTODIAN_KNOCKBACK = b.comment("How far its slab throws you back (its attack knockback attribute, capped at 5).").defineInRange("knockback", 1.4, 0.0, 5.0);
        CUSTODIAN_SWING = b.comment("Ticks its slab is raised before the blow lands, on whoever is still in reach.").defineInRange("swingWindup", 16, 0, 100);
        CUSTODIAN_REACH = b.comment("Blocks its slab reaches (arm's length).").defineInRange("reach", 3.0, 1.0, 8.0);
        CUSTODIAN_ATTACK_COOLDOWN = b.comment("Ticks between its swings.").defineInRange("attackCooldownTicks", 30, 1, 400);
        CUSTODIAN_WINDUP = b.comment("Ticks of violet light leaking from its plates before it blinks (looking back at it in time stops the blink).").defineInRange("blinkWindupTicks", 8, 0, 100);
        CUSTODIAN_OPEN = b.comment("Ticks its plates stand open after it lands from a blink (it takes full damage), before they shut and it swings.").defineInRange("openTicks", 30, 1, 400);
        CUSTODIAN_BLINK_COOLDOWN = b.comment("Fewest ticks between two blinks.").defineInRange("blinkCooldownTicks", 60, 0, 1200);
        CUSTODIAN_BLINK_MIN = b.comment("It blinks only to a target at least this many blocks away; nearer, it walks.").defineInRange("blinkMinDistance", 3.5, 0.0, 32.0);
        CUSTODIAN_HOME_RADIUS = b.comment("Blocks round the top vault, across, that are its floors.").defineInRange("homeRadius", 11, 2, 64);
        CUSTODIAN_HOME_BELOW = b.comment("Blocks below the top vault that are still its floors (the tower's upper floors).").defineInRange("homeBelow", 14, 0, 128);
        CUSTODIAN_HOME_ABOVE = b.comment("Blocks above the top vault that are still its floors.").defineInRange("homeAbove", 8, 0, 64);
        CUSTODIAN_TOWER_DEPTH = b.comment("Blocks below the top vault that are its tower: opening anything there angers it.").defineInRange("towerDepth", 48, 0, 256);
        CUSTODIAN_LEASH = b.comment("Blocks past its floors it follows anyone before it lets them go and goes back (it never leaves the city).").defineInRange("leashMargin", 4, 0, 64);
        CUSTODIAN_HEAL = b.comment("Health a second it heals while whoever hurts it is off its floors or out of its reach (its plates stay shut).").defineInRange("healPerSecond", 4.0, 0.0, 100.0);
        CUSTODIAN_REACH_CHECK = b.comment("Ticks between its checks that it can still reach whoever is hurting it.").defineInRange("reachCheckTicks", 20, 1, 400);
        CUSTODIAN_CHECK = b.comment("Ticks between its slower checks: Endermen on its floor, and how far its city's decay has come.").defineInRange("checkTicks", 20, 1, 1200);
        CUSTODIAN_TEND = b.comment("Ticks between its stops on its round (the top vault, a window, fallen purpur put back).").defineInRange("roundTicks", 240, 20, 12000);
        CUSTODIAN_TEND_VOLUME = b.comment("How loud it is as it presses a piece back into a wall: heard 16 blocks off at 1, 32 at 2 (0: silent).").defineInRange("tendVolume", 2.0, 0.0, 8.0);
        CUSTODIAN_XP = b.comment("XP it drops. It drops nothing else.").defineInRange("xp", 40, 0, 10000);
        CUSTODIAN_ANY_WATCHER = b.comment("Whether any player's crosshair keeps its plates shut (the old rule: in a group it almost never opens). Off: only the player it",
                "is after holds it shut by watching, so one player can bait a blink while another strikes its open plates.").define("anyWatcherShuts", false);
        CUSTODIAN_PER_FIGHTER = b.comment("Co-op: its health is multiplied by 1 + this x (players - 1), counting the players on its floors when it turns on someone",
                "and anyone who hurts it later (it keeps its share of health; the count resets only once it is whole again with nobody to keep). 0: no scaling.")
                .defineInRange("healthPerFighter", 0.5, 0.0, 4.0);
        CUSTODIAN_MAX_FIGHTERS = b.comment("Most players its co-op health counts.").defineInRange("maxFighters", 4, 1, 32);
        b.pop();
        b.comment("A First visiting the Overworld (docs/07): a lone pilgrim, at night, near an Ancient City, a lit Threshold Stronghold portal or an Ender Relay").push("firstVisits");
        VISITS_ON = b.comment("Whether the First ever visit the Overworld.").define("enabled", true);
        VISITS_ROLL = b.comment("Ticks between visit rolls per player in the Overworld.").defineInRange("rollTicks", 6000, 20, 240000);
        VISITS_CHANCE = b.comment("Chance per roll that a First comes, when the player is near somewhere it would come to at night (0 turns visits off).").defineInRange("chance", 0.04, 0.0, 1.0);
        VISITS_CITY_RANGE = b.comment("Blocks (across) from an Ancient City's middle within which a First may come.").defineInRange("cityRange", 96, 0, 512);
        VISITS_PORTAL_RANGE = b.comment("Blocks (across) from a lit Threshold Stronghold portal within which a First may come.").defineInRange("portalRange", 64, 0, 512);
        VISITS_RELAY_RANGE = b.comment("Blocks from an Ender Relay (in loaded chunks) within which a First may come.").defineInRange("relayRange", 48, 0, 256);
        VISITS_ALONE = b.comment("No First comes within this many blocks of another visitor.").defineInRange("aloneRadius", 128, 0, 512);
        VISITS_MIN_DIST = b.comment("Fewest blocks from the player a visitor appears.").defineInRange("minDistance", 16, 4, 128);
        VISITS_MAX_DIST = b.comment("Most blocks from the player a visitor appears.").defineInRange("maxDistance", 32, 4, 128);
        VISITS_STAY = b.comment("Ticks a visitor stays before it fades (a Minecraft day is 24000); it fades at sunrise too if it stands under the sky.").defineInRange("stayTicks", 24000, 200, 240000);
        VISITS_FADE = b.comment("Ticks a visitor takes to fade, leaving an Echo Shard and a little sculk.").defineInRange("fadeTicks", 100, 1, 1200);
        VISITS_WALK_SPEED = b.comment("A visitor's walking pace, as a share of a First's.").defineInRange("walkSpeed", 0.6, 0.05, 2.0);
        VISITS_SCULK_RANGE = b.comment("Blocks round a visitor it looks for sculk to walk to (0: it only walks toward the place it came to).").defineInRange("sculkRange", 8, 0, 16);
        VISITS_ARRIVE = b.comment("Blocks from where it walks to at which a visitor stops and stays.").defineInRange("arriveDistance", 4, 1, 32);
        VISITS_GAZE_EVERY = b.comment("Average ticks between a visitor's stops to look at the sky.").defineInRange("gazeEvery", 400, 20, 24000);
        VISITS_GAZE_TICKS = b.comment("Ticks a visitor stands looking at the sky.").defineInRange("gazeTicks", 100, 10, 2400);
        VISITS_PATCH_RADIUS = b.comment("Radius of the sculk patch a faded visitor leaves (0: just the block it stood on).").defineInRange("sculkPatchRadius", 2, 0, 6);
        VISITS_PATCH_SHARE = b.comment("Share of the ground in that radius (beyond the middle) that turns to sculk.").defineInRange("sculkPatchShare", 0.5, 0.0, 1.0);
        VISITS_DESPAWN = b.comment("Blocks from the nearest player beyond which a visitor (not name-tagged) may despawn; the vanilla 128-block cut still applies.").defineInRange("despawnDistance", 96, 16, 512);
        b.pop();
        b.comment("The Dragonwing Elytra (docs/05): an elytra lined with two Wing Membranes that Chain Posts don't hold").push("dragonwing");
        DRAGONWING_DURABILITY = b.comment("Its durability (an elytra's is 432).").defineInRange("durability", 864, 1, 100000);
        DRAGONWING_BURN = b.comment("How many times faster it wears while gliding inside a living domain.").defineInRange("domainBurn", 4, 1, 20);
        DRAGONWING_MEMBRANE = b.comment("Share of its durability one Wing Membrane mends on an anvil.").defineInRange("membraneRepair", 0.5, 0.0, 1.0);
        DRAGONWING_SCALE = b.comment("Share of its durability one Dragon Scale mends on an anvil.").defineInRange("scaleRepair", 0.25, 0.0, 1.0);
        b.pop();
        b.comment("The Anchored upgrade (docs/10): items the End can't take").push("anchored");
        ANCHORED_LIFE = b.comment("Ticks of life an Anchored item in the End is given each time its life runs out (so it never despawns there).").defineInRange("extraLife", 6000, 20, 30000);
        ANCHORED_RISE = b.comment("Blocks per tick an Anchored item rises through void tears.").defineInRange("riseSpeed", 0.06, 0.0, 1.0);
        ANCHORED_DRAG = b.comment("Horizontal speed kept each tick while it rises through the tears.").defineInRange("drag", 0.9, 0.0, 1.0);
        b.pop();
        b.comment("Shellless Shulkers (bestiary sphere 3): what a shulker becomes when it sheds its shell").push("shellless");
        SHELLLESS_FROM_SHED = b.comment("A shulker that sheds leaves a Shellless Shulker behind (off: only its shell, if that comes off whole).").define("fromShed", true);
        SHELLLESS_SHELL_CHANCE = b.comment("Chance a shell comes off whole: when a shulker sheds, and for each Shulker Shell a Decaying City's cracked shulker would drop (0 none, 1 every one).")
                .defineInRange("shellChance", 0.25, 0.0, 1.0);
        SHELLLESS_SPEED = b.comment("Shellless Shulker: movement speed. Blocks a second grow with its square: 0.21 wanders at about 1.5 and chases at about 3 (a player walks at 4.3).")
                .defineInRange("movementSpeed", 0.21, 0.0, 2.0);
        SHELLLESS_WASTES_CHANCE = b.comment("Chance per Destabilisation check that an unnamed shulker out in the Wastes, outside every domain and every Heart's zone, sheds (0 turns it off; farms in the Wastes shed too).")
                .defineInRange("wastesShedChance", 0.0005, 0.0, 1.0);
        SHULKER_MISS = b.comment("Chance a bullet from an unnamed shulker in the End, outside every living domain and every Heart's zone, loses its lock and falls away (0 turns it off).")
                .defineInRange("missChance", 0.35, 0.0, 1.0);
        DECAYING_SHELLLESS = b.comment("Chance each shulker a Decaying City generates with has already shed: a Shellless Shulker in its place. The rest keep a cracked shell.")
                .defineInRange("decayingCityShellless", 0.5, 0.0, 1.0);
        SHELLLESS_LITH_RANGE = b.comment("Blocks within which a Shellless Shulker sees a Lith with a free pit and makes for it (0 turns it off).").defineInRange("lithRange", 16.0, 0.0, 64.0);
        SHELLLESS_LITH_PITS = b.comment("Pits on one Lith's back a Shellless Shulker can lodge in, one each (0 to 4).").defineInRange("lithPits", 2, 0, 4);
        SHELLLESS_LODGED_DAMAGE = b.comment("Damage a Shellless Shulker lodged in a Lith's pit takes, as a fraction (the pit is its shell).").defineInRange("lodgedDamageTaken", 0.4, 0.0, 1.0);
        SHELLLESS_LODGED_LEAVE = b.comment("Damage (after the pit's protection) that knocks a lodged Shellless Shulker out of its pit.").defineInRange("lodgedLeaveDamage", 4.0, 0.0, 100.0);
        SHELLLESS_LODGED_REACH = b.comment("Extra horizontal reach, blocks, of a lodged Shellless Shulker's bite (it can't step closer).").defineInRange("lodgedReach", 1.0, 0.0, 4.0);
        SHELLLESS_RELODGE = b.comment("Ticks a Shellless Shulker that left a Lith's pit (knocked out, or put ashore) waits before it makes for a Lith again.").defineInRange("relodgeCooldown", 200, 0, 24000);
        b.pop();
        b.comment("Dimensional Tears (placed features): slashes in reality in the Wastes and over void-tear pools").push("tears");
        TEAR_CHANCE = b.comment("Chance per Wastes or Void Kelp Forest chunk of a Dimensional Tear (world gen).").defineInRange("chunkChance", 0.004, 0.0, 1.0);
        TEAR_SKIP = b.comment("Most blocks a tear shifts a player who walks through it.").defineInRange("skipBlocks", 2.0, 0.0, 8.0);
        TEAR_CORRECT = b.comment("Ticks before a shifted player is put right.").defineInRange("correctTicks", 8, 1, 200);
        b.pop();
        b.comment("Void Drifters (bestiary sphere 2): the End's fish, spawned in the void-tear ocean near players").push("drifters");
        DRIFTER_INTERVAL = b.comment("Ticks between spawn attempts per player in the End.").defineInRange("spawnInterval", 40, 1, 72000);
        DRIFTER_CAP = b.comment("Most Drifters within spawnRange of a player before no more spawn (0 turns spawning off).").defineInRange("cap", 6, 0, 256);
        DRIFTER_KELP_CAP = b.comment("The cap in the Void Kelp Forest, where they are densest.").defineInRange("kelpForestCap", 12, 0, 256);
        DRIFTER_RIBBON_CAP = b.comment("The cap in the tear sea under the Ribbons (Dec 21: the strips are mostly empty, the life is under them).").defineInRange("ribbonsCap", 9, 0, 256);
        DRIFTER_RANGE = b.comment("Blocks around a player where Drifters are counted and spawned (never closer than a quarter of it).").defineInRange("spawnRange", 48, 16, 128);
        DRIFTER_LARGE = b.comment("Share of spawned Drifters that are the large, rideable kind.").defineInRange("largeShare", 0.4, 0.0, 1.0);
        DRIFTER_SPEED = b.comment("Movement speed of a Drifter (a Strider is 0.175).").defineInRange("speed", 0.2, 0.01, 2.0);
        DRIFTER_SHADOW = b.comment("Horizontal reach within which a wild Drifter steers to stay under a passing Lith (0 turns it off).").defineInRange("lithShadowRange", 48.0, 0.0, 256.0);
        DRIFTER_RIDDEN = b.comment("A ridden Drifter's speed as a share of its movement speed: 0.85 cruises at about 8.5 blocks a second (sprinting, 1.6 times that), near a horse's pace.")
                .defineInRange("riddenSpeedFactor", 0.85, 0.1, 4.0);
        DRIFTER_SPRINT = b.comment("Speed multiplier while the rider of a large Drifter sprints.").defineInRange("sprintFactor", 1.6, 1.0, 4.0);
        DRIFTER_LEAP = b.comment("Blocks a full-charge leap rises (jump held, like a horse; holding it longer loses nothing): from the void-tear sea (y -56) up over the islands.",
                "A tap launches at 0.4 of the speed, about a sixth of the height.")
                .defineInRange("breachHeight", 125.0, 0.0, 384.0);
        DRIFTER_LEAP_FORWARD = b.comment("Forward speed added by a full-charge leap; 1.25 carries it about 60 blocks along over its whole arc.").defineInRange("leapForward", 1.25, 0.0, 3.0);
        DRIFTER_LEAP_GRAVITY = b.comment("How fast a leaping Drifter's rise slows and its fall gathers, blocks a tick a tick (vanilla entities fall 0.08): lower is floatier.")
                .defineInRange("leapGravity", 0.04, 0.005, 0.2);
        DRIFTER_GLIDE = b.comment("Most ticks a Drifter just down from a leap skims on above its own top speed, losing 3% of its speed a tick (0: it slows at once).",
                "A leap never slows it in the air: it keeps the speed it left the tears at, and the launch's push on top of that fades.")
                .defineInRange("landingGlideTicks", 60, 0, 400);
        b.pop();
        b.comment("Void Kelp Forest (deep Wastes): climbable Void Tendrils, Tendril Pods and the Tendril Mat").push("kelpForest");
        KELP_LURE_RANGE = b.comment("Blocks within which a Void Drifter turns to follow a player holding Tendril Pods (0 turns the lure off).").defineInRange("podLureRange", 10.0, 0.0, 64.0);
        KELP_POD_CHANCE = b.comment("Chance each Void Tendril block placed by world gen carries Tendril Pods.").defineInRange("podChance", 0.06, 0.0, 1.0);
        KELP_MAT_CHANCE = b.comment("Chance the island top above a hanging tendril strand is Tendril Mat (world gen).").defineInRange("matChance", 0.5, 0.0, 1.0);
        KELP_MAT_FALL = b.comment("Share of fall damage still taken landing on Tendril Mat (0.2: cut by 80%, like a hay bale).").defineInRange("matFallDamage", 0.2, 0.0, 1.0);
        b.pop();
        b.comment("The Lith (bestiary sphere 2): living islands that ferry riders along lanes between Wastes islands").push("lith");
        LITH_FIND = b.comment("Chance each second, per player in the End, of looking for a new lane nearby (0 turns new lanes off).").defineInRange("findChance", 0.08, 0.0, 1.0);
        LITH_REGION = b.comment("Size in blocks of the square regions that lanes are counted in.").defineInRange("regionSize", 512, 64, 8192);
        LITH_PER_REGION = b.comment("Most lanes per region.").defineInRange("perRegion", 4, 0, 64);
        LITH_RICH_SHARE = b.comment("Share of regions that are Lith-rich (seeded): many more lanes over narrower gaps, ferrying you across a field of small islands.")
                .defineInRange("richShare", 0.25, 0.0, 1.0);
        LITH_RICH_CAP = b.comment("Most lanes in a Lith-rich region.").defineInRange("richPerRegion", 12, 0, 64);
        LITH_RICH_GAP = b.comment("Narrowest gap between two shores that gets a lane in a Lith-rich region.").defineInRange("richMinGap", 12, 8, 256);
        LITH_MIN_GAP = b.comment("Narrowest gap between two shores that gets a lane.").defineInRange("minGap", 24, 8, 256);
        LITH_MAX_GAP = b.comment("Widest gap between two shores that gets a lane.").defineInRange("maxGap", 160, 16, 512);
        LITH_CLIMB = b.comment("Most difference in height between a lane's two ends.").defineInRange("maxClimb", 24, 0, 128);
        LITH_HOME = b.comment("A lane's home (its middle) stays within this many blocks of where it was found; both ends of a redrawn lane must stay this close to home.").defineInRange("homeRange", 256, 32, 4096);
        LITH_SPEED = b.comment("Blocks a tick a Lith crosses at (0.1 = 2 blocks a second).").defineInRange("speed", 0.1, 0.01, 1.0);
        LITH_PAUSE = b.comment("Ticks a Lith waits at each end.").defineInRange("pauseTicks", 400, 0, 24000);
        LITH_HEALTH = b.comment("A Lith's health.").defineInRange("health", 100.0, 1.0, 1024.0);
        LITH_XP_MIN = b.comment("Least XP a slain Lith drops (its lane is gone for regrowDays).").defineInRange("xpMin", 30, 0, 100000);
        LITH_XP_MAX = b.comment("Most XP a slain Lith drops.").defineInRange("xpMax", 50, 0, 100000);
        LITH_OTHER_DAMAGE = b.comment("Share of damage a Lith takes from anything but a pickaxe.").defineInRange("otherDamage", 0.2, 0.0, 1.0);
        LITH_REGROW = b.comment("In-game days before a lane whose Lith died grows a new one (it starts small and reaches full size over a day).").defineInRange("regrowDays", 5.0, 0.0, 100.0);
        LITH_VIEW = b.comment("Blocks from a player within which a lane's Lith is put down.").defineInRange("viewRange", 112, 32, 512);
        LITH_SWAY = b.comment("Degrees a crossing Lith sways either side of its lane's heading (none near the ends; 0 holds it straight).").defineInRange("swayDegrees", 6.0, 0.0, 45.0);
        LITH_SWAY_PERIOD = b.comment("Ticks for one full sway, side to side and back.").defineInRange("swayPeriod", 300, 20, 24000);
        LITH_TURN = b.comment("Most degrees a Lith turns in a tick (a redrawn lane turns it round gradually).").defineInRange("turnRate", 1.5, 0.1, 180.0);
        LITH_EGG_LANE = b.comment("Length in blocks of the lane a Lith from a spawn egg or /summon makes for itself, the way the nearest player faces.").defineInRange("eggLaneLength", 32, 4, 256);
        b.pop();
        b.comment("The Tear Frog and the Tear Cube (bestiary sphere 2): the pair at the void-tear pools; a frog that eats a small cube leaves a Void Froglight").push("tearPond");
        POND_INTERVAL = b.comment("Ticks between spawn attempts per player in the End.").defineInRange("spawnInterval", 200, 1, 72000);
        POND_RANGE = b.comment("Blocks around a player where Tear Frogs and Tear Cubes are counted and spawned (never closer than a quarter of it).").defineInRange("spawnRange", 48, 16, 128);
        POND_TRIES = b.comment("Columns looked at per attempt for a void-tear pool (pools are small, so one column rarely finds one).").defineInRange("spawnTries", 8, 1, 64);
        POND_RIM_REACH = b.comment("Blocks from a pool that a frog's landing spot on its rim may be.").defineInRange("rimReach", 3, 1, 8);
        POND_FROG_CHANCE = b.comment("Chance per attempt that a found pool gets frogs.").defineInRange("frogChance", 0.5, 0.0, 1.0);
        POND_FROG_CAP = b.comment("Most Tear Frogs within spawnRange of a player before no more spawn (0 turns them off).").defineInRange("frogCap", 4, 0, 64);
        POND_FROG_GROUP_MIN = b.comment("Fewest frogs in a spawned group.").defineInRange("frogGroupMin", 2, 1, 8);
        POND_FROG_GROUP_MAX = b.comment("Most frogs in a spawned group.").defineInRange("frogGroupMax", 3, 1, 8);
        POND_FROG_BIOMES = b.comment("Biomes whose pools Tear Frogs spawn at. A frog's colour follows its biome: violet in the Chorus Grove, teal in the Void Kelp Forest, pale elsewhere.")
                .defineListAllowEmpty("frogBiomes", DEFAULT_FROG_BIOMES, () -> "endoverhaul:end_wastes", o -> o instanceof String s && s.contains(":"));
        POND_CUBE_CHANCE = b.comment("Chance per attempt that a found pool gets Tear Cubes (tearCube.groupMin to groupMax of them).").defineInRange("cubeChance", 0.25, 0.0, 1.0);
        POND_CUBE_CAP = b.comment("Most Tear Cubes within spawnRange of a player before no more spawn (0 turns them off).").defineInRange("cubeCap", 5, 0, 64);
        POND_CUBE_BIOMES = b.comment("Biomes whose pools Tear Cubes spawn on.")
                .defineListAllowEmpty("cubeBiomes", DEFAULT_CUBE_BIOMES, () -> "endoverhaul:end_wastes", o -> o instanceof String s && s.contains(":"));
        POND_MERGE_CAP = b.comment("Largest size touching Tear Cubes merge into: cubes of any two sizes join and their sizes add up (1 turns merging off).").defineInRange("mergeCap", 6, 1, 8);
        POND_MERGE_COOLDOWN = b.comment("Ticks a Tear Cube waits after spawning or merging before it can merge.").defineInRange("mergeCooldown", 60, 0, 72000);
        POND_SPLIT_COOLDOWN = b.comment("Ticks the pieces of a split Tear Cube wait before they can merge again.").defineInRange("splitCooldown", 200, 0, 72000);
        POND_BOTTLE_CHANCE = b.comment("Chance a small Tear Cube drops a Bottle of Void Tears when killed (not when eaten).").defineInRange("bottleChance", 0.1, 0.0, 1.0);
        POND_FIELD_BOUNCE = b.comment("Jump multiplier for a Tear Cube inside a Drift field (on top of the field's own lower gravity).").defineInRange("fieldBounce", 1.3, 1.0, 4.0);
        POND_BREED_RANGE = b.comment("Blocks within which a Tear Frog fed Chorus Fruit looks for a mate.").defineInRange("breedRange", 8, 2, 32);
        POND_MITE_XP = b.comment("Experience a Tear Frog's eaten Endermite leaves (it drops nothing else).").defineInRange("endermiteXp", 3, 0, 100);
        TEAR_POOL_GROVE = b.comment("Chance per Chorus Grove chunk of a small standalone void-tear pool on an island's surface (world gen; the deep Wastes have their crater pools).").defineInRange("poolChanceGrove", 0.04, 0.0, 1.0);
        TEAR_POOL_WASTES = b.comment("The same chance in the First Margin, the End Wastes and the Crystal Shelf.").defineInRange("poolChanceWastes", 0.03, 0.0, 1.0);
        TEAR_POOL_DEPTH = b.comment("Deepest a standalone pool is at its middle, blocks.").defineInRange("poolDepth", 2, 1, 4);
        b.pop();
        b.comment("End caves (research/end-ecosystem-blocks-v2): fissures and chambers cut inside the big islands by the noise router, so",
                "the surface keeps its look. Read while chunks generate; changing them only affects chunks not yet generated.").push("caves");
        CAVES_ENABLED = b.comment("Cut caves into the big End islands.").define("enabled", true);
        CAVES_MIN_HEIGHT = b.comment("An island counts as big enough here if its height value (0 at the shore, 80 on a full plateau) is at least this",
                "everywhere within edgeMargin blocks. Small and ragged islands never reach it, so they stay solid.").defineInRange("minIslandHeight", 24.0, 0.0, 80.0);
        CAVES_EDGE = b.comment("Blocks a cave keeps from where an island stops being big (see minIslandHeight).").defineInRange("edgeMargin", 24, 0, 128);
        CAVES_ROOF = b.comment("Solid island a cave keeps over its highest block: the surface is holed only at a seam mouth (mouthChance).").defineInRange("roofThickness", 10, 4, 40);
        CAVES_FLOOR = b.comment("Solid island a cave keeps under its lowest block. Small, so a few cracks reach the island's underside.").defineInRange("floorThickness", 4, 1, 40);
        CAVES_MIN_Y = b.comment("Lowest Y a cave block may be.").defineInRange("minY", 6, -56, 120);
        CAVES_MAX_Y = b.comment("Highest Y a cave block may be.").defineInRange("maxY", 50, -56, 200);
        CAVES_FISSURE_SCALE = b.comment("Blocks between fissures, roughly (bigger: fewer, longer fissures).").defineInRange("fissureScale", 44.0, 4.0, 512.0);
        CAVES_FISSURE_WIDTH = b.comment("How wide a fissure is (about fissureWidth x fissureScale blocks).").defineInRange("fissureWidth", 0.055, 0.0, 0.5);
        CAVES_FISSURE_STRETCH = b.comment("How much taller than long a fissure runs.").defineInRange("fissureStretch", 3.0, 0.5, 16.0);
        CAVES_FISSURE_SHARE = b.comment("Share of a big island where fissures run at all.").defineInRange("fissureShare", 0.5, 0.0, 1.0);
        CAVES_CHAMBER_SCALE = b.comment("Size of the rounded chambers, roughly in blocks.").defineInRange("chamberScale", 22.0, 4.0, 256.0);
        CAVES_CHAMBER_THRESHOLD = b.comment("Higher: fewer, smaller chambers (0 to 1).").defineInRange("chamberThreshold", 0.62, 0.0, 1.0);
        CAVES_ROUGHNESS = b.comment("How rough cave walls are (0 is smooth).").defineInRange("roughness", 0.45, 0.0, 2.0);
        CAVES_EDGE_SOFTNESS = b.comment("How gradually caves pinch shut as they near their roof, floor or the island's edge.").defineInRange("edgeSoftness", 0.12, 0.01, 1.0);
        CAVES_ROOF_REACH = b.comment("A spot counts as inside a cave only with a solid block at most this far above it (as well as being under the",
                "top of its column), so the open void under an island's underside is not a cave. Used by cave decor, Seam Crawler spawns and Void Motes.")
                .defineInRange("roofReach", 12, 1, 64);
        CAVES_DECOR_TRIES = b.comment("Spots per chunk looked at for a cave's tear pool, carving or Crawler Sac.").defineInRange("decorTries", 24, 0, 256);
        CAVES_DEEP_Y = b.comment("Chambers whose floor is at or below this Y count as deep: they hold void-tear pools and old First carvings.").defineInRange("deepY", 26, -56, 200);
        CAVES_POOL_CHANCE = b.comment("Chance a deep chamber floor spot gets a small void-tear pool.").defineInRange("poolChance", 0.25, 0.0, 1.0);
        CAVES_CARVING_CHANCE = b.comment("Chance a deep chamber wall spot gets an old First carving (end stone bricks; lore only, no sculk).").defineInRange("carvingChance", 0.06, 0.0, 1.0);
        CAVES_SAC_CHANCE = b.comment("Chance a cave wall spot gets a Crawler Sac.").defineInRange("sacChance", 0.08, 0.0, 1.0);
        CAVES_MOUTH_CHANCE = b.comment("Chance a chunk whose decor found a chamber cuts a seam mouth: a shaft from the chamber straight up to the surface,",
                "the one place an island's roof is holed (a dark hole in the ground is the tell). 0 keeps every cave sealed.").defineInRange("mouthChance", 0.15, 0.0, 1.0);
        CAVES_MOUTH_MIN = b.comment("Narrowest a seam mouth's shaft is, blocks.").defineInRange("mouthWidthMin", 2, 1, 6);
        CAVES_MOUTH_MAX = b.comment("Widest a seam mouth's shaft is, blocks.").defineInRange("mouthWidthMax", 3, 1, 6);
        CAVES_MOUTH_RUBBLE = b.comment("Share of a mouth's rim blocks that become cracked or plain end stone bricks (the First's broken lip).").defineInRange("mouthRubble", 0.4, 0.0, 1.0);
        CAVES_MOUTH_LIP = b.comment("Share of a mouth's rim blocks that crumble away a block or two into the shaft, so the hole is ragged, not square.").defineInRange("mouthLip", 0.35, 0.0, 1.0);
        CAVES_MOUTH_CLEAR = b.comment("No mouth is cut within this many blocks of a structure (checked on whole chunks' structure references).").defineInRange("mouthClear", 16, 0, 64);
        CAVES_CACHE_SHARE = b.comment("Share of old First carvings that are sealed caches: a Polished Void Slate mark (not obsidian) with a decorated pot",
                "sealed in the stone behind it, on the loot table endoverhaul:chests/seam_cache.").defineInRange("cacheShare", 0.35, 0.0, 1.0);
        CAVES_CACHE_SACS_MIN = b.comment("Fewest extra Crawler Sacs set on the cave walls round a sealed cache.").defineInRange("cacheSacsMin", 2, 0, 16);
        CAVES_CACHE_SACS_MAX = b.comment("Most extra Crawler Sacs set round a sealed cache.").defineInRange("cacheSacsMax", 3, 0, 16);
        CAVES_CACHE_SAC_REACH = b.comment("Blocks from a cache's carving within which its extra sacs are set.").defineInRange("cacheSacReach", 6, 1, 12);
        b.pop();
        b.comment("The Seam Crawler (bestiary sphere 2): a light-shy crawler of the End caves that drops string, and the Crawler Sacs that hatch it").push("seamCrawler");
        CRAWLER_LIGHT = b.comment("Light level a Seam Crawler never enters (torches and Void Froglights make a cave safe).").defineInRange("lightLimit", 10, 1, 16);
        CRAWLER_HEALTH = b.comment("A Seam Crawler's health points.").defineInRange("health", 16.0, 1.0, 1024.0);
        CRAWLER_DAMAGE = b.comment("Damage of its bite.").defineInRange("attackDamage", 3.0, 0.0, 256.0);
        CRAWLER_SPEED = b.comment("Its movement speed while it moves.").defineInRange("movementSpeed", 0.3, 0.0, 2.0);
        CRAWLER_BURST = b.comment("Ticks a Seam Crawler moves in one burst before it freezes.").defineInRange("burstTicks", 16, 1, 400);
        CRAWLER_FREEZE = b.comment("Ticks it freezes between bursts (0: it never freezes).").defineInRange("freezeTicks", 10, 0, 400);
        CRAWLER_DROP_REACH = b.comment("A crawler on a wall lets go and drops onto a target this many blocks to the side of it and at least 2 below.").defineInRange("dropReach", 3.0, 0.0, 16.0);
        CRAWLER_LEDGE = b.comment("Blocks a second a hunting Crawler runs down the face of an edge it walks over (0: it falls).").defineInRange("ledgeSpeed", 5.0, 0.0, 20.0);
        CRAWLER_SAFE_FALL = b.comment("Blocks a Seam Crawler falls before it takes fall damage.").defineInRange("safeFall", 8, 0, 64);
        CRAWLER_FLEE_RANGE = b.comment("Blocks a crawler caught in bright light looks for darkness within.").defineInRange("fleeRange", 8, 2, 32);
        CRAWLER_INTERVAL = b.comment("Ticks between spawn attempts per player in the End.").defineInRange("spawnInterval", 200, 1, 72000);
        CRAWLER_RANGE = b.comment("Blocks around a player where Seam Crawlers are counted and spawned (never closer than a quarter of it).").defineInRange("spawnRange", 40, 8, 128);
        CRAWLER_TRIES = b.comment("Spots looked at per attempt for a dark cave floor.").defineInRange("spawnTries", 8, 1, 64);
        CRAWLER_CAP = b.comment("Most Seam Crawlers within spawnRange of a player before no more spawn (0 turns natural spawns off; sacs still hatch).").defineInRange("spawnCap", 4, 0, 64);
        CRAWLER_DEPTH = b.comment("A spawn spot must be at least this many blocks under the island's surface (End caves only, never the surface).").defineInRange("spawnDepth", 6, 1, 64);
        CRAWLER_HATCH_CHANCE = b.comment("Chance a Crawler Sac hatches a Seam Crawler on each random tick while it is dark and a player is near.").defineInRange("hatchChance", 0.2, 0.0, 1.0);
        CRAWLER_HATCH_RANGE = b.comment("A player must be within this many blocks of a sac for it to hatch.").defineInRange("hatchRange", 16, 1, 64);
        CRAWLER_HATCH_CAP = b.comment("A sac doesn't hatch while this many Seam Crawlers are within 8 blocks of it.").defineInRange("hatchCap", 3, 0, 32);
        CRAWLER_HATCHLING_HEALTH = b.comment("A hatchling's health (a frog's bite does 10, so frogs can eat it).").defineInRange("hatchlingHealth", 8.0, 1.0, 1024.0);
        CRAWLER_HATCHLING_SCALE = b.comment("A hatchling's size next to a grown crawler.").defineInRange("hatchlingScale", 0.45, 0.1, 1.0);
        CRAWLER_GROW = b.comment("Ticks a hatchling takes to grow up (frogs stop eating it then).").defineInRange("growTicks", 12000, 1, 1_000_000);
        CRAWLER_ALARM_RANGE = b.comment("Breaking a sealed seam cache in the End's caves hatches every Crawler Sac within this many blocks at once (each still",
                "needs a dark face and stays under hatchCap and spawnCap, so a lit approach is the counterplay). 0 turns the alarm off.").defineInRange("alarmRange", 8, 0, 32);
        CRAWLER_SAC_STRING_MIN = b.comment("Fewest string a Crawler Sac drops when broken without Silk Touch.").defineInRange("sacStringMin", 1, 0, 64);
        CRAWLER_SAC_STRING_MAX = b.comment("Most string a Crawler Sac drops when broken without Silk Touch.").defineInRange("sacStringMax", 3, 0, 64);
        CRAWLER_SAC_SHEAR_MIN = b.comment("Fewest string shears cut from a full Crawler Sac (3 eggs); the sac stays and grows new eggs.").defineInRange("sacShearMin", 2, 0, 64);
        CRAWLER_SAC_SHEAR_MAX = b.comment("Most string shears cut from a full Crawler Sac.").defineInRange("sacShearMax", 4, 0, 64);
        CRAWLER_SAC_BURN = b.comment("Ticks the hatchlings that fire drives out of a Crawler Sac burn for.").defineInRange("sacBurnTicks", 60, 0, 1200);
        b.pop();
        b.comment("Endermites (bestiary sphere 2): the residue of travel; their Eye of Ender drop is in loot table minecraft:entities/endermite").push("endermites");
        MITE_GATE = b.comment("Chance a Rift Gate crossing leaves an Endermite where the traveller left.").defineInRange("gateChance", 0.04, 0.0, 1.0);
        MITE_PEARL = b.comment("Chance an Endermite killed by a player drops an Ender Pearl (loot modifier endoverhaul:endermite_pearl).").defineInRange("pearlChance", 0.2, 0.0, 1.0);
        MITE_CRACK = b.comment("Added chance per crack stage (0 to 3) of the half crossed from: degrading gates draw more.").defineInRange("crackChance", 0.06, 0.0, 1.0);
        MITE_POTION = b.comment("Chance a Phase or Spatial Anchoring jump leaves an Endermite where the drinker left.").defineInRange("potionChance", 0.1, 0.0, 1.0);
        MITE_LURE = b.comment("Blocks within which an Endermite goes after a thrown Ender Pearl.").defineInRange("lureRange", 16, 0, 64);
        MITE_LOCAL_CAP = b.comment("No travel residue where this many Endermites are already within 16 blocks (residue mites are kept, so this stops a busy gate filling up).")
                .defineInRange("localCap", 4, 0, 64);
        b.pop();
        b.comment("Breath Grazers (bestiary sphere 3): filter feeders of active domains. Their death outside a domain is in domain.fates").push("grazers");
        GRAZER_EXHALE = b.comment("Ticks a Grazer feeds in breath before it breathes out a puff.").defineInRange("exhaleTicks", 1200, 20, 72000);
        GRAZER_ORB_REGROW = b.comment("Ticks a popped orb takes to grow back (6000 = 5 minutes). Orbs grow back one at a time, and only where the Grazer is fed.")
                .defineInRange("orbRegrowTicks", 6000, 1, 720000);
        GRAZER_FLEE_TICKS = b.comment("Ticks a Grazer flees, rising and drifting away, after its second orb is popped.").defineInRange("fleeTicks", 200, 0, 72000);
        GRAZER_FLEE_SPEED = b.comment("Blocks a tick a fleeing Grazer drifts away (it rises at half of it).").defineInRange("fleeSpeed", 0.45, 0.0, 3.0);
        GRAZER_SEEK = b.comment("Blocks within which a Grazer drifts to a breath cloud.").defineInRange("seekRange", 32, 4, 128);
        GRAZER_INTERVAL = b.comment("Ticks between spawn attempts per player in an active domain.").defineInRange("spawnInterval", 200, 1, 72000);
        GRAZER_BASE_CAP = b.comment("Grazers within spawnRange of a player in a freshly (re)summoned domain (0 turns spawning off).").defineInRange("baseCap", 2, 0, 64);
        GRAZER_PER_DAY = b.comment("Extra Grazers allowed per Minecraft day the domain has stood: density reads its age.").defineInRange("capPerDay", 0.5, 0.0, 64.0);
        GRAZER_MAX_CAP = b.comment("Most Grazers within spawnRange of a player in the oldest domains.").defineInRange("maxCap", 8, 0, 64);
        GRAZER_RANGE = b.comment("Blocks around a player where Grazers are counted and spawned (never closer than a third of it).").defineInRange("spawnRange", 48, 16, 128);
        GRAZER_HERD = b.comment("Most Grazers in one spawned herd.").defineInRange("herdSize", 3, 1, 8);
        GRAZER_LAYER_TICKS = b.comment("In a living domain a herd rises to graze the breath layer overhead for this many ticks (0: never rises)...")
                .defineInRange("layerTicks", 6000, 0, 72000);
        GRAZER_NEST_TICKS = b.comment("...then drifts back down and rests packed together at its nest for this many ticks.").defineInRange("nestTicks", 3600, 20, 72000);
        GRAZER_BREED_CAP = b.comment("Grazers refuse to breed with this many already within 48 blocks (a herd by a placed Heart would otherwise grow without end).")
                .defineInRange("breedCap", 16, 2, 256);
        b.pop();
        b.comment("Domain Coral (placed features): glowing growth that reads a domain's health; feeds on breath.").push("coral");
        CORAL_SPREAD = b.comment("Chance per random tick that fed coral spreads to bare End Stone nearby.").defineInRange("spreadChance", 0.04, 0.0, 1.0);
        CORAL_REGROW = b.comment("Chance per random tick that bleached coral in a fed spot comes back to life (slow regrowth after a resummon).").defineInRange("regrowChance", 0.01, 0.0, 1.0);
        CORAL_BREATH_FACTOR = b.comment("Spread and regrowth are multiplied by this near a Breath Grazer or a breath cloud (8 blocks): coral grows toward breath.").defineInRange("breathFactor", 4.0, 1.0, 64.0);
        CORAL_CROWD = b.comment("Coral stops spreading where this many already grow within 3 blocks: patches, not carpets.").defineInRange("crowdCap", 8, 1, 147);
        CORAL_BREATH_GROWTH = b.comment("Coral a bottle of dragon's breath cultivates at once.").defineInRange("breathGrowth", 1, 0, 16);
        CORAL_MEMBRANE_GROWTH = b.comment("Coral a Phantom Membrane makes surge at once.").defineInRange("membraneGrowth", 3, 0, 16);
        CORAL_BLEACH = b.comment("Ticks after a domain dies before its coral starts to bleach, at the Eyrie (2 days).").defineInRange("bleachTicks", 48000, 0, 7200000);
        CORAL_BLEACH_SPREAD = b.comment("Further ticks for the bleaching to reach the domain's edge: it spreads outward from the Eyrie.").defineInRange("bleachSpreadTicks", 24000, 0, 7200000);
        CORAL_CHANCE_CENTER = b.comment("Chance of a coral patch in a chunk at the Eyrie.").defineInRange("patchChanceCenter", 0.5, 0.0, 1.0);
        CORAL_CHANCE_EDGE = b.comment("Chance of a coral patch in a chunk at the domain's edge.").defineInRange("patchChanceEdge", 0.04, 0.0, 1.0);
        CORAL_PATCH = b.comment("Most coral in one generated patch.").defineInRange("patchSize", 6, 1, 32);
        CORAL_CHARGE = b.comment("Duration multiplier of the Potion of Ascent brewed with Coral Dust (from a triple-charged one; never below the triple charge).").defineInRange("dustCharge", 4.0, 1.0, 16.0);
        CORAL_FAN_LIGHT = b.comment("Light level of a living Domain Coral fan (floor or wall).").defineInRange("fanLight", 4, 0, 15);
        CORAL_FAN_GEN = b.comment("Chance each coral placed in a world-gen patch also gets a fan beside it.").defineInRange("fanGenChance", 0.3, 0.0, 1.0);
        CORAL_WALL_FAN_TRIES = b.comment("Tries per world-gen coral patch to hang a wall fan on a bare End Stone side nearby.").defineInRange("wallFanTries", 12, 0, 64);
        CORAL_FAN_SPREAD = b.comment("Chance that living coral spreading by itself grows a fan instead of a coral plant.").defineInRange("fanSpreadChance", 0.25, 0.0, 1.0);
        b.pop();
        b.comment("End Brewer (bestiary sphere 2): a living brewing stand grown in the End Cities, caged in Domain Cities and feral in Decaying ones.").push("brewer");
        BREWER_TICKS = b.comment("Ticks a Brewer takes to brew one ingredient.").defineInRange("brewTicks", 400, 1, 72000);
        BREWER_CLUMPS = b.comment("Potion clumps one brew yields.").defineInRange("clumps", 3, 1, 64);
        BREWER_WILD = b.comment("Chance that a wild (feral) Brewer holds a clump of a potion (potion tag wild_brews): caught or killed, it gives it up.").defineInRange("wildBrewChance", 0.75, 0.0, 1.0);
        BREWER_WILD_EVERY = b.comment("Ticks, on average, until a wild Brewer drinks the potion it holds, or an empty one goes to pick a plant (block tag brewer_picks) and brews a clump from it (0: never).").defineInRange("wildBrewInterval", 900, 0, 1728000);
        BREWER_WILD_REST = b.comment("Ticks a wild Brewer brews nothing for itself after a player took its clump.").defineInRange("wildBrewRest", 24000, 0, 1728000);
        BREWER_BOTTLE = b.comment("A clump bottled with a glass bottle keeps its lasting effects this many times longer.").defineInRange("bottleFactor", 1.5, 1.0, 16.0);
        BREWER_DOMAIN_SPEED = b.comment("How many times faster a Brewer brews inside a living domain (breath in the air).").defineInRange("domainSpeed", 2.0, 1.0, 16.0);
        BREWER_FERAL_FLEE = b.comment("A feral Brewer (a Decaying City's) runs from a player within this many blocks, until a lead or a Chorus Fruit calms it.").defineInRange("feralFleeDistance", 8.0, 0.0, 32.0);
        BREWER_BUD_COOLDOWN = b.comment("Ticks after a Brewer buds (fed a small mushroom: item tag brewer_bud_food) before it can bud again (24000: once a day).").defineInRange("budCooldownTicks", 24000, 0, 2400000);
        BREWER_BREWING_DROP = b.comment("Clumps of its brew a Brewer killed while it brews leaves (one that is ready leaves all it holds).").defineInRange("brewingDrop", 1, 0, 64);
        BREWER_EMPTY_DROP = b.comment("Awkward Clumps a Brewer killed with nothing in it leaves.").defineInRange("emptyDrop", 1, 0, 64);
        BREWER_GROW = b.comment("Ticks a budded baby Brewer takes to grow up.").defineInRange("growTicks", 24000, 1, 2400000);
        INGESTOR_GEL = b.comment("Breath Gel a Brewer must be fed, in a living domain or a Heart's zone, to grow into an Ingestor (T9: replaces ingestorBreath's 16 bottles of Dragon's Breath).").defineInRange("ingestorGel", 8, 1, 256);
        INGESTOR_GROW = b.comment("Ticks an Ingestor takes to grow one more of its seeded ingredient (24000: one a day).").defineInRange("ingestorGrowTicks", 24000, 20, 2400000);
        INGESTOR_STOCK = b.comment("Most of its ingredient an Ingestor holds before it stops growing more.").defineInRange("ingestorStock", 8, 1, 64);
        INGESTOR_POUR_RANGE = b.comment("Blocks round an Ingestor in which it calls an empty Brewer over to pour its culture into, and finds a cauldron or open Breathbloom (5 at most, and one up or down) to pour a liquid into for glass bottles (0: never).").defineInRange("ingestorPourRange", 8, 0, 32);
        INGESTOR_POUR_INTERVAL = b.comment("Ticks an Ingestor rests between pours.").defineInRange("ingestorPourInterval", 200, 80, 72000);
        INGESTOR_WILD_CAP = b.comment("Wild Ingestors near one domain's Roost (0: none grow wild).").defineInRange("ingestorWildCap", 2, 0, 16);
        INGESTOR_WILD_DAYS = b.comment("Days a domain must have stood unbroken before wild Ingestors are found near its Roost.").defineInRange("ingestorWildDays", 3, 0, 1000);
        INGESTOR_INTERVAL = b.comment("Ticks between tries at placing a wild Ingestor near a player close to an old domain's Roost.").defineInRange("ingestorInterval", 1200, 20, 72000);
        b.pop();
        b.comment("Stabilised Chorus (placed features): chorus grown in stable space, in one symmetric shape.").push("stabilisedChorus");
        STAB_TRUNK = b.comment("Stems in a Stabilised Chorus's trunk before it crowns into four arms.").defineInRange("trunkHeight", 4, 1, 16);
        STAB_GROW = b.comment("Chance per random tick that a fed Stabilised Chorus flower grows a step.").defineInRange("growChance", 0.5, 0.0, 1.0);
        STAB_CHANCE_CENTER = b.comment("Chance of a grown plant in a chunk at the Eyrie (world gen).").defineInRange("plantChanceCenter", 0.15, 0.0, 1.0);
        STAB_CHANCE_EDGE = b.comment("Chance of a grown plant in a chunk at the domain's edge (world gen).").defineInRange("plantChanceEdge", 0.02, 0.0, 1.0);
        b.pop();
        b.comment("Chorus wood (placed features): Pith trees in Chorus Groves (flat-crowned Parasols, some round an amethyst geode), their Chorus Pith, and Chorus Litter.").push("chorusWood");
        TREE_CHANCE_CENTER = b.comment("Chance of a large chorus tree in a Chorus Grove chunk at the Eyrie (world gen; trees are never grown, so each is a finite haul).").defineInRange("treeChanceCenter", 0.12, 0.0, 1.0);
        TREE_CHANCE_EDGE = b.comment("Chance of a large chorus tree in a Chorus Grove chunk at the domain's edge.").defineInRange("treeChanceEdge", 0.05, 0.0, 1.0);
        TREE_HEIGHT_MIN = b.comment("Shortest great pith tree (the one round a geode), ground to its topmost Pith, blocks.").defineInRange("greatTreeHeightMin", 17, 10, 40);
        TREE_HEIGHT_MAX = b.comment("Tallest great pith tree, blocks.").defineInRange("greatTreeHeightMax", 21, 10, 40);
        TREE_CORE = b.comment("Height of the amethyst core up the middle of a great pith tree's trunk, blocks (a hollow floored and roofed with amethyst, like a geode).").defineInRange("treeCoreHeight", 5, 3, 12);
        TREE_BUDDING = b.comment("Chance each Pith block walling the core's hollow is Budding Amethyst instead (one always is; it shows on the trunk's face).").defineInRange("coreBuddingChance", 0.15, 0.0, 1.0);
        TREE_LITTER = b.comment("Chorus Litter scattered round a tree's foot when it generates (tries).").defineInRange("treeLitter", 14, 0, 64);
        LITTER_DROP = b.comment("Chance a broken chorus plant block drops a Chorus Litter.").defineInRange("litterDropChance", 0.2, 0.0, 1.0);
        LITTER_DROP_DOMAIN = b.comment("Chance a chorus plant block broken inside an active domain drops a Chorus Litter.").defineInRange("litterDropChanceDomain", 0.4, 0.0, 1.0);
        LITTER_GEN_GROVE = b.comment("Chance each bare End Stone column next to a chorus plant in a Chorus Grove gets Chorus Litter (world gen).").defineInRange("litterGenChanceGrove", 0.35, 0.0, 1.0);
        LITTER_GEN_ELSEWHERE = b.comment("The same chance under chorus outside the Groves.").defineInRange("litterGenChanceElsewhere", 0.1, 0.0, 1.0);
        LITTER_BURN = b.comment("Ticks one Chorus Litter burns in a furnace (100, like a stick).").defineInRange("litterBurnTicks", 100, 0, 32000);
        POPPED_CHORUS_BURN = b.comment("Ticks one Popped Chorus Fruit burns in a furnace (100, like a stick; 0: not a fuel).").defineInRange("poppedChorusBurnTicks", 100, 0, 32000);
        b.pop();
        b.comment("End materials (T9): Breath Gel and its block, and the End Furnace.").push("materials");
        GEL_BLOCK_LIGHT = b.comment("Light from a Breath Gel Block.").defineInRange("gelBlockLight", 10, 0, 15);
        GEL_BLOCK_BOUNCE = b.comment("A Breath Gel Block throws you back up at this share of your landing speed (slime: 1.0).").defineInRange("gelBlockBounce", 0.6, 0.0, 1.0);
        FURNACE_CHORUS_BURN = b.comment("An End Furnace burns chorus fuels (item tag endoverhaul:chorus_fuel) this many times as long as a furnace does.")
                .defineInRange("endFurnaceChorusBurn", 2.0, 1.0, 16.0);
        FURNACE_FAST_COOK = b.comment("An End Furnace cooks End foods and End stone (item tag endoverhaul:end_furnace_fast) in this share of the usual time (0.5: twice as fast).")
                .defineInRange("endFurnaceFastCook", 0.5, 0.05, 1.0);
        b.pop();
        b.comment("End dishes: Grazer Stew, Driftberry Jelly, Seared Grazer Flank and the Breath-Glazed Grazer feast. Comfort and",
                "Nourishment are Farmer's Delight's effects and are given only when it is installed (STARTUP: read at launch).").push("dishes");
        DISH_JELLY_FLOAT = b.comment("Ticks of Floating from a bowl of Driftberry Jelly (200 = 10 s).").defineInRange("jellyFloatingTicks", 200, 1, 12000);
        DISH_STEW_COMFORT = b.comment("Ticks of Comfort from Grazer Stew (3600, as Farmer's Delight's stews).").defineInRange("stewComfortTicks", 3600, 1, 72000);
        DISH_SEARED_NOURISH = b.comment("Ticks of Nourishment from Seared Grazer Flank (3600, as Farmer's Delight's plated meals).").defineInRange("searedNourishmentTicks", 3600, 1, 72000);
        DISH_DUSKCAP_NIGHT_VISION = b.comment("Seconds of Night Vision from a bowl of Duskcap Stew.").defineInRange("duskcapStewNightVisionSeconds", 30, 1, 3600);
        DISH_FEAST_NOURISH = b.comment("Ticks of Nourishment from a serving of Breath-Glazed Grazer (6000, as Farmer's Delight's feasts).").defineInRange("feastNourishmentTicks", 6000, 1, 72000);
        b.pop();
        b.comment("Chorus types (T7): plain, stable and unstable chorus, harvesting by hand, Grove Sprouts, pith-tree shapes and Driftvine.").push("chorus");
        HARVEST_RESET = b.comment("Age a ripe chorus bud is set back to when its fruit is picked by hand (vanilla chorus at 4 may climb a little before ripening again; 0-4).").defineInRange("harvestResetAge", 4, 0, 4);
        HARVEST_MIN = b.comment("Fewest fruit a ripe chorus bud gives when picked by hand.").defineInRange("harvestFruitMin", 1, 0, 16);
        HARVEST_MAX = b.comment("Most fruit a ripe chorus bud gives when picked by hand.").defineInRange("harvestFruitMax", 2, 0, 16);
        CHARGED_EAT_SHARE = b.comment("Time charged chorus fruit takes to eat, as a share of the ordinary fruit's.").defineInRange("chargedEatShare", 0.5, 0.01, 1.0);
        CHARGED_COOLDOWN = b.comment("Ticks before another charged chorus fruit of the same kind can be eaten (ordinary chorus fruit: 20).").defineInRange("chargedCooldownTicks", 0, 0, 72000);
        UNSTABLE_EFFECT_TICKS = b.comment("Ticks of Unstable after eating Unstable Chorus Fruit (the next hit blinks you away instead of knocking you back).").defineInRange("unstableEffectTicks", 400, 1, 72000);
        UNSTABLE_SPREAD = b.comment("How far a wild Unstable Chorus may branch sideways (world gen).").defineInRange("unstableSpread", 4, 1, 8);
        SPROUT_SPREAD = b.comment("How far a chorus plant grown from a single Grove Sprout may branch sideways.").defineInRange("sproutChorusSpread", 5, 1, 8);
        TREE_VINE_LENGTH = b.comment("Longest Driftvine a pith tree generates under a crown's rim.").defineInRange("treeVineLength", 5, 1, 24);
        DRIFTVINE_MAX = b.comment("Longest a Driftvine grows by itself.").defineInRange("driftvineMaxLength", 12, 1, 64);
        DRIFTVINE_LIGHT = b.comment("Light from a Driftvine segment bearing berries.").defineInRange("driftvineLight", 7, 0, 15);
        DRIFTBERRY_SLOWFALL = b.comment("Ticks of Slow Falling from eating a Driftberry (120 = 6 s).").defineInRange("driftberrySlowFallTicks", 120, 0, 2400);
        UNSTABLE_GROW = b.comment("Chance per random tick that an Unstable Chorus flower grows (vanilla chorus always tries).").defineInRange("unstableGrowChance", 0.6, 0.0, 1.0);
        UNSTABLE_SURGE = b.comment("Chance a growing Unstable Chorus flower takes a second step at once (erratic growth).").defineInRange("unstableSurgeChance", 0.2, 0.0, 1.0);
        UNSTABLE_BLINK = b.comment("Chance per random tick that an Unstable Chorus tip blinks one block sideways round its stem.").defineInRange("unstableBlinkChance", 0.08, 0.0, 1.0);
        UNSTABLE_REACH = b.comment("Farthest Unstable Chorus Fruit throws you, blocks sideways (vanilla chorus fruit reaches 8: 3x).").defineInRange("unstableFruitReach", 24.0, 0.0, 1000.0);
        UNSTABLE_REACH_MIN = b.comment("Nearest it throws you, as a share of the reach.").defineInRange("unstableFruitReachMin", 0.5, 0.0, 1.0);
        UNSTABLE_BLINK_REACH = b.comment("Farthest the Unstable effect blinks you when hit, blocks (at least half of it).").defineInRange("unstableBlinkReach", 5.0, 0.0, 1000.0);
        UNSTABLE_EDGE_START = b.comment("Unstable Chorus starts this far out from a domain centre (share of its radius), world gen.").defineInRange("unstableEdgeStart", 0.8, 0.0, 1.0);
        UNSTABLE_EDGE_SHARE = b.comment("Share of chorus, sprouts and pith trees that are unstable at a domain edge (world gen).").defineInRange("unstableEdgeShare", 0.5, 0.0, 1.0);
        UNSTABLE_DEAD_SHARE = b.comment("Share that is unstable anywhere in a dying or dead domain (world gen).").defineInRange("unstableDeadShare", 0.6, 0.0, 1.0);
        UNSTABLE_BEYOND = b.comment("Wild Unstable Chorus grows this far past a domain edge (share of its radius).").defineInRange("unstableEdgeBeyond", 0.1, 0.0, 1.0);
        UNSTABLE_PLANTS = b.comment("Wild Unstable Chorus plants per chunk where all chorus would be unstable (scaled by the share).").defineInRange("unstablePlants", 3.0, 0.0, 1000.0);
        STABLE_SHARE = b.comment("Share of the remaining Grove pith trees and sprouts that are stable (world gen; the rest are plain).").defineInRange("stableTreeShare", 0.08, 0.0, 1.0);
        SPROUT_BONEMEAL = b.comment("Chance one bone meal grows a Grove Sprout (like a sapling).").defineInRange("sproutBonemealChance", 0.45, 0.0, 1.0);
        DRIFTVINE_GROW = b.comment("Chance per random tick that a Driftvine tip grows a segment.").defineInRange("driftvineGrowChance", 0.1, 0.0, 1.0);
        DRIFTVINE_RIPEN = b.comment("Chance per random tick that a Driftvine segment ripens and bears Driftberries.").defineInRange("driftvineRipenChance", 0.05, 0.0, 1.0);
        DRIFTVINE_GEN_BERRIES = b.comment("Chance each generated Driftvine segment already bears berries.").defineInRange("driftvineGenBerries", 0.3, 0.0, 1.0);
        b.pop();
        b.comment("Breathblooms (ecosystem v2, Chorus Grove): buds that are open and glow wherever their domain lives, stronger toward its centre.").push("breathbloom");
        BLOOM_TIDE_BONUS = b.comment("Most power a high Breath Tide adds to a Breathbloom (full moon; none at new moon). A bloom's own power is 15 at its domain's centre down to 1 at the edge, and the sum never passes 15.").defineInRange("tideBonus", 2, 0, 14);
        BLOOM_LIGHT = b.comment("Light level of an open Breathbloom.").defineInRange("light", 6, 0, 15);
        BLOOM_RECHECK = b.comment("Ticks between an open bloom's checks of its domain and for a Grazer over it (it shuts on the first check with the domain dead).").defineInRange("recheckTicks", 40, 1, 1200);
        BLOOM_SPENT = b.comment("Ticks a bloom stays shut after a Breath Grazer eats it or a glass bottle draws its breath (24000 = one day).").defineInRange("spentTicks", 24000, 1, 720000);
        BLOOM_GRAZER_REACH = b.comment("Blocks sideways within which a Breath Grazer eats an open bloom (it may hover two higher).").defineInRange("grazerReach", 1.5, 0.5, 8.0);
        BLOOM_PLANT_RADIUS = b.comment("Blocks sideways within which a bottle of dragon's breath used on a bloom plants a new bud.").defineInRange("plantRadius", 3, 1, 8);
        BLOOM_PATCH_CENTER = b.comment("Chance a Chorus Grove chunk at the Eyrie holds a bloom patch (world gen).").defineInRange("patchChanceCenter", 0.5, 0.0, 1.0);
        BLOOM_PATCH_EDGE = b.comment("Chance a Chorus Grove chunk at the domain's edge holds a bloom patch.").defineInRange("patchChanceEdge", 0.12, 0.0, 1.0);
        BLOOM_PATCH_TRIES = b.comment("Tries to place a bud in one patch.").defineInRange("patchTries", 8, 1, 64);
        BLOOM_XP_TICKS = b.comment("Ticks between the XP orbs an open bloom condenses from the dragon's presence (4800 = four minutes, about 30 XP an hour a bloom, so a wild patch pays less than the Roost; 0 = never). Checked on the bloom's re-check, so it is never more often than recheckTicks.").defineInRange("xpTicks", 4800, 0, 720000);
        BLOOM_XP_AMOUNT = b.comment("XP in each orb's worth an open bloom condenses and holds.").defineInRange("xpAmount", 2, 1, 100);
        BLOOM_XP_STORE = b.comment("Most orbs' worth of XP a bloom holds; a full bloom condenses no more until it lets go (16 at most).").defineInRange("xpStoreMax", 8, 1, 16);
        BLOOM_CROWD_RADIUS = b.comment("Blocks sideways round a bloom in which other blooms crowd it (its crowding box; economy pass). A wild patch is 7 across.").defineInRange("xpCrowdRadius", 4, 0, 16);
        BLOOM_CROWD_HEIGHT = b.comment("Blocks up and down in a bloom's crowding box (512: the whole height, so bloom layers stacked any distance apart share as one; only chunk sections that may hold a bloom are read).").defineInRange("xpCrowdHeight", 512, 0, 4064);
        BLOOM_CROWD_SHARE = b.comment("Most blooms' worth of XP one crowding box condenses: with more blooms in it than this, each condenses only that share of",
                "its orbs, so a packed or stacked bed is no bigger farm than a wild patch (a wild patch holds 8 at most; 0 turns crowding off).").defineInRange("xpCrowdShare", 8, 0, 4096);
        BLOOM_XP_RELEASE = b.comment("Blocks within which a player makes a bloom let its held XP go as one orb (0 = only a redstone signal does). It drops under the bloom's soil when that space is open (a collector farm), else at the bloom. A redstone signal at the bloom or its soil always lets it go.").defineInRange("xpReleaseRadius", 4.0, 0.0, 16.0);
        GROVE_LUSH_EDGE = b.comment("Lushness of a living domain at its edge, as a share of the Eyrie's (1 there): grove flora (chorus, Breath Moss, Grove Sprouts) thins toward the edge and stops outside.").defineInRange("groveLushnessEdge", 0.35, 0.0, 1.0);
        GROVE_MOSS_PATCHES = b.comment("Breath Moss patches per chunk at a domain's centre (scaled by lushness; world gen).").defineInRange("mossPatchesPerChunk", 0.6, 0.0, 16.0);
        GROVE_MOSS_SIZE = b.comment("Tries to set moss in one Breath Moss patch (world gen).").defineInRange("mossPatchSize", 10, 0, 64);
        GROVE_SPROUTS = b.comment("Grove Sprouts per chunk at a domain's centre (scaled by lushness; world gen).").defineInRange("sproutsPerChunk", 4.0, 0.0, 64.0);
        BREATH_MOSS_LIGHT = b.comment("Light level of Breath Moss.").defineInRange("breathMossLight", 3, 0, 15);
        b.pop();
        b.comment("Ground blocks (ecosystem, Chorus Grove): Void Slate under the islands, the Grove's soils, Scorched End Stone and Breath Moss.").push("ground");
        VOID_SLATE = b.comment("Whether island cores and undersides are Void Slate (world gen).").define("voidSlate", true);
        SLATE_DEPTH = b.comment("Blocks of rock between open air above and the first Void Slate (world gen): the surface stays End Stone.").defineInRange("slateDepth", 10, 1, 128);
        SLATE_JITTER = b.comment("How many blocks the slate line wanders up and down from column to column.").defineInRange("slateJitter", 3, 0, 32);
        HOARD_CHANCE = b.comment("Hoard Crystal: chance that a cube of hoardCrystalCell blocks holds a small vein; only the vein's blocks that would be Void Slate (deep in island cores) become crystal (world gen; 0 turns it off).").defineInRange("hoardCrystalChance", 0.2, 0.0, 1.0);
        HOARD_CELL = b.comment("Hoard Crystal: size in blocks of the cubes veins are spread over (world gen; bigger is rarer).").defineInRange("hoardCrystalCell", 16, 5, 256);
        HOARD_RADIUS = b.comment("Hoard Crystal: largest radius of a vein in blocks (each is 1 to this; world gen).").defineInRange("hoardCrystalVeinRadius", 1.5, 1.0, 4.0);
        HOARD_FILL = b.comment("Hoard Crystal: share of a vein's blocks that are crystal (its centre always is; world gen).").defineInRange("hoardCrystalVeinFill", 0.6, 0.0, 1.0);
        HOARD_LIGHT = b.comment("Hoard Crystal: its light level.").defineInRange("hoardCrystalLight", 3, 0, 15);
        HOARD_XP_MIN = b.comment("Hoard Crystal: least XP one block drops when mined without Silk Touch.").defineInRange("hoardCrystalXpMin", 20, 0, 1000);
        HOARD_XP_MAX = b.comment("Hoard Crystal: most XP one block drops when mined without Silk Touch (before Fortune).").defineInRange("hoardCrystalXpMax", 40, 0, 1000);
        HOARD_FORTUNE_XP = b.comment("Hoard Crystal: extra XP for each level of Fortune on the pickaxe. The total never passes hoardCrystalSteepXp, so making and mining one can't gain XP.").defineInRange("hoardCrystalFortuneXp", 8, 0, 1000);
        HOARD_STEEP_XP = b.comment("Hoard Crystal: XP points poured into End Stone (crouch-use with an empty hand, a level at a time) to set it into a Hoard Crystal. 160 is about ten levels from zero.").defineInRange("hoardCrystalSteepXp", 160, 1, 100000);
        SOIL_RAMP = b.comment("End blocks into a Chorus Grove pocket (from its edge) over which its soil patches grow from none to their full share (world gen).").defineInRange("groveSoilRamp", 48.0, 1.0, 100000.0);
        SOIL_COVER = b.comment("Share of a Chorus Grove's open ground in soil patches (Crusted rim, Pebbled ring, Chorus Loam core) once past the ramp; the rest stays End Stone (world gen).").defineInRange("groveSoilCover", 0.15, 0.0, 1.0);
        SOIL_PATCH_SCALE = b.comment("Rough size in blocks of the Grove's soil patches (the patch field's grid; patches are smaller than this).").defineInRange("groveSoilPatchScale", 14, 2, 512);
        LOAM_DEPTH = b.comment("Blocks of Chorus Loam under a Grove's top layer of loam or Pebbled Loam (world gen).").defineInRange("loamDepth", 2, 0, 16);
        FIREBALL_SCORCH = b.comment("Radius in blocks within which a dragon fireball that lands turns End Stone to Scorched End Stone (0 turns it off).").defineInRange("fireballScorchRadius", 2.5, 0.0, 8.0);
        MOSS_MEAL_RADIUS = b.comment("Blocks sideways bone meal on Breath Moss can spread it.").defineInRange("mossBonemealRadius", 3, 1, 8);
        MOSS_MEAL_TRIES = b.comment("Blocks bone meal on Breath Moss tries to turn to moss (doubled by Domain Coral nearby).").defineInRange("mossBonemealTries", 10, 1, 64);
        MOSS_SPREAD = b.comment("Chance a random tick spreads Breath Moss onto a neighbouring soil block.").defineInRange("mossSpreadChance", 0.02, 0.0, 1.0);
        MOSS_CORAL_RANGE = b.comment("Blocks within which living Domain Coral speeds Breath Moss.").defineInRange("mossCoralRange", 4, 0, 16);
        MOSS_CORAL_BOOST = b.comment("How many times faster Breath Moss spreads with Domain Coral in range.").defineInRange("mossCoralBoost", 4.0, 1.0, 64.0);
        MOSS_CARPET = b.comment("Chance each block bone meal turns to moss also gets a Breath Moss Carpet on top.").defineInRange("mossCarpetChance", 0.1, 0.0, 1.0);
        MOSS_SPROUT = b.comment("Chance each block bone meal turns to moss also gets a Grove Sprout on top.").defineInRange("mossSproutChance", 0.04, 0.0, 1.0);
        b.pop();
        b.comment("Wyrms (bestiary sphere 3): lesser wingless draconics of active domains; their shed scales craft into Phantom Membrane.").push("wyrms");
        WYRM_XP = b.comment("XP a Wyrm gives when a player kills it (it fights back; a Breath Grazer gives 1 to 3).").defineInRange("xp", 3, 0, 10000);
        WYRM_SHED_MIN = b.comment("Fewest ticks between a nourished Wyrm's shed scales.").defineInRange("shedMinTicks", 6000, 20, 720000);
        WYRM_SHED_MAX = b.comment("Most ticks between a nourished Wyrm's shed scales.").defineInRange("shedMaxTicks", 12000, 20, 720000);
        WYRM_BURST_RANGE = b.comment("Blocks from a Wyrm's side within which a player sets off its harmless breath burst.").defineInRange("burstRange", 2.5, 0.5, 16.0);
        WYRM_BURST_PUSH = b.comment("How hard the burst pushes the player away.").defineInRange("burstPush", 1.2, 0.0, 8.0);
        WYRM_BURST_COOLDOWN = b.comment("Ticks before a Wyrm can burst again.").defineInRange("burstCooldown", 100, 1, 72000);
        WYRM_SEEK = b.comment("Blocks within which a Wyrm drifts to a breath cloud.").defineInRange("seekRange", 32, 4, 128);
        WYRM_HEIGHT_MIN = b.comment("Fewest blocks above the ground a Wyrm drifts (mid-height).").defineInRange("heightMin", 10, 2, 128);
        WYRM_HEIGHT_MAX = b.comment("Most blocks above the ground a Wyrm drifts.").defineInRange("heightMax", 24, 2, 128);
        WYRM_INTERVAL = b.comment("Ticks between spawn attempts per player in an active domain.").defineInRange("spawnInterval", 400, 1, 72000);
        WYRM_BASE_CAP = b.comment("Wyrms within spawnRange of a player in a freshly (re)summoned domain (0 turns spawning off).").defineInRange("baseCap", 1, 0, 64);
        WYRM_PER_DAY = b.comment("Extra Wyrms allowed per Minecraft day the domain has stood.").defineInRange("capPerDay", 0.25, 0.0, 64.0);
        WYRM_MAX_CAP = b.comment("Most Wyrms within spawnRange of a player in the oldest domains.").defineInRange("maxCap", 4, 0, 64);
        WYRM_RANGE = b.comment("Blocks around a player where Wyrms are counted and spawned (never closer than a third of it).").defineInRange("spawnRange", 64, 16, 128);
        SHADOW_INTERVAL = b.comment("Ticks between Wyrm-shadow phantom spawn attempts per player in the End.").defineInRange("shadowInterval", 600, 1, 72000);
        SHADOW_CHANCE = b.comment("Chance per attempt that a shadow appears by a Wyrm near the player.").defineInRange("shadowChance", 0.25, 0.0, 1.0);
        SHADOW_CAP = b.comment("Most Wyrm-shadow phantoms within shadowRange of a player (0 turns them off).").defineInRange("shadowCap", 2, 0, 32);
        SHADOW_RANGE = b.comment("Blocks around a player where Wyrms cast shadows and shadows are counted.").defineInRange("shadowRange", 48, 8, 128);
        SHADOW_CAT_RADIUS = b.comment("Blocks around a tamed cat where no shadow appears.").defineInRange("shadowCatRadius", 32, 0, 128);
        SHADOW_MEMBRANE = b.comment("Chance each Phantom Membrane a slain shadow would drop is kept.").defineInRange("shadowMembraneChance", 0.5, 0.0, 1.0);
        b.pop();
        b.comment("Breath Grazer behaviour (T10): high cruising, swoops to graze flowers, colour variants.").push("grazerBehaviour");
        GB_CRUISE_MIN = b.comment("Fewest blocks above the ground a wandering Grazer cruises.").defineInRange("cruiseMin", 10, 2, 128);
        GB_CRUISE_MAX = b.comment("Most blocks above the ground a wandering Grazer cruises.").defineInRange("cruiseMax", 18, 2, 128);
        GB_SWOOP_MIN = b.comment("Fewest ticks between a Grazer's swoops down to graze a flower.").defineInRange("swoopMinTicks", 400, 20, 72000);
        GB_SWOOP_MAX = b.comment("Most ticks between a Grazer's swoops.").defineInRange("swoopMaxTicks", 1200, 20, 72000);
        GB_FLOWER_RANGE = b.comment("Blocks sideways within which a Grazer spots a flower (Breathbloom, chorus flower) to swoop on.").defineInRange("flowerRange", 24, 4, 64);
        GB_GRAZE_TICKS = b.comment("Ticks a Grazer grazes over a flower before it rises again.").defineInRange("grazeTicks", 100, 10, 2400);
        GB_SWOOP_SPEED = b.comment("Blocks a tick at the bottom of a swoop.").defineInRange("swoopSpeed", 0.55, 0.05, 2.0);
        GB_ORB_HITBOX = b.comment("Width of each orb's own hitbox, in blocks.").defineInRange("orbHitbox", 0.6, 0.2, 2.0);
        GB_BOB = b.comment("How strongly an idle Grazer bobs up and down (blocks a tick at the peak).").defineInRange("bob", 0.012, 0.0, 0.2);
        GB_GROVE_LAV = b.comment("Share of pale lavender Grazers in the Chorus Grove and elsewhere (violet takes what lavender and rose-gold leave).").defineInRange("groveLavender", 0.15, 0.0, 1.0);
        GB_GROVE_ROSE = b.comment("Share of rose-gold Grazers in the Chorus Grove and elsewhere.").defineInRange("groveRoseGold", 0.05, 0.0, 1.0);
        GB_ROOST_ROSE = b.comment("Share of rose-gold Grazers near the Roost (lavender as in the Grove).").defineInRange("roostRoseGold", 0.25, 0.0, 1.0);
        GB_ROOST_RANGE = b.comment("Blocks from a domain's perch that count as near the Roost for the colour roll.").defineInRange("roostRange", 160, 0, 4096);
        GB_MARGIN_LAV = b.comment("Share of pale lavender Grazers in the First Margin.").defineInRange("marginLavender", 0.85, 0.0, 1.0);
        GB_MARGIN_ROSE = b.comment("Share of rose-gold Grazers in the First Margin.").defineInRange("marginRoseGold", 0.05, 0.0, 1.0);
        b.pop();
        b.comment("Wyrm behaviour (T10): resting curled in ground nooks, swoops, and the anger warning before it fights back.").push("wyrmBehaviour");
        WB_REST_CHECK = b.comment("Ticks between a Wyrm's thoughts of resting.").defineInRange("restCheckTicks", 400, 20, 72000);
        WB_REST_CHANCE = b.comment("Chance at each of those that it goes to find a nook and curl up.").defineInRange("restChance", 0.25, 0.0, 1.0);
        WB_REST_MIN = b.comment("Fewest ticks a Wyrm rests curled up.").defineInRange("restMinTicks", 1200, 20, 72000);
        WB_REST_MAX = b.comment("Most ticks a Wyrm rests curled up.").defineInRange("restMaxTicks", 3600, 20, 72000);
        WB_NOOK_RANGE = b.comment("Blocks sideways a Wyrm looks for a one- or two-block hollow in the ground to rest in.").defineInRange("nookRange", 12, 2, 32);
        WB_ANGER_TICKS = b.comment("Ticks of the anger warning a hit Wyrm gives before it fights back (20 = one second).").defineInRange("angerTicks", 20, 0, 200);
        WB_AGGRO_TICKS = b.comment("Ticks an angered Wyrm keeps after whoever hit it.").defineInRange("aggroTicks", 600, 20, 72000);
        WB_ATTACK_DAMAGE = b.comment("Damage of an angered Wyrm's bite.").defineInRange("attackDamage", 4.0, 0.0, 100.0);
        WB_ATTACK_COOLDOWN = b.comment("Ticks between an angered Wyrm's bites.").defineInRange("attackCooldown", 24, 1, 1200);
        WB_SWOOP_CHANCE = b.comment("Chance a drifting Wyrm's next move is a swoop (down and up again, faster).").defineInRange("swoopChance", 0.25, 0.0, 1.0);
        b.pop();
        b.comment("Sound and music (docs/16).").push("sound");
        HORN_ECHO = b.comment("A goat horn blown in the End echoes back through the void, lower and longer.").define("hornEcho", true);
        HORN_ECHO_DELAY = b.comment("Ticks before a horn's first echo; the second comes twice as late.").defineInRange("hornEchoDelay", 14, 1, 200);
        END_MUSIC = b.comment("Play the mod's End music: pieces for each biome, a living domain, the sky and a dragon fight. Off: vanilla's End music everywhere.").define("endMusic", true);
        MusicConfig.define(b);
        AmbienceConfig.define(b);
        DRIFTER_CALL = b.comment("Average ticks between a Void Drifter's calls.").defineInRange("drifterCallInterval", 400, 20, 72000);
        WEATHER_SOUNDS = b.comment("Domain weather has its own sounds (T19): a storm's bed and far rumbles, the Hush's onset, Ember Fall's crackle, a Mote Swarm's chimes.").define("weatherSounds", true);
        DEEP_WATER_REACH = b.comment("How far off (blocks) Tearspouts and the Hanging Waters' falls are heard. 0 turns their sounds off.").defineInRange("deepWaterSoundReach", 24, 0, 48);
        DEEP_WATER_SAMPLES = b.comment("Blocks round you looked at each tick for a Tearspout or a fall to sound.").defineInRange("deepWaterSoundSamples", 96, 1, 1024);
        QUIET_SPOUT_VOLUME = b.comment("Volume of a quiet Tearspout's rush (a living one is 1).").defineInRange("quietSpoutVolume", 0.5, 0.0, 1.0);
        QUIET_SPOUT_PITCH = b.comment("Pitch of a quiet Tearspout's rush (a living one is 1).").defineInRange("quietSpoutPitch", 0.7, 0.5, 2.0);
        STORM_RUMBLE_CHANCE = b.comment("Chance a tick, in a full Dragon Storm, of a far rumble.").defineInRange("stormRumbleChance", 0.008, 0.0, 1.0);
        EMBER_CRACKLE_CHANCE = b.comment("Chance a tick, in a full Ember Fall, of an ember crackling near you.").defineInRange("emberCrackleChance", 0.03, 0.0, 1.0);
        SWARM_CHIME_CHANCE = b.comment("Chance a tick, in a full Mote Swarm, of a mote's chime.").defineInRange("swarmChimeChance", 0.02, 0.0, 1.0);
        EYRIE_ADDITIONS_CHANCE = b.comment("Chance a second, on the Eyrie's own island (the Enhanced Grove) while its domain lives, of a far dragon sound,",
                "wingbeats, a crystal hum or chains, on top of the grove's own bed. 0 turns it off.").defineInRange("eyrieAdditionsChance", 0.06, 0.0, 1.0);
        EYRIE_ADDITIONS_DISTANCE = b.comment("How far off (blocks) the Eyrie's additions sound.").defineInRange("eyrieAdditionsDistance", 6.0, 0.0, 64.0);
        b.pop();
        b.comment("Wyrm eggs: two adult Wyrms sharing a large chorus tree in an old living domain lay an egg in its crown; no player breeding.").push("wyrmEggs");
        EGG_DOMAIN_DAYS = b.comment("Days a domain must have stood alive (since the world began, or its resummon) before Wyrms nest in it.").defineInRange("oldDomainDays", 5, 0, 10000);
        EGG_CHECK = b.comment("Ticks between an adult Wyrm's checks for a tree to nest in.").defineInRange("checkTicks", 600, 20, 72000);
        EGG_CHANCE = b.comment("Chance per check, when every condition holds, that an egg is laid.").defineInRange("layChance", 0.25, 0.0, 1.0);
        EGG_TREE_RANGE = b.comment("Blocks across (horizontally) from a Wyrm it looks for a large chorus tree's crown.").defineInRange("treeRange", 12, 1, 48);
        EGG_TREE_DEPTH = b.comment("Blocks above and below a Wyrm it looks for a large chorus tree's crown.").defineInRange("treeDepth", 32, 1, 96);
        EGG_PAIR_RANGE = b.comment("Both adult Wyrms must be within this many blocks of the crown to share its grove.").defineInRange("pairRange", 16, 2, 64);
        EGG_TREE_COOLDOWN = b.comment("Ticks before the same tree takes another egg.").defineInRange("treeCooldown", 72000, 0, 7200000);
        EGG_AREA_RADIUS = b.comment("Blocks around a tree in which recent nests are counted against areaCap.").defineInRange("areaRadius", 64, 0, 512);
        EGG_AREA_CAP = b.comment("Most nests laid within areaRadius during one treeCooldown (0 turns laying off).").defineInRange("areaCap", 2, 0, 64);
        EGG_MIN_TRUNK = b.comment("Fewest Chorus Pith blocks between a tree's amethyst core and its crown for it to count as a large tree.").defineInRange("minTrunk", 3, 1, 64);
        EGG_NEST_REACH = b.comment("Blocks round the top of the trunk searched for a spot in the crown to lay in.").defineInRange("nestReach", 3, 1, 8);
        EGG_NO_TREE = b.comment("Ticks a Wyrm that found no large tree near skips its search, unless it has moved more than half of treeRange.").defineInRange("noTreeRecheckTicks", 2400, 0, 72000);
        EGG_HATCH = b.comment("Ticks an egg takes to hatch, counted only while it lies in the End in a living domain or a Heart's zone.").defineInRange("hatchTicks", 24000, 3, 7200000);
        EGG_HATCH_MIN = b.comment("Fewest hatchlings from one egg.").defineInRange("hatchMin", 1, 1, 8);
        EGG_HATCH_MAX = b.comment("Most hatchlings from one egg.").defineInRange("hatchMax", 2, 1, 8);
        HATCHLING_GROW = b.comment("Ticks a hatchling coils round its tree before it grows up and joins the adults.").defineInRange("hatchlingGrowTicks", 24000, 1, 7200000);
        HATCHLING_LEASH = b.comment("Blocks from its tree a hatchling strays.").defineInRange("hatchlingLeash", 8, 2, 64);
        HATCHLING_SCALE = b.comment("A hatchling's size against an adult's.").defineInRange("hatchlingScale", 0.4, 0.1, 1.0);
        b.pop();
        b.comment("Chorus Crawlers (bestiary sphere 2): insect-like colonies in Chorus Nests and Chorus Hives that grow chorus, turn it stable or unstable and charge its fruit.").push("crawler");
        CRAWLER_CAPACITY = b.comment("Crawlers a nest or hive holds.").defineInRange("hiveCapacity", 3, 1, 16);
        CRAWLER_HOP = b.comment("Farthest a Crawler phases in one hop, blocks (doubled in a Drift field, halved for a nymph); also how far from its hive it feeds.").defineInRange("hopRange", 8, 1, 32);
        CRAWLER_FEEDS_WEAVE = b.comment("Feeds by a crafted hive's Crawlers between two weaves: each weave turns one more block of the plant the hive tends (lowest first) stable or unstable, then, with the whole plant turned, charges one ripe bud. Wild nest Crawlers never weave.").defineInRange("feedsToWeave", 4, 1, 1000);
        CRAWLER_SEED_UNSTABLE = b.comment("Chance a hive seeds its plain plant unstable rather than stable, when no stable or unstable chorus grows within tendRange of it (if one does, the nearest one's type is carried over).").defineInRange("seedUnstableChance", 0.5, 0.0, 1.0);
        CRAWLER_WEAVE_TICKS = b.comment("Ticks a weave takes (a crack-like overlay fills on the block; progress is kept if the Crawler is interrupted).").defineInRange("weaveTicks", 400, 1, 24000);
        CRAWLER_TEND_RANGE = b.comment("Blocks round a crafted hive within which it picks the one chorus plant it tends (the nearest).").defineInRange("tendRange", 8, 1, 32);
        CRAWLER_TELEPORT_GAP = b.comment("Crawlers walk and climb along chorus; they phase (teleport) only across a gap wider than this many blocks that they can't walk, or when fleeing.").defineInRange("teleportGap", 3.0, 0.0, 32.0);
        CRAWLER_CLIMB_SPEED = b.comment("How fast a Chorus Crawler climbs a stalk, blocks a second.").defineInRange("climbSpeed", 1.6, 0.1, 10.0);
        CRAWLER_STALK_REST = b.comment("Ticks a Chorus Crawler with nothing to do rests on a stalk before it climbs down.").defineInRange("stalkRestTicks", 400, 1, 72000);
        CRAWLER_STUCK_TICKS = b.comment("Ticks a walking Crawler may make no headway before it phases instead (if the gap allows).").defineInRange("stuckTicks", 60, 1, 1200);
        CRAWLER_STUCK_RISE = b.comment("Blocks above its feet a spot must stand for a Crawler stuck within teleportGap of it to phase up there (a sheer rise, a hanging nest); a gap that narrow on the level or below it never phases over.").defineInRange("stuckRise", 1.2, 0.5, 16.0);
        CRAWLER_STUCK_LAST = b.comment("Ticks a Crawler may make no headway at all before it phases anyway, even over a gap no wider than teleportGap (a last resort, so a spot it can never walk to does not hold it for good).").defineInRange("stuckLastResortTicks", 400, 1, 72000);
        CRAWLER_TRUNK_NEST = b.comment("Chance a generated pith tree's trunk holds a Chorus Nest in a hollow (world gen).").defineInRange("trunkNestChance", 0.3, 0.0, 1.0);
        CRAWLER_UNTENDED_DAYS = b.comment("Days after a Crawler last fed in a chunk that a Stabilised Chorus flower there still grows stabilised without a domain.").defineInRange("untendedDays", 3, 0, 1000);
        CRAWLER_FILL_LEVELS = b.comment("Deposits that fill a hive (the hive's look changes at its top level, 5).").defineInRange("fillLevels", 5, 1, 5);
        CRAWLER_SCATTER = b.comment("Ticks Crawlers stay away after a hive is sheared with them home and no lit campfire beneath it.").defineInRange("scatterTicks", 24000, 0, 720000);
        CRAWLER_FIRST_RANGE = b.comment("Crawlers leave their hive when one of the First comes this close, blocks (0: never).").defineInRange("firstRange", 8, 0, 64);
        CRAWLER_FEEDS_FULL = b.comment("Feeds that fill a Crawler, after which it goes home to deposit its load.").defineInRange("feedsToFill", 4, 1, 64);
        CRAWLER_FEED_TICKS = b.comment("Ticks one feed takes: the Crawler clings to the plant and chews (a crack-like overlay fills on the block; progress is kept if interrupted).").defineInRange("feedTicks", 120, 1, 2400);
        CRAWLER_FEED_INTERVAL = b.comment("Ticks a Crawler waits between feeds.").defineInRange("feedInterval", 100, 1, 24000);
        CRAWLER_REST = b.comment("Ticks a Crawler stays in its hive before going out again.").defineInRange("restTicks", 600, 1, 72000);
        CRAWLER_SHEAR_MIN = b.comment("Fewest fruit shears take from a full hive.").defineInRange("shearFruitMin", 2, 0, 64);
        CRAWLER_SHEAR_MAX = b.comment("Most fruit shears take from a full hive.").defineInRange("shearFruitMax", 4, 0, 64);
        CRAWLER_KILL_MIN = b.comment("Fewest fruit a full Crawler drops when killed.").defineInRange("killFruitMin", 1, 0, 64);
        CRAWLER_KILL_MAX = b.comment("Most fruit a full Crawler drops when killed.").defineInRange("killFruitMax", 2, 0, 64);
        CRAWLER_LITTER = b.comment("Chance a feed drops a Chorus Litter under the plant.").defineInRange("litterChance", 0.15, 0.0, 1.0);
        CRAWLER_BOOST_TICKS = b.comment("Ticks a hive's Crawlers fill faster after a Breath Grazer or a breath cloud drifts over it.").defineInRange("breathBoostTicks", 1200, 0, 72000);
        CRAWLER_BOOST_FACTOR = b.comment("How much faster they fill then (each feed counts this many times).").defineInRange("breathBoostFactor", 2, 1, 16);
        CRAWLER_NEST_PLAYER = b.comment("A natural nest lets its Crawlers out only while a player is within this many blocks.").defineInRange("nestPlayerRange", 32, 4, 128);
        CRAWLER_NEST_REGROW = b.comment("Ticks an under-filled natural nest takes to gain a Crawler (a wild colony renews itself).").defineInRange("nestRegrowTicks", 24000, 20, 720000);
        CRAWLER_NEST_MIN = b.comment("Fewest Crawlers in a nest when it generates.").defineInRange("nestCrawlersMin", 2, 0, 16);
        CRAWLER_NEST_MAX = b.comment("Most Crawlers in a nest when it generates.").defineInRange("nestCrawlersMax", 3, 0, 16);
        CRAWLER_NEST_HANG_MIN = b.comment("Lowest a generated nest hangs off its chorus stem, blocks above the plant's root.").defineInRange("nestHangMin", 2, 1, 16);
        CRAWLER_NEST_HANG_MAX = b.comment("Highest a generated nest hangs off its chorus stem, blocks above the plant's root.").defineInRange("nestHangMax", 5, 1, 16);
        CRAWLER_NEST_THICKET = b.comment("Chorus plants a Chorus Grove nest chunk grows for its colony where no chorus stood to hang the nest on (0: no nest there).").defineInRange("nestThicket", 3, 0, 8);
        CRAWLER_DRAW_RANGE = b.comment("Blocks within which a crafted hive with room draws in nest-dwelling or homeless Crawlers.").defineInRange("hiveDrawRange", 16, 0, 64);
        CRAWLER_NYMPH_TICKS = b.comment("Ticks a nymph stays near the hive before it works.").defineInRange("nymphTicks", 24000, 20, 720000);
        CRAWLER_SCAN_SAMPLES = b.comment("Random spots a Crawler checks each time it looks for chorus to feed on (it doesn't scan the whole cube in reach).").defineInRange("scanSamples", 256, 1, 4096);
        CRAWLER_NEST_GROVE = b.comment("Chance of a Chorus Nest in a Chorus Grove chunk (world gen); with no chorus to hang on it brings a thicket (nestThicket).").defineInRange("nestChanceGrove", 0.12, 0.0, 1.0);
        CRAWLER_NEST_WASTES = b.comment("The same chance in the rest of the End (world gen).").defineInRange("nestChanceWastes", 0.02, 0.0, 1.0);
        b.pop();
        b.comment("The Dead Lattice (docs/07)").push("deadLattice");
        DEAD_SPACING = b.comment("Blocks between pocket rooms in the Dead Lattice dimension (a grid 256 wide). A world keeps the value it had when its first pocket was made.")
                .defineInRange("pocketSpacing", 1024, 64, 65536);
        b.pop();
        b.comment("The Eyrie (T13): the nest round the perch, the Eyrie Spire, the Enhanced Grove and the dragon at rest.").push("eyrie");
        NEST_RADIUS = b.comment("Blocks round the perch where the Roost lays its own patchwork of scorched and worn ground (world gen); never less than the dragon's hill, whose foot perchRise sets. The wider lifeless zone is the breath zone below.").defineInRange("nestClearRadius", 26, 0, 96);
        BREATH_ZONE_MIN = b.comment("The breath zone round every perch, in every biome: the dragon's breath hangs too thick there for anything to live, so no trees, chorus, flora, coral or moss grow and no creature spawns (world gen and natural spawns; the dragon and its fight's mobs excepted). Its radius wanders round the perch with low noise and differs per Eyrie by luck, never under this many blocks.").defineInRange("breathZoneMinRadius", 48, 0, 256);
        BREATH_ZONE_AVG = b.comment("The breath zone's usual radius: an Eyrie's luck and the noise round it centre here.").defineInRange("breathZoneAverageRadius", 64, 0, 256);
        BREATH_ZONE_MAX = b.comment("The breath zone's radius never passes this many blocks.").defineInRange("breathZoneMaxRadius", 96, 0, 256);
        BREATH_ZONE_EDGE = b.comment("Blocks of loose, ragged fringe at the breath zone's edge, where life thins in and the scorched ground thins out.").defineInRange("breathZoneEdge", 12, 0, 64);
        BREATH_ZONE_SPAWNS = b.comment("Whether natural spawns (vanilla and the mod's own spawners) are refused in the breath zone.").define("breathZoneNoSpawns", true);
        DOMAIN_ENDERMAN_LIGHT = b.comment("Inside a dragon domain (living or quiet), Endermen spawn naturally at block light up to this (the End's own limit is 0), so the domain's glowing ground (Breath Moss, Breathblooms, coral) does not keep them out. A torch-lit base still does, closer in. 0 = the End's own rule.").defineInRange("domainEndermanLight", 7, 0, 15);
        BURN_CORE = b.comment("Share of the breath zone's radius round the perch that is a solid core of Scorched End Stone (world gen).").defineInRange("burnCore", 0.40, 0.0, 1.0);
        BURN_FANS = b.comment("Burn fans the dragon's breath throws out round each perch, streaked away from it (world gen).").defineInRange("burnFans", 11, 0, 32);
        BURN_REACH = b.comment("How far the longest burn fans run, as a share of the breath zone's radius (world gen).").defineInRange("burnReach", 1.15, 0.0, 2.0);
        BURN_STREAKS = b.comment("Streaks round a full circle that fray the burn fans into rays (world gen).").defineInRange("burnStreaks", 40, 4, 256);
        BURN_RIM = b.comment("Share of the breath zone's radius, in from its edge, that is bleached pale (Worn End Stone; world gen).").defineInRange("burnRim", 0.28, 0.0, 1.0);
        BREATH_ZONE_HAZE = b.comment("Faint breath haze motes shown to a player in the breath zone each second (0 = none).").defineInRange("breathZoneHaze", 6, 0, 64);
        PILLAR_GAP = b.comment("Degrees of the pillar ring left open toward the Eyrie centre, where the Spire and its bridge look at the perch.").defineInRange("pillarGapDegrees", 80.0, 0.0, 180.0);
        NEST_SHARDS = b.comment("Fallen pillar shards lying round the nest.").defineInRange("pillarShards", 4, 0, 16);
        NEST_PILES = b.comment("Shed-scale piles on Worn End Stone round the nest.").defineInRange("scalePiles", 7, 0, 32);
        NEST_RIBS = b.comment("Great ribs standing round the nest's hollow, curling in over it (0: none).").defineInRange("nestRibs", 9, 0, 16);
        NEST_SPOILS = b.comment("Things in the hoard the dragon has heaped against the back of its hollow: Hoard Crystals, urns, pieces of the cities (0: none).")
                .defineInRange("nestSpoils", 11, 0, 24);
        NEST_CRADLES = b.comment("Crystal cradle alcoves cut into the nest's terraces.").defineInRange("cradleAlcoves", 4, 0, 12);
        NEST_TERRACE = b.comment("Blocks of rise between the ledges of the nest hill's shelves (world gen).").defineInRange("terraceStep", 3, 1, 8);
        var md = io.github.rowena151.endoverhaul.dragon.NestMassif.Params.DEFAULT;
        M_STRETCH = b.comment("The nest hill as a massif, not a cone (world gen): how much longer its footprint runs along its long axis than across it (0: round).").defineInRange("massifStretch", md.stretch(), 0.0, 0.6);
        M_LOBES = b.comment("Strength of the slow angular noise that lobes the nest hill's footprint.").defineInRange("massifLobes", md.lobes(), 0.0, 0.5);
        M_GENTLE = b.comment("Blocks down per block out down the nest hill's gentle skirt (a long tongue roughly across from the cliff).").defineInRange("massifGentleSlope", md.gentleSlope(), 0.3, 2.0);
        M_FLANK = b.comment("Blocks down per block out on the rest of the nest hill's flanks.").defineInRange("massifFlankSlope", md.flankSlope(), 0.3, 3.0);
        M_CLIFF = b.comment("Blocks down per block out on the nest hill's cliff side.").defineInRange("massifCliffSlope", md.cliffSlope(), 0.5, 6.0);
        M_CLIFF_W = b.comment("Half-width (radians) of the arc of the nest hill that breaks off as a cliff (0: none).").defineInRange("massifCliffWidth", md.cliffWidth(), 0.0, 1.5);
        M_SKIRT_W = b.comment("Half-width (radians) of the nest hill's gentle skirt.").defineInRange("massifSkirtWidth", md.skirtWidth(), 0.0, 2.0);
        M_SKIRT_SKEW = b.comment("How far (radians) the gentle skirt swings off straight across from the cliff, one way or the other.").defineInRange("massifSkirtSkew", md.skirtSkew(), 0.0, 1.5);
        M_PEAK_H = b.comment("How far the nest hill's sub-peak stands over the hollow's rim level (give or take a third; 0: none).").defineInRange("massifPeakHeight", md.peakHeight(), 0.0, 12.0);
        M_PEAK_D = b.comment("Blocks from the perch to the nest hill's sub-peak (give or take a fifth).").defineInRange("massifPeakDistance", md.peakDistance(), 12.0, 30.0);
        M_PEAK_S = b.comment("Blocks down per block away from the sub-peak.").defineInRange("massifPeakSlope", md.peakSlope(), 0.5, 4.0);
        M_SHOULDERS = b.comment("Lower shoulders standing out of the nest hill's flanks.").defineInRange("massifShoulders", md.shoulders(), 0, 4);
        M_SHOULDER_DROP = b.comment("How far below the hill's top a shoulder's flat top lies (from two fifths to eight fifths of it).").defineInRange("massifShoulderDrop", md.shoulderDrop(), 1.0, 14.0);
        M_SHOULDER_D = b.comment("Blocks from the perch to a shoulder (give or take a fifth).").defineInRange("massifShoulderDistance", md.shoulderDistance(), 14.0, 40.0);
        M_BUTTRESSES = b.comment("Buttress spurs running down the nest hill's flanks.").defineInRange("massifButtresses", md.buttresses(), 0, 12);
        M_BUTTRESS_H = b.comment("How far a buttress stands proud of the slope.").defineInRange("massifButtressHeight", md.buttressHeight(), 0.0, 8.0);
        M_BUTTRESS_W = b.comment("Half-width of a buttress in blocks.").defineInRange("massifButtressWidth", md.buttressWidth(), 1.0, 8.0);
        M_GULLIES = b.comment("Gullies cut down the nest hill's flanks.").defineInRange("massifGullies", md.gullies(), 0, 12);
        M_GULLY_D = b.comment("How deep a gully is cut (from the crown down, so the hill's top edge is notched).").defineInRange("massifGullyDepth", md.gullyDepth(), 0.0, 8.0);
        M_TILT = b.comment("How far the nest hill's whole flank is raised on its sub-peak's side and lowered across from it.").defineInRange("massifTilt", md.tilt(), 0.0, 8.0);
        M_SHELF = b.comment("Share of the nest hill round (0..1) whose flank breaks into shelves of ledges and risers (eyrie.terraceStep apart).").defineInRange("massifShelfShare", md.shelfShare(), 0.0, 1.0);
        M_BREACH = b.comment("Half-width (radians) round the north breach and scree spur kept free of the sub-peak, shoulders, buttresses and cliff.").defineInRange("massifBreachHalfWidth", md.breachHalfWidth(), 0.2, 1.5);
        var mr = md.relief();
        M_WARP = b.comment("Blocks the nest hill's massif is pushed about by a slow noise, so its ridges and spurs wander (world gen; 0: dead straight).").defineInRange("massifWarp", mr.warp(), 0.0, 10.0);
        M_WARP_S = b.comment("Grid (blocks) of the noise that pushes the nest hill's massif about.").defineInRange("massifWarpScale", mr.warpScale(), 4.0, 48.0);
        M_CURVE = b.comment("Blocks each bearing of the nest hill's slope swells out or sinks in part way down (a rounded brow or a hollow; 0: straight slopes).").defineInRange("massifCurve", mr.curve(), 0.0, 8.0);
        M_CURVE_D = b.comment("Blocks below the nest hill's top over which its slopes swell and hollow (its foot stays put).").defineInRange("massifCurveDepth", mr.curveDepth(), 4.0, 40.0);
        M_UNDUL = b.comment("Blocks of rise and fall a mid-frequency noise lays over the nest hill's flanks, so no face is a plane (0: none).").defineInRange("massifUndulation", mr.undulation(), 0.0, 4.0);
        M_UNDUL_S = b.comment("Grid (blocks) of that noise (an octave at twice it and one at a third of it).").defineInRange("massifUndulationScale", mr.undulationScale(), 3.0, 24.0);
        M_KNOLLS = b.comment("Lower knolls standing out of the nest hill's flank across from its sub-peak.").defineInRange("massifKnolls", mr.knolls(), 0, 2);
        M_KNOLL_DROP = b.comment("How far below the nest hill's top a knoll's crown lies (give or take a third).").defineInRange("massifKnollDrop", mr.knollDrop(), 0.0, 14.0);
        M_KNOLL_D = b.comment("Blocks from the perch to a knoll (give or take a fifth).").defineInRange("massifKnollDistance", mr.knollDistance(), 14.0, 40.0);
        M_LEDGE_WANDER = b.comment("Blocks a shelf's ledge on the nest hill wanders up and down along its length (0: level ledges).").defineInRange("massifLedgeWander", mr.ledgeWander(), 0.0, 6.0);
        M_LEDGE_BREAK = b.comment("Share (0..1) of each shelf's ledge on the nest hill that has crumbled away, each ledge in its own places.").defineInRange("massifLedgeBreak", mr.ledgeBreak(), 0.0, 1.0);
        M_BENCH = b.comment("Blocks of drop a bench part way down the nest hill's sub-peak, shoulders and knolls holds back (0: none).").defineInRange("massifBench", mr.bench(), 0.0, 10.0);
        M_HORN = b.comment("How far below the sub-peak's top a second horn beside it stands (give or take two fifths; 0: none).").defineInRange("massifHorn", mr.horn(), 0.0, 12.0);
        M_KNOB_REACH = b.comment("Blocks out from a knob's crown (sub-peak, shoulder, knoll) its own slope runs before it eases into a sloping bench and then drops on steeper (0: one slope all the way down).").defineInRange("massifKnobReach", mr.knobReach(), 0.0, 30.0);
        SPIRE = b.comment("Whether the Eyrie Spire (and its forecourt with the Eyrie portal) generates.").define("spire", true);
        SPIRE_OFFSET = b.comment("Blocks from the Eyrie centre toward the perch at which the Spire stands (its portal is at the centre).").defineInRange("spireOffset", 18, 12, 40);
        SPIRE_YARD = b.comment("Each Eyrie Spire has a yard beside its forecourt that shows what the First did there for the dragon.").define("spireYard", true);
        SPIRE_DEBRIS = b.comment("Pieces of debris drifting round the Spire.").defineInRange("spireDebris", 14, 0, 64);
        SPIRE_CHORUS_MARGIN = b.comment("Extra blocks round the Spire's footprint where wild chorus does not root (a chorus plant sprawls up to 8 blocks), so the tower is not hidden in it (world gen).").defineInRange("spireChorusMargin", 8, 0, 32);
        GROVE_RADIUS = b.comment("Blocks past the Eyrie's vanilla Wastes clearing (biomes.eyrieWastesRadius) that are the Enhanced Grove: the Grove pockets nearest the Eyrie grow denser; the clearing itself stays plain End Stone but counts for its spawns, sound and weather.").defineInRange("enhancedGroveRadius", 180, 0, 1000);
        GROVE_FACTOR = b.comment("How many times as many pith trees, Breathbloom patches and Domain Coral patches the Enhanced Grove grows.").defineInRange("enhancedGroveFactor", 2.0, 1.0, 8.0);
        GROVE_GRAZERS = b.comment("How many times as many Breath Grazers the Enhanced Grove holds (their cap).").defineInRange("enhancedGrazerFactor", 1.5, 1.0, 8.0);
        GROVE_NESTS = b.comment("Extra Wyrm nests allowed in an area of the Enhanced Grove (added to wyrmEggs.areaCap).").defineInRange("enhancedWyrmNests", 1, 0, 8);
        AT_REST = b.comment("The dragon at rest: unprovoked, it sits on its perch most of the time and now and then flies a circle and comes back.").define("dragonAtRest", true);
        SIT_MIN = b.comment("Fewest ticks a calm dragon sits on its perch between flights.").defineInRange("sitMinTicks", 3600, 100, 72000);
        SIT_MAX = b.comment("Most ticks a calm dragon sits on its perch between flights.").defineInRange("sitMaxTicks", 7200, 100, 72000);
        FLIGHT_MIN = b.comment("Fewest ticks a calm dragon's flight lasts before it lands again.").defineInRange("flightMinTicks", 600, 100, 72000);
        FLIGHT_MAX = b.comment("Most ticks a calm dragon's flight lasts.").defineInRange("flightMaxTicks", 1200, 100, 72000);
        CALM_AFTER = b.comment("Ticks after the last provocation (a player's hit, a crystal broken, a trespass on the dais) before the dragon is calm again.").defineInRange("calmAfterTicks", 1200, 20, 72000);
        TRESPASS = b.comment("A player within this many blocks of the perch post provokes the dragon (0: only attacks do).").defineInRange("trespassRadius", 7, 0, 32);
        b.pop();
        b.comment("Gravity Lift (general list): the Lift Pad's column of End Rod light, and End Rod light columns.").push("lift");
        LIFT_REACH = b.comment("Blocks a Lift Pad's column reaches up before End Rods are added (it stops early at a block or another pad).").defineInRange("reach", 24, 1, 256);
        LIFT_PER_ROD = b.comment("Extra blocks of reach for each End Rod set on a Lift Pad's sides (pointing away from it).").defineInRange("reachPerRod", 8, 0, 64);
        LIFT_MAX_REACH = b.comment("Most blocks a Lift Pad's column can reach, rods and all.").defineInRange("maxReach", 64, 1, 384);
        LIFT_RISE = b.comment("Speed the column carries you up, blocks per tick.").defineInRange("riseSpeed", 0.4, 0.05, 2.0);
        LIFT_SINK = b.comment("Speed you sink while crouching in a column, blocks per tick.").defineInRange("sinkSpeed", 0.2, 0.05, 2.0);
        LIFT_ACCEL = b.comment("Most the column changes your vertical speed in one tick, blocks per tick (smoothness).").defineInRange("acceleration", 0.06, 0.01, 2.0);
        LIFT_EASE = b.comment("Blocks below the top of the column over which the rise eases to a hover.").defineInRange("easeBlocks", 1.5, 0.0, 16.0);
        LIFT_DOMAIN = b.comment("Whether a Lift Pad inside a living dragon domain runs on the domain, with no XP.").define("domainPowered", true);
        LIFT_MAX_XP = b.comment("Most XP points a Lift Pad stores (crouch-use with an empty hand feeds it one level).").defineInRange("maxStoredXp", 1000, 1, 1000000);
        LIFT_DRAIN = b.comment("Ticks of carrying that use up one stored XP point (outside a domain; 0: free).").defineInRange("drainTicks", 40, 0, 72000);
        LIFT_COOLDOWN = b.comment("Ticks after a pad-to-pad hop before another (so a crouch on arrival doesn't drop you straight back).").defineInRange("hopCooldown", 15, 0, 200);
        LIFT_PARTICLES = b.comment("Chance per tick that a powered column shows an End Rod spark (client).").defineInRange("particleChance", 0.35, 0.0, 1.0);
        ROD_COLUMN_MIN = b.comment("End Rods stacked in a straight vertical line that make a light column (0 turns light columns off).").defineInRange("rodColumnMin", 3, 0, 64);
        ROD_COLUMN_FALL = b.comment("Fastest anything falls beside a light column, blocks per tick.").defineInRange("rodColumnMaxFall", 0.18, 0.02, 2.0);
        ROD_COLUMN_RADIUS = b.comment("Blocks sideways from a light column within which a fall is slowed.").defineInRange("rodColumnRadius", 1.0, 0.0, 4.0);
        b.pop();
        b.comment("End Rod uses (2026-12-16): Wayfinder stones, mote perches and Puffwisp roosts.").push("endRods");
        ROD_WAYFINDER = b.comment("Whether an End Rod set on a Wayfinder stone (crying obsidian over obsidian, or over a purpur pillar on obsidian) in the End turns toward the nearest First well.").define("wayfinderStones", true);
        ROD_WAYFINDER_SKIP = b.comment("A Wayfinder stone ignores First wells closer than this many blocks (so one built by a well points on to the next).").defineInRange("wayfinderIgnoreWithin", 96, 0, 4096);
        ROD_MOTE_RANGE = b.comment("Blocks from an End Rod within which a Void Mote is drawn to perch on it (0: motes ignore rods).").defineInRange("motePerchRange", 6, 0, 16);
        ROD_MOTE_CHECK = b.comment("Ticks between a mote's looks for an End Rod to perch on.").defineInRange("motePerchCheckTicks", 100, 10, 6000);
        ROD_MOTE_ROAM = b.comment("Blocks a perched mote drifts about its rod's tip.").defineInRange("motePerchRoam", 1.5, 0.25, 8.0);
        ROD_MOTE_CAP = b.comment("Most motes that perch on one End Rod.").defineInRange("motesPerRod", 3, 1, 16);
        ROD_PUFF_RANGE = b.comment("Blocks from an End Rod within which a wild Puffwisp is drawn to roost about it (0: Puffwisps ignore rods).").defineInRange("puffwispLureRange", 10, 0, 24);
        ROD_PUFF_DEPTH = b.comment("Blocks below itself a Puffwisp looks for an End Rod to roost about (it cruises this far over the ground).").defineInRange("puffwispLureDepth", 20, 0, 64);
        ROD_PUFF_CHECK = b.comment("Fewest ticks between a Puffwisp's looks for an End Rod when it has none.").defineInRange("puffwispRoostCheckTicks", 100, 1, 6000);
        ROD_PUFF_RADIUS = b.comment("Blocks sideways a roosting Puffwisp drifts from its rod.").defineInRange("puffwispRoostRadius", 3.0, 0.5, 12.0);
        ROD_PUFF_HEIGHT = b.comment("Most blocks over its rod a roosting Puffwisp drifts (it keeps at least one block clear of the tip).").defineInRange("puffwispRoostHeight", 4.0, 1.0, 16.0);
        b.pop();
        b.comment("Creature animation (T13a): idle variations and the dragon's stirring at its perch.").push("animation");
        ANIM_SLOT = b.comment("Ticks each pick of a creature's idle lasts before it may change to another (each creature changes at its own moment).").defineInRange("idleSlotTicks", 200, 20, 12000);
        ANIM_MAIN = b.comment("Chance a pick is the creature's main idle rather than one of its variations.").defineInRange("idleMainShare", 0.4, 0.0, 1.0);
        ANIM_LIFE = b.comment("Whether creatures get the life layer over their clips (client): heads that look at you, breathing, blinking, tails and tendrils that trail their motion.").define("lifeLayer", true);
        CLIP_EASE = b.comment("Ticks a creature takes to ease out of a clip that ends or is cut short: a greeting, a blow, a flinch (client; 0: it jumps back at once).").defineInRange("clipEaseTicks", 5, 0, 40);
        ANIM_LIFE_STRENGTH = b.comment("How strongly the life layer moves creatures (1 as made; 0.5 calmer; 2 exaggerated).").defineInRange("lifeStrength", 1.0, 0.0, 3.0);
        ANIM_GRIP = b.comment("Creatures within this many blocks of you follow the ground they stand on: they bend down over an edge, tip on steps and slabs, and each foot finds its own hold (client; 0: only their clips move them).").defineInRange("groundFollowRange", 40.0, 0.0, 256.0);
        STIR_CHANCE = b.comment("Chance per second that a calm dragon curled up on its perch stirs: it gets up, looks about, stretches, and lies down again.").defineInRange("dragonStirChance", 0.01, 0.0, 1.0);
        STIR_MIN = b.comment("Fewest ticks a stirring dragon stays up before it curls up again.").defineInRange("dragonStirMinTicks", 300, 20, 12000);
        STIR_MAX = b.comment("Most ticks a stirring dragon stays up.").defineInRange("dragonStirMaxTicks", 700, 20, 12000);
        PERCH_ROAR = b.comment("Chance per second that a stirring dragon roars at the sky (no fight follows).").defineInRange("dragonPerchRoarChance", 0.02, 0.0, 1.0);
        b.pop();
        b.comment("Wild End Brewers (T13a): small groups in the Chorus Grove, the Duskcap Forest and an alive Breath Fen, besides the cities' ones; some have grown into Ingestors.").push("wildBrewers");
        WB_ON = b.comment("Whether End Brewers live wild.").define("enabled", true);
        WB_INTERVAL = b.comment("Ticks between tries at bringing a group near each player.").defineInRange("interval", 400, 20, 72000);
        WB_CHANCE = b.comment("Chance each try brings one, in a Chorus Grove at full life (mobLife's firstComerBoost times that while no Brewer is near).").defineInRange("chance", 0.2, 0.0, 1.0);
        WB_SPOTS = b.comment("Spots looked at each try: many lie over an island's edge or in another biome.").defineInRange("spots", 6, 1, 64);
        WB_GROUP = b.comment("Most Brewers in a group.").defineInRange("group", 3, 1, 16);
        WB_CAP = b.comment("Most Brewers (wild or not) within range of the player before no more come.").defineInRange("cap", 4, 0, 32);
        WB_RANGE = b.comment("Blocks round the player counted for the cap; a group comes between half of this and all of it away.").defineInRange("range", 48, 8, 256);
        WB_STAY = b.comment("Blocks from every player within which a wild Brewer never leaves of itself (past 128 it always does; less with a short simulation distance).").defineInRange("stayWithin", 96, 32, 128);
        WB_DUSKCAP = b.comment("How often they come to the Duskcap Forest, as a share of the Chorus Grove's rate.").defineInRange("duskcapShare", 0.6, 0.0, 1.0);
        WB_FEN = b.comment("How often they come to an alive Breath Fen, as a share of the Chorus Grove's rate (never to a dead one).").defineInRange("fenShare", 0.8, 0.0, 1.0);
        WB_GROVE_INGESTOR = b.comment("Chance a group in the Chorus Grove has an Ingestor with it.").defineInRange("groveIngestorChance", 0.1, 0.0, 1.0);
        WB_FEN_INGESTOR = b.comment("Chance a group in a Breath Fen has an Ingestor with it.").defineInRange("fenIngestorChance", 0.4, 0.0, 1.0);
        b.pop();
        b.comment("The Vaulter (T12, the Looper): a chorus-husk inchworm mount of the outer-island Chorus Grove; tamed with Driftberries while it is not stared at, charged with a held jump, leaps about five normal jumps high and glides down.").push("vaulter");
        VAULTER_HEALTH = b.comment("Its health points.").defineInRange("health", 30.0, 1.0, 1024.0);
        VAULTER_SPEED = b.comment("Its movement speed attribute (a horse walks at about 0.17-0.25): it inches; the leap is how it covers ground.").defineInRange("speed", 0.2, 0.01, 1.0);
        VAULTER_INTERVAL = b.comment("Ticks between natural spawn tries near each player in the End (0 turns natural spawning off).").defineInRange("spawnInterval", 600, 0, 72000);
        VAULTER_RANGE = b.comment("Blocks round a player in which Vaulters spawn and are counted against the cap.").defineInRange("spawnRange", 48, 16, 128);
        VAULTER_CAP = b.comment("Most wild Vaulters within spawnRange of a player before no more spawn.").defineInRange("spawnCap", 6, 0, 64);
        VAULTER_HERD_MIN = b.comment("Fewest Vaulters in a spawned herd.").defineInRange("herdMin", 2, 1, 8);
        VAULTER_HERD_MAX = b.comment("Most Vaulters in a spawned herd.").defineInRange("herdMax", 4, 1, 8);
        VAULTER_TAME = b.comment("Chance each Driftberry fed to a wild Vaulter (while it is not stared at) tames it.").defineInRange("tameChance", 0.33, 0.0, 1.0);
        VAULTER_STARE_RANGE = b.comment("Blocks within which a player looking at a Vaulter's face is staring at it.").defineInRange("stareRange", 16.0, 1.0, 64.0);
        VAULTER_STARE_CONE = b.comment("Degrees off the line to its face within which a player's look counts as a stare.").defineInRange("stareConeDegrees", 25.0, 1.0, 90.0);
        VAULTER_FACE_CONE = b.comment("Degrees off its heading within which a player stands in front of its face (behind or beside it, a look is no stare).").defineInRange("faceConeDegrees", 80.0, 1.0, 180.0);
        VAULTER_SPOOK = b.comment("Ticks a wild Vaulter refuses all food after it was offered some under a stare.").defineInRange("spookTicks", 100, 0, 72000);
        VAULTER_CHARGE = b.comment("Ticks of held jump to a full charge (all spine nubs lit).").defineInRange("chargeTicks", 30, 1, 200);
        VAULTER_LEAP_MULT = b.comment("Height of a full-charge leap, in normal jumps (a normal jump is about 1.25 blocks); a tap leaps one normal jump.").defineInRange("leapJumpMultiple", 5.0, 1.0, 20.0);
        VAULTER_LEAP_FORWARD = b.comment("Forward speed of a full-charge leap, blocks a tick (a quarter of it at a tap).").defineInRange("leapForward", 0.5, 0.0, 3.0);
        VAULTER_AIR_DRAG = b.comment("Share of its forward speed a leaping Vaulter keeps each tick in the air (vanilla air is 0.91).").defineInRange("airDrag", 0.98, 0.5, 1.0);
        VAULTER_GLIDE = b.comment("Fastest a Vaulter falls after the top of a leap, blocks a tick (it glides down).").defineInRange("glideFallSpeed", 0.16, 0.02, 4.0);
        VAULTER_CHAIN = b.comment("Share of a full charge it starts with when it lands with jump still held (chained leaps).").defineInRange("chainCharge", 0.5, 0.0, 1.0);
        VAULTER_WILD_LEAP = b.comment("Chance a tick that a wild Vaulter on open ground charges a leap of its own (only toward a landing it can reach).").defineInRange("wildLeapChance", 0.004, 0.0, 1.0);
        VAULTER_DISMOUNT_FALL = b.comment("Ticks of Slow Falling for a rider who gets off a Vaulter in the air.").defineInRange("dismountSlowFallTicks", 80, 0, 1200);
        VAULTER_DRIFT_FORWARD = b.comment("Forward speed of a leap taken inside a Drift field, as a multiple of a normal one; with the field's low gravity a leap then carries about twice as far (docs/19).").defineInRange("driftLeapForward", 1.4, 0.1, 8.0);
        VAULTER_RETURN = b.comment("Ticks after a tamed Vaulter falls into the void (or the void tears) before it comes back, without its rider, to the last ground it stood on (docs/19); 0: it is lost like any mob.").defineInRange("returnTicks", 1200, 0, 72000);
        VAULTER_TEARS_LOST = b.comment("Ticks a tamed Vaulter can flounder in the void tears before it counts as fallen and makes for its last ground.").defineInRange("tearsLostTicks", 60, 1, 72000);
        b.pop();
        b.comment("The Elder Wyrm (docs/19): a rare, larger Wyrm of old living domains, the only one that can be ridden. It hovers and climbs",
                "slowly (heights, not distance) and flies only in a living domain or a Heart's zone; outside one it lands and slithers.",
                "Tamed by feeding it Coral Dust while riding it through breath; then it goes where its rider looks, and a Breathbloom on a Stick spurs it.").push("elderWyrm");
        EW_HEALTH = b.comment("Its health points.").defineInRange("health", 100.0, 1.0, 1024.0);
        EW_WALK = b.comment("Its movement speed attribute on the ground, where it slithers (a horse walks at about 0.17-0.25).").defineInRange("walkSpeed", 0.12, 0.01, 1.0);
        EW_FLY = b.comment("Most blocks a tick a ridden Elder Wyrm flies forward (0.2 is 4 blocks a second: it is slow on purpose).").defineInRange("flySpeed", 0.2, 0.01, 2.0);
        EW_RISE = b.comment("Blocks a tick a ridden Elder Wyrm climbs straight up while its rider holds jump.").defineInRange("riseSpeed", 0.3, 0.01, 2.0);
        EW_ACCEL = b.comment("Share of the way to its rider's wanted speed a flying Elder Wyrm gets each tick (low: it eases in and out, and hovers when let go).").defineInRange("flyEase", 0.12, 0.01, 1.0);
        EW_LAND = b.comment("Fastest an Elder Wyrm sinks when it may not fly (outside a living domain or a Heart's zone, or told to rest): it settles, it never drops. At least 0.05: slower reads to the server as a ridden vehicle floating, and its rider is kicked.").defineInRange("landSpeed", 0.25, 0.05, 2.0);
        EW_BOOST = b.comment("Ticks a Breathbloom on a Stick's burst lasts, used while steering.").defineInRange("boostTicks", 60, 0, 1200);
        EW_BOOST_FACTOR = b.comment("How many times faster it flies during that burst.").defineInRange("boostFactor", 1.6, 1.0, 8.0);
        EW_TURN = b.comment("Most degrees a ridden Elder Wyrm turns in a tick.").defineInRange("turnDegrees", 8.0, 1.0, 180.0);
        EW_TAME_FEEDS = b.comment("Coral Dust it must eat, fed in breath with its feeder on its back, before it takes them as its rider.").defineInRange("tameFeeds", 3, 1, 64);
        EW_BREATH_BAND = b.comment("Blocks above or below the breath cloud layer's height that count as riding through it (a ground breath cloud counts within its own radius).").defineInRange("layerBand", 4, 0, 32);
        EW_HEAL = b.comment("Health a tamed Elder Wyrm gets back from each Coral Dust it eats.").defineInRange("healPerDust", 6.0, 0.0, 1024.0);
        EW_DISMOUNT_FALL = b.comment("Ticks of Slow Falling for a rider who gets off an Elder Wyrm in the air.").defineInRange("dismountSlowFallTicks", 200, 0, 2400);
        EW_HEIGHT_MIN = b.comment("Fewest blocks above the ground a wild Elder Wyrm drifts.").defineInRange("heightMin", 14, 2, 192);
        EW_HEIGHT_MAX = b.comment("Most blocks above the ground a wild Elder Wyrm drifts.").defineInRange("heightMax", 40, 2, 192);
        EW_SEEK = b.comment("Blocks within which a wild Elder Wyrm carrying a rider makes for a breath cloud (else it climbs to the breath layer).").defineInRange("seekRange", 48, 4, 128);
        EW_INTERVAL = b.comment("Ticks between spawn tries near each player in an old living domain (0 turns natural spawning off).").defineInRange("spawnInterval", 2400, 0, 720000);
        EWS_CHANCE = b.comment("Chance each try, when every condition holds, that an Elder Wyrm appears.").defineInRange("spawnChance", 0.15, 0.0, 1.0);
        EW_DAYS = b.comment("Days a domain must have stood alive (since the world began, or its resummon) before Elder Wyrms live in it. Never in a slain domain.").defineInRange("oldDomainDays", 10, 0, 10000);
        EW_LIFE = b.comment("Least domain life (0..1) where an Elder Wyrm can appear: the heart of a domain, not its fading edge.").defineInRange("minLife", 0.7, 0.0, 1.0);
        EW_CAP = b.comment("Most wild Elder Wyrms within spawnRange of a player (0 turns natural spawning off).").defineInRange("spawnCap", 1, 0, 16);
        EW_RANGE = b.comment("Blocks around a player where Elder Wyrms are counted and spawned (never closer than a third of it).").defineInRange("spawnRange", 96, 16, 192);
        EW_SHED_MIN = b.comment("Fewest ticks between a nourished Elder Wyrm's shed scales.").defineInRange("shedMinTicks", 9000, 20, 720000);
        EW_SHED_MAX = b.comment("Most ticks between a nourished Elder Wyrm's shed scales.").defineInRange("shedMaxTicks", 18000, 20, 720000);
        EW_CAMERA = b.comment("Blocks the third-person camera stands back from an Elder Wyrm's rider (vanilla's is 4; the Wyrm is long).").defineInRange("riderCameraDistance", 9.0, 4.0, 32.0);
        b.pop();
        b.comment("Mounts and handling (T17): the Chorus Saddle, how the Void Drifter and the Vaulter turn, and riders' falls.").push("mounts");
        MOUNT_SADDLE_REQUIRED = b.comment("Whether a Void Drifter or a Vaulter needs a Chorus Saddle to be steered (without one a rider can sit on it but not steer). Off: anyone may steer one, and a saddle only makes it handle better.").define("saddleRequired", false);
        MOUNT_SADDLE_SPEED = b.comment("Speed of a saddled mount, as a multiple of its unsaddled speed.").defineInRange("saddleSpeedMultiplier", 1.15, 0.1, 4.0);
        MOUNT_SADDLE_TURN = b.comment("Turn rate of a saddled mount, as a multiple of its unsaddled turn rate.").defineInRange("saddleTurnMultiplier", 1.5, 0.1, 4.0);
        MOUNT_SADDLE_CONTROL = b.comment("How much more closely a saddled Void Drifter answers its rider: sideways and back in the water, and every way in the air.").defineInRange("saddleControlMultiplier", 1.7, 1.0, 4.0);
        MOUNT_TURN_EASE = b.comment("Share of the angle left to the rider's heading a mount turns through each tick (capped by its turn rate), so a turn eases out rather than stopping dead.").defineInRange("turnEase", 0.35, 0.01, 1.0);
        MOUNT_DRIFTER_TURN = b.comment("Most degrees a ridden Void Drifter turns in a tick, unsaddled.").defineInRange("drifterTurnDegrees", 12.0, 1.0, 180.0);
        MOUNT_VAULTER_TURN = b.comment("Most degrees a ridden Vaulter turns in a tick, unsaddled.").defineInRange("vaulterTurnDegrees", 15.0, 1.0, 180.0);
        MOUNT_DRIFTER_PITCH = b.comment("Share of the rider's pitch a ridden Void Drifter tips its nose to.").defineInRange("drifterPitchShare", 0.5, 0.0, 1.0);
        MOUNT_DRIFTER_DISMOUNT_FALL = b.comment("Ticks of Slow Falling for a rider who gets off a Void Drifter in the middle of a leap (long enough to come down from the top of a full one).").defineInRange("drifterBreachSlowFallTicks", 400, 0, 2400);
        b.pop();
        b.comment("The Tether Lead (T17): an End lead that holds through blinks, long low-gravity drifts and the void.").push("tetherLead");
        TETHER_FOLLOW = b.comment("Blocks from its holder past which a tethered creature blinks to the holder's side, Enderman-style (a vanilla lead snaps at 10).").defineInRange("followDistance", 12.0, 10.0, 256.0);
        TETHER_BREAK = b.comment("Blocks from its holder past which a Tether Lead snaps anyway (a holder who teleported further, or a creature with nowhere to land).").defineInRange("breakDistance", 64.0, 10.0, 1024.0);
        TETHER_RADIUS = b.comment("Blocks round the holder searched for a spot for a blinking creature to land on.").defineInRange("blinkRadius", 3, 1, 8);
        TETHER_TRIES = b.comment("Spots tried round the holder before a blink gives up for this tick.").defineInRange("blinkTries", 16, 1, 128);
        TETHER_WATER_RADIUS = b.comment("Blocks round the holder searched for water or the tears for a tethered creature that lives in them (a Void Drifter, a fish); with none in reach it stays where it is, held, rather than blink onto land and dry out.").defineInRange("waterSearchRadius", 8, 1, 24);
        b.pop();
        b.comment("Domain weather (T14): each living domain has its own weather, rolled by the server and weighted by the domain's age (young: since the world began or its resummon). Dragon Storm, Ember Fall, Hush, and the night's Mote Swarm.").push("weather");
        WX_ON = b.comment("Whether domains have weather at all.").define("enabled", true);
        WX_CHECK = b.comment("Ticks between rolls for the next weather in a domain someone stands in (once its cooldown is over).").defineInRange("checkTicks", 1200, 20, 72000);
        WX_MATURE = b.comment("Days (24000 ticks) a domain must live before its weather weights are the old ones; in between they blend.").defineInRange("matureDays", 10.0, 0.0, 1000.0);
        WX_CLEAR_YOUNG = b.comment("Weight of staying clear at a roll, young domain.").defineInRange("clearWeightYoung", 6.0, 0.0, 1000.0);
        WX_CLEAR_OLD = b.comment("Weight of staying clear at a roll, old domain.").defineInRange("clearWeightOld", 4.0, 0.0, 1000.0);
        WX_STORM_YOUNG = b.comment("Weight of a Dragon Storm at a roll, young domain.").defineInRange("stormWeightYoung", 0.6, 0.0, 1000.0);
        WX_STORM_OLD = b.comment("Weight of a Dragon Storm at a roll, old domain.").defineInRange("stormWeightOld", 1.5, 0.0, 1000.0);
        WX_EMBER_YOUNG = b.comment("Weight of an Ember Fall at a roll, young domain.").defineInRange("emberWeightYoung", 1.5, 0.0, 1000.0);
        WX_EMBER_OLD = b.comment("Weight of an Ember Fall at a roll, old domain.").defineInRange("emberWeightOld", 1.5, 0.0, 1000.0);
        WX_HUSH_YOUNG = b.comment("Weight of a Hush at a roll, young domain.").defineInRange("hushWeightYoung", 1.0, 0.0, 1000.0);
        WX_HUSH_OLD = b.comment("Weight of a Hush at a roll, old domain.").defineInRange("hushWeightOld", 1.0, 0.0, 1000.0);
        WX_SWARM_YOUNG = b.comment("Weight of a Mote Swarm at a roll by night, young domain (none by day).").defineInRange("swarmWeightYoung", 0.3, 0.0, 1000.0);
        WX_SWARM_OLD = b.comment("Weight of a Mote Swarm at a roll by night, old domain.").defineInRange("swarmWeightOld", 2.0, 0.0, 1000.0);
        WX_ENHANCED_EMBER = b.comment("Ember Fall's weight is multiplied by this when the roll is made for a player in the Enhanced Grove (the Eyrie's own island).").defineInRange("enhancedEmberWeight", 1.5, 0.0, 100.0);
        WX_STORM_MIN = b.comment("Fewest seconds a Dragon Storm lasts.").defineInRange("stormMinSeconds", 150, 1, 36000);
        WX_STORM_MAX = b.comment("Most seconds a Dragon Storm lasts.").defineInRange("stormMaxSeconds", 300, 1, 36000);
        WX_STORM_COOL = b.comment("Seconds of clear sky after a Dragon Storm before the next weather may come.").defineInRange("stormCooldownSeconds", 1200, 0, 360000);
        WX_EMBER_MIN = b.comment("Fewest seconds an Ember Fall lasts.").defineInRange("emberMinSeconds", 300, 1, 36000);
        WX_EMBER_MAX = b.comment("Most seconds an Ember Fall lasts.").defineInRange("emberMaxSeconds", 600, 1, 36000);
        WX_EMBER_COOL = b.comment("Seconds of clear sky after an Ember Fall.").defineInRange("emberCooldownSeconds", 600, 0, 360000);
        WX_HUSH_MIN = b.comment("Fewest seconds a Hush lasts.").defineInRange("hushMinSeconds", 180, 1, 36000);
        WX_HUSH_MAX = b.comment("Most seconds a Hush lasts.").defineInRange("hushMaxSeconds", 420, 1, 36000);
        WX_HUSH_COOL = b.comment("Seconds of clear sky after a Hush.").defineInRange("hushCooldownSeconds", 900, 0, 360000);
        WX_SWARM_MIN = b.comment("Fewest seconds a Mote Swarm lasts (it always ends at dawn).").defineInRange("swarmMinSeconds", 240, 1, 36000);
        WX_SWARM_MAX = b.comment("Most seconds a Mote Swarm lasts.").defineInRange("swarmMaxSeconds", 480, 1, 36000);
        WX_SWARM_COOL = b.comment("Seconds of clear sky after a Mote Swarm.").defineInRange("swarmCooldownSeconds", 1200, 0, 360000);
        WX_FADE = b.comment("Ticks a weather's look takes to come in and to go (client).").defineInRange("fadeTicks", 200, 0, 2400);
        WX_STRIKE_MIN = b.comment("Fewest ticks between purple lightning strikes in a Dragon Storm.").defineInRange("stormStrikeMinTicks", 40, 1, 12000);
        WX_STRIKE_MAX = b.comment("Most ticks between strikes.").defineInRange("stormStrikeMaxTicks", 140, 1, 12000);
        WX_GROUND_SHARE = b.comment("Share of storm strikes that hit open ground near a player instead of a pillar top (these scorch End Stone).").defineInRange("stormGroundShare", 0.4, 0.0, 1.0);
        WX_GROUND_MIN = b.comment("Nearest blocks to a player a ground strike lands.").defineInRange("stormGroundMinDistance", 8, 0, 256);
        WX_GROUND_MAX = b.comment("Farthest blocks from a player a ground strike lands.").defineInRange("stormGroundMaxDistance", 40, 1, 256);
        WX_SCORCH = b.comment("Radius in blocks of the End Stone a storm strike scorches into Scorched End Stone.").defineInRange("stormScorchRadius", 2, 0, 8);
        WX_SPIRAL = b.comment("How many times faster the breath deck's clouds spiral in to the Roost in a Dragon Storm (client).").defineInRange("stormSpiralSpeed", 4.0, 1.0, 50.0);
        WX_GRAZER_MIN = b.comment("Lowest blocks over the ground a Breath Grazer cruises in a Dragon Storm (they dive).").defineInRange("stormGrazerCruiseMin", 3, 1, 64);
        WX_GRAZER_MAX = b.comment("Highest blocks over the ground a Breath Grazer cruises in a Dragon Storm.").defineInRange("stormGrazerCruiseMax", 6, 1, 64);
        WX_SAMPLES = b.comment("Random blocks round each player in a Dragon Storm or an Ember Fall the weather touches each tick (opens Breathblooms; grows plants).").defineInRange("blocksPerTick", 48, 0, 4096);
        WX_SAMPLE_RANGE = b.comment("Blocks round the player (sideways) those blocks are picked in; up and down it is half this.").defineInRange("blockRange", 32, 1, 128);
        WX_EMBER_SPROUT = b.comment("Chance a Grove Sprout the Ember Fall touches grows as if bone-mealed.").defineInRange("emberSproutChance", 0.02, 0.0, 1.0);
        WX_EMBER_CRAWLER = b.comment("How many times faster Chorus Crawlers chew, feed and weave in an Ember Fall.").defineInRange("emberCrawlerRate", 2, 1, 16);
        WX_EMBER_LIGHT = b.comment("How much warm light an Ember Fall adds to the dark (client, 0..1).").defineInRange("emberLight", 0.06, 0.0, 1.0);
        WX_HUSH_HITS = b.comment("Hits a resting dragon takes in a Hush before it wakes and fights (it sleeps deeply).").defineInRange("hushProvokeHits", 4, 1, 100);
        WX_HUSH_FOG = b.comment("Share of the grove haze and the deck's haze a Hush lifts (client, 0..1).").defineInRange("hushFogLift", 0.8, 0.0, 1.0);
        WX_SWARM_MOTES = b.comment("Real, catchable Void Motes a Mote Swarm brings to each player, at most, over the whole swarm (a caught one is not replaced).").defineInRange("swarmMotesPerPlayer", 4, 0, 64);
        WX_SWARM_RANGE = b.comment("Blocks from a player within which swarm motes appear and follow.").defineInRange("swarmMoteRange", 16, 2, 128);
        WX_SWARM_FOLLOW = b.comment("Share of the way a swarm mote's drift moves toward its player each second (it follows a little).").defineInRange("swarmFollow", 0.15, 0.0, 1.0);
        WX_SWARM_PARTICLES = b.comment("Glowing river particles a Mote Swarm makes each tick round the player (client).").defineInRange("swarmParticles", 14, 0, 200);
        WX_SWARM_LIGHT = b.comment("How much soft light a Mote Swarm adds to the dark (client, 0..1).").defineInRange("swarmLight", 0.12, 0.0, 1.0);
        WX_EMBER_PARTICLES = b.comment("Drifting ember particles an Ember Fall makes each tick round the player (client).").defineInRange("emberParticles", 6, 0, 200);
        DomainSkyConfig.defineGround(b);
        WX_MOTE_LIGHT = b.comment("Light level of a Bottled Void Mote set down as a light (STARTUP: read at launch).").defineInRange("moteLightLevel", 12, 0, 15);
        b.pop();
        b.comment("Obsidian (docs/11, V1-I): uncommon noise patches over the outer Wastes, from a domain's outer rim out. Mostly End Stone,",
                "with obsidian outcrops, ridges and shards; crying obsidian weeps where living dragons give life. Placement changes seam existing worlds.")
                .push("obsidian");
        OBS_SCALE = b.comment("Rough size of an Obsidian patch, End blocks (the patch noise's grid).").defineInRange("patchScale", 192, 16, 4096);
        OBS_COVER = b.comment("Share of the eligible End Wastes in Obsidian patches.").defineInRange("cover", 0.14, 0.0, 1.0);
        OBS_INNER = b.comment("Share of a domain's radius inside which no Obsidian patch lies (0: anywhere past the Eyrie's clearing, Dec 21).").defineInRange("innerLimit", 0.0, 0.0, 2.0);
        OBS_GROUND = b.comment("Share of an Obsidian patch's island tops turned to obsidian ground (patches; End Stone stays the most).").defineInRange("groundShare", 0.1, 0.0, 1.0);
        OBS_SCORCH = b.comment("Burnt End Stone round a sheet of obsidian ground, as a multiple of groundShare; it thins outward.").defineInRange("glassScorch", 0.9, 0.0, 4.0);
        OBS_RIM = b.comment("Outer part of an obsidian sheet that may stand a block up as its rim (0..1 of the way in).").defineInRange("glassRim", 0.3, 0.0, 1.0);
        OBS_ARCS = b.comment("Share of that rim that does, in broken arcs.").defineInRange("glassRimShare", 0.5, 0.0, 1.0);
        OBS_HEART = b.comment("How far into an obsidian sheet its middle sinks a block (1: never).").defineInRange("glassHeart", 0.5, 0.0, 1.0);
        OBS_VEIN_SCALE = b.comment("Rough size of the plates between the veins of crying obsidian on an obsidian sheet, blocks.").defineInRange("glassVeinScale", 9.0, 2.0, 128.0);
        OBS_VEIN_WIDTH = b.comment("Width of those veins, blocks (0: none).").defineInRange("glassVeinWidth", 1.1, 0.0, 8.0);
        OBS_VEIN_QUIET = b.comment("Share of those veins that glow where no dragon gives life; all of them do where life is full.").defineInRange("glassVeinQuiet", 0.8, 0.0, 1.0);
        OBS_OUTCROPS = b.comment("Most obsidian outcrops (low lumps breaking the ground) per chunk of the biome.").defineInRange("outcrops", 1, 0, 16);
        OBS_RIDGE = b.comment("Chance a chunk of the biome carries an obsidian ridge (a low jagged wall).").defineInRange("ridgeChance", 0.12, 0.0, 1.0);
        OBS_SHARDS = b.comment("Most fans of leaning obsidian shards per chunk of the biome (their shape: openLand.obsidian).").defineInRange("shards", 1, 0, 8);
        OBS_WAVE = b.comment("Chance a chunk of the biome carries a wave of ground and glass frozen while it broke, where its ground is level enough.").defineInRange("waveChance", 0.12, 0.0, 1.0);
        OBS_WAVE_MIN = b.comment("Lowest such wave, blocks.").defineInRange("waveMinHeight", 5.5, 4.0, 9.0);
        OBS_WAVE_MAX = b.comment("Highest such wave, blocks.").defineInRange("waveMaxHeight", 8.0, 4.0, 9.0);
        OBS_SPIKE = b.comment("Chance a chunk of the biome carries a small obsidian spike (a broken pillar's stump).").defineInRange("spikeChance", 0.06, 0.0, 1.0);
        OBS_CROWN_SPACING = b.comment("Shard Crowns (Dec 21): at most one per square of this many blocks; one chunk of each square, seeded, may hold it.").defineInRange("crownSpacing", 96, 32, 1024);
        OBS_CROWN = b.comment("Chance a square's chosen chunk raises a Shard Crown (deep enough in a patch: half of edgeRamp in, on level ground).").defineInRange("crownChance", 0.6, 0.0, 1.0);
        OBS_CROWN_MAX = b.comment("Height of a Shard Crown's tallest blade (capped so the dragons' pillars stay the tallest dark spikes).").defineInRange("crownMaxHeight", 18, 6, 24);
        OBS_CROWN_MIN = b.comment("Least height of a Shard Crown's tallest blade.").defineInRange("crownMinHeight", 15, 6, 24);
        OBS_CROWN_BLADES_MIN = b.comment("Fewest blades round the tallest in a Shard Crown.").defineInRange("crownBladesMin", 3, 0, 8);
        OBS_CROWN_BLADES_MAX = b.comment("Most blades round the tallest in a Shard Crown.").defineInRange("crownBladesMax", 5, 0, 8);
        OBS_CROWN_LEAN = b.comment("Most blocks a Shard Crown's outer blade leans out per block up (the tallest leans a quarter of this).").defineInRange("crownLean", 0.5, 0.0, 0.7);
        OBS_CRYING = b.comment("Share of obsidian placed as crying obsidian where no dragon gives life (world gen reads the seeded life); the ground's glowing veins (glassVein*) come on top.").defineInRange("cryingQuiet", 0.08, 0.0, 1.0);
        OBS_CRYING_ALIVE = b.comment("Share of obsidian placed as crying obsidian where a dragon's life is full; the ground's glowing veins (glassVein*) come on top.").defineInRange("cryingAlive", 0.3, 0.0, 1.0);
        OBS_EDGE_RAMP = b.comment("How far in from a patch's edge its ground cover and formations ramp up to full, patch-rank units (0.08 is about 24 blocks; 0: a hard edge).").defineInRange("edgeRamp", 0.08, 0.0, 1.0);
        OBS_EDGE_SPILL = b.comment("How far out past a patch's edge a little of its ground spills onto the End Wastes next door as scattered specks, patch-rank units (0.05 is about 14 blocks).").defineInRange("edgeSpill", 0.05, 0.0, 1.0);
        OBS_SPILL_SHARE = b.comment("Share of the patch's full ground cover at its very edge, inside and out (the spill thins from this to none over edgeSpill).").defineInRange("spillShare", 0.25, 0.0, 1.0);
        OBS_WEEP = b.comment("Extra tears a crying obsidian block in the End weeps, as a multiple of vanilla's, where living dragons give full life (client); none extra where life is 0.").defineInRange("weepBoost", 4.0, 0.0, 20.0);
        b.pop();
        b.comment("Mushroom (docs/11, V1-I): rare noise patches anywhere in the End Wastes; giant Duskcap mushrooms on pale pith stalks, mist and",
                "light motes. Alive (living dragons near) the caps glow and spores drift; quiet, they are dim and still. Placement changes seam existing worlds.")
                .push("mushroom");
        MUSH_SCALE = b.comment("Rough size of a Mushroom patch, End blocks.").defineInRange("patchScale", 448, 16, 4096);
        MUSH_COVER = b.comment("Share of the End Wastes, Crystal Shelf and Void Kelp Forest in Mushroom patches (rare). Mushroom wins where an Obsidian, Shelf or Kelp patch would also be.").defineInRange("cover", 0.06, 0.0, 1.0);
        MUSH_GROUND = b.comment("Share of a Mushroom patch's island tops turned to mycelium ground (patches; End Stone stays the most).").defineInRange("groundShare", 0.2, 0.0, 1.0);
        MUSH_EDGE_RAMP = b.comment("How far in from a patch's edge its mycelium, stalks and giants ramp up to full, patch-rank units (0.025 is about 30 blocks at patchScale 448; 0: a hard edge).").defineInRange("edgeRamp", 0.025, 0.0, 1.0);
        MUSH_EDGE_SPILL = b.comment("How far out past a patch's edge a little mycelium spills onto the End Wastes next door as scattered specks, patch-rank units (0.015 is about 19 blocks at patchScale 448).").defineInRange("edgeSpill", 0.015, 0.0, 1.0);
        MUSH_SPILL_SHARE = b.comment("Share of the patch's full ground cover at its very edge, inside and out (the spill thins from this to none over edgeSpill).").defineInRange("spillShare", 0.25, 0.0, 1.0);
        MUSH_GIANT = b.comment("Chance a chunk of the biome grows a giant Duskcap.").defineInRange("giantChance", 0.12, 0.0, 1.0);
        MUSH_STALKS = b.comment("Most small Duskcap stalks per chunk of the biome.").defineInRange("stalks", 1, 0, 16);
        MUSH_MIN_H = b.comment("Shortest giant Duskcap stalk, blocks.").defineInRange("giantMinHeight", 15, 4, 48);
        MUSH_MAX_H = b.comment("Tallest giant Duskcap stalk, blocks.").defineInRange("giantMaxHeight", 28, 4, 48);
        MUSH_GLOW = b.comment("Live life at or above which a Duskcap's cap glows. Caps grow dim; a whole cap switches at once when its chunk loads and at each check.").defineInRange("glowLife", 0.2, 0.0, 1.0);
        MUSH_SPORES = b.comment("Drifting spores and light motes the Duskcaps round you let go per tick at full live life (client); none where life is 0.").defineInRange("spores", 3.0, 0.0, 50.0);
        MUSH_MIST = b.comment("How far you can see through the ground mist under Duskcaps, blocks (client); it thins to nothing mistClear blocks up.").defineInRange("mistDistance", 72, 8, 1024);
        MUSH_MIST_QUIET = b.comment("The mist's distance where life is 0, blocks: a quiet patch is dimmer and a little closer.").defineInRange("mistDistanceQuiet", 56, 8, 1024);
        MUSH_MIST_CLEAR = b.comment("Blocks above the ground beneath you at which the Mushroom mist is gone.").defineInRange("mistClear", 20, 1, 256);
        b.pop();
        InvertedShelfConfig.define(b); // 1.0.0: invertedShelf
        OnlookerConfig.define(b); // docs/19: onlooker
        FenConfig.define(b); // docs/20: breathFen
        YoungDragonConfig.define(b); // docs/20: youngDragons, dragonAge
        SkyLifeConfig.define(b); // docs/22: skyLife
        SkyMeetingsConfig.define(b);
        MourningConfig.define(b);
        ShelfHomeConfig.define(b); // gameplay audit C: shelfHome
        HomeConfig.define(b); // docs/08 (2026-12-23): home
        WyrmConfig.define(b); // bestiary sphere 3: tendedWyrms
        AlexsMobsConfig.define(b); // compat (2026-12-22): alexsMobs
        FirstConfig.define(b); // docs/07 (ticket A): firstTable, peeledDrops
        FirstDaysConfig.define(b); // docs/07 (2026-12-22): firstDays, firstRegard
        TearCubeConfig.define(b);
        SmallLifeConfig.define(b); // docs/12 (ticket D): smallLife
        CommonGoodsConfig.define(b); // docs/12: commonGoods
        MobUsesConfig.define(b); // 2026-12-22: mobUses
        EndFolkConfig.define(b); // 2026-12-23: endFolk
        CocoonConfig.define(b); // docs/12 (2026-12-22): cocoon
        FamilyConfig.define(b); // docs/12 (2026-12-25): young ones
        HomesConfig.define(b); // docs/12 (2026-12-23): homes
        MobLifeConfig.define(b); // docs/12 (2026-12-22): mobLife
        BiomeLifeConfig.define(b); // docs/11 (w3-biomes): biomeLife
        KeeperCombatConfig.define(b); // audit 2026-12-19: keeperCombat, keeperHunt
        CrawlerCombatConfig.define(b); // 2026-12-22: crawlerCombat
        MobCombatConfig.define(b); // 2026-12-22: mobCombat
        FrayConfig.define(b); // 2026-12-22: fray
        FlyerCombatConfig.define(b); // 2026-12-22: wyrmDive, shadowFlare, tearCubeSlam
        GrazerPackConfig.define(b); // 2026-12-22: grazerPack
        FightBackConfig.define(b); // 2026-12-23: fightBack
        OverfullConfig.define(b); // 2026-12-22: overfull
        DragonCombatConfig.define(b); // audit 2b (ticket A): dragonCombat
        DragonCollisionConfig.define(b); // change plan Dec 21 (dragon track): dragonCollision
        RidingConfig.define(b); // 2026-12-22: riding
        ElderWyrmSafetyConfig.define(b); // audit 2026-12-19 (combat B): elderWyrmSafety
        AberrantConfig.define(b); // audit 2 ticket E: aberrant
        KelpBellConfig.define(b); // Dec 21 biomes: kelpBell
        GuideConfig.define(b); // the guide book: guide
        MarginConfig.define(b); // Dec 21 biomes: margin
        StructureLootConfig.define(b); // structure audit ticket D: structureLoot
        StilledConfig.define(b); // 2026-12-22: stilled
        UndercroftConfig.define(b); // 2026-12-22: undercroft
        RaspConfig.define(b);
        WickConfig.define(b); // 2026-12-22: wick
        KnuckleboneConfig.define(b); // 2026-12-22: knucklebone
        VariantConfig.define(b); // 2026-12-23: variants
        YokedConfig.define(b); // 2026-12-22: yoked
        QuarryConfig.define(b); // w4 audit ticket C: quarry
        RelayShrineConfig.define(b); // structures round 4: relayShrine
        WaypostConfig.define(b); // Ribbons landmark (Dec 21): waypost
        OpenLandConfig.define(b); // Dec 22: islets, shard fans, crystal clusters
        CathedralConfig.define(b); // Dec 21: the Crystal Shelf's Cathedral
        WellAgeConfig.define(b); // w5 audit ticket C: wellAges
        CrystalTowerConfig.define(b); // change plan Dec 21 (dragon track): crystalTowers
        ChainConfig.define(b); // change plan Dec 21 (dragon track): chains
        DragonAttackConfig.define(b); // change plan Dec 21 (dragon track): dragonAttacks
        DragonMoodConfig.define(b); // dragonMood: what a dragon does between its attacks
        DragonPortalConfig.define(b); // change plan 2026-12-20 (dragon track): dragonPortal
        DungeonConfig.define(b); // change plan Dec 21: dungeons
        SwinglineConfig.define(b); // change plan 2026-12-21: swingline
        EnhanceConfig.define(b); // 2026-12-23: enhancements
        GearConfig.define(b); // 2026-12-22: chained arrows, chain crossbow, rebound
        ThrownConfig.define(b);
        SlingConfig.define(b); // 2026-12-22: slingshot
        UnderConfig.define(b); // plan Dec 21 (underground): deepLayer
        SkyConfig.define(b); // docs/22: skyLayer
        SkySpawnConfig.define(b);
        IdleSpawnConfig.define(b); // 2026-12-23: idleSpawns
        DeadEndConfig.define(b); // 2026-12-23: deadEnds
        StrandedConfig.define(b); // 2026-12-23: strandedCreatures
        SkyFlyersConfig.define(b); // docs/22: skySpawns
        MigrationConfig.define(b); // docs/22: migration
        StrayHallConfig.define(b); // docs/21: strayedHalls
        LookConfig.define(b); // polish Dec 21: look (End sky, glows, ground marks)
        GravityConfig.define(b); // change plan 2026-12-20 (E2): gravity
        GroveConfig.define(b); // change plan Dec 20: chorusGrove
        GrowthConfig.define(b); // 2026-12-22: growth (petals, motes, plants that stir)
        BlockAirConfig.define(b); // 2026-12-23: blockAir (which blocks make a place's air)
        DuskcapConfig.define(b); // change plan Dec 20: duskcapForest
        SpawnConfig.define(b); // admin command: spawnCommand
        LocateConfig.define(b); // admin command: locateCommand
        LifeCatchupConfig.define(b); // Dec 21 (life catch-up): lifeCatchup
        MapMarksConfig.define(b); // map mods: mapMarks
        StarfallConfig.define(b); // docs/11: starfall
        STARTUP_SPEC = b.build();
    }

    private static final ModConfigSpec.IntValue OBS_CROWN_SPACING, OBS_CROWN_MAX, OBS_CROWN_MIN, OBS_CROWN_BLADES_MIN, OBS_CROWN_BLADES_MAX;
    private static final ModConfigSpec.DoubleValue OBS_CROWN, OBS_CROWN_LEAN;
    private static final ModConfigSpec.IntValue OBS_SCALE, OBS_OUTCROPS, OBS_SHARDS, MUSH_SCALE, MUSH_STALKS, MUSH_MIN_H, MUSH_MAX_H, MUSH_MIST, MUSH_MIST_QUIET, MUSH_MIST_CLEAR;
    private static final ModConfigSpec.DoubleValue OBS_EDGE_RAMP, OBS_EDGE_SPILL, OBS_SPILL_SHARE, MUSH_EDGE_RAMP, MUSH_EDGE_SPILL, MUSH_SPILL_SHARE;
    private static final ModConfigSpec.DoubleValue OBS_COVER, OBS_INNER, OBS_GROUND, OBS_SCORCH, OBS_RIM, OBS_ARCS, OBS_HEART, OBS_VEIN_SCALE, OBS_VEIN_WIDTH, OBS_VEIN_QUIET, OBS_RIDGE, OBS_WAVE, OBS_WAVE_MIN, OBS_WAVE_MAX, OBS_SPIKE, OBS_CRYING, OBS_CRYING_ALIVE, OBS_WEEP,
            MUSH_COVER, MUSH_GROUND, MUSH_GIANT, MUSH_GLOW, MUSH_SPORES;

    /** The Obsidian and Mushroom patches (V1-I) from config: see {@link io.github.rowena151.endoverhaul.lattice.EndZones.Patches}. */
    public static io.github.rowena151.endoverhaul.lattice.EndZones.Patches biomePatches() {
        var p = biomePatchesCache;
        if (p != null) return p;
        p = new io.github.rowena151.endoverhaul.lattice.EndZones.Patches(safe(OBS_SCALE, 192), safeD(OBS_COVER, 0.14), safeD(OBS_INNER, 0.0),
                safe(MUSH_SCALE, 448), safeD(MUSH_COVER, 0.06));
        if (STARTUP_SPEC.isLoaded()) biomePatchesCache = p;
        return p;
    }

    private static volatile io.github.rowena151.endoverhaul.lattice.EndZones.Patches biomePatchesCache;
    public static double obsidianEdgeRamp() { return safeD(OBS_EDGE_RAMP, 0.08); }
    public static double obsidianEdgeSpill() { return safeD(OBS_EDGE_SPILL, 0.05); }
    public static double obsidianSpillShare() { return safeD(OBS_SPILL_SHARE, 0.25); }
    public static double mushroomEdgeRamp() { return safeD(MUSH_EDGE_RAMP, 0.025); }
    public static double mushroomEdgeSpill() { return safeD(MUSH_EDGE_SPILL, 0.015); }
    public static double mushroomSpillShare() { return safeD(MUSH_SPILL_SHARE, 0.25); }
    public static double obsidianGroundShare() { return safeD(OBS_GROUND, 0.1); }
    /** How the obsidian ground's sheets are melted into the land. */
    public static io.github.rowena151.endoverhaul.terrain.MeltedGlass.Settings obsidianGlass() {
        return new io.github.rowena151.endoverhaul.terrain.MeltedGlass.Settings(safeD(OBS_SCORCH, 0.9), safeD(OBS_RIM, 0.3), safeD(OBS_ARCS, 0.5), safeD(OBS_HEART, 0.5));
    }
    public static double obsidianVeinScale() { return safeD(OBS_VEIN_SCALE, 9.0); }
    public static double obsidianVeinWidth() { return safeD(OBS_VEIN_WIDTH, 1.1); }
    public static double obsidianVeinQuiet() { return safeD(OBS_VEIN_QUIET, 0.8); }
    public static int obsidianOutcrops() { return safe(OBS_OUTCROPS, 1); }
    public static double obsidianRidgeChance() { return safeD(OBS_RIDGE, 0.12); }
    public static int obsidianShards() { return safe(OBS_SHARDS, 1); }
    public static double obsidianWaveChance() { return safeD(OBS_WAVE, 0.12); }
    public static double obsidianWaveMinHeight() { return safeD(OBS_WAVE_MIN, 5.5); }
    public static double obsidianWaveMaxHeight() { return Math.max(obsidianWaveMinHeight(), safeD(OBS_WAVE_MAX, 8.0)); }
    public static double obsidianSpikeChance() { return safeD(OBS_SPIKE, 0.06); }
    public static int obsidianCrownSpacing() { return safe(OBS_CROWN_SPACING, 96); }
    public static double obsidianCrownChance() { return safeD(OBS_CROWN, 0.6); }
    public static int obsidianCrownMaxHeight() { return safe(OBS_CROWN_MAX, 18); }
    public static int obsidianCrownMinHeight() { return Math.min(obsidianCrownMaxHeight(), safe(OBS_CROWN_MIN, 15)); }
    public static int obsidianCrownBladesMin() { return Math.min(safe(OBS_CROWN_BLADES_MIN, 3), safe(OBS_CROWN_BLADES_MAX, 5)); }
    public static int obsidianCrownBladesMax() { return safe(OBS_CROWN_BLADES_MAX, 5); }
    public static double obsidianCrownLean() { return safeD(OBS_CROWN_LEAN, 0.5); }
    public static double obsidianCryingQuiet() { return safeD(OBS_CRYING, 0.08); }
    public static double obsidianCryingAlive() { return safeD(OBS_CRYING_ALIVE, 0.3); }
    public static double obsidianWeepBoost() { return safeD(OBS_WEEP, 4.0); }
    public static double mushroomGroundShare() { return safeD(MUSH_GROUND, 0.2); }
    public static double mushroomGiantChance() { return safeD(MUSH_GIANT, 0.12); }
    public static int mushroomStalks() { return safe(MUSH_STALKS, 1); }
    public static int mushroomGiantMinHeight() { return safe(MUSH_MIN_H, 15); }
    public static int mushroomGiantMaxHeight() { return Math.max(mushroomGiantMinHeight(), safe(MUSH_MAX_H, 28)); }
    public static double mushroomGlowLife() { return safeD(MUSH_GLOW, 0.2); }
    public static double mushroomSpores() { return safeD(MUSH_SPORES, 3.0); }
    public static int mushroomMistDistance() { return safe(MUSH_MIST, 72); }
    public static int mushroomMistDistanceQuiet() { return safe(MUSH_MIST_QUIET, 56); }
    public static int mushroomMistClear() { return safe(MUSH_MIST_CLEAR, 20); }

    private static final ModConfigSpec.IntValue DEEP_WATER_REACH, DEEP_WATER_SAMPLES;
    private static final ModConfigSpec.BooleanValue HORN_ECHO, END_MUSIC, WEATHER_SOUNDS;
    private static final ModConfigSpec.DoubleValue VILLAGE_CATALYST, CATALYST_PER_XP;
    private static final ModConfigSpec.IntValue CATALYST_RADIUS, CATALYST_OFFERING, CATALYST_MAX, SHRIEK_CALL_RADIUS, SHRIEK_CALL_COOLDOWN, SHRIEK_CALL_WATCH;
    private static final ModConfigSpec.DoubleValue QUIET_SPOUT_VOLUME, QUIET_SPOUT_PITCH, STORM_RUMBLE_CHANCE, EMBER_CRACKLE_CHANCE, SWARM_CHIME_CHANCE, EYRIE_ADDITIONS_CHANCE, EYRIE_ADDITIONS_DISTANCE;
    private static final ModConfigSpec.IntValue HORN_ECHO_DELAY, DRIFTER_CALL;

    private static volatile LatticeSettings latticeCache;
    private static volatile DimensionScale scaleCache;

    public static LatticeSettings lattice() {
        LatticeSettings l = latticeCache;
        if (l == null) {
            try {
                l = new LatticeSettings(CLUSTER_SPACING.get(), JITTER.get(), SPAWN_MIN.get(), SPAWN_MAX.get(), SAT_MIN.get(),
                        SAT_MAX.get(), SAT_DIST_MIN.get(), SAT_DIST_MAX.get(), DOMAIN_MARGIN.get(), END_SCALE.get(), SAT_PEAK.get(),
                        SAT_PEAK_WIDTH.get(), SAT_FALLOFF.get(), WILD_CHANCE.get(), WILD_MAX.get(), WILD_RADIUS.get());
            } catch (IllegalArgumentException | IllegalStateException e) {
                EndOverhaul.LOGGER.error("Invalid lattice config ({}); using defaults", e.getMessage());
                l = LatticeSettings.DEFAULT;
            }
            latticeCache = l;
        }
        return l;
    }

    public static DimensionScale scale() {
        DimensionScale s = scaleCache;
        if (s == null) {
            try {
                s = DimensionScale.parse(END_SCALE.get(), DIMENSION_LEVELS.get(), bad -> EndOverhaul.LOGGER.warn("Ignoring bad dimension level '{}'", bad));
            } catch (IllegalStateException e) {
                s = DimensionScale.vanilla();
            }
            scaleCache = s;
        }
        return s;
    }

    // ---- life value and wild dragons (V1-A) ----
    public static io.github.rowena151.endoverhaul.lattice.DomainLife.Shape lifeShape() {
        return new io.github.rowena151.endoverhaul.lattice.DomainLife.Shape(safeD(LIFE_FULL, 0.70), safeD(LIFE_HALF_STEP, 0.05), safeD(LIFE_CUTOFF, 1.05));
    }
    /** Ticks a slain dragon's life takes to fade. */
    public static long lifeFadeTicks() { return Math.round(safeD(LIFE_FADE_DAYS, 3.0) * 24000L); }
    public static double lifeHazeMin() { return safeD(LIFE_HAZE_MIN, 0.05); }
    public static double lifeAdditionsMin() { return safeD(LIFE_ADDITIONS_MIN, 0.25); }
    public static double lifeLoopFloor() { return safeD(LIFE_LOOP_FLOOR, 0.35); }
    public static double lifeSpawnMin() { return safeD(LIFE_SPAWN_MIN, 0.1); }
    public static double lifeMusicMin() { return safeD(LIFE_MUSIC_MIN, 0.25); }
    /** Ticks a Dragon Egg on a Heart takes to seed a slain domain's life from 0 back to 1. */
    public static long lifeSeedTicks() { return Math.max(1, Math.round(safeD(LIFE_SEED_DAYS, 5.0) * 24000L)); }
    public static int lifeSeedInterval() { return safe(LIFE_SEED_INTERVAL, 20); }
    public static double wildDragonHealth() { return safeD(WILD_HEALTH, 120.0); }
    public static double wildDragonScale() { return safeD(WILD_SCALE, 0.6); }
    public static int wildScalesMin() { return safe(WILD_SCALES_MIN, 1); }
    public static int wildScalesMax() { return Math.max(wildScalesMin(), safe(WILD_SCALES_MAX, 3)); }
    public static int wildMembranes() { return safe(WILD_MEMBRANES, 1); }
    public static int wildXp() { return safe(WILD_XP, 400); }
    public static int wildNestRadius() { return safe(WILD_NEST_RADIUS, 8); }
    public static double wildNestBurn() { return safeD(WILD_NEST_BURN, 0.5); }
    public static int wildNestLandings() { return safe(WILD_NEST_LANDINGS, 2); }
    public static double wildNestBones() { return safeD(WILD_NEST_BONES, 0.18); }
    public static int wildNestSpoils() { return safe(WILD_NEST_SPOILS, 5); }
    public static double wildIslandRadius() { return safe(WILD_ISLAND_RADIUS, 56); }
    public static int wildWakeDistance() { return safe(WILD_ARENA, 256); }
    public static boolean wildReturns() { return safeB(WILD_RETURNS, true); }
    public static long wildReturnTicks() { return Math.round(safeD(WILD_RETURN_DAYS, 7.0) * 24000L); }
    public static int wildReturnCheckTicks() { return safe(WILD_RETURN_CHECK, 200); }
    public static int healSpillXp() { return safe(HEAL_SPILL_XP, 3); }
    public static int healSpillInterval() { return safe(HEAL_SPILL_INTERVAL, 40); }
    public static double healSpillRadius() { return safeD(HEAL_SPILL_RADIUS, 8.0); }

    public static double eyrieRadius() {
        return safe(EYRIE_RADIUS, 180);
    }

    public static double satelliteIslandRadius() {
        return safe(SATELLITE_ISLAND_RADIUS, 96);
    }

    public static double domainDebrisChance() {
        return safeD(DOMAIN_DEBRIS_THRESHOLD, 0.008);
    }

    public static double smallDebrisShare() {
        return safeD(SMALL_DEBRIS_SHARE, 0.6);
    }

    public static int steppingStoneSpacing() {
        return safe(STEPPING_STONE_SPACING, 64);
    }

    public static boolean causewaysEnabled() { return safeB(CAUSEWAYS_ENABLED, true); }
    public static int causewayCityClear() { return safe(CAUSEWAY_CITY_CLEAR, 3); }

    /** The causeway numbers ({@code terrain.causeways}). */
    public static io.github.rowena151.endoverhaul.lattice.WellCauseways.Params causewayParams() {
        var d = io.github.rowena151.endoverhaul.lattice.WellCauseways.Params.DEFAULT;
        return new io.github.rowena151.endoverhaul.lattice.WellCauseways.Params(safe(CAUSEWAY_LINKS, d.links()), safeD(CAUSEWAY_MAX_LENGTH, d.maxLength()),
                safeD(CAUSEWAY_SPACING, d.spacing()), safeD(CAUSEWAY_COURT_GAP, d.courtGap()), safeD(CAUSEWAY_STRAY, d.stray()), safeD(CAUSEWAY_BOW, d.bow()),
                safeD(CAUSEWAY_RADIUS_MIN, d.radiusMin()), safeD(CAUSEWAY_RADIUS_MAX, d.radiusMax()), safeD(CAUSEWAY_GAP_CHANCE, d.gapChance()),
                safeD(CAUSEWAY_STRETCH, d.stretch()), safeD(CAUSEWAY_PEBBLE_CHANCE, d.pebbleChance()), safeD(CAUSEWAY_PEAK_MIN, d.peakMin()));
    }

    public static double wastesDebrisChance() {
        return safeD(WASTES_DEBRIS_THRESHOLD, 0.0015);
    }

    public static boolean voidSurface() { return safeB(VOID_SURFACE, true); }
    public static double voidSurfaceTint() { return safeD(VOID_SURFACE_TINT, 0.94); }
    public static int voidStarsPerChunk() { return safe(VOID_STARS, 0); }
    public static int voidStarRange() { return safe(VOID_STAR_RANGE, 8); }
    public static int voidSurfaceReach() { return safe(VOID_SURFACE_REACH, 1024); }
    public static double voidStarSize() { return safeD(VOID_STAR_SIZE, 0.32); }
    public static double voidStarBrightness() { return safeD(VOID_STAR_BRIGHT, 0.8); }
    public static double voidStarTwinkle() { return safeD(VOID_STAR_TWINKLE, 0.45); }
    public static double voidStarTwinkleSpeed() { return safeD(VOID_STAR_TWINKLE_SPEED, 0.02); }
    public static int deckMaxPuffs() { return safe(DECK_MAX_PUFFS, 30000); }
    public static double deckBuildHeadroom() { return safeD(DECK_BUILD_HEADROOM, 1.25); }
    public static double deckCloudOpacity() { return safeD(DECK_LAYER_OPACITY, 0.92); }
    public static double deckBoxStep() { return safeD(DECK_BOX_STEP, 6.0); }
    public static double deckBoxThick() { return safeD(DECK_BOX_THICK, 0.65); }
    public static double deckBoxThin() { return safeD(DECK_BOX_THIN, 0.3); }
    public static double deckGreenTint() { return safeD(DECK_GREEN_TINT, 0.8); }
    public static double deckCalmOpacity() { return safeD(DECK_CALM_OPACITY, 0.35); }
    public static double deckChurn() { return safeD(DECK_CHURN, 0.12); }
    public static double deckTowerShare() { return safeD(DECK_TOWERS, 0.4); }
    public static double deckWallOpacity() { return safeD(DECK_WALL_OPACITY, 0.9); }
    public static double deckWallRise() { return safeD(DECK_WALL_RISE, 0.45); }
    public static double deckWallFlashChance() { return safeD(DECK_WALL_FLASH, 0.12); }
    public static double deckWallHaze() { return safeD(DECK_WALL_HAZE, 0.35); }
    public static io.github.rowena151.endoverhaul.domain.StormWall.Params deckWallParams() {
        var d = io.github.rowena151.endoverhaul.domain.StormWall.Params.DEFAULT;
        return new io.github.rowena151.endoverhaul.domain.StormWall.Params(safe(DECK_WALL_INNER, (int) d.inner()), safe(DECK_WALL_REACH, (int) d.reach()),
                safe(DECK_WALL_SPACING, (int) d.spacing()), safe(DECK_WALL_HEIGHT, (int) d.height()), safe(DECK_WALL_HEAP_IN, (int) d.heapIn()));
    }
    public static double stormFogEaseSeconds() { return safeD(STORM_FOG_EASE, 1.5); }
    public static double groveHazeEaseSeconds() { return safeD(GROVE_EASE, 2.5); }
    public static double groveHazeSpread() { return safeD(GROVE_SPREAD, 8.0); }
    public static double voidSurfaceFogDim() { return safeD(VOID_SURFACE_FOG_DIM, 1.0); }
    public static boolean roughTerrain() { return safeB(ROUGH_TERRAIN, true); }
    public static boolean bigSpires() { return roughTerrain() && safeB(BIG_SPIRES, true); }
    public static int bigSpireCell() { return safe(BIG_SPIRE_CELL, 192); }
    public static double bigSpireChance() { return safeD(BIG_SPIRE_CHANCE, 0.8); }
    public static int bigSpireBaseY() { return safe(BIG_SPIRE_BASE_Y, 54); }
    public static int bigSpireMinRadius() { return safe(BIG_SPIRE_MIN_RADIUS, 7); }
    public static int bigSpireMaxRadius() { return Math.max(bigSpireMinRadius(), safe(BIG_SPIRE_MAX_RADIUS, 13)); }
    public static int bigSpireMinHeight() { return safe(BIG_SPIRE_MIN_HEIGHT, 34); }
    public static int bigSpireMaxHeight() { return Math.max(bigSpireMinHeight(), safe(BIG_SPIRE_MAX_HEIGHT, 62)); }
    public static double bigSpireCentreLand() { return safeD(BIG_SPIRE_CENTRE, 55.0); }
    public static double bigSpireRimLand() { return safeD(BIG_SPIRE_RIM, 22.0); }
    public static int bigSpireClearance() { return safe(BIG_SPIRE_CLEARANCE, 80); }
    public static double roughMargin() { return safeD(ROUGH_MARGIN, 0.25); }
    public static double roughWastes() { return safeD(ROUGH_WASTES, 0.6); }
    public static double roughDeep() { return safeD(ROUGH_DEEP, 1.0); }
    public static int roughShearCell() { return safe(ROUGH_SHEAR_CELL, 96); }
    public static double roughShearChance() { return safeD(ROUGH_SHEAR_CHANCE, 0.45); }
    public static int roughShearRadius() { return Math.min(safe(ROUGH_SHEAR_RADIUS, 72), roughShearCell()); }
    public static int roughShearMin() { return safe(ROUGH_SHEAR_MIN, 2); }
    public static int roughShearMax() { return Math.max(roughShearMin(), safe(ROUGH_SHEAR_MAX, 6)); }
    public static double roughTerraceEdge() { return safeD(ROUGH_TERRACE_EDGE, 0.08); }
    public static double roughShearWaver() { return safeD(ROUGH_SHEAR_WAVER, 2.6); }
    public static int roughFade() { return safe(ROUGH_FADE, 24); }
    public static int roughStructureClear() { return safe(ROUGH_STRUCTURE_CLEAR, 8); }
    public static int roughTerraceStep() { return safe(ROUGH_TERRACE_STEP, 3); }
    public static double roughTerraceShare() { return safeD(ROUGH_TERRACE_SHARE, 0.5); }
    public static double roughSpireChance() { return safeD(ROUGH_SPIRE_CHANCE, 0.25); }
    public static int roughSpireMin() { return safe(ROUGH_SPIRE_MIN, 7); }
    public static int roughSpireMax() { return Math.max(roughSpireMin(), safe(ROUGH_SPIRE_MAX, 20)); }
    public static double roughHangingChance() { return safeD(ROUGH_HANGING_CHANCE, 0.6); }
    public static double roughCraterChance() { return safeD(ROUGH_CRATER_CHANCE, 0.2); }
    public static int roughCraterDepth() { return safe(ROUGH_CRATER_DEPTH, 4); }

    public static int frameReturnSearch() { return safe(FRAME_RETURN_SEARCH, 24); }
    public static boolean lightPairs() { return safeB(LIGHT_PAIRS, true); }
    public static boolean keepArrivals() { return safeB(KEEP_ARRIVALS, true); }
    public static int pairSearch() { return safe(PAIR_SEARCH, 12); }
    public static int pairReach() { return safe(PAIR_REACH, 48); }

    public static int endLandingSearchRadius() { return safe(END_SEARCH_RADIUS, 64); }
    public static int frameSnapDistance() { return safe(FRAME_SNAP, 1024); }
    public static int endPlatformY() { return safe(END_PLATFORM_Y, 49); }
    public static int netherScanTop() { return safe(NETHER_SCAN_TOP, 120); }
    public static double halfCharge() { return safeD(HALF_CHARGE, 0.5); }
    public static double doubleCharge() { return safeD(DOUBLE_CHARGE, 2.0); }
    public static double tripleCharge() { return safeD(TRIPLE_CHARGE, 3.0); }
    public static double keeperHealth() { return safeD(KEEPER_HEALTH, 400.0); }
    public static int lithXpMin() { return safe(LITH_XP_MIN, 30); }
    public static int lithXpMax() { return safe(LITH_XP_MAX, 50); }
    public static int wyrmXp() { return safe(WYRM_XP, 3); }
    public static double keeperAttack() { return safeD(KEEPER_ATTACK, 16.0); }
    public static double keeperArmor() { return safeD(KEEPER_ARMOR, 8.0); }
    public static double keeperSpeed() { return safeD(KEEPER_SPEED, 0.22); }
    public static int keeperLeash() { return safe(KEEPER_LEASH, 10); }
    public static int keeperDungeonSpacing() { return safe(KEEPER_DUNGEON_SPACING, 1536); }
    public static int keeperDungeonDomainDistance() { return safe(KEEPER_DUNGEON_DOMAIN_DISTANCE, 384); }
    public static int keeperDungeonWellClearance() { return safe(KEEPER_DUNGEON_WELL_CLEARANCE, 24); }
    public static int keeperDungeonCover() { return safe(KEEPER_DUNGEON_COVER, 4); }
    public static double chainboundHealth() { return safeD(CB_HEALTH, 20.0); }
    public static double chainboundDamage() { return safeD(CB_DAMAGE, 3.0); }
    public static double chainboundSpeed() { return safeD(CB_SPEED, 0.27); }
    public static double chainboundArmor() { return safeD(CB_ARMOR, 4.0); }
    public static double chainboundLashMin() { return safeD(CB_LASH_MIN, 3.0); }
    public static double chainboundLashMax() { return safeD(CB_LASH_MAX, 8.0); }
    public static double chainboundLashPull() { return safeD(CB_LASH_PULL, 0.8); }
    public static int chainboundLashCooldown() { return safe(CB_LASH_COOLDOWN, 100); }
    public static int chainboundLashSlow() { return safe(CB_LASH_SLOW, 40); }
    public static int chainboundLashWindup() { return safe(CB_LASH_WINDUP, 8); }
    public static double chainboundLashReachSlack() { return safeD(CB_LASH_SLACK, 1.0); }
    public static int chainboundLashMissCooldown() { return safe(CB_LASH_MISS, 50); }
    public static double companionRange() { return safeD(CB_ASSIST, 24.0); }
    public static double shellwardSpeed() { return safeD(SW_SPEED, 0.2); }
    public static int shellwardRestTicks() { return safe(SW_REST, 200); }
    public static double shellwardGlareMin() { return safeD(SW_GLARE_MIN, 2.5); }
    public static double shellwardHealth() { return safeD(SW_HEALTH, 24.0); }
    public static double shellwardArmor() { return safeD(SW_ARMOR, 4.0); }
    public static double shellwardShutDamage() { return safeD(SW_SHUT_DAMAGE, 0.2); }
    public static double shellwardBash() { return safeD(SW_BASH, 5.0); }
    public static double shellwardGlareRange() { return safeD(SW_GLARE_RANGE, 16.0); }
    public static double shellwardGlareDamage() { return safeD(SW_GLARE_DAMAGE, 4.0); }
    public static int shellwardGlareWindup() { return safe(SW_GLARE_WINDUP, 30); }
    public static int shellwardGlareCooldown() { return safe(SW_GLARE_COOLDOWN, 80); }
    public static int shellwardOpenAfter() { return safe(SW_OPEN_AFTER, 30); }
    public static double shellwardWakeRange() { return safeD(SW_WAKE, 6.0); }
    public static int shellwardLeash() { return safe(SW_LEASH, 8); }
    public static int shellwardsPerHall() { return safe(SW_COUNT, 2); }
    public static double shellwardRelease() { return safeD(SW_RELEASE, 0.5); }
    public static boolean keeperDungeonSpawner() { return safeB(KEEPER_DUNGEON_SPAWNER, true); }
    public static String keeperDungeonSpawnerMob() {
        try {
            return KEEPER_DUNGEON_SPAWNER_MOB.get();
        } catch (IllegalStateException e) {
            return "";
        }
    }
    public static int strongholdPillagers() { return safe(STRONGHOLD_PILLAGERS, 4); }
    public static boolean strongholdCaptain() { return safeB(STRONGHOLD_CAPTAIN, true); }
    public static int strongholdCampRadius() { return safe(STRONGHOLD_CAMP_RADIUS, 20); }
    public static int strongholdCampSearch() { return safe(STRONGHOLD_CAMP_SEARCH, 96); }
    public static int strongholdCampStep() { return safe(STRONGHOLD_CAMP_STEP, 8); }
    public static boolean strongholdSilverfishSpawner() { return safeB(STRONGHOLD_SILVERFISH, true); }
    public static int strongholdInsidePillagers() { return safe(STRONGHOLD_INSIDE_PILLAGERS, 4); }
    public static int strongholdInsideRadius() { return safe(STRONGHOLD_INSIDE_RADIUS, 32); }
    public static double strongholdDeepChance() { return safeD(STRONGHOLD_DEEP_CHANCE, 0.25); }
    public static int strongholdEndRemasteredEmpty() { return safe(STRONGHOLD_ENDREM_EMPTY, 1); }
    public static int strongholdDeepDepth() { return safe(STRONGHOLD_DEEP_DEPTH, 56); }
    public static double keeperPullMin() { return safeD(KEEPER_PULL_MIN, 6.0); }
    public static double keeperPullMax() { return Math.max(keeperPullMin(), safeD(KEEPER_PULL_MAX, 16.0)); }
    public static int keeperPullCooldown() { return safe(KEEPER_PULL_COOLDOWN, 100); }
    public static double keeperSweepRadius() { return safeD(KEEPER_SWEEP_RADIUS, 4.5); }
    public static double keeperSweepDamage() { return safeD(KEEPER_SWEEP_DAMAGE, 10.0); }
    public static int keeperSweepWindup() { return safe(KEEPER_SWEEP_WINDUP, 24); }
    public static int keeperSweepCooldown() { return safe(KEEPER_SWEEP_COOLDOWN, 160); }
    public static int keeperVulnerableTicks() { return safe(KEEPER_VULNERABLE_TICKS, 60); }
    public static double keeperVulnerableMultiplier() { return safeD(KEEPER_VULNERABLE_MULT, 2.0); }
    public static int keeperBossBarRange() { return safe(KEEPER_BAR_RANGE, 24); }
    public static double keeperAwakenRange() { return safeD(KEEPER_AWAKEN_RANGE, 8.0); }
    public static int keeperAwakenTicks() { return safe(KEEPER_AWAKEN_TICKS, 40); }
    public static double keeperPhase2() { return safeD(KEEPER_PHASE2, 0.6); }
    public static double keeperPhase3() { return safeD(KEEPER_PHASE3, 0.25); }
    public static int keeperShiftTicks() { return safe(KEEPER_SHIFT_TICKS, 20); }
    public static double keeperProjectileMultiplier() { return safeD(KEEPER_PROJECTILE_MULT, 0.5); }
    public static double keeperSlamRadius() { return safeD(KEEPER_SLAM_RADIUS, 5.0); }
    public static double keeperSlamDamage() { return safeD(KEEPER_SLAM_DAMAGE, 9.0); }
    public static int keeperSlamWindup() { return safe(KEEPER_SLAM_WINDUP, 20); }
    public static int keeperSlamCooldown() { return safe(KEEPER_SLAM_COOLDOWN, 140); }
    public static double keeperGlareRange() { return safeD(KEEPER_GLARE_RANGE, 20.0); }
    public static double keeperGlareDamage() { return safeD(KEEPER_GLARE_DAMAGE, 8.0); }
    public static int keeperGlareWindup() { return safe(KEEPER_GLARE_WINDUP, 30); }
    public static int keeperGlareCooldown() { return safe(KEEPER_GLARE_COOLDOWN, 120); }
    public static double keeperPhase3Speed() { return safeD(KEEPER_P3_SPEED, 1.25); }
    public static int keeperResetTicks() { return safe(KEEPER_RESET_TICKS, 200); }
    public static int keeperBossBarVerticalRange() { return safe(KEEPER_BAR_VERTICAL, 8); }
    public static int riftPearlCooldown() { return safe(RIFT_PEARL_COOLDOWN, 20); }
    public static int riftMobCooldown() { return safe(RIFT_MOB_COOLDOWN, 100); }

    public enum MobsPass { ALL, PASSIVE, NONE }

    public enum OverchargeMode { TEMPORARY, PERMANENT }

    public static int overchargeCap() { return safe(OC_CAP, 30); }
    public static int overchargeUses() { return safe(OC_USES, 500); }
    public static int overchargeDepth() { return safe(OC_DEPTH, 1); }
    public static double overchargeBoost() { return safeD(OC_BOOST, 0.2); }
    public static double overchargeDecayingShare() { return safeD(OC_DECAYING, 0.5); }
    public static int permanentCap() { return safe(OC_PERMANENT_CAP, 2); }
    public static double puffwispAuraRadius() { return safeD(PW_AURA_RADIUS, 4.0); }
    public static int puffwispAuraTicks() { return safe(PW_AURA_TICKS, 40); }
    public static int puffwispAuraAmplifier() { return safe(PW_AURA_AMP, 0); }
    public static int puffwispLeashAmplifier() { return safe(PW_LEASH_AMP, 1); }
    public static int puffwispPulseTicks() { return safe(PW_PULSE, 100); }
    public static double puffwispLiftSpeed() { return safeD(PW_LIFT, 0.3); }
    public static double puffwispLiftMaxWidth() { return safeD(PW_LIFT_WIDTH, 0.8); }
    public static double puffwispFlyingSpeed() { return safeD(PW_SPEED, 0.07); }
    public static int puffwispCruiseMin() { return safe(PW_CRUISE_MIN, 6); }
    public static int puffwispCruiseMax() { return safe(PW_CRUISE_MAX, 18); }
    public static int puffwispRoam() { return safe(PW_ROAM, 12); }
    public static int puffwispBreedCap() { return safe(PW_BREED_CAP, 8); }
    public static int puffwispSpawnInterval() { return safe(PW_INTERVAL, 600); }
    public static double puffwispSpawnChance() { return safeD(PW_CHANCE, 0.2); }
    public static int puffwispSpawnCap() { return safe(PW_CAP, 3); }
    public static int puffwispSpawnRange() { return safe(PW_RANGE, 48); }
    public static int puffwispGroveEdge() { return safe(PW_EDGE, 24); }
    public static int preySpawnRange() { return safe(PREY_RANGE, 40); }
    public static double preyLifeFull() { return safeD(PREY_LIFE_FULL, 0.7); }
    public static double preyLifeHalfStep() { return safeD(PREY_LIFE_HALF, 0.05); }
    public static double preyLifeCutoff() { return safeD(PREY_LIFE_CUTOFF, 1.05); }
    public static int firstHuntInterval() { return safe(PREY_FIRST_HUNT, 400); }
    public static int scutterSpawnInterval() { return safe(SC_INTERVAL, 400); }
    public static double scutterSpawnChance() { return safeD(SC_CHANCE, 0.35); }
    public static double scutterWildShare() { return safeD(SC_WILD, 0.6); }
    public static int scutterSpawnCap() { return safe(SC_CAP, 6); }
    public static int scutterGroup() { return safe(SC_GROUP, 4); }
    public static int scutterBreedCap() { return safe(SC_BREED_CAP, 12); }
    public static int scutterCurlTicks() { return safe(SC_CURL_TICKS, 80); }
    public static double scutterCurlDamage() { return safeD(SC_CURL_DAMAGE, 0.4); }
    public static int scutterScareRange() { return safe(SC_SCARE, 6); }
    public static int scutterForageInterval() { return safe(SC_FORAGE, 160); }
    public static int scutterLoveDanceInterval() { return safe(SC_LOVE_CHANCE, 60); }
    public static int scutterLoveDanceCooldown() { return safe(SC_LOVE_COOLDOWN, 60); }
    public static int mothSpawnInterval() { return safe(MOTH_INTERVAL, 300); }
    public static double mothSpawnChance() { return safeD(MOTH_CHANCE, 0.35); }
    public static double mothWildShare() { return safeD(MOTH_WILD, 0.2); }
    public static int mothSpawnCap() { return safe(MOTH_CAP, 6); }
    public static int mothGroup() { return safe(MOTH_GROUP, 3); }
    public static int mothFlowerRange() { return safe(MOTH_FLOWER_RANGE, 10); }
    public static int mothPerchMin() { return safe(MOTH_PERCH_MIN, 100); }
    public static int mothPerchMax() { return safe(MOTH_PERCH_MAX, 300); }
    public static double mothPollinateChance() { return safeD(MOTH_POLLINATE, 0.25); }
    public static double mothStartleRange() { return safeD(MOTH_STARTLE_RANGE, 2.5); }
    public static int mothStartleCooldown() { return safe(MOTH_STARTLE_COOLDOWN, 160); }
    public static int mothCaveSettle() { return safe(MOTH_CAVE_SETTLE, 5); }
    public static int mothFloorSearch() { return safe(MOTH_FLOOR_SEARCH, 40); }
    public static int mothCaveHeight() { return safe(MOTH_CAVE_HEIGHT, 12); }
    public static int mothPuffDelay() { return safe(MOTH_PUFF_DELAY, 20); }
    public static int shardmoleSpawnInterval() { return safe(MOLE_INTERVAL, 600); }
    public static double shardmoleSpawnChance() { return safeD(MOLE_CHANCE, 0.3); }
    public static double shardmoleWildShare() { return safeD(MOLE_WILD, 0.4); }
    public static int shardmoleSpawnCap() { return safe(MOLE_CAP, 3); }
    public static int shardmoleGroup() { return safe(MOLE_GROUP, 2); }
    public static double shardmoleObsidianShare() { return safeD(MOLE_OBSIDIAN, 0.5); }
    public static int shardmoleBurrowRange() { return safe(MOLE_RANGE, 7); }
    public static int shardmoleEmergeTicks() { return safe(MOLE_EMERGE, 120); }
    public static double shardmoleBurrowedDamage() { return safeD(MOLE_DAMAGE, 0.25); }
    public static int firstSightScanTicks() { return safe(FS_SCAN_TICKS, 10); }
    public static boolean firstSightFromTrinket() { return safeB(FS_FROM_TRINKET, true); }
    public static int firstSightGateRange() { return safe(FS_GATE_RANGE, 160); }
    public static int firstSightSyncTicks() { return safe(FS_SYNC_TICKS, 20); }
    public static int firstSightMaxLines() { return safe(FS_MAX_LINES, 48); }
    public static int firstSightLineLength() { return safe(FS_LINE_LENGTH, 64); }
    public static int firstSightUpLength() { return safe(FS_UP_LENGTH, 192); }
    public static double firstSightLineWidth() { return safeD(FS_LINE_WIDTH, 0.2); }
    public static double firstSightWidthPerBlock() { return safeD(FS_WIDTH_PER_BLOCK, 0.006); }
    public static double firstSightLineAlpha() { return safeD(FS_LINE_ALPHA, 0.85); }
    public static double firstSightPulseSpeed() { return safeD(FS_PULSE_SPEED, 12.0); }
    public static double firstSightGrade() { return safeD(FS_GRADE, 1.0); }
    public static double firstSightFogTint() { return safeD(FS_FOG_TINT, 0.6); }
    public static double firstSightWash() { return safeD(FS_WASH, 0.35); }
    public static double driftEndCrystalRange() { return safeD(SHELF_END_CRYSTAL_RANGE, 4.0); }

    public static OverchargeMode overchargeMode() {
        try {
            return OC_MODE.get();
        } catch (IllegalStateException e) {
            return OverchargeMode.TEMPORARY;
        }
    }

    public static MobsPass riftMobsPass() {
        try {
            return RIFT_MOBS_PASS.get();
        } catch (IllegalStateException ex) {
            return MobsPass.PASSIVE;
        }
    }
    public static int postReplantInterval() { return safe(POST_REPLANT_INTERVAL, 6000); }
    public static int postReplantChunks() { return safe(POST_REPLANT_CHUNKS, 6); }
    public static int dragonRoarRange() { return safe(DRAGON_ROAR_RANGE, 512); }

    public static int riftMoveLimit() { return safe(RIFT_MOVE_LIMIT, 6); }
    public static boolean riftRecallFromOthers() { return choice(RIFT_RECALL_OTHERS); }

    public enum Preset { PRIVATE, PUBLIC }
    /** A preset-governed switch: PRESET follows presets.serverPreset (on for PRIVATE), YES and NO override it. */
    public enum Choice { PRESET, YES, NO }
    public enum HeartRemoval { PRESET, ANYONE, KILLER_ONLY }

    public static Preset serverPreset() {
        try {
            return SERVER_PRESET.get();
        } catch (IllegalStateException e) {
            return Preset.PRIVATE;
        }
    }

    private static boolean choice(ModConfigSpec.EnumValue<Choice> v) {
        Choice c;
        try {
            c = v.get();
        } catch (IllegalStateException e) {
            c = Choice.PRESET;
        }
        return c == Choice.PRESET ? serverPreset() == Preset.PRIVATE : c == Choice.YES;
    }


    /** Tests only: switch the preset in memory (not saved). */
    public static void presetForTests(Preset p) {
        SERVER_PRESET.set(p);
    }

    /** Whether only the player who killed a cluster's dragon may lift its Heart off the perch pedestal. */
    public static boolean heartKillerOnly() {
        HeartRemoval h;
        try {
            h = HEART_REMOVAL.get();
        } catch (IllegalStateException e) {
            h = HeartRemoval.PRESET;
        }
        return h == HeartRemoval.PRESET ? serverPreset() == Preset.PUBLIC : h == HeartRemoval.KILLER_ONLY;
    }
    public static boolean riftRecipeEnabled() { return safeB(RIFT_RECIPE, true); }
    public static int riftLeashRadius() { return safe(RIFT_LEASH_RADIUS, 10); }
    public static int altarSculkCost() { return safe(ALTAR_SCULK_COST, 8); }
    public static int altarRadius() { return safe(ALTAR_RADIUS, 6); }
    public static int altarSeepedPerBottle() { return safe(ALTAR_SEEPED, 8); }
    public static int altarDurabilityPerSculk() { return safe(ALTAR_MEND, 32); }
    public static int perchOffset() { return safe(PERCH_OFFSET, 56); }
    public static int perchRise() { return safe(PERCH_RISE, 16); }
    public static int pillarCount() { return safe(PILLAR_COUNT, 10); }
    public static int pillarRing() { return safe(PILLAR_RING, 38); }
    /** Farthest a pillar stands from its perch (never under {@link #pillarRing()}). */
    public static int pillarRingMax() { return Math.max(pillarRing(), safe(PILLAR_RING_MAX, 190)); }
    private static final ModConfigSpec.IntValue PILLAR_RING_MAX;
    public static int arenaRadius() { return safe(ARENA_RADIUS, 256); }
    public static int dragonLinkDelay() { return safe(DRAGON_LINK_DELAY, 10); }
    public static int dragonArrivalHeight() { return safe(ARRIVAL_HEIGHT, 80); }
    public static double dragonArrivalRadius() { return safeD(ARRIVAL_RADIUS, 56.0); }
    public static int dragonArrivalWatchRange() { return safe(ARRIVAL_WATCH, 144); }
    public static int dragonArrivalUnderCloud() { return safe(ARRIVAL_CLOUD, 14); }
    public static double dragonArrivalSpeed() { return safeD(ARRIVAL_SPEED, 0.8); }
    public static double dragonSettleSpeed() { return safeD(SETTLE_SPEED, 0.3); }
    public static int dragonLiftOff() { return safe(LIFT_OFF, 12); }
    public static int dragonDeathFlight() { return safe(DEATH_FLIGHT, 300); }
    public static int dragonGlideClearance() { return safe(GLIDE_CLEARANCE, 6); }
    public static int dragonOverhangReach() { return safe(OVERHANG_REACH, 32); }
    public static int dragonRestAfter() { return safe(DRAGON_REST_AFTER, 900); }
    /** Never inside the Roost: a player there always keeps it awake (the storm runs only while it is). */
    public static int dragonWakeRadius() { return Math.max(safe(DRAGON_WAKE_RADIUS, 96), roostRadius()); }
    public static int dragonSeekSeconds() { return safe(DRAGON_SEEK_SECONDS, 10); }
    public static int dragonBarRange() { return safe(DRAGON_BAR_RANGE, 200); }
    public static boolean domeEdge() { return safeB(DOME_EDGE, true); }
    public static double domeStrength() { return safeD(DOME_STRENGTH, 0.22); }
    public static double domeInside() { return safeD(DOME_INSIDE, 0.4); }
    public static int domeBottom() { return safe(DOME_BOTTOM, 0); }
    public static int domeCurve() { return safe(DOME_CURVE, 48); }
    public static boolean deck() { return safeB(DECK, true); }
    public static boolean deckCachedMesh() { return safeB(DECK_CACHED_MESH, true); }
    public static boolean deckTimingLog() { return safeB(DECK_TIMING_LOG, false); }
    public static double packDeepHush() { return safeD(PACK_DEEP_HUSH, 0.9); }
    public static double packWaterTint() { return safeD(PACK_WATER_TINT, 0.8); }
    public static double packDeepLight() { return safeD(PACK_DEEP_LIGHT, 0.6); }
    public static boolean packPostEffects() { return safeB(PACK_POST_EFFECTS, true); }
    public static io.github.rowena151.endoverhaul.domain.BreathDeck.Params deckParams() {
        var d = io.github.rowena151.endoverhaul.domain.BreathDeck.Params.DEFAULT;
        return new io.github.rowena151.endoverhaul.domain.BreathDeck.Params(safeD(DECK_SPACING, d.spacing()), safe(DECK_MAX_CELLS, d.maxCells()), safe(DECK_CYCLE, (int) d.cycle()),
                safeD(DECK_CURVE, d.curve()), safeD(DECK_SPIRAL, d.spiral()), safe(DECK_EYE, (int) d.eye()), safe(DECK_EYE_FADE, (int) d.eyeFade()),
                safe(DECK_RIM_FADE, (int) d.rimFade()), safeD(DECK_CALM, d.calm()), safe(DECK_SWIRL_CORE, (int) d.swirlCore()));
    }
    public static int deckView() { return safe(DECK_VIEW, 1536); }
    public static int deckFogNear() { return safe(DECK_FOG_NEAR, 120); }
    public static boolean deckOffThread() { return safeB(DECK_OFF_THREAD, true); }
    public static int deckRebuildTicks() { return safe(DECK_REBUILD, 3); }
    public static double deckFastShare() { return safeD(DECK_FAST, 0.5); }
    public static double deckFlashChance() { return safeD(DECK_FLASH, 0.05); }
    public static double deckOpacity() { return safeD(DECK_OPACITY, 0.97); }
    public static int deckFogDistance() { return safe(DECK_FOG, 96); }
    public static int dragonChargeWindup() { return safe(DRAGON_CHARGE_WINDUP, 28); }
    public static int dragonStrafeAim() { return safe(DRAGON_STRAFE_AIM, 20); }
    public static int dragonPerchMin() { return safe(DRAGON_PERCH_MIN, 6000); }
    public static int dragonPerchMax() { return safe(DRAGON_PERCH_MAX, 9600); }
    public static boolean dragonPatrol() { return safeB(DRAGON_PATROL, true); }
    public static int dragonPatrolMin() { return safe(PATROL_MIN, 3600); }
    public static int dragonPatrolMax() { return safe(PATROL_MAX, 7200); }
    public static int dragonPatrolRadiusMin() { return safe(PATROL_RADIUS_MIN, 120); }
    public static int dragonPatrolRadiusMax() { return safe(PATROL_RADIUS_MAX, 200); }
    public static int dragonPatrolWaypoints() { return safe(PATROL_WAYPOINTS, 8); }
    public static int dragonPatrolHeight() { return safe(PATROL_HEIGHT, 28); }
    public static int dragonPatrolMargin() { return safe(PATROL_MARGIN, 24); }
    public static int dragonPatrolMaxTicks() { return safe(PATROL_MAX_TICKS, 4800); }
    public static int dragonReplantReach() { return safe(DRAGON_REPLANT_REACH, 32); }
    public static int dragonReplantInterval() { return safe(DRAGON_REPLANT_INTERVAL, 2400); }
    public static int dragonReplantRetry() { return safe(DRAGON_REPLANT_RETRY, 200); }
    public static boolean breathStormFog() { return safeB(STORM_FOG, true); }
    public static int breathStormFogDistance() { return safe(STORM_FOG_DISTANCE, 48); }
    public static double breathStormFogPerDay() { return safeD(STORM_FOG_PER_DAY, 2.0); }
    public static int breathStormFogMin() { return safe(STORM_FOG_MIN, 16); }
    public static int breathStormFogBand() { return safe(STORM_FOG_BAND, 24); }
    public static int breathStormFogFade() { return safe(STORM_FOG_FADE, 200); }
    public static int cloudMean() { return safe(CLOUD_MEAN, 160); }
    public static int tideAmplitude() { return safe(TIDE_AMPLITUDE, 16); }
    public static int layerViewDistance() { return safe(LAYER_VIEW, 2048); }
    public static int postRange() { return safe(POST_RANGE, 48); }
    public static boolean postAnimate() { return safeB(POST_ANIMATE, true); }
    public static double postSway() { return safeD(POST_SWAY, 1.0); }
    public static boolean postStir() { return safeB(POST_STIR, true); }
    public static int postStirRange() { return safe(POST_STIR_RANGE, 10); }
    public static boolean postStrain() { return safeB(POST_STRAIN, true); }
    public static boolean postMotes() { return safeB(POST_MOTES, true); }
    public static double postClink() { return safeD(POST_CLINK, 0.04); }
    public static int postRenderDistance() { return safe(POST_RENDER_DISTANCE, 96); }
    public static double postChanceCenter() { return safeD(POST_CHANCE_CENTER, 0.25); }
    public static double postChanceEdge() { return safeD(POST_CHANCE_EDGE, 0.06); }
    public static int groundingDelay() { return safe(GROUNDING_DELAY, 40); }
    public static int dragTicks() { return safe(DRAG_TICKS, 100); }
    public static double dragSpeed() { return safeD(DRAG_SPEED, 1.2); }
    public static int roostRadius() { return safe(ROOST_RADIUS, 80); }
    public static int xpTrailInterval() { return safe(XP_TRAIL_INTERVAL, 100); }
    public static int xpTrailValue() { return safe(XP_TRAIL_VALUE, 4); }
    public static int scaleShedMin() { return safe(SCALE_SHED_MIN, 6000); }
    public static int scaleShedMax() { return Math.max(scaleShedMin(), safe(SCALE_SHED_MAX, 9600)); }
    public static int stormCalm() { return safe(STORM_CALM, 600); }
    public static int stormWild() { return Math.min(stormCalm(), safe(STORM_WILD, 100)); }
    public static int maxLooseScales() { return safe(MAX_LOOSE_SCALES, 16); }
    public static int killScalesMin() { return safe(KILL_SCALES_MIN, 4); }
    public static int killScalesMax() { return Math.max(killScalesMin(), safe(KILL_SCALES_MAX, 8)); }
    public static int firstKillXp() { return safe(FIRST_KILL_XP, 12000); }
    public static int repeatKillXp() { return safe(REPEAT_KILL_XP, 500); }
    public static int breathStormClouds() { return safe(STORM_CLOUDS, 12); }
    public static int breathStormCloudsPerDay() { return safe(STORM_CLOUDS_PER_DAY, 1); }
    public static int breathStormCloudsMax() { return safe(STORM_CLOUDS_MAX, 40); }
    public static int breathStormDuration() { return safe(STORM_DURATION, 6000); }
    public static int breathStormSpread() { return safe(STORM_SPREAD, 32); }
    public static int killMembranes() { return safe(KILL_MEMBRANES, 2); }
    public static int vaultReach() { return safe(VAULT_REACH, 16); }
    public static int skyMaxNodes() { return safe(SKY_MAX_NODES, 4096); }
    public static int skyHalfway() { return safe(SKY_HALFWAY, 8000); }
    public static double skyEyeRange() { return safeD(SKY_EYE_RANGE, 32000.0); }
    public static double skySpyglassRange() { return safeD(SKY_SPYGLASS_RANGE, 40000.0); }
    public static double skyAmethystRange() { return safeD(SKY_AMETHYST_RANGE, 56000.0); }
    public static double skyRangeFade() { return safeD(SKY_RANGE_FADE, 0.3); }
    public static double skyNakedEyeBrightness() { return safeD(SKY_EYE_BRIGHTNESS, 0.22); }
    public static double eoQuietSpawnShare() { return safeD(EO_QUIET_SPAWN, 0.25); }
    public static double eoDomainEdgeLife() { return safeD(EO_LIFE_EDGE, 0.4); }
    public static boolean eoCalmInLivingDomains() { return safeB(EO_CALM, true); }
    public static boolean eoSpareTheFirst() { return safeB(EO_SPARE_FIRST, true); }
    public static double skyStarMergeBlocks() { return safeD(SKY_STAR_MERGE, 256.0); }
    public static double skyConstellationBlocks() { return safeD(SKY_CONSTELLATION, 6000.0); }
    public static double skyStarGrowth() { return safeD(SKY_STAR_GROWTH, 0.3); }
    public static int skyStarGrowthMax() { return safe(SKY_STAR_GROWTH_MAX, 32); }
    public static double skySpyglassDegrees() { return safeD(SKY_SPYGLASS, 1.5); }
    public static int skySpyglassTicks() { return safe(SKY_SPYGLASS_TICKS, 20); }
    public static double skyVisitRadius() { return safeD(SKY_VISIT_RADIUS, 32.0); }
    public static boolean skyRenameNeedsVisit() { return safeB(SKY_RENAME_VISIT, true); }
    public static int skyAmethystSpyglassTicks() { return safe(SKY_AMETHYST_TICKS, 10); }
    public static double skyLightScale() { return safeD(SKY_LIGHT_SCALE, 1.0); }
    public static double skyStarNear() { return safeD(SKY_FIGURE_NEAR, 0.35); }
    public static double skyFigureLines() { return safeD(SKY_FIGURE_LINES, 0.22); }
    public static double skyFigureScopedLines() { return safeD(SKY_FIGURE_SCOPED_LINES, 0.4); }
    public static int cityEyrieClearance() { return safe(CITY_EYRIE_CLEAR, 500); }
    public static double cityTowerLifts() { return safeD(CITY_TOWER_LIFTS, 1.0); }
    public static double cityShipLifts() { return safeD(CITY_SHIP_LIFTS, 0.6); }
    public static int cityMinSurface() { return safe(CITY_MIN_SURFACE, 56); }
    public static int citySatelliteClearance() { return safe(CITY_SAT_CLEAR, 200); }
    public static double cityDomainEdge() { return safeD(CITY_EDGE, 1.15); }
    public static int cityDecayDays() { return safe(CITY_DECAY_DAYS, 10); }
    public static double cityFirstGrowth() { return safeD(CITY_FIRST_GROWTH, 0.15); }
    public static double cityFirstObsidian() { return safeD(CITY_FIRST_OBSIDIAN, 0.07); }
    public static double cityFirstCrying() { return safeD(CITY_FIRST_CRYING, 0.02); }
    public static double cityFirstVeins() { return safeD(CITY_FIRST_VEINS, 0.3); }
    public static double cityCollapse() { return safeD(CITY_COLLAPSE, 1.0); }
    public static double citySag() { return safeD(CITY_SAG, 0.45); }
    public static double cityLeaningTowers() { return safeD(CITY_LEAN, 0.3); }
    public static double cityFallenTops() { return safeD(CITY_FALLEN, 0.45); }
    public static double cityDebris() { return safeD(CITY_DEBRIS, 0.55); }
    public static double cityOvergrowth() { return safeD(CITY_OVERGROWTH, 0.5); }
    public static double cityTopsLost() { return safeD(CITY_TOPS, 0.6); }
    public static double cityBridgeGaps() { return safeD(CITY_BRIDGES, 0.3); }
    public static double cityCrumble() { return safeD(CITY_CRUMBLE, 0.35); }
    public static double cityHoles() { return safeD(CITY_HOLES, 0.07); }
    public static double cityShipDecay() { return safeD(CITY_SHIP, 1.8); }
    public static double cityElytraChance() { return safeD(CITY_ELYTRA, 0.5); }
    public static double cityStillRooms() { return safeD(CITY_STILLS, 0.6); }
    public static double cityRoomsFurnished() { return safeD(CITY_ROOMS, 0.9); }
    public static double cityRoofsUsed() { return safeD(CITY_ROOFS, 0.85); }
    public static double cityBridgesDressed() { return safeD(CITY_BRIDGES_DRESSED, 0.8); }
    public static int cityLayoutTries() { return safe(CITY_LAYOUT_TRIES, 12); }
    public static double cityRoomUrnChance() { return safeD(CITY_ROOM_URN, 0.5); }
    public static double cityElytraDurability() { return safeD(CITY_ELYTRA_LEFT, 0.2); }
    public static double cityTrimHoles() { return safeD(CITY_TRIM, 2.0); }
    public static double cityLightsLost() { return safeD(CITY_LIGHTS, 0.7); }
    public static boolean cityAltars() { return safeB(CITY_ALTARS, true); }
    public static boolean cityTopVault() { return safeB(CITY_TOP_VAULT, true); }
    public static int moteInterval() { return safe(MOTE_INTERVAL, 60); }
    public static int moteCap() { return safe(MOTE_CAP, 8); }
    public static int moteRange() { return safe(MOTE_RANGE, 48); }
    public static int moteLifetime() { return safe(MOTE_LIFETIME, 6000); }
    public static double moteRoam() { return safeD(MOTE_ROAM, 6.0); }
    public static double moteGenerosity() { return safeD(MOTE_GENEROSITY, 0.25); }
    public static int moteReceptiveTicks() { return safe(MOTE_RECEPTIVE, 2400); }
    public static int moteSense() { return safe(MOTE_SENSE, 256); }
    public static int moteCapRadius() { return safe(MOTE_CAP_RADIUS, 32); }
    public static int moteReleaseRange() { return safe(MOTE_RELEASE_RANGE, 16); }
    public static int moteShakeCooldown() { return safe(MOTE_SHAKE_COOLDOWN, 20); }
    public static double tearChance() { return safeD(TEAR_CHANCE, 0.004); }
    public static double tearSkip() { return safeD(TEAR_SKIP, 2.0); }
    public static int tearCorrectTicks() { return safe(TEAR_CORRECT, 8); }
    public static int peeledInterval() { return safe(PEELED_INTERVAL, 1200); }
    public static double peeledChance() { return safeD(PEELED_CHANCE, 0.12); }
    public static double peeledDomainChance() { return safeD(PEELED_DOMAIN_CHANCE, 0.02); }
    public static double peeledOverworldChance() { return safeD(PEELED_OVERWORLD, 0.02); }
    public static int peeledStareTicks() { return safe(PEELED_STARE, 60); }
    public static int peeledLookBackTicks() { return safe(PEELED_LOOK_BACK, 30); }
    public static int peeledWellDistance() { return safe(PEELED_AWAY, 128); }
    public static int peeledAloneRadius() { return safe(PEELED_ALONE, 96); }
    public static int peeledWellRange() { return safe(PEELED_WELL_RANGE, 3); }
    public static int peeledSuperchargeTicks() { return safe(PEELED_SUPERCHARGE, 6000); }
    public static int peeledOverflowBottles() { return safe(PEELED_OVERFLOW, 6); }
    public static boolean visitsOn() { return safeB(VISITS_ON, true); }
    public static int visitRollTicks() { return safe(VISITS_ROLL, 6000); }
    public static double visitChance() { return safeD(VISITS_CHANCE, 0.04); }
    public static int visitCityRange() { return safe(VISITS_CITY_RANGE, 96); }
    public static int visitPortalRange() { return safe(VISITS_PORTAL_RANGE, 64); }
    public static int visitRelayRange() { return safe(VISITS_RELAY_RANGE, 48); }
    public static int visitAloneRadius() { return safe(VISITS_ALONE, 128); }
    public static int visitMinDistance() { return safe(VISITS_MIN_DIST, 16); }
    public static int visitMaxDistance() { return safe(VISITS_MAX_DIST, 32); }
    public static int visitStayTicks() { return safe(VISITS_STAY, 24000); }
    public static int visitFadeTicks() { return safe(VISITS_FADE, 100); }
    public static double visitWalkSpeed() { return safeD(VISITS_WALK_SPEED, 0.6); }
    public static int visitSculkRange() { return safe(VISITS_SCULK_RANGE, 8); }
    public static int visitArriveDistance() { return safe(VISITS_ARRIVE, 4); }
    public static int visitGazeEvery() { return safe(VISITS_GAZE_EVERY, 400); }
    public static int visitGazeTicks() { return safe(VISITS_GAZE_TICKS, 100); }
    public static int visitPatchRadius() { return safe(VISITS_PATCH_RADIUS, 2); }
    public static double visitPatchShare() { return safeD(VISITS_PATCH_SHARE, 0.5); }
    public static int visitDespawnDistance() { return safe(VISITS_DESPAWN, 96); }
    public static int peeledVillageCap() { return safe(PEELED_VILLAGE_CAP, 8); }
    public static int peeledStepOutTicks() { return safe(PEELED_STEP_OUT, 60); }
    public static int pinstoneRadius() { return safe(PIN_RADIUS, 6); }
    public static int pinstoneVeinTries() { return safe(PIN_TRIES, 4); }
    public static double pinstoneChanceCentre() { return safeD(PIN_CENTRE, 0.5); }
    public static double pinstoneChanceEdge() { return safeD(PIN_EDGE, 0.08); }
    public static double pinstoneChanceWastes() { return safeD(PIN_WASTES, 0.01); }
    public static int pinstoneVeinMin() { return safe(PIN_VEIN_MIN, 3); }
    public static int pinstoneVeinMax() { return Math.max(pinstoneVeinMin(), safe(PIN_VEIN_MAX, 9)); }
    public static int pinstoneFirstCheckTicks() { return safe(PIN_FIRST_CHECK, 10); }
    public static int pinstoneHiveSlowdown() { return safe(PIN_HIVE_SLOWDOWN, 2); }
    public static boolean custodianEnabled() { return safeB(CUSTODIAN_ON, true); }
    public static double custodianHealth() { return safeD(CUSTODIAN_HEALTH, 80.0); }
    public static double custodianSpeed() { return safeD(CUSTODIAN_SPEED, 0.28); }
    public static double custodianWatchedSpeed() { return safeD(CUSTODIAN_WATCHED_SPEED, 0.35); }
    public static int custodianWatchRange() { return safe(CUSTODIAN_WATCH_RANGE, 32); }
    public static double custodianShutDamage() { return safeD(CUSTODIAN_SHUT_DAMAGE, 0.3); }
    public static double custodianAttackDamage() { return safeD(CUSTODIAN_DAMAGE, 11.0); }
    public static double custodianKnockback() { return safeD(CUSTODIAN_KNOCKBACK, 1.4); }
    public static int custodianSwingWindup() { return safe(CUSTODIAN_SWING, 16); }
    public static double custodianReach() { return safeD(CUSTODIAN_REACH, 3.0); }
    public static int custodianAttackCooldown() { return safe(CUSTODIAN_ATTACK_COOLDOWN, 30); }
    public static int custodianBlinkWindup() { return safe(CUSTODIAN_WINDUP, 8); }
    public static int custodianOpenTicks() { return safe(CUSTODIAN_OPEN, 30); }
    public static int custodianBlinkCooldown() { return safe(CUSTODIAN_BLINK_COOLDOWN, 60); }
    public static double custodianBlinkMinDistance() { return safeD(CUSTODIAN_BLINK_MIN, 3.5); }
    public static int custodianHomeRadius() { return safe(CUSTODIAN_HOME_RADIUS, 11); }
    public static int custodianHomeBelow() { return safe(CUSTODIAN_HOME_BELOW, 14); }
    public static int custodianHomeAbove() { return safe(CUSTODIAN_HOME_ABOVE, 8); }
    public static int custodianTowerDepth() { return safe(CUSTODIAN_TOWER_DEPTH, 48); }
    public static int custodianLeashMargin() { return safe(CUSTODIAN_LEASH, 4); }
    public static double custodianHealPerSecond() { return safeD(CUSTODIAN_HEAL, 4.0); }
    public static int custodianReachCheckTicks() { return safe(CUSTODIAN_REACH_CHECK, 20); }
    public static int custodianCheckTicks() { return safe(CUSTODIAN_CHECK, 20); }
    public static double custodianTendVolume() { return safeD(CUSTODIAN_TEND_VOLUME, 2.0); }
    public static int custodianRoundTicks() { return safe(CUSTODIAN_TEND, 240); }
    public static int custodianXp() { return safe(CUSTODIAN_XP, 40); }
    public static boolean custodianAnyWatcherShuts() { return safeB(CUSTODIAN_ANY_WATCHER, false); }
    public static double custodianHealthPerFighter() { return safeD(CUSTODIAN_PER_FIGHTER, 0.5); }
    public static int custodianMaxFighters() { return safe(CUSTODIAN_MAX_FIGHTERS, 4); }
    public static double firstTearPull() { return safeD(FIRST_TEAR_PULL, 0.3); }
    public static int firstTearRange() { return safe(FIRST_TEAR_RANGE, 32); }
    public static int dragonwingDurability() { return safe(DRAGONWING_DURABILITY, 864); }
    public static int dragonwingDomainBurn() { return safe(DRAGONWING_BURN, 4); }
    public static double dragonwingMembraneRepair() { return safeD(DRAGONWING_MEMBRANE, 0.5); }
    public static double dragonwingScaleRepair() { return safeD(DRAGONWING_SCALE, 0.25); }
    public static int anchoredExtraLife() { return safe(ANCHORED_LIFE, 6000); }
    public static double anchoredRise() { return safeD(ANCHORED_RISE, 0.06); }
    public static double anchoredDrag() { return safeD(ANCHORED_DRAG, 0.9); }
    public static int colonyDays() { return safe(COLONY_DAYS, 3); }
    public static int colonyInterval() { return safe(COLONY_INTERVAL, 2400); }
    public static double colonyChance() { return safeD(COLONY_CHANCE, 0.5); }
    public static int colonyCap() { return safe(COLONY_CAP, 4); }
    public static int colonyRadius() { return safe(COLONY_RADIUS, 64); }
    public static int colonyDomainCap() { return safe(COLONY_DOMAIN_CAP, 16); }
    public static int colonyMinDistance() { return safe(COLONY_MIN_DISTANCE, 24); }
    public static boolean shelllessFromShed() { return safeB(SHELLLESS_FROM_SHED, true); }
    public static double shelllessShellChance() { return safeD(SHELLLESS_SHELL_CHANCE, 0.25); }
    public static double shelllessSpeed() { return safeD(SHELLLESS_SPEED, 0.21); }
    public static double shelllessWastesChance() { return safeD(SHELLLESS_WASTES_CHANCE, 0.0005); }
    public static double decayingCityShellless() { return safeD(DECAYING_SHELLLESS, 0.5); }
    public static double shelllessLithRange() { return safeD(SHELLLESS_LITH_RANGE, 16.0); }
    public static int shelllessLithPits() { return safe(SHELLLESS_LITH_PITS, 2); }
    public static double shelllessLodgedDamage() { return safeD(SHELLLESS_LODGED_DAMAGE, 0.4); }
    public static double shelllessLodgedLeave() { return safeD(SHELLLESS_LODGED_LEAVE, 4.0); }
    public static double shelllessLodgedReach() { return safeD(SHELLLESS_LODGED_REACH, 1.0); }
    public static int shelllessRelodgeCooldown() { return safe(SHELLLESS_RELODGE, 200); }
    public static double shulkerMissChance() { return safeD(SHULKER_MISS, 0.35); }
    public static int hollowInterval() { return safe(HOLLOW_INTERVAL, 1200); }
    public static double hollowAfterKillChance() { return safeD(HOLLOW_AFTER_CHANCE, 0.25); }
    public static double hollowAfterKillDays() { return safeD(HOLLOW_AFTER_DAYS, 3); }
    public static double hollowChance() { return safeD(HOLLOW_CHANCE, 0.05); }
    public static int hollowWellDistance() { return safe(HOLLOW_WELL_DISTANCE, 96); }
    public static int hollowDeepBelow() { return safe(HOLLOW_DEEP, 8); }
    public static int hollowFadeTicks() { return safe(HOLLOW_FADE, 12000); }
    public static int hollowWindow() { return safe(HOLLOW_WINDOW, 1200); }
    public static int hollowSteadyRange() { return safe(HOLLOW_STEADY_RANGE, 16); }
    public static int hollowRestoreRange() { return safe(HOLLOW_RESTORE, 4); }
    public static int hollowWitnessRange() { return safe(HOLLOW_WITNESS, 32); }
    public static double hollowDriftSpeed() { return safeD(HOLLOW_DRIFT, 0.04); }
    public static double hollowFollowSpeed() { return safeD(HOLLOW_FOLLOW, 0.12); }
    public static int bundleItems() { return safe(BUNDLE_STACKS, 1152); }
    public static int bundleCooldown() { return safe(BUNDLE_COOLDOWN, 10); }
    public static boolean relayCommunal() { return choice(RELAY_COMMUNAL); }
    public static int relayCommunalItems() { return safe(RELAY_COMMUNAL_ITEMS, 1728); }
    public static int relayPersonalItems() { return safe(RELAY_PERSONAL_ITEMS, 1728); }
    public static int relayEyrieClearance() { return safe(RELAY_EYRIE_CLEARANCE, 256); }
    public static int relaySatelliteClearance() { return safe(RELAY_SATELLITE_CLEARANCE, 64); }
    public static int latticePortalTicks() { return safe(LATTICE_PORTAL_TICKS, 20); }
    public static io.github.rowena151.endoverhaul.lattice.LatticeSky.Params latticeSky() {
        var d = io.github.rowena151.endoverhaul.lattice.LatticeSky.Params.DEFAULT;
        double band = safeD(SKY_BAND, d.band());
        return new io.github.rowena151.endoverhaul.lattice.LatticeSky.Params(band, safeD(SKY_SIZE, d.size()), safeD(SKY_APPARENT, d.apparent()),
                safeD(SKY_MIN_RADIUS, d.minRadius()), safeD(SKY_MAX_RADIUS, d.maxRadius()), safe(SKY_MIN_STARS, d.minStars()), safe(SKY_MAX_STARS, d.maxStars()),
                safeD(SKY_MARKER_HEIGHT, d.markerHeight()), safeD(SKY_MARKER_SIZE, d.markerSize()), safeD(SKY_MARKER_MIN, d.markerMin()),
                safeD(SKY_MARKER_MAX, d.markerMax()), safe(SKY_FIELD, d.field()));
    }
    public static int wellkeeperRadius() { return safe(WELLKEEPER_RADIUS, 5); }
    public static int keeperQuietTicks() { return safe(KEEPER_QUIET, 24000); }
    public static int mournerLeadRange() { return safe(MOURNER_LEAD_RANGE, 24); }
    public static int elderMinPopulation() { return safe(ELDER_MIN_POPULATION, 5); }
    public static int wayfinderEscortTicks() { return safe(WAYFINDER_ESCORT, 48000); }
    public static int gathererRadius() { return safe(GATHERER_RADIUS, 32); }
    public static int gathererOrbAge() { return safe(GATHERER_ORB_AGE, 2400); }
    public static double bleachedCoralGenerosity() { return safeD(CORAL_WELCOME, 0.25); }
    public static int bleachedCoralTicks() { return safe(CORAL_WELCOME_TICKS, 12000); }
    public static double recoilGenerosity() { return safeD(RECOIL_COOLING, 0.4); }
    public static int recoilTicks() { return safe(RECOIL_TICKS, 12000); }
    public static double elderChance() { return safeD(ELDER_CHANCE, 0.4); }
    public static double elderGenerosity() { return safeD(ELDER_GENEROSITY, 0.3); }
    public static double trinketGenerosity() { return safeD(TRINKET_GENEROSITY, 0.5); }
    public static int sealedLiquidYield() { return safe(SEALED_LIQUID_YIELD, 4); }
    public static double sealedDrinkIgnoreWithin() { return safeD(SEALED_DRINK_IGNORE, 128.0); }
    public static int skyLockMinutes() { return safe(SKY_LOCK_MINUTES, 10); }
    public static int trinketGiftCooldownTicks() { return safe(TRINKET_GIFT_COOLDOWN, 6000); }

    /** What the First give for a First Trinket ({@code first.trinketGifts}), parsed. */
    public static List<io.github.rowena151.endoverhaul.first.TrinketGifts.Gift> trinketGifts() {
        List<? extends String> raw;
        try {
            raw = TRINKET_GIFTS.get();
        } catch (IllegalStateException e) {
            raw = DEFAULT_TRINKET_GIFTS;
        }
        return io.github.rowena151.endoverhaul.first.TrinketGifts.parse(raw);
    }
    public static int firstWellRadius() { return safe(FIRST_WELL_RADIUS, 16); }
    public static int firstSpawnSweep() { return safe(FIRST_SPAWN_SWEEP, 8); }
    public static int firstReachTicks() { return safe(FIRST_REACH, 20); }
    public static int firstFollowTicks() { return safe(FIRST_FOLLOW, 6); }
    public static int firstStandTicks() { return safe(FIRST_STAND, 240); }
    public static double firstTrailChance() { return safeD(FIRST_TRAIL, 0.04); }
    public static int firstOfferRadius() { return safe(FIRST_OFFER_RADIUS, 24); }
    public static double firstSculkGroundShare() { return safeD(FIRST_SCULK_GROUND, 0.3); }
    public static double sculkRecedeChance() { return safeD(SCULK_RECEDE, 1.0); }
    public static double firstReachSpeed() { return safeD(FIRST_REACH_SPEED, 0.3); }
    public static double firstFollowSpeed() { return safeD(FIRST_FOLLOW_SPEED, 2.4); }
    public static int firstPhaseRange() { return safe(FIRST_PHASE_RANGE, 16); }
    public static int firstDomainCheckTicks() { return safe(FIRST_DOMAIN_CHECK, 100); }
    public static int firstCaughtChecks() { return safe(FIRST_CAUGHT, 3); }
    public static int firstAberrantMournTicks() { return safe(FIRST_ABERRANT_MOURN, 100); }
    public static int villageMin() { return safe(VILLAGE_MIN, 2); }
    public static int villageMax() { return Math.max(villageMin(), safe(VILLAGE_MAX, 5)); }
    public static int villageClearance() { return safe(VILLAGE_CLEARANCE, 256); }
    public static int wellRefillTicks() { return safe(WELL_REFILL, 24000); }
    public static int wellDrainMemoryTicks() { return safe(WELL_DRAIN_MEMORY, 72000); }
    public static int wellInsistentDrains() { return safe(WELL_INSISTENT, 2); }
    public static int wellShrinkDrains() { return safe(WELL_SHRINK, 4); }
    public static double wellDrainGenerosity() { return safeD(WELL_DRAIN_GENEROSITY, 0.15); }
    public static int shriekDarknessTicks() { return safe(SHRIEK_DARKNESS, 200); }
    public static int shriekDistance() { return safe(SHRIEK_DISTANCE, 32); }
    public static double wellCloudRadius() { return safeD(CLOUD_RADIUS, 5.0); }
    public static int biomeMargin() { return safe(BIOME_MARGIN, 112); }
    public static double quietGroveSpawnShare() { return safeD(QUIET_GROVE_SPAWNS, 0.3); }
    /** The biome rules (V1-D) from config: see {@link io.github.rowena151.endoverhaul.lattice.EndZones.Rules}. */
    public static io.github.rowena151.endoverhaul.lattice.EndZones.Rules biomeRules() {
        // STARTUP config: once it has loaded the rules never change, so the biome layer's many asks share one record.
        var r = biomeRulesCache;
        if (r != null) return r;
        r = readBiomeRules();
        if (STARTUP_SPEC.isLoaded()) biomeRulesCache = r;
        return r;
    }

    private static volatile io.github.rowena151.endoverhaul.lattice.EndZones.Rules biomeRulesCache;

    private static io.github.rowena151.endoverhaul.lattice.EndZones.Rules readBiomeRules() {
        return new io.github.rowena151.endoverhaul.lattice.EndZones.Rules(safe(BIOME_EYRIE_CLEAR, 128), safe(GROVE_SCALE, 224), safeD(GROVE_COVER, io.github.rowena151.endoverhaul.lattice.EndZones.GROVE_COVER_DEFAULT),
                biomeMargin(), safeD(MARGIN_WOBBLE, 0.3), safe(SHELF_SCALE, 320),
                safeD(SHELF_COVER, io.github.rowena151.endoverhaul.lattice.EndZones.SHELF_COVER_DEFAULT), safe(KELP_SCALE, 384),
                safeD(KELP_COVER, io.github.rowena151.endoverhaul.lattice.EndZones.KELP_COVER_DEFAULT), lifeShape());
    }
    public static int shelfRadius() { return safe(SHELF_RADIUS, 12); }
    public static double shelfGravity() { return safeD(SHELF_GRAVITY, 0.25); }
    public static int heartCrystals() { return safe(SHELF_HEART_CRYSTALS, 3); }
    public static double heartFieldScale() { return safeD(SHELF_HEART_SCALE, 0.5); }
    public static double shelfDriftChance() { return safeD(SHELF_DRIFT_CHANCE, 0.1); }
    public static int shelfSpires() { return safe(SHELF_SPIRES, 2); }
    public static int shelfSmallIsland() { return safe(SHELF_SMALL_ISLAND, 110); }
    public static double shelfCrustSmall() { return safeD(SHELF_CRUST_SMALL, 0.3); }
    public static double shelfCrustLarge() { return safeD(SHELF_CRUST_LARGE, 0.12); }
    public static double shelfHangChance() { return safeD(SHELF_HANG_CHANCE, 0.12); }
    public static double shelfBudGrowth() { return safeD(SHELF_BUD_GROWTH, 0.2); }
    public static double shelfBudChance() { return safeD(SHELF_BUD_CHANCE, 0.04); }
    public static int shelfClusterDrops() { return safe(SHELF_CLUSTER_DROPS, 1); }
    public static int shelfSuspendedClusters() { return safe(SHELF_SUSPENDED_CLUSTERS, 4); }
    public static double shelfProjectileGravity() { return safeD(SHELF_PROJECTILE_GRAVITY, 0.25); }
    public static int shelfProjectileCheck() { return safe(SHELF_PROJECTILE_CHECK, 4); }
    public static int driftMaxStoredXp() { return safe(SHELF_FUEL_MAX, 1000); }
    public static int driftDrainTicks() { return safe(SHELF_FUEL_DRAIN, 100); }
    public static int driftFeedLevels() { return safe(SHELF_FUEL_FEED, 1); }
    public static int groveFogDistance() { return safe(GROVE_FOG, 128); }
    public static int groveHazeClear() { return safe(GROVE_CLEAR, 24); }
    public static int deadPocketSpacing() { return safe(DEAD_SPACING, 1024); }
    public static int anchorMaxCharge() { return safe(ANCHOR_MAX, 4); }
    public static int anchorChargesPerDeath() { return safe(ANCHOR_DEATH, 1); }
    public static int anchorXpPerCharge() { return safe(ANCHOR_XP, 100); }
    public static int anchorMotesPerCharge() { return safe(ANCHOR_MOTES, 4); }
    public static double anchorVillageChance() { return safeD(ANCHOR_VILLAGE, 0.35); }
    public static int stabilisedChorusReach() { return safe(STABLE_CHORUS_REACH, 8); }
    public static int wellCloudBottles() { return safe(CLOUD_BOTTLES, 2); }
    public static int wellCloudRegenTicks() { return safe(CLOUD_REGEN, 12000); }
    public static int wellCloudPasses() { return safe(CLOUD_PASSES, 8); }
    public static int wellCloudCooldown() { return safe(CLOUD_COOLDOWN, 20); }
    public static int firstBottleCooldown() { return safe(FIRST_BOTTLE_COOLDOWN, 24000); }
    public static int firstMournTicks() { return safe(FIRST_MOURN, 200); }
    public static double firstNightGenerosity() { return safeD(FIRST_NIGHT, 0.3); }
    public static double firstMoonGenerosity() { return safeD(FIRST_MOON, 0.2); }
    public static io.github.rowena151.endoverhaul.first.Offerings.Params offerings() {
        return new io.github.rowena151.endoverhaul.first.Offerings.Params(safeD(OFFER_NOTHING, 0.05), safeD(OFFER_SOMETIMES, 0.2), safeD(OFFER_SWING, 0.15), safeD(OFFER_BOTTLE, 0.25));
    }
    public static int latticeLeaveTicks() { return safe(LATTICE_LEAVE_TICKS, 60); }
    /** How long a guided flight lasts, in ticks (holding still first not included). */
    public static io.github.rowena151.endoverhaul.lattice.LatticeNav.Flight latticeFlight() {
        return new io.github.rowena151.endoverhaul.lattice.LatticeNav.Flight((int) Math.round(20 * safeD(LATTICE_FLIGHT_MIN, 8.0)),
                (int) Math.round(20 * safeD(LATTICE_FLIGHT_MAX, 16.0)), 20 * safeD(LATTICE_FLIGHT_PER_THOUSAND, 0.25));
    }
    public static int latticeHoldTicks() { return (int) Math.round(20 * safeD(LATTICE_HOLD, 2.0)); }
    public static double cityElytraSpread() { return safeD(CITY_ELYTRA_SPREAD, 0.5); }
    public static double cityRubble() { return safeD(CITY_RUBBLE, 0.01); }
    public static double vaultGuardRadius() { return safeD(CITY_GUARD_RADIUS, 12.0); }
    public static int cityRuntimeInterval() { return safe(CITY_RUNTIME_INTERVAL, 200); }
    public static int cityRuntimeChunks() { return safe(CITY_RUNTIME_CHUNKS, 2); }
    public static int cityRuntimeRadius() { return safe(CITY_RUNTIME_RADIUS, 4); }
    public static double cityTearPools() { return safeD(CITY_TEAR_POOLS, 0.12); }
    public static int stareTicks() { return safe(STARE_TICKS, 30); }
    public static int stareNoticeTicks() { return safe(STARE_NOTICE, 5); }
    public static double stareHoldWidth() { return safeD(STARE_HOLD_WIDTH, 2.0); }
    public static int stareRange() { return safe(STARE_RANGE, 64); }
    public static int stareGraceTicks() { return safe(STARE_GRACE, 10); }
    public static double dragonHeadVisibility() { return safeD(DRAGON_HEAD_VISIBILITY, 0.07); }
    public static int ascentDuration() { return safe(ASCENT_DURATION, 1800); }
    public static int ascentAbove() { return safe(ASCENT_ABOVE, 40); }
    public static int ascentCloudHeight() { return safe(ASCENT_CLOUD, 192); }
    public static int ascentLift() { return safe(ASCENT_LIFT, 30); }
    public static int ascentMaxLaunchTicks() { return safe(ASCENT_MAX_LAUNCH, 400); }
    public static int ascentStallTicks() { return safe(ASCENT_STALL, 20); }
    public static int ascentGraceTicks() { return safe(ASCENT_GRACE, 40); }
    public static int ascentLandingTicks() { return safe(ASCENT_LANDING, 1200); }
    public static boolean firstKillEgg() { return safeB(FIRST_KILL_EGG, true); }
    public static int senseCells() { return safe(SENSE_CELLS, 2); }
    public static boolean compassFindsEyrie() { return safeB(COMPASS_FINDS_EYRIE, true); }
    public static int eyrieSyncTicks() { return safe(EYRIE_SYNC_TICKS, 40); }
    public static boolean clockInEnd() { return safeB(CLOCK_IN_END, true); }
    public static int pulseNear() { return safe(PULSE_NEAR, 64); }
    public static int pulseFar() { return Math.max(pulseNear() + 1, safe(PULSE_FAR, 16000)); }
    public static int pulseFastest() { return safe(PULSE_FASTEST, 8); }
    public static int pulseSlowest() { return Math.max(pulseFastest(), safe(PULSE_SLOWEST, 80)); }
    /** Never more than there are pillars, or no resummon could ever happen. */
    public static int resummonCrystals() { return Math.max(1, Math.min(safe(RESUMMON_CRYSTALS, 4), Math.max(1, pillarCount()))); }
    public static int heartRadius() { return safe(HEART_RADIUS, 48); }
    public static double destabilisedSlow() { return safeD(DESTABILISED_SLOW, 0.3); }
    public static int destabiliseInterval() { return safe(DESTABILISE_INTERVAL, 100); }

    /** Entity type id to "grace:fate" for creatures a dead domain destabilises. */
    public static java.util.Map<String, String> destabiliseFates() {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        List<? extends String> raw;
        try {
            raw = DESTABILISE_FATES.get();
        } catch (IllegalStateException e) {
            raw = DEFAULT_FATES;
        }
        for (String s : raw) {
            int i = s.indexOf('=');
            if (i > 0) m.put(s.substring(0, i).trim(), s.substring(i + 1).trim());
        }
        return m;
    }

    /** Tuning material item id to the dimension it tunes a pair to. */
    public static java.util.Map<String, String> riftTuning() {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        List<? extends String> raw;
        try {
            raw = RIFT_TUNING.get();
        } catch (IllegalStateException e) {
            raw = DEFAULT_TUNING;
        }
        for (String s : raw) {
            int i = s.indexOf('=');
            if (i > 0) m.put(s.substring(0, i).trim(), s.substring(i + 1).trim());
        }
        return m;
    }

    public static int wellRegion() { return safe(WELL_REGION, 256); }
    public static int wellMargin() { return safe(WELL_MARGIN, 6); }
    public static double wellChance() { return safeD(WELL_CHANCE, 0.55); }
    public static int wellFeatureClearance() { return safe(WELL_FEATURE_CLEARANCE, 18); }
    public static int wellIsletY() { return safe(WELL_ISLET_Y, 62); }
    public static int wellStarterCairns() { return safe(WELL_STARTERS, 3); }
    public static int wellRuinFragments() { return safe(WELL_FRAGMENTS, 4); }
    public static int wellGroundMarkers() { return safe(WELL_MARKERS, 3); }
    public static boolean wellPaths() { return safeB(WELL_PATHS, true); }
    public static int wellWayfinderRange() { return safe(WELL_WAYFINDER_RANGE, 4096); }
    public static int wellLocateFar() { return safe(WELL_LOCATE_FAR, 12288); }
    public static int wellReturnDistance() { return safe(WELL_RETURN_DISTANCE, 10); }
    public static int wayfinderEdgeTicks() { return safe(WELL_EDGE_INTERVAL, 1200); }
    public static boolean cairnsOn() { return safeB(CAIRNS_ON, true); }
    public static int cairnRadius() { return safe(CAIRN_RADIUS, 11); }
    public static int cairnMax() { return safe(CAIRN_MAX, 7); }
    public static int wellPlots() { return safe(WELL_PLOTS, 24); }
    public static int stackTries() { return safe(STACK_TRIES, 3); }
    public static int cairnHeight() { return safe(CAIRN_HEIGHT, 4); }
    public static int totemHeight() { return safe(TOTEM_HEIGHT, 6); }
    public static int cairnIntervalTicks() { return safe(CAIRN_INTERVAL, 2400); }
    public static int cairnBlocksPerDay() { return safe(CAIRN_PER_DAY, 4); }
    public static boolean cropsOn() { return safeB(CROPS_ON, true); }
    public static int cropRadius() { return safe(CROP_RADIUS, 8); }
    public static int cropMax() { return safe(CROP_MAX, 5); }
    public static int cropIntervalTicks() { return safe(CROP_INTERVAL, 3000); }
    public static int cropHeight() { return safe(CROP_HEIGHT, 3); }
    public static boolean ritesOn() { return safeB(RITES_ON, true); }
    public static int riteIntervalTicks() { return safe(RITE_INTERVAL, 12000); }
    public static int riteTicks() { return safe(RITE_TICKS, 160); }
    public static int riteMinTotem() { return safe(RITE_MIN_TOTEM, 3); }
    public static boolean huntBeasts() { return safeB(HUNT_BEASTS, true); }
    public static int moteEatIntervalTicks() { return safe(MOTE_EAT_INTERVAL, 2400); }
    public static double moteEatChance() { return safeD(MOTE_EAT_CHANCE, 0.35); }

    /** What a rite may bring: id to weight. */
    public static java.util.Map<String, Integer> riteOutputs() {
        java.util.Map<String, Integer> m = new java.util.LinkedHashMap<>();
        List<? extends String> raw;
        try {
            raw = RITE_OUTPUTS.get();
        } catch (IllegalStateException e) {
            raw = DEFAULT_RITE_OUTPUTS;
        }
        for (String s : raw) {
            int i = s.indexOf('=');
            if (i <= 0) continue;
            try {
                int w = Integer.parseInt(s.substring(i + 1).trim());
                if (w > 0) m.put(s.substring(0, i).trim(), w);
            } catch (NumberFormatException ignored) {
            }
        }
        return m;
    }

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int drifterInterval() { return safe(DRIFTER_INTERVAL, 40); }
    public static int drifterCap() { return safe(DRIFTER_CAP, 6); }
    public static int drifterKelpCap() { return safe(DRIFTER_KELP_CAP, 12); }
    public static int drifterRibbonCap() { return safe(DRIFTER_RIBBON_CAP, 9); }
    public static int drifterRange() { return safe(DRIFTER_RANGE, 48); }
    public static double drifterLargeShare() { return safeD(DRIFTER_LARGE, 0.4); }
    public static double drifterSpeed() { return safeD(DRIFTER_SPEED, 0.2); }
    public static double drifterLithShadowRange() { return safeD(DRIFTER_SHADOW, 48.0); }
    public static double drifterRiddenSpeed() { return safeD(DRIFTER_RIDDEN, 0.85); }
    public static int drifterLandingGlide() { return safe(DRIFTER_GLIDE, 60); }
    public static double drifterSprintFactor() { return safeD(DRIFTER_SPRINT, 1.6); }
    public static double drifterBreachHeight() { return safeD(DRIFTER_LEAP, 125.0); }
    /** Upward speed of a full-charge leap, blocks a tick: what peaks at breachHeight. */
    public static double drifterLeapPower() { return io.github.rowena151.endoverhaul.entity.DrifterLeap.launchFor(drifterBreachHeight(), drifterLeapGravity()); }
    public static double drifterLeapGravity() { return safeD(DRIFTER_LEAP_GRAVITY, 0.04); }
    public static double drifterLeapForward() { return safeD(DRIFTER_LEAP_FORWARD, 1.25); }
    public static double kelpPodLureRange() { return safeD(KELP_LURE_RANGE, 10.0); }
    public static double kelpPodChance() { return safeD(KELP_POD_CHANCE, 0.06); }
    public static double kelpMatChance() { return safeD(KELP_MAT_CHANCE, 0.5); }
    public static double kelpMatFallDamage() { return safeD(KELP_MAT_FALL, 0.2); }
    public static boolean cavesEnabled() { return safeB(CAVES_ENABLED, true); }
    public static double cavesMinIslandHeight() { return safeD(CAVES_MIN_HEIGHT, 24.0); }
    public static int cavesEdgeMargin() { return safe(CAVES_EDGE, 24); }
    public static int cavesRoof() { return safe(CAVES_ROOF, 10); }
    public static int cavesFloor() { return safe(CAVES_FLOOR, 4); }
    public static int cavesMinY() { return safe(CAVES_MIN_Y, 6); }
    public static int cavesMaxY() { return safe(CAVES_MAX_Y, 50); }
    public static double cavesFissureScale() { return safeD(CAVES_FISSURE_SCALE, 44.0); }
    public static double cavesFissureWidth() { return safeD(CAVES_FISSURE_WIDTH, 0.055); }
    public static double cavesFissureStretch() { return safeD(CAVES_FISSURE_STRETCH, 3.0); }
    public static double cavesFissureShare() { return safeD(CAVES_FISSURE_SHARE, 0.5); }
    public static double cavesChamberScale() { return safeD(CAVES_CHAMBER_SCALE, 22.0); }
    public static double cavesChamberThreshold() { return safeD(CAVES_CHAMBER_THRESHOLD, 0.62); }
    public static double cavesRoughness() { return safeD(CAVES_ROUGHNESS, 0.45); }
    public static double cavesEdgeSoftness() { return safeD(CAVES_EDGE_SOFTNESS, 0.12); }
    public static int cavesRoofReach() { return safe(CAVES_ROOF_REACH, 12); }
    public static int cavesDecorTries() { return safe(CAVES_DECOR_TRIES, 24); }
    public static int cavesDeepY() { return safe(CAVES_DEEP_Y, 26); }
    public static double cavesPoolChance() { return safeD(CAVES_POOL_CHANCE, 0.25); }
    public static double cavesCarvingChance() { return safeD(CAVES_CARVING_CHANCE, 0.06); }
    public static double cavesSacChance() { return safeD(CAVES_SAC_CHANCE, 0.08); }
    public static double cavesMouthChance() { return safeD(CAVES_MOUTH_CHANCE, 0.15); }
    public static int cavesMouthWidthMin() { return safe(CAVES_MOUTH_MIN, 2); }
    public static int cavesMouthWidthMax() { return safe(CAVES_MOUTH_MAX, 3); }
    public static double cavesMouthRubble() { return safeD(CAVES_MOUTH_RUBBLE, 0.4); }
    public static double cavesMouthLip() { return safeD(CAVES_MOUTH_LIP, 0.35); }
    public static int cavesMouthClear() { return safe(CAVES_MOUTH_CLEAR, 16); }
    public static double cavesCacheShare() { return safeD(CAVES_CACHE_SHARE, 0.35); }
    public static int cavesCacheSacsMin() { return safe(CAVES_CACHE_SACS_MIN, 2); }
    public static int cavesCacheSacsMax() { return safe(CAVES_CACHE_SACS_MAX, 3); }
    public static int cavesCacheSacReach() { return safe(CAVES_CACHE_SAC_REACH, 6); }
    public static int crawlerLightLimit() { return safe(CRAWLER_LIGHT, 10); }
    public static double crawlerHealth() { return safeD(CRAWLER_HEALTH, 16.0); }
    public static double crawlerDamage() { return safeD(CRAWLER_DAMAGE, 3.0); }
    public static double crawlerSpeed() { return safeD(CRAWLER_SPEED, 0.3); }
    public static int crawlerBurstTicks() { return safe(CRAWLER_BURST, 16); }
    public static int crawlerFreezeTicks() { return safe(CRAWLER_FREEZE, 10); }
    public static double crawlerDropReach() { return safeD(CRAWLER_DROP_REACH, 3.0); }
    public static double crawlerLedgeSpeed() { return safeD(CRAWLER_LEDGE, 5.0); }
    public static int crawlerSafeFall() { return safe(CRAWLER_SAFE_FALL, 8); }
    public static int crawlerFleeRange() { return safe(CRAWLER_FLEE_RANGE, 8); }
    public static int crawlerSpawnInterval() { return safe(CRAWLER_INTERVAL, 200); }
    public static int crawlerSpawnRange() { return safe(CRAWLER_RANGE, 40); }
    public static int crawlerSpawnTries() { return safe(CRAWLER_TRIES, 8); }
    public static int crawlerSpawnCap() { return safe(CRAWLER_CAP, 4); }
    public static int crawlerSpawnDepth() { return safe(CRAWLER_DEPTH, 6); }
    public static double crawlerHatchChance() { return safeD(CRAWLER_HATCH_CHANCE, 0.2); }
    public static int crawlerHatchRange() { return safe(CRAWLER_HATCH_RANGE, 16); }
    public static int crawlerHatchCap() { return safe(CRAWLER_HATCH_CAP, 3); }
    public static double crawlerHatchlingHealth() { return safeD(CRAWLER_HATCHLING_HEALTH, 8.0); }
    public static double crawlerHatchlingScale() { return safeD(CRAWLER_HATCHLING_SCALE, 0.45); }
    public static int crawlerGrowTicks() { return safe(CRAWLER_GROW, 12000); }
    public static int crawlerAlarmRange() { return safe(CRAWLER_ALARM_RANGE, 8); }
    public static int crawlerSacStringMin() { return safe(CRAWLER_SAC_STRING_MIN, 1); }
    public static int crawlerSacStringMax() { return safe(CRAWLER_SAC_STRING_MAX, 3); }
    public static int crawlerSacShearMin() { return safe(CRAWLER_SAC_SHEAR_MIN, 2); }
    public static int crawlerSacShearMax() { return Math.max(crawlerSacShearMin(), safe(CRAWLER_SAC_SHEAR_MAX, 4)); }
    public static int crawlerSacBurnTicks() { return safe(CRAWLER_SAC_BURN, 60); }
    public static int pondInterval() { return safe(POND_INTERVAL, 200); }
    public static int pondRange() { return safe(POND_RANGE, 48); }
    public static int pondTries() { return safe(POND_TRIES, 8); }
    public static int pondRimReach() { return safe(POND_RIM_REACH, 3); }
    public static double pondFrogChance() { return safeD(POND_FROG_CHANCE, 0.5); }
    public static int pondFrogCap() { return safe(POND_FROG_CAP, 4); }
    public static int pondFrogGroupMin() { return safe(POND_FROG_GROUP_MIN, 2); }
    public static int pondFrogGroupMax() { return Math.max(pondFrogGroupMin(), safe(POND_FROG_GROUP_MAX, 3)); }
    public static double pondCubeChance() { return safeD(POND_CUBE_CHANCE, 0.25); }
    public static int pondCubeCap() { return safe(POND_CUBE_CAP, 5); }
    public static int pondMergeCap() { return safe(POND_MERGE_CAP, 6); }
    public static int pondMergeCooldown() { return safe(POND_MERGE_COOLDOWN, 60); }
    public static int pondSplitCooldown() { return safe(POND_SPLIT_COOLDOWN, 200); }
    public static double pondBottleChance() { return safeD(POND_BOTTLE_CHANCE, 0.1); }
    public static double pondFieldBounce() { return safeD(POND_FIELD_BOUNCE, 1.3); }
    public static int pondBreedRange() { return safe(POND_BREED_RANGE, 8); }
    public static List<? extends String> pondFrogBiomes() { return safeList(POND_FROG_BIOMES, DEFAULT_FROG_BIOMES); }
    public static List<? extends String> pondCubeBiomes() { return safeList(POND_CUBE_BIOMES, DEFAULT_CUBE_BIOMES); }

    private static List<? extends String> safeList(ModConfigSpec.ConfigValue<List<? extends String>> v, List<String> fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
    public static double lithFindChance() { return safeD(LITH_FIND, 0.08); }
    public static int lithRegion() { return safe(LITH_REGION, 512); }
    public static int lithPerRegion() { return safe(LITH_PER_REGION, 4); }
    public static double lithRichShare() { return safeD(LITH_RICH_SHARE, 0.25); }
    public static int lithRichPerRegion() { return safe(LITH_RICH_CAP, 12); }
    public static int lithRichMinGap() { return safe(LITH_RICH_GAP, 12); }
    public static int lithMinGap() { return safe(LITH_MIN_GAP, 24); }
    public static int lithMaxGap() { return Math.max(lithMinGap(), safe(LITH_MAX_GAP, 160)); }
    public static int lithMaxClimb() { return safe(LITH_CLIMB, 24); }
    public static int lithHomeRange() { return safe(LITH_HOME, 256); }
    public static double lithSpeed() { return safeD(LITH_SPEED, 0.1); }
    public static int lithPause() { return safe(LITH_PAUSE, 400); }
    public static double lithHealth() { return safeD(LITH_HEALTH, 100.0); }
    public static double lithOtherDamage() { return safeD(LITH_OTHER_DAMAGE, 0.2); }
    public static double lithRegrowDays() { return safeD(LITH_REGROW, 5.0); }
    public static int lithViewRange() { return safe(LITH_VIEW, 112); }
    public static double lithSwayDegrees() { return safeD(LITH_SWAY, 6.0); }
    public static int lithSwayPeriod() { return safe(LITH_SWAY_PERIOD, 300); }
    public static double lithTurnRate() { return safeD(LITH_TURN, 1.5); }
    public static int lithEggLaneLength() { return safe(LITH_EGG_LANE, 32); }
    public static double miteGateChance() { return safeD(MITE_GATE, 0.04); }
    public static double mitePearlChance() { return safeD(MITE_PEARL, 0.2); }
    public static double miteCrackChance() { return safeD(MITE_CRACK, 0.06); }
    public static double mitePotionChance() { return safeD(MITE_POTION, 0.1); }
    public static int miteLureRange() { return safe(MITE_LURE, 16); }
    public static int grazerExhaleTicks() { return safe(GRAZER_EXHALE, 1200); }
    public static int grazerLayerTicks() { return safe(GRAZER_LAYER_TICKS, 6000); }
    public static int grazerNestTicks() { return safe(GRAZER_NEST_TICKS, 3600); }
    public static int grazerOrbRegrowTicks() { return safe(GRAZER_ORB_REGROW, 6000); }
    public static int grazerFleeTicks() { return safe(GRAZER_FLEE_TICKS, 200); }
    public static double grazerFleeSpeed() { return safeD(GRAZER_FLEE_SPEED, 0.45); }
    public static int grazerSeekRange() { return safe(GRAZER_SEEK, 32); }
    public static int grazerInterval() { return safe(GRAZER_INTERVAL, 200); }
    public static int grazerBaseCap() { return safe(GRAZER_BASE_CAP, 2); }
    public static double grazerCapPerDay() { return safeD(GRAZER_PER_DAY, 0.5); }
    public static int grazerMaxCap() { return safe(GRAZER_MAX_CAP, 8); }
    public static int grazerRange() { return safe(GRAZER_RANGE, 48); }
    public static int grazerHerd() { return safe(GRAZER_HERD, 3); }
    public static int grazerBreedCap() { return safe(GRAZER_BREED_CAP, 16); }
    public static int grazerCruiseMin() { return safe(GB_CRUISE_MIN, 10); }
    public static int grazerCruiseMax() { return safe(GB_CRUISE_MAX, 18); }
    public static int grazerSwoopMinTicks() { return safe(GB_SWOOP_MIN, 400); }
    public static int grazerSwoopMaxTicks() { return safe(GB_SWOOP_MAX, 1200); }
    public static int grazerFlowerRange() { return safe(GB_FLOWER_RANGE, 24); }
    public static int grazerGrazeTicks() { return safe(GB_GRAZE_TICKS, 100); }
    public static double grazerSwoopSpeed() { return safeD(GB_SWOOP_SPEED, 0.55); }
    public static double grazerOrbHitbox() { return safeD(GB_ORB_HITBOX, 0.6); }
    public static double grazerBob() { return safeD(GB_BOB, 0.012); }
    public static double grazerGroveLavender() { return safeD(GB_GROVE_LAV, 0.15); }
    public static double grazerGroveRoseGold() { return safeD(GB_GROVE_ROSE, 0.05); }
    public static double grazerRoostRoseGold() { return safeD(GB_ROOST_ROSE, 0.25); }
    public static int grazerRoostRange() { return safe(GB_ROOST_RANGE, 160); }
    public static double grazerMarginLavender() { return safeD(GB_MARGIN_LAV, 0.85); }
    public static double grazerMarginRoseGold() { return safeD(GB_MARGIN_ROSE, 0.05); }
    public static int wyrmRestCheckTicks() { return safe(WB_REST_CHECK, 400); }
    public static double wyrmRestChance() { return safeD(WB_REST_CHANCE, 0.25); }
    public static int wyrmRestMinTicks() { return safe(WB_REST_MIN, 1200); }
    public static int wyrmRestMaxTicks() { return safe(WB_REST_MAX, 3600); }
    public static int wyrmNookRange() { return safe(WB_NOOK_RANGE, 12); }
    public static int wyrmAngerTicks() { return safe(WB_ANGER_TICKS, 20); }
    public static int wyrmAggroTicks() { return safe(WB_AGGRO_TICKS, 600); }
    public static double wyrmAttackDamage() { return safeD(WB_ATTACK_DAMAGE, 4.0); }
    public static int wyrmAttackCooldown() { return safe(WB_ATTACK_COOLDOWN, 24); }
    public static double wyrmSwoopChance() { return safeD(WB_SWOOP_CHANCE, 0.25); }
    public static int miteLocalCap() { return safe(MITE_LOCAL_CAP, 4); }
    public static double coralSpreadChance() { return safeD(CORAL_SPREAD, 0.04); }
    public static double coralRegrowChance() { return safeD(CORAL_REGROW, 0.01); }
    public static double coralBreathFactor() { return safeD(CORAL_BREATH_FACTOR, 4.0); }
    public static int coralBreathGrowth() { return safe(CORAL_BREATH_GROWTH, 1); }
    public static int coralMembraneGrowth() { return safe(CORAL_MEMBRANE_GROWTH, 3); }
    public static int coralBleachTicks() { return safe(CORAL_BLEACH, 48000); }
    public static int coralBleachSpreadTicks() { return safe(CORAL_BLEACH_SPREAD, 24000); }
    public static double coralChanceCenter() { return safeD(CORAL_CHANCE_CENTER, 0.5); }
    public static double coralChanceEdge() { return safeD(CORAL_CHANCE_EDGE, 0.04); }
    public static int coralPatchSize() { return safe(CORAL_PATCH, 6); }
    public static double coralDustCharge() { return Math.max(tripleCharge(), safeD(CORAL_CHARGE, 4.0)); }
    public static int coralCrowd() { return safe(CORAL_CROWD, 8); }
    public static int coralFanLight() { return safe(CORAL_FAN_LIGHT, 4); }
    public static double coralFanGenChance() { return safeD(CORAL_FAN_GEN, 0.3); }
    public static int coralWallFanTries() { return safe(CORAL_WALL_FAN_TRIES, 12); }
    public static double coralFanSpreadChance() { return safeD(CORAL_FAN_SPREAD, 0.25); }
    public static int brewerBrewTicks() { return safe(BREWER_TICKS, 400); }
    public static int brewerClumps() { return safe(BREWER_CLUMPS, 3); }
    public static double brewerBottleFactor() { return safeD(BREWER_BOTTLE, 1.5); }
    public static double brewerDomainSpeed() { return safeD(BREWER_DOMAIN_SPEED, 2.0); }
    public static double brewerFeralFlee() { return safeD(BREWER_FERAL_FLEE, 8.0); }
    public static int brewerWildBrewInterval() { return safe(BREWER_WILD_EVERY, 900); }
    public static int brewerWildBrewRest() { return safe(BREWER_WILD_REST, 24000); }
    public static double brewerWildBrewChance() { return safeD(BREWER_WILD, 0.75); }
    public static int brewerBrewingDrop() { return safe(BREWER_BREWING_DROP, 1); }
    public static int brewerEmptyDrop() { return safe(BREWER_EMPTY_DROP, 1); }
    public static int brewerBudCooldown() { return safe(BREWER_BUD_COOLDOWN, 24000); }
    public static int brewerGrowTicks() { return safe(BREWER_GROW, 24000); }
    public static int ingestorGel() { return safe(INGESTOR_GEL, 8); }
    public static int ingestorGrowTicks() { return safe(INGESTOR_GROW, 24000); }
    public static int ingestorStock() { return safe(INGESTOR_STOCK, 8); }
    public static int ingestorPourRange() { return safe(INGESTOR_POUR_RANGE, 8); }
    public static int ingestorPourInterval() { return safe(INGESTOR_POUR_INTERVAL, 200); }
    public static int ingestorWildCap() { return safe(INGESTOR_WILD_CAP, 2); }
    public static int ingestorWildDays() { return safe(INGESTOR_WILD_DAYS, 3); }
    public static int ingestorInterval() { return safe(INGESTOR_INTERVAL, 1200); }
    public static int stabilisedTrunk() { return safe(STAB_TRUNK, 4); }
    public static double stabilisedGrowChance() { return safeD(STAB_GROW, 0.5); }
    public static double stabilisedChanceCenter() { return safeD(STAB_CHANCE_CENTER, 0.15); }
    public static double stabilisedChanceEdge() { return safeD(STAB_CHANCE_EDGE, 0.02); }
    public static double treeChanceCenter() { return safeD(TREE_CHANCE_CENTER, 0.12); }
    public static double treeChanceEdge() { return safeD(TREE_CHANCE_EDGE, 0.05); }
    public static int treeHeightMin() { return safe(TREE_HEIGHT_MIN, 17); }
    public static int treeHeightMax() { return Math.max(treeHeightMin(), safe(TREE_HEIGHT_MAX, 21)); }
    public static int treeCoreHeight() { return safe(TREE_CORE, 5); }
    public static double treeBuddingChance() { return safeD(TREE_BUDDING, 0.15); }
    public static int treeLitter() { return safe(TREE_LITTER, 14); }
    public static double litterDropChance() { return safeD(LITTER_DROP, 0.2); }
    public static double litterDropChanceDomain() { return safeD(LITTER_DROP_DOMAIN, 0.4); }
    public static double litterGenChanceGrove() { return safeD(LITTER_GEN_GROVE, 0.35); }
    public static double litterGenChanceElsewhere() { return safeD(LITTER_GEN_ELSEWHERE, 0.1); }
    public static int litterBurnTicks() { return safe(LITTER_BURN, 100); }
    public static int poppedChorusBurnTicks() { return safe(POPPED_CHORUS_BURN, 100); }
    public static int gelBlockLight() { return safe(GEL_BLOCK_LIGHT, 10); }
    public static int jellyFloatingTicks() { return safe(DISH_JELLY_FLOAT, 200); }
    public static int stewComfortTicks() { return safe(DISH_STEW_COMFORT, 3600); }
    public static int searedNourishmentTicks() { return safe(DISH_SEARED_NOURISH, 3600); }
    public static int feastNourishmentTicks() { return safe(DISH_FEAST_NOURISH, 6000); }
    public static int duskcapNightVisionSeconds() { return safe(DISH_DUSKCAP_NIGHT_VISION, 30); }
    public static double gelBlockBounce() { return safeD(GEL_BLOCK_BOUNCE, 0.6); }
    public static double endFurnaceChorusBurn() { return safeD(FURNACE_CHORUS_BURN, 2.0); }
    public static double endFurnaceFastCook() { return safeD(FURNACE_FAST_COOK, 0.5); }
    public static int harvestResetAge() { return safe(HARVEST_RESET, 4); }
    public static int harvestFruitMin() { return safe(HARVEST_MIN, 1); }
    public static int harvestFruitMax() { return safe(HARVEST_MAX, 2); }
    public static int unstableEffectTicks() { return safe(UNSTABLE_EFFECT_TICKS, 400); }
    public static int unstableSpread() { return safe(UNSTABLE_SPREAD, 4); }
    public static int sproutChorusSpread() { return safe(SPROUT_SPREAD, 5); }
    public static int treeVineLength() { return safe(TREE_VINE_LENGTH, 5); }
    public static int driftvineMaxLength() { return safe(DRIFTVINE_MAX, 12); }
    public static int driftvineLight() { return safe(DRIFTVINE_LIGHT, 7); }
    public static int driftberrySlowFallTicks() { return safe(DRIFTBERRY_SLOWFALL, 120); }
    public static double unstableGrowChance() { return safeD(UNSTABLE_GROW, 0.6); }
    public static double unstableSurgeChance() { return safeD(UNSTABLE_SURGE, 0.2); }
    public static double unstableBlinkChance() { return safeD(UNSTABLE_BLINK, 0.08); }
    public static double unstableFruitReach() { return safeD(UNSTABLE_REACH, 24.0); }
    public static double unstableFruitReachMin() { return safeD(UNSTABLE_REACH_MIN, 0.5); }
    public static double unstableBlinkReach() { return safeD(UNSTABLE_BLINK_REACH, 5.0); }
    public static double unstableEdgeStart() { return safeD(UNSTABLE_EDGE_START, 0.8); }
    public static double unstableEdgeShare() { return safeD(UNSTABLE_EDGE_SHARE, 0.5); }
    public static double unstableDeadShare() { return safeD(UNSTABLE_DEAD_SHARE, 0.6); }
    public static double unstableEdgeBeyond() { return safeD(UNSTABLE_BEYOND, 0.1); }
    public static double unstablePlants() { return safeD(UNSTABLE_PLANTS, 3.0); }
    public static double stableTreeShare() { return safeD(STABLE_SHARE, 0.08); }
    public static double sproutBonemealChance() { return safeD(SPROUT_BONEMEAL, 0.45); }
    public static double driftvineGrowChance() { return safeD(DRIFTVINE_GROW, 0.1); }
    public static double driftvineRipenChance() { return safeD(DRIFTVINE_RIPEN, 0.05); }
    public static double driftvineGenBerries() { return safeD(DRIFTVINE_GEN_BERRIES, 0.3); }
    public static double groveLushnessEdge() { return safeD(GROVE_LUSH_EDGE, 0.35); }
    public static double groveMossPatches() { return safeD(GROVE_MOSS_PATCHES, 0.6); }
    public static int groveMossPatchSize() { return safe(GROVE_MOSS_SIZE, 10); }
    public static double groveSprouts() { return safeD(GROVE_SPROUTS, 4.0); }
    public static int breathMossLight() { return safe(BREATH_MOSS_LIGHT, 3); }
    public static boolean voidSlate() { return safeB(VOID_SLATE, true); }
    public static int slateDepth() { return safe(SLATE_DEPTH, 10); }
    public static int slateJitter() { return safe(SLATE_JITTER, 3); }
    public static double hoardCrystalChance() { return safeD(HOARD_CHANCE, 0.2); }
    public static int hoardCrystalCell() { return safe(HOARD_CELL, 16); }
    public static double hoardCrystalVeinRadius() { return safeD(HOARD_RADIUS, 1.5); }
    public static double hoardCrystalVeinFill() { return safeD(HOARD_FILL, 0.6); }
    public static int hoardCrystalLight() { return safe(HOARD_LIGHT, 3); }
    public static int hoardCrystalXpMin() { return safe(HOARD_XP_MIN, 20); }
    public static int hoardCrystalXpMax() { return safe(HOARD_XP_MAX, 40); }
    public static int hoardCrystalFortuneXp() { return safe(HOARD_FORTUNE_XP, 8); }
    public static int hoardCrystalSteepXp() { return safe(HOARD_STEEP_XP, 160); }
    public static double groveSoilRamp() { return safeD(SOIL_RAMP, 48.0); }
    public static double groveSoilCover() { return safeD(SOIL_COVER, 0.15); }
    public static int groveSoilPatchScale() { return safe(SOIL_PATCH_SCALE, 14); }
    public static int loamDepth() { return safe(LOAM_DEPTH, 2); }
    public static double fireballScorchRadius() { return safeD(FIREBALL_SCORCH, 2.5); }
    public static int mossBonemealRadius() { return safe(MOSS_MEAL_RADIUS, 3); }
    public static int mossBonemealTries() { return safe(MOSS_MEAL_TRIES, 10); }
    public static double mossSpreadChance() { return safeD(MOSS_SPREAD, 0.02); }
    public static int mossCoralRange() { return safe(MOSS_CORAL_RANGE, 4); }
    public static double mossCoralBoost() { return safeD(MOSS_CORAL_BOOST, 4.0); }
    public static double mossCarpetChance() { return safeD(MOSS_CARPET, 0.1); }
    public static double mossSproutChance() { return safeD(MOSS_SPROUT, 0.04); }
    public static int bloomTideBonus() { return safe(BLOOM_TIDE_BONUS, 2); }
    public static int bloomLight() { return safe(BLOOM_LIGHT, 6); }
    public static int bloomRecheckTicks() { return safe(BLOOM_RECHECK, 40); }
    public static int bloomSpentTicks() { return safe(BLOOM_SPENT, 24000); }
    public static double bloomGrazerReach() { return safeD(BLOOM_GRAZER_REACH, 1.5); }
    public static int bloomPlantRadius() { return safe(BLOOM_PLANT_RADIUS, 3); }
    public static double bloomPatchChanceCenter() { return safeD(BLOOM_PATCH_CENTER, 0.5); }
    public static double bloomPatchChanceEdge() { return safeD(BLOOM_PATCH_EDGE, 0.12); }
    public static int bloomPatchTries() { return safe(BLOOM_PATCH_TRIES, 8); }
    public static int bloomXpTicks() { return safe(BLOOM_XP_TICKS, 4800); }
    public static int bloomXpAmount() { return safe(BLOOM_XP_AMOUNT, 2); }
    public static int bloomXpStoreMax() { return safe(BLOOM_XP_STORE, 8); }
    public static int bloomXpCrowdRadius() { return safe(BLOOM_CROWD_RADIUS, 4); }
    public static int bloomXpCrowdHeight() { return safe(BLOOM_CROWD_HEIGHT, 512); }
    public static int bloomXpCrowdShare() { return safe(BLOOM_CROWD_SHARE, 8); }
    public static double bloomXpReleaseRadius() { return safeD(BLOOM_XP_RELEASE, 4.0); }
    public static int wyrmShedMin() { return safe(WYRM_SHED_MIN, 6000); }
    public static int wyrmShedMax() { return Math.max(wyrmShedMin(), safe(WYRM_SHED_MAX, 12000)); }
    public static double wyrmBurstRange() { return safeD(WYRM_BURST_RANGE, 2.5); }
    public static double wyrmBurstPush() { return safeD(WYRM_BURST_PUSH, 1.2); }
    public static int wyrmBurstCooldown() { return safe(WYRM_BURST_COOLDOWN, 100); }
    public static int wyrmSeekRange() { return safe(WYRM_SEEK, 32); }
    public static int wyrmHeightMin() { return safe(WYRM_HEIGHT_MIN, 10); }
    public static int wyrmHeightMax() { return Math.max(wyrmHeightMin(), safe(WYRM_HEIGHT_MAX, 24)); }
    public static int wyrmInterval() { return safe(WYRM_INTERVAL, 400); }
    public static int wyrmBaseCap() { return safe(WYRM_BASE_CAP, 1); }
    public static double wyrmCapPerDay() { return safeD(WYRM_PER_DAY, 0.25); }
    public static int wyrmMaxCap() { return safe(WYRM_MAX_CAP, 4); }
    public static int wyrmRange() { return safe(WYRM_RANGE, 64); }
    public static int wyrmEggDomainDays() { return safe(EGG_DOMAIN_DAYS, 5); }
    public static int wyrmEggCheckTicks() { return safe(EGG_CHECK, 600); }
    public static double wyrmEggChance() { return safeD(EGG_CHANCE, 0.25); }
    public static int wyrmEggTreeRange() { return safe(EGG_TREE_RANGE, 12); }
    public static int wyrmEggTreeDepth() { return safe(EGG_TREE_DEPTH, 32); }
    public static int wyrmEggPairRange() { return safe(EGG_PAIR_RANGE, 16); }
    public static int wyrmEggTreeCooldown() { return safe(EGG_TREE_COOLDOWN, 72000); }
    public static int wyrmEggAreaRadius() { return safe(EGG_AREA_RADIUS, 64); }
    public static int wyrmEggAreaCap() { return safe(EGG_AREA_CAP, 2); }
    public static int wyrmEggMinTrunk() { return safe(EGG_MIN_TRUNK, 3); }
    public static int wyrmEggNestReach() { return safe(EGG_NEST_REACH, 3); }
    public static int wyrmEggNoTreeTicks() { return safe(EGG_NO_TREE, 2400); }
    public static int wyrmEggHatchTicks() { return safe(EGG_HATCH, 24000); }
    public static int wyrmEggHatchMin() { return safe(EGG_HATCH_MIN, 1); }
    public static int wyrmEggHatchMax() { return Math.max(wyrmEggHatchMin(), safe(EGG_HATCH_MAX, 2)); }
    public static int wyrmHatchlingGrowTicks() { return safe(HATCHLING_GROW, 24000); }
    public static int wyrmHatchlingLeash() { return safe(HATCHLING_LEASH, 8); }
    public static double wyrmHatchlingScale() { return safeD(HATCHLING_SCALE, 0.4); }
    public static int shadowInterval() { return safe(SHADOW_INTERVAL, 600); }
    public static double shadowChance() { return safeD(SHADOW_CHANCE, 0.25); }
    public static int shadowCap() { return safe(SHADOW_CAP, 2); }
    public static int shadowRange() { return safe(SHADOW_RANGE, 48); }
    public static int shadowCatRadius() { return safe(SHADOW_CAT_RADIUS, 32); }
    public static double shadowMembraneChance() { return safeD(SHADOW_MEMBRANE, 0.5); }

    public static boolean hornEcho() { return safeB(HORN_ECHO, true); }
    public static double villageCatalystChance() { return safeD(VILLAGE_CATALYST, 1.0); }
    public static int catalystRadius() { return safe(CATALYST_RADIUS, 12); }
    public static double catalystChargePerXp() { return safeD(CATALYST_PER_XP, 1.0); }
    public static int catalystOfferingCharge() { return safe(CATALYST_OFFERING, 8); }
    public static int catalystMaxCharge() { return safe(CATALYST_MAX, 200); }
    public static int shriekCallRadius() { return safe(SHRIEK_CALL_RADIUS, 24); }
    public static int shriekCallCooldown() { return safe(SHRIEK_CALL_COOLDOWN, 400); }
    public static int shriekCallWatchTicks() { return safe(SHRIEK_CALL_WATCH, 100); }
    public static boolean weatherSounds() { return safeB(WEATHER_SOUNDS, true); }
    public static int deepWaterSoundReach() { return safe(DEEP_WATER_REACH, 24); }
    public static int deepWaterSoundSamples() { return safe(DEEP_WATER_SAMPLES, 96); }
    public static float quietSpoutVolume() { return (float) safeD(QUIET_SPOUT_VOLUME, 0.5); }
    public static float quietSpoutPitch() { return (float) safeD(QUIET_SPOUT_PITCH, 0.7); }
    public static double stormRumbleChance() { return safeD(STORM_RUMBLE_CHANCE, 0.008); }
    public static double emberCrackleChance() { return safeD(EMBER_CRACKLE_CHANCE, 0.03); }
    public static double swarmChimeChance() { return safeD(SWARM_CHIME_CHANCE, 0.02); }
    public static double eyrieAdditionsChance() { return safeD(EYRIE_ADDITIONS_CHANCE, 0.06); }
    public static double eyrieAdditionsDistance() { return safeD(EYRIE_ADDITIONS_DISTANCE, 6.0); }
    public static int hornEchoDelay() { return safe(HORN_ECHO_DELAY, 14); }
    public static int drifterCallInterval() { return safe(DRIFTER_CALL, 400); }
    public static boolean endMusic() { return safeB(END_MUSIC, true); }
    public static int crawlerHiveCapacity() { return safe(CRAWLER_CAPACITY, 3); }
    public static int crawlerHopRange() { return safe(CRAWLER_HOP, 8); }
    public static int crawlerFeedsToWeave() { return safe(CRAWLER_FEEDS_WEAVE, 4); }
    public static double crawlerSeedUnstableChance() { return safeD(CRAWLER_SEED_UNSTABLE, 0.5); }
    public static double chargedEatShare() { return safeD(CHARGED_EAT_SHARE, 0.5); }
    public static int chargedCooldownTicks() { return safe(CHARGED_COOLDOWN, 0); }
    public static int crawlerUntendedDays() { return safe(CRAWLER_UNTENDED_DAYS, 3); }
    public static int crawlerFillLevels() { return Math.min(5, safe(CRAWLER_FILL_LEVELS, 5)); }
    public static int crawlerScatterTicks() { return safe(CRAWLER_SCATTER, 24000); }
    public static int crawlerFirstRange() { return safe(CRAWLER_FIRST_RANGE, 8); }
    public static int crawlerFeedsToFill() { return safe(CRAWLER_FEEDS_FULL, 4); }
    public static int crawlerFeedTicks() { return safe(CRAWLER_FEED_TICKS, 120); }
    public static int crawlerFeedInterval() { return safe(CRAWLER_FEED_INTERVAL, 100); }
    public static int crawlerRestTicks() { return safe(CRAWLER_REST, 600); }
    public static int crawlerShearMin() { return safe(CRAWLER_SHEAR_MIN, 2); }
    public static int crawlerShearMax() { return Math.max(crawlerShearMin(), safe(CRAWLER_SHEAR_MAX, 4)); }
    public static int crawlerKillMin() { return safe(CRAWLER_KILL_MIN, 1); }
    public static int crawlerKillMax() { return Math.max(crawlerKillMin(), safe(CRAWLER_KILL_MAX, 2)); }
    public static double crawlerLitterChance() { return safeD(CRAWLER_LITTER, 0.15); }
    public static int crawlerBoostTicks() { return safe(CRAWLER_BOOST_TICKS, 1200); }
    public static int crawlerBoostFactor() { return safe(CRAWLER_BOOST_FACTOR, 2); }
    public static int crawlerNestPlayerRange() { return safe(CRAWLER_NEST_PLAYER, 32); }
    public static int crawlerNestRegrowTicks() { return safe(CRAWLER_NEST_REGROW, 24000); }
    public static int crawlerNestMin() { return safe(CRAWLER_NEST_MIN, 2); }
    public static int crawlerNestMax() { return Math.max(crawlerNestMin(), safe(CRAWLER_NEST_MAX, 3)); }
    public static int crawlerNestHangMin() { return safe(CRAWLER_NEST_HANG_MIN, 2); }
    public static int crawlerNestHangMax() { return Math.max(crawlerNestHangMin(), safe(CRAWLER_NEST_HANG_MAX, 5)); }
    public static int crawlerNestThicket() { return safe(CRAWLER_NEST_THICKET, 3); }
    public static int crawlerDrawRange() { return safe(CRAWLER_DRAW_RANGE, 16); }
    public static int crawlerNymphTicks() { return safe(CRAWLER_NYMPH_TICKS, 24000); }
    public static int crawlerScanSamples() { return safe(CRAWLER_SCAN_SAMPLES, 256); }
    public static int crawlerWeaveTicks() { return safe(CRAWLER_WEAVE_TICKS, 400); }
    public static int crawlerTendRange() { return safe(CRAWLER_TEND_RANGE, 8); }
    public static double crawlerTeleportGap() { return safeD(CRAWLER_TELEPORT_GAP, 3.0); }
    public static int crawlerStalkRestTicks() { return safe(CRAWLER_STALK_REST, 400); }
    public static double crawlerClimbSpeed() { return safeD(CRAWLER_CLIMB_SPEED, 1.6); }
    public static double crawlerStuckRise() { return safeD(CRAWLER_STUCK_RISE, 1.2); }
    public static int crawlerStuckLastResortTicks() { return Math.max(crawlerStuckTicks(), safe(CRAWLER_STUCK_LAST, 400)); }
    public static int crawlerStuckTicks() { return safe(CRAWLER_STUCK_TICKS, 60); }
    public static double crawlerTrunkNestChance() { return safeD(CRAWLER_TRUNK_NEST, 0.3); }
    public static int pondEndermiteXp() { return safe(POND_MITE_XP, 3); }
    public static double tearPoolChanceGrove() { return safeD(TEAR_POOL_GROVE, 0.04); }
    public static double tearPoolChanceWastes() { return safeD(TEAR_POOL_WASTES, 0.03); }
    public static int tearPoolDepth() { return safe(TEAR_POOL_DEPTH, 2); }
    public static double crawlerNestChanceGrove() { return safeD(CRAWLER_NEST_GROVE, 0.12); }
    public static double crawlerNestChanceWastes() { return safeD(CRAWLER_NEST_WASTES, 0.02); }

    private static final ModConfigSpec.IntValue LIFT_REACH, LIFT_PER_ROD, LIFT_MAX_REACH, LIFT_MAX_XP, LIFT_DRAIN, LIFT_COOLDOWN, ROD_COLUMN_MIN;
    private static final ModConfigSpec.DoubleValue LIFT_RISE, LIFT_SINK, LIFT_ACCEL, LIFT_EASE, LIFT_PARTICLES, ROD_COLUMN_FALL, ROD_COLUMN_RADIUS;
    private static final ModConfigSpec.BooleanValue LIFT_DOMAIN;

    public static int liftReach() { return safe(LIFT_REACH, 24); }
    public static int liftReachPerRod() { return safe(LIFT_PER_ROD, 8); }
    public static int liftMaxReach() { return safe(LIFT_MAX_REACH, 64); }
    public static double liftRiseSpeed() { return safeD(LIFT_RISE, 0.4); }
    public static double liftSinkSpeed() { return safeD(LIFT_SINK, 0.2); }
    public static double liftAcceleration() { return safeD(LIFT_ACCEL, 0.06); }
    public static double liftEaseBlocks() { return safeD(LIFT_EASE, 1.5); }
    public static boolean liftDomainPowered() { return safeB(LIFT_DOMAIN, true); }
    public static int liftMaxStoredXp() { return safe(LIFT_MAX_XP, 1000); }
    public static int liftDrainTicks() { return safe(LIFT_DRAIN, 40); }
    public static int liftHopCooldown() { return safe(LIFT_COOLDOWN, 15); }
    public static double liftParticleChance() { return safeD(LIFT_PARTICLES, 0.35); }
    public static int rodColumnMin() { return safe(ROD_COLUMN_MIN, 3); }
    public static double rodColumnMaxFall() { return safeD(ROD_COLUMN_FALL, 0.18); }
    public static double rodColumnRadius() { return safeD(ROD_COLUMN_RADIUS, 1.0); }

    private static final ModConfigSpec.IntValue ROD_WAYFINDER_SKIP, ROD_MOTE_RANGE, ROD_MOTE_CHECK, ROD_MOTE_CAP, ROD_PUFF_RANGE, ROD_PUFF_DEPTH, ROD_PUFF_CHECK;
    private static final ModConfigSpec.DoubleValue ROD_MOTE_ROAM, ROD_PUFF_RADIUS, ROD_PUFF_HEIGHT;
    private static final ModConfigSpec.BooleanValue ROD_WAYFINDER;

    public static boolean rodWayfinderStones() { return safeB(ROD_WAYFINDER, true); }
    public static int rodWayfinderIgnoreWithin() { return safe(ROD_WAYFINDER_SKIP, 96); }
    public static int rodMotePerchRange() { return safe(ROD_MOTE_RANGE, 6); }
    public static int rodMotePerchCheckTicks() { return safe(ROD_MOTE_CHECK, 100); }
    public static double rodMotePerchRoam() { return safeD(ROD_MOTE_ROAM, 1.5); }
    public static int rodMotesPerRod() { return safe(ROD_MOTE_CAP, 3); }
    public static int rodPuffwispLureRange() { return safe(ROD_PUFF_RANGE, 10); }
    public static int rodPuffwispLureDepth() { return safe(ROD_PUFF_DEPTH, 20); }
    public static int rodPuffwispRoostCheckTicks() { return safe(ROD_PUFF_CHECK, 100); }
    public static double rodPuffwispRoostRadius() { return safeD(ROD_PUFF_RADIUS, 3.0); }
    public static double rodPuffwispRoostHeight() { return safeD(ROD_PUFF_HEIGHT, 4.0); }

    private static final ModConfigSpec.BooleanValue SPIRE_YARD;
    private static final ModConfigSpec.IntValue NEST_RIBS, NEST_SPOILS, NEST_RADIUS, NEST_SHARDS, NEST_PILES, NEST_CRADLES, NEST_TERRACE, SPIRE_OFFSET, SPIRE_DEBRIS, SPIRE_CHORUS_MARGIN, GROVE_RADIUS, GROVE_NESTS,
            SIT_MIN, SIT_MAX, FLIGHT_MIN, FLIGHT_MAX, CALM_AFTER, TRESPASS;
    private static final ModConfigSpec.DoubleValue PILLAR_GAP, GROVE_FACTOR, GROVE_GRAZERS;
    private static final ModConfigSpec.BooleanValue SPIRE, AT_REST;

    public static int nestClearRadius() { return safe(NEST_RADIUS, 26); }
    private static final ModConfigSpec.IntValue BREATH_ZONE_MIN, BREATH_ZONE_AVG, BREATH_ZONE_MAX, BREATH_ZONE_EDGE, BREATH_ZONE_HAZE;
    private static final ModConfigSpec.BooleanValue BREATH_ZONE_SPAWNS;
    private static final ModConfigSpec.IntValue DOMAIN_ENDERMAN_LIGHT;
    private static final ModConfigSpec.DoubleValue BURN_CORE, BURN_REACH, BURN_RIM;
    private static final ModConfigSpec.IntValue BURN_FANS, BURN_STREAKS;
    public static io.github.rowena151.endoverhaul.dragon.BurnPattern.Params burnParams() {
        var d = io.github.rowena151.endoverhaul.dragon.BurnPattern.Params.DEFAULT;
        return new io.github.rowena151.endoverhaul.dragon.BurnPattern.Params(safeD(BURN_CORE, d.core()), safe(BURN_FANS, d.fans()), safeD(BURN_REACH, d.reach()),
                safe(BURN_STREAKS, d.streaks()), safeD(BURN_RIM, d.rim()));
    }
    public static int breathZoneMinRadius() { return safe(BREATH_ZONE_MIN, 48); }
    public static int breathZoneMaxRadius() { return Math.max(breathZoneMinRadius(), safe(BREATH_ZONE_MAX, 96)); }
    public static int breathZoneAverageRadius() { return Math.max(breathZoneMinRadius(), Math.min(breathZoneMaxRadius(), safe(BREATH_ZONE_AVG, 64))); }
    public static int breathZoneEdge() { return safe(BREATH_ZONE_EDGE, 12); }
    public static boolean breathZoneNoSpawns() { return safeB(BREATH_ZONE_SPAWNS, true); }
    public static int domainEndermanLight() { return safe(DOMAIN_ENDERMAN_LIGHT, 7); }
    public static int breathZoneHaze() { return safe(BREATH_ZONE_HAZE, 6); }
    public static double pillarGapDegrees() { return safeD(PILLAR_GAP, 80.0); }
    public static int nestPillarShards() { return safe(NEST_SHARDS, 4); }
    public static int nestScalePiles() { return safe(NEST_PILES, 7); }
    public static int nestRibs() { return safe(NEST_RIBS, 9); }
    public static int nestSpoils() { return safe(NEST_SPOILS, 11); }
    public static int nestCradleAlcoves() { return safe(NEST_CRADLES, 4); }
    public static int nestTerraceStep() { return safe(NEST_TERRACE, 3); }
    private static final ModConfigSpec.DoubleValue M_STRETCH, M_LOBES, M_GENTLE, M_FLANK, M_SKIRT_W, M_SKIRT_SKEW, M_CLIFF, M_CLIFF_W, M_PEAK_H, M_PEAK_D, M_PEAK_S, M_SHOULDER_DROP,
            M_SHOULDER_D, M_BUTTRESS_H, M_BUTTRESS_W, M_GULLY_D, M_TILT, M_SHELF, M_BREACH, M_WARP, M_WARP_S, M_CURVE, M_CURVE_D, M_UNDUL, M_UNDUL_S,
            M_KNOLL_DROP, M_KNOLL_D, M_LEDGE_WANDER, M_LEDGE_BREAK, M_BENCH, M_HORN, M_KNOB_REACH;
    private static final ModConfigSpec.IntValue M_SHOULDERS, M_BUTTRESSES, M_GULLIES, M_KNOLLS;
    /** The nest hill's massif (ticket "nest"): its numbers from config {@code eyrie.massif*}. */
    public static io.github.rowena151.endoverhaul.dragon.NestMassif.Params nestMassif() {
        var d = io.github.rowena151.endoverhaul.dragon.NestMassif.Params.DEFAULT;
        return new io.github.rowena151.endoverhaul.dragon.NestMassif.Params(safeD(M_STRETCH, d.stretch()), safeD(M_LOBES, d.lobes()),
                safeD(M_GENTLE, d.gentleSlope()), safeD(M_FLANK, d.flankSlope()), safeD(M_CLIFF, d.cliffSlope()), safeD(M_CLIFF_W, d.cliffWidth()),
                safeD(M_SKIRT_W, d.skirtWidth()), safeD(M_SKIRT_SKEW, d.skirtSkew()), safeD(M_PEAK_H, d.peakHeight()),
                safeD(M_PEAK_D, d.peakDistance()), safeD(M_PEAK_S, d.peakSlope()), safe(M_SHOULDERS, d.shoulders()), safeD(M_SHOULDER_DROP, d.shoulderDrop()),
                safeD(M_SHOULDER_D, d.shoulderDistance()), safe(M_BUTTRESSES, d.buttresses()), safeD(M_BUTTRESS_H, d.buttressHeight()),
                safeD(M_BUTTRESS_W, d.buttressWidth()), safe(M_GULLIES, d.gullies()), safeD(M_GULLY_D, d.gullyDepth()), safeD(M_TILT, d.tilt()), safeD(M_SHELF, d.shelfShare()),
                safeD(M_BREACH, d.breachHalfWidth()), nestTerraceStep(), nestMassifRelief());
    }

    /** What breaks the nest hill's planes, ridges and shelves (ticket "nest2"): config {@code eyrie.massif*}. */
    private static io.github.rowena151.endoverhaul.dragon.NestMassif.Relief nestMassifRelief() {
        var r = io.github.rowena151.endoverhaul.dragon.NestMassif.Relief.DEFAULT;
        return new io.github.rowena151.endoverhaul.dragon.NestMassif.Relief(safeD(M_WARP, r.warp()), safeD(M_WARP_S, r.warpScale()), safeD(M_CURVE, r.curve()),
                safeD(M_CURVE_D, r.curveDepth()), safeD(M_UNDUL, r.undulation()), safeD(M_UNDUL_S, r.undulationScale()), safe(M_KNOLLS, r.knolls()),
                safeD(M_KNOLL_DROP, r.knollDrop()), safeD(M_KNOLL_D, r.knollDistance()), safeD(M_LEDGE_WANDER, r.ledgeWander()), safeD(M_LEDGE_BREAK, r.ledgeBreak()),
                safeD(M_BENCH, r.bench()), safeD(M_HORN, r.horn()), safeD(M_KNOB_REACH, r.knobReach()));
    }
    public static boolean spire() { return safeB(SPIRE, true); }
    public static int spireOffset() { return safe(SPIRE_OFFSET, 18); }
    public static boolean spireYard() { return safeB(SPIRE_YARD, true); }
    public static int spireDebris() { return safe(SPIRE_DEBRIS, 14); }
    public static int spireChorusMargin() { return safe(SPIRE_CHORUS_MARGIN, 8); }
    public static int enhancedGroveRadius() { return safe(GROVE_RADIUS, 180); }
    public static double enhancedGroveFactor() { return safeD(GROVE_FACTOR, 2.0); }
    public static double enhancedGrazerFactor() { return safeD(GROVE_GRAZERS, 1.5); }
    public static int enhancedWyrmNests() { return safe(GROVE_NESTS, 1); }
    public static boolean dragonAtRest() { return safeB(AT_REST, true); }
    public static int dragonSitMin() { return safe(SIT_MIN, 3600); }
    public static int dragonSitMax() { return Math.max(dragonSitMin(), safe(SIT_MAX, 7200)); }
    public static int dragonFlightMin() { return safe(FLIGHT_MIN, 600); }
    public static int dragonFlightMax() { return Math.max(dragonFlightMin(), safe(FLIGHT_MAX, 1200)); }
    public static int dragonCalmAfter() { return safe(CALM_AFTER, 1200); }
    public static int dragonTrespassRadius() { return safe(TRESPASS, 7); }

    // ---- animation, wildBrewers (T13a) ----
    private static ModConfigSpec.IntValue ANIM_SLOT, STIR_MIN, STIR_MAX, WB_INTERVAL, WB_SPOTS, WB_GROUP, WB_CAP, WB_RANGE, WB_STAY;
    private static ModConfigSpec.DoubleValue ANIM_MAIN, STIR_CHANCE, PERCH_ROAR, WB_CHANCE, WB_DUSKCAP, WB_FEN, WB_GROVE_INGESTOR, WB_FEN_INGESTOR;
    private static ModConfigSpec.BooleanValue WB_ON;
    public static int animIdleSlotTicks() { return safe(ANIM_SLOT, 200); }
    public static double animIdleMainShare() { return safeD(ANIM_MAIN, 0.4); }
    private static ModConfigSpec.BooleanValue ANIM_LIFE;
    private static ModConfigSpec.DoubleValue ANIM_LIFE_STRENGTH, ANIM_GRIP, CRAWLER_LEDGE;
    private static ModConfigSpec.IntValue CLIP_EASE;
    public static int clipEaseTicks() { return safe(CLIP_EASE, 5); }
    public static boolean animLife() { return safeB(ANIM_LIFE, true); }
    public static double groundFollowRange() { return safeD(ANIM_GRIP, 40.0); }
    public static double animLifeStrength() { return safeD(ANIM_LIFE_STRENGTH, 1.0); }
    public static double dragonStirChance() { return safeD(STIR_CHANCE, 0.01); }
    public static int dragonStirMin() { return safe(STIR_MIN, 300); }
    public static int dragonStirMax() { return Math.max(dragonStirMin(), safe(STIR_MAX, 700)); }
    public static double dragonPerchRoarChance() { return safeD(PERCH_ROAR, 0.02); }
    public static boolean wildBrewers() { return safeB(WB_ON, true); }
    public static int wildBrewerInterval() { return safe(WB_INTERVAL, 400); }
    public static double wildBrewerChance() { return safeD(WB_CHANCE, 0.2); }
    public static int wildBrewerSpots() { return safe(WB_SPOTS, 6); }
    public static int wildBrewerGroup() { return safe(WB_GROUP, 3); }
    public static int wildBrewerCap() { return safe(WB_CAP, 4); }
    public static int wildBrewerRange() { return safe(WB_RANGE, 48); }
    public static int wildBrewerStay() { return safe(WB_STAY, 96); }
    public static double duskcapBrewerShare() { return safeD(WB_DUSKCAP, 0.6); }
    public static double fenBrewerShare() { return safeD(WB_FEN, 0.8); }
    public static double groveIngestorChance() { return safeD(WB_GROVE_INGESTOR, 0.1); }
    public static double fenIngestorChance() { return safeD(WB_FEN_INGESTOR, 0.4); }

    private static final ModConfigSpec.DoubleValue VAULTER_HEALTH, VAULTER_SPEED, VAULTER_TAME, VAULTER_STARE_RANGE, VAULTER_STARE_CONE, VAULTER_FACE_CONE,
            VAULTER_LEAP_MULT, VAULTER_LEAP_FORWARD, VAULTER_AIR_DRAG, VAULTER_GLIDE, VAULTER_CHAIN, VAULTER_WILD_LEAP, VAULTER_DRIFT_FORWARD;
    private static final ModConfigSpec.IntValue VAULTER_INTERVAL, VAULTER_RANGE, VAULTER_CAP, VAULTER_HERD_MIN, VAULTER_HERD_MAX, VAULTER_CHARGE, VAULTER_DISMOUNT_FALL, VAULTER_SPOOK, VAULTER_RETURN, VAULTER_TEARS_LOST;

    public static double vaulterHealth() { return safeD(VAULTER_HEALTH, 30.0); }
    public static double vaulterSpeed() { return safeD(VAULTER_SPEED, 0.2); }
    public static int vaulterSpawnInterval() { return safe(VAULTER_INTERVAL, 600); }
    public static int vaulterSpawnRange() { return safe(VAULTER_RANGE, 48); }
    public static int vaulterSpawnCap() { return safe(VAULTER_CAP, 6); }
    public static int vaulterHerdMin() { return safe(VAULTER_HERD_MIN, 2); }
    public static int vaulterHerdMax() { return Math.max(vaulterHerdMin(), safe(VAULTER_HERD_MAX, 4)); }
    public static double vaulterTameChance() { return safeD(VAULTER_TAME, 0.33); }
    public static double vaulterStareRange() { return safeD(VAULTER_STARE_RANGE, 16.0); }
    public static double vaulterStareCone() { return safeD(VAULTER_STARE_CONE, 25.0); }
    public static double vaulterFaceCone() { return safeD(VAULTER_FACE_CONE, 80.0); }
    public static int vaulterSpookTicks() { return safe(VAULTER_SPOOK, 100); }
    public static int vaulterChargeTicks() { return safe(VAULTER_CHARGE, 30); }
    public static double vaulterLeapMultiple() { return safeD(VAULTER_LEAP_MULT, 5.0); }
    public static double vaulterLeapForward() { return safeD(VAULTER_LEAP_FORWARD, 0.5); }
    public static double vaulterAirDrag() { return safeD(VAULTER_AIR_DRAG, 0.98); }
    public static double vaulterGlideFallSpeed() { return safeD(VAULTER_GLIDE, 0.16); }
    public static double vaulterChainCharge() { return safeD(VAULTER_CHAIN, 0.5); }
    public static double vaulterWildLeapChance() { return safeD(VAULTER_WILD_LEAP, 0.004); }
    public static int vaulterDismountSlowFall() { return safe(VAULTER_DISMOUNT_FALL, 80); }
    public static double vaulterDriftLeapForward() { return safeD(VAULTER_DRIFT_FORWARD, 1.4); }
    public static int vaulterReturnTicks() { return safe(VAULTER_RETURN, 1200); }
    public static int vaulterTearsLostTicks() { return safe(VAULTER_TEARS_LOST, 60); }

    private static final ModConfigSpec.BooleanValue WX_ON;
    private static final ModConfigSpec.IntValue WX_CHECK, WX_STORM_MIN, WX_STORM_MAX, WX_STORM_COOL, WX_EMBER_MIN, WX_EMBER_MAX, WX_EMBER_COOL, WX_HUSH_MIN, WX_HUSH_MAX,
            WX_HUSH_COOL, WX_SWARM_MIN, WX_SWARM_MAX, WX_SWARM_COOL, WX_FADE, WX_STRIKE_MIN, WX_STRIKE_MAX, WX_GROUND_MIN, WX_GROUND_MAX, WX_SCORCH, WX_GRAZER_MIN,
            WX_GRAZER_MAX, WX_SAMPLES, WX_SAMPLE_RANGE, WX_EMBER_CRAWLER, WX_HUSH_HITS, WX_SWARM_MOTES, WX_SWARM_RANGE, WX_SWARM_PARTICLES, WX_EMBER_PARTICLES,
            WX_MOTE_LIGHT;
    private static final ModConfigSpec.DoubleValue WX_MATURE, WX_CLEAR_YOUNG, WX_CLEAR_OLD, WX_STORM_YOUNG, WX_STORM_OLD, WX_EMBER_YOUNG, WX_EMBER_OLD, WX_HUSH_YOUNG,
            WX_HUSH_OLD, WX_SWARM_YOUNG, WX_SWARM_OLD, WX_ENHANCED_EMBER, WX_GROUND_SHARE, WX_SPIRAL, WX_EMBER_SPROUT, WX_EMBER_LIGHT, WX_HUSH_FOG, WX_SWARM_FOLLOW,
            WX_SWARM_LIGHT;

    public static boolean weatherEnabled() { return safeB(WX_ON, true); }
    public static int weatherCheckTicks() { return safe(WX_CHECK, 1200); }
    public static double weatherMatureDays() { return safeD(WX_MATURE, 10.0); }
    /** Weights indexed by WeatherKind ordinal: CLEAR, DRAGON_STORM, EMBER_FALL, HUSH, MOTE_SWARM. */
    public static io.github.rowena151.endoverhaul.weather.WeatherMath.Weights weatherWeights() {
        return new io.github.rowena151.endoverhaul.weather.WeatherMath.Weights(
                new double[] {safeD(WX_CLEAR_YOUNG, 6.0), safeD(WX_STORM_YOUNG, 0.6), safeD(WX_EMBER_YOUNG, 1.5), safeD(WX_HUSH_YOUNG, 1.0), safeD(WX_SWARM_YOUNG, 0.3)},
                new double[] {safeD(WX_CLEAR_OLD, 4.0), safeD(WX_STORM_OLD, 1.5), safeD(WX_EMBER_OLD, 1.5), safeD(WX_HUSH_OLD, 1.0), safeD(WX_SWARM_OLD, 2.0)},
                weatherMatureDays());
    }
    public static io.github.rowena151.endoverhaul.weather.WeatherMath.Timing weatherTiming() {
        return new io.github.rowena151.endoverhaul.weather.WeatherMath.Timing(
                new int[] {0, safe(WX_STORM_MIN, 150) * 20, safe(WX_EMBER_MIN, 300) * 20, safe(WX_HUSH_MIN, 180) * 20, safe(WX_SWARM_MIN, 240) * 20},
                new int[] {0, safe(WX_STORM_MAX, 300) * 20, safe(WX_EMBER_MAX, 600) * 20, safe(WX_HUSH_MAX, 420) * 20, safe(WX_SWARM_MAX, 480) * 20},
                new int[] {0, safe(WX_STORM_COOL, 1200) * 20, safe(WX_EMBER_COOL, 600) * 20, safe(WX_HUSH_COOL, 900) * 20, safe(WX_SWARM_COOL, 1200) * 20});
    }
    public static double weatherEnhancedEmber() { return safeD(WX_ENHANCED_EMBER, 1.5); }
    public static int weatherFadeTicks() { return safe(WX_FADE, 200); }
    public static int stormStrikeMin() { return safe(WX_STRIKE_MIN, 40); }
    public static int stormStrikeMax() { return safe(WX_STRIKE_MAX, 140); }
    public static double stormGroundShare() { return safeD(WX_GROUND_SHARE, 0.4); }
    public static int stormGroundMin() { return safe(WX_GROUND_MIN, 8); }
    public static int stormGroundMax() { return Math.max(stormGroundMin() + 1, safe(WX_GROUND_MAX, 40)); }
    public static int stormScorchRadius() { return safe(WX_SCORCH, 2); }
    public static double stormSpiralSpeed() { return safeD(WX_SPIRAL, 4.0); }
    public static int stormGrazerCruiseMin() { return safe(WX_GRAZER_MIN, 3); }
    public static int stormGrazerCruiseMax() { return Math.max(stormGrazerCruiseMin(), safe(WX_GRAZER_MAX, 6)); }
    public static int weatherBlocksPerTick() { return safe(WX_SAMPLES, 48); }
    public static int weatherBlockRange() { return safe(WX_SAMPLE_RANGE, 32); }
    public static double emberSproutChance() { return safeD(WX_EMBER_SPROUT, 0.02); }
    public static int emberCrawlerRate() { return safe(WX_EMBER_CRAWLER, 2); }
    public static double emberLight() { return safeD(WX_EMBER_LIGHT, 0.06); }
    public static int hushProvokeHits() { return safe(WX_HUSH_HITS, 4); }
    public static double hushFogLift() { return safeD(WX_HUSH_FOG, 0.8); }
    public static int swarmMotesPerPlayer() { return safe(WX_SWARM_MOTES, 4); }
    public static int swarmMoteRange() { return safe(WX_SWARM_RANGE, 16); }
    public static double swarmFollow() { return safeD(WX_SWARM_FOLLOW, 0.15); }
    public static int swarmParticles() { return safe(WX_SWARM_PARTICLES, 14); }
    public static double swarmLight() { return safeD(WX_SWARM_LIGHT, 0.12); }
    public static int emberParticles() { return safe(WX_EMBER_PARTICLES, 6); }
    public static int moteLightLevel() { return safe(WX_MOTE_LIGHT, 12); }

    // ---- mounts, tetherLead (T17) ----

    private static final ModConfigSpec.BooleanValue MOUNT_SADDLE_REQUIRED;
    private static final ModConfigSpec.DoubleValue MOUNT_SADDLE_SPEED, MOUNT_SADDLE_TURN, MOUNT_SADDLE_CONTROL, MOUNT_TURN_EASE, MOUNT_DRIFTER_TURN, MOUNT_VAULTER_TURN, MOUNT_DRIFTER_PITCH,
            TETHER_FOLLOW, TETHER_BREAK;
    private static final ModConfigSpec.IntValue MOUNT_DRIFTER_DISMOUNT_FALL, TETHER_RADIUS, TETHER_TRIES, TETHER_WATER_RADIUS;

    public static boolean saddleRequired() { return safeB(MOUNT_SADDLE_REQUIRED, false); }
    public static double saddleSpeedMultiplier() { return safeD(MOUNT_SADDLE_SPEED, 1.15); }
    public static double saddleTurnMultiplier() { return safeD(MOUNT_SADDLE_TURN, 1.5); }
    public static double saddleControlMultiplier() { return safeD(MOUNT_SADDLE_CONTROL, 1.7); }
    public static double mountTurnEase() { return safeD(MOUNT_TURN_EASE, 0.35); }
    public static double drifterTurnDegrees() { return safeD(MOUNT_DRIFTER_TURN, 12.0); }
    public static double vaulterTurnDegrees() { return safeD(MOUNT_VAULTER_TURN, 15.0); }
    public static double drifterPitchShare() { return safeD(MOUNT_DRIFTER_PITCH, 0.5); }
    public static int drifterDismountSlowFall() { return safe(MOUNT_DRIFTER_DISMOUNT_FALL, 400); }
    public static double tetherFollowDistance() { return safeD(TETHER_FOLLOW, 12.0); }
    public static double tetherBreakDistance() { return Math.max(tetherFollowDistance(), safeD(TETHER_BREAK, 64.0)); }
    public static int tetherBlinkRadius() { return safe(TETHER_RADIUS, 3); }
    public static int tetherBlinkTries() { return safe(TETHER_TRIES, 16); }
    public static int tetherWaterSearchRadius() { return safe(TETHER_WATER_RADIUS, 8); }

    /** What overcharging a potion with a Golden Chorus Fruit does (T16). */
    public enum PotionBoost { AMPLIFIER, DURATION }

    private static final ModConfigSpec.DoubleValue OCM_PARTICLES, OCM_CITY, OCM_VILLAGE, OCM_RUIN, OCM_BLINK, OCM_SATURATION, OCM_POTION_DUR;
    private static final ModConfigSpec.IntValue OCM_ABSORB_TICKS, OCM_ABSORB_AMP, OCM_COOLDOWN, OCM_FOOD_TICKS, OCM_FOOD_AMP, OCM_POTION_AMP;
    private static final ModConfigSpec.BooleanValue OCM_SPIRE;
    private static final ModConfigSpec.ConfigValue<String> OCM_FOOD_EFFECT;
    private static final ModConfigSpec.EnumValue<PotionBoost> OCM_POTION;

    public static double overchargeParticleChance() { return safeD(OCM_PARTICLES, 0.12); }
    public static double cityOverchargeAltarChance() { return safeD(OCM_CITY, 0.0); }
    public static double villageOverchargeAltarChance() { return safeD(OCM_VILLAGE, 0.5); }
    public static double ruinOverchargeAltarChance() { return safeD(OCM_RUIN, 1.0); }
    public static boolean spireOverchargeAltar() { return safeB(OCM_SPIRE, true); }
    public static double goldenBlinkDistance() { return safeD(OCM_BLINK, 8.0); }
    public static int goldenAbsorptionTicks() { return safe(OCM_ABSORB_TICKS, 1200); }
    public static int goldenAbsorptionAmplifier() { return safe(OCM_ABSORB_AMP, 0); }
    public static int goldenCooldownTicks() { return safe(OCM_COOLDOWN, 20); }
    public static double overchargedFoodSaturation() { return safeD(OCM_SATURATION, 6.0); }
    public static int overchargedFoodTicks() { return safe(OCM_FOOD_TICKS, 200); }
    public static int overchargedFoodAmplifier() { return safe(OCM_FOOD_AMP, 0); }
    public static int overchargedPotionAmplifier() { return safe(OCM_POTION_AMP, 1); }
    public static double overchargedPotionDuration() { return safeD(OCM_POTION_DUR, 1.5); }

    public static String overchargedFoodEffect() {
        try {
            return OCM_FOOD_EFFECT.get();
        } catch (IllegalStateException e) {
            return "minecraft:regeneration";
        }
    }

    public static PotionBoost overchargedPotionBoost() {
        try {
            return OCM_POTION.get();
        } catch (IllegalStateException e) {
            return PotionBoost.AMPLIFIER;
        }
    }

    // ---- V1-F: extra Rift Gates and Heart clouds ----
    public static boolean riftExtras() { return safeB(EXTRA_GATES, true); }
    public static boolean arrivalCourt() { return safeB(COURT_ON, true); }
    public static int arrivalCourtDistance() { return safe(COURT_DISTANCE, 30); }
    public static int arrivalCourtStep() { return safe(COURT_STEP, 6); }
    public static int arrivalCourtWellSearch() { return safe(COURT_WELL_SEARCH, 12288); }
    public static double waystoneUrnChance() { return safeD(WAYSTONE_URN, 0.35); }
    public static double waystoneRuinShare() { return safeD(WAYSTONE_RUIN, 0.45); }
    public static double riftExtraShrineAltarChance() { return safeD(EXTRA_SHRINE_ALTAR, 0.3); }
    public static io.github.rowena151.endoverhaul.rift.RiftExtras.Settings riftExtraSettings() {
        io.github.rowena151.endoverhaul.rift.RiftExtras.Settings d = io.github.rowena151.endoverhaul.rift.RiftExtras.Settings.DEFAULT;
        double[] chances;
        try {
            chances = EXTRA_CHANCES.get().stream().mapToDouble(Number::doubleValue).toArray();
        } catch (IllegalStateException e) {
            chances = d.chances();
        }
        return new io.github.rowena151.endoverhaul.rift.RiftExtras.Settings(chances, safe(EXTRA_DISTANCE, d.distance()), safe(EXTRA_STEP, d.step()),
                safeD(EXTRA_SPREAD, d.spread()), safeD(EXTRA_TARGET_CHANCE, d.targetChance()), safe(EXTRA_RING, d.ring()),
                safe(EXTRA_CLEARANCE, d.clearance()), safe(EXTRA_TRIES, d.tries()), safe(EXTRA_TARGET_BEYOND, d.targetBeyond()),
                safeD(EXTRA_WELL_CHANCE, d.wellChance()), safe(EXTRA_WELL_BEYOND, d.wellBeyond()), safeB(EXTRA_DUNGEONS, d.dungeons()));
    }
    public static int riftExtraWellSearch() { return safe(EXTRA_WELL_SEARCH, 3000); }
    public static int riftExtraTargetSearch() { return safe(EXTRA_TARGET_SEARCH, 8192); }
    public static int riftExtraTargetChecks() { return safe(EXTRA_TARGET_CHECKS, 8); }
    public static int riftExtraTargetRetry() { return safe(EXTRA_TARGET_RETRY, 24000); }
    public static int riftExtraArrivalSpots() { return safe(EXTRA_ARRIVAL_SPOTS, 6); }
    public static float riftExtraLandSolid() { return (float) safeD(EXTRA_LAND_SOLID, 12.0); }
    public static int riftExtraWellClearance() { return safe(EXTRA_WELL_CLEARANCE, 64); }
    public static int riftExtraHangY() { return safe(EXTRA_HANG_Y, 62); }
    public static int riftExtraCryptCover() { return safe(EXTRA_CRYPT_COVER, 3); }
    public static int heartCloudJobCap() { return safe(HEART_CLOUD_JOBS, 512); }
    public static int deckJobCap() { return safe(DECK_JOBS, 4096); }
    public static int riftExtraShulkers() { return safe(EXTRA_SHULKERS, 2); }
    public static int riftExtraEndermites() { return safe(EXTRA_MITES, 3); }
    public static boolean heartClouds() { return safeB(HEART_CLOUDS, true); }
    public static int heartCloudRadius() { return safe(HEART_CLOUD_RADIUS, 96); }
    public static int heartCloudCells() { return safe(HEART_CLOUD_CELLS, 9); }
    public static double heartCloudDensity() { return safeD(HEART_CLOUD_DENSITY, 0.7); }
    public static double heartCloudFeed() { return safeD(HEART_CLOUD_FEED, 0.35); }
    public static int heartCloudHeight() { return safe(HEART_CLOUD_HEIGHT, 28); }
    public static int heartCloudCycle() { return safe(HEART_CLOUD_CYCLE, 2400); }
    public static int heartCloudMax() { return safe(HEART_CLOUD_MAX, 64); }

    // ---- the Elder Wyrm (docs/19) ----
    private static final ModConfigSpec.DoubleValue EW_HEALTH, EW_WALK, EW_FLY, EW_RISE, EW_ACCEL, EW_LAND, EW_BOOST_FACTOR, EW_TURN,
            EW_HEAL, EWS_CHANCE, EW_LIFE, EW_CAMERA;
    private static final ModConfigSpec.IntValue EW_BOOST, EW_TAME_FEEDS, EW_BREATH_BAND, EW_DISMOUNT_FALL, EW_HEIGHT_MIN, EW_HEIGHT_MAX, EW_SEEK,
            EW_INTERVAL, EW_DAYS, EW_CAP, EW_RANGE, EW_SHED_MIN, EW_SHED_MAX;
    public static double elderWyrmHealth() { return safeD(EW_HEALTH, 100.0); }
    public static double elderWyrmWalkSpeed() { return safeD(EW_WALK, 0.12); }
    public static double elderWyrmFlySpeed() { return safeD(EW_FLY, 0.2); }
    public static double elderWyrmRiseSpeed() { return safeD(EW_RISE, 0.3); }
    public static double elderWyrmFlyEase() { return safeD(EW_ACCEL, 0.12); }
    public static double elderWyrmLandSpeed() { return safeD(EW_LAND, 0.25); }
    public static int elderWyrmBoostTicks() { return safe(EW_BOOST, 60); }
    public static double elderWyrmBoostFactor() { return safeD(EW_BOOST_FACTOR, 1.6); }
    public static double elderWyrmTurnDegrees() { return safeD(EW_TURN, 8.0); }
    public static int elderWyrmTameFeeds() { return safe(EW_TAME_FEEDS, 3); }
    public static int elderWyrmLayerBand() { return safe(EW_BREATH_BAND, 4); }
    public static double elderWyrmHealPerDust() { return safeD(EW_HEAL, 6.0); }
    public static int elderWyrmDismountSlowFall() { return safe(EW_DISMOUNT_FALL, 200); }
    public static int elderWyrmHeightMin() { return safe(EW_HEIGHT_MIN, 14); }
    public static int elderWyrmHeightMax() { return Math.max(elderWyrmHeightMin(), safe(EW_HEIGHT_MAX, 40)); }
    public static int elderWyrmSeekRange() { return safe(EW_SEEK, 48); }
    public static int elderWyrmSpawnInterval() { return safe(EW_INTERVAL, 2400); }
    public static double elderWyrmSpawnChance() { return safeD(EWS_CHANCE, 0.15); }
    public static int elderWyrmDomainDays() { return safe(EW_DAYS, 10); }
    public static double elderWyrmMinLife() { return safeD(EW_LIFE, 0.7); }
    public static int elderWyrmSpawnCap() { return safe(EW_CAP, 1); }
    public static int elderWyrmSpawnRange() { return safe(EW_RANGE, 96); }
    public static int elderWyrmShedMin() { return safe(EW_SHED_MIN, 9000); }
    public static int elderWyrmShedMax() { return Math.max(elderWyrmShedMin(), safe(EW_SHED_MAX, 18000)); }
    public static double elderWyrmRiderCamera() { return safeD(EW_CAMERA, 9.0); }
}
