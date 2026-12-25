package io.github.rowena151.endoverhaul.boss;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * The Great Shell, what is left of the Great Crab's house: everything worn that a player near it carries mends by itself,
 * whatever it is made of and without Mending or experience.
 */
public class GreatShellBlock extends BossBlock {
    public static final MapCodec<GreatShellBlock> CODEC = simpleCodec(GreatShellBlock::new);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);
    /** Ticks between two rounds. */
    public static final int EVERY = 40;

    public GreatShellBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<GreatShellBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape shape() {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBosses.GREAT_SHELL_BE.get()) return null;
        return (l, p, s, e) -> {
            if ((l.getGameTime() + p.hashCode()) % EVERY == 0) mend((ServerLevel) l, p);
        };
    }

    /** One round: every damaged thing on every player in range gets some of its durability back. Public for tests. */
    public static int mend(ServerLevel level, BlockPos pos) {
        boolean crowned = crowned(level, pos);
        int range = crowned ? BossConfig.shellBeaconRange() : BossConfig.shellRange(), by = crowned ? BossConfig.shellBeaconMends() : BossConfig.shellMends(), mended = 0;
        if (by <= 0) return 0;
        Vec3 at = pos.getCenter();
        for (Player p : level.players()) {
            if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(at) > (double) range * range) continue;
            int his = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) his += mend(p.getInventory().getItem(i), by) ? 1 : 0;
            if (his == 0) continue;
            mended += his;
            if (level.random.nextInt(4) == 0) {
                level.playSound(null, pos, ModSounds.GREAT_SHELL_MEND.get(), SoundSource.BLOCKS, 0.5F, 0.9F + level.random.nextFloat() * 0.2F);
                level.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y + 0.3, at.z, 6, 0.35, 0.2, 0.35, 0.02);
                level.sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY(0.5), p.getZ(), 5, 0.3, 0.5, 0.3, 0.01);
            }
        }
        return mended;
    }

    private static boolean mend(ItemStack s, int by) {
        if (s.isEmpty() || !s.isDamaged() || !s.isRepairable()) return false;
        s.setDamageValue(Math.max(0, s.getDamageValue() - by));
        return true;
    }

    /** Only there to be ticked. */
    public static class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(ModBosses.GREAT_SHELL_BE.get(), pos, state);
        }
    }
}
