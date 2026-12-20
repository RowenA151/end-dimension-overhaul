package io.github.rowena151.endoverhaul.enchant;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.BlockPos;

/**
 * Void enchantments (T18; Rowen: "a special, rare type of Void enchantment. It drops as loot, and can be applied to a
 * book, or any Void enchantment can be applied at an altar"). The End-only enchantments in {@code #endoverhaul:void}
 * (the rare three in {@code #endoverhaul:void_rare}: Voidstep, First-sight, Voidbane; and Homing and Pinning) come only
 * from End vault loot, as enchanted books, never from the table or a villager. Any Void Altar, spent or not, binds
 * such a book onto the item held in the other hand for a flat {@code voidEnchantments.bindLevels}, with none of the
 * anvil's growing penalty, and leaves the altar as it was. A Void Enchantment item used on an altar works as it does in
 * the hand. An anvil still takes the books too, as it always has for Homing and Pinning.
 */
public final class VoidBinding {
    private VoidBinding() {}

    /** Every End-only enchantment an altar binds from a book. */
    public static final TagKey<Enchantment> VOID = TagKey.create(Registries.ENCHANTMENT, EndOverhaul.id("void"));
    /** The rare, loot-only three (T18). */
    public static final TagKey<Enchantment> RARE = TagKey.create(Registries.ENCHANTMENT, EndOverhaul.id("void_rare"));

    /** Whether {@code stack} is a book holding at least one Void enchantment. */
    public static boolean isVoidBook(ItemStack stack) {
        if (!stack.is(Items.ENCHANTED_BOOK)) return false;
        for (Holder<Enchantment> h : stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet())
            if (h.is(VOID)) return true;
        return false;
    }

    /**
     * A use on an altar with {@code hand}'s item: if that hand or the other holds a Void book (or a Void Enchantment)
     * and the other hand holds something, bind it. Returns false when neither hand holds one (the altar does as before).
     */
    public static boolean tryAtAltar(ServerLevel level, BlockPos altar, Player player, InteractionHand hand) {
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack used = player.getItemInHand(hand), held = player.getItemInHand(other);
        InteractionHand bookHand;
        if (isVoidBook(used) || used.getItem() instanceof VoidEnchantmentItem) bookHand = hand;
        else if (!used.isEmpty() && (isVoidBook(held) || held.getItem() instanceof VoidEnchantmentItem)) bookHand = other;
        else return false;
        ItemStack book = player.getItemInHand(bookHand);
        if (book.getItem() instanceof VoidEnchantmentItem) {
            // The same as using it in the hand: the item in the other hand takes it.
            book.getItem().use(level, player, bookHand);
            return true;
        }
        Component msg = bind(level, player, bookHand);
        player.displayClientMessage(msg, true);
        return true;
    }

    /** Binds the Void book in {@code bookHand} onto the item in the other hand. Returns the message to show. */
    public static Component bind(ServerLevel level, Player player, InteractionHand bookHand) {
        InteractionHand other = bookHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack book = player.getItemInHand(bookHand), target = player.getItemInHand(other);
        if (target.isEmpty()) return Component.translatable("message.endoverhaul.void_bind.no_item");
        if (target.is(Items.BOOK) || target.is(Items.ENCHANTED_BOOK)) return Component.translatable("message.endoverhaul.void_bind.book");
        if (target.getCount() > 1) return Component.translatable("message.endoverhaul.altar.one");
        ItemEnchantments stored = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        List<Object2IntMap.Entry<Holder<Enchantment>>> fit = new ArrayList<>();
        VoidEnchanting.Result why = null;
        Component whyName = null;
        for (Object2IntMap.Entry<Holder<Enchantment>> en : stored.entrySet()) {
            Holder<Enchantment> e = en.getKey();
            if (!e.is(VOID)) continue;
            VoidEnchanting.Result r = check(e, en.getIntValue(), target);
            if (r == VoidEnchanting.Result.APPLIED) fit.add(en);
            else if (why == null) {
                why = r;
                whyName = Enchantment.getFullname(e, en.getIntValue());
            }
        }
        if (fit.isEmpty())
            return why == null ? Component.translatable("message.endoverhaul.void_bind.none") : Component.translatable(why.key(), whyName);
        int cost = EndOverhaulConfig.voidBindLevels();
        boolean free = player.getAbilities().instabuild;
        if (!free && player.experienceLevel < cost) return Component.translatable("message.endoverhaul.void_bind.levels", cost);
        ItemEnchantments.Mutable left = new ItemEnchantments.Mutable(stored);
        EnchantmentHelper.updateEnchantments(target, m -> {
            for (var en : fit) m.set(en.getKey(), Math.max(m.getLevel(en.getKey()), en.getIntValue()));
        });
        for (var en : fit) left.set(en.getKey(), 0);
        ItemEnchantments rest = left.toImmutable();
        if (rest.isEmpty()) player.setItemInHand(bookHand, new ItemStack(Items.BOOK, book.getCount()));
        else book.set(DataComponents.STORED_ENCHANTMENTS, rest);
        if (!free && cost > 0) player.giveExperienceLevels(-cost);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 0.8F, 1.6F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
        var first = fit.get(0);
        return Component.translatable("message.endoverhaul.void_bind.done", Enchantment.getFullname(first.getKey(), first.getIntValue()));
    }

    /** Whether {@code e} at {@code lvl} can be bound onto {@code target}: it fits, clashes with nothing, and is an increase. */
    static VoidEnchanting.Result check(Holder<Enchantment> e, int lvl, ItemStack target) {
        if (!target.supportsEnchantment(e)) return VoidEnchanting.Result.UNSUPPORTED;
        ItemEnchantments current = target.getEnchantments();
        if (current.getLevel(e) >= lvl) return VoidEnchanting.Result.ALREADY;
        for (Holder<Enchantment> o : current.keySet())
            if (!o.equals(e) && !Enchantment.areCompatible(e, o)) return VoidEnchanting.Result.CONFLICT;
        return VoidEnchanting.Result.APPLIED;
    }
}
