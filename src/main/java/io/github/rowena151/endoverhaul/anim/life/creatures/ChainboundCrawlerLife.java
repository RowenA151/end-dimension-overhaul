package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Chainbound Crawler's life layer: the Seam Crawler's (the head tracking its prey, the abdomen swinging out behind
 * a turn, the fangs twitching) on a heavier, plated body that breathes slower; and its long trailing chain, which drags
 * back as it goes, swings out wide on a turn and sways and settles link by link when it stops. The plates knock now
 * and then on their rivets.
 */
public final class ChainboundCrawlerLife {
    private ChainboundCrawlerLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("chainbound_crawler")
                .look("head", 0.8F, 0.6F).lookLimits(35, 25, 5)
                .breathe("abdomen", 2.4F, 0.04F)
                .chain("abdomen").turn(Y, 0.025F, 1).feel(2.0F, 0.35F, 1, 12).done()
                .chain("chain_1", "chain_2", "chain_3", "chain_4", "chain_5").turn(Y, 0.05F, 2).drag(3, 2).sway(Y, 1.5F, 3.0F, 0.6F)
                        .feel(1.8F, 0.25F, 1.2F, 30).done()
                .lean("body", 0.005F, 0.3F, 0, 3)
                .twitch("fang_left", Y, 8, 3).twitch("fang_right", Y, -8, 3.3F).twitch("plate_back", X, 2, 7)
                .runSpeed(4)
                .build();
    }
}
