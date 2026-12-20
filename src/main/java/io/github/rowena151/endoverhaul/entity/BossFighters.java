package io.github.rowena151.endoverhaul.entity;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * The players fighting a boss (Rowen, 2026-12-17): only someone who has attacked it sees its boss bar, and so hears
 * any fight music the bar asks for. A fighter is forgotten when they die, leave the boss's dimension or go further
 * than the forget range from it, and must attack it again to see the bar.
 */
public final class BossFighters {
    /** Each fighter with their death count when they last attacked: a higher count means they died since. */
    private final Map<UUID, Integer> fighters = new HashMap<>();

    /** A player attacked the boss (a blow, a shot, a broken healing crystal). Anything else is ignored. */
    public void attackedBy(Entity source) {
        if (source instanceof ServerPlayer p && !p.isSpectator()) fighters.put(p.getUUID(), deaths(p));
    }

    public boolean has(UUID player) {
        return fighters.containsKey(player);
    }

    public boolean isEmpty() {
        return fighters.isEmpty();
    }

    /** How many players are fighting it now. */
    public int size() {
        return fighters.size();
    }

    /** Forgets the fighters who died, are gone, or are further than {@code range} blocks from the boss. */
    public void prune(Entity boss, Collection<? extends Player> players, double range) {
        if (fighters.isEmpty()) return;
        Map<UUID, Player> online = new HashMap<>();
        for (Player p : players) online.put(p.getUUID(), p);
        fighters.entrySet().removeIf(e -> {
            Player p = online.get(e.getKey());
            return p == null || p.level() != boss.level() || !p.isAlive() || p.isSpectator()
                    || (p instanceof ServerPlayer sp && deaths(sp) != e.getValue())
                    || p.distanceToSqr(boss) > range * range;
        });
    }

    public void clear() {
        fighters.clear();
    }

    private static int deaths(ServerPlayer p) {
        return p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
    }

    public void save(CompoundTag tag) {
        if (fighters.isEmpty()) return;
        ListTag list = new ListTag();
        fighters.forEach((id, deaths) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", id);
            t.putInt("Deaths", deaths);
            list.add(t);
        });
        tag.put("Fighters", list);
    }

    public void load(CompoundTag tag) {
        fighters.clear();
        for (Tag t : tag.getList("Fighters", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (c.hasUUID("Id")) fighters.put(c.getUUID("Id"), c.getInt("Deaths"));
        }
    }
}
