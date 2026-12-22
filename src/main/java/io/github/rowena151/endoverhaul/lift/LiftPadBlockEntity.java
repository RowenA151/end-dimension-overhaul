package io.github.rowena151.endoverhaul.lift;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModLift;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Lift Pad's column and store (general list, Gravity lift). Ticks on both sides: the server carries mobs, pays for
 * the ride from stored XP and hops riders between pads; each client carries only its own player, whose movement is its
 * own to predict (like a bubble column). A Hoard Crystal touching the pad feeds its store now and then (a slow battery). Power is the block state's {@link LiftPadBlock#POWERED}, set by the server.
 */
public class LiftPadBlockEntity extends BlockEntity {
    private static final String COOLDOWN = "endoverhaul.liftHop";

    private int storedXp;
    private int height;
    private boolean topPad;
    private boolean domain;
    private long carried;
    private int scanIn;
    private int domainIn;
    private boolean riding;
    /** Of the stored XP, the points a touching Hoard Crystal fed in: used first, never spilled when the pad is broken. */
    private int hoardXp;
    private int batteryIn;

    public LiftPadBlockEntity(BlockPos pos, BlockState state) {
        super(ModLift.LIFT_PAD_BE.get(), pos, state);
    }

    public int storedXp() {
        return storedXp;
    }

    /** Free blocks of column above the pad (as last scanned). */
    public int height() {
        return height;
    }

    /** Whether the column ends at another Lift Pad, which riders are hopped onto. */
    public boolean endsAtPad() {
        return topPad;
    }

    public boolean domainPowered() {
        return domain;
    }

    /** Adds XP points (capped); returns how many were taken. */
    public int store(int points) {
        int took = Math.max(0, Math.min(points, EndOverhaulConfig.liftMaxStoredXp() - storedXp));
        storedXp += took;
        setChanged();
        return took;
    }

    public void setStoredXp(int xp) {
        storedXp = Math.max(0, xp);
        hoardXp = Math.min(hoardXp, storedXp);
        setChanged();
    }

    /** XP a Hoard Crystal fed in (part of {@link #storedXp()}). */
    public int hoardXp() {
        return hoardXp;
    }

    /** What breaking the pad spills as orbs: the XP players fed it, not what a Hoard Crystal did. */
    public int spillableXp() {
        return Math.max(0, storedXp - hoardXp);
    }

    /** Forces the next tick to draw from a touching Hoard Crystal (tests). */
    public void recheckBattery() {
        batteryIn = 0;
    }

    /** A touching Hoard Crystal tops the store up when it runs low (checked every {@code shelfHome.batteryTicks}). */
    private void drawBattery(ServerLevel level, BlockPos pos) {
        if (--batteryIn > 0) return;
        batteryIn = io.github.rowena151.endoverhaul.config.ShelfHomeConfig.batteryTicks();
        int got = io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.feed(level, pos, storedXp, EndOverhaulConfig.liftMaxStoredXp());
        if (got <= 0) return;
        storedXp += got;
        hoardXp += got;
        setChanged();
    }

    /** Which way the pad's column runs (up unless an Upfall Shard turned it). */
    public static Direction facing(BlockState s) {
        return s.hasProperty(LiftPadBlock.FACING) ? s.getValue(LiftPadBlock.FACING) : Direction.UP;
    }

    /** End Rods set on the pad's four sides (round its facing), each pointing away from it. */
    public static int rods(Level level, BlockPos pos) {
        int n = 0;
        Direction f = facing(level.getBlockState(pos));
        for (Direction d : Direction.values()) {
            if (d.getAxis() == f.getAxis()) continue;
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.is(Blocks.END_ROD) && s.getValue(EndRodBlock.FACING) == d) n++;
        }
        return n;
    }

    public static int reach(Level level, BlockPos pos) {
        // The Sky Lift (docs/22): a pad set on Stormglass is no longer held to the End Rod cap.
        if (level.getBlockState(pos.below()).getBlock() instanceof io.github.rowena151.endoverhaul.skylayer.StormglassBlock)
            return io.github.rowena151.endoverhaul.config.SkyConfig.skyLiftReach();
        return LiftMath.reach(EndOverhaulConfig.liftReach(), EndOverhaulConfig.liftReachPerRod(), rods(level, pos), EndOverhaulConfig.liftMaxReach());
    }

    static boolean passable(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !(s.getBlock() instanceof LiftPadBlock) && s.getCollisionShape(level, p).isEmpty();
    }

    /** Scans the column now: its free height and whether it ends at a pad. */
    public void rescan(Level level) {
        int reach = reach(level, worldPosition);
        int blocked = reach + 1;
        boolean pad = false;
        BlockPos.MutableBlockPos p = worldPosition.mutable();
        Direction f = facing(getBlockState());
        for (int i = 1; i <= reach + 1; i++) {
            p.set(worldPosition.relative(f, i));
            if (level.isOutsideBuildHeight(p)) { blocked = i; break; }
            if (level.getBlockState(p).getBlock() instanceof LiftPadBlock) { blocked = i; pad = f == Direction.UP && i <= reach + 1; break; }
            if (!passable(level, p)) { blocked = i; break; }
        }
        int h = LiftMath.height(reach, blocked);
        boolean t = pad && h > 0;
        if (h != height || t != topPad) {
            height = h;
            topPad = t;
            // The client rides the server's column (its own STARTUP config may differ).
            if (!level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, LiftPadBlockEntity be) {
        if (!level.isClientSide && --be.scanIn <= 0) {
            be.rescan(level);
            be.scanIn = 10;
        }
        if (!level.isClientSide) be.drawBattery((ServerLevel) level, pos);
        if (!level.isClientSide) be.updatePower((ServerLevel) level, pos, state);
        // The way down is the lower pad's column, so an unpowered upper pad still lets you drop through.
        if (!level.isClientSide) be.hopDown((ServerLevel) level, pos);
        state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LiftPadBlock) || !state.getValue(LiftPadBlock.POWERED)) return;
        if (level.isClientSide) be.sparkle(level, pos);
        if (be.height <= 0) return;
        Direction f = facing(state);
        double top = pos.getY() + 1 + be.height;
        AABB box = new AABB(pos.relative(f)).minmax(new AABB(pos.relative(f, be.height)));
        List<LivingEntity> in = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator() && !e.isPassenger() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && !(e instanceof Player p && p.getAbilities().flying));
        boolean players = false, aloft = false;
        boolean spent = state.getValue(LiftPadBlock.SINKING);
        for (LivingEntity e : in) {
            if (e instanceof Player) players = true;
            if (!e.onGround()) aloft = true;
            e.resetFallDistance();
            // Hovering in a column touches no block, which vanilla would count as flying (kicked after 4 s).
            if (e instanceof net.minecraft.server.level.ServerPlayer sp && sp.connection != null)
                ((io.github.rowena151.endoverhaul.mixin.ServerGamePacketListenerAccessor) sp.connection).endoverhaul$setAboveGroundTickCount(0);
            boolean mine = level.isClientSide ? e.isControlledByLocalInstance() : !(e instanceof Player);
            // Out of XP mid-ride, the column lets everyone down gently before it goes out.
            boolean crouching = e.isShiftKeyDown() || spent;
            double hover = LiftMath.hoverFeet(top, e.getBbHeight(), 0.05);
            if (mine && f == Direction.UP) carry(e, hover, crouching);
            else if (mine) carryAlong(e, f, pos, be.height, crouching);
            if (!level.isClientSide && f == Direction.UP && be.topPad && !crouching && e.getY() >= hover - 0.35) hop(e, pos.getX() + 0.5, top + 1.0, pos.getZ() + 0.5);
        }
        if (!level.isClientSide) be.riding = aloft;
        // Only players pay: a mob that wanders in rides free rather than draining a pad nobody is using.
        if (!level.isClientSide && players && !be.domain) {
            be.carried++;
            if (LiftMath.drains(be.carried, EndOverhaulConfig.liftDrainTicks()) && be.storedXp > 0) {
                be.storedXp--;
                be.hoardXp = Math.max(0, be.hoardXp - 1);
                be.setChanged();
            }
        }
    }

    /** One tick of lift: ease the vertical speed toward the column's target. */
    public static void carry(LivingEntity e, double hover, boolean crouching) {
        Vec3 v = e.getDeltaMovement();
        double was = e.isNoGravity() ? v.y : LiftMath.undoGravity(v.y, e.getGravity(), 0.98);
        double target = LiftMath.targetSpeed(e.getY(), hover, EndOverhaulConfig.liftRiseSpeed(), EndOverhaulConfig.liftSinkSpeed(),
                EndOverhaulConfig.liftEaseBlocks(), crouching);
        e.setDeltaMovement(v.x, LiftMath.step(was, target, EndOverhaulConfig.liftAcceleration()), v.z);
        e.hasImpulse = true;
    }

    /**
     * One tick of a turned pad's push (Upfall Shard): along its facing at {@code lift.riseSpeed}, easing to a soft stop at
     * the column's end (never a throw). A sideways beam holds you up as it carries you; crouching in it lets you drop out.
     */
    public static void carryAlong(LivingEntity e, Direction f, BlockPos pad, int height, boolean crouching) {
        Vec3 v = e.getDeltaMovement();
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal());
        double half = f.getAxis() == Direction.Axis.Y ? e.getBbHeight() / 2 : e.getBbWidth() / 2;
        double lead = e.position().add(0, e.getBbHeight() / 2, 0).dot(n) + half;
        double end = Vec3.atCenterOf(pad).dot(n) + 0.5 + height;
        double rise = EndOverhaulConfig.liftRiseSpeed(), accel = EndOverhaulConfig.liftAcceleration();
        if (f.getAxis() == Direction.Axis.Y) {
            double sign = f.getAxisDirection().getStep();
            double along = sign * v.y;
            double was = e.isNoGravity() ? along : LiftMath.undoGravity(along, sign * e.getGravity(), 0.98);
            double target = LiftMath.targetSpeed(lead, end - 0.05, rise, EndOverhaulConfig.liftSinkSpeed(), EndOverhaulConfig.liftEaseBlocks(), crouching);
            e.setDeltaMovement(v.x, sign * LiftMath.step(was, target, accel), v.z);
        } else {
            double along = v.dot(n);
            double target = crouching ? 0.0 : LiftMath.targetSpeed(lead, end - 0.05, rise, 0.0, EndOverhaulConfig.liftEaseBlocks(), false);
            Vec3 side = v.subtract(n.scale(along));
            Vec3 out = side.add(n.scale(LiftMath.step(along, target, accel)));
            double vy = crouching || e.isNoGravity() ? out.y : LiftMath.step(LiftMath.undoGravity(v.y, e.getGravity(), 0.98), 0.0, accel);
            e.setDeltaMovement(out.x, vy, out.z);
        }
        e.hasImpulse = true;
    }

    private static boolean coolingDown(LivingEntity e) {
        return e.getPersistentData().getLong(COOLDOWN) > e.level().getGameTime();
    }

    private static void hop(LivingEntity e, double x, double y, double z) {
        if (coolingDown(e)) return;
        if (!e.level().noCollision(e, e.getBoundingBox().move(x - e.getX(), y - e.getY(), z - e.getZ()))) return;
        e.getPersistentData().putLong(COOLDOWN, e.level().getGameTime() + EndOverhaulConfig.liftHopCooldown());
        e.teleportTo(x, y, z);
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.level().playSound(null, x, y, z, ModSounds.CRYSTAL_RING.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.2F);
    }

    /** A crouching player on a pad that a column below ends at drops through it into that column. */
    private void hopDown(ServerLevel level, BlockPos pos) {
        AABB on = new AABB(pos.getX(), pos.getY() + 1, pos.getZ(), pos.getX() + 1, pos.getY() + 1.3, pos.getZ() + 1);
        List<Player> crouchers = level.getEntitiesOfClass(Player.class, on, p -> p.isShiftKeyDown() && !p.isSpectator() && !coolingDown(p));
        if (crouchers.isEmpty()) return;
        BlockPos below = padBelow(level, pos);
        if (below == null) return;
        for (Player p : crouchers) {
            double feet = pos.getY() - p.getBbHeight() - 0.05;
            if (feet < below.getY() + 1) continue;
            hop(p, pos.getX() + 0.5, feet, pos.getZ() + 0.5);
        }
    }

    /** The powered pad whose column ends at this one, or null. */
    public static BlockPos padBelow(Level level, BlockPos pos) {
        int max = EndOverhaulConfig.liftMaxReach() + 1;
        BlockPos.MutableBlockPos p = pos.mutable();
        for (int i = 1; i <= max; i++) {
            p.setY(pos.getY() - i);
            if (level.isOutsideBuildHeight(p)) return null;
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LiftPadBlock) {
                if (!s.getValue(LiftPadBlock.POWERED) || facing(s) != Direction.UP || !(level.getBlockEntity(p) instanceof LiftPadBlockEntity be)) return null;
                be.rescan(level);
                return be.topPad && be.height == i - 1 ? p.immutable() : null;
            }
            if (!passable(level, p)) return null;
        }
        return null;
    }

    private void updatePower(ServerLevel level, BlockPos pos, BlockState state) {
        if (--domainIn <= 0) {
            domain = EndOverhaulConfig.liftDomainPowered() && Domains.livingAt(level, pos.getX() + 0.5, pos.getZ() + 0.5) != null;
            domainIn = 100;
        }
        if (!(state.getBlock() instanceof LiftPadBlock)) return;
        boolean fuel = domain || storedXp > 0;
        boolean sinking = !fuel && state.getValue(LiftPadBlock.POWERED) && riding;
        boolean powered = fuel || sinking;
        if (state.getValue(LiftPadBlock.POWERED) != powered || state.getValue(LiftPadBlock.SINKING) != sinking)
            level.setBlock(pos, state.setValue(LiftPadBlock.POWERED, powered).setValue(LiftPadBlock.SINKING, sinking), 3);
    }

    /** Forces the next tick to re-read the domain (tests, a domain dying). */
    public void recheckDomain() {
        domainIn = 0;
    }

    private void sparkle(Level level, BlockPos pos) {
        if (height <= 0 || level.random.nextDouble() >= EndOverhaulConfig.liftParticleChance()) return;
        Direction f = facing(getBlockState());
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal());
        Vec3 at = Vec3.atCenterOf(pos).add(n.scale(0.5 + level.random.nextDouble() * height))
                .add((level.random.nextDouble() - 0.5) * 0.5 * (1 - Math.abs(n.x)), (level.random.nextDouble() - 0.5) * 0.5 * (1 - Math.abs(n.y)),
                        (level.random.nextDouble() - 0.5) * 0.5 * (1 - Math.abs(n.z)));
        Vec3 drift = n.scale(0.03 + level.random.nextDouble() * 0.04);
        level.addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, drift.x, drift.y, drift.z);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("Height", height);
        tag.putBoolean("TopPad", topPad);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("StoredXp", storedXp);
        tag.putInt("HoardXp", hoardXp);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        storedXp = tag.getInt("StoredXp");
        hoardXp = Math.min(storedXp, tag.getInt("HoardXp"));
        if (tag.contains("Height")) {
            height = tag.getInt("Height");
            topPad = tag.getBoolean("TopPad");
        }
    }
}
