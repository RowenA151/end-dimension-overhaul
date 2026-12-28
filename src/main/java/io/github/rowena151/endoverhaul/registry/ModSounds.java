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
 * The mod's own sounds (docs/16). Every creature's ({@code entity.*}) is made from scratch by
 * scripts/mob-sounds.py, every biome's and the weather's by scripts/world-sounds.py; what is left is re-pitched vanilla sounds
 * (assets/endoverhaul/sounds.json). Each has its own subtitle. Zone beds play through the biomes' ambient and additions sounds.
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
    /** A gust of the End's wind over the open land (client/OpenAir fades it in and out). */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WIND_GUST = reg("ambient.wind.gust");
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
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_DRINK = reg("entity.tear_cube.drink");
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
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_AMBIENT = reg("entity.stilled.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_FREE = reg("entity.stilled.free");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_HURT = reg("entity.stilled.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_FLINCH = reg("entity.stilled.flinch");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_DEATH = reg("entity.stilled.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_STEP = reg("entity.stilled.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_CHAIN = reg("entity.stilled.chain");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_LIFT = reg("entity.stilled.lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_LAY = reg("entity.stilled.lay");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_CALLED = reg("entity.stilled.called");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_FREED = reg("entity.stilled.freed");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_WINDUP = reg("entity.stilled.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_SHOVE = reg("entity.stilled.shove");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_HAUL = reg("entity.stilled.haul");
    public static final DeferredHolder<SoundEvent, SoundEvent> STILLED_SLAM = reg("entity.stilled.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_AMBIENT = reg("entity.rasp.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_HURT = reg("entity.rasp.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_DEATH = reg("entity.rasp.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_STEP = reg("entity.rasp.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_LEAP = reg("entity.rasp.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_LAND = reg("entity.rasp.land");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_STARTLE = reg("entity.rasp.startle");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_EAT = reg("entity.rasp.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASP_RASP = reg("entity.rasp.rasp");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_AMBIENT = reg("entity.wick.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_FREE = reg("entity.wick.free");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_HURT = reg("entity.wick.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_DEATH = reg("entity.wick.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_STEP = reg("entity.wick.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_OPENED = reg("entity.wick.opened");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_BOW = reg("entity.wick.bow");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_WARN = reg("entity.wick.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_COWER = reg("entity.wick.cower");
    public static final DeferredHolder<SoundEvent, SoundEvent> WICK_BLINK = reg("entity.wick.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_AMBIENT = reg("entity.yoked.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_FREE = reg("entity.yoked.free");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_HURT = reg("entity.yoked.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_DEATH = reg("entity.yoked.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_STEP = reg("entity.yoked.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_FREED = reg("entity.yoked.freed");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_IRONS = reg("entity.yoked.irons");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_STOW = reg("entity.yoked.stow");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_TIP = reg("entity.yoked.tip");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_KNEEL = reg("entity.yoked.kneel");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_HUNKER = reg("entity.yoked.hunker");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_WINDUP = reg("entity.yoked.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_SWING = reg("entity.yoked.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_STAMP = reg("entity.yoked.stamp");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKED_BLINK = reg("entity.yoked.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_AMBIENT = reg("entity.custodian.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_CRACK = reg("entity.custodian.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_BLINK = reg("entity.custodian.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_OPEN = reg("entity.custodian.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_ATTACK = reg("entity.custodian.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_HURT = reg("entity.custodian.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_DEATH = reg("entity.custodian.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_WAKE = reg("entity.custodian.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_PLATE = reg("entity.custodian.plate");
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
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_KNOCK = reg("entity.threshold_keeper.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_HURT_SHUT = reg("entity.shellward.hurt_shut");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_KNOCK = reg("entity.shellward.knock");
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
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_DRAGON_GROWL = reg("entity.sky_dragon.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_DRAGON_HURT = reg("entity.sky_dragon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_DRAGON_DEATH = reg("entity.sky_dragon.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_DRAGON_FLAP = reg("entity.sky_dragon.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_DRAGON_SHOOT = reg("entity.sky_dragon.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_RECOIL = reg("entity.the_first.recoil");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_CRACK = reg("entity.threshold_keeper.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_GIVE = reg("entity.ingestor.give");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_REFUSE = reg("entity.ingestor.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_STEP = reg("entity.elder_wyrm.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_LAY = reg("entity.wyrm.lay");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_EGG_CRACK = reg("entity.wyrm.egg_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_EGG_HATCH = reg("entity.wyrm.egg_hatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_BREAK = reg("entity.chime_crawler.break");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_AMBIENT = reg("entity.skyray.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_HURT = reg("entity.skyray.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_DEATH = reg("entity.skyray.death");
    /** They take a glider into their slipstream; the Moonfish take one up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYRAY_CARRY = reg("entity.skyray.carry");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_CARRY = reg("entity.moonfish.carry");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_AMBIENT = reg("entity.moonfish.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_HURT = reg("entity.moonfish.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOONFISH_DEATH = reg("entity.moonfish.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYLANCE_AMBIENT = reg("entity.skylance.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYLANCE_HURT = reg("entity.skylance.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYLANCE_DEATH = reg("entity.skylance.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYLANCE_POISE = reg("entity.skylance.poise");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYLANCE_THRUST = reg("entity.skylance.thrust");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYLANCE_STICK = reg("entity.skylance.stick");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLOAMFISH_AMBIENT = reg("entity.gloamfish.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLOAMFISH_HURT = reg("entity.gloamfish.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLOAMFISH_DEATH = reg("entity.gloamfish.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDERAY_AMBIENT = reg("entity.tideray.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDERAY_HURT = reg("entity.tideray.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDERAY_DEATH = reg("entity.tideray.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDERAY_STIR = reg("entity.tideray.stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDERAY_RAISE = reg("entity.tideray.raise");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDERAY_LASH = reg("entity.tideray.lash");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLFISH_AMBIENT = reg("entity.bellfish.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLFISH_HURT = reg("entity.bellfish.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLFISH_DEATH = reg("entity.bellfish.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLFISH_GULP = reg("entity.bellfish.gulp");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLFISH_GIVE = reg("entity.bellfish.give");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLFISH_POP = reg("entity.bellfish.pop");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEPWISP_AMBIENT = reg("entity.deepwisp.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEPWISP_HURT = reg("entity.deepwisp.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEPWISP_DEATH = reg("entity.deepwisp.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEPWISP_CLENCH = reg("entity.deepwisp.clench");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEPWISP_STING = reg("entity.deepwisp.sting");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEDLANCE_AMBIENT = reg("entity.reedlance.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEDLANCE_HURT = reg("entity.reedlance.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEDLANCE_DEATH = reg("entity.reedlance.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEDLANCE_STRIKE = reg("entity.reedlance.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEDLANCE_SNAP = reg("entity.reedlance.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> REEDLANCE_COIL = reg("entity.reedlance.coil");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_AMBIENT = reg("entity.chorus_moth.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_HURT = reg("entity.chorus_moth.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_EAT = reg("entity.chorus_moth.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_LEAD = reg("entity.chorus_moth.lead");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_MOTH_DEATH = reg("entity.chorus_moth.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_AMBIENT = reg("entity.shardmole.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_HURT = reg("entity.shardmole.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_SQUEAK = reg("entity.shardmole.squeak");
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
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULTER_BUTT = reg("entity.vaulter.butt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_INHALE = reg("entity.elder_wyrm.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELDER_WYRM_BLOW = reg("entity.elder_wyrm.blow");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_REAR = reg("entity.void_drifter.rear");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_SLAM = reg("entity.void_drifter.slam");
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
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_SQUEAK = reg("entity.chorus_crawler.squeak");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_DEATH = reg("entity.chorus_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_HOP = reg("entity.chorus_crawler.hop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_AMBIENT = reg("entity.seam_crawler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_HURT = reg("entity.seam_crawler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_YELP = reg("entity.seam_crawler.yelp");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_DEATH = reg("entity.seam_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_STEP = reg("entity.seam_crawler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_DROP = reg("entity.seam_crawler.drop");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_STIR = reg("entity.chainbound_crawler.stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_HATCH = reg("entity.chainbound_crawler.hatch");

    // The End's pieces and phrases (music.end.*, scripts/music/tracks.py) are client-side only: client/EndMusic names them by assets/endoverhaul/music.json.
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

    // The sky biomes (docs/22; biome JSON): thin high wind over all four, and each one's own.
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SKY_MOOD = reg("ambient.sky.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_ROOST_ADDITIONS = reg("ambient.roost.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HALO_ADDITIONS = reg("ambient.halo.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_MOULT_ADDITIONS = reg("ambient.moult.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_CRADLE_ADDITIONS = reg("ambient.cradle.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SHOALS_ADDITIONS = reg("ambient.shoals.additions");

    // The deep layer (docs/21; biome JSON, client/DeepSounds), all made by scripts/deep-sounds.py.
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DEEP_LOOP = reg("ambient.deep.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DEEP_MOOD = reg("ambient.deep.mood");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DEEP_ADDITIONS = reg("ambient.deep.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HUSHED_LOOP = reg("ambient.hushed.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HUSHED_ADDITIONS = reg("ambient.hushed.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WATERS_LOOP = reg("ambient.waters.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WATERS_ADDITIONS = reg("ambient.waters.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEARSPOUT_RUSH = reg("block.tearspout.rush");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEARSPOUT_CATCH = reg("block.tearspout.catch");
    // the Bone Shoals (scripts/deep-sounds.py)
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_BONES_LOOP = reg("ambient.bones.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_BONES_ADDITIONS = reg("ambient.bones.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_CREAK = reg("ambient.bones.creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_INHALE = reg("ambient.bones.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_BREATH = reg("ambient.bones.breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_AMBIENT = reg("entity.knucklebone.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_HURT = reg("entity.knucklebone.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_YELP = reg("entity.knucklebone.yelp");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_DEATH = reg("entity.knucklebone.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_STEP = reg("entity.knucklebone.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_HIDE = reg("entity.knucklebone.hide");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_OUT = reg("entity.knucklebone.out");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_CLACK = reg("entity.knucklebone.clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_WINDUP = reg("entity.knucklebone.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_PINCH = reg("entity.knucklebone.pinch");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNUCKLEBONE_MOVE = reg("entity.knucklebone.move");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_PLUME_SHUT = reg("block.bone_plume.shut");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_PLUME_OPEN = reg("block.bone_plume.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARROW_SCOOP = reg("block.marrow_bone.scoop");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARROW_FILL = reg("block.marrow_bone.fill");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARROW_FED = reg("item.dragon_marrow.fed");
    public static final DeferredHolder<SoundEvent, SoundEvent> HANGING_WATERS_POUR = reg("block.hanging_waters.pour");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREACH_INHALE = reg("block.deep_breach.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREACH_EXHALE = reg("block.deep_breach.exhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREACH_HISS = reg("block.deep_breach.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREACH_STRAIN = reg("block.deep_breach.strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREACH_BLOW = reg("block.deep_breach.blow");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_TEARS_POUR = reg("block.void_tears.pour");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_TEARS_DRIP = reg("block.void_tears.drip");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_TEARS_LAND = reg("block.void_tears.land");

    // 2026-12-22: a bed and far-off sounds for every biome that had none of its own (scripts/world-sounds.py).
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WASTES_LOOP = reg("ambient.wastes.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_OBSIDIAN_LOOP = reg("ambient.obsidian.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_RIBBONS_LOOP = reg("ambient.ribbons.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DUSKCAP_LOOP = reg("ambient.duskcap.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_FEN_LOOP = reg("ambient.fen.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_INVERTED_LOOP = reg("ambient.inverted.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_GROTTO_LOOP = reg("ambient.grotto.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_CRYSTAL_HOLLOW_LOOP = reg("ambient.crystal_hollow.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_LANTERN_LOOP = reg("ambient.lantern.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HEART_HOLLOW_LOOP = reg("ambient.heart_hollow.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_BREACH_LOOP = reg("ambient.breach.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_ROOST_LOOP = reg("ambient.roost.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HALO_LOOP = reg("ambient.halo.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_MOULT_LOOP = reg("ambient.moult.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_CRADLE_LOOP = reg("ambient.cradle.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SHOALS_LOOP = reg("ambient.shoals.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_OBSIDIAN_ADDITIONS = reg("ambient.obsidian.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_RIBBONS_ADDITIONS = reg("ambient.ribbons.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DUSKCAP_ADDITIONS = reg("ambient.duskcap.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_FEN_ADDITIONS = reg("ambient.fen.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_INVERTED_ADDITIONS = reg("ambient.inverted.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_GROTTO_ADDITIONS = reg("ambient.grotto.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_CRYSTAL_HOLLOW_ADDITIONS = reg("ambient.crystal_hollow.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_LANTERN_ADDITIONS = reg("ambient.lantern.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_HEART_HOLLOW_ADDITIONS = reg("ambient.heart_hollow.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_BREACH_ADDITIONS = reg("ambient.breach.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_CAVE_MOOD = reg("ambient.cave.mood");

    // T19: weather (client/WeatherSounds).
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_STORM_LOOP = reg("weather.storm.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_STORM_RUMBLE = reg("weather.storm.rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_HUSH_ONSET = reg("weather.hush.onset");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_EMBER_CRACKLE = reg("weather.ember.crackle");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_SWARM_CHIME = reg("weather.swarm.chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARFALL_FALL = reg("weather.starfall.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARFALL_LAND = reg("weather.starfall.land");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARFALL_BURN = reg("weather.starfall.burn");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARFALL_DROWN = reg("weather.starfall.drown");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARFALL_TAKE = reg("weather.starfall.take");

    // T19: the First's sculk.
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_ANSWER = reg("entity.the_first.answer");
    public static final DeferredHolder<SoundEvent, SoundEvent> CATALYST_WELL_BLOOM = reg("block.sculk_catalyst.well_bloom");

    // 2026-12-22: the rest of every creature's voice (scripts/mob-sounds.py).
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_GATHER = reg("entity.chorus_crawler.gather");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_WEAVE = reg("entity.chorus_crawler.weave");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_NIBBLE = reg("entity.chorus_crawler.nibble");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_AMBIENT = reg("entity.chime_crawler.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_HURT = reg("entity.chime_crawler.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_DEATH = reg("entity.chime_crawler.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_STEP = reg("entity.chime_crawler.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_CHIME = reg("entity.chime_crawler.chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_WINDUP = reg("entity.seam_crawler.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_POUNCE = reg("entity.seam_crawler.pounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_SWELL = reg("entity.chorus_crawler.swell");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_CRAWLER_PUFF = reg("entity.chorus_crawler.puff");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_HUM = reg("entity.chime_crawler.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_BURST = reg("entity.chime_crawler.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_WINDUP = reg("entity.chainbound_crawler.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_CLANK = reg("entity.chainbound_crawler.clank");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_STEP = reg("entity.the_first.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_FADE = reg("entity.the_first.fade");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_FIRST_GONE = reg("entity.the_first.gone");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_AMBIENT = reg("entity.hollow.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_STEP = reg("entity.hollow.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_FADE = reg("entity.hollow.fade");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_STEP = reg("entity.peeled.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_STARE = reg("entity.peeled.stare");
    // the blows of the common creatures (combat/SwingGoal)
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_REAR = reg("entity.seam_crawler.rear");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAM_CRAWLER_BITE = reg("entity.seam_crawler.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_REAR = reg("entity.chime_crawler.rear");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME_CRAWLER_BITE = reg("entity.chime_crawler.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_REAR = reg("entity.chainbound_crawler.rear");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINBOUND_BITE = reg("entity.chainbound_crawler.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_WINDUP = reg("entity.shellless_shulker.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_BITE = reg("entity.shellless_shulker.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_LEAP = reg("entity.shellless_shulker.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_SPLAT = reg("entity.shellless_shulker.splat");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_REAR = reg("entity.shellward.rear");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_LUNGE = reg("entity.shellward.lunge");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_WINDUP = reg("entity.peeled.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_SWIPE = reg("entity.peeled.swipe");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_STRETCH = reg("entity.peeled.stretch");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_WHIP = reg("entity.peeled.whip");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_WINDUP = reg("entity.aberrant.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_CLAW = reg("entity.aberrant.claw");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_STRIKE = reg("entity.the_first.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_SLAM = reg("entity.tear_cube.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_GATHER = reg("entity.tear_cube.gather");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_FLARE = reg("entity.wyrm_shadow.flare");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_BITE = reg("entity.wyrm.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_DIVE = reg("entity.wyrm.dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_REAR = reg("entity.wyrm.rear");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEELED_TELEPORT = reg("entity.peeled.teleport");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_STARE = reg("entity.aberrant.stare");
    public static final DeferredHolder<SoundEvent, SoundEvent> ABERRANT_STEP = reg("entity.aberrant.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_GROWL = reg("entity.cluster_dragon.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_ROAR = reg("entity.cluster_dragon.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_HURT = reg("entity.cluster_dragon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_DEATH = reg("entity.cluster_dragon.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_FLAP = reg("entity.cluster_dragon.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_SHOOT = reg("entity.cluster_dragon.shoot");
    // a call for each of its attacks; a wild dragon's own are picked by sound/DragonVoice
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_DIVE = reg("entity.cluster_dragon.dive");
    /** Its tail, its feet or all of it comes down on the ground, and its claws go through it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_SLAM = reg("entity.cluster_dragon.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_CRASH = reg("entity.cluster_dragon.crash");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_GOUGE = reg("entity.cluster_dragon.gouge");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_SLAM = reg("entity.wild_dragon.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_CRASH = reg("entity.wild_dragon.crash");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_GOUGE = reg("entity.wild_dragon.gouge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_DRAGON_SLAM = reg("entity.sky_dragon.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_RAKE = reg("entity.cluster_dragon.rake");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_SWEEP = reg("entity.cluster_dragon.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_BARRAGE = reg("entity.cluster_dragon.barrage");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_SPIRAL = reg("entity.cluster_dragon.spiral");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_DOWNDRAFT = reg("entity.cluster_dragon.downdraft");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_TOWER_SWEEP = reg("entity.cluster_dragon.tower_sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_STORM = reg("entity.cluster_dragon.storm");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_LAST_BREATH = reg("entity.cluster_dragon.last_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_PHASE = reg("entity.cluster_dragon.phase");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUSTER_DRAGON_TOLL = reg("entity.cluster_dragon.toll");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_GROWL = reg("entity.wild_dragon.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_ROAR = reg("entity.wild_dragon.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_HURT = reg("entity.wild_dragon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_DEATH = reg("entity.wild_dragon.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_FLAP = reg("entity.wild_dragon.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_SHOOT = reg("entity.wild_dragon.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_DIVE = reg("entity.wild_dragon.dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_RAKE = reg("entity.wild_dragon.rake");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_SWEEP = reg("entity.wild_dragon.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DRAGON_PHASE = reg("entity.wild_dragon.phase");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOUNG_DRAGON_AMBIENT = reg("entity.young_dragon.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOUNG_DRAGON_FLAP = reg("entity.young_dragon.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOUNG_DRAGON_HURT = reg("entity.young_dragon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOUNG_DRAGON_DEATH = reg("entity.young_dragon.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOUNG_DRAGON_EAT = reg("entity.young_dragon.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_FLAP = reg("entity.wyrm_shadow.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_SWOOP = reg("entity.wyrm_shadow.swoop");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_SHADOW_BITE = reg("entity.wyrm_shadow.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_AMBIENT = reg("entity.threshold_keeper.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_AWAKEN = reg("entity.threshold_keeper.awaken");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_ATTACK = reg("entity.threshold_keeper.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_BREAK_CHAINS = reg("entity.threshold_keeper.break_chains");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_EYE_OPENS = reg("entity.threshold_keeper.eye_opens");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_PULL = reg("entity.threshold_keeper.pull");
    /** Its wind-up before the pull. */
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_COIL = reg("entity.threshold_keeper.coil");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_SWEEP = reg("entity.threshold_keeper.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_RAISE = reg("entity.threshold_keeper.raise");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_SLAM = reg("entity.threshold_keeper.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_GLARE = reg("entity.threshold_keeper.glare");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_GLARE_HIT = reg("entity.threshold_keeper.glare_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_KEEPER_GLARE_MISS = reg("entity.threshold_keeper.glare_miss");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_GLARE_HIT = reg("entity.shellward.glare_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLWARD_GLARE_MISS = reg("entity.shellward.glare_miss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUSTODIAN_STEP = reg("entity.custodian.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_AMBIENT = reg("entity.great_crab.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_HURT = reg("entity.great_crab.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_DEATH = reg("entity.great_crab.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_STEP = reg("entity.great_crab.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_WINDUP = reg("entity.great_crab.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_SLAM = reg("entity.great_crab.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_TUG = reg("entity.great_crab.tug");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_SWEEP = reg("entity.great_crab.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_SNAP = reg("entity.great_crab.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_THROW = reg("entity.great_crab.throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_DIG = reg("entity.great_crab.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_SMASH = reg("entity.great_crab.smash");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_TUCK = reg("entity.great_crab.tuck");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_ROLL = reg("entity.great_crab.roll");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_BOUNCE = reg("entity.great_crab.bounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_DIZZY = reg("entity.great_crab.dizzy");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_KNOCK = reg("entity.great_crab.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_CRACK = reg("entity.great_crab.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_CLANG = reg("entity.great_crab.clang");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_CRAB_ARRIVE = reg("entity.great_crab.arrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> GREAT_SHELL_MEND = reg("block.great_shell.mend");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_AMBIENT = reg("entity.the_gathered.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_HURT = reg("entity.the_gathered.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_DEATH = reg("entity.the_gathered.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_STEP = reg("entity.the_gathered.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_DRAW = reg("entity.the_gathered.draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_REACH = reg("entity.the_gathered.reach");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_SLAP = reg("entity.the_gathered.slap");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_POUND = reg("entity.the_gathered.pound");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_HUSH = reg("entity.the_gathered.hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_HEART = reg("entity.the_gathered.heart");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_SLUMP = reg("entity.the_gathered.slump");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_FALL = reg("entity.the_gathered.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_SCREAM = reg("entity.the_gathered.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_HAND = reg("entity.the_gathered.hand");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_CLOSE = reg("entity.the_gathered.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_SINK = reg("entity.the_gathered.sink");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_UNDER = reg("entity.the_gathered.under");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_RISE = reg("entity.the_gathered.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_BITE = reg("entity.the_gathered.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_LOSE = reg("entity.the_gathered.lose");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_HAUL = reg("entity.the_gathered.haul");
    public static final DeferredHolder<SoundEvent, SoundEvent> THE_GATHERED_SEEK = reg("entity.the_gathered.seek");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERED_HEART_BEAT = reg("block.gathered_heart.beat");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERED_HEART_TAKE = reg("block.gathered_heart.take");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERED_HEART_GIVE = reg("block.gathered_heart.give");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_AMBIENT = reg("entity.true_wyrm.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_HURT = reg("entity.true_wyrm.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_DEATH = reg("entity.true_wyrm.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_ROAR = reg("entity.true_wyrm.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_ANSWER = reg("entity.true_wyrm.answer");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_SWALLOW = reg("entity.true_wyrm.swallow");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_SNAP = reg("entity.true_wyrm.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_RUSH = reg("entity.true_wyrm.rush");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_INHALE = reg("entity.true_wyrm.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_BLAST = reg("entity.true_wyrm.blast");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_RATTLE = reg("entity.true_wyrm.rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_ROLL = reg("entity.true_wyrm.roll");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_WRITHE = reg("entity.true_wyrm.writhe");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_DIM = reg("entity.true_wyrm.dim");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_COIL = reg("entity.true_wyrm.coil");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_DIVE = reg("entity.true_wyrm.dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUE_WYRM_STEP = reg("entity.true_wyrm.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_STAR_HUM = reg("block.wyrm_star.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_STAR_LIFT = reg("block.wyrm_star.lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> WYRM_STAR_LEAVE = reg("block.wyrm_star.leave");
    /** The beam in a tower's shaft sets off with a rider ({@link io.github.rowena151.endoverhaul.gravity.Shaft}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHAFT_RIDE = reg("block.upfall.shaft");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_JUMP = reg("entity.tear_frog.jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_TONGUE = reg("entity.tear_frog.tongue");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_FROG_EAT = reg("entity.tear_frog.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR_CUBE_ATTACK = reg("entity.tear_cube.attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_STEP = reg("entity.shellless_shulker.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHULKER_SNAP = reg("entity.shellless_shulker.shell_snap"), ENDERMAN_HURL = reg("entity.stilled.hurl");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_LODGE = reg("entity.shellless_shulker.lodge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELLLESS_SHULKER_LEAVE = reg("entity.shellless_shulker.leave");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_AMBIENT = reg("entity.end_brewer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_STEP = reg("entity.end_brewer.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_DRINK = reg("entity.end_brewer.drink");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_START = reg("entity.end_brewer.start");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_READY = reg("entity.end_brewer.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_GIVE = reg("entity.end_brewer.give");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_REFUSE = reg("entity.end_brewer.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_SWELL = reg("entity.end_brewer.swell");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_BUD = reg("entity.end_brewer.bud");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPLASH_CLUMP_THROW = reg("item.potion_clump.throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_FILL = reg("entity.end_brewer.fill");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_OVERFILL = reg("entity.end_brewer.overfill");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_FUSE = reg("entity.end_brewer.fuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_BREWER_BURST = reg("entity.end_brewer.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_GULP = reg("entity.ingestor.gulp");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_POUR = reg("entity.ingestor.pour");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_GROW = reg("entity.ingestor.grow");
    public static final DeferredHolder<SoundEvent, SoundEvent> INGESTOR_SHRINK = reg("entity.ingestor.shrink");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DRIFTER_EAT = reg("entity.void_drifter.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_EXHALE = reg("entity.breath_grazer.exhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_CALL = reg("entity.breath_grazer.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_SWELL = reg("entity.breath_grazer.swell");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_INHALE = reg("entity.breath_grazer.inhale");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_GULP = reg("entity.breath_grazer.gulp");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_GRAZER_CHOKE = reg("entity.breath_grazer.choke");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTER_STEP = reg("entity.scutter.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTER_DIG = reg("entity.scutter.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARDMOLE_STEP = reg("entity.shardmole.step");

    // The variants (variant/Voice plays them wherever the parent's code asks for the parent's).
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_AMBIENT = reg("entity.gale_scutter.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_HURT = reg("entity.gale_scutter.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_DEATH = reg("entity.gale_scutter.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_CURL = reg("entity.gale_scutter.curl");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_STEP = reg("entity.gale_scutter.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_DIG = reg("entity.gale_scutter.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALE_SCUTTER_GUST = reg("entity.gale_scutter.gust");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_AMBIENT = reg("entity.hushed_scutter.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_HURT = reg("entity.hushed_scutter.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_DEATH = reg("entity.hushed_scutter.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_CURL = reg("entity.hushed_scutter.curl");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_STEP = reg("entity.hushed_scutter.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_DIG = reg("entity.hushed_scutter.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_SCUTTER_ALARM = reg("entity.hushed_scutter.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_AMBIENT = reg("entity.storm_shardmole.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_HURT = reg("entity.storm_shardmole.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_SQUEAK = reg("entity.storm_shardmole.squeak");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_DEATH = reg("entity.storm_shardmole.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_BURROW = reg("entity.storm_shardmole.burrow");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_EMERGE = reg("entity.storm_shardmole.emerge");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_STEP = reg("entity.storm_shardmole.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_CHARGE = reg("entity.storm_shardmole.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_SHOCK = reg("entity.storm_shardmole.shock");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_SHARDMOLE_SHED = reg("entity.storm_shardmole.shed");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_AMBIENT = reg("entity.eggshell_knucklebone.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_HURT = reg("entity.eggshell_knucklebone.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_YELP = reg("entity.eggshell_knucklebone.yelp");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_DEATH = reg("entity.eggshell_knucklebone.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_STEP = reg("entity.eggshell_knucklebone.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_HIDE = reg("entity.eggshell_knucklebone.hide");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_OUT = reg("entity.eggshell_knucklebone.out");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_CLACK = reg("entity.eggshell_knucklebone.clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_WINDUP = reg("entity.eggshell_knucklebone.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_PINCH = reg("entity.eggshell_knucklebone.pinch");
    public static final DeferredHolder<SoundEvent, SoundEvent> EGGSHELL_KNUCKLEBONE_MOVE = reg("entity.eggshell_knucklebone.move");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_AMBIENT = reg("entity.hushed_peeled.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_SCREAM = reg("entity.hushed_peeled.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_HURT = reg("entity.hushed_peeled.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_DEATH = reg("entity.hushed_peeled.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_STEP = reg("entity.hushed_peeled.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_WINDUP = reg("entity.hushed_peeled.windup");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_SWIPE = reg("entity.hushed_peeled.swipe");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_STRETCH = reg("entity.hushed_peeled.stretch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUSHED_PEELED_WHIP = reg("entity.hushed_peeled.whip");


    // What devices, gates, wells and items do (2026-12-22, scripts/world-sounds.py).
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_CRYSTAL_TURN = reg("item.gravity_crystal.turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_CRYSTAL_RELEASE = reg("item.gravity_crystal.release");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_CATCH = reg("sky.catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_GUST = reg("sky.gust");
    /** The Moult (docs/22): a skin slipped off, an empty one falling in, a dragon rubbing off its own. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SECOND_SKIN_SLIP = reg("item.second_skin.slip"), SECOND_SKIN_SAG = reg("item.second_skin.sag"),
            SKY_DRAGON_MOULT = reg("entity.sky_dragon.moult");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKY_STAR = reg("sky.star");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATHBLOOM_GIVE = reg("block.breathbloom.give");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_ANSWER = reg("block.well.answer");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_TOTEM_HUM = reg("first.totem.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_TOTEM_END = reg("first.totem.end");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_LIQUID_SPILL = reg("block.first_liquid.spill");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_STIR = reg("block.well.stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_BLESS = reg("first.bless");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_GROW = reg("block.chorus.grow");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRST_MEND = reg("first.mend");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_RING = reg("block.crystal.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_SLIP = reg("void.slip");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_WITHER = reg("block.chorus.wither");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHORUS_PICK = reg("block.chorus.pick");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_HUM = reg("block.crystal.hum");
    /** One struck note, always the same height, so its pitch can carry a tune (under/CrystalChoir). */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRYSTAL_NOTE = reg("block.crystal.note");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOARD_CRYSTAL_FORM = reg("block.hoard_crystal.form");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENDER_RELAY_CLOSE = reg("block.ender_relay.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENDER_RELAY_OPEN = reg("block.ender_relay.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> LATTICE_COLD = reg("lattice.cold");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEST_HARVEST = reg("block.nest.harvest");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOTH_ROOST_SCATTER = reg("block.moth_roost.scatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOTH_COCOON_SPIN = reg("block.moth_cocoon.spin");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOTH_COCOON_OPEN = reg("block.moth_cocoon.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOTH_COCOON_TAKE = reg("block.moth_cocoon.take");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAIN_ANCHOR_FIRE = reg("block.chain_anchor.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAIN_ANCHOR_READY = reg("block.chain_anchor.ready");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAIN_RATTLE = reg("block.chain.rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAIN_SNAP = reg("block.chain.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_OPEN = reg("block.vault.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_REFUSE = reg("block.vault.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> VAULT_GIVE = reg("block.vault.give");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPORE_CLUMP_SQUASH = reg("item.spore_clump.squash");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_ANCHOR_SET = reg("block.end_anchor.set");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_ANCHOR_CHARGE = reg("block.end_anchor.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_ANCHOR_AMBIENT = reg("block.end_anchor.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_ANCHOR_DEPLETE = reg("block.end_anchor.deplete");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_ANCHOR_CHARGE = reg("block.void_anchor.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_ANCHOR_CATCH = reg("block.void_anchor.catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_FRAME_LIGHT = reg("block.threshold_frame.light");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPORE_PUFF_BURST = reg("block.spore_puff.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TUNE = reg("rift.tune");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_WAKE = reg("rift.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRIFTING_EYE_FLY = reg("item.drifting_eye.fly");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWINGLINE_CATCH = reg("item.swingline.catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWINGLINE_REEL = reg("item.swingline.reel");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWINGLINE_THROW = reg("item.swingline.throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEAR_CHAIN_REEL = reg("item.gear_chain.reel");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAINED_ARROW_HOLD = reg("item.chained_arrow.hold");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_REBOUND = reg("item.shield.rebound");
    // enhancements (2026-12-23)
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_HANG = reg("item.enhancement.hang");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_LOOSE = reg("item.enhancement.loose");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_UPFALL = reg("item.enhancement.upfall");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_AIR_JUMP = reg("item.enhancement.air_jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_HUSH = reg("item.enhancement.hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_TAKE = reg("item.enhancement.take");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_WORK = reg("item.enhancement.work");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_KNOCK = reg("item.enhancement.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_PINNED = reg("item.enhancement.pinned");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENHANCE_CHARGED = reg("item.enhancement.charged");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_HORN_BLOW = reg("item.breath_horn.blow");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_HORN_EMPTY = reg("item.breath_horn.empty");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLINGSHOT_DRAW = reg("item.slingshot.draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLINGSHOT_SHOOT = reg("item.slingshot.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLINGSHOT_HIT = reg("item.slingshot.hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLINGSHOT_LOAD = reg("item.slingshot.load");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHULKER_BULLET_SEEK = reg("item.shulker_bullet.seek");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHULKER_BULLET_HIT = reg("item.shulker_bullet.hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHULKER_BULLET_BREAK = reg("item.shulker_bullet.break");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_LIFT_OPEN = reg("block.shell_lift.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_LIFT_CLOSE = reg("block.shell_lift.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_LIFT_LIFT = reg("block.shell_lift.lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_MOTE_BURST = reg("item.void_mote.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_MOTE_RELEASE = reg("item.void_mote.release");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_BIND = reg("block.altar.bind");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTVEIN_PULSE = reg("block.heartvein.pulse");
    /** A Brood Heart, once a beat. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BROOD_HEART_BEAT = reg("block.brood_heart.beat");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEATHER_STRIKE = reg("weather.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAZARD_ARM = reg("block.hazard.arm");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_ARRIVALS = reg("block.trial_core.arrivals");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_LEAD_DOWN = reg("block.trial_core.lead_down");
    public static final DeferredHolder<SoundEvent, SoundEvent> END_ANCHOR_MOTE = reg("block.end_anchor.mote");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORAL_WAKE = reg("block.domain_coral.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORAL_REFUSE = reg("block.domain_coral.refuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_FIZZLE = reg("void.fizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELF_CRYSTAL_RING = reg("block.shelf_crystal.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_KNOCK = reg("block.shell.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_SHED = reg("block.shell.shed");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRESHOLD_FRAME_EYE = reg("block.threshold_frame.eye");

    /** The pitch at which {@link #HAZARD_ARM}, a second long and rising, ends as a hit {@code warn} ticks away lands. */
    public static float armPitch(int warn) {
        return net.minecraft.util.Mth.clamp(20.0F / Math.max(1, warn), 0.5F, 2.0F);
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> HAZARD_LIFT = reg("block.hazard.lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAZARD_CRUMBLE = reg("block.hazard.crumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAZARD_SLAM = reg("block.hazard.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAZARD_GUST = reg("block.hazard.gust");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_WAKE_KEYED = reg("block.trial_core.wake_keyed");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_WAKE = reg("block.trial_core.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_TICK = reg("block.trial_core.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_CRYSTAL = reg("block.trial_core.crystal");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_WAVE = reg("block.trial_core.wave");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_CLEARED = reg("block.trial_core.cleared");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_CLOSE = reg("block.trial_core.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRIAL_CORE_SUMMON = reg("block.trial_core.summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERCHARGE_START = reg("item.overcharge.start");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERCHARGE_END = reg("item.overcharge.end");
    public static final DeferredHolder<SoundEvent, SoundEvent> LATTICE_RUSH = reg("lattice.rush");
    public static final DeferredHolder<SoundEvent, SoundEvent> LATTICE_TURN = reg("lattice.turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> LATTICE_LET_GO = reg("lattice.let_go");

    /** Chorus doors, trapdoors, gates, buttons and plates: a BlockSetType wants the sounds themselves, before registration. */
    public static final SoundEvent CHORUS_WOOD_OPEN = early("block.chorus_wood.open");
    public static final SoundEvent CHORUS_WOOD_CLOSE = early("block.chorus_wood.close");
    public static final SoundEvent CHORUS_WOOD_CLICK = early("block.chorus_wood.click");

    private static SoundEvent early(String name) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(EndOverhaul.id(name));
        SOUNDS.register(name, () -> event);
        return event;
    }

    /**
     * A block sound type of the mod's own: five events {@code block.<name>.break|step|place|hit|fall}, made
     * by scripts/block-sounds.py, so a resource pack can swap any of them.
     */
    private static SoundType blockSet(String name) {
        String p = "block." + name + ".";
        return new DeferredSoundType(1.0F, 1.0F, reg(p + "break"), reg(p + "step"), reg(p + "place"), reg(p + "hit"), reg(p + "fall"));
    }

    // T19: the new blocks' sound types.
    public static final SoundType VOID_SLATE = blockSet("void_slate");
    public static final SoundType MARROW_BONE = blockSet("marrow_bone");
    public static final SoundType BONE_PLUME = blockSet("bone_plume");
    public static final SoundType POLISHED_VOID_SLATE = blockSet("polished_void_slate");
    public static final SoundType VOID_SLATE_BRICKS = blockSet("void_slate_bricks");
    public static final SoundType VOID_SLATE_TILES = blockSet("void_slate_tiles");
    public static final SoundType CHORUS_LOAM = blockSet("chorus_loam");
    public static final SoundType SCORCHED_END_STONE = blockSet("scorched_end_stone");
    public static final SoundType BREATH_GEL = blockSet("breath_gel");
    public static final SoundType LIFT_PAD = blockSet("lift_pad");
    public static final SoundType SHELL_LIFT = blockSet("shell_lift");
    public static final SoundType PITH_JOINT = blockSet("pith_joint");
    public static final SoundType DRIFTVINE = blockSet("driftvine");
    public static final SoundType MOTE_LIGHT = blockSet("mote_light");
    public static final SoundType BREWER_CAGE = blockSet("brewer_cage");
    public static final SoundType SCALE_PILE = blockSet("scale_pile");
    public static final SoundType CHORUS_LITTER = blockSet("chorus_litter");
    public static final SoundType UNSTABLE_CHORUS = blockSet("unstable_chorus");

    // The other families (2026-12-22); BlockSounds says which block has which.
    public static final SoundType END_STONE = blockSet("end_stone");
    public static final SoundType END_STONE_BRICKS = blockSet("end_stone_bricks");
    public static final SoundType PINSTONE = blockSet("pinstone");
    public static final SoundType CRUMBLED_PURPUR = blockSet("crumbled_purpur");
    public static final SoundType FEN_SILT = blockSet("fen_silt");
    public static final SoundType FEN_ASH = blockSet("fen_ash");
    public static final SoundType VOID_MOSS = blockSet("void_moss");
    public static final SoundType SHELF_CRYSTAL = blockSet("shelf_crystal");
    public static final SoundType GRAVITY_CRYSTAL = blockSet("gravity_crystal");
    public static final SoundType HOARD_CRYSTAL = blockSet("hoard_crystal");
    public static final SoundType DRAGON_SLOUGH = blockSet("dragon_slough");
    public static final SoundType STORMGLASS = blockSet("stormglass");
    public static final SoundType LATTICE_GLASS = blockSet("lattice_glass");
    public static final SoundType VOID_FROGLIGHT = blockSet("void_froglight");
    public static final SoundType CHORUS_WOOD = blockSet("chorus_wood");
    public static final SoundType CHORUS_FRONDS = blockSet("chorus_fronds");
    public static final SoundType CHORUS_LITTER_BLOCK = blockSet("chorus_litter_block");
    public static final SoundType CHORUS_LITTER_BRICKS = blockSet("chorus_litter_bricks");
    public static final SoundType GROVE_SPROUT = blockSet("grove_sprout");
    public static final SoundType CHORUS_NEST = blockSet("chorus_nest");
    public static final SoundType DUSKCAP = blockSet("duskcap");
    public static final SoundType HEARTVEIN = blockSet("heartvein");
    public static final SoundType BREATHBLOOM = blockSet("breathbloom");
    public static final SoundType DOMAIN_CORAL = blockSet("domain_coral");
    public static final SoundType BLEACHED_CORAL = blockSet("bleached_coral");
    public static final SoundType SILK = blockSet("silk");
    public static final SoundType END_CHAIN = blockSet("end_chain");
    public static final SoundType TRIAL_VAULT = blockSet("trial_vault");
    public static final SoundType RIFT_GATE = blockSet("rift_gate");
    public static final SoundType WELL_SCULK = blockSet("well_sculk");
    public static final SoundType ALTAR = blockSet("altar");
    public static final SoundType WYRM_EGG = blockSet("wyrm_egg");

    // Shelf Crystal buds: the crystal's own sounds, smaller and higher the younger they are.
    public static final SoundType LARGE_SHELF_CRYSTAL_BUD = pitched(SHELF_CRYSTAL, 0.9F, 1.12F);
    public static final SoundType MEDIUM_SHELF_CRYSTAL_BUD = pitched(SHELF_CRYSTAL, 0.8F, 1.25F);
    public static final SoundType SMALL_SHELF_CRYSTAL_BUD = pitched(SHELF_CRYSTAL, 0.7F, 1.4F);

    private static SoundType pitched(SoundType of, float volume, float pitch) {
        return new DeferredSoundType(volume, pitch, of::getBreakSound, of::getStepSound, of::getPlaceSound, of::getHitSound, of::getFallSound);
    }

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
        BlockSounds.register(bus);
    }
}
