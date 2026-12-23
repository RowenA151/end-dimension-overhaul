package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModGear;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** How the ranged gear and the Shell Shield are drawn: the crossbow and shield models' states, the chains and the arrow. */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GearClient {
    private GearClient() {}

    private static ShellShieldRenderer shell;

    private static ShellShieldRenderer shell() {
        if (shell == null) shell = new ShellShieldRenderer();
        return shell;
    }

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            Item bow = ModGear.CHAIN_CROSSBOW.get();
            prop(bow, "pull", (s, l, who, i) -> who == null || CrossbowItem.isCharged(s) ? 0
                    : (s.getUseDuration(who) - who.getUseItemRemainingTicks()) / (float) CrossbowItem.getChargeDuration(s, who));
            prop(bow, "pulling", (s, l, who, i) -> who != null && who.isUsingItem() && who.getUseItem() == s && !CrossbowItem.isCharged(s) ? 1 : 0);
            prop(bow, "charged", (s, l, who, i) -> CrossbowItem.isCharged(s) ? 1 : 0);
            prop(bow, "firework", (s, l, who, i) -> {
                var shots = s.get(DataComponents.CHARGED_PROJECTILES);
                return shots != null && shots.contains(Items.FIREWORK_ROCKET) ? 1 : 0;
            });
            prop(ModGear.SHELL_SHIELD.get(), "blocking", (s, l, who, i) -> who != null && who.isUsingItem() && who.getUseItem() == s ? 1 : 0);
        });
    }

    @SuppressWarnings("deprecation")
    private static void prop(Item item, String name, net.minecraft.client.renderer.item.ItemPropertyFunction f) {
        ItemProperties.register(item, ResourceLocation.withDefaultNamespace(name), f);
    }

    @SubscribeEvent
    static void extensions(RegisterClientExtensionsEvent e) {
        e.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return shell();
            }
        }, ModGear.SHELL_SHIELD.get());
    }

    @SubscribeEvent
    static void reload(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) m -> {
            if (shell != null) shell.onResourceManagerReload(m);
        });
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModGear.GEAR_CHAIN.get(), GearChainRenderer::new);
        e.registerEntityRenderer(ModGear.CHAINED_ARROW_ENTITY.get(), ChainedArrowRenderer::new);
    }
}
