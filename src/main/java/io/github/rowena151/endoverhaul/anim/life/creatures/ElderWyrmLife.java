package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Elder Wyrm's life layer: a slow gaze through its long neck, its breath, a slow blink and the flick of a frill. Its long body and all that trails is {@code anim/motion/SerpentMotion}'s. */
public final class ElderWyrmLife {
    private ElderWyrmLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("elder_wyrm")
                .look("neck_1", 0.1F, 0.1F).look("neck_2", 0.2F, 0.2F).look("neck_3", 0.2F, 0.2F).look("head", 0.5F, 0.5F).lookLimits(60, 32, 2)
                .breathe("body_3", 4.2F, 0.03F).breathe("body_4", 4.2F, 0.025F)
                .twitch("frill_left", Y, 10, 6).twitch("frill_right", Y, -10, 6.5F)
                .blink(7F, 0.32F, "eye_left", "eye_right")
                .build();
    }
}
