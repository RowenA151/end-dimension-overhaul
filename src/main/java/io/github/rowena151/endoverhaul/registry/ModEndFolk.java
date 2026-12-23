package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.endfolk.EndFolk;
import io.github.rowena151.endoverhaul.endfolk.HurledBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What vanilla's Endermen and Shulkers do more in the End (Rowen 2026-12-23): {@code endfolk/}. */
public final class ModEndFolk {
    private ModEndFolk() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<HurledBlock>> HURLED_BLOCK = ENTITIES.register("hurled_block",
            () -> EntityType.Builder.<HurledBlock>of(HurledBlock::new, MobCategory.MISC).sized(0.8F, 0.8F).clientTrackingRange(6).updateInterval(2).build("hurled_block"));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    /** The Shellless Shulker mending in a Shulker's shell, as saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> LODGER =
            ATTACHMENTS.register("shell_lodger", () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).build());

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ATTACHMENTS.register(bus);
        EndFolk.register(bus);
    }
}
