package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Armor trimmed with Upfall Shards (Rowen's pick, 2026-12-22; the mod's only trim material): each piece adds safe fall, and
 * four worn together halve the fall damage left. It never changes gravity, jumps or flight. Its looks: {@code client/UpfallTrimLook}.
 */
public final class UpfallTrim {
    private UpfallTrim() {}

    /** The material itself is data: {@code data/endoverhaul/trim_material/upfall.json}. */
    public static final ResourceKey<TrimMaterial> MATERIAL = ResourceKey.create(Registries.TRIM_MATERIAL, EndOverhaul.id("upfall"));
    private static final List<EquipmentSlot> SET = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    public static void register() {
        NeoForge.EVENT_BUS.addListener(UpfallTrim::onModifiers);
        NeoForge.EVENT_BUS.addListener(UpfallTrim::onFall);
        NeoForge.EVENT_BUS.addListener(UpfallTrim::onTooltip);
    }

    public static boolean trimmed(ItemStack stack) {
        ArmorTrim trim = stack.get(DataComponents.TRIM);
        return trim != null && trim.material().is(MATERIAL);
    }

    public static boolean wearsSet(LivingEntity e) {
        for (EquipmentSlot slot : SET) if (!trimmed(e.getItemBySlot(slot))) return false;
        return true;
    }

    private static void onModifiers(ItemAttributeModifierEvent e) {
        double blocks = GravityConfig.trimSafeFall();
        if (blocks <= 0 || !trimmed(e.getItemStack())) return;
        Equipable worn = Equipable.get(e.getItemStack());
        if (worn == null || !SET.contains(worn.getEquipmentSlot())) return;
        EquipmentSlot slot = worn.getEquipmentSlot();
        // An id for each slot, or the four pieces would replace each other instead of adding up.
        e.addModifier(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(EndOverhaul.id("upfall_trim." + slot.getName()), blocks, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.bySlot(slot));
    }

    private static void onFall(LivingFallEvent e) {
        if (wearsSet(e.getEntity())) e.setDamageMultiplier((float) (e.getDamageMultiplier() * GravityConfig.trimSetFallDamage()));
    }

    /** Under the trim's own lines, since a piece alone can't show what four do together. */
    private static void onTooltip(ItemTooltipEvent e) {
        if (GravityConfig.trimSetFallDamage() >= 1 || !trimmed(e.getItemStack())) return;
        List<Component> lines = e.getToolTip();
        int at = lines.indexOf(CommonComponents.space().append(e.getItemStack().get(DataComponents.TRIM).material().value().description()));
        if (at < 0) return; // the trim is hidden from the tooltip
        lines.add(at + 1, CommonComponents.space().append(Component.translatable("tooltip.endoverhaul.upfall_trim").withStyle(ChatFormatting.GRAY)));
    }
}
