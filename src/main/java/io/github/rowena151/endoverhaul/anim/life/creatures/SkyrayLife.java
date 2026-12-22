package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Skyray's life layer: it banks hard into its turns, and its whip of a tail swings out of them and streams behind. */
public final class SkyrayLife {
    private SkyrayLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("skyray")
                .chain("tail_1", "tail_2", "tail_3", "tail_4").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(Y, 2, 2.3F, 0.6F).feel(2.4F, 0.4F, 1.15F, 22).done()
                .chain("horn_l", "horn_l_tip").turn(Y, 0.02F, 1).feel(3, 0.4F, 1.1F, 8).done()
                .chain("horn_r", "horn_r_tip").turn(Y, 0.02F, 1).feel(3, 0.4F, 1.1F, 8).done()
                .twitch("horn_l_tip", X, 9, 4.1F).twitch("horn_r_tip", X, 9, 4.7F)
                .lean("body", 0.05F, 1.0F, 2, 28)
                .runSpeed(8)
                .build();
    }
}
