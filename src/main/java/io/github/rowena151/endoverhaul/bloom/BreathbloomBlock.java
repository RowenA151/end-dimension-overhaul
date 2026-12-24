package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.BreathTide;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModSounds;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Breathbloom (ecosystem v2, Chorus Grove): a scaly bud on Grove floors that is open and glows wherever its domain
 * lives, or over a placed Heart's zone. Its power comes from where it stands: 15 at the centre of the domain falling to
 * 1 at its edge, a little more at a high Breath Tide, none outside a domain or in a dead one. A comparator beside it
 * reads that power (a way to find the Eyrie), and a Breath Grazer that drifts onto it eats it and comes into breeding mode; then it stays
 * shut for about a day. A bottle of dragon's breath plants a new bud nearby. A glass bottle drawn from an
 * open bloom fills with dragon's breath and shuts it for the same day ({@link #bottle}). Bone meal does nothing. While open it
 * condenses the dragon's presence into XP every few minutes and holds it (crowded blooms share; {@link BloomXp#shares}) ({@link #STORED}); it lets the held XP go
 * only when a player comes close or a redstone signal reaches it, as one orb dropped below it ({@link #release}).
 * <p>
 * World gen sets blooms already open; a shut one re-reads its domain on a random tick, and an open one re-checks itself
 * on a short scheduled tick and shuts when its domain has died.
 */
public class BreathbloomBlock extends TooltipBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    /** Spent: eaten by a Grazer or bottled, shut until its long scheduled tick comes round. */
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    /** Condensed XP held in the bloom, in orbs of {@code bloom.xpAmount}; capped by {@code bloom.xpStoreMax}. */
    public static final int MAX_STORED = 16;
    public static final IntegerProperty STORED = IntegerProperty.create("stored", 0, MAX_STORED);
    private static final VoxelShape CLOSED = Block.box(5, 0, 5, 11, 16, 11), OPENED = Block.box(1, 0, 1, 15, 12, 15);

    public BreathbloomBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(SPENT, false).setValue(POWER, 0).setValue(STORED, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(OPEN, SPENT, POWER, STORED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(OPEN) ? OPENED : CLOSED;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(ModBloom.BREATHBLOOM_SOIL);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) && !GroveFloorBlock.greyed(other) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    // ---- power from the domain ----

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(OPEN) ? state.getValue(POWER) : 0;
    }

    /**
     * The bloom's power at {@code pos}: by its distance from the centre of the living domain it stands in (15 at the
     * centre down to 1 at the edge), lifted a little by the Breath Tide; 15 in a Dragon Storm; 0 outside any domain or in a dead one.
     */
    public static int domainPower(ServerLevel level, BlockPos pos) {
        io.github.rowena151.endoverhaul.lattice.Domain c = Domains.livingAt(level, pos.getX() + 0.5, pos.getZ() + 0.5);
        if (c == null) return 0;
        // A Dragon Storm opens every bloom in its domain wide (T14).
        if (io.github.rowena151.endoverhaul.weather.DomainWeather.kindAt(level, pos) == io.github.rowena151.endoverhaul.weather.WeatherKind.DRAGON_STORM) return 15;
        int e = EndLattice.get(level.getServer()).settings().endScale();
        int base = DomainLife.bloomPower(c.distance((pos.getX() + 0.5) / e, (pos.getZ() + 0.5) / e), c.radius());
        return DomainLife.withTide(base, BreathTide.fraction(level.getDayTime()), EndOverhaulConfig.bloomTideBonus());
    }

    /** Opens (or re-reads) the bloom with {@code power}; schedules the re-check that closes it again. Spent blooms stay shut. */
    public static void open(ServerLevel level, BlockPos pos, BlockState state, int power) {
        if (state.getValue(SPENT)) return;
        if (!state.getValue(OPEN)) {
            level.playSound(null, pos, ModSounds.BREATHBLOOM_OPEN.get(), SoundSource.BLOCKS, 0.6F, 0.9F + level.random.nextFloat() * 0.3F);
            level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        }
        BlockState next = state.setValue(OPEN, true).setValue(POWER, power);
        if (next != state) level.setBlock(pos, next, Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), EndOverhaulConfig.bloomRecheckTicks());
    }

    /** A spent bloom broken and set down again is still spent (its item carries the state), and its day starts over. */
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        Boolean spent = ctx.getItemInHand().getOrDefault(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                net.minecraft.world.item.component.BlockItemStateProperties.EMPTY).get(SPENT);
        return defaultBlockState().setValue(SPENT, Boolean.TRUE.equals(spent));
    }

    /** A newly set bud reads its domain at once; a spent one waits out its day. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(state.getBlock())) level.scheduleTick(pos, this, state.getValue(SPENT) ? EndOverhaulConfig.bloomSpentTicks() : 1);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(OPEN) && (!state.getValue(SPENT) || state.getValue(STORED) > 0);
    }

    /** A shut bloom opens when its domain lives (or comes back), or over a placed Heart's zone (no domain, so no power). */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        // A shut bloom still holding XP lets it go to a player or redstone now and then.
        if (state.getValue(STORED) > 0 && shouldRelease(level, pos)) {
            release(level, pos);
            state = level.getBlockState(pos);
        }
        if (state.getValue(SPENT)) return;
        int power = domainPower(level, pos);
        if (power > 0 || Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos))) open(level, pos, state, power);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (state.getValue(SPENT)) state = state.setValue(SPENT, false); // its day shut is over
        int power = domainPower(level, pos);
        boolean open = power > 0 || Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos));
        if (open && feedGrazer(level, pos)) {
            level.setBlock(pos, state.setValue(OPEN, false).setValue(POWER, 0).setValue(SPENT, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, EndOverhaulConfig.bloomSpentTicks());
            return;
        }
        BlockState next = state.setValue(OPEN, open).setValue(POWER, open ? power : 0);
        if (next != level.getBlockState(pos)) level.setBlock(pos, next, Block.UPDATE_ALL);
        if (open) {
            if (BloomXp.due(level.getGameTime(), EndOverhaulConfig.bloomRecheckTicks(), EndOverhaulConfig.bloomXpTicks(), pos.asLong())
                    && BloomXp.shares(crowd(level, pos), EndOverhaulConfig.bloomXpCrowdShare(), r.nextDouble()))
                store(level, pos);
            if (shouldRelease(level, pos)) release(level, pos);
            level.scheduleTick(pos, this, EndOverhaulConfig.bloomRecheckTicks());
        }
    }

    /** The bloom condenses one more orb's worth of XP and holds it; a full bloom condenses no more. Returns the count held. */
    public static int store(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!s.hasProperty(STORED)) return 0;
        int held = BloomXp.stored(s.getValue(STORED), Math.min(MAX_STORED, EndOverhaulConfig.bloomXpStoreMax()));
        if (held != s.getValue(STORED)) {
            level.setBlock(pos, s.setValue(STORED, held), Block.UPDATE_CLIENTS);
            level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.0);
        }
        return held;
    }

    /**
     * Breathblooms (itself included) in the bloom's crowding box: {@code bloom.xpCrowdRadius} blocks sideways and
     * {@code bloom.xpCrowdHeight} up and down (by default the whole height, so bloom layers stacked any distance apart
     * share as one). Only loaded chunks are read (none is loaded), and only the chunk sections that may hold a bloom.
     */
    public static int crowd(ServerLevel level, BlockPos pos) {
        int r = EndOverhaulConfig.bloomXpCrowdRadius(), hgt = EndOverhaulConfig.bloomXpCrowdHeight(), n = 0;
        Block bloom = level.getBlockState(pos).getBlock();
        java.util.function.Predicate<BlockState> isBloom = s -> s.is(bloom);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        int minY = Math.max(level.getMinBuildHeight(), y - hgt), maxY = Math.min(level.getMaxBuildHeight() - 1, y + hgt);
        if (minY > maxY) return 1;
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++)
            for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
                net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                int x0 = Math.max(x - r, cx << 4), x1 = Math.min(x + r, (cx << 4) + 15);
                int z0 = Math.max(z - r, cz << 4), z1 = Math.min(z + r, (cz << 4) + 15);
                for (int si = level.getSectionIndex(minY); si <= level.getSectionIndex(maxY); si++) {
                    net.minecraft.world.level.chunk.LevelChunkSection sec = chunk.getSection(si);
                    if (sec.hasOnlyAir() || !sec.maybeHas(isBloom)) continue;
                    int base = level.getSectionYFromSectionIndex(si) << 4;
                    int y0 = Math.max(minY, base), y1 = Math.min(maxY, base + 15);
                    for (int bx = x0; bx <= x1; bx++)
                        for (int bz = z0; bz <= z1; bz++)
                            for (int by = y0; by <= y1; by++)
                                if (sec.getBlockState(bx & 15, by & 15, bz & 15).is(bloom)) n++;
                }
            }
        return Math.max(1, n);
    }

    /** Whether the bloom lets its XP go: a player (not a spectator) close by, or a redstone signal reaching it or its soil. */
    public static boolean shouldRelease(ServerLevel level, BlockPos pos) {
        if (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.below())) return true;
        double r = EndOverhaulConfig.bloomXpReleaseRadius();
        return r > 0 && level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, r,
                net.minecraft.world.entity.EntitySelector.NO_SPECTATORS) != null;
    }

    /** Lets all the held XP go as one orb below the bloom ({@link #condense}) and empties it. Returns the XP let go. */
    public static int release(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!s.hasProperty(STORED) || s.getValue(STORED) == 0) return 0;
        int xp = s.getValue(STORED) * EndOverhaulConfig.bloomXpAmount();
        level.setBlock(pos, s.setValue(STORED, 0), Block.UPDATE_CLIENTS);
        condense(level, pos, xp);
        return xp;
    }

    /** A redstone signal reaching the bloom (shut or open) lets its held XP go at once. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (level instanceof ServerLevel sl && state.getValue(STORED) > 0 && (sl.hasNeighborSignal(pos) || sl.hasNeighborSignal(pos.below())))
            release(sl, pos);
    }

    /** Breaking a bloom spills what it holds. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(state.getBlock()) && level instanceof ServerLevel sl && state.getValue(STORED) > 0)
            condense(sl, pos, state.getValue(STORED) * EndOverhaulConfig.bloomXpAmount());
        super.onRemove(state, level, pos, next, moving);
    }

    /** One orb of the configured size below the bloom ({@link #condense(ServerLevel, BlockPos, int)}). */
    public static Vec3 condense(ServerLevel level, BlockPos pos) {
        return condense(level, pos, EndOverhaulConfig.bloomXpAmount());
    }

    /**
     * Drops an orb of {@code xp} below the bloom: under its soil block when that space is open (so a collector under a
     * bloom bed drains it), otherwise at the bloom's foot. Returns where.
     */
    public static Vec3 condense(ServerLevel level, BlockPos pos, int xp) {
        BlockPos under = pos.below(2);
        Vec3 at = level.getBlockState(under).getCollisionShape(level, under).isEmpty()
                ? new Vec3(pos.getX() + 0.5, under.getY() + 0.6, pos.getZ() + 0.5)
                : new Vec3(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5);
        net.minecraft.world.entity.ExperienceOrb orb = new net.minecraft.world.entity.ExperienceOrb(level, at.x, at.y, at.z, xp);
        orb.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(orb);
        level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.0);
        level.playSound(null, pos, ModSounds.BREATHBLOOM_GIVE.get(), SoundSource.BLOCKS, 1.0F, 1.4F + level.random.nextFloat() * 0.3F);
        return at;
    }

    /** An adult Breath Grazer over the open bloom eats it and comes into breeding mode; returns whether one did. */
    public static boolean feedGrazer(ServerLevel level, BlockPos pos) {
        double reach = EndOverhaulConfig.bloomGrazerReach();
        for (BreathGrazer g : level.getEntitiesOfClass(BreathGrazer.class, new AABB(pos).inflate(reach, reach + 2, reach))) {
            if (g.isBaby() || g.isInLove() || g.getAge() != 0 || !g.canFallInLove()) continue;
            g.setInLove(null);
            level.sendParticles(ParticleTypes.HEART, g.getX(), g.getY() + g.getBbHeight(), g.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
            level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.6F, 1.2F);
            return true;
        }
        return false;
    }

    /**
     * A glass bottle on an open bloom draws its breath: the bottle fills with dragon's breath and the bloom shuts for
     * {@code breathbloom.spentTicks}, keeping any XP it holds. The way to farm breath without a kill. True if it filled.
     */
    public static boolean bottle(ServerLevel level, BlockPos pos, Player player, InteractionHand hand) {
        BlockState state = level.getBlockState(pos);
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE) || !state.hasProperty(OPEN) || !state.getValue(OPEN)) return false;
        // its pending re-check goes first: a second tick for the same block would be dropped, and that one would end the day early
        level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos));
        level.setBlock(pos, state.setValue(OPEN, false).setValue(POWER, 0).setValue(SPENT, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), EndOverhaulConfig.bloomSpentTicks());
        level.sendParticles(ParticleTypes.DRAGON_BREATH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.0);
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.FLUID_PICKUP, pos);
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.DRAGON_BREATH)));
        io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.BREATH_BOTTLED);
        return true;
    }

    /** A bottle of dragon's breath on a bloom plants a new bud nearby, a glass bottle draws an open one's breath; bone meal does nothing. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (held.is(Items.GLASS_BOTTLE) && state.getValue(OPEN)) {
            if (level instanceof ServerLevel sl) bottle(sl, pos, player, hand);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!held.is(Items.DRAGON_BREATH)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level instanceof ServerLevel sl)) return ItemInteractionResult.SUCCESS;
        BlockPos at = plantSpot(sl, pos, sl.random);
        if (at == null) return ItemInteractionResult.FAIL;
        sl.setBlock(at, defaultBlockState().setValue(SPENT, true), Block.UPDATE_ALL); // a new bud opens after a day
        sl.sendParticles(ParticleTypes.DRAGON_BREATH, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.0);
        sl.playSound(null, at, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.GLASS_BOTTLE)));
        return ItemInteractionResult.SUCCESS;
    }

    /** Free air over bloom soil within the plant radius (one up or down), or null after a few tries. */
    static BlockPos plantSpot(ServerLevel level, BlockPos from, RandomSource r) {
        int rad = EndOverhaulConfig.bloomPlantRadius();
        BlockState bud = ModBloom.BREATHBLOOM.get().defaultBlockState();
        for (int i = 0; i < 16; i++) {
            BlockPos col = from.offset(r.nextInt(2 * rad + 1) - rad, 0, r.nextInt(2 * rad + 1) - rad);
            if (col.equals(from) || !level.isLoaded(col)) continue;
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos q = col.above(dy);
                if (level.getBlockState(q).isAir() && bud.canSurvive(level, q)) return q;
            }
        }
        return null;
    }
}
