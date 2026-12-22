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
    void motesCountTheClockDown() {
        assertEquals(TrialPose.MOTES, TrialPose.motes(7200, 7200));
        assertEquals(TrialPose.MOTES, TrialPose.motes(9000, 7200));
        assertEquals(6, TrialPose.motes(3600, 7200));
        assertEquals(1, TrialPose.motes(1, 7200));
        assertEquals(0, TrialPose.motes(0, 7200));
    }

    @Test
    void lampsShowTheWavesBeaten() {
        assertTrue(TrialPose.lampLit(CoreLook.FIGHTING, 0, 1));
        assertFalse(TrialPose.lampLit(CoreLook.FIGHTING, 1, 1));
        assertTrue(TrialPose.lampBlinks(CoreLook.FIGHTING, 1, 1));
        assertTrue(TrialPose.lampLit(CoreLook.DONE, 2, 0));
        assertFalse(TrialPose.lampLit(CoreLook.READY, 0, 2));
    }

    @Test
    void aStateSnapsFirstThenEases() {
        TrialPose.State s = new TrialPose.State();
        s.core(CoreLook.DONE, 100F);
        assertEquals(0F, s.open, 1e-6);
        s.core(CoreLook.FIGHTING, 100.05F);
        assertTrue(s.open > 0F && s.open < 0.5F, "eased: " + s.open);
        for (int i = 1; i < 100; i++) s.core(CoreLook.FIGHTING, 100.05F + i * 0.05F);
        assertEquals(1F, s.open, 0.01);
    }
}
