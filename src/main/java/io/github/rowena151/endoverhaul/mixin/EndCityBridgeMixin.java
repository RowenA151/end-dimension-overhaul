package io.github.rowena151.endoverhaul.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Whether the city being laid out has its End Ship yet is one field that every city in the game shares. World gen lays
 * cities out on several threads at once, so one city's ship could keep another from getting its own, or give it a second:
 * here each thread keeps its own answer. The target is the bridge generator, which has no name of its own.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.EndCityPieces$3")
public abstract class EndCityBridgeMixin {
    @Unique
    private final ThreadLocal<Boolean> endoverhaul$shipCreated = ThreadLocal.withInitial(() -> false);

    @Redirect(method = {"init", "generate"}, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/level/levelgen/structure/structures/EndCityPieces$3;shipCreated:Z"))
    private void endoverhaul$setShip(@Coerce Object self, boolean created) {
        endoverhaul$shipCreated.set(created);
    }

    @Redirect(method = "generate", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/level/levelgen/structure/structures/EndCityPieces$3;shipCreated:Z"))
    private boolean endoverhaul$hasShip(@Coerce Object self) {
        return endoverhaul$shipCreated.get();
    }
}
