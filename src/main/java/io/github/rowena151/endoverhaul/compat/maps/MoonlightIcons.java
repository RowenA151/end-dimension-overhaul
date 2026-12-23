package io.github.rowena151.endoverhaul.compat.maps;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Optional;
import net.mehvahdjukaar.moonlight.api.map.MapDataRegistry;
import net.mehvahdjukaar.moonlight.api.map.client.MapDecorationClientManager;
import net.mehvahdjukaar.moonlight.api.map.client.MapDecorationRenderer;
import net.mehvahdjukaar.moonlight.api.map.decoration.MLMapDecoration;
import net.mehvahdjukaar.moonlight.api.map.decoration.MLMapDecorationType;
import net.mehvahdjukaar.moonlight.api.map.decoration.MLSpecialMapDecorationType;
import net.mehvahdjukaar.moonlight.api.map.decoration.SimpleMapMarker;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * The marker type behind our {@code moonlight/map_marker} files. Registered whenever Moonlight is loaded, Map Atlases or
 * not; the files load only if that worked ({@link PortalMarks.IconsReady}). A type of our own only so that names stay off the map
 * itself: a satellite's gates stand a few blocks apart, and their names would cover each other and the icons. The
 * atlas's list still shows them.
 */
final class MoonlightIcons {
    private MoonlightIcons() {}

    private static final ResourceLocation TYPE = EndOverhaul.id("portal");

    /** What a client is sent of an icon (Moonlight's own codec for this is not public). */
    private static final StreamCodec<RegistryFriendlyByteBuf, MLMapDecoration> SENT = StreamCodec.composite(
            MLMapDecorationType.STREAM_CODEC, MLMapDecoration::getType,
            ByteBufCodecs.BYTE, MLMapDecoration::getX,
            ByteBufCodecs.BYTE, MLMapDecoration::getY,
            ByteBufCodecs.BYTE, MLMapDecoration::getRot,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, d -> Optional.ofNullable(d.getDisplayName()),
            MLMapDecoration::new);

    static void register() {
        MapDataRegistry.registerSpecialMapDecorationTypeFactory(TYPE,
                () -> MLSpecialMapDecorationType.standaloneCustomMarker(SimpleMapMarker.DIRECT_CODEC, SENT));
    }

    /** Client only: kept in a class of its own so a server never loads the renderer. */
    static final class Client {
        private Client() {}

        static void register() {
            MapDecorationClientManager.registerCustomRenderer(TYPE, Icon::new);
        }

        private static final class Icon extends MapDecorationRenderer<MLMapDecoration> {
            Icon(ResourceLocation texture) {
                super(texture);
            }

            @Override
            public boolean render(MLMapDecoration icon, PoseStack pose, VertexConsumer vertices, MultiBufferSource buffer, MapItemSavedData map,
                    boolean isOnFrame, int light, int index, boolean rendersText) {
                return super.render(icon, pose, vertices, buffer, map, isOnFrame, light, index, false);
            }
        }
    }
}
