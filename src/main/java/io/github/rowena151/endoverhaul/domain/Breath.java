package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Breath: harmless clouds of dragon's breath settle slowly over the land of an active domain, thicker toward the Eyrie,
 * and a glass bottle fills from them as from the dragon's own. Dragon's breath without killing anything, at the price
 * of the Chain Posts.
 */
public final class Breath {
    private Breath() {}

    public static final String TAG = "endoverhaul_breath";
    /** Also carried by the breath storm's clouds, so the storm (and its fog) knows when they are all gone. */
    public static final String STORM_TAG = "endoverhaul_breath_storm";

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener(Breath::bottle);
    }

    private static void tick(ServerLevel level) {
        int interval = EndOverhaulConfig.breathInterval() * 20;
        int roostInterval = Math.max(1, interval / EndOverhaulConfig.roostBreathFactor());
        long t = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            // Each player gets one chance per interval, or per Roost interval while in the Roost.
            if (p.isSpectator() || (t + p.getId()) % roostInterval != 0) continue;
            // Breath settles where the dragons' life is (V1-A): thinning toward a domain's edge and over the days after
            // a kill, not stopping at once.
            var c = Domains.at(level, p.getX(), p.getZ());
            double life = c == null ? 0 : Domains.life(level, p.getX(), p.getZ());
            if (c != null) DomainRegistry.get(level.getServer()).touch(c, t);
            if (c == null || life < EndOverhaulConfig.lifeBreathMin()) {
                // A placed Heart's mini-domain breathes too, at the domain edge's rate.
                if ((t + p.getId()) % interval == 0 && Destabilisation.inHeartZone(level, p.position())
                        && level.random.nextDouble() < EndOverhaulConfig.breathChance()) settle(level, p.blockPosition());
                continue;
            }
            int[] perch = Domains.perch(level, c);
            // The Roost's thick breath is the living dragon's own.
            boolean roost = Domains.living(level, c) && io.github.rowena151.endoverhaul.dragon.DragonArena.inRoost(p.getX(), p.getZ(), perch[0], perch[1],
                    EndOverhaulConfig.roostRadius());
            // The Roost's breath is thick enough to bottle by walking: clouds settle more often and more may hang there.
            if (!roost && (t + p.getId()) % interval != 0) continue;
            if (roost) {
                if (level.random.nextDouble() < EndOverhaulConfig.roostBreathChance()) settle(level, p.blockPosition(), EndOverhaulConfig.roostBreathFactor());
                continue;
            }
            double chance = EndOverhaulConfig.breathChance() * (0.5 + life);
            if (level.random.nextDouble() < chance) settle(level, p.blockPosition());
        }
    }

    /** Settles one breath cloud on land within 24 blocks of {@code near}, unless enough already hang there. */
    public static AreaEffectCloud settle(ServerLevel level, BlockPos near) {
        return settle(level, near, 1);
    }

    /** As {@link #settle(ServerLevel, BlockPos)}, with the cap on nearby clouds multiplied by {@code capFactor}. */
    public static AreaEffectCloud settle(ServerLevel level, BlockPos near, int capFactor) {
        if (nearby(level, near, 32).size() >= EndOverhaulConfig.breathMaxNearby() * capFactor) return null;
        int x = near.getX() + level.random.nextInt(49) - 24, z = near.getZ() + level.random.nextInt(49) - 24;
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= level.getMinBuildHeight() + 5 || !level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) return null;
        AreaEffectCloud cloud = new AreaEffectCloud(level, x + 0.5, y, z + 0.5);
        cloud.setParticle(ParticleTypes.DRAGON_BREATH);
        cloud.setRadius(2.5F);
        cloud.setRadiusPerTick(0.0F);
        cloud.setWaitTime(0);
        cloud.setDuration(EndOverhaulConfig.breathDuration());
        cloud.addTag(TAG);
        level.addFreshEntity(cloud);
        return cloud;
    }

    /**
     * A cloud the dragon leaves on the ground under End block (x, z) as it flies over its domain, so its routes thicken
     * with breath; none where {@code cap} breath clouds already hang within {@code capRadius}, over the void or water,
     * or in an unloaded chunk.
     */
    public static AreaEffectCloud trail(ServerLevel level, int x, int z, double capRadius, int cap) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        if (nearby(level, new BlockPos(x, 0, z), capRadius).size() >= cap) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= level.getMinBuildHeight() + 5 || !level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) return null;
        AreaEffectCloud cloud = new AreaEffectCloud(level, x + 0.5, y, z + 0.5);
        cloud.setParticle(ParticleTypes.DRAGON_BREATH);
        cloud.setRadius(2.5F);
        cloud.setRadiusPerTick(0.0F);
        cloud.setWaitTime(0);
        cloud.setDuration(EndOverhaulConfig.breathDuration());
        cloud.addTag(TAG);
        level.addFreshEntity(cloud);
        return cloud;
    }

    /**
     * The breath storm: when a dragon dies, the Roost's atmosphere collapses onto the Eyrie as {@code count} bottleable
     * clouds around {@code center} that hang for {@code duration} ticks.
     */
    public static int storm(ServerLevel level, BlockPos center, int count, int duration) {
        return storm(level, center, count, duration, EndOverhaulConfig.breathStormSpread());
    }

    /** {@link #storm} over {@code spread} blocks round {@code center} (tests keep it inside their own ground). */
    public static int storm(ServerLevel level, BlockPos center, int count, int duration, int spread) {
        int made = 0;
        for (int i = 0; i < count * 3 && made < count; i++) {
            int x = center.getX() + level.random.nextInt(2 * spread + 1) - spread, z = center.getZ() + level.random.nextInt(2 * spread + 1) - spread;
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            // On the Eyrie's ground, not on pillar tops or in the void or water.
            if (y <= level.getMinBuildHeight() + 5 || y > center.getY() + 6 || !level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) continue;
            AreaEffectCloud cloud = new AreaEffectCloud(level, x + 0.5, y, z + 0.5);
            cloud.setParticle(ParticleTypes.DRAGON_BREATH);
            cloud.setRadius(2.5F);
            cloud.setRadiusPerTick(0.0F);
            cloud.setWaitTime(0);
            cloud.setDuration(duration);
            cloud.addTag(TAG);
            cloud.addTag(STORM_TAG);
            level.addFreshEntity(cloud);
            made++;
        }
        return made;
    }

    /** The breath storm's clouds still hanging within {@code r} (horizontally) of {@code center}. */
    public static int stormClouds(ServerLevel level, BlockPos center, double r) {
        AABB box = new AABB(center.getX() - r, level.getMinBuildHeight(), center.getZ() - r, center.getX() + r + 1, level.getMaxBuildHeight(),
                center.getZ() + r + 1);
        return level.getEntitiesOfClass(AreaEffectCloud.class, box, c -> c.isAlive() && c.getTags().contains(STORM_TAG)).size();
    }

    public static List<AreaEffectCloud> nearby(ServerLevel level, BlockPos at, double r) {
        // The whole column: clouds settle on the ground wherever it lies, which on a steep island can be far below.
        AABB box = new AABB(at.getX() - r, level.getMinBuildHeight(), at.getZ() - r, at.getX() + r + 1, level.getMaxBuildHeight(), at.getZ() + r + 1);
        return level.getEntitiesOfClass(AreaEffectCloud.class, box, c -> c.isAlive() && c.getTags().contains(TAG));
    }

    private static void bottle(PlayerInteractEvent.RightClickItem e) {
        if (e.getLevel() instanceof ServerLevel && tryBottle(e.getEntity(), e.getHand())) {
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }

    /** A glass bottle used in a breath cloud fills with dragon's breath, as in the dragon's own. True if it did. */
    public static boolean tryBottle(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE) || !(player.level() instanceof ServerLevel level)) return false;
        List<AreaEffectCloud> clouds = level.getEntitiesOfClass(AreaEffectCloud.class, player.getBoundingBox().inflate(2.0),
                c -> c.isAlive() && c.getTags().contains(TAG));
        if (clouds.isEmpty()) return false;
        AreaEffectCloud cloud = clouds.get(0);
        cloud.setRadius(cloud.getRadius() - 0.5F);
        if (cloud.getRadius() < 0.5F) cloud.discard();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.FLUID_PICKUP, player.position());
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.DRAGON_BREATH)));
        io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.BREATH_BOTTLED);
        player.swing(hand, true);
        return true;
    }
}
