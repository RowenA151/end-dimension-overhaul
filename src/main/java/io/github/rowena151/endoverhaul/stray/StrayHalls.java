package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StrayHallConfig;
import io.github.rowena151.endoverhaul.deadlattice.DeadLattice;
import io.github.rowena151.endoverhaul.deadlattice.PocketEntry;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModStray;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Strayed Halls (docs/21): each doorway in a cave has one hall, shared by all who step through, in the Dead Lattice
 * dimension on the far side of the players' pockets ({@link StrayLayout#middle}). A hall is built when its doorway is
 * first used, on the server thread, and stays.
 */
public final class StrayHalls {
    private StrayHalls() {}

    /** Floor level of a hall's first platform. */
    public static final int FLOOR = 128;

    /** One hall: its doorway, the place in front of that, its look, seed and shape (fixed when it was made), and whether it stands yet. */
    public record Hall(String dimension, BlockPos door, Vec3 back, StraySkin skin, long seed, StrayLayout.Shape shape, boolean built) {
        public StrayLayout.Plan plan() {
            return StrayLayout.plan(seed, shape);
        }

        Hall standing() {
            return new Hall(dimension, door, back, skin, seed, shape, true);
        }
    }

    public static final class Halls extends SavedData {
        static final String NAME = "endoverhaul_strayed_halls";
        final List<Hall> list = new ArrayList<>();
        /** From config when the world's first hall is made, then never changed: halls do not move. */
        int spacing;

        public static Halls load(CompoundTag tag, HolderLookup.Provider p) {
            Halls h = new Halls();
            h.spacing = tag.getInt("spacing");
            for (Tag t : tag.getList("halls", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) t;
                StraySkin skin = StraySkin.of(c.getString("cave"));
                h.list.add(new Hall(c.getString("dimension"), BlockPos.of(c.getLong("door")), new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z")),
                        skin == null ? StraySkin.GROTTO : skin, c.getLong("seed"),
                        new StrayLayout.Shape(c.getInt("arena"), c.getInt("ways"), c.getInt("sides"), c.getInt("arenas")), c.getBoolean("built")));
            }
            return h;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
            tag.putInt("spacing", spacing);
            ListTag out = new ListTag();
            for (Hall h : list) {
                CompoundTag c = new CompoundTag();
                c.putString("dimension", h.dimension);
                c.putLong("door", h.door.asLong());
                c.putDouble("x", h.back.x);
                c.putDouble("y", h.back.y);
                c.putDouble("z", h.back.z);
                c.putString("cave", h.skin.biome);
                c.putLong("seed", h.seed);
                c.putInt("arena", h.shape.arena());
                c.putInt("ways", h.shape.ways());
                c.putInt("sides", h.shape.sides());
                c.putInt("arenas", h.shape.arenas());
                c.putBoolean("built", h.built);
                out.add(c);
            }
            tag.put("halls", out);
            return tag;
        }

        public int spacing() {
            if (spacing <= 0) {
                spacing = StrayHallConfig.hallSpacing();
                setDirty();
            }
            return spacing;
        }

        /** The hall behind a doorway, made on first ask. */
        int indexOf(ServerLevel level, BlockPos door) {
            return indexOf(level, door, null);
        }

        /** As above; a new hall takes {@code shape} instead of one rolled for it, when there is one (the smoke test's). */
        public int indexOf(ServerLevel level, BlockPos door, @Nullable StrayLayout.Shape shape) {
            String dim = level.dimension().location().toString();
            for (int i = 0; i < list.size(); i++) if (list.get(i).door.equals(door) && list.get(i).dimension.equals(dim)) return i;
            long seed = level.getSeed() ^ door.asLong() * 0x9E3779B97F4A7C15L;
            StraySkin skin = StrayDoors.skinAt(level, door);
            if (skin == null) skin = StraySkin.of(level.getBiome(door).unwrapKey().map(k -> k.location().toString()).orElse(""));
            if (skin == null) skin = StraySkin.values()[(int) Math.floorMod(seed >>> 17, (long) StraySkin.values().length)];
            list.add(new Hall(dim, door, DeadLattice.besidePortal(level, door), skin, seed, shape == null ? StrayHallConfig.shape(seed) : shape, false));
            setDirty();
            return list.size() - 1;
        }

        /** The hall behind doorway {@code i} stands: it is never built again, whatever is broken or looted in it. */
        void standing(int i) {
            list.set(i, list.get(i).standing());
            setDirty();
        }

        public int count() {
            return list.size();
        }

        public Hall hall(int i) {
            return i < 0 || i >= list.size() ? null : list.get(i);
        }

        /** The middle of hall {@code i}'s first platform. */
        public BlockPos middle(int i) {
            int[] c = StrayLayout.middle(i, spacing());
            return new BlockPos(c[0], FLOOR, c[1]);
        }

        /** The hall a player came in by, else the nearest to them, or -1 with none in the world. */
        int homeOf(ServerPlayer p) {
            PocketEntry e = p.getData(ModDeadLattice.ENTRY);
            int near = -1;
            for (int i = 0; i < list.size(); i++) {
                Hall h = list.get(i);
                if (h.dimension.equals(e.dimension()) && h.back.distanceToSqr(e.x(), e.y(), e.z()) < 0.01) return i;
                if (near < 0 || middle(i).distSqr(p.blockPosition()) < middle(near).distSqr(p.blockPosition())) near = i;
            }
            return near;
        }

        /** The hall that holds a place in the Dead Lattice, or -1. */
        public int indexAt(BlockPos p) {
            if (list.isEmpty()) return -1;
            int i = StrayLayout.indexAt(p.getX(), p.getZ(), spacing());
            return i < list.size() ? i : -1;
        }
    }

    public static Halls halls(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Halls::new, Halls::load, null), Halls.NAME);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) caught(p);
        });
    }

    /** The middle block at the foot of the doorway that holds {@code at}. */
    static BlockPos foot(ServerLevel level, BlockPos at) {
        BlockPos p = at;
        while (level.getBlockState(p.below()).is(ModStray.STRAY_DOOR.get())) p = p.below();
        Direction along = level.getBlockState(p).getOptionalValue(StrayDoorBlock.AXIS).orElse(Direction.Axis.X) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        int back = 0, on = 0;
        while (back < 8 && level.getBlockState(p.relative(along, -back - 1)).is(ModStray.STRAY_DOOR.get())) back++;
        while (on < 8 && level.getBlockState(p.relative(along, on + 1)).is(ModStray.STRAY_DOOR.get())) on++;
        return p.relative(along, Math.floorDiv(on - back, 2));
    }

    /** Through a doorway in the world: into its hall, built now if this is the first time. Null when there is no room for it. */
    @Nullable
    public static DimensionTransition enter(ServerLevel level, ServerPlayer player, BlockPos portal) {
        MinecraftServer server = level.getServer();
        ServerLevel dl = server.getLevel(ModDeadLattice.DEAD_LATTICE);
        if (dl == null) return null;
        Halls halls = halls(server);
        int i = halls.indexOf(level, foot(level, portal));
        Hall hall = halls.hall(i);
        BlockPos middle = halls.middle(i);
        if (!dl.getWorldBorder().isWithinBounds(middle.offset(StrayLayout.WIDTH, 0, StrayLayout.LENGTH)) || !dl.getWorldBorder().isWithinBounds(middle.offset(-StrayLayout.WIDTH, 0, -12))) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.rift.refused.no_room"), true);
            return null;
        }
        StrayLayout.Plan plan = hall.plan();
        // its way out can't be broken: without it the hall is gone, whatever was saved (its dimension was reset, or never written)
        StrayLayout.Door out = plan.doors().stream().filter(d -> d.to() == StrayLayout.To.OUT && d.room() == 0).findFirst().orElseThrow();
        if (!hall.built || !dl.getBlockState(middle.offset(out.x(), out.y(), out.z())).is(ModStray.STRAY_DOOR.get())) {
            long t = System.nanoTime();
            StrayHallBuilder.build(dl, middle, plan, hall.skin, hall.seed);
            halls.standing(i);
            EndOverhaul.LOGGER.debug("Strayed Hall {} built in {} ms", i, (System.nanoTime() - t) / 1000000);
        }
        player.setData(ModDeadLattice.ENTRY, new PocketEntry(hall.dimension, hall.back.x, hall.back.y, hall.back.z));
        Vec3 at = place(dl, middle, plan.arrival(0));
        return new DimensionTransition(dl, at, Vec3.ZERO, plan.arrival(0).yaw(), 0, DimensionTransition.PLAY_PORTAL_SOUND.then(e -> {
            if (e.level() instanceof ServerLevel l) l.playSound(null, e.blockPosition(), ModSounds.LATTICE_COLD.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
        }));
    }

    /** Through a doorway inside a hall. */
    @Nullable
    public static DimensionTransition step(ServerLevel dl, ServerPlayer player, BlockPos portal) {
        Halls halls = halls(dl.getServer());
        int i = halls.indexAt(portal);
        if (i < 0) return null;
        Hall hall = halls.hall(i);
        BlockPos middle = halls.middle(i);
        StrayLayout.Plan plan = hall.plan();
        StrayLayout.Door door = plan.doorAt(portal.getX() - middle.getX(), portal.getY() - middle.getY(), portal.getZ() - middle.getZ());
        StrayLayout.Spot to = plan.leads(door);
        if (to == null) return leave(dl.getServer(), player, hall);
        dl.playSound(null, portal, ModSounds.VOID_SLIP.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        return new DimensionTransition(dl, place(dl, middle, to), Vec3.ZERO, to.yaw(), player.getXRot(), e -> {
            e.resetFallDistance();
            dl.playSound(null, e.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.BLOCKS, 0.8F, door.draws() ? 1.0F : 0.7F);
        });
    }

    private static DimensionTransition leave(MinecraftServer server, ServerPlayer player, Hall hall) {
        ResourceLocation id = ResourceLocation.tryParse(hall.dimension);
        ServerLevel out = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (out == null) return DeadLattice.leave(server.getLevel(ModDeadLattice.DEAD_LATTICE), player, player.blockPosition());
        // Looked for again each time: the cave may have been dug or built in since.
        Vec3 at = out.getBlockState(hall.door).is(ModStray.STRAY_DOOR.get()) ? DeadLattice.besidePortal(out, hall.door) : hall.back;
        return new DimensionTransition(out, at, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** A spot of a hall in the world, cleared and floored: players may have dug or built there. */
    private static Vec3 place(ServerLevel dl, BlockPos middle, StrayLayout.Spot s) {
        Vec3 at = new Vec3(middle.getX() + s.x(), middle.getY() + s.y(), middle.getZ() + s.z());
        DeadLattice.clearArrival(dl, at);
        BlockPos under = BlockPos.containing(at).below();
        if (dl.getBlockState(under).getCollisionShape(dl, under).isEmpty()) dl.setBlockAndUpdate(under, io.github.rowena151.endoverhaul.registry.ModGround.COBBLED_VOID_SLATE.get().defaultBlockState());
        return at;
    }

    /** Whether the doorway nearest a place in the Dead Lattice leads out of its hall. */
    static boolean leadsOut(ServerLevel dl, BlockPos at) {
        Halls halls = halls(dl.getServer());
        int i = halls.indexAt(at);
        if (i < 0) return false;
        BlockPos m = halls.middle(i);
        return halls.hall(i).plan().doorAt(at.getX() - m.getX(), at.getY() - m.getY(), at.getZ() - m.getZ()).to() == StrayLayout.To.OUT;
    }

    /** A player who has fallen off a hall's platforms is put back on the first one, unhurt. Returns whether they were. */
    public static boolean caught(ServerPlayer p) {
        if (!DeadLattice.isDead(p.level()) || p.isSpectator() || !p.isAlive() || p.getY() > FLOOR) return false;
        ServerLevel dl = p.serverLevel();
        Halls halls = halls(dl.getServer());
        int i = halls.indexAt(p.blockPosition());
        StrayLayout.Plan plan;
        if (i >= 0) {
            plan = halls.hall(i).plan();
            int low = plan.rooms().stream().mapToInt(StrayLayout.Room::y).min().orElse(0);
            if (p.getY() > FLOOR + low - StrayHallConfig.fallDepth()) return false;
        } else {
            // glided off past the hall's own ground: under the pockets' floors there is nothing else to land on
            if (p.getY() > DeadLattice.FLOOR - StrayHallConfig.fallDepth()) return false;
            i = halls.homeOf(p);
            if (i < 0) return false;
            plan = halls.hall(i).plan();
        }
        StrayLayout.Spot s = plan.arrival(0);
        Vec3 at = place(dl, halls.middle(i), s);
        p.stopRiding();
        p.stopFallFlying();
        p.teleportTo(dl, at.x, at.y, at.z, s.yaw(), 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
        dl.playSound(null, p.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }
}
