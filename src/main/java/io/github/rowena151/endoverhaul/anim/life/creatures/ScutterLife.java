package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Scutter's life layer: its head turning a little toward you (held small: the head is a plate of the ball when it
 * rolls up), a faint breath in the middle plate, two-jointed antennae that trail its scuttle and wobble after a stop,
 * flicking tips, a quick blink, and uropods that twitch now and then.
 */
public final class ScutterLife {
    private ScutterLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("scutter")
                .look("head", 0.5F, 0.3F).lookLimits(20, 12, 5)
                .blink(5F, 0.16F, "eye_left", "eye_right")
                .breathe("plate_3", 2.6F, 0.03F)
                .chain("antenna_l", "antenna_l_tip").turn(Y, 0.02F, 1).drag(4, 3).feel(3.0F, 0.3F, 1.4F, 14).done()
                .chain("antenna_r", "antenna_r_tip").turn(Y, 0.02F, 1).drag(4, 3).feel(3.3F, 0.3F, 1.4F, 14).done()
                .chain("tail").drag(-1.5F, 0).feel(2.6F, 0.4F, 1, 6).done()
                .twitch("antenna_l_tip", Y, 10, 3).twitch("antenna_r_tip", Y, -10, 3.5F)
                .twitch("uropod_l", Y, -8, 6).twitch("uropod_r", Y, 8, 6.5F)
                .runSpeed(2.6F)
                .build();
    }
}
