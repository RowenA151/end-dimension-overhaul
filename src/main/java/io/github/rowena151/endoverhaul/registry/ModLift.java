package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lift.EndRodColumns;
import io.github.rowena151.endoverhaul.lift.LiftPadBlock;
import io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Gravity Lift (general list): the Lift Pad, and End Rod light columns. */
public final class ModLift {
    private ModLift() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<LiftPadBlock> LIFT_PAD = BLOCKS.register("lift_pad",
            () -> new LiftPadBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(25.0F, 1200.0F).sound(ModSounds.LIFT_PAD)
                    .lightLevel(s -> s.getValue(LiftPadBlock.POWERED) ? 12 : 4).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> LIFT_PAD_ITEM = ITEMS.registerSimpleBlockItem(LIFT_PAD);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LiftPadBlockEntity>> LIFT_PAD_BE = BLOCK_ENTITIES.register("lift_pad",
            () -> BlockEntityType.Builder.of(LiftPadBlockEntity::new, LIFT_PAD.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        EndRodColumns.register();
        io.github.rowena151.endoverhaul.lift.EndRodUses.register();
    }
}
