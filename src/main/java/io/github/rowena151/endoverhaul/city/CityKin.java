package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.alive.FolkCompany;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import java.util.EnumSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The gentle ones of those the dragons keep in the End Cities (docs/12): held at their place until a hand, or their dragon's
 * death, frees them; then the friend of whoever freed them (or first uses them), whom they blink to when left far behind.
 */
public abstract class CityKin extends PathfinderMob implements SafeGeoEntity, FolkCompany.Folk {
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(CityKin.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private BlockPos home;
    /** The registry key of the domain whose dragon keeps it; none for one from an egg, which only a hand can free. */
    private long domainKey = CityFolk.NOBODY;
    @Nullable
    protected UUID friend;
    /** Ticks left of the clip in which its irons fall: it does nothing else meanwhile. */
    protected int openedLeft;
    private final FolkCompany company = new FolkCompany(this);

    protected CityKin(EntityType<? extends CityKin> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** Blocks from its place a held one can go, and a free one whose friend is not in this world. */
    protected abstract int chainLength();

    /** Ticks between its looks at whether its dragon still lives. */
    protected abstract int checkTicks();

    /** Ticks in which it gets a point of health back; 0: never. */
    protected abstract int healTicks();

    /** Ticks its freeing takes, and its death. */
    protected abstract int openedTicks();

    protected abstract int deathTicks();

    protected abstract SoundEvent blinkSound();

    /** It has just been freed (server): the clip, the sound. */
    protected abstract void onOpened();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OPEN, false);
    }

    // ---------------------------------------------------------------- whose it is
    public boolean isOpen() {
        return entityData.get(OPEN);
    }

    public void setHome(BlockPos at) {
        home = at.immutable();
        restrictTo(home, chainLength());
    }

    public void setDomainKey(long key) {
        domainKey = key;
    }

    public long domainKey() {
        return domainKey;
    }

    /** In the middle of a pastime of its own, and whoever it follows has gone on without it. */
    protected boolean leftBehind() {
        return friendHere() instanceof Player p && distanceToSqr(p) > 36 && io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null;
    }

    /** Free from the start (a Decaying City's), and no one's yet. {@link #open} is the moment itself. */
    public void setOpen() {
        entityData.set(OPEN, true);
    }

    @Nullable
    public UUID friend() {
        return friend;
    }

    /** Whoever it follows, if they are in this world with it. */
    @Nullable
    protected Player friendHere() {
        Player p = friend == null ? null : level().getPlayerByUUID(friend);
        return p == null || !p.isAlive() || p.isSpectator() ? null : p;
    }

    /** Swims chest deep; the usual 0.4 blocks would stand one this tall on the water. Against a bank it rises to climb out. */
    @Override
    public double getFluidJumpThreshold() {
        return horizontalCollision ? super.getFluidJumpThreshold() : Math.max(super.getFluidJumpThreshold(), 0.5 * getBbHeight());
    }

    // ---------------------------------------------------------------- company
    @Override
    public FolkCompany company() {
        return company;
    }

    @Override
    public boolean isUnbound() {
        return isOpen();
    }

    @Override
    public Player companion() {
        return friendHere();
    }

    @Override
    public boolean knows(Player p) {
        return p.getUUID().equals(friend);
    }

    /** Freed by {@code by}, or (null) because its dragon is dead. */
    public void open(@Nullable Player by) {
        if (isOpen()) return;
        entityData.set(OPEN, true);
        openedLeft = openedTicks();
        if (by != null) friend = by.getUUID();
        getNavigation().stop();
        onOpened();
    }

    /** Nobody walks off with someone else's on a lead. The game ties one before it asks the creature. */
    public static void guardLead(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof CityKin k) || !e.getItemStack().is(Items.LEAD) || k.friend == null || k.friend.equals(e.getEntity().getUUID())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.FAIL);
    }

    // ---------------------------------------------------------------- ticking
    /** The land grows its chorus and crystals after the city stands: if they came up where this does, it stands clear of them. */
    public void settle() {
        if (level().noBlockCollision(this, getBoundingBox())) return;
        BlockPos from = blockPosition();
        for (BlockPos p : BlockPos.withinManhattan(from, 9, 3, 9)) {
            Vec3 at = foothold(Vec3.atBottomCenterOf(p));
            if (at == null || !level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) continue;
            moveTo(at.x, at.y, at.z, getYRot(), getXRot());
            if (!isOpen()) setHome(blockPosition());
            return;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (tickCount == 1 && friend == null) settle();
        if (openedLeft > 0) openedLeft--;
        if (isOpen()) {
            // With its friend gone (logged off, in another world) it waits about where it last saw them.
            if (friend == null || friendHere() != null) {
                if (hasRestriction()) clearRestriction();
            } else if (!hasRestriction()) restrictTo(blockPosition(), chainLength());
        } else {
            if (home == null || home.distSqr(blockPosition()) > 256) setHome(blockPosition()); // carried off, chain and all
            if (!hasRestriction()) setHome(home);
            if ((tickCount + getId()) % checkTicks() == 0 && domainKey != CityFolk.NOBODY && !CityFolk.dragonHolds(sl, domainKey)) open(null);
        }
        company.tick(sl);
        int heal = healTicks();
        if (heal > 0 && tickCount % heal == 0 && getHealth() < getMaxHealth()) heal(1);
    }

    /** It keeps where it is for as long as {@code when} holds. */
    protected final class StandGoal extends Goal {
        private final BooleanSupplier when;

        public StandGoal(BooleanSupplier when, boolean looks) {
            this.when = when;
            setFlags(looks ? EnumSet.of(Flag.MOVE, Flag.JUMP) : EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return when.getAsBoolean();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------- getting to its friend
    /** Where one could stand within two blocks of {@code at}'s height; null: nowhere. */
    @Nullable
    protected Vec3 foothold(Vec3 at) {
        if (!level().isLoaded(BlockPos.containing(at))) return null;
        for (int dy : new int[] {0, 1, -1, 2, -2}) {
            BlockPos f = BlockPos.containing(at.x, at.y + 0.2 + dy, at.z), below = f.below();
            if (level().getBlockState(below).isFaceSturdy(level(), below, Direction.UP) && level().getBlockState(f).getCollisionShape(level(), f).isEmpty()
                    && level().getBlockState(f.above()).getCollisionShape(level(), f.above()).isEmpty() && level().getFluidState(f).isEmpty()) return Vec3.atBottomCenterOf(f);
        }
        return null;
    }

    /** What the dragons made it forget, and someone to go to made it remember. */
    protected boolean blinkTo(Player p) {
        int reach = 3 + (int) getBbWidth();
        for (int i = 0; i < 16; i++) {
            Vec3 at = foothold(p.position().add(random.nextInt(2 * reach + 1) - reach, 0, random.nextInt(2 * reach + 1) - reach));
            if (at == null || at.distanceTo(p.position()) < 0.8 + getBbWidth() || !level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) continue;
            puff();
            moveTo(at.x, at.y, at.z, getYRot(), getXRot());
            resetFallDistance();
            setDeltaMovement(Vec3.ZERO);
            getNavigation().stop();
            puff();
            playSound(blinkSound(), 1.0F, getVoicePitch());
            return true;
        }
        return false;
    }

    private void puff() {
        float w = getBbWidth();
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() / 2, getZ(), (int) (20 * w), 0.4 * w, 0.6, 0.4 * w, 0.02);
    }

    // ---------------------------------------------------------------- the rest of it
    /** A free one is never in the way: people walk through it. */
    @Override
    public boolean isPushable() {
        return !isOpen() && super.isPushable();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // no swing of its friend's that goes wide hurts it
        return !(friend != null && source.getEntity() instanceof Player p && friend.equals(p.getUUID()) && !p.getAbilities().instabuild) && super.hurt(source, amount);
    }

    @Override
    public boolean canBeLeashed() {
        return isOpen() && isAlive();
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    /** It lies dying for as long as its death animation takes, not vanilla's one second. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= deathTicks() && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    protected void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(Anims.ACTION, anim);
    }

    // ---------------------------------------------------------------- saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        if (domainKey != CityFolk.NOBODY) tag.putLong("Domain", domainKey);
        if (friend != null) tag.putUUID("Friend", friend);
        tag.putBoolean("Open", isOpen());
        company.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        if (tag.contains("Domain")) domainKey = tag.getLong("Domain");
        friend = tag.hasUUID("Friend") ? tag.getUUID("Friend") : null;
        entityData.set(OPEN, tag.getBoolean("Open"));
        company.load(tag);
    }
}
