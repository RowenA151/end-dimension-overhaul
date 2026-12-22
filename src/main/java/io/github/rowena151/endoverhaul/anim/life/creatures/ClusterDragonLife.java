package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The dragon's life layer: its long neck carries its gaze, the chest heaves, the tail trails every turn, the jaw snorts. */
public final class ClusterDragonLife {
    private ClusterDragonLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("cluster_dragon")
                .look("neck_2", 0.15F, 0.15F).look("neck_3", 0.2F, 0.2F).look("neck_4", 0.25F, 0.25F).look("head", 0.4F, 0.4F).lookLimits(70, 40, 1.5F)
                .breathe("chest", 5, 0.035F, 0.02F, 0.03F, 1.2F, 0)
                .chain("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_7", "tail_8", "tail_fin").turn(Y, 0.02F, 0.6F).drag(0.3F, -0.6F)
                .sway(Y, 1.6F, 6, 0.45F).feel(1.1F, 0.55F, 1.08F, 8).done()
                .lean("body", 0.006F, 0.8F, 2.5F, 25)
                .twitch("jaw", X, 4, 7) // a snort: the jaw parts a little now and then, whatever it is doing
                .blink(6.5F, 0.3F, "eye_left", "eye_right")
                .runSpeed(16)
                .build();
    }
}
