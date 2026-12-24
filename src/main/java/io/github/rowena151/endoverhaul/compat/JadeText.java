package io.github.rowena151.endoverhaul.compat;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import snownee.jade.api.ITooltip;

/**
 * Adds a line to Jade's box and breaks it where it gets too wide: Jade never wraps, so a long line, or a short one with a
 * large GUI scale, ran off the screen (Rowen, 2026-12-24). Client only: call it from {@code appendTooltip}.
 */
final class JadeText {
    /** The widest a line may be: in GUI pixels, and as a share of the screen (Jade's box also holds an icon). */
    private static final int WIDEST = 200;
    private static final float SHARE = 0.45F;

    private JadeText() {}

    static void add(ITooltip t, Component line) {
        Minecraft mc = Minecraft.getInstance();
        int width = Math.max(60, Math.min(WIDEST, (int) (mc.getWindow().getGuiScaledWidth() * SHARE)));
        if (mc.font.width(line) <= width) {
            t.add(line);
            return;
        }
        for (FormattedText part : mc.font.getSplitter().splitLines(line, width, Style.EMPTY)) t.add(component(part));
    }

    private static Component component(FormattedText part) {
        MutableComponent whole = Component.empty();
        part.visit((style, text) -> {
            whole.append(Component.literal(text).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return whole;
    }
}
