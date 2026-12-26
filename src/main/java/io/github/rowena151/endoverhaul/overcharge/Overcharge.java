package io.github.rowena151.endoverhaul.overcharge;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enchant.VoidEnchanting;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import io.github.rowena151.endoverhaul.block.VoidAltarBlock;
import io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Overcharge (Rowen, 2026-12-15): a spent Void Altar, the dark one each city keeps, takes a tool, weapon or armour
 * piece and any number of XP levels (up to {@code voidAltars.overchargeCap}) and pushes it past its max for a number of
 * uses in proportion. While Overcharged it spends no durability (each would-be point is a use instead), each
 * allow-listed enchantment counts {@code overchargeDepth} higher, and it mines and hits {@code overchargeBoost} harder.
 * One Overcharged item per player: charging another drains the first. A Decaying City's altar gives a share of the
 * uses. In {@code PERMANENT} mode a charge used up in full leaves one enchantment a level higher.
 */
public final class Overcharge {
    private Overcharge() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Overcharge::levels);
        NeoForge.EVENT_BUS.addListener(Overcharge::breakSpeed);
        NeoForge.EVENT_BUS.addListener(Overcharge::damage);
        NeoForge.EVENT_BUS.addListener(Overcharge::tooltip);
        NeoForge.EVENT_BUS.addListener(Overcharge::drainStale);
        NeoForge.EVENT_BUS.addListener(Overcharge::altarClick);
    }

    /**
     * Sneak-use an item on a spent altar to charge it. Vanilla never passes a sneaking use with an item to the block,
     * so it is caught here, before that check, on both sides (the client must not go on to use the item).
     */
    private static void altarClick(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (p.isSpectator() || !p.isSecondaryUseActive() || e.getItemStack().isEmpty()) return;
        BlockState st = e.getLevel().getBlockState(e.getPos());
        if (!(st.getBlock() instanceof VoidAltarBlock) || !st.getValue(VoidAltarBlock.SPENT)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (e.getLevel() instanceof ServerLevel sl && sl.getBlockEntity(e.getPos()) instanceof VoidAltarBlockEntity a)
            p.displayClientMessage(GoldenChorus.takes(e.getItemStack()) ? GoldenChorus.overchargeAt(sl, p, e.getHand(), e.getPos())
                    : a.charge(sl, p, e.getItemStack()), true);
    }

    @Nullable
    public static Charge charge(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(ModOvercharge.CHARGE.get());
    }

    public static boolean charged(ItemStack stack) {
        Charge c = charge(stack);
        return c != null && c.uses() > 0;
    }

    /** What a spent altar does with {@code stack}: charge it from the player's levels. Returns the message to show. */
    public static Component chargeAt(ServerLevel level, Player player, ItemStack stack, boolean domainAltar, Optional<ResourceKey<Enchantment>> rune) {
        if (stack.getCount() != 1 || !stack.isDamageableItem()) return Component.translatable("message.endoverhaul.overcharge.item");
        Charge had = charge(stack);
        // Never twice over the same charge: a held click would take the levels again and throw away the uses left.
        if (had != null && had.uses() > 0 && had.id() == player.getData(ModOvercharge.CHARGE_ID))
            return Component.translatable("message.endoverhaul.overcharge.already", had.uses());
        int cap = EndOverhaulConfig.overchargeCap();
        boolean free = player.getAbilities().instabuild;
        int levels = free ? cap : Math.min(player.experienceLevel, cap);
        if (levels <= 0) return Component.translatable("message.endoverhaul.overcharge.levels");
        int uses = Charge.uses(levels, cap, EndOverhaulConfig.overchargeUses(), domainAltar ? 1.0 : EndOverhaulConfig.overchargeDecayingShare());
        if (uses <= 0) return Component.translatable("message.endoverhaul.overcharge.weak");
        long id = level.random.nextLong();
        if (id == 0) id = 1;
        player.setData(ModOvercharge.CHARGE_ID, id); // any earlier charge this player holds is drained
        Optional<Boolean> glint = had != null ? had.glint() : Optional.ofNullable(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        stack.set(ModOvercharge.CHARGE.get(), new Charge(uses, uses, id, rune, levels >= cap, glint));
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        if (!free) player.giveExperienceLevels(-levels);
        level.playSound(null, player.blockPosition(), ModSounds.OVERCHARGE_START.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.4, 0.6, 0.4, 0.08);
        return Component.translatable("message.endoverhaul.overcharge.done", levels, uses);
    }

    /** Removes the charge from {@code stack}, putting back the item's own glint override. */
    public static void drain(ItemStack stack) {
        Charge c = stack.remove(ModOvercharge.CHARGE.get());
        if (c == null) return;
        if (c.glint().isPresent()) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, c.glint().get());
        else stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    /**
     * {@code points} would-be points of durability on an Overcharged item (after Unbreaking): as many uses are spent
     * instead. Returns true if the charge takes them (the caller skips the vanilla damage); the last uses cover any
     * remainder, so the hit that empties a charge costs no durability either.
     */
    public static boolean spendUses(ItemStack stack, int points, @Nullable LivingEntity holder) {
        Charge c = charge(stack);
        if (c == null || c.uses() <= 0 || points <= 0) return false;
        Charge next = c.used(points);
        if (next.uses() > 0) {
            stack.set(ModOvercharge.CHARGE.get(), next);
            return true;
        }
        drain(stack);
        // PERMANENT: only a charge taken at the cap settles, or 1-level charges would farm enchantment levels.
        if (EndOverhaulConfig.overchargeMode() == EndOverhaulConfig.OverchargeMode.PERMANENT && c.capped() && holder != null) settle(stack, c, holder);
        if (holder != null) holder.level().playSound(null, holder.blockPosition(), ModSounds.OVERCHARGE_END.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        return true;
    }

    /** PERMANENT mode: a charge taken at the cap and used up leaves its rune's enchantment (or the item's highest allowed) +1. */
    static void settle(ItemStack stack, Charge c, LivingEntity holder) {
        var reg = holder.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments en = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        Holder<Enchantment> pick = c.rune().flatMap(reg::getHolder).filter(h -> en.getLevel(h) > 0).map(h -> (Holder<Enchantment>) h).orElse(null);
        if (pick == null) {
            int best = 0;
            for (var entry : en.entrySet())
                if (entry.getKey().is(VoidEnchanting.ALLOWED) && entry.getIntValue() > best) {
                    best = entry.getIntValue();
                    pick = entry.getKey();
                }
        }
        if (pick == null || !pick.is(VoidEnchanting.ALLOWED)) return;
        int now = en.getLevel(pick), top = pick.value().getMaxLevel() + EndOverhaulConfig.permanentCap();
        if (now >= top) return;
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(en);
        m.set(pick, now + 1);
        stack.set(DataComponents.ENCHANTMENTS, m.toImmutable());
    }

    // ---- what a charge does ----

    private static void levels(GetEnchantmentLevelEvent e) {
        int depth = EndOverhaulConfig.overchargeDepth();
        if (depth <= 0 || !charged(e.getStack())) return;
        ItemEnchantments.Mutable m = e.getEnchantments();
        for (Holder<Enchantment> h : java.util.List.copyOf(m.keySet()))
            if (h.is(VoidEnchanting.ALLOWED) && m.getLevel(h) > 0 && (e.getTargetEnchant() == null || e.isTargetting(h)))
                m.set(h, Math.min(255, m.getLevel(h) + depth));
    }

    private static void breakSpeed(PlayerEvent.BreakSpeed e) {
        if (charged(e.getEntity().getMainHandItem())) e.setNewSpeed(e.getNewSpeed() * (float) (1 + EndOverhaulConfig.overchargeBoost()));
    }

    private static void damage(LivingIncomingDamageEvent e) {
        var src = e.getSource();
        // A player's own melee blow only: not Thorns, not a mob holding a stray charged item.
        if (src.is(DamageTypes.PLAYER_ATTACK) && src.getEntity() instanceof Player a && src.getDirectEntity() == a && charged(a.getMainHandItem()))
            e.setAmount(e.getAmount() * (float) (1 + EndOverhaulConfig.overchargeBoost()));
    }

    private static void tooltip(ItemTooltipEvent e) {
        Charge c = charge(e.getItemStack());
        if (c == null || c.uses() <= 0) return;
        // One line: the uses left of the full charge, and what the charge does.
        Component line = Component.translatable("tooltip.endoverhaul.overcharged.label").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(" " + c.uses() + "/" + c.full()).withStyle(ChatFormatting.GOLD))
                .append(Component.translatable("tooltip.endoverhaul.overcharged.effect", EndOverhaulConfig.overchargeDepth(),
                        Math.round(EndOverhaulConfig.overchargeBoost() * 100)).withStyle(ChatFormatting.DARK_PURPLE));
        e.getToolTip().add(Math.min(1, e.getToolTip().size()), line);
    }

    /** Once a second: a charged item that is not its holder's one charge (charged again since, or passed on) is drained. */
    private static void drainStale(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || p.tickCount % 20 != 0) return;
        long id = p.getData(ModOvercharge.CHARGE_ID);
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            Charge c = charge(s);
            if (c != null && c.id() != id) drain(s);
        }
    }
}
