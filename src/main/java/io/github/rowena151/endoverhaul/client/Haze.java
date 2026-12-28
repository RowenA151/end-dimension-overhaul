package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A puff of haze: over a First's well, or of the mist a breath storm leaves ({@link StormMist}). It gathers and thins slowly,
 * so none is seen to start or end, and is gone before it gets to your eyes.
 */
final class Haze extends TextureSheetParticle {
    /** Set when the client's particles are registered; the storm's mist is made without a particle type of its own. */
    static SpriteSet shapes;
    private final float size, solid, clear;

    private Haze(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, int rgb, double size, double solid, int ticks, double clear) {
        super(level, x, y, z);
        this.size = (float) size * (0.7F + random.nextFloat() * 0.6F);
        this.solid = (float) solid;
        this.clear = (float) clear;
        xd = vx;
        yd = vy;
        zd = vz;
        friction = 0.94F;
        hasPhysics = false;
        lifetime = Math.max(2, (int) (ticks * (0.7F + random.nextFloat() * 0.6F)));
        oRoll = roll = random.nextFloat() * Mth.TWO_PI;
        setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
        pickSprite(shapes);
        alpha = 0;
    }

    /** Over a well; thrown out with any speed, the dark an Aberrant shrieks, whose puffs are larger. */
    static Haze well(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        boolean thrown = vx * vx + vy * vy + vz * vz > 0.01;
        return new Haze(level, x, y, z, vx, vy, vz, LookConfig.HAZE_COLOUR.i(), (thrown ? LookConfig.HAZE_THROWN : LookConfig.HAZE_SIZE).get(), LookConfig.HAZE_ALPHA.get(),
                LookConfig.HAZE_TICKS.i(), LookConfig.HAZE_CLEAR.get());
    }

    static Haze mist(ClientLevel level, double x, double y, double z, double vx, double vz, double share) {
        Haze h = new Haze(level, x, y, z, vx, 0, vz, LookConfig.MIST_COLOUR.i(), LookConfig.MIST_SIZE.get(), LookConfig.MIST_ALPHA.get() * share, LookConfig.MIST_TICKS.i(), LookConfig.MIST_CLEAR.get());
        h.friction = 1;
        return h;
    }

    /** What is left of something this far from the eyes that is to be clear of them: nothing at a third of {@code within}, all of it from there on. */
    static float left(double distance, double within) {
        return within <= 0 ? 1F : (float) Mth.clamp((distance - within / 3) / (within * 2 / 3), 0.0, 1.0);
    }

    static double off(Camera camera, double x, double y, double z) {
        return camera.getPosition().distanceTo(new Vec3(x, y, z));
    }

    @Override
    public void tick() {
        super.tick();
        if (!removed) alpha = solid * Mth.sin((float) age / lifetime * Mth.PI) * left(off(Minecraft.getInstance().gameRenderer.getMainCamera(), x, y, z), clear);
    }

    @Override
    public float getQuadSize(float partial) {
        return size * (0.7F + 0.5F * Math.min(1F, (age + partial) / lifetime));
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
