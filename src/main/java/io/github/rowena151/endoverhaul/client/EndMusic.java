package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boss.SummonedBoss;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MusicConfig;
import io.github.rowena151.endoverhaul.domain.DomainSync;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.skylife.SkyHold;
import io.github.rowena151.endoverhaul.sound.MusicBook;
import io.github.rowena151.endoverhaul.sound.MusicPicker;
import io.github.rowena151.endoverhaul.weather.WeatherKind;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The End's music (docs/16). Every biome has a mood, every mood its pieces ({@link MusicBook}); which one comes, and when,
 * is left to chance, but never the same few in a row. A living domain mixes its own pieces into the biome's. A piece plays
 * on for a while after you leave its place, then fades. The dragon and the Keeper have their own, and so does a dragon's death. Now and then a creature near you, or what you hold, brings in a
 * short phrase, tuned to the piece that is playing. A dead Breath Fen has none. The Lattice
 * and the Hush silence all of it (LatticeClient and WeatherClient run after this).
 */
public final class EndMusic {
    private EndMusic() {}

    private static final String FIGHT = "fight", KEEPER = "keeper", AFTER = "after", DOMAIN = "domain", SKY = "sky", SILENT = "";
    private static MusicBook book = MusicBook.EMPTY;
    private static final RandomSource RANDOM = RandomSource.create();
    /** The piece that plays, or the last one that did. */
    @Nullable private static EndTrack playing;
    @Nullable private static EndTrack phrase;
    private static final Deque<String> recent = new ArrayDeque<>();
    @Nullable private static String next;
    private static String nextMood = SILENT;
    /** A dragon died in the fight just heard: until this tick of the clock, its own piece comes next. */
    private static long fellUntil;
    private static int away;
    private static long clock, phraseAt;
    private static final Map<String, Long> heard = new HashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, EndMusic::onSelect);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    static void load(ResourceManager files) {
        next = null;
        try (var in = files.openAsReader(EndOverhaul.id("music.json"))) {
            book = MusicBook.read(in);
        } catch (IOException | RuntimeException e) {
            book = MusicBook.EMPTY;
            EndOverhaul.LOGGER.error("No End music: music.json can't be read", e);
        }
    }

    // ------------------------------------------------------------------------------------------- pieces

    private static void onSelect(SelectMusicEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            fellUntil = 0;
            return;
        }
        Music original = e.getOriginalMusic();
        boolean end = mc.level.dimension() == Level.END;
        String foe = foe(mc);
        if (!EndOverhaulConfig.endMusic()) { // vanilla's music; but its dragon theme is not the Keeper's
            if (original == Musics.END_BOSS && foe != null && !FIGHT.equals(foe)) e.setMusic(Musics.END);
            return;
        }
        boolean fight = foe != null;
        if (!fight && !end) { // the Keeper's halls are in the Overworld too
            if (ours(e.getPlayingMusic()) && playing != null) playing.leave();
            fellUntil = 0;
            return;
        }
        if (!fight && original != Musics.END) return; // a menu or screen's own music
        if (fight && dragonDying(mc)) fellUntil = clock + MusicConfig.afterWithin();
        boolean fell = clock < fellUntil;
        String biome = fight ? foe : biomeMood(mc);
        if (biome == null) { // a biome with no mood of its own: vanilla's End music, once ours has played out
            if (ours(e.getPlayingMusic())) e.setMusic(new Music(SoundEvents.MUSIC_END, original.getMinDelay(), original.getMaxDelay(), false));
            return;
        }
        boolean living = !fight && !biome.isEmpty() && !SkyHold.inSky(mc.level, mc.player.position()) && life(mc) >= EndOverhaulConfig.lifeMusicMin();
        Map<String, Integer> pieces = living ? MusicPicker.blend(book.mood(DOMAIN), MusicConfig.domainShare(), book.mood(biome)) : book.mood(biome);
        String mood = living ? biome + "+" : biome;
        boolean after = !fight && !pieces.isEmpty() && (fell || playing != null && ours(e.getPlayingMusic()) && book.mood(AFTER).containsKey(playing.id));
        if (after) {
            pieces = book.mood(AFTER);
            mood = AFTER;
        }

        boolean ours = ours(e.getPlayingMusic());
        if (ours && playing != null) {
            if (pieces.containsKey(playing.id)) {
                away = 0;
                playing.stay();
            } else if (++away > MusicConfig.leaveTicks() || pieces.isEmpty() || !biomePiece(playing.id)) {
                if (!playing.leaving()) EndOverhaul.LOGGER.debug("End music: {} fades ({})", playing.id, mood);
                playing.leave();
            }
        }
        if (pieces.isEmpty()) {
            // Silence that still counts: null music would zero the delay, and music would start the moment you stepped out.
            e.setMusic(new Music(ModSounds.MUSIC_SILENCE, MusicConfig.minDelay(true), MusicConfig.maxDelay(true), !ours));
            next = null;
            return;
        }
        if (next == null || !mood.equals(nextMood)) {
            next = MusicPicker.pick(pieces, recent, RANDOM::nextDouble);
            nextMood = mood;
        }
        if (after && fell) {
            e.setMusic(new Music(event(next), MusicConfig.afterDelay(), MusicConfig.afterDelay(), !ours));
            return;
        }
        boolean quiet = book.quiet().contains(biome);
        e.setMusic(fight ? new Music(event(next), 0, 0, !(ours && playing != null && pieces.containsKey(playing.id)))
                : new Music(event(next), MusicConfig.minDelay(quiet), MusicConfig.maxDelay(quiet), !ours));
    }

    /** Whose fight the boss bar is asking music for: the Keeper's, that of a boss somebody called, the dragon's, or nobody's (null). */
    @Nullable
    private static String foe(Minecraft mc) {
        if (!mc.gui.getBossOverlay().shouldPlayMusic()) return null;
        double r = EndOverhaulConfig.keeperBossBarRange() * 2.0; // the bar itself says the fight is on; this only finds whose
        if (!mc.level.getEntitiesOfClass(ThresholdKeeper.class, mc.player.getBoundingBox().inflate(r), k -> k.syncedPhase() != ThresholdKeeper.DORMANT).isEmpty()) return KEEPER;
        SummonedBoss called = null;
        for (SummonedBoss b : mc.level.getEntitiesOfClass(SummonedBoss.class, mc.player.getBoundingBox().inflate(EndOverhaulConfig.dragonBarRange())))
            if (called == null || b.distanceToSqr(mc.player) < called.distanceToSqr(mc.player)) called = b;
        String own = called == null ? null : BuiltInRegistries.ENTITY_TYPE.getKey(called.getType()).getPath();
        if (own != null && !book.mood(own).isEmpty()) return own;
        return mc.level.dimension() == Level.END ? FIGHT : null;
    }

    /** Not a fight's own piece, which ends with the fight. */
    private static boolean biomePiece(String id) {
        return !id.startsWith("fight_") && !id.startsWith("boss_");
    }

    private static boolean dragonDying(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof ClusterDragon d && d.isDeadOrDying()) return true;
        return false;
    }

    private static Holder<SoundEvent> event(String track) {
        return Holder.direct(SoundEvent.createVariableRangeEvent(EndOverhaul.id("music.end." + track)));
    }

    private static boolean ours(@Nullable SoundInstance current) {
        return current instanceof EndTrack;
    }

    /** Vanilla's music manager starts a piece: ours go through a sound that can fade (MusicManagerMixin). Null: not ours. */
    @Nullable
    public static SoundInstance start(Music music) {
        if (next == null || !music.getEvent().value().getLocation().equals(EndOverhaul.id("music.end." + next))) return null;
        playing = new EndTrack(next, music.getEvent().value(), 1, 1);
        away = 0;
        if (nextMood.equals(AFTER)) fellUntil = 0;
        if (phrase != null) phrase.leave(); // it was not tuned to this piece
        recent.addLast(next);
        while (recent.size() > MusicConfig.noRepeat()) recent.removeFirst();
        next = null;
        EndOverhaul.LOGGER.debug("End music: {} ({})", playing.id, nextMood);
        return playing;
    }

    private static double life(Minecraft mc) {
        return DomainSync.clientLife(mc.level.dimension(), mc.player.getX(), mc.player.getZ());
    }

    /** The mood of the player's biome, empty where nothing should play, null where the mod has nothing to say. */
    @Nullable
    private static String biomeMood(Minecraft mc) {
        ResourceLocation id = mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.location()).orElse(null);
        String mood = id == null ? null : book.biomes().get(id.toString());
        if (SkyHold.inSky(mc.level, mc.player.position())) return mood != null && isSky(mood) ? mood : SKY;
        if (mood == null) return null;
        if (life(mc) < EndOverhaulConfig.lifeMusicMin()) {
            if (mood.equals("fen")) return SILENT; // a dead Breath Fen: no sound (docs/20)
            if (mood.equals("grove")) return "withered";
        }
        return mood;
    }

    private static boolean isSky(String mood) {
        return mood.startsWith(SKY);
    }

    // ------------------------------------------------------------------------------------------- phrases

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        clock++;
        if (phrase != null && (clock % 5 == 0) && !mc.getSoundManager().isActive(phrase)) {
            phrase = null;
            if (playing != null) playing.duck(false);
        }
        boolean mute = noPhrases(mc);
        if (phrase != null && mute) {
            if (WeatherClient.factor(WeatherKind.HUSH) >= 0.3F) mc.getSoundManager().stop(phrase);
            else phrase.leave();
        }
        if (mute || clock % 20 != 0 || phrase != null || clock < phraseAt || RANDOM.nextDouble() >= MusicConfig.phraseChance()) return;
        List<String> could = new ArrayList<>(phrasesNear(mc));
        could.removeIf(p -> clock - heard.getOrDefault(p, -1_000_000L) < MusicConfig.phraseRepeat());
        if (could.isEmpty()) return;
        String id = could.get(RANDOM.nextInt(could.size()));
        boolean under = playing != null && mc.getSoundManager().isActive(playing) && !playing.leaving();
        phrase = new EndTrack(id, event("phrase." + id).value(), MusicConfig.phraseVolume(), MusicPicker.pitch(under ? book.key(playing.id) : 0));
        mc.getSoundManager().play(phrase);
        if (under) playing.duck(true);
        EndOverhaul.LOGGER.debug("End music: phrase {} {} at pitch {}", id, under ? "over " + playing.id : "alone", MusicPicker.pitch(under ? book.key(playing.id) : 0));
        heard.put(id, clock);
        phraseAt = clock + Mth.nextInt(RANDOM, MusicConfig.phraseMinGap(), MusicConfig.phraseMaxGap());
    }

    /** Where no phrase belongs: outside the End, in a fight, and wherever silence is meant. */
    private static boolean noPhrases(Minecraft mc) {
        return clock < fellUntil || mc.player == null || mc.level.dimension() != Level.END || !EndOverhaulConfig.endMusic() || LatticeClient.inLattice() || LatticeClient.inDeadLattice()
                || mc.gui.getBossOverlay().shouldPlayMusic() || WeatherClient.factor(WeatherKind.HUSH) >= 0.3F || SILENT.equals(biomeMood(mc));
    }

    private static Set<String> phrasesNear(Minecraft mc) {
        Set<String> out = new LinkedHashSet<>();
        double r = MusicConfig.phraseRange();
        for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(r), q -> !q.isInvisible())) {
            String p = book.entities().get(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
            if (p != null && e.distanceToSqr(mc.player) <= r * r) out.add(p);
        }
        for (ItemStack s : mc.player.getHandSlots()) {
            String p = s.isEmpty() ? null : book.items().get(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
            if (p != null) out.add(p);
        }
        if (mc.player.isFallFlying() && book.items().containsKey("#gliding")) out.add(book.items().get("#gliding"));
        return out;
    }
}
