package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.config.CocoonConfig;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.variant.GaleScutter;
import io.github.rowena151.endoverhaul.variant.HushedScutter;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import net.minecraft.client.renderer.MultiBufferSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The prey (2026-12-17): code-made GeckoLib models (scripts/models/scutter.py, chorus_moth.py, shardmole.py), eyes and crystals glowing. */
public class PreyRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> implements QuickCubes<T> {
    private final float shadow;

    private PreyRenderer(EntityRendererProvider.Context ctx, String model, float shadow) {
        this(ctx, model, model, shadow);
    }

    /** A variant ({@code variant/}): its own body and skin over its parent's clips. */
    private PreyRenderer(EntityRendererProvider.Context ctx, String parent, String model, float shadow) {
        super(ctx, new NamedGeoModel<>(parent, model, model, false));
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

    public static PreyRenderer<GaleScutter> galeScutter(EntityRendererProvider.Context ctx) {
        return new PreyRenderer<>(ctx, "scutter", "gale_scutter", 0.35F);
    }

    public static PreyRenderer<HushedScutter> hushedScutter(EntityRendererProvider.Context ctx) {
        return new PreyRenderer<>(ctx, "scutter", "hushed_scutter", 0.3F);
    }

    /** Its rods are gone while they grow back, and under an islet it walks upside down. */
    public static PreyRenderer<StormShardmole> stormShardmole(EntityRendererProvider.Context ctx) {
        return new PreyRenderer<>(ctx, "shardmole", "storm_shardmole", 0.35F) {
            @Override
            public void preRender(PoseStack pose, StormShardmole m, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender, float partialTick,
                    int light, int overlay, int colour) {
                getGeoModel().getBone("crystals").ifPresent(b -> b.setHidden(!m.rods())); // bones are shared by all of them
                super.preRender(pose, m, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
            }

            @Override
            protected void applyRotations(StormShardmole m, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
                super.applyRotations(m, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
                if (!m.hanging()) return;
                pose.translate(0, m.getBbHeight(), 0);
                pose.mulPose(Axis.ZP.rotationDegrees(180));
            }
        };
    }

    /** A dug-in Shardmole casts no shadow (only its crystals stand above the ground); a calf is half size. */
    @Override
    protected float getShadowRadius(T e) {
        if (e instanceof Shardmole m && m.burrowed() || e instanceof StormShardmole s && s.hanging()) return 0;
        return e.isBaby() ? shadow / 2 : shadow;
    }

    @Override
    public void preRender(PoseStack pose, T e, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender, float partialTick,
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
