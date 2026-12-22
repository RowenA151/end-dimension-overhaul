package io.github.rowena151.endoverhaul.gear;

import io.github.rowena151.endoverhaul.config.GearConfig;
import io.github.rowena151.endoverhaul.registry.ModGear;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** An arrow with a length of chain on it: heavy, so it drops sooner, and it stakes what it hits ({@link GearChain}). */
public class ChainedArrow extends AbstractArrow {
    public ChainedArrow(EntityType<? extends ChainedArrow> type, Level level) {
        super(type, level);
    }

    public ChainedArrow(Level level, LivingEntity owner, ItemStack pickup, @Nullable ItemStack weapon) {
        super(ModGear.CHAINED_ARROW_ENTITY.get(), owner, level, pickup, weapon);
    }

    public ChainedArrow(Level level, double x, double y, double z, ItemStack pickup, @Nullable ItemStack weapon) {
        super(ModGear.CHAINED_ARROW_ENTITY.get(), x, y, z, level, pickup, weapon);
    }

    @Override
    protected double getDefaultGravity() {
        return GearConfig.gravity();
    }

    @Override
    protected void doPostHurtEffects(LivingEntity hit) {
        super.doPostHurtEffects(hit);
        if (level() instanceof ServerLevel level) GearChain.stake(level, hit);
    }

    public boolean landed() {
        return inGround;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModGear.CHAINED_ARROW.get());
    }
}
