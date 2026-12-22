package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Reedlance's life layer: a long spine that bends out of each turn, its leafy fins stirring as weed does. */
public final class ReedlanceLife {
    private ReedlanceLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("reedlance")
                .chain("body_2", "body_3", "body_4", "body_5", "tail").turn(Y, 0.04F, 1.5F).sway(Y, 1.5F, 3.6F, 0.6F).feel(2.4F, 0.4F, 1.2F, 16).done()
                .twitch("leaf_1", Z, 7, 3.45F)
                .twitch("leaf_2", Z, 7, 3.80F)
                .twitch("leaf_3", Z, 7, 4.15F)
                .twitch("leaf_4", Z, 7, 4.50F)
                .twitch("leaf_5", Z, 7, 4.85F)
                .twitch("leaf_6", Z, 7, 5.20F)
                .twitch("fin_l", Z, 7, 3.7F).twitch("fin_r", Z, 7, 4.4F)
                .lean("body", 0.03F, 1.0F, 2, 20)
                .runSpeed(8)
                .build();
    }
}
