package io.github.rowena151.endoverhaul.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The bundled ETF pack keeps up with the mobs: every creature texture has random variants (a properties file and the
 * images it names), every GeckoLib glowmask varies with its body, and only the bosses go without variants. A new mob
 * texture fails here until scripts/etf-pack.py lists it and is re-run.
 */
class EtfPackCoverageTest {
    private static final Path ROOT = root();
    private static final Path SRC = ROOT.resolve("src/main/resources/assets/endoverhaul/textures/entity");
    private static final Path PACK = ROOT.resolve("src/main/resources/resourcepacks/etf_variants/assets/endoverhaul");
    private static final Path RANDOM = PACK.resolve("optifine/random/entity");
    /** Layers drawn over a body (saddles, nubs, seams, cracks, glowmasks), worn items and the skin a player leaves: not creatures. */
    private static final Set<String> LAYERS = Set.of("dragonwing_elytra", "empty_skin", "shellward_seams", "shulker_cracks", "threshold_keeper_broken_1", "threshold_keeper_broken_2", "vaulter_saddle", "void_drifter_saddle");
    /** One look each: they only glow. */
    private static final Set<String> BOSSES = Set.of("threshold_keeper", "cluster_dragon", "great_crab", "the_gathered", "gathered_hand", "true_wyrm");

    /** The project directory: the unit tests run from a run folder under it. */
    private static Path root() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent())
            if (Files.isDirectory(p.resolve("src/main/resources/resourcepacks/etf_variants"))) return p;
        throw new IllegalStateException("no project directory above " + Path.of("").toAbsolutePath());
    }

    private static List<String> creatureTextures() throws IOException {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(SRC)) {
            s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".png")).map(n -> n.substring(0, n.length() - 4))
                    .filter(n -> !n.endsWith("_glowmask") && !n.startsWith("vaulter_nubs_") && !LAYERS.contains(n)).forEach(out::add);
        }
        return out;
    }

    /** Every texture index a properties file names exists (1 is the original). */
    private static void checkIndices(Path props, String name, List<String> bad) throws IOException {
        for (String line : Files.readAllLines(props)) {
            if (!line.startsWith("textures.")) continue;
            for (String idx : line.substring(line.indexOf('=') + 1).trim().split("\\s+")) {
                if (idx.equals("1")) continue;
                if (!Files.exists(RANDOM.resolve(name + idx + ".png"))) bad.add(props.getFileName() + " names missing " + name + idx + ".png");
            }
        }
    }

    @Test
    void everyCreatureTextureHasVariants() throws IOException {
        List<String> bad = new ArrayList<>();
        List<String> names = creatureTextures();
        assertTrue(names.size() > 30, "found only " + names);
        for (String name : names) {
            if (BOSSES.contains(name)) {
                if (!Files.exists(PACK.resolve("textures/entity/" + name + "_e.png"))) bad.add(name + ": boss without a glow layer");
                continue;
            }
            Path props = RANDOM.resolve(name + ".properties");
            if (!Files.exists(props)) {
                bad.add(name + ": no variants (add it to scripts/etf-pack.py)");
                continue;
            }
            checkIndices(props, name, bad);
            if (Files.exists(SRC.resolve(name + "_glowmask.png"))) {
                Path glow = RANDOM.resolve(name + "_glowmask.properties");
                if (!Files.exists(glow)) bad.add(name + ": glowmask doesn't vary with the body");
                else checkIndices(glow, name + "_glowmask", bad);
                // GeckoLib already glows these: an ETF _e too would glow twice
                if (Files.exists(PACK.resolve("textures/entity/" + name + "_e.png"))) bad.add(name + ": both a glowmask and an _e layer");
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
