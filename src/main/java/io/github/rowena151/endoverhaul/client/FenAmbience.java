package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.domain.StormFogCurve;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGrowth;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The Breath Fen's air on the client (docs/20), from the fen's own blocks ({@link BlockAir}) and the live life value
 * (DomainSync), never the biome. Down in a fen's hollows (thinning to nothing {@code breathFen.hazeClear} blocks above the
 * ground): wet pools of Fen Silt breathe a thick violet-teal haze ({@code hazeDistance}), with breath motes and spores
 * lifting off the moss round them, a low wet bed and now and then a pool bubbling or far wings; where the fen has died,
 * its Fen Ash, Ashen Moss and dry silt give a grey ash air ({@code ashDistance}), ash flakes falling and no sound at all
 * (the biome has no ambient sound of its own, and its music is silence when dead). Dig the pools out and the haze lifts.
 */
public final class FenAmbience {
    private FenAmbience() {}

    private static final float HAZE_R = 0.36F, HAZE_G = 0.42F, HAZE_B = 0.46F, ASH_R = 0.42F, ASH_G = 0.42F, ASH_B = 0.41F;
    /** How deep in the fen's air the camera is (0..1, eased), and how alive that air is (0..1, eased). */
    private static float eased, easedLife;
    private static long lastNanos;
    private static Loop loop;
    private static int retry;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        // Also when the Grove's haze (life-driven, so it is up in an alive fen) has already set the planes and cancelled.
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, true, ViewportEvent.RenderFog.class, e -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !clearAir(e.getCamera())) return;
            float s = air(e.getCamera().getPosition());
            if (s <= 0.002F) return;
            float vanilla = e.getFarPlaneDistance();
            float target = Math.min(vanilla, Mth.lerp(easedLife, FenConfig.ashDistance(), FenConfig.hazeDistance()));
            float far = Mth.lerp(s, vanilla, target);
            if (far >= vanilla - 0.5F) return;
            float[] planes = StormFogCurve.planes(e.getNearPlaneDistance(), vanilla, target, StormFogCurve.strengthOf(vanilla, target, far), 0.4F);
            e.setNearPlaneDistance(planes[0]);
            e.setFarPlaneDistance(planes[1]);
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (!clearAir(e.getCamera())) return;
            float s = eased * 0.7F;
            if (s <= 0.002F) return;
            float r = Mth.lerp(easedLife, ASH_R, HAZE_R), g = Mth.lerp(easedLife, ASH_G, HAZE_G), b = Mth.lerp(easedLife, ASH_B, HAZE_B);
            e.setRed(e.getRed() + (r - e.getRed()) * s);
            e.setGreen(e.getGreen() + (g - e.getGreen()) * s);
            e.setBlue(e.getBlue() + (b - e.getBlue()) * s);
        });
    }

    /** The camera in the End, in open air, and not blind (their own fog wins); anything else drops the eased air. */
    private static boolean clearAir(net.minecraft.client.Camera camera) {
        ClientLevel level = Minecraft.getInstance().level;
        boolean ok = level != null && level.dimension() == Level.END && camera.getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE
                && !(camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity le
                        && (le.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || le.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)));
        if (!ok) {
            eased = 0;
            lastNanos = 0;
        }
        return ok;
    }

    /** How deep in a fen's low air the eye is, 0..1, eased in time; also eases how alive it is. */
    private static float air(net.minecraft.world.phys.Vec3 eye) {
        ClientLevel level = Minecraft.getInstance().level;
        float want = 0, life = easedLife;
        if (level != null) {
            float haze = BlockAir.Kind.FEN_POOL.here(), ash = BlockAir.Kind.FEN_ASH.here(), in = Math.max(haze, ash);
            if (in > 0) {
                float clear = FenConfig.hazeClear();
                float up = Mth.clamp(groundBelow(level, eye, clear) / clear, 0.0F, 1.0F);
                want = in * (1.0F - StormFogCurve.smooth(up));
                life = haze / (haze + ash);
            }
        }
        long now = System.nanoTime();
        double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
        lastNanos = now;
        eased = StormFogCurve.ease(eased, want, dt, 2.0);
        easedLife = eased <= 0.002F ? life : StormFogCurve.ease(easedLife, life, dt, 2.0);
        return eased;
    }

    /** The live life as the fen's look takes it, 0 (dead) .. 1 (alive): between the dead and alive thresholds it blends. */
    static float lifeLook(Level level, double x, double z) {
        double life = DomainSync.clientLife(level.dimension(), x, z);
        double dead = FenConfig.deadLife(), alive = FenConfig.aliveLife();
        if (alive <= dead) return life >= alive ? 1 : 0;
        return (float) Mth.clamp((life - dead) / (alive - dead), 0, 1);
    }

    private static float groundBelow(Level level, net.minecraft.world.phys.Vec3 eye, float clear) {
        var pos = new BlockPos.MutableBlockPos(Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z));
        int steps = Mth.ceil(clear);
        for (int i = 0; i <= steps && pos.getY() >= level.getMinBuildHeight(); i++, pos.move(0, -1, 0))
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return (float) (eye.y - (pos.getY() + 1));
        return clear;
    }

    /** Motes or ash round the player, and the alive fen's sound. */
    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.END || mc.player == null) {
            eased = 0;
            return;
        }
        if (mc.isPaused()) return;
        var r = level.random;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        float haze = BlockAir.Kind.FEN_POOL.here(), dead = BlockAir.Kind.FEN_ASH.here(), life = lifeLook(level, px, pz);
        sound(mc, haze * life * Math.max(eased, 0.35F));
        if (haze <= 0 && dead <= 0) return;
        int range = FenConfig.particleRange();
        double motes = FenConfig.hazeMotes() * life * haze, ash = FenConfig.ashFall() * dead;
        double n = motes + ash;
        int count = (int) n + (r.nextDouble() < n - (int) n ? 1 : 0);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < count; i++) {
            boolean mote = r.nextDouble() * n < motes;
            if (!(mote ? BlockAir.Kind.FEN_GREEN : BlockAir.Kind.FEN_ASH).pick(level, r, px, py, pz, range, m)) continue;
            double x = m.getX() + r.nextDouble(), y = m.getY() + 1.1 + r.nextDouble() * (mote ? 5 : 8), z = m.getZ() + r.nextDouble();
            if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
            if (mote) {
                if (r.nextInt(3) == 0) level.addParticle(ModWeather.SWARM_MOTE.get(), x, y, z, 0, 0, 0);
                else level.addParticle(ModGrowth.mote(r.nextInt(3) == 0 ? ModGrowth.LILAC : ModGrowth.CYAN), x, y, z, 0, 0.006, 0);
            } else {
                level.addParticle(r.nextInt(3) == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH, x, y, z, (r.nextDouble() - 0.5) * 0.02, -0.02, (r.nextDouble() - 0.5) * 0.02);
            }
        }
        // An alive fen's pools bubble now and then, and far wings pass; a dead one is silent.
        if (haze > 0 && life > 0 && r.nextDouble() < FenConfig.soundChance() * life * haze) {
            BlockPos tear = nearTears(level, mc.player.blockPosition(), r);
            if (tear != null)
                level.playLocalSound(tear, ModSounds.AMBIENT_FEN_ADDITIONS.get(), SoundSource.AMBIENT, 1.0F, 0.9F + r.nextFloat() * 0.2F, false);
            else if (r.nextInt(4) == 0)
                level.playLocalSound(mc.player.blockPosition().offset(r.nextInt(33) - 16, 6, r.nextInt(33) - 16), ModSounds.AMBIENT_DOMAIN_ADDITIONS.get(),
                        SoundSource.AMBIENT, 0.5F, 1.0F, false);
        }
    }

    private static BlockPos nearTears(ClientLevel level, BlockPos at, net.minecraft.util.RandomSource r) {
        for (int i = 0; i < 12; i++) {
            BlockPos q = at.offset(r.nextInt(17) - 8, r.nextInt(7) - 4, r.nextInt(17) - 8);
            if (level.getFluidState(q).getType().isSame(ModFluids.VOID_TEARS.get()) && level.getBlockState(q.above()).isAir()) return q;
        }
        return null;
    }

    /** The fen's own thick bed, as loud as the fen round you is alive; none when dead. */
    private static void sound(Minecraft mc, float volume) {
        // The engine can drop the loop without stopping it (another level, F3+T): a second's grace, then a new one.
        retry = loop == null || mc.getSoundManager().isActive(loop) ? 0 : retry + 1;
        if (loop != null && !loop.isStopped() && retry <= 20) {
            loop.target = volume;
            return;
        }
        if (volume > 0.02F) {
            retry = 0;
            loop = new Loop();
            loop.target = volume;
            mc.getSoundManager().play(loop);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        float target;
        private int quiet;

        Loop() {
            super(ModSounds.AMBIENT_FEN_LOOP.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.01F;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            var mc = Minecraft.getInstance();
            if (mc.level == null || mc.level.dimension() != Level.END) {
                stop();
                return;
            }
            volume += (Math.min(1, target) * AmbientBeds.volume(location) - volume) * 0.05F;
            quiet = volume < 0.01F ? quiet + 1 : 0;
            if (quiet > 100) stop();
        }
    }
}
