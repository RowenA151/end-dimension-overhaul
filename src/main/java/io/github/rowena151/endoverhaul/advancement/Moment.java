package io.github.rowena151.endoverhaul.advancement;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Things that happen to a player in the End that no vanilla trigger sees, each fired server-side by the code that makes
 * it happen ({@link EndMomentTrigger}, criterion {@code "trigger": "endoverhaul:end_moment", "conditions": {"moment": ...}}).
 * An advancement naming an unknown moment fails to load, so a typo shows up in the load test, not in play.
 */
public enum Moment implements StringRepresentable {
    /** Entered a living dragon's domain. */
    DOMAIN_ENTERED("domain_entered"),
    /** Dragged out of the sky by a Chain Post. */
    GROUNDED("grounded"),
    /** Left a living dragon's domain (not the domain dying round them). */
    THE_AIR_CLEARS("the_air_clears"),
    /** Filled a bottle from an open Breathbloom or a breath storm's cloud. */
    BREATH_BOTTLED("breath_bottled"),
    /** Opened the Eyrie Vault. */
    THE_SPIRES_HOARD("the_spires_hoard"),
    /** Led a Puffwisp on a lead. */
    LIGHTER_THAN_AIR("lighter_than_air"),
    /** Slew a cluster's own dragon (not a wild one). */
    DOMAIN_DRAGON_SLAIN("domain_dragon_slain"),
    /** Slew a wild dragon. */
    WILD_DRAGON_SLAIN("wild_dragon_slain"),
    /** Stepped through a Rift Gate to its partner. */
    RIFT_TRAVEL("rift_travel"),
    /** Put something into an Ender Relay. */
    RELAY_DEPOSIT("relay_deposit"),
    /** Poured XP into End Stone until it set as a Hoard Crystal. */
    HOARD_MADE("hoard_made"),
    /** Led a Peeled to a living village's well. */
    PEELED_RETURNED("peeled_returned"),
    /** Killed an Aberrant the First could see. */
    ABERRANT_LAID_TO_REST("aberrant_laid_to_rest"),
    /** Sounded a goat horn a well heard. */
    WELL_HORN("well_horn"),
    /** Broke a stone in which the Onlookers kept XP. */
    ONLOOKER_STONE("onlooker_stone"),
    /** Fed a young dragon its food by hand. */
    YOUNG_DRAGON_FED("young_dragon_fed"),
    /** Fed Breath Gel to a tended Wyrm (one hatched from an egg a player set down) and it shed for it. */
    TENDED_WYRM_FED("tended_wyrm_fed"),
    /** Set (or steeped) a Hoard Crystal touching a placed Drift Crystal or a Lift Pad, to feed it as a battery. */
    HOARD_BATTERY("hoard_battery"),
    /** Was within a player-placed Drift Crystal's field when it paid for a Shelf Crystal Bud to grow. */
    HOME_FIELD_BUD("home_field_bud"),
    /** A Scutter they fed Chorus Fruit dug up a find. */
    SCUTTER_DIG("scutter_dig"),
    /** A Knucklebone moved into a house they gave it. */
    KNUCKLEBONE_MOVED("knucklebone_moved"),
    /** Sank into a First well's liquid and was carried through the Lattice (first.WellSink). */
    WELL_ENTERED("well_entered"),
    /** Handed a Wellkeeper the whole of what its well asked that day (first.WellAskOffer). */
    WELL_ASK_ANSWERED("well_ask_answered"),
    /** Broke a wild Wyrm Egg on a brood rock in the sky, and drew its Wyrms. */
    BROOD_ROBBED("brood_robbed"),
    /** Touched a Fixed Star, so the Lattice shows it to them from anywhere. */
    FIXED_STAR_TOUCHED("fixed_star_touched"),
    /** Fought in a dungeon's trial that was cleared, and was owed its vault. */
    TRIAL_CLEARED("trial_cleared"),
    /** Took the chains off a satellite's gate to the Eyrie with a Threshold Key. */
    GATE_UNCHAINED("gate_unchained"),
    /** Glided a long way along a Skyray flyway without leaving it (migration.Migrations). */
    FLYWAY_RIDDEN("flyway_ridden"),
    /** Slipped out of a Second Skin and a hunter went for it. */
    SKIN_LEFT("skin_left"),
    /** Took the Elytra out of an open Moth Cocoon. */
    WINGS_TAKEN("wings_taken"),
    /** Caught a star of a Starfall before it came down (starfall.FallingStar). */
    STAR_CAUGHT("star_caught"),
    /** Rang enough of a Crystal Hollow's giant crystals that its Choir Tree sang (under.CrystalChoir). */
    CHOIR_SUNG("choir_sung"),
    /** Was by when a Chime Warren's tune was played on its bars, and the wall came down (dungeon.WarrenTune). */
    WARREN_PLAYED("warren_played"),
    /** Followed Chorus Moths to a cave with a light in hand (under.MothLead). */
    MOTHS_FOLLOWED("moths_followed"),
    /** Stopped every vent of a Deep Breach, and was near when it blew (under.BreachBreath). */
    BREACH_BLOWN("breach_blown"),
    /** Had one of the End's creatures kill another in a fight they brought about (fray.Frays). */
    FRAY_WON("fray_won"),
    /** Shot an Endermite or Silverfish onto a mob, and it took hold (sling.SlungMob). */
    MITE_SLUNG("mite_slung");

    public static final Codec<Moment> CODEC = StringRepresentable.fromEnum(Moment::values);

    private final String name;

    Moment(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
