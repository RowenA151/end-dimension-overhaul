package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyMoultConfig;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The skin a player slipped out of with a {@link SecondSkinItem}: it stands where they stood, holding their shape, and
 * whoever hunts them takes it for them until it is torn, or its time is up and it falls in a heap. A hunter the player strikes meanwhile sees
 * through it, and so do those in {@code #endoverhaul:not_fooled_by_skins} (the great ones). Never saved.
 */
public class EmptySkin extends Mob {
    public static final TagKey<EntityType<?>> NOT_FOOLED = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("not_fooled_by_skins"));
    /** Ticks it takes to sag and fall once its time is up. */
    public static final int SAG = 14;
    private static final EntityDataAccessor<Boolean> SAGGING = SynchedEntityData.defineId(EmptySkin.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CROUCHED = SynchedEntityData.defineId(EmptySkin.class, EntityDataSerializers.BOOLEAN);

    /** Every empty skin that stands on the server, so a change of target costs nothing while there are none. */
    private static final Set<EmptySkin> STANDING = ConcurrentHashMap.newKeySet();

    @Nullable private UUID owner;
    /** The hunters its owner has struck since: they know better now. */
    private final Set<UUID> undeceived = new java.util.HashSet<>();
    private int life = SkyMoultConfig.huskTicks();
    /** Ticks since it began to sag, on either side. */
    private int sag;

    public EmptySkin(EntityType<? extends EmptySkin> type, Level level) {
        super(type, level);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(SkyMoultConfig.huskHealth());
        setHealth(getMaxHealth());
        xpReward = 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SAGGING, false);
        b.define(CROUCHED, false);
    }

    /** Stands it where {@code p} stands, facing as they face. */
    public void leftBy(Player p) {
        owner = p.getUUID();
        moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        yBodyRot = yBodyRotO = p.yBodyRot;
        yHeadRot = yHeadRotO = p.getYHeadRot();
        entityData.set(CROUCHED, p.isCrouching());
    }

    public boolean crouched() {
        return entityData.get(CROUCHED);
    }

    /** How far it has sagged, 0 to 1. */
    public float sagged(float partial) {
        return entityData.get(SAGGING) ? Math.min(1, (sag + partial) / SAG) : 0;
    }

    /** Whether {@code mob} takes this for {@code p}: it is theirs, still stands, is near enough, and they have not struck it since. */
    boolean fools(Mob mob, Player p) {
        return isAlive() && !entityData.get(SAGGING) && p.getUUID().equals(owner) && mob.level() == level() && !mob.getType().is(NOT_FOOLED)
                && mob.distanceToSqr(this) <= (double) SkyMoultConfig.huskRange() * SkyMoultConfig.huskRange() && !undeceived.contains(mob.getUUID());
    }

    /** The skin {@code p} left that still stands near {@code mob} and fools it; or null. */
    @Nullable
    private static EmptySkin of(Player p, Mob mob) {
        for (EmptySkin s : STANDING) if (s.fools(mob, p)) return s;
        return null;
    }

    /** Sets everyone who hunts {@code p} on {@code skin}; how many took it. */
    static int turnHunters(ServerLevel level, Player p, EmptySkin skin) {
        int took = 0;
        for (Mob m : level.getEntitiesOfClass(Mob.class, skin.getBoundingBox().inflate(SkyMoultConfig.huskRange()), m -> m != skin)) {
            var brain = m.getBrain();
            boolean thinks = brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == p;
            if (m.getTarget() != p && !thinks || !skin.foolsNow(m)) continue;
            m.setLastHurtByMob(null); // what they did to it before stays with the skin
            if (thinks) brain.setMemory(MemoryModuleType.ATTACK_TARGET, skin);
            else m.setTarget(skin);
            took++;
        }
        return took;
    }

    private boolean foolsNow(Mob m) {
        return !m.getType().is(NOT_FOOLED) && m.distanceToSqr(this) <= (double) SkyMoultConfig.huskRange() * SkyMoultConfig.huskRange();
    }

    /** A hunter that would turn on a player whose skin stands near takes the skin instead. */
    public static void onChangeTarget(LivingChangeTargetEvent e) {
        if (!(e.getNewAboutToBeSetTarget() instanceof Player p) || !(e.getEntity() instanceof Mob m) || m.level().isClientSide || STANDING.isEmpty()) return;
        EmptySkin s = of(p, m);
        if (s != null) e.setNewAboutToBeSetTarget(s);
    }

    /** An owner who strikes a hunter shows it where they really are. */
    public static void onHurt(LivingDamageEvent.Post e) {
        if (STANDING.isEmpty() || !(e.getSource().getEntity() instanceof Player p) || !(e.getEntity() instanceof Mob m) || m.level().isClientSide) return;
        for (EmptySkin s : STANDING) {
            if (!p.getUUID().equals(s.owner) || s.level() != m.level() || !s.undeceived.add(m.getUUID())) continue;
            if (s.hunts(m)) turn(m, p);
        }
    }

    /** An Enderman that hunts the skin stays by it: its own goal would still have it step after the player. */
    public static void onTeleport(EntityTeleportEvent.EnderEntity e) {
        if (STANDING.isEmpty() || !(e.getEntityLiving() instanceof Mob m) || !(m.getTarget() instanceof EmptySkin s)) return;
        double to = s.distanceToSqr(e.getTargetX(), e.getTargetY(), e.getTargetZ());
        if (to > 16 && to > s.distanceToSqr(m)) e.setCanceled(true);
    }

    /** Whether {@code m} is after this skin now. */
    private boolean hunts(Mob m) {
        return m.getTarget() == this || m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && m.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == this;
    }

    /** Sets {@code m} on {@code who}, or on nobody. */
    private static void turn(Mob m, @Nullable LivingEntity who) {
        if (m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) m.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, java.util.Optional.ofNullable(who));
        m.setTarget(who);
    }

    /** With the skin gone, whoever was at it has nobody, and looks about for someone new. */
    private void release(ServerLevel server) {
        for (Mob m : server.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(SkyMoultConfig.huskRange() + 16.0), this::hunts)) turn(m, null);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) STANDING.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (STANDING.remove(this) && level() instanceof ServerLevel server) release(server);
    }

    @Override
    public void tick() {
        super.tick();
        if (entityData.get(SAGGING)) sag++;
        if (level().isClientSide) return;
        if (!entityData.get(SAGGING) && --life <= 0) {
            entityData.set(SAGGING, true);
            playSound(ModSounds.SECOND_SKIN_SAG.get(), 0.8F, 1.0F);
        }
        if (sag > SAG) fall();
    }

    /** It gives way: scraps of skin, and a piece of slough worth keeping. */
    private void fall() {
        if (isRemoved() || !(level() instanceof ServerLevel server)) return;
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModMoult.DRAGON_SLOUGH.get().defaultBlockState()), getX(), getY() + 0.5, getZ(), 24, 0.25, 0.4, 0.25, 0.02);
        spawnAtLocation(ModMoult.DRAGON_SLOUGH_ITEM.get());
        discard();
    }

    @Override
    public void die(DamageSource source) {
        if (isRemoved() || dead) return;
        dead = true;
        playSound(ModSounds.SECOND_SKIN_SAG.get(), 1.0F, 1.2F);
        fall();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DRAGON_SLOUGH.getHitSound();
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean isImmobile() {
        return true;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity other) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }
}
