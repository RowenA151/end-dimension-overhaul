package io.github.rowena151.endoverhaul.combat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who may attack whom now, so a group takes turns instead of all biting at once: each target has a few places, an
 * attacker holds one from its wind-up to its blow, and two attacks on the same target neither start nor land closer than
 * a gap (a blow that lands within ten ticks of another as strong does nothing at all, so it would only look like a hit).
 * A place runs out by itself, so an attacker that dies or unloads never blocks it for long. Pure logic, one per level.
 */
public final class Turns {
    private record Place(int attacker, long until) {}

    /** A blow that lands at {@code at}, and wants nobody else's in the {@code clear} ticks before it. */
    private record Landing(int attacker, long at, int clear) {}

    private static final class Queue {
        final List<Place> places = new ArrayList<>(3);
        final List<Landing> landings = new ArrayList<>(3);
        long nextStart = Long.MIN_VALUE;

        void drop(int attacker, long now) {
            places.removeIf(p -> p.attacker == attacker || p.until <= now);
        }

        /** Would a blow of {@code attacker} at {@code at} fall within {@code gap} ticks of someone else's, or either in the clear time before the other? */
        boolean clash(int attacker, long at, int gap, int clear) {
            for (Landing l : landings) {
                long after = at - l.at;
                if (l.attacker != attacker && (after >= 0 ? after < Math.max(gap, clear) : -after < Math.max(gap, l.clear))) return true;
            }
            return false;
        }
    }

    /** The longest clear time anyone has asked for: how long a landing is remembered. */
    private int longest;
    private final Map<UUID, Queue> queues = new HashMap<>();

    /**
     * Takes a place on {@code target} until {@code now + hold}, for a blow that lands at {@code now + lands}, if fewer than
     * {@code most} others hold one, the last attack on it began at least {@code gap} ticks ago and no other's blow lands
     * within {@code gap} ticks of this one. An attacker that already holds a place needs only the last.
     */
    public boolean claim(UUID target, int attacker, long now, int lands, int hold, int most, int gap) {
        return claim(target, attacker, now, lands, hold, most, gap, gap);
    }

    /** The same for a blow that no other may land in the {@code clear} ticks before; after it {@code gap} is enough. */
    public boolean claim(UUID target, int attacker, long now, int lands, int hold, int most, int gap, int clear) {
        longest = Math.max(longest, Math.max(gap, clear));
        if (queues.size() > 64) prune(now);
        Queue q = queues.computeIfAbsent(target, k -> new Queue());
        boolean holds = holds(q, attacker, now);
        q.landings.removeIf(l -> l.at <= now - longest);
        if (q.clash(attacker, now + lands, gap, clear)) return false;
        q.drop(attacker, now);
        if (!holds && (q.places.size() >= most || now < q.nextStart)) return false;
        q.places.add(new Place(attacker, now + hold));
        q.landings.removeIf(l -> l.attacker == attacker && l.at > now);
        q.landings.add(new Landing(attacker, now + lands, clear));
        if (!holds) q.nextStart = now + gap;
        return true;
    }

    /** Is there a place on {@code target} for {@code attacker} (its own, or a free one)? The gap doesn't count. */
    public boolean open(UUID target, int attacker, long now, int most) {
        return holding(target, attacker, now) < most;
    }

    /** How many others hold a place on {@code target}. */
    public int holding(UUID target, int except, long now) {
        Queue q = queues.get(target);
        if (q == null) return 0;
        int n = 0;
        for (Place p : q.places) if (p.until > now && p.attacker != except) n++;
        return n;
    }

    /** Gives its place on {@code target} back: its blow has landed, or never will. */
    public void release(UUID target, int attacker, long now) {
        Queue q = queues.get(target);
        if (q == null) return;
        q.drop(attacker, now);
        q.landings.replaceAll(l -> l.attacker == attacker && l.at > now ? new Landing(attacker, now, l.clear) : l);
    }

    private static boolean holds(Queue q, int attacker, long now) {
        for (Place p : q.places) if (p.attacker == attacker && p.until > now) return true;
        return false;
    }

    private void prune(long now) {
        queues.values().removeIf(q -> q.nextStart <= now && q.places.stream().allMatch(p -> p.until <= now));
    }
}
