package io.github.rowena151.endoverhaul.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For {@code client/BulkVertices}, which writes many corners at once. */
@Mixin(BufferBuilder.class)
public interface BufferBuilderAccessor {
    @Accessor("buffer")
    ByteBufferBuilder endoverhaul$buffer();

    @Accessor("format")
    VertexFormat endoverhaul$format();

    @Accessor("mode")
    VertexFormat.Mode endoverhaul$mode();

    @Accessor("vertexSize")
    int endoverhaul$vertexSize();

    @Accessor("vertices")
    int endoverhaul$vertices();

    @Accessor("vertices")
    void endoverhaul$vertices(int vertices);

    @Accessor("vertexPointer")
    void endoverhaul$vertexPointer(long at);

    @Invoker("beginVertex")
    long endoverhaul$beginVertex();
}
