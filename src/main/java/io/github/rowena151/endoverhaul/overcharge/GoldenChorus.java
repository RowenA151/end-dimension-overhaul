package io.github.rowena151.endoverhaul.overcharge;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Vector3f;

/**
 * The Golden Chorus Fruit (T16): eight gold ingots round a chorus fruit. Eaten, a short controlled blink along your look
 * and some Absorption. Taken to a spent Void Altar with a food or a potion, it overcharges that one item, once: an
 * Overcharged food gives extra saturation and a bonus effect when eaten; an Overcharged potion's effects are a level
 * higher (or last longer, by config). Overcharging mobs is left for later (the doc marks it TBD).
 */
public final class GoldenChorus {
    private GoldenChorus() {}

    public static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.24F), 0.8F),
            VIOLET = new DustParticleOptions(new Vector3f(0.6F, 0.28F, 0.9F), 0.8F);

    public static void register() {
        NeoForge.EVENT_BUS.addListener(GoldenChorus::eaten);
        NeoForge.EVENT_BUS.addListener(GoldenChorus::tooltip);
    }

    public static boolean isFruit(ItemStack s) {
        return s.is(ModOvercharge.GOLDEN_CHORUS_FRUIT.get());
    }

    public static boolean overcharged(ItemStack s) {
        return !s.isEmpty() && s.has(ModOvercharge.OVERCHARGED.get());
    }

    /** A drinkable, splash or lingering potion with effects (not a tipped arrow, which carries potion contents too). */
    private static boolean potion(ItemStack s) {
        if (!(s.getItem() instanceof net.minecraft.world.item.PotionItem)) return false;
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        return pc != null && pc.hasEffects();
    }

    /** A food or a potion a Golden Chorus Fruit can overcharge (not a tool: those take XP at the altar). */
    public static boolean takes(ItemStack s) {
        return !s.isEmpty() && !isFruit(s) && !s.isDamageableItem() && (s.has(DataComponents.FOOD) || potion(s));
    }

    /**
     * A sneaking use on a spent altar with a food or potion in {@code hand}: one of them is overcharged, paid with a
     * Golden Chorus Fruit from anywhere in the inventory. Returns the message to show.
     */
    public static Component overchargeAt(ServerLevel level, Player player, InteractionHand hand, net.minecraft.core.BlockPos altar) {
        ItemStack stack = player.getItemInHand(hand);
        if (overcharged(stack)) return Component.translatable("message.endoverhaul.golden_chorus.already");
        boolean free = player.getAbilities().instabuild;
        ItemStack fruit = ItemStack.EMPTY;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && fruit.isEmpty(); i++)
            if (isFruit(inv.getItem(i)) && inv.getItem(i) != stack) fruit = inv.getItem(i);
        if (fruit.isEmpty() && !free) return Component.translatable("message.endoverhaul.golden_chorus.needed");
        ItemStack one = stack.copyWithCount(1);
        apply(one);
        if (!free) fruit.shrink(1);
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, one);
        else if (!player.getInventory().add(one)) player.drop(one, false);
        level.playSound(null, altar, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.3F);
        level.playSound(null, altar, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.4F);
        level.sendParticles(GOLD, altar.getX() + 0.5, altar.getY() + 1.2, altar.getZ() + 0.5, 20, 0.3, 0.4, 0.3, 0.0);
        level.sendParticles(VIOLET, altar.getX() + 0.5, altar.getY() + 1.2, altar.getZ() + 0.5, 20, 0.3, 0.4, 0.3, 0.0);
        return Component.translatable("message.endoverhaul.golden_chorus.done", one.getHoverName());
    }

    /** Overcharges {@code one} (a single food or potion): marks it, and boosts a potion's effects. */
    public static void apply(ItemStack one) {
        PotionContents pc = one.get(DataComponents.POTION_CONTENTS);
        if (pc != null && pc.hasEffects()) {
            Component name = one.getHoverName().copy().withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD));
            boolean amplify = EndOverhaulConfig.overchargedPotionBoost() == EndOverhaulConfig.PotionBoost.AMPLIFIER;
            List<MobEffectInstance> boosted = new ArrayList<>();
            for (MobEffectInstance e : pc.getAllEffects()) {
                ConsumableBoost.Effect b = ConsumableBoost.boost(e.getDuration(), e.getAmplifier(), e.getEffect().value().isInstantenous(), amplify,
                        EndOverhaulConfig.overchargedPotionAmplifier(), EndOverhaulConfig.overchargedPotionDuration());
                boosted.add(new MobEffectInstance(e.getEffect(), b.duration(), b.amplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
            }
            // The potion's own name would read "Uncraftable" with no base potion: it keeps the name it had, in gold.
            one.set(DataComponents.POTION_CONTENTS, new PotionContents(java.util.Optional.empty(), java.util.Optional.of(pc.getColor()), boosted));
            one.set(DataComponents.CUSTOM_NAME, name);
        }
        one.set(ModOvercharge.OVERCHARGED.get(), Unit.INSTANCE);
    }

    /** An Overcharged food eaten: extra saturation and the bonus effect. */
    private static void eaten(LivingEntityUseItemEvent.Finish e) {
        ItemStack used = e.getItem();
        if (!overcharged(used) || !used.has(DataComponents.FOOD) || e.getEntity().level().isClientSide) return;
        LivingEntity eater = e.getEntity();
        if (eater instanceof Player p) {
            var food = p.getFoodData();
            food.setSaturation((float) Math.min(food.getFoodLevel(), food.getSaturationLevel() + EndOverhaulConfig.overchargedFoodSaturation()));
        }
        var effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.tryParse(EndOverhaulConfig.overchargedFoodEffect()));
        if (effect.isPresent() && EndOverhaulConfig.overchargedFoodTicks() > 0)
            eater.addEffect(new MobEffectInstance(effect.get(), EndOverhaulConfig.overchargedFoodTicks(), EndOverhaulConfig.overchargedFoodAmplifier()));
        if (eater.level() instanceof ServerLevel sl)
            sl.sendParticles(GOLD, eater.getX(), eater.getY() + 1.0, eater.getZ(), 12, 0.3, 0.4, 0.3, 0.0);
    }

    private static void tooltip(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        if (!overcharged(s)) return;
        boolean food = s.has(DataComponents.FOOD);
        e.getToolTip().add(Math.min(1, e.getToolTip().size()),
                Component.translatable(food ? "tooltip.endoverhaul.overcharged_food" : "tooltip.endoverhaul.overcharged_potion").withStyle(ChatFormatting.GOLD));
    }

    /**
     * The Golden Chorus Fruit's blink: along the eater's look, to the furthest spot within {@code max} blocks where it
     * fits, short of any wall. No random hop: you go where you look. Returns whether it moved.
     */
    public static boolean blink(LivingEntity e, double max) {
        if (max <= 0) return false;
        var level = e.level();
        Vec3 eye = e.getEyePosition(), dir = e.getViewVector(1.0F).normalize();
        var hit = level.clip(new ClipContext(eye, eye.add(dir.scale(max)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        double reach = hit.getType() == HitResult.Type.MISS ? max : hit.getLocation().distanceTo(eye) - 0.6;
        for (double d = reach; d >= 1.0; d -= 0.25) {
            Vec3 feet = eye.add(dir.scale(d)).subtract(0, e.getEyeHeight(), 0);
            AABB box = e.getDimensions(e.getPose()).makeBoundingBox(feet);
            if (!level.noCollision(e, box) || level.containsAnyLiquid(box)) continue;
            var ev = net.neoforged.neoforge.event.EventHooks.onChorusFruitTeleport(e, feet.x, feet.y, feet.z);
            if (ev.isCanceled()) return false;
            if (e.isPassenger()) e.stopRiding();
            Vec3 from = e.position();
            e.teleportTo(ev.getTargetX(), ev.getTargetY(), ev.getTargetZ());
            e.resetFallDistance();
            level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(e));
            level.playSound(null, from.x, from.y, from.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.3F);
            level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.3F);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(GOLD, from.x, from.y + 1.0, from.z, 16, 0.3, 0.5, 0.3, 0.0);
                sl.sendParticles(GOLD, e.getX(), e.getY() + 1.0, e.getZ(), 16, 0.3, 0.5, 0.3, 0.0);
            }
            return true;
        }
        return false;
    }
}
