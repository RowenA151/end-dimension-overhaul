package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Shellless Shulker's life layer: a soft breathing body, its dome tilting to look, a trailing tail; the dome (a lid
 * hinged at the back) wobbles on a soft spring as the body speeds up, turns, rises and falls, and the body leans into
 * its run. The clips carry the bigger jelly motion (their own springs, planted feet), so this stays small.
 */
public final class ShelllessLife {
    private ShelllessLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("shellless_shulker")
                .look("dome", 0.5F, 0.4F).lookLimits(40, 25, 3)
                .blink(5, 0.2F, "eye_left", "eye_right")
                .breathe("body", 2.8F, 0.06F, 0.04F, 0.06F, 0, 0)
                .chain("tail").turn(Y, 0.08F, 2).drag(6, 0).sway(Y, 4, 2.4F, 0).feel(2.2F, 0.35F, 1, 25).done()
                .chain("dome").turn(Z, 0.01F, 1).drag(1.2F, 2.5F).feel(3.2F, 0.3F, 1, 12).done()
                .lean("body", 0.006F, 0.6F, 0, 6)
                .runSpeed(3)
                .build();
    }
}
