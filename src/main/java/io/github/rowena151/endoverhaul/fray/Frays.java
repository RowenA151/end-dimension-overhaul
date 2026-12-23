package io.github.rowena151.endoverhaul.fray;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.config.AberrantConfig;
import io.github.rowena151.endoverhaul.config.FrayConfig;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.mixin.EnderManTeleportInvoker;
import io.github.rowena151.endoverhaul.mixin.LastHurtByPlayerAccessor;
import io.github.rowena151.endoverhaul.pinstone.Dodge;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.sling.Clinging;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The End's creatures turned on each other (Rowen 2026-12-22, docs/12): one hit by another's shot, swing, leap or dive goes
 * for whoever did it, in its own way of fighting, and leaves the player it was after until one of the two is dead, out of
 * reach or struck by a player. So whoever stands aside at the right moment, or knocks one into another, has them fight; what
 * dies of it is theirs. The creatures' own attacks look for who else is in their way through {@link Strays}.
 *
 * <p>Who does what is in three tags: {@link #FIGHTS}, {@link #TIMID} (struck, they flee or call as they always do) and
 * {@link #APART} (the dragons and the Threshold Keeper, who neither turn on anyone here nor are turned on). The tags
 * {@code fray/side/*} say who stands together: one side's creatures never fight each other, and help each other.
 */
public final class Frays {
    private Frays() {}

    public static final TagKey<EntityType<?>> FIGHTS = tag("fights"), TIMID = tag("timid"), APART = tag("apart");
    private static final String SIDE = "fray/side/";
    /** A fight in which its own ways make it drop its foe this often without a blow between is over. */
    private static final int LET_GO = 4;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Grudge>> GRUDGE = ATTACHMENTS.register("grudge", () -> AttachmentType.builder(Grudge::new).build());

    /** The creatures of each level with something to keep up: a foe, a rest, a daze, a flight (server thread). */
    private static final Map<ServerLevel, Set<Mob>> BUSY = new WeakHashMap<>();
    /** Two are crashing into each other now: the knocks of that send no one flying into a third. */
    private static boolean crashing;

    /** Is the damage being dealt now that of one flung into another? */
    public static boolean crashing() {
        return crashing;
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("fray/" + name));
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Feuds::onHurt);
        NeoForge.EVENT_BUS.addListener(Feuds::onJoin);
        NeoForge.EVENT_BUS.addListener(Frays::onDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Frays::onImpact);
        NeoForge.EVENT_BUS.addListener(Frays::onTarget);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Frays::onKnockBack);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Frays::onDeath);
        NeoForge.EVENT_BUS.addListener(Frays::onTick);
    }

    // ---- who ----

    /** Does {@code e} turn on whoever strikes it? */
    public static boolean fights(Entity e) {
        if (e instanceof TearCube c && c.isTiny()) return false; // it can't hurt a thing
        return e.getType().is(FIGHTS) || e instanceof EnderMan && !apart(e);
    }

    public static boolean apart(Entity e) {
        return e.getType().is(APART);
    }

    /** One of the End's creatures, of any temper. */
    public static boolean known(@Nullable Entity e) {
        return e instanceof Mob && (e.getType().is(FIGHTS) || e.getType().is(TIMID) || e.getType().is(APART) || e instanceof EnderMan);
    }

    /** Of one kind or one side, who forgive each other. */
    public static boolean kin(Entity a, Entity b) {
        return kin(a.getType(), b.getType());
    }

    /** The same for kinds: do they share one of the tags {@code fray/side/*}? A kind may be on several sides, or on none. */
    public static boolean kin(EntityType<?> a, EntityType<?> b) {
        return a == b || a.getTags().anyMatch(t -> t.location().getPath().startsWith(SIDE) && b.is(t));
    }

    @Nullable
    static Grudge peek(@Nullable Entity e) {
        return e != null && e.hasData(GRUDGE) ? e.getData(GRUDGE) : null;
    }

    static Grudge of(Mob m) {
        return m.getData(GRUDGE);
    }

    /** The creature {@code m} fights because of this, or null. */
    @Nullable
    public static Mob foe(Mob m) {
        Grudge g = peek(m);
        return g == null ? null : g.foe;
    }

    public static boolean dazzled(Mob m) {
        Grudge g = peek(m);
        return g != null && m.level().getGameTime() < g.dazzledUntil;
    }

    static void busy(Mob m) {
        if (m.level() instanceof ServerLevel l) BUSY.computeIfAbsent(l, x -> Collections.newSetFromMap(new WeakHashMap<>())).add(m);
    }

    // ---- for other code ----

    /** {@code who} goes for {@code on}, whom {@code by} set it on (null: nobody). False if it won't. */
    public static boolean setOn(Mob who, LivingEntity on, @Nullable Player by) {
        if (by != null) stir(who, by);
        if (!(on instanceof Mob foe) || !takesUp(who, foe)) return false;
        begin(who, foe);
        Grudge g = of(who);
        return g.foe == foe || g.lastBlow == who.level().getGameTime();
    }

    /** For {@code ticks} it does not know a player from anyone else: it forgets whom it was after and strikes at whatever creature is nearest. */
    public static void dazzle(Mob who, int ticks, @Nullable Player by) {
        if (!FrayConfig.enabled() || apart(who) || !(who.level() instanceof ServerLevel)) return;
        if (by != null) stir(who, by);
        Grudge g = of(who);
        g.foe = null;
        g.before = null;
        g.restUntil = 0;
        g.dazzledUntil = who.level().getGameTime() + ticks;
        if (who instanceof NeutralMob n) n.stopBeingAngry();
        who.setTarget(null);
        busy(who);
    }

    /** {@code by} had a hand in what becomes of {@code who}: a kill it makes or suffers soon is theirs. */
    public static void stir(LivingEntity who, @Nullable Player by) {
        if (by == null || !(who instanceof Mob m) || who.level().isClientSide) return;
        Grudge g = of(m);
        g.hand = by.getUUID();
        g.handAt = m.level().getGameTime();
        Feuds.off(m);
    }

    /** {@code who} was thrown (its speed is set already): whoever it hits on the way is hurt, and so is it. */
    public static void fling(Mob who, @Nullable Player by) {
        if (by != null) stir(who, by);
        flung(who, who.getDeltaMovement().horizontalDistance());
    }

    /** It drops its foe for good (it may not follow them, say). */
    public static void forget(Mob who) {
        Grudge g = peek(who);
        if (g != null) g.foe = null;
    }

    // ---- struck ----

    private static void onDamage(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof Mob v) || v.level().isClientSide) return;
        Entity by = e.getSource().getEntity();
        if (by instanceof Player p) {
            if (!known(v)) return;
            stir(v, p);
            Grudge g = of(v);
            g.restUntil = 0;
            if (g.foe != null && !dazzled(v)) { // you broke in: now it is you again
                g.foe = null;
                if (fights(v) && v.canAttack(p)) v.setTarget(p);
            }
        } else if (by instanceof Mob a && a != v) {
            blow(v, a);
            Feuds.struck(v, a);
        }
    }

    /** An Enderman is gone before a shot arrives, and a Chainbound Crawler turns it aside: unhurt, they still saw who shot. */
    private static void onImpact(ProjectileImpactEvent e) {
        if (e.getRayTraceResult() instanceof EntityHitResult hit && (hit.getEntity() instanceof EnderMan || hit.getEntity() instanceof ChainboundCrawler)
                && !hit.getEntity().level().isClientSide && e.getProjectile().getOwner() instanceof Mob a && a != hit.getEntity()) blow((Mob) hit.getEntity(), a);
    }

    /** {@code a} struck {@code v}, or tried to. */
    private static void blow(Mob v, Mob a) {
        if (!FrayConfig.enabled() || apart(a) || apart(v)) return;
        if (v.getType() == EntityType.ENDERMAN && !known(a)) return; // in the Overworld it stays as vanilla has it
        if (Feuds.settled(v, a)) return; // a blow that was on its way when one gave way
        long now = v.level().getGameTime();
        Grudge his = peek(a);
        if (his != null && his.foe == v) {
            his.lastBlow = now;
            his.letGo = 0;
        }
        Grudge g = peek(v);
        if (g != null && g.foe == a) {
            g.lastBlow = now;
            g.letGo = 0;
            g.blind = false; // it struck back: that is a fight, daze or none
            return;
        }
        if (!takesUp(v, a) || g != null && !FrayRules.turns(g.foe != null && !g.blind, now, g.lastBlow, FrayConfig.holdTicks())) return;
        boolean calm = g == null || g.foe == null;
        begin(v, a);
        if (calm && of(v).feud != a && !Clinging.clings(a)) { // one on its back is its own trouble: it shakes that off
            aid(v, a);
            Minds.commotion((ServerLevel) v.level(), v.position(), FrayConfig.witnessRange());
        }
    }

    /** Those of {@code v}'s side near it who have nobody to fight come to its help. */
    private static void aid(Mob v, Mob a) {
        double r = FrayConfig.aidRange();
        int most = FrayConfig.aidMost();
        if (r <= 0 || most <= 0 || v instanceof Wyrm || v instanceof BreathGrazer) return; // those two see to it themselves
        if (!fights(a) || Strays.kept(a) || trial(a) != trial(v)) return; // not on the First, a player's own or the Overworld's creatures
        Grudge his = of(v);
        v.level().getEntitiesOfClass(Mob.class, v.getBoundingBox().inflate(r), m -> m != v && m != a && kin(m, v) && trial(m) == trial(v) && !m.isNoAi() && !(m instanceof Wyrm) && !Strays.kept(m)
                        && m.getTarget() == null && !dazzled(m) && (peek(m) == null || of(m).foe == null && of(m).feud == null && !(of(m).shunned == a && m.level().getGameTime() < of(m).shunUntil))
                        && m.distanceToSqr(v) <= r * r && takesUp(m, a) && m.hasLineOfSight(v))
                .stream().sorted(Comparator.comparingDouble(v::distanceToSqr)).limit(most).forEach(m -> {
                    begin(m, a);
                    Grudge g = of(m);
                    if (g.foe == null || g.handAt >= his.handAt) return;
                    g.hand = his.hand; // whoever had a hand in the one had a hand in this
                    g.handAt = his.handAt;
                });
    }

    /** Is it one of a trial's wave? Those and the creatures outside stay out of each other's fights. */
    private static boolean trial(Mob m) {
        return m.getTags().contains(TrialCoreBlockEntity.MOB_TAG);
    }

    /** What a wait of {@code ticks} between two blows at {@code t} comes to: shorter when two creatures have it out. */
    public static int pace(Mob m, @Nullable LivingEntity t, int ticks) {
        return t != null && foe(m) == t ? (int) (ticks * FrayConfig.pace()) : ticks;
    }

    /** Would {@code v} fight {@code a} at all? Its own kind only if that was dazzled, or is. */
    static boolean takesUp(Mob v, Mob a) {
        return FrayConfig.enabled() && fights(v) && !apart(a) && v.isAlive() && a.isAlive() && a.level() == v.level() && v.level().getDifficulty() != Difficulty.PEACEFUL
                && (!kin(v, a) || dazzled(a) || dazzled(v)) && !v.isAlliedTo(a) && v.canAttack(a) && !v.isPassengerOfSameVehicle(a)
                && !(v.getControllingPassenger() instanceof Player);
    }

    static void begin(Mob v, Mob a) {
        Grudge g = of(v);
        if (g.foe == null && g.restUntil == 0) g.before = v.getTarget() instanceof Player p ? p : null;
        long now = v.level().getGameTime();
        g.foe = a;
        g.shunned = null;
        g.blinkAt = 0;
        g.nearest = v.distanceTo(a);
        g.lastBlow = now;
        g.letGo = 0;
        g.restUntil = 0;
        g.blind = false;
        if (goesFor(v, a)) busy(v);
        else g.foe = null;
    }

    /** Points {@code v} at {@code a}; false if it won't have it, or keeps the fight up by itself. */
    private static boolean goesFor(Mob v, Mob a) {
        if (v instanceof Wyrm w) { // it rears up and warns first
            w.provoke(a);
            return false;
        }
        if (v instanceof BreathGrazer z) { // the herd packs up
            z.provoke(a);
            return false;
        }
        if (v instanceof Custodian c && !c.onFloors(a.position(), 0)) return false;
        int hurt = v.hurtTime;
        v.hurtTime = Math.max(hurt, 10); // struck, or as good as: it wakes, and one asleep sees no one
        v.setTarget(a);
        if (v.getTarget() == a) return true;
        v.hurtTime = hurt;
        return false;
    }

    /** Whose fight this is: the player who hit either of the two last, if that was within {@code creditTicks}. */
    @Nullable
    private static UUID credit(Mob v, Mob a) {
        Grudge his = peek(a), mine = peek(v);
        return FrayRules.hand(mine == null ? null : mine.hand, mine == null ? 0 : mine.handAt, his == null ? null : his.hand, his == null ? 0 : his.handAt, v.level().getGameTime(), FrayConfig.creditTicks());
    }

    // ---- while it lasts ----

    /** Nothing takes its eyes off its foe, and the winner gets its breath, before it sees a player again. */
    private static void onTarget(LivingChangeTargetEvent e) {
        LivingEntity to = e.getNewAboutToBeSetTarget();
        if (!(e.getEntity() instanceof Mob m) || to == null || m.level().isClientSide || !FrayConfig.enabled()) return;
        if (to instanceof Mob t && t == m.getLastHurtByMob() && known(t) && known(m)
                && (apart(m) || apart(t) || kin(t, m) && !dazzled(t) && !dazzled(m))) { // a stray blow from there is forgiven
            e.setCanceled(true);
            return;
        }
        Grudge g = peek(m);
        if (g == null) return;
        long now = m.level().getGameTime();
        if (to == g.shunned && now < g.shunUntil) {
            e.setCanceled(true);
            return;
        }
        if (g.foe != null ? to != g.foe && g.foe.isAlive() : to instanceof Player && (now < g.restUntil || now < g.dazzledUntil)) e.setCanceled(true);
    }

    private static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Set<Mob> all = BUSY.get(level);
        if (all == null || all.isEmpty()) return;
        for (Mob m : List.copyOf(all)) if (m.isRemoved() || !m.isAlive() || m.level() != level || !keepUp(level, m, of(m))) all.remove(m);
    }

    /** One tick of {@code m}'s fight. False once there is nothing left to keep up. */
    private static boolean keepUp(ServerLevel level, Mob m, Grudge g) {
        long now = level.getGameTime();
        boolean on = Feuds.after(m, g, now);
        if (now <= g.flungUntil) on |= !crash(level, m, g);
        if (!m.isAlive()) return false;
        if (now < g.dazzledUntil) {
            on = true;
            if (g.foe == null && m.tickCount % 5 == 0) strikeOut(level, m, g);
        } else if (g.blind) end(m, g); // it sees again, and the other never minded
        if (g.foe != null) {
            Mob foe = g.foe;
            if (foe.isDeadOrDying()) {
                g.foe = null;
                g.restUntil = now + FrayConfig.breather();
                m.setTarget(null);
                m.getNavigation().stop();
                return true;
            }
            if (m.hasEffect(MobEffects.LEVITATION) || foe.hasEffect(MobEffects.LEVITATION)) g.lastBlow++; // it can't help hanging there
            double off = m.distanceTo(foe);
            if (off < g.nearest - 0.5) { // a slow one on its way there
                g.nearest = off;
                g.lastBlow = Math.max(g.lastBlow, now - FrayConfig.patience() / 2);
            }
            if (m.hasPassenger(foe) // it clings to its back, out of reach
                    || foe.isRemoved() || foe.level() != level || level.getDifficulty() == Difficulty.PEACEFUL || !m.canAttack(foe)
                    || off > Math.max(FrayConfig.range(), sight(m)) || FrayRules.tired(now, g.lastBlow, FrayConfig.patience())) end(m, g);
            else if (m.getTarget() != foe) {
                if (++g.letGo > LET_GO) end(m, g);
                else m.setTarget(foe);
            } else if (m instanceof EnderMan man) blinkBack(man, foe, g, now);
            return true;
        }
        if (g.restUntil > now) return true;
        if (g.restUntil != 0) end(m, g);
        return on;
    }

    /**
     * A shot sends an Enderman off as far as 32 blocks, often to where it can't walk back from: a moment later it is beside
     * its foe again, if it can teleport at all. (Vanilla has it do that for a player it is after, and for no one else.) An
     * Aberrant does so only from beyond the reach of its own blink, and never in the middle of one or dazed after it.
     */
    private static void blinkBack(EnderMan m, Mob foe, Grudge g, long now) {
        double far = FrayConfig.blinkRange();
        if (m instanceof Aberrant) far = Math.max(far, AberrantConfig.blinkMaxRange());
        boolean near = m.distanceToSqr(foe) <= far * far && (m instanceof Aberrant || m.hasLineOfSight(foe)); // behind a wall is as good as far
        if (near || m instanceof Aberrant a && a.mood() != Aberrant.NONE || m.isPassenger() || m.isNoAi() || !Dodge.can(m, null)) {
            g.blinkAt = 0;
            return;
        }
        if (g.blinkAt == 0) g.blinkAt = now + FrayConfig.blinkTicks();
        if (now < g.blinkAt) return;
        g.blinkAt = 0;
        for (int i = 0; i < 16; i++) {
            double turn = m.getRandom().nextDouble() * Math.PI * 2, out = foe.getBbWidth() / 2 + 1 + m.getRandom().nextDouble() * 2;
            BlockPos at = BlockPos.containing(foe.getX() + Math.cos(turn) * out, foe.getY() + 1, foe.getZ() + Math.sin(turn) * out);
            // on its foe's own ground: its teleport goes down to whatever is there, and under an island's edge that is another island
            boolean ground = false;
            if (m.level().getBlockState(at).blocksMotion()) continue;
            for (int down = 1; down <= 4 && !ground; down++) ground = m.level().getBlockState(at.below(down)).blocksMotion();
            // the last few tries take a place that is out of its sight, if there is no better
            if (ground && (i >= 12 || clear(m, at, foe)) && ((EnderManTeleportInvoker) m).endoverhaul$teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5)) return;
        }
    }

    /** Would {@code m}, standing at {@code at}, see {@code foe}? */
    private static boolean clear(Mob m, BlockPos at, Mob foe) {
        return m.level().clip(new ClipContext(at.getBottomCenter().add(0, m.getEyeHeight(), 0), foe.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, foe)).getType() == HitResult.Type.MISS;
    }

    /** It is done with its foe, and takes up what it was at before. */
    static void end(Mob m, Grudge g) {
        Mob foe = g.foe;
        g.foe = null;
        Mob rival = g.feud;
        g.feud = null;
        if (rival != null && peek(rival) instanceof Grudge o && o.feud == m) { // a quarrel is over for both or for neither
            if (o.foe == m) end(rival, o);
            else o.feud = null;
        }
        if (foe != null) {
            g.shunned = foe;
            g.shunUntil = m.level().getGameTime() + FrayConfig.patience();
            // vanilla's goals hold on to whoever struck it and would point it there again, blind to any player
            m.targetSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning).forEach(WrappedGoal::stop);
            if (m.getTarget() == foe) m.setTarget(null);
        }
        g.blind = false;
        g.restUntil = 0;
        LivingEntity p = g.before;
        g.before = null;
        double r = sight(m);
        if (p != null && p.isAlive() && p.level() == m.level() && m.getTarget() == null && m.canAttack(p) && m.distanceToSqr(p) <= r * r && m.hasLineOfSight(p)) m.setTarget(p);
    }

    private static double sight(Mob m) {
        return m.getAttribute(Attributes.FOLLOW_RANGE) == null ? 16 : m.getAttributeValue(Attributes.FOLLOW_RANGE);
    }

    /** Dazzled: at whatever creature is nearest, its own kind too. */
    private static void strikeOut(ServerLevel level, Mob m, Grudge g) {
        double r = FrayConfig.dazzleReach();
        if (!fights(m)) return;
        Mob near = level.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(r), o -> o != m && known(o) && m.distanceToSqr(o) <= r * r && takesUp(m, o) && m.hasLineOfSight(o))
                .stream().min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
        if (near == null) return;
        begin(m, near);
        g.blind = g.foe != null;
    }

    // ---- flung into another ----

    private static void onKnockBack(LivingKnockBackEvent e) {
        if (crashing || !(e.getEntity() instanceof Mob m) || m.level().isClientSide || !FrayConfig.enabled() || !known(m)) return;
        if (Feuds.quarrelsome(m)) { // no one falls to their death over a quarrel, and no third is drawn into it
            if (!Feuds.groundBehind(m, e.getRatioX(), e.getRatioZ())) e.setCanceled(true);
            return;
        }
        Vec3 v = m.getDeltaMovement();
        flung(m, FrayRules.flung(v.x, v.z, e.getStrength() * (1 - m.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), e.getRatioX(), e.getRatioZ()));
    }

    private static void flung(Mob m, double speed) {
        if (speed < FrayConfig.crashSpeed() || !FrayConfig.enabled() || apart(m) || m.level().isClientSide) return;
        Grudge g = of(m);
        g.flung = speed;
        g.flungUntil = m.level().getGameTime() + FrayConfig.crashTicks();
        busy(m);
    }

    /** Has it flown into another? Then both are hurt, and each blames the other. */
    private static boolean crash(ServerLevel level, Mob m, Grudge g) {
        Vec3 way = new Vec3(m.getX() - m.xo, 0, m.getZ() - m.zo);
        if (way.lengthSqr() < 0.15 * 0.15) return false;
        LivingEntity into = Strays.touched(m, null, m.getBoundingBox().inflate(0.2), way, true);
        if (into == null) return false;
        g.flungUntil = FrayRules.NEVER;
        float hurt = (float) FrayRules.crash(g.flung, FrayConfig.crashSpeed(), FrayConfig.crashDamage(), FrayConfig.crashPerSpeed(), FrayConfig.crashMost());
        if (g.hand != null && level.getPlayerByUUID(g.hand) instanceof Player p && level.getGameTime() - g.handAt <= FrayConfig.creditTicks()) stir(into, p);
        crashing = true;
        try {
            Effort.thump(level, into, 12);
            into.hurt(level.damageSources().mobAttack(m), hurt);
            m.invulnerableTime = 0; // the blow that flung it was only just now
            m.hurt(level.damageSources().mobAttack((Mob) into), hurt);
        } finally {
            crashing = false;
        }
        return true;
    }

    // ---- what is won ----

    /** A creature another one killed is a player's kill if the fight was theirs: loot, experience, the lot. */
    private static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob v) || !(v.level() instanceof ServerLevel level) || !FrayConfig.enabled() || !known(v)) return;
        Entity by = e.getSource().getEntity();
        if (by instanceof Player || by != null && (!known(by) || apart(by) || by == v)) return;
        Mob a = by instanceof Mob m ? m : foe(v); // no one's blow (it fell, or drowned): whoever it was fighting
        UUID owed = a == null ? null : credit(v, a);
        if (owed == null || !(level.getPlayerByUUID(owed) instanceof ServerPlayer p) || p.isSpectator() || p.distanceToSqr(v) > FrayConfig.creditRange() * FrayConfig.creditRange()) return;
        v.setLastHurtByPlayer(p);
        ((LastHurtByPlayerAccessor) v).endoverhaul$setLastHurtByPlayerTime(100);
        if (by != null) ModAdvancements.moment(p, Moment.FRAY_WON);
    }
}
