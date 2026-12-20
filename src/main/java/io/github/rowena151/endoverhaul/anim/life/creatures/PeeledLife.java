package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Peeled's life layer: a twitchy gaze, ragged breath, loose peels that flap as it moves, hands that misfire. */
public final class PeeledLife {
    private PeeledLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("peeled")
                .look("neck", 0.3F, 0.3F).look("head", 0.7F, 0.7F).lookLimits(65, 35, 5)
                .breathe("torso", 2.6F, 0.03F)
                .chain("peel_back_1").drag(10, 0).sway(X, 3, 2.1F, 0).feel(2.6F, 0.3F, 1, 30).done()
                .chain("peel_back_2").drag(10, 0).sway(X, 3, 2.5F, 0).feel(2.6F, 0.3F, 1, 30).done()
                .chain("peel_back_3").drag(10, 0).sway(X, 3, 2.3F, 0).feel(2.6F, 0.3F, 1, 30).done()
                .chain("peel_back_4").drag(10, 0).sway(X, 3, 2.7F, 0).feel(2.6F, 0.3F, 1, 30).done()
                // the limb peels lag behind the limb they hang from, so a swing or a jolt flaps them
                .chain("peel_arm_right").drag(6, 0).feel(2.2F, 0.35F, 1, 25).done()
                .chain("peel_forearm_right").drag(6, 0).feel(2.4F, 0.35F, 1, 25).done()
                .chain("peel_upper_arm_left").drag(6, 0).feel(2.2F, 0.35F, 1, 25).done()
                .chain("peel_shin_left").drag(5, 0).feel(2.0F, 0.4F, 1, 20).done()
                .twitch("head", Z, 9, 4).twitch("jaw", X, 6, 5)
                .twitch("hand_left", X, 12, 6).twitch("hand_right", X, 10, 7)
                .runSpeed(5)
                .build();
    }
}
