package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Seam Crawler's life layer: a quick pulse in its abdomen, fangs that twitch, the head tracking its prey. */
public final class SeamCrawlerLife {
    private SeamCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("seam_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(35, 25, 7)
                .breathe("abdomen", 1.6F, 0.05F)
                .twitch("fang_left", Y, 8, 3).twitch("fang_right", Y, -8, 3.3F).twitch("spinnerets", X, 10, 5)
                .runSpeed(5)
                .build();
    }
}
