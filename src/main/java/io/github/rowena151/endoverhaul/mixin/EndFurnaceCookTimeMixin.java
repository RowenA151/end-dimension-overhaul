package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.rowena151.endoverhaul.block.EndFurnaceBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The End Furnace cooks End foods and End stone faster: vanilla's private total cook time, shortened for it alone. The
 * whole method is wrapped because FastFurnace answers at its start, which a plain inject at its end never sees.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class EndFurnaceCookTimeMixin {
    @WrapMethod(method = "getTotalCookTime")
    private static int endoverhaul$endFurnaceFast(Level level, AbstractFurnaceBlockEntity furnace, Operation<Integer> vanilla) {
        int time = vanilla.call(level, furnace);
        return furnace instanceof EndFurnaceBlockEntity ? EndFurnaceBlockEntity.cookTime(furnace.getItem(0), time) : time;
    }
}
