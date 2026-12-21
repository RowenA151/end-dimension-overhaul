package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * The Breath Fen's live state on the server (docs/20): the life a fen block reads (the dragons' live life value, or a
 * placed Dragon Heart's zone), whether a spot is in a fen, and its spawns (none at all where the fen is dead).
 * Server thread only; world gen never calls it.
 */
public final class FenLife {
    private FenLife() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FenLife::onPositionCheck);
        NeoForge.EVENT_BUS.addListener(FenLife::onPlacementCheck);
    }

    /** The life at a block, 0..1: the dragons' live life there, or a placed Heart's zone ({@code breathFen.heartLife}), whichever is more. */
    public static double life(ServerLevel level, BlockPos pos) {
        double life = Domains.life(level, pos.getX() + 0.5, pos.getZ() + 0.5);
        if (life < FenConfig.heartLife() && FenConfig.heartLife() > 0 && Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos))) life = FenConfig.heartLife();
        return life;
    }

    /** How a fen looks at a block now: alive, dead or between (unchanged). */
    public static BreathFen.Look look(ServerLevel level, BlockPos pos) {
        return BreathFen.look(life(level, pos), FenConfig.deadLife(), FenConfig.aliveLife());
    }

    /** Whether a block lies in the Breath Fen biome: its quart's stored biome, one palette read (no fuzzy zoom: random ticks call this). */
    public static boolean inFen(LevelReader level, BlockPos pos) {
        return level.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2).is(ModFen.BREATH_FEN);
    }

    /** Whether a natural spawn at this spot is refused: in a Breath Fen whose life is below {@code breathFen.spawnLife}. */
    public static boolean refused(ServerLevel level, BlockPos pos) {
        return inFen(level, pos) && life(level, pos) < FenConfig.spawnLife();
    }

    private static boolean wild(MobSpawnType type) {
        return type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
    }

    static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        if (!wild(e.getSpawnType()) || e.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) return;
        if (e.getEntity() instanceof io.github.rowena151.endoverhaul.peeled.Peeled) return; // a dead fen's own Peeled (BiomeSpawns.Kind.DEAD_FEN_PEELED)
        if (refused(e.getLevel().getLevel(), BlockPos.containing(e.getX(), e.getY(), e.getZ()))) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    static void onPlacementCheck(MobSpawnEvent.SpawnPlacementCheck e) {
        if (!wild(e.getSpawnType()) || e.getResult() == MobSpawnEvent.SpawnPlacementCheck.Result.FAIL) return;
        if (e.getEntityType() == io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get()) return;
        if (refused(e.getLevel().getLevel(), e.getPos())) e.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }

    /** How many more Grazers a herd spot holds: {@code breathFen.grazerFactor} in an alive fen (they nest there), else 1. */
    public static double grazerFactor(ServerLevel level, BlockPos pos) {
        return inFen(level, pos) && look(level, pos) == BreathFen.Look.ALIVE ? FenConfig.grazerFactor() : 1;
    }
}
