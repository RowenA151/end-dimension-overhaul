package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Peeled's life layer: a twitchy gaze, ragged breath, loose peels that flap as it moves. */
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
                .twitch("head", Z, 9, 4).twitch("jaw", X, 6, 5)
                .runSpeed(5)
                .build();
    }
}
