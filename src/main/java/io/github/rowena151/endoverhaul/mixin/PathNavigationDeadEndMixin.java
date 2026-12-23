package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.pathing.DeadEnds;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A creature that walks remembers for a while that there is no way to its foe ({@link DeadEnds}). */
@Mixin(PathNavigation.class)
public abstract class PathNavigationDeadEndMixin implements DeadEnds.Mind {
    @Shadow protected NodeEvaluator nodeEvaluator;
    @Unique @Nullable private DeadEnds.NoWay endoverhaul$noWay;

    @Override
    @Nullable
    public DeadEnds.NoWay endoverhaul$noWay() {
        return endoverhaul$noWay;
    }

    @Override
    public void endoverhaul$noWay(@Nullable DeadEnds.NoWay way) {
        endoverhaul$noWay = way;
    }

    @WrapOperation(method = "createPath(Ljava/util/Set;IZIF)Lnet/minecraft/world/level/pathfinder/Path;", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/pathfinder/PathFinder;findPath(Lnet/minecraft/world/level/PathNavigationRegion;Lnet/minecraft/world/entity/Mob;Ljava/util/Set;FIF)Lnet/minecraft/world/level/pathfinder/Path;"))
    private Path endoverhaul$rememberDeadEnds(PathFinder finder, PathNavigationRegion region, Mob mob, Set<BlockPos> targets, float range, int accuracy, float depth, Operation<Path> original) {
        // only plain walkers: what flies, swims, climbs or goes its own way may come where they can't
        if (nodeEvaluator == null || nodeEvaluator.getClass() != WalkNodeEvaluator.class) return original.call(finder, region, mob, targets, range, accuracy, depth);
        return DeadEnds.find(this, mob, targets, accuracy, to -> original.call(finder, region, mob, to, range, accuracy, depth));
    }
}
