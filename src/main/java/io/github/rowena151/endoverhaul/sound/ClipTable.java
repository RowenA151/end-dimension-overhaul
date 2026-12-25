package io.github.rowena151.endoverhaul.sound;

import io.github.rowena151.endoverhaul.sound.SmallTable.Kind;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a creature's one-off clips sound like: a yawn, a stretch, a shake, a greeting. By the words in the clip's name, so a
 * new clip is heard without a line here, and timed by the clip's own motion ({@link ClipPeaks}), so it stays in time when
 * the clip changes. Attacks and what else the server sounds have no word here. Pure data (no Minecraft types).
 */
public final class ClipTable {
    private ClipTable() {}

    /**
     * @param most  how many of the clip's moments sound
     * @param first the first moment rather than the strongest: a voice comes as the head starts up
     * @param pitch of the usual sound of this kind
     */
    public record Cue(Kind kind, int most, boolean first, float volume, float pitch) {}

    private static final Cue GREET = new Cue(Kind.GREET, 1, true, 1, 1);
    private static final Cue PLAY = new Cue(Kind.MURMUR, 2, false, 1.3F, 1.12F);
    /** Timed by the jaw where there is one. */
    public static final Cue YAWN = new Cue(Kind.BREATH, 1, true, 1.6F, 0.75F);
    private static final Cue SNIFF = new Cue(Kind.BREATH, 2, false, 1.1F, 1.25F);
    private static final Cue SNEEZE = new Cue(Kind.BREATH, 1, false, 1.6F, 1.4F);
    private static final Cue START = new Cue(Kind.FIDGET, 1, true, 1.1F, 1);
    private static final Cue PICK = new Cue(Kind.FIDGET, 3, false, 1, 1);
    private static final Cue SHAKE = new Cue(Kind.SHIFT, 2, false, 1.3F, 1.1F);
    private static final Cue MOVE = new Cue(Kind.SHIFT, 1, false, 1, 1);

    private static final Map<String, Cue> WORDS = Map.ofEntries(
            Map.entry("greet", GREET), Map.entry("glad", GREET), Map.entry("display", GREET),
            Map.entry("play", PLAY),
            Map.entry("yawn", YAWN),
            Map.entry("sniff", SNIFF), Map.entry("scent", SNIFF), Map.entry("taste", SNIFF), Map.entry("gust", SNIFF),
            Map.entry("perk", START), Map.entry("up", START), Map.entry("notice", START), Map.entry("heed", START), Map.entry("peek", START),
            Map.entry("groom", PICK), Map.entry("preen", PICK), Map.entry("scratch", PICK), Map.entry("polish", PICK), Map.entry("tend", PICK), Map.entry("lick", PICK),
            Map.entry("wrists", PICK), Map.entry("hands", PICK), Map.entry("pick", PICK), Map.entry("twitch", PICK), Map.entry("sift", PICK), Map.entry("comb", PICK),
            Map.entry("shake", SHAKE), Map.entry("shiver", SHAKE), Map.entry("ruffle", SHAKE), Map.entry("rattle", SHAKE), Map.entry("bury", SHAKE),
            Map.entry("bristle", SHAKE), Map.entry("itch", PICK), Map.entry("bump", SHAKE), Map.entry("splash", MOVE), Map.entry("sneeze", SNEEZE), Map.entry("gnaw", PICK), Map.entry("rub", PICK), Map.entry("wonder", START), Map.entry("listen", START),
            Map.entry("feet", MOVE), Map.entry("sweep", MOVE), Map.entry("flick", MOVE), Map.entry("practise", MOVE), Map.entry("unfurl", MOVE), Map.entry("sail", MOVE),
            Map.entry("stretch", MOVE), Map.entry("sprawl", MOVE), Map.entry("wake", MOVE),
            Map.entry("tussle", MOVE), Map.entry("raise", MOVE), Map.entry("belly", MOVE), Map.entry("stem", MOVE), Map.entry("plunge", MOVE), Map.entry("spiral", MOVE));

    /** First words of the variants a creature plays now and then over its base pose: one with no word of its own is heard as a move. */
    private static final List<String> BASES = List.of("idle", "free", "glide", "rest", "cling", "lurk", "sink", "drift", "dormant", "perch", "hover", "watched");

    /** What {@code clip} ("idle_yawn") sounds like, or null for nothing. Poses that go round never come here. */
    public static Cue of(String clip) {
        String[] words = clip.toLowerCase(Locale.ROOT).split("_");
        if (words[words.length - 1].equals("hurt") || words[words.length - 1].equals("roar")) return null; // they have their own
        for (int i = words.length - 1; i >= 0; i--) {
            Cue c = WORDS.get(words[i]);
            if (c == null) continue;
            String before = i > 0 ? words[i - 1] : "";
            if (words[i].equals("up") && !before.equals("look") && !before.equals("idle") || words[i].equals("sweep") && !before.equals("tail")) continue; // swell_up, the Keeper's sweep
            return c;
        }
        return words.length > 1 && BASES.contains(words[0]) && !words[1].equals("walk") && !words[1].equals("idle") ? MOVE : null;
    }
}
