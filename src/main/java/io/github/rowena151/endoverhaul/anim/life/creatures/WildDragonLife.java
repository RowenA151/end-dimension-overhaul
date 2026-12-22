package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * A wild dragon's life layer: the Eyrie Dragon's (its neck carries its gaze, the chest heaves, the tail trails every
 * turn), quicker and lighter, with its head frills and tail blades twitching on their own.
 */
public final class WildDragonLife {
    private WildDragonLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("wild_dragon")
                .look("neck_2", 0.15F, 0.15F).look("neck_3", 0.2F, 0.2F).look("neck_4", 0.25F, 0.25F).look("head", 0.45F, 0.45F).lookLimits(80, 45, 2.2F)
                .breathe("chest", 3.6F, 0.03F, 0.02F, 0.025F, 1.0F, 0)
                .chain("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_7", "tail_8", "tail_fin").turn(Y, 0.025F, 0.7F).drag(0.35F, -0.7F)
                .sway(Y, 1.2F, 7, 0.5F).feel(1.2F, 0.5F, 1.1F, 8).done()
                .lean("body", 0.008F, 0.9F, 3.0F, 25)
                .twitch("jaw", X, 4, 6)
                .twitch("frill_left", Y, 6, 4).twitch("frill_right", Y, 6, 4)
                .twitch("fin_left", Y, 8, 6).twitch("fin_right", Y, 8, 6)
                .blink(4.5F, 0.2F, "eye_left", "eye_right")
                .runSpeed(18)
                .build();
    }
}
