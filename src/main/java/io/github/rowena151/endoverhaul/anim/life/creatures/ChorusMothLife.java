package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Chorus Moth's life layer: feathered antennae that trail its flight and twitch, its body tipping as it speeds and climbs. */
public final class ChorusMothLife {
    private ChorusMothLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chorus_moth")
                .look("head", 0.4F, 0.3F).lookLimits(25, 15, 4)
                .chain("antenna_l").drag(5, 4).feel(3.5F, 0.3F, 1, 14).done()
                .chain("antenna_r").drag(5, 4).feel(3.8F, 0.3F, 1, 14).done()
                .twitch("antenna_l", X, 10, 2.5F).twitch("antenna_r", X, 10, 2.8F)
                .lean("body", 0.02F, 1.0F, 3, 12)
                .runSpeed(3.0F)
                .build();
    }
}
