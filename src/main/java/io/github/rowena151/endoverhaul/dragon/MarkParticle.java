package io.github.rowena151.endoverhaul.dragon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import org.joml.Vector3f;

/**
 * A dragon's ground mark (polish, Dec 21): a dust mote in a palette colour that glows full-bright, so a telegraph reads
 * on dark ground and at fight distance (vanilla dust is lit by the block it is in, near-black in the End's dark).
 * Drawn on the client as dust ({@code client/EndOverhaulClient}).
 */
public record MarkParticle(Vector3f color, float scale) implements ParticleOptions {
    public static final MapCodec<MarkParticle> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.VECTOR3F.fieldOf("color").forGetter(MarkParticle::color),
            Codec.FLOAT.fieldOf("scale").forGetter(MarkParticle::scale)).apply(i, MarkParticle::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, MarkParticle> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F, MarkParticle::color, ByteBufCodecs.FLOAT, MarkParticle::scale, MarkParticle::new);

    /** The particle type: always shown, however many particles are set (a telegraph must never be dropped). */
    public static ParticleType<MarkParticle> type() {
        return new ParticleType<>(true) {
            @Override
            public MapCodec<MarkParticle> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, MarkParticle> streamCodec() {
                return STREAM_CODEC;
            }
        };
    }

    @Override
    public ParticleType<?> getType() {
        return ModWeather.MARK.get();
    }
}
