package io.github.rowena151.endoverhaul.hollow;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Hollows are rare: now and then one drifts into view of a player out in the Wastes, far from any well. */
public final class HollowSpawner {
    private HollowSpawner() {}

    public static final ResourceKey<Biome> END_WASTES = ResourceKey.create(Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("end_wastes"));

    /**
     * The Wastes the Hollow and the Peeled walk: End Wastes, the Obsidian Wastes' patches over it (V1-I) and the Inverted
     * Shelf (1.0.0), whose plain End Stone tops replace Wastes land, and the Ribbons' strips ({@code biomeLife.ribbonWanderers},
     * 2026-12-20: old roads out through the Wastes, walked alone).
     */
    public static final ResourceKey<Biome> RIBBONS = ResourceKey.create(Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("ribbons"));

    public static boolean wastes(net.minecraft.core.Holder<Biome> b) {
        return b.is(END_WASTES) || b.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.OBSIDIAN_WASTES)
                || b.is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.INVERTED_SHELF)
                || (b.is(RIBBONS) && io.github.rowena151.endoverhaul.config.BiomeLifeConfig.ribbonWanderers());
    }

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % Math.max(1, EndOverhaulConfig.hollowInterval()) != 0) return;
        for (ServerPlayer p : level.players())
            if (!p.isSpectator() && level.random.nextDouble() < EndOverhaulConfig.hollowChance()) trySpawnNear(level, p);
    }

    /** One Hollow 32 to 64 blocks from {@code p}, if it stands in the Wastes far from wells; null if none. */
    public static Hollow trySpawnNear(ServerLevel level, ServerPlayer p) {
        var r = level.random;
        float a = r.nextFloat() * Mth.TWO_PI;
        int d = 32 + r.nextInt(33);
        BlockPos at = BlockPos.containing(p.getX() + Mth.cos(a) * d, p.getY() + r.nextInt(9) - 4, p.getZ() + Mth.sin(a) * d);
        return trySpawnAt(level, at, true);
    }

    /** A Hollow at {@code at} if the spot is in the Wastes or under the open sky of a slain domain, open, far from wells and other Hollows. Public for smoke. */
    public static Hollow trySpawnAt(ServerLevel level, BlockPos at, boolean tickingOnly) {
        var r = level.random;
        if (tickingOnly ? !level.isPositionEntityTicking(at) : !level.isLoaded(at)) return null;
        // Where nothing holds them: the Wastes, and the whole of a domain whose dragon is dead; never a living one (docs/13).
        var domain = io.github.rowena151.endoverhaul.domain.Domains.at(level, at.getX(), at.getZ());
        boolean slain = domain != null && !io.github.rowena151.endoverhaul.domain.Domains.living(level, domain);
        if (slain ? level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) > at.getY() : domain != null || !wastes(level.getBiome(at))) return null;
        if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return null;
        if (BottledVoidMoteItem.nearestWell(level, at, EndOverhaulConfig.hollowWellDistance()).isPresent()) return null;
        if (!level.getEntitiesOfClass(Hollow.class, new AABB(at).inflate(128)).isEmpty()) return null;
        Hollow h = ModHollow.HOLLOW.get().create(level);
        if (h == null) return null;
        h.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360F, 0);
        if (!level.noCollision(h) || !net.neoforged.neoforge.event.EventHooks.checkSpawnPosition(h, level, MobSpawnType.NATURAL)) return null;
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(h, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        if (h.isSpawnCancelled()) return null;
        // Part gone already: a Hollow is found on its way out.
        h.setFade(r.nextFloat() * 0.4F);
        return level.addFreshEntity(h) ? h : null;
    }
}
