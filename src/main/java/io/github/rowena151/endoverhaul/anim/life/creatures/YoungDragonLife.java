package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** An Eyas's life layer: quick breath, quick looks, ears and tail tuft never still, a bright blink. */
public final class YoungDragonLife {
    private YoungDragonLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("young_dragon")
                .look("neck_3", 0.15F, 0.15F).look("neck_4", 0.25F, 0.25F).look("head", 0.6F, 0.6F).lookLimits(85, 50, 4.0F)
                .breathe("chest", 1.9F, 0.035F, 0.03F, 0.02F, 0.6F, 0)
                .chain("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_7", "tail_8", "tail_fin").turn(Y, 0.03F, 0.8F).drag(0.4F, -0.8F)
                .sway(Y, 1.8F, 3, 0.45F).feel(1.8F, 0.45F, 1.1F, 9).done()
                .lean("body", 0.01F, 1.0F, 3.5F, 25)
                .twitch("frill_left", Y, 12, 3).twitch("frill_right", Y, 12, 3)
                .twitch("fin_left", Y, 9, 4).twitch("fin_right", Y, 9, 4)
                .blink(2.8F, 0.16F, "eye_left", "eye_right")
                .runSpeed(18)
                .build();
    }
}
