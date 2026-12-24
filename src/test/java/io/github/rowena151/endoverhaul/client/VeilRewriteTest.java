package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.ocelot.glslprocessor.api.GlslParser;
import io.github.ocelot.glslprocessor.api.GlslSyntaxException;
import io.github.ocelot.glslprocessor.api.node.GlslTree;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Our shaders through the parser Veil runs on them (glsl-processor, in the version of Rowen's pack): each must be read, and what
 * it writes back must still mean the same. This finds faults nobody has met yet; {@link ShaderSourceTest} keeps the two known
 * ones, for the bare {@code return;} goes wrong elsewhere in Veil and passes here.
 */
class VeilRewriteTest {
    @Test
    void veilWritesOurShadersBackAsTheyWere() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.exists(root.resolve("build.gradle"))) root = root.getParent();
        List<Path> shaders;
        try (Stream<Path> files = Files.walk(root.resolve("src/main/resources/assets/endoverhaul/shaders"))) {
            shaders = files.filter(f -> f.toString().matches(".*\\.(vsh|fsh|glsl)")).toList();
        }
        assertFalse(shaders.isEmpty());
        List<String> faults = new ArrayList<>();
        for (Path shader : shaders) {
            try {
                String fault = changed(Files.readString(shader));
                if (!fault.isEmpty()) faults.add(shader.getFileName() + ": means something else once rewritten, from: " + fault);
            } catch (GlslSyntaxException e) {
                faults.add(shader.getFileName() + ": Veil can't read it: " + e.getMessage());
            }
        }
        assertEquals(List.of(), faults);
    }

    @Test
    void findsBracketsThatGetLost() throws GlslSyntaxException {
        assertFalse(changed("#version 150\nvoid main() { float x = exp(-k * (k > 0.5 ? 1.0 : (k + 2.0))); }").isEmpty());
        assertTrue(changed("#version 150\nvoid main() { float x = 1.0 - (k - (2.0 - k)); uint n = 0xF1234567u; }").isEmpty());
    }

    /** Where the shader read again from what the parser wrote differs from the shader itself (empty: nowhere). */
    private static String changed(String source) throws GlslSyntaxException {
        GlslTree read = GlslParser.parse(source);
        String was = meaning(read), is = meaning(GlslParser.parse(read.toSourceString()));
        if (was.equals(is)) return "";
        int at = 0;
        while (at < Math.min(was.length(), is.length()) && was.charAt(at) == is.charAt(at)) at++;
        return was.substring(Math.max(0, at - 200), Math.min(was.length(), at + 100));
    }

    /** The tree as text. A constant past 2^31 is written back as a minus and a number, which is the same value. */
    private static String meaning(GlslTree tree) {
        return tree.toString().replaceAll("GlslUnaryNode\\{expression=(\\d+u), operand=DASH}", "-$1");
    }
}
