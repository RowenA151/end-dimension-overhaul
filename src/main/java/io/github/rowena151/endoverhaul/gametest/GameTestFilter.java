package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.LogTestReporter;
import net.minecraft.gametest.framework.TestReporter;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Runs a subset of the game tests on the game-test server (CI shards, quick local reruns). Off unless one of:
 * <ul>
 *   <li>{@code -Dendoverhaul.gameTestShard=i/n} (Gradle: {@code -PgameTestShard=i/n}, 1-based): only the tests whose
 *   name hashes to shard i of n. Every test lands in exactly one shard, so the n shards together run the whole suite.</li>
 *   <li>{@code -Dendoverhaul.gameTestOnly=a,b} (Gradle: {@code -PgameTestOnly=a,b}): only the tests whose name or batch
 *   contains one of the texts (case ignored), e.g. {@code -PgameTestOnly=aborderwell}.</li>
 * </ul>
 * {@code -Dendoverhaul.gameTestRepeat=N} (Gradle: {@code -PgameTestRepeat=N}) with either: those tests N times over,
 * in the batches they are always in, to catch what fails by chance; at the end each test's failures are counted. What a
 * batch leaves standing is cleared before the next one starts.
 * The server copies the registered tests at construction and batches them in {@code initServer} after
 * ServerAboutToStartEvent, so trimming its copy there is enough. Dev runs only (the game-test server never runs in
 * production), so reflection on the Mojang-named field is safe.
 */
public final class GameTestFilter {
    private GameTestFilter() {}

    public static void registerIfEnabled() {
        String shard = System.getProperty("endoverhaul.gameTestShard", ""), only = System.getProperty("endoverhaul.gameTestOnly", ""), repeat = System.getProperty("endoverhaul.gameTestRepeat", "1");
        if (shard.isBlank() && only.isBlank() && repeat.equals("1")) return;
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> {
            if (!(e.getServer() instanceof GameTestServer server)) return;
            // Parsed here, not at mod construction: a mod-loading error ends the game-test server with exit code 0
            // (NeoForge 21.1), so a typo in -PgameTestShard would pass the check; a throw here crashes it with 1.
            Predicate<TestFunction> keep;
            int times;
            try {
                keep = predicate(shard, only);
                if (keep == null) throw new IllegalArgumentException("-PgameTestRepeat needs one of the other two");
                times = Integer.parseInt(repeat.trim());
                if (times < 1) throw new IllegalArgumentException("gameTestRepeat must be 1 or more: " + repeat);
            } catch (RuntimeException ex) {
                throw new IllegalStateException("Bad game-test filter: -PgameTestShard=" + shard + " -PgameTestOnly=" + only + " -PgameTestRepeat=" + repeat, ex);
            }
            GlobalTestReporter.replaceWith(new TimingReporter());
            try {
                Field f = GameTestServer.class.getDeclaredField("testFunctions");
                f.setAccessible(true);
                @SuppressWarnings("unchecked")
                List<TestFunction> tests = (List<TestFunction>) f.get(server);
                int before = tests.size();
                tests.removeIf(keep.negate());
                EndOverhaul.LOGGER.info("Game-test filter kept {} of {} tests, each to run {} times", tests.size(), before, times);
                // An empty run would pass without testing anything: a typo in -PgameTestOnly must fail.
                if (tests.isEmpty()) throw new IllegalStateException("The game-test filter matched no tests");
                if (times > 1) repeat(tests, times);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("Could not filter the game tests", ex);
            }
        });
    }

    private static void repeat(List<TestFunction> tests, int times) throws ReflectiveOperationException {
        List<TestFunction> once = List.copyOf(tests);
        Map<String, Consumer<ServerLevel>> before = batchFunctions("BEFORE_BATCH_FUNCTIONS"), after = batchFunctions("AFTER_BATCH_FUNCTIONS");
        List<BlockPos> stood = new ArrayList<>();
        tests.clear();
        for (int i = 1; i <= times; i++)
            for (TestFunction t : once) {
                String batch = t.batchName() + "#" + i;
                Consumer<ServerLevel> first = before.get(t.batchName()), last = GameTestRegistry.getAfterBatchFunction(t.batchName());
                if (first != null) before.put(batch, first);
                after.put(batch, level -> {
                    last.accept(level);
                    stood.forEach(at -> clear(level, at));
                    stood.clear();
                });
                tests.add(new TestFunction(batch, t.testName() + "#" + i, t.structureName(), t.rotation(), t.maxTicks(), t.setupTicks(), t.required(), t.manualOnly(),
                        t.maxAttempts(), t.requiredSuccesses(), t.skyAccess(), h -> {
                            stood.add(h.absolutePos(BlockPos.ZERO));
                            t.function().accept(h);
                        }));
            }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Consumer<ServerLevel>> batchFunctions(String field) throws ReflectiveOperationException {
        Field f = GameTestRegistry.class.getDeclaredField(field);
        f.setAccessible(true);
        return (Map<String, Consumer<ServerLevel>>) f.get(null);
    }

    /** How far about a test, and how far above it, is cleared once its batch is done. */
    private static final int ABOUT = 32, ABOVE = 64;

    /**
     * Takes away what a test left standing: the next copy starts ten blocks on, and a wall built outside the template, or
     * a creature of a failed one, would be in its way, so that one failure brought on a row of them.
     */
    private static void clear(ServerLevel level, BlockPos at) {
        AABB box = new AABB(at).inflate(ABOUT, 0, ABOUT).expandTowards(0, ABOVE, 0);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-ABOUT, 0, -ABOUT), at.offset(ABOUT, ABOVE, ABOUT)))
            if (level.isLoaded(p) && !level.isEmptyBlock(p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        for (Entity e : level.getEntities((Entity) null, box, e -> !(e instanceof Player))) e.discard();
    }

    /** The vanilla log reporter, and at the end the slowest tests: what to look at when one shard runs long. */
    private static final class TimingReporter implements TestReporter {
        private final LogTestReporter log = new LogTestReporter();
        private final java.util.Map<String, Integer> failed = new java.util.concurrent.ConcurrentHashMap<>();
        private final List<String> times = new java.util.concurrent.CopyOnWriteArrayList<>();

        @Override
        public void onTestFailed(GameTestInfo info) {
            log.onTestFailed(info);
            failed.merge(info.getTestName().replaceAll("#\\d+$", ""), 1, Integer::sum);
        }

        @Override
        public void onTestSuccess(GameTestInfo info) {
            log.onTestSuccess(info);
            times.add(String.format(Locale.ROOT, "%6d ms  %s (batch %s)", info.getRunTime(), info.getTestName(), info.getTestFunction().batchName()));
        }

        @Override
        public void finish() {
            log.finish();
            failed.forEach((name, n) -> EndOverhaul.LOGGER.info("Failed game test: {} {} times", name, n));
            times.stream().sorted(java.util.Comparator.reverseOrder()).limit(15).forEach(t -> EndOverhaul.LOGGER.info("Slow game test: {}", t));
        }
    }

    /** Null when no filter is set. */
    static Predicate<TestFunction> predicate(String shard, String only) {
        Predicate<TestFunction> keep = null;
        if (!shard.isBlank()) {
            String[] parts = shard.trim().split("/");
            if (parts.length != 2) throw new IllegalArgumentException("gameTestShard must be i/n: " + shard);
            int i = Integer.parseInt(parts[0].trim()), n = Integer.parseInt(parts[1].trim());
            if (n < 1 || i < 1 || i > n) throw new IllegalArgumentException("gameTestShard must be i/n with 1 <= i <= n: " + shard);
            keep = t -> inShard(t.testName(), i, n);
        }
        if (!only.isBlank()) {
            List<String> texts = List.of(only.toLowerCase(Locale.ROOT).split(",")).stream().map(String::trim)
                    .filter(s -> !s.isEmpty()).toList();
            Predicate<TestFunction> match = t -> texts.stream().anyMatch(s ->
                    t.testName().toLowerCase(Locale.ROOT).contains(s) || t.batchName().toLowerCase(Locale.ROOT).contains(s));
            keep = keep == null ? match : keep.and(match);
        }
        return keep;
    }

    /**
     * The slowest tests (CI, 2026-12-21: 3 to 11 s each, against well under a second for most), slowest first. They are
     * dealt round the shards in turn so no shard gets several: a shard's time is about the sum of its slowest few. A
     * renamed or new slow test just falls back to the hash; the shards log their slowest tests to update this list.
     */
    private static final List<String> SLOW = List.of("baredeyeglaresatrange", "threephasesbyhealth", "hurtmidchargerefunds",
            "theeyeaimsatthenearestwell", "flyingatawallitpullsupandneverpassesthrough", "endvaultsdroprarevoidbooksbutneverfirstsight", "unboundkeeperslamstheground",
            "astarfalldivestrikesitsringandstaysdown", "aplayerridingdrainsthepad", "loweringtheglassorlosingthelightrefunds",
            "lastbreathsparesthosebehindcover", "handoverhandkeepstheoldropeonamiss", "afullchargeleapsaboutfivejumpshighandlandsunhurt",
            "locatestructureanddomainsearchesanswer", "drinkingagainlaunchesagain");

    /**
     * Shard i of n (1-based): a known slow test by its place in {@link #SLOW}, any other by its name's hash
     * (String.hashCode is fixed by the spec, so stable across JVMs).
     */
    public static boolean inShard(String testName, int i, int n) {
        int slow = SLOW.indexOf(testName);
        return (slow >= 0 ? slow % n : Math.floorMod(testName.hashCode(), n)) == i - 1;
    }
}
