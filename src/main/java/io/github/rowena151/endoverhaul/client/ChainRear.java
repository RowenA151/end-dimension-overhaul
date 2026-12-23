package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.ChainConfig;
import io.github.rowena151.endoverhaul.fx.ChainRearParticle;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * A tower crystal about to throw its chain: real links (the chain it throws, {@link ChainShotRenderer}) wind round the
 * crystal, and the loose end lifts off and rears toward whom it wants, longer and stiller as the throw nears.
 */
final class ChainRear extends Particle {
    /** Ticks without word from the server after which it falls slack, and how long that takes. */
    private static final int LOST = 3, SLACK = 6;
    /** The one chain of each crystal now winding up, by entity id (render thread only). */
    private static final java.util.Map<Integer, ChainRear> SHOWN = new java.util.HashMap<>();

    static void register() {
        // the engine drops its particles without a word to them when the world changes, and each holds the world it was in
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload e) -> {
            if (e.getLevel().isClientSide()) SHOWN.clear();
        });
    }

    private final int owner;
    private int target, since;
    private float share, shareO, want;
    /** Game time it last ticked: the engine can drop its particles (a resource reload) without a word to them. */
    private long ticked;

    private ChainRear(ClientLevel level, double x, double y, double z, ChainRearParticle p) {
        super(level, x, y, z);
        owner = p.owner();
        hasPhysics = false;
        ticked = level.getGameTime();
        hear(p);
    }

    /** News of a crystal's wind-up: a new chain for the engine to show, or null if it already has one. */
    static Particle of(ClientLevel level, double x, double y, double z, ChainRearParticle p) {
        SHOWN.values().removeIf(o -> o.level != level || !o.isAlive() || level.getGameTime() - o.ticked > LOST);
        ChainRear c = SHOWN.get(p.owner());
        if (c != null) {
            c.hear(p);
            return null;
        }
        c = new ChainRear(level, x, y, z, p);
        SHOWN.put(p.owner(), c);
        return c;
    }

    private void hear(ChainRearParticle p) {
        target = p.target();
        want = p.share();
        since = 0;
    }

    @Override
    public void tick() {
        ticked = level.getGameTime();
        shareO = share;
        if (++since > LOST) want = 0;
        share = want > 0 ? want : share - 1F / SLACK;
        if (share <= 0 && since > LOST || level.getEntity(owner) == null) {
            remove();
            SHOWN.remove(owner, this);
        }
    }

    @Override
    public void render(VertexConsumer unused, Camera camera, float partial) {
        Entity c = level.getEntity(owner), t = level.getEntity(target);
        if (c == null || t == null) return;
        float k = Mth.clamp(Mth.lerp(partial, shareO, share), 0, 1), time = age(partial);
        Vec3 mid = c.getPosition(partial).add(0, 1, 0).subtract(camera.getPosition());
        Vec3 to = t.getPosition(partial).add(0, t.getBbHeight() * 0.5, 0).subtract(camera.getPosition()).subtract(mid).normalize();
        Vec3 side = to.cross(Math.abs(to.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(to);
        double r = ChainConfig.crystalWardCoil(), reach = ChainConfig.crystalWardRear() * k * k, end = Math.atan2(to.z, to.x);
        var points = new java.util.ArrayList<Vec3>();
        // wound round the crystal, tightening on; its last turn ends on the side it will strike from
        double turns = 0.5 + 2.0 * k;
        int n = 14 + (int) (turns * 10);
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n, a = end - (1 - f) * turns * Math.PI * 2;
            points.add(mid.add(Math.cos(a) * r, -0.7 + 1.1 * f + 0.06 * Math.sin(time * 0.6 + i), Math.sin(a) * r));
        }
        // the loose end: it sways as it rises, and steadies as it takes aim
        Vec3 from = points.getLast();
        for (int i = 1; i <= 12 && reach > 0.1; i++) {
            double f = i / 12.0, sway = Math.sin(time * 0.35 + f * 3) * f * 0.8 * (1 - k * 0.8), arch = Math.sin(f * Math.PI) * 0.6;
            points.add(from.add(to.scale(reach * f)).add(side.scale(sway)).add(up.scale(arch)));
        }
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        // it glows as the crystal's power runs into it, so it is seen from the ground
        ChainShotRenderer.links(new PoseStack().last(), buffers, points, (float) ChainConfig.crystalWardThick(), LightTexture.FULL_BRIGHT);
        buffers.endBatch();
    }

    private float age(float partial) {
        return level.getGameTime() % 100_000L + partial;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(float partial) {
        return net.minecraft.world.phys.AABB.INFINITE;
    }
}
