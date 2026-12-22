package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.block.ThresholdPortalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);

    public static final DeferredBlock<ThresholdFrameBlock> THRESHOLD_FRAME = BLOCKS.register("threshold_frame",
            () -> new ThresholdFrameBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.GLASS).lightLevel(s -> 1)
                    .strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<ThresholdPortalBlock> THRESHOLD_PORTAL = BLOCKS.register("threshold_portal",
            () -> new ThresholdPortalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).noCollission()
                    .lightLevel(s -> 15).strength(-1.0F, 3600000.0F).noLootTable().pushReaction(PushReaction.BLOCK)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent e) -> e.modify(BlockEntityType.END_PORTAL, THRESHOLD_PORTAL.get()));
    }
}
