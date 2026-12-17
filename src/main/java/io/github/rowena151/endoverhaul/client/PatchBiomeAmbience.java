package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.domain.StormFogCurve;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The Duskcap Forest's air (docs/11, V1-I), on the client. A low lilac mist lies among the stalks (thinning to nothing
 * {@code mushroom.mistClear} blocks above the ground, a little closer and dimmer where life is 0). Where living dragons
 * give the spot life, spores drift down and soft light motes rise ({@code mushroom.spores} a tick at full life); where
 * there is none the air is still. Everything follows the live life value, never the biome alone. The Inverted Shelf's
 * upfall (1.0.0) lives here too: particles falling upward under its hanging rock, motes alive, dust quiet.
 */
public final class PatchBiomeAmbience {
    private PatchBiomeAmbience() {}

    private static final float MIST_R = 0.30F, MIST_G = 0.25F, MIST_B = 0.40F;
    /** The mist as last drawn, 0..1 (eased), and its far plane. */
    private static float eased = 0.0F, easedFar = 1024.0F;
    private static long lastNanos;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> {
            if (e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !clearAir(e.getCamera())) return;
            float s = mist(e.getCamera().getPosition());
            if (s <= 0.002F) return;
            float vanilla = e.getFarPlaneDistance();
            float target = Math.min(vanilla, easedFar);
            float far = Mth.lerp(s, vanilla, target);
            if (far >= vanilla - 0.5F) return;
            float[] planes = StormFogCurve.planes(e.getNearPlaneDistance(), vanilla, target, StormFogCurve.strengthOf(vanilla, target, far), 0.3F);
            e.setNearPlaneDistance(planes[0]);
            e.setFarPlaneDistance(planes[1]);
            e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (!clearAir(e.getCamera())) return;
            float s = eased * 0.6F;
            if (s <= 0.002F) return;
            e.setRed(e.getRed() + (MIST_R - e.getRed()) * s);
            e.setGreen(e.getGreen() + (MIST_G - e.getGreen()) * s);
            e.setBlue(e.getBlue() + (MIST_B - e.getBlue()) * s);
        });
    }

    /**
     * Whether the mist may touch this frame's fog: the camera in the End, in open air (not water, lava or powder snow),
     * and its entity neither blind nor in the Darkness (their own fog wins). Anything else also drops the eased mist,
     * so it never carries over into another dimension or out of water.
     */
    private static boolean clearAir(net.minecraft.client.Camera camera) {
        ClientLevel level = Minecraft.getInstance().level;
        boolean ok = level != null && level.dimension() == Level.END && camera.getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE
                && !(camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity le
                        && (le.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) || le.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)));
        if (!ok) reset();
        return ok;
    }

    /** Forget the mist at once (left the End, or under water): it eases in again from nothing. */
    private static void reset() {
        eased = 0.0F;
        easedFar = 1024.0F;
        lastNanos = 0;
    }

    /** How deep in the Duskcap mist the camera is, 0..1, eased in time; also eases the mist's far plane by the life. */
    private static float mist(net.minecraft.world.phys.Vec3 eye) {
        ClientLevel level = Minecraft.getInstance().level;
        float want = 0.0F, far = easedFar;
        if (level != null && level.dimension() == Level.END) {
            BlockPos at = BlockPos.containing(eye);
            float in = 0;
            int[][] ring = {{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}};
            for (int[] o : ring) if (level.getBiome(at.offset(o[0], 0, o[1])).is(ModPatchBiomes.DUSKCAP_FOREST)) in += 1;
            in /= ring.length;
            if (in > 0) {
                float clear = EndOverhaulConfig.mushroomMistClear();
                float up = Mth.clamp(groundBelow(level, eye, clear) / clear, 0.0F, 1.0F);
                want = in * (1.0F - StormFogCurve.smooth(up));
                float life = (float) DomainSync.clientLife(level.dimension(), eye.x, eye.z);
                far = Mth.lerp(life, EndOverhaulConfig.mushroomMistDistanceQuiet(), EndOverhaulConfig.mushroomMistDistance());
            }
        }
        long now = System.nanoTime();
        double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
        lastNanos = now;
        eased = StormFogCurve.ease(eased, want, dt, 2.0);
        easedFar = eased <= 0.002F ? far : StormFogCurve.ease(easedFar, far, dt, 2.0);
        return eased;
    }

    private static float groundBelow(Level level, net.minecraft.world.phys.Vec3 eye, float clear) {
        var pos = new BlockPos.MutableBlockPos(Mth.floor(eye.x), Mth.floor(eye.y), Mth.floor(eye.z));
        int steps = Mth.ceil(clear);
        for (int i = 0; i <= steps && pos.getY() >= level.getMinBuildHeight(); i++, pos.move(0, -1, 0))
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return (float) (eye.y - (pos.getY() + 1));
        return clear;
    }

    /**
     * The Inverted Shelf's upfall (1.0.0): under its hanging rock, particles fall upward toward the undersides. Where
     * living dragons give life, glowing motes ({@code invertedShelf.upfallMotes} a tick at full life); where there is
     * none, a slow grey dust ({@code upfallDust}), giving way to the motes as the live life rises. Only in air with rock
     * overhead, so it gathers under the spires and shelves, not over the island tops. Visual only: gravity is unchanged.
     */
    private static void upfall(ClientLevel level, double px, double py, double pz) {
        double life = DomainSync.clientLife(level.dimension(), px, pz);
        double motes = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.upfallMotes() * life;
        double dust = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.upfallDust() * (1 - life);
        if (motes + dust <= 0 || !level.getBiome(BlockPos.containing(px, py, pz)).is(ModPatchBiomes.INVERTED_SHELF)) return;
        var r = level.random;
        int range = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.upfallRange();
        int count = (int) (motes + dust) + (r.nextDouble() < (motes + dust) % 1 ? 1 : 0);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < count; i++) {
            double x = px + (r.nextDouble() - 0.5) * 2 * range, y = py + (r.nextDouble() - 0.6) * range, z = pz + (r.nextDouble() - 0.5) * 2 * range;
            m.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
            if (!level.getBlockState(m).isAir() || !level.getBiome(m).is(ModPatchBiomes.INVERTED_SHELF)) continue;
            boolean roof = false;
            for (int k = 1; k <= 24 && !roof; k++) roof = !level.getBlockState(m.move(0, 1, 0)).isAir();
            if (!roof) continue;
            if (r.nextDouble() * (motes + dust) < motes)
                level.addParticle(ParticleTypes.END_ROD, x, y, z, (r.nextDouble() - 0.5) * 0.01, 0.03 + r.nextDouble() * 0.04, (r.nextDouble() - 0.5) * 0.01);
            else level.addParticle(ParticleTypes.MYCELIUM, x, y, z, 0, 0.02 + r.nextDouble() * 0.02, 0);
        }
    }

    /** Spores and light motes round the player in the Duskcap Forest, as many as the live life there allows. */
    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.END) {
            reset(); // left the End: no mist carried into the next dimension
            return;
        }
        if (mc.player == null || mc.isPaused()) return;
        upfall(level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        double rate = EndOverhaulConfig.mushroomSpores();
        if (rate <= 0) return;
        var r = level.random;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        double life = DomainSync.clientLife(level.dimension(), px, pz);
        if (life <= 0) return; // a quiet patch: still air
        double n = rate * life;
        int count = (int) n + (r.nextDouble() < n - (int) n ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double x = px + (r.nextDouble() - 0.5) * 28, y = py + (r.nextDouble() - 0.3) * 14, z = pz + (r.nextDouble() - 0.5) * 28;
            BlockPos at = BlockPos.containing(x, y, z);
            if (!level.getBlockState(at).isAir() || !level.getBiome(at).is(ModPatchBiomes.DUSKCAP_FOREST)) continue;
            if (r.nextInt(3) == 0) level.addParticle(ModWeather.SWARM_MOTE.get(), x, y, z, 0, 0, 0); // a soft light mote, rising
            else level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, (r.nextDouble() - 0.5) * 0.02, -0.01, (r.nextDouble() - 0.5) * 0.02); // a spore
        }
    }
}
