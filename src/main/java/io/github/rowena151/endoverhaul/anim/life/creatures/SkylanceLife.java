package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Skylance's life layer: a stiff blade that bends only behind, its long tail and streamers whipping out of each turn. */
public final class SkylanceLife {
    private SkylanceLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("skylance")
                .breathe("gills", 1.4F, 0.10F, 0.02F, 0, 0, 0)
                .chain("body_2", "body_3", "tail").turn(Y, 0.05F, 1.5F).sway(Y, 2, 1.8F, 0.7F).feel(3, 0.4F, 1.2F, 16).done()
                .chain("streamer_u", "streamer_u_tip").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(X, 4, 2.3F, 0.7F).feel(2, 0.4F, 1.15F, 24).done()
                .chain("streamer_d", "streamer_d_tip").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(X, 4, 2.7F, 0.7F).feel(2, 0.4F, 1.15F, 24).done()
                .twitch("sail", Z, 6, 4.3F).twitch("fin_l", Z, 7, 3.7F).twitch("fin_r", Z, 7, 4.4F)
                .lean("body", 0.05F, 1.0F, 2, 30)
                .runSpeed(9)
                .build();
    }
}
