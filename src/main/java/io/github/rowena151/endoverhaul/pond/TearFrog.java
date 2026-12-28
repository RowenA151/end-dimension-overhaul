package io.github.rowena151.endoverhaul.pond;

import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The Tear Frog (bestiary sphere 2): a frog that came through a portal long ago and took to the void-tear pools. It is
 * a vanilla frog in brain (hops, croaks, long jumps, tongue) but bulbous in body, with a throat sac and sacs on its
 * back. It eats small Tear Cubes (what one leaves is the cube's to drop, {@link TearCube}: a Void Froglight in the
 * frog's colour) and Endermites, which leave experience ({@code tearPond.endermiteXp}) and now and then an Ender Pearl
 * ({@code smallLife.tearFrogMitePearlChance}); small Void Drifters leave a froglight too.
 * It swims in void tears, breeds on Chorus Fruit straight into a new frog (no frogspawn or tadpoles), and is ethereal:
 * a wild one fades when no one is near; a bred, named or leashed one stays.
 */
public class TearFrog extends Frog implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, io.github.rowena151.endoverhaul.entity.InSight.Kept {

    /** The End has no sky light and frogs want light or grass to spawn; at a tear pool's rim a Tear Frog needs neither. */
    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, MobSpawnType type) {
        return type == MobSpawnType.NATURAL || super.checkSpawnRules(level, type);
    }

    /** The three colours, by where a frog hatched: the Chorus Grove, the Void Kelp Forest, everywhere else. */
    public enum Colour {
        VIOLET, TEAL, PALE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Block froglight() {
            return switch (this) {
                case VIOLET -> ModTearPond.VIOLET_FROGLIGHT.get();
                case TEAL -> ModTearPond.TEAL_FROGLIGHT.get();
                case PALE -> ModTearPond.PALE_FROGLIGHT.get();
            };
        }

        static Colour byId(String id) {
            for (Colour c : values()) if (c.id().equals(id)) return c;
            return PALE;
        }
    }

    public static final ResourceKey<Biome> CHORUS_GROVE = ResourceKey.create(Registries.BIOME, EndOverhaul.id("chorus_grove"));
    public static final ResourceKey<Biome> KELP_FOREST = ResourceKey.create(Registries.BIOME, EndOverhaul.id("void_kelp_forest"));
    private static final EntityDataAccessor<Integer> DATA_COLOUR = SynchedEntityData.defineId(TearFrog.class, EntityDataSerializers.INT);

    public TearFrog(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    /** What a Tear Frog eats beyond the frog-food tag: Endermites and Silverfish (called from the frog's sensor and tongue). */
    public static boolean eatsExtra(net.minecraft.world.entity.LivingEntity frog, net.minecraft.world.entity.LivingEntity target) {
        return frog instanceof TearFrog && target.isAlive() && (target instanceof net.minecraft.world.entity.monster.Endermite
                || target instanceof net.minecraft.world.entity.monster.Silverfish && MobUsesConfig.frogPests());
    }

    /** The tongue's catch: it gulps (an animation); an Endermite it kills leaves experience and sometimes a pearl. */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (!level().isClientSide) {
            triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "eat");
            if (target instanceof net.minecraft.world.entity.monster.Endermite mite && !mite.isAlive() && level() instanceof ServerLevel sl) {
                int xp = EndOverhaulConfig.pondEndermiteXp();
                if (xp > 0) net.minecraft.world.entity.ExperienceOrb.award(sl, mite.position(), xp);
                // Ticket D: a frog by a gate keeps the mites down and gives back some of the travel they fed on.
                if (random.nextDouble() < io.github.rowena151.endoverhaul.config.SmallLifeConfig.tearFrogMitePearlChance())
                    spawnAtLocation(net.minecraft.world.item.Items.ENDER_PEARL);
            } else if (MobUsesConfig.frogPests() && level() instanceof ServerLevel sl && target instanceof net.minecraft.world.entity.LivingEntity eaten && !eaten.isAlive()) {
                if (eaten instanceof net.minecraft.world.entity.monster.Silverfish) {
                    int xp = net.minecraft.util.Mth.floor(MobUsesConfig.frogXp() + random.nextDouble());
                    if (xp > 0) net.minecraft.world.entity.ExperienceOrb.award(sl, eaten.position(), xp);
                } else if (eaten instanceof net.minecraft.world.entity.monster.MagmaCube) eaten.spawnAtLocation(colour().froglight());
            }
        }
        return hit;
    }

    /** A vanilla frog's senses, but tempted by Chorus Fruit instead of slime balls. */
    @Override
    protected Brain.Provider<Frog> brainProvider() {
        return Brain.provider(MEMORY_TYPES, List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY, SensorType.FROG_ATTACKABLES,
                ModTearPond.TEAR_FROG_TEMPTATIONS.get(), SensorType.IS_IN_WATER));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOUR, Colour.PALE.ordinal());
    }

    public Colour colour() {
        int i = entityData.get(DATA_COLOUR);
        return i >= 0 && i < Colour.values().length ? Colour.values()[i] : Colour.PALE;
    }

    public void setColour(Colour c) {
        entityData.set(DATA_COLOUR, c.ordinal());
    }

    public static Colour colourFor(Holder<Biome> biome) {
        if (biome.is(CHORUS_GROVE)) return Colour.VIOLET;
        if (biome.is(KELP_FOREST)) return Colour.TEAL;
        return Colour.PALE;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("colour", colour().id());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("colour")) setColour(Colour.byId(tag.getString("colour")));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, type, data);
        setColour(colourFor(level.getBiome(blockPosition())));
        return out;
    }

    // ---- ethereal: only a frog someone made theirs is kept ----

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !hasCustomName() && !isLeashed() && !io.github.rowena151.endoverhaul.entity.InSight.lately(this);
    }

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || hasCustomName() || isLeashed());
    }

    // ---- the tears ----

    // ---- model (GeckoLib) ----

    private static final String MODEL = "tear_frog";
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.gaitController(this, "base", 5, state -> {
            state.setControllerSpeed(1);
            String a = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this);
            if (a == null) a = basePose();
            if (a == null) return state.setAndContinue(IDLES.pick(this));
            // Hops and strokes play at the speed that keeps the feet planted (clip speeds at controller speed 1).
            double dx = getX() - xo, dz = getZ() - zo, dy = getY() - yo;
            double ground = Math.sqrt(dx * dx + dz * dz) * 20;
            switch (a) {
                case "walk" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, WALK_BPS, 0.6F, 1.8F));
                case "hop_fast" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(ground, HOP_FAST_BPS, 0.7F, 2.0F));
                case "swim" -> state.setControllerSpeed(io.github.rowena151.endoverhaul.anim.Anims.gaitFor(Math.sqrt(dx * dx + dy * dy + dz * dz) * 20, SWIM_BPS, 0.5F, 1.8F));
                default -> { }
            }
            return state.setAndContinue("leap".equals(a) || "death".equals(a) ? io.github.rowena151.endoverhaul.anim.Anims.hold(MODEL, a) : io.github.rowena151.endoverhaul.anim.Anims.loop(MODEL, a));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, MODEL, true));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.actions(this, MODEL, "hurt", "eat", "look", "sac_puff", "land"));
    }

    /** The clips' own speeds at controller speed 1 (scripts/models/tear_frog_anims.py prints the hops'). */
    private static final double WALK_BPS = 0.44, HOP_FAST_BPS = 1.06, SWIM_BPS = 1.2;
    private static final io.github.rowena151.endoverhaul.anim.Anims.Idles IDLES = io.github.rowena151.endoverhaul.anim.Anims.idles(MODEL, "idle", "idle_look", "idle_shift", "idle_settle", "idle_scratch", "idle_yawn", "idle_watch");
    /** Client side: whether it is hopping fast (with hysteresis between the two hops). */
    private boolean hoppingFast;

    /** The frog's own poses (synced): leaping, croaking, its tongue out; else swimming, hopping, or null to sit (idles). */
    private String basePose() {
        if (isDeadOrDying()) return "death";
        return switch (getPose()) {
            case LONG_JUMPING -> "leap";
            case CROAKING -> "croak";
            case USING_TONGUE -> "tongue";
            default -> {
                if (isInWater() || inTears()) yield "swim";
                double ground = Math.hypot(getX() - xo, getZ() - zo) * 20;
                if (ground < 0.05) { // by ground covered alone: a frog pushing at a wall must not hop on the spot
                    hoppingFast = false;
                    yield null;
                }
                hoppingFast = ground > (hoppingFast ? 0.7 : 0.9);
                yield hoppingFast ? "hop_fast" : "walk";
            }
        };
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void actuallyHurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "hurt");
    }

    /** Its death animation (1.3 s, after a 5-tick blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 32 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    public boolean inTears() {
        return isInFluidType(ModFluids.VOID_TEARS_TYPE.get());
    }

    /** Whether it is in tears that fall: it doesn't swim up those, or it would end in the spring in the roof they fall from. */
    private boolean inFall() {
        FluidState tears = level().getFluidState(blockPosition());
        return tears.getFluidType() == ModFluids.VOID_TEARS_TYPE.get() && tears.hasProperty(FlowingFluid.FALLING) && tears.getValue(FlowingFluid.FALLING);
    }

    @Override
    public void jumpInFluid(FluidType type) {
        if (!inFall()) super.jumpInFluid(type);
    }

    /** Swims in void tears as a frog does in water, and rises to the surface rather than sinking, but not up falling ones. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && inTears()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            Vec3 v = getDeltaMovement().scale(0.9);
            if (inFall()) v = v.add(0, -0.03, 0);
            else if (getFluidTypeHeight(ModFluids.VOID_TEARS_TYPE.get()) > 0.3) v = v.add(0, 0.03, 0);
            setDeltaMovement(v);
        } else {
            super.travel(input);
        }
    }

    // ---- breeding: Chorus Fruit, straight to a new frog ----

    /** Fed by a player, it is theirs and stays. */
    @Override
    public void setInLove(@Nullable net.minecraft.world.entity.player.Player player) {
        super.setInLove(player);
        if (player != null) setPersistenceRequired();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.CHORUS_FRUIT) || stack.is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_PODS.get());
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        TearFrog child = ModTearPond.TEAR_FROG.get().create(level);
        if (child != null) {
            Colour c = other instanceof TearFrog f && random.nextBoolean() ? f.colour() : colour();
            child.setColour(c);
            child.setPersistenceRequired(); // bred frogs are kept, like tamed Drifters
        }
        return child;
    }

    /** Animal's breeding (vanilla frogs get pregnant and lay frogspawn instead): the new frog appears beside its parents. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        AgeableMob child = getBreedOffspring(level, mate);
        var event = new net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent(this, mate, child);
        if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event).isCanceled()) {
            setAge(6000);
            mate.setAge(6000);
            resetLove();
            mate.resetLove();
            return;
        }
        child = event.getChild();
        if (child == null) return;
        child.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360.0F, 0.0F);
        finalizeSpawnChildFromBreeding(level, mate, child);
        level.addFreshEntityWithPassengers(child);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        chorus.tick();
        boolean busy = io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(this) != null;
        if (io.github.rowena151.endoverhaul.alive.antic.Antics.at(this) != null || io.github.rowena151.endoverhaul.alive.antic.Pastimes.doing(this) != null) sitStill();
        else if (busy) {
            keepOn();
            getNavigation().setSpeedModifier(1.6); // it hops there: at a mob's usual pace a frog hardly gets anywhere
        }
        if (tickCount < seatedUntil) { // over whatever else it would look at
            setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), seatedYaw, 12));
            yBodyRot = getYRot();
            Vec3 on = getEyePosition().add(Vec3.directionFromRotation(0, seatedYaw).scale(4));
            getLookControl().setLookAt(on.x, on.y, on.z);
        }
        // Down from a long jump: it lands with a thump (the leap clip holds its flight pose until then).
        boolean jumping = getPose() == net.minecraft.world.entity.Pose.LONG_JUMPING;
        if (wasLongJumping && !jumping && onGround() && !isInWater() && !inTears()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, "land");
        wasLongJumping = jumping;
        // Idle moments, sitting still: it looks round, or puffs its back sacs.
        if (!busy && getPose() == net.minecraft.world.entity.Pose.STANDING && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4 && random.nextInt(320) == 0)
            triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, random.nextBoolean() ? "look" : "sac_puff");
        // The frog brain's own love-making only looks for vanilla frogs, so a Tear Frog in love finds its mate here.
        if (isInLove() && (tickCount + getId()) % 5 == 0) seekMate((ServerLevel) level());
    }

    private final io.github.rowena151.endoverhaul.alive.FrogChorus chorus = new io.github.rowena151.endoverhaul.alive.FrogChorus(this);

    /** Its part in the pool's croaking. */
    public io.github.rowena151.endoverhaul.alive.FrogChorus chorus() {
        return chorus;
    }

    /** Croaks when it feels like it: the others answer. Not a sound while somebody is about. */
    @Override
    public void playAmbientSound() {
        if (level().isClientSide || chorus.hushed()) return;
        croak();
        chorus.lead();
    }

    /** One croak, asking for no answer. */
    public void croak() {
        super.playAmbientSound();
    }

    private boolean wasLongJumping;
    private float seatedYaw;
    private int seatedUntil;

    /** It sits looking the way of {@code yaw} for {@code ticks} (alive/WaterMeetings). */
    public void sitFacing(float yaw, int ticks) {
        seatedYaw = yaw;
        seatedUntil = tickCount + ticks;
    }

    /** At something of its own (alive/antic): its brain neither walks it off, nor leaps, nor croaks over it. */
    private void sitStill() {
        keepOn();
        getNavigation().stop();
    }

    /** It is on its way to something of its own: its brain has nowhere else to be, and neither leaps nor croaks. */
    private void keepOn() {
        getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 60);
        if (getPose() == net.minecraft.world.entity.Pose.CROAKING) setPose(net.minecraft.world.entity.Pose.STANDING);
    }

    private void seekMate(ServerLevel level) {
        int r = EndOverhaulConfig.pondBreedRange();
        TearFrog mate = level.getEntitiesOfClass(TearFrog.class, getBoundingBox().inflate(r), this::canMate).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (mate == null) return;
        if (distanceToSqr(mate) < 2.25) {
            spawnChildFromBreeding(level, mate);
            return;
        }
        getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(mate, true));
        getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(mate, false), 1.0F, 1));
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_FROG_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_FROG_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_FROG_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.TEAR_FROG_STEP.get(), 0.15F, 1.0F);
    }
}
