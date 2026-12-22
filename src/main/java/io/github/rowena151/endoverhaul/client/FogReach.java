package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

/**
 * The terrain fog's start and end, for the sheets and seas that are built out to it. Distant Horizons takes the vanilla fog
 * away by pushing its planes to 4.2e14 and 4.2e19 blocks (its own fog covers its far land instead), and a mesh sized by
 * those overflows: it came out empty, or never ended. Any fog past the far plane counts as none, and the reach is then the
 * land's own edge, where the game's plain fog would have stood.
 *
 * @param end always past {@code start}
 */
record FogReach(float start, float end) {
    /** This frame's. */
    static FogReach now() {
        FogReach plain = plain();
        // where the End's air lies over far land too, all of ours thins into the sky with it, not at the loaded chunks' rim
        if (FarLand.airy() && RenderSystem.getShaderFogEnd() > FAR) {
            float edge = Minecraft.getInstance().options.getEffectiveRenderDistance() * 64 * 0.9F;
            return new FogReach(Math.min(FarLand.airStart(), edge * 0.5F), Math.max(plain.end, Math.min(FarLand.airEnd(), edge)));
        }
        return plain;
    }

    /** Past this a fog counts as taken away. */
    private static final float FAR = 100_000;

    private static FogReach plain() {
        return of(RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd(), Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
    }

    /** The planes to build to for fog set to {@code start} and {@code end}, with land drawn out to {@code land} blocks. */
    static FogReach of(float start, float end, float land) {
        // the far plane is 4 render distances out (GameRenderer.getDepthFar); the negation takes NaN too; vanilla's own "no fog" moves only the start
        if (!(end <= land * 4 && start <= land * 4)) return new FogReach(land - Math.clamp(land / 10, 4.0F, 64.0F), land);
        return new FogReach(start, Math.max(start + 1, end));
    }
}
