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
    void latticePairsAreChainedUntilKeyed() {
        RiftNetwork n = new RiftNetwork(6);
        n.ensureLattice(id(6), "0,0,2");
        n.notePlaced(id(6), 0, A);
        n.notePlaced(id(6), 1, B);
        assertEquals(Refusal.CHAINED, n.canTravel(id(6), 0));
        assertEquals(Refusal.CHAINED, n.mine(id(6), 0).refusal());
        assertTrue(n.unchain(id(6)));
        assertEquals(Refusal.NONE, n.canTravel(id(6), 0));
        n.noteTravel(id(6), 0);
        assertFalse(n.pair(id(6)).orElseThrow().permanent());
        n.noteTravel(id(6), 1);
        assertTrue(n.pair(id(6)).orElseThrow().permanent());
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
}
