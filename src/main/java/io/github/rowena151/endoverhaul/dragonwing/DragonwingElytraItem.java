package io.github.rowena151.endoverhaul.dragonwing;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * The Dragonwing Elytra (docs/05, dragon kill rewards): an elytra lined with two of the dragon's wing membranes. Chain
 * Posts don't hold it (see Grounding), nor does the sky chain (see SkyRuntime), it lasts twice as long, but inside a living domain the air it was taken from
 * burns it {@code dragonwing.domainBurn} times as fast. Mended only with Wing Membrane or Dragon Scales.
 */
public class DragonwingElytraItem extends ElytraItem {
    public DragonwingElytraItem(Properties props) {
        super(props);
    }

    /** Whether {@code e} is gliding on a working Dragonwing Elytra, worn on the chest or in Elytra Slot's back slot. */
    public static boolean glidingOn(LivingEntity e) {
        return e.isFallFlying() && wornBy(e);
    }

    /** Whether the wings {@code e} would glide on are a working Dragonwing Elytra, on the chest or in Elytra Slot's back slot. */
    public static boolean wornBy(LivingEntity e) {
        ItemStack chest = e.getItemBySlot(EquipmentSlot.CHEST);
        // A working elytra on the chest is the one flying; otherwise an Elytra Slot back slot may be.
        ItemStack wings = chest.canElytraFly(e) ? chest : io.github.rowena151.endoverhaul.compat.Trinkets.backDragonwing(e);
        return wings.getItem() instanceof DragonwingElytraItem && ElytraItem.isFlyEnabled(wings);
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        // Worn out: it carries no one (phantom wings may still hold them up) and wears no further.
        if (!ElytraItem.isFlyEnabled(stack)) return false;
        if (entity.level() instanceof ServerLevel sl) {
            int next = flightTicks + 1;
            // An elytra wears a point every 20 ticks; this one domainBurn points per 20 ticks inside a living domain.
            int burn = Domains.isActive(sl, entity.getX(), entity.getZ()) ? EndOverhaulConfig.dragonwingDomainBurn() : 1;
            int wear = Math.floorDiv(next * burn, 20) - Math.floorDiv(flightTicks * burn, 20);
            if (wear > 0) stack.hurtAndBreak(wear, entity, EquipmentSlot.CHEST);
            if (next % 10 == 0) entity.gameEvent(GameEvent.ELYTRA_GLIDE);
        }
        return true;
    }

    /**
     * Aileron (optional): its Cloudskipper and Smokestack name only vanilla's elytra as supported and primary items, so
     * they are allowed here by id. Without Aileron no enchantment has these ids and nothing changes.
     */
    public static boolean isAileronElytraEnchantment(Holder<Enchantment> ench) {
        return ench.unwrapKey().map(k -> AILERON_ENCHANTS.contains(k.location())).orElse(false);
    }

    private static final List<ResourceLocation> AILERON_ENCHANTS = List.of(
            ResourceLocation.fromNamespaceAndPath("aileron", "cloudskipper"), ResourceLocation.fromNamespaceAndPath("aileron", "smokestack"));

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> ench) {
        return isAileronElytraEnchantment(ench) || super.supportsEnchantment(stack, ench);
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> ench) {
        return isAileronElytraEnchantment(ench) || super.isPrimaryItemFor(stack, ench);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(ModItems.WING_MEMBRANE.get()) || repair.is(ModItems.DRAGON_SCALE.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.dragonwing_elytra").withStyle(ChatFormatting.GRAY));
    }
}
