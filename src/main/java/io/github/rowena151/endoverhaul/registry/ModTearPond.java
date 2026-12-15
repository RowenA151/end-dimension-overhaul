package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.pond.TearPondSpawner;
import io.github.rowena151.endoverhaul.pond.VoidFroglightBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The void-tear pools' pair (bestiary sphere 2): the Tear Frog, the Tear Cube it eats, and the three Void Froglights it leaves. */
public final class ModTearPond {
    private ModTearPond() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<SensorType<?>> SENSORS = DeferredRegister.create(Registries.SENSOR_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TearFrog>> TEAR_FROG = ENTITIES.register("tear_frog",
            () -> EntityType.Builder.of(TearFrog::new, MobCategory.CREATURE).sized(0.5F, 0.5F).clientTrackingRange(10).build("tear_frog"));
    public static final DeferredHolder<EntityType<?>, EntityType<TearCube>> TEAR_CUBE = ENTITIES.register("tear_cube",
            () -> EntityType.Builder.<TearCube>of(TearCube::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F)
                    .spawnDimensionsScale(4.0F).clientTrackingRange(10).build("tear_cube"));

    /** A Tear Frog follows whoever holds Chorus Fruit, its breeding food (a vanilla frog's sensor follows slime balls). */
    public static final DeferredHolder<SensorType<?>, SensorType<TemptingSensor>> TEAR_FROG_TEMPTATIONS = SENSORS.register("tear_frog_temptations",
            () -> new SensorType<>(() -> new TemptingSensor(s -> s.is(Items.CHORUS_FRUIT))));

    public static final DeferredBlock<VoidFroglightBlock> VIOLET_FROGLIGHT = froglight("violet_void_froglight", MapColor.COLOR_PURPLE);
    public static final DeferredBlock<VoidFroglightBlock> TEAL_FROGLIGHT = froglight("teal_void_froglight", MapColor.COLOR_CYAN);
    public static final DeferredBlock<VoidFroglightBlock> PALE_FROGLIGHT = froglight("pale_void_froglight", MapColor.COLOR_LIGHT_GRAY);
    public static final DeferredItem<BlockItem> VIOLET_FROGLIGHT_ITEM = ITEMS.registerSimpleBlockItem(VIOLET_FROGLIGHT);
    public static final DeferredItem<BlockItem> TEAL_FROGLIGHT_ITEM = ITEMS.registerSimpleBlockItem(TEAL_FROGLIGHT);
    public static final DeferredItem<BlockItem> PALE_FROGLIGHT_ITEM = ITEMS.registerSimpleBlockItem(PALE_FROGLIGHT);

    public static final DeferredItem<DeferredSpawnEggItem> TEAR_FROG_SPAWN_EGG = egg("tear_frog_spawn_egg", TEAR_FROG, 0x141020, 0x3CD6C2);
    public static final DeferredItem<DeferredSpawnEggItem> TEAR_CUBE_SPAWN_EGG = egg("tear_cube_spawn_egg", TEAR_CUBE, 0x2A104A, 0x06020C);

    private static DeferredBlock<VoidFroglightBlock> froglight(String id, MapColor colour) {
        return BLOCKS.register(id, () -> new VoidFroglightBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OCHRE_FROGLIGHT).mapColor(colour)));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String id, DeferredHolder<EntityType<?>, ? extends EntityType<? extends net.minecraft.world.entity.Mob>> type, int base, int spots) {
        return ITEMS.register(id, () -> new DeferredSpawnEggItem(type, base, spots, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + id).withStyle(ChatFormatting.GRAY));
            }
        });
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        SENSORS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(TEAR_FROG.get(), TearFrog.createAttributes().build());
            e.put(TEAR_CUBE.get(), Monster.createMonsterAttributes().build());
        });
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                e.accept(TEAR_FROG_SPAWN_EGG.get());
                e.accept(TEAR_CUBE_SPAWN_EGG.get());
            }
            if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS || e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
                e.accept(VIOLET_FROGLIGHT_ITEM.get());
                e.accept(TEAL_FROGLIGHT_ITEM.get());
                e.accept(PALE_FROGLIGHT_ITEM.get());
            }
        });
        NeoForge.EVENT_BUS.addListener(TearPondSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(TearCube::onSplit);
    }
}
