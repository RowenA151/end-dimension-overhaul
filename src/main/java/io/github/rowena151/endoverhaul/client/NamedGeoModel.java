package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

/** A GeckoLib model read from geo/, animations/ and textures/entity/ under one name; translucent if asked. */
public class NamedGeoModel<T extends GeoAnimatable> extends GeoModel<T> {
    private final ResourceLocation geo, texture, animations;
    private final boolean translucent;

    public NamedGeoModel(String name, String texture, boolean translucent) {
        this.geo = EndOverhaul.id("geo/" + name + ".geo.json");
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

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture) {
        return translucent ? RenderType.entityTranslucent(texture) : super.getRenderType(animatable, texture);
    }
}
