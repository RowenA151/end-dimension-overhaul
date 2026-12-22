package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.overcharge.Charge;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** End gear progression (2026-12-15): Overcharge at spent Void Altars, and the End enchantments Homing and Pinning. */
public final class ModOvercharge {
    private ModOvercharge() {}

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EndOverhaul.MODID);
    /** An Overcharged item's charge. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Charge>> CHARGE =
            COMPONENTS.registerComponentType("overcharge", b -> b.persistent(Charge.CODEC).networkSynchronized(Charge.STREAM_CODEC));

    /** A food or potion overcharged with a Golden Chorus Fruit (T16): one time, used up with the item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.util.Unit>> OVERCHARGED =
            COMPONENTS.registerComponentType("overcharged", b -> b.persistent(net.minecraft.util.Unit.CODEC)
                    .networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)));

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    /** Eight gold ingots round a chorus fruit: a controlled blink and Absorption, or one food or potion overcharged. */
    public static final net.neoforged.neoforge.registries.DeferredItem<io.github.rowena151.endoverhaul.item.GoldenChorusFruitItem> GOLDEN_CHORUS_FRUIT =
            ITEMS.register("golden_chorus_fruit", () -> new io.github.rowena151.endoverhaul.item.GoldenChorusFruitItem(new net.minecraft.world.item.Item.Properties()
                    .rarity(net.minecraft.world.item.Rarity.RARE)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible().build())));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    /** The id of the one charge a player holds now (0: none). Kept through death, like the item. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> CHARGE_ID = ATTACHMENTS.register("overcharge_id",
            () -> AttachmentType.builder(() -> 0L).serialize(com.mojang.serialization.Codec.LONG).copyOnDeath().build());

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EndOverhaul.MODID);
    /** Pinned (the Pinning enchantment): no teleporting while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> PINNED = EFFECTS.register("pinned",
            () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.HARMFUL, 0x6B3FA0) {
                @Override // not at registration: the particle isn't there yet
                public net.minecraft.core.particles.ParticleOptions createParticleOptions(net.minecraft.world.effect.MobEffectInstance effect) {
                    return ModWeather.PINNED_SPARK.get();
                }
            });

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        io.github.rowena151.endoverhaul.overcharge.Overcharge.register();
        io.github.rowena151.endoverhaul.overcharge.EndEnchants.register();
        io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.register();
        io.github.rowena151.endoverhaul.overcharge.GoldenChorus.register();
    }
}
