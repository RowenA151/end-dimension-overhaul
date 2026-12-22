package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.life.Crumbled;
import io.github.rowena151.endoverhaul.life.LifeEnv;
import io.github.rowena151.endoverhaul.life.LifeRules;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ashen Moss (docs/20): Breath Moss gone grey where the Breath Fen has no life. On random ticks it follows the live life
 * value: where a dragon (or a placed Heart) gives the spot life it turns back to Breath Moss, faster the more life;
 * where there is none, a fixed share of spots ({@code breathFen.crumbleShare}) crumbles slowly to bare End Stone and
 * others gather grey Fen Ash. The crumbled spots are remembered ({@link Crumbled}), so the whole floor can come back.
 */
public class AshenMossBlock extends TooltipBlock {
    /** Salts of the per-block hashes that pick which spots crumble and which gather ash. */
    static final long CRUMBLE_SALT = 0x2F7A3C91E5B4D608L, ASH_SALT = 0x6E1B0D93A7C42F55L;

    /** How far a patch coming back to life reaches for the crumbled spots round it. */
    private static final int REGROW = 2;

    public AshenMossBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // The dice first (one roll serves every branch, they are exclusive), so most ticks of a dead fen's floor end
        // before the life and Heart-zone lookups.
        double roll = random.nextDouble();
        if (roll >= Math.max(FenConfig.recoverChance(), Math.max(FenConfig.crumbleChance(), FenConfig.ashSettleChance()))) return;
        if (io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) return;
        double life = FenLife.life(level, pos);
        // Outside a fen (Breath Moss greyed by life catch-up) grey moss only greens again: it never crumbles or gathers ash.
        if (BreathFen.look(life, FenConfig.deadLife(), FenConfig.aliveLife()) != BreathFen.Look.ALIVE && !FenLife.inFen(level, pos)) return;
        settle(level, pos, life, roll);
    }

    /** One step toward the look {@code life} asks for (a random tick's work). Public for game tests. */
    public static void settle(ServerLevel level, BlockPos pos, double life, RandomSource random) {
        settle(level, pos, life, random.nextDouble());
    }

    private static void settle(ServerLevel level, BlockPos pos, double life, double roll) {
        BreathFen.Look look = BreathFen.look(life, FenConfig.deadLife(), FenConfig.aliveLife());
        if (look == BreathFen.Look.ALIVE) {
            if (roll >= FenConfig.recoverChance() * life) return;
            level.setBlockAndUpdate(pos, ModBloom.BREATH_MOSS.get().defaultBlockState());
            BlockState above = level.getBlockState(pos.above());
            if (above.is(ModFen.FEN_ASH.get())) level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            // It dresses itself again and brings back the crumbled spots beside it, so a fen coming back on random ticks
            // alone (life catch-up off) ends as full as one born alive.
            LifeRules.Where where = LifeEnv.where(level, LifeEnv.END);
            LifeRules.dress(level, pos, where);
            var chunk = level.getChunkAt(pos);
            if (Crumbled.any(chunk))
                for (BlockPos q : BlockPos.betweenClosed(pos.offset(-REGROW, -1, -REGROW), pos.offset(REGROW, 1, REGROW)))
                    if (q.getX() >> 4 == pos.getX() >> 4 && q.getZ() >> 4 == pos.getZ() >> 4 && Crumbled.has(chunk, q)) LifeRules.regrow(level, q.immutable(), where);
        } else if (look == BreathFen.Look.DEAD) {
            if (crumbles(pos)) {
                if (roll < FenConfig.crumbleChance()) {
                    Crumbled.add(level, pos);
                    level.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
                }
            } else if (gathersAsh(pos) && roll < FenConfig.ashSettleChance() && level.getBlockState(pos.above()).isAir()) {
                level.setBlockAndUpdate(pos.above(), ModFen.FEN_ASH.get().defaultBlockState());
            }
        }
    }

    /** Whether this spot is one that crumbles to bare stone when dead. */
    public static boolean crumbles(BlockPos pos) {
        return BreathFen.crumbles(GroundMath.unit(CRUMBLE_SALT, pos.getX(), pos.getY(), pos.getZ()), FenConfig.crumbleShare());
    }

    /** Whether this spot gathers ash when dead. */
    public static boolean gathersAsh(BlockPos pos) {
        return GroundMath.unit(ASH_SALT, pos.getX(), pos.getY(), pos.getZ()) < FenConfig.ashShare();
    }
}
