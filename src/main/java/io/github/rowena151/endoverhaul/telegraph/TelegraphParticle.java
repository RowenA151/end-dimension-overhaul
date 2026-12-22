package io.github.rowena151.endoverhaul.telegraph;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * One whole attack warning, drawn on the client ({@code client/TelegraphMark}) from a single particle at its centre or
 * start. Make them with {@link Telegraph}. {@code owner} is the attacker's entity id (-1: none): its warnings go when a
 * client sees it die, or on {@link Telegraph#cancel}. {@code dx dy dz} runs from the start to the far end of a strip; for a beam it is
 * where on its owner the beam starts, the owner facing south; for a swing, dx is its length; for a wave, the radius it starts at; dy is a band's height;
 * {@code size} is a disc's or ring's radius, a strip's, swing's or beam's width; {@code target} is the entity a beam follows (-1:
 * none). It fills over {@code warn} ticks, then flashes for {@code flash} (0: it just fades).
 */
public record TelegraphParticle(Shape shape, int owner, int target, float dx, float dy, float dz, float size, int color, int warn, int flash)
        implements ParticleOptions {
    /** SWING is a strip that turns and walks with its owner. CANCEL draws nothing: it takes down every warning of its owner. */
    public enum Shape { DISC, RING, BAND, WAVE, STRIP, SWING, BEAM, CANCEL }

    private static final Codec<Shape> SHAPE = Codec.STRING.xmap(s -> Shape.valueOf(s.toUpperCase(java.util.Locale.ROOT)), s -> s.name().toLowerCase(java.util.Locale.ROOT));

    public static final MapCodec<TelegraphParticle> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SHAPE.fieldOf("shape").forGetter(TelegraphParticle::shape),
            Codec.INT.optionalFieldOf("owner", -1).forGetter(TelegraphParticle::owner),
            Codec.INT.optionalFieldOf("target", -1).forGetter(TelegraphParticle::target),
            Codec.FLOAT.optionalFieldOf("dx", 0F).forGetter(TelegraphParticle::dx),
            Codec.FLOAT.optionalFieldOf("dy", 0F).forGetter(TelegraphParticle::dy),
            Codec.FLOAT.optionalFieldOf("dz", 0F).forGetter(TelegraphParticle::dz),
            Codec.floatRange(0, 128).fieldOf("size").forGetter(TelegraphParticle::size),
            Codec.INT.fieldOf("color").forGetter(TelegraphParticle::color),
            Codec.INT.fieldOf("warn").forGetter(TelegraphParticle::warn),
            Codec.INT.optionalFieldOf("flash", 0).forGetter(TelegraphParticle::flash)).apply(i, TelegraphParticle::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TelegraphParticle> STREAM_CODEC = StreamCodec.of((b, p) -> {
        b.writeEnum(p.shape);
        b.writeVarInt(p.owner);
        b.writeVarInt(p.target);
        b.writeFloat(p.dx);
        b.writeFloat(p.dy);
        b.writeFloat(p.dz);
        b.writeFloat(p.size);
        b.writeInt(p.color);
        b.writeVarInt(p.warn);
        b.writeVarInt(p.flash);
    }, b -> new TelegraphParticle(b.readEnum(Shape.class), b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(),
            b.readInt(), b.readVarInt(), b.readVarInt()));

    /** The particle type: always shown, however many particles are set (a telegraph must never be dropped). */
    public static ParticleType<TelegraphParticle> type() {
        return new ParticleType<>(true) {
            @Override
            public MapCodec<TelegraphParticle> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, TelegraphParticle> streamCodec() {
                return STREAM_CODEC;
            }
        };
    }

    @Override
    public ParticleType<?> getType() {
        return ModWeather.TELEGRAPH.get();
    }
}
