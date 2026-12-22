package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What it looks and feels like to be carried by skyfish (Rowen 2026-12-22: "give an effect so its obvious"): the wingtips
 * of the Skyrays round you draw threads of light through the air, the Moonfish give off a stream of bubbles, your view
 * opens out and a rush of wings or bubbles tells you when it takes hold. For the seconds it lasts after them, it trails off your own wings.
 */
public final class CarryView {
    private CarryView() {}

    /** Blocks within which a school shows that it carries you. */
    private static final double SHOWN = 24;
    private static boolean slip, buoy;
    private static float rush, rushO;

    /** Blocks within which Skyrays trail threads of their own. */
    private static final double THREADS = 18;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CarryView::tick);
        NeoForge.EVENT_BUS.addListener(CarryView::view);
    }

    private static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            slip = buoy = false;
            rush = rushO = 0;
            return;
        }
        if (mc.isPaused()) return;
        boolean flying = p.isFallFlying(), s = flying && p.hasEffect(ModPotions.SLIPSTREAM), b = flying && p.hasEffect(ModPotions.BUOYANCY);
        if (s && !slip) takesHold(p, ModSounds.SKYRAY_CARRY.get());
        if (b && !buoy) takesHold(p, ModSounds.MOONFISH_CARRY.get());
        slip = s;
        buoy = b;
        rushO = rush;
        rush = Mth.lerp(0.12F, rush, s ? 1 : b ? 0.4F : 0);
        if (!s && !b) return;
        for (Skyfish f : mc.level.getEntitiesOfClass(Skyfish.class, p.getBoundingBox().inflate(SHOWN), LivingEntity::isAlive)) {
            if (s && f.species() == Skyfish.Species.SKYRAY && f.distanceToSqr(p) < THREADS * THREADS) tips(mc.level, f, f.getY(0.5), 0.68 * f.getScale(), f.lean(1), 0.2);
            if (b && f.species() == Skyfish.Species.MOONFISH && f.getRandom().nextInt(2) == 0) bubble(mc.level, f.position().add(0, f.getBbHeight() * 0.7, 0), 0.35, f.getDeltaMovement(), f.getRandom());
        }
        RandomSource r = p.getRandom();
        Vec3 v = p.getDeltaMovement();
        if (s) {
            tips(mc.level, p, p.getY() + 0.3, 1.1, 0, 0.07);
            if (v.lengthSqr() > 0.04) {
                // Air dragged along past them: born ahead, all round their path, and left behind.
                Vec3 at = p.getEyePosition().add(v.normalize().scale(7)).add(r.nextGaussian() * 1.8, r.nextGaussian() * 1.8, r.nextGaussian() * 1.8);
                Particle air = mc.particleEngine.createParticle(ParticleTypes.POOF, at.x, at.y, at.z, v.x * 0.15, v.y * 0.15, v.z * 0.15);
                if (air != null) {
                    air.setColor(0.85F, 0.98F, 1);
                    air.setLifetime(9);
                }
            }
        }
        if (b) for (int i = 0; i < 2; i++) bubble(mc.level, p.position().add(v.scale(3)).add(0, -0.6, 0), 1.6, v.scale(0.8), r);
    }

    private static void takesHold(LocalPlayer p, SoundEvent sound) {
        p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), sound, SoundSource.NEUTRAL, 1.2F, 0.95F + p.getRandom().nextFloat() * 0.1F, false);
    }

    /** A thread of light from each wingtip of {@code e}, {@code span} blocks from its middle at height {@code y}, a speck every {@code gap} blocks. */
    private static void tips(ClientLevel level, LivingEntity e, double y, double span, float lean, double gap) {
        double a = e.yBodyRot * Mth.DEG_TO_RAD, roll = lean * Mth.DEG_TO_RAD, out = Math.cos(roll) * span, down = Math.sin(roll) * span;
        // all the way it came this tick, so the thread has no gaps at speed
        double step = 1 / Mth.clamp(Math.ceil(Math.sqrt(e.distanceToSqr(e.xo, e.yo, e.zo)) / gap), 1, 20);
        for (int side = -1; side <= 1; side += 2)
            for (double back = 0; back < 0.999; back += step)
                level.addParticle(ModWeather.RAY_WAKE.get(), true, Mth.lerp(back, e.getX(), e.xo) - Math.cos(a) * out * side, y + (e.yo - e.getY()) * back - down * side,
                        Mth.lerp(back, e.getZ(), e.zo) - Math.sin(a) * out * side, 0, 0, 0);
    }

    private static void bubble(ClientLevel level, Vec3 at, double wide, Vec3 v, RandomSource r) {
        level.addParticle(ModWeather.MOON_BUBBLE.get(), true, at.x + r.nextGaussian() * wide * 0.6, at.y + r.nextGaussian() * wide * 0.3, at.z + r.nextGaussian() * wide * 0.6, v.x, v.y + 0.04, v.z);
    }

    private static void view(ComputeFovModifierEvent e) {
        if (rush < 0.01F || e.getPlayer().isScoping()) return;
        float effects = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        float k = Mth.lerp(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true), rushO, rush);
        e.setNewFovModifier(e.getNewFovModifier() * (float) (1 + SkyFlyersConfig.carryView() * k * effects));
    }

    /** A speck of a wingtip's thread, which hangs where it was drawn and thins away; or a bubble, which rises, wobbles and pops. */
    static final class Mote extends TextureSheetParticle {
        private final boolean bubble;
        private final float size;

        Mote(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean bubble) {
            super(level, x, y, z);
            this.bubble = bubble;
            pickSprite(sprites);
            xd = vx;
            yd = vy;
            zd = vz;
            friction = 0.9F;
            hasPhysics = false;
            lifetime = bubble ? 24 + random.nextInt(20) : 22;
            size = bubble ? 0.07F + random.nextFloat() * 0.09F : 0.04F;
            quadSize = size;
            if (!bubble) setColor(0.56F, 0.94F, 1);
        }

        @Override
        public void tick() {
            super.tick();
            if (bubble) {
                yd += 0.006;
                xd += random.nextGaussian() * 0.004;
                zd += random.nextGaussian() * 0.004;
                if (age >= lifetime - 1) level.addParticle(ParticleTypes.BUBBLE_POP, x, y, z, 0, 0, 0);
                return;
            }
            float left = 1 - age / (float) lifetime;
            quadSize = size * left;
            // thins out by the eye, where single specks would show
            double eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(x, y, z));
            alpha = Math.min(1, left * 1.4F) * (float) Mth.clamp((eye - 1.5) / 2.5, 0, 1);
        }

        @Override
        protected int getLightColor(float partial) {
            return 0xF000F0;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        record Provider(SpriteSet sprites, boolean bubble) implements ParticleProvider<SimpleParticleType> {
            @Override
            public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
                return new Mote(level, x, y, z, vx, vy, vz, sprites, bubble);
            }
        }
    }
}
