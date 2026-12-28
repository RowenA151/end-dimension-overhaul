package io.github.rowena151.endoverhaul.first;

import static io.github.rowena151.endoverhaul.first.Offerings.Response.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OfferingsTest {
    private static final Offerings.Params P = Offerings.Params.DEFAULT;

    @Test
    void theTableHolds() {
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:ancient_debris", 0.9, 0.9, true, P));
        assertEquals(LOCATOR, Offerings.respond("minecraft:ancient_debris", 0.9, 0.1, true, P));
        assertEquals(THREE_FIRST_LIQUID, Offerings.respond("minecraft:nether_star", 0.9, 0.9, true, P));
        assertEquals(FRAGMENT, Offerings.respond("minecraft:netherite_scrap", 0.9, 0.9, true, P));
        assertEquals(SEALED_FIRST_LIQUID, Offerings.respond("minecraft:heart_of_the_sea", 0.9, 0.9, true, P));
        assertEquals(NOTHING, Offerings.respond("minecraft:experience_bottle", 0.9, 0.3, true, P));
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:experience_bottle", 0.9, 0.2, true, P));
        assertEquals(MOURN, Offerings.respond("minecraft:echo_shard", 0.0, 0.0, true, P));
    }

    @Test
    void noEnergyOrNoFirstFloatsBack() {
        assertEquals(FLOAT_BACK, Offerings.respond("minecraft:dirt", 0.9, 0.9, true, P));
        assertEquals(FLOAT_BACK, Offerings.respond("minecraft:nether_star", 0.9, 0.9, false, P));
    }

    @Test
    void theOddsAreTheOnesInTheTable() {
        assertEquals(FRAGMENT, Offerings.respond("minecraft:wither_skeleton_skull", 0.9, P.sometimes(), true, P));
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:wither_skeleton_skull", 0.9, P.sometimes() - 0.001, true, P));
        assertEquals(NOTHING, Offerings.respond("minecraft:nether_star", P.nothing() - 0.001, 0.9, true, P));
        assertEquals(THREE_FIRST_LIQUID, Offerings.respond("minecraft:nether_star", P.nothing(), 0.9, true, P));
    }

    @Test
    void theEndsOwnRichesHaveRowsOfTheirOwn() {
        var e = Offerings.EndOdds.DEFAULT;
        assertEquals(FRAGMENT, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.9, true, P, e));
        assertEquals(TRINKET, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.05, true, P, e));
        assertEquals(THREE_FIRST_LIQUID, Offerings.respond("endoverhaul:hoard_crystal", 0.9, 0.9, true, P, e));
        assertEquals(SEALED_FIRST_LIQUID, Offerings.respond("endoverhaul:hoard_crystal", 0.9, 0.2, true, P, e));
        assertEquals(MOTE, Offerings.respond("endoverhaul:shelf_crystal_cluster", 0.9, 0.9, true, P, e));
        assertEquals(LOCATOR, Offerings.respond("endoverhaul:shelf_crystal_cluster", 0.9, 0.1, true, P, e));
        assertEquals(FIRST_LIQUID, Offerings.respond("minecraft:end_crystal", 0.9, 0.9, true, P, e));
        assertEquals(NOTHING, Offerings.respond("minecraft:ender_eye", 0.9, 0.9, true, P, e));
        assertEquals(LOCATOR, Offerings.respond("minecraft:ender_eye", 0.9, 0.1, true, P, e));
        // The odds are config: a scale that always brings a trinket.
        var always = new Offerings.EndOdds(1, 0, 0, 0, 0);
        assertEquals(TRINKET, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.99, true, P, always));
        assertEquals(FLOAT_BACK, Offerings.respond("endoverhaul:dragon_scale", 0.9, 0.9, false, P, e));
    }

    @Test
    void whatTheWellPaysNothingForFloatsBack() {
        for (String id : new String[] {"endoverhaul:architectural_fragment", "endoverhaul:wyrm_scale", "endoverhaul:breath_gel", "endoverhaul:bleached_domain_coral"})
            assertEquals(FLOAT_BACK, Offerings.respond(id, 0.9, 0.9, true, P), id);
    }
}
