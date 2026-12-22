package io.github.rowena151.endoverhaul.anim;

/**
 * What a Trial Core and a Trial Vault look like to one player, and how their moving parts stand for it. Pure maths, no
 * Minecraft types: the renderers feed it the block's state and draw what it says.
 *
 * <p>One colour code across both blocks: cyan means a trial (waiting or running; lilac a keyed one), pale star-gold means
 * won, no light means nothing doing. Their shape says it without colour too: a core's windows stand open on its crystal
 * when a trial can be had and are shuttered when not; a vault's door is shut until it owes the player, open on its prize
 * while it does, and open on an empty box once they have been paid.
 */
public final class TrialPose {
    private TrialPose() {}

    /** Ready: this player may start a trial. Fighting: one is running. Done: won, and spent for this player. Resting: dark after a failed run. */
    public enum CoreLook {
        READY, FIGHTING, DONE, RESTING
    }

    /** Locked: nothing earned yet. Owed: an opening waits for this player. Emptied: they took it, and the dungeon is still spent for them. */
    public enum VaultLook {
        LOCKED, OWED, EMPTIED
    }

    public static final int CYAN = 0x3FE6D2, PALE_CYAN = 0x9CFFF2, GOLD = 0xF5DE8E, ASH = 0x3A3848, LILAC = 0xB99CFF;
    /** Most wave lamps a side of the core has room for. */
    public static final int MAX_LAMPS = 6;

    public static CoreLook core(boolean active, boolean resting, boolean cleared, boolean spentForViewer) {
        if (active) return CoreLook.FIGHTING;
        if (spentForViewer || resting && cleared) return CoreLook.DONE;
        return resting ? CoreLook.RESTING : CoreLook.READY;
    }

    public static VaultLook vault(boolean owed, boolean paidAndSpent) {
        return owed ? VaultLook.OWED : paidAndSpent ? VaultLook.EMPTIED : VaultLook.LOCKED;
    }

    /** Whether wave lamp {@code i} is lit: the waves already beaten, all of them once won. */
    public static boolean lampLit(CoreLook look, int i, int wave) {
        return look == CoreLook.DONE || look == CoreLook.FIGHTING && i < wave;
    }

    /** Whether lamp {@code i} blinks: the wave being fought. */
    public static boolean lampBlinks(CoreLook look, int i, int wave) {
        return look == CoreLook.FIGHTING && i == wave;
    }

    /**
     * The drawn state, eased from look to look. {@code open}: the core's windows or the vault's door, 0 shut to 1 open.
     * {@code spin}: the crystal's angle, radians; {@code prize}: its size, 0 (none) to 1. {@code glow}: light, 0 to 1.
     */
    public static final class State {
        public float open, spin, prize, glow, r, g, b;
        private float speed;
        private float last = Float.NaN;

        /** Moves toward {@code look} at {@code time} seconds; the first call lands on it at once. */
        public void core(CoreLook look, boolean keyed, float time) {
            switch (look) {
                case READY -> step(time, 1F, 0.9F, 0.9F, 0.9F, CYAN);
                case FIGHTING -> step(time, 1F, 5F, 0.97F, 1F, keyed ? LILAC : PALE_CYAN);
                case DONE -> step(time, 0F, 0F, 0.9F, 0.9F, GOLD);
                case RESTING -> step(time, 0F, 0F, 0.9F, 0F, ASH);
            }
        }

        public void vault(VaultLook look, float time) {
            switch (look) {
                case LOCKED -> step(time, 0F, 0.5F, 0.85F, 0.75F, CYAN);
                case OWED -> step(time, 1F, 1.6F, 0.95F, 1F, GOLD);
                case EMPTIED -> step(time, 1F, 0F, 0F, 0F, ASH);
            }
        }

        private void step(float time, float open, float speed, float prize, float glow, int rgb) {
            // Game time wraps and unloaded blocks skip: a long or backward step lands on the look instead of easing.
            float dt = time - last;
            boolean snap = !(dt >= 0F && dt < 5F);
            last = time;
            float k = snap ? 1F : 1F - (float) Math.exp(-Math.min(dt, 0.25F) * 6F);
            this.open += (open - this.open) * k;
            this.speed += (speed - this.speed) * k;
            this.prize += (prize - this.prize) * k;
            this.glow += (glow - this.glow) * k;
            r += ((rgb >> 16 & 255) / 255F - r) * k;
            g += ((rgb >> 8 & 255) / 255F - g) * k;
            b += ((rgb & 255) / 255F - b) * k;
            if (!snap) spin = (spin + this.speed * Math.min(dt, 0.25F)) % (float) (Math.PI * 200);
        }
    }
}
