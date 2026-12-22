package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Hollow's life layer: an absent, slow-following gaze, shallow breath, its tabard and halo drifting behind. */
public final class HollowLife {
    private HollowLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("hollow")
                .look("neck", 0.3F, 0.3F).look("head", 0.7F, 0.7F).lookLimits(55, 30, 1.6F)
                .breathe("chest", 5.5F, 0.02F)
                .chain("tabard_front").drag(3, 3).sway(X, 2, 4.5F, 0).feel(1.5F, 0.5F, 1, 25).done()
                .chain("tabard_back").drag(4, -3).sway(X, 2, 4.9F, 0).feel(1.5F, 0.5F, 1, 25).done()
                .chain("shroud_left", "shroud_left_tip").drag(4, 3).sway(Z, 2, 5.3F, 0).feel(1.2F, 0.5F, 1.2F, 25).done()
                .chain("shroud_right").drag(4, -3).sway(Z, 2, 5.7F, 0).feel(1.3F, 0.5F, 1, 25).done()
                .chain("halo").turn(Y, 0.05F, 0).sway(Z, 3, 6, 0).feel(0.8F, 0.6F, 1, 15).done()
                // its trailing legs drift back a little further when it is led along (a steadied Hollow following)
                .chain("thigh_left", "shin_left").drag(5, 2).feel(0.7F, 0.5F, 1.2F, 18).done()
                .chain("thigh_right", "shin_right").drag(5, 2).feel(0.65F, 0.5F, 1.2F, 18).done()
                .runSpeed(4)
                .build();
    }
}
