package io.github.rowena151.endoverhaul.coral;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Domain Coral (placed features): a glowing growth on End Stone that feeds on breath and reads a domain's health with
 * no UI. Living coral spreads slowly over End Stone while it is fed (an active domain or a Heart's zone), faster near
 * breath clouds; a bottle of dragon's breath cultivates it and Phantom Membrane makes it surge. When its domain dies it
 * bleaches, the Eyrie first and outward over hours after the coral grace; bleached coral slowly comes back to life once
 * the domain is resummoned. Used for both kinds: {@code living} picks the behaviour.
 */
public class DomainCoralBlock extends TooltipBlock {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 13, 14);
    private final boolean living;

    public DomainCoralBlock(boolean living, Properties p) {
        super(p);
        this.living = living;
    }

    public boolean living() {
        return living;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** It grows on End Stone and the Grove's soils. */
    public static boolean ground(BlockState below) {
        return below.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return ground(level.getBlockState(pos.below()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Fed: inside an active domain or a placed Heart's zone. */
    public static boolean fed(ServerLevel level, BlockPos pos) {
        return BreathGrazer.nourishing(level, Vec3.atCenterOf(pos));
    }

    /**
     * A roll for growth at base {@code chance}, multiplied near a breath cloud or a Breath Grazer (8 blocks): coral grows toward breath.
     * Rolls first, so the lookup runs only for a roll that the multiplier could make good.
     */
    private static boolean grows(ServerLevel level, BlockPos pos, RandomSource r, double chance) {
        double roll = r.nextDouble();
        if (roll < chance) return true;
        return roll < chance * EndOverhaulConfig.coralBreathFactor() && Breath.breathed(level, pos, 8);
    }

    /** Living coral (plants and floor fans) within 3 blocks (1 up or down) of {@code pos}. */
    public static int crowd(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3)))
            if (level.getBlockState(q).is(ModCoral.DOMAIN_CORAL.get()) || level.getBlockState(q).is(ModCoral.DOMAIN_CORAL_FAN.get())) n++;
        return n;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        boolean fed = fed(level, pos);
        if (living) {
            if (fed) {
                // It spreads in patches, not carpets: not where enough coral already grows.
                if (grows(level, pos, r, EndOverhaulConfig.coralSpreadChance()) && crowd(level, pos) < EndOverhaulConfig.coralCrowd())
                    spread(level, pos, r, 1, 6, EndOverhaulConfig.coralFanSpreadChance());
            } else if (bleachDue(level, pos) && !io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) {
                level.setBlock(pos, ModCoral.BLEACHED_DOMAIN_CORAL.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        } else if (fed && grows(level, pos, r, EndOverhaulConfig.coralRegrowChance()) && !io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) {
            level.setBlock(pos, ModCoral.DOMAIN_CORAL.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * Whether unfed coral at {@code pos} has bleached by now: in a dead domain, once the coral grace has run from the
     * domain's death plus a delay that grows with distance from the Eyrie (so it bleaches outward); anywhere else that
     * no domain or Heart feeds (coral carried into the Wastes, or out of the End), at once.
     */
    public static boolean bleachDue(ServerLevel level, BlockPos pos) {
        return level.getGameTime() >= bleachAt(level, pos);
    }

    /**
     * The game time unfed coral at {@code pos} bleaches at ({@link Long#MIN_VALUE}: at once, no dead domain holds it), as
     * {@link #bleachDue} reads it; life catch-up waits for it too.
     */
    public static long bleachAt(ServerLevel level, BlockPos pos) {
        DomainRegistry.Entry dead = Destabilisation.deadDomain(level, pos.getX() + 0.5, pos.getZ() + 0.5);
        if (dead == null) return Long.MIN_VALUE;
        ClusterLattice l = EndLattice.get(level.getServer());
        int s = l.settings().endScale();
        double x = (pos.getX() + 0.5) / s, z = (pos.getZ() + 0.5) / s;
        Cluster c = l.nearestCluster(x, z);
        double d = Math.min(1.0, c.distance(x, z) / Math.max(1, c.domainRadius()));
        return dead.stateSince() + delay(d);
    }

    /** Ticks after a domain's death before coral at fraction {@code d} (0 Eyrie, 1 edge) of its radius bleaches. */
    public static long delay(double d) {
        return EndOverhaulConfig.coralBleachTicks() + Math.round(Math.max(0, Math.min(1, d)) * EndOverhaulConfig.coralBleachSpreadTicks());
    }

    /**
     * Spreads up to {@code count} new living coral onto bare End Stone within 2 blocks (1 up or down), trying at most
     * {@code tries} spots; returns how many grew.
     */
    public static int spread(ServerLevel level, BlockPos from, RandomSource r, int count, int tries) {
        return spread(level, from, r, count, tries, 0.0);
    }

    /** As {@link #spread(ServerLevel, BlockPos, RandomSource, int, int)}, each new growth a fan with chance {@code fanChance}. */
    public static int spread(ServerLevel level, BlockPos from, RandomSource r, int count, int tries, double fanChance) {
        int grown = 0;
        BlockState coral = ModCoral.DOMAIN_CORAL.get().defaultBlockState(), fan = ModCoral.DOMAIN_CORAL_FAN.get().defaultBlockState();
        for (int i = 0; i < tries && grown < count; i++) {
            BlockPos col = from.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
            if (!level.isLoaded(col)) continue;
            // The spot in this column, one up to one down, that is bare air over End Stone.
            BlockPos at = null;
            for (int dy = 1; dy >= -1 && at == null; dy--) {
                BlockPos q = col.above(dy);
                if (level.getBlockState(q).isAir() && ground(level.getBlockState(q.below()))) at = q;
            }
            if (at == null) continue;
            // Now and then a fan instead of a plant.
            level.setBlock(at, r.nextDouble() < fanChance ? fan : coral, Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.GLOW, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 4, 0.25, 0.2, 0.25, 0.0);
            grown++;
        }
        return grown;
    }

    /**
     * Coral Dust on bleached coral (audit 2026-12-17): wakes it to {@code living} at once, but only where living coral could
     * live (fed: an active domain or a placed Heart's zone); elsewhere it fails with a hint. One dust per use.
     */
    public static ItemInteractionResult wake(ItemStack dust, Level level, BlockPos pos, Player player, BlockState living) {
        if (!(level instanceof ServerLevel sl)) return ItemInteractionResult.SUCCESS;
        if (!fed(sl, pos)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.coral_dust.starved"), true);
            level.playSound(null, pos, ModSounds.CORAL_REFUSE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
            return ItemInteractionResult.FAIL;
        }
        level.setBlock(pos, living, Block.UPDATE_ALL);
        level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, pos);
        sl.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.0);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.0);
        level.playSound(null, pos, ModSounds.CORAL_WAKE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        dust.consume(1, player);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!living && held.is(ModCoral.CORAL_DUST.get())) return wake(held, level, pos, player, ModCoral.DOMAIN_CORAL.get().defaultBlockState());
        boolean breath = held.is(Items.DRAGON_BREATH), membrane = held.is(Items.PHANTOM_MEMBRANE) || held.is(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get());
        if (!living || (!breath && !membrane)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level instanceof ServerLevel sl)) return ItemInteractionResult.SUCCESS;
        if (!fed(sl, pos)) {
            // Starved coral takes nothing: it needs its domain (or a Heart) to live on.
            level.playSound(null, pos, ModSounds.CORAL_REFUSE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
            return ItemInteractionResult.FAIL;
        }
        int grown = breath ? spread(sl, pos, sl.random, EndOverhaulConfig.coralBreathGrowth(), 12)
                : spread(sl, pos, sl.random, EndOverhaulConfig.coralMembraneGrowth(), 24);
        if (grown == 0) return ItemInteractionResult.FAIL;
        level.playSound(null, pos, breath ? SoundEvents.BOTTLE_EMPTY : ModSounds.CORAL_WAKE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (breath) player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.GLASS_BOTTLE)));
        else held.consume(1, player);
        return ItemInteractionResult.SUCCESS;
    }
}
