package io.github.rowena151.endoverhaul.relay;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The Relay panel beside the ender chest's screen (Rowen, 2026-12-15: "The ender chest will need a new UI with the
 * chest and a relay portion to the right where you can extract from the relay"). The ender chest keeps its 27 slots;
 * the panel lists the player's own Relay store by kind. Click an entry to take a stack onto the cursor (shift: into the
 * pack); click with an item on the cursor to store it. A deliberate exception to "never a GUI": it rides on vanilla's
 * own ender chest screen and adds none of its own. The server checks every click against the open menu.
 */
public final class RelayView {
    private RelayView() {}

    /** The store as the client sees it, with its cap. */
    public record State(List<RelayStore.Entry> entries, long cap) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(EndOverhaul.id("relay_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                RelayStore.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), State::entries, ByteBufCodecs.VAR_LONG, State::cap, State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * A click on the panel: the kind clicked (empty for the panel's empty part; the server finds it by kind, never by
     * position, so a store that changed since the panel was drawn can't hand out another kind), whether shift was held,
     * and the menu it was in.
     */
    public record Click(int containerId, ItemStack kind, boolean shift) implements CustomPacketPayload {
        public static final Type<Click> TYPE = new Type<>(EndOverhaul.id("relay_click"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Click> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Click::containerId, ItemStack.OPTIONAL_STREAM_CODEC, Click::kind, ByteBufCodecs.BOOL, Click::shift, Click::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** How full the player's own store is ({@link RelayFill}), for every Relay that player sees; sent whenever it changes. */
    public record Fill(int fill) implements CustomPacketPayload {
        public static final Type<Fill> TYPE = new Type<>(EndOverhaul.id("relay_fill"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fill> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Fill::fill, Fill::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client side: how full this player's own store is. */
    public static volatile int clientFill;

    /** Server side: the fill each player was last sent (by player object, so a respawn or a new login is sent again). */
    private static final Map<ServerPlayer, Integer> SENT = new WeakHashMap<>();
    /** Ticks between checks for changes that no click announced (the Ender Bundle, the panel, a config change). */
    private static final int FILL_EVERY = 10;

    /** Client side: the last store the server sent (read by the panel). */
    public static volatile State clientState = new State(List.of(), 0);

    /** Client side: forget the last store (on leaving a world or server). */
    public static void clearClient() {
        clientState = new State(List.of(), 0);
        clientFill = 0;
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(State.TYPE, State.STREAM_CODEC, (payload, ctx) -> clientState = payload)
                .playToClient(Fill.TYPE, Fill.STREAM_CODEC, (payload, ctx) -> clientFill = payload.fill())
                .playToServer(Click.TYPE, Click.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer p) click(p, payload);
                })));
        NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Open e) -> {
            if (e.getEntity() instanceof ServerPlayer p && enderChestOpen(p)) send(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % FILL_EVERY == 0) sendFill(p);
        });
    }

    /** Whether {@code p} has their ender chest's screen open. */
    public static boolean enderChestOpen(Player p) {
        return p.containerMenu instanceof ChestMenu cm && cm.getContainer() == p.getEnderChestInventory();
    }

    /** After the player's store changed: refresh what their Relays show, and the panel if their ender chest is open. */
    public static void resend(Player p) {
        if (!(p instanceof ServerPlayer sp) || p instanceof FakePlayer) return; // a machine's player has no client to tell
        sendFill(sp);
        if (enderChestOpen(sp)) send(sp);
    }

    /** How full the player's own store is, as every Relay outside a shared one's reach shows it to them ({@link RelayFill}). */
    public static int fillOf(Player p) {
        return RelayFill.of(EnderRelays.personal(p).total(), EndOverhaulConfig.relayPersonalItems());
    }

    /** Tells the player's client how full their own store is, if that changed. */
    private static void sendFill(ServerPlayer p) {
        int fill = fillOf(p);
        Integer sent = SENT.get(p);
        if (sent != null && sent == fill || p.connection == null || !p.connection.hasChannel(Fill.TYPE)) return;
        SENT.put(p, fill);
        PacketDistributor.sendToPlayer(p, new Fill(fill));
    }

    private static void send(ServerPlayer p) {
        if (p.connection == null || !p.connection.hasChannel(State.TYPE)) return;
        PacketDistributor.sendToPlayer(p, new State(EnderRelays.personal(p).entries(), EndOverhaulConfig.relayPersonalItems()));
    }

    /** A panel click, checked against the menu the player really has open. */
    public static void click(ServerPlayer p, Click c) {
        if (p.containerMenu.containerId != c.containerId() || !enderChestOpen(p) || p.isSpectator()) return;
        RelayStore s = EnderRelays.personal(p);
        var menu = p.containerMenu;
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            ItemStack in = carried.copy();
            int moved = s.deposit(in, EndOverhaulConfig.relayPersonalItems());
            if (moved > 0) {
                menu.setCarried(in);
                p.level().playSound(null, p.blockPosition(), ModSounds.ENDER_RELAY_CLOSE.get(), SoundSource.PLAYERS, 0.8F, 1.15F);
            }
        } else {
            if (c.kind().isEmpty()) return;
            ItemStack out = s.take(s.indexOf(c.kind()));
            if (out.isEmpty()) return;
            if (c.shift()) {
                // A creative pack's add() voids what does not fit: hand over only what there is room for.
                if (p.hasInfiniteMaterials()) {
                    int room = roomFor(p, out);
                    if (room <= 0) {
                        s.giveBack(out);
                        return;
                    }
                    if (room < out.getCount()) s.giveBack(out.split(out.getCount() - room));
                }
                p.getInventory().add(out);
                s.giveBack(out);
            } else menu.setCarried(out);
            p.level().playSound(null, p.blockPosition(), ModSounds.ENDER_RELAY_OPEN.get(), SoundSource.PLAYERS, 0.8F, 1.15F);
        }
        menu.broadcastChanges();
        send(p);
    }

    /** How many of {@code stack} the player's main inventory and hotbar can take. */
    static int roomFor(Player p, ItemStack stack) {
        int room = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack in = inv.items.get(i);
            if (in.isEmpty()) room += stack.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(in, stack)) room += Math.max(0, in.getMaxStackSize() - in.getCount());
        }
        return room;
    }
}
