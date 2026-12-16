package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Vaulter's life layer: its head questing about, a slow segmented breath, the tail trailing its turns. */
public final class VaulterLife {
    private VaulterLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("vaulter")
                .look("seg_f3", 0.3F, 0.3F).look("head", 0.7F, 0.7F).lookLimits(45, 30, 3)
                .breathe("seg_mid", 3.5F, 0.03F)
                .chain("seg_b2", "seg_b3", "tail").turn(Y, 0.03F, 1).sway(Y, 1.5F, 3.5F, 0.6F).feel(1.6F, 0.5F, 1.1F, 12).done()
                // the head end trails a turn a little, opposite the tail, and lags a rise (a leap) before it catches up
                .chain("seg_f2", "seg_f3").turn(Y, -0.015F, 0).drag(0, -1.5F).feel(1.8F, 0.5F, 1.2F, 8).done()
                .lean("seg_mid", 0.008F, 0.3F, 0, 6)
                .twitch("leg_head", X, 10, 4.5F).twitch("leg_tail", X, 8, 5.5F)
                .runSpeed(1.8F)
                .build();
    }
}
