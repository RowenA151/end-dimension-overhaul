package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Gloamfish's life layer: its lamp lags on its stalk behind every turn, its jaw works, and its long fins trail. */
public final class GloamfishLife {
    private GloamfishLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("gloamfish")
                .breathe("jaw", 2.4F, 0, 0, 0, 5, 0)
                .breathe("belly", 2.4F, 0.05F, 0.04F, 0.02F, 0, 0)
                .chain("stalk", "stalk_tip").turn(Y, 0.06F, 2).drag(1.5F, -2).sway(X, 6, 3.1F, 0.8F).feel(1.6F, 0.35F, 1.3F, 30).done()
                .chain("tail", "tail_tip").turn(Y, 0.05F, 1.5F).sway(Y, 3, 2.6F, 0.7F).feel(2, 0.4F, 1.15F, 22).done()
                .chain("veil_l", "veil_l_tip").turn(Y, 0.03F, 1).drag(2, -2).sway(Z, 5, 3.4F, 0.7F).feel(1.6F, 0.4F, 1.2F, 24).done()
                .chain("veil_r", "veil_r_tip").turn(Y, 0.03F, 1).drag(2, -2).sway(Z, 5, 3.7F, 0.7F).feel(1.6F, 0.4F, 1.2F, 24).done()
                .lean("body", 0.02F, 1.2F, 3, 14)
                .runSpeed(5)
                .build();
    }
}
