package io.github.rowena151.endoverhaul.onlooker;

import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A player's XP that the Onlookers put into a stone (docs/19): the whole bar of someone who dies in the sight of one,
 * and what their beams pull out. It is a real block, a brimming Steeped End Stone, which holds the exact points until
 * it is broken and then gives every one of them back. Points leave the bar and enter the stone in the same tick.
 */
public final class KeptXp {
    private KeptXp() {}

    /** Where each fallen player's XP was set, told to them once they are back on their feet. */
    private static final Map<UUID, BlockPos> FALLEN = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, KeptXp::onExperienceDrop);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            BlockPos at = FALLEN.remove(e.getEntity().getUUID());
            if (at != null) e.getEntity().displayClientMessage(Component.translatable("message.endoverhaul.onlooker.death", at.getX(), at.getY(), at.getZ()), false);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> FALLEN.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> FALLEN.clear());
    }

    // ---- a bar in points ----

    /** A player's XP bar in points, from its level and progress (totalExperience drifts: enchanting never lowers it). */
    public static long points(Player p) {
        return XpMath.total(p.experienceLevel, Math.round(p.experienceProgress * p.getXpNeededForNextLevel()));
    }

    /** Sets a player's XP bar to exactly {@code points} (level, progress and the total the client is sent). */
    public static void setPoints(ServerPlayer p, long points) {
        long pts = Math.max(0, Math.min(Integer.MAX_VALUE, points));
        p.setExperienceLevels(XpMath.levelOf(pts));
        p.setExperiencePoints(XpMath.remainder(pts));
        p.totalExperience = (int) pts;
    }

    // ---- the stone ----

    /** Whether the block at {@code pos} is a stone brimming with someone's XP. */
    public static boolean kept(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.is(ModHoard.STEEPED_END_STONE.get()) && s.getValue(SteepedEndStoneBlock.STAGE) == SteepedEndStoneBlock.KEPT;
    }

    /**
     * Puts {@code points} into a stone of their own near {@code near}: End Stone lying open to the air there, else a new
     * stone set on the ground. Returns where, or null when there is no ground at all (nothing is taken then).
     */
    @Nullable
    public static BlockPos keep(ServerLevel level, BlockPos near, long points) {
        if (points <= 0) return null;
        BlockPos at = spot(level, near);
        if (at == null) return null;
        level.setBlock(at, ModHoard.STEEPED_END_STONE.get().defaultBlockState().setValue(SteepedEndStoneBlock.STAGE, SteepedEndStoneBlock.KEPT), Block.UPDATE_ALL);
        return add(level, at, points) ? at : null;
    }

    /** Adds {@code points} to the stone at {@code at}; false if no kept stone stands there. */
    public static boolean add(ServerLevel level, BlockPos at, long points) {
        if (!level.isLoaded(at) || !kept(level, at) || !(level.getBlockEntity(at) instanceof SteepedEndStoneBlockEntity be)) return false;
        be.setPoints((int) Math.min(Integer.MAX_VALUE, be.points() + points));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0);
        return true;
    }

    /** The nearest place for a stone within keepReach of {@code near}: bare End Stone first, else open ground to set one on. */
    @Nullable
    static BlockPos spot(ServerLevel level, BlockPos near) {
        int r = OnlookerConfig.keepReach();
        BlockPos stone = null, ground = null;
        double stoneD = Double.MAX_VALUE, groundD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-r, -2 * r, -r), near.offset(r, r, r))) {
            double d = p.distSqr(near);
            if (d >= stoneD || !level.isLoaded(p) || level.isOutsideBuildHeight(p.getY() + 1)) continue;
            BlockState s = level.getBlockState(p);
            if (s.isAir() || !s.isFaceSturdy(level, p, Direction.UP)) continue;
            BlockState over = level.getBlockState(p.above());
            if (!over.canBeReplaced()) continue;
            if (s.is(Blocks.END_STONE)) {
                stone = p.immutable();
                stoneD = d;
            } else if (d < groundD && over.getFluidState().isEmpty()) {
                ground = p.above().immutable();
                groundD = d;
            }
        }
        return stone != null ? stone : ground;
    }

    // ---- a death in sight ----

    /**
     * A player who dies within {@code onlooker.deathRange} of an Onlooker, with a clear line to it, has their whole bar
     * set into a stone where they fell instead of dropping vanilla's few levels (under the eye when they fell into the
     * void). Run last, and skipped when another mod has already taken any of the XP (a grave, a soulbound bar), so
     * nothing is kept twice. With keepInventory the bar is kept anyway, so nothing changes.
     */
    static void onExperienceDrop(LivingExperienceDropEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return;
        if (e.isCanceled() || e.getDroppedExperience() < e.getOriginalExperience()) return;
        if (p.isSpectator() || level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        long whole = points(p);
        if (whole <= 0) return;
        Onlooker witness = witness(level, p);
        if (witness == null) return;
        BlockPos at = keep(level, p.blockPosition(), whole);
        if (at == null) {
            int x = witness.getBlockX(), z = witness.getBlockZ();
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
            if (y > level.getMinBuildHeight()) at = keep(level, new BlockPos(x, y, z), whole);
        }
        if (at == null) return; // nothing but void: vanilla's own drop stands
        setPoints(p, 0); // the dying body keeps nothing
        e.setDroppedExperience(0);
        witness.sawDeath(Vec3.atCenterOf(at));
        FALLEN.put(p.getUUID(), at);
    }

    /** The nearest living Onlooker that sees {@code p}: within deathRange with a clear line between them; null if none. */
    @Nullable
    public static Onlooker witness(ServerLevel level, Player p) {
        double r = OnlookerConfig.deathRange();
        if (r <= 0) return null;
        Onlooker best = null;
        double bestSq = r * r;
        for (Onlooker o : level.getEntitiesOfClass(Onlooker.class, new AABB(p.blockPosition()).inflate(r), Onlooker::isAlive)) {
            double d = o.distanceToSqr(p);
            if (d <= bestSq && o.sees(p)) {
                best = o;
                bestSq = d;
            }
        }
        return best;
    }

    /** The sound of XP going into the eye or coming out of it. */
    static void sound(ServerLevel level, Onlooker o, boolean in) {
        level.playSound(null, o.getX(), o.getY(), o.getZ(), in ? ModOnlookers.DRAW.get() : ModOnlookers.PAY.get(), SoundSource.NEUTRAL, 0.6F,
                (in ? 0.8F : 1.1F) + 0.2F * level.random.nextFloat());
    }
}
