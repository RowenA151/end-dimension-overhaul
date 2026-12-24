package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.config.LookConfig;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/**
 * The End Brewer's and the Ingestor's final models (GeckoLib). The glass is translucent; the liquid bone is painted pale
 * and drawn tinted with the potion it brews or the culture it grows, a little lit from inside. An Ingestor's seed floats in
 * its sac. Small glints (scripts/models/brewer_glow.py) shine on both; as one turns into the other its brew fills with
 * breath light, and it goes pale at the moment the models are swapped ({@link io.github.rowena151.endoverhaul.brewer.ChangeGlow}).
 */
public class EndBrewerRenderer<T extends EndBrewer> extends GeoEntityRenderer<T> implements QuickCubes<T> {
    /** The brew's colour when it is full of dragon's breath: abyss cyan, paled by the light in it. */
    private static final int BREATH = 0xFF7FF5E4;

    private static final String[] CLUMPS = {"clump_1", "clump_2", "clump_3"};

    /** An Overfull Brewer's own body, and whether the one being drawn is Overfull. */
    private final NamedGeoModel<T> overfull = new NamedGeoModel<>("overfull", "overfull", true);
    private boolean full;

    @Override
    public software.bernie.geckolib.model.GeoModel<T> getGeoModel() {
        return full ? overfull : super.getGeoModel();
    }

    private EndBrewerRenderer(EntityRendererProvider.Context ctx, String model, float shadow) {
        super(ctx, new NamedGeoModel<>(model, model, true));
        shadowRadius = shadow;
        // its glints: they shine up as it changes shape
        addRenderLayer(new GlowLayer<T>(this, LookConfig.BREWER_GLOW::get).brighter((b, pt) -> 1 + b.changeLit(pt) + 1.5F * b.overfullness().swell(pt)));
    }

    public static EndBrewerRenderer<EndBrewer> brewer(EntityRendererProvider.Context ctx) {
        return new EndBrewerRenderer<>(ctx, "end_brewer", 0.4F) {
            /** The moods and gaits are made for an empty one and hide the clumps: one that holds some shows them in every clip. */
            @Override
            public void preRender(PoseStack pose, EndBrewer brewer, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
                    float partialTick, int light, int overlay, int colour) {
                super.preRender(pose, brewer, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
                if (isReRender || brewer.overfull() || brewer.state() != EndBrewer.READY || brewer.isDeadOrDying()) return;
                for (String c : CLUMPS) model.getBone(c).ifPresent(b -> {
                    if (b.getScaleY() < 0.3F) b.updateScale(1, 1, 1);
                });
            }
        };
    }

    public static EndBrewerRenderer<Ingestor> ingestor(EntityRendererProvider.Context ctx) {
        EndBrewerRenderer<Ingestor> r = new EndBrewerRenderer<>(ctx, "ingestor", 1.4F);
        r.addRenderLayer(new software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer<>(r)); // its throat and eyes
        r.addRenderLayer(new BlockAndItemGeoLayer<>(r) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, Ingestor ingestor) {
                return "culture".equals(bone.getName()) ? ingestor.seed() : null;
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, Ingestor ingestor) {
                return ItemDisplayContext.GROUND;
            }

            @Override
            protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, Ingestor ingestor, MultiBufferSource buffers,
                    float partialTick, int light, int overlay) {
                pose.pushPose();
                float t = ingestor.tickCount + partialTick;
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(t * 1.5F));
                pose.translate(0, Math.sin(t / 20.0) * 0.08, 0);
                pose.scale(1.6F, 1.6F, 1.6F);
                super.renderStackForBone(pose, bone, stack, ingestor, buffers, partialTick, light, overlay);
                pose.popPose();
            }
        });
        return r;
    }

    @Override
    protected float getDeathMaxRotation(T entity) {
        return 0.0F; // it slumps by its own death animation
    }

    @Override
    public void preRender(PoseStack pose, T brewer, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, brewer, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (isReRender) return;
        float s = brewer instanceof Ingestor ? 1.0F : brewer.renderScale() * (brewer.isBaby() ? 0.5F : 1.0F);
        if (full) {
            // swelling, it is wider than it is taller, and shivers
            float w = brewer.overfullness().swell(partialTick), shiver = 1 + 0.03F * w * Mth.sin((brewer.tickCount + partialTick) * 2.6F);
            w *= w;
            pose.scale(s * (1 + 0.42F * w) * shiver, s * (1 + 0.2F * w) / shiver, s * (1 + 0.42F * w) * shiver);
            return;
        }
        pose.scale(s, s, s);
    }

    @Override
    public void render(T brewer, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        full = brewer.overfull();
        super.render(brewer, yaw, partialTick, pose, buffers, light);
        if (brewer instanceof Ingestor i && i.pourTo() instanceof net.minecraft.world.phys.Vec3 to) PourStream.draw(i, to, partialTick, pose, buffers, light);
    }

    /** The light its brew stands in: a little of its own, more while it brews (a slow simmer), all of it as it changes shape. */
    private int brewLight(T brewer, float partialTick, float lit, int light) {
        boolean busy = brewer.state() == EndBrewer.BREWING;
        float own = busy ? LookConfig.BREW_LIGHT_BUSY.f() + 1.5F * Mth.sin((brewer.tickCount + partialTick) * 0.25F) : LookConfig.BREW_LIGHT.f();
        int block = Math.max(LightTexture.block(light), Math.round(Mth.clamp(Mth.lerp(lit, own, 15), 0, 15)));
        return LightTexture.pack(block, LightTexture.sky(light));
    }

    /** Pale as it turns into the other: it covers the swap. */
    @Override
    public int getPackedOverlay(T brewer, float u, float partialTick) {
        float pale = brewer.changeFlash(partialTick);
        if (full) {
            // it blinks white as it swells, faster toward the end
            float w = brewer.overfullness().swell(partialTick);
            pale = Math.max(pale, w * 0.75F * Math.max(0, Mth.sin(w * w * 34)));
        }
        return super.getPackedOverlay(brewer, Math.max(u, LookConfig.CHANGE_FLASH.f() * pale), partialTick);
    }

    @Override
    public void renderRecursively(PoseStack pose, T brewer, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        if (bone.getName().startsWith("liquid")) {
            // Tint the liquid (and the bubbles or swirls in it) with what it brews or grows; the bones below inherit it.
            float lit = brewer.changeLit(partialTick);
            int rgb = FastColor.ARGB32.lerp(lit, 0xFF000000 | brewer.liquidColor(), BREATH);
            colour = FastColor.ARGB32.multiply(colour, rgb);
            if (!isReRender) light = brewLight(brewer, partialTick, lit, light);
        }
        // The bud on an Ingestor's front shines with what its sac holds: faint when empty.
        if (isReRender && "breath_bud".equals(bone.getName()) && brewer instanceof Ingestor i) {
            float full = Math.max(brewer.changeLit(partialTick), Mth.clamp((float) i.stock() / Math.max(1, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.ingestorStock()), 0, 1));
            colour = FastColor.ARGB32.multiply(colour, FastColor.ARGB32.lerp(full, 0xFF404040, 0xFFFFFFFF));
        }
        super.renderRecursively(pose, brewer, bone, renderType, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }
}
