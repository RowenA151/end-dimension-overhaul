package io.github.rowena151.endfilm;

import com.mojang.logging.LogUtils;

/** Changes the shader pack while the game runs, by Iris's own classes (looked up by name: the stage also runs without Iris). */
final class Packs {
    private static String now, film = "none";

    private Packs() {}

    /** Whether our own pack is on. Another one works out its light's side by itself, and turned shadows would not fit it. */
    static boolean ours() {
        return "endfilm".equals(now);
    }

    /** Iris itself only logs a pack it can't use, and goes on without shaders. */
    static void check() {
        if (film.equals("none")) return;
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            if (((java.util.Optional<?>) iris.getMethod("getCurrentPack").invoke(null)).isPresent() && !(boolean) iris.getMethod("isFallback").invoke(null)) return;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not ask Iris about " + film, e);
        }
        now = null;
        throw new IllegalStateException("the shader pack " + film + " is not in shaderpacks/, or does not work here");
    }

    /** A pack's file name in {@code shaderpacks/}, or "none". */
    static void use(String pack) {
        if (pack.equals(now) && !pack.equals("endfilm")) return; // ours is read again each time: it is being worked on
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object config = iris.getMethod("getIrisConfig").invoke(null);
            Stagelight.ready();
            boolean on = !pack.equals("none");
            film = "none";
            if (on) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, pack);
            config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
            config.getClass().getMethod("save").invoke(config);
            iris.getMethod("reload").invoke(null);
            now = null;
            film = pack;
            check();
            now = pack;
        } catch (ClassNotFoundException e) {
            if (!pack.equals("none")) throw new IllegalStateException("no Iris here: open the stage with it for " + pack);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not change to " + pack, e);
        }
    }
}
