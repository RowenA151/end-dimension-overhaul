package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Every bone that is drawn larger or smaller on a young one is there in its model. */
class BabyLookTest {
    private static Path geo() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path g = p.resolve("src/main/resources/assets/endoverhaul/geo");
            if (Files.isDirectory(g)) return g;
        }
        throw new IllegalStateException("no project directory above " + Path.of("").toAbsolutePath());
    }

    @Test
    void theBonesOfYoungOnesExist() throws Exception {
        List<String> bad = new ArrayList<>();
        for (var e : BabyLook.bones().entrySet()) {
            String model = Files.readString(geo().resolve(e.getKey() + ".geo.json"));
            for (String b : e.getValue())
                if (!model.matches("(?s).*\"name\"\\s*:\\s*\"" + b + "\".*")) bad.add(e.getKey() + "." + b);
        }
        assertTrue(bad.isEmpty(), "no such bones: " + bad);
    }
}
