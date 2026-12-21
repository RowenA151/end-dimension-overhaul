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
            () -> AttachmentType.builder(() -> new ChunkLife(0, 0, 0, 0, -1, 0)).serialize(ChunkLife.CODEC).build());

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        io.github.rowena151.endoverhaul.life.LifeCatchup.register();
    }
}
