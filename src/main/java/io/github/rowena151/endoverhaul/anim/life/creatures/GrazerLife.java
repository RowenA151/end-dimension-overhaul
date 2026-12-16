package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Breath Grazer's life layer: a slow airborne breath, its head following you, tail and orb tethers trailing its turns. */
public final class GrazerLife {
    private GrazerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("breath_grazer")
                .look("head", 0.9F, 0.8F).lookLimits(50, 30, 3)
                .breathe("body", 4.5F, 0.04F)
                .chain("tail", "tail_end").turn(Y, 0.06F, 1.5F).drag(4, -3).sway(Y, 4, 3.2F, 0.7F).feel(1.8F, 0.4F, 1.2F, 18).done()
                .chain("tether_left_a", "tether_left_b").turn(Z, 0.03F, 1).drag(3, -4).sway(X, 3, 4.1F, 0.9F).feel(1.4F, 0.35F, 1.1F, 15).done()
                .chain("tether_right_a", "tether_right_b").turn(Z, 0.03F, 1).drag(3, -4).sway(X, 3, 3.7F, 0.9F).feel(1.4F, 0.35F, 1.1F, 15).done()
                .chain("tether_top_a", "tether_top_b").drag(3, -4).sway(Z, 3, 3.9F, 0.9F).feel(1.4F, 0.35F, 1.1F, 15).done()
                .lean("body", 0.012F, 1.2F, 4, 18)
                .runSpeed(8)
                .build();
    }
}
