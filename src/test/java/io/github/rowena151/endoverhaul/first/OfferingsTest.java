package io.github.rowena151.endoverhaul.first;

import static io.github.rowena151.endoverhaul.first.Offerings.Response.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OfferingsTest {
    private static final Offerings.Params P = Offerings.Params.DEFAULT;

    @Test
    void theTableHoldsWithNeutralGenerosity() {
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:ancient_debris", 0.9, 0.9, 0, true, P));
        assertEquals(LOCATOR, Offerings.respond("minecraft:ancient_debris", 0.9, 0.1, 0, true, P));
        assertEquals(THREE_FIRST_LIQUID, Offerings.respond("minecraft:nether_star", 0.9, 0.9, 0, true, P));
        assertEquals(FRAGMENT, Offerings.respond("minecraft:netherite_scrap", 0.9, 0.9, 0, true, P));
        assertEquals(SEALED_FIRST_LIQUID, Offerings.respond("minecraft:heart_of_the_sea", 0.9, 0.9, 0, true, P));
        assertEquals(NOTHING, Offerings.respond("minecraft:experience_bottle", 0.9, 0.3, 0, true, P));
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:experience_bottle", 0.9, 0.2, 0, true, P));
        assertEquals(MOURN, Offerings.respond("minecraft:echo_shard", 0.0, 0.0, 1, true, P));
    }

    @Test
    void noEnergyOrNoFirstFloatsBack() {
        assertEquals(FLOAT_BACK, Offerings.respond("minecraft:dirt", 0.9, 0.9, 1, true, P));
        assertEquals(FLOAT_BACK, Offerings.respond("minecraft:nether_star", 0.9, 0.9, 1, false, P));
    }

    @Test
    void generosityShiftsTowardTheRarerAnswerAndAwayFromNothing() {
        // A roll just over the base chance gives the rarer answer only when the First are generous.
        assertEquals(FRAGMENT, Offerings.respond("minecraft:wither_skeleton_skull", 0.9, 0.25, 0, true, P));
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:wither_skeleton_skull", 0.9, 0.25, 1, true, P));
        assertEquals(NOTHING, Offerings.respond("minecraft:nether_star", 0.06, 0.9, -1, true, P));
        assertEquals(THREE_FIRST_LIQUID, Offerings.respond("minecraft:nether_star", 0.03, 0.9, 1, true, P));
    }

    @Test
    void theEndsOwnRichesHaveRowsOfTheirOwn() {
        var e = Offerings.EndOdds.DEFAULT;
        assertEquals(FRAGMENT, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.9, 0, true, P, e));
        assertEquals(TRINKET, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.05, 0, true, P, e));
        assertEquals(THREE_FIRST_LIQUID, Offerings.respond("endoverhaul:hoard_crystal", 0.9, 0.9, 0, true, P, e));
        assertEquals(SEALED_FIRST_LIQUID, Offerings.respond("endoverhaul:hoard_crystal", 0.9, 0.2, 0, true, P, e));
        assertEquals(MOTE, Offerings.respond("endoverhaul:shelf_crystal_cluster", 0.9, 0.9, 0, true, P, e));
        assertEquals(LOCATOR, Offerings.respond("endoverhaul:shelf_crystal_cluster", 0.9, 0.1, 0, true, P, e));
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:end_crystal", 0.9, 0.9, 0, true, P, e));
        assertEquals(NOTHING, Offerings.respond("minecraft:ender_eye", 0.9, 0.9, 0, true, P, e));
        assertEquals(LOCATOR, Offerings.respond("minecraft:ender_eye", 0.9, 0.1, 0, true, P, e));
        // The odds are config: a scale that always brings a trinket.
        var always = new Offerings.EndOdds(1, 0, 0, 0, 0);
        assertEquals(TRINKET, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.99, 0, true, P, always));
        assertEquals(FLOAT_BACK, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.9, 0, false, P, e));
    }

    @Test
    void aSmallGiftIsNowAndThenAnsweredWithAMote() {
        assertEquals(MOTE, Offerings.small(0.01, 0.05));
        assertEquals(NOTHING, Offerings.small(0.5, 0.05));
        assertEquals(NOTHING, Offerings.small(0.0, 0.0));
    }

    @Test
    void aFragmentIsTakenForNothingButNowAndThenATrinket() {
        assertEquals(TRINKET, Offerings.fragment(0.01, 0.03));
        assertEquals(NOTHING, Offerings.fragment(0.03, 0.03));
        assertEquals(NOTHING, Offerings.fragment(0.0, 0.0));
        // It is not on the priced table: respond() would float it back.
        assertEquals(FLOAT_BACK, Offerings.respond("endoverhaul:architectural_fragment", 0.9, 0.9, 0, true, P));
    }

    @Test
    void anOldWellsFirstAreKinderAndNoOtherAge() {
        assertEquals(0.1, Offerings.ageGenerosity(io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.OLD, 0.1), 1e-9);
        assertEquals(0, Offerings.ageGenerosity(io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.COMMON, 0.1), 1e-9);
        assertEquals(0, Offerings.ageGenerosity(io.github.rowena151.endoverhaul.lattice.FirstWellSites.Age.BORDER, 0.1), 1e-9);
        // A kinder well tips a borderline roll to the rarer answer.
        double chance = Offerings.row("minecraft:end_crystal", P).chance();
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:end_crystal", 0.9, chance + 0.01, 0, true, P));
        assertEquals(SEALED_FIRST_LIQUID, Offerings.respond("minecraft:end_crystal", 0.9, chance + 0.01, 0.1, true, P));
    }
}
