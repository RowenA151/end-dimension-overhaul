package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;

/**
 * How strongly our creatures' added light ({@code RenderType.eyes}) is drawn under a shader pack. Packs take the colour of
 * such light to a power (1.5 in Complementary, 2.2 in BSL) before they add it, so light that fades in shows late and
 * soft light is weak; some then make it stronger again (BSL), so how much of it is right is the player's to say.
 */
final class PackGlow {
    private PackGlow() {}

    /** {@code strength} of a glow, where past 1 it is drawn again: more of it under a pack. */
    static float strength(float strength) {
        return DeckMesh.shaderPackInUse() ? strength * LookConfig.GLOW_PACK.f() : strength;
    }

    /** One colour (0..1) of light that fades: raised under a pack, so that it comes out of the pack's power about as it went in. */
    static float fade(float v) {
        return v > 0 && DeckMesh.shaderPackInUse() ? (float) Math.pow(Math.min(1, v), 0.55) : v;
    }
}
