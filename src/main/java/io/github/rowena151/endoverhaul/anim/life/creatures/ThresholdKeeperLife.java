package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Threshold Keeper's life layer: a heavy, slow-turning head, a deep chest breath, the chain swinging from its hand, a hand that flexes, a visor that grinds. */
public final class ThresholdKeeperLife {
    private ThresholdKeeperLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("threshold_keeper")
                .look("chest", 0.2F, 0.1F).look("head", 0.8F, 0.9F).lookLimits(55, 30, 2)
                .breathe("chest", 4, 0.03F, 0.02F, 0.03F, 1, 0)
                .chain("chain_1", "chain_2", "chain_3", "keystone").turn(Z, 0.03F, 1).drag(5, -3).sway(Z, 1.5F, 3.5F, 0.5F).feel(1.4F, 0.35F, 1.1F, 15).done()
                // the free (left) hand flexes now and then; the visor grinds a fraction, stone on stone
                .twitch("hand_left", X, 7, 6).twitch("visor_top", X, 3, 9)
                .runSpeed(5)
                .build();
    }
}
