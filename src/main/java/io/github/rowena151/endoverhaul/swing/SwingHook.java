package io.github.rowena151.endoverhaul.swing;

import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModSwingline;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Swingline's hook. The server owns it: it flies straight (no gravity) up to {@code castRange}, glances off any mob
 * or player, and bites a sturdy block face or Driftvine. Once bitten it holds the rope: its anchor is its position and the
 * rope's length is synced to every client on the entity, so everyone draws the same rope and the owner's client moves
 * its own player on it ({@code SwingPhysics}). Never saved: a rope doesn't outlive the session.
 */
public class SwingHook extends Projectile {
    private static final EntityDataAccessor<Boolean> DATA_LATCHED = SynchedEntityData.defineId(SwingHook.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(SwingHook.class, EntityDataSerializers.FLOAT);

    @Nullable
    private Vec3 start;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    @Nullable
    private BlockPos anchor;
    private Direction face = Direction.UP;
    private boolean vine;
    private int reel;

    public SwingHook(EntityType<? extends SwingHook> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_LATCHED, false);
        b.define(DATA_LENGTH, 0.0F);
    }

    /** Throws a new hook from the player's eye the way they look (any hook of theirs still flying is dropped). */
    public static SwingHook cast(Level level, Player p, InteractionHand hand) {
        for (SwingHook h : hooksOf(p)) if (!h.latched()) h.discard();
        SwingHook h = new SwingHook(ModSwingline.HOOK.get(), level);
        h.setOwner(p);
        h.hand = hand;
        Vec3 eye = p.getEyePosition();
        h.setPos(eye.x, eye.y - 0.1, eye.z);
        h.start = h.position();
        h.setDeltaMovement(p.getLookAngle().scale(SwinglineConfig.castSpeed()));
        level.addFreshEntity(h);
        return h;
    }

    /** The player's hooks near them (flying or bitten). */
    public static List<SwingHook> hooksOf(Player p) {
        double r = SwinglineConfig.castRange() + SwinglineConfig.maxRope() + SwinglineConfig.ropeTolerance() + 8;
        return p.level().getEntitiesOfClass(SwingHook.class, p.getBoundingBox().inflate(r), h -> h.isAlive() && h.getOwner() == p);
    }

    /** The hook holding the player's rope, if one has bitten. */
    @Nullable
    public static SwingHook latchedOf(Player p) {
        for (SwingHook h : hooksOf(p)) if (h.latched()) return h;
        return null;
    }

    public boolean latched() {
        return entityData.get(DATA_LATCHED);
    }

    /** The rope's length (blocks), while bitten. */
    public double length() {
        return entityData.get(DATA_LENGTH);
    }

    /** -1 climbing, +1 lowering, 0 holding (the owner's client says, through {@link SwingNet}). */
    public void setReel(int dir) {
        reel = dir;
    }

    /** Where on a player the rope ties (their hands, roughly). */
    public static Vec3 ropePoint(Player p) {
        return p.position().add(0, p.getBbHeight() * 0.6, 0);
    }

    /** A hook's line of flight: block outlines, so it catches Driftvine, and it passes through fluids. */
    public static BlockHitResult clip(Level level, Entity e, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, e));
    }

    static boolean isVine(BlockState s) {
        return s.is(ModChorus.DRIFTVINE.get()) || s.is(ModChorus.DRIFTVINE_PLANT.get());
    }

    /** Whether a hook bites this face: Driftvine always, otherwise a sturdy face of a block that isn't slippery. */
    public static boolean bites(Level level, BlockPos pos, Direction face) {
        BlockState s = level.getBlockState(pos);
        if (isVine(s)) return true;
        if (s.isAir() || s.is(ModSwingline.SLIPS)) return false;
        return s.isFaceSturdy(level, pos, face);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (!(getOwner() instanceof Player p) || !p.isAlive() || p.isSpectator() || p.level() != level()) {
            discard();
            return;
        }
        if (latched()) hold(p);
        else fly(p);
    }

    private void fly(Player p) {
        if (p.isPassenger()) {
            discard();
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        BlockHitResult block = clip(level(), this, from, to);
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0),
                e -> e != p && !e.isSpectator() && e.isPickable() && !(e instanceof SwingHook));
        if (hit != null) { // never hooks a mob or a player: it glances off, no damage, no pull
            level().playSound(null, getX(), getY(), getZ(), ModSounds.CHAIN_RATTLE.get(), SoundSource.PLAYERS, 0.5F, 1.4F);
            miss(p);
            return;
        }
        if (block.getType() == HitResult.Type.BLOCK) {
            if (bites(level(), block.getBlockPos(), block.getDirection())) latch(p, block);
            else miss(p);
            return;
        }
        setPos(to);
        if (start == null) start = from;
        if (position().distanceTo(start) > SwinglineConfig.castRange()) miss(p);
    }

    private void miss(Player p) {
        p.getCooldowns().addCooldown(ModSwingline.SWINGLINE.get(), SwinglineConfig.missCooldownTicks());
        discard();
    }

    /** The hook bites: the rope latches at the distance it flew, and an older rope of the player's lets go. */
    void latch(Player p, BlockHitResult hit) {
        setPos(hit.getLocation());
        setDeltaMovement(Vec3.ZERO);
        anchor = hit.getBlockPos();
        face = hit.getDirection();
        BlockState s = level().getBlockState(anchor);
        vine = isVine(s);
        double len = SwingMath.clampLength(ropePoint(p).distanceTo(position()), SwinglineConfig.minRope(), SwinglineConfig.maxRope());
        entityData.set(DATA_LENGTH, (float) len);
        entityData.set(DATA_LATCHED, true);
        for (SwingHook h : hooksOf(p)) if (h != this) h.discard(); // hand over hand
        ItemStack stack = p.getItemInHand(hand);
        if (!stack.is(ModSwingline.SWINGLINE.get())) {
            hand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            stack = p.getItemInHand(hand);
        }
        if (vine) {
            if (s.hasProperty(Driftvine.BERRIES) && s.getValue(Driftvine.BERRIES)) Driftvine.pick(p, s, level(), anchor);
        } else if (stack.is(ModSwingline.SWINGLINE.get())) {
            int wear = SwinglineConfig.wearPerBite() + SwingMath.catchWear(p.fallDistance, p.getGravity(), SwinglineConfig.catchWearPerHalfBt());
            if (wear > 0) stack.hurtAndBreak(wear, p, LivingEntity.getSlotForHand(hand));
        }
        p.resetFallDistance(); // the catch
        level().playSound(null, getX(), getY(), getZ(), ModSounds.SWINGLINE_CATCH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private void hold(Player p) {
        setDeltaMovement(Vec3.ZERO);
        boolean holding = p.getMainHandItem().is(ModSwingline.SWINGLINE.get()) || p.getOffhandItem().is(ModSwingline.SWINGLINE.get());
        if (p.isPassenger() || p.isFallFlying() || !holding) {
            release();
            return;
        }
        if (anchor != null && tickCount % SwinglineConfig.anchorCheckTicks() == 0
                && (vine ? !isVine(level().getBlockState(anchor)) : !bites(level(), anchor, face))) {
            release();
            return;
        }
        double len = length();
        if (reel != 0) {
            double next = SwingMath.clampLength(len + (reel < 0 ? -SwinglineConfig.reelInSpeed() : SwinglineConfig.reelOutSpeed()),
                    SwinglineConfig.minRope(), SwinglineConfig.maxRope());
            if (next < len) p.causeFoodExhaustion((float) ((len - next) * SwinglineConfig.reelExhaustion()));
            len = next;
            entityData.set(DATA_LENGTH, (float) len);
        }
        // A teleport, a pearl, or a player far past the rope (lag or a cheat): the rope lets go.
        if (ropePoint(p).distanceTo(position()) > len + SwinglineConfig.ropeTolerance()) {
            release();
            return;
        }
        p.resetFallDistance();
        if (p instanceof ServerPlayer sp && sp.connection != null) // hanging isn't flying: no "floating too long" kick
            ((io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) sp.connection).endoverhaul$setAboveGroundTickCount(0);
    }

    /** Lets the rope go. */
    public void release() {
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
