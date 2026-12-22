package io.github.rowena151.endoverhaul.registry;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GrowthConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The growing biomes' own particles (2026-12-22), both coloured by whoever makes them: a blossom petal and a mote of living light. */
public final class ModGrowth {
    private ModGrowth() {}

    /** The colours in use: abyss cyan (a light tint, so a speck of it reads on the cyan air), the Duskcaps' lilac, the Driftberries' pale blue. */
    public static final int CYAN = 0x7FF5E6, LILAC = 0xD9C2FF, PALE_BLUE = 0xB9C8FF;

    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, EndOverhaul.MODID);
    /** A petal turning as it falls; it lies a moment where it lands. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> PETAL = PARTICLES.register("petal", ModGrowth::coloured);
    /** A mote of light that wanders and fades; the speed it is given sets its drift. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> DRIFT_MOTE = PARTICLES.register("drift_mote", ModGrowth::coloured);

    private static ParticleType<ColorParticleOption> coloured() {
        return new ParticleType<>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        };
    }

    public static ParticleOptions petal(int rgb) {
        return ColorParticleOption.create(PETAL.get(), 0xFF000000 | rgb);
    }

    public static ParticleOptions mote(int rgb) {
        return ColorParticleOption.create(DRIFT_MOTE.get(), 0xFF000000 | rgb);
    }

    /** When each creature last stirred a plant (game time). Server thread only. */
    private static final java.util.Map<Entity, Long> STIRRED = new java.util.WeakHashMap<>();

    /** Something is in the plant at {@code pos}: if it is moving, now and then the plant stirs, shaking light loose with a rustle. */
    public static void stir(Level level, BlockPos pos, Entity by, int rgb) {
        if (!(level instanceof ServerLevel sl) || by.isSpectator() || sl.random.nextDouble() >= GrowthConfig.stirChance()) return;
        double least = GrowthConfig.stirSpeed();
        if (by.getKnownMovement().lengthSqr() < least * least) return;
        Long last = STIRRED.get(by);
        if (last != null && sl.getGameTime() - last < GrowthConfig.stirCooldown()) return;
        STIRRED.put(by, sl.getGameTime());
        if (GrowthConfig.stirMotes() > 0)
            sl.sendParticles(mote(rgb), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, GrowthConfig.stirMotes(), 0.3, 0.3, 0.3, 0.02);
        if (sl.random.nextDouble() < GrowthConfig.stirSound())
            sl.playSound(null, pos, SoundEvents.CAVE_VINES_STEP, SoundSource.BLOCKS, 0.35F, 0.6F + sl.random.nextFloat() * 0.3F);
    }

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
