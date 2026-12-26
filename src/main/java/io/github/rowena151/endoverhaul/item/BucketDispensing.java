package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** Our full buckets are poured out by a dispenser, creature and all, as vanilla's are (the game only does this for its own). */
public final class BucketDispensing extends DefaultDispenseItemBehavior {
    private final DefaultDispenseItemBehavior drop = new DefaultDispenseItemBehavior();

    private BucketDispensing() {}

    public static void register() {
        BucketDispensing pour = new BucketDispensing();
        DispenserBlock.registerBehavior(ModDrifters.VOID_TEARS_BUCKET.get(), pour);
        DispenserBlock.registerBehavior(ModDrifters.VOID_DRIFTER_BUCKET.get(), pour);
        for (DeferredItem<?> b : ModWaterKin.BUCKETS) DispenserBlock.registerBehavior(b.get(), pour);
    }

    @Override
    protected ItemStack execute(BlockSource source, ItemStack stack) {
        BucketItem bucket = (BucketItem) stack.getItem();
        BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        if (!bucket.emptyContents(null, source.level(), front, null, stack)) return drop.dispense(source, stack);
        bucket.checkExtraContent(null, source.level(), stack, front);
        return consumeWithRemainder(source, stack, new ItemStack(Items.BUCKET));
    }
}
