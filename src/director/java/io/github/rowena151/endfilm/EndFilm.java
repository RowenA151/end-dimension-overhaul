package io.github.rowena151.endfilm;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** Dev tool, never shipped: see {@link Director}. */
@Mod(value = "endfilm", dist = Dist.CLIENT)
public final class EndFilm {
    public EndFilm() {
        Director.register();
    }
}
