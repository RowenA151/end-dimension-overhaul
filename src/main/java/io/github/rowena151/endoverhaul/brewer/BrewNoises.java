package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;

/** What a Brewer's and an Ingestor's clips of {@code scripts/models/brew_pastimes.py} sound like, tick by tick. */
public final class BrewNoises {
    private BrewNoises() {}

    private record Noise(int at, Supplier<SoundEvent> what, float volume, float pitch) {}

    private static Noise n(int at, Supplier<SoundEvent> what, double volume, double pitch) {
        return new Noise(at, what, (float) volume, (float) pitch);
    }

    private static final Supplier<SoundEvent> TALK = ModSounds.END_BREWER_AMBIENT, PEG = ModSounds.END_BREWER_STEP, SWALLOW = ModSounds.END_BREWER_DRINK, SLOP = ModSounds.END_BREWER_FILL,
            NO = ModSounds.END_BREWER_REFUSE, POP = ModSounds.END_BREWER_GIVE, KNOCK = ModSounds.END_BREWER_READY, BUBBLE = ModSounds.END_BREWER_BREW,
            MOAN = ModSounds.INGESTOR_AMBIENT, GULP = ModSounds.INGESTOR_GULP, FOOT = ModSounds.INGESTOR_STEP, SNORT = ModSounds.INGESTOR_REFUSE, SLOSH = ModSounds.INGESTOR_POUR, CREAK = ModSounds.INGESTOR_GROW;

    private static final Map<String, List<Noise>> NOISES = Map.ofEntries(
            Map.entry("take_sweet", List.of(n(8, TALK, 0.4, 1.6), n(24, PEG, 0.8, 1.2), n(29, SWALLOW, 0.7, 1.1), n(45, TALK, 0.8, 1.35))),
            Map.entry("take_bitter", List.of(n(8, TALK, 0.4, 1.5), n(11, NO, 0.4, 1.4), n(24, PEG, 0.8, 1.1), n(28, SWALLOW, 0.7, 0.9), n(39, NO, 0.8, 0.8))),
            Map.entry("take_fizz", List.of(n(8, TALK, 0.4, 1.6), n(24, PEG, 0.8, 1.2), n(30, SLOP, 0.7, 1.3), n(39, POP, 1, 1.2), n(45, PEG, 1, 0.8), n(53, PEG, 0.6, 1.4))),
            Map.entry("take_glug", List.of(n(8, TALK, 0.4, 1.6), n(24, SWALLOW, 0.9, 1.0), n(31, SWALLOW, 0.8, 1.1), n(37, SWALLOW, 0.8, 1.2), n(46, PEG, 0.8, 1.2), n(54, TALK, 0.7, 1.2))),
            Map.entry("take_chew", List.of(n(8, TALK, 0.4, 1.6), n(24, PEG, 0.8, 1.2), n(30, SLOP, 0.4, 0.8), n(37, SLOP, 0.4, 0.9), n(44, SLOP, 0.4, 0.8), n(50, SWALLOW, 0.9, 0.9), n(63, BUBBLE, 1, 1.2))),
            Map.entry("take_gel", List.of(n(8, TALK, 0.4, 1.6), n(24, SWALLOW, 1, 1.0), n(33, SLOP, 0.6, 1.2), n(43, SLOP, 0.45, 1.3), n(53, SLOP, 0.3, 1.4))),
            Map.entry("refuse", List.of(n(6, TALK, 0.4, 1.5), n(31, SWALLOW, 0.35, 0.6))),
            Map.entry("brew_tend", List.of(n(8, SLOP, 0.35, 1.0), n(20, SLOP, 0.35, 1.1), n(32, SLOP, 0.3, 1.2), n(44, SWALLOW, 0.4, 1.4), n(58, SLOP, 0.35, 1.1))),
            Map.entry("brew_check", List.of(n(9, BUBBLE, 0.6, 1.4), n(20, TALK, 0.4, 1.5), n(46, PEG, 0.9, 1.2))),
            Map.entry("brew_hiccup", List.of(n(7, POP, 0.8, 1.3), n(11, PEG, 0.9, 0.8), n(34, POP, 0.55, 1.5), n(38, PEG, 0.6, 1.0))),
            Map.entry("brew_hold", List.of(n(1, BUBBLE, 1, 1.4), n(8, PEG, 1, 1.4), n(12, BUBBLE, 0.8, 1.6), n(18, PEG, 1, 1.3), n(26, SLOP, 0.5, 0.7), n(42, SWALLOW, 0.4, 0.6))),
            Map.entry("brew_listen", List.of(n(32, KNOCK, 0.4, 0.8))),
            Map.entry("brew_done", List.of(n(8, TALK, 0.5, 0.75), n(BrewShow.BIRTHS[0], POP, 0.5, 1.2), n(BrewShow.BIRTHS[1], POP, 0.55, 1.1), n(BrewShow.BIRTHS[2], POP, 0.8, 0.95), n(36, SWALLOW, 0.4, 0.6), n(58, TALK, 0.8, 1.3))),
            Map.entry("give_clump", List.of(n(9, PEG, 0.7, 1.2), n(29, TALK, 0.6, 1.3))),
            Map.entry("give_last", List.of(n(11, TALK, 0.4, 1.4), n(38, SLOP, 0.5, 1.2), n(50, SWALLOW, 0.5, 0.55))),
            Map.entry("want_reach", List.of(n(5, TALK, 0.8, 1.45), n(22, PEG, 1, 0.9), n(34, TALK, 0.6, 1.6))),
            Map.entry("want_no_more", List.of(n(20, SWALLOW, 0.5, 0.6), n(30, PEG, 0.25, 1.6), n(38, PEG, 0.25, 1.7))),
            Map.entry("peer_bottle", List.of(n(9, TALK, 0.4, 1.5), n(44, NO, 0.5, 1.2))),
            Map.entry("sniff_off", List.of(n(34, TALK, 0.4, 0.8))),
            Map.entry("shrink_blade", List.of(n(1, NO, 0.7, 1.5), n(3, PEG, 0.9, 0.8), n(10, PEG, 0.5, 1.2), n(13, PEG, 0.5, 1.3), n(17, PEG, 0.5, 1.2))),
            Map.entry("cage_doubt", List.of(n(3, NO, 0.4, 1.3), n(28, PEG, 0.6, 1.1), n(46, NO, 0.5, 1.5))),
            Map.entry("clump_proud", List.of(n(3, TALK, 0.6, 1.5), n(38, TALK, 0.8, 1.2))),
            Map.entry("powder_sneeze", List.of(n(17, TALK, 0.4, 1.7), n(27, TALK, 0.5, 1.8), n(31, POP, 0.9, 0.8), n(33, SLOP, 0.7, 1.2))),
            Map.entry("work_glance", List.of(n(3, NO, 0.35, 1.3))),
            Map.entry("peer_up", List.of(n(4, TALK, 0.5, 1.35), n(39, TALK, 0.4, 1.6))),
            Map.entry("edge_peer", List.of(n(24, NO, 0.6, 1.5), n(36, PEG, 1, 0.7), n(37, SLOP, 0.7, 1.1), n(72, TALK, 0.4, 1.2))),
            Map.entry("herb_taste", List.of(n(35, PEG, 0.2, 1.7), n(41, PEG, 0.2, 1.8), n(47, NO, 0.5, 1.2), n(80, TALK, 0.4, 1.4))),
            Map.entry("one_peg", List.of(n(21, PEG, 0.8, 0.9), n(62, TALK, 0.5, 1.5), n(76, PEG, 1, 0.7), n(77, SLOP, 0.6, 1.2))),
            Map.entry("ring_rim", List.of(n(9, KNOCK, 0.4, 1.1), n(27, KNOCK, 0.4, 0.8), n(45, KNOCK, 0.6, 0.8))),
            Map.entry("wall_rub", List.of(n(12, PEG, 0.3, 0.7), n(22, PEG, 0.3, 0.75), n(32, PEG, 0.3, 0.7), n(42, PEG, 0.35, 0.8), n(48, PEG, 0.35, 0.8), n(54, PEG, 0.35, 0.8), n(66, TALK, 0.5, 0.9))),
            Map.entry("tear_dip", List.of(n(50, NO, 0.6, 1.5), n(56, SLOP, 0.3, 1.5), n(70, SLOP, 0.3, 1.6))),
            Map.entry("bowl_show", List.of(n(8, TALK, 0.6, 1.2), n(43, PEG, 0.8, 0.9))),
            Map.entry("bowl_look", List.of(n(51, TALK, 0.5, 1.0))),
            Map.entry("big_stare", List.of(n(6, TALK, 0.5, 1.5), n(57, SWALLOW, 0.8, 0.6), n(59, PEG, 0.8, 0.8))),
            // the Ingestor
            Map.entry("eat", List.of(n(3, MOAN, 0.7, 1.1), n(19, FOOT, 0.7, 1.3), n(31, GULP, 1, 1), n(42, SLOSH, 0.5, 0.8), n(52, FOOT, 0.4, 1.4), n(62, FOOT, 0.35, 1.4))),
            Map.entry("grow_one", List.of(n(10, CREAK, 1, 1), n(39, SNORT, 0.5, 0.8))),
            Map.entry("grown_full", List.of(n(3, CREAK, 1, 0.8), n(20, SLOSH, 0.4, 0.7), n(44, SNORT, 0.9, 0.7))),
            Map.entry("heave", List.of(n(6, MOAN, 0.8, 0.8), n(17, MOAN, 0.9, 0.7), n(22, GULP, 1, 0.8), n(24, SLOSH, 0.6, 1.1))),
            Map.entry("reach_low", List.of(n(4, MOAN, 0.9, 1.15), n(18, FOOT, 0.35, 1.5), n(28, FOOT, 0.35, 1.5), n(54, SNORT, 0.8, 0.9))),
            Map.entry("hunch", List.of(n(3, FOOT, 1.1, 0.7), n(34, SNORT, 1, 0.65))),
            Map.entry("brim", List.of(n(12, SLOSH, 0.5, 0.7), n(46, SLOSH, 0.35, 0.9))),
            Map.entry("nose_off", List.of(n(4, MOAN, 0.6, 1.1), n(33, SNORT, 0.6, 0.9))),
            Map.entry("edge_look", List.of(n(10, FOOT, 0.4, 1.2), n(38, SLOSH, 0.6, 0.7), n(48, MOAN, 0.9, 1.2), n(76, FOOT, 0.7, 0.9), n(85, FOOT, 0.7, 0.9), n(94, FOOT, 0.7, 0.9))),
            Map.entry("wall_lean", List.of(n(18, FOOT, 0.35, 0.7), n(28, FOOT, 0.35, 0.7), n(38, FOOT, 0.35, 0.7), n(48, FOOT, 0.35, 0.7), n(64, MOAN, 0.8, 0.7))),
            Map.entry("pool_wash", List.of(n(21, GULP, 0.5, 1.4), n(27, GULP, 0.5, 1.4), n(33, GULP, 0.5, 1.4), n(55, SLOSH, 0.4, 1.3), n(65, SLOSH, 0.4, 1.4), n(87, SNORT, 1, 1.1), n(88, SLOSH, 0.8, 1.2))),
            Map.entry("lip_bubble", List.of(n(21, SNORT, 0.6, 1.4), n(42, MOAN, 0.4, 0.8), n(60, CREAK, 0.6, 1.4), n(76, SNORT, 1.2, 0.8), n(77, SLOSH, 0.5, 1.2))),
            Map.entry("stone_rest", List.of(n(10, FOOT, 0.5, 1.1), n(25, FOOT, 0.9, 0.9), n(52, FOOT, 0.7, 0.6), n(66, MOAN, 0.7, 0.65))),
            Map.entry("bend_over", List.of(n(10, MOAN, 0.7, 0.9), n(50, SNORT, 0.9, 0.9))));

    /** {@code t}: ticks into {@code clip}. */
    public static void tick(Mob me, String clip, int t) {
        List<Noise> all = NOISES.get(clip);
        if (all == null) return;
        for (Noise s : all) if (s.at == t) say(me, s.what, s.volume, s.pitch);
    }

    static void say(Mob me, Supplier<SoundEvent> what, float volume, float pitch) {
        float young = me.isBaby() ? 1.35F : 1;
        me.level().playSound(null, me.getX(), me.getY() + me.getBbHeight() / 2, me.getZ(), what.get(), me.getSoundSource(), volume, pitch * young * (0.95F + me.getRandom().nextFloat() * 0.1F));
    }
}
