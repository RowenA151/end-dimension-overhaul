package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import io.github.rowena151.endoverhaul.travel.LatticeTrip;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The Lattice (docs/07): its dimension, a traveller's trip, and the attachments travel shares (star lock, drift owner). */
public final class ModLattice {
    private ModLattice() {}

    public static final ResourceKey<Level> LATTICE = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "lattice"));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LatticeTrip>> TRIP = ATTACHMENTS.register("lattice_trip",
            () -> AttachmentType.builder(() -> LatticeTrip.NONE).serialize(LatticeTrip.CODEC).build());

    /** The star a player aimed at through a First-sight spyglass: their travel target (sky.StarLock). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<io.github.rowena151.endoverhaul.sky.StarLock>> STAR_LOCK = ATTACHMENTS.register("star_lock",
            () -> AttachmentType.builder(() -> io.github.rowena151.endoverhaul.sky.StarLock.NONE).serialize(io.github.rowena151.endoverhaul.sky.StarLock.CODEC).build());

    /** The Fixed Stars a player has touched: the Lattice shows them from any distance. Kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<io.github.rowena151.endoverhaul.skylayer.KnownStars>> KNOWN_STARS = ATTACHMENTS.register("known_stars",
            () -> AttachmentType.builder(() -> io.github.rowena151.endoverhaul.skylayer.KnownStars.NONE)
                    .serialize(io.github.rowena151.endoverhaul.skylayer.KnownStars.CODEC).copyOnDeath().build());

    /** The First wells a player has stood at: where a well may carry them (docs/07). Kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<io.github.rowena151.endoverhaul.first.KnownWells>> KNOWN_WELLS = ATTACHMENTS.register("known_wells",
            () -> AttachmentType.builder(() -> io.github.rowena151.endoverhaul.first.KnownWells.NONE)
                    .serialize(io.github.rowena151.endoverhaul.first.KnownWells.CODEC).copyOnDeath().build());

    /** Who threw a Drifting Ender Eye, so it comes back to them when its flight ends. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.UUID>> DRIFT_OWNER = ATTACHMENTS.register("drift_owner",
            () -> AttachmentType.builder(() -> new java.util.UUID(0L, 0L)).serialize(net.minecraft.core.UUIDUtil.CODEC).build());

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> e.registrar("4").optional() // 4: Fixed Stars; 3: LatticeView carries the aimed figure's link count (2: passing wells and the glimpse, w5 B)
                .playToClient(io.github.rowena151.endoverhaul.travel.LatticeView.TYPE, io.github.rowena151.endoverhaul.travel.LatticeView.STREAM_CODEC,
                        (v, ctx) -> io.github.rowena151.endoverhaul.travel.LatticeView.receive(v, ctx.player().level().getGameTime())));
        LatticeTravel.register();
        io.github.rowena151.endoverhaul.travel.BeenThere.register(); // teleports go only where you have been (2026-12-30)
        io.github.rowena151.endoverhaul.first.WellSink.register(); // into the well (2026-12-20)
    }
}
