package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own sounds (docs/16). For now each is a re-pitched vanilla sound (assets/endoverhaul/sounds.json), so it
 * belongs; each has its own subtitle. Zone beds play through the biomes' ambient and additions sounds.
 */
public final class ModSounds {
    private ModSounds() {}

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EndOverhaul.MODID);

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(EndOverhaul.id(name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DOMAIN_LOOP = reg("ambient.domain.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DOMAIN_ADDITIONS = reg("ambient.domain.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_MARGIN_ADDITIONS = reg("ambient.margin.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WASTES_ADDITIONS = reg("ambient.wastes.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SHELF_ADDITIONS = reg("ambient.shelf.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_KELP_ADDITIONS = reg("ambient.kelp.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOMAIN_GROUNDED = reg("domain.grounded");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TRAVEL = reg("rift.travel");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_ARRIVE = reg("rift.arrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_CRACK = reg("rift.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_UNCHAIN = reg("rift.unchain");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_SWALLOW = reg("well.swallow");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_SURFACE = reg("well.surface");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_PULSE = reg("well.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATHBLOOM_OPEN = reg("block.breathbloom.open");
    /** The music disc "Lattice" (scripts/music-synth.py lattice): a mono track, so the jukebox plays it in the world. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_LATTICE = reg("music_disc.lattice");

    // Creatures, blocks and items (the polish pass): each its own event and subtitle, so a resource pack can swap it.
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_AMBIENT = reg("entity.tear_frog.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_HURT = reg("entity.tear_frog.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_DEATH = reg("entity.tear_frog.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_STEP = reg("entity.tear_frog.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_SQUISH = reg("entity.tear_cube.squish");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_JUMP = reg("entity.tear_cube.jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_HURT = reg("entity.tear_cube.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_DEATH = reg("entity.tear_cube.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_MERGE = reg("entity.tear_cube.merge");
    public static final DeferredHolder<SoundEvent, SoundEvent> LITH_DRIFT = reg("entity.lith.drift");
    public static final DeferredHolder<SoundEvent, SoundEvent> LITH_DOCK = reg("entity.lith.dock");
    public static final DeferredHolder<SoundEvent, SoundEvent> LITH_UNDOCK = reg("entity.lith.undock");
    public static final DeferredHolder<SoundEvent, SoundEvent> LITH_HURT = reg("entity.lith.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LITH_CRUMBLE = reg("entity.lith.crumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_AMBIENT = reg("entity.breath_grazer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_HURT = reg("entity.breath_grazer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_DEATH = reg("entity.breath_grazer.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_POP = reg("entity.breath_grazer.pop");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_AMBIENT = reg("entity.wyrm.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_HURT = reg("entity.wyrm.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_DEATH = reg("entity.wyrm.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHED = reg("entity.wyrm.shed");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SPIT = reg("entity.wyrm.spit");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_AMBIENT = reg("entity.wyrm_shadow.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_HURT = reg("entity.wyrm_shadow.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_DEATH = reg("entity.wyrm_shadow.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_AMBIENT = reg("entity.the_first.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_HURT = reg("entity.the_first.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_DEATH = reg("entity.the_first.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_ARRIVE = reg("entity.the_first.arrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_HURT = reg("entity.hollow.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEATH = reg("entity.hollow.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_AMBIENT = reg("entity.peeled.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_SCREAM = reg("entity.peeled.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_HURT = reg("entity.peeled.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_DEATH = reg("entity.peeled.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_AMBIENT = reg("entity.custodian.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_CRACK = reg("entity.custodian.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_BLINK = reg("entity.custodian.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_OPEN = reg("entity.custodian.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_ATTACK = reg("entity.custodian.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_HURT = reg("entity.custodian.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_DEATH = reg("entity.custodian.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_LOOSEN = reg("entity.custodian.loosen");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_AMBIENT = reg("entity.aberrant.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_SCREAM = reg("entity.aberrant.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_HURT = reg("entity.aberrant.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_DEATH = reg("entity.aberrant.death");
    /** The rising wail before an Aberrant's shriek (an Enderman's stare, lower). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_WAIL = reg("entity.aberrant.wail");
    /** An Aberrant's shriek: a sculk shrieker's cry under its scream. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_SHRIEK = reg("entity.aberrant.shriek");
    /** An Aberrant landing a blink-strike. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_BLINK = reg("entity.aberrant.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_HURT = reg("entity.threshold_keeper.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_DEATH = reg("entity.threshold_keeper.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_STEP = reg("entity.threshold_keeper.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_MOTE_AMBIENT = reg("entity.void_mote.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_MOTE_HURT = reg("entity.void_mote.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_MOTE_DEATH = reg("entity.void_mote.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUFFWISP_AMBIENT = reg("entity.puffwisp.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUFFWISP_HURT = reg("entity.puffwisp.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUFFWISP_POP = reg("entity.puffwisp.pop");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUFFWISP_PULSE = reg("entity.puffwisp.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_AMBIENT = reg("entity.chainbound_crawler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_HURT = reg("entity.chainbound_crawler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_DEATH = reg("entity.chainbound_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_STEP = reg("entity.chainbound_crawler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_LASH = reg("entity.chainbound_crawler.lash");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_AMBIENT = reg("entity.shellward.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_HURT = reg("entity.shellward.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_HURT_SHUT = reg("entity.shellward.hurt_shut");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_DEATH = reg("entity.shellward.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_STEP = reg("entity.shellward.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_OPEN = reg("entity.shellward.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_CLOSE = reg("entity.shellward.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_GLARE = reg("entity.shellward.glare");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_BASH = reg("entity.shellward.bash");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTER_AMBIENT = reg("entity.scutter.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTER_HURT = reg("entity.scutter.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTER_DEATH = reg("entity.scutter.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTER_CURL = reg("entity.scutter.curl");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_AMBIENT = reg("entity.skyray.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_HURT = reg("entity.skyray.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_DEATH = reg("entity.skyray.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_AMBIENT = reg("entity.moonfish.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_HURT = reg("entity.moonfish.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_DEATH = reg("entity.moonfish.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_AMBIENT = reg("entity.chorus_moth.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_HURT = reg("entity.chorus_moth.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_DEATH = reg("entity.chorus_moth.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_AMBIENT = reg("entity.shardmole.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_HURT = reg("entity.shardmole.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_DEATH = reg("entity.shardmole.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_BURROW = reg("entity.shardmole.burrow");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_EMERGE = reg("entity.shardmole.emerge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_AMBIENT = reg("entity.shellless_shulker.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_HURT = reg("entity.shellless_shulker.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_DEATH = reg("entity.shellless_shulker.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_BREW = reg("entity.end_brewer.brew");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_HURT = reg("entity.end_brewer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_DEATH = reg("entity.end_brewer.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_AMBIENT = reg("entity.void_drifter.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_HURT = reg("entity.void_drifter.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_DEATH = reg("entity.void_drifter.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_LEAP = reg("entity.void_drifter.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_SPLASH = reg("entity.void_drifter.splash");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_AMBIENT = reg("entity.vaulter.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_HURT = reg("entity.vaulter.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_DEATH = reg("entity.vaulter.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_STEP = reg("entity.vaulter.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_LEAP = reg("entity.vaulter.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_LAND = reg("entity.vaulter.land");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_EAT = reg("entity.vaulter.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_REFUSE = reg("entity.vaulter.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_CHARGE = reg("entity.vaulter.charge");
    // The Elder Wyrm (docs/19): deeper, slower takes on the Wyrm's voice.
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_AMBIENT = reg("entity.elder_wyrm.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_HURT = reg("entity.elder_wyrm.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_DEATH = reg("entity.elder_wyrm.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_EAT = reg("entity.elder_wyrm.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_REFUSE = reg("entity.elder_wyrm.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_TAME = reg("entity.elder_wyrm.tame");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_BOOST = reg("entity.elder_wyrm.boost");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_PLACE = reg("rift.place");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_RECALL = reg("rift.recall");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_SEVER = reg("rift.sever");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOAT_HORN_VOID_ECHO = reg("item.goat_horn.void_echo");

    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_AMBIENT = reg("entity.chorus_crawler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_HURT = reg("entity.chorus_crawler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_DEATH = reg("entity.chorus_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_HOP = reg("entity.chorus_crawler.hop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_AMBIENT = reg("entity.seam_crawler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_HURT = reg("entity.seam_crawler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_DEATH = reg("entity.seam_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_STEP = reg("entity.seam_crawler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_DROP = reg("entity.seam_crawler.drop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_WINDUP = reg("entity.seam_crawler.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_POUNCE = reg("entity.seam_crawler.pounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_AMBIENT = reg("entity.chime_crawler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_HURT = reg("entity.chime_crawler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_DEATH = reg("entity.chime_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_STEP = reg("entity.chime_crawler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_HUM = reg("entity.chime_crawler.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_BURST = reg("entity.chime_crawler.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_WINDUP = reg("entity.chainbound_crawler.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_CLANK = reg("entity.chainbound_crawler.clank");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOUND_COCOON_STIR = reg("block.bound_cocoon.stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOUND_COCOON_OPEN = reg("block.bound_cocoon.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_SWELL = reg("entity.chorus_crawler.swell");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_PUFF = reg("entity.chorus_crawler.puff");

    // Music (docs/16): first-pass synthesized tracks (scripts/music-synth.py), streamed. Swap the .ogg files to replace them.
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DOMAIN = reg("music.end.domain");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_WASTES = reg("music.end.wastes");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_FIGHT = reg("music.end.fight");
    /** No sounds at all: chosen as the music of a silent zone, so the music timer keeps counting there. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SILENCE = reg("music.end.silence");

    // T19: the Ingestor's own voice, the Chorus Crawler's feet.
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_AMBIENT = reg("entity.ingestor.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_HURT = reg("entity.ingestor.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_DEATH = reg("entity.ingestor.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_STEP = reg("entity.ingestor.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_STEP = reg("entity.chorus_crawler.step");

    // T19: zone moods and beds (biome JSON), the Enhanced Grove's additions (sound/EyrieAmbience).
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DOMAIN_MOOD = reg("ambient.domain.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_MARGIN_MOOD = reg("ambient.margin.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WASTES_MOOD = reg("ambient.wastes.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SHELF_MOOD = reg("ambient.shelf.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_KELP_MOOD = reg("ambient.kelp.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_MARGIN_LOOP = reg("ambient.margin.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SHELF_LOOP = reg("ambient.shelf.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_KELP_LOOP = reg("ambient.kelp.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_EYRIE_ADDITIONS = reg("ambient.eyrie.additions");

    // T19: weather (client/WeatherSounds).
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_STORM_LOOP = reg("weather.storm.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_STORM_RUMBLE = reg("weather.storm.rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_HUSH_ONSET = reg("weather.hush.onset");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_EMBER_CRACKLE = reg("weather.ember.crackle");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_SWARM_CHIME = reg("weather.swarm.chime");

    // T19: the First's sculk.
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_ANSWER = reg("entity.the_first.answer");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATALYST_WELL_BLOOM = reg("block.sculk_catalyst.well_bloom");

    /**
     * A block sound type of the mod's own: five events {@code block.<name>.break|step|place|hit|fall}, each one
     * re-pitched vanilla sound in sounds.json (scripts/t19-sounds.py), so a resource pack can swap any of them.
     */
    private static SoundType blockSet(String name) {
        String p = "block." + name + ".";
        return new DeferredSoundType(1.0F, 1.0F, reg(p + "break"), reg(p + "step"), reg(p + "place"), reg(p + "hit"), reg(p + "fall"));
    }

    // T19: the new blocks' sound types.
    public static final SoundType VOID_SLATE = blockSet("void_slate");
    public static final SoundType POLISHED_VOID_SLATE = blockSet("polished_void_slate");
    public static final SoundType VOID_SLATE_BRICKS = blockSet("void_slate_bricks");
    public static final SoundType VOID_SLATE_TILES = blockSet("void_slate_tiles");
    public static final SoundType CHORUS_LOAM = blockSet("chorus_loam");
    public static final SoundType SCORCHED_END_STONE = blockSet("scorched_end_stone");
    public static final SoundType BREATH_GEL = blockSet("breath_gel");
    public static final SoundType LIFT_PAD = blockSet("lift_pad");
    public static final SoundType PITH_JOINT = blockSet("pith_joint");
    public static final SoundType DRIFTVINE = blockSet("driftvine");
    public static final SoundType MOTE_LIGHT = blockSet("mote_light");
    public static final SoundType BREWER_CAGE = blockSet("brewer_cage");
    public static final SoundType SCALE_PILE = blockSet("scale_pile");
    public static final SoundType CHORUS_LITTER = blockSet("chorus_litter");
    public static final SoundType UNSTABLE_CHORUS = blockSet("unstable_chorus");

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}
