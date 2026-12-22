package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.stilled.StilledEvents;
import io.github.rowena151.endoverhaul.wick.Wick;
import io.github.rowena151.endoverhaul.wick.WickGlowBlock;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Those the dragons keep in the End Cities (docs/12): the Stilled, the Wick and the Yoked. */
public final class ModCityFolk {
    private ModCityFolk() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);

    // MISC: never spawned naturally; the city's rooms place them (city/CityFolk).
    public static final DeferredHolder<EntityType<?>, EntityType<Stilled>> STILLED = ENTITIES.register("stilled",
            () -> EntityType.Builder.of(Stilled::new, MobCategory.MISC).sized(0.7F, 2.3F).eyeHeight(1.95F).clientTrackingRange(8).build("stilled"));
    public static final DeferredItem<DeferredSpawnEggItem> STILLED_SPAWN_EGG = ITEMS.register("stilled_spawn_egg",
            () -> egg(STILLED, 0x241F2E, 0xA97CA9, "tooltip.endoverhaul.stilled_spawn_egg"));

    /** What falls off one of the Stilled; it has no egg, being no creature. */
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.rowena151.endoverhaul.stilled.CastOff>> CAST_OFF = ENTITIES.register("stilled_cast_off",
            () -> EntityType.Builder.of(io.github.rowena151.endoverhaul.stilled.CastOff::new, MobCategory.MISC).sized(0.4F, 0.3F).clientTrackingRange(6).noSave().noSummon().fireImmune().build("stilled_cast_off"));

    public static final DeferredHolder<EntityType<?>, EntityType<Wick>> WICK = ENTITIES.register("wick",
            () -> EntityType.Builder.of(Wick::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(8).build("wick"));
    public static final DeferredItem<DeferredSpawnEggItem> WICK_SPAWN_EGG = ITEMS.register("wick_spawn_egg",
            () -> egg(WICK, 0x2C2635, 0xF6E4FF, "tooltip.endoverhaul.wick_spawn_egg"));

    public static final DeferredHolder<EntityType<?>, EntityType<Yoked>> YOKED = ENTITIES.register("yoked",
            () -> EntityType.Builder.of(Yoked::new, MobCategory.MISC).sized(1.7F, 2.1F).eyeHeight(1.4F).clientTrackingRange(8).build("yoked"));
    public static final DeferredItem<DeferredSpawnEggItem> YOKED_SPAWN_EGG = ITEMS.register("yoked_spawn_egg",
            () -> egg(YOKED, 0x1E1A28, 0xC4BCA0, "tooltip.endoverhaul.yoked_spawn_egg"));

    /** The light a Wick stands in; it has no item. */
    public static final DeferredBlock<WickGlowBlock> WICK_GLOW = BLOCKS.register("wick_glow", () -> new WickGlowBlock(BlockBehaviour.Properties.of().replaceable()
            .sound(ModSounds.MOTE_LIGHT).strength(-1.0F, 3600000.8F).noLootTable().noOcclusion().noCollission().pushReaction(PushReaction.DESTROY).lightLevel(s -> s.getValue(WickGlowBlock.LEVEL))));

    private static DeferredSpawnEggItem egg(java.util.function.Supplier<? extends EntityType<? extends net.minecraft.world.entity.Mob>> type, int back, int spots, String tooltip) {
        return new DeferredSpawnEggItem(type, back, spots, new net.minecraft.world.item.Item.Properties()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                    net.minecraft.world.item.TooltipFlag flag) {
                lines.add(net.minecraft.network.chat.Component.translatable(tooltip).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        };
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(STILLED.get(), Stilled.createAttributes().build());
            e.put(WICK.get(), Wick.createAttributes().build());
            e.put(YOKED.get(), Yoked.createAttributes().build());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.city.CityKin::guardLead);
        StilledEvents.register();
    }
}
