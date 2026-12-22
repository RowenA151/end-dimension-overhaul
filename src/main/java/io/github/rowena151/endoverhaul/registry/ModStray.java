package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.stray.StrayDoorBlock;
import io.github.rowena151.endoverhaul.stray.StrayHalls;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Strayed Halls (docs/21): doorways in the cave biomes, and between the platforms behind them. */
public final class ModStray {
    private ModStray() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);

    /** A doorway of a Strayed Hall. Unbreakable; players only. */
    public static final DeferredBlock<StrayDoorBlock> STRAY_DOOR = BLOCKS.register("stray_door",
            () -> new StrayDoorBlock(BlockBehaviour.Properties.of().noCollission().strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.GLASS).lightLevel(s -> StrayHallConfig.doorLight()).pushReaction(PushReaction.BLOCK)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        StrayHalls.register();
    }
}
