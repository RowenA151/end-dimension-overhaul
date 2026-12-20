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
                // the glowing back sacs are jelly: they trail a lurch and sag behind a rise, and wobble back
                .chain("sac_left").drag(5, -4).feel(3.4F, 0.22F, 1, 14).done()
                .chain("sac_right").drag(5, -4).feel(3.8F, 0.22F, 1, 14).done()
                .chain("sac_mid").drag(4, -3).feel(4.4F, 0.25F, 1, 12).done()
                .lean("body", 0.01F, 0.8F, 2, 8)
                .twitch("eye_left", Y, 6, 6).twitch("eye_right", Y, -6, 7)
                .runSpeed(1.8F)
                .build();
    }
}
