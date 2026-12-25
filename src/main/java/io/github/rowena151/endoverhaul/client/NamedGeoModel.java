package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

/** A GeckoLib model read from geo/, animations/ and textures/entity/ under one name; translucent if asked; with its life layer. */
public class NamedGeoModel<T extends GeoAnimatable> extends GeoModel<T> {
    private final String name;
    private final ResourceLocation geo, texture, animations;
    private final boolean translucent;

    public NamedGeoModel(String name, String texture, boolean translucent) {
        this(name, name, texture, translucent);
    }

    /** A model with a geo of its own over another's bones: clips and life layer from {@code name}, the geo from {@code geoName}. */
    public NamedGeoModel(String name, String geoName, String texture, boolean translucent) {
        this.name = name;
        this.geo = EndOverhaul.id("geo/" + geoName + ".geo.json");
        this.texture = EndOverhaul.id("textures/entity/" + texture + ".png");
        this.animations = EndOverhaul.id("animations/" + name + ".animation.json");
        this.translucent = translucent;
    }

    public NamedGeoModel(String name) {
        this(name, name, false);
    }

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return geo;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return animations;
    }

    /** What {@link GroundFollow} does to a creature's bones: last, over its clips and life layer. */
    public interface Ground<T> {
        void pose(T animatable, long instanceId, float partialTick);
    }

    private Ground<T> ground;

    /** Set for a creature whose body follows the ground. */
    public void ground(Ground<T> pose) {
        ground = pose;
    }

    /** Subclasses that override this call super first, then change bones: the life layer goes on before their changes. */
    @Override
    public void setCustomAnimations(T animatable, long instanceId, software.bernie.geckolib.animation.AnimationState<T> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        ClipEase.apply(this, animatable, instanceId, state);
        beforeLife(animatable, state);
        LifeLayer.apply(this, animatable, instanceId, state, name);
        BabyLook.shape(this, name, animatable);
        if (ground != null) ground.pose(animatable, instanceId, state.getPartialTick());
    }

    /**
     * Changes to the clips' pose that the life layer should go on top of (it adds look, breath and sway to whatever
     * the bones hold by then), e.g. a pose scaled by a synced value. Nothing by default.
     */
    protected void beforeLife(T animatable, software.bernie.geckolib.animation.AnimationState<T> state) {}

    /** For {@link #setCustomAnimations}: keeps only {@code share} of the pitch these bones ended up with, clip and life layer both. */
    protected void easePitch(float share, String... bones) {
        for (String name : bones)
            getBone(name).ifPresent(b -> {
                b.setRotX(b.getRotX() * share);
                b.resetStateChanges(); // as the life layer does, so the clip still resets it next frame
            });
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture) {
        return translucent ? RenderType.entityTranslucent(texture) : super.getRenderType(animatable, texture);
    }
}
