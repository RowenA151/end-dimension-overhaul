package io.github.rowena151.endoverhaul.lift;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.terrain.Gusts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Wind lift (Dec 22): where the End's one wind meets a wall of rock (a Ribbon's curled edge, an island's windward cliff, a
 * wall a player built) it is turned upward, and an Elytra gliding along that wall is carried by it, hardest in a gust. It
 * comes from the rock alone, whatever biome it stands in, and dust streaming up the face shows it ({@code client.OpenAir}).
 */
public final class WindLift {
    private WindLift() {}

    private static final ResourceKey<Biome> WASTES = key("end_wastes"), MARGIN = key("first_margin"), RIBBONS = key("ribbons");
    /** Blocks downwind and upwind of a spot at which the land is read. */
    private static final int[] DOWNWIND = {2, 6, 10, 14}, UPWIND = {8, 16};
    /** Height of a wall that turns the whole wind, and the least that turns any. */
    private static final double WHOLE = 10, LEAST = 4;

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, EndOverhaul.id(path));
    }

    /** How open to the wind the land at a spot lies, 0..1: how much dust and sound a gust has there. It has no say in the lift. */
    public static double exposure(Level level, BlockPos at) {
        var b = level.getBiome(at);
        if (b.is(RIBBONS)) return 1;
        if (b.is(WASTES)) return OpenLandConfig.gustWastes();
        if (b.is(ModPatchBiomes.OBSIDIAN_WASTES)) return OpenLandConfig.gustObsidian();
        if (b.is(MARGIN)) return OpenLandConfig.gustMargin();
        return 0;
    }

    /** How hard the wind gusts at (x, z) now, 0..1. */
    public static double gust(Level level, double x, double z) {
        return Gusts.strength(x, z, level.getGameTime(), Math.toRadians(OpenLandConfig.windDegrees()), OpenLandConfig.gustFront(), OpenLandConfig.gustPeriod());
    }

    /** A wall that faces the wind, just downwind of a spot: the height of its top, and how much of the wind it turns up, 0..1. */
    public record Wall(double top, double turn) {
        public static final Wall NONE = new Wall(0, 0);
    }

    /** The wall the wind meets at (x, z), or {@link Wall#NONE}. */
    public static Wall wall(Level level, double x, double z) {
        double wind = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(wind), wz = Math.sin(wind);
        double down = -1, up = -1;
        for (int d : DOWNWIND) down = Math.max(down, ground(level, x + wx * d, z + wz * d));
        if (down <= 0) return Wall.NONE;
        for (int d : UPWIND) up = Math.max(up, ground(level, x - wx * d, z - wz * d));
        double high = down - Math.max(up, 0);
        return high < LEAST ? Wall.NONE : new Wall(down, Math.min(1, (high - LEAST + 2) / (WHOLE - LEAST + 2)));
    }

    /** Whether (x, z) lies right at the foot of wall {@code w}, where the air streams up its face. */
    public static boolean atFace(Level level, double x, double z, Wall w) {
        double wind = Math.toRadians(OpenLandConfig.windDegrees());
        return ground(level, x, z) < w.top() - 3 && ground(level, x + Math.cos(wind) * 2.5, z + Math.sin(wind) * 2.5) >= w.top() - 3;
    }

    private static double ground(Level level, double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        return level.hasChunk(bx >> 4, bz >> 4) ? SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, bx, bz) : 0;
    }

    /** How much of the wall's lift is felt at height {@code y}: whole from 8 under its top to 6 over it, gone {@code lift.reach} over it and 24 under. */
    public static double felt(double y, double top) {
        double over = y - top, reach = OpenLandConfig.liftReach();
        if (over > 6) return Mth.clamp((reach - over) / Math.max(1, reach - 6), 0, 1);
        return over < -8 ? Mth.clamp((24 + over) / 16, 0, 1) : 1;
    }

    /**
     * A glider's speed after a tick of lift {@code strength} (0..1): pushed up, but never past {@code lift.climb}. Wings make their speed
     * from falling, and the wind stops the fall, so it carries them on as well, the way they look, up to {@code lift.carry}.
     */
    public static Vec3 lifted(Vec3 v, Vec3 look, double strength) {
        if (strength <= 0) return v;
        double most = OpenLandConfig.liftClimb() * strength;
        // wings turn speed into climb: with their nose up past the fastest climb it adds nothing
        double carry = OpenLandConfig.liftCarryPush() * strength * (most <= 0 ? 0 : Mth.clamp(1 - (v.y - most) / (0.1 * most), 0, 1));
        if (v.y < most) v = new Vec3(v.x, Math.min(most, v.y + OpenLandConfig.liftPush() * strength), v.z);
        double on = Math.min(carry, OpenLandConfig.liftCarry() - v.horizontalDistance());
        return on <= 0 ? v : v.add(look.x * on, 0, look.z * on);
    }

    /** How hard the wind lifts at a spot in the air, 0..1. */
    public static double strength(Level level, double x, double y, double z) {
        if (OpenLandConfig.liftPush() <= 0 || level.dimension() != Level.END) return 0;
        Wall w = wall(level, x, z);
        if (w.turn() <= 0) return 0;
        return felt(y, w.top()) * w.turn() * (0.6 + 0.4 * gust(level, x, z));
    }

    /** On the glider's own client, which moves them. */
    public static void onTick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (!p.isLocalPlayer() || !p.isFallFlying()) return;
        double s = strength(p.level(), p.getX(), p.getY(), p.getZ());
        if (s > 0) p.setDeltaMovement(lifted(p.getDeltaMovement(), p.getLookAngle(), s));
    }
}
