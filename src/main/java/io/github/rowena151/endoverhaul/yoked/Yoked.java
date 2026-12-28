package io.github.rowena151.endoverhaul.yoked;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.GaitController;
import io.github.rowena151.endoverhaul.city.CityKin;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.SwingGoal;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.config.YokedConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Yoked (docs/12): Enderman-kin that hauled the End Cities' purpur up from below until they went down on all fours and
 * stayed there. The bone of its shoulders has grown into a yoke. That it cannot put down, but the irons are only iron.
 * <p>
 * Break them with a pickaxe and it lets the dragons' load slide off its back and carries yours. Give it what you hold; ask
 * for a stack back. It goes where you go and picks up what you drop of the kinds it already has. Tell it to kneel
 * beside a chest and it puts everything away.
 * <p>
 * Struck while it is in its irons, it swings its load at whoever did it, or stamps and throws them back, as far as its
 * chain lets it. Badly hurt it draws itself in under its load instead. One that is free never fights, whoever strikes it.
 */
public class Yoked extends CityKin {
    public static final String MODEL = "yoked";
    /** What it empties its load into when it kneels beside it. */
    public static final TagKey<Block> UNLOADS_INTO = TagKey.create(Registries.BLOCK, EndOverhaul.id("yoked_unloads_into"));
    /** Sacks on its back when it can carry no more. */
    public static final int SACKS = 3;

    /** Whether the irons are still on it, and whether the purpur is. */
    private static final EntityDataAccessor<Boolean> IRONS = SynchedEntityData.defineId(Yoked.class, EntityDataSerializers.BOOLEAN), LOADED = SynchedEntityData.defineId(Yoked.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> KNEELING = SynchedEntityData.defineId(Yoked.class, EntityDataSerializers.BOOLEAN), HUNKERED = SynchedEntityData.defineId(Yoked.class, EntityDataSerializers.BOOLEAN);
    /** Stacks it carries for its friend. */
    private static final EntityDataAccessor<Integer> CARRIED = SynchedEntityData.defineId(Yoked.class, EntityDataSerializers.INT);

    private static final Anims.Idles IDLES = Anims.idles(MODEL, "idle", "idle_hitch", "idle_nod", "idle_strain", "idle_shift", "idle_chafe"), FREE_IDLES = Anims.idles(MODEL, "free_idle", "free_scent", "free_shake", "free_stretch", "free_heed", "free_cud", "free_itch");
    private static final RawAnimation WALK = Anims.loop(MODEL, "walk"), FREE_WALK = Anims.loop(MODEL, "free_walk"), TROT = Anims.loop(MODEL, "trot"), KNEEL = Anims.loop(MODEL, "kneel"),
            HUNKER = Anims.loop(MODEL, "hunker"), DEATH = Anims.hold(MODEL, "death");
    /** Blocks a second its clips' feet are planted at (yoked_anims.py prints them), and the speed from which it trots. */
    private static final double WALK_SPEED = 0.668, TROT_SPEED = 3.603, TROTS_FROM = 1.6;
    /** Paces, times its movement speed: hauling, beside someone walking, and catching up. */
    private static final double HAULING = 0.36, ANGRY = 0.5, STEADY = 0.9, HURRY = 1.15;
    /** Ticks of the {@code freed} clip, and when in it the irons and the load lie on the ground. */
    private static final int FREED_TICKS = 120, IRONS_DOWN = 35, LOAD_DOWN = 51, DEATH_TICKS = 52;
    /** Ticks between two strokes at its irons that count. */
    private static final int STRIKE_GAP = 8;
    private static final String STAMP = "stamp";
    /** Blocks past its chain at which its load still finds someone. */
    private static final double CHAIN_GIVES = 2.5;

    private final SimpleContainer pack = new SimpleContainer(YokedConfig.packSlots());
    private int struck, strikeWait, hunkerLeft;
    /** Ticks for which it is still angry with its target. */
    private int angerLeft;

    public Yoked(EntityType<? extends Yoked> type, Level level) {
        super(type, level);
        xpReward = YokedConfig.xp();
        pack.addListener(c -> entityData.set(CARRIED, stacks()));
        if (!level.isClientSide) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(YokedConfig.health());
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(YokedConfig.movementSpeed());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(YokedConfig.attackDamage());
            getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(YokedConfig.attackKnockback());
            setHealth(getMaxHealth());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.MOVEMENT_SPEED, 0.35).add(Attributes.FOLLOW_RANGE, 40.0).add(Attributes.ATTACK_DAMAGE, 8.0).add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(IRONS, true);
        b.define(LOADED, true);
        b.define(KNEELING, false);
        b.define(HUNKERED, false);
        b.define(CARRIED, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandGoal(() -> openedLeft > 0, false));
        goalSelector.addGoal(2, new StandGoal(this::isHunkered, false));
        goalSelector.addGoal(3, new AnswerGoal());
        goalSelector.addGoal(3, new StandGoal(this::isKneeling, true));
        goalSelector.addGoal(4, new StandGoal(() -> company().holding(), false));
        goalSelector.addGoal(5, new FollowGoal());
        goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, HAULING));
        goalSelector.addGoal(7, new RandomStrollGoal(this, HAULING, 160));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- state
    public boolean hasIrons() {
        return entityData.get(IRONS);
    }

    public boolean isLoaded() {
        return entityData.get(LOADED);
    }

    public boolean isKneeling() {
        return entityData.get(KNEELING);
    }

    public boolean isHunkered() {
        return entityData.get(HUNKERED);
    }

    @Override
    public boolean calm() {
        return getTarget() == null && !isHunkered() && openedLeft <= 0 && !leftBehind();
    }

    @Override
    public String waiting() {
        return isKneeling() ? "kneel" : null;
    }

    @Override
    public SoundEvent cringeSound() {
        return ModSounds.YOKED_HUNKER.get();
    }

    /** Stacks it carries for its friend. */
    public int carried() {
        return entityData.get(CARRIED);
    }

    /** Sacks to show for them. */
    public int sacks() {
        return Mth.clamp(Mth.positiveCeilDiv(SACKS * carried(), YokedConfig.packSlots()), 0, SACKS);
    }

    @Override
    public void setOpen() {
        super.setOpen();
        entityData.set(IRONS, false);
        entityData.set(LOADED, false);
    }

    @Override
    protected void onOpened() {
        hunkerLeft = 0;
        entityData.set(HUNKERED, false);
        setTarget(null); // whatever was between you is over
        playAction("freed");
        playSound(ModSounds.YOKED_FREED.get(), 1.8F, 1.0F);
    }

    @Override
    protected int chainLength() {
        return YokedConfig.chainLength();
    }

    @Override
    protected int checkTicks() {
        return YokedConfig.checkTicks();
    }

    @Override
    protected int healTicks() {
        return YokedConfig.healTicks();
    }

    @Override
    protected int openedTicks() {
        return FREED_TICKS;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    @Override
    protected SoundEvent blinkSound() {
        return ModSounds.YOKED_BLINK.get();
    }

    // ---------------------------------------------------------------- hands
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || held.is(Items.LEAD) || openedLeft > 0) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.CONSUME;
        if (!isOpen()) {
            if (held.is(ItemTags.PICKAXES)) strike(player, held);
            else player.displayClientMessage(Component.translatable("message.endoverhaul.yoked.irons"), true);
            return InteractionResult.SUCCESS;
        }
        if (friend == null) {
            friend = player.getUUID();
            playAction("stow");
            playSound(ModSounds.YOKED_FREE.get(), 1.2F, getVoicePitch());
        } else if (!friend.equals(player.getUUID())) return InteractionResult.PASS;
        else if (!held.isEmpty()) stow(player, held);
        else if (player.isSecondaryUseActive()) handBack(player);
        else kneel(!isKneeling());
        return InteractionResult.SUCCESS;
    }

    /** A pickaxe on its irons: the last stroke breaks them. */
    private void strike(Player by, ItemStack pickaxe) {
        if (strikeWait > 0) return;
        strikeWait = STRIKE_GAP;
        pickaxe.hurtAndBreak(1, by, LivingEntity.getSlotForHand(InteractionHand.MAIN_HAND));
        by.swing(InteractionHand.MAIN_HAND, true);
        if (level() instanceof ServerLevel sl) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()), getX(), getY() + 0.4, getZ(), 14, 0.7, 0.2, 0.7, 0.1);
        if (++struck >= YokedConfig.strikes()) {
            open(by);
            return;
        }
        playAction("hurt"); // it flinches at the noise; nothing touches it
        playSound(ModSounds.YOKED_IRONS.get(), 1.2F, 0.95F + 0.1F * struck);
    }

    private void stow(Player from, ItemStack held) {
        int before = held.getCount();
        ItemStack left = pack.addItem(held);
        if (left.getCount() == before) {
            from.displayClientMessage(Component.translatable("message.endoverhaul.yoked.full"), true);
            return;
        }
        held.setCount(left.getCount());
        playAction(isKneeling() ? "kneel_stow" : "stow");
        playSound(ModSounds.YOKED_STOW.get(), 0.9F, 0.95F + 0.1F * random.nextFloat());
    }

    /** A stack off its back, back into its friend's hand. */
    private void handBack(Player to) {
        for (int i = pack.getContainerSize() - 1; i >= 0; i--) {
            ItemStack s = pack.removeItemNoUpdate(i);
            if (s.isEmpty()) continue;
            pack.setChanged();
            ItemHandlerHelper.giveItemToPlayer(to, s, to.getInventory().selected);
            playAction(isKneeling() ? "kneel_tip" : "tip");
            playSound(ModSounds.YOKED_TIP.get(), 0.9F, 0.95F + 0.1F * random.nextFloat());
            return;
        }
        to.displayClientMessage(Component.translatable("message.endoverhaul.yoked.empty"), true);
    }

    private void kneel(boolean down) {
        entityData.set(KNEELING, down);
        getNavigation().stop();
        playSound(ModSounds.YOKED_KNEEL.get(), 1.0F, getVoicePitch());
    }

    // ---------------------------------------------------------------- ticking
    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (strikeWait > 0) strikeWait--;
        if (hunkerLeft > 0 && --hunkerLeft == 0) entityData.set(HUNKERED, false);
        LivingEntity foe = getTarget();
        if (foe != null && (--angerLeft <= 0 || isHunkered() || !foe.isAlive() || foe.isRemoved() || foe.level() != sl || !canAttack(foe))) setTarget(null);
        if (openedLeft > 0) {
            if (openedLeft == FREED_TICKS - IRONS_DOWN) entityData.set(IRONS, false);
            if (openedLeft == FREED_TICKS - LOAD_DOWN) dropLoad(sl);
            return;
        }
        if (isOpen() && isLoaded()) dropLoad(sl); // the world was closed while its irons came off
        if (friend == null || isHunkered()) return;
        if (isKneeling()) {
            if (tickCount % YokedConfig.unloadTicks() == 0) unload(sl);
        } else if (tickCount % 10 == 0) gather();
    }

    /** What the dragons had on its back, on the ground at its left side. */
    private void dropLoad(ServerLevel sl) {
        if (!isLoaded()) return;
        entityData.set(LOADED, false);
        double a = (yBodyRot + 180) * Mth.DEG_TO_RAD, x = getX() - Mth.cos((float) a) * 1.3, z = getZ() - Mth.sin((float) a) * 1.3;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PURPUR_BLOCK.defaultBlockState()), x, getY() + 0.5, z, 60, 0.5, 0.4, 0.5, 0.1);
        for (int left = YokedConfig.loadDrops(); left > 0; left -= 8) {
            ItemEntity e = new ItemEntity(sl, x, getY() + 0.5, z, new ItemStack(Blocks.PURPUR_BLOCK, Math.min(8, left)));
            e.setDefaultPickUpDelay();
            sl.addFreshEntity(e);
        }
    }

    /** Dropped things of a kind it already has. */
    private void gather() {
        double r = YokedConfig.gatherRange();
        if (r <= 0 || pack.isEmpty()) return;
        for (ItemEntity e : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(r, 1, r), e -> e.isAlive() && !e.hasPickUpDelay()
                && (e.getTarget() == null || e.getTarget().equals(friend())) /* no one else's share of a find */)) {
            ItemStack s = e.getItem();
            if (!pack.hasAnyMatching(o -> ItemStack.isSameItemSameComponents(o, s))) continue;
            int before = s.getCount();
            ItemStack left = pack.addItem(s.copy());
            if (left.getCount() == before) continue;
            take(e, before - left.getCount());
            if (left.isEmpty()) e.discard();
            else e.setItem(left);
            playSound(ModSounds.YOKED_STOW.get(), 0.6F, 1.0F + 0.1F * random.nextFloat());
            return; // one at a time
        }
    }

    /** One stack from its back into a chest beside it. */
    private void unload(ServerLevel sl) {
        int r = YokedConfig.unloadRange();
        if (r <= 0 || pack.isEmpty()) return;
        var reach = getBoundingBox().inflate(r);
        BlockPos lo = BlockPos.containing(reach.minX, getY() - 1, reach.minZ), hi = BlockPos.containing(reach.maxX, getY() + 2, reach.maxZ);
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
            if (!sl.getBlockState(p).is(UNLOADS_INTO)) continue;
            IItemHandler into = sl.getCapability(Capabilities.ItemHandler.BLOCK, p, Direction.UP);
            if (into == null) continue;
            for (int i = 0; i < pack.getContainerSize(); i++) {
                ItemStack s = pack.getItem(i);
                if (s.isEmpty()) continue;
                ItemStack left = ItemHandlerHelper.insertItemStacked(into, s.copy(), false);
                if (left.getCount() == s.getCount()) continue; // no room for this kind
                pack.setItem(i, left);
                getLookControl().setLookAt(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
                playAction("kneel_tip");
                playSound(ModSounds.YOKED_TIP.get(), 0.8F, 0.95F + 0.1F * random.nextFloat());
                return;
            }
        }
    }

    private int stacks() {
        int n = 0;
        for (int i = 0; i < pack.getContainerSize(); i++) if (!pack.getItem(i).isEmpty()) n++;
        return n;
    }

    /** What it carries (its slots, in the order it was given them). */
    public SimpleContainer pack() {
        return pack;
    }

    /** At its friend's heels: three or four blocks behind, no closer. */
    private final class FollowGoal extends Goal {
        private static final double NEAR = 3.4, FAR = 5.0;
        private Player p;
        @Nullable
        private BlockPos going;
        private int time;

        FollowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            p = isOpen() && !isLeashed() && !isPassenger() ? friendHere() : null;
            return p != null && distanceTo(p) > FAR;
        }

        @Override
        public boolean canContinueToUse() {
            return p != null && !p.isRemoved() && p == friendHere() && !isLeashed() && distanceTo(p) > NEAR;
        }

        @Override
        public void start() {
            time = 0;
            going = null;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            p = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            double d = distanceTo(p);
            getLookControl().setLookAt(p, 20F, 30F);
            int blink = YokedConfig.blinkRange();
            if (blink > 0 && d > blink && time % 10 == 0 && p.onGround() && blinkTo(p)) return;
            double pace = d > 8 || p.isSprinting() ? HURRY : STEADY;
            // A new path starts from the middle of the block it is on, a step back: only when its friend has moved on.
            if (time++ % 5 != 0) return;
            BlockPos to = p.blockPosition();
            if (going == null || getNavigation().isDone() || going.distSqr(to) > 4) {
                getNavigation().moveTo(p, pace);
                going = to;
            } else getNavigation().setSpeedModifier(pace);
        }
    }

    // ---------------------------------------------------------------- blows
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean covered = isHunkered() && !source.is(DamageTypeTags.BYPASSES_ARMOR);
        boolean hit = super.hurt(source, covered ? amount * (float) YokedConfig.hunkerDamage() : amount);
        if (hit && isAlive() && !level().isClientSide && openedLeft <= 0) {
            boolean draws = YokedConfig.hunkerTicks() > 0 && source.getEntity() instanceof LivingEntity && (isOpen() || isHunkered() || getHealth() < YokedConfig.hunkerBelow() * getMaxHealth());
            if (draws || isHunkered()) playAction("hunker_hurt");
            else if (!WindUp.of(this)) playAction(isOpen() ? "free_hurt" : "hurt");
            if (draws) setTarget(null);
            else if (source.getEntity() instanceof LivingEntity a) anger(a);
            if (draws) {
                if (!isHunkered()) playSound(ModSounds.YOKED_HUNKER.get(), 1.2F, getVoicePitch());
                hunkerLeft = YokedConfig.hunkerTicks();
                entityData.set(HUNKERED, true);
            }
        }
        return hit;
    }

    /** It is in irons and has been struck: {@code a} had better keep out of reach of its chain. */
    private void anger(LivingEntity a) {
        if (YokedConfig.angerTicks() <= 0 || !canAttack(a)) return;
        if (getTarget() == null || a instanceof Player && !(getTarget() instanceof Player)) setTarget(a); // you before any creature
        if (getTarget() == a) angerLeft = YokedConfig.angerTicks();
    }

    /** Free, it means nobody any harm, least of all whoever freed it; nor does it turn on others the dragons keep. */
    @Override
    public boolean canAttack(LivingEntity a) {
        return !isOpen() && !(a instanceof CityKin) && !isFriend(a) && super.canAttack(a);
    }

    private boolean isFriend(LivingEntity a) {
        return a.getUUID().equals(friend);
    }

    @Override
    public void setTarget(@Nullable LivingEntity a) {
        if (a == null || canAttack(a)) super.setTarget(a);
    }

    /** Angry it pulls its chain taut, and no more: its load reaches further than it does. */
    @Override
    public boolean isWithinRestriction(BlockPos at) {
        if (getTarget() == null || !hasRestriction()) return super.isWithinRestriction(at);
        double r = chainLength() + CHAIN_GIVES;
        return getRestrictCenter().distSqr(at) < r * r;
    }

    /** It swings its load at whoever struck it, or stamps, if they are where its chain lets it get at them. */
    private final class AnswerGoal extends SwingGoal {
        AnswerGoal() {
            super(Yoked.this, ANGRY,
                    Swing.of(MobCombatConfig.YOKED_SWING, "swing_windup", "swing", "swing_miss", 4, ModSounds.YOKED_WINDUP, ModSounds.YOKED_SWING),
                    Swing.of(MobCombatConfig.YOKED_STAMP, "stamp_windup", STAMP, "stamp_miss", 4, ModSounds.YOKED_HUNKER, ModSounds.YOKED_STAMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && maySwing() && isWithinRestriction(t.blockPosition()) && super.canUse();
        }

        @Override
        protected boolean maySwing() {
            return !isHunkered() && !isOpen();
        }

        /** Too heavy to dance about: it stands and waits for you. */
        @Override
        protected boolean mayProwlTo(Vec3 at) {
            return false;
        }

        @Override
        protected void cameDown(Swing s) {
            if (!STAMP.equals(s.strikeClip()) || !(level() instanceof ServerLevel sl)) return;
            Effort.thump(sl, Yoked.this, 70);
            Stir.shake(sl, position(), 7, 0.5);
            LivingEntity t = getTarget();
            double by = YokedConfig.stampThrow();
            if (by <= 0 || t == null || !canAttack(t) || gap(Yoked.this, t) > s.blow().get().reach()) return;
            t.knockback(by, getX() - t.getX(), getZ() - t.getZ());
            t.hurtMarked = true;
        }
    }

    /** Off the edge of the world with its friend's things on its back: it goes to them while it can. */
    @Override
    protected void onBelowWorld() {
        Player p = isOpen() && isAlive() ? friendHere() : null;
        if (p == null || !p.onGround() || !blinkTo(p)) super.onBelowWorld();
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        for (ItemStack s : pack.removeAllItems()) spawnAtLocation(s);
    }

    // ---------------------------------------------------------------- animation
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new GaitController<>(this, "base", 8, state -> {
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loop(MODEL, tour));
            RawAnimation pose = basePose(state.isMoving());
            double nominal = pose == TROT ? TROT_SPEED : pose == WALK || pose == FREE_WALK ? WALK_SPEED : 0;
            state.setControllerSpeed(nominal > 0 ? Anims.gait(this, nominal, 0.5F, 2.2F) : 1F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.folkMoods(this, MODEL, Yoked::isHunkered, Yoked::waiting, "glad", "kneel_glad"));
        controllers.add(Anims.fightActions(this, MODEL, "freed", "stow", "tip", "kneel_stow", "kneel_tip", "hurt", "free_hurt", "hunker_hurt",
                "swing_windup", "swing", "swing_miss", "stamp_windup", STAMP, "stamp_miss"));
    }

    private RawAnimation basePose(boolean moving) {
        if (isDeadOrDying()) return DEATH;
        if (isHunkered()) return HUNKER;
        if (isKneeling()) return KNEEL;
        if (moving) return !isOpen() ? WALK : Math.hypot(getX() - xo, getZ() - zo) * 20 > TROTS_FROM ? TROT : FREE_WALK;
        return (isOpen() ? FREE_IDLES : IDLES).pick(this);
    }

    // ---------------------------------------------------------------- sound
    @Override
    protected SoundEvent getAmbientSound() {
        return isOpen() ? ModSounds.YOKED_FREE.get() : ModSounds.YOKED_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.YOKED_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.YOKED_DEATH.get();
    }

    /** Its feet sound as they come down on screen (sound/MotionSounds). */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    // ---------------------------------------------------------------- saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Pack", pack.createTag(registryAccess()));
        tag.putBoolean("Kneeling", isKneeling());
        tag.putByte("Struck", (byte) struck);
        tag.putBoolean("Loaded", isLoaded());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        pack.fromTag(tag.getList("Pack", net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
        entityData.set(CARRIED, stacks());
        entityData.set(IRONS, !isOpen());
        entityData.set(LOADED, tag.contains("Loaded") ? tag.getBoolean("Loaded") : !isOpen());
        entityData.set(KNEELING, tag.getBoolean("Kneeling"));
        struck = tag.getByte("Struck");
    }
}
