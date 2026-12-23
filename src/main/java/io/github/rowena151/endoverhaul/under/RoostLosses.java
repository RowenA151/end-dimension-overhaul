package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Moths a wild Moth Roost lost for real (killed, or taken away by a player), which it makes up for one at a time, every
 * {@code homes.mothReturnTicks}. {@link RoostLife} soon replaces the ones that only strayed; these it leaves out until then.
 */
public final class RoostLosses extends SavedData {
    private static final String NAME = "endoverhaul_roost_losses";

    /** {@code next}: game time the first of the {@code moths} is made up for. */
    private record Loss(int moths, long next) {
        /** What is left of it at {@code now}, null once all are back. */
        Loss at(long now) {
            if (now < next) return this;
            long every = HomesConfig.mothReturnTicks(), back = 1 + (now - next) / every;
            return back >= moths ? null : new Loss(moths - (int) back, next + back * every);
        }
    }

    private final Map<Long, Loss> losses = new HashMap<>();

    public static RoostLosses get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(RoostLosses::new, RoostLosses::load, null), NAME);
    }

    /** One moth fewer for the roost at {@code roost}. */
    public void lose(BlockPos roost, long now) {
        losses.values().removeIf(l -> l.at(now) == null);
        losses.compute(roost.asLong(), (k, was) -> {
            Loss l = was == null ? null : was.at(now);
            return l == null ? new Loss(1, now + HomesConfig.mothReturnTicks()) : new Loss(Math.min(UnderConfig.roostCapacity(), l.moths + 1), l.next);
        });
        setDirty();
    }

    /** How many moths the roost still goes without. */
    public int lost(BlockPos roost, long now) {
        Loss l = losses.get(roost.asLong());
        l = l == null ? null : l.at(now);
        return l == null ? 0 : l.moths;
    }

    private static RoostLosses load(CompoundTag tag, HolderLookup.Provider p) {
        RoostLosses out = new RoostLosses();
        for (Tag t : tag.getList("roosts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            out.losses.put(c.getLong("pos"), new Loss(c.getInt("moths"), c.getLong("next")));
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider p) {
        ListTag list = new ListTag();
        losses.forEach((pos, l) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", pos);
            c.putInt("moths", l.moths);
            c.putLong("next", l.next);
            list.add(c);
        });
        tag.put("roosts", list);
        return tag;
    }
}
