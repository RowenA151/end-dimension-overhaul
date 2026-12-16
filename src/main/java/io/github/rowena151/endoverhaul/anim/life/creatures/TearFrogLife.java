package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Tear Frog's life layer: throat pulse, blinking eyes, its head turning toward you. */
public final class TearFrogLife {
    private TearFrogLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("tear_frog")
                .look("head", 0.8F, 0.6F).lookLimits(35, 25, 5)
                .breathe("throat", 1.4F, 0.1F, 0.12F, 0.1F, 0, 0)
                .breathe("belly", 2.8F, 0.04F)
                .blink(4, 0.18F, "eye_left", "eye_right")
                .runSpeed(4)
                .build();
    }
}
