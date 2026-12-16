package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The First's life layer: a calm, steady gaze (the neck takes a share), slow breath, the tabards trailing its dashes and
 * swinging back past rest as it stops, the halo drifting, and now and then a finger-stir in its long hands. The walk
 * clips already lean it through the stretch-phase dash, so there is no lean here.
 */
public final class TheFirstLife {
    private TheFirstLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("the_first")
                .look("neck", 0.3F, 0.3F).look("head", 0.7F, 0.7F).lookLimits(60, 30, 2.5F)
                .breathe("chest", 4.5F, 0.025F)
                // both hang from the hips: a forward slide trails their hems back (the clips add the dash's own swing)
                .chain("tabard_front").drag(1.2F, 3).sway(X, 1.5F, 4.2F, 0).feel(1.6F, 0.4F, 1, 20).done()
                .chain("tabard_back").drag(1.5F, -3).sway(X, 1.5F, 4.6F, 0).feel(1.6F, 0.4F, 1, 22).done()
                .chain("halo").turn(Y, 0.04F, 0).sway(Z, 2, 7, 0).feel(0.9F, 0.6F, 1, 12).done()
                .twitch("hand_left", X, 5, 9).twitch("hand_right", X, 4, 11)
                .runSpeed(4)
                .build();
    }
}
