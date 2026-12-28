package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.CloudStatus;
import org.junit.jupiter.api.Test;

class EndCloudsTest {
    /** Rowen, 2026-12-28: our clouds in the End stay on whatever the Clouds setting says, with one option to follow it. */
    @Test
    void theEndsCloudsStayUnlessToldToFollowTheSetting() {
        assertEquals(CloudStatus.FANCY, BreathSky.clouds(CloudStatus.OFF, 12, true, false, false));
        assertEquals(CloudStatus.OFF, BreathSky.clouds(CloudStatus.OFF, 12, true, true, false));
        assertEquals(CloudStatus.FAST, BreathSky.clouds(CloudStatus.FAST, 12, true, false, false));
        assertEquals(CloudStatus.OFF, BreathSky.clouds(CloudStatus.OFF, 12, false, false, false), "a Heart's breath in the Overworld is as its clouds are");
        assertEquals(CloudStatus.FANCY, BreathSky.clouds(CloudStatus.OFF, 12, true, true, true), "Distant Horizons turns the setting off by itself");
    }

    @Test
    void nothingIsLeftOfAPuffRightBeforeTheEyes() {
        assertEquals(0F, Haze.left(1, 5));
        assertEquals(1F, Haze.left(5, 5));
        assertEquals(0.5F, Haze.left(1, 1.5), 1e-6F);
        assertEquals(1F, Haze.left(0, 0), "0: never");
    }
}
