package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Life and the breath zone (T13): round every perch and every wild nest (V1-A) the dragon's breath hangs too thick for anything to live, so no
 * creature spawns there naturally (vanilla's spawner, chunk-generation spawns and the mod's own spawners, which all go
 * through the position check), whatever the biome. The dragon and its fight's mobs never spawn as NATURAL, so they
 * still come. A player inside sees a faint haze of breath motes drifting near the ground.
 */
public final class BreathZoneLife {
    private BreathZoneLife() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BreathZoneLife::onPositionCheck);
        NeoForge.EVENT_BUS.addListener(BreathZoneLife::onPlacementCheck);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && (p.tickCount + p.getId()) % 20 == 0) haze(p);
        });
    }

    private static boolean wild(MobSpawnType type) {
        return type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
    }

    /** Whether a natural spawn at End block (x, z) of this level is refused: in the End, inside a breath zone. */
    public static boolean refused(ServerLevel level, double x, double z) {
        return EndOverhaulConfig.breathZoneNoSpawns() && level.dimension() == Level.END && EyrieGen.inNest(level.getSeed(), x, z);
    }

    static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        if (!wild(e.getSpawnType()) || e.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) return;
        if (refused(e.getLevel().getLevel(), e.getX(), e.getZ())) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck e) {
        if (!wild(e.getSpawnType()) || e.getResult() == MobSpawnEvent.SpawnPlacementCheck.Result.FAIL) return;
        if (refused(e.getLevel().getLevel(), e.getPos().getX() + 0.5, e.getPos().getZ() + 0.5))
            e.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }

    /** A few faint motes of breath round a player in the zone, near the ground, thicker toward the perch. */
    static void haze(ServerPlayer p) {
        int n = EndOverhaulConfig.breathZoneHaze();
        if (n <= 0 || p.isSpectator() || !(p.level() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        double t = EyrieGen.breathDepth(level.getSeed(), p.getX(), p.getZ());
        if (t <= 0) return;
        RandomSource r = p.getRandom();
        int count = (int) Math.ceil(n * t);
        for (int i = 0; i < count; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5) * 24, z = p.getZ() + (r.nextDouble() - 0.5) * 24;
            int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (ground <= level.getMinBuildHeight() + 1 || Math.abs(ground - p.getY()) > 24) continue;
            ParticleOptions kind = r.nextInt(4) == 0 ? ParticleTypes.DRAGON_BREATH : ParticleTypes.WHITE_ASH;
            level.sendParticles(p, kind, false, x, ground + 0.3 + r.nextDouble() * 2.5, z, 3, 0.8, 0.4, 0.8, 0.005);
        }
    }
}
