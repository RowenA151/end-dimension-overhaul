package io.github.rowena151.endoverhaul.nest;

import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * What the Moth Roost and the Crawler Sac share with a beehive (Rowen 2026-12-22): shears (a dispenser's too) take what
 * a full one holds, a campfire's smoke calms it, fire beside it drives out what lives inside and burns it away, a
 * burning arrow sets it alight, and its item says what is in it.
 */
public final class Nests {
    private Nests() {}

    /** Set down by a player: like a beehive it holds who lives there, and never makes up for losses by itself as a wild one does. */
    public static final BooleanProperty KEPT = BooleanProperty.create("kept");

    /** Whether {@code s} is a nest a player set down. */
    public static boolean kept(BlockState s) {
        return s.hasProperty(KEPT) && s.getValue(KEPT);
    }

    /** A nest that shears can empty. */
    public interface Shearable {
        /** Shears it if it is full ({@code who} may be nobody: a dispenser). Returns whether it was. */
        boolean harvest(ServerLevel level, BlockPos pos, @Nullable Entity who);
    }

    /** Whether fire that can burn it touches the block (soul fire does not spread, so it is no danger). */
    public static boolean burning(BlockGetter level, BlockPos pos) {
        for (Direction d : Direction.values()) if (level.getBlockState(pos.relative(d)).getBlock() instanceof FireBlock) return true;
        return false;
    }

    /** Whether a lit campfire's smoke reaches it, as for a beehive. */
    public static boolean smoked(Level level, BlockPos pos) {
        return CampfireBlock.isSmokeyPos(level, pos);
    }

    /** An open side to leave by, away from fire if there is one; null if it is walled in. */
    @Nullable
    public static Direction exit(BlockGetter level, BlockPos pos) {
        Direction hot = null;
        for (Direction d : Direction.values()) {
            BlockPos q = pos.relative(d);
            BlockState s = level.getBlockState(q);
            if (!s.getCollisionShape(level, q).isEmpty() || !s.getFluidState().isEmpty()) continue;
            if (!(s.getBlock() instanceof BaseFireBlock)) return d;
            hot = d;
        }
        return hot;
    }

    /** A burning arrow or fireball sets it alight, on the side it struck if that is open. */
    public static void struck(Level level, BlockHitResult hit, Projectile shot) {
        BlockPos pos = hit.getBlockPos();
        if (level.isClientSide || !shot.isOnFire() || !shot.mayInteract(level, pos)) return;
        List<Direction> sides = new ArrayList<>(List.of(hit.getDirection()));
        for (Direction d : Direction.values()) if (d != hit.getDirection()) sides.add(d);
        for (Direction d : sides) {
            BlockPos q = pos.relative(d);
            if (!level.getBlockState(q).isAir()) continue;
            level.setBlockAndUpdate(q, BaseFireBlock.getState(level, q));
            return;
        }
    }

    /** Smoke that hangs about a calmed nest. */
    public static void smokeWisp(Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(3) == 0 && smoked(level, pos))
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble() * 0.4, pos.getZ() + r.nextDouble(), 0, 0.015, 0);
    }

    /** A line such as "Eggs: 2 / 3" for a nest's item, from the state it keeps (else {@code fallback}). */
    public static Component count(ItemStack stack, String what, IntegerProperty p, int fallback, int most) {
        var kept = stack.get(DataComponents.BLOCK_STATE);
        Integer n = kept == null ? null : kept.get(p);
        return Component.translatable("tooltip.endoverhaul.nest." + what, n == null ? fallback : n, most).withStyle(ChatFormatting.GRAY);
    }

    /** At common setup: both burn like wool, and a dispenser's shears work on them. */
    public static void setup() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        fire.setFlammable(ModUnder.MOTH_ROOST.get(), 30, 60);
        fire.setFlammable(ModCaves.CRAWLER_SAC.get(), 30, 60);
        DispenseItemBehavior before = DispenserBlock.DISPENSER_REGISTRY.get(Items.SHEARS);
        DispenserBlock.registerBehavior(Items.SHEARS, new Shears(before));
    }

    /** A dispenser's shears: a nest in front of it first, else what they did before. */
    private static final class Shears extends OptionalDispenseItemBehavior {
        @Nullable private final DispenseItemBehavior before;

        private Shears(@Nullable DispenseItemBehavior before) {
            this.before = before;
        }

        /** The other behaviour plays its own click and smoke, so this only does for a nest. */
        private static boolean nest(BlockSource src) {
            return src.level().getBlockState(front(src)).getBlock() instanceof Shearable;
        }

        private static BlockPos front(BlockSource src) {
            return src.pos().relative(src.state().getValue(DispenserBlock.FACING));
        }

        @Override
        protected ItemStack execute(BlockSource src, ItemStack stack) {
            if (!nest(src)) {
                if (before != null) return before.dispense(src, stack);
                setSuccess(false);
                return stack;
            }
            BlockPos pos = front(src);
            setSuccess(((Shearable) src.level().getBlockState(pos).getBlock()).harvest(src.level(), pos, null));
            if (isSuccess()) stack.hurtAndBreak(1, src.level(), null, i -> {});
            return stack;
        }

        @Override
        protected void playSound(BlockSource src) {
            if (nest(src)) super.playSound(src);
        }

        @Override
        protected void playAnimation(BlockSource src, Direction d) {
            if (nest(src)) super.playAnimation(src, d);
        }
    }

    /** The block's own bits fly and its breaking sound plays, as something tears out of it. */
    public static void tear(ServerLevel level, BlockPos pos) {
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
    }
}
