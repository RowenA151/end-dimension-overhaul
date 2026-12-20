package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Shellward's life layer: the Shellless's head turning toward you when it is out (its brow following a little),
 * its Eye blinking, the soft body breathing, the tendrils flicking; the two broken binding chains swinging behind its
 * walk and out on a turn; the heavy box leaning only a little into a start or a stop (its feet are planted by the clips).
 */
public final class ShellwardLife {
    private ShellwardLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("shellward")
                .look("head", 0.75F, 0.6F).lookLimits(40, 22, 3)
                .breathe("soft", 3.2F, 0.04F)
                .blink(5, 0.16F, "eye")
                .chain("chain_l", "chain_l2").turn(Z, -0.04F, 1).drag(6, 3).feel(2.4F, 0.22F, 1.3F, 28).done()
                .chain("chain_r", "chain_r2").turn(Z, -0.04F, 1).drag(6, 3).feel(2.6F, 0.22F, 1.3F, 28).done()
                .lean("body", 0.003F, 0.2F, 0, 1.5F)
                .twitch("tendril_l", X, 10, 3.5F).twitch("tendril_r", X, 10, 4.2F).twitch("brow", X, 4, 6)
                .runSpeed(2.2F)
                .build();
    }
}
