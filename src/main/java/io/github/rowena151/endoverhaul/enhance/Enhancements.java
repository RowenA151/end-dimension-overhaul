package io.github.rowena151.endoverhaul.enhance;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What is on a piece of gear, oldest first: the same one twice is that one at level II. Only this is kept on the item,
 * never an attribute: other mods (BetterTrims) rebuild an item's attributes from its defaults.
 */
public record Enhancements(List<Enhancement> all) {
    public static final Enhancements NONE = new Enhancements(List.of());
    public static final Codec<Enhancements> CODEC = Enhancement.CODEC.listOf().xmap(Enhancements::new, Enhancements::all);
    public static final StreamCodec<ByteBuf, Enhancements> STREAM_CODEC = Enhancement.STREAM_CODEC.apply(ByteBufCodecs.list(64)).map(Enhancements::new, Enhancements::all);

    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public Enhancements {
        all = List.copyOf(all);
    }

    public static Enhancements on(ItemStack stack) {
        return stack.getOrDefault(ModEnhance.ENHANCEMENTS.get(), NONE);
    }

    /** How often {@code e} is on it, at most {@link Enhancement#MOST}. */
    public int level(Enhancement e) {
        int n = 0;
        for (Enhancement on : all) if (on == e) n++;
        return Math.min(n, Enhancement.MOST);
    }

    /** With {@code e} on it too; a full one loses its oldest. */
    public Enhancements with(Enhancement e, int slots) {
        List<Enhancement> next = new ArrayList<>(all);
        next.add(e);
        while (next.size() > slots) next.removeFirst();
        return new Enhancements(next);
    }

    /** Each once, with its level, in the order they came. */
    public Map<Enhancement, Integer> levels() {
        Map<Enhancement, Integer> out = new LinkedHashMap<>();
        for (Enhancement e : all) out.put(e, level(e));
        return out;
    }

    public static int slots(GearKind kind) {
        return (kind == GearKind.ARMOR ? EnhanceConfig.WORN_SLOTS : EnhanceConfig.HELD_SLOTS).i();
    }

    /** {@code e}'s level on {@code stack}, if it is gear of {@code kind}; 0 otherwise. */
    public static int level(ItemStack stack, Enhancement e, GearKind kind) {
        Enhancements on = stack.get(ModEnhance.ENHANCEMENTS.get());
        return on == null || GearKind.of(stack) != kind ? 0 : on.level(e);
    }

    /** {@code e}'s level over everything {@code who} wears: the pieces add up. */
    public static int worn(LivingEntity who, Enhancement e) {
        int n = 0;
        for (EquipmentSlot slot : WORN) n += level(who.getItemBySlot(slot), e, GearKind.ARMOR);
        return Math.min(n, Enhancement.MOST);
    }

    /** The first worn piece with {@code e} on it, or null. */
    @javax.annotation.Nullable
    public static EquipmentSlot wornOn(LivingEntity who, Enhancement e) {
        for (EquipmentSlot slot : WORN) if (level(who.getItemBySlot(slot), e, GearKind.ARMOR) > 0) return slot;
        return null;
    }
}
