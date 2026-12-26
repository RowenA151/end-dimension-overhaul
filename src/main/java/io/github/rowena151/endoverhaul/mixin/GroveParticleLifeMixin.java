package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.fx.Motes;
import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Chorus Grove's drifting dragon's breath follows the life value (V1-D), not the biome: thick where the dragon
 * lives, thinning as its life fades after a kill, none in a quiet Grove. The biome stays as world gen made it.
 * And the glowing motes of the crystal biomes and the Heart Hollow don't begin right before your eyes ({@link Motes}).
 */
@Mixin(ClientLevel.class)
public abstract class GroveParticleLifeMixin {
    @WrapOperation(method = "doAnimateTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getAmbientParticle()Ljava/util/Optional;"))
    private Optional<AmbientParticleSettings> endoverhaul$breathByLife(Biome biome, Operation<Optional<AmbientParticleSettings>> op,
            @Local(argsOnly = true) BlockPos.MutableBlockPos pos) {
        Optional<AmbientParticleSettings> settings = op.call(biome);
        if (settings.isEmpty()) return settings;
        ClientLevel self = (ClientLevel) (Object) this;
        var type = settings.get().getOptions().getType();
        if (type == ParticleTypes.END_ROD && self.dimension() == Level.END && !Motes.clear(self, pos)) return Optional.empty();
        if (type != ParticleTypes.DRAGON_BREATH) return settings;
        double life = io.github.rowena151.endoverhaul.domain.DomainSync.clientLife(self.dimension(), pos.getX() + 0.5, pos.getZ() + 0.5);
        return self.random.nextDouble() < life ? settings : Optional.empty();
    }
}
