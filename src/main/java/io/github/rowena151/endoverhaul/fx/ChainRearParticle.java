package io.github.rowena151.endoverhaul.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A tower crystal's chain uncoiling before it is thrown ({@code client/ChainRear}): its links wind round the crystal
 * {@code owner} and the loose end rears at {@code target} like a snake, {@code share} of the way to striking. Sent every
 * tick of the wind-up; once it stops coming, the chain falls slack and is gone.
 */
public record ChainRearParticle(int owner, int target, float share) implements ParticleOptions {
    public static final MapCodec<ChainRearParticle> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("owner").forGetter(ChainRearParticle::owner),
            Codec.INT.fieldOf("target").forGetter(ChainRearParticle::target),
            Codec.floatRange(0, 1).fieldOf("share").forGetter(ChainRearParticle::share)).apply(i, ChainRearParticle::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChainRearParticle> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChainRearParticle::owner, ByteBufCodecs.VAR_INT, ChainRearParticle::target, ByteBufCodecs.FLOAT, ChainRearParticle::share,
            ChainRearParticle::new);

    /** Always shown, however few particles are set: it is the crystal's only warning. */
    public static ParticleType<ChainRearParticle> type() {
        return new ParticleType<>(true) {
            @Override
            public MapCodec<ChainRearParticle> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ChainRearParticle> streamCodec() {
                return STREAM_CODEC;
            }
        };
    }

    @Override
    public ParticleType<?> getType() {
        return ModWeather.CHAIN_REAR.get();
    }
}
