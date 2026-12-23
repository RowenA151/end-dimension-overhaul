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
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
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
        // a small shoal has little sculk: the patches there are get looked for, spots at random would mostly miss them
        List<SectionPos> patches = new ArrayList<>();
        int low = near.getY() - 34, high = near.getY() + 18;
        for (int cx = near.getX() - far >> 4; cx <= near.getX() + far >> 4; cx++)
            for (int cz = near.getZ() - far >> 4; cz <= near.getZ() + far >> 4; cz++) {
                LevelChunk c = level.getChunkSource().getChunkNow(cx, cz);
                if (c == null || tickingOnly && !level.isPositionEntityTicking(new BlockPos(cx << 4, near.getY(), cz << 4))) continue;
                for (int sy = Math.max(low >> 4, c.getMinSection()); sy <= Math.min(high >> 4, c.getMaxSection() - 1); sy++) {
                    LevelChunkSection part = c.getSection(c.getSectionIndexFromSectionY(sy));
                    if (!part.hasOnlyAir() && part.maybeHas(st -> st.is(Blocks.SCULK))) patches.add(SectionPos.of(cx, sy, cz));
                }
            }
        Util.shuffle(patches, level.random);
        for (SectionPos patch : patches.subList(0, Math.min(patches.size(), VariantConfig.DEEP_TRIES.i()))) {
            BlockPos feet = sculk(level, patch, near, close, far, low, high, type.getHeight());
            Mob m = feet == null ? null : SkySpawner.add(level, type, Vec3.atBottomCenterOf(feet));
            if (m != null) return m;
        }
        return null;
    }

    /** Over a sculk block of {@code patch}, any of them, {@code close} to {@code far} blocks from {@code near} and with room for something {@code tall}; null if there is none. */
    @Nullable
    private static BlockPos sculk(ServerLevel level, SectionPos patch, BlockPos near, int close, int far, int low, int high, float tall) {
        int start = level.random.nextInt(4096), step = level.random.nextInt(2048) * 2 + 1; // odd: every block once, in no order
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 4096; n++) {
            int k = start + n * step & 4095;
            m.set(patch.minBlockX() + (k & 15), patch.minBlockY() + (k >> 8), patch.minBlockZ() + (k >> 4 & 15));
            double dx = m.getX() - near.getX(), dz = m.getZ() - near.getZ(), d = dx * dx + dz * dz;
            if (m.getY() < low || m.getY() > high || d < close * close || d > far * far || !level.getBlockState(m).is(Blocks.SCULK)) continue;
            BlockPos feet = m.above();
            boolean room = true;
            for (int i = 0; room && i < Math.ceil(tall); i++) room = level.getBlockState(feet.above(i)).isAir() || level.getBlockState(feet.above(i)).is(Blocks.SCULK_VEIN);
            if (room && level.getBiome(feet).is(UnderBiomes.HUSHED_KEY) && level.getNearestPlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, close * 0.7, false) == null) return feet;
        }
        return null;
    }
}
