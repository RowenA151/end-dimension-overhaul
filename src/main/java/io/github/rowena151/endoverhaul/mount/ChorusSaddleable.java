package io.github.rowena151.endoverhaul.mount;

import org.joml.Vector3f;

/**
 * A mount that takes a Chorus Saddle (T17): the Void Drifter and the Vaulter, listed in the entity tag
 * {@code endoverhaul:chorus_saddleable}. A creature joins by implementing this and going in the tag; {@link Mounts}
 * does the equipping, the shearing off and the handling.
 */
public interface ChorusSaddleable {
    /** Wearing a Chorus Saddle (synced). */
    boolean isChorusSaddled();

    void setChorusSaddled(boolean saddled);

    /** Whether it can take a saddle now (grown, and tamed or big enough to ride). */
    boolean canWearChorusSaddle();

    /**
     * The server's saddle handling, synced because config is not and a ridden mount is moved by its rider's client:
     * x its speed multiple when saddled, y its turn-rate multiple when saddled, z 1 if a saddle is needed to steer.
     * {@link Mounts#handling()} makes one from config.
     */
    Vector3f mountHandling();

    /**
     * The server's ridden turning, synced for the same reason: x most degrees a tick it turns unsaddled, y the share
     * of the angle left it turns through a tick (mounts.turnEase), z the share of the rider's pitch it tips its nose to.
     * {@link Mounts#turning(double, double)} makes one from config.
     */
    Vector3f mountTurning();
}
