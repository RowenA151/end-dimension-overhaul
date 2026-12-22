package io.github.rowena151.endoverhaul.combat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who may attack whom now, so a group takes turns instead of all biting at once: each target has a few places, an
 * attacker holds one from its wind-up to its blow, and two attacks on the same target never start closer than a gap.
 * A place runs out by itself, so an attacker that dies or unloads never blocks it for long. Pure logic, one per level.
 */
public final class Turns {
    private record Place(int attacker, long until) {}

    private static final class Queue {
        final List<Place> places = new ArrayList<>(3);
        long nextStart = Long.MIN_VALUE;

        void drop(int attacker, long now) {
            places.removeIf(p -> p.attacker == attacker || p.until <= now);
        }
    }

    private final Map<UUID, Queue> queues = new HashMap<>();

    /**
     * Takes a place on {@code target} until {@code now + hold}, if fewer than {@code most} others hold one and the last
     * attack on it began at least {@code gap} ticks ago. An attacker that already holds one keeps it for longer.
     */
    public boolean claim(UUID target, int attacker, long now, int hold, int most, int gap) {
        if (queues.size() > 64) prune(now);
        Queue q = queues.computeIfAbsent(target, k -> new Queue());
        boolean holds = holds(q, attacker, now);
        q.drop(attacker, now);
        if (!holds && (q.places.size() >= most || now < q.nextStart)) return false;
        q.places.add(new Place(attacker, now + hold));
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

    /** Gives its place on {@code target} back. */
    public void release(UUID target, int attacker, long now) {
        Queue q = queues.get(target);
        if (q != null) q.drop(attacker, now);
    }

    private static boolean holds(Queue q, int attacker, long now) {
        for (Place p : q.places) if (p.attacker == attacker && p.until > now) return true;
        return false;
    }

    private void prune(long now) {
        queues.values().removeIf(q -> q.nextStart <= now && q.places.stream().allMatch(p -> p.until <= now));
    }
}
