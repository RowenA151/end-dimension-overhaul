package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Chorus Moth's life layer: its head turning to what it watches, feathered antennae (two links each) that trail its
 * flight, lag a stop and twitch now and then, an abdomen that swings out of its turns and sags behind a climb, and the
 * whole body tipping as it speeds, climbs and banks.
 */
public final class ChorusMothLife {
    private ChorusMothLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chorus_moth")
                .look("head", 0.4F, 0.3F).lookLimits(25, 15, 4)
                .chain("antenna_l", "antenna_l_tip").drag(4, 3).sway(X, 1.5F, 2.6F, 0.7F).feel(3.5F, 0.3F, 1.2F, 14).done()
                .chain("antenna_r", "antenna_r_tip").drag(4, 3).sway(X, 1.5F, 2.9F, 0.7F).feel(3.8F, 0.3F, 1.2F, 14).done()
                .chain("abdomen_1", "abdomen_2", "abdomen_3").turn(Y, 0.02F, 1.5F).drag(0.8F, -2).feel(2.6F, 0.4F, 1.15F, 10).done()
                .twitch("antenna_l", X, 10, 2.5F).twitch("antenna_r", X, 10, 2.8F)
                .twitch("antenna_l_tip", Y, 8, 3.6F).twitch("antenna_r_tip", Y, 8, 3.9F)
                .lean("body", 0.02F, 1.0F, 3, 12)
                .runSpeed(3.0F)
                .build();
    }
}
