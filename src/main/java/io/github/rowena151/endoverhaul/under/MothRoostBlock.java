package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.weather.WeatherMath;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;
import org.joml.Vector3f;

/**
 * Moth Roost (plan Dec 21, Lantern Hollow): a papery lantern that hangs from a hollow's ceiling and works like a bee nest
 * for Chorus Moths. Up to {@code roostCapacity} moths rest inside ({@link #MOTHS}); each adds light (a full roost is light
 * 14, which Seam Crawlers never step into). A moth that made a chorus flower grow brings home a dust ({@link #DUST}, to 5).
 * At night the roost lets its moths out (they fly up the flue, {@link MothFlights}); by day they come home. In a hollow a
 * few are always out while a player is near, and lost ones are made up for ({@link RoostLife}). With two or
 * more moths in and a chorus flower near, it hatches a new moth every {@code hatchTicks}, under the {@code mothCap}.
 * Shears on a full roost: calmed by a light of 10 or a campfire's smoke under it, 3 Moth Dust; not calmed, the moths
 * scatter and the dust is lost. Smoke also keeps the moths in at night. Fire beside it drives them out, and it burns. Silk Touch keeps the roost with its moths (the item keeps the state); without it the moths fly off.
 *
 * <p>All its state is in the block state, so it needs no block entity.
 */
public class MothRoostBlock extends Block implements Nests.Shearable {
    public static final IntegerProperty MOTHS = IntegerProperty.create("moths", 0, 3);
    public static final IntegerProperty DUST = IntegerProperty.create("dust", 0, 5);
    public static final int FULL_DUST = 5;
    /** Moth Dust in the air. */
    private static final DustParticleOptions GRAINS = new DustParticleOptions(new Vector3f(0.93F, 0.89F, 1.0F), 0.8F);

    /** A paper lantern under its strand. */
    private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(box(3, 1, 3, 13, 13, 13), box(5, 13, 5, 11, 15, 11), box(7, 15, 7, 9, 16, 9));

    public MothRoostBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(MOTHS, 0).setValue(DUST, 0).setValue(Nests.KEPT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(MOTHS, DUST, Nests.KEPT);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(Nests.KEPT, true);
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return SHAPE;
    }

    /** The roost's light: {@code roostBaseLight} + {@code roostLightPerMoth} per moth inside. */
    public static int light(BlockState s) {
        return Math.min(15, UnderConfig.roostBaseLight() + UnderConfig.roostLightPerMoth() * s.getValue(MOTHS));
    }

    public static boolean hasRoom(BlockState s) {
        return s.getValue(MOTHS) < UnderConfig.roostCapacity();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && !level.isClientSide) level.scheduleTick(pos, this, Nests.burning(level, pos) ? 1 : UnderConfig.roostTickInterval());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        level.scheduleTick(pos, this, UnderConfig.roostTickInterval());
        boolean night = WeatherMath.night(level.getDayTime());
        if (Nests.burning(level, pos)) {
            scatter(level, pos); // hung where a fire already burned
            return;
        }
        boolean smoked = Nests.smoked(level, pos);
        var hollow = smoked ? null : MothFlights.hollowAt(level, pos);
        if (hollow != null) {
            RoostLife.tick(level, pos, hollow, night);
            state = level.getBlockState(pos);
        }
        if (night) {
            if (state.getValue(MOTHS) > 0 && !smoked) release(level, pos, true);
            return;
        }
        if (r.nextDouble() < UnderConfig.roostTickInterval() / (double) HomesConfig.mothHatchTicks()) hatch(level, pos);
    }

    /** A moth goes in: one more inside, and a dust if it carried one. Returns false (it stays out) when the roost is full or someone has fed or named the moth (a roost keeps neither meals nor names). */
    public static boolean enter(ServerLevel level, BlockPos pos, ChorusMoth moth) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof MothRoostBlock) || !hasRoom(s) || moth.fed() || moth.hasCustomName() || Nests.burning(level, pos)) return false;
        if (Nests.kept(s) && !pos.equals(MothFlights.home(moth))) MothFlights.taken(level, moth); // a player has it now; between a hollow's own roosts none is lost
        boolean dusted = MothFlights.takeDust(moth);
        s = s.setValue(MOTHS, s.getValue(MOTHS) + 1);
        if (dusted) s = s.setValue(DUST, Math.min(FULL_DUST, s.getValue(DUST) + 1));
        level.setBlockAndUpdate(pos, s);
        moth.discard();
        return true;
    }

    /** Lets every moth out under the roost; {@code flight} sends them up the flue (night), else they just scatter. */
    public static int release(ServerLevel level, BlockPos pos, boolean flight) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof MothRoostBlock)) return 0;
        int n = s.getValue(MOTHS);
        for (int i = 0; i < n; i++) {
            ChorusMoth m = letOut(level, pos, MobSpawnType.TRIGGERED);
            if (m != null && flight) MothFlights.startPlume(level, m, pos);
        }
        level.setBlockAndUpdate(pos, s.setValue(MOTHS, 0));
        return n;
    }

    /** A moth of this roost's, new in the air under it (the caller counts it out of the block), or null. */
    @Nullable
    static ChorusMoth letOut(ServerLevel level, BlockPos pos, MobSpawnType why) {
        ChorusMoth m = ModPrey.CHORUS_MOTH.get().create(level);
        if (m == null) return null;
        m.moveTo(pos.getX() + 0.5, pos.getY() - 0.6, pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), why, null);
        if (Nests.kept(level.getBlockState(pos))) m.setPersistenceRequired();
        MothFlights.setHome(m, pos);
        return level.addFreshEntity(m) ? m : null;
    }

    /** A hatching: with 2 or more moths in, a chorus flower near and few moths about, a new moth joins (inside if there is room). */
    public static boolean hatch(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof MothRoostBlock) || s.getValue(MOTHS) < 2) return false;
        int fr = UnderConfig.roostHatchFlowerRange();
        if (BlockPos.findClosestMatch(pos, fr, fr, p -> level.getBlockState(p).is(Blocks.CHORUS_FLOWER)).isEmpty()) return false;
        int cr = UnderConfig.roostMothCapRange();
        int out = level.getEntitiesOfClass(ChorusMoth.class, new AABB(pos).inflate(cr)).size();
        if (out + s.getValue(MOTHS) >= UnderConfig.roostMothCap()) return false;
        if (hasRoom(s)) {
            level.setBlockAndUpdate(pos, s.setValue(MOTHS, s.getValue(MOTHS) + 1));
        } else if (Nests.kept(s)) {
            return false; // full: what it saves would pile up round it
        } else {
            ChorusMoth m = ModPrey.CHORUS_MOTH.get().create(level);
            if (m == null) return false;
            m.moveTo(pos.getX() + 0.5, pos.getY() - 0.6, pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.BREEDING, null);
            MothFlights.setHome(m, pos);
            level.addFreshEntity(m);
        }
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() - 0.2, pos.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.01);
        return true;
    }

    /** Whether a light source of {@code calmLight} or more is within {@code calmReach} blocks under the roost, or a campfire smokes it. */
    public static boolean calm(Level level, BlockPos pos) {
        if (Nests.smoked(level, pos)) return true;
        for (int i = 1; i <= UnderConfig.roostCalmReach(); i++)
            if (level.getBlockState(pos.below(i)).getLightEmission(level, pos.below(i)) >= UnderConfig.roostCalmLight()) return true;
        return false;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) || state.getValue(DUST) < FULL_DUST) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel sl && harvest(sl, pos, player))
            stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Shears a full roost: calm, its dust drops and the moths stay in; else the dust is blown away as they burst out. */
    @Override
    public boolean harvest(ServerLevel level, BlockPos pos, @Nullable Entity who) {
        BlockState s = level.getBlockState(pos);
        if (!s.is(this) || s.getValue(DUST) < FULL_DUST) return false;
        level.setBlockAndUpdate(pos, s.setValue(DUST, 0));
        level.gameEvent(who, GameEvent.SHEAR, pos);
        if (calm(level, pos)) {
            Block.popResource(level, pos.below(), new ItemStack(ModPrey.MOTH_DUST.get(), UnderConfig.roostShearDust()));
            level.playSound(null, pos, ModSounds.NEST_HARVEST.get(), SoundSource.BLOCKS, 1.0F, 1.1F);
            puff(level, pos, 14, 0.02);
        } else {
            level.playSound(null, pos, ModSounds.NEST_HARVEST.get(), SoundSource.BLOCKS, 0.7F, 1.1F);
            puff(level, pos, 50, 0.12);
            scatter(level, pos);
        }
        return true;
    }

    /** Dust off the lantern: pale grains, some of them catching the light. */
    private static void puff(ServerLevel level, BlockPos pos, int n, double speed) {
        level.sendParticles(GRAINS, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, n, 0.35, 0.25, 0.35, 0);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, n / 3, 0.2, 0.2, 0.2, speed);
    }

    /** Every moth bursts out by an open side and stays away for a while. Returns them. Public for tests. */
    public static List<ChorusMoth> scatter(ServerLevel level, BlockPos pos) {
        List<ChorusMoth> out = new ArrayList<>();
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof MothRoostBlock) || s.getValue(MOTHS) == 0) return out;
        level.setBlockAndUpdate(pos, s.setValue(MOTHS, 0));
        Direction d = Nests.exit(level, pos);
        for (int i = 0; i < s.getValue(MOTHS); i++) {
            ChorusMoth m = letOut(level, pos, MobSpawnType.TRIGGERED);
            if (m == null) continue;
            if (d != null) m.setPos(pos.getX() + 0.5 + d.getStepX() * 0.8, pos.getY() + 0.3 + d.getStepY() * 0.9, pos.getZ() + 0.5 + d.getStepZ() * 0.8);
            double a = level.random.nextDouble() * Math.PI * 2;
            m.setDeltaMovement(Math.cos(a) * 0.3 + (d == null ? 0 : d.getStepX() * 0.2), 0.1, Math.sin(a) * 0.3 + (d == null ? 0 : d.getStepZ() * 0.2));
            MothFlights.stayOut(m, level.getGameTime() + UnderConfig.roostScatterTicks());
            out.add(m);
        }
        level.playSound(null, pos, ModSounds.MOTH_ROOST_SCATTER.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return out;
    }

    /** Fire beside it drives the moths out before the paper burns. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (level instanceof ServerLevel sl && state.getValue(MOTHS) > 0 && Nests.burning(level, pos)) scatter(sl, pos);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile shot) {
        Nests.struck(level, hit, shot);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** A comparator reads its dust. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(DUST);
    }

    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        var silk = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) return;
        // the block is already gone: let its moths fly off where it hung
        int n = state.getValue(MOTHS);
        for (int i = 0; i < n; i++) {
            ChorusMoth m = ModPrey.CHORUS_MOTH.get().create(level);
            if (m == null) continue;
            m.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
            if (Nests.kept(state)) {
                m.setPersistenceRequired();
                MothFlights.setHome(m, pos); // a roost hung there again takes them in
            }
            level.addFreshEntity(m);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (state.getValue(MOTHS) > 0 && r.nextInt(6) == 0)
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + r.nextDouble(), pos.getY() - 0.1, pos.getZ() + r.nextDouble(), 0, -0.01, 0);
        // a full one sheds, so it shows from across a hollow that it is ready
        if (state.getValue(DUST) >= FULL_DUST && r.nextInt(3) == 0)
            level.addParticle(GRAINS, pos.getX() + 0.25 + r.nextDouble() * 0.5, pos.getY() - 0.05, pos.getZ() + 0.25 + r.nextDouble() * 0.5, 0, 0, 0);
        Nests.smokeWisp(level, pos, r);
    }
}
