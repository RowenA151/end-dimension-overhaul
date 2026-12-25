package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;

/**
 * What a kind of creature is like among others (2026-12-22). Every kind listed here also turns to sounds; one that is not
 * listed (the First, the sky's fish and dragons, the bosses) runs only what its own class gives it.
 *
 * @param ahead how far a grown one's model reaches past its hit box at the front, blocks: it stops that much sooner, so heads meet and bodies don't
 * @param free whether it has time for company now, by its own class's business (brewing, feeding, sitting to order)
 */
public record Nature(Set<Trait> traits, double ahead, Predicate<PathfinderMob> free) {
    public enum Trait {
        /** Keeps with its kind and bolts when one of them does. */
        HERD,
        /** Walks up to another of its kind now and then. */
        GREETS,
        /** Its young chase each other. */
        PLAYS,
        /** Grown ones chase each other too. */
        FROLICS,
        /** Sleeps when left in peace. */
        DOZES,
        /** Sleeps only while another of its kind near it keeps watch, sees nobody till it wakes, and is woken when the watch finds somebody. */
        GUARDS,
        /** Sleeps only at its nest. */
        NESTS,
        /** Comes to look at a player who stands still. */
        CURIOUS,
        /** Calls, and is answered. */
        CALLS,
        /** Goes still while a dragon passes over. */
        DREADS,
        /** Catches small prey. */
        STALKS,
        /** Flies to a light in a player's hand. */
        LIGHT
    }

    public boolean has(Trait t) {
        return traits.contains(t);
    }

    private static Map<EntityType<?>, Nature> all;

    /** The nature of {@code type}; null for a creature that has none. */
    @Nullable
    public static Nature of(EntityType<?> type) {
        if (all == null) all = build();
        return all.get(type);
    }

    private static Nature of(double ahead, Predicate<PathfinderMob> free, Trait first, Trait... more) {
        return new Nature(EnumSet.of(first, more), ahead, free);
    }

    private static Map<EntityType<?>, Nature> build() {
        Map<EntityType<?>, Nature> m = new HashMap<>();
        Predicate<PathfinderMob> always = e -> true;
        m.put(ModPrey.SCUTTER.get(), of(0.4, always, Trait.HERD, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CALLS, Trait.DREADS));
        m.put(ModVariants.GALE_SCUTTER.get(), of(0.4, e -> !(e instanceof io.github.rowena151.endoverhaul.variant.GaleScutter s) || !s.flying(), Trait.HERD, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CALLS, Trait.DREADS));
        m.put(ModVariants.HUSHED_SCUTTER.get(), of(0.4, always, Trait.HERD, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CALLS));
        m.put(ModPrey.SHARDMOLE.get(), of(0.3, always, Trait.HERD, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CALLS, Trait.DREADS));
        m.put(ModVariants.STORM_SHARDMOLE.get(), of(0.3, e -> !(e instanceof io.github.rowena151.endoverhaul.variant.StormShardmole s) || !s.hanging(), Trait.HERD, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CALLS, Trait.DREADS));
        // it sleeps on its perch (ChorusMoth.SettleGoal)
        m.put(ModPrey.CHORUS_MOTH.get(), of(0, always, Trait.LIGHT));
        m.put(ModVaulters.VAULTER.get(), of(1.4, e -> !(e instanceof Vaulter v) || !v.isOrderedToSit() && v.charge() == 0 && !v.guarding(),
                Trait.HERD, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CURIOUS, Trait.CALLS, Trait.DREADS));
        m.put(ModGrazers.BREATH_GRAZER.get(), of(0.7, e -> !(e instanceof BreathGrazer g) || !g.isFeeding(), Trait.GREETS, Trait.PLAYS, Trait.CALLS));
        m.put(ModPuffwisps.PUFFWISP.get(), of(0.2, e -> !(e instanceof Puffwisp p) || !p.giant() && p.skyHome() == null,
                Trait.GREETS, Trait.DOZES, Trait.CURIOUS, Trait.CALLS, Trait.DREADS));
        m.put(io.github.rowena151.endoverhaul.registry.ModBrewer.END_BREWER.get(), of(0.1, e -> !(e instanceof EndBrewer b) || (b.state() == EndBrewer.IDLE || b.feral() && b.state() == EndBrewer.READY && !b.overfull()) && b.change() == EndBrewer.STEADY,
                Trait.GREETS, Trait.DOZES, Trait.CURIOUS, Trait.CALLS, Trait.DREADS));
        m.put(ModCrawlers.CHORUS_CRAWLER.get(), of(0.3, always, Trait.GREETS, Trait.PLAYS, Trait.DOZES, Trait.CURIOUS, Trait.CALLS, Trait.DREADS));
        m.put(io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), of(0.3, always, Trait.GREETS, Trait.PLAYS, Trait.FROLICS,
                Trait.DOZES, Trait.GUARDS, Trait.CALLS, Trait.STALKS));
        m.put(io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), of(0.3, always, Trait.DOZES, Trait.GUARDS, Trait.NESTS));
        m.put(io.github.rowena151.endoverhaul.registry.ModShellless.SHELLLESS.get(), of(0.2, e -> !(e instanceof ShelllessShulker s) || !s.lodged(), Trait.GREETS, Trait.DOZES));
        Nature crab = of(0.5, e -> !(e instanceof io.github.rowena151.endoverhaul.boneshoals.Knucklebone k) || k.free() && k.getTarget() == null && !k.company().busy(),
                Trait.CALLS); // greeting and dread are its own: CrabCompany
        m.put(io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get(), crab);
        m.put(ModVariants.EGGSHELL_KNUCKLEBONE.get(), crab);
        return Map.copyOf(m);
    }
}
