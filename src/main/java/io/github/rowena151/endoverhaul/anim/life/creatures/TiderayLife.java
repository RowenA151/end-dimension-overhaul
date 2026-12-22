package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Tideray's life layer: slow gills, a long tail that swings wide out of each turn, and a disc that banks into it. */
public final class TiderayLife {
    private TiderayLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("tideray")
                .breathe("body", 2.6F, 0.01F, 0.05F, 0, 0, 0)
                .chain("tail_1", "tail_2", "tail_3").turn(Y, 0.06F, 1.5F).drag(1, -1).sway(Y, 3, 3.1F, 0.7F).feel(2, 0.4F, 1.2F, 24).done()
                .twitch("shovel_l", X, 7, 3.9F).twitch("shovel_r", X, 7, 4.6F)
                .lean("body", 0.05F, 2.0F, 2, 24)
                .runSpeed(6)
                .build();
    }
}
