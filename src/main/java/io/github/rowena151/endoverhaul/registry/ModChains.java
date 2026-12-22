package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chain.ChainAnchorBlock;
import io.github.rowena151.endoverhaul.chain.ChainShot;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The drawn chain shot and the Chain Anchor (change plan Dec 21, dragon track). No items: both are the fight's. */
public final class ModChains {
    private ModChains() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ChainShot>> CHAIN_SHOT = ENTITIES.register("chain_shot",
            () -> EntityType.Builder.<ChainShot>of(ChainShot::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(10)
                    .updateInterval(1).noSave().noSummon().build("chain_shot"));

    public static final DeferredBlock<ChainAnchorBlock> CHAIN_ANCHOR = BLOCKS.register("chain_anchor",
            () -> new ChainAnchorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable()
                    .sound(SoundType.CHAIN).lightLevel(s -> s.getValue(ChainAnchorBlock.CHARGED) ? 9 : 3).pushReaction(PushReaction.BLOCK)));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        io.github.rowena151.endoverhaul.chain.ChainWard.register();
    }
}
