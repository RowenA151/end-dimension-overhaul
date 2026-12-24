package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.weather.DomainWeather;
import io.github.rowena151.endoverhaul.weather.MoteRiver;
import io.github.rowena151.endoverhaul.weather.WeatherKind;
import io.github.rowena151.endoverhaul.weather.WeatherMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3f;

/**
 * Domain weather on the client (T14): how strongly each weather shows now (eased in and out from what the server
 * sent), and what only the client does with it: the Dragon Storm's quickened deck ({@link BreathSky}); the Ember
 * Fall's drifting embers, brighter coral and a warm lift in the dark; the Hush's silence and lifted haze
 * ({@link GroveFog}, {@link BreathSky}); the Mote Swarm's glowing rivers and soft light.
 */
public final class WeatherClient {
    private WeatherClient() {}

    private static final float[] shown = new float[WeatherKind.values().length];
    /** 0..1: a Dragon Storm over a domain the player is outside of, seen from afar (the far sky only: no sound, no clock). */
    private static float farStorm;
    /** The deck's own clock: runs faster in a Dragon Storm, so its clouds spiral in to the Roost faster. */
    private static double deckClock, deckRate = 1;
    private static long lastGameTime = Long.MIN_VALUE;
    private static boolean hushed;

    /** How loud a biome's ambient bed may be now: the Hush turns it down to nothing (T19). */
    public static float bedVolume() {
        return Mth.clamp(1.0F - factor(WeatherKind.HUSH) * 1.5F, 0.0F, 1.0F);
    }

    /** 0..1: how strongly {@code k} shows here now. */
    public static float factor(WeatherKind k) {
        return shown[k.ordinal()];
    }

    /** 0..1: how strongly a Dragon Storm shows in the sky, here or over a domain seen from outside it. */
    static float stormSky() {
        return Math.max(factor(WeatherKind.DRAGON_STORM), farStorm);
    }

    /** The deck's clock at {@code partial} (game ticks, quickened in a storm). */
    static double deckTime(float partial) {
        return deckClock + partial * deckRate;
    }

    /** How many ticks of {@link #deckTime} pass in a game tick now. */
    static double deckRate() {
        return Math.max(1, deckRate);
    }

    /** The End's sky, with the weather's soft light added to the dark (a Mote Swarm's, an Ember Fall's). */
    public static final class EndEffects extends DimensionSpecialEffects.EndEffects {
        @Override
        public net.minecraft.world.phys.Vec3 getBrightnessDependentFogColor(net.minecraft.world.phys.Vec3 fog, float brightness) {
            return AbyssSky.fogScale(fog);
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, org.joml.Matrix4f modelView, net.minecraft.client.Camera camera,
                org.joml.Matrix4f projection, boolean foggy, Runnable setupFog) {
            return AbyssSky.render(level, partialTick, modelView, camera);
        }

        @Override
        public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight, int pixelX,
                int pixelY, Vector3f colors) {
            EndLight.ambient(colors);
            DeepVeil.light(colors);
            float strike = StormGround.flash(partialTicks);
            if (strike > 0) {
                colors.x += (1 - colors.x) * strike * 0.75F;
                colors.y += (1 - colors.y) * strike * 0.55F;
                colors.z += (1 - colors.z) * strike;
            }
            float swarm = factor(WeatherKind.MOTE_SWARM) * (float) EndOverhaulConfig.swarmLight();
            float ember = factor(WeatherKind.EMBER_FALL) * (float) EndOverhaulConfig.emberLight();
            if (swarm <= 0 && ember <= 0) return;
            colors.x += (1 - colors.x) * Mth.clamp(swarm * 0.7F + ember, 0, 1);
            colors.y += (1 - colors.y) * Mth.clamp(swarm * 0.85F + ember * 0.92F, 0, 1);
            colors.z += (1 - colors.z) * Mth.clamp(swarm + ember * 0.72F, 0, 1);
        }
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            DomainWeather.clientSync = DomainWeather.Sync.NONE;
            java.util.Arrays.fill(shown, 0);
            farStorm = 0;
            hushed = false;
            StormGround.clear();
        });
        DomainWeather.clientWarn = StormGround::warn;
        DomainWeather.clientStruck = StormGround::struck;
        // The Hush: no ambient sound, no weather, no music.
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> {
            if (factor(WeatherKind.HUSH) < 0.3F || e.getSound() == null) return;
            // A biome's bed is turned down instead (BiomeLoopHushMixin): cancelling its start would leave it stuck silent.
            if (e.getSound() instanceof net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler.LoopSoundInstance) return;
            SoundSource s = e.getSound().getSource();
            if (s == SoundSource.AMBIENT || s == SoundSource.MUSIC || s == SoundSource.WEATHER) e.setSound(null);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (SelectMusicEvent e) -> {
            if (factor(WeatherKind.HUSH) >= 0.3F) e.setMusic(null);
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;
        boolean end = level.dimension() == Level.END;
        DomainWeather.Sync s = DomainWeather.clientSync;
        long now = level.getGameTime();
        int fade = EndOverhaulConfig.weatherFadeTicks();
        float step = fade <= 0 ? 1.0F : 1.0F / Math.max(1, fade / 2);
        // A storm told for a domain the player is outside of shows only in the far sky.
        boolean away = s.radius() > 0 && Math.hypot(mc.player.getX() - s.x(), mc.player.getZ() - s.z()) > s.radius();
        float far = end && away && s.weather() == WeatherKind.DRAGON_STORM ? (float) WeatherMath.intensity(now, s.start(), s.until(), fade) : 0.0F;
        farStorm = far > farStorm ? Math.min(far, farStorm + step) : Math.max(far, farStorm - step);
        for (WeatherKind k : WeatherKind.values()) {
            float want = end && !away && s.weather() == k && k != WeatherKind.CLEAR ? (float) WeatherMath.intensity(now, s.start(), s.until(), fade) : 0.0F;
            // the ramp eases it; leaving the domain (no ramp) fades it over half the fade
            shown[k.ordinal()] = want > shown[k.ordinal()] ? Math.min(want, shown[k.ordinal()] + step) : Math.max(want, shown[k.ordinal()] - step);
        }
        // The deck's clock: one tick a tick, stormSpiralSpeed in a full storm; never jumps.
        deckRate = 1.0 + (EndOverhaulConfig.stormSpiralSpeed() - 1.0) * factor(WeatherKind.DRAGON_STORM);
        if (lastGameTime == Long.MIN_VALUE || Math.abs(now - lastGameTime) > 100) deckClock = now;
        else deckClock += deckRate * Math.max(0, now - lastGameTime);
        lastGameTime = now;
        boolean hush = factor(WeatherKind.HUSH) >= 0.3F;
        if (hush && !hushed) mc.getMusicManager().stopPlaying();
        hushed = hush;
        if (!end) StormGround.clear();
        if (!end || mc.isPaused()) return;
        StormGround.tick(level);
        RandomSource r = level.random;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        float ember = factor(WeatherKind.EMBER_FALL);
        if (ember > 0) {
            int n = Math.round(EndOverhaulConfig.emberParticles() * ember);
            for (int i = 0; i < n; i++) {
                double x = px + (r.nextDouble() - 0.5) * 40, z = pz + (r.nextDouble() - 0.5) * 40, y = py + 2 + r.nextDouble() * 14;
                // Out of the open sky only: none in a cave, under a roof or beneath an island.
                if (y < io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z))) continue;
                level.addParticle(ModWeather.EMBER_MOTE.get(), x, y, z, (r.nextDouble() - 0.5) * 0.02, -0.008 - r.nextDouble() * 0.01, (r.nextDouble() - 0.5) * 0.02);
            }
            // Coral glows brighter: glints rise off the living coral near the player.
            for (int i = 0; i < 24; i++) {
                BlockPos q = BlockPos.containing(px + r.nextInt(25) - 12, py + r.nextInt(13) - 6, pz + r.nextInt(25) - 12);
                BlockState b = level.getBlockState(q);
                if ((b.is(ModCoral.DOMAIN_CORAL.get()) || b.is(ModCoral.DOMAIN_CORAL_FAN.get()) || b.is(ModCoral.DOMAIN_CORAL_WALL_FAN.get())
                        || b.is(ModCoral.DOMAIN_CORAL_BLOCK.get())) && r.nextFloat() < ember)
                    level.addParticle(ModWeather.EMBER_MOTE.get(), q.getX() + r.nextDouble(), q.getY() + 0.6 + r.nextDouble() * 0.4, q.getZ() + r.nextDouble(),
                            0.001, 0.02, 0.001);
            }
        }
        float swarm = factor(WeatherKind.MOTE_SWARM);
        if (swarm > 0) {
            int n = Math.round(EndOverhaulConfig.swarmParticles() * swarm);
            for (int tries = 0, made = 0; made < n && tries < n * 6; tries++) {
                double x = px + (r.nextDouble() - 0.5) * 56, z = pz + (r.nextDouble() - 0.5) * 56;
                if (r.nextDouble() > Math.pow(MoteRiver.inRiver(x, z, now), 6)) continue; // in the rivers
                int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                if (ground <= level.getMinBuildHeight() + 2 || Math.abs(ground - py) > 32) continue;
                double y = ground + 1.5 + r.nextDouble() * 7;
                double[] f = MoteRiver.flow(x, z, now);
                double v = 0.03 + r.nextDouble() * 0.03;
                level.addParticle(ModWeather.SWARM_MOTE.get(), x, y, z, f[0] * v, 0, f[1] * v);
                made++;
            }
        }
    }
}
