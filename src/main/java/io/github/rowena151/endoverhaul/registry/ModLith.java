package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Lith (bestiary sphere 2): the living island that ferries riders along its lane between Wastes islands. */
public final class ModLith {
    private ModLith() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    /** End stone rubbed smooth: dragon-proof and spawn-proof; four around a Lodestone make a Lith Mooring. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.lith.WornEndStoneBlock> WORN_END_STONE =
            BLOCKS.register("worn_end_stone", () -> new io.github.rowena151.endoverhaul.lith.WornEndStoneBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.END_STONE)));
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> WORN_END_STONE_ITEM =
            ITEMS.registerSimpleBlockItem(WORN_END_STONE);

    /** No spawn egg: a Lith only exists as the view of a lane (LithLanes), which /endoverhaul lith makes. */
    public static final DeferredHolder<EntityType<?>, EntityType<Lith>> LITH = ENTITIES.register("lith",
            () -> EntityType.Builder.of(Lith::new, MobCategory.MISC).sized(5.0F, 2.0F).fireImmune().clientTrackingRange(10)
                    .updateInterval(1).build("lith"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.BUILDING_BLOCKS) e.accept(WORN_END_STONE_ITEM.get());
        });
        var bus2 = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onPlace);
        // Last, so a claim mod that cancels the break leaves the Mooring known.
        bus2.addListener(net.neoforged.bus.api.EventPriority.LOWEST, io.github.rowena151.endoverhaul.lith.LithMoorings::onBreak);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onLevelTick);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onGameEvent);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onSpawnCheck);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onPositionCheck);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(LITH.get(), Lith.createAttributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LithManager::onLevelTick);
    }
}
