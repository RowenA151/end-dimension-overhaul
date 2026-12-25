package io.github.rowena151.endoverhaul.boneshoals;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.FamilyConfig;
import io.github.rowena151.endoverhaul.config.KnuckleboneConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.family.FamilyGoal;
import io.github.rowena151.endoverhaul.family.Member;
import io.github.rowena151.endoverhaul.fray.Feuds;
import io.github.rowena151.endoverhaul.prey.HoldStillGoal;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Knucklebone (docs/21): a crab of the Bone Shoals that wears a loose bone of the fallen dragon. Walk up and there is only the bone,
 * shut and solid; sneak, or go away, and it puts its eyes out again.
 * <p>
 * It is always after a better house. Offer it a Bone Block or a Skeleton Skull and it moves in, and leaves behind the old one with all it had
 * hoarded in there. Hurt one, and the other bones lying about get up. What it does among its own: {@link CrabCompany}.
 */
public class Knucklebone extends PathfinderMob implements SafeGeoEntity, Member {
    public static final String MODEL = "knucklebone";
    public static final ResourceKey<LootTable> HOARD = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("gameplay/knucklebone_hoard"));

    /** What it wears, and what that is once it has left it. */
    public enum House {
        KNUCKLE, BLOCK, SKULL;

        private static final House[] ALL = values();

        static House of(int i) {
            return ALL[Math.floorMod(i, ALL.length)];
        }

        /** The house an item makes, or null. */
        @Nullable
        public static House from(ItemStack s) {
            return s.is(Items.BONE_BLOCK) ? BLOCK : s.is(Items.SKELETON_SKULL) ? SKULL : null;
        }

        /** What somebody gave it, to be had back; a knuckle falls to bits. */
        ItemStack left() {
            return this == BLOCK ? new ItemStack(Items.BONE_BLOCK) : this == SKULL ? new ItemStack(Items.SKELETON_SKULL) : ItemStack.EMPTY;
        }
    }

    private static final EntityDataAccessor<Byte> HOUSE = SynchedEntityData.defineId(Knucklebone.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> SHUT = SynchedEntityData.defineId(Knucklebone.class, EntityDataSerializers.BOOLEAN);
    /** Away from the bones it hoards what the place has: the first of these biomes it is in, or the End's own. */
    public static ResourceKey<LootTable> hoardOf(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        for (String place : new String[] {"sky", "sea", "nether", "overworld"})
            if (biome.is(net.minecraft.tags.TagKey.create(Registries.BIOME, EndOverhaul.id("knucklebone_hoards_" + place))))
                return ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("gameplay/knucklebone_hoard_" + place));
        return HOARD;
    }

    /** The hoard in its house now, settled when it was full; null until then, or for one that came with its house. */
    @Nullable
    private ResourceKey<LootTable> hoard;

    /** It has lived where it is now, so its hoard is of that place. */
    void settle() {
        hoard = hoardOf(level().getBiome(blockPosition()));
    }

    /** Whether it has a hoard worth moving house over. */
    private static final EntityDataAccessor<Boolean> READY = SynchedEntityData.defineId(Knucklebone.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MOVING = SynchedEntityData.defineId(Knucklebone.class, EntityDataSerializers.BOOLEAN);

    /** Ticks the {@code move}, {@code come_out} and {@code death} clips last, and when in the first the old house gives way to the new. */
    public static final int MOVE_TICKS = 80, SWAP_AT = 36;
    private static final int HIDE_TICKS = 12, OUT_TICKS = 32, DEATH_TICKS = 40;

    private static final int MEASURE_EVERY = 400;
    private int shutLeft, angerLeft, hoardWait, moveLeft, measureAt, shutAt = -100;
    /** Until when it is still getting its legs out, and does nothing else. */
    private int outUntil;
    private House next = House.BLOCK;
    @Nullable
    private UUID giver;
    private final CrabCompany company = new CrabCompany(this);
    private final BoneTricks tricks = new BoneTricks(this);

    public Knucklebone(EntityType<? extends Knucklebone> type, Level level) {
        super(type, level);
        xpReward = KnuckleboneConfig.xp();
        if (!level.isClientSide) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(KnuckleboneConfig.health());
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(KnuckleboneConfig.movementSpeed());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(KnuckleboneConfig.attackDamage());
            setHealth(getMaxHealth());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(HOUSE, (byte) 0);
        b.define(SHUT, false);
        b.define(READY, true);
        b.define(MOVING, false);
        b.define(BABY, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new HoldStillGoal(this, () -> !free()));
        goalSelector.addGoal(1, new SwingGoal(this, 1.5, Swing.of(MobCombatConfig.KNUCKLEBONE_PINCH, "pinch_windup", "pinch", "pinch_miss", 3, ModSounds.KNUCKLEBONE_WINDUP, ModSounds.KNUCKLEBONE_PINCH)) {
            @Override
            protected boolean maySwing() {
                return free();
            }
        });
        goalSelector.addGoal(2, new TemptGoal(this, 0.8, s -> ready() && !shut() && House.from(s) != null, false) {
            @Override
            public void tick() {
                super.tick();
                // up to what is held out: it takes its measure (alive/antic/WaterAntics)
                if (player == null || tickCount < measureAt || distanceToSqr(player) > 6.25 || !MobLifeConfig.enabled()) return;
                measureAt = tickCount + MEASURE_EVERY;
                Antics.play(Knucklebone.this, "treat_measure", 68);
            }
        });
        goalSelector.addGoal(2, new FamilyGoal(this, 0.9));
        goalSelector.addGoal(3, new CrabCompany.Keep(this));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    /** Right up to a place: the usual way ends a block short of it, and for one this small that is too far off to begin anything there. */
    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(net.minecraft.world.level.Level level) {
        return new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(this, level) {
            @Override
            public boolean moveTo(double x, double y, double z, double speed) {
                return moveTo(createPath(x, y, z, 0), speed);
            }
        };
    }

    // ---- young ones ----

    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(Knucklebone.class, EntityDataSerializers.BOOLEAN);
    /** What two of them are fed to have a young one. */
    public static final TagKey<Item> BREEDS_ON = TagKey.create(Registries.ITEM, EndOverhaul.id("knucklebone_breeding_food"));
    private final Family family = new Family(this, BABY, BREEDS_ON);

    @Override
    public Family family() {
        return family;
    }

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean young) {
        family.setBaby(young);
        if (young) setHouse(House.KNUCKLE); // too small for anything else
    }

    @Override
    public boolean courts() {
        return free() && getTarget() == null && !company.trading();
    }

    @Override
    public String unwilling() {
        return company.trading() || moving() || getTarget() != null ? "busy" : shut() ? "shut" : "coming";
    }

    @Override
    public void declines() {
        if (courts()) triggerAnim(Anims.ACTION, "clack");
        else if (shut()) playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.5F, 0.7F); // from in there
    }

    /** Shut in, it smells food held out to it and looks out, unless something else frightens it. */
    private boolean smellsFood() {
        if (!shut() || shutLeft <= 1 || shutFor() < HIDE_TICKS || !family.hungry() || tricks.at() != null || company.spying() || Charging.busy(this) || Encounters.busy(this)) return false;
        int r = FamilyConfig.temptRange();
        return r > 0 && level().getNearestPlayer(getX(), getY(), getZ(), r, e -> e instanceof Player p && p.isAlive() && !p.isSpectator() && family.offered(p)) != null
                && Minds.terrorOver(this) == null;
    }

    // ---------------------------------------------------------------- state
    public House house() {
        return House.of(entityData.get(HOUSE));
    }

    public void setHouse(House h) {
        entityData.set(HOUSE, (byte) h.ordinal());
    }

    /** Shut in its house: a bone like any other. */
    public boolean shut() {
        return entityData.get(SHUT);
    }

    public boolean ready() {
        return entityData.get(READY) && !isBaby(); // a young one fills its first house
    }

    public boolean moving() {
        return entityData.get(MOVING);
    }

    public CrabCompany company() {
        return company;
    }

    public BoneTricks tricks() {
        return tricks;
    }

    /** Whether somebody near holds out a house it would take. */
    boolean tempted() {
        return family.busy() || ready() && level().getNearestPlayer(getX(), getY(), getZ(), 10, e -> e instanceof Player p && !p.isSpectator()
                && (House.from(p.getMainHandItem()) != null || House.from(p.getOffhandItem()) != null)) != null;
    }

    /** Out of its house and off to another's: as when it moves, nothing else gets a hold of it. */
    void tradeBegins(String clip) {
        entityData.set(MOVING, true);
        getNavigation().stop();
        triggerAnim(Anims.ACTION, clip);
        playSound(ModSounds.KNUCKLEBONE_HIDE.get(), 0.6F, 0.85F); // the house let down
    }

    /** Backed into the other's house. From here each is shut in its own again: they look alike, and nothing of either shows. */
    void drawnIn() {
        entityData.set(SHUT, true);
        shutLeft = Math.max(shutLeft, CrabCompany.TRADE_TICKS - CrabCompany.DRAWN_IN_AT + 14);
        playSound(ModSounds.KNUCKLEBONE_HIDE.get(), 0.7F, getVoicePitch());
    }

    /** Over, or cut short by the other's end: shut in either way. */
    void tradeOver() {
        if (moveLeft == 0) entityData.set(MOVING, false);
        if (!isAlive()) return;
        stopTriggeredAnim(Anims.ACTION, "trade_first");
        stopTriggeredAnim(Anims.ACTION, "trade_second");
        entityData.set(SHUT, true);
        shutLeft = Math.max(shutLeft, 14);
    }

    /** Out on its legs with nothing in hand. */
    public boolean free() {
        return !shut() && !moving() && tickCount >= outUntil;
    }

    /** Shuts itself in for {@code ticks} at least. Public for tests. */
    public void hide(int ticks) {
        shutLeft = Math.max(shutLeft, ticks);
        if (shut() || moving()) return;
        entityData.set(SHUT, true);
        shutAt = tickCount;
        getNavigation().stop();
        playSound(ModSounds.KNUCKLEBONE_HIDE.get(), 0.9F, getVoicePitch());
    }

    /** Ticks since it last shut itself in. */
    public int shutFor() {
        return tickCount - shutAt;
    }

    /** Nothing keeps it in any more, as far as it can see. */
    void lookOut() {
        if (!frightened()) shutLeft = 1;
    }

    private void comeOut() {
        shutLeft = 0;
        if (!shut()) return;
        entityData.set(SHUT, false);
        outUntil = tickCount + OUT_TICKS;
        playSound(ModSounds.KNUCKLEBONE_OUT.get(), 0.7F, getVoicePitch());
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && target != getTarget()) angerLeft = Math.max(angerLeft, KnuckleboneConfig.angerTicks()); // whoever set it on somebody
        super.setTarget(target);
    }

    /** Comes for {@code who}, knocking on its own house to wake the rest. */
    private void rouse(LivingEntity who) {
        if (moving() || isBaby() || !canAttack(who)) return;
        angerLeft = KnuckleboneConfig.angerTicks();
        boolean fighting = getTarget() != null;
        setTarget(who);
        if (fighting) return;
        comeOut();
        triggerAnim(Anims.ACTION, "clack");
        playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 1.0F, getVoicePitch());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        family.tick();
        if (hoardWait > 0 && --hoardWait == 0) {
            entityData.set(READY, true);
            settle(); // where it filled up counts, not where it is asked for it
        }
        if (moveLeft > 0) {
            moveHouse();
            return;
        }
        company.tick((ServerLevel) level());
        tricks.tick();
        if (company.trading()) return;
        if (getTarget() != null && (--angerLeft <= 0 || !canAttack(getTarget()))) setTarget(null);
        if (getTarget() != null) {
            comeOut();
            return;
        }
        if (tickCount % 5 == 0 && !company.startled() && frightened()) hide(KnuckleboneConfig.shutTicks());
        else {
            if (tickCount % 5 == 0 && smellsFood()) lookOut();
            if (shutLeft > 0 && --shutLeft == 0) comeOut();
        }
    }

    /** A player near who neither sneaks nor holds out a house, or a Seam Crawler, that would have it out of there. */
    private boolean frightened() {
        int seam = KnuckleboneConfig.seamRange();
        if (seam > 0 && !level().getEntitiesOfClass(SeamCrawler.class, getBoundingBox().inflate(seam), c -> c.isAlive() && c.getType() == ModCaves.SEAM_CRAWLER.get()).isEmpty()) return true;
        int r = KnuckleboneConfig.shyRange();
        if (r <= 0) return false;
        for (Player p : level().players())
            if (p.distanceToSqr(this) < r * r && !p.isDiscrete() && !Charging.trusts(this, p) && !family.offered(p) && EntitySelector.NO_SPECTATORS.test(p) && !(ready() && (House.from(p.getMainHandItem()) != null || House.from(p.getOffhandItem()) != null))) return true;
        return false;
    }

    // ---------------------------------------------------------------- moving house
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        InteractionResult fed = family.interact(player, hand, ModSounds.KNUCKLEBONE_AMBIENT.get());
        if (fed != null) return fed;
        House h = House.from(held);
        if (h == null || isBaby()) return super.mobInteract(player, hand);
        if (!ready() || moving() || getTarget() != null || !isAlive()) return InteractionResult.CONSUME; // nor is the block set down against it
        if (!level().isClientSide) {
            held.consume(1, player);
            startMoving(h, player);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Sets about moving into {@code h}. Public for tests. */
    public void startMoving(House h, @Nullable Player from) {
        next = h;
        giver = from == null ? null : from.getUUID();
        shutLeft = 0;
        entityData.set(SHUT, false);
        entityData.set(MOVING, true);
        moveLeft = MOVE_TICKS;
        getNavigation().stop();
        setPersistenceRequired();
        triggerAnim(Anims.ACTION, "move");
        playSound(ModSounds.KNUCKLEBONE_MOVE.get(), 1.0F, 1.0F);
    }

    private void moveHouse() {
        moveLeft--;
        if (moveLeft == MOVE_TICKS - SWAP_AT) swap((ServerLevel) level());
        if (moveLeft == 0) entityData.set(MOVING, false);
    }

    /** The old house goes to pieces, and what was in it lies there. */
    private void swap(ServerLevel sl) {
        ItemStack old = house().left();
        BlockState dust = dust();
        setHouse(next);
        hoardWait = KnuckleboneConfig.hoardTicks();
        entityData.set(READY, hoardWait <= 0);
        double yaw = Math.toRadians(yBodyRot), x = getX() + Math.sin(yaw) * 0.2, z = getZ() - Math.cos(yaw) * 0.2;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dust), x, getY() + 0.4, z, 45, 0.3, 0.3, 0.3, 0.08);
        if (!old.isEmpty()) spawnAtLocation(old, 0.4F);
        LootTable table = sl.getServer().reloadableRegistries().getLootTable(hoard != null ? hoard : HOARD);
        hoard = null;
        table.getRandomItems(new LootParams.Builder(sl).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT))
                .forEach(s -> spawnAtLocation(s, 0.4F));
        if (giver != null) ModAdvancements.moment(sl.getPlayerByUUID(giver), Moment.KNUCKLEBONE_MOVED);
        giver = null;
    }

    /** What the house it wears now goes to pieces as. */
    protected BlockState dust() {
        return Blocks.BONE_BLOCK.defaultBlockState();
    }

    // ---------------------------------------------------------------- blows
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean solid = shut() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean hit = super.hurt(source, solid ? (float) (amount * KnuckleboneConfig.shutDamage()) : amount);
        if (!hit || level().isClientSide || !(source.getEntity() instanceof LivingEntity who) || who == this) return hit;
        if (Feuds.between(this, who)) { // a quarrel is between two: it doesn't knock for the rest
            if (isAlive() && !moving() && !WindUp.of(this)) triggerAnim(Anims.ACTION, "hurt");
            return true;
        }
        int r = KnuckleboneConfig.rouseRange();
        boolean alone = true;
        if (r > 0)
            for (Knucklebone k : level().getEntitiesOfClass(Knucklebone.class, getBoundingBox().inflate(r), k -> k != this && k.isAlive())) {
                if (who instanceof Knucklebone) break;
                k.rouse(who);
                alone = false;
            }
        if (!isAlive() || moving()) return hit;
        if (!WindUp.of(this)) triggerAnim(Anims.ACTION, "hurt"); // never over the pose that warns of its pinch
        // the one that is hit leaves it to the others, if there are others and it is not in the fight already
        if ((alone || getTarget() != null) && !isBaby()) rouse(who);
        else hide(KnuckleboneConfig.shutTicks());
        return hit;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!shut()) super.knockback(strength, x, z);
    }

    @Override
    public boolean isPushable() {
        return !shut() && !moving() && super.isPushable();
    }

    /** Shut, it is as solid as the bone it looks like. */
    @Override
    public boolean canBeCollidedWith() {
        return shut() && isAlive();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel sl, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(sl, source, byPlayer);
        ItemStack left = moving() && moveLeft > MOVE_TICKS - SWAP_AT ? next.left() : ItemStack.EMPTY; // the new one it had not got into yet
        for (ItemStack s : new ItemStack[] {house().left(), left}) if (!s.isEmpty()) spawnAtLocation(s);
    }

    /** Its death clip plays out before it goes. */
    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- coming and going
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        setHouse(!isBaby() && level.getRandom().nextDouble() < KnuckleboneConfig.boneBlockShare() ? House.BLOCK : House.KNUCKLE);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true; // KnuckleboneSpawner and SkyCrabs choose the place
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !isLeashed() && distance > 128 * 128;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        family.save(tag);
        tag.putByte("House", (byte) house().ordinal());
        tag.putBoolean("Shut", shut());
        tag.putInt("ShutLeft", shutLeft);
        tag.putInt("HoardWait", hoardWait);
        if (hoard != null) tag.putString("Hoard", hoard.location().toString());
        tag.putInt("MoveLeft", moveLeft);
        tag.putByte("Next", (byte) next.ordinal());
        if (giver != null) tag.putUUID("Giver", giver);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        family.load(tag);
        setHouse(House.of(tag.getByte("House")));
        shutLeft = Math.max(tag.getBoolean("Shut") ? 1 : 0, tag.getInt("ShutLeft"));
        entityData.set(SHUT, tag.getBoolean("Shut"));
        hoardWait = Math.max(0, tag.getInt("HoardWait"));
        entityData.set(READY, hoardWait == 0);
        var held = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("Hoard"));
        hoard = tag.contains("Hoard") && held != null ? ResourceKey.create(Registries.LOOT_TABLE, held) : null;
        moveLeft = Math.max(0, tag.getInt("MoveLeft"));
        entityData.set(MOVING, moveLeft > 0);
        next = House.of(tag.getByte("Next"));
        giver = tag.hasUUID("Giver") ? tag.getUUID("Giver") : null;
    }

    // ---------------------------------------------------------------- sounds
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return shut() ? null : ModSounds.KNUCKLEBONE_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 180;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.KNUCKLEBONE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.KNUCKLEBONE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.KNUCKLEBONE_STEP.get(), 0.3F, 1.0F);
    }

    // ---------------------------------------------------------------- animation
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), RUN = Anims.loop(MODEL, "run"), HIDDEN = Anims.loop(MODEL, "hidden"),
            HIDE = RawAnimation.begin().thenPlay(Anims.name(MODEL, "hide")).thenLoop(Anims.name(MODEL, "hidden")), OUT = Anims.hold(MODEL, "come_out"), DEATH = Anims.hold(MODEL, "death");
    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_look", "idle_sift", "idle_drowse", "idle_wipe", "idle_house");
    /** The clips' own speeds, blocks a second (scripts/models/knucklebone_anims.py prints them), and the speed from which it runs. */
    private static final double WALK_BPS = 0.75, RUN_BPS = 1.823, RUNS_FROM = 1.7;
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    /** Client side: when it last shut or opened. One that was so when it came into view makes no show of it. */
    private int turnedAt = -100;

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BABY.equals(key)) refreshDimensions();
        if (SHUT.equals(key) && level().isClientSide && tickCount > 0) turnedAt = tickCount;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 3, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            double speed = Math.hypot(getX() - xo, getZ() - zo) * 20 / getAgeScale();
            RawAnimation a = basePose(speed);
            state.setControllerSpeed(a == WALK ? Anims.gaitFor(speed, WALK_BPS, 0.5F, 2.4F) : a == RUN ? Anims.gaitFor(speed, RUN_BPS, 0.6F, 2.2F) : 1F);
            return state.setAndContinue(a);
        }));
        // what a bone does, and what a crab does
        controllers.add(Anims.manners(this, MODEL, false, (k, clip) -> k.shut() ? clip.startsWith("shut_") || clip.equals("fetch_tug") : !k.moving() && !clip.startsWith("shut_") && !clip.equals("fetch_tug"), java.util.List.of()));
        controllers.add(Anims.fightActions(this, MODEL, "pinch_windup", "pinch", "pinch_miss", "clack", "move", "hurt", "greet", "drum", "visit_start", "trade_first", "trade_second").atOnce("visit_start"));
    }

    private RawAnimation basePose(double speed) {
        if (isDeadOrDying()) return DEATH;
        int since = tickCount - turnedAt;
        if (shut()) return since < HIDE_TICKS ? HIDE : HIDDEN;
        if (since < OUT_TICKS && !moving()) return OUT;
        if (speed <= 0.08) return IDLES.pick(this);
        return speed > RUNS_FROM ? RUN : WALK;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
