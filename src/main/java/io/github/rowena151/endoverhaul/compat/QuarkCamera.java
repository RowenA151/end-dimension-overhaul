package io.github.rowena151.endoverhaul.compat;

/** Quark's camera mode, which draws over the whole screen outside the HUD: put away as a ride through the Lattice begins. */
public final class QuarkCamera {
    private QuarkCamera() {}

    /** Turns it off, its colour filter with it. By name: it has no call for this. Called through {@link OptionalMod}. */
    public static void putAway() {
        try {
            Class<?> camera = Class.forName("org.violetmoon.quark.content.client.module.CameraModule$Client");
            for (var field : new Object[][] {{"cameraMode", false}, {"queuedRefresh", true}}) {
                var f = camera.getDeclaredField((String) field[0]);
                f.setAccessible(true);
                f.setBoolean(null, (boolean) field[1]);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
