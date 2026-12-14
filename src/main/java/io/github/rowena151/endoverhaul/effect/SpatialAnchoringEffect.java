package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Potion of Spatial Anchoring (docs/09): shifts one dimension like Dimensional Phase (up, or down while sneaking) but
 * keeps absolute X and Z. The First's anchor: 200,000 blocks out in the End is 200,000 out in the Overworld.
 */
public class SpatialAnchoringEffect extends DimensionalPhaseEffect {
    public SpatialAnchoringEffect() {
        super(() -> 1.0);
    }

    @Override
    public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirect, LivingEntity target, int amplifier, double health) {
        if (!(target.level() instanceof ServerLevel from) || indirect != target) return;
        anchor(from, target, target.isShiftKeyDown() ? -1 : 1);
    }

    /** One step in {@code direction} keeping X and Z; false if it fizzled. */
    public static boolean anchor(ServerLevel from, Entity entity, int direction) {
        // In a pocket, the step is measured from the End-tier dimension it was entered from.
        String a = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.isDead(from) && entity instanceof net.minecraft.server.level.ServerPlayer sp
                ? io.github.rowena151.endoverhaul.deadlattice.DeadLattice.cameFrom(from.getServer(), sp).map(o -> o.level().dimension().location().toString())
                        .orElse(from.dimension().location().toString())
                : from.dimension().location().toString();
        Optional<String> b = EndOverhaulConfig.scale().neighbour(a, direction);
        // The charge that cancels the scale step exactly: the scale's factor and its inverse, whichever is below 1.
        double charge = b.flatMap(id -> EndOverhaulConfig.scale().factor(a, id)).map(f -> Math.min(f, 1 / f)).orElse(1.0);
        return shift(from, entity, direction, charge);
    }
}
