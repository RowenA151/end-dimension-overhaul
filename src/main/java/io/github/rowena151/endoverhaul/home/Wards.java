package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.config.HomeConfig;
import io.github.rowena151.endoverhaul.gravity.NearPoi;
import io.github.rowena151.endoverhaul.registry.ModHome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.poi.ExtendPoiTypesEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * What a lit {@link WardLanternBlock} keeps away: hostile creatures that would come by themselves. Vanilla's spawner and
 * every spawner of the mod ask the position check last, for a creature that would otherwise appear, so this looks for
 * lanterns only then. Spawners, sacs, trials, spawn eggs and creatures that walk in are not its business.
 */
public final class Wards {
    private Wards() {}

    /** The block of its own that the Amendments mod makes of a Ward Lantern hung on a wall; it isn't one of ours, so it is told to the ward here. */
    public static final ResourceLocation ON_WALL = ResourceLocation.fromNamespaceAndPath("amendments", "endoverhaul/wall_ward_lantern");

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(Wards::onPositionCheck);
        modBus.addListener((ExtendPoiTypesEvent e) -> BuiltInRegistries.BLOCK.getOptional(ON_WALL).ifPresent(b -> e.addBlockToPoi(ModHome.WARD_LANTERN_POI, b)));
    }

    /** Whether the lantern at {@code pos} wards: one on a wall has no unlit state, so the signal beside it is asked. */
    private static boolean lit(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return WardLanternBlock.lit(s) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(ON_WALL) && !level.hasNeighborSignal(pos);
    }

    /** Whether a lit Ward Lantern stands within its radius of {@code pos}. */
    public static boolean warded(ServerLevel level, BlockPos pos) {
        int r = HomeConfig.wardRadius();
        return r > 0 && VoidCatch.home(level) && NearPoi.within(level, ModHome.WARD_LANTERN_POI, pos, r).stream()
                .anyMatch(p -> level.isLoaded(p) && lit(level, p));
    }

    public static boolean hostile(Mob m) {
        return m instanceof Enemy || m.getType().getCategory() == MobCategory.MONSTER;
    }

    private static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL || e.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL || !hostile(e.getEntity())) return;
        if (warded(e.getLevel().getLevel(), BlockPos.containing(e.getX(), e.getY(), e.getZ()))) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }
}
