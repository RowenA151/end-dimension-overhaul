package io.github.rowena151.endoverhaul.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.config.ConfigFreshener.Result;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigFreshenerTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 9, 30, 5);
    private static final String TOML = "endoverhaul-startup.toml", OLD = "2026-12-22_09-30-05";

    @TempDir
    Path dir;
    private final List<String> info = new ArrayList<>(), warn = new ArrayList<>();

    private Result run(String build) {
        return ConfigFreshener.run(dir, build, NOW, info::add, warn::add);
    }

    private String read(String name) throws IOException {
        return Files.readString(dir.resolve(name));
    }

    private void write(String name, String text) throws IOException {
        Files.createDirectories(dir.resolve(name).getParent());
        Files.writeString(dir.resolve(name), text);
    }

    private List<String> backups() throws IOException {
        Path b = dir.resolve(ConfigFreshener.BACKUPS);
        if (!Files.exists(b)) return List.of();
        try (Stream<Path> s = Files.walk(b)) {
            return s.filter(Files::isRegularFile).map(p -> b.relativize(p).toString().replace('\\', '/')).sorted().toList();
        }
    }

    @Test
    void aNewBuildMovesTheOldConfigAside() throws IOException {
        run("a");
        write(TOML, "old=1");
        write("endoverhaul-startup-1.toml.bak", "older=1");
        assertEquals(Result.MOVED, run("b"));
        assertFalse(Files.exists(dir.resolve(TOML)), "the old config must not be read");
        assertEquals(List.of(OLD + "/endoverhaul-startup-1.toml.bak", OLD + "/" + TOML), backups());
        assertEquals("old=1", read(ConfigFreshener.BACKUPS + "/" + OLD + "/" + TOML));
        assertEquals(1, info.size(), "one clear line: " + info);
        assertTrue(info.get(0).contains(ConfigFreshener.KEEP) && info.get(0).contains("written by a"), info.get(0));
        assertTrue(warn.isEmpty(), warn.toString());
        // and the fresh one the new build writes is its own
        write(TOML, "new=1");
        assertEquals(Result.SAME, run("b"));
        assertEquals("new=1", read(TOML));
    }

    @Test
    void configFromBeforeTheCheckCountsAsAnotherBuild() throws IOException {
        write(TOML, "old=1"); // no marker: every jar before this one
        assertEquals(Result.MOVED, run("b"));
        assertEquals(List.of(OLD + "/" + TOML), backups());
    }

    @Test
    void theSameBuildKeepsAPlayersEdits() throws IOException {
        run("a");
        write(TOML, "edited=1");
        for (int i = 0; i < 3; i++) assertEquals(Result.SAME, run("a"));
        assertEquals("edited=1", read(TOML));
        assertTrue(backups().isEmpty() && info.isEmpty() && warn.isEmpty());
    }

    @Test
    void aFirstLaunchHasNothingToMove() throws IOException {
        Path config = dir.resolve("not/made/yet");
        assertEquals(Result.NONE, ConfigFreshener.run(config, "a", NOW, info::add, warn::add));
        assertTrue(Files.exists(config.resolve(ConfigFreshener.MARKER)));
        assertFalse(Files.exists(config.resolve(ConfigFreshener.BACKUPS)));
        assertTrue(info.isEmpty() && warn.isEmpty());
    }

    @Test
    void onlyThisModsOwnFilesAreTouched() throws IOException {
        List<String> others = List.of("c2me.toml", "endoverhaul.txt", "endoverhaul-addon.toml", "endoverhaul-addon-startup.toml", "myendoverhaul-startup.toml",
                "endoverhaul-startup.toml.d/x.toml", "sub/" + TOML);
        for (String o : others) write(o, o);
        write(TOML, "old=1");
        assertEquals(Result.MOVED, run("b"));
        for (String o : others) assertEquals(o, read(o));
        assertEquals(List.of(OLD + "/" + TOML), backups());
    }

    @Test
    void twoMovesInOneSecondKeepBothBackups() throws IOException {
        write(TOML, "one");
        run("a");
        write(TOML, "two");
        run("b");
        assertEquals(List.of(OLD + "/" + TOML, OLD + "_2/" + TOML), backups());
        assertEquals("one", read(ConfigFreshener.BACKUPS + "/" + OLD + "/" + TOML));
    }

    @Test
    void theKeepFileTurnsItOff() throws IOException {
        run("a");
        write(TOML, "edited=1");
        write(ConfigFreshener.KEEP, "");
        assertEquals(Result.KEPT, run("b"));
        assertEquals("edited=1", read(TOML));
        assertTrue(backups().isEmpty());
        // taken away again, the check is back
        Files.delete(dir.resolve(ConfigFreshener.KEEP));
        assertEquals(Result.MOVED, run("b"));
    }

    /**
     * A folder that cannot be written must never crash the game, and the config stays as it was. A plain file where the
     * backup folder belongs stands in for one (a read-only flag does not stop root, which CI may run as).
     */
    @Test
    void aFolderThatCannotBeWrittenIsLeftAsItWas() throws IOException {
        write(TOML, "old=1");
        write(ConfigFreshener.BACKUPS, "in the way");
        assertEquals(Result.FAILED, run("b"));
        assertEquals("old=1", read(TOML));
        assertFalse(Files.exists(dir.resolve(ConfigFreshener.MARKER)), "a failed move must be tried again next launch");
        assertEquals(1, warn.size(), warn.toString());
    }

    /** A crash between two moves: the next launch moves the rest, and both halves are kept. */
    @Test
    void aCrashPartWayLosesNothing() throws IOException {
        run("a");
        write(ConfigFreshener.BACKUPS + "/" + OLD + "/endoverhaul-startup-1.toml.bak", "older=1"); // moved before the crash
        write(TOML, "old=1"); // not yet
        assertEquals(Result.MOVED, run("b"));
        assertEquals(List.of(OLD + "/endoverhaul-startup-1.toml.bak", OLD + "_2/" + TOML), backups());
        assertEquals("old=1", read(ConfigFreshener.BACKUPS + "/" + OLD + "_2/" + TOML));
        assertFalse(Files.exists(dir.resolve(ConfigFreshener.MARKER + ".tmp")));
    }

    /** All moved but the marker not yet written: nothing left to move, and the fresh config then counts as this build's. */
    @Test
    void aCrashBeforeTheMarkerDoesNotMoveTheFreshConfig() throws IOException {
        run("a"); // the marker still names the old build, and its config is gone from the folder
        assertEquals(Result.NONE, run("b"));
        write(TOML, "new=1");
        assertEquals(Result.SAME, run("b"));
        assertEquals("new=1", read(TOML));
    }

    @Test
    void aGarbledMarkerCountsAsAnotherBuild() throws IOException {
        write(TOML, "old=1");
        Files.write(dir.resolve(ConfigFreshener.MARKER), new byte[] {(byte) 0xC3, 0x28, 0, (byte) 0xFF});
        assertEquals(Result.MOVED, run("b"));
        assertEquals("old=1", read(ConfigFreshener.BACKUPS + "/" + OLD + "/" + TOML));
        assertTrue(warn.isEmpty(), warn.toString());
    }

    @Test
    void aReadOnlyFolderDoesNotCrash() throws IOException {
        write(TOML, "old=1");
        if (!dir.toFile().setWritable(false)) return;
        try {
            Result r = run("b"); // root may still write: then it is an ordinary move
            assertTrue(r == Result.FAILED && Files.exists(dir.resolve(TOML)) || r == Result.MOVED, r + " " + warn);
        } finally {
            dir.toFile().setWritable(true);
        }
    }

    @Test
    void aRunWithNoJarIsTheDevBuild() throws IOException {
        assertEquals(ConfigFreshener.DEV, ConfigFreshener.buildId(dir.resolve("missing")));
        assertEquals(ConfigFreshener.DEV, ConfigFreshener.buildId(null));
        write("id.txt", "abc123-def\n");
        assertEquals("abc123-def", ConfigFreshener.buildId(dir.resolve("id.txt")));
    }
}
