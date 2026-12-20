package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Puffwisp's life layer: a swelling sac breath, tendrils that stream behind its drift, and its body tipping a
 * little as it speeds up or slows and as it rises or sinks (a balloon does not bank into turns).
 */
public final class PuffwispLife {
    private PuffwispLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("puffwisp")
                .breathe("sac", 3.4F, 0.06F, 0.05F, 0.06F, 0, 0)
                .breathe("heart", 1.1F, 0.08F, 0.08F, 0.08F, 0, 0)
                .chain("tendril_1_1", "tendril_1_2", "tendril_1_3").turn(Z, 0.04F, 2).drag(6, -6).sway(X, 4, 3, 0.8F).feel(1.3F, 0.4F, 1.15F, 18).done()
                .chain("tendril_2_1", "tendril_2_2", "tendril_2_3").turn(Z, 0.04F, 2).drag(6, -6).sway(X, 4, 3.4F, 0.8F).feel(1.3F, 0.4F, 1.15F, 18).done()
                .chain("tendril_3_1", "tendril_3_2", "tendril_3_3").turn(Z, 0.04F, 2).drag(6, -6).sway(Z, 4, 3.1F, 0.8F).feel(1.3F, 0.4F, 1.15F, 18).done()
                .chain("tendril_4_1", "tendril_4_2", "tendril_4_3").turn(Z, 0.04F, 2).drag(6, -6).sway(Z, 4, 3.7F, 0.8F).feel(1.3F, 0.4F, 1.15F, 18).done()
                .chain("tendril_5_1", "tendril_5_2", "tendril_5_3").turn(Z, 0.04F, 2).drag(6, -6).sway(X, 4, 2.9F, 0.8F).feel(1.3F, 0.4F, 1.15F, 18).done()
                .lean("body", 0, 1.5F, 3, 10)
                .runSpeed(3)
                .build();
    }
}
