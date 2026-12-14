package io.github.rowena151.endoverhaul.deadlattice;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Player-made pockets of the Dead Lattice (docs/07): a Rift Gate pair tuned with an Echo Shard opens a private void
 * room of its own, one per pair. A pearl at either half (in the End) takes you in, in front of that side's door; each
 * door leads back out to its own half, so the room also joins the two. Pockets lie in a row along X in the
 * {@code endoverhaul:dead_lattice} dimension, {@code deadLattice.pocketSpacing} apart.
 */
public final class DeadLattice {
    private DeadLattice() {}

    public static final String DIM = ModDeadLattice.DEAD_LATTICE.location().toString();
    /** Floor level of every room. */
    public static final int FLOOR = 64;
    /** Half-width (x) and half-length (z) of a room's inside; the doors are in the end walls at z = ±(LENGTH + 1). */
    public static final int WIDTH = 4, LENGTH = 8, HEIGHT = 5;
    /** Pockets per row: pocket i is at column i % ROW, row i / ROW, {@code spacing} apart both ways. */
    public static final int ROW = 256;

    // ---- pure geometry (spacing is fixed per world: see Pockets) ----

    /** The middle of pocket {@code index}'s floor. */
    public static BlockPos centre(int index, int spacing) {
        return new BlockPos((int) ((long) (index % ROW) * spacing + 8), FLOOR, (int) ((long) (index / ROW) * spacing + 8));
    }

    /** The pocket a position lies in (the nearest centre), or -1 if none is there. */
    public static int indexAt(BlockPos p, int spacing) {
        long col = Math.floorDiv((long) p.getX() - 8 + spacing / 2, spacing), row = Math.floorDiv((long) p.getZ() - 8 + spacing / 2, spacing);
        return col < 0 || col >= ROW || row < 0 || row * ROW + col > Integer.MAX_VALUE ? -1 : (int) (row * ROW + col);
    }

    /** Which door a position is nearer: side 0 at -z, side 1 at +z. */
    public static int sideAt(BlockPos p, int spacing) {
        int i = indexAt(p, spacing);
        return i >= 0 && p.getZ() >= centre(i, spacing).getZ() ? 1 : 0;
    }

    /** Where you stand on arriving through side {@code side}: just inside that door, facing in. */
    public static Vec3 arrival(int index, int side, int spacing) {
        BlockPos c = centre(index, spacing);
        return new Vec3(c.getX() + 0.5, FLOOR + 1, c.getZ() + 0.5 + (side == 0 ? -(LENGTH - 1) : LENGTH - 1));
    }

    // ---- which pair owns which pocket ----

    public static final class Pockets extends SavedData {
        static final String NAME = "endoverhaul_dead_lattice";
        final Map<UUID, Integer> byPair = new HashMap<>();
        final Map<Integer, UUID> byIndex = new HashMap<>();
        int next;
        /** Taken from config when the world's first pocket is made, then never changed: rooms do not move. */
        int spacing;

        static Pockets load(CompoundTag tag, HolderLookup.Provider p) {
            Pockets d = new Pockets();
            d.next = tag.getInt("next");
            d.spacing = tag.getInt("spacing");
            CompoundTag m = tag.getCompound("pockets");
            for (String k : m.getAllKeys()) {
                UUID id = UUID.fromString(k);
                int i = m.getInt(k);
                d.byPair.put(id, i);
                d.byIndex.put(i, id);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
            tag.putInt("next", next);
            tag.putInt("spacing", spacing);
            CompoundTag m = new CompoundTag();
            byPair.forEach((k, v) -> m.putInt(k.toString(), v));
            tag.put("pockets", m);
            return tag;
        }

        public int indexOf(UUID pair) {
            return byPair.computeIfAbsent(pair, k -> {
                int i = next++;
                byIndex.put(i, k);
                setDirty();
                return i;
            });
        }

        public int spacing() {
            if (spacing <= 0) {
                spacing = EndOverhaulConfig.deadPocketSpacing();
                setDirty();
            }
            return spacing;
        }

        /** A re-paired half keeps its room: the pocket passes to the new pair. Returns whether one moved. */
        public boolean move(UUID from, UUID to) {
            Integer i = byPair.remove(from);
            if (i == null || byPair.containsKey(to)) {
                if (i != null) byPair.put(from, i);
                return false;
            }
            byPair.put(to, i);
            byIndex.put(i, to);
            setDirty();
            return true;
        }

        public Optional<UUID> pairAt(int index) {
            return Optional.ofNullable(byIndex.get(index));
        }

        public int count() {
            return byPair.size();
        }
    }

    public static Pockets pockets(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Pockets::new, Pockets::load, null), Pockets.NAME);
    }

    // ---- going in and out ----

    /**
     * A pearl struck a half of a pair tuned to the Dead Lattice: into its pocket, built on first use. Returns whether
     * the player went; refusals are told to them.
     */
    public static boolean enter(ServerLevel from, BlockPos half, ServerPlayer player, RiftNetwork.Pair pair, int side) {
        MinecraftServer server = from.getServer();
        ServerLevel dl = server.getLevel(ModDeadLattice.DEAD_LATTICE);
        if (dl == null || pair.chained() || !RiftNetwork.reaches(pair, from.dimension().location().toString()) || from == dl) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.rift.refused." + (pair.chained() ? "chained" : "not_tuned")), true);
            return false;
        }
        Pockets pockets = pockets(server);
        int s = pockets.spacing(), index = pockets.indexOf(pair.id());
        Vec3 at = arrival(index, side, s);
        if (!dl.getWorldBorder().isWithinBounds(BlockPos.containing(at))) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.rift.refused.no_room"), true);
            return false;
        }
        build(dl, index, s);
        // Where they came in is beside the half they struck (the pearl may have been thrown from mid-air).
        Vec3 beside = RiftGates.standNear(from, half);
        player.setData(ModDeadLattice.ENTRY, new PocketEntry(from.dimension().location().toString(), beside.x, beside.y, beside.z));
        from.playSound(null, half, SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 1.0F, 0.5F);
        from.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
        player.teleportTo(dl, at.x, at.y, at.z, side == 0 ? 0 : 180, 0);
        player.resetFallDistance();
        player.setPortalCooldown();
        dl.playSound(null, BlockPos.containing(at), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.AMBIENT, 0.15F, 0.5F); // a single cold tone (docs/16)
        RiftRegistry.edit(server, n -> {
            n.noteTravel(pair.id(), side);
            return null;
        });
        return true;
    }

    /** Through the door at {@code door}: out to that side's half, else the other half, else where you came in, else world spawn. */
    public static DimensionTransition leave(ServerLevel dl, ServerPlayer player, BlockPos door) {
        MinecraftServer server = dl.getServer();
        int s = pockets(server).spacing();
        int side = sideAt(door, s);
        Optional<RiftNetwork.Pair> pair = pockets(server).pairAt(indexAt(door, s)).flatMap(id -> RiftRegistry.network(server).pair(id));
        if (pair.isPresent()) {
            for (int hs : new int[] {side, 1 - side}) {
                ServerLevel[] out = new ServerLevel[1];
                Optional<BlockPos> h = RiftGates.halfPos(server, pair.get(), hs, out);
                if (h.isPresent() && out[0] != dl) {
                    Vec3 at = RiftGates.standNear(out[0], h.get());
                    return new DimensionTransition(out[0], at, Vec3.ZERO, player.getYRot(), player.getXRot(),
                            DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
                }
            }
        }
        Optional<DimensionTransition> back = cameFrom(server, player).map(e -> new DimensionTransition(e.level, e.pos, Vec3.ZERO, player.getYRot(),
                player.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET)));
        if (back.isPresent()) return back.get();
        ServerLevel ow = server.overworld();
        BlockPos spawn = io.github.rowena151.endoverhaul.travel.PositionalTravel.landing(ow, ow.getSharedSpawnPos().getX(), ow.getSharedSpawnPos().getZ());
        return new DimensionTransition(ow, Vec3.atBottomCenterOf(spawn), Vec3.ZERO, player.getYRot(), player.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    public record Origin(ServerLevel level, Vec3 pos) {}

    /** Where a player in a pocket came in from, if that dimension still exists. */
    public static Optional<Origin> cameFrom(MinecraftServer server, ServerPlayer player) {
        PocketEntry e = player.getData(ModDeadLattice.ENTRY);
        if (!e.present()) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse(e.dimension());
        ServerLevel l = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (l == null || l.dimension() == ModDeadLattice.DEAD_LATTICE) return Optional.empty();
        return Optional.of(new Origin(l, e.pos()));
    }

    public static boolean isDead(Level level) {
        return level.dimension() == ModDeadLattice.DEAD_LATTICE;
    }

    // ---- the room ----

    /** Build pocket {@code index}'s room if it is not there yet (its floor's middle is the mark). */
    public static void build(ServerLevel dl, int index, int spacing) {
        BlockPos c = centre(index, spacing);
        dl.getChunk(c); // and the room spans at most its neighbours
        if (!dl.getBlockState(c).isAir()) return;
        RandomSource r = RandomSource.create(index * 341873128712L + 132897987541L);
        BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), tile = Blocks.DEEPSLATE_TILES.defaultBlockState(),
                floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), frame = Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
        int w = WIDTH + 1, l = LENGTH + 1, top = HEIGHT + 1;
        // A reinforced shell around it all: nobody digs out into the void or walks out of a doorway into it.
        for (int x = -w - 1; x <= w + 1; x++)
            for (int z = -l - 1; z <= l + 1; z++)
                for (int y = -1; y <= top + 1; y++)
                    if (Math.abs(x) == w + 1 || Math.abs(z) == l + 1 || y == -1 || y == top + 1) dl.setBlock(c.offset(x, y, z), frame, 2);
        for (int x = -w; x <= w; x++)
            for (int z = -l; z <= l; z++)
                for (int y = 0; y <= top; y++) {
                    boolean edge = Math.abs(x) == w || Math.abs(z) == l;
                    BlockState s;
                    if (y == 0) s = edge || Math.abs(x) == WIDTH || Math.abs(z) == LENGTH ? tile : floor;
                    else if (y == top) s = tile;
                    else if (edge) s = (Math.abs(x) == w && Math.abs(z) == l) ? tile : wall;
                    else s = Blocks.AIR.defaultBlockState();
                    dl.setBlock(c.offset(x, y, z), s, 2);
                }
        dl.setBlock(c, frame, 2); // the mark, and nobody digs through the middle
        // A door in each end wall: a reinforced deepslate frame around a cold doorway.
        for (int side = 0; side < 2; side++) {
            int z = side == 0 ? -l : l;
            for (int x = -2; x <= 2; x++)
                for (int y = 0; y <= 4; y++) {
                    boolean opening = Math.abs(x) <= 1 && y >= 1 && y <= 3;
                    dl.setBlock(c.offset(x, y, z), opening ? ModDeadLattice.DEAD_PORTAL.get().defaultBlockState() : frame, 2);
                }
        }
        // Two soul lanterns hang from the ceiling; the sculk here is cold and never spreads (there is no catalyst).
        for (int x : new int[] {-2, 2})
            dl.setBlock(c.offset(x, HEIGHT, 0), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 2);
        for (int i = 0; i < 6; i++) {
            int x = r.nextInt(2 * WIDTH - 1) - (WIDTH - 1), z = r.nextInt(2 * LENGTH - 3) - (LENGTH - 2);
            if (x == 0 && z == 0) continue;
            dl.setBlock(c.offset(x, 0, z), Blocks.SCULK.defaultBlockState(), 2);
        }
    }
}
