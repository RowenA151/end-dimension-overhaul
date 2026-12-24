package io.github.rowena151.endfilm;

import com.mojang.logging.LogUtils;

/** Changes the shader pack while the game runs, by Iris's own classes (looked up by name: the stage also runs without Iris). */
final class Packs {
    private static String now;

    private Packs() {}

    /** A pack's file name in {@code shaderpacks/}, or "none". */
    static void use(String pack) {
        if (pack.equals(now) && !pack.equals("endfilm")) return; // ours is read again each time: it is being worked on
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object config = iris.getMethod("getIrisConfig").invoke(null);
            Stagelight.ready();
            boolean on = !pack.equals("none");
            if (on) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, pack);
            config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
            config.getClass().getMethod("save").invoke(config);
            iris.getMethod("reload").invoke(null);
            now = pack;
        } catch (ClassNotFoundException e) {
            if (!pack.equals("none")) throw new IllegalStateException("no Iris here: open the stage with it for " + pack);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not change to " + pack, e);
        }
    }
}
