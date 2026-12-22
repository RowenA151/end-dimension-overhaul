package io.github.rowena151.endoverhaul.skylife;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** How long a school takes an interest in a glider. */
class SchoolTest {
    private final School school = new School(SkyHome.at(Vec3.ZERO, 16, 10), Skyfish.Species.SKYRAY, Vec3.ZERO, 0);

    @Test
    void itTiresOfAGliderAndRests() {
        int stay = SkyFlyersConfig.companyTicks(), rest = SkyFlyersConfig.companyRest();
        assertTrue(school.company(0, true));
        assertTrue(school.company(stay - 1, true));
        assertFalse(school.company(stay, true));
        assertFalse(school.company(stay + rest - 1, true));
        assertTrue(school.company(stay + rest, true));
    }

    @Test
    void oneWhoLeavesEarlyIsForgotten() {
        assertTrue(school.company(0, true));
        assertFalse(school.company(60, false));
        assertTrue(school.company(5_000, true), "the next glider gets the last one's time");
        assertTrue(school.company(5_000 + SkyFlyersConfig.companyTicks() - 1, true));
    }
}
