package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.rowena151.endoverhaul.first.Regard.Tier;
import org.junit.jupiter.api.Test;

class RegardTest {
    private static Tier tier(Regard r, long now) {
        return Regard.tier(r.score(now, 0.5), 3, 3, 9);
    }

    @Test
    void friendshipTakesDays() {
        Regard r = new Regard(0, 0, 0, 0);
        for (int i = 0; i < 64; i++) r.please(10, 1, 4, 16, 0.5);
        assertEquals(4, r.score(10, 0.5), 1e-9);
        assertEquals(Tier.KNOWN, tier(r, 10));
        for (int day = 1; day <= 2; day++) for (int i = 0; i < 64; i++) r.please(10 + day * 24000L, 1, 4, 16, 0.5);
        assertEquals(Tier.FRIEND, tier(r, 10 + 48000));
    }

    @Test
    void harmCountsAtOnceAndGiftsWinItBack() {
        Regard r = new Regard(0, 0, 0, 0);
        r.please(0, 2, 4, 16, 0.5);
        r.wrong(0, 10, 3, 16, 0.5);
        assertEquals(Tier.WRONGED, tier(r, 0));
        r.wrong(0, 100, 3, 16, 0.5);
        assertEquals(-16, r.score(0, 0.5), 1e-9);
        long now = 0;
        int days = 0;
        while (tier(r, now) == Tier.WRONGED) {
            r.please(now, 4, 4, 16, 0.5);
            now += 24000;
            days++;
        }
        assertEquals(4, days); // half of the first day's gains were spent before the harm
    }

    @Test
    void bothKindsFadeToNothingAndNoFurther() {
        Regard good = new Regard(1, 0, 0, 0), bad = new Regard(-1, 0, 0, 0);
        assertEquals(0.5, good.score(24000, 0.5), 1e-9);
        assertEquals(-0.5, bad.score(24000, 0.5), 1e-9);
        assertEquals(0, good.score(24000 * 50, 0.5), 1e-9);
        assertEquals(0, bad.score(24000 * 50, 0.5), 1e-9);
    }

    @Test
    void oneStrikeTurnsEvenAFriend() {
        for (double held : new double[] {-1, 0, 2, 4, 9, 16}) {
            Regard r = new Regard(held, 0, 0, 0);
            r.wrong(0, 4, 3, 16, 0.5);
            assertEquals(Tier.WRONGED, tier(r, 0), "struck from " + held);
        }
        Regard light = new Regard(16, 0, 0, 0);
        light.wrong(0, 1, 3, 16, 0.5);
        assertEquals(Tier.WRONGED, tier(light, 0));
    }

    @Test
    void aFadedRegardIsForgottenOnceItsDayIsOver() {
        Regard r = new Regard(0, 0, 0, 0);
        r.please(0, 1, 4, 16, 0.5);
        assertEquals(false, r.spent(24000, 0.5));
        assertEquals(true, r.spent(48000, 0.5));
        assertEquals(false, new Regard(0, 0, 0, 4).spent(100, 0.5)); // its day's cap still counts
    }
}
