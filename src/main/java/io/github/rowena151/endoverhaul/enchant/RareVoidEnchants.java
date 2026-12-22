package io.github.rowena151.endoverhaul.enchant;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.overcharge.EndEnchants;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The rare Void enchantments (T18), loot-only (End vaults), bound at a Void Altar ({@link VoidBinding}):
 * <ul>
 * <li><b>Voidstep</b> (boots): a wearer {@code voidstepBelow} blocks under the world's floor blinks back to the last
 * ground they stood on (within {@code voidstepRange}, with room to stand), then the boots rest for
 * {@code voidstepCooldownTicks}. With no such ground it lifts them to {@code voidstepLift} above the floor with Slow
 * Falling and rests only as long as that lasts, so it can catch them again. Each blink costs {@code voidstepDurability}. Void tears still take
 * you to the Overworld: that fall is the End's design, and Voidstep only answers the open void below it.</li>
 * <li><b>First-sight</b> (spyglasses only: the plain one and the Amethyst Spyglass): looking through it, the sky's lights
 * in view are named, and holding on one reads its distance and lets a Name Tag name it (client side,
 * {@code client/SkyRenderer}; the server takes the scan only from a First-sight glass, {@code sky/SkyLore}). Without
 * it no glass and no eye names a light.</li>
 * <li><b>Voidbane</b> (swords, axes; I to III): 2.5 more melee damage per level against End creatures
 * ({@code #endoverhaul:sensitive_to_voidbane}), a Smite for the End, exclusive with Sharpness; dragons are left out. All
 * data: a {@code minecraft:damage} effect in its JSON, as Smite's is, so it scales with the attack's charge.</li>
 * </ul>
 */
public final class RareVoidEnchants {
    private RareVoidEnchants() {}

    public static final ResourceKey<Enchantment> VOIDSTEP = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("voidstep"));
    public static final ResourceKey<Enchantment> FIRST_SIGHT = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("first_sight"));
    public static final ResourceKey<Enchantment> VOIDBANE = ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("voidbane"));
    public static final TagKey<EntityType<?>> VOIDBANE_TARGETS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("sensitive_to_voidbane"));

    /** Where each player last stood on solid ground (dimension and block), for Voidstep. Not saved: a fresh login lifts. */
    private record Ground(ResourceKey<Level> dim, BlockPos pos) {}

    private static final Map<UUID, Ground> GROUND = new ConcurrentHashMap<>();
    /** Game time each player's Voidstep may blink again. */
    private static final Map<UUID, Long> READY = new ConcurrentHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RareVoidEnchants::tick);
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
        // No motion test: a passenger's server-side motion reads zero, and nothing this deep gets out on its own.
        if (p.getY() >= level.getMinBuildHeight() - EndOverhaulConfig.voidstepBelow() || p.getAbilities().flying || p.isFallFlying())
            return false;
        ItemStack boots = p.getItemBySlot(EquipmentSlot.FEET);
        if (EndEnchants.level(level, VOIDSTEP, boots) <= 0) return false;
        long now = level.getGameTime();
        Long ready = READY.get(p.getUUID());
        if (ready != null && now < ready) return false;
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.7F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
        if (p.isPassenger()) p.stopRiding();
        Ground g = GROUND.get(p.getUUID());
        int range = EndOverhaulConfig.voidstepRange();
        boolean back = g != null && g.dim() == level.dimension()
                && Math.hypot(g.pos().getX() + 0.5 - p.getX(), g.pos().getZ() + 0.5 - p.getZ()) <= range
                && level.getBlockState(g.pos().below()).isFaceSturdy(level, g.pos().below(), net.minecraft.core.Direction.UP)
                && level.noCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(g.pos())));
        p.setDeltaMovement(0, 0, 0);
        if (back) {
            p.teleportTo(g.pos().getX() + 0.5, g.pos().getY(), g.pos().getZ() + 0.5);
            READY.put(p.getUUID(), now + EndOverhaulConfig.voidstepCooldownTicks());
        } else {
            // Up to a fixed height over the floor, not a step up: Slow Falling then gives time to pearl or build out,
            // and the boots rest only that long, so a second fall is caught too (each blink still wears them).
            p.teleportTo(p.getX(), Math.min(level.getMaxBuildHeight() - 2, level.getMinBuildHeight() + EndOverhaulConfig.voidstepLift()), p.getZ());
            int slow = EndOverhaulConfig.voidstepSlowFallTicks();
            if (slow > 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slow, 0, false, true, true));
            READY.put(p.getUUID(), now + Math.max(20, slow));
        }
        p.resetFallDistance();
        p.hurtMarked = true;
        int wear = EndOverhaulConfig.voidstepDurability();
        if (wear > 0 && !p.getAbilities().instabuild) boots.hurtAndBreak(wear, p, EquipmentSlot.FEET);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
        p.displayClientMessage(Component.translatable("message.endoverhaul.voidstep"), true);
        return true;
    }

    /** Clears Voidstep state for a player (tests). */
    public static void forget(UUID player) {
        GROUND.remove(player);
        READY.remove(player);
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

    /**
     * Whether {@code p} reads the sky with First-sight: looking through a spyglass (plain or Amethyst) that carries it,
     * raised in a hand or, zoomed with Spyglass Improvements' hotkey, worn in a Curios slot ({@code sky.Spyglasses}).
     * First-sight goes on spyglasses only; by eye, or through a glass without it, the lights have no names.
     */
    public static boolean firstSight(Player p) {
        return firstSight(p, false);
    }

    /** As {@link #firstSight(Player)}; {@code hotkey}: the client says it zooms with Spyglass Improvements' hotkey. */
    public static boolean firstSight(Player p, boolean hotkey) {
        return io.github.rowena151.endoverhaul.sky.Spyglasses.firstSight(p, io.github.rowena151.endoverhaul.sky.Spyglasses.zoomed(p, hotkey));
    }
}
