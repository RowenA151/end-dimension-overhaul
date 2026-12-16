package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Breath Grazer's life layer: a slow airborne breath, its head following you, slow sleepy blinks, the tail trailing
 * its turns and the orb tethers streaming back flat behind it at speed (air drag lays them down, a climb leaves them
 * hanging), and the whole body banking into its turns at cruising speed (a still or slow turn plays its turn clip).
 */
public final class GrazerLife {
    private GrazerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("breath_grazer")
                .look("head", 0.9F, 0.8F).lookLimits(50, 30, 2.5F)
                .breathe("body", 4.5F, 0.04F)
                .blink(6.5F, 0.22F, "eye_left", "eye_right")
                .chain("tail", "tail_end").turn(Y, 0.06F, 1.5F).drag(1, -3).sway(Y, 4, 3.2F, 0.7F).feel(1.6F, 0.4F, 1.2F, 18).done()
                .chain("tether_left_a", "tether_left_b").turn(Y, 0.04F, 1).drag(-2.5F, -4).sway(X, 3, 4.1F, 0.9F).feel(1.3F, 0.35F, 1.1F, 15).done()
                .chain("tether_right_a", "tether_right_b").turn(Y, 0.04F, 1).drag(-2.5F, -4).sway(X, 3, 3.7F, 0.9F).feel(1.3F, 0.35F, 1.1F, 15).done()
                .chain("tether_top_a", "tether_top_b").turn(Y, 0.04F, 1).drag(-2.5F, -4).sway(Z, 3, 3.9F, 0.9F).feel(1.3F, 0.35F, 1.1F, 15).done()
                .lean("body", 0.03F, 1.2F, 4, 18)
                .runSpeed(8)
                .build();
    }
}
