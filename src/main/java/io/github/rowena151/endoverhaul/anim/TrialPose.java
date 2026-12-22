package io.github.rowena151.endoverhaul.anim;

/**
 * What a Trial Core and a Trial Vault look like to one player, and how their moving parts stand for it. Pure maths, no
 * Minecraft types: the renderers feed it the block's state and draw what it says.
 *
 * <p>One colour code across both blocks: cyan means a trial (waiting or running), pale star-gold means won, no light means
 * nothing doing. The claws say it without colour too: open round a floating crystal when a trial can be had, shut over it
 * when not. A vault's doors are shut until it owes the player, wide open on its gold while it does, and ajar on an empty
 * box once they have been paid.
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

    public static final int CYAN = 0x3FE6D2, PALE_CYAN = 0x9CFFF2, GOLD = 0xF5DE8E, ASH = 0x4C4864, LILAC = 0xB99CFF;
    /** Motes in the ring round the crystal: each is a twelfth of the clock (or of the wait). */
    public static final int MOTES = 12;
    /** Most wave lamps a side of the pedestal has room for. */
    public static final int MAX_LAMPS = 6;

    public static CoreLook core(boolean active, boolean resting, boolean cleared, boolean spentForViewer) {
        if (active) return CoreLook.FIGHTING;
        if (spentForViewer || resting && cleared) return CoreLook.DONE;
        return resting ? CoreLook.RESTING : CoreLook.READY;
    }

    public static VaultLook vault(boolean owed, boolean paidAndSpent) {
        return owed ? VaultLook.OWED : paidAndSpent ? VaultLook.EMPTIED : VaultLook.LOCKED;
    }

    /** How many of {@link #MOTES} are lit for {@code left} of {@code whole}: all at the start, one until the very end, none after. */
    public static int motes(long left, long whole) {
        if (left <= 0 || whole <= 0) return 0;
        return (int) Math.max(1, Math.min(MOTES, (left * MOTES + whole - 1) / whole));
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
     * The drawn state, eased from look to look. {@code open}: claws or doors, 0 shut to 1 wide. {@code lift}: the crystal's
     * height in model pixels. {@code spin}: its angle, radians. {@code glow}: light, 0 to 1. {@code shaft}: the light
     * column (core) or the spill from the doorway (vault), 0 to 1.
     */
    public static final class State {
        public float open, lift, spin, glow, shaft, r, g, b;
        private float speed;
        private float last = Float.NaN;

        /** Moves toward {@code look} at {@code time} seconds; the first call lands on it at once. */
        public void core(CoreLook look, float time) {
            switch (look) {
                case READY -> step(time, 0.72F, 18.5F, 0.9F, 0.9F, 0.5F, CYAN);
                case FIGHTING -> step(time, 1F, 20.5F, 5.5F, 1F, 1F, PALE_CYAN);
                case DONE -> step(time, 0F, 16.5F, 0.35F, 0.85F, 0F, GOLD);
                case RESTING -> step(time, 0F, 15F, 0F, 0.05F, 0F, ASH);
            }
        }

        public void vault(VaultLook look, float time) {
            switch (look) {
                case LOCKED -> step(time, 0F, 20.5F, 0.5F, 0.55F, 0F, CYAN);
                case OWED -> step(time, 1F, 22F, 1.8F, 1F, 1F, GOLD);
                case EMPTIED -> step(time, 0.75F, 19.5F, 0F, 0.05F, 0F, ASH);
            }
        }

        private void step(float time, float open, float lift, float speed, float glow, float shaft, int rgb) {
            // Game time wraps and unloaded blocks skip: a long or backward step lands on the look instead of easing.
            float dt = time - last;
            boolean snap = !(dt >= 0F && dt < 5F);
            last = time;
            float k = snap ? 1F : 1F - (float) Math.exp(-Math.min(dt, 0.25F) * 4F);
            this.open += (open - this.open) * k;
            this.lift += (lift - this.lift) * k;
            this.speed += (speed - this.speed) * k;
            this.glow += (glow - this.glow) * k;
            this.shaft += (shaft - this.shaft) * k;
            r += ((rgb >> 16 & 255) / 255F - r) * k;
            g += ((rgb >> 8 & 255) / 255F - g) * k;
            b += ((rgb & 255) / 255F - b) * k;
            if (!snap) spin = (spin + this.speed * Math.min(dt, 0.25F)) % (float) (Math.PI * 200);
        }
    }
}
