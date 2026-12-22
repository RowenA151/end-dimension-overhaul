package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Bellfish's life layer: it pouts as it breathes, its two veils trail each turn, and the fat body rolls into them. */
public final class BellfishLife {
    private BellfishLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("bellfish")
                .breathe("mouth", 2.1F, 0.10F, 0.14F, 0, 0, 0)
                .chain("veil_u", "veil_u_tip").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(Y, 4, 2.8F, 0.7F).feel(1.6F, 0.4F, 1.15F, 24).done()
                .chain("veil_d", "veil_d_tip").turn(Y, 0.05F, 1.5F).drag(1, -1).sway(Y, 4, 3.1F, 0.7F).feel(1.6F, 0.4F, 1.15F, 24).done()
                .twitch("fin_l", Z, 8, 3.3F).twitch("fin_r", Z, 8, 3.9F)
                .lean("body", 0.03F, 1.5F, 3, 16)
                .runSpeed(5)
                .build();
    }
}
