package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Wyrm's life layer: neck and head carry its gaze, flank breath, the long body rippling after its turns, whiskers and frills flicking. */
public final class WyrmLife {
    private WyrmLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("wyrm")
                .look("neck", 0.35F, 0.35F).look("head", 0.65F, 0.65F).lookLimits(60, 35, 3)
                .breathe("body_2", 3.2F, 0.035F)
                .chain("body_4", "body_5", "body_6", "body_7", "tail_tip").turn(Y, 0.025F, 0.8F).drag(0, -0.8F).sway(Y, 1.5F, 3.5F, 0.6F).feel(1.4F, 0.55F, 1.1F, 10).done()
                .chain("whisker_left").turn(Y, 0.05F, 1).drag(5, -3).sway(Z, 4, 2.3F, 0).feel(2, 0.3F, 1, 25).done()
                .chain("whisker_right").turn(Y, 0.05F, 1).drag(5, -3).sway(Z, -4, 2.5F, 0).feel(2, 0.3F, 1, 25).done()
                .twitch("cheek_frill_left", Y, 12, 5).twitch("cheek_frill_right", Y, -12, 5.5F)
                .lean("body_1", 0.025F, 1, 3, 15)
                .blink(5F, 0.2F, "eye_left", "eye_right")
                .runSpeed(8)
                .build();
    }
}
