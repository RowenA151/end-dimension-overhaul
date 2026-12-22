package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Chime Crawler (plan Dec 21, Crystal Hollow): an amethyst-plated Seam Crawler that lives in the Crystal Hollows.
 * It keeps the Seam Crawler's light-shy ways, but it is tougher and hunts as a pack: hurt one and every Chime Crawler
 * within {@code chimeRange} turns on the attacker. It tends the amethyst: standing on or climbing an Amethyst Block, it
 * grows a bud a stage on a free face of it, at most once per {@code tendInterval} per block (the only way buds grow on
 * a plain Amethyst Block). Ringing amethyst near it ({@link AmethystHush}) freezes it for a while.
 */
public class ChimeCrawler extends SeamCrawler {
    private int hushed;

    public ChimeCrawler(EntityType<? extends ChimeCrawler> type, Level level) {
        super(type, level);
        xpReward = UnderConfig.chimeXp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SeamCrawler.createAttributes()
                .add(Attributes.MAX_HEALTH, UnderConfig.chimeHealth())
                .add(Attributes.ATTACK_DAMAGE, UnderConfig.chimeDamage())
                .add(Attributes.ARMOR, UnderConfig.chimeArmor())
                .add(Attributes.MOVEMENT_SPEED, UnderConfig.chimeSpeed());
    }

    /** Freezes it for {@code ticks} (a ring of amethyst near it). */
    public void hush(int ticks) {
        hushed = Math.max(hushed, ticks);
        getNavigation().stop();
    }

    public boolean hushed() {
        return hushed > 0;
    }

    @Override
    public boolean isFrozen() {
        return hushed > 0 || super.isFrozen();
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        return hushed <= 0 && super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof ChimeCrawler)) chime(attacker);
        return hit;
    }

    /** Wakes the pack: every Chime Crawler within {@code chimeRange} targets {@code attacker}. Returns how many. */
    public int chime(LivingEntity attacker) {
        int r = UnderConfig.chimeRange(), n = 0;
        if (r <= 0) return 0;
        level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_CHIME.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        for (ChimeCrawler c : level().getEntitiesOfClass(ChimeCrawler.class, new AABB(blockPosition()).inflate(r), e -> e.isAlive() && e != this)) {
            c.setTarget(attacker);
            n++;
        }
        return n;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (hushed > 0) hushed--;
        if ((tickCount + getId()) % 20 == 0 && level() instanceof ServerLevel sl) tend(sl);
    }

    /** Last tend tick per Amethyst Block, per level (cleared when it grows large). */
    private static final Map<Level, Map<Long, Long>> TENDED = new java.util.WeakHashMap<>();

    /** Grows a bud a stage on a free face of the Amethyst Block it stands on or climbs; returns the bud's position or null. Public for tests. */
    public BlockPos tend(ServerLevel level) {
        BlockPos at = blockPosition().below();
        if (!level.getBlockState(at).is(Blocks.AMETHYST_BLOCK)) {
            at = null;
            if (isClimbing()) for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = blockPosition().relative(d);
                if (level.getBlockState(q).is(Blocks.AMETHYST_BLOCK)) {
                    at = q;
                    break;
                }
            }
            if (at == null) return null;
        }
        Map<Long, Long> m;
        synchronized (TENDED) {
            m = TENDED.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
        }
        if (m.size() > 4096) m.clear();
        long now = level.getGameTime();
        Long last = m.get(at.asLong());
        if (last != null && now - last < UnderConfig.tendInterval()) return null;
        BlockPos bud = grow(level, at, random.nextInt(6));
        if (bud != null) m.put(at.asLong(), now);
        return bud;
    }

    /** One bud stage on a free (or budding) face of the Amethyst Block at {@code pos}, starting from face {@code start}. */
    public static BlockPos grow(ServerLevel level, BlockPos pos, int start) {
        Direction[] all = Direction.values();
        for (int i = 0; i < 6; i++) {
            Direction d = all[(start + i) % 6];
            BlockPos q = pos.relative(d);
            BlockState s = level.getBlockState(q);
            Block next = null;
            if (s.isAir() || s.is(Blocks.WATER) && s.getFluidState().isSource()) next = Blocks.SMALL_AMETHYST_BUD;
            else if (s.is(Blocks.SMALL_AMETHYST_BUD) && s.getValue(AmethystClusterBlock.FACING) == d) next = Blocks.MEDIUM_AMETHYST_BUD;
            else if (s.is(Blocks.MEDIUM_AMETHYST_BUD) && s.getValue(AmethystClusterBlock.FACING) == d) next = Blocks.LARGE_AMETHYST_BUD;
            else if (s.is(Blocks.LARGE_AMETHYST_BUD) && s.getValue(AmethystClusterBlock.FACING) == d) next = Blocks.AMETHYST_CLUSTER;
            if (next == null) continue;
            level.setBlockAndUpdate(q, next.defaultBlockState().setValue(AmethystClusterBlock.FACING, d)
                    .setValue(AmethystClusterBlock.WATERLOGGED, s.getFluidState().isSource()));
            return q;
        }
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Hushed", hushed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hushed = tag.getInt("Hushed");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_STEP.get(), 0.2F, 1.0F);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent dropSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_DROP.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent pounceSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.CHIME_CRAWLER_DROP.get();
    }
}
