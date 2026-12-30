package io.github.rowena151.endoverhaul.rift;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Every Rift Gate pair and the state of its two halves: the single source of truth for placement, mining, recall,
 * tuning, degradation, chains and travel. Pure Java (dimensions are id strings, positions are plain ints) so the rules
 * unit test without a world; {@code RiftRegistry} saves it and the blocks and items call it.
 *
 * <p>Rules (docs/06): a pair is two halves, side 0 and side 1. Whichever half is placed is the Anchor; a loose half is
 * a Tether item carrying the pair id, its side and the pair's generation. Recall (on an Anchor whose partner is not
 * placed) mints a fresh Tether and bumps the generation, which severs every older Tether. Each placement of a side
 * after its first adds a move; moves set the crack stage, and mining a side at the move limit breaks it (a Broken
 * Rift Gate, repaired at the XP Altar). A pair works only within the End unless tuned to another dimension.
 */
public final class RiftNetwork {
    public static final String END = "minecraft:the_end";
    /** A lattice pair's side on the satellite (the way out to the dragon) and on its Eyrie (the dragon's side). */
    public static final int SATELLITE_SIDE = 0, EYRIE_SIDE = 1;

    public record Place(String dimension, int x, int y, int z) {
        public boolean adjacentTo(Place o) {
            if (!dimension.equals(o.dimension)) return false;
            int d = Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z);
            return d == 1;
        }
    }

    public static final class Half {
        Place placed;
        int moves;
        boolean everPlaced;
        boolean broken;
        /** Ever lifted from where it stood (mined, or gone by other means): a lattice half is no longer where generated. */
        boolean moved;

        public Place placed() {
            return placed;
        }

        public int moves() {
            return moves;
        }

        public boolean broken() {
            return broken;
        }

        public boolean everPlaced() {
            return everPlaced;
        }

        public boolean moved() {
            return moved;
        }
    }

    public static final class Pair {
        final UUID id;
        final Half[] halves = {new Half(), new Half()};
        int generation;
        String tuning = END;
        boolean chained;
        final boolean[] travelled = new boolean[2];
        /** For pre-placed satellite-to-Eyrie pairs: "i,j,k" of the satellite, else null. */
        String lattice;
        /** A lattice pair one of whose halves was ever mined: a player has taken it up, so a resummon leaves it lit. */
        boolean taken;
        /** A lattice pair lit with a Trial Key: the key's reward, which a resummon leaves lit. */
        boolean keyed;
        /** A lattice link whose satellite half a dragon portal key has opened (the arrival room's lock, change plan 2026-12-20). */
        boolean portalKeyed;
        /** For a satellite's extra gates ({@link RiftExtras}): "i,j,k,n", else null. Never chained. */
        String extra;
        /** An extra gate somebody has reached the far end of and woken there (docs/06, "Only where you have been"). */
        boolean awake;

        Pair(UUID id) {
            this.id = id;
        }

        public UUID id() {
            return id;
        }

        public Half half(int side) {
            return halves[side];
        }

        public int generation() {
            return generation;
        }

        public String tuning() {
            return tuning;
        }

        public boolean chained() {
            return chained;
        }

        /**
         * Whether a traveller at {@code side} is held by the chains (w3-portals, 2026-12-20, Rowen: "locked only from the
         * End on the dragon's side"). A chained lattice link is locked only at its Eyrie half: anyone may cross from the
         * satellite to the Eyrie without a key, and only the way back from the dragon's side waits for its death or a
         * Trial Key. Any other chained pair (none is generated) is locked both ways.
         */
        public boolean lockedFrom(int side) {
            return chained && (lattice == null || side == EYRIE_SIDE);
        }

        public String lattice() {
            return lattice;
        }

        /**
         * Whether the arrival room's lock holds the satellite half of this link (change plan 2026-12-20: the way to the
         * dragon waits for a key from an offshoot dungeon). Only while the link is chained: a Trial Key or the dragon's
         * death opens it as before. Whether the lock is on at all is the caller's (config).
         */
        public boolean sealedOut(int side) {
            return chained && lattice != null && side == SATELLITE_SIDE && !portalKeyed;
        }

        public boolean portalKeyed() {
            return portalKeyed;
        }

        public boolean travelled(int side) {
            return travelled[side];
        }

        /** Travelled both ways: the link never shuts off again (docs/06, Permanence). */
        public boolean permanent() {
            return travelled[0] && travelled[1];
        }

        public boolean taken() {
            return taken;
        }

        public boolean keyed() {
            return keyed;
        }

        public String extra() {
            return extra;
        }

        /**
         * An extra gate nobody has woken yet: from the arrival room (side 0) it carries no one, until somebody gets to its far
         * end on their own and throws a pearl into that half.
         */
        public boolean asleep() {
            return extra != null && !awake;
        }

        /** Placed by world generation (a lattice link or an extra gate): its halves stand where generation put them until moved. */
        public boolean generated() {
            return lattice != null || extra != null;
        }
    }

    /** A loose half as an item carries it. */
    public record Loose(UUID pair, int side, int generation, int moves, boolean broken) {}

    public enum Refusal {
        NONE, NO_SUCH_PAIR, SEVERED, ALREADY_PLACED, BROKEN, PARTNER_PLACED, NOT_PLACED, CHAINED, PARTNER_MISSING, NOT_TUNED, NOT_ORPHANS, ASLEEP
    }

    public record Result<T>(T value, Refusal refusal) {
        public static <T> Result<T> ok(T v) {
            return new Result<>(v, Refusal.NONE);
        }

        public static <T> Result<T> no(Refusal r) {
            return new Result<>(null, r);
        }

        public boolean ok() {
            return refusal == Refusal.NONE;
        }
    }

    private final Map<UUID, Pair> pairs = new HashMap<>();
    private final int moveLimit;

    public RiftNetwork(int moveLimit) {
        this.moveLimit = Math.max(1, moveLimit);
    }

    public int moveLimit() {
        return moveLimit;
    }

    public Optional<Pair> pair(UUID id) {
        return Optional.ofNullable(pairs.get(id));
    }

    public Collection<Pair> pairs() {
        return Collections.unmodifiableCollection(pairs.values());
    }

    public Set<UUID> ids() {
        return Collections.unmodifiableSet(pairs.keySet());
    }

    /** Crack stage 0–3 for a number of moves: three stages spread over the move limit (6 moves: 2, 4, 6). */
    public static int crackStage(int moves, int moveLimit) {
        return Math.min(3, moves * 3 / Math.max(1, moveLimit));
    }

    public int crackStage(int moves) {
        return crackStage(moves, moveLimit);
    }

    // ---- creation ----

    /** A fresh pair from a Rift Gate item: side 0 placed at {@code at}; returns the Tether for side 1. */
    public Loose create(UUID id, Place at) {
        Pair p = new Pair(id);
        p.halves[0].placed = at;
        p.halves[0].everPlaced = true;
        pairs.put(id, p);
        return looseOf(p, 1);
    }

    /** A pre-placed satellite-to-Eyrie pair (chained), registered the first time either half is touched. */
    public Pair ensureLattice(UUID id, String latticeRef) {
        return pairs.computeIfAbsent(id, k -> {
            Pair p = new Pair(k);
            p.chained = true;
            p.lattice = latticeRef;
            p.halves[0].everPlaced = true;
            p.halves[1].everPlaced = true;
            return p;
        });
    }

    /** A satellite's extra gate pair, registered the first time either half is touched; {@code asleep}: until its far half is woken. */
    public Pair ensureExtra(UUID id, String extraRef, boolean asleep) {
        return pairs.computeIfAbsent(id, k -> {
            Pair p = new Pair(k);
            p.extra = extraRef;
            p.awake = !asleep;
            p.halves[0].everPlaced = true;
            p.halves[1].everPlaced = true;
            return p;
        });
    }

    /** Wakes a sleeping extra gate for everyone, for good; false if it was awake (or is no such gate). */
    public boolean wake(UUID id) {
        Pair p = pairs.get(id);
        if (p == null || !p.asleep()) return false;
        p.awake = true;
        return true;
    }

    /** Record where a pre-placed half was found (it was placed by world generation). */
    public void notePlaced(UUID id, int side, Place at) {
        Pair p = pairs.get(id);
        if (p == null) return;
        Half h = p.halves[side];
        if (h.placed == null) {
            h.placed = at;
            h.everPlaced = true;
        }
    }

    // ---- loose halves ----

    private Loose looseOf(Pair p, int side) {
        Half h = p.halves[side];
        return new Loose(p.id, side, p.generation, h.moves, h.broken);
    }

    /** Why a loose half can no longer be used, or NONE if it is the live Tether of its side. */
    public Refusal check(Loose l) {
        Pair p = pairs.get(l.pair());
        if (p == null) return Refusal.NO_SUCH_PAIR;
        if (l.generation() != p.generation) return Refusal.SEVERED;
        if (p.halves[l.side()].placed != null) return Refusal.ALREADY_PLACED;
        return Refusal.NONE;
    }

    /** The current state of a loose half (moves and broken may have changed, e.g. after repair). */
    public Loose refresh(Loose l) {
        Pair p = pairs.get(l.pair());
        return p == null ? l : looseOf(p, l.side());
    }

    // ---- place, mine, recall ----

    public Result<Pair> place(Loose l, Place at) {
        Refusal r = check(l);
        if (r != Refusal.NONE) return Result.no(r);
        Pair p = pairs.get(l.pair());
        Half h = p.halves[l.side()];
        if (h.broken) return Result.no(Refusal.BROKEN);
        if (h.everPlaced) h.moves++;
        h.everPlaced = true;
        h.placed = at;
        return Result.ok(p);
    }

    /** Mine the placed half on {@code side}: returns it as a loose half (broken once it has used up its moves). */
    public Result<Loose> mine(UUID id, int side) {
        Pair p = pairs.get(id);
        if (p == null) return Result.no(Refusal.NO_SUCH_PAIR);
        Half h = p.halves[side];
        if (h.placed == null) return Result.no(Refusal.NOT_PLACED);
        if (p.chained) return Result.no(Refusal.CHAINED);
        // Its near half can't be carried off to skip the way there; whoever takes the far one has been there.
        if (p.asleep() && side == SATELLITE_SIDE) return Result.no(Refusal.ASLEEP);
        p.awake = true;
        h.placed = null;
        h.moved = true;
        if (p.lattice != null) p.taken = true;
        if (h.moves >= moveLimit) h.broken = true;
        return Result.ok(looseOf(p, side));
    }

    /** A half vanished without being mined (replaced by a command, say): it is simply gone from that spot. */
    public void forget(UUID id, int side) {
        Pair p = pairs.get(id);
        if (p != null) {
            p.halves[side].placed = null;
            p.halves[side].moved = true;
        }
    }

    /** Recall from the Anchor on {@code anchorSide}: a fresh Tether for the other side; older ones are severed. */
    public Result<Loose> recall(UUID id, int anchorSide) {
        Pair p = pairs.get(id);
        if (p == null) return Result.no(Refusal.NO_SUCH_PAIR);
        if (p.halves[anchorSide].placed == null) return Result.no(Refusal.NOT_PLACED);
        if (p.halves[1 - anchorSide].placed != null) return Result.no(Refusal.PARTNER_PLACED);
        if (p.chained) return Result.no(Refusal.CHAINED);
        if (p.asleep() && anchorSide == SATELLITE_SIDE) return Result.no(Refusal.ASLEEP);
        // A half nobody has touched yet is not in the registry, but still stands where world generation put it.
        if (p.extra != null && !p.halves[1 - anchorSide].moved) return Result.no(Refusal.PARTNER_PLACED);
        p.awake = true;
        p.generation++;
        return Result.ok(looseOf(p, 1 - anchorSide));
    }

    // ---- tuning, repair, re-pairing, chains ----

    public boolean tune(UUID id, String dimension) {
        Pair p = pairs.get(id);
        if (p == null) return false;
        p.tuning = dimension;
        return true;
    }

    /**
     * The First mend a placed half beside their well (bestiary sphere 1): one move of wear off it. Returns its moves
     * after, or null if it is not placed or has no wear.
     */
    public Integer mendPlaced(UUID id, int side) {
        Pair p = pairs.get(id);
        if (p == null) return null;
        Half h = p.halves[side];
        if (h.placed == null || h.moves <= 0) return null;
        h.moves--;
        return h.moves;
    }

    /** XP Altar: clear the moves (and the break) of a loose half. */
    public Result<Loose> repair(Loose l) {
        Refusal r = check(l);
        if (r != Refusal.NONE) return Result.no(r);
        Half h = pairs.get(l.pair()).halves[l.side()];
        h.moves = 0;
        h.broken = false;
        return Result.ok(looseOf(pairs.get(l.pair()), l.side()));
    }

    /**
     * Two orphaned halves (each a placed half whose partner is not placed) placed side by side and struck with the
     * Tuning Fork become a new pair; their old pairs are dissolved, so any Tether still out for them is severed.
     */
    public Result<Pair> rePair(UUID a, int sideA, UUID b, int sideB, UUID newId) {
        Pair pa = pairs.get(a), pb = pairs.get(b);
        if (pa == null || pb == null || a.equals(b)) return Result.no(Refusal.NOT_ORPHANS);
        Half ha = pa.halves[sideA], hb = pb.halves[sideB];
        if (ha.placed == null || hb.placed == null || pa.halves[1 - sideA].placed != null || pb.halves[1 - sideB].placed != null
                || pa.chained || pb.chained || pa.asleep() || pb.asleep() || !ha.placed.adjacentTo(hb.placed))
            return Result.no(Refusal.NOT_ORPHANS);
        Pair n = new Pair(newId);
        copy(ha, n.halves[0]);
        copy(hb, n.halves[1]);
        pairs.remove(a);
        pairs.remove(b);
        pairs.put(newId, n);
        return Result.ok(n);
    }

    private static void copy(Half from, Half to) {
        to.placed = from.placed;
        to.moves = from.moves;
        to.everPlaced = true;
    }

    /** A Trial Key lights the link: unchained, and kept lit through any resummon. */
    public boolean unlockWithKey(UUID id) {
        if (!unchain(id)) return false;
        pairs.get(id).keyed = true;
        return true;
    }

    /** A dragon portal key opens a chained lattice link's satellite half (out to the Eyrie); false if it was not sealed. */
    public boolean openWithPortalKey(UUID id) {
        Pair p = pairs.get(id);
        if (p == null || !p.sealedOut(SATELLITE_SIDE)) return false;
        p.portalKeyed = true;
        return true;
    }

    public boolean unchain(UUID id) {
        Pair p = pairs.get(id);
        if (p == null || !p.chained) return false;
        p.chained = false;
        // Once a link has been lit (a Trial Key, the dragon's death) the arrival room's lock never comes back, even when a
        // resummon chains it again.
        p.portalKeyed = true;
        return true;
    }

    /**
     * A resummon re-chains a lit lattice link (docs/06, Permanence): unless it was travelled both ways, lit with a
     * Trial Key, or a player has taken one of its halves up. Returns whether it changed.
     */
    public boolean chain(UUID id) {
        Pair p = pairs.get(id);
        if (p == null || p.lattice == null || p.chained || p.permanent() || p.taken || p.keyed) return false;
        p.chained = true;
        return true;
    }

    // ---- travel ----

    /**
     * Whether a traveller at the placed half on {@code side} can cross to its partner; NONE if so. A chained lattice
     * link refuses only at its Eyrie half ({@link Pair#lockedFrom}).
     */
    public Refusal canTravel(UUID id, int side) {
        Pair p = pairs.get(id);
        if (p == null) return Refusal.NO_SUCH_PAIR;
        Half from = p.halves[side], to = p.halves[1 - side];
        if (from.placed == null) return Refusal.NOT_PLACED;
        if (p.lockedFrom(side)) return Refusal.CHAINED;
        if (p.asleep() && side == SATELLITE_SIDE) return Refusal.ASLEEP;
        if (to.placed == null) return Refusal.PARTNER_MISSING;
        if (!reaches(p, from.placed.dimension()) || !reaches(p, to.placed.dimension())) return Refusal.NOT_TUNED;
        return Refusal.NONE;
    }

    /** One thing a placed half still lacks before it carries a traveller (the Tuning Fork's reading). */
    public enum Need {
        /** Chained on the dragon's side (an Eyrie half): a Trial Key (or its dragon's death) lights the link. */
        CHAINS,
        /** Asleep: somebody has to reach its far end and wake it there. */
        ASLEEP,
        /** Its partner is broken: mend it at an XP Altar, then place it. */
        PARTNER_BROKEN,
        /** Its partner was placed once and taken up again: place it back, or fuse this orphan with another. */
        PARTNER_TAKEN,
        /** Its partner (the Tether) has never been placed. */
        PARTNER_UNPLACED,
        /** The pair must be tuned to {@code dimension} to work where a half stands. */
        TUNING,
        /** The halves stand in two different non-End dimensions: a pair holds one tuning, so one half must move. */
        ONE_WORLD
    }

    /** A need and, for {@link Need#TUNING}, the dimension the pair must be tuned to (else null). */
    public record Missing(Need need, String dimension) {}

    /**
     * What the placed half on {@code side} still lacks before the link works, in the order to fix it; empty when it is
     * complete. Empty too for a pair or half that does not exist (there is nothing to read).
     */
    public java.util.List<Missing> missing(UUID id, int side) {
        Pair p = pairs.get(id);
        java.util.List<Missing> out = new java.util.ArrayList<>();
        if (p == null || p.halves[side].placed == null) return out;
        Half here = p.halves[side], there = p.halves[1 - side];
        if (p.lockedFrom(side)) out.add(new Missing(Need.CHAINS, null));
        if (p.asleep() && side == SATELLITE_SIDE) out.add(new Missing(Need.ASLEEP, null));
        // A world-generated lattice half nobody has touched yet is not in the registry, but still stands where
        // generation put it (in the End), as SkyGraph.where reads it: it is there, not taken up.
        boolean untouchedLattice = there.placed == null && p.generated() && !there.moved && !there.broken;
        if (there.placed == null && !untouchedLattice)
            out.add(new Missing(there.broken ? Need.PARTNER_BROKEN : there.everPlaced ? Need.PARTNER_TAKEN : Need.PARTNER_UNPLACED, null));
        // Where the partner stands; null when it stands nowhere yet (it may go anywhere, so it sets no world of its own).
        String a = here.placed.dimension(), b = there.placed != null ? there.placed.dimension() : untouchedLattice ? END : null;
        if (b != null && !END.equals(a) && !END.equals(b) && !a.equals(b)) out.add(new Missing(Need.ONE_WORLD, null));
        else {
            String need = !END.equals(a) ? a : b;
            if (need != null && !END.equals(need) && !need.equals(p.tuning)) out.add(new Missing(Need.TUNING, need));
        }
        return out;
    }

    /** A pair always works in the End; elsewhere only in the dimension it is tuned to. */
    public static boolean reaches(Pair p, String dimension) {
        return END.equals(dimension) || dimension.equals(p.tuning);
    }

    public void noteTravel(UUID id, int fromSide) {
        Pair p = pairs.get(id);
        if (p != null) p.travelled[fromSide] = true;
    }

    // ---- persistence helpers (used by RiftRegistry) ----

    public Pair restore(UUID id) {
        return pairs.computeIfAbsent(id, Pair::new);
    }

    public static void restoreHalf(Half h, Place placed, int moves, boolean everPlaced, boolean broken, boolean moved) {
        h.moved = moved;
        h.placed = placed;
        h.moves = moves;
        h.everPlaced = everPlaced;
        h.broken = broken;
    }

    public static void restorePortalKeyed(Pair p, boolean portalKeyed) {
        p.portalKeyed = portalKeyed;
    }

    public static void restoreExtra(Pair p, String extra, boolean awake) {
        p.awake = awake;
        p.extra = extra;
    }

    public static void restorePair(Pair p, int generation, String tuning, boolean chained, boolean t0, boolean t1, String lattice, boolean taken, boolean keyed) {
        p.taken = taken;
        p.keyed = keyed;
        p.generation = generation;
        p.tuning = tuning;
        p.chained = chained;
        p.travelled[0] = t0;
        p.travelled[1] = t1;
        p.lattice = lattice;
    }
}
