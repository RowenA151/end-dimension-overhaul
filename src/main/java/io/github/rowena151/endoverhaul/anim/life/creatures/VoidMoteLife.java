package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/** The Void Mote's life layer: a pulsing core and a trail that streams behind its flight. */
public final class VoidMoteLife {
    private VoidMoteLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("void_mote")
                .breathe("core", 1.8F, 0.08F, 0.08F, 0.08F, 0, 0)
                .chain("trail").turn(Y, 0.1F, 3).drag(8, -8).feel(1.8F, 0.4F, 1, 30).done()
                .runSpeed(6)
                .build();
    }
}
