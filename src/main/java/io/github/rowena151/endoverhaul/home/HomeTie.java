package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;

/**
 * Ties a Veilwing or an Elder Wyrm to the nest it came from, so the nest knows how it is once it has flown off. Kept with
 * the creature's own data: it holds through a save, a rider's logout and a trip to another dimension.
 */
public final class HomeTie {
    private HomeTie() {}

    private static final String TAG = "endoverhaul_home";

    /** {@code m} is owner {@code owner} of {@code h}, a home of {@code level}. */
    static void tie(ServerLevel level, Mob m, Homes.Home h, int owner) {
        CompoundTag t = new CompoundTag();
        t.putString("key", h.key);
        t.putInt("owner", owner);
        t.putString("level", level.dimension().location().toString());
        m.getPersistentData().put(TAG, t);
        h.out[owner] = m.getUUID();
    }

    private static void untie(Mob m) {
        m.getPersistentData().remove(TAG);
    }

    /** The homes that hold {@code m}'s, or null if it has none. */
    @Nullable
    private static Homes homes(Mob m) {
        if (!m.getPersistentData().contains(TAG) || m.getServer() == null) return null;
        ResourceLocation where = ResourceLocation.tryParse(m.getPersistentData().getCompound(TAG).getString("level"));
        ServerLevel level = where == null ? null : m.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, where));
        return level == null ? null : Homes.get(level);
    }

    /** The home {@code m} came from; null if it has none, or is someone's own by now. */
    @Nullable
    public static Homes.Home home(Mob m) {
        Homes homes = homes(m);
        return homes == null ? null : homes.peek(m.getPersistentData().getCompound(TAG).getString("key"));
    }

    private static int owner(Mob m) {
        return m.getPersistentData().getCompound(TAG).getInt("owner");
    }

    /**
     * Each second: its nest remembers its wounds, and how far somebody has come in taming it. Once it is someone's own (tamed, named, leashed, kept) the nest has lost
     * it and waits for another. One that was away in unloaded land while its nest sent it out anew is there twice: this one
     * goes, unless a player rides or borrowed it. False if it is gone.
     */
    public static boolean keep(Mob m) {
        Homes homes = homes(m);
        if (homes == null) return true;
        Homes.Home h = home(m);
        int i = owner(m);
        if (h == null || i >= h.out.length) {
            untie(m);
            return true;
        }
        boolean lent = lent(m);
        UUID out = h.out[i];
        boolean dead = !h.state.alive(i); // the other of the two was killed, or taken
        if (out == null && !dead || lent || m.getFirstPassenger() instanceof Player) h.out[i] = m.getUUID();
        else if ((dead || !out.equals(m.getUUID())) && !owned(m)) {
            untie(m);
            m.discard();
            return false;
        }
        if (!lent && owned(m)) lost(m);
        else {
            homes.wound(h.key, i, m.getHealth());
            if (m instanceof Dweller d) homes.trust(h, i, d.trust());
        }
        return true;
    }

    /** It died, or is someone's own from now on. */
    public static void lost(Mob m) {
        Homes homes = homes(m);
        Homes.Home h = home(m);
        // a second one of the same nest (see keep) takes nobody from it
        if (h != null && owner(m) < h.out.length && (h.out[owner(m)] == null || h.out[owner(m)].equals(m.getUUID()))) {
            homes.lose(h.key, owner(m), m.level().getGameTime());
            h.out[owner(m)] = null;
        }
        untie(m);
    }

    private static boolean lent(Mob m) {
        return m.getPersistentData().contains(SkyRuntime.LENT_TAG);
    }

    private static boolean owned(Mob m) {
        return m.isPersistenceRequired() || m.hasCustomName() || m.isLeashed() || m instanceof TamableAnimal t && t.isTame();
    }

    /** The Elder Perch lends {@code m} to a player until {@code until}: its nest sends out no other meanwhile. */
    public static void lend(Mob m, long until) {
        m.getPersistentData().putLong(SkyRuntime.LENT_TAG, until);
        Homes homes = homes(m);
        Homes.Home h = home(m);
        if (h == null) return;
        h.lentUntil = until;
        homes.setDirty();
    }

    /** What has a nest of its own to come from. */
    public interface Dweller {
        /** Its nest's heart was broken by {@code by}: it goes for them. */
        void avenge(LivingEntity by);

        /** How far somebody has come in taming it; its nest remembers it while it is away. */
        default int trust() {
            return 0;
        }

        default void setTrust(int trust) {}
    }
}
