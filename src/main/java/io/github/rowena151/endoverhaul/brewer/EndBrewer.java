package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;

/**
 * The End Brewer (bestiary sphere 2): a living brewing stand grown in the End Cities' brewing rooms from spilled
 * potions and void tears, the End's answer to the No-GUI rule. Domain Cities keep theirs caged; Decaying Cities' run
 * feral (they flee, until a lead or a Chorus Fruit calms them). Inside a living domain it brews faster. Fed one ingredient it brews at once, with no awkward base (the ingredient is mixed into an Awkward
 * Potion, or a Water Bottle if Awkward takes nothing from it); it bubbles in the potion's colour while it works, then
 * holds a few sticky clumps of the potion that an empty hand takes one at a time. A lead keeps and moves it; it is
 * saved like a pet. A wild one mostly carries a clump of some spilled potion.
 * Killed, it leaves the clump it was brewing (Rowen 2026-12-22), or an Awkward one if it was empty.
 * Sneaking with an empty hand empties it (the brew is lost, any clumps drop). Gunpowder in its potion makes its clumps
 * splash ones; too much makes it {@link Overfull}. Fed a small mushroom (item tag
 * {@code brewer_bud_food}) it ferments: it brews itself, and a baby Brewer buds off beside it, once a day.
 */
public class EndBrewer extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity {
    public static final int IDLE = 0, BREWING = 1, READY = 2;
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BABY = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.BOOLEAN);
    /** Breath Gel fed toward growing into an Ingestor: it swells a little with each. */
    private static final EntityDataAccessor<Integer> DATA_SWELL = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    /** A Decaying City's: it runs from players until calmed. Synced, so the client predicts a Chorus Fruit calming it. */
    private static final EntityDataAccessor<Boolean> DATA_FERAL = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.BOOLEAN);
    /** Turning into (or out of) an Ingestor: {@link #STEADY}, {@link #LEAVING} its old shape, {@link #ARRIVING} in its new one. */
    private static final EntityDataAccessor<Integer> DATA_CHANGE = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    /** Gunpowder in the potion it brews or holds: with any, its clumps are splash ones. */
    private static final EntityDataAccessor<Integer> DATA_GUNPOWDER = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    /** Overfull: stretched to its limit, it runs up to someone and bursts. */
    private static final EntityDataAccessor<Boolean> DATA_OVERFULL = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.BOOLEAN);
    /** Overfull and swelling: the ticks it takes until it bursts (0: it isn't swelling). */
    private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    /** How far on its brew is, in {@link #PARTS}. */
    private static final EntityDataAccessor<Integer> DATA_BREWED = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    /** Clumps to be seen hanging under it: each as it comes through. */
    private static final EntityDataAccessor<Integer> DATA_CLUMPS = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    /** What it is just taking from somebody, for as long as that is to be seen. */
    private static final EntityDataAccessor<ItemStack> DATA_TAKEN = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.ITEM_STACK);
    /** How it holds itself about what somebody has in their hand ({@link HeldWatch}). */
    private static final EntityDataAccessor<Integer> DATA_HEED = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    public static final int STEADY = 0, LEAVING = 1, ARRIVING = 2;
    /** Parts of a brew its watchers are told of. */
    static final int PARTS = 40;
    /** Ticks a one-shot takes to blend in before its clip starts (Anims.actions; the change's first clip uses the same). */
    protected static final int BLEND = 3;
    /** The liquid while it brews itself: its own violet. */
    public static final int BUD_COLOR = 0x9A6BD0;

    @Nullable
    private Holder<Potion> potion;
    private int brewTicks, clumps;
    /** Brewing itself (fed a mushroom): the brew ends in a bud, not clumps. */
    private boolean budding;
    /** Brewing what it picked itself in the wild: one clump, no more ({@link WildBrew}). */
    private boolean wildBrew;
    /** Game time from which it brews for itself again, after a player took its brew. */
    private long nextWild;
    /** Game time it may bud again; a baby's ticks until it grows up. */
    private long nextBud;
    private int growTicks;
    /** Whether it stands in a living domain (checked once a second), where it brews faster. */
    private boolean inDomain;
    private double speedCarry;
    /** Server: ticks into the change of shape, and ticks it still stands to catch what an Ingestor pours. */
    private int changeTicks, catchTicks;
    /** Client: its own tick when the change it is in began. */
    private int changeSeen;
    /** Client: its own tick when it was seen to become Overfull, or to settle (never: long ago). */
    private int overfullSeen = Integer.MIN_VALUE / 2;
    /** Placed by world generation to be Overfull, once it can see whether it has the room. */
    private boolean overfillSoon;
    private final Overfull overfull = new Overfull(this);
    private final BrewShow show = new BrewShow(this);
    /** Client: its own tick when it was seen to take something, its liquid to change colour (and from which), a clump to come. */
    private int takenSeen = Integer.MIN_VALUE / 2, colorSeen = Integer.MIN_VALUE / 2, clumpSeen = Integer.MIN_VALUE / 2;
    private int colorFrom, colorTo = 0x7FB8FF, clumpsBefore, clumpsNow;
    /** Client: how far it leans to what it watches (below 0: away from it), and shows what hangs under it, this tick and the last. */
    private float lean, leanO, offer, offerO;

    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    public EndBrewer(EntityType<? extends EndBrewer> type, Level level) {
        super(type, level);
    }

    // ---- model (GeckoLib) ----

    /** Its model's name under geo/ and animations/. */
    protected String modelName() {
        return "end_brewer";
    }

    /** The one-shot animations it can play over its base pose. */
    protected String[] actionAnims() {
        return new String[] {"feed", "take_clump", "demonstrate", "catch_pour", "hurt", "pick_plant", "drink_up", "take_sweet", "take_bitter", "take_fizz", "take_glug", "take_chew", "take_gel", "refuse",
                "brew_tend", "brew_check", "brew_hiccup", "brew_hold", "brew_listen", "brew_done", "give_clump", "give_last", "show_bowl"};
    }

    /** Ticks its death animation runs before it is removed: its length plus the 5-tick blend into it and the sync. */
    protected int deathTicks() {
        return 47;
    }

    /** Its idle variations, played among "idle" on a timer (T13a). */
    protected String[] idleVariants() {
        return new String[] {"idle_look", "idle_stir", "idle_bubble", "idle_shake", "idle_settle", "idle_weight", "idle_yawn", "idle_speck"};
    }

    /** Every base pose {@link #basePose} names but "idle". */
    protected String[] basePoses() {
        return new String[] {"death", "walk", "flee", "brewing", "ready", "brew_simmer", "brew_boil", "brew_near"};
    }

    /** The pose it holds through a long work of its own, which is varied as its idle is; null: none. */
    @Nullable
    protected String[] longPose() {
        return new String[] {"ready", "ready_look", "ready_jog", "ready_sulk"};
    }

    /** The clips it leaves its old shape by (held at the end, when the creature is swapped) and arrives in this one by. */
    protected String leaveAnim() {
        return "swell_up";
    }

    protected String arriveAnim() {
        return "shrunk_out";
    }

    /** Ticks those clips run ({@code end_brewer_anims.py}, {@code ingestor_anims.py}). */
    protected int leaveTicks() {
        return 48;
    }

    protected int arriveTicks() {
        return 32;
    }

    /** Swims chest deep; the usual 0.4 blocks would stand one this tall on the water. Against a bank it rises to climb out. */
    @Override
    public double getFluidJumpThreshold() {
        return horizontalCollision ? super.getFluidJumpThreshold() : Math.max(super.getFluidJumpThreshold(), 0.5 * getBbHeight());
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        String model = modelName();
        io.github.rowena151.endoverhaul.anim.Anims.Idles idles = io.github.rowena151.endoverhaul.anim.Anims.idles(model, "idle", idleVariants());
        java.util.Map<String, software.bernie.geckolib.animation.RawAnimation> poses = new java.util.HashMap<>();
        for (String p : basePoses()) poses.put(p, io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(model, p));
        String[] held = longPose();
        var holds = held == null ? null : io.github.rowena151.endoverhaul.anim.Anims.idles(model, held[0], java.util.Arrays.copyOfRange(held, 1, held.length));
        var fullIdles = canOverfill() ? io.github.rowena151.endoverhaul.anim.Anims.idles(Overfull.MODEL, "idle", "idle_peek", "idle_shift") : null;
        var leave = io.github.rowena151.endoverhaul.anim.Anims.hold(model, leaveAnim());
        var arrive = io.github.rowena151.endoverhaul.anim.Anims.hold(model, arriveAnim());
        java.util.Map<String, software.bernie.geckolib.animation.RawAnimation> full = new java.util.HashMap<>();
        if (canOverfill()) for (String p : new String[] {"idle", "walk", "run", "swell"}) full.put(p, io.github.rowena151.endoverhaul.anim.Anims.loop(Overfull.MODEL, p));
        controllers.add(new io.github.rowena151.endoverhaul.anim.GaitController<>(this, "base", 5, state -> {
            if (overfull()) {
                String p = overfullPose(state.isMoving());
                state.getController().transitionLength(4);
                state.setControllerSpeed("run".equals(p) ? io.github.rowena151.endoverhaul.anim.Anims.gait(this, 3.4, 0.5F, 2.0F)
                        : "walk".equals(p) ? io.github.rowena151.endoverhaul.anim.Anims.gait(this, 0.7, 0.5F, 2.0F) : 1F);
                return state.setAndContinue("idle".equals(p) ? fullIdles.pick(this) : full.computeIfAbsent(p, k -> io.github.rowena151.endoverhaul.anim.Anims.loop(Overfull.MODEL, k)));
            }
            int change = isDeadOrDying() ? STEADY : change();
            // Swapped in mid-change, it must stand in the new clip's first pose at once: no blend from its rest pose.
            state.getController().transitionLength(change == ARRIVING ? 0 : change == LEAVING ? BLEND : 5);
            if (change != STEADY) {
                state.setControllerSpeed(1F);
                return state.setAndContinue(change == LEAVING ? leave : arrive);
            }
            String p = basePose(state.isMoving());
            if (p.startsWith("brew")) state.getController().transitionLength(12); // from one stage of its brew into the next
            double nominal = gaitSpeed(p);
            state.setControllerSpeed(nominal > 0 ? io.github.rowena151.endoverhaul.anim.Anims.gait(this, nominal, 0.5F, 2.0F) : 1F);
            return state.setAndContinue("idle".equals(p) ? idles.pick(this) : held != null && held[0].equals(p) ? holds.pick(this, 180, 0.45) : poses.computeIfAbsent(p, k -> io.github.rowena151.endoverhaul.anim.Anims.loopOrHold(model, k)));
        }));
        controllers.add(io.github.rowena151.endoverhaul.anim.Anims.moods(this, model, true));
        var actions = io.github.rowena151.endoverhaul.anim.Anims.actions(this, model, actionAnims());
        if (canOverfill()) for (String a : new String[] {Overfull.TIP, "jolt", "full_notice", "full_bow", "full_beg", "full_sigh"}) actions.triggerableAnim(a, io.github.rowena151.endoverhaul.anim.Anims.once(Overfull.MODEL, a));
        // its clip is made to loop: shown off once is enough
        if (canOverfill()) actions.triggerableAnim("demonstrate", software.bernie.geckolib.animation.RawAnimation.begin().then("animation." + model + ".demonstrate", software.bernie.geckolib.animation.Animation.LoopType.PLAY_ONCE));
        controllers.add(actions);
    }

    /** Overfull: swelling, running at someone, waddling about, or standing. */
    private String overfullPose(boolean moving) {
        String tour = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this); // dev only: null outside the tour
        if (tour != null) return tour;
        if (fuse() > 0 || isDeadOrDying()) return "swell";
        double dx = getX() - xo, dz = getZ() - zo;
        return !moving ? "idle" : dx * dx + dz * dz > 0.0036 ? "run" : "walk";
    }

    /**
     * Blocks a second a locomotion pose's pegs are planted at (scripts/models/end_brewer_anims.py: step / (duty * cycle)),
     * so it plays at the speed the Brewer really covers ground; 0 plays a pose at its own speed.
     */
    protected double gaitSpeed(String pose) {
        return "walk".equals(pose) ? 0.60 : "flee".equals(pose) ? 2.08 : 0;
    }

    /** Dead, running (feral from a player, or panicking), walking, brewing, holding clumps, or standing. */
    protected String basePose(boolean moving) {
        if (isDeadOrDying()) return "death";
        String tour = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this); // dev only: null outside the tour
        if (tour != null) return tour;
        if (moving) {
            double dx = getX() - xo, dz = getZ() - zo;
            // faster than the waddle can keep its pegs planted (1.2 b/s, twice its nominal): it scurries, feral or panicking
            return dx * dx + dz * dz > 0.0036 ? "flee" : "walk";
        }
        if (state() == READY) return "ready";
        return state() != BREWING ? "idle" : switch (stage((double) entityData.get(DATA_BREWED) / PARTS)) {
            case 0 -> "brew_simmer";
            case 1 -> "brewing";
            case 2 -> "brew_boil";
            default -> "brew_near";
        };
    }

    /** What its brew is at, {@code part} of the way through: 0 it goes down, 1 it works, 2 it boils, 3 it draws together. */
    public static int stage(double part) {
        return part < 0.2 ? 0 : part < 0.56 ? 1 : part < 0.84 ? 2 : 3;
    }

    BrewShow show() {
        return show;
    }

    /** What it is seen to do about its brew just now (server), or null. For tests and films. */
    @Nullable
    public String doing() {
        return show.clip();
    }

    /** Clumps that are to be seen under it. */
    public int clumpsShown() {
        return entityData.get(DATA_CLUMPS);
    }

    /** Whether it has eyes for somebody's hand just now. */
    boolean watched() {
        return entityData.get(DATA_HEED) != HeldWatch.FREE;
    }

    /** {@link HeldWatch#DRAWN} and the like. */
    public int heed() {
        return entityData.get(DATA_HEED);
    }

    void heed(int how) {
        entityData.set(DATA_HEED, how);
    }

    void showBrewed(int part) {
        entityData.set(DATA_BREWED, Mth.clamp(part, 0, PARTS));
    }

    /** How far on its brew is, 0 to 1. */
    public double brewed() {
        return (double) entityData.get(DATA_BREWED) / PARTS;
    }

    void showClumps(int n) {
        entityData.set(DATA_CLUMPS, n);
    }

    void showTaken(ItemStack what) {
        entityData.set(DATA_TAKEN, what);
    }

    /** What it is seen to take, or nothing. */
    public ItemStack taken() {
        return entityData.get(DATA_TAKEN);
    }

    /** Client: ticks into its taking {@link #taken}, from where its clip begins. */
    public float takenAge(float partialTick) {
        return tickCount - takenSeen + partialTick - BLEND;
    }

    /** Client: how big the clump {@code i} (0 to 2) hangs under it: 0 not there, 1 there. */
    public float clumpSize(int i, float partialTick) {
        if (i >= entityData.get(DATA_CLUMPS)) return 0;
        float t = (tickCount - clumpSeen + partialTick) / 7;
        if (i < clumpsBefore || t >= 1) return 1;
        return Math.max(0.05F, 1 + 0.35F * Mth.sin(t * Mth.PI) * t - (1 - t) * (1 - t)); // it swells out, a little too far
    }

    /** Client: the colour its brew is to be seen in: a new one spreads from where the thing went in. */
    public int shownColor(float partialTick) {
        int wait = colorSeen - takenSeen < 3 && colorSeen >= takenSeen ? BLEND + (this instanceof Ingestor ? 34 : 23) : 0;
        float t = Mth.clamp((tickCount - colorSeen - wait + partialTick) / 26, 0, 1);
        return t >= 1 ? liquidColor() : net.minecraft.util.FastColor.ARGB32.lerp(t * t * (3 - 2 * t), 0xFF000000 | colorFrom, 0xFF000000 | liquidColor()) & 0xFFFFFF;
    }

    /** Client: how far it leans toward what it watches, -1 (away) to 1. */
    public float lean(float partialTick) {
        return Mth.lerp(partialTick, leanO, lean);
    }

    /** Client: how far it leans back to show its clumps, 0 to 1. */
    public float offer(float partialTick) {
        return Mth.lerp(partialTick, offerO, offer);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        leanO = lean;
        offerO = offer;
        lean += ((heed() == HeldWatch.DRAWN ? 1 : heed() == HeldWatch.WARY ? -1 : 0) - lean) * 0.16F;
        offer += ((heed() == HeldWatch.OFFERS ? 1 : 0) - offer) * 0.14F;
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    protected void playAction(String anim) {
        if (overfull() && !anim.equals(Overfull.TIP) && !anim.equals("jolt") && !anim.startsWith("full_")) return; // the other clips are for its own body
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, anim);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        if (getHealth() < before && getHealth() > 0.0F) playAction(overfull() ? "jolt" : "hurt");
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= (overfull() ? 1 : deathTicks()) && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    /** Killed while Overfull, it bursts; removed by a command or the void, it is only gone. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && overfull() && level() instanceof ServerLevel sl && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            overfull.burst(sl, source.getEntity() instanceof net.minecraft.world.entity.LivingEntity by ? by : null);
    }

    /** Overfull, what it held went into the burst. */
    @Override
    protected boolean shouldDropLoot() {
        return !overfull() && super.shouldDropLoot();
    }

    /** It has burst: nothing is left of it. */
    void popped() {
        dead = true;
        dropLeash(true, true);
        triggerOnDeathMobEffects(RemovalReason.KILLED);
        discard();
    }

    // ---- gunpowder ----

    /** Whether this kind can be overfilled: an Ingestor can't. */
    protected boolean canOverfill() {
        return true;
    }

    public int gunpowder() {
        return entityData.get(DATA_GUNPOWDER);
    }

    public boolean overfull() {
        return entityData.get(DATA_OVERFULL);
    }

    /** What it does while Overfull. */
    public Overfull overfullness() {
        return overfull;
    }

    int fuse() {
        return entityData.get(DATA_FUSE);
    }

    void setFuse(int ticks) {
        entityData.set(DATA_FUSE, ticks);
    }

    /** Overfull from now on, with a clump of {@code potion} in it. */
    void holdOverfull(Holder<Potion> potion) {
        this.potion = potion;
        brewTicks = 0;
        clumps = 1;
        overfill();
    }

    /** Overfull with what it holds. A brew that isn't done waits: settled, it goes on with it. */
    private void overfill() {
        budding = false;
        entityData.set(DATA_STATE, READY);
        entityData.set(DATA_COLOR, new PotionContents(potion).getColor());
        entityData.set(DATA_GUNPOWDER, io.github.rowena151.endoverhaul.config.OverfullConfig.gunpowder());
        entityData.set(DATA_OVERFULL, true);
        refreshDimensions();
    }

    /** For world generation, which may not look at the blocks round it: it becomes a wild Overfull one on its first tick. */
    public void overfillLater() {
        overfillSoon = true;
    }

    /** Back to its own size, calm, with its splash clumps and room for more gunpowder. */
    private void settle() {
        entityData.set(DATA_OVERFULL, false);
        entityData.set(DATA_FUSE, 0);
        entityData.set(DATA_GUNPOWDER, 1);
        if (clumps <= 0) entityData.set(DATA_STATE, BREWING);
        else show.allThere();
        overfull.settled();
        setTarget(null);
        refreshDimensions();
        calm();
    }

    /** Hit by a slung Chorus Fruit: it settles or calms as if fed one. False if it needed neither. */
    public boolean fruited() {
        if (overfull()) settle();
        else if (feral()) calm();
        else return false;
        return true;
    }

    /** One more gunpowder in the potion it brews or holds. */
    private InteractionResult addGunpowder(ServerLevel sl, Player player, ItemStack held) {
        boolean last = gunpowder() + 1 >= io.github.rowena151.endoverhaul.config.OverfullConfig.gunpowder();
        if (potion == null || potion.value().getEffects().isEmpty() || last && !Overfull.fits(this)) {
            refuse();
            sl.playSound(null, blockPosition(), ModSounds.END_BREWER_REFUSE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.CONSUME;
        }
        ItemStack given = held.copyWithCount(1);
        held.consume(1, player);
        if (last) {
            overfill();
            overfull.tipOver(sl, player);
            return InteractionResult.SUCCESS;
        }
        entityData.set(DATA_GUNPOWDER, gunpowder() + 1);
        show.take(given, player, false);
        // it hisses higher and fizzes harder the fuller it is
        sl.playSound(null, blockPosition(), ModSounds.END_BREWER_FILL.get(), SoundSource.NEUTRAL, 1.0F, 0.85F + 0.15F * gunpowder());
        sl.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | liquidColor()), getX(), getY() + getBbHeight(), getZ(), 5 * gunpowder(), 0.2, 0.1, 0.2, 1.0);
        return InteractionResult.SUCCESS;
    }

    /** {@code n} clumps of what it holds: splash ones if there is gunpowder in it. */
    private ItemStack clumpsOf(Holder<Potion> potion, int n) {
        ItemStack clump = PotionClumpItem.of(potion, n);
        if (gunpowder() > 0) clump.set(ModBrewer.SPLASH.get(), net.minecraft.util.Unit.INSTANCE);
        return clump;
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        return overfull() ? Overfull.SIZE : super.getDefaultDimensions(pose);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.15).add(Attributes.KNOCKBACK_RESISTANCE, 0.15);
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(net.minecraft.world.level.Level level) {
        return new ToTheSpot(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4) {
            @Override
            public boolean canUse() {
                return state() != BREWING && !overfull() && super.canUse(); // it keeps still while it brews
            }
        });
        if (canOverfill()) {
            goalSelector.addGoal(1, new Overfull.RushGoal(this));
            targetSelector.addGoal(1, new Overfull.SeekGoal(this));
            goalSelector.addGoal(3, new io.github.rowena151.endoverhaul.alive.antic.SideWatch(this, this::sideAntics, (clip, ticks) -> {
                if (overfull()) playAction(clip);
                else io.github.rowena151.endoverhaul.alive.antic.Antics.play(this, clip, ticks);
            }));
        }
        goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(this, Player.class, (float) Math.max(1, EndOverhaulConfig.brewerFeralFlee()), 1.0, 1.4) {
            @Override
            public boolean canUse() {
                return feral() && !overfull() && state() != BREWING && !isLeashed() && EndOverhaulConfig.brewerFeralFlee() > 0 && super.canUse();
            }
        });
        goalSelector.addGoal(3, new HeldWatch(this));
        if (canOverfill()) goalSelector.addGoal(4, new WildBrew(this)); // not an Ingestor
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.0F) {
            @Override
            public boolean canUse() {
                return (state() == IDLE || feral() && state() == READY || overfull()) && super.canUse(); // it keeps still while it brews; a wild one wanders with what it holds
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** What it does about a player while its mind is on other things: Overfull, or with its brew ready for one it knows. */
    private java.util.List<io.github.rowena151.endoverhaul.alive.antic.Antic> sideAntics() {
        if (change() != STEADY) return java.util.List.of();
        if (overfull()) return fuse() > 0 || overfull.tipping() ? java.util.List.of() : io.github.rowena151.endoverhaul.alive.antic.BrewAntics.OVERFULL;
        return state() == READY && !feral() ? io.github.rowena151.endoverhaul.alive.antic.BrewAntics.READY : java.util.List.of();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STATE, IDLE);
        b.define(DATA_COLOR, 0x7FB8FF);
        b.define(DATA_BABY, false);
        b.define(DATA_FERAL, false);
        b.define(DATA_SWELL, 0);
        b.define(DATA_CHANGE, STEADY);
        b.define(DATA_GUNPOWDER, 0);
        b.define(DATA_OVERFULL, false);
        b.define(DATA_FUSE, 0);
        b.define(DATA_BREWED, 0);
        b.define(DATA_CLUMPS, 0);
        b.define(DATA_TAKEN, ItemStack.EMPTY);
        b.define(DATA_HEED, HeldWatch.FREE);
    }

    @Override
    public boolean isBaby() {
        return entityData.get(DATA_BABY);
    }

    /** A budded baby, grown up in {@code brewer.growTicks}; false grows it up at once. */
    @Override
    public void setBaby(boolean baby) {
        entityData.set(DATA_BABY, baby);
        growTicks = baby ? EndOverhaulConfig.brewerGrowTicks() : 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_BABY.equals(key)) refreshDimensions();
        if (DATA_CHANGE.equals(key)) changeSeen = tickCount;
        if (DATA_OVERFULL.equals(key)) {
            refreshDimensions();
            if (level().isClientSide && tickCount > 1) overfullSeen = tickCount; // not one that has only come into view
        }
        if (level().isClientSide) {
            if (DATA_TAKEN.equals(key) && !taken().isEmpty()) takenSeen = tickCount;
            if (DATA_CLUMPS.equals(key)) {
                clumpSeen = tickCount > 1 ? tickCount : Integer.MIN_VALUE / 2;
                clumpsBefore = clumpsNow;
                clumpsNow = entityData.get(DATA_CLUMPS);
            }
            if (DATA_COLOR.equals(key)) {
                colorFrom = colorTo;
                colorTo = liquidColor();
                colorSeen = tickCount > 1 ? tickCount : Integer.MIN_VALUE / 2;
            }
        }
        super.onSyncedDataUpdated(key);
    }

    /** How big it is drawn: a Brewer swells with the breath it is fed. */
    public float renderScale() {
        if (change() == LEAVING) return 1.9F; // what swell_up ends at, and grow_out starts from
        if (overfull()) return 0.8F; // its own model, made 38 pixels tall for a body of 1.9 blocks
        // Drawn on the client, so no config here: about 1.9x at the default 8 feeds, never past 2x.
        return Math.min(2.0F, (1.0F + 0.1125F * entityData.get(DATA_SWELL) + 0.06F * Math.min(4, gunpowder())) * (1 + budSwell()));
    }

    /** Client: what buds in it wants more and more room, and stirs. */
    private float budSwell() {
        if (state() != BREWING || liquidColor() != BUD_COLOR) return 0;
        float k = (float) brewed();
        return k * (0.16F + 0.045F * Mth.sin(tickCount * (0.25F + 0.35F * k)));
    }

    /** Whether it is changing shape: {@link #STEADY}, {@link #LEAVING} or {@link #ARRIVING}. */
    public int change() {
        return entityData.get(DATA_CHANGE);
    }

    /** Client: seconds into the clip of the change it is in ({@link ChangeGlow}). */
    protected float changeTime(float partialTick) {
        return Math.max(0, tickCount - changeSeen + partialTick - (change() == LEAVING ? BLEND : 0)) / 20F;
    }

    /** Client: how far its brew shines with the change it is in, 0 to 1. */
    public float changeLit(float partialTick) {
        return switch (change()) {
            case LEAVING -> ChangeGlow.swellLit(changeTime(partialTick));
            case ARRIVING -> ChangeGlow.shrunkLit(changeTime(partialTick));
            default -> 0;
        };
    }

    /** Client: how white all of it goes as one shape is swapped for the other, 0 to 1. */
    public float changeFlash(float partialTick) {
        return switch (change()) {
            case LEAVING -> ChangeGlow.flashIn(changeTime(partialTick), leaveTicks() / 20F);
            case ARRIVING -> ChangeGlow.flashOut(changeTime(partialTick));
            default -> ChangeGlow.flashOut((tickCount - overfullSeen + partialTick) / 20F); // stretched into an Overfull one, or settled
        };
    }

    protected void setChange(int change) {
        entityData.set(DATA_CHANGE, change);
        changeTicks = 0;
    }

    /** It stands still while it changes shape, and while an Ingestor pours into it. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || change() != STEADY || catchTicks > 0 || overfull.tipping();
    }

    /** Server, every tick of a change ({@code tick} from 1): its clip's breath and noise. */
    protected void changing(ServerLevel sl, int tick) {
        if (change() != LEAVING || tick % 3 != 0) return;
        // Breath drawn in from all round, faster as it swells.
        double a = random.nextDouble() * Math.PI * 2, d = 1.6;
        for (int i = 0; i <= tick / 16; i++, a += 2.1)
            sl.sendParticles(ParticleTypes.DRAGON_BREATH, getX() + Math.cos(a) * d, getY() + 0.4 + random.nextDouble() * 1.2, getZ() + Math.sin(a) * d,
                    0, -Math.cos(a), 0.15, -Math.sin(a), 0.09);
    }

    /** Server: the end of leaving its old shape; what stands here now is something else. */
    protected void changed(ServerLevel sl) {
        growUp(sl);
    }

    /**
     * What it turns into, set down where it stands as {@code convertTo} would, but already arriving: the clients that see
     * it appear must never see it standing idle first. One nobody has dealt with ({@code wild}) stays wild; any other is kept.
     */
    @Nullable
    protected <T extends EndBrewer> T become(EntityType<T> type, boolean wild) {
        if (isRemoved()) return null;
        if (!net.neoforged.neoforge.event.EventHooks.canLivingConvert(this, type, t -> {})) return null;
        T to = type.create(level());
        if (to == null) return null;
        to.moveTo(getX(), getY(), getZ(), yBodyRot, 0);
        to.setYHeadRot(yBodyRot);
        to.setYBodyRot(yBodyRot);
        to.setNoAi(isNoAi());
        to.setInvulnerable(isInvulnerable());
        if (hasCustomName()) {
            to.setCustomName(getCustomName());
            to.setCustomNameVisible(isCustomNameVisible());
        }
        if (wild) {
            to.setLoose(true);
            to.setFeral(true);
        } else to.setPersistenceRequired();
        ((EndBrewer) to).setChange(ARRIVING);
        level().addFreshEntity(to);
        discard();
        net.neoforged.neoforge.event.EventHooks.onLivingConvert(this, to);
        return to;
    }

    // ---- fed by an Ingestor ----

    /** Whether it can take a pour from an Ingestor now: calm, empty, grown and out of a cage. */
    public boolean takesPour() {
        return !(this instanceof Ingestor) && isAlive() && state() == IDLE && change() == STEADY && !feral() && !isBaby() && !isPassenger()
                && !level().getBlockState(blockPosition()).is(ModBrewer.BREWER_CAGE.get());
    }

    /** Server: whether an Ingestor is pouring for it already. */
    boolean catching() {
        return catchTicks > 0;
    }

    /** No lead while it changes: what it turns into is another animal, and the lead would be lost. */
    @Override
    public boolean canBeLeashed() {
        return change() == STEADY && super.canBeLeashed();
    }

    /** Server: stand and catch a pour for {@code ticks} (0 lets it go). */
    void standToCatch(int ticks) {
        catchTicks = ticks;
        if (ticks > 0) getNavigation().stop();
    }

    /** Server: the pour is in; it brews what fell into it. False if it no longer can. */
    boolean catchPour(ItemStack seed) {
        return takesPour() && startBrew(seed, true);
    }

    /** Starts brewing {@code ingredient} (not consumed here); false if it makes nothing. {@code heard}: it is in it already. */
    private boolean startBrew(ItemStack ingredient, boolean heard) {
        Optional<Holder<Potion>> out = brew(level(), ingredient);
        if (out.isEmpty()) return false;
        potion = out.get();
        brewTicks = EndOverhaulConfig.brewerBrewTicks();
        entityData.set(DATA_STATE, BREWING);
        entityData.set(DATA_COLOR, new PotionContents(potion).getColor());
        show.begun(brewTicks);
        if (heard) level().playSound(null, blockPosition(), ModSounds.END_BREWER_START.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        return true;
    }

    /** It will not have that: it turns its bulb away. */
    private void refuse() {
        if (!show.busy()) show.play("refuse", 48);
    }

    /** Whether a mushroom would make it bud today. */
    boolean mayBud() {
        return !isBaby() && level().getGameTime() >= nextBud;
    }

    public int breathFed() {
        return entityData.get(DATA_SWELL);
    }

    protected void setLiquidColor(int rgb) {
        entityData.set(DATA_COLOR, rgb);
    }

    public boolean feral() {
        return entityData.get(DATA_FERAL);
    }

    public void setFeral(boolean feral) {
        entityData.set(DATA_FERAL, feral);
    }

    /** A wild one, as it is set down: feral, and most still hold some of the spilled potion they grew from ({@code r}: the place's own dice). */
    public void makeWild(net.minecraft.util.RandomSource r) {
        setFeral(true);
        if (r.nextDouble() >= EndOverhaulConfig.brewerWildBrewChance()) return;
        BuiltInRegistries.POTION.getRandomElementOf(ModBrewer.WILD_BREWS, r).ifPresent(p -> {
            potion = p;
            clumps = 1;
            entityData.set(DATA_STATE, READY);
            entityData.set(DATA_COLOR, new PotionContents(p).getColor());
            show.allThere();
        });
    }

    // ---- brewing for itself ----

    /** Whether it is one that brews for itself ({@link WildBrew}): wild, and nobody has robbed it lately. */
    boolean brewsWild() {
        return looseWild() && !overfull() && !overfillSoon && change() == STEADY && !isBaby() && level().getGameTime() >= nextWild;
    }

    /** One of the spilled potions' kind, from what it picked. */
    void brewWild() {
        BuiltInRegistries.POTION.getRandomElementOf(ModBrewer.WILD_BREWS, random).ifPresent(p -> {
            potion = p;
            wildBrew = true;
            brewTicks = EndOverhaulConfig.brewerBrewTicks();
            entityData.set(DATA_STATE, BREWING);
            entityData.set(DATA_COLOR, new PotionContents(p).getColor());
            show.begun(brewTicks);
            level().playSound(null, blockPosition(), ModSounds.END_BREWER_START.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        });
    }

    void drinkWild() {
        empty();
    }

    /** It goes and picks something, or drinks what it holds, now. False if it can't. For tests and films. */
    public boolean brewsNow() {
        for (var g : goalSelector.getAvailableGoals()) if (g.getGoal() instanceof WildBrew w) return w.now();
        return false;
    }

    public boolean budding() {
        return budding;
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    /** The liquid's colour: the potion it brews or holds, or clear blue when empty. */
    public int liquidColor() {
        return entityData.get(DATA_COLOR);
    }

    @Nullable
    public Holder<Potion> potion() {
        return potion;
    }

    public int brewTicksLeft() {
        return brewTicks;
    }

    public int clumps() {
        return clumps;
    }

    /** Tests: finish the current brew within {@code ticks}. */
    public void hurry(int ticks) {
        brewTicks = Math.min(brewTicks, ticks);
    }

    /**
     * What one {@code ingredient} brews, with no awkward base: the ingredient mixed into an Awkward Potion, or failing
     * that into a Water Bottle; failing both, into whichever plain vanilla potion turns it into one of the End's own
     * (a Shelf Crystal makes Drifting, its recipe being Leaping and a Shelf Crystal). Empty if nothing takes it.
     */
    public static Optional<Holder<Potion>> brew(Level level, ItemStack ingredient) {
        var brewing = level.potionBrewing();
        for (Holder<Potion> base : java.util.List.of(Potions.AWKWARD, Potions.WATER)) {
            ItemStack in = PotionContents.createItemStack(Items.POTION, base);
            if (!brewing.hasMix(in, ingredient)) continue;
            ItemStack out = brewing.mix(ingredient, in);
            if (!out.is(Items.POTION)) continue;
            Optional<Holder<Potion>> p = out.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion();
            if (p.isPresent() && !p.get().is(base) && !p.get().is(Potions.AWKWARD) && !p.get().is(Potions.MUNDANE)
                    && !p.get().is(Potions.THICK)) return p;
        }
        // The End's own potions start from a brewed vanilla one: a Brewer needs no base for those either.
        for (Holder<Potion> base : level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.POTION).holders().toList()) {
            var key = base.unwrapKey().orElse(null);
            if (key == null || !key.location().getNamespace().equals("minecraft")) continue;
            String path = key.location().getPath();
            if (path.startsWith("long_") || path.startsWith("strong_")) continue;
            ItemStack in = PotionContents.createItemStack(Items.POTION, base);
            if (!brewing.hasMix(in, ingredient)) continue;
            ItemStack out = brewing.mix(ingredient, in);
            if (!out.is(Items.POTION)) continue;
            Optional<Holder<Potion>> p = out.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion();
            if (p.isPresent() && p.get().unwrapKey().map(k -> k.location().getNamespace().equals(io.github.rowena151.endoverhaul.EndOverhaul.MODID)).orElse(false)) return p;
        }
        return Optional.empty();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (change() != STEADY) return InteractionResult.PASS; // busy changing shape
        ItemStack held = player.getItemInHand(hand);
        if (overfull()) {
            // Too full for anything but a Chorus Fruit (and a lead or a name).
            if (!held.is(Items.CHORUS_FRUIT)) return super.mobInteract(player, hand);
            if (level().isClientSide) return InteractionResult.SUCCESS;
            held.consume(1, player);
            settle();
            return InteractionResult.SUCCESS;
        }
        if (held.is(ModBrewer.BREWER_CAGE_ITEM.get()) && !BrewerCageItem.filled(held) && !(this instanceof Ingestor)) {
            // Caught in a cage (T17), to be carried off and set down somewhere else. Only a calm one goes in quietly.
            if (feral() || isLeashed() || isPassenger() || isVehicle()) {
                if (!level().isClientSide) level().playSound(null, blockPosition(), ModSounds.CHAIN_RATTLE.get(), SoundSource.NEUTRAL, 0.8F, 0.7F);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide) {
                ItemStack caged = BrewerCageItem.holding(this);
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, caged, false));
                level().playSound(null, blockPosition(), ModSounds.CHAIN_RATTLE.get(), SoundSource.NEUTRAL, 0.8F, 1.2F);
                gameEvent(net.minecraft.world.level.gameevent.GameEvent.ENTITY_INTERACT, player);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.isEmpty() && player.isSecondaryUseActive()) {
            // Sneak with an empty hand: poured out. A brew in progress is lost; clumps it holds drop.
            if (state() == IDLE) return super.mobInteract(player, hand);
            if (level().isClientSide) return InteractionResult.SUCCESS;
            if (state() == READY && potion != null && clumps > 0) {
                spawnAtLocation(clumpsOf(potion, clumps), getBbHeight() * 0.5F);
                if (feral()) nextWild = level().getGameTime() + EndOverhaulConfig.brewerWildBrewRest();
            }
            if (level() instanceof ServerLevel sl) {
                net.minecraft.world.phys.Vec3 before = position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, yBodyRot).scale(0.45));
                show.splash(sl, before.add(0, 0.35, 0), 16, 0.2);
                sl.sendParticles(ParticleTypes.SPLASH, before.x, getY() + 0.2, before.z, 14, 0.25, 0.1, 0.25, 0.1);
            }
            empty();
            show.play("show_bowl", 60); // tipped right over
            level().playSound(null, blockPosition(), ModSounds.END_BREWER_GIVE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        if (feral() && held.is(Items.CHORUS_FRUIT)) {
            // Calmed by the fruit it grew among.
            if (level().isClientSide) return InteractionResult.SUCCESS;
            held.consume(1, player);
            calm();
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty()) {
            // The client knows only the state (clumps aren't synced): it predicts a take whenever the Brewer is ready.
            if (level().isClientSide) return state() == READY ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
            if (state() != READY || clumps <= 0 || potion == null) return super.mobInteract(player, hand);
            player.setItemInHand(hand, clumpsOf(potion, 1));
            level().playSound(null, blockPosition(), ModSounds.END_BREWER_GIVE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (feral()) nextWild = level().getGameTime() + EndOverhaulConfig.brewerWildBrewRest();
            show.gave(--clumps);
            if (clumps <= 0) empty();
            return InteractionResult.SUCCESS;
        }
        if (held.is(net.neoforged.neoforge.common.Tags.Items.GUNPOWDERS) && state() != IDLE && canOverfill() && !feral() && !isBaby())
            return level() instanceof ServerLevel sl ? addGunpowder(sl, player, held) : InteractionResult.SUCCESS;
        if (state() != IDLE || feral() || isBaby() || held.is(Items.LEAD) || held.is(Items.NAME_TAG)) return super.mobInteract(player, hand);
        if (held.is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get())) {
            // Breath Gel, where breath hangs (a living domain or a Heart's zone): it swells toward an Ingestor. Anywhere else a
            // Brewer that hasn't begun to swell brews it like any ingredient (Floating).
            if (level().isClientSide) return InteractionResult.SUCCESS;
            ServerLevel sl = (ServerLevel) level();
            boolean breathy = Boolean.TRUE.equals(BREATHY_FOR_TESTS.get()) || sl.dimension() == Level.END && (io.github.rowena151.endoverhaul.domain.Domains.isActive(sl, getX(), getZ())
                    || io.github.rowena151.endoverhaul.domain.Destabilisation.inHeartZone(sl, position()));
            if (!breathy && breathFed() == 0) return feedIngredient(player, hand, held);
            // The last bottle needs room for what it grows into, and no cage around it.
            boolean last = breathFed() + 1 >= EndOverhaulConfig.ingestorGel();
            if (breathy && last && (sl.getBlockState(blockPosition()).is(ModBrewer.BREWER_CAGE.get())
                    || !sl.noCollision(this, ModBrewer.INGESTOR.get().getDimensions().makeBoundingBox(position())))) breathy = false;
            if (!breathy) {
                refuse();
                level().playSound(null, blockPosition(), ModSounds.END_BREWER_REFUSE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                return InteractionResult.CONSUME;
            }
            ItemStack given = held.copyWithCount(1);
            held.consume(1, player);
            entityData.set(DATA_SWELL, breathFed() + 1);
            if (breathFed() < EndOverhaulConfig.ingestorGel()) show.take(given, player, false);
            sl.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + getBbHeight() * 0.6, getZ(), 12, 0.3, 0.3, 0.3, 0.01);
            sl.playSound(null, blockPosition(), ModSounds.END_BREWER_DRINK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (breathFed() >= EndOverhaulConfig.ingestorGel()) {
                if (isLeashed()) dropLeash(true, true); // too big for a lead
                stopRiding();
                setChange(LEAVING);
                io.github.rowena151.endoverhaul.alive.Minds.watch(this); // the others look on as it swells
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(ModBrewer.BUD_FOOD)) {
            // A mushroom ferments in it as yeast does: it brews itself, and buds. Once a day.
            if (level().isClientSide) return InteractionResult.SUCCESS;
            if (level().getGameTime() < nextBud) {
                refuse();
                level().playSound(null, blockPosition(), ModSounds.END_BREWER_REFUSE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                return InteractionResult.CONSUME;
            }
            ItemStack given = held.copyWithCount(1);
            held.consume(1, player);
            budding = true;
            potion = null;
            brewTicks = EndOverhaulConfig.brewerBrewTicks();
            entityData.set(DATA_STATE, BREWING);
            entityData.set(DATA_COLOR, BUD_COLOR);
            show.begun(brewTicks);
            show.take(given, player, true);
            return InteractionResult.SUCCESS;
        }
        return feedIngredient(player, hand, held);
    }

    private int calledUntil;

    /** An Ingestor has called it over: it comes, and starts nothing else meanwhile. */
    void called(int ticks) {
        calledUntil = tickCount + ticks;
    }

    public boolean isCalled() {
        return tickCount < calledUntil;
    }

    /** Starts the brew that {@code held} makes; passes the click on if it makes none. */
    private InteractionResult feedIngredient(Player player, InteractionHand hand, ItemStack held) {
        ItemStack real = Cultures.real(held); // a bottled culture brews as the ingredient in it
        if (brew(level(), real).isEmpty()) {
            // nothing for it: the click goes on to whatever else it does, and it lets them know
            if (!level().isClientSide && hand == InteractionHand.MAIN_HAND && !show.busy() && brew(level(), Cultures.real(player.getOffhandItem())).isEmpty() && !(held.getItem() instanceof net.minecraft.world.item.SpawnEggItem)) {
                refuse();
                level().playSound(null, blockPosition(), ModSounds.END_BREWER_REFUSE.get(), SoundSource.NEUTRAL, 0.7F, 1.1F);
            }
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide) return InteractionResult.SUCCESS;
        startBrew(real, false);
        ItemStack given = held.copyWithCount(1);
        boolean bottle = held.is(ModBrewer.BOTTLED_CULTURE.get());
        held.consume(1, player);
        if (bottle && !player.hasInfiniteMaterials()) {
            ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
            if (held.isEmpty()) player.setItemInHand(hand, empty);
            else if (!player.getInventory().add(empty)) player.drop(empty, false);
        }
        show.take(given, player, true);
        return InteractionResult.SUCCESS;
    }

    private void calm() {
        setFeral(false);
        playAction("demonstrate"); // it shows off its bulb to whoever calmed it
        if (level() instanceof ServerLevel sl) sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), getX(), getY() + getBbHeight(), getZ(), 6, 0.3, 0.2, 0.3, 0.0);
        level().playSound(null, blockPosition(), ModSounds.END_BREWER_DRINK.get(), SoundSource.NEUTRAL, 0.8F, 1.15F);
    }

    /**
     * What it leaves when killed: every clump it holds ready, or the brew it was at as one clump, or, with nothing in it, a
     * clump of the Awkward base all its brews start from.
     */
    @Override
    protected void dropCustomDeathLoot(ServerLevel sl, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(sl, source, byPlayer);
        if (this instanceof Ingestor) return; // spills its culture
        boolean full = potion != null && state() != IDLE;
        int n = !full ? EndOverhaulConfig.brewerEmptyDrop() : state() == READY ? clumps : EndOverhaulConfig.brewerBrewingDrop();
        if (n > 0) spawnAtLocation(full ? clumpsOf(potion, n) : PotionClumpItem.of(Potions.AWKWARD, n), getBbHeight() * 0.5F);
        empty(); // out of its bulb, as it falls
    }

    private void empty() {
        potion = null;
        budding = false;
        wildBrew = false;
        clumps = 0;
        show.emptied();
        entityData.set(DATA_GUNPOWDER, 0);
        entityData.set(DATA_OVERFULL, false);
        entityData.set(DATA_FUSE, 0);
        entityData.set(DATA_STATE, IDLE);
        entityData.set(DATA_COLOR, 0x7FB8FF);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isAlive()) overfull.tick();
        if (isRemoved()) return; // it burst
        if (!(level() instanceof ServerLevel sl)) return;
        if (overfillSoon && (tickCount < 2 || tickCount % 20 == 0)) {
            // as soon as there is room for it: a broken cage has none
            if (!feral() || Overfull.wildBeside(this, random)) overfillSoon = false;
        }
        if (catchTicks > 0) catchTicks--;
        if (change() != STEADY && isAlive()) {
            changing(sl, ++changeTicks);
            if (change() == LEAVING && changeTicks >= leaveTicks() + BLEND) {
                changed(sl);
                if (isRemoved()) return;
                setChange(STEADY); // something stopped it: it stays as it is
            } else if (change() == ARRIVING && changeTicks >= arriveTicks()) {
                setChange(STEADY);
                io.github.rowena151.endoverhaul.alive.Minds.welcome(this); // small again: one of the others comes to see who it is
            }
        }
        if (feral() && isLeashed()) {
            if (overfull() && getLeashHolder() instanceof Player p) overfull.ledBy(p); // as full as ever, but after someone else
            calm();
        } // led home on a lead, it settles
        if (isBaby() && --growTicks <= 0) setBaby(false);
        show.tick(sl);
        // Brewing runs on its own clock (a NoAI Brewer still brews).
        if (state() != BREWING) return;
        if (tickCount % 20 == 0 || tickCount < 2)
            inDomain = sl.dimension() == Level.END && io.github.rowena151.endoverhaul.domain.Domains.isActive(sl, getX(), getZ());
        // The living demonstration: it fizzes in the potion's own effect colour while it works, by how far on it is.
        show.brewing(sl, brewTicks, inDomain ? EndOverhaulConfig.brewerDomainSpeed() : 1.0);
        // Faster in a living domain: whole ticks, with the fraction carried over.
        speedCarry += inDomain ? EndOverhaulConfig.brewerDomainSpeed() : 1.0;
        int step = (int) speedCarry;
        speedCarry -= step;
        brewTicks -= step;
        if (brewTicks <= 0 && budding) {
            bud(sl);
            return;
        }
        if (brewTicks <= 0) {
            clumps = wildBrew ? 1 : EndOverhaulConfig.brewerClumps();
            wildBrew = false;
            entityData.set(DATA_STATE, READY);
            show.done();
        }
    }

    /** For game tests (the superflat test world has no domains): treat the Brewer's spot as breathy on this thread. */
    public static final ThreadLocal<Boolean> BREATHY_FOR_TESTS = new ThreadLocal<>();

    /** Swollen with enough breath: it becomes an Ingestor where it stands. */
    private void growUp(ServerLevel sl) {
        if (!sl.noCollision(this, ModBrewer.INGESTOR.get().getDimensions().makeBoundingBox(position()))) return; // walled in meanwhile: it stays small, and the next gel tries again
        Ingestor i = become(ModBrewer.INGESTOR.get(), false);
        if (i == null) return;
        sl.playSound(null, i.blockPosition(), ModSounds.END_BREWER_SWELL.get(), SoundSource.NEUTRAL, 1.4F, 1.0F);
        io.github.rowena151.endoverhaul.alive.Minds.duck(i);
        sl.sendParticles(ParticleTypes.DRAGON_BREATH, i.getX(), i.getY() + 1.5, i.getZ(), 60, 1.2, 1.2, 1.2, 0.02);
    }

    /** The end of brewing itself: a baby Brewer splits off beside it. */
    private void bud(ServerLevel sl) {
        empty();
        nextBud = sl.getGameTime() + EndOverhaulConfig.brewerBudCooldown();
        EndBrewer baby = ModBrewer.END_BREWER.get().create(sl);
        if (baby == null) return;
        baby.setBaby(true);
        BlockPos at = blockPosition();
        if (sl.getBlockState(at).is(ModBrewer.BREWER_CAGE.get()) && !sl.getBlockState(at).getValue(BrewerCageBlock.BROKEN)) {
            // Caged: the bud squeezes out between the bars, to the first open side.
            boolean out = false;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
                BlockPos side = at.relative(d);
                baby.moveTo(side.getX() + 0.5, side.getY(), side.getZ() + 0.5, random.nextFloat() * 360, 0);
                if (sl.noCollision(baby) && !sl.getBlockState(side.below()).getCollisionShape(sl, side.below()).isEmpty()) {
                    out = true;
                    break;
                }
            }
            if (!out) baby.moveTo(getX(), getY(), getZ(), baby.getYRot(), 0);
        } else {
            float a = random.nextFloat() * (float) (Math.PI * 2);
            baby.moveTo(getX() + Math.cos(a) * 0.6, getY(), getZ() + Math.sin(a) * 0.6, random.nextFloat() * 360, 0);
            if (!sl.noCollision(baby)) baby.moveTo(getX(), getY(), getZ(), baby.getYRot(), 0);
        }
        baby.setPersistenceRequired();
        sl.addFreshEntity(baby);
        show.budded(baby);
        sl.playSound(null, blockPosition(), ModSounds.END_BREWER_BUD.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        sl.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | BUD_COLOR), getX(), getY() + 0.5, getZ(), 10, 0.4, 0.3, 0.4, 1.0);
    }

    // ---- kept: a domesticated creature, saved like a pet ----

    @Override
    public boolean removeWhenFarAway(double distance) {
        // Short of where the land stops ticking, or it would be saved there and never leave. The distance comes squared.
        int ticks = level() instanceof ServerLevel sl ? sl.getServer().getPlayerList().getSimulationDistance() * 16 : 128;
        double stay = Math.max(32, Math.min(EndOverhaulConfig.wildBrewerStay(), ticks - 32));
        return distance > stay * stay && looseWild(); // a wild one nobody has dealt with wanders off; every other is kept
    }

    @Override
    public boolean requiresCustomPersistence() {
        return !looseWild(); // kept like a pet, and out of the spawn cap's count of wild creatures
    }

    /** Come by itself, out in the wild (T13a, {@link WildBrewerSpawner}). */
    private boolean loose;

    public void setLoose(boolean loose) {
        this.loose = loose;
    }

    /** A wild one nobody has calmed, led, named or fed yet: it may despawn like any wild creature. */
    public boolean looseWild() {
        return loose && untouched() && !isLeashed() && !hasCustomName();
    }

    /** Not yet dealt with by a player (a Brewer: still feral). */
    protected boolean untouched() {
        return feral();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BrewState", state());
        tag.putInt("BrewTicks", brewTicks);
        tag.putInt("Clumps", clumps);
        tag.putBoolean("Budding", budding);
        tag.putBoolean("Feral", feral());
        if (wildBrew) tag.putBoolean("WildBrew", true);
        if (nextWild > 0) tag.putLong("NextWild", nextWild);
        if (loose) tag.putBoolean("Loose", true);
        tag.putLong("NextBud", nextBud);
        tag.putInt("BreathFed", breathFed());
        tag.putInt("Gunpowder", gunpowder());
        if (overfillSoon) tag.putBoolean("OverfillSoon", true);
        if (overfull()) {
            tag.putBoolean("Overfull", true);
            overfull.save(tag);
        }
        if (change() == LEAVING) tag.putBoolean("Changing", true);
        if (isBaby()) tag.putInt("GrowTicks", growTicks);
        if (potion != null) potion.unwrapKey().ifPresent(k -> tag.putString("Potion", k.location().toString()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        brewTicks = tag.getInt("BrewTicks");
        clumps = tag.getInt("Clumps");
        setFeral(tag.getBoolean("Feral"));
        loose = tag.getBoolean("Loose");
        nextBud = tag.getLong("NextBud");
        wildBrew = tag.getBoolean("WildBrew");
        nextWild = tag.getLong("NextWild");
        overfillSoon = tag.getBoolean("OverfillSoon");
        entityData.set(DATA_SWELL, Math.max(0, tag.getInt("BreathFed")));
        setChange(tag.getBoolean("Changing") ? LEAVING : STEADY); // caught mid-change: it starts over
        budding = false;
        entityData.set(DATA_BABY, tag.contains("GrowTicks"));
        growTicks = tag.contains("GrowTicks") ? Math.max(1, tag.getInt("GrowTicks")) : 0;
        boolean wasBudding = tag.getBoolean("Budding");
        potion = null;
        if (tag.contains("Potion")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Potion"));
            if (id != null) potion = BuiltInRegistries.POTION.getHolder(id).orElse(null);
        }
        int s = tag.getInt("BrewState");
        if (wasBudding && s == BREWING && brewTicks > 0) {
            budding = true;
            entityData.set(DATA_STATE, BREWING);
            entityData.set(DATA_COLOR, BUD_COLOR);
            return;
        }
        // A state it could never leave (no potion, an unknown state, ready with nothing to take) is an empty Brewer.
        if (potion == null || s <= IDLE || s > READY || (s == READY && clumps <= 0 && brewTicks <= 0) || (s == BREWING && brewTicks <= 0 && clumps < 0)) empty();
        else {
            entityData.set(DATA_STATE, s);
            entityData.set(DATA_COLOR, new PotionContents(potion).getColor());
            entityData.set(DATA_GUNPOWDER, Math.max(0, tag.getInt("Gunpowder")));
            entityData.set(DATA_OVERFULL, tag.getBoolean("Overfull") && s == READY && canOverfill());
            overfull.load(tag);
        }
        if (state() == READY) show.allThere();
        refreshDimensions();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return state() == BREWING ? ModSounds.END_BREWER_BREW.get() : ModSounds.END_BREWER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.END_BREWER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.END_BREWER_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(ModSounds.END_BREWER_STEP.get(), 0.5F, 1.0F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return state() == BREWING ? 80 : 300;
    }
}
