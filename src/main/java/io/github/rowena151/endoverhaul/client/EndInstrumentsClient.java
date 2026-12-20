package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.EyrieSense;
import io.github.rowena151.endoverhaul.item.EndInstruments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The vanilla Compass and Clock in the End (2026-12-18). A plain compass (no lodestone tracker) points at the nearest
 * living Eyrie the server named ({@link EyrieSense}); a lodestone compass stays vanilla. A clock shows the Overworld's
 * time of day (the End's day time follows the Overworld's). Everywhere else both are vanilla.
 */
public final class EndInstrumentsClient {
    private EndInstrumentsClient() {}

    private static final ResourceLocation ANGLE = ResourceLocation.withDefaultNamespace("angle");
    private static final ResourceLocation TIME = ResourceLocation.withDefaultNamespace("time");

    /** Client setup (main thread): replace the compass and clock properties, wrapping vanilla's. */
    static void register() {
        // Vanilla's compass target, plus the Eyrie in the End for a compass with no lodestone tracker.
        ItemProperties.register(Items.COMPASS, ANGLE, new CompassItemPropertyFunction((level, stack, entity) -> {
            var tracker = stack.get(DataComponents.LODESTONE_TRACKER);
            if (tracker != null) return tracker.target().orElse(null);
            if (Level.END.equals(level.dimension()) && EndOverhaulConfig.compassFindsEyrie() && EyrieSense.clientEyrie != null)
                return GlobalPos.of(Level.END, EyrieSense.clientEyrie);
            return CompassItem.getSpawnPosition(level);
        }));
        ItemPropertyFunction vanillaClock = ItemProperties.getProperty(new ItemStack(Items.CLOCK), TIME);
        EndInstruments.Wobble wobble = new EndInstruments.Wobble();
        ItemProperties.register(Items.CLOCK, TIME, new ClampedItemPropertyFunction() {
            @Override
            public float unclampedCall(ItemStack stack, ClientLevel level, LivingEntity living, int seed) {
                Entity entity = living != null ? living : stack.getEntityRepresentation();
                ClientLevel at = level == null && entity != null && entity.level() instanceof ClientLevel cl ? cl : level;
                if (at != null && entity != null && Level.END.equals(at.dimension()) && EndOverhaulConfig.clockInEnd())
                    return (float) wobble.step(at.getGameTime(), EndInstruments.overworldTimeOfDay(at.getDayTime()));
                return vanillaClock == null ? 0.0F : vanillaClock.call(stack, level, living, seed);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> EyrieSense.clientEyrie = null);
        NeoForge.EVENT_BUS.addListener(EndInstrumentsClient::onTooltip);
    }

    /** One line on the vanilla Compass, Clock and Goat Horn saying what they do in this End. */
    private static void onTooltip(ItemTooltipEvent e) {
        String key = e.getItemStack().is(Items.COMPASS) && !e.getItemStack().has(DataComponents.LODESTONE_TRACKER) && EndOverhaulConfig.compassFindsEyrie()
                ? "tooltip.endoverhaul.compass" : e.getItemStack().is(Items.CLOCK) && EndOverhaulConfig.clockInEnd() ? "tooltip.endoverhaul.clock"
                : e.getItemStack().is(Items.GOAT_HORN) ? "tooltip.endoverhaul.goat_horn" : null;
        if (key != null) e.getToolTip().add(Math.min(1, e.getToolTip().size()), Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
