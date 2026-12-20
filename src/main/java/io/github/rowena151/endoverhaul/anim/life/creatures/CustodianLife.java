package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Custodian's life layer: almost none, on purpose. Its head is set, so only its neck follows what it looks at, a
 * little and slowly; it does not breathe; its plates tick now and then and its one free hand twitches.
 */
public final class CustodianLife {
    private CustodianLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("custodian")
                .look("neck", 0.35F, 0.25F).lookLimits(25, 12, 1.2F)
                .twitch("plate_shoulder_left", Z, 2, 7).twitch("plate_chest_right", Y, 2, 9).twitch("plate_back", X, 1.5F, 11)
                .twitch("hand_left", X, 6, 8)
                .runSpeed(2)
                .build();
    }
}
