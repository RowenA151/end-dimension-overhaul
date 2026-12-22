package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** What it looks like with your eyes under Void Tears: closed in like water, in the pool's own colour, darkened. */
final class TearsView {
    private TearsView() {}

    /** How much of the pool's colour its depths keep. */
    private static final float SHADE = 0.65F;

    /** Before {@link CloseFog}, which reads the fog all the others leave and keeps it under Distant Horizons and shader packs. */
    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, ViewportEvent.RenderFog.class, e -> {
            if (!under(e.getCamera())) return;
            e.setNearPlaneDistance(-6);
            e.setFarPlaneDistance(HangingWatersConfig.waterFogEnd());
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ViewportEvent.ComputeFogColor e) -> {
            if (!under(e.getCamera())) return;
            int c = BiomeColors.getAverageWaterColor(e.getCamera().getEntity().level(), e.getCamera().getBlockPosition());
            e.setRed((c >> 16 & 255) / 255F * SHADE);
            e.setGreen((c >> 8 & 255) / 255F * SHADE);
            e.setBlue((c & 255) / 255F * SHADE);
        });
    }

    private static boolean under(Camera camera) {
        if (!camera.isInitialized() || camera.getEntity() instanceof LivingEntity l && (l.hasEffect(MobEffects.BLINDNESS) || l.hasEffect(MobEffects.DARKNESS))) return false;
        BlockPos at = camera.getBlockPosition();
        var level = camera.getEntity().level();
        var fluid = level.getFluidState(at);
        return fluid.getFluidType() == ModFluids.VOID_TEARS_TYPE.get() && camera.getPosition().y < at.getY() + fluid.getHeight(level, at);
    }
}
