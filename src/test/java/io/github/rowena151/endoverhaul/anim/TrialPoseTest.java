package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.anim.TrialPose.CoreLook;
import io.github.rowena151.endoverhaul.anim.TrialPose.VaultLook;
import org.junit.jupiter.api.Test;

class TrialPoseTest {
    @Test
    void theCoreLooksDoneOnlyToThoseItIsSpentFor() {
        assertEquals(CoreLook.READY, TrialPose.core(false, false, true, false), "idle again after someone else's clear");
        assertEquals(CoreLook.DONE, TrialPose.core(false, false, true, true));
        assertEquals(CoreLook.DONE, TrialPose.core(false, true, true, false), "just cleared: won for everyone watching");
        assertEquals(CoreLook.RESTING, TrialPose.core(false, true, false, false), "failed");
        assertEquals(CoreLook.FIGHTING, TrialPose.core(true, false, false, true), "a running trial shows to all");
    }

    @Test
    void theVaultOpensForTheOwedAndStandsEmptyForThePaid() {
        assertEquals(VaultLook.OWED, TrialPose.vault(true, true));
        assertEquals(VaultLook.EMPTIED, TrialPose.vault(false, true));
        assertEquals(VaultLook.LOCKED, TrialPose.vault(false, false));
    }

    @Test
    void aCrystalBreaksForEachWaveBeaten() {
        assertTrue(TrialPose.crystalBroken(CoreLook.FIGHTING, 0, 1));
        assertFalse(TrialPose.crystalBroken(CoreLook.FIGHTING, 1, 1));
        assertTrue(TrialPose.crystalBeats(CoreLook.FIGHTING, 1, 1));
        assertTrue(TrialPose.crystalBroken(CoreLook.DONE, 2, 0));
        assertFalse(TrialPose.crystalBroken(CoreLook.READY, 0, 2), "whole again for the next trial");
        assertEquals(3, TrialPose.crystals(0), "a core that has not run yet");
    }

    @Test
    void theChargeIsTheTimeLeft() {
        assertEquals(1F, TrialPose.charge(CoreLook.FIGHTING, 7200, 7200), 1e-6);
        assertEquals(0.25F, TrialPose.charge(CoreLook.FIGHTING, 1800, 7200), 1e-6);
        assertEquals(0F, TrialPose.charge(CoreLook.READY, 1800, 7200), 1e-6);
    }

    /** Seen from any of the four sides, the crystals stand apart, so they can be counted. */
    @Test
    void noCrystalHidesBehindAnother() {
        for (int axis = 0; axis < 2; axis++)
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < i; j++)
                    assertTrue(Math.abs(TrialPose.crystalSpot(i, 3)[axis] - TrialPose.crystalSpot(j, 3)[axis]) > 1 / 16F, i + " and " + j + " on axis " + axis);
    }

    @Test
    void aStateSnapsFirstThenEases() {
        TrialPose.State s = new TrialPose.State();
        s.core(CoreLook.DONE, false, 0, 0F, 100F);
        assertEquals(0F, s.open, 1e-6);
        s.core(CoreLook.FIGHTING, true, 1, 0.5F, 100.05F);
        assertTrue(s.open > 0F && s.open < 0.5F, "eased: " + s.open);
        for (int i = 1; i < 100; i++) s.core(CoreLook.FIGHTING, true, 1, 0.5F, 100.05F + i * 0.05F);
        assertEquals(1F, s.open, 0.01);
        assertEquals(0.5F, s.charge, 0.01);
        assertTrue(s.grown[0] == 0F && s.grown[1] > 0.99F, "the beaten wave's crystal is gone, the next stands");
        assertEquals((TrialPose.LILAC & 255) / 255F, s.b, 0.01, "keyed is lilac");
    }
}
