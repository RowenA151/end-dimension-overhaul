package io.github.rowena151.endoverhaul.onlooker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LedgerMathTest {
    @Test
    void pointsMatchVanillaLevelByLevel() {
        long sum = 0;
        for (int l = 0; l <= 120; l++) {
            assertEquals(sum, LedgerMath.pointsAtLevel(l), "level " + l);
            assertEquals(l, LedgerMath.levelOf(sum), "levelOf at the start of " + l);
            assertEquals(0, LedgerMath.remainder(sum));
            if (LedgerMath.need(l) > 1) {
                assertEquals(l, LedgerMath.levelOf(sum + LedgerMath.need(l) - 1));
                assertEquals(LedgerMath.need(l) - 1, LedgerMath.remainder(sum + LedgerMath.need(l) - 1));
            }
            sum += LedgerMath.need(l);
        }
        assertEquals(5345, LedgerMath.capPoints(50)); // 50 levels' worth
        assertEquals(1395, LedgerMath.pointsAtLevel(30));
    }

    @Test
    void aDepositStepTakesTheBarsProgressOrOneLevelAndNeverPastTheCap() {
        long cap = LedgerMath.capPoints(50);
        assertEquals(5, LedgerMath.depositStep(10, 5, 0, cap));
        assertEquals(LedgerMath.need(9), LedgerMath.depositStep(10, 0, 0, cap));
        assertEquals(0, LedgerMath.depositStep(0, 0, 0, cap), "nothing to take");
        assertEquals(3, LedgerMath.depositStep(10, 0, cap - 3, cap), "only the room left");
        assertEquals(0, LedgerMath.depositStep(10, 0, cap, cap), "full");
    }

    @Test
    void aWithdrawStepLiftsTheBarOneLevelAndNeverPastTheBalance() {
        assertEquals(LedgerMath.need(4) - 3, LedgerMath.withdrawStep(4, 3, 1000));
        assertEquals(2, LedgerMath.withdrawStep(4, 0, 2));
        assertEquals(0, LedgerMath.withdrawStep(4, 0, 0));
    }

    @Test
    void depositingAndWithdrawingEveryLevelComesOutExact() {
        long cap = LedgerMath.capPoints(50);
        long bar = LedgerMath.total(37, 11), ledger = 0;
        while (true) {
            int l = LedgerMath.levelOf(bar), p = LedgerMath.remainder(bar);
            long s = LedgerMath.depositStep(l, p, ledger, cap);
            if (s == 0) break;
            bar -= s;
            ledger += s;
        }
        assertEquals(0, bar);
        assertEquals(LedgerMath.total(37, 11), ledger);
        while (true) {
            long s = LedgerMath.withdrawStep(LedgerMath.levelOf(bar), LedgerMath.remainder(bar), ledger);
            if (s == 0) break;
            bar += s;
            ledger -= s;
        }
        assertEquals(LedgerMath.total(37, 11), bar);
        assertEquals(0, ledger);
    }

    @Test
    void aDeathBanksTheWholeBarUpToTheCapAndDropsAtMostVanillasShareOfTheRest() {
        long cap = LedgerMath.capPoints(50);
        var d = LedgerMath.death(LedgerMath.pointsAtLevel(30), 0, cap);
        assertEquals(LedgerMath.pointsAtLevel(30), d.banked());
        assertEquals(0, d.overflow());
        assertEquals(0, LedgerMath.deathDrop(d, 30));
        var over = LedgerMath.death(1000, cap - 400, cap);
        assertEquals(400, over.banked());
        assertEquals(600, over.overflow());
        assertEquals(100, LedgerMath.deathDrop(over, 30));
        assertEquals(35, LedgerMath.deathDrop(LedgerMath.death(1000, cap, cap), 5));
        assertTrue(LedgerMath.death(0, 0, cap).banked() == 0);
    }
}
