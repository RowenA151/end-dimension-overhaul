package io.github.rowena151.endoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A Void Tear dripping: it swells under the stone, falls, and spreads a moment where it lands. Abyss cyan, lit from within.
 * Given a speed it is spray instead: thrown at once, falling in an arc. */
public class TearDripParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    /** When the next drip may be heard (game time). */
    private static long quietUntil;

    private int hang;
    private boolean landed;

    protected TearDripParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        setSize(0.01F, 0.01F);
        xd = yd = zd = 0;
        gravity = 0;
        hang = 30 + random.nextInt(20);
        lifetime = 200;
        quadSize *= 1.15F;
        setColor(0.25F, 0.90F, 0.82F);
        setSprite(sprites.get(0, 2));
    }

    private void spray(double dx, double dy, double dz) {
        xd = dx;
        yd = dy;
        zd = dz;
        hang = 0;
        lifetime = 60;
        setSprite(sprites.get(1, 2));
    }

    /** Whether the last drip has been quiet long enough for another to be heard: a whole roof of them would blur into a rattle. */
    private boolean rested(long now) {
        int most = io.github.rowena151.endoverhaul.config.UnderConfig.tearDripSoundGap(), least = most / 6;
        // a wait longer than one can be is from another world
        if (now < quietUntil && quietUntil - now <= most) return false;
        quietUntil = now + least + random.nextInt(most - least + 1);
        return true;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        if (hang > 0) {
            yd = -0.0006;
            move(0, yd, 0);
            if (--hang == 0) setSprite(sprites.get(1, 2));
            return;
        }
        if (landed) return;
        yd = (yd - 0.04) * 0.98;
        move(xd, yd, zd);
        if (onGround || !level.getFluidState(net.minecraft.core.BlockPos.containing(x, y, z)).isEmpty()) {
            landed = true;
            // heard where it is seen to land, close by; only some (tearDripSoundShare) and seldom two at once, so a dripping roof patters and does not rattle
            var eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            if (random.nextDouble() < io.github.rowena151.endoverhaul.config.UnderConfig.tearDripSoundShare() && eye.distanceToSqr(x, y, z) < 14 * 14 && rested(level.getGameTime()))
                level.playLocalSound(x, y, z, io.github.rowena151.endoverhaul.registry.ModSounds.VOID_TEARS_LAND.get(), net.minecraft.sounds.SoundSource.AMBIENT, 1.0F, 0.9F + random.nextFloat() * 0.2F, false);
            setSprite(sprites.get(2, 2));
            setColor(0.78F, 1.0F, 0.96F);
            lifetime = age + 10 + random.nextInt(8);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            TearDripParticle p = new TearDripParticle(level, x, y, z, sprites);
            if (vx != 0 || vy != 0 || vz != 0) p.spray(vx, vy, vz);
            return p;
        }
    }
}
