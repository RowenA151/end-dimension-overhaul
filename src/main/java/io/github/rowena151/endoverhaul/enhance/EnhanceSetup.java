package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.anchored.AnchoredItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Hooks up everything enhancements do, and what an enhanced item and a charged material say about themselves. */
public final class EnhanceSetup {
    private EnhanceSetup() {}

    public static void register() {
        AnchoredItems.register();
        HeldEffects.register();
        ShotEffects.register();
        WornEffects.register();
        Unseen.register();
        Charging.register();
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> Blows.endOfTick());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> Blows.forget());
        NeoForge.EVENT_BUS.addListener(EnhanceSetup::tooltip);
        // A Pinstone, a Drift Crystal, a chain or dust used on a block would be gone with its charge.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if (Charged.is(e.getItemStack())) e.setUseItem(net.neoforged.neoforge.common.util.TriState.FALSE);
        });
    }

    /** Under the name: each enhancement and, in a line, what it does on this kind of gear. */
    private static void tooltip(ItemTooltipEvent e) {
        var stack = e.getItemStack();
        List<Component> lines = e.getToolTip();
        if (Charged.is(stack)) {
            Enhancement on = Enhancement.of(stack);
            if (on != null) lines.add(1, Component.translatable("tooltip.endoverhaul.charged", on.title(1)).withStyle(ChatFormatting.DARK_PURPLE));
            return;
        }
        Enhancements on = Enhancements.on(stack);
        GearKind kind = on.all().isEmpty() ? null : GearKind.of(stack);
        if (kind == null) return;
        int at = 1;
        for (var x : on.levels().entrySet()) {
            lines.add(at++, x.getKey().title(x.getValue()).withStyle(s -> s.withColor(x.getKey().color())));
            lines.add(at++, CommonComponents.space().append(Component.translatable("enhancement.endoverhaul." + x.getKey().getSerializedName() + "." + kind.id()).withStyle(ChatFormatting.DARK_GRAY)));
        }
    }
}
