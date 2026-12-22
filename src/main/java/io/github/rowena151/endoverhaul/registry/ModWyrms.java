package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadows;
import io.github.rowena151.endoverhaul.entity.WyrmSpawner;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wyrms and their shadows (bestiary sphere 3). */
public final class ModWyrms {
    private ModWyrms() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Wyrm>> WYRM = ENTITIES.register("wyrm",
            () -> EntityType.Builder.of(Wyrm::new, MobCategory.AMBIENT).sized(1.8F, 0.9F).eyeHeight(0.5F).clientTrackingRange(10).build("wyrm"));

    /** A Wyrm's shadow: a phantom with its own type, so clients draw it as one. */
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.rowena151.endoverhaul.entity.WyrmShadow>> WYRM_SHADOW = ENTITIES.register("wyrm_shadow",
            () -> EntityType.Builder.of(io.github.rowena151.endoverhaul.entity.WyrmShadow::new, MobCategory.MONSTER).sized(0.9F, 0.5F)
                    .eyeHeight(0.175F).passengerAttachments(0.3375F).ridingOffset(-0.125F).clientTrackingRange(8).build("wyrm_shadow"));

    public static final DeferredItem<DeferredSpawnEggItem> WYRM_SPAWN_EGG = ITEMS.register("wyrm_spawn_egg",
            () -> new DeferredSpawnEggItem(WYRM, 0x1B1426, 0x7B4FA8, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.wyrm_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    /** The Wyrm Shadow's egg (T22a: every creature a player meets has one). */
    public static final DeferredItem<DeferredSpawnEggItem> WYRM_SHADOW_SPAWN_EGG = ITEMS.register("wyrm_shadow_spawn_egg",
            () -> new DeferredSpawnEggItem(WYRM_SHADOW, 0x120C20, 0x9B6BD8, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.wyrm_shadow_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    /** Laid by Wyrms in a large chorus tree's crown; breaking it gives nothing, Silk Touch moves it (its loot table). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.entity.WyrmEggBlock> WYRM_EGG = BLOCKS.register("wyrm_egg",
            () -> new io.github.rowena151.endoverhaul.entity.WyrmEggBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE).strength(0.5F).sound(net.minecraft.world.level.block.SoundType.METAL)
                    .noOcclusion().lightLevel(s -> 4).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> WYRM_EGG_ITEM = ITEMS.register("wyrm_egg",
            () -> new net.minecraft.world.item.BlockItem(WYRM_EGG.get(), new Item.Properties().stacksTo(1)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(10).saturationModifier(1.0F).build())) { // a good food (change plan Dec 20): eaten in the air, set down on a block
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.wyrm_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(WYRM.get(), Wyrm.createAttributes().build()));
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(WYRM_SHADOW.get(), net.minecraft.world.entity.monster.Monster.createMonsterAttributes().build()));
        NeoForge.EVENT_BUS.addListener(WyrmSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(WyrmShadows::onLevelTick);
        NeoForge.EVENT_BUS.addListener(WyrmShadows::onDrops);
    }
}
