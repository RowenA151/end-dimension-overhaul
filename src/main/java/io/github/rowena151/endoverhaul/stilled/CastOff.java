package io.github.rowena151.endoverhaul.stilled;

import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.config.StilledConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Something that fell off one of the Stilled: an iron it was held by, its hod, or the block out of its hands. It drops,
 * lies where it landed for {@code stilled.castOffTicks} and crumbles. Only to look at: nothing to pick up, stand on or
 * hit, and never saved.
 */
public class CastOff extends Entity implements SafeGeoEntity {
    /** What fell; the names are the bones of {@code stilled_irons.geo.json}. */
    public enum Part {
        COLLAR(1.7), HOD(1.2), SHACKLE_LEFT(0.75), SHACKLE_RIGHT(0.75), LOAD(1.0);

        /** How high on it the thing sat, blocks. */
        final double height;

        Part(double height) {
            this.height = height;
        }

        public String bone() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(CastOff.class, EntityDataSerializers.INT);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Ticks it has lain where it landed. */
    private int lain;

    public CastOff(EntityType<? extends CastOff> type, Level level) {
        super(type, level);
    }

    /** Lets {@code part} fall off {@code s}, a little to the side it was on. */
    static void drop(Stilled s, Part part) {
        if (!(s.level() instanceof ServerLevel sl) || StilledConfig.castOffTicks() <= 0) return;
        CastOff c = ModCityFolk.CAST_OFF.get().create(sl);
        if (c == null) return;
        c.entityData.set(PART, part.ordinal());
        Vec3 ahead = Vec3.directionFromRotation(0, s.yBodyRot), left = new Vec3(ahead.z, 0, -ahead.x);
        Vec3 to = switch (part) {
            case COLLAR -> ahead.scale(0.3);
            case HOD -> ahead.scale(-0.45);
            case SHACKLE_LEFT -> left.scale(0.55);
            case SHACKLE_RIGHT -> left.scale(-0.55);
            case LOAD -> ahead.scale(0.75);
        };
        c.moveTo(s.getX() + to.x, s.getY() + part.height, s.getZ() + to.z, s.yBodyRot, 0);
        // one in a wall starts from the middle of whoever wore it
        if (!sl.noBlockCollision(c, c.getBoundingBox())) c.setPos(s.getX(), s.getY() + part.height, s.getZ());
        c.setDeltaMovement(to.scale(0.08).add(0, part == Part.LOAD ? 0 : 0.06, 0));
        sl.addFreshEntity(c);
    }

    public Part part() {
        return Part.values()[Math.floorMod(entityData.get(PART), Part.values().length)];
    }

    /** How far it has settled since it landed, 0 to 1. */
    public float settled(float partial) {
        return lain == 0 ? 0 : Math.min(1, (lain + partial) / 7);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(PART, 0);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(getDeltaMovement().add(0, -0.05, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(onGround() ? 0.5 : 0.98, 0.98, onGround() ? 0.5 : 0.98));
        if (onGround() && lain++ == 0 && !level().isClientSide)
            playSound(part() == Part.LOAD ? ModSounds.STILLED_LAY.get() : ModSounds.STILLED_CHAIN.get(), 1.0F, part() == Part.LOAD ? 0.8F : 0.75F + random.nextFloat() * 0.2F);
        if (!(level() instanceof ServerLevel sl) || tickCount < StilledConfig.castOffTicks() && getY() > sl.getMinBuildHeight() - 32) return;
        var dust = part() == Part.LOAD ? Blocks.PURPUR_BLOCK : Blocks.CHAIN;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust.defaultBlockState()), getX(), getY() + 0.15, getZ(), 12, 0.2, 0.1, 0.2, 0.02);
        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
