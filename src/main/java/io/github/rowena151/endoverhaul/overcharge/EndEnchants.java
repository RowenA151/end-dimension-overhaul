package io.github.rowena151.endoverhaul.overcharge;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import java.util.Iterator;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * The two End enchantments (2026-12-15), both End-only (Void Altar runes and End vault loot; never a table or a
 * villager). Homing: drops of blocks broken and mobs killed go straight into the inventory, or at the feet when it is
 * full, so nothing falls into the void. Pinning: a hit stops the target teleporting for a while (Endermen, the Peeled,
 * shulkers, players' pearls and chorus fruit).
 */
public final class EndEnchants {
    private EndEnchants() {}

    public static final ResourceKey<Enchantment> HOMING = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("homing"));
    public static final ResourceKey<Enchantment> PINNING = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("pinning"));

    public static void register() {
        // Late, so other mods' drop changes come first and Homing carries what is really dropped.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, EndEnchants::blockDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, EndEnchants::mobDrops);
        NeoForge.EVENT_BUS.addListener(EndEnchants::pin);
        NeoForge.EVENT_BUS.addListener(EndEnchants::teleport);
    }

    public static int level(Level level, ResourceKey<Enchantment> key, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        var h = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key);
        return h.map(e -> EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>) e, stack)).orElse(0);
    }

    private static void blockDrops(BlockDropsEvent e) {
        if (e.isCanceled() || !(e.getBreaker() instanceof Player p) || level(e.getLevel(), HOMING, e.getTool()) <= 0) return;
        home(p, e.getDrops().iterator());
    }

    private static void mobDrops(LivingDropsEvent e) {
        if (e.isCanceled() || !(e.getSource().getEntity() instanceof Player p)) return;
        // A melee blow, or a thrown Homing trident (its own stack, not whatever the hand holds now).
        var direct = e.getSource().getDirectEntity();
        ItemStack weapon = direct == p ? p.getMainHandItem()
                : direct instanceof net.minecraft.world.entity.projectile.ThrownTrident t ? t.getWeaponItem() : ItemStack.EMPTY;
        if (level(p.level(), HOMING, weapon) <= 0) return;
        home(p, e.getDrops().iterator());
    }

    /** Each drop into the player's inventory; what won't fit drops at their feet. */
    private static void home(Player p, Iterator<ItemEntity> drops) {
        while (drops.hasNext()) {
            ItemEntity it = drops.next();
            ItemStack s = it.getItem().copy();
            p.getInventory().add(s);
            if (s.isEmpty()) drops.remove();
            else {
                it.setItem(s);
                it.setPos(p.getX(), p.getY(), p.getZ());
                it.setDeltaMovement(0, 0, 0);
                it.setNoPickUpDelay();
            }
        }
    }

    private static void pin(LivingDamageEvent.Post e) {
        if (e.getNewDamage() <= 0 || !(e.getEntity().level() instanceof ServerLevel sl)) return;
        ItemStack weapon = e.getSource().getWeaponItem();
        if (weapon == null || weapon.isEmpty()) return;
        int lvl = level(sl, PINNING, weapon);
        if (lvl <= 0) return;
        e.getEntity().addEffect(new MobEffectInstance(ModOvercharge.PINNED, EndOverhaulConfig.pinningTicksPerLevel() * lvl, 0, false, true, true));
    }

    private static void teleport(EntityTeleportEvent e) {
        if (e instanceof EntityTeleportEvent.TeleportCommand || e instanceof EntityTeleportEvent.SpreadPlayersCommand) return;
        if (e.getEntity() instanceof LivingEntity l && l.hasEffect(ModOvercharge.PINNED) && e instanceof net.neoforged.bus.api.ICancellableEvent c) c.setCanceled(true);
    }
}
