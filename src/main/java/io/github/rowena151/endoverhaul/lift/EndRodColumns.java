package io.github.rowena151.endoverhaul.lift;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * End Rod light columns (general list, End Rods): rods stacked end to end in a straight vertical line of
 * {@code lift.rodColumnMin} or more gently slow anything falling past them, like a guide rail of light. Only fast
 * falls are looked at, so the check costs nothing for anything standing or walking.
 */
public final class EndRodColumns {
    private EndRodColumns() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EndRodColumns::onTick);
    }

    private static void onTick(EntityTickEvent.Pre e) {
        if (e.getEntity() instanceof LivingEntity living) slow(living);
    }

    /** Slows one falling entity if a light column is beside it; true if it did. */
    public static boolean slow(LivingEntity e) {
        int min = EndOverhaulConfig.rodColumnMin();
        if (min <= 0 || e.onGround() || e.isFallFlying() || e.isSpectator()) return false;
        double maxFall = EndOverhaulConfig.rodColumnMaxFall();
        Vec3 v = e.getDeltaMovement();
        if (v.y >= -maxFall && e.fallDistance <= 1.0F) return false;
        if (e instanceof Player p && p.getAbilities().flying) return false;
        if (!nearColumn(e.level(), e.getBoundingBox(), EndOverhaulConfig.rodColumnRadius(), min)) return false;
        e.resetFallDistance();
        Level level = e.level();
        boolean mine = level.isClientSide ? e.isControlledByLocalInstance() : !(e instanceof Player);
        if (mine) e.setDeltaMovement(v.x, LiftMath.slowFall(v.y, maxFall), v.z);
        return true;
    }

    /** Whether a light column of at least {@code min} rods stands within {@code radius} blocks of the box, at its feet. */
    public static boolean nearColumn(Level level, AABB box, double radius, int min) {
        int x0 = Mth.floor(box.minX - radius), x1 = Mth.floor(box.maxX + radius);
        int z0 = Mth.floor(box.minZ - radius), z1 = Mth.floor(box.maxZ + radius);
        int y0 = Mth.floor(box.minY) - 1, y1 = Mth.floor(box.minY);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = y0; y <= y1; y++) {
                    p.set(x, y, z);
                    if (vertical(level.getBlockState(p)) && lineLength(level, p) >= min) return true;
                }
        return false;
    }

    private static boolean vertical(BlockState s) {
        return s.is(Blocks.END_ROD) && s.getValue(EndRodBlock.FACING).getAxis() == Direction.Axis.Y;
    }

    /** Rods in the straight vertical line through {@code at} (which must be one). */
    public static int lineLength(Level level, BlockPos at) {
        int n = 1;
        BlockPos.MutableBlockPos p = at.mutable();
        for (int i = 1; i < 64 && vertical(level.getBlockState(p.setY(at.getY() + i))); i++) n++;
        for (int i = 1; i < 64 && vertical(level.getBlockState(p.setY(at.getY() - i))); i++) n++;
        return n;
    }
}
