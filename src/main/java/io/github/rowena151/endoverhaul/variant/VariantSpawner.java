package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.boneshoals.SkyCrabs;
import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.registry.ModSky;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Where the variants turn up: the sky's through the sky's own spawner, on its islets; the deep's on the sculk of the Hushed Shoals. Server thread only. */
public final class VariantSpawner {
    private VariantSpawner() {}

    public static void register() {
        SkySpawner.register(sky("gale_scutter", ModVariants.GALE_SCUTTER).in(SkyLayout.Biome.STARWARD_SHOALS, VariantConfig.GALE_SHOALS::i)
                .in(SkyLayout.Biome.HALO, VariantConfig.GALE_HALO::i).in(SkyLayout.Biome.MOULT, VariantConfig.GALE_MOULT::i).count(() -> 1, () -> 3)
                .placedBy((level, near, at, n) -> place(level, ModVariants.GALE_SCUTTER.get(), at, n, p -> true)));
        SkySpawner.register(sky("storm_shardmole", ModVariants.STORM_SHARDMOLE).in(SkyLayout.Biome.STARWARD_SHOALS, VariantConfig.STORM_SHOALS::i)
                .in(SkyLayout.Biome.HIGH_ROOST, VariantConfig.STORM_ROOST::i)
                .placedBy((level, near, at, n) -> place(level, ModVariants.STORM_SHARDMOLE.get(), at, n, p -> stormglass(level, p))));
        SkySpawner.register(sky("eggshell_knucklebone", ModVariants.EGGSHELL_KNUCKLEBONE).in(SkyLayout.Biome.WYRM_CRADLE, VariantConfig.EGG_CRADLE::i)
                .placedBy((level, near, at, n) -> SkyCrabs.place(level, ModVariants.EGGSHELL_KNUCKLEBONE.get(), at, n, SkyConfig.biomeBottom(), SkyCrabs.out(level, at))));
    }

    private static SkySpawner.Kind sky(String id, java.util.function.Supplier<? extends EntityType<? extends Mob>> type) {
        return SkySpawner.kind(id, type).every(VariantConfig.SKY_INTERVAL::i, VariantConfig.SKY_CHANCE::get)
                .distance(KnuckleboneConfig::skyNear, KnuckleboneConfig::skyFar, false).air(() -> 0.5, () -> 0.5);
    }

    /** {@code n} of them on one islet, the first by what it likes if any is near. */
    private static List<Mob> place(ServerLevel level, EntityType<? extends Mob> type, Vec3 at, int n, Predicate<BlockPos> wants) {
        List<Mob> out = new ArrayList<>();
        Predicate<BlockPos> fits = SkyCrabs.out(level, at);
        BlockPos first = SkyCrabs.spot(level, at, SkyConfig.biomeBottom(), fits, wants);
        for (int i = 0; first != null && i < n; i++) {
            BlockPos p = i == 0 ? first : SkyCrabs.floor(level, first.getX() + level.random.nextInt(7) - 3, first.getZ() + level.random.nextInt(7) - 3, first.getY() - 4);
            Mob m = p == null || !fits.test(p) ? null : SkySpawner.add(level, type, Vec3.atBottomCenterOf(p));
            if (m != null) out.add(m);
        }
        return out;
    }

    private static boolean stormglass(ServerLevel level, BlockPos p) {
        LevelChunk c = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(p.getX()), SectionPos.blockToSectionCoord(p.getZ()));
        return c != null && c.getSection(c.getSectionIndex(p.getY() - 1)).maybeHas(s -> s.is(ModSky.STORMGLASS.get()));
    }

    // ---------------------------------------------------------------- the deep
    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || level.getGameTime() % VariantConfig.DEEP_INTERVAL.i() != 0
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : List.copyOf(level.players())) {
            if (p.isSpectator() || p.getY() >= UnderConfig.veilTop()) continue;
            if (level.random.nextDouble() < VariantConfig.DEEP_CHANCE.get()) near(level, ModVariants.HUSHED_SCUTTER.get(), p.blockPosition(), VariantConfig.HUSHED_SCUTTERS.i(), true);
            if (level.getDifficulty() != Difficulty.PEACEFUL && level.random.nextDouble() < VariantConfig.DEEP_CHANCE.get())
                near(level, ModVariants.HUSHED_PEELED.get(), p.blockPosition(), VariantConfig.HUSHED_PEELED.i(), true);
        }
    }

    /** One more {@code type} on the sculk round {@code near}, if there are fewer than {@code cap}; null if none came. {@code tickingOnly} false: loaded chunks will do. Public for tests. */
    @Nullable
    public static Mob near(ServerLevel level, EntityType<? extends Mob> type, BlockPos near, int cap, boolean tickingOnly) {
        int far = VariantConfig.DEEP_FAR.i(), close = Math.min(far, VariantConfig.DEEP_NEAR.i());
        if (level.getEntities(type, new AABB(near).inflate(far + 16, 48, far + 16), Entity::isAlive).size() >= cap) return null;
        for (int i = VariantConfig.DEEP_TRIES.i(); i > 0; i--) {
            double a = level.random.nextDouble() * Math.PI * 2, d = close + level.random.nextDouble() * (far - close);
            BlockPos from = BlockPos.containing(near.getX() + Math.cos(a) * d, near.getY() + level.random.nextInt(24) - 6, near.getZ() + Math.sin(a) * d);
            if (tickingOnly ? !level.isPositionEntityTicking(from) : !level.hasChunkAt(from)) continue;
            BlockPos feet = sculk(level, from, type.getHeight());
            if (feet == null || level.getNearestPlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, close * 0.7, false) != null) continue;
            Mob m = SkySpawner.add(level, type, Vec3.atBottomCenterOf(feet));
            if (m != null) return m;
        }
        return null;
    }

    /** The first ground under {@code from}, if that is sculk of the Hushed Shoals with room over it; else null. */
    @Nullable
    private static BlockPos sculk(ServerLevel level, BlockPos from, float tall) {
        BlockPos.MutableBlockPos m = from.mutable();
        if (!level.getBlockState(m).isAir()) return null;
        for (int i = 0; i < 28 && m.getY() > level.getMinBuildHeight() + 1; i++, m.move(Direction.DOWN)) {
            BlockState under = level.getBlockState(m.below());
            if (under.isAir() || under.is(Blocks.SCULK_VEIN)) continue;
            BlockPos feet = m.immutable();
            if (!under.is(Blocks.SCULK) && !under.is(BlockTags.SCULK_REPLACEABLE) || !under.isFaceSturdy(level, feet.below(), Direction.UP) || !level.getBiome(feet).is(UnderBiomes.HUSHED_KEY)) return null;
            boolean sculk = false;
            for (BlockPos q : BlockPos.betweenClosed(feet.offset(-2, -2, -2), feet.offset(2, 0, 2))) if (level.getBlockState(q).is(Blocks.SCULK)) sculk = true;
            for (int k = 0; sculk && k < Math.ceil(tall); k++) sculk = level.getBlockState(feet.above(k)).isAir() || level.getBlockState(feet.above(k)).is(Blocks.SCULK_VEIN);
            return sculk ? feet : null;
        }
        return null;
    }
}
