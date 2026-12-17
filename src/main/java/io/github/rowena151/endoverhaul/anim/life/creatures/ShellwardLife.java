package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Shellward's life layer: the soft head turning toward you when it is out, the flesh breathing, its two binding chains trailing its walk. */
public final class ShellwardLife {
    private ShellwardLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("shellward")
                .look("head", 0.7F, 0.5F).lookLimits(40, 20, 4)
                .breathe("soft", 3.2F, 0.04F)
                .chain("chain_l").drag(5, 2).feel(3.0F, 0.25F, 1, 20).done()
                .chain("chain_r").drag(5, 2).feel(3.2F, 0.25F, 1, 20).done()
                .lean("body", 0.004F, 0.3F, 0, 3)
                .twitch("eye", X, 6, 4)
                .runSpeed(2.0F)
                .build();
    }
}
