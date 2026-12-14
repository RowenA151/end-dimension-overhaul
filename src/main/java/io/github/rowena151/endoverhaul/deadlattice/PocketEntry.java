package io.github.rowena151.endoverhaul.deadlattice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.phys.Vec3;

/** Where a player stood (dimension id and position) when they stepped into a pocket. */
public record PocketEntry(String dimension, double x, double y, double z) {
    public static final PocketEntry NONE = new PocketEntry("", 0, 0, 0);
    public static final Codec<PocketEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("dimension").forGetter(PocketEntry::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(PocketEntry::x),
            Codec.DOUBLE.fieldOf("y").forGetter(PocketEntry::y),
            Codec.DOUBLE.fieldOf("z").forGetter(PocketEntry::z)).apply(i, PocketEntry::new));

    public boolean present() {
        return !dimension.isEmpty();
    }

    public Vec3 pos() {
        return new Vec3(x, y, z);
    }
}
