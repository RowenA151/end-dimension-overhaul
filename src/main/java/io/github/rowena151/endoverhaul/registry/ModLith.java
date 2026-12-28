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

    /** A Lith is the view of a lane (LithLanes); one from the egg or /summon makes a short lane of its own. */
    public static final DeferredHolder<EntityType<?>, EntityType<Lith>> LITH = ENTITIES.register("lith",
            () -> EntityType.Builder.of(Lith::new, MobCategory.MISC).sized(5.0F, 2.0F).fireImmune().clientTrackingRange(10)
                    .updateInterval(1).build("lith"));

    /** End stone pale with crying-obsidian seams. In the mod's own tab only (it lists every mod item). */
    public static final net.neoforged.neoforge.registries.DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LITH_SPAWN_EGG =
            ITEMS.register("lith_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(LITH, 0xDCDEA0, 0x6B2FA8,
                    new net.minecraft.world.item.Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                        net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.lith_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        var bus2 = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onPlace);
        // Last, so a claim mod that cancels the break leaves the Mooring known.
        bus2.addListener(net.neoforged.bus.api.EventPriority.LOWEST, io.github.rowena151.endoverhaul.lith.LithMoorings::onBreak);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onLevelTick);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onUse);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onGameEvent);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onSpawnCheck);
        bus2.addListener(io.github.rowena151.endoverhaul.lith.LithMoorings::onPositionCheck);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(LITH.get(), Lith.createAttributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LithManager::onLevelTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LithManager::onLogout);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(LithManager::onStopping);
    }
}
