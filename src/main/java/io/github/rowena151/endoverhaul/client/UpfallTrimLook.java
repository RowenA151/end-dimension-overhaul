package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gravity.UpfallTrim;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.renderer.texture.atlas.sources.PalettedPermutations;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/**
 * How an Upfall trim looks, on any armor and any pattern, other mods' too. Vanilla lists every pattern and every armor icon
 * by name for each material; this colours all the patterns there are ({@link Source}) and lays the trim over the icon of any
 * armor item, so no vanilla file is replaced.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class UpfallTrimLook {
    private UpfallTrimLook() {}

    /** The trim material's {@code asset_name}, the end of its sprites' names. */
    private static final String ASSET = "endoverhaul_upfall";
    private static final SpriteSourceType SOURCE = new SpriteSourceType(Source.CODEC);
    private static final Map<ArmorItem.Type, ModelResourceLocation> LAYERS = new EnumMap<>(Map.of(
            ArmorItem.Type.HELMET, layer("helmet"), ArmorItem.Type.CHESTPLATE, layer("chestplate"),
            ArmorItem.Type.LEGGINGS, layer("leggings"), ArmorItem.Type.BOOTS, layer("boots")));

    private static ModelResourceLocation layer(String piece) {
        return ModelResourceLocation.standalone(EndOverhaul.id("trim/" + piece));
    }

    @SubscribeEvent
    static void sources(RegisterSpriteSourceTypesEvent e) {
        e.register(EndOverhaul.id("upfall_trims"), SOURCE);
    }

    @SubscribeEvent
    static void models(ModelEvent.RegisterAdditional e) {
        LAYERS.values().forEach(e::register);
    }

    @SubscribeEvent
    static void baked(ModelEvent.ModifyBakingResult e) {
        Map<ArmorItem.Type, BakedModel> trims = new EnumMap<>(ArmorItem.Type.class);
        LAYERS.forEach((type, id) -> trims.put(type, new Untinted(e.getModels().get(id))));
        BuiltInRegistries.ITEM.entrySet().forEach(entry -> {
            if (entry.getValue() instanceof ArmorItem armor && trims.containsKey(armor.getType()))
                e.getModels().computeIfPresent(ModelResourceLocation.inventory(entry.getKey().location()), (id, model) -> new Armor(model, trims.get(armor.getType())));
        });
    }

    /** Colours every grey trim texture in a folder, whichever mod it is from, in the Upfall palette. */
    private record Source(String folder) implements SpriteSource {
        static final MapCodec<Source> CODEC = Codec.STRING.fieldOf("folder").xmap(Source::new, Source::folder);

        @Override
        public void run(ResourceManager resources, Output output) {
            FileToIdConverter files = new FileToIdConverter("textures/" + folder, ".png");
            List<ResourceLocation> textures = new ArrayList<>();
            for (ResourceLocation file : files.listMatchingResources(resources).keySet()) textures.add(TEXTURE_ID_CONVERTER.fileToId(file));
            new PalettedPermutations(textures, ResourceLocation.withDefaultNamespace("trims/color_palettes/trim_palette"),
                    Map.of(ASSET, EndOverhaul.id("trims/color_palettes/upfall"))).run(resources, output);
        }

        @Override
        public SpriteSourceType type() {
            return SOURCE;
        }
    }

    /** An armor item's model, which picks the trimmed one for a stack with our trim. */
    private static final class Armor extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        Armor(BakedModel plain, BakedModel trim) {
            super(plain);
            Map<BakedModel, BakedModel> made = new ConcurrentHashMap<>();
            overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                    // Our item_model_index 0 is below every vanilla trim's, so this is the icon without a trim.
                    BakedModel found = plain.getOverrides().resolve(plain, stack, level, entity, seed);
                    return found == null || !UpfallTrim.trimmed(stack) ? found : made.computeIfAbsent(found, m -> new Trimmed(m, trim));
                }
            };
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }

    /** A model with the trim drawn over it. */
    private static final class Trimmed extends BakedModelWrapper<BakedModel> {
        private final BakedModel trim;

        Trimmed(BakedModel plain, BakedModel trim) {
            super(plain);
            this.trim = trim;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            BakedModel turned = originalModel.applyTransform(context, pose, leftHand);
            return turned == originalModel ? this : new Trimmed(turned, trim);
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            List<BakedModel> passes = new ArrayList<>(originalModel.getRenderPasses(stack, fabulous));
            passes.add(trim);
            return passes;
        }
    }

    /** The trim's own layer, free of the item's tint: dyed leather must not dye its trim. */
    private static final class Untinted extends BakedModelWrapper<BakedModel> {
        Untinted(BakedModel layer) {
            super(layer);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return originalModel.getQuads(state, side, random).stream()
                    .map(q -> new BakedQuad(q.getVertices(), -1, q.getDirection(), q.getSprite(), q.isShade(), q.hasAmbientOcclusion())).toList();
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return List.of(this);
        }
    }
}
