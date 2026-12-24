package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Ties a Veilwing or an Elder Wyrm to the nest it came from, so the nest knows how it is once it has flown off. */
public final class HomeTie {
    private final String key;
    private final int owner;

    HomeTie(String key, int owner) {
        this.key = key;
        this.owner = owner;
    }

    /** Each second: its nest remembers its wounds. Null once it is someone's own (tamed, named, kept): the nest waits for another. */
    public HomeTie keep(ServerLevel level, Mob m) {
        if (m.shouldBeSaved() && !m.getPersistentData().contains(SkyRuntime.LENT_TAG)) {
            died(level);
            return null;
        }
        Homes.get(level).wound(key, owner, m.getHealth());
        return this;
    }

    public void died(ServerLevel level) {
        Homes.get(level).lose(key, owner, level.getGameTime());
    }

    /** The home this belongs to. */
    public Homes.Home home(ServerLevel level) {
        return Homes.get(level).peek(key);
    }

    /** What has a nest of its own to come from. */
    public interface Dweller {
        void homeTie(HomeTie tie);

        /** Its nest's heart was broken by {@code by}: it goes for them. */
        void avenge(LivingEntity by);
    }
}
