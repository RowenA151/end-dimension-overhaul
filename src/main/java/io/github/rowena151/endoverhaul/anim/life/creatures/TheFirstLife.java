package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The First's life layer: a calm, steady gaze, slow breath, the tabard swaying and the halo drifting. */
public final class TheFirstLife {
    private TheFirstLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("the_first")
                .look("neck", 0.3F, 0.3F).look("head", 0.7F, 0.7F).lookLimits(60, 30, 2.5F)
                .breathe("chest", 4.5F, 0.025F)
                .chain("tabard_front").drag(-6, 3).sway(X, 1.5F, 4.2F, 0).feel(1.6F, 0.5F, 1, 25).done()
                .chain("tabard_back").drag(8, -3).sway(X, 1.5F, 4.6F, 0).feel(1.6F, 0.5F, 1, 25).done()
                .chain("halo").turn(Y, 0.04F, 0).sway(Z, 2, 7, 0).feel(0.9F, 0.6F, 1, 12).done()
                .runSpeed(4)
                .build();
    }
}
