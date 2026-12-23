package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.PreySpawner;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The prey the First hunt (2026-12-17): the Scutter (Wastes), the Chorus Moth (Grove) and the Shardmole (Crystal Shelf). */
public final class ModPrey {
    private ModPrey() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Scutter>> SCUTTER = ENTITIES.register("scutter",
            () -> EntityType.Builder.of(Scutter::new, MobCategory.CREATURE).sized(0.6F, 0.4F).eyeHeight(0.25F).clientTrackingRange(8).build("scutter"));
    public static final DeferredHolder<EntityType<?>, EntityType<ChorusMoth>> CHORUS_MOTH = ENTITIES.register("chorus_moth",
            () -> EntityType.Builder.of(ChorusMoth::new, MobCategory.AMBIENT).sized(0.5F, 0.4F).eyeHeight(0.25F).clientTrackingRange(8).build("chorus_moth"));
    public static final DeferredHolder<EntityType<?>, EntityType<Shardmole>> SHARDMOLE = ENTITIES.register("shardmole",
            () -> EntityType.Builder.of(Shardmole::new, MobCategory.CREATURE).sized(0.6F, 0.5F).eyeHeight(0.35F).clientTrackingRange(8).build("shardmole"));

    /** The Chorus Moth's drop: a bone meal that grows chorus flowers too. */
    public static final DeferredItem<io.github.rowena151.endoverhaul.prey.MothDustItem> MOTH_DUST = ITEMS.register("moth_dust",
            () -> new io.github.rowena151.endoverhaul.prey.MothDustItem(new Item.Properties()));

    /** Nine Moth Dust pressed: hung over a farm it sifts down and grows what is below, until it is gone. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.prey.DustCakeBlock> DUST_CAKE = BLOCKS.register("dust_cake",
            () -> new io.github.rowena151.endoverhaul.prey.DustCakeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.4F).sound(ModSounds.FEN_ASH)
                    .noOcclusion().isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredItem<BlockItem> DUST_CAKE_ITEM = ITEMS.register("dust_cake", () -> new TooltipBlockItem(DUST_CAKE.get(), new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> SCUTTER_SPAWN_EGG = egg("scutter", SCUTTER, 0xD9D49C, 0x6B4F86);
    public static final DeferredItem<DeferredSpawnEggItem> CHORUS_MOTH_SPAWN_EGG = egg("chorus_moth", CHORUS_MOTH, 0x5C3C82, 0xE7DFF0);
    public static final DeferredItem<DeferredSpawnEggItem> SHARDMOLE_SPAWN_EGG = egg("shardmole", SHARDMOLE, 0x3A3248, 0xA0D6DE);

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + name + "_spawn_egg").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(io.github.rowena151.endoverhaul.prey.MothDustItem::registerDispensing));
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(SCUTTER.get(), Scutter.createAttributes().build());
            e.put(CHORUS_MOTH.get(), ChorusMoth.createAttributes().build());
            e.put(SHARDMOLE.get(), Shardmole.createAttributes().build());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PreySpawner::onLevelTick);
    }
}
