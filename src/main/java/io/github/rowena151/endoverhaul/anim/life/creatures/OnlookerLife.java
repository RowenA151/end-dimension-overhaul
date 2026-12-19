package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Onlooker's life layer: the whole eye pitches to what it watches (its body already turns with its look), the
 * pupil breathes, the nerve threads trail every turn and drift, and the eye tips a little as it speeds up or climbs.
 */
public final class OnlookerLife {
    private OnlookerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("onlooker")
                .look("eye", 0.0F, 1.0F).lookLimits(10, 80, 3)
                .breathe("pupil", 3.1F, 0.05F, 0.05F, 0, 0, 0)
                .chain("trail_1_1", "trail_1_2", "trail_1_3", "trail_1_4").turn(Y, 0.05F, 2).drag(2, -3).sway(Y, 3, 3.3F, 0.7F).feel(1.4F, 0.45F, 1.1F, 25).done()
                .chain("trail_2_1", "trail_2_2", "trail_2_3", "trail_2_4").turn(Y, 0.05F, 2).drag(2, -3).sway(X, 3, 3.7F, 0.7F).feel(1.4F, 0.45F, 1.1F, 25).done()
                .chain("trail_3_1", "trail_3_2", "trail_3_3", "trail_3_4").turn(Y, 0.05F, 2).drag(2, -3).sway(X, 3, 2.9F, 0.7F).feel(1.4F, 0.45F, 1.1F, 25).done()
                .lean("body", 0, 1.5F, 2, 8)
                .runSpeed(4)
                .build();
    }
}
