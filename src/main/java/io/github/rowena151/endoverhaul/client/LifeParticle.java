package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * What a block gives off as the land's life changes under it (life/LifeCatchup): flakes of ash that lift, turn over and
 * sink again where it dies, and glowing motes that climb where it wakes.
 */
public class LifeParticle extends TextureSheetParticle {
    private final boolean waking;
    private final float turn;
    private final double sway;

    protected LifeParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, boolean waking) {
        super(level, x, y, z);
        this.waking = waking;
        pickSprite(sprites);
        setSize(0.05F, 0.05F);
        sway = random.nextDouble() * Math.PI * 2;
        xd = (random.nextDouble() - 0.5) * 0.03;
        zd = (random.nextDouble() - 0.5) * 0.03;
        yd = waking ? 0.03 + random.nextDouble() * 0.03 : 0.06 + random.nextDouble() * 0.05;
        friction = waking ? 0.99F : 0.94F;
        gravity = waking ? 0 : 0.03F;
        lifetime = waking ? 45 + random.nextInt(35) : 50 + random.nextInt(40);
        quadSize = waking ? 0.09F + random.nextFloat() * 0.07F : 0.11F + random.nextFloat() * 0.07F;
        roll = oRoll = random.nextFloat() * 6.28F;
        turn = waking ? 0 : (random.nextFloat() - 0.5F) * 0.25F;
        alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        float t = age / (float) lifetime;
        alpha = Math.min(1, Math.min(t * 8, (1 - t) * 2));
        oRoll = roll;
        if (!onGround) roll += turn;
        double a = sway + age * 0.12;
        xd += Math.cos(a) * 0.0012;
        zd += Math.sin(a) * 0.0012;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partial) {
        if (waking) return 0xF000F0;
        // The End's ground is dark: ash keeps a little light of its own, so it shows against it.
        int light = super.getLightColor(partial);
        return light & 0xF00000 | Math.max(light & 0xF0, 0x80);
    }

    public record Provider(SpriteSet sprites, boolean waking) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            // Sent whatever the distance, so the Particles setting is asked here.
            var shown = net.minecraft.client.Minecraft.getInstance().options.particles().get();
            if (shown == net.minecraft.client.ParticleStatus.MINIMAL || shown == net.minecraft.client.ParticleStatus.DECREASED && level.random.nextBoolean()) return null;
            return new LifeParticle(level, x, y, z, sprites, waking);
        }
    }
}
