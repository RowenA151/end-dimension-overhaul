package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The domain's boundary made visible: inside an active domain, a drifting layer of dragon's breath hangs at the tide's
 * height around the player. Reaching it is the way out of the Chain Posts' reach.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
public final class BreathLayer {
    private BreathLayer() {}

    private static final int RADIUS = 40;
    private static final int PER_TICK = 24;
    private static final double SHOW_WITHIN = 80;

    private static final double WISPS_WITHIN = 96;

    /**
     * Breath clouds on the ground (the breath storm's and the dragon's own) draw only a thin scatter of vanilla particles,
     * lost against the End's dark at any distance: give each a rising plume so it reads from across an Eyrie.
     */
    private static void wisps(Minecraft mc) {
        var box = mc.player.getBoundingBox().inflate(WISPS_WITHIN);
        RandomSource r = mc.level.random;
        for (var cloud : mc.level.getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, box,
                c -> c.isAlive() && !c.isWaiting() && c.getParticle().getType() == ParticleTypes.DRAGON_BREATH)) {
            float radius = cloud.getRadius();
            for (int i = 0; i < 4; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * radius;
                mc.level.addParticle(ParticleTypes.DRAGON_BREATH, true, cloud.getX() + Math.cos(a) * d, cloud.getY() + r.nextDouble() * 1.5,
                        cloud.getZ() + Math.sin(a) * d, 0.0, 0.03 + r.nextDouble() * 0.04, 0.0);
            }
        }
    }

    @SubscribeEvent
    static void loggedOut(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) {
        DomainSync.clientInDomain = false;
        DomainSync.clientLayerRadius = 0;
        DomainSync.clientLayerX = 0;
        DomainSync.clientLayerZ = 0;
        DomainSync.clientStorm = DomainSync.Storm.WHOLE;
        DomainSync.clientSources = java.util.List.of();
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.dimension() != Level.END) return;
        // both layers use forced particles to get past vanilla's 32-block cut-off (why clouds vanished at range);
        // forcing also skips the Particles: Minimal setting, so honour it here
        if (mc.options.particles().get() == net.minecraft.client.ParticleStatus.MINIMAL) return;
        wisps(mc);
        if (DomainSync.clientLife(mc.level.dimension(), mc.player.getX(), mc.player.getZ()) <= 0) return;
        double cloud = BreathTide.height(mc.level.getDayTime(), DomainSync.clientCloudMean, DomainSync.clientTideAmplitude);
        if (Math.abs(mc.player.getY() - cloud) > SHOW_WITHIN) return;
        RandomSource r = mc.level.random;
        // As thick as the life round the player (V1-A): a domain's edge, or a domain whose dragon was lately killed, thins it.
        double life = DomainSync.clientLife(mc.level.dimension(), mc.player.getX(), mc.player.getZ());
        for (int i = 0; i < PER_TICK; i++) {
            if (r.nextDouble() >= life) continue;
            double x = mc.player.getX() + (r.nextDouble() * 2 - 1) * RADIUS;
            double z = mc.player.getZ() + (r.nextDouble() * 2 - 1) * RADIUS;
            double y = cloud + r.nextGaussian() * 1.5;
            mc.level.addParticle(ParticleTypes.DRAGON_BREATH, true, x, y, z, (r.nextDouble() - 0.5) * 0.02, 0.0, (r.nextDouble() - 0.5) * 0.02);
        }
    }
}
