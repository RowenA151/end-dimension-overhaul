package io.github.rowena151.endoverhaul.prey;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Scutter (2026-12-17): a small plated forager of the End Wastes, an isopod the colour of End Stone. It wanders in
 * little groups, stops now and then to nose the dust, and scuttles away from the First, who hunt it, and from
 * a player who neither sneaks nor holds its food. Hurt, it rolls into a ball for a few seconds and takes less damage. It breeds on Chorus Fruit.
 *
 * <p>Fed (ticket D, 2026-12-19): a Scutter that eats Chorus Fruit from a player's hand is fed for {@code smallLife.scutterFedTicks}.
 * It no longer shies from players, noses the ground often, and digs up {@code scutterDigsPerMeal} finds from End Stone ground
 * (loot table {@code gameplay/scutter_forage}) or Breath Moss ({@code gameplay/scutter_forage_moss}), sniffer-style. A fed
 * Scutter that has dug up its meal takes another fruit even while it can't breed. A wild one turns something up only rarely.
 */
public class Scutter extends Animal implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, EndPrey {
    private static final EntityDataAccessor<Boolean> CURLED = SynchedEntityData.defineId(Scutter.class, EntityDataSerializers.BOOLEAN);
    /** Ticks left rolled up (server). */
    private int curl;
    /** Ticks until it may court again (server), so the 2 s love clip is never cut short and restarted. */
    private int loveCooldown;
    /** Ticket D: ticks it stays fed, finds its meal still holds, ticks before its next find (server). */
    private int fedTicks, digsLeft, digCooldown;
    /** The player who last fed it (server): credited when it digs up a find from that meal. */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID feeder;
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> FORAGE_LOOT =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    io.github.rowena151.endoverhaul.EndOverhaul.id("gameplay/scutter_forage"));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> FORAGE_MOSS_LOOT =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    io.github.rowena151.endoverhaul.EndOverhaul.id("gameplay/scutter_forage_moss"));
    /** Worn End Stone (the End Wastes' worn crests, Dec 21): its richest haul, pearls and buds. */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> FORAGE_WORN_LOOT =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    io.github.rowena151.endoverhaul.EndOverhaul.id("gameplay/scutter_forage_worn"));
    /** Ground it digs in: End Stone ground, and the moss it finds a different haul in. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> DIGS_IN =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("scutter_digs_in"));
    /** Ground away from the End, and what it finds there (Rowen 2026-12-22: worth taking somewhere else). The first that fits counts. */
    private record Away(net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> ground, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> finds) {
        static Away of(String what) {
            return new Away(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("scutter_" + what)),
                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("gameplay/scutter_forage_" + what)));
        }
    }

    private static final java.util.List<Away> AWAY = java.util.List.of(Away.of("nether"), Away.of("sand"), Away.of("soil"));
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> MOSS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, io.github.rowena151.endoverhaul.EndOverhaul.id("scutter_moss"));

    public Scutter(EntityType<? extends Scutter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CURLED, false);
    }

    /** Whether {@code p}, who doesn't sneak, scares it: the food in a hand counts for more than its owner. */
    protected boolean shies(Player p) {
        return !p.isHolding(s -> isFood(s) || nibbles(s));
    }

    @Override
    protected void registerGoals() {
        float scare = EndOverhaulConfig.scutterScareRange();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new HoldStillGoal(this, this::curled));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        if (scare > 0) {
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, scare, 1.0, 1.4,
                    e -> fedTicks <= 0 && e instanceof Player p && !p.isDiscrete() && shies(p) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p)));
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, TheFirst.class, scare + 4, 1.0, 1.4));
        }
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, s -> isFood(s) || nibbles(s), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1) { // vanilla's holds no flags: it would walk a sleeping or playing young one along
            {
                setFlags(java.util.EnumSet.of(Goal.Flag.MOVE));
            }

            private boolean idle() {
                var m = io.github.rowena151.endoverhaul.alive.Minds.of(Scutter.this);
                return m == null || m.free() && !m.dozing();
            }

            @Override
            public boolean canUse() {
                return idle() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return idle() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new ForageGoal());
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    // ---- rolling up ----

    public boolean curled() {
        return entityData.get(CURLED);
    }

    /** Rolls up for {@code ticks} (0 unrolls). Public for tests. */
    public void curl(int ticks) {
        curl = Math.max(0, ticks);
        if (curl > 0 && !curled()) {
            getNavigation().stop();
            playSound(ModSounds.SCUTTER_CURL.get(), 0.7F, 1.0F + random.nextFloat() * 0.2F);
        }
        entityData.set(CURLED, curl > 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float a = curled() ? (float) (amount * EndOverhaulConfig.scutterCurlDamage()) : amount;
        boolean hit = super.hurt(source, a);
        if (hit && isAlive() && !level().isClientSide && EndOverhaulConfig.scutterCurlTicks() > 0) curl(EndOverhaulConfig.scutterCurlTicks());
        return hit;
    }

    /** Counts its roll down here, not in the AI step, so it unrolls whatever its goals are doing. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && curl > 0 && --curl == 0) entityData.set(CURLED, false);
        if (!level().isClientSide) {
            if (fedTicks > 0 && --fedTicks == 0) digsLeft = 0;
            if (digCooldown > 0) digCooldown--;
        }
        // In love, it courts now and then (a little dance: animation only).
        if (!level().isClientSide) {
            if (loveCooldown > 0) loveCooldown--;
            else if (isInLove() && !curled() && random.nextInt(EndOverhaulConfig.scutterLoveDanceInterval()) == 0) {
                triggerAnim(Anims.ACTION, "love");
                loveCooldown = EndOverhaulConfig.scutterLoveDanceCooldown();
            }
        }
    }

    @Override
    public boolean huntable() {
        return true;
    }

    /** Stops and noses the dust for two seconds, throwing up a little of the ground under it. */
    private class ForageGoal extends Goal {
        private int ticks;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            int every = hungryForFinds() ? io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterFedForageInterval() : EndOverhaulConfig.scutterForageInterval();
            return !curled() && onGround() && !isBaby() && random.nextInt(every) == 0
                    && !level().getBlockState(blockPosition().below()).isAir();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !curled() && getLastHurtByMob() == null;
        }

        @Override
        public void start() {
            ticks = 40;
            getNavigation().stop();
            triggerAnim(Anims.ACTION, "forage");
        }

        @Override
        public void tick() {
            ticks--;
            if (ticks == 0 && level() instanceof ServerLevel sl) {
                boolean fed = hungryForFinds() && digCooldown <= 0;
                if (fed || random.nextDouble() < io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterWildDigChance()) dig(sl, fed);
            }
            if (ticks % 8 == 4 && level() instanceof ServerLevel sl) {
                BlockState below = level().getBlockState(blockPosition().below());
                if (below.isAir()) return;
                double yaw = Math.toRadians(yBodyRot); // as it is seen: at a stop the body turns after the head, not with getYRot()
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), getX() - Math.sin(yaw) * 0.45, getY() + 0.05,
                        getZ() + Math.cos(yaw) * 0.45, 3, 0.1, 0.02, 0.1, 0.05);
            }
        }
    }

    // ---- fed: finds ----

    /** Fed, with finds left in its meal. */
    public boolean hungryForFinds() {
        return fedTicks > 0 && digsLeft > 0;
    }

    public int fedTicks() {
        return fedTicks;
    }

    public int digsLeft() {
        return digsLeft;
    }

    /** Fed now: a full meal of finds. Public for tests. */
    public void feed() {
        fedTicks = io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterFedTicks();
        digsLeft = fedTicks > 0 ? io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterDigsPerMeal() : 0;
        // digCooldown is kept: a new fruit must not skip the wait between finds (refeeding would otherwise double the rate)
    }

    /** A Vaulter Husk: a lighter meal than Chorus Fruit, and nothing to breed on. */
    public static boolean nibbles(ItemStack stack) {
        return stack.is(io.github.rowena151.endoverhaul.registry.ModVaulters.VAULTER_HUSK.get()) && io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskScutterFedTicks() > 0;
    }

    /** It eats a Vaulter Husk out of {@code player}'s hand: fed for a shorter time, with fewer finds in it. */
    private net.minecraft.world.InteractionResult nibble(Player player, net.minecraft.world.InteractionHand hand, ItemStack held) {
        if (level().isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        ItemStack bite = held.copyWithCount(1);
        usePlayerItem(player, hand, held);
        setPersistenceRequired();
        getNavigation().stop();
        getLookControl().setLookAt(player);
        triggerAnim(Anims.ACTION, "eat");
        fedTicks = Math.max(fedTicks, io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskScutterFedTicks());
        digsLeft = io.github.rowena151.endoverhaul.config.CommonGoodsConfig.huskScutterDigs();
        feeder = player.getUUID();
        if (level() instanceof ServerLevel sl) {
            double yaw = Math.toRadians(yBodyRot); // as it is seen: at a stop the body turns after the head, not with getYRot()
            sl.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, bite), getX() - Math.sin(yaw) * 0.4, getY() + 0.15, getZ() + Math.cos(yaw) * 0.4, 8, 0.08, 0.05, 0.08, 0.04);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 3, 0.25, 0.15, 0.25, 0.0);
        }
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    /** What it finds in {@code ground}: the End's own, or that of another place; null if it doesn't dig there. */
    @Nullable
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> finds(BlockState ground) {
        if (ground.is(DIGS_IN)) return ground.is(MOSS) ? FORAGE_MOSS_LOOT
                : ground.is(io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get()) ? FORAGE_WORN_LOOT : FORAGE_LOOT;
        if (io.github.rowena151.endoverhaul.config.MobUsesConfig.foragesAnywhere()) for (Away a : AWAY) if (ground.is(a.ground)) return a.finds;
        return null;
    }

    /**
     * Digs up one find from the ground under it, if that ground is one it digs in; {@code fed} spends one of its meal.
     * Returns what it dropped (empty if the ground was wrong). Public for tests.
     */
    public java.util.List<ItemStack> dig(ServerLevel level, boolean fed) {
        BlockPos under = blockPosition().below();
        BlockState ground = level.getBlockState(under);
        var finds = finds(ground);
        if (finds == null) {
            // on a carpet or a thin layer it stands in the block above the ground
            under = blockPosition();
            ground = level.getBlockState(under);
            finds = finds(ground);
            if (finds == null) return java.util.List.of();
        }
        var table = level.getServer().reloadableRegistries().getLootTable(finds);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, this)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.GIFT);
        // The Fragment is a config chance, not a loot table weight (smallLife.scutterFragmentChance).
        java.util.List<ItemStack> found = ground.is(DIGS_IN) && level.random.nextDouble() < io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterFragmentChance()
                ? java.util.List.of(new ItemStack(io.github.rowena151.endoverhaul.registry.ModFirst.ARCHITECTURAL_FRAGMENT.get()))
                : table.getRandomItems(params);
        double yaw = Math.toRadians(yBodyRot); // as it is seen: at a stop the body turns after the head, not with getYRot()
        for (ItemStack st : found) {
            var item = new net.minecraft.world.entity.item.ItemEntity(level, getX() - Math.sin(yaw) * 0.5, getY() + 0.3, getZ() + Math.cos(yaw) * 0.5, st);
            item.setDeltaMovement(-Math.sin(yaw) * 0.12, 0.25, Math.cos(yaw) * 0.12);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 12, 0.2, 0.05, 0.2, 0.1);
        playSound(ModSounds.SCUTTER_DIG.get(), 0.6F, 1.0F);
        if (fed) {
            digsLeft = Math.max(0, digsLeft - 1);
            digCooldown = io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterDigCooldown();
            if (feeder != null)
                io.github.rowena151.endoverhaul.ModAdvancements.moment(level.getPlayerByUUID(feeder), io.github.rowena151.endoverhaul.advancement.Moment.SCUTTER_DIG);
        }
        return found;
    }

    // ---- breeding ----

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.CHORUS_FRUIT);
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && level().getEntitiesOfClass(Scutter.class, getBoundingBox().inflate(32)).size() < EndOverhaulConfig.scutterBreedCap();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Scutter child = ModPrey.SCUTTER.get().create(level);
        if (child != null) child.setPersistenceRequired();
        return child;
    }

    /** One a player has fed stays, and is fed (ticket D); a fed one whose meal is dug up eats again even when it can't breed. */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean food = isFood(held);
        if (nibbles(held) && !isBaby() && !curled() && !hungryForFinds()) return nibble(player, hand, held);
        var r = super.mobInteract(player, hand);
        if (food && !r.consumesAction() && !isBaby() && !curled() && !hungryForFinds()
                && io.github.rowena151.endoverhaul.config.SmallLifeConfig.scutterFedTicks() > 0) {
            if (level().isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
            usePlayerItem(player, hand, held);
            r = net.minecraft.world.InteractionResult.CONSUME;
        }
        if (food && r.consumesAction() && !level().isClientSide) {
            setPersistenceRequired();
            triggerAnim(Anims.ACTION, "eat");
            if (!isBaby()) {
                feed();
                feeder = player.getUUID();
                if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 5, 0.25, 0.15, 0.25, 0.0);
            }
        }
        return r;
    }

    // ---- spawning and keeping ----

    /** Placed by {@link PreySpawner}, which keeps to the Wastes: no light rule (the End is dark). */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 128 * 128;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Curl", curl);
        tag.putInt("Fed", fedTicks);
        tag.putInt("Digs", digsLeft);
        tag.putInt("DigCooldown", digCooldown);
        if (feeder != null) tag.putUUID("Feeder", feeder);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        curl = Math.max(0, tag.getInt("Curl"));
        fedTicks = Math.max(0, tag.getInt("Fed"));
        digsLeft = Math.max(0, tag.getInt("Digs"));
        digCooldown = Math.max(0, tag.getInt("DigCooldown"));
        feeder = tag.hasUUID("Feeder") ? tag.getUUID("Feeder") : null;
        entityData.set(CURLED, curl > 0);
    }

    // ---- sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SCUTTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SCUTTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SCUTTER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.SCUTTER_STEP.get(), 0.3F, 1.0F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    // ---- model (GeckoLib) ----

    private static final String MODEL = "scutter";
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk");
    private static final RawAnimation RUN = Anims.loop(MODEL, "run");
    /** Rolling up: curl_in once, then the curled loop (a breath, a rock, a peek now and then). */
    private static final RawAnimation CURL = RawAnimation.begin().thenPlay(Anims.name(MODEL, "curl_in")).thenLoop(Anims.name(MODEL, "curled"));
    private static final RawAnimation CURLED_LOOP = Anims.loop(MODEL, "curled");
    private static final RawAnimation CURLED_ROLL = Anims.loop(MODEL, "curled_roll");
    private static final RawAnimation UNCURL = Anims.hold(MODEL, "uncurl");
    private static final RawAnimation DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_groom", "idle_ripple", "idle_sniff", "idle_itch", "idle_nod", "idle_hark", "idle_lick");
    /** The clips' own speeds at controller speed 1 (scripts/models/scutter_anims.py prints them). */
    private static final double WALK_BPS = 1.15, RUN_BPS = 2.56;
    /** Ticks curl_in and uncurl last (0.5 s and 0.8 s). */
    private static final int CURL_IN_TICKS = 10, UNCURL_TICKS = 16;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Client side: the roll state the animations last saw, when it rolled up, until when it is unrolling, whether it runs, and
     *  whether the curled loop plays on its own (after a tumble, or rolled up when first seen) rather than after curl_in. */
    private boolean wasCurled, running, tumbled;
    private int curledAt, uncurlUntil;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 4, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            // Its legs plant: play the gait at the pace the body covers (a baby is half size).
            double size = isBaby() ? 0.5 : 1, ground = Math.hypot(getX() - xo, getZ() - zo) * 20;
            RawAnimation a = basePose(ground / size);
            state.setControllerSpeed(a == WALK ? Anims.gaitFor(ground, WALK_BPS * size, 0.4F, 2.2F)
                    : a == RUN ? Anims.gaitFor(ground, RUN_BPS * size, 0.6F, 1.8F) : 1F);
            return state.setAndContinue(a != null ? a : IDLES.pick(this));
        }));
        controllers.add(Anims.moods(this, MODEL, false, Scutter::curled));
        controllers.add(Anims.actions(this, MODEL, "forage", "eat", "love", "hurt"));
    }

    /** The base clip now, or null for one of its idles (client side; speed in blocks/s, scaled to an adult). */
    private RawAnimation basePose(double speed) {
        if (isDeadOrDying()) return DEATH;
        if (curled()) {
            if (!wasCurled) {
                wasCurled = true;
                tumbled = tickCount < 5; // seen already rolled up: straight to the loop, no curl_in
                curledAt = tickCount < 5 ? -CURL_IN_TICKS : tickCount; // already rolled up when it came into view
            }
            if (tickCount - curledAt < CURL_IN_TICKS) return CURL;
            if (speed > 0.4) { // knocked about, the ball tumbles
                tumbled = true;
                return CURLED_ROLL;
            }
            // CURL already runs on into the curled loop: swapping to CURLED_LOOP would restart it, so only after a tumble.
            return tumbled ? CURLED_LOOP : CURL;
        }
        if (wasCurled) {
            wasCurled = false;
            uncurlUntil = tickCount + UNCURL_TICKS;
        }
        if (tickCount < uncurlUntil) return UNCURL;
        if (speed <= 0.08) {
            running = false;
            return null;
        }
        running = speed > (running ? 1.6 : 2.0);
        return running ? RUN : WALK;
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F) triggerAnim(Anims.ACTION, "hurt");
    }

    /** Its death animation (1.2 s, after a 4-tick blend) plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= 28 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
