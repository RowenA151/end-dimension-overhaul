package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.enhance.AdriftEffect;
import io.github.rowena151.endoverhaul.enhance.BreathHornItem;
import io.github.rowena151.endoverhaul.enhance.Charge;
import io.github.rowena151.endoverhaul.enhance.EnhanceNet;
import io.github.rowena151.endoverhaul.enhance.EnhanceRecipe;
import io.github.rowena151.endoverhaul.enhance.EnhanceSetup;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.enhance.Shot;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Enhancements (Rowen, 2026-12-23): put on any gear at a smithing table with one charged material, and the Breath Horn. */
public final class ModEnhance {
    private ModEnhance() {}

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EndOverhaul.MODID);
    /** What is on a piece of gear. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Enhancements>> ENHANCEMENTS =
            COMPONENTS.registerComponentType("enhancements", b -> b.persistent(Enhancements.CODEC).networkSynchronized(Enhancements.STREAM_CODEC));
    /** On a material a creature has charged. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> CHARGED =
            COMPONENTS.registerComponentType("charged", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    /** Breaths left in a Breath Horn. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BREATHS =
            COMPONENTS.registerComponentType("breaths", b -> b.persistent(net.minecraft.util.ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredItem<BreathHornItem> BREATH_HORN = ITEMS.register("breath_horn", () -> new BreathHornItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EndOverhaul.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EnhanceRecipe>> RECIPE = SERIALIZERS.register("enhancement", EnhanceRecipe.Serializer::new);

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Shot>> SHOT = ATTACHMENTS.register("shot",
            () -> AttachmentType.builder(() -> Shot.NONE).serialize(Shot.CODEC).sync(Shot.STREAM_CODEC).build());
    /** A creature at work on a material somebody gave it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Charge>> CHARGE = ATTACHMENTS.register("charging",
            () -> AttachmentType.builder(() -> Charge.NONE).serialize(Charge.CODEC).sync(Charge.STREAM_CODEC).build());
    /** Gear that stays with a player who died, until they are back. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<ItemStack>>> KEPT = ATTACHMENTS.register("kept_gear",
            () -> AttachmentType.<List<ItemStack>>builder(() -> List.of()).serialize(ItemStack.CODEC.listOf()).copyOnDeath().build());

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EndOverhaul.MODID);
    public static final DeferredHolder<MobEffect, MobEffect> ADRIFT = EFFECTS.register("adrift", AdriftEffect::new);

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        SERIALIZERS.register(bus);
        ATTACHMENTS.register(bus);
        EFFECTS.register(bus);
        EnhanceNet.register(bus);
        EnhanceSetup.register();
    }
}
