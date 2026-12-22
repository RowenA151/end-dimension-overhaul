package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Moonfish's life layer: the fish inside its bubble breathes, its streamers trail each turn, and the bubble rolls a little into them. */
public final class MoonfishLife {
    private MoonfishLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("moonfish")
                .breathe("core", 1.7F, 0.05F, 0.03F, 0.02F, 0, 0)
                .breathe("mouth", 1.7F, 0.10F, 0.14F, 0, 0, 0)
                .chain("streamer_u", "streamer_u_tip").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(Y, 4, 2.6F, 0.7F).feel(1.8F, 0.4F, 1.15F, 24).done()
                .chain("streamer_d", "streamer_d_tip").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(Y, 4, 2.9F, 0.7F).feel(1.8F, 0.4F, 1.15F, 24).done()
                .twitch("fin_l", Z, 8, 3.3F).twitch("fin_r", Z, 8, 3.9F)
                .lean("body", 0.02F, 1.5F, 3, 14)
                .runSpeed(5)
                .build();
    }
}
