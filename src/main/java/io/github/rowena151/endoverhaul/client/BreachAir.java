package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.under.BreachBreath;
import io.github.rowena151.endoverhaul.under.BreachBreath.Phase;
import java.util.Iterator;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * A Deep Breach's breath as it is seen, heard and felt ({@link BreachBreath}): flecks run down the shaft as it draws breath,
 * up as it lets go, and a blow fills it with breath that stands in a plume over the mouth. Moves the player this client
 * controls, and what they ride.
 */
public final class BreachAir {
    private BreachAir() {}

    private static final class Now {
        BreachBreath.Breath breath;
        int left;
        SimpleSoundInstance heard;
    }

    private static final Map<Long, Now> NOW = new HashMap<>();
    private static ClientLevel of;

    static void register() {
        BreachBreath.client = BreachAir::start;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void start(BreachBreath.Breath b) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (of != mc.level) NOW.clear();
        of = mc.level;
        Now n = NOW.computeIfAbsent(BlockPos.containing(b.shape().axis(b.shape().bottom())).asLong(), k -> new Now());
        if (n.breath != null && n.breath.phase() == Phase.STRAIN && n.heard != null) mc.getSoundManager().stop(n.heard);
        n.breath = b;
        n.left = b.ticks();
        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        SoundEvent s = sound(b.phase());
        if (s == null) return;
        // it comes out of the whole shaft: from the part of it nearest the ear
        Vec3 at = b.shape().axis(Mth.clamp(ear.y, b.shape().bottom(), b.shape().mouth()));
        float loud = switch (b.phase()) {
            case BLOW -> 5;
            case STRAIN -> 3;
            default -> 1.2F + b.power();
        };
        n.heard = new SimpleSoundInstance(s, SoundSource.BLOCKS, loud, 0.8F + 0.2F * b.power(), mc.level.random, at.x, at.y, at.z);
        mc.getSoundManager().play(n.heard);
    }

    @Nullable
    private static SoundEvent sound(Phase p) {
        return switch (p) {
            case IN -> ModSounds.BREACH_INHALE.get();
            case OUT -> ModSounds.BREACH_EXHALE.get();
            case STRAIN -> ModSounds.BREACH_STRAIN.get();
            case BLOW -> ModSounds.BREACH_BLOW.get();
            case STILL -> null;
        };
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != of) { // left: let go of the world we were in
            NOW.clear();
            of = null;
        }
        LocalPlayer me = mc.player;
        if (NOW.isEmpty() || me == null || mc.isPaused()) return;
        for (Iterator<Now> it = NOW.values().iterator(); it.hasNext(); ) {
            Now n = it.next();
            if (n.left-- <= 0) {
                it.remove();
                continue;
            }
            show(mc.level, n.breath, mc.gameRenderer.getMainCamera().getPosition());
            Entity e = me.getRootVehicle();
            if (!me.isSpectator() && !me.getAbilities().flying && e.isControlledByLocalInstance()) BreachBreath.push(e, n.breath.shape(), n.breath.phase(), n.breath.speed(), n.breath.over());
        }
    }

    /** Height up and down the shaft from the eye that a breath is drawn in, blocks. */
    private static final int SEEN = 26;

    private static void show(ClientLevel level, BreachBreath.Breath b, Vec3 eye) {
        RandomSource r = level.random;
        var s = b.shape();
        boolean blow = b.phase() == Phase.BLOW;
        double top = s.mouth() + (blow ? b.over() : 6), lo = Math.max(s.bottom(), eye.y - SEEN), hi = Math.min(top, eye.y + (blow ? 2 * SEEN : SEEN));
        if (hi <= lo) { // seen from under or over it
            lo = Mth.clamp(eye.y, s.bottom(), top - 8);
            hi = lo + 8;
        }
        int n = b.phase() == Phase.STRAIN ? 2 : (int) Math.ceil(UnderConfig.breathFlecks() * (blow ? 6 : b.power()));
        for (int i = 0; i < n; i++) {
            double y = lo + r.nextDouble() * (hi - lo), t = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * s.radius(y) * 0.95;
            Vec3 a = s.axis(y);
            double x = a.x + Math.cos(t) * d, z = a.z + Math.sin(t) * d;
            if (!level.getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;
            double up = switch (b.phase()) {
                case IN -> -0.35 - 0.2 * r.nextDouble();
                case OUT -> 0.35 + 0.25 * r.nextDouble();
                case BLOW -> 1.1 + 0.8 * r.nextDouble();
                default -> (r.nextDouble() - 0.5) * 0.3;
            } * (blow ? 1 : b.power());
            double draw = b.phase() == Phase.IN ? -0.04 : 0;
            ParticleOptions p = blow ? r.nextInt(3) > 0 ? ModWeather.BILLOW.get() : ModWeather.ABYSS_BREATH.get() : r.nextInt(3) == 0 ? ModWeather.ABYSS_BREATH.get() : ModWeather.VOID_SPARK.get();
            level.addParticle(p, true, x, y, z, Math.cos(t) * d * draw, up, Math.sin(t) * d * draw);
        }
    }
}
