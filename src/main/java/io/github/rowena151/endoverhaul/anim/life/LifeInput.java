package io.github.rowena151.endoverhaul.anim.life;

/**
 * What the life layer reads from a creature each frame, in plain numbers (filled by the client from the entity).
 *
 * @param time        seconds of the creature's life (ticks + partial tick, over 20)
 * @param seed        a per-creature number (so two creatures never blink or twitch together)
 * @param bodyYaw     the body's yaw in degrees (the rate of change makes tails swing and bodies bank)
 * @param forward     speed along the body's facing, blocks per second (negative backing up)
 * @param side        sideways speed, blocks per second (positive to the creature's left)
 * @param vertical    vertical speed, blocks per second (positive rising)
 * @param headYaw     how far the head is turned from the body, degrees (positive to the creature's left; GeckoLib's netHeadYaw)
 * @param headPitch   how far the head is tipped, degrees (positive looking up; GeckoLib's headPitch, already negated from vanilla)
 * @param alive       false while dying: the layer fades out so death clips play as made
 * @param hurt        true for the few ticks after a hit (breathing quickens, twitches)
 * @param onGround    whether it stands on something
 * @param mood        {@link #PLAIN}, {@link #DOZING} (eyes shut, head down, slow deep breath) , {@link #ALERT} (head up, quick) {@link #COWERING} (its clip holds the head: no looking about) or
 *                    {@link #DAZED} (a flash in its eyes: it reels, shakes its head and squints)
 */
public record LifeInput(float time, int seed, float bodyYaw, float forward, float side, float vertical, float headYaw, float headPitch,
        boolean alive, boolean hurt, boolean onGround, byte mood) {
    public static final byte PLAIN = 0, DOZING = 1, ALERT = 2, COWERING = 3, DAZED = 4;

    public LifeInput(float time, int seed, float bodyYaw, float forward, float side, float vertical, float headYaw, float headPitch,
            boolean alive, boolean hurt, boolean onGround) {
        this(time, seed, bodyYaw, forward, side, vertical, headYaw, headPitch, alive, hurt, onGround, PLAIN);
    }
}
