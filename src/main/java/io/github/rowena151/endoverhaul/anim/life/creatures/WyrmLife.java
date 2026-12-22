package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Wyrm's life layer: its gaze, its breath, its blink and the flick of a frill. Its long body and all that trails is {@code anim/motion/SerpentMotion}'s. */
public final class WyrmLife {
    private WyrmLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("wyrm")
                .look("neck_1", 0.2F, 0.2F).look("neck_2", 0.2F, 0.2F).look("head", 0.6F, 0.6F).lookLimits(60, 35, 3)
                .breathe("body_2", 3.2F, 0.03F).breathe("body_3", 3.2F, 0.025F)
                .twitch("frill_left", Y, 12, 5).twitch("frill_right", Y, -12, 5.5F)
                .blink(5F, 0.2F, "eye_left", "eye_right")
                .build();
    }
}
