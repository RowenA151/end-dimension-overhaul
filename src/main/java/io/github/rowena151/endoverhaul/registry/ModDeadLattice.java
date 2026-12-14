package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.DeadPortalBlock;
import io.github.rowena151.endoverhaul.deadlattice.PocketEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The Dead Lattice (docs/07): cold pockets of the First's geometry. */
public final class ModDeadLattice {
    private ModDeadLattice() {}

    public static final ResourceKey<Level> DEAD_LATTICE = ResourceKey.create(Registries.DIMENSION, EndOverhaul.id("dead_lattice"));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    /** The cold doorway at each end of a pocket. Unbreakable; players only. */
    public static final DeferredBlock<DeadPortalBlock> DEAD_PORTAL = BLOCKS.register("dead_portal",
            () -> new DeadPortalBlock(BlockBehaviour.Properties.of().noCollission().strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.GLASS).lightLevel(s -> 3).pushReaction(PushReaction.BLOCK)));

    /** Where a player stood when they last went into a pocket: the way out if a door has nowhere to go, and a potion's basis. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PocketEntry>> ENTRY = ATTACHMENTS.register("pocket_entry",
            () -> AttachmentType.builder(() -> PocketEntry.NONE).serialize(PocketEntry.CODEC).copyOnDeath().build());

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ATTACHMENTS.register(bus);
    }
}
