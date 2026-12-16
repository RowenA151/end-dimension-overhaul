package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Seam Crawler's life layer: a quick pulse in its abdomen, fangs that twitch, the head tracking its prey, the
 * abdomen swinging out behind a turn and settling with a shiver after a burst. No sway: its stillness is the point
 * (the idle clips hold it dead still and break that with sudden small moves), and the legs are planted by the clips.
 */
public final class SeamCrawlerLife {
    private SeamCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("seam_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(35, 25, 7)
                .breathe("abdomen", 1.6F, 0.05F)
                .chain("abdomen").turn(Y, 0.03F, 1).feel(2.2F, 0.3F, 1, 14).done()
                .lean("body", 0.006F, 0.4F, 0, 4)
                .twitch("fang_left", Y, 8, 3).twitch("fang_right", Y, -8, 3.3F).twitch("spinnerets", X, 10, 5)
                .runSpeed(4)
                .build();
    }
}
