package io.github.rowena151.endoverhaul.enchant;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.overcharge.EndEnchants;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The rare Void enchantments (T18), loot-only (End vaults), bound at a Void Altar ({@link VoidBinding}):
 * <ul>
 * <li><b>Voidstep</b> (boots): a wearer falling {@code voidstepBelow} blocks under the world's floor blinks back to the
 * last ground they stood on (within {@code voidstepRange}), or else straight up {@code voidstepLift} with Slow Falling.
 * Then the boots rest for {@code voidstepCooldownTicks} and lose {@code voidstepDurability}. Void tears still take
 * you to the Overworld: that fall is the End's design, and Voidstep only answers the open void below it.</li>
 * <li><b>Starsight</b> (helmet, spyglass): sky lights are read by eye, name and distance, without a spyglass scan
 * (client side, {@code client/SkyRenderer}).</li>
 * <li><b>Voidbane</b> (swords, axes; I to III): {@code voidbaneDamagePerLevel} more melee damage against End creatures,
 * a Smite for the End, exclusive with Sharpness. Dragons are left out.</li>
 * </ul>
 */
public final class RareVoidEnchants {
    private RareVoidEnchants() {}

    public static final ResourceKey<Enchantment> VOIDSTEP = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("voidstep"));
    public static final ResourceKey<Enchantment> STARSIGHT = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("starsight"));
    public static final ResourceKey<Enchantment> VOIDBANE = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("voidbane"));
    public static final TagKey<EntityType<?>> VOIDBANE_TARGETS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("sensitive_to_voidbane"));

    /** Where each player last stood on solid ground (dimension and block), for Voidstep. Not saved: a fresh login lifts. */
    private record Ground(ResourceKey<Level> dim, BlockPos pos) {}

    private static final Map<UUID, Ground> GROUND = new ConcurrentHashMap<>();
    /** Game time each player's Voidstep may blink again. */
    private static final Map<UUID, Long> READY = new ConcurrentHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RareVoidEnchants::tick);
        NeoForge.EVENT_BUS.addListener(RareVoidEnchants::bane);
        NeoForge.EVENT_BUS.addListener(RareVoidEnchants::tooltip);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            GROUND.remove(e.getEntity().getUUID());
            READY.remove(e.getEntity().getUUID());
        });
    }

    private static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p) voidstep(p);
    }

    /** One tick of Voidstep for {@code p}: note solid ground, or blink if falling into the void. Returns true on a blink. */
    public static boolean voidstep(ServerPlayer p) {
        if (p.isSpectator()) return false;
        ServerLevel level = p.serverLevel();
        if (p.onGround() && !p.isInLiquid() && p.getY() >= level.getMinBuildHeight()) {
            BlockPos below = p.getOnPos();
            if (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP))
                GROUND.put(p.getUUID(), new Ground(level.dimension(), below.above()));
            return false;
        }
        if (p.getY() >= level.getMinBuildHeight() - EndOverhaulConfig.voidstepBelow() || p.getDeltaMovement().y >= 0 || p.getAbilities().flying)
            return false;
        ItemStack boots = p.getItemBySlot(EquipmentSlot.FEET);
        if (EndEnchants.level(level, VOIDSTEP, boots) <= 0) return false;
        long now = level.getGameTime();
        Long ready = READY.get(p.getUUID());
        if (ready != null && now < ready) return false;
        READY.put(p.getUUID(), now + EndOverhaulConfig.voidstepCooldownTicks());
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.7F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
        if (p.isPassenger()) p.stopRiding();
        Ground g = GROUND.get(p.getUUID());
        int range = EndOverhaulConfig.voidstepRange();
        boolean back = g != null && g.dim() == level.dimension()
                && Math.hypot(g.pos().getX() + 0.5 - p.getX(), g.pos().getZ() + 0.5 - p.getZ()) <= range
                && level.getBlockState(g.pos().below()).isFaceSturdy(level, g.pos().below(), net.minecraft.core.Direction.UP);
        p.setDeltaMovement(0, 0, 0);
        if (back) p.teleportTo(g.pos().getX() + 0.5, g.pos().getY(), g.pos().getZ() + 0.5);
        else {
            p.teleportTo(p.getX(), p.getY() + EndOverhaulConfig.voidstepLift(), p.getZ());
            int slow = EndOverhaulConfig.voidstepSlowFallTicks();
            if (slow > 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slow, 0, false, true, true));
        }
        p.resetFallDistance();
        p.hurtMarked = true;
        int wear = EndOverhaulConfig.voidstepDurability();
        if (wear > 0 && !p.getAbilities().instabuild) boots.hurtAndBreak(wear, p, EquipmentSlot.FEET);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.8, 0.4, 0.4);
        p.displayClientMessage(Component.translatable("message.endoverhaul.voidstep"), true);
        return true;
    }

    /** Clears Voidstep state for a player (tests). */
    public static void forget(UUID player) {
        GROUND.remove(player);
        READY.remove(player);
    }

    private static void bane(LivingIncomingDamageEvent e) {
        var src = e.getSource();
        // A melee blow: the attacker's own hit with the weapon it holds.
        if (!(src.getEntity() instanceof LivingEntity a) || src.getDirectEntity() != a || !e.getEntity().getType().is(VOIDBANE_TARGETS)) return;
        ItemStack weapon = src.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) return;
        int lvl = EndEnchants.level(a.level(), VOIDBANE, weapon);
        if (lvl > 0) e.setAmount(e.getAmount() + (float) (EndOverhaulConfig.voidbaneDamagePerLevel() * lvl));
    }

    /** A Void enchantment's book says, in one line, where it goes. */
    private static void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (!s.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) return;
        boolean rare = false, any = false;
        for (var h : s.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).keySet()) {
            if (h.is(VoidBinding.RARE)) rare = true;
            if (h.is(VoidBinding.VOID)) any = true;
        }
        if (!any) return;
        e.getToolTip().add(Component.translatable(rare ? "tooltip.endoverhaul.void_book.rare" : "tooltip.endoverhaul.void_book")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** Whether {@code p} reads the sky with Starsight: on the helmet, or on a spyglass being looked through. */
    public static boolean starsight(Player p) {
        if (EndEnchants.level(p.level(), STARSIGHT, p.getItemBySlot(EquipmentSlot.HEAD)) > 0) return true;
        return p.isScoping() && EndEnchants.level(p.level(), STARSIGHT, p.getUseItem()) > 0;
    }
}
