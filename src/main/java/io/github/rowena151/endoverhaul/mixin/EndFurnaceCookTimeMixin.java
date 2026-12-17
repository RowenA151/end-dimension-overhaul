package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.block.EndFurnaceBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The End Furnace cooks End foods and End stone faster: vanilla's private total cook time, shortened for it alone. */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class EndFurnaceCookTimeMixin {
    @Inject(method = "getTotalCookTime", at = @At("RETURN"), cancellable = true)
    private static void endoverhaul$endFurnaceFast(Level level, AbstractFurnaceBlockEntity furnace, CallbackInfoReturnable<Integer> cir) {
        if (furnace instanceof EndFurnaceBlockEntity) cir.setReturnValue(EndFurnaceBlockEntity.cookTime(furnace.getItem(0), cir.getReturnValue()));
    }
}
