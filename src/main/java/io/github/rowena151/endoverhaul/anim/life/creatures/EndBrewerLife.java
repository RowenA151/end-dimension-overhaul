package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The End Brewer's life layer: its head on its neck turns to watch you, its belly of brew breathes and its arms hang loosely. */
public final class EndBrewerLife {
    private EndBrewerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("end_brewer")
                .look("neck", 0.35F, 0.3F).look("head", 0.65F, 0.7F).lookLimits(60, 35, 3.5F)
                .blink(6F, 0.2F, "eye_left", "eye_right")
                .breathe("body", 3.6F, 0.035F)
                .chain("arm_left").turn(Z, 0.03F, 1).drag(6, 0).feel(2.2F, 0.4F, 1, 20).done()
                .chain("arm_right").turn(Z, 0.03F, 1).drag(6, 0).feel(2.2F, 0.4F, 1, 20).done()
                // the brew slops behind the bowl when it starts, stops or turns; the bulb gives a little tic now and then
                .chain("liquid").drag(4, 0).feel(2.6F, 0.3F, 1, 14).done()
                .twitch("head", Z, 6, 5)
                .runSpeed(4)
                .build();
    }
}
