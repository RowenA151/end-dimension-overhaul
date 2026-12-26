package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.fx.Motes;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.domain.StormFogCurve;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The air Duskcaps make (docs/11, V1-I), on the client. A low lilac mist lies under the caps, as thick as there are caps
 * near (thinning to nothing {@code mushroom.mistClear} blocks above the ground, a little closer and dimmer where life is
 * 0). Where living dragons give the spot life, the caps let spores fall and soft light motes rise under them ({@code
 * mushroom.spores} a tick at full life); where there is none the air is still. Fell the forest and it clears; build with
 * caps and it follows ({@link BlockAir}). The Upfall Crystals' own air lives here too: particles falling upward to them,
 * motes alive, dust quiet.
 */
public final class PatchBiomeAmbience {
    private PatchBiomeAmbience() {}

    private static final float MIST_R = 0.30F, MIST_G = 0.25F, MIST_B = 0.40F;
    /** The mist as last drawn, 0..1 (eased), and its far plane. */
    private static float eased = 0.0F, easedFar = 1024.0F;
    private static long lastNanos;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !clearAir(e.getCamera())) return;
            float s = mist(e.getCamera().getPosition());
            if (s <= 0.002F) return;
            float vanilla = e.getFarPlaneDistance();
            float target = Math.min(vanilla, easedFar);
            float far = Mth.lerp(s, vanilla, target);
            if (far >= vanilla - 0.5F) return;
            float[] planes = StormFogCurve.planes(e.getNearPlaneDistance(), vanilla, target, StormFogCurve.strengthOf(vanilla, target, far), 0.3F);
            e.setNearPlaneDistance(planes[0]);
            e.setFarPlaneDistance(planes[1]);
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (!clearAir(e.getCamera())) return;
            float s = eased * 0.6F;
            if (s <= 0.002F) return;
            e.setRed(e.getRed() + (MIST_R - e.getRed()) * s);
            e.setGreen(e.getGreen() + (MIST_G - e.getGreen()) * s);
            e.setBlue(e.getBlue() + (MIST_B - e.getBlue()) * s);
        });
    }

    /**
     * Whether the mist may touch this frame's fog: the camera in the End, in open air (not water, lava or powder snow),
     * and its entity neither blind nor in the Darkness (their own fog wins). Anything else also drops the eased mist,
     * so it never carries over into another dimension or out of water.
     */
    private static boolean clearAir(net.minecraft.client.Camera camera) {
        ClientLevel level = Minecraft.getInstance().level;
        boolean ok = level != null && level.dimension() == Level.END && camera.getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE
                && !(camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity le
                        && (le.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || le.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)));
        if (!ok) reset();
        return ok;
    }

    /** Forget the mist at once (left the End, or under water): it eases in again from nothing. */
    private static void reset() {
        eased = 0.0F;
        easedFar = 1024.0F;
        lastNanos = 0;
    }

    /** How deep in the Duskcap mist the camera is, 0..1, eased in time; also eases the mist's far plane by the life. */
    private static float mist(net.minecraft.world.phys.Vec3 eye) {
        ClientLevel level = Minecraft.getInstance().level;
        float want = 0.0F, far = easedFar;
        if (level != null && level.dimension() == Level.END) {
            float in = BlockAir.Kind.DUSKCAP.here();
            if (in > 0) {
                float clear = EndOverhaulConfig.mushroomMistClear();
                float up = Mth.clamp(groundBelow(level, eye, clear) / clear, 0.0F, 1.0F);
                want = in * (1.0F - StormFogCurve.smooth(up));
                float life = (float) DomainSync.clientLife(level.dimension(), eye.x, eye.z);
                far = Mth.lerp(life, EndOverhaulConfig.mushroomMistDistanceQuiet(), EndOverhaulConfig.mushroomMistDistance());
            }
        }
        long now = System.nanoTime();
        double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
        lastNanos = now;
        eased = StormFogCurve.ease(eased, want, dt, 2.0);
        easedFar = eased <= 0.002F ? far : StormFogCurve.ease(easedFar, far, dt, 2.0);
        return eased;
    }

    private static float groundBelow(Level level, net.minecraft.world.phys.Vec3 eye, float clear) {
        var pos = new BlockPos.MutableBlockPos(Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z));
        int steps = Mth.ceil(clear);
        for (int i = 0; i <= steps && pos.getY() >= level.getMinBuildHeight(); i++, pos.move(0, -1, 0))
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return (float) (eye.y - (pos.getY() + 1));
        return clear;
    }

    /**
     * The upfall (1.0.0): particles that fall upward to the Upfall Crystals and Clusters hanging over you. Where living
     * dragons give life, glowing motes ({@code invertedShelf.upfallMotes} a tick at full life); where there is none, a slow
     * grey dust ({@code upfallDust}), giving way to the motes as the live life rises. Looks only: a cluster's field is its own.
     */
    private static void upfall(ClientLevel level, double px, double py, double pz) {
        float share = BlockAir.Kind.UPFALL.here();
        if (share <= 0) return;
        double life = DomainSync.clientLife(level.dimension(), px, pz);
        double motes = InvertedShelfConfig.upfallMotes() * life * share, dust = InvertedShelfConfig.upfallDust() * (1 - life) * share;
        var r = level.random;
        int range = InvertedShelfConfig.upfallRange();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0, count = (int) (motes + dust) + (r.nextDouble() < (motes + dust) % 1 ? 1 : 0); i < count; i++) {
            if (!BlockAir.Kind.UPFALL.pick(level, r, px, py, pz, range, m)) continue;
            double x = m.getX() + 0.5 + (r.nextDouble() - 0.5) * 7, z = m.getZ() + 0.5 + (r.nextDouble() - 0.5) * 7, y = m.getY() - r.nextDouble() * BlockAir.Kind.UPFALL.under(level, m, 16);
            if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
            if (r.nextDouble() * (motes + dust) < motes) {
                if (Motes.room(level, x, y, z)) level.addParticle(ParticleTypes.END_ROD, x, y, z, (r.nextDouble() - 0.5) * 0.01, 0.03 + r.nextDouble() * 0.04, (r.nextDouble() - 0.5) * 0.01);
            } else level.addParticle(ParticleTypes.MYCELIUM, x, y, z, 0, 0.02 + r.nextDouble() * 0.02, 0);
        }
    }

    /** Spores and light motes under the caps round the player, as many as the caps and the live life there allow. */
    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.END) {
            reset(); // left the End: no mist carried into the next dimension
            return;
        }
        if (mc.player == null || mc.isPaused()) return;
        upfall(level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        double rate = EndOverhaulConfig.mushroomSpores();
        if (rate <= 0) return;
        var r = level.random;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        double life = DomainSync.clientLife(level.dimension(), px, pz);
        if (life <= 0) return; // a quiet patch: still air
        double n = rate * life * BlockAir.Kind.DUSKCAP.here();
        int count = (int) n + (r.nextDouble() < n - (int) n ? 1 : 0);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < count; i++) {
            if (!BlockAir.Kind.DUSKCAP.pick(level, r, px, py, pz, 24, m)) continue;
            double x = m.getX() + 0.5 + (r.nextDouble() - 0.5) * 7, y = m.getY() - r.nextDouble() * BlockAir.Kind.DUSKCAP.under(level, m, 14), z = m.getZ() + 0.5 + (r.nextDouble() - 0.5) * 7;
            if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
            if (r.nextInt(3) == 0) level.addParticle(ModWeather.SWARM_MOTE.get(), x, y, z, 0, 0, 0); // a soft light mote, rising
            else level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, (r.nextDouble() - 0.5) * 0.02, -0.01, (r.nextDouble() - 0.5) * 0.02); // a spore
        }
    }
}
