package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.effect.DazzledEffect;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModSling;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A Bottled Void Mote in flight: where the bottle breaks, the mote flares up ({@link DazzledEffect#flash}) and drifts free. */
public class ThrownMote extends ThrowableItemProjectile {
    public ThrownMote(EntityType<? extends ThrownMote> type, Level level) {
        super(type, level);
    }

    public ThrownMote(Level level, ItemStack one) {
        super(ModSling.THROWN_MOTE.get(), level);
        setItem(one);
    }

    @Override
    protected Item getDefaultItem() {
        return ModMotes.BOTTLED_VOID_MOTE.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Vec3 at = hit.getLocation().subtract(getDeltaMovement().normalize().scale(0.3));
        DazzledEffect.flash(level, at, getOwner());
        BottledVoidMoteItem.release(level, getOwner(), at);
        discard();
    }
}
