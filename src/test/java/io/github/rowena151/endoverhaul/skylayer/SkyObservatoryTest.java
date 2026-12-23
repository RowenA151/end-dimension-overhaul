package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Starward Observatories (docs/22): each is walked down to from the Halo's landing, and has the floor its fight needs. */
class SkyObservatoryTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;

    private record World(SkyLayout.Halo h, SkyObservatory.Observatory o, SkyWalk land) {}

    private static List<World> some() {
        List<World> out = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77})
            for (int i = -6; i <= 6 && out.size() < 14; i++)
                for (int j = -6; j <= 6 && out.size() < 14; j++) {
                    ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
                    SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                    if (h == null) continue;
                    SkyObservatory.Observatory o = SkyObservatory.at(P.observatory(), h);
                    assertNotNull(o, "a Halo without its Observatory at " + h);
                    out.add(new World(h, o, SkyWalk.of(l, P, h.x(), h.z(), 40)));
                }
        assertEquals(14, out.size(), "Halos found");
        assertTrue(out.stream().map(w -> w.o.cells()).distinct().count() > 1, "every Observatory has as many side rooms");
        return out;
    }

    private static boolean beside(Set<SkyWalk.At> on, int[] p) {
        return on.stream().anyMatch(q -> Math.abs(q.x() - p[0]) <= 1 && Math.abs(q.z() - p[2]) <= 1 && Math.abs(q.y() - p[1]) <= 1);
    }

    @Test
    void itIsWalkedFromTheLandingToTheVaultAndBack() {
        for (World w : some()) {
            int[] at = SkyLayout.haloLanding(w.h);
            // the ring steps there: its ground may lie one off the height worked out for its middle
            int y = at[1] + 2;
            while (!w.land.hold(at[0], y, at[2])) assertTrue(--y >= at[1], "the landing is blocked at " + at[0] + " " + at[2] + " of " + w.o);
            SkyWalk.At start = new SkyWalk.At(at[0], y, at[2]);
            Set<SkyWalk.At> on = w.land.reach(start);
            int[] c = w.o.core(), v = w.o.vault(), star = SkyShapes.fixedStar(w.h);
            assertTrue(beside(on, new int[] {star[0], star[1] - 4, star[2]}), "the way to the star is blocked: " + w.o);
            assertTrue(beside(on, c), "no way to the core of " + w.o);
            assertTrue(beside(on, v), "no way to the vault of " + w.o);
            SkyWalk.At by = on.stream().filter(q -> Math.abs(q.x() - v[0]) <= 1 && Math.abs(q.z() - v[2]) <= 1 && Math.abs(q.y() - v[1]) <= 1).findAny().orElseThrow();
            assertTrue(w.land.reach(by).contains(start), "no way back up from " + w.o);
            int urns = 0;
            for (var b : w.land.blocks().entrySet()) {
                if (b.getValue() != Mat.STAR_URN) continue;
                urns++;
                assertTrue(beside(on, new int[] {b.getKey().x(), b.getKey().y(), b.getKey().z()}), "no way to the urn at " + b.getKey() + " of " + w.o);
                assertTrue(w.land.solid(b.getKey().x(), b.getKey().y() - 1, b.getKey().z()), "an urn on nothing");
            }
            assertEquals(w.o.urns(), urns, "urns of " + w.o);
            int vaults = 0, hoard = 0;
            for (var b : w.land.blocks().entrySet()) {
                SkyWalk.At p = b.getKey();
                if (Math.hypot(p.x() - w.o.x(), p.z() - w.o.z()) > 22 || p.y() > w.o.y() - 10) continue;
                if (b.getValue() == Mat.HOARD && beside(on, new int[] {p.x(), p.y(), p.z()})) hoard++;
                if (!b.getValue().name().startsWith("CRACKED_VAULT")) continue;
                vaults++;
                assertTrue(beside(on, new int[] {p.x(), p.y(), p.z()}), "no way to the cracked vault at " + p + " of " + w.o);
            }
            assertEquals(Math.min(1, w.o.cells()), vaults, "cracked vaults of " + w.o);
            List<SkyWalk.At> still = w.land.blocks().entrySet().stream().filter(b -> b.getValue() == Mat.STILLED).map(java.util.Map.Entry::getKey).toList();
            assertEquals(w.o.cells() >= 2 && w.o.watcher() ? 1 : 0, still.size(), "watchers of " + w.o);
            for (SkyWalk.At p : still) assertTrue(on.contains(p) && !w.land.solid(p.x(), p.y() + 2, p.z()), "the watcher at " + p + " can't be reached or can't stand up in " + w.o);
            assertTrue(w.o.cells() < 3 || hoard > 0, "no Hoard Crystal to reach in the fallen star of " + w.o);
        }
    }

    @Test
    void theArenaHasItsFloorCoreAndVault() {
        for (World w : some()) {
            int[] c = w.o.core(), v = w.o.vault();
            assertEquals(Mat.OBSERVATORY_CORE, w.land.blocks().get(new SkyWalk.At(c[0], c[1], c[2])), "no core in " + w.o);
            assertTrue(String.valueOf(w.land.blocks().get(new SkyWalk.At(v[0], v[1], v[2]))).startsWith("TRIAL_VAULT"), "no vault in " + w.o);
            int ring = 0, open = 0, moved = 0;
            for (int x = -9; x <= 9; x++)
                for (int z = -9; z <= 9; z++) {
                    double d = Math.hypot(x, z);
                    if (d < 4 || d > 9) continue;
                    ring++;
                    for (int h = 3; h >= -3; h--)
                        if (w.land.hold(c[0] + x, c[1] + h, c[2] + z) && !w.land.solid(c[0] + x, c[1] + h + 2, c[2] + z)) {
                            open++;
                            if (h != 0) moved++;
                            break;
                        }
                }
            assertTrue(moved > ring * 0.3, "a floor all but flat, " + moved + " of " + ring + " spots rise or sink in " + w.o);
            assertTrue(open > ring * 0.95, "a fight has " + open + " of " + ring + " spots to stand on in " + w.o);
            for (int h = 1; h <= 6; h++) assertFalse(w.land.solid(c[0], c[1] + h, c[2]), "something hangs low over the core of " + w.o);
        }
    }

    /** A Glare can only be hidden from: wherever a fighter and the Shellward stand, there must be something to get behind before it fires. */
    @Test
    void aFighterFindsCoverFromAGlare() {
        for (World w : some()) {
            int[] c = w.o.core();
            List<SkyWalk.At> floor = new java.util.ArrayList<>();
            for (int x = -10; x <= 10; x++)
                for (int z = -10; z <= 10; z++)
                    for (int h = 3; h >= -3 && Math.hypot(x, z) <= 10; h--)
                        if (w.land.hold(c[0] + x, c[1] + h, c[2] + z)) {
                            floor.add(new SkyWalk.At(c[0] + x, c[1] + h, c[2] + z));
                            break;
                        }
            int all = 0, safe = 0;
            for (int i = 0; i < floor.size(); i += 7)
                for (int j = 3; j < floor.size(); j += 5) {
                    SkyWalk.At eye = floor.get(i), me = floor.get(j);
                    if (Math.hypot(eye.x() - me.x(), eye.z() - me.z()) < 3) continue;
                    all++;
                    // thirty ticks at a walk are six blocks and a half; five leaves time to see it
                    if (floor.stream().anyMatch(q -> Math.hypot(q.x() - me.x(), q.z() - me.z()) <= 5 && !sees(w.land, eye, q))) safe++;
                }
            assertTrue(safe > all * 0.85, "cover from only " + safe + " of " + all + " places in " + w.o);
        }
    }

    /** Whether a leading Shellward's eye at {@code a} sees the eyes of a player at {@code b}. */
    private static boolean sees(SkyWalk land, SkyWalk.At a, SkyWalk.At b) {
        double dx = b.x() - a.x(), dy = b.y() + 1.62 - a.y() - 1.1, dz = b.z() - a.z();
        int n = (int) Math.ceil(Math.hypot(dx, dz) * 8);
        for (int k = 1; k < n; k++) {
            double t = k / (double) n;
            if (land.solid((int) Math.floor(a.x() + 0.5 + dx * t), (int) Math.floor(a.y() + 1.1 + dy * t), (int) Math.floor(a.z() + 0.5 + dz * t))) return false;
        }
        return true;
    }

    @Test
    void itKeepsToTheSkyInsideTheRings() {
        for (World w : some())
            for (var b : w.land.blocks().entrySet()) {
                int y = b.getKey().y();
                if (Math.hypot(b.getKey().x() - w.h.x(), b.getKey().z() - w.h.z()) > 22) continue;
                assertTrue(y >= P.biomeBottom() + 15 && y < 398, b.getValue() + " at y " + y + " of " + w.o);
            }
    }
}
