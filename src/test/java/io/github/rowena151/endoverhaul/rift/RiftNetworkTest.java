package io.github.rowena151.endoverhaul.rift;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.rift.RiftNetwork.Loose;
import io.github.rowena151.endoverhaul.rift.RiftNetwork.Place;
import io.github.rowena151.endoverhaul.rift.RiftNetwork.Refusal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RiftNetworkTest {
    private static final String OW = "minecraft:overworld", NETHER = "minecraft:the_nether";
    private static final Place A = new Place(RiftNetwork.END, 0, 60, 0), B = new Place(RiftNetwork.END, 4000, 60, 0);

    private static UUID id(int n) {
        return new UUID(0, n);
    }

    @Test
    void placeMineCarryAndNoDupes() {
        RiftNetwork n = new RiftNetwork(6);
        Loose tether = n.create(id(1), A);
        assertEquals(1, tether.side());
        assertEquals(Refusal.PARTNER_MISSING, n.canTravel(id(1), 0));
        assertTrue(n.place(tether, B).ok());
        assertEquals(Refusal.NONE, n.canTravel(id(1), 0));
        assertEquals(Refusal.NONE, n.canTravel(id(1), 1));
        // A copy of the same Tether cannot place the side again.
        assertEquals(Refusal.ALREADY_PLACED, n.place(tether, new Place(RiftNetwork.END, 9, 9, 9)).refusal());
        // Mine side 1: it becomes loose again and can be carried and placed elsewhere.
        Loose carried = n.mine(id(1), 1).value();
        assertNotNull(carried);
        assertEquals(Refusal.PARTNER_MISSING, n.canTravel(id(1), 0));
        assertTrue(n.place(carried, new Place(RiftNetwork.END, 100, 60, 100)).ok());
        assertEquals(1, n.pair(id(1)).orElseThrow().half(1).moves(), "second placement of a side is one move");
    }

    @Test
    void theFirstMendAPlacedHalfOneMoveAtATime() {
        RiftNetwork n = new RiftNetwork(6);
        Loose tether = n.create(id(40), A);
        assertNull(n.mendPlaced(id(40), 1), "a loose half is not mended in place");
        assertTrue(n.place(tether, B).ok());
        assertNull(n.mendPlaced(id(40), 1), "an unworn half needs no mending");
        Loose carried = n.mine(id(40), 1).value();
        assertTrue(n.place(carried, new Place(RiftNetwork.END, 50, 60, 50)).ok());
        carried = n.mine(id(40), 1).value();
        assertTrue(n.place(carried, new Place(RiftNetwork.END, 60, 60, 50)).ok());
        assertEquals(2, n.pair(id(40)).orElseThrow().half(1).moves());
        assertEquals(1, n.mendPlaced(id(40), 1));
        assertEquals(0, n.mendPlaced(id(40), 1));
        assertNull(n.mendPlaced(id(40), 1));
        assertNull(n.mendPlaced(id(41), 0), "no such pair");
    }

    @Test
    void recallSeversOlderTethers() {
        RiftNetwork n = new RiftNetwork(6);
        Loose stolen = n.create(id(2), A);
        Loose fresh = n.recall(id(2), 0).value();
        assertNotNull(fresh);
        assertEquals(Refusal.SEVERED, n.check(stolen));
        assertEquals(Refusal.SEVERED, n.place(stolen, B).refusal());
        assertTrue(n.place(fresh, B).ok());
        assertEquals(Refusal.PARTNER_PLACED, n.recall(id(2), 0).refusal(), "no recall while the partner is placed");
    }

    @Test
    void recallIsNotAMove() {
        RiftNetwork n = new RiftNetwork(6);
        n.create(id(3), A);
        Loose t = n.recall(id(3), 0).value();
        t = n.recall(id(3), 0).value();
        assertTrue(n.place(t, B).ok());
        assertEquals(0, n.pair(id(3)).orElseThrow().half(1).moves());
    }

    @Test
    void sixthMoveCracksSeventhBreaksAltarRepairs() {
        RiftNetwork n = new RiftNetwork(6);
        Loose t = n.create(id(4), A);
        assertTrue(n.place(t, B).ok()); // first placement: no move
        for (int move = 1; move <= 6; move++) {
            t = n.mine(id(4), 1).value();
            assertFalse(t.broken(), "broke early at move " + move);
            assertTrue(n.place(t, B).ok());
            assertEquals(move, n.pair(id(4)).orElseThrow().half(1).moves());
        }
        assertEquals(3, n.crackStage(6), "sixth move: last crack stage");
        assertEquals(1, n.crackStage(2));
        assertEquals(0, n.crackStage(1));
        Loose broken = n.mine(id(4), 1).value();
        assertTrue(broken.broken(), "seventh move breaks it");
        assertEquals(Refusal.BROKEN, n.place(broken, B).refusal());
        Loose repaired = n.repair(broken).value();
        assertFalse(repaired.broken());
        assertEquals(0, repaired.moves());
        assertTrue(n.place(repaired, B).ok());
    }

    @Test
    void tuningDecidesWhichDimensionsAPairReaches() {
        RiftNetwork n = new RiftNetwork(6);
        Loose t = n.create(id(5), new Place(OW, 10, 70, 10));
        assertTrue(n.place(t, B).ok());
        assertEquals(Refusal.NOT_TUNED, n.canTravel(id(5), 0), "untuned pairs work only in the End");
        n.tune(id(5), NETHER);
        assertEquals(Refusal.NOT_TUNED, n.canTravel(id(5), 0));
        n.tune(id(5), OW);
        assertEquals(Refusal.NONE, n.canTravel(id(5), 0), "base-to-Eyrie link with Overworld tuning");
        assertEquals(Refusal.NONE, n.canTravel(id(5), 1));
    }

    @Test
    void latticePairsAreChainedOnlyOnTheEyrieSideUntilKeyed() {
        RiftNetwork n = new RiftNetwork(6);
        n.ensureLattice(id(6), "0,0,2");
        n.notePlaced(id(6), 0, A);
        n.notePlaced(id(6), 1, B);
        // The satellite half carries a keyless traveller out to the Eyrie; only the dragon's side is locked.
        assertEquals(Refusal.NONE, n.canTravel(id(6), RiftNetwork.SATELLITE_SIDE));
        assertEquals(Refusal.CHAINED, n.canTravel(id(6), RiftNetwork.EYRIE_SIDE));
        assertFalse(n.pair(id(6)).orElseThrow().lockedFrom(RiftNetwork.SATELLITE_SIDE));
        assertTrue(n.pair(id(6)).orElseThrow().lockedFrom(RiftNetwork.EYRIE_SIDE));
        // Neither half can be taken up while the link is chained, and the outbound crossing alone never makes it permanent.
        assertEquals(Refusal.CHAINED, n.mine(id(6), 0).refusal());
        assertEquals(Refusal.CHAINED, n.mine(id(6), 1).refusal());
        n.noteTravel(id(6), 0);
        assertFalse(n.pair(id(6)).orElseThrow().permanent());
        assertTrue(n.unchain(id(6)));
        assertEquals(Refusal.NONE, n.canTravel(id(6), 0));
        assertEquals(Refusal.NONE, n.canTravel(id(6), 1));
        n.noteTravel(id(6), 1);
        assertTrue(n.pair(id(6)).orElseThrow().permanent());
    }

    @Test
    void theArrivalRoomSealHoldsOnlyAChainedLinksSatelliteHalfUntilAPortalKey() {
        RiftNetwork n = new RiftNetwork(6);
        n.ensureLattice(id(8), "0,0,3");
        RiftNetwork.Pair p = n.pair(id(8)).orElseThrow();
        assertTrue(p.sealedOut(RiftNetwork.SATELLITE_SIDE));
        assertFalse(p.sealedOut(RiftNetwork.EYRIE_SIDE));
        assertTrue(n.openWithPortalKey(id(8)));
        assertFalse(p.sealedOut(RiftNetwork.SATELLITE_SIDE));
        assertFalse(n.openWithPortalKey(id(8)), "a second key opens nothing");
        assertTrue(p.chained(), "the portal key leaves the dragon's chains");
        // Lit once (the dragon's death or a Trial Key): a resummon never seals it again.
        n.ensureLattice(id(9), "0,0,4");
        assertTrue(n.unchain(id(9)));
        assertTrue(n.chain(id(9)));
        assertFalse(n.pair(id(9)).orElseThrow().sealedOut(RiftNetwork.SATELLITE_SIDE));
    }

    @Test
    void aChainedPairThatIsNoLatticeLinkIsLockedBothWays() {
        RiftNetwork n = new RiftNetwork(6);
        Loose t = n.create(id(7), A);
        n.place(t, B);
        RiftNetwork.restorePair(n.pair(id(7)).orElseThrow(), 0, RiftNetwork.END, true, false, false, null, false, false);
        assertEquals(Refusal.CHAINED, n.canTravel(id(7), 0));
        assertEquals(Refusal.CHAINED, n.canTravel(id(7), 1));
    }

    @Test
    void resummonRechainsOnlyUntravelledUntakenLatticeLinks() {
        RiftNetwork n = new RiftNetwork(6);
        // one way only: re-chains
        n.ensureLattice(id(20), "0,0,1");
        n.unchain(id(20));
        n.noteTravel(id(20), 0);
        assertTrue(n.chain(id(20)));
        assertFalse(n.chain(id(20)), "already chained");
        assertTrue(n.pair(id(20)).orElseThrow().chained());
        // both ways: permanent
        n.ensureLattice(id(21), "0,0,2");
        n.unchain(id(21));
        n.noteTravel(id(21), 0);
        n.noteTravel(id(21), 1);
        assertFalse(n.chain(id(21)));
        // a half taken up by a player: theirs now
        n.ensureLattice(id(22), "0,0,3");
        n.notePlaced(id(22), 0, A);
        n.unchain(id(22));
        assertTrue(n.mine(id(22), 0).ok());
        assertFalse(n.chain(id(22)));
        // a player's own pair never chains
        n.create(id(23), A);
        assertFalse(n.chain(id(23)));
        // a link lit with a Trial Key keeps the key's reward
        n.ensureLattice(id(24), "0,0,4");
        assertTrue(n.unlockWithKey(id(24)));
        assertFalse(n.chain(id(24)));
        // unknown, or still chained as generated
        assertFalse(n.chain(id(99)));
        n.ensureLattice(id(25), "0,0,5");
        assertFalse(n.chain(id(25)));
        // mined and put back: still the player's
        n.ensureLattice(id(26), "0,0,6");
        n.notePlaced(id(26), 1, B);
        n.unchain(id(26));
        Loose l = n.mine(id(26), 1).value();
        assertTrue(n.place(l, B).ok());
        assertFalse(n.chain(id(26)));
    }

    @Test
    void anExtraGateSleepsUntilItsFarEndIsReached() {
        RiftNetwork n = new RiftNetwork(6);
        RiftNetwork.Pair p = n.ensureExtra(id(60), "0,0,1,1", true);
        n.notePlaced(id(60), 0, A);
        assertTrue(p.asleep());
        assertEquals(RiftNetwork.Refusal.ASLEEP, n.mine(id(60), 0).refusal(), "its near half can't be carried off");
        assertEquals(RiftNetwork.Refusal.ASLEEP, n.recall(id(60), 0).refusal());
        assertTrue(n.missing(id(60), 0).stream().anyMatch(m -> m.need() == RiftNetwork.Need.ASLEEP));
        n.notePlaced(id(60), 1, B);
        assertEquals(RiftNetwork.Refusal.ASLEEP, n.canTravel(id(60), 0));
        assertEquals(RiftNetwork.Refusal.NONE, n.canTravel(id(60), 1), "somebody at the far end may go");
        assertTrue(n.wake(id(60)));
        assertFalse(n.wake(id(60)), "only once");
        assertEquals(RiftNetwork.Refusal.NONE, n.canTravel(id(60), 0));
        // Taking the far half wakes another: whoever holds it has been there.
        RiftNetwork.Pair q = n.ensureExtra(id(61), "0,0,1,2", true);
        n.notePlaced(id(61), 1, B);
        assertEquals(RiftNetwork.Refusal.PARTNER_PLACED, n.recall(id(61), 1).refusal(), "an untouched half still stands where it was made");
        assertTrue(n.mine(id(61), 1).ok());
        assertFalse(q.asleep());
        assertFalse(n.ensureExtra(id(62), "0,0,1,3", false).asleep());
    }

    @Test
    void orphansStruckTogetherBecomeANewPair() {
        RiftNetwork n = new RiftNetwork(6);
        Loose lostA = n.create(id(7), A);
        Loose lostB = n.create(id(8), new Place(RiftNetwork.END, 1, 60, 0));
        assertTrue(n.rePair(id(7), 0, id(8), 0, id(10)).ok());
        assertTrue(n.pair(id(10)).isPresent());
        assertEquals(Refusal.NONE, n.canTravel(id(10), 0));
        assertEquals(Refusal.NO_SUCH_PAIR, n.check(lostA), "old Tethers are severed");
        assertEquals(Refusal.NO_SUCH_PAIR, n.check(lostB));
        // Not adjacent: refused.
        n.create(id(11), A);
        n.create(id(12), B);
        assertEquals(Refusal.NOT_ORPHANS, n.rePair(id(11), 0, id(12), 0, id(13)).refusal());
    }

    /** The Tuning Fork's reading: what a placed half still lacks, in the order to fix it. */
    @Test
    void theForkReadsWhatAHalfLacks() {
        RiftNetwork n = new RiftNetwork(6);
        String ow = "minecraft:overworld", nether = "minecraft:the_nether";
        Loose t = n.create(id(40), new Place(ow, 0, 64, 0));
        var first = n.missing(id(40), 0);
        assertEquals(java.util.List.of(new RiftNetwork.Missing(RiftNetwork.Need.PARTNER_UNPLACED, null), new RiftNetwork.Missing(RiftNetwork.Need.TUNING, ow)), first);
        assertTrue(n.place(t, new Place(RiftNetwork.END, 100, 60, 0)).ok());
        assertEquals(java.util.List.of(new RiftNetwork.Missing(RiftNetwork.Need.TUNING, ow)), n.missing(id(40), 1), "the End half reads its partner's need too");
        n.tune(id(40), ow);
        assertTrue(n.missing(id(40), 0).isEmpty(), "complete");
        assertEquals(Refusal.NONE, n.canTravel(id(40), 0), "complete means it carries");
        // Mined after both were placed: the half left behind is an orphan.
        assertTrue(n.mine(id(40), 1).ok());
        assertEquals(RiftNetwork.Need.PARTNER_TAKEN, n.missing(id(40), 0).get(0).need());
        // Two worlds at once cannot both be reached.
        Loose t2 = n.create(id(41), new Place(ow, 0, 64, 0));
        n.place(t2, new Place(nether, 0, 64, 0));
        assertEquals(java.util.List.of(new RiftNetwork.Missing(RiftNetwork.Need.ONE_WORLD, null)), n.missing(id(41), 0));
        // A chained lattice link names its chains first; a missing pair or an unplaced half reads nothing.
        n.ensureLattice(id(42), "0,0,0");
        n.notePlaced(id(42), 0, new Place(RiftNetwork.END, 5, 60, 5));
        n.notePlaced(id(42), 1, new Place(RiftNetwork.END, 50, 60, 5));
        assertEquals(java.util.List.of(new RiftNetwork.Missing(RiftNetwork.Need.CHAINS, null)), n.missing(id(42), 1));
        assertTrue(n.missing(id(42), 0).isEmpty(), "the satellite half of a chained link already carries outward");
        assertTrue(n.missing(id(99), 0).isEmpty());
        // A world-generated lattice link whose far half nobody has touched: that half still stands where it was made.
        n.ensureLattice(id(43), "1,0,0");
        n.notePlaced(id(43), 1, new Place(RiftNetwork.END, 5, 60, 5));
        assertEquals(java.util.List.of(new RiftNetwork.Missing(RiftNetwork.Need.CHAINS, null)), n.missing(id(43), 1),
                "an untouched lattice partner is not taken up");
        n.notePlaced(id(43), 0, new Place(RiftNetwork.END, 50, 60, 5));
        assertTrue(n.missing(id(43), 0).isEmpty(), "the satellite half's untouched Eyrie partner is there and the way out is open");
    }
}
