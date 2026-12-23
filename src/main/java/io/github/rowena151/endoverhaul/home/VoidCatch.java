package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.config.HomeConfig;
import io.github.rowena151.endoverhaul.gravity.NearPoi;
import io.github.rowena151.endoverhaul.registry.ModHome;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A fall caught by a {@link VoidAnchorBlock}: a player in a long, plain fall below a charged one is set down beside it,
 * for one Ender Pearl. Someone gliding, riding, floating down or crouching meant to go, and is left alone. It is a pull,
 * not a teleport, so a Pinstone field round the same home (docs/19) doesn't stop it.
 */
public final class VoidCatch {
    private VoidCatch() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.fallDistance >= HomeConfig.anchorMinFall() && p.tickCount % 4 == 0) tryCatch(p);
        });
    }

    /** Whether the home blocks work here: in the End (and in the game-test server's flat world). */
    public static boolean home(Level level) {
        return level.dimension() == Level.END || level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
    }

    /** Whether {@code p} is in a fall it didn't choose. */
    private static boolean falling(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild && !p.getAbilities().flying && !p.onGround() && !p.isFallFlying() && !p.isPassenger() && !p.isInWater()
                && !p.isShiftKeyDown() && !p.hasEffect(MobEffects.SLOW_FALLING) && !p.hasEffect(MobEffects.LEVITATION)
                && p.fallDistance >= HomeConfig.anchorMinFall();
    }

    /** Catches {@code p} if it is falling near a charged anchor; true when it did. */
    public static boolean tryCatch(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        int r = HomeConfig.anchorRadius();
        if (r <= 0 || !home(level) || !falling(p)) return false;
        List<BlockPos> near = NearPoi.within(level, ModHome.VOID_ANCHOR_POI, p.blockPosition(), r);
        near.sort(Comparator.comparingDouble(a -> a.distSqr(p.blockPosition())));
        for (BlockPos at : near) {
            if (p.getY() > at.getY() - HomeConfig.anchorMinBelow() || !level.isLoaded(at)) continue;
            BlockState s = level.getBlockState(at);
            if (!(s.getBlock() instanceof VoidAnchorBlock) || s.getValue(VoidAnchorBlock.PEARLS) <= 0) continue;
            Optional<Vec3> spot = RespawnAnchorBlock.findStandUpPosition(EntityType.PLAYER, level, at);
            if (spot.isEmpty()) continue; // walled in: another one may have room
            pull(level, p, at, s, spot.get());
            return true;
        }
        return false;
    }

    private static void pull(ServerLevel level, ServerPlayer p, BlockPos at, BlockState s, Vec3 to) {
        level.sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY() + 1, p.getZ(), 40, 0.3, 0.8, 0.3, 0.05);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.VOID_ANCHOR_CATCH.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        int left = s.getValue(VoidAnchorBlock.PEARLS) - 1;
        level.setBlock(at, s.setValue(VoidAnchorBlock.PEARLS, left), Block.UPDATE_ALL);
        p.setDeltaMovement(Vec3.ZERO);
        p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        level.sendParticles(ModWeather.VOID_SPARK.get(), to.x, to.y + 1, to.z, 40, 0.3, 0.8, 0.3, 0.05);
        level.playSound(null, at, ModSounds.VOID_ANCHOR_CATCH.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        p.displayClientMessage(Component.translatable(left > 0 ? "message.endoverhaul.void_anchor.caught" : "message.endoverhaul.void_anchor.caught_last", left), true);
    }
}
