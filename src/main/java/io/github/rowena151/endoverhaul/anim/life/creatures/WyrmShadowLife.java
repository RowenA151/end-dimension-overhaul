package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Wyrm-shadow's life layer: its skirt edges ripple and the tail trails its glide; the head fixes on its prey. */
public final class WyrmShadowLife {
    private WyrmShadowLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("wyrm_shadow")
                .look("head", 0.7F, 0.5F).lookLimits(40, 30, 4)
                .chain("tail_1", "tail_2").turn(Y, 0.04F, 1).drag(0, -2).sway(Y, 2, 2, 0.7F).feel(1.6F, 0.45F, 1.2F, 20).done()
                .chain("skirt_left_1", "skirt_left_2", "skirt_left_3", "skirt_left_4", "skirt_left_5").sway(Z, 3, 1.6F, 0.8F).feel(2, 0.5F, 1, 20).done()
                .chain("skirt_right_1", "skirt_right_2", "skirt_right_3", "skirt_right_4", "skirt_right_5").sway(Z, -3, 1.6F, 0.8F).feel(2, 0.5F, 1, 20).done()
                .lean("body_1", 0.012F, 1, 3, 14)
                .blink(8F, 0.16F, "eye_left", "eye_right")
                .runSpeed(10)
                .build();
    }
}
