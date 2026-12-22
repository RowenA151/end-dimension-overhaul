package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** A Veilwing's life layer: slow and level. Its long neck carries its gaze, its tail and streamers trail wide, it seldom blinks. */
public final class SkyDragonLife {
    private SkyDragonLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("sky_dragon")
                .look("neck_2", 0.2F, 0.15F).look("neck_3", 0.25F, 0.2F).look("neck_4", 0.25F, 0.25F).look("head", 0.35F, 0.4F).lookLimits(100, 50, 1.2F)
                .breathe("chest", 6.0F, 0.025F, 0.02F, 0.02F, 0.8F, 0)
                .chain("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_7", "tail_8", "tail_fin").turn(Y, 0.03F, 0.7F).drag(0.3F, -0.6F)
                .sway(Y, 1.4F, 8, 0.5F).feel(0.8F, 0.6F, 1.1F, 8).done()
                .lean("body", 0.006F, 0.8F, 2.5F, 25)
                .twitch("frill_left", X, 5, 6).twitch("frill_right", X, 5, 6)
                .blink(8.0F, 0.35F, "eye_left", "eye_right")
                .runSpeed(16)
                .build();
    }
}
