package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.BrewNoises;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What End Brewers, Ingestors and Puffwisps do with themselves ({@link Pastimes}). */
final class BrewPastimes {
    private BrewPastimes() {}

    /** What a wild Brewer picks to brew. */
    private static final TagKey<Block> PICKS = TagKey.create(Registries.BLOCK, EndOverhaul.id("brewer_picks"));

    static void fill(Antics.Table t) {
        brewers(t);
    }

    /** A pastime of the brewers: with its sounds ({@link BrewNoises}). */
    private static Pastime brewers(String clip, int ticks, Spot spot) {
        return new Pastime(clip, ticks, spot).act((me, at, n) -> BrewNoises.tick(me, clip, n));
    }

    private static void brewers(Antics.Table t) {
        // with nothing in it: what it holds or brews keeps it where it is. It gets no farther than five blocks before it gives up
        Predicate<Mob> empty = m -> m.onGround() && m instanceof EndBrewer b && b.state() == EndBrewer.IDLE && !b.overfull() && b.change() == EndBrewer.STEADY;
        t.pastimes(ModBrewer.END_BREWER.get(),
                brewers("edge_peer", 112, Spot.edge(4, 2, -0.02)).weight(2).when(empty),
                brewers("herb_taste", 92, Spot.beside(s -> s.is(PICKS), 5, 2, 0.95)).weight(2).when(empty),
                brewers("wall_rub", 90, backTo(Spot.wall(4, 0.36))).weight(1.5).when(empty),
                brewers("tear_dip", 84, Spot.beside(s -> s.getFluidState().getFluidType() == ModFluids.VOID_TEARS_TYPE.get(), 5, 0, 0.88)).weight(2).when(empty),
                brewers("one_peg", 100, Spot.here()).when(empty),
                brewers("ring_rim", 84, Spot.here()).when(empty));

        Predicate<Mob> free = m -> m.onGround() && m instanceof Ingestor i && i.change() == EndBrewer.STEADY && i.pourTo() == null;
        // it is a slow walker: only what is right by it
        t.pastimes(ModBrewer.INGESTOR.get(),
                brewers("edge_look", 112, Spot.edge(3, 2, -0.75)).weight(1.5).when(free),
                brewers("wall_lean", 116, Spot.wall(3, 1.32)).weight(1.5).when(free),
                brewers("pool_wash", 104, Spot.beside(s -> s.getFluidState().getFluidType() == ModFluids.VOID_TEARS_TYPE.get(), 3, 0, 1.75)).weight(2).when(free).act((me, at, n) -> {
                    BrewNoises.tick(me, "pool_wash", n);
                    if (at.block() == null || !(me.level() instanceof ServerLevel level)) return;
                    Vec3 pool = Vec3.atCenterOf(at.block()).add(0, 0.45, 0);
                    if (n > 20 && n < 37 && n % 3 == 0) level.sendParticles(ParticleTypes.BUBBLE_POP, pool.x, pool.y, pool.z, 2, 0.2, 0.02, 0.2, 0.01);
                    if (n == 88) level.sendParticles(ParticleTypes.SPLASH, pool.x, pool.y + 0.1, pool.z, 24, 0.35, 0.1, 0.35, 0.1);
                }),
                brewers("stone_rest", 116, Spot.beside(BrewPastimes::stone, 4, 0, 0, 1.75)).weight(1.5).when(free),
                brewers("lip_bubble", 112, Spot.here()).when(free));
    }

    /** Something as hard as a stone, a block big. */
    private static boolean stone(BlockState s) {
        return s.canOcclude() && s.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO);
    }

    /** The same place, turned away from what is there. */
    private static Spot backTo(Spot spot) {
        return me -> spot.find(me) instanceof Spot.Place p ? new Spot.Place(p.stand(), p.stand().scale(2).subtract(p.look()).add(0, 0.6, 0), p.block(), p.other()) : null;
    }
}
