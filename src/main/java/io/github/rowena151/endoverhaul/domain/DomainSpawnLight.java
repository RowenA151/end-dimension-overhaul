package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.compat.EndermanOverhaulCompat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * Endermen in the dragon domains (Rowen, Dec 21: "mobs definitely need to be able to spawn inside dragon domains"). The
 * End lets monsters spawn only at block light 0, and a domain's own ground glows (Breath Moss, Breathblooms, coral), so
 * its mossy Grove was closed to them. Inside any domain, living or quiet, an Enderman's natural spawn passes at block
 * light up to {@code domainEndermanLight}; every other rule still applies (the breath zone, a dead fen and Worn End Stone
 * still refuse, whichever listener runs first, since each of them sets FAIL over anything).
 */
public final class DomainSpawnLight {
    private DomainSpawnLight() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DomainSpawnLight::onPlacementCheck);
    }

    /** Whether {@code type} is an Enderman this rule covers: vanilla's, or one of Enderman Overhaul's End variants. */
    static boolean covers(EntityType<?> type) {
        return type == EntityType.ENDERMAN || type.is(EndermanOverhaulCompat.END_VARIANTS);
    }

    @SuppressWarnings("unchecked")
    static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck e) {
        if (e.getResult() != MobSpawnEvent.SpawnPlacementCheck.Result.DEFAULT || e.getDefaultResult()) return;
        if (e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;
        int limit = EndOverhaulConfig.domainEndermanLight();
        if (limit <= 0 || !covers(e.getEntityType())) return;
        var level = e.getLevel().getLevel();
        if (level.dimension() != Level.END || e.getLevel().getBrightness(LightLayer.BLOCK, e.getPos()) > limit) return;
        if (Domains.at(level, e.getPos().getX() + 0.5, e.getPos().getZ() + 0.5) == null) return;
        // The same rule as vanilla's for a monster, without the light: not on Peaceful, on ground a mob may spawn on.
        if (Monster.checkAnyLightMonsterSpawnRules((EntityType<? extends Monster>) e.getEntityType(), e.getLevel(), e.getSpawnType(), e.getPos(), e.getRandom()))
            e.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.SUCCEED);
    }
}
