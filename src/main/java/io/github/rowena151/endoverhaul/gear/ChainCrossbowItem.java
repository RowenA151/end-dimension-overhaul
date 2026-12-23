package io.github.rowena151.endoverhaul.gear;

import io.github.rowena151.endoverhaul.registry.ModGear;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A crossbow upgraded at a smithing table: all a crossbow does, and its arrow flies on a chain that reels in what it hits
 * ({@link GearChain}). Of a Multishot volley only the middle arrow is on the chain; a rocket flies free.
 */
public class ChainCrossbowItem extends CrossbowItem {
    public ChainCrossbowItem(Properties props) {
        super(props);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ChainCrossbowItem::struck);
    }

    /** The arrow drew blood: if its chain is still on it, the chain has hold of what it hit. */
    private static void struck(LivingDamageEvent.Post e) {
        if (e.getNewDamage() <= 0 || !(e.getSource().getDirectEntity() instanceof AbstractArrow arrow) || !(arrow.level() instanceof ServerLevel level)) return;
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon != null && weapon.is(ModGear.CHAIN_CROSSBOW.get())) GearChain.hook(level, arrow, e.getEntity());
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile shot, int index, float velocity, float inaccuracy, float angle, @Nullable LivingEntity target) {
        super.shootProjectile(shooter, shot, index, velocity, inaccuracy, angle, target);
        if (angle == 0 && shot instanceof AbstractArrow arrow && shooter.level() instanceof ServerLevel level) GearChain.shoot(level, shooter, arrow);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return with.is(Tags.Items.INGOTS_IRON) || super.isValidRepairItem(stack, with);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.chain_crossbow").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, ctx, lines, flag);
    }
}
