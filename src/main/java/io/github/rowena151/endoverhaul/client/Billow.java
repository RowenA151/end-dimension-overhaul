package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * A billow of dragon's breath, or of dust off the ground: large, so many of them read as one body across an arena, where
 * single specks are lost. It swells as it slows, then breaks up and thins away. Breath is full-bright ({@code look.breath}),
 * dust is lit by the world like the ground it came from ({@code look.stir}).
 */
final class Billow extends TextureSheetParticle {
    /** Set when the client's particles are registered; dust is made without a particle type of its own. */
    static SpriteSet shapes;
    private final SpriteSet sprites;
    private final float size, solid;
    private final boolean lit;
    private final boolean thins;
    private boolean slow;

    private Billow(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, int rgb, float size, float solid, int ticks, boolean lit) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lit = lit;
        this.solid = solid;
        this.size = size * (0.6F + random.nextFloat() * 0.8F);
        xd = vx;
        yd = vy;
        zd = vz;
        friction = 0.94F;
        hasPhysics = false;
        lifetime = Math.max(2, (int) (ticks * (0.7F + random.nextFloat() * 0.6F)));
        oRoll = roll = random.nextInt(4) * Mth.HALF_PI;
        setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
        thins = !lit && !leaves(x, y, z, vx, vy, vz);
        alpha = solid * (thins ? clear(x, y, z, 1) : 1F);
        setSpriteFromAge(sprites);
    }

    static Billow breath(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        float t = level.random.nextFloat();
        return new Billow(level, x, y, z, vx, vy, vz, shapes, FastColor.ARGB32.lerp(t * t, LookConfig.BREATH_FROM.i(), LookConfig.BREATH_TO.i()), // mostly the deeper cyan
                LookConfig.BREATH_SIZE.f(), LookConfig.BREATH_ALPHA.f(), LookConfig.BREATH_TICKS.i(), false);
    }

    static Billow dust(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, int rgb) {
        return new Billow(level, x, y, z, vx, vy, vz, shapes, rgb, LookConfig.DUST_SIZE.f(), LookConfig.DUST_ALPHA.f(), LookConfig.DUST_TICKS.i(), true);
    }

    /** Haze over a well: it gathers and thins slowly, so no puff is seen to start or end. */
    static Billow haze(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        Billow b = new Billow(level, x, y, z, vx, vy, vz, sprites, LookConfig.HAZE_COLOUR.i(), LookConfig.HAZE_SIZE.f(), LookConfig.HAZE_ALPHA.f(), LookConfig.HAZE_TICKS.i(), false);
        b.slow = true;
        b.alpha = 0;
        return b;
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) return;
        setSpriteFromAge(sprites);
        float left = 1F - (float) age / lifetime;
        alpha = solid * (slow ? Mth.sin(left * Mth.PI) : Math.min(1F, left * 2.5F)) * (thins ? clear(x, y, z, 1) : 1F);
    }

    /** How much of a breath's puff is left at this place: it thins out in front of the camera, so it never blinds you. {@code share}: of the configured distance. */
    static float clear(double x, double y, double z, float share) {
        float within = LookConfig.BREATH_CLEAR.f() * share;
        if (within <= 0) return 1F;
        double d = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
        return (float) Mth.clamp((d - within * 0.3) / (within * 0.7), 0.0, 1.0);
    }

    /** Blown away from the camera, as from your own Breath Horn: that never hides what is coming at you. */
    static boolean leaves(double x, double y, double z, double vx, double vy, double vz) {
        var off = new net.minecraft.world.phys.Vec3(x, y, z).subtract(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        var way = new net.minecraft.world.phys.Vec3(vx, vy, vz);
        return way.lengthSqr() > 0.01 && off.normalize().dot(way.normalize()) > 0.5;
    }

    @Override
    public float getQuadSize(float partial) {
        return size * (0.5F + 0.8F * Math.min(1F, (age + partial) / lifetime * 1.6F));
    }

    @Override
    protected int getLightColor(float partial) {
        return lit ? GroundChip.lift(super.getLightColor(partial)) : 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
