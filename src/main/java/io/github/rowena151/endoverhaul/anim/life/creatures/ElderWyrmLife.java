package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Elder Wyrm's life layer: a slow gaze through its two-part neck, deep flank breath, the long body and tail fan rippling after its turns, whiskers, beard and frills trailing. */
public final class ElderWyrmLife {
    private ElderWyrmLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("elder_wyrm")
                .look("neck_2", 0.3F, 0.3F).look("head", 0.55F, 0.55F).lookLimits(55, 30, 2)
                .breathe("body_2", 4.2F, 0.03F)
                .chain("body_4", "body_5", "body_6", "body_7", "body_8", "tail_tip").turn(Y, 0.02F, 0.8F).drag(0, -0.7F).sway(Y, 1.2F, 4.5F, 0.6F).feel(1.2F, 0.5F, 1.0F, 10).done()
                .chain("whisker_left", "whisker_left_tip").turn(Y, 0.05F, 1).drag(5, -3).sway(Z, 4, 2.6F, 0.4F).feel(2, 0.3F, 1, 25).done()
                .chain("whisker_right", "whisker_right_tip").turn(Y, 0.05F, 1).drag(5, -3).sway(Z, -4, 2.8F, 0.4F).feel(2, 0.3F, 1, 25).done()
                .twitch("cheek_frill_left", Y, 10, 6).twitch("cheek_frill_right", Y, -10, 6.5F)
                .lean("body_1", 0.02F, 1, 3, 12)
                .runSpeed(6)
                .build();
    }
}
