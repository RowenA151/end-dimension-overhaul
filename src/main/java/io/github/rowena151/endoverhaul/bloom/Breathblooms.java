package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Once a second each living cluster dragon opens the Breathblooms within range, found by their point of interest. */
public final class Breathblooms {
    private Breathblooms() {}

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.getGameTime() % 20 != 7) return;
        for (ClusterDragon d : level.getEntities(ModDragon.CLUSTER_DRAGON.get(), ClusterDragon::isAlive)) wake(level, d);
    }

    /** Opens every bloom within range of {@code dragon}, each with the signal for its distance; returns how many it touched. */
    public static int wake(ServerLevel level, ClusterDragon dragon) {
        int r = EndOverhaulConfig.bloomRange();
        BlockPos at = dragon.blockPosition();
        int[] n = {0};
        level.getPoiManager().getInRange(h -> h.is(ModBloom.BREATHBLOOM_POI), at, r, PoiManager.Occupancy.ANY).forEach(p -> {
            BlockPos pos = p.getPos();
            BlockState s = level.getBlockState(pos);
            if (!s.is(ModBloom.BREATHBLOOM.get()) || s.getValue(BreathbloomBlock.SPENT)) return;
            int power = BreathbloomBlock.dragonSignal(level, pos);
            if (power <= 0) return;
            BreathbloomBlock.open(level, pos, s, power);
            n[0]++;
        });
        return n[0];
    }
}
