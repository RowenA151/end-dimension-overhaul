package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.life.LifeEnv;
import io.github.rowena151.endoverhaul.life.LifeRules;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * A Duskcap cap's glow, switched a whole cap at a time (docs/11, V1-I). Since life catch-up (Dec 21) the switching is
 * life catch-up's ({@link io.github.rowena151.endoverhaul.life.LifeCatchup}, rule {@link LifeRules#settleCap}): world
 * gen grows caps lit or dim by the seeded life, and loaded forests follow the live life with the rest of the land, in
 * its budget. This is the one-cap entry point for game tests and the admin side. Server thread only.
 */
public final class DuskcapGlow {
    private DuskcapGlow() {}

    /** The cap holding {@code start} takes the glow the live life at its middle asks for, all at once. Returns the cap's blocks. */
    public static Set<BlockPos> settle(ServerLevel level, BlockPos start) {
        var t = LifeEnv.thresholds();
        return LifeRules.settleCap(level, start, p -> LifeEnv.END.look(level, p, t), new int[1]);
    }
}
