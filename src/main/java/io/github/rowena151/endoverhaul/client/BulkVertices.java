package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.mixin.BufferBuilderAccessor;
import java.nio.ByteOrder;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryUtil;

/**
 * Many corners of a creature at once, straight into the game's vertex buffer: the same bytes as {@link BufferBuilder#addVertex}
 * with everything given, without asking for room and packing the colour, light and normal again for every one.
 */
final class BulkVertices {
    /** Bytes a corner takes in {@link DefaultVertexFormat#NEW_ENTITY}. */
    static final int SIZE = 36;
    private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

    private BulkVertices() {}

    /**
     * Where to {@link #put} the next {@code corners} (all of them, at least one), counted as added; 0 if this buffer must be given
     * them one by one: another mod's own, an outline's, or one that Iris has given a longer format for its shaders.
     */
    static long room(VertexConsumer buffer, int corners) {
        if (!LITTLE_ENDIAN || buffer.getClass() != BufferBuilder.class) return 0;
        BufferBuilderAccessor to = (BufferBuilderAccessor) buffer;
        if (to.endoverhaul$format() != DefaultVertexFormat.NEW_ENTITY || to.endoverhaul$vertexSize() != SIZE || to.endoverhaul$mode() != VertexFormat.Mode.QUADS) return 0;
        long first = to.endoverhaul$beginVertex(); // checks that the one before is whole
        if (corners > 1) {
            first = to.endoverhaul$buffer().reserve((corners - 1) * SIZE) - SIZE; // making room may move what is there
            to.endoverhaul$vertices(to.endoverhaul$vertices() + corners - 1);
            to.endoverhaul$vertexPointer(first + (corners - 1L) * SIZE);
        }
        return first;
    }

    static void put(long to, float x, float y, float z, int abgr, float u, float v, int overlay, int light, int normal) {
        MemoryUtil.memPutFloat(to, x);
        MemoryUtil.memPutFloat(to + 4, y);
        MemoryUtil.memPutFloat(to + 8, z);
        MemoryUtil.memPutInt(to + 12, abgr);
        MemoryUtil.memPutFloat(to + 16, u);
        MemoryUtil.memPutFloat(to + 20, v);
        MemoryUtil.memPutInt(to + 24, overlay);
        MemoryUtil.memPutInt(to + 28, light);
        MemoryUtil.memPutInt(to + 32, normal);
    }

    /** A normal as the game packs it: a signed byte each, the fourth left empty. */
    static int normal(float x, float y, float z) {
        return packed(x) | packed(y) << 8 | packed(z) << 16;
    }

    private static int packed(float part) {
        return (int) (Mth.clamp(part, -1.0F, 1.0F) * 127.0F) & 0xFF;
    }
}
