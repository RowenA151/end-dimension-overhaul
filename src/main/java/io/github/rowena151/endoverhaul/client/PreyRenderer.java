package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.CocoonConfig;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The prey (2026-12-17): code-made GeckoLib models (scripts/models/scutter.py, chorus_moth.py, shardmole.py), eyes and crystals glowing. */
public class PreyRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> implements QuickCubes<T> {
    private final float shadow;

    private PreyRenderer(EntityRendererProvider.Context ctx, String model, float shadow) {
        super(ctx, new NamedGeoModel<>(model));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadow = shadow;
        shadowRadius = shadow;
    }

    public static PreyRenderer<Scutter> scutter(EntityRendererProvider.Context ctx) {
        return new PreyRenderer<>(ctx, "scutter", 0.3F);
    }

    public static PreyRenderer<ChorusMoth> moth(EntityRendererProvider.Context ctx) {
        return new PreyRenderer<>(ctx, "chorus_moth", 0.15F);
    }

    public static PreyRenderer<Shardmole> shardmole(EntityRendererProvider.Context ctx) {
        return new PreyRenderer<>(ctx, "shardmole", 0.35F);
    }

    /** A dug-in Shardmole casts no shadow (only its crystals stand above the ground); a calf is half size. */
    @Override
    protected float getShadowRadius(T e) {
        if (e instanceof Shardmole m && m.burrowed()) return 0;
        return e.isBaby() ? shadow / 2 : shadow;
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack pose, T e, software.bernie.geckolib.cache.object.BakedGeoModel model,
            net.minecraft.client.renderer.MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean isReRender, float partialTick,
            int light, int overlay, int colour) {
        super.preRender(pose, e, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender && e.isBaby()) pose.scale(0.5F, 0.5F, 0.5F);
        if (!isReRender && e instanceof ChorusMoth m && m.fed()) { // it swells with every meal on its way to a cocoon
            float s = 1 + (float) CocoonConfig.fedSize() * Math.min(1F, m.meals() / (float) Math.max(1, CocoonConfig.meals()));
            pose.scale(s, s, s);
        }
    }

    /** The Scutter, the Shardmole and the Chorus Moth act out their own deaths (a flip onto the back, a roll onto the side, a tumble). */
    @Override
    protected float getDeathMaxRotation(T e) {
        return e instanceof Scutter || e instanceof Shardmole || e instanceof ChorusMoth ? 0 : super.getDeathMaxRotation(e);
    }
}
