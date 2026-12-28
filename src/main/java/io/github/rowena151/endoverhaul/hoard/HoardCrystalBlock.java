package io.github.rowena151.endoverhaul.hoard;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.ShelfHomeConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Hoard Crystal: experience set into crystal in End Stone. Dragons have trailed XP over the islands for ages and some of
 * it sank into the rock; deep in the island cores it set. It holds 1 to 16 {@link #CHARGES} (Rowen 2026-12-28), and glows
 * more with each: most natural ones have a few, a full one is rare ({@link #natural}). Mined it drops only XP, for each
 * charge ({@link #xpFor}); Silk Touch keeps the block with its charges and, as for every ore, drops no XP. No item, no
 * ingot, no gear tier (Rowen 2026-12-18). Players make one by pouring XP into End Stone ({@link HoardSteeping}) and add
 * charges the same way. Set touching a placed Drift Crystal or a Lift Pad it is a slow XP battery ({@link #feed}): it
 * feeds {@code shelfHome.batteryXp} for a charge, and with the last one gone it turns back to End Stone.
 */
public class HoardCrystalBlock extends io.github.rowena151.endoverhaul.block.TooltipBlock {
    /** What it holds. Silk Touch keeps it on the item; an item that says nothing has {@code hoardCrystalFoundCharges}. */
    public static final IntegerProperty CHARGES = IntegerProperty.create("charges", 1, HoardCharges.MAX);

    public HoardCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(CHARGES, EndOverhaulConfig.hoardCrystalFoundCharges()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CHARGES);
    }

    /** A crystal with {@code charges}. */
    public static BlockState with(int charges) {
        return ModHoard.HOARD_CRYSTAL.get().defaultBlockState().setValue(CHARGES, Math.clamp(charges, 1, HoardCharges.MAX));
    }

    /** The crystal the world has at (x, y, z). Asks nothing but the seed and the place, so any world gen thread may, in any order. */
    public static BlockState natural(long seed, int x, int y, int z) {
        return with(HoardCharges.natural(GroundMath.unit(seed ^ 0x2C6F8A1D93B5E047L, x, y, z), EndOverhaulConfig.hoardCrystalShareMid(),
                EndOverhaulConfig.hoardCrystalShareHigh(), EndOverhaulConfig.hoardCrystalShareFull()));
    }

    public static BlockState natural(long seed, BlockPos pos) {
        return natural(seed, pos.getX(), pos.getY(), pos.getZ());
    }

    /** The charges of a crystal carried as an item. */
    public static int charges(ItemStack stack) {
        var kept = stack.get(DataComponents.BLOCK_STATE);
        Integer n = kept == null ? null : kept.get(CHARGES);
        return n != null ? n : EndOverhaulConfig.hoardCrystalFoundCharges();
    }

    /** A crystal with {@code charges} as an item; one with as many as a found one says nothing, so it stacks with those. */
    public static ItemStack stack(int charges) {
        ItemStack s = new ItemStack(ModHoard.HOARD_CRYSTAL_ITEM.get());
        if (charges != EndOverhaulConfig.hoardCrystalFoundCharges()) s.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(CHARGES, charges));
        return s;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> out = super.getDrops(state, params);
        for (ItemStack s : out)
            if (s.is(ModHoard.HOARD_CRYSTAL_ITEM.get()) && charges(s) == EndOverhaulConfig.hoardCrystalFoundCharges()) s.remove(DataComponents.BLOCK_STATE);
        return out;
    }

    /** Picked in creative it comes as it is. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return stack(state.getValue(CHARGES));
    }

    /** With empty hands: sneaking pours in another charge, else it tells how many there are. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) HoardSteeping.charge(level, pos, player);
        else HoardSteeping.reportCharges(player, state.getValue(CHARGES));
        return InteractionResult.CONSUME;
    }

    /** One more charge for the crystal at {@code pos}, paid for by the caller; false if it is full, or none. */
    public static boolean addCharge(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof HoardCrystalBlock) || s.getValue(CHARGES) >= HoardCharges.MAX) return false;
        int now = s.getValue(CHARGES) + 1;
        level.setBlock(pos, s.setValue(CHARGES, now), Block.UPDATE_ALL);
        // it rings higher the fuller it is
        level.playSound(null, pos, ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 0.7F, 0.8F + 0.6F * now / HoardCharges.MAX);
        return true;
    }

    /**
     * Whether a Hoard Crystal at {@code pos} touches something it can feed: a placed Drift Crystal or a Lift Pad (what
     * {@link #feed} pays into). For the Hoard Battery advancement.
     */
    public static boolean touchesConsumer(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.getBlock() instanceof io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock && !s.getValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL)) return true;
            if (s.getBlock() instanceof io.github.rowena151.endoverhaul.lift.LiftPadBlock) return true;
        }
        return false;
    }

    /** Set down (Silk Touch) touching a placed Drift Crystal or a Lift Pad: its placer has wired a battery. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer != null && touchesConsumer(level, pos))
            io.github.rowena151.endoverhaul.ModAdvancements.moment(placer, io.github.rowena151.endoverhaul.advancement.Moment.HOARD_BATTERY);
    }

    /**
     * A slow XP battery: once the store of {@code consumer} (a placed Drift Crystal or a Lift Pad) runs low (under
     * {@code shelfHome.batteryLowXp}) and has room, a Hoard Crystal touching it feeds it that many points and draws one
     * charge; its last charge turns it back to End Stone. So the Hoard keeps its charge while the store has XP. Returns
     * the points fed (0 if none). The first touching crystal found pays.
     */
    public static int feed(ServerLevel level, BlockPos consumer, int stored, int max) {
        int xp = ShelfHomeConfig.batteryXp();
        if (xp <= 0 || stored >= ShelfHomeConfig.batteryLowXp() || max - stored < xp) return 0;
        for (Direction d : Direction.values()) {
            BlockPos p = consumer.relative(d);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof HoardCrystalBlock)) continue;
            int left = s.getValue(CHARGES);
            level.setBlock(p, left <= 1 ? net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState() : s.setValue(CHARGES, left - 1), Block.UPDATE_ALL);
            level.playSound(null, p, ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 0.7F, left <= 1 ? 0.7F : 1.3F);
            // A stream of glyphs from the Hoard Crystal into what it feeds.
            double dx = consumer.getX() - p.getX(), dy = consumer.getY() - p.getY(), dz = consumer.getZ() - p.getZ();
            level.sendParticles(ParticleTypes.ENCHANT, p.getX() + 0.5 + dx * 0.5, p.getY() + 0.5 + dy * 0.5, p.getZ() + 0.5 + dz * 0.5, 12, 0.25, 0.25, 0.25, 0.5);
            return xp;
        }
        return 0;
    }

    /**
     * XP {@code charges} give with {@code fortune} levels of Fortune (before Silk Touch, which NeoForge applies after).
     * Fortune moves each charge toward the most it can give, never past it, and that is never more than pouring it in
     * costs: no config and no Fortune level, vanilla's or another mod's, turns pour-and-mine into an XP farm.
     */
    public static int xpFor(RandomSource random, int charges, int fortune) {
        return HoardCharges.mined(charges, fortune, EndOverhaulConfig.hoardCrystalFortuneFull(), EndOverhaulConfig.hoardCrystalXpMin(), EndOverhaulConfig.hoardCrystalXpMax(),
                EndOverhaulConfig.hoardCrystalChargeXp(), random::nextDouble);
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, @Nullable BlockEntity be, @Nullable Entity breaker, ItemStack tool) {
        int fortune = 0;
        if (!tool.isEmpty()) {
            var fortuneHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FORTUNE);
            if (fortuneHolder.isPresent()) fortune = tool.getEnchantmentLevel(fortuneHolder.get());
        }
        return xpFor(level.getRandom(), state.getValue(CHARGES), fortune);
    }

    /** Glyphs lift off its open faces, like the ones an enchanting table draws in: one now and then, from a full one a steady stream. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 4; i++) if (random.nextInt(HoardCharges.MAX * 2) < state.getValue(CHARGES)) glyph(level, pos, random);
    }

    private static void glyph(Level level, BlockPos pos, RandomSource random) {
        Direction d = Direction.getRandom(random);
        BlockPos side = pos.relative(d);
        if (level.getBlockState(side).isSolidRender(level, side)) return;
        double x = pos.getX() + 0.5 + d.getStepX() * 0.55 + (d.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
        double y = pos.getY() + 0.5 + d.getStepY() * 0.55 + (d.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
        double z = pos.getZ() + 0.5 + d.getStepZ() * 0.55 + (d.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
        level.addParticle(ParticleTypes.ENCHANT, x, y, z, d.getStepX() * 0.4, 0.3 + d.getStepY() * 0.4, d.getStepZ() * 0.4);
    }
}
