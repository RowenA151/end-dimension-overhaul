package io.github.rowena151.endoverhaul.sky;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * A star a player has aimed at (Rowen, 2026-12-18): read through a spyglass carrying First-sight for the scan time, a
 * star is locked as their travel target, saved on the player. A Potion of Dimensional Phase drunk in the Overworld
 * then lands them at the star's place in the End, and a Sealed First Liquid drunk in the End carries them there
 * through the Lattice; either spends the lock. Locking another star replaces it; it lapses after
 * {@code sky.lockMinutes}. {@code x, z}: the star's place in End space (its gate's place for a gate in the End).
 */
public record StarLock(boolean active, long id, double x, double z, long until) {
    public static final StarLock NONE = new StarLock(false, 0, 0, 0, 0);

    public static final Codec<StarLock> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("active").forGetter(StarLock::active),
            Codec.LONG.fieldOf("id").forGetter(StarLock::id),
            Codec.DOUBLE.fieldOf("x").forGetter(StarLock::x),
            Codec.DOUBLE.fieldOf("z").forGetter(StarLock::z),
            Codec.LONG.fieldOf("until").forGetter(StarLock::until)).apply(i, StarLock::new));

    /** Whether the lock still holds at server tick {@code now}. Pure. */
    public boolean holds(long now) {
        return active && now < until;
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    /** {@code p}'s locked star, if one holds. */
    public static Optional<StarLock> of(ServerPlayer p) {
        StarLock l = p.getData(ModLattice.STAR_LOCK);
        return l.holds(now(p)) ? Optional.of(l) : Optional.empty();
    }

    /** Locks the star {@code id} at End (x, z) as {@code p}'s target, replacing any; quiet (no message). */
    public static StarLock set(ServerPlayer p, long id, double x, double z) {
        StarLock l = new StarLock(true, id, x, z, now(p) + EndOverhaulConfig.skyLockMinutes() * 1200L);
        p.setData(ModLattice.STAR_LOCK, l);
        return l;
    }

    /** Blocks inside the End's world border a locked star's landing is kept (the border's own damage zone aside). */
    public static final double BORDER_MARGIN = 16;

    /**
     * Where this lock lands in the End, as a block column inside {@code border} (the End's): both ways of travelling
     * to a star (Dimensional Phase, the Sealed First Liquid) go through this, so neither lands past the border.
     */
    public int[] endBlock(net.minecraft.world.level.border.WorldBorder border) {
        return clamp(x, z, border.getCenterX(), border.getCenterZ(), border.getSize(), BORDER_MARGIN);
    }

    /**
     * End (x, z) as a block column pulled inside a square border centred on (cx, cz), {@code size} wide, at least
     * {@code margin} blocks in (to its centre if the border is narrower than that). Pure.
     */
    public static int[] clamp(double x, double z, double cx, double cz, double size, double margin) {
        double half = Math.max(0, size / 2 - margin);
        return new int[] {(int) Math.floor(Math.max(cx - half, Math.min(cx + half, x))), (int) Math.floor(Math.max(cz - half, Math.min(cz + half, z)))};
    }

    public static void clear(ServerPlayer p) {
        p.setData(ModLattice.STAR_LOCK, NONE);
    }

    /**
     * A First-sight scan of the light {@code node} locks it, with "Aimed at" on the action bar (its name, and how far
     * its place is from where the player stands in End space).
     */
    public static void aim(ServerPlayer p, SkyGraph.Node node) {
        StarLock was = p.getData(ModLattice.STAR_LOCK);
        boolean fresh = !was.holds(now(p)) || was.id() != node.id();
        set(p, node.id(), node.x(), node.z());
        // The First-sight trip names the kind, the links and the price as well (2026-12-21).
        if (io.github.rowena151.endoverhaul.firstsight.FirstSightTrip.lockSky(p, node)) {
            if (fresh) p.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            return;
        }
        double[] at = EndOverhaulConfig.scale().scale(p.level().dimension().location().toString(),
                io.github.rowena151.endoverhaul.scale.DimensionScale.END, p.getX(), p.getZ()).orElse(new double[] {p.getX(), p.getZ()});
        long dist = Math.round(Math.hypot(node.x() - at[0], node.z() - at[1]));
        p.displayClientMessage(Component.translatable("sky.endoverhaul.aimed", name(p, node.id()), dist).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        if (fresh) p.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** What light {@code id} is called: the name a player gave it, else its seeded name. */
    public static String name(ServerPlayer p, long id) {
        String own = SkyLore.get(p.server).name(id);
        return own != null ? own : SkyNames.generate(SkyNames.nameSeed(p.server.getWorldData().worldGenOptions().seed()), id);
    }
}
