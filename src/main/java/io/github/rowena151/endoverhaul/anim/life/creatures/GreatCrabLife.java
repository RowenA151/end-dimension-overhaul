package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Great Crab's life layer: each eye turned to you on its own stalk, feelers that trail, a soft tail that swings after it. Its blinks are in its clips: it has lids. */
public final class GreatCrabLife {
    private GreatCrabLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("great_crab")
                .look("stalk_l", 0.3F, 0.22F).look("stalk_r", 0.3F, 0.22F).lookLimits(38, 18, 4)
                .chain("antenna_l", "antenna_l_tip").turn(Y, 0.02F, 1).drag(4, 3).feel(4.2F, 0.3F, 1.2F, 14).done()
                .chain("antenna_r", "antenna_r_tip").turn(Y, 0.02F, 1).drag(4, 3).feel(4.7F, 0.3F, 1.2F, 14).done()
                .runSpeed(5)
                .build();
    }
}
