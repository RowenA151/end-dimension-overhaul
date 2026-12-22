package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.life.ChunkLife;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Life catch-up (Dec 21): the life a chunk shows, saved with the chunk. */
public final class ModLife {
    private ModLife() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    /** The life a chunk's blocks show ({@link ChunkLife}); absent on a chunk never checked (it shows what world gen laid). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChunkLife>> CHUNK_LIFE = ATTACHMENTS.register("chunk_life",
            () -> AttachmentType.builder(() -> new ChunkLife(0, 0, 0, 0, -1)).serialize(ChunkLife.CODEC).build());

    /** Where a chunk's moss crumbled to End Stone, so it can come back with the life (2026-12-22). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<io.github.rowena151.endoverhaul.life.Crumbled>> CRUMBLED = ATTACHMENTS.register("crumbled",
            () -> AttachmentType.builder(() -> new io.github.rowena151.endoverhaul.life.Crumbled()).serialize(io.github.rowena151.endoverhaul.life.Crumbled.CODEC).build());

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        io.github.rowena151.endoverhaul.life.LifeCatchup.register();
    }
}
