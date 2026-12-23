package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.config.HomeConfig;
import io.github.rowena151.endoverhaul.gravity.NearPoi;
import io.github.rowena151.endoverhaul.registry.ModHome;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * What a lit {@link WardLanternBlock} keeps away: hostile creatures that would come by themselves. Vanilla's spawner and
 * every spawner of the mod ask the position check last, for a creature that would otherwise appear, so this looks for
 * lanterns only then. Spawners, sacs, trials, spawn eggs and creatures that walk in are not its business.
 */
public final class Wards {
    private Wards() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Wards::onPositionCheck);
    }

    /** Whether a lit Ward Lantern stands within its radius of {@code pos}. */
    public static boolean warded(ServerLevel level, BlockPos pos) {
        int r = HomeConfig.wardRadius();
        return r > 0 && VoidCatch.home(level) && NearPoi.within(level, ModHome.WARD_LANTERN_POI, pos, r).stream()
                .anyMatch(p -> level.isLoaded(p) && WardLanternBlock.lit(level.getBlockState(p)));
    }

    public static boolean hostile(Mob m) {
        return m instanceof Enemy || m.getType().getCategory() == MobCategory.MONSTER;
    }

    private static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL || e.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL || !hostile(e.getEntity())) return;
        if (warded(e.getLevel().getLevel(), BlockPos.containing(e.getX(), e.getY(), e.getZ()))) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }
}
