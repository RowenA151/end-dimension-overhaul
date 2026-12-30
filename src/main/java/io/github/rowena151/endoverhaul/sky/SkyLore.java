package io.github.rowena151.endoverhaul.sky;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What players know of the sky lights, kept per world: the names players gave lights (for everyone), and for each
 * player the lights they have scanned (held a First-sight spyglass on) and the places they have visited (its
 * description is known too). A light nobody gave a name has its seeded name (SkyNames). Names are read only through a
 * spyglass carrying First-sight; by eye or through a plain glass the lights have none.
 * <p>
 * Naming: hold a First-sight spyglass on a light with a named Name Tag in the other hand (the off hand, or the main hand when
 * Spyglass Improvements' hotkey put the glass in the off hand). The tag is not used up. Only a player who has been to
 * the light's place (or an operator) may name it, unless {@code sky.renameNeedsVisit} is off.
 */
public final class SkyLore extends SavedData {
    static final String NAME = "endoverhaul_sky_lore";

    private final Map<Long, String> names = new HashMap<>();
    private final Map<UUID, LongSet> scanned = new HashMap<>(), visited = new HashMap<>();

    public static SkyLore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(SkyLore::new, SkyLore::load, null), NAME);
    }

    @Nullable
    public String name(long id) {
        return names.get(id);
    }

    public boolean hasScanned(UUID player, long id) {
        LongSet s = scanned.get(player);
        return s != null && s.contains(id);
    }

    public boolean hasVisited(UUID player, long id) {
        LongSet s = visited.get(player);
        return s != null && s.contains(id);
    }

    /** Whether any player has been to light {@code id}. */
    public boolean visitedByAnyone(long id) {
        for (LongSet s : visited.values()) if (s.contains(id)) return true;
        return false;
    }

    /** Records a visit; true if it was new. */
    public boolean visit(UUID player, long id) {
        boolean added = visited.computeIfAbsent(player, k -> new LongOpenHashSet()).add(id);
        if (added) setDirty();
        return added;
    }

    /** Records a scan; true if it was new. */
    public boolean scan(UUID player, long id) {
        boolean added = scanned.computeIfAbsent(player, k -> new LongOpenHashSet()).add(id);
        if (added) setDirty();
        return added;
    }

    /** Names light {@code id}; an empty name gives it back its seeded name. True if it changed. */
    public boolean rename(long id, String name) {
        String tidy = SkyNames.tidy(name);
        String was = tidy.isEmpty() ? names.remove(id) : names.put(id, tidy);
        boolean changed = tidy.isEmpty() ? was != null : !tidy.equals(was);
        if (changed) setDirty();
        return changed;
    }

    // ---- server: scans from clients, visits each second ----

    /**
     * A player held a First-sight spyglass on light {@code id} (a light the server is showing). The light is locked as
     * their travel target ({@link StarLock}), the scan is recorded, and with a named Name Tag in either hand the light
     * takes the tag's name. {@code hotkey}: the client zooms with Spyglass Improvements' hotkey, raising no item.
     */
    public static void scanned(ServerPlayer p, long id, boolean hotkey) {
        if (!SkySync.showing(id) || !canScan(p, hotkey)) return;
        SkyGraph.Node node = SkySync.node(id);
        // The client says which star it read; the server checks it could have: refused quietly otherwise.
        if (node == null || !skyShown(p) || !inView(p, node, hotkey)) return;
        StarLock.aim(p, node);
        read(p, id);
    }

    /**
     * Whether {@code p} sees the network sky now, as the client decides it (SkyRenderer): in the Overworld (the only
     * sky it is drawn in), the stars out (vanilla's star brightness less rain, over the client's 0.01: by day it draws
     * nothing at all), open sky above the eyes, and neither Blindness nor Darkness. The client's fog checks (a foggy
     * biome, a boss's fog) are client-only and left out.
     */
    public static boolean skyShown(ServerPlayer p) {
        net.minecraft.world.level.Level level = p.level();
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
        if (SkyMath.brightness(SkyMath.starBrightness(level.getTimeOfDay(1.0F)), level.getRainLevel(1.0F)) <= 0.01F) return false;
        if (!level.canSeeSky(net.minecraft.core.BlockPos.containing(p.getEyePosition()))) return false;
        return !p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) && !p.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
    }

    /**
     * Whether {@code node} is within reach of the glass {@code p} reads through ({@link Spyglasses#zoomed}): the
     * Amethyst Spyglass's range ({@code sky.amethystSpyglassRange}) for one, else a spyglass's ({@code sky.spyglassRange});
     * an Amethyst Spyglass held in either hand counts too, as the client's lens has it. Measured as the client measures
     * it: from the player's place times the Overworld-to-End scale, in the light's own kind's halfway units.
     */
    public static boolean inView(ServerPlayer p, SkyGraph.Node node, boolean hotkey) {
        boolean amethyst = Spyglasses.zoomed(p, hotkey).getItem() instanceof io.github.rowena151.endoverhaul.item.AmethystSpyglassItem;
        for (InteractionHand hand : InteractionHand.values())
            amethyst |= p.getItemInHand(hand).getItem() instanceof io.github.rowena151.endoverhaul.item.AmethystSpyglassItem;
        double range = amethyst ? EndOverhaulConfig.skyAmethystRange() : EndOverhaulConfig.skySpyglassRange();
        double scale = SkySync.viewerScale();
        return SkyMath.inRange(node.x(), node.z(), node.kind(), p.getX() * scale, p.getZ() * scale, EndOverhaulConfig.skyHalfway(), range);
    }

    /**
     * Whether the server sees {@code p} reading the sky (T22c): looking through a spyglass that carries First-sight (any
     * item that scopes, as the Amethyst Spyglass and Spyglass Improvements' hotkey do). Without First-sight no glass reads
     * a light's name, so a scan packet from anyone else is dropped (and no Name Tag names a light).
     */
    public static boolean canScan(ServerPlayer p) {
        return canScan(p, false);
    }

    /** As {@link #canScan(ServerPlayer)}, for a client zooming with Spyglass Improvements' hotkey (a worn glass). */
    public static boolean canScan(ServerPlayer p, boolean hotkey) {
        return io.github.rowena151.endoverhaul.enchant.SightGlass.reads(p, hotkey);
    }

    /**
     * Whether {@code p} may give light {@code id} a name (T22c): with {@code sky.renameNeedsVisit} on, only a player
     * who has been to its place (visited it) or an operator; otherwise anyone.
     */
    public boolean mayRename(ServerPlayer p, long id) {
        // With visits off (visitRadius 0) nobody could ever have visited: no visit is asked for then.
        return !EndOverhaulConfig.skyRenameNeedsVisit() || EndOverhaulConfig.skyVisitRadius() <= 0 || hasVisited(p.getUUID(), id) || p.hasPermissions(2);
    }

    /** {@link #scanned} without the check that the light is in the sky (tests). */
    public static void read(ServerPlayer p, long id) {
        SkyLore lore = get(p.server);
        boolean changed = lore.scan(p.getUUID(), id);
        String tag = nameTag(p);
        if (tag != null && !lore.mayRename(p, id)) {
            p.displayClientMessage(Component.translatable("sky.endoverhaul.rename_unvisited").withStyle(ChatFormatting.GRAY), true);
            if (changed) send(p);
        } else if (tag != null && lore.rename(id, tag)) {
            p.displayClientMessage(Component.translatable("sky.endoverhaul.renamed", SkyNames.tidy(tag)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            p.playNotifySound(ModSounds.SKY_STAR.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 0.8F);
            sendAll(p.server);
        } else if (changed) send(p);
    }

    /** The custom name of a Name Tag in either hand, or null. */
    @Nullable
    static String nameTag(ServerPlayer p) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack s = p.getItemInHand(hand);
            if (s.is(Items.NAME_TAG) && s.has(DataComponents.CUSTOM_NAME)) {
                String n = SkyNames.tidy(s.getHoverName().getString());
                if (!n.isEmpty()) return n;
            }
        }
        return null;
    }

    /** Marks every light within {@code sky.visitRadius} blocks of a player (in its own dimension) visited. */
    public static void visits(MinecraftServer server, List<SkyGraph.Placed> placed) {
        double r = EndOverhaulConfig.skyVisitRadius();
        if (r <= 0 || placed.isEmpty()) return;
        SkyLore lore = get(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) continue;
            String dim = p.level().dimension().location().toString();
            boolean changed = false;
            for (SkyGraph.Placed at : placed) {
                if (!at.dimension().equals(dim)) continue;
                double dx = at.x() - p.getX(), dz = at.z() - p.getZ();
                if (dx * dx + dz * dz <= r * r) changed |= lore.visit(p.getUUID(), at.node().id());
            }
            if (changed) send(p);
        }
    }

    // ---- sync ----

    /** What one player knows: every light's player-given name, and the lights they scanned and visited. */
    public record Known(Map<Long, String> names, LongSet scanned, LongSet visited) implements CustomPacketPayload {
        public static final Known EMPTY = new Known(Map.of(), new LongOpenHashSet(), new LongOpenHashSet());
        public static final Type<Known> TYPE = new Type<>(EndOverhaul.id("sky_known"));
        public static final StreamCodec<FriendlyByteBuf, Known> STREAM_CODEC = StreamCodec.of((buf, k) -> {
            buf.writeVarInt(k.names().size());
            k.names().forEach((id, n) -> {
                buf.writeLong(id);
                buf.writeUtf(n, 128);
            });
            buf.writeLongArray(k.scanned().toLongArray());
            buf.writeLongArray(k.visited().toLongArray());
        }, buf -> {
            int n = Math.min(buf.readVarInt(), 65536);
            Map<Long, String> names = new HashMap<>();
            for (int i = 0; i < n; i++) names.put(buf.readLong(), buf.readUtf(128));
            return new Known(Map.copyOf(names), new LongOpenHashSet(buf.readLongArray()), new LongOpenHashSet(buf.readLongArray()));
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        /** This with {@code id} scanned too (the client's own scan, shown before the server's answer comes). */
        public Known withScanned(long id) {
            LongSet s = new LongOpenHashSet(scanned);
            s.add(id);
            return new Known(names, s, visited);
        }
    }

    /**
     * A client held a First-sight spyglass on a light long enough to read it. {@code hotkey}: it looks through Spyglass
     * Improvements' hotkey zoom with no item raised (a glass worn in a Curios slot), which a dedicated server cannot see.
     */
    public record Scan(long id, boolean hotkey) implements CustomPacketPayload {
        public static final Type<Scan> TYPE = new Type<>(EndOverhaul.id("sky_scan"));
        public static final StreamCodec<FriendlyByteBuf, Scan> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeLong(s.id());
            buf.writeBoolean(s.hotkey());
        }, buf -> new Scan(buf.readLong(), buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public Known known(UUID player) {
        LongSet s = scanned.get(player), v = visited.get(player);
        return new Known(Map.copyOf(names), s == null ? new LongOpenHashSet() : new LongOpenHashSet(s), v == null ? new LongOpenHashSet() : new LongOpenHashSet(v));
    }

    public static void send(ServerPlayer p) {
        if (p.connection != null && p.connection.hasChannel(Known.TYPE)) PacketDistributor.sendToPlayer(p, get(p.server).known(p.getUUID()));
    }

    public static void sendAll(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) send(p);
    }

    // ---- saving ----

    public static SkyLore load(CompoundTag tag, HolderLookup.Provider p) {
        SkyLore l = new SkyLore();
        for (Tag t : tag.getList("names", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            String n = SkyNames.tidy(c.getString("name"));
            if (!n.isEmpty()) l.names.put(c.getLong("id"), n);
        }
        readSets(tag.getList("scanned", Tag.TAG_COMPOUND), l.scanned);
        readSets(tag.getList("visited", Tag.TAG_COMPOUND), l.visited);
        return l;
    }

    private static void readSets(ListTag list, Map<UUID, LongSet> into) {
        for (Tag t : list) {
            CompoundTag c = (CompoundTag) t;
            if (c.hasUUID("player")) into.put(c.getUUID("player"), new LongOpenHashSet(c.getLongArray("ids")));
        }
    }

    private static ListTag writeSets(Map<UUID, LongSet> sets) {
        ListTag list = new ListTag();
        sets.forEach((player, ids) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("player", player);
            c.put("ids", new LongArrayTag(ids.toLongArray()));
            list.add(c);
        });
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
        ListTag ns = new ListTag();
        names.forEach((id, n) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("id", id);
            c.putString("name", n);
            ns.add(c);
        });
        tag.put("names", ns);
        tag.put("scanned", writeSets(scanned));
        tag.put("visited", writeSets(visited));
        return tag;
    }
}
