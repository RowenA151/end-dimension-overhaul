package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Knucklebone's life layer: each eye turned to you on its own stalk, feelers that trail, a blink. Its house moves by its clips alone: shut, it must lie dead still. */
public final class KnuckleboneLife {
    private KnuckleboneLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("knucklebone")
                .look("stalk_l", 0.35F, 0.3F).look("stalk_r", 0.35F, 0.3F).lookLimits(40, 20, 5)
                .blink(6F, 0.16F, "eye_left", "eye_right")
                .chain("antenna_l", "antenna_l_tip").turn(Y, 0.02F, 1).drag(4, 3).feel(2.8F, 0.3F, 1.2F, 16).done()
                .chain("antenna_r", "antenna_r_tip").turn(Y, 0.02F, 1).drag(4, 3).feel(3.1F, 0.3F, 1.2F, 16).done()
                .runSpeed(1.8F)
                .build();
    }
}
