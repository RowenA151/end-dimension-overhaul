package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;

/** Makes a creature somebody that would do a pastime: some are only for one with a certain work, awake, or in company. */
public final class PastimeCast {
    private PastimeCast() {}

    private static final Map<String, FirstRole> WORK = Map.of("vessel_pour", FirstRole.WELLKEEPER, "crack_press", FirstRole.MENDER, "chorus_try", FirstRole.GATHERER,
            "bearing", FirstRole.WAYFINDER, "dust_pour", FirstRole.MOURNER, "ground_mark", FirstRole.ELDER);

    /** With no clip named, or none of its: whoever is left to itself on the yard. */
    public static void dress(Mob mob, String clip) {
        if (mob instanceof TheFirst f) f.setRole(clip.isEmpty() ? FirstRole.WELLKEEPER : clip.equals("free_") ? FirstRole.values()[1 + f.getId() % (FirstRole.values().length - 1)] : WORK.getOrDefault(clip, FirstRole.NONE));
        if (mob instanceof ThresholdKeeper) { // awake
            CompoundTag tag = mob.saveWithoutId(new CompoundTag());
            tag.putInt("Phase", 1);
            mob.load(tag);
        }
        if (clip.equals("study_small")) {
            Mob small = ModPrey.SCUTTER.get().create(mob.level());
            small.moveTo(mob.getX() + 3, mob.getY(), mob.getZ() + 1);
            small.setNoAi(true);
            small.addTag("film");
            mob.level().addFreshEntity(small);
        }
    }
}
