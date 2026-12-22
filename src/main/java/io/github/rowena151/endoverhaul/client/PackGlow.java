package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * How strongly our creatures' added light ({@code RenderType.eyes}) is drawn under a shader pack. Packs take the colour of
 * such light to a power (1.5 in Complementary, 2.2 in BSL) before they add it, so light that fades in shows late and
 * soft light is weak; some then make it stronger again (BSL), so how much of it is right is the player's to say.
 */
final class PackGlow {
    private PackGlow() {}

    /** The world is being drawn now, not a screen with a creature in it, which no pack touches. */
    private static boolean world;

    static void register() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) world = true;
            else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) world = false;
        });
    }

    static boolean world() {
        return world;
    }

    /** {@code strength} of a glow, where past 1 it is drawn again: more of it under a pack. */
    static float strength(float strength) {
        return world && DeckMesh.shaderPackInUse() ? strength * LookConfig.GLOW_PACK.f() * own() : strength;
    }

    /** Packs that make such light so much stronger that a creature with broad markings came out as one flat block of it, and how much of it is enough there. */
    private static final java.util.Map<String, LookConfig.Num> STRONG = java.util.Map.of("bsl", LookConfig.GLOW_BSL, "solas", LookConfig.GLOW_SOLAS, "bliss", LookConfig.GLOW_BLISS);

    /** The pack's name when {@link #share} was looked up, and that. */
    private static String named = "";
    private static LookConfig.Num share;

    private static float own() {
        String pack = PackScale.packName();
        if (!named.equals(pack)) {
            named = pack;
            share = null;
            String low = pack.toLowerCase(java.util.Locale.ROOT);
            STRONG.forEach((name, much) -> {
                if (low.startsWith(name)) share = much;
            });
        }
        return share == null ? 1 : share.f();
    }

    /** One colour (0..1) of light that fades: raised under a pack, so that it comes out of the pack's power about as it went in. */
    static float fade(float v) {
        return v > 0 && world && DeckMesh.shaderPackInUse() ? (float) Math.pow(Math.min(1, v), 0.55) : v;
    }
}
