package io.github.rowena151.endoverhaul.deadlattice;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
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

    /** Rooms keep what players leave, so the two blocks a traveller arrives in are cleared each time. */
    public static void clearArrival(ServerLevel dl, Vec3 at) {
        BlockPos feet = BlockPos.containing(at);
        for (BlockPos p : new BlockPos[] {feet, feet.above()})
            if (!dl.getBlockState(p).getCollisionShape(dl, p).isEmpty() || !dl.getFluidState(p).isEmpty()) {
                dl.destroyBlock(p, true); // what was there drops, nothing is lost
                // destroyBlock leaves a fluid's own block behind (a lava source stays lava): clear it too.
                if (!dl.getFluidState(p).isEmpty()) dl.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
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
        /** A city's room: where its one door leads back to (beside the city's frame). */
        final Map<Integer, PocketEntry> fixed = new HashMap<>();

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
            CompoundTag f = tag.getCompound("fixed");
            for (String k : f.getAllKeys())
                PocketEntry.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, f.get(k)).result().ifPresent(e -> d.fixed.put(Integer.parseInt(k), e));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
            tag.putInt("next", next);
            tag.putInt("spacing", spacing);
            CompoundTag m = new CompoundTag();
            byPair.forEach((k, v) -> m.putInt(k.toString(), v));
            tag.put("pockets", m);
            CompoundTag f = new CompoundTag();
            fixed.forEach((k, v) -> PocketEntry.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, v).result().ifPresent(t -> f.put(k.toString(), t)));
            tag.put("fixed", f);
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
        build(dl, index, s, -1);
        clearArrival(dl, at);
        // Where they came in is beside the half they struck (the pearl may have been thrown from mid-air).
        Vec3 beside = RiftGates.standNear(from, half);
        player.setData(ModDeadLattice.ENTRY, new PocketEntry(from.dimension().location().toString(), beside.x, beside.y, beside.z));
        from.playSound(null, half, ModSounds.RIFT_TRAVEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        from.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
        player.teleportTo(dl, at.x, at.y, at.z, side == 0 ? 0 : 180, 0);
        player.resetFallDistance();
        player.setPortalCooldown();
        dl.playSound(null, BlockPos.containing(at), ModSounds.LATTICE_COLD.get(), SoundSource.AMBIENT, 1.0F, 1.0F); // a single cold tone (docs/16)
        RiftRegistry.edit(server, n -> {
            n.noteTravel(pair.id(), side);
            return null;
        });
        return true;
    }

    /** Through the door at {@code door}: out to that side's half, else the other half, else where you came in, else world spawn. */
    public static DimensionTransition leave(ServerLevel dl, ServerPlayer player, BlockPos door) {
        MinecraftServer server = dl.getServer();
        Pockets pockets = pockets(server);
        int s = pockets.spacing();
        int side = sideAt(door, s);
        // A city's room has one door, back to the city.
        PocketEntry city = pockets.fixed.get(indexAt(door, s));
        if (city != null) {
            Optional<Origin> o = resolve(server, city);
            if (o.isPresent()) return new DimensionTransition(o.get().level(), o.get().pos(), Vec3.ZERO, player.getYRot(), player.getXRot(),
                    DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        }
        Optional<RiftNetwork.Pair> pair = pockets.pairAt(indexAt(door, s)).flatMap(id -> RiftRegistry.network(server).pair(id));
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
        return resolve(server, player.getData(ModDeadLattice.ENTRY));
    }

    private static Optional<Origin> resolve(MinecraftServer server, PocketEntry e) {
        if (!e.present()) return Optional.empty();
        ResourceLocation id = ResourceLocation.tryParse(e.dimension());
        ServerLevel l = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (l == null || l.dimension() == ModDeadLattice.DEAD_LATTICE) return Optional.empty();
        return Optional.of(new Origin(l, e.pos()));
    }

    public static boolean isDead(Level level) {
        return level.dimension() == ModDeadLattice.DEAD_LATTICE;
    }

    /**
     * Through an Ancient City's small frame: into that city's own cold room (one per frame, one of three designs), in
     * front of its one door. Null if there is no room for it.
     */
    public static DimensionTransition enterCity(ServerLevel level, ServerPlayer player, BlockPos portal) {
        MinecraftServer server = level.getServer();
        ServerLevel dl = server.getLevel(ModDeadLattice.DEAD_LATTICE);
        if (dl == null) return null;
        BlockPos base = portal;
        while (level.getBlockState(base.below()).is(ModDeadLattice.DEAD_PORTAL.get())) base = base.below();
        // A city's room shares the pocket table with the pairs' rooms, under a name no pair can have.
        UUID key = UUID.nameUUIDFromBytes(("city|" + level.dimension().location() + "|" + base.asLong()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Pockets pockets = pockets(server);
        int s = pockets.spacing(), index = pockets.indexOf(key);
        Vec3 at = arrival(index, 0, s);
        if (!dl.getWorldBorder().isWithinBounds(BlockPos.containing(at))) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.rift.refused.no_room"), true);
            return null;
        }
        Vec3 out = besidePortal(level, base);
        PocketEntry back = new PocketEntry(level.dimension().location().toString(), out.x, out.y, out.z);
        if (!back.equals(pockets.fixed.get(index))) {
            pockets.fixed.put(index, back);
            pockets.setDirty();
        }
        build(dl, index, s, Math.floorMod(key.hashCode(), ROOMS));
        clearArrival(dl, at);
        player.setData(ModDeadLattice.ENTRY, back);
        return new DimensionTransition(dl, at, Vec3.ZERO, 0, 0, DimensionTransition.PLAY_PORTAL_SOUND.then(e -> {
            if (e.level() instanceof ServerLevel l) l.playSound(null, e.blockPosition(), ModSounds.LATTICE_COLD.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
        }));
    }

    /** Somewhere to stand on the open side of a portal (its doorway faces across its axis). */
    public static Vec3 besidePortal(ServerLevel level, BlockPos base) {
        var axis = level.getBlockState(base).getOptionalValue(io.github.rowena151.endoverhaul.block.DeadPortalBlock.AXIS).orElse(net.minecraft.core.Direction.Axis.X);
        for (var d : axis == net.minecraft.core.Direction.Axis.X ? new net.minecraft.core.Direction[] {net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH}
                : new net.minecraft.core.Direction[] {net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST}) {
            BlockPos p = base.relative(d);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP))
                return Vec3.atBottomCenterOf(p);
        }
        // Neither side looks safe (the floor mined?): still the open side, never back inside the doorway.
        BlockPos p = base.relative(axis == net.minecraft.core.Direction.Axis.X ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST);
        return Vec3.atBottomCenterOf(level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                ? p : base.relative(axis == net.minecraft.core.Direction.Axis.X ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.WEST));
    }

    // ---- the room ----

    /** How many fixed room designs a city's frame can lead to. */
    public static final int ROOMS = 3;

    /** Murals on a city room's far wall (9 wide, 5 tall, top row first): R reinforced deepslate, B black, S sculk. */
    private static final String[][] MURALS = {
            {"RRRR.....", "R..R..B..", "R..R.BB.B", "R..R..B.B", "RRRR..B.B"}, // they leave by the frame
            {".B.....B.", "..BBBBB..", "....B....", "..SSSSS..", ".SSSSSSS."}, // a dragon over the island
            {"....B....", "...BB....", "....B....", "..RSSSR..", "..RRRRR.."}, // one kneels at the well
    };
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> ROOM_LOOT =
            net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("chests/dead_lattice_room"));

    /** Build pocket {@code index}'s room if it is not there yet (its floor's middle is the mark). */
    /** Build pocket {@code index}'s room if it is not there yet; {@code design} -1 for a pair's two-door room, else a city room. */
    public static void build(ServerLevel dl, int index, int spacing, int design) {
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
        // A door in each end wall (a city room has only the first): a reinforced deepslate frame around a cold doorway.
        for (int side = 0; side < (design < 0 ? 2 : 1); side++) {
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
        if (design >= 0) {
            String[] m = MURALS[design % MURALS.length];
            for (int row = 0; row < m.length; row++)
                for (int x = -WIDTH; x <= WIDTH; x++) {
                    char ch = m[row].charAt(x + WIDTH);
                    BlockState s = switch (ch) {
                        case 'R' -> frame;
                        case 'B' -> Blocks.BLACK_CONCRETE.defaultBlockState();
                        case 'S' -> Blocks.SCULK.defaultBlockState();
                        default -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                    };
                    dl.setBlock(c.offset(x, HEIGHT - row, l), s, 2);
                }
            // Columns down the sides, differing by design, and a vault that sometimes holds a way out.
            for (int z = -LENGTH + 2; z <= LENGTH - 2; z += design == 1 ? 3 : 4)
                for (int y = 1; y <= HEIGHT; y++)
                    for (int x : new int[] {-WIDTH, WIDTH}) dl.setBlock(c.offset(x, y, z), design == 2 ? tile : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
            BlockPos chest = c.offset(0, 1, LENGTH - 1);
            // A Cracked Vault, not a chest: it opens once per player by hand and never opens a screen (docs/18).
            dl.removeBlockEntity(chest);
            dl.setBlock(chest, io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, net.minecraft.core.Direction.NORTH), 2);
            if (dl.getBlockEntity(chest) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity v) v.setLoot(ROOM_LOOT);
        }
        for (int i = 0; i < 6; i++) {
            int x = r.nextInt(2 * WIDTH - 1) - (WIDTH - 1), z = r.nextInt(2 * LENGTH - 3) - (LENGTH - 2);
            if (x == 0 && z == 0) continue;
            dl.setBlock(c.offset(x, 0, z), Blocks.SCULK.defaultBlockState(), 2);
        }
    }
}
