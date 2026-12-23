package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Stabilised Chorus (placed features): chorus that grows in stable space branches in order. Inside an active domain
 * or a Heart's zone a flower grows one fixed, symmetric shape, a candelabra: a straight trunk, then four arms out and
 * up, each ending in a ripe flower. The stability is the place's, not the seed's: outside, a stabilised flower on End
 * Stone grows as ordinary chorus, and an ordinary chorus flower growing inside a domain grows stabilised.
 * <p>
 * The flower's age marks its part of the shape: 0 the trunk's tip, 1 an arm's elbow, 2 and 3 an arm rising, 5 ripe.
 */
public class StabilisedChorusFlowerBlock extends ChorusFlowerBlock {
    public static final int TRUNK = 0, ELBOW = 1, RISE = 2, LAST_RISE = 3, RIPE = 5;
    /** Settled or grown by Chorus Crawlers outside stable space: drops a plain Chorus Flower, not a Stabilised one. */
    public static final BooleanProperty TENDED = BooleanProperty.create("tended");

    public StabilisedChorusFlowerBlock(Block plant, Properties p) {
        super(plant, p);
        registerDefaultState(defaultBlockState().setValue(TENDED, false).setValue(ChargedChorus.CHARGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(TENDED, ChargedChorus.CHARGED);
    }

    @Override
    public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, RandomSource r) {
        ChargedChorus.sparks(state, level, pos, r);
    }

    /** Fed: an active domain or a placed Heart's zone (the same rule as Domain Coral and the Grazers). */
    public static boolean fed(ServerLevel level, BlockPos pos) {
        return BreathGrazer.nourishing(level, Vec3.atCenterOf(pos)) || io.github.rowena151.endoverhaul.crawler.Tending.tended(level, pos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        int age = state.getValue(AGE);
        if (age >= RIPE) return;
        // A bud picked by hand (set back to RIPE - 1) ripens again where it stands, fed or not.
        if (age == RIPE - 1) {
            if (r.nextDouble() < EndOverhaulConfig.stabilisedGrowChance()) ripen(level, pos);
            return;
        }
        if (!fed(level, pos)) {
            // Outside stable space it is only chorus: on bare End Stone it grows as the ordinary kind; on its own stem it waits.
            if (rootsIn(level.getBlockState(pos.below())))
                level.setBlock(pos, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(AGE, Math.min(age, 4)), Block.UPDATE_ALL);
            return;
        }
        if (r.nextDouble() >= EndOverhaulConfig.stabilisedGrowChance()) return;
        grow(level, pos, age);
    }

    /** Grown outside stable space (a Crawler's tending), so it drops plain chorus. World gen is never tended. */
    private static boolean tendedAt(LevelAccessor level, BlockPos pos) {
        return level instanceof ServerLevel sl && !io.github.rowena151.endoverhaul.crawler.Tending.stableSpace(sl, pos);
    }

    private static BlockState stem(LevelAccessor level, BlockPos pos) {
        return StabilisedChorusPlantBlock.connections(level, pos, ModChorus.STABILISED_CHORUS_PLANT.get().defaultBlockState()
                .setValue(StabilisedChorusPlantBlock.TENDED, tendedAt(level, pos)));
    }

    private static BlockState flower(LevelAccessor level, BlockPos pos, int age) {
        return ModChorus.STABILISED_CHORUS_FLOWER.get().defaultBlockState().setValue(AGE, age).setValue(TENDED, tendedAt(level, pos));
    }

    /** What a stabilised trunk roots in: End ground, Breath Moss (a grown sprout) or a pith tree's Pith Joint. */
    public static boolean rootsIn(BlockState s) {
        return s.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND) || s.is(ModChorus.PITH_JOINT.get())
                || s.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get());
    }

    /** Trunk stems straight below {@code pos} down to End Stone (or -1 if the column doesn't reach End Stone). */
    private static int trunk(LevelAccessor level, BlockPos pos) {
        int n = 0;
        BlockPos q = pos.below();
        while (level.getBlockState(q).is(ModChorus.STABILISED_CHORUS_PLANT.get()) && n < 64) {
            n++;
            q = q.below();
        }
        return rootsIn(level.getBlockState(q)) ? n : -1;
    }

    /**
     * Moth Dust: one step of the shape now, fed or not, with no chance roll (outside stable space it grows tended, as a
     * Crawler's tending does); a picked bud ripens. Returns whether it did anything (a ripe flower takes no dust).
     */
    public static boolean dustStep(LevelAccessor level, BlockPos pos, int age) {
        if (age >= RIPE) return false;
        if (age == RIPE - 1) return ripen(level, pos);
        return grow(level, pos, age);
    }

    /** One step of the shape for the flower of {@code age} at {@code pos}; returns whether it grew. Public for tests. */
    public static boolean grow(LevelAccessor level, BlockPos pos, int age) {
        BlockPos up = pos.above();
        boolean room = up.getY() < level.getMaxBuildHeight() && level.isEmptyBlock(up);
        switch (age) {
            case TRUNK -> {
                int t = trunk(level, pos);
                // Only a straight trunk from End Stone grows or crowns: a flower set anywhere else ripens where it stands.
                if (t < 0 || t > EndOverhaulConfig.stabilisedTrunk()) return ripen(level, pos);
                if (t < EndOverhaulConfig.stabilisedTrunk()) {
                    if (!room) return ripen(level, pos);
                    level.setBlock(up, flower(level, up, TRUNK), Block.UPDATE_ALL);
                    level.setBlock(pos, stem(level, pos), Block.UPDATE_ALL);
                    return true;
                }
                // The crown: four arms at once, or none (it keeps its symmetry, or ripens where it stands).
                // Each elbow needs air on its other sides and above, as a chorus flower does, or it would break off.
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos elbow = pos.relative(d);
                    if (!level.isEmptyBlock(elbow) || !level.isEmptyBlock(elbow.above()) || !level.isEmptyBlock(elbow.below())) return ripen(level, pos);
                    for (Direction side : Direction.Plane.HORIZONTAL)
                        if (side != d.getOpposite() && !level.isEmptyBlock(elbow.relative(side))) return ripen(level, pos);
                }
                level.setBlock(pos, ModChorus.STABILISED_CHORUS_PLANT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                for (Direction d : Direction.Plane.HORIZONTAL) level.setBlock(pos.relative(d), flower(level, pos.relative(d), ELBOW), Block.UPDATE_ALL);
                level.setBlock(pos, stem(level, pos), Block.UPDATE_ALL);
                return true;
            }
            case ELBOW, RISE -> {
                if (!room) return ripen(level, pos);
                level.setBlock(up, flower(level, up, age == ELBOW ? RISE : LAST_RISE), Block.UPDATE_ALL);
                level.setBlock(pos, stem(level, pos), Block.UPDATE_ALL);
                return true;
            }
            default -> {
                return ripen(level, pos);
            }
        }
    }

    private static boolean ripen(LevelAccessor level, BlockPos pos) {
        level.setBlock(pos, flower(level, pos, RIPE), Block.UPDATE_ALL);
        level.playSound(null, pos, ModSounds.CHORUS_WITHER.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    /**
     * Grows the whole shape at once from End Stone at {@code ground} (world gen); returns whether there was room (it
     * reads 2 blocks around the column). Writes only within 1 block of the column.
     */
    public static boolean generate(LevelAccessor level, BlockPos ground) {
        int h = EndOverhaulConfig.stabilisedTrunk();
        BlockPos base = ground.above();
        for (int y = 0; y <= h + 3; y++)
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                if (y >= h - 1 || (Math.abs(dx) <= 1 && Math.abs(dz) <= 1))
                    if (!level.isEmptyBlock(base.offset(dx, y, dz))) return false;
        BlockPos p = base;
        level.setBlock(p, flower(level, p, TRUNK), Block.UPDATE_CLIENTS);
        // The trunk, tip by tip, until it crowns (or ripens).
        for (int guard = 0; guard < 64; guard++) {
            grow(level, p, TRUNK);
            BlockState above = level.getBlockState(p.above());
            if (!above.is(ModChorus.STABILISED_CHORUS_FLOWER.get()) || above.getValue(AGE) != TRUNK) break;
            p = p.above();
        }
        // Each arm, from its elbow up to ripe.
        BlockPos crown = p;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = crown.relative(d);
            for (int guard = 0; guard < 8; guard++) {
                BlockState s = level.getBlockState(q);
                if (!s.is(ModChorus.STABILISED_CHORUS_FLOWER.get()) || s.getValue(AGE) >= RIPE) break;
                int age = s.getValue(AGE);
                grow(level, q, age);
                if (level.getBlockState(q.above()).is(ModChorus.STABILISED_CHORUS_FLOWER.get())) q = q.above();
            }
        }
        return true;
    }

    /** An ordinary chorus flower growing in stable space grows stabilised (not in a chunk Crawlers only tend: there the hive picks its type). */
    public static void onCropGrow(CropGrowEvent.Pre e) {
        BlockState s = e.getState();
        if (!s.is(Blocks.CHORUS_FLOWER) || !(e.getLevel() instanceof ServerLevel level)) return;
        // The event is fired for the spot above the flower: find the flower.
        BlockPos pos = e.getPos();
        if (!level.getBlockState(pos).is(Blocks.CHORUS_FLOWER)) pos = pos.below();
        // Only one rooted in End Stone: a vanilla stem below would not carry the new kind.
        if (!level.getBlockState(pos).is(Blocks.CHORUS_FLOWER) || !rootsIn(level.getBlockState(pos.below()))
                || !io.github.rowena151.endoverhaul.crawler.Tending.stableSpace(level, pos)) return;
        level.setBlock(pos, flower(level, pos, TRUNK), Block.UPDATE_ALL);
        e.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.stabilised_chorus_flower").withStyle(ChatFormatting.GRAY));
    }
}
