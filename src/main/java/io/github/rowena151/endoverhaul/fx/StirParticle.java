package io.github.rowena151.endoverhaul.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * One burst of something a creature does to the ground or the air round it. The client ({@code client/StirFx}) breaks it
 * into bits of whatever ground is really there, so one message covers a whole patch. Send them with {@link Stir}, again
 * every tick or two while the cause lasts: when it stops, so do they. What {@code inner}, {@code radius} and
 * {@code dx dy dz} mean is said at each {@link Kind}; {@code power} is how hard, 0 to 1 and a little past it for a blow.
 */
public record StirParticle(Kind kind, float inner, float radius, float power, float dx, float dy, float dz) implements ParticleOptions {
    public enum Kind {
        /** Ground between {@code inner} and {@code radius} out shivers: bits hop and drop back. */
        SHAKE,
        /** The same ground's bits lift off and fly toward {@code d}. */
        PULL,
        /** The same ground's bits are blown outward, low. */
        BLOW,
        /** The same ground breaks: big bits are thrown up and lie a moment. */
        BURST,
        /** Wind along {@code d}: two strips {@code radius} wide, {@code inner} apart, their bits driven along it. */
        GUST,
        /** The same strips torn open. */
        TEAR,
        /** Bits torn off whatever stands within {@code radius}, in a band {@code inner} high. */
        SCOUR,
        /** Motes of breath within {@code radius} fly to {@code d}. */
        INHALE
    }

    private static final Codec<Kind> KIND = Codec.STRING.xmap(s -> Kind.valueOf(s.toUpperCase(Locale.ROOT)), k -> k.name().toLowerCase(Locale.ROOT));

    public static final MapCodec<StirParticle> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            KIND.fieldOf("kind").forGetter(StirParticle::kind),
            Codec.FLOAT.optionalFieldOf("inner", 0F).forGetter(StirParticle::inner),
            Codec.floatRange(0, 64).fieldOf("radius").forGetter(StirParticle::radius),
            Codec.floatRange(0, 4).optionalFieldOf("power", 1F).forGetter(StirParticle::power),
            Codec.FLOAT.optionalFieldOf("dx", 0F).forGetter(StirParticle::dx),
            Codec.FLOAT.optionalFieldOf("dy", 0F).forGetter(StirParticle::dy),
            Codec.FLOAT.optionalFieldOf("dz", 0F).forGetter(StirParticle::dz)).apply(i, StirParticle::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StirParticle> STREAM_CODEC = StreamCodec.of((b, p) -> {
        b.writeEnum(p.kind);
        b.writeFloat(p.inner);
        b.writeFloat(p.radius);
        b.writeFloat(p.power);
        b.writeFloat(p.dx);
        b.writeFloat(p.dy);
        b.writeFloat(p.dz);
    }, b -> new StirParticle(b.readEnum(Kind.class), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()));

    /** The particle type: always shown, however few particles are set, because it is how an attack is read. */
    public static ParticleType<StirParticle> type() {
        return new ParticleType<>(true) {
            @Override
            public MapCodec<StirParticle> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, StirParticle> streamCodec() {
                return STREAM_CODEC;
            }
        };
    }

    @Override
    public ParticleType<?> getType() {
        return ModWeather.STIR.get();
    }
}
