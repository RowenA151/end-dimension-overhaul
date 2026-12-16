package io.github.rowena151.endoverhaul.lith;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Every Lith lane in the End. The lane, not the entity, is what lasts: its two ends, its home, its clock offset (ticks
 * it was held), its variant and its Lith's health. The Lith entity is only ever a view of a lane near a player; it is
 * never saved in a chunk (see Lith#shouldBeSaved).
 */
public final class LithLanes extends SavedData {
    static final String NAME = "endoverhaul_lith_lanes";

    public static final class Lane {
        public final int id;
        public Vec3 a, b;
        public final Vec3 home;
        public LithVariant variant;
        /** Ticks the Lith was held (blocked or waiting): its clock is game time minus this. */
        public long held;
        public float health;
        /** Game time from which a lane with no Lith grows a new one; 0 while its Lith lives. */
        public long regrowAt;
        /** Game time a regrown Lith started growing (it reaches full size over a day). */
        public long bornAt;
        /** Set while a Lith brought down mid-gap limps to the nearer end, where it crumbles; and which end that is. */
        public boolean dying, dyingToB;
        /** Moorings at each end (BlockPos.asLong), 0 for none. */
        public long mooringA, mooringB;
        /** A bell call pending: true to end B, false to end A, null for none. */
        @Nullable
        public Boolean calledToB;
        /** Made by a spawn egg or /summon rather than found: kept and re-placed in any dimension, not only the End (T22c). */
        public boolean placed;
        /** The live entity standing for this lane, if any (not saved). */
        @Nullable
        public UUID entity;

        Lane(int id, Vec3 a, Vec3 b, Vec3 home, LithVariant variant, float health) {
            this.id = id;
            this.a = a;
            this.b = b;
            this.home = home;
            this.variant = variant;
            this.health = health;
        }

        public double length() {
            return a.distanceTo(b);
        }

        public boolean alive() {
            return regrowAt == 0;
        }

        public Vec3 point(double along) {
            return a.lerp(b, along);
        }

        /**
         * Where a rider steps off at an end: on the shore beside it (3.5 blocks back toward its island, on the ground
         * the Lith's back is flush with). {@code height} is the Lith's height.
         */
        public Vec3 shore(boolean atB, double height) {
            Vec3 d = new Vec3(b.x - a.x, 0, b.z - a.z);
            d = d.lengthSqr() < 1e-6 ? Vec3.ZERO : d.normalize();
            return atB ? b.add(d.scale(3.5)).add(0, height, 0) : a.add(d.scale(-3.5)).add(0, height, 0);
        }
    }

    private final Map<Integer, Lane> lanes = new HashMap<>();
    /** Every Mooring built in the End, with who built it (null: unknown). */
    private final Map<Long, UUID> moorings = new HashMap<>();
    private static final UUID NOBODY = new UUID(0, 0);

    /** Last dock state told to each Mooring's comparators (not saved: a reload re-reads them). */
    final Map<Long, Boolean> reported = new HashMap<>();

    /** Records a Mooring; a known one keeps its builder (only an unknown builder is filled in). */
    public void addMooring(net.minecraft.core.BlockPos m, @Nullable UUID owner) {
        UUID was = moorings.get(m.asLong());
        if (was != null && (owner == null || !was.equals(NOBODY))) return;
        moorings.put(m.asLong(), owner == null ? NOBODY : owner);
        setDirty();
    }

    public void removeMooring(net.minecraft.core.BlockPos m) {
        long k = m.asLong();
        reported.remove(k);
        if (moorings.remove(k) == null) return;
        for (Lane l : lanes.values()) {
            if (l.mooringA == k) l.mooringA = 0;
            if (l.mooringB == k) l.mooringB = 0;
        }
        setDirty();
    }

    public boolean hasMooring(net.minecraft.core.BlockPos m) {
        return moorings.containsKey(m.asLong());
    }

    @Nullable
    public UUID mooringOwner(net.minecraft.core.BlockPos m) {
        UUID u = moorings.get(m.asLong());
        return u == null || u.equals(NOBODY) ? null : u;
    }
    private int nextId = 1;

    public static LithLanes get(ServerLevel end) {
        return end.getDataStorage().computeIfAbsent(new SavedData.Factory<>(LithLanes::new, LithLanes::load, null), NAME);
    }

    public Collection<Lane> all() {
        return lanes.values();
    }

    @Nullable
    public Lane lane(int id) {
        return lanes.get(id);
    }

    public Lane add(Vec3 a, Vec3 b, LithVariant variant, float health, long now) {
        Lane l = new Lane(nextId++, a, b, a.add(b).scale(0.5), variant, health);
        l.bornAt = now;
        lanes.put(l.id, l);
        setDirty();
        return l;
    }

    /** Forgets a lane for good (an admin or a test clearing up). */
    public void removeLane(int id) {
        if (lanes.remove(id) != null) setDirty();
    }

    /** Whether any lane was made by an egg or /summon (only those live outside the End). */
    public boolean anyPlaced() {
        for (Lane l : lanes.values()) if (l.placed) return true;
        return false;
    }

    public List<Lane> near(double x, double z, double range) {
        List<Lane> out = new ArrayList<>();
        for (Lane l : lanes.values()) {
            double dx = l.home.x - x, dz = l.home.z - z;
            double r = range + l.length() / 2;
            if (dx * dx + dz * dz <= r * r) out.add(l);
        }
        return out;
    }

    /** Lanes whose home is in the same {@code cell}-block square as (x, z). */
    public int countInCell(double x, double z, int cell) {
        int cx = Math.floorDiv((int) Math.floor(x), cell), cz = Math.floorDiv((int) Math.floor(z), cell), n = 0;
        for (Lane l : lanes.values())
            if (Math.floorDiv((int) Math.floor(l.home.x), cell) == cx && Math.floorDiv((int) Math.floor(l.home.z), cell) == cz) n++;
        return n;
    }

    public void changed() {
        setDirty();
    }

    private static CompoundTag vec(Vec3 v) {
        CompoundTag t = new CompoundTag();
        t.putDouble("x", v.x);
        t.putDouble("y", v.y);
        t.putDouble("z", v.z);
        return t;
    }

    private static Vec3 vec(CompoundTag t) {
        return new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
    }

    static LithLanes load(CompoundTag tag, HolderLookup.Provider p) {
        LithLanes s = new LithLanes();
        s.nextId = Math.max(1, tag.getInt("next"));
        for (Tag t : tag.getList("lanes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Lane l = new Lane(c.getInt("id"), vec(c.getCompound("a")), vec(c.getCompound("b")), vec(c.getCompound("home")),
                    LithVariant.byId(c.getString("variant")), c.getFloat("health"));
            l.held = c.getLong("held");
            l.regrowAt = c.getLong("regrowAt");
            l.bornAt = c.getLong("bornAt");
            l.dying = c.getBoolean("dying");
            l.dyingToB = c.getBoolean("dyingToB");
            l.mooringA = c.getLong("mooringA");
            l.mooringB = c.getLong("mooringB");
            if (c.contains("calledToB")) l.calledToB = c.getBoolean("calledToB");
            l.placed = c.getBoolean("placed");
            s.lanes.put(l.id, l);
            s.nextId = Math.max(s.nextId, l.id + 1);
        }
        for (Tag t : tag.getList("moorings", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            s.moorings.put(c.getLong("pos"), c.hasUUID("owner") ? c.getUUID("owner") : NOBODY);
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
        ListTag list = new ListTag();
        for (Lane l : lanes.values()) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", l.id);
            c.put("a", vec(l.a));
            c.put("b", vec(l.b));
            c.put("home", vec(l.home));
            c.putString("variant", l.variant.id());
            c.putLong("held", l.held);
            c.putFloat("health", l.health);
            c.putLong("regrowAt", l.regrowAt);
            c.putLong("bornAt", l.bornAt);
            c.putBoolean("dying", l.dying);
            c.putBoolean("dyingToB", l.dyingToB);
            c.putLong("mooringA", l.mooringA);
            c.putLong("mooringB", l.mooringB);
            if (l.calledToB != null) c.putBoolean("calledToB", l.calledToB);
            if (l.placed) c.putBoolean("placed", true);
            list.add(c);
        }
        tag.put("lanes", list);
        ListTag ms = new ListTag();
        moorings.forEach((pos, owner) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", pos);
            if (!owner.equals(NOBODY)) c.putUUID("owner", owner);
            ms.add(c);
        });
        tag.put("moorings", ms);
        tag.putInt("next", nextId);
        return tag;
    }
}
