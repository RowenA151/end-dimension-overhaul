package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.DomainSkyConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.weather.DomainWeather;
import io.github.rowena151.endoverhaul.weather.StormWind;
import io.github.rowena151.endoverhaul.weather.WeatherKind;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A Dragon Storm down on the ground: wind that carries dust off the End Stone toward the Eyrie in gusts
 * ({@link StormWind}), and each purple strike from its first sparks to its flash: the server tells where one will fall
 * ({@link DomainWeather.StrikeWarning}), sparks climb from the spot and the cloud over it lights up, then the bolt lands
 * with a burst and the land flares violet for a moment.
 */
public final class StormGround {
    private StormGround() {}

    /** Blocks round the player the dust blows in. */
    private static final int DUST_RANGE = 28;
    /** Blocks from which a strike's sparks are drawn, and over which its flash dies away. */
    private static final double SPARKS_SEEN = 128, FLASH_SEEN = 200;
    /** Blocks round a coming strike whose cloud lights up. */
    private static final double GLOW_RANGE = 70;

    /** Ticks a told strike is waited for past its time. */
    private static final int LATE = 20;

    record Strike(BlockPos at, long start, long due) {}

    private static final List<Strike> strikes = new CopyOnWriteArrayList<>();
    private static float flash, lastFlash;

    /** The wind's strength where the player stands, 0 (still) .. 1 (the height of a gust in a full storm). */
    static float wind() {
        return wind;
    }

    private static float wind;

    static void clear() {
        strikes.clear();
        flash = lastFlash = wind = 0;
    }

    static void warn(DomainWeather.StrikeWarning w) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) strikes.add(new Strike(w.at(), level.getGameTime(), level.getGameTime() + w.ticks()));
    }

    /** A bolt has landed on {@code at}: its sparks burst and the land flares, brighter the nearer it is. */
    static void struck(BlockPos at) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        strikes.removeIf(s -> s.at().closerThan(at, 3));
        double d = Math.sqrt(at.distToCenterSqr(mc.player.position()));
        flash = Math.max(flash, (float) Mth.clamp(1 - d / FLASH_SEEN, 0, 1));
        if (d < SPARKS_SEEN) burst(mc.level, at, mc.level.random);
    }

    /** The strikes coming now. */
    static List<Strike> strikes() {
        return List.copyOf(strikes);
    }

    /** 0..1: how brightly one of {@code strikes} lights the cloud at (x, z) at game time {@code now}. */
    static float cloudGlow(double x, double z, List<Strike> strikes, long now) {
        float best = 0;
        for (Strike s : strikes) {
            double d = Math.hypot(x - s.at().getX(), z - s.at().getZ());
            if (d >= GLOW_RANGE) continue;
            float t = Mth.clamp((now - s.start()) / (float) Math.max(1, s.due() - s.start()), 0, 1);
            best = Math.max(best, t * t * (float) (1 - d / GLOW_RANGE));
        }
        return best;
    }

    /** 0..1: how much violet light the last strike still throws over the land. */
    static float flash(float partial) {
        return Minecraft.getInstance().options.hideLightningFlash().get() ? 0 : Mth.lerp(partial, lastFlash, flash) * (float) DomainSkyConfig.strikeFlash();
    }

    static void tick(ClientLevel level) {
        Minecraft mc = Minecraft.getInstance();
        lastFlash = flash;
        flash = flash < 0.02F ? 0 : flash * 0.72F;
        long now = level.getGameTime();
        RandomSource r = level.random;
        for (Strike s : strikes) {
            double d = Math.sqrt(s.at().distToCenterSqr(mc.player.position()));
            if (now > s.due() + LATE) strikes.remove(s); // its bolt never came (the domain was left, its chunk unloaded)
            else if (d < SPARKS_SEEN) climb(level, s, now, r);
        }
        dust(mc, level, now, r);
    }

    /** Sparks run in along the ground to where the bolt will fall and climb there, more and faster as it nears. */
    private static void climb(ClientLevel level, Strike s, long now, RandomSource r) {
        float t = Mth.clamp((now - s.start()) / (float) Math.max(1, s.due() - s.start()), 0, 1);
        double x = s.at().getX() + 0.5, y = s.at().getY(), z = s.at().getZ() + 0.5;
        int n = 1 + Math.round(4 * t);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.4 + (1 - t) * 3.2 * r.nextDouble();
            level.addAlwaysVisibleParticle(ModWeather.STORM_SPARK.get(), true, x + Math.cos(a) * d, y + 0.1 + r.nextDouble() * 0.3, z + Math.sin(a) * d,
                    -Math.cos(a) * d * 0.05, 0.05 + 0.3 * t * r.nextDouble(), -Math.sin(a) * d * 0.05);
        }
    }

    private static void burst(ClientLevel level, BlockPos at, RandomSource r) {
        double x = at.getX() + 0.5, y = at.getY() + 0.15, z = at.getZ() + 0.5;
        for (int i = 0; i < 28; i++) {
            double a = i / 28.0 * Math.PI * 2 + r.nextDouble() * 0.2, v = 0.18 + r.nextDouble() * 0.22;
            level.addAlwaysVisibleParticle(ModWeather.STORM_SPARK.get(), true, x, y, z, Math.cos(a) * v, 0.04 + r.nextDouble() * 0.3, Math.sin(a) * v);
        }
        BlockState ground = level.getBlockState(at.below());
        if (ground.isAir()) return;
        for (int i = 0, most = (int) (24 * share(Minecraft.getInstance())); i < most; i++) {
            double a = r.nextDouble() * Math.PI * 2, v = 0.1 + r.nextDouble() * 0.2;
            puff(level, ground, at.below(), x + Math.cos(a), y, z + Math.sin(a), Math.cos(a) * v, 0.05 + r.nextDouble() * 0.15, Math.sin(a) * v);
        }
    }

    private static void dust(Minecraft mc, ClientLevel level, long now, RandomSource r) {
        float storm = WeatherClient.factor(WeatherKind.DRAGON_STORM);
        DomainWeather.Sync s = DomainWeather.clientSync;
        if (storm <= 0 || s.radius() <= 0) {
            wind = 0;
            return;
        }
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ(), spiral = EndOverhaulConfig.deckParams().spiral();
        wind = storm * (float) StormWind.gust(px - s.x(), pz - s.z(), now);
        int most = (int) Math.round(DomainSkyConfig.stormDust() * share(mc));
        for (int i = 0; i < most; i++) {
            double x = px + (r.nextDouble() * 2 - 1) * DUST_RANGE, z = pz + (r.nextDouble() * 2 - 1) * DUST_RANGE;
            double gust = storm * StormWind.gust(x - s.x(), z - s.z(), now);
            if (r.nextDouble() > 0.2 * storm + 0.8 * gust) continue; // between gusts a little still blows
            int gy = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            if (gy <= level.getMinBuildHeight() + 2 || Math.abs(gy - py) > DUST_RANGE) continue;
            BlockPos under = BlockPos.containing(x, gy - 1, z);
            BlockState ground = level.getBlockState(under);
            if (ground.isAir()) continue;
            double[] to = StormWind.direction(x - s.x(), z - s.z(), spiral);
            double v = DomainSkyConfig.stormWindSpeed() * (0.45 + 0.55 * gust) * (0.75 + 0.5 * r.nextDouble());
            puff(level, ground, under, x, gy + 0.1 + r.nextDouble() * r.nextDouble() * 3, z, to[0] * v, 0.02 + 0.03 * r.nextDouble(), to[1] * v);
        }
    }

    /** The share of the dust the Particles setting leaves (the sparks, a strike's warning, always show). */
    private static double share(Minecraft mc) {
        return switch (mc.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 0.5;
            case MINIMAL -> 0;
        };
    }

    /** One streak of dust in the ground's own colour, paled. */
    private static void puff(ClientLevel level, BlockState ground, BlockPos at, double x, double y, double z, double vx, double vy, double vz) {
        Particle p = Minecraft.getInstance().particleEngine.createParticle(ModWeather.STORM_DUST.get(), x, y, z, vx, vy, vz);
        if (p == null) return;
        int c = ground.getMapColor(level, at).col;
        p.setColor(pale(c >> 16 & 255, 0.90F), pale(c >> 8 & 255, 0.85F), pale(c & 255, 1.0F));
    }

    /** Half the ground's own colour, half the storm's pale violet: in the ground's alone the dust is lost against it. */
    private static float pale(int c, float storm) {
        return 0.5F * c / 255 + 0.5F * storm;
    }
}
