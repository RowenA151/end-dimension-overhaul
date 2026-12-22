package io.github.rowena151.endoverhaul.dragon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Spiral Breath's lanes, drawn whole on the client ({@code client/BreathBand}) from one particle at the spiral's centre:
 * {@code arms} solid bands on the ground from {@code clear} to {@code reach} out, the first at yaw {@code angle}. They lie
 * still for {@code warn} ticks with arrows showing the turn, then burn for {@code burn} ticks, turning {@code turn}
 * degrees a tick, the same maths as the server's hits ({@link DragonFightPlan#onArm}). {@code dragon} is the entity id:
 * the bands go when its attack ends early.
 */
public record BreathBandParticle(int dragon, int arms, float angle, float turn, float clear, float reach, float width, int warn, int burn)
        implements ParticleOptions {
    public static final MapCodec<BreathBandParticle> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("dragon").forGetter(BreathBandParticle::dragon),
            Codec.intRange(1, 16).fieldOf("arms").forGetter(BreathBandParticle::arms),
            Codec.FLOAT.fieldOf("angle").forGetter(BreathBandParticle::angle),
            Codec.FLOAT.fieldOf("turn").forGetter(BreathBandParticle::turn),
            Codec.FLOAT.fieldOf("clear").forGetter(BreathBandParticle::clear),
            Codec.FLOAT.fieldOf("reach").forGetter(BreathBandParticle::reach),
            Codec.FLOAT.fieldOf("width").forGetter(BreathBandParticle::width),
            Codec.INT.fieldOf("warn").forGetter(BreathBandParticle::warn),
            Codec.INT.fieldOf("burn").forGetter(BreathBandParticle::burn)).apply(i, BreathBandParticle::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BreathBandParticle> STREAM_CODEC = StreamCodec.of((b, p) -> {
        b.writeVarInt(p.dragon);
        b.writeVarInt(p.arms);
        b.writeFloat(p.angle);
        b.writeFloat(p.turn);
        b.writeFloat(p.clear);
        b.writeFloat(p.reach);
        b.writeFloat(p.width);
        b.writeVarInt(p.warn);
        b.writeVarInt(p.burn);
    }, b -> new BreathBandParticle(b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(),
            b.readVarInt(), b.readVarInt()));

    /** The particle type: always shown, however many particles are set (a telegraph must never be dropped). */
    public static ParticleType<BreathBandParticle> type() {
        return new ParticleType<>(true) {
            @Override
            public MapCodec<BreathBandParticle> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, BreathBandParticle> streamCodec() {
                return STREAM_CODEC;
            }
        };
    }

    @Override
    public ParticleType<?> getType() {
        return ModWeather.BREATH_BAND.get();
    }
}
