package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * A glow over a dark creature so it reads in the End's dark (polish, Dec 21): the model drawn again, full-bright and
 * added to itself, with {@code textures/entity/glow/<texture's name>.png} (scripts/glow-textures.py: abyss cyan, pale
 * and star-gold where it glows, black elsewhere). Not GeckoLib's _glowmask, which glows in the base texture's own
 * colour and cuts those texels out of the base. Breathes slowly ({@code look.glow.pulse}); strength by config.
 */
public final class GlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private static final Map<ResourceLocation, ResourceLocation> GLOWS = new ConcurrentHashMap<>();
    private final DoubleSupplier strength;
    private final boolean far;
    /** Its own texture under textures/entity/glow (null: the base texture's), and how much an animatable flares now (added). */
    @javax.annotation.Nullable private ResourceLocation own;
    private Flare<T> flare = (animatable, partialTick) -> 0.0F;

    /** How much brighter one creature glows at the moment: it is gathering itself. */
    public interface Flare<T> {
        float of(T animatable, float partialTick);
    }

    public GlowLayer(GeoRenderer<T> renderer, DoubleSupplier strength) {
        this(renderer, strength, false);
    }

    /** How much brighter one is just now (1: as ever). */
    @FunctionalInterface
    public interface Lift<T> {
        float of(T animatable, float partialTick);
    }

    @javax.annotation.Nullable private Lift<T> lift;

    /** Brightens each one by {@code lift}. */
    public GlowLayer<T> brighter(Lift<T> lift) {
        this.lift = lift;
        return this;
    }

    /** With {@code far}, it brightens with distance ({@code look.glow.farBoost}): for what is seen from across an arena. */
    public GlowLayer(GeoRenderer<T> renderer, DoubleSupplier strength, boolean far) {
        super(renderer);
        this.strength = strength;
        this.far = far;
    }

    public GlowLayer<T> flaring(Flare<T> flare) {
        this.flare = flare;
        return this;
    }

    /** Draws {@code glow/<name>.png} instead of the one named as the base texture. */
    public GlowLayer<T> of(String name) {
        own = EndOverhaul.id("textures/entity/glow/" + name + ".png");
        return this;
    }

    /** The glow texture for a base texture: the same file name under textures/entity/glow/. */
    static ResourceLocation glowOf(ResourceLocation base) {
        return GLOWS.computeIfAbsent(base, b -> {
            String p = b.getPath();
            return EndOverhaul.id("textures/entity/glow/" + p.substring(p.lastIndexOf('/') + 1));
        });
    }

    @Override
    public void render(PoseStack pose, T animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            float partialTick, int light, int overlay) {
        if (animatable instanceof Entity e && e.isInvisible()) return;
        float s = LookConfig.glowLayers() ? (float) strength.getAsDouble() : 0.0F; // a flare is a warning: it shows with the glows off too
        if (lift != null) s *= lift.of(animatable, partialTick);
        float flares = flare.of(animatable, partialTick);
        if (animatable instanceof io.github.rowena151.endoverhaul.dragon.ClusterDragon d) flares += (float) strength.getAsDouble() * LookConfig.GLOW_GATHER.f() * d.gathered(partialTick);
        if (s <= 0.001F && flares <= 0.001F) return;
        var mc = Minecraft.getInstance();
        if (mc.level != null && animatable instanceof Entity e) {
            float pulse = LookConfig.GLOW_PULSE.f();
            double t = mc.level.getGameTime() + partialTick + (e.getId() * 37 % 200);
            s *= 1.0F - pulse * 0.5F + pulse * 0.5F * (float) Math.sin(t * 0.06);
        }
        if (far && animatable instanceof Entity e && mc.level != null && mc.level.getEntity(e.getId()) == e) { // not one drawn in a screen
            double dist = Math.sqrt(mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(e.position()));
            s *= 1.0F + LookConfig.GLOW_FAR.f() * Mth.clamp((float) (dist - 32) / 64.0F, 0.0F, 1.0F);
        }
        s = PackGlow.strength(s + flares);
        ResourceLocation texture = own != null ? own : glowOf(getTextureResource(animatable));
        RenderType glow = GlowTypes.added(texture);
        QuickCubes.onlyLit(texture);
        try {
            // it is added to what is there: strength past 1 is drawn as further passes
            for (; s > 0.01F; s -= 1.0F) {
                int c = Math.round(255 * Math.min(1.0F, s));
                getRenderer().reRender(model, pose, buffers, animatable, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT, overlay,
                        0xFF000000 | c << 16 | c << 8 | c);
            }
        } finally {
            QuickCubes.everySide();
        }
    }
}
