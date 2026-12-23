package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.entity.PartBoxes;
import java.util.Collection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A search for entities in a box looks only at the body parts that touch it ({@link PartBoxes}), not at every one in the level. */
@Mixin(Level.class)
public abstract class LevelNearPartsMixin {
    @WrapOperation(method = {
            "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
            "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;"), require = 0)
    private Collection<PartEntity<?>> endoverhaul$near(Level level, Operation<Collection<PartEntity<?>>> all, @Local(argsOnly = true) AABB box) {
        return PartBoxes.near(all.call(level), box);
    }
}
