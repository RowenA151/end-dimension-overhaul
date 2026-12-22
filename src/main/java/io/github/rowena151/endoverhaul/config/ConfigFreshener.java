package io.github.rowena151.endoverhaul.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Keeps a new build from running on an old build's tuning (Rowen, 2026-12-21, early beta). NeoForge writes every default
 * to the config file once and then trusts the file for good, so a new jar dropped into an old profile keeps the old
 * numbers next to the new code. Before the config is read, this compares the build that wrote it
 * ({@link #MARKER}, a small file beside it) with the build now running; where they differ (or nobody knows who wrote it)
 * it moves the mod's own config files into a dated folder under {@link #BACKUPS}, and NeoForge then writes fresh ones.
 * Nothing is ever deleted. The same build leaves everything alone, so a player's edits last between launches of one jar,
 * and an empty file named {@link #KEEP} turns the whole thing off (for a modpack that ships its own tuning).
 * <p>
 * Only plain files: no Minecraft types, so it unit tests. It never throws: a folder it cannot write is logged and left.
 */
public final class ConfigFreshener {
    private ConfigFreshener() {}

    /** Holds the id of the build that last ran here. */
    public static final String MARKER = "endoverhaul-build.txt";
    /** A player's or pack's switch: while a file of this name is there, the config is never moved. */
    public static final String KEEP = "endoverhaul-keep-config.txt";
    /** Where old config goes, one dated folder each time. */
    public static final String BACKUPS = "endoverhaul-old";
    /** Where the jar carries its build id (build.gradle, task {@code buildId}); not there in a dev run. */
    public static final String RESOURCE = "META-INF/endoverhaul-build.txt";
    /** The id of every dev run (no jar): always the same, so a dev's edits stay. */
    public static final String DEV = "dev";

    /** This mod's own config files and nothing else: NeoForge's {@code modid-type.toml} and the .bak copies it makes. */
    private static final Pattern OWN = Pattern.compile("endoverhaul-(startup|common|client|server)(-\\d+)?\\.toml(\\.bak)?");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss", Locale.ROOT);

    /** What {@link #run} did. */
    public enum Result {
        /** No config of ours was there: a first launch. */
        NONE,
        /** This build wrote it: left alone. */
        SAME,
        /** Another build wrote it: moved to the backup folder. */
        MOVED,
        /** The {@link #KEEP} file is there: left alone. */
        KEPT,
        /** The files could not be moved (a read-only folder): left as they were. */
        FAILED
    }

    /** The build id in {@code resource} (see {@link #RESOURCE}), or {@link #DEV} where there is none. */
    public static String buildId(Path resource) {
        try {
            if (resource == null || !Files.isRegularFile(resource)) return DEV;
            String id = Files.readString(resource, StandardCharsets.UTF_8).strip();
            return id.isEmpty() ? DEV : id;
        } catch (IOException | RuntimeException e) {
            return DEV;
        }
    }

    /**
     * Moves config written by another build aside. Call before any config of ours is registered.
     *
     * @param dir   the game's config folder
     * @param build the running build's id
     * @param now   the time, for the backup folder's name
     * @param info  takes the one line a player should see
     * @param warn  takes what went wrong
     */
    public static Result run(Path dir, String build, LocalDateTime now, Consumer<String> info, Consumer<String> warn) {
        try {
            return freshen(dir, build, now, info, warn);
        } catch (IOException | RuntimeException e) {
            warn.accept("Could not check which build wrote the End Dimension Overhaul config in " + dir + " (" + e + "); it is used as it is.");
            return Result.FAILED;
        }
    }

    private static Result freshen(Path dir, String build, LocalDateTime now, Consumer<String> info, Consumer<String> warn) throws IOException {
        List<Path> own = own(dir);
        String wrote = wrote(dir);
        if (Files.exists(dir.resolve(KEEP))) {
            if (!own.isEmpty() && !build.equals(wrote))
                info.accept("End Dimension Overhaul: the config was written by build " + name(wrote) + " and this is " + build + "; kept, because "
                        + KEEP + " is in the config folder.");
            return Result.KEPT; // the marker stays too: taking the switch away brings the check back
        }
        if (own.isEmpty()) {
            mark(dir, build, warn);
            return Result.NONE;
        }
        if (build.equals(wrote)) return Result.SAME;
        Path to = backup(dir.resolve(BACKUPS), now.format(STAMP));
        List<Path[]> moved = new ArrayList<>();
        try {
            for (Path f : own) {
                Path t = to.resolve(f.getFileName());
                Files.move(f, t);
                moved.add(new Path[] {f, t});
            }
        } catch (IOException e) {
            // All or nothing: half a config would be a third mix. Put back what moved, each on its own: one that will not go
            // back stays in the backup (and is named), and does not keep the rest there.
            for (Path[] m : moved) {
                try {
                    Files.move(m[1], m[0]);
                } catch (IOException stuck) {
                    warn.accept("Could not put " + m[0].getFileName() + " back (" + stuck + "); it is in " + to + ".");
                }
            }
            try {
                Files.deleteIfExists(to); // ours, and empty again unless something stuck
            } catch (IOException notEmpty) {
                e.addSuppressed(notEmpty);
            }
            throw e;
        }
        mark(dir, build, warn);
        info.accept("End Dimension Overhaul: this is a new build (" + build + "; the config was written by " + name(wrote) + "), so its old config moved to "
                + to + " and fresh defaults are used. To keep your own config across builds, put a file named " + KEEP + " in the config folder.");
        return Result.MOVED;
    }

    private static String name(String wrote) {
        return wrote == null ? "an earlier build" : wrote;
    }

    /** The mod's own config files in {@code dir}, by name (never a folder, never another mod's). */
    static List<Path> own(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> OWN.matcher(p.getFileName().toString()).matches() && Files.isRegularFile(p)).sorted().toList();
        }
    }

    /** The build that wrote the config, or null where nothing says (every build before this check). */
    private static String wrote(Path dir) throws IOException {
        Path m = dir.resolve(MARKER);
        if (!Files.isRegularFile(m)) return null;
        // Read as Latin-1, which takes any bytes: a marker garbled by a crash is another build's, not an error every launch.
        for (String line : Files.readAllLines(m, StandardCharsets.ISO_8859_1)) {
            String s = line.strip();
            if (!s.isEmpty() && !s.startsWith("#")) return s;
        }
        return null;
    }

    /** A new folder for this backup: never one that is already there. */
    private static Path backup(Path backups, String stamp) throws IOException {
        Files.createDirectories(backups);
        for (int i = 1; ; i++) {
            Path to = backups.resolve(i == 1 ? stamp : stamp + "_" + i);
            try {
                return Files.createDirectory(to);
            } catch (FileAlreadyExistsException e) {
                if (i > 1000) throw e;
            }
        }
    }

    private static void mark(Path dir, String build, Consumer<String> warn) {
        try {
            Files.createDirectories(dir);
            // Written beside it and moved over, so a crash part way never leaves half a marker.
            Path part = dir.resolve(MARKER + ".tmp");
            Files.writeString(part, "# The End Dimension Overhaul build that wrote the config here. When another build runs, the config moves to\n"
                    + "# " + BACKUPS + "/ and fresh defaults are written. To turn that off, make a file named " + KEEP + " in this folder.\n" + build + "\n",
                    StandardCharsets.UTF_8);
            Files.move(part, dir.resolve(MARKER), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            warn.accept("Could not write " + dir.resolve(MARKER) + " (" + e + "): the next launch cannot tell that this build wrote the config.");
        }
    }
}
