package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.phys.AABB;

/**
 * One cluster's dragon: vanilla's sounds and attacks with the mod's own model (GeckoLib), flying around its own perch
 * instead of the End's origin. It belongs to a lattice cell and reports its death to {@link ClusterFights}, which owns
 * the fight around it. Its animations follow the synced fight phase; one-shots (hurt, a shed scale, the resummon) are
 * triggered from the server.
 */
public class ClusterDragon extends EnderDragon implements software.bernie.geckolib.animatable.GeoEntity {
    private static final String ACTION = "action";
    private static final software.bernie.geckolib.animation.RawAnimation SOAR = loop("soar"), FLY = loop("fly"), HOVER = loop("hover"),
            FLY_LOOSE = loop("fly_loose"), FLY_LAZY = loop("fly_lazy"), PERCH = loop("perch_idle"), HEAL = loop("crystal_heal"),
            // the wind-up telegraphs the charge before the dragon commits to it
            CHARGE = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("charge_windup")).thenLoop(name("charge")),
            REST = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("lie_down")).thenLoop(name("rest_curled")),
            WAKE = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("wake_up")).thenLoop(name("perch_idle")),

            LAND = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("land")).thenLoop(name("perch_idle")),

            BREATH = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("breath")).thenLoop(name("perch_idle")),
            ROAR = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("roar")).thenLoop(name("perch_idle")),
            DEATH = software.bernie.geckolib.animation.RawAnimation.begin().thenPlayAndHold(name("death"));
    /** Its three wingbeats, and strafe and takeoff ending in each (index = {@link #wingbeat()}). */
    private static final String[] WINGBEATS = {"fly", "fly_loose", "fly_lazy"};
    private static final software.bernie.geckolib.animation.RawAnimation[] STRAFES = new software.bernie.geckolib.animation.RawAnimation[3],
            TAKEOFFS = new software.bernie.geckolib.animation.RawAnimation[3];
    static {
        for (int i = 0; i < 3; i++) {
            STRAFES[i] = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("strafe")).thenLoop(name(WINGBEATS[i]));
            TAKEOFFS[i] = software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name("takeoff")).thenLoop(name(WINGBEATS[i]));
        }
    }

    /** Game time the dragon was reborn on the Heart, or -1 (synced once): it rises from the Heart before it flies. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Long> REBORN_AT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.LONG);
    private static final int REBORN_TICKS = 80;
    /** Curled up on its perch while no one is near (synced; the client plays lie_down then rest_curled). */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> RESTING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ClusterDragon.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Client: ticks of wake_up still to play after resting ends. Server: ticks no player has been near. */
    private int wakeTicks, aloneTicks;
    /** wake_up's length (3.4 s): it stays sitting while it wakes, then roars. */
    private static final int WAKE_TICKS = 68;
    /** Server: ticks left of waking up before it attacks. */
    private int waking;
    private static final software.bernie.geckolib.animation.RawAnimation RESUMMON =
            software.bernie.geckolib.animation.RawAnimation.begin().thenPlay("animation.cluster_dragon.resummon").thenLoop("animation.cluster_dragon.fly");
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache geoCache = software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    private static String name(String anim) {
        return "animation.cluster_dragon." + anim;
    }

    private static software.bernie.geckolib.animation.RawAnimation loop(String anim) {
        return software.bernie.geckolib.animation.RawAnimation.begin().thenLoop(name(anim));
    }

    /** The base animation for a fight phase (synced to clients by vanilla). */
    private software.bernie.geckolib.animation.RawAnimation forPhase() {
        if (isDeadOrDying()) return DEATH;
        if (rebornTicks() < REBORN_TICKS) return RESUMMON;
        var phase = getPhaseManager().getCurrentPhase().getPhase();
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN) return SOAR; // its circle over the Eyrie: a slow soar that rolls by itself
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER) return STRAFES[wingbeat()];
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH
                || phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING) return HOVER;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING) return LAND;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.TAKEOFF) return TAKEOFFS[wingbeat()];
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) return entityData.get(RESTING) ? REST : wakeTicks > 0 ? WAKE : PERCH;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_FLAMING) return BREATH;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING) return ROAR;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER) return CHARGE;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING) return DEATH;
        int pick = wingbeat();
        return pick == 0 ? FLY : pick == 1 ? FLY_LOOSE : FLY_LAZY;
    }

    /**
     * Whether a crystal is healing it now. Vanilla points nearestCrystal at any crystal within 32 blocks, on the client
     * too, whether or not it heals; the overlay drives head and chest, so it must play only while the beam mends a
     * wound, or it holds the head in the healing pose through every other move near the pillars.
     */
    private boolean healing() {
        return nearestCrystal != null && !nearestCrystal.isRemoved() && !isDeadOrDying() && getHealth() < getMaxHealth();
    }

    /** Ordinary flight: one of three wingbeats, changing every half minute or so, so it never reads as one loop. */
    private int wingbeat() {
        return (int) Math.floorMod((level().getGameTime() / 600) * 31 + getId(), 3L);
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "base", 6, state -> state.setAndContinue(forPhase())));
        // Laid over any pose while an End Crystal's beam heals it: the heart plates open and the chest pulses.
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "heal", 6,
                state -> healing() ? state.setAndContinue(HEAL) : software.bernie.geckolib.animation.PlayState.STOP));
        var action = new software.bernie.geckolib.animation.AnimationController<>(this, ACTION, 3,
                state -> software.bernie.geckolib.animation.PlayState.STOP);
        for (String a : new String[] {"hurt", "shed_scale"})
            action.triggerableAnim(a, software.bernie.geckolib.animation.RawAnimation.begin().thenPlay(name(a)));
        controllers.add(action);
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(REBORN_AT, -1L);
        builder.define(RESTING, false);
    }

    /** Marks a dragon just reborn on the Heart: its first seconds play the resummon (a start time, so a late watcher
     *  sees the right part of it and nothing is sent each tick). */
    public void markReborn() {
        entityData.set(REBORN_AT, level().getGameTime());
    }

    /** Ticks since the dragon was reborn on the Heart (a large number if it never was). */
    private long rebornTicks() {
        long at = entityData.get(REBORN_AT);
        return at < 0 ? Long.MAX_VALUE : level().getGameTime() - at;
    }

    /** Plays a one-shot (hurt, shed_scale) on every watching client. */
    public void playAction(String anim) {
        if (!level().isClientSide && !isDeadOrDying()) triggerAnim(ACTION, anim);
    }

    @Override
    protected boolean reallyHurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = super.reallyHurt(source, amount);
        if (hurt) playAction("hurt");
        return hurt;
    }
    private CellPos cell = new CellPos(0, 0);
    private int crystals;
    private long crystalsCountedAt = Long.MIN_VALUE;

    public ClusterDragon(EntityType<? extends EnderDragon> type, Level level) {
        super(type, level);
        // EnderDragon's constructor hands EntityType.ENDER_DRAGON to Entity whatever type it is given: put ours back,
        // or the dragon saves as minecraft:ender_dragon and every client builds (and renders) a vanilla dragon.
        // Size and attributes were built from ENDER_DRAGON: the cluster type is registered with the same (16 x 8,
        // vanilla dragon attributes), and must stay so while this swap is how the type is set.
        ((io.github.rowena151.endoverhaul.mixin.EntityTypeFieldAccessor) this).endoverhaul$setType(type);
        refreshDimensions();
    }

    /** Client: how far the model is lowered (blocks), eased between flight (the flight animations lift the body) and
     *  standing poses so a phase change never jumps. */
    private float drop, dropO;
    /** Blocks the standing model is lowered in flight, so its body (lifted by the flight animations) meets the hitbox. */
    public static final float DROP = 4.5F;

    public float renderDrop(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, dropO, drop);
    }

    /** True while the base animation flies (the body lifted above the root): hovering counts, landing does not. */
    private boolean flyingPose() {
        if (isDeadOrDying()) return true;
        var phase = getPhaseManager().getCurrentPhase().getPhase();
        return phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_FLAMING
                && phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING
                && rebornTicks() >= REBORN_TICKS; // the resummon rises from the Heart in a standing pose
    }

    public CellPos cell() {
        return cell;
    }

    public void setCell(CellPos cell) {
        this.cell = cell;
    }

    /** Live crystals on this perch's pillars, counted at most once a second. */
    public int crystalsAlive() {
        long now = level().getGameTime();
        if (now - crystalsCountedAt >= 20) {
            BlockPos o = getFightOrigin();
            int r = EndOverhaulConfig.pillarRing() + 12;
            crystals = level().getEntitiesOfClass(EndCrystal.class, new AABB(o).inflate(r, 96, r)).size();
            crystalsCountedAt = now;
        }
        return crystals;
    }

    /** Vanilla's 24 flight nodes (rings of 60, 40 and 20), centered on the perch and never below it. */
    @Override
    public int findClosestNode() {
        Node[] nodes = ((EnderDragonAccessor) this).endoverhaul$nodes();
        if (nodes[0] == null) {
            BlockPos o = getFightOrigin();
            for (int i = 0; i < 24; i++) {
                int up = 5, x, z;
                if (i < 12) {
                    x = Mth.floor(60.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 12) * i)));
                    z = Mth.floor(60.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 12) * i)));
                } else if (i < 20) {
                    x = Mth.floor(40.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 8) * (i - 12))));
                    z = Mth.floor(40.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 8) * (i - 12))));
                    up += 10;
                } else {
                    x = Mth.floor(20.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 4) * (i - 20))));
                    z = Mth.floor(20.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 4) * (i - 20))));
                }
                int ground = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(o.getX() + x, 0, o.getZ() + z)).getY();
                int y = Math.max(o.getY() + 10, ground + up);
                nodes[i] = new Node(o.getX() + x, y, o.getZ() + z);
            }
            int[] adj = ((EnderDragonAccessor) this).endoverhaul$nodeAdjacency();
            int[] vanilla = {6146, 8197, 8202, 16404, 32808, 32848, 65696, 131392, 131712, 263424, 526848, 525313, 1581057, 3166214,
                    2138120, 6373424, 4358208, 12910976, 9044480, 9706496, 15216640, 13688832, 11763712, 8257536};
            System.arraycopy(vanilla, 0, adj, 0, 24);
        }
        return findClosestNode(getX(), getY(), getZ());
    }

    /** The player who dealt the killing blow, kept through the 10 s death (vanilla forgets kill credit after 5 s). */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID slayer;

    @org.jetbrains.annotations.Nullable
    public java.util.UUID slayer() {
        return slayer;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource src) {
        if (slayer == null && !isRemoved()) {
            net.minecraft.world.entity.Entity by = src.getEntity() != null ? src.getEntity() : getKillCredit();
            // A machine's fake player never counts: no real player could then ever lift the Heart.
            if (by instanceof net.minecraft.world.entity.player.Player pl && !(pl instanceof net.neoforged.neoforge.common.util.FakePlayer)) {
                slayer = pl.getUUID();
                if (pl instanceof net.minecraft.server.level.ServerPlayer sp) awardVanillaKill(sp);
            }
        }
        super.die(src);
    }

    /** The vanilla dragon is cut, so nothing in the world is a minecraft:ender_dragon: a cluster dragon's slayer earns
     *  the advancements vanilla gives for one (Free the End, which opens its branch, and its line in Monsters Hunted). */
    public static void awardVanillaKill(net.minecraft.server.level.ServerPlayer p) {
        award(p, "end/kill_dragon", "killed_dragon");
        award(p, "adventure/kill_all_mobs", "minecraft:ender_dragon");
    }

    private static void award(net.minecraft.server.level.ServerPlayer p, String advancement, String criterion) {
        var holder = p.server.getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(advancement));
        if (holder != null) p.getAdvancements().award(holder, criterion);
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean first = !isRemoved();
        super.remove(reason);
        if (!first || !(level() instanceof ServerLevel server)) return;
        if (reason == RemovalReason.KILLED) ClusterFights.onKilled(server, this);
        else if (reason == RemovalReason.DISCARDED) ClusterFights.onDiscarded(server, this);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            dropO = drop;
            float target = flyingPose() ? DROP : 0.0F;
            drop += (target - drop) * 0.12F; // about a second and a half from standing to flight, as land and takeoff run
        }
        // A dragon that is not its cluster's recorded dragon (a stale copy reloaded with an old chunk, or a leftover
        // in a slain domain) leaves, so a cluster never has two.
        if (level() instanceof ServerLevel server && tickCount % 100 == 0 && dragonDeathTime == 0 && !ClusterFights.isCurrent(server, this)) {
            discard();
            return;
        }
        if (level() instanceof ServerLevel server && dragonDeathTime == 0 && tickCount % EndOverhaulConfig.xpTrailInterval() == 0) trailXp(server);
        if (level().isClientSide) {
            if (resting && !entityData.get(RESTING)) wakeTicks = WAKE_TICKS;
            else if (wakeTicks > 0) wakeTicks--;
            resting = entityData.get(RESTING);
        } else if (dragonDeathTime == 0 && rebornTicks() >= REBORN_TICKS && tickCount % 20 == 0) restCycle();
    }

    /** Sits and curls up now, where it is (tests and the client tour); it stays down while no player is near. */
    public void restNow() {
        getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        {
            aloneTicks = EndOverhaulConfig.dragonRestAfter();
            entityData.set(RESTING, true);
        }
    }

    public boolean isResting() {
        return entityData.get(RESTING);
    }

    /** Wakes a resting dragon: it uncurls where it lies (wake_up), then roars and takes up the fight. */
    public void wake() {
        if (level().isClientSide || !entityData.get(RESTING)) return;
        entityData.set(RESTING, false);
        aloneTicks = 0;
        if (getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) {
            waking = WAKE_TICKS;
            playSound(net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, 6.0F, 0.7F);
        }
    }

    /** Anything a player does to it wakes it, even what its sitting pose shrugs off (arrows), or a crystal shot. */
    @Override
    public boolean hurt(net.minecraft.world.entity.boss.EnderDragonPart part, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getEntity() instanceof net.minecraft.world.entity.player.Player) wake();
        return super.hurt(part, source, amount);
    }

    @Override
    public void onCrystalDestroyed(EndCrystal crystal, BlockPos pos, net.minecraft.world.damagesource.DamageSource source) {
        if (source.getEntity() instanceof net.minecraft.world.entity.player.Player) wake();
        super.onCrystalDestroyed(crystal, pos, source);
    }

    /** Client: whether it was resting last tick. */
    private boolean resting;

    /**
     * Left alone, the dragon goes home and sleeps: after {@code dragon.restAfter} ticks with no player within
     * {@code dragon.wakeRadius} of its perch it lands there and curls up; a player coming near wakes it, and it takes
     * off. Vanilla would circle the empty Eyrie forever.
     */
    private void restCycle() {
        BlockPos o = getFightOrigin();
        double r = EndOverhaulConfig.dragonWakeRadius();
        boolean near = !level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new AABB(o).inflate(r, 128, r),
                p -> p.isAlive() && !p.isSpectator()).isEmpty();
        aloneTicks = near ? 0 : aloneTicks + 20;
        var phases = getPhaseManager();
        var phase = phases.getCurrentPhase().getPhase();
        if (waking > 0) {
            if (phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) waking = 0;
            else if ((waking -= 20) <= 0) phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_ATTACKING); // vanilla's roar, then the fight
            else if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan)
                scan.endoverhaul$setScanningTime(0);
            return;
        }
        if (entityData.get(RESTING)) {
            if (near || phase != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) wake();
            else if (phases.getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.SittingScanningAccessor scan)
                scan.endoverhaul$setScanningTime(0); // keeps vanilla's scan from taking off
            return;
        }
        if (near || aloneTicks < EndOverhaulConfig.dragonRestAfter()) return;
        if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN) phases.setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.LANDING_APPROACH);
        else if (phase == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING) entityData.set(RESTING, true);
    }

    /** Flying over the Roost, the dragon trails XP: standing in the most dangerous part of the domain is paid for. */
    public boolean trailXp(ServerLevel server) {
        if (getPhaseManager().getCurrentPhase().isSitting()) return false;
        BlockPos o = getFightOrigin();
        int r = EndOverhaulConfig.roostRadius();
        if (!DragonArena.inRoost(getX(), getZ(), o.getX(), o.getZ(), r)) return false;
        // Paid to whoever stands in the Roost: no one there, no XP.
        boolean someone = false;
        for (var p : server.players()) {
            if (!p.isSpectator() && DragonArena.inRoost(p.getX(), p.getZ(), o.getX(), o.getZ(), r)) {
                someone = true;
                break;
            }
        }
        if (!someone) return false;
        net.minecraft.world.entity.ExperienceOrb.award(server, position().add(0, -2, 0), EndOverhaulConfig.xpTrailValue());
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Cell", cell.key());
        BlockPos o = getFightOrigin();
        tag.putIntArray("Perch", new int[] {o.getX(), o.getY(), o.getZ()});
        if (slayer != null) tag.putUUID("Slayer", slayer);
        if (entityData.get(RESTING)) tag.putBoolean("Resting", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cell = CellPos.fromKey(tag.getLong("Cell"));
        int[] p = tag.getIntArray("Perch");
        if (p.length == 3) setFightOrigin(new BlockPos(p[0], p[1], p[2]));
        if (tag.hasUUID("Slayer")) slayer = tag.getUUID("Slayer");
        if (tag.getBoolean("Resting")) {
            entityData.set(RESTING, true);
            aloneTicks = EndOverhaulConfig.dragonRestAfter();
        }
    }
}
