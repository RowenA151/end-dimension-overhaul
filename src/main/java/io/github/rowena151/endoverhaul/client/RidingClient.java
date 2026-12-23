package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.AileronCompat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.config.RidingConfig;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.mixin.LocalPlayerJumpBarAccessor;
import io.github.rowena151.endoverhaul.mount.MountMath;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * What a rider sees and hears on the End's mounts (Rowen 2026-12-22): the third-person camera eases back to fit the
 * creature, the view widens with speed, wind rises in the air, and a Vaulter's charge fills the horse jump bar (its spine
 * nubs are behind its rider in first person).
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
public final class RidingClient {
    private RidingClient() {}

    /** How far the camera is eased back now, and when it last moved. */
    private static float cameraBack;
    private static long cameraAt;
    @Nullable private static Wind wind;
    /** Ticks before a wind that is not playing is tried again. */
    private static int windRetry;

    @SubscribeEvent
    static void camera(CalculateDetachedCameraDistanceEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || e.getCamera().getEntity() != p) return;
        double want = switch (p.getVehicle()) {
            case ElderWyrm w -> EndOverhaulConfig.elderWyrmRiderCamera();
            case VoidDrifter d -> RidingConfig.drifterCamera();
            case Lith l -> RidingConfig.lithCamera();
            case null, default -> 0.0;
        };
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - cameraAt) / 1.0E9F), from = e.getDistance();
        cameraAt = now;
        // It eases out as you settle on its back; off it, it snaps home, so it never swings through what you land by.
        cameraBack = want <= from ? 0.0F : cameraBack + ((float) want - from - cameraBack) * (1.0F - (float) Math.exp(-3.0F * dt));
        if (cameraBack > 0.0F) e.setDistance(from + cameraBack);
    }

    /**
     * Looking up from a Void Drifter's back in third person (a swoop, a climb to the water's top) would swing the camera
     * under its long body, which then hides rider and sky: the camera follows a rising look only part of the way.
     */
    @SubscribeEvent
    static void angles(ViewportEvent.ComputeCameraAngles e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || e.getPitch() >= 0 || !e.getCamera().isDetached() || e.getCamera().getEntity() != p || !(p.getVehicle() instanceof VoidDrifter)) return;
        if (!Minecraft.getInstance().options.getCameraType().isMirrored()) e.setPitch((float) (e.getPitch() * RidingConfig.drifterCameraRise()));
    }

    /** Aileron's tilt of the view: the yaw the view turns away from, following it a little late, now and a tick ago, and the speed it tilts by. */
    private static float yawLate, yawLateO, tiltSpeed;
    private static boolean tilting;

    /** A tick of Aileron's camera tilt for a rider in a Drifter's glide, by its own numbers. */
    private static void tilt(LocalPlayer p) {
        boolean on = AileronCompat.on() && GravityConfig.drifterAileronLean() > 0 && p.getVehicle() instanceof VoidDrifter d && d.look().gliding();
        yawLateO = on && tilting ? yawLate : p.getYRot();
        yawLate = Mth.lerp((float) AileronCompat.rollSpeed(), yawLateO, p.getYRot());
        tiltSpeed = on ? Mth.lerp(0.3F, tiltSpeed, (float) speed(p.getVehicle())) : 0.0F;
        tilting = on;
    }

    @SubscribeEvent
    static void tilted(ViewportEvent.ComputeCameraAngles e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (!tilting || p == null || e.getCamera().getEntity() != p) return;
        float late = Mth.lerp((float) e.getPartialTick(), yawLateO, yawLate);
        e.setRoll(e.getRoll() + (p.getViewYRot((float) e.getPartialTick()) - late) * 0.225F * tiltSpeed * (float) AileronCompat.roll());
    }

    /** Blocks {@code mount} moved in its last tick, rise and fall included. */
    private static double speed(Entity mount) {
        double dx = mount.getX() - mount.xo, dy = mount.getY() - mount.yo, dz = mount.getZ() - mount.zo;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean ours(@Nullable Entity e) {
        return e instanceof VoidDrifter || e instanceof Vaulter || e instanceof ElderWyrm;
    }

    /** Whether {@code e} is the mount this player rides, or anyone sitting on it (the player too). */
    public static boolean isOwnRide(Entity e) {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.isPassenger() && ours(p.getRootVehicle()) && e.getRootVehicle() == p.getRootVehicle();
    }

    /** Whether it is in the air (a leap, a glide, flight), not swimming, walking or creeping. */
    private static boolean aloft(Entity e) {
        return switch (e) {
            case VoidDrifter d -> d.inAir();
            case Vaulter v -> v.phase() != Vaulter.GROUND;
            case ElderWyrm w -> w.isFlying();
            default -> false;
        };
    }

    private static double rush(Entity mount) {
        return MountMath.share(speed(mount), RidingConfig.speedViewFrom(), RidingConfig.speedViewFull());
    }

    @SubscribeEvent
    static void view(ComputeFovModifierEvent e) {
        Entity mount = e.getPlayer().getVehicle();
        if (!ours(mount) || RidingConfig.speedView() <= 0 || e.getPlayer().isScoping()) return;
        // An Elder Wyrm is slow on purpose: its burst is what shows.
        double k = mount instanceof ElderWyrm w && w.boostLeft() > 0 ? Math.max(0.6, rush(mount)) : rush(mount);
        float effects = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        e.setNewFovModifier(e.getNewFovModifier() * (float) (1.0 + RidingConfig.speedView() * k * effects));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (wind != null && (wind.isStopped() || wind.rider != p)) wind = null; // it holds the world it blew in
        if (p == null || mc.isPaused()) return;
        // After the player's own tick, which fills the bar at a horse's pace.
        if (p.getControlledVehicle() instanceof Vaulter v) ((LocalPlayerJumpBarAccessor) p).endoverhaul$setJumpRidingScale((float) v.riderCharge());
        tilt(p);
        Entity mount = p.getVehicle();
        if (windRetry > 0) windRetry--;
        // Sounds can be cut off under it (a resource reload, the volume at zero): it is not "stopped" then, only gone.
        boolean blowing = wind != null && !wind.isStopped() && wind.mount == mount && (windRetry > 0 || mc.getSoundManager().isActive(wind));
        if (ours(mount) && RidingConfig.windVolume() > 0 && !blowing && aloft(mount)) {
            windRetry = 40;
            wind = new Wind(p, mount);
            mc.getSoundManager().play(wind);
        }
    }

    /** The wind past a rider, for as long as they sit on it: silent on the ground, louder and higher the faster it goes. */
    private static final class Wind extends AbstractTickableSoundInstance {
        private final LocalPlayer rider;
        private final Entity mount;

        Wind(LocalPlayer rider, Entity mount) {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.rider = rider;
            this.mount = mount;
            looping = true;
            delay = 0;
            volume = 0.0F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (rider.isRemoved() || rider.getVehicle() != mount) {
                volume -= 0.05F;
                if (volume <= 0.0F) stop();
                return;
            }
            x = rider.getX();
            y = rider.getY();
            z = rider.getZ();
            float want = aloft(mount) ? (float) (RidingConfig.windVolume() * (0.12 + 0.88 * MountMath.share(speed(mount), 0.1, RidingConfig.speedViewFull()))) : 0.0F;
            volume += (want - volume) * 0.1F;
            pitch = Mth.clamp(0.8F + 0.5F * volume, 0.8F, 1.3F);
        }
    }
}
