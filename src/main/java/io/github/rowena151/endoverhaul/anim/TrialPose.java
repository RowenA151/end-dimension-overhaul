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
    /** Most wave crystals the core's top has room for. */
    public static final int MAX_CRYSTALS = 6;

    public static CoreLook core(boolean active, boolean resting, boolean cleared, boolean spentForViewer) {
        if (active) return CoreLook.FIGHTING;
        if (spentForViewer || resting && cleared) return CoreLook.DONE;
        return resting ? CoreLook.RESTING : CoreLook.READY;
    }

    public static VaultLook vault(boolean owed, boolean paidAndSpent) {
        return owed ? VaultLook.OWED : paidAndSpent ? VaultLook.EMPTIED : VaultLook.LOCKED;
    }

    /** How many wave crystals stand on a core of {@code waves} waves (three before it has run any). */
    public static int crystals(int waves) {
        return waves <= 0 ? 3 : Math.min(MAX_CRYSTALS, waves);
    }

    /** Whether wave crystal {@code i} is broken: its wave is beaten. A failed run's stay as they were until the core has rested. */
    public static boolean crystalBroken(CoreLook look, int i, int wave) {
        return look == CoreLook.DONE || (look == CoreLook.FIGHTING || look == CoreLook.RESTING) && i < wave;
    }

    /** Whether crystal {@code i} beats: the wave being fought. */
    public static boolean crystalBeats(CoreLook look, int i, int wave) {
        return look == CoreLook.FIGHTING && i == wave;
    }

    /**
     * Where crystal {@code i} of {@code n} stands on the core's top: {x, z} off its middle and its height, all in blocks.
     * The ring is turned a little, so that from none of the four sides does one hide behind another.
     */
    public static float[] crystalSpot(int i, int n) {
        double a = Math.PI * 2 * i / n + Math.toRadians(15), r = 5.0 / 16;
        return new float[] {(float) (Math.sin(a) * r), (float) (Math.cos(a) * r), (i % 3 == 0 ? 8F : i % 3 == 1 ? 6.8F : 7.4F) / 16F};
    }

    /** How full of light the core's cage is: the share of the run's time left, or empty when none runs. */
    public static float charge(CoreLook look, long left, int total) {
        return look != CoreLook.FIGHTING || total <= 0 ? 0F : Math.max(0F, Math.min(1F, left / (float) total));
    }

    /**
     * The drawn state, eased from look to look. {@code open}: the core's windows or the vault's door, 0 shut to 1 open.
     * {@code charge}: the light standing in the core's cage, 0 to 1; {@code grown}: each wave crystal's height, 0 broken.
     * {@code spin}: the crystal's angle, radians; {@code prize}: its size, 0 (none) to 1. {@code glow}: light, 0 to 1.
     */
    public static final class State {
        public float open, spin, prize, glow, charge, r, g, b;
        public final float[] grown = new float[MAX_CRYSTALS];
        private float speed;
        private float last = Float.NaN;

        /** Moves toward {@code look} at {@code time} seconds; the first call lands on it at once. */
        public void core(CoreLook look, boolean keyed, int wave, float charge, float time) {
            float k = ease(time);
            this.charge += (charge - this.charge) * (charge > this.charge ? 1F - (float) Math.sqrt(1F - k) : k); // it wells up slower than it dies
            for (int i = 0; i < MAX_CRYSTALS; i++) grown[i] = crystalBroken(look, i, wave) ? 0F : grown[i] + (1F - grown[i]) * k; // breaks at once, grows back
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

        /** Game time wraps and unloaded blocks skip: a long or backward step lands on the look (1) instead of easing. */
        private float ease(float time) {
            float dt = time - last;
            return dt >= 0F && dt < 5F ? 1F - (float) Math.exp(-Math.min(dt, 0.25F) * 6F) : 1F;
        }

        private void step(float time, float open, float speed, float prize, float glow, int rgb) {
            float dt = time - last, k = ease(time);
            boolean snap = !(dt >= 0F && dt < 5F);
            last = time;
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
