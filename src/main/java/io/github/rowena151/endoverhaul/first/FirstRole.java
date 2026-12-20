package io.github.rowena151.endoverhaul.first;

import java.util.List;

/**
 * The First's roles (research/end-ecosystem-blocks-v2-2026-12-15.md, "The First: roles"). One body for all of them;
 * the role shows in what it wears (its own pieces on the model), its markings, posture and size, and Jade names it. Pure: which role a village's next First takes.
 */
public enum FirstRole {
    /** No village role: a colonist, or a First from before roles. */
    NONE("none"),
    /** One per village: stands at the well; offerings only count while it is there. */
    WELLKEEPER("wellkeeper"),
    /** Repairs a Broken Rift Gate for one bottle of First Liquid. */
    MENDER("mender"),
    /** Carries stray XP orbs to the well: the well's Bottle o' Enchanting cooldown is halved. */
    GATHERER("gatherer"),
    /** Walks to the edge of the well's ground; given a Bottled Void Mote it walks you to the nearest other well. */
    WAYFINDER("wayfinder"),
    /** Leads the hunt when an Aberrant appears; the others follow. */
    MOURNER("mourner"),
    /** Rare, big villages only: offerings in its village roll one step more generous. */
    ELDER("elder");

    private final String id;

    FirstRole(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** The most groups of model pieces any role wears (see scripts/models/first_roles.py). */
    public static final int MODEL_GROUPS = 3;

    /** The name of this role's {@code i}th group of pieces on the First's model: a bone shown only on its wearers. */
    public String modelBone(int i) {
        return "role_" + id + "_" + i;
    }

    public static FirstRole byId(int ordinal) {
        FirstRole[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : NONE;
    }

    public static FirstRole byName(String id) {
        for (FirstRole r : values()) if (r.id.equals(id)) return r;
        return NONE;
    }

    /** The ordinary roles a village fills after its Wellkeeper, before any repeats. */
    private static final FirstRole[] POOL = {MOURNER, MENDER, GATHERER, WAYFINDER};

    /**
     * The role the next First of a village takes, given the roles its living members hold now, the village's number
     * ({@code population}) and two uniform rolls in [0, 1). The Wellkeeper comes first; then, in a big village
     * ({@code population >= elderMinPopulation}), sometimes an Elder; then each of the ordinary roles once, in an
     * order the roll shuffles; then repeats of them.
     */
    public static FirstRole next(List<FirstRole> held, int population, int elderMinPopulation, double elderChance, double roll, double elderRoll) {
        if (!held.contains(WELLKEEPER)) return WELLKEEPER;
        if (population >= elderMinPopulation && !held.contains(ELDER) && elderRoll < elderChance) return ELDER;
        int start = (int) Math.floor(Math.max(0, Math.min(0.999999, roll)) * POOL.length);
        for (int i = 0; i < POOL.length; i++) {
            FirstRole r = POOL[(start + i) % POOL.length];
            if (!held.contains(r)) return r;
        }
        return POOL[start];
    }

    /**
     * Who takes the Wellkeeper's place: the first member holding a repeated role, else one with no role, else any
     * ordinary role, never an Elder unless it is the only one left. -1 if there is no one.
     */
    public static int successor(List<FirstRole> members) {
        for (int i = 0; i < members.size(); i++) {
            FirstRole r = members.get(i);
            if (r != WELLKEEPER && r != ELDER && members.indexOf(r) != i) return i;
        }
        int none = members.indexOf(NONE);
        if (none >= 0) return none;
        for (FirstRole r : new FirstRole[] {GATHERER, WAYFINDER, MENDER, MOURNER, ELDER}) {
            int i = members.indexOf(r);
            if (i >= 0) return i;
        }
        return -1;
    }
}
