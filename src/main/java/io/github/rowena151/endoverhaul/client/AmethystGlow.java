package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * In the End, amethyst glows softly from within (Rowen 2026-12-22): vanilla's Amethyst Block, buds and cluster get a second,
 * full-bright layer of lilac facets that slowly breathes ({@code textures/block/amethyst_*_glow.png}, made by
 * {@code scripts/amethyst-glow-textures.py}). The layer copies the block's own quads, so it fits every facing and any
 * resource pack's model. Looks only: it gives no light, and amethyst elsewhere is as vanilla has it.
 */
final class AmethystGlow {
    private AmethystGlow() {}

    private static final Map<Block, String> GLOWS = Map.of(Blocks.AMETHYST_BLOCK, "amethyst_block_glow", Blocks.BUDDING_AMETHYST, "amethyst_block_glow",
            Blocks.AMETHYST_CLUSTER, "amethyst_cluster_glow", Blocks.LARGE_AMETHYST_BUD, "large_amethyst_bud_glow",
            Blocks.MEDIUM_AMETHYST_BUD, "medium_amethyst_bud_glow", Blocks.SMALL_AMETHYST_BUD, "small_amethyst_bud_glow");

    static void onModifyBaking(ModelEvent.ModifyBakingResult e) {
        GLOWS.forEach((block, texture) -> {
            TextureAtlasSprite glow = e.getTextureGetter().apply(new Material(TextureAtlas.LOCATION_BLOCKS, EndOverhaul.id("block/" + texture)));
            for (BlockState s : block.getStateDefinition().getPossibleStates())
                e.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(s), (k, m) -> new Glowing(m, glow));
        });
    }

    private static boolean inEnd() {
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.END;
    }

    private static final class Glowing extends BakedModelWrapper<BakedModel> {
        private final TextureAtlasSprite glow;
        /** Far more quads than a block model has: a model that builds new ones on every call must not fill the cache. */
        private static final int MAX_MADE = 256;
        private final Map<BakedQuad, BakedQuad> made = new ConcurrentHashMap<>();

        Glowing(BakedModel base, TextureAtlasSprite glow) {
            super(base);
            this.glow = glow;
        }

        /** Both layers in one see-through render type, so the glow is always drawn over the block it lies on. */
        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
            ChunkRenderTypeSet own = super.getRenderTypes(state, rand, data);
            return inEnd() && own.contains(RenderType.solid()) ? ChunkRenderTypeSet.of(RenderType.cutoutMipped()) : own;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType type) {
            List<BakedQuad> own = super.getQuads(state, side, rand, data, type);
            // no render type: a break overlay or an item, which wants the plain block
            if (type == null || own.isEmpty() || !inEnd()) return own;
            List<BakedQuad> out = new ArrayList<>(own.size() * 2);
            out.addAll(own);
            for (BakedQuad q : own) out.add(made.size() < MAX_MADE ? made.computeIfAbsent(q, this::lit) : lit(q));
            return out;
        }

        /** The same quad with the glow texture, full-bright and unshaded. */
        private BakedQuad lit(BakedQuad q) {
            int[] v = q.getVertices().clone();
            TextureAtlasSprite from = q.getSprite();
            int stride = v.length / 4;
            for (int i = 0; i < 4; i++) {
                int at = i * stride + 4; // position 3, colour 1, then the texture's u and v
                v[at] = Float.floatToRawIntBits(glow.getU(from.getUOffset(Float.intBitsToFloat(v[at]))));
                v[at + 1] = Float.floatToRawIntBits(glow.getV(from.getVOffset(Float.intBitsToFloat(v[at + 1]))));
            }
            return QuadTransformers.settingMaxEmissivity().process(new BakedQuad(v, -1, q.getDirection(), glow, false, false));
        }
    }
}
