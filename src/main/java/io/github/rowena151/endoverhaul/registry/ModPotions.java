package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.effect.DimensionalPhaseEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Potion of Dimensional Phase (one charge: aimed travel replaced the half, double and triple charges, Rowen
 * 2026-12-18; their old ids are aliased to it). Gunpowder and dragon's breath still make splash and lingering
 * versions. Ascent keeps its charges (Sugar half, Glowstone double, Amethyst Shard triple), which stretch its duration.
 */
public final class ModPotions {
    private ModPotions() {}

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EndOverhaul.MODID);
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, EndOverhaul.MODID);

    public static final DeferredHolder<MobEffect, DimensionalPhaseEffect> PHASE = EFFECTS.register("dimensional_phase", DimensionalPhaseEffect::new);

    public static final DeferredHolder<MobEffect, io.github.rowena151.endoverhaul.effect.DestabilisedEffect> DESTABILISED = EFFECTS.register("destabilised",
            () -> (io.github.rowena151.endoverhaul.effect.DestabilisedEffect) new io.github.rowena151.endoverhaul.effect.DestabilisedEffect()
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, EndOverhaul.id("destabilised_slow"), -EndOverhaulConfig.destabilisedSlow(),
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, io.github.rowena151.endoverhaul.effect.AscentEffect> ASCENT = EFFECTS.register("ascent",
            io.github.rowena151.endoverhaul.effect.AscentEffect::new);

    /** What a school gives a glider among them (skylife/Slipstream): Skyrays drive them on, Moonfish hold them up. */
    public static final DeferredHolder<MobEffect, MobEffect> SLIPSTREAM = EFFECTS.register("slipstream", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0x8FF0FF) {});
    public static final DeferredHolder<MobEffect, MobEffect> BUOYANCY = EFFECTS.register("buoyancy", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xBFE9FF) {});

    // Gravity you carry (Rowen, 2026-12-15): Drifting is Leaping's End upgrade; Weight is Drifting corrupted.
    public static final DeferredHolder<MobEffect, MobEffect> DRIFTING = EFFECTS.register("drifting", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0x9FE3F0) {}
            .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY, EndOverhaul.id("drifting_gravity"), -0.35,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH, EndOverhaul.id("drifting_jump"), 0.2,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
            .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.FALL_DAMAGE_MULTIPLIER, EndOverhaul.id("drifting_fall"), -1.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, io.github.rowena151.endoverhaul.effect.WeightEffect> WEIGHT = EFFECTS.register("weight",
            () -> (io.github.rowena151.endoverhaul.effect.WeightEffect) new io.github.rowena151.endoverhaul.effect.WeightEffect()
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY, EndOverhaul.id("weight_gravity"), 0.5,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, EndOverhaul.id("weight_knockback"), 0.4,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH, EndOverhaul.id("weight_jump"), -0.15,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    public static final DeferredHolder<Potion, Potion> POTION_DRIFTING = POTIONS.register("drifting", () -> new Potion("drifting", new MobEffectInstance(DRIFTING, 3600, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_DRIFTING = POTIONS.register("long_drifting", () -> new Potion("drifting", new MobEffectInstance(DRIFTING, 9600, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_DRIFTING = POTIONS.register("strong_drifting", () -> new Potion("drifting", new MobEffectInstance(DRIFTING, 1800, 1)));
    public static final DeferredHolder<Potion, Potion> POTION_WEIGHT = POTIONS.register("weight", () -> new Potion("weight", new MobEffectInstance(WEIGHT, 3600, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_WEIGHT = POTIONS.register("long_weight", () -> new Potion("weight", new MobEffectInstance(WEIGHT, 9600, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_WEIGHT = POTIONS.register("strong_weight", () -> new Potion("weight", new MobEffectInstance(WEIGHT, 1800, 1)));

    /** Pinning (Rowen, 2026-12-22): what it touches cannot teleport, nor so dodge a shot. The effect is the Pinning enchantment's. */
    public static final DeferredHolder<Potion, Potion> PINNING = POTIONS.register("pinning", () -> new Potion("pinning", new MobEffectInstance(ModOvercharge.PINNED, 1800, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_PINNING = POTIONS.register("long_pinning", () -> new Potion("pinning", new MobEffectInstance(ModOvercharge.PINNED, 4800, 0)));

    // The chorus fruit in a bottle: it blinks you as the fruit does, and starts the Dimensional Phase brews.
    public static final DeferredHolder<MobEffect, io.github.rowena151.endoverhaul.effect.ShiftingEffect> SHIFT = EFFECTS.register("shifting",
            () -> new io.github.rowena151.endoverhaul.effect.ShiftingEffect(false));
    public static final DeferredHolder<MobEffect, io.github.rowena151.endoverhaul.effect.ShiftingEffect> SHIFT_AHEAD = EFFECTS.register("shifting_anchored",
            () -> new io.github.rowena151.endoverhaul.effect.ShiftingEffect(true));
    public static final DeferredHolder<Potion, Potion> SHIFTING = POTIONS.register("shifting", () -> new Potion("shifting", new MobEffectInstance(SHIFT, 1, 0)));
    // The Anchoring branch (docs/09): a domain, the void, a dragon and the First, in that order.
    public static final DeferredHolder<MobEffect, io.github.rowena151.endoverhaul.effect.SpatialAnchoringEffect> ANCHORING = EFFECTS.register("spatial_anchoring",
            io.github.rowena151.endoverhaul.effect.SpatialAnchoringEffect::new);
    public static final DeferredHolder<Potion, Potion> SHIFTING_ANCHORED = POTIONS.register("shifting_anchored",
            () -> new Potion("shifting_anchored", new MobEffectInstance(SHIFT_AHEAD, 1, 0)));
    public static final DeferredHolder<Potion, Potion> PHASE_ANCHORED = POTIONS.register("dimensional_phase_anchored", () -> new Potion("dimensional_phase_anchored"));
    public static final DeferredHolder<Potion, Potion> PHASE_CHARGED = POTIONS.register("phase_charged", () -> new Potion("phase_charged"));
    public static final DeferredHolder<Potion, Potion> SPATIAL_ANCHORING = POTIONS.register("spatial_anchoring",
            () -> new Potion("spatial_anchoring", new MobEffectInstance(ANCHORING, 1, 0)));
    public static final DeferredHolder<Potion, Potion> DIMENSIONAL_PHASE = phase("dimensional_phase", PHASE);

    // Charge modifiers stretch Ascent's duration, not its height (docs/09).
    public static final DeferredHolder<Potion, Potion> POTION_OF_ASCENT = ascent("ascent", () -> 1.0);
    public static final DeferredHolder<Potion, Potion> ASCENT_HALF = ascent("ascent_half", EndOverhaulConfig::halfCharge);
    public static final DeferredHolder<Potion, Potion> ASCENT_DOUBLE = ascent("ascent_double", EndOverhaulConfig::doubleCharge);
    public static final DeferredHolder<Potion, Potion> ASCENT_TRIPLE = ascent("ascent_triple", EndOverhaulConfig::tripleCharge);
    /** Coral Dust stretches a triple-charged Ascent further: the longest flight needs a living domain's coral. */
    public static final DeferredHolder<Potion, Potion> ASCENT_CORAL = ascent("ascent_coral", EndOverhaulConfig::coralDustCharge);

    private static DeferredHolder<Potion, Potion> ascent(String name, java.util.function.DoubleSupplier charge) {
        return POTIONS.register(name, () -> new Potion("ascent",
                new MobEffectInstance(ASCENT, Math.max(20, (int) Math.round(EndOverhaulConfig.ascentDuration() * charge.getAsDouble())), 0)));
    }

    private static DeferredHolder<Potion, Potion> phase(String name, DeferredHolder<MobEffect, DimensionalPhaseEffect> effect) {
        return POTIONS.register(name, () -> new Potion("dimensional_phase", new MobEffectInstance(effect, 1, 0)));
    }

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
        POTIONS.register(bus);
        // The removed charges: an old world's half, double and triple Phase potions load as the one Phase.
        for (String gone : new String[] {"dimensional_phase_half", "dimensional_phase_double", "dimensional_phase_triple"}) {
            EFFECTS.addAlias(EndOverhaul.id(gone), EndOverhaul.id("dimensional_phase"));
            POTIONS.addAlias(EndOverhaul.id(gone), EndOverhaul.id("dimensional_phase"));
        }
        io.github.rowena151.endoverhaul.effect.Ascent.register();
        // One line on a Phase potion (any form): what it does. On the two brews that do nothing yet: what they still need.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e) -> {
            var c = e.getItemStack().get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
            if (c == null) return;
            String line = c.is(DIMENSIONAL_PHASE) ? "tooltip.endoverhaul.dimensional_phase" : c.is(PHASE_ANCHORED) ? "tooltip.endoverhaul.dimensional_phase_anchored"
                    : c.is(PHASE_CHARGED) ? "tooltip.endoverhaul.phase_charged" : null;
            // only the drinkable brew takes the next step in the stand
            if (!c.is(DIMENSIONAL_PHASE) && !e.getItemStack().is(net.minecraft.world.item.Items.POTION)) line = null;
            if (line != null) e.getToolTip().add(net.minecraft.network.chat.Component.translatable(line).withStyle(net.minecraft.ChatFormatting.GRAY));
        });
        NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent e) -> {
            var b = e.getBuilder();
            b.addMix(Potions.AWKWARD, Items.CHORUS_FRUIT, SHIFTING);
            b.addMix(SHIFTING, ModItems.VOID_TEARS_BOTTLE.get(), DIMENSIONAL_PHASE);
            b.addMix(Potions.AWKWARD, ModItems.STABILISED_CHORUS_FRUIT.get(), SHIFTING_ANCHORED);
            // The End's own Regeneration (no Ghast Tears out here): an Awkward Potion and a Pulse Pod from a Heart Tree.
            b.addMix(Potions.AWKWARD, ModUnder.PULSE_POD_ITEM.get(), Potions.REGENERATION);
            b.addMix(SHIFTING_ANCHORED, ModItems.VOID_TEARS_BOTTLE.get(), PHASE_ANCHORED);
            b.addMix(PHASE_ANCHORED, Items.DRAGON_BREATH, PHASE_CHARGED);
            b.addMix(PHASE_CHARGED, io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get(), SPATIAL_ANCHORING);
            b.addMix(PHASE_CHARGED, io.github.rowena151.endoverhaul.registry.ModFirst.SEALED_FIRST_LIQUID.get(), SPATIAL_ANCHORING);
            // Awkward + Phantom Membrane stays vanilla's Slow Falling; a second membrane gives the wings.
            b.addMix(Potions.SLOW_FALLING, Items.PHANTOM_MEMBRANE, POTION_OF_ASCENT);
            b.addMix(Potions.LONG_SLOW_FALLING, Items.PHANTOM_MEMBRANE, POTION_OF_ASCENT);
            b.addMix(POTION_OF_ASCENT, Items.SUGAR, ASCENT_HALF);
            b.addMix(POTION_OF_ASCENT, Items.GLOWSTONE_DUST, ASCENT_DOUBLE);
            b.addMix(POTION_OF_ASCENT, Items.AMETHYST_SHARD, ASCENT_TRIPLE);
            b.addMix(ASCENT_TRIPLE, ModCoral.CORAL_DUST.get(), ASCENT_CORAL);
            var crystal = ModShelf.SHELF_CRYSTAL_ITEM.get();
            b.addMix(Potions.LEAPING, crystal, POTION_DRIFTING);
            b.addMix(Potions.LONG_LEAPING, crystal, LONG_DRIFTING);
            b.addMix(Potions.STRONG_LEAPING, crystal, STRONG_DRIFTING);
            b.addMix(POTION_DRIFTING, Items.REDSTONE, LONG_DRIFTING);
            b.addMix(POTION_DRIFTING, Items.GLOWSTONE_DUST, STRONG_DRIFTING);
            b.addMix(POTION_DRIFTING, Items.FERMENTED_SPIDER_EYE, POTION_WEIGHT);
            b.addMix(LONG_DRIFTING, Items.FERMENTED_SPIDER_EYE, LONG_WEIGHT);
            b.addMix(STRONG_DRIFTING, Items.FERMENTED_SPIDER_EYE, STRONG_WEIGHT);
            b.addMix(POTION_WEIGHT, Items.REDSTONE, LONG_WEIGHT);
            b.addMix(Potions.AWKWARD, ModPinstone.PINSTONE.get().asItem(), PINNING);
            b.addMix(PINNING, Items.REDSTONE, LONG_PINNING);
            b.addMix(POTION_WEIGHT, Items.GLOWSTONE_DUST, STRONG_WEIGHT);
        });
    }
}
