package io.github.rowena151.endoverhaul.anim.life.creatures;

import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import static io.github.rowena151.endoverhaul.anim.life.LifeProfile.Axis.*;

/**
 * The Void Mote's life layer: a pulsing core, a trail that streams behind its flight and leans into its turns, and the
 * steady turning of its lattice frames (against each other) and its sparks round the core (each at its own speed).
 */
public final class VoidMoteLife {
    private VoidMoteLife() {}

    public static LifeProfile profile() {
        return LifeProfile.of("void_mote")
                .breathe("core", 1.8F, 0.08F, 0.08F, 0.08F, 0, 0)
                .chain("trail").turn(Y, 0.1F, 3).drag(8, -8).feel(1.8F, 0.4F, 1, 30).done()
                .spin("lattice", Y, 70).spin("lattice_inner", Y, -150)
                .spin("spark_1", Y, -80).spin("spark_2", Y, 140).spin("spark_3", Y, -110)
                .runSpeed(6)
                .build();
    }
}
