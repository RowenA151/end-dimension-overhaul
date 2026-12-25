package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Swing;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.CrawlerCombatConfig;
import io.github.rowena151.endoverhaul.config.MobCombatConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sound.Tuned;
import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Chime Crawler (plan Dec 21, Crystal Hollow): an amethyst-plated Seam Crawler that lives in the Crystal Hollows.
 * It keeps the Seam Crawler's light-shy ways, but it is tougher and hunts as a pack: hurt one and every Chime Crawler
 * within {@code chimeRange} turns on the attacker; {@code biters} of them close in while the rest circle; and one at a
 * time rings its crystals, glinting and shaking the ground as far as it will reach, into a burst that is stronger for each packmate near
 * ({@code crawlerCombat.chime}). A hard hit or a ring of amethyst breaks the note. It tends the amethyst: standing on or climbing an Amethyst Block, it
 * grows a bud a stage on a free face of it, at most once per {@code tendInterval} per block (the only way buds grow on
 * a plain Amethyst Block). Ringing amethyst near it ({@link AmethystHush}) freezes it for a while.
 */
public class ChimeCrawler extends SeamCrawler {
    static final String MODEL = "chime_crawler";
    private int hushed;
    /** The Choir Tree sang it to sleep: a blow wakes it, as it does not from a mere ring of amethyst. */
    private boolean sungAsleep;
    private int burstCooldown = 40;
    /** Its part in the pack's hunt. Made as its goals are, so there is none on the client. */
    ChimePack hunt;
    /** Ticks till its pack may ring at a blow again. */
    private int callRest;
    /** Ticks till it answers one of its pack that rang (0: it has nothing to answer), and with which note. */
    private int answerIn, answer;
    /** The steps of the scale the pack answers with: with the first one's note, a chord. */
    private static final int[] ANSWERS = {-2, 2, 3};
    /** Ticks left of the ringing before its burst (0: not ringing). */
    private int humming;

    public ChimeCrawler(EntityType<? extends ChimeCrawler> type, Level level) {
        super(type, level);
        xpReward = UnderConfig.chimeXp();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SeamCrawler.createAttributes()
                .add(Attributes.MAX_HEALTH, UnderConfig.chimeHealth())
                .add(Attributes.ATTACK_DAMAGE, UnderConfig.chimeDamage())
                .add(Attributes.ARMOR, UnderConfig.chimeArmor())
                .add(Attributes.MOVEMENT_SPEED, UnderConfig.chimeSpeed());
    }

    @Override
    protected Swing bite() {
        return Swing.of(MobCombatConfig.CHIME_BITE, "bite_windup", "bite", "bite_miss", 3, ModSounds.CHIME_CRAWLER_REAR, ModSounds.CHIME_CRAWLER_BITE);
    }

    @Override
    protected boolean mayBite() {
        return hushed <= 0 && humming <= 0 && !hunt.out() && super.mayBite();
    }

    @Override
    protected void addAttackGoals() {
        hunt = new ChimePack(this);
        hunt.addGoals();
        moveControl = new ChimePack.Sidle(this);
        goalSelector.addGoal(3, new BurstGoal(this));
        goalSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.TemptGoal(this, 1.1, s -> s.is(Items.AMETHYST_SHARD), false) {
            @Override
            public boolean canUse() {
                return isTuned() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new CalledGoal(this));
        goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 1.0));
    }

    // ---- tuned: somebody's ----

    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> TUNED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ChimeCrawler.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    /** Monsters it lets pass unless they are hunting. */
    public static final net.minecraft.tags.TagKey<EntityType<?>> LETS_PASS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, io.github.rowena151.endoverhaul.EndOverhaul.id("chime_crawler_lets_pass"));
    /** Ticks before it may ring at a monster again. */
    private int watchRest;
    /** Its place was in another dimension: it settles where it finds itself. */
    private boolean astray;
    /** The rung amethyst it is on its way to. */
    @org.jetbrains.annotations.Nullable private BlockPos called;

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TUNED, false);
    }

    /**
     * Given an Amethyst Shard while it was hushed: it is kept, hunts nobody, bears the light, takes a lead, keeps to its
     * place tending what amethyst is there, comes to amethyst you ring, and rings at every monster it sees, which then
     * glows as at a village's bell.
     */
    public boolean isTuned() {
        return entityData.get(TUNED);
    }

    public void tune() {
        entityData.set(TUNED, true);
        setTarget(null);
        breakNote();
        hushed = 0;
        sungAsleep = false;
        setPersistenceRequired();
        settle(blockPosition());
    }

    /** Its place from now on. */
    private void settle(BlockPos at) {
        restrictTo(at, MobUsesConfig.tunedHome());
    }

    /** Amethyst rang at {@code at}: a tuned one comes to it, and stays there. */
    public void comeTo(BlockPos at) {
        settle(at);
        called = at.immutable();
        playSound(ModSounds.CHIME_CRAWLER_AMBIENT.get(), 1.0F, 1.0F);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.AMETHYST_SHARD) || !isAlive() || isTuned() && getHealth() >= getMaxHealth()) return super.mobInteract(player, hand);
        if (level().isClientSide) return isTuned() ? InteractionResult.SUCCESS : InteractionResult.PASS; // only the server knows it is hushed
        if (isTuned()) heal(4);
        else if (hushed > 0 && !isHatchling() && !getTags().contains(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG) && MobUsesConfig.tunedWatch() > 0) tune();
        else return super.mobInteract(player, hand);
        held.consume(1, player);
        playSound(ModSounds.CHIME_CRAWLER_CHIME.get(), 1.0F, Tuned.step(3));
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.1, getZ(), 5, 0.4, 0.2, 0.4, 0.5);
        return InteractionResult.SUCCESS;
    }

    /** Looks out for monsters, and rings at those it sees. Returns how many. Public for tests. */
    public int watch(ServerLevel level) {
        int r = MobUsesConfig.tunedWatch();
        if (r <= 0) return 0;
        var seen = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(r), m -> m instanceof net.minecraft.world.entity.monster.Enemy && m != this
                && m.isAlive() && !m.hasCustomName() && (m.getTarget() != null || !m.isPersistenceRequired() && !m.getType().is(LETS_PASS))
                && !(m instanceof io.github.rowena151.endoverhaul.entity.WyrmShadow s && s.isGuard()) && m.distanceToSqr(this) <= r * r && hasLineOfSight(m));
        if (seen.isEmpty()) return 0;
        watchRest = MobUsesConfig.tunedRest();
        getNavigation().stop();
        playAction("hum");
        playSound(ModSounds.CHIME_CRAWLER_CHIME.get(), 2.0F, 1.0F);
        shed(level, 4, 16);
        gameEvent(net.minecraft.world.level.gameevent.GameEvent.ENTITY_ACTION); // a Sculk Sensor by it hears
        for (var m : seen) m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, MobUsesConfig.tunedGlowTicks()), this);
        return seen.size();
    }

    @Override
    public void setTarget(@javax.annotation.Nullable LivingEntity target) {
        super.setTarget(isTuned() ? null : target);
    }

    @Override
    public boolean lightShy() {
        return !isTuned() && super.lightShy();
    }

    /** Neither golems nor anything else that hunts monsters goes for a tuned one. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return !isTuned() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean canBeLeashed() {
        return isTuned() || super.canBeLeashed();
    }

    @Override
    public void dropLeash(boolean broadcast, boolean dropItem) {
        boolean was = isLeashed();
        super.dropLeash(broadcast, dropItem);
        if (was && isTuned() && !level().isClientSide) settle(blockPosition());
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return !isTuned() && super.shouldDespawnInPeaceful();
    }

    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return !isTuned() && super.isPreventingPlayerRest(player);
    }

    // ---- the burst ----

    public boolean isHumming() {
        return humming > 0;
    }

    /** Test hook: ticks before it may ring its crystals again. */
    public void setBurstCooldown(int ticks) {
        burstCooldown = ticks;
    }

    public int burstCooldown() {
        return burstCooldown;
    }

    /** The others of its pack within {@code range} blocks of it. */
    java.util.List<ChimeCrawler> pack(double range) {
        return level().getEntitiesOfClass(ChimeCrawler.class, getBoundingBox().inflate(range), e -> e != this && e.isAlive() && e.distanceToSqr(this) <= range * range);
    }

    /** Whom the burst hits: its target and any player in reach and in sight, never its own kind. Returns how many. Public for tests. */
    public int burst() {
        if (!(level() instanceof ServerLevel sl)) return 0;
        double r = CrawlerCombatConfig.burstRadius();
        hunt.burst();
        playAction("burst");
        playSound(ModSounds.CHIME_CRAWLER_BURST.get(), 1.5F, 1.0F);
        shed(sl, r, 40);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()), getX(), getY() + 0.8, getZ(), 40, 0.4, 0.3, 0.4, 0.2);
        int echo = Math.min(CrawlerCombatConfig.burstEchoMax(), pack(CrawlerCombatConfig.burstEchoRange()).size());
        float damage = (float) (CrawlerCombatConfig.burstDamage() + CrawlerCombatConfig.burstEcho() * echo);
        int n = 0;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r),
                e -> e != this && !(e instanceof ChimeCrawler) && (e == getTarget() || e instanceof Player) && fair(e) && e.distanceToSqr(this) <= r * r && hasLineOfSight(e))) {
            if (!e.hurt(damageSources().mobAttack(this), damage)) continue;
            e.knockback(CrawlerCombatConfig.burstKnockback(), getX() - e.getX(), getZ() - e.getZ());
            n++;
        }
        return n;
    }

    /** {@code n} glints flung off its crystals in every direction, far enough to show the burst's reach. */
    private void shed(ServerLevel level, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * 0.5, v = r * (0.05 + 0.05 * random.nextDouble());
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 0, Math.cos(a) * v, up * v, Math.sin(a) * v, 1);
        }
    }

    void shed(int n) {
        if (level() instanceof ServerLevel sl) shed(sl, 3, n);
    }

    /** Its ringing seen on its body: glints on its crystals, more and more of them, and the ground round it shivering harder ({@code done} 0 to 1). */
    private void hum(ServerLevel level, double r, double done) {
        level.sendParticles(BurstGoal.MOTE, getX(), getY() + 0.8, getZ(), 2 + (int) (10 * done), 0.35, 0.25, 0.35, 0);
        level.sendParticles(ParticleTypes.WAX_OFF, getX(), getY() + 0.9, getZ(), 1 + (int) (4 * done), 0.4, 0.3, 0.4, 0);
        io.github.rowena151.endoverhaul.fx.Stir.shake(level, position(), r, 0.3 + 0.7 * done);
    }

    /** Stops with its crystals up and ringing for {@code burstWindup} ticks, the pitch rising, then bursts. */
    static final class BurstGoal extends Goal implements WindUp {
        private static final DustParticleOptions MOTE = new DustParticleOptions(new org.joml.Vector3f(0.79F, 0.70F, 0.96F), 1.0F);
        private final ChimeCrawler crawler;
        private int windup;
        private LivingEntity aim;

        BurstGoal(ChimeCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = crawler.getTarget();
            double reach = CrawlerCombatConfig.burstTrigger();
            return reach > 0 && crawler.burstCooldown <= 0 && crawler.hushed <= 0 && !crawler.hunt.out() && !crawler.isHatchling() && crawler.onGround() && fair(t)
                    && crawler.distanceToSqr(t) <= reach * reach && crawler.hasLineOfSight(t)
                    && AttackTurns.claim(crawler, t, CrawlerCombatConfig.burstWindup());
        }

        @Override
        public boolean windingUp() {
            return crawler.humming > 0;
        }

        @Override
        public boolean canContinueToUse() {
            return crawler.humming > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            aim = crawler.getTarget();
            windup = CrawlerCombatConfig.burstWindup();
            crawler.humming = windup;
            crawler.burstCooldown = CrawlerCombatConfig.burstCooldown();
            // one at a time: the rest of the pack holds its note
            for (ChimeCrawler c : crawler.pack(UnderConfig.chimeRange())) c.burstCooldown = Math.max(c.burstCooldown, CrawlerCombatConfig.burstStagger());
            crawler.getNavigation().stop();
            crawler.playAction("hum");
            crawler.playSound(ModSounds.CHIME_CRAWLER_HUM.get(), 1.2F, io.github.rowena151.endoverhaul.sound.ChargeSounds.pitch(ModSounds.CHIME_CRAWLER_HUM.get(), windup));
        }

        @Override
        public void stop() {
            if (aim != null) AttackTurns.release(crawler, aim);
            aim = null;
            crawler.humming = 0;
        }

        @Override
        public void tick() {
            if (crawler.humming <= 0) return;
            LivingEntity t = crawler.getTarget();
            if (t != null) crawler.getLookControl().setLookAt(t, 30.0F, 30.0F);
            int done = windup - crawler.humming;
            if (crawler.level() instanceof ServerLevel sl && done % 4 == 0) crawler.hum(sl, CrawlerCombatConfig.burstRadius(), done / (double) windup);
            if (--crawler.humming <= 0) crawler.burst();
        }
    }

    /** Breaks off its ringing: no burst, and it flinches. */
    private void breakNote() {
        if (humming <= 0) return;
        humming = 0;
        playAction("hurt");
        level().playSound(null, blockPosition(), ModSounds.CHIME_CRAWLER_BREAK.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    // ---- the pack ----

    /** Is it not its turn: are {@code biters} of the pack at the target or before it in line? Then it keeps its distance. */
    public boolean shouldCircle() {
        return hunt.waits();
    }

    /** It has its turn: it goes in for a bite. */
    public boolean hasTurn() {
        return hunt.hasTurn();
    }

    /** A blow broke its note, and it staggers. */
    public boolean isStaggering() {
        return hunt.staggering();
    }

    /** It runs from the broken note, or clings to a wall away from it. */
    public boolean isScattering() {
        return hunt.scattering();
    }

    /** It has stopped dead or shows its crystals to somebody who came on the pack. */
    public boolean isNoticing() {
        return hunt.noticing();
    }

    /** One of several, so {@link #notice} is how it meets a player. */
    public boolean inPack() {
        return hunt.packed();
    }

    /**
     * It and those near it stop dead, then turn to {@code who} one after another with their crystals up, as they do by
     * themselves when a player comes on them. False if it is alone or busy. For films and tests.
     */
    public boolean notice(LivingEntity who) {
        return hunt.notice(who);
    }

    @Override
    protected void bitten(boolean hit) {
        hunt.bitten(hit);
    }

    @Override
    protected boolean sizingUp() {
        return hunt.noticing() || super.sizingUp();
    }

    @Override
    protected String sideways(boolean left) {
        return left ? "sidle_left" : "sidle_right";
    }

    void act(String clip) {
        playAction(clip);
    }

    void unact(String clip) {
        stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.ACTION, clip);
    }

    void unmood(String clip) {
        stopTriggeredAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, clip);
    }

    /** Sideways, its face to its target ({@link ChimePack.Sidle}); null: no more of that. */
    void step(@org.jetbrains.annotations.Nullable net.minecraft.world.phys.Vec3 way, double speed) {
        ((ChimePack.Sidle) moveControl).go(way, speed);
    }

    void cling(boolean on) {
        clingHere(on);
    }

    /** Called: it walks right up to the amethyst that rang (going back to its place would stop at the edge of it), or gives up after a while. */
    private static final class CalledGoal extends Goal {
        private final ChimeCrawler crawler;
        private int left;

        CalledGoal(ChimeCrawler crawler) {
            this.crawler = crawler;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return crawler.called != null && !crawler.hushed();
        }

        @Override
        public void start() {
            left = reducedTickDelay(600);
        }

        @Override
        public void tick() {
            BlockPos at = crawler.called;
            if (at == null) return;
            if (--left <= 0 || crawler.isLeashed() || crawler.isPassenger() || crawler.distanceToSqr(at.getCenter()) < 2.5 * 2.5) crawler.called = null;
            else if (left % 10 == 0 || crawler.getNavigation().isDone()) crawler.getNavigation().moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 1.3); // a path is short: on from where the last one ended
        }

        @Override
        public void stop() {
            crawler.getNavigation().stop();
        }
    }

    /** Freezes it for {@code ticks} (a ring of amethyst near it), and breaks its note. */
    public void hush(int ticks) {
        if (ticks > 0) breakNote();
        hushed = Math.max(hushed, ticks);
        getNavigation().stop();
    }

    /** Sung to sleep for {@code ticks} (the Choir Tree), or until it is hit. */
    public void sleep(int ticks) {
        hush(ticks);
        sungAsleep = true;
    }

    public boolean hushed() {
        return hushed > 0;
    }

    /** It hunts as a pack: a stare doesn't stop it. */
    @Override
    protected boolean mindsTheGaze() {
        return false;
    }

    @Override
    public boolean isFrozen() {
        return hushed > 0 || hunt != null && (hunt.staggering() || !hunt.led() && super.isFrozen());
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        return hushed <= 0 && super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && sungAsleep) hushed = 0;
        if (hit && humming > 0 && amount >= CrawlerCombatConfig.burstBreakDamage()) {
            breakNote();
            hunt.broken(source.getEntity() instanceof LivingEntity e ? e : null);
        }
        if (hit && !isTuned() && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof ChimeCrawler)) chime(attacker);
        return hit;
    }

    /** Wakes the pack: every Chime Crawler within {@code chimeRange} targets {@code attacker}. Returns how many. */
    public int chime(LivingEntity attacker) {
        int r = UnderConfig.chimeRange(), n = 0, answers = 0;
        if (r <= 0) return 0;
        boolean rings = callRest <= 0;
        if (rings) {
            level().playSound(null, blockPosition(), ModSounds.CHIME_CRAWLER_CHIME.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            callRest = CrawlerCombatConfig.callRest();
        }
        for (ChimeCrawler c : level().getEntitiesOfClass(ChimeCrawler.class, new AABB(blockPosition()).inflate(r), e -> e.isAlive() && e != this)) {
            c.setTarget(attacker);
            if (rings && c.answer(answers)) answers++;
            n++;
        }
        return n;
    }

    /** One of its pack has rung: it answers as the {@code i}-th, if it can and there is a note left. */
    private boolean answer(int i) {
        callRest = CrawlerCombatConfig.callRest();
        if (i >= ANSWERS.length || hushed > 0 || isTuned()) return false;
        answer = ANSWERS[i];
        answerIn = 5 * (i + 1);
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        hunt.tick();
        if (callRest > 0) callRest--;
        if (answerIn > 0 && --answerIn == 0 && hushed <= 0) playSound(ModSounds.CHIME_CRAWLER_CHIME.get(), 0.5F, Tuned.step(answer));
        if (hushed > 0) hushed--;
        else sungAsleep = false;
        if (burstCooldown > 0) burstCooldown--;
        if (watchRest > 0) watchRest--;
        else if (isTuned() && hushed <= 0 && (tickCount + getId()) % 10 == 0 && level() instanceof ServerLevel sl) watch(sl);
        if (isTuned() && (astray || isLeashed() || isPassenger())) {
            astray = false;
            settle(blockPosition());
        }
        if ((tickCount + getId()) % 20 == 0 && level() instanceof ServerLevel sl) tend(sl);
    }

    /** Last tend tick per Amethyst Block, per level (cleared when it grows large). */
    private static final Map<Level, Map<Long, Long>> TENDED = new java.util.WeakHashMap<>();

    /** Grows a bud a stage on a free face of the Amethyst Block it stands on or climbs; returns the bud's position or null. Public for tests. */
    public BlockPos tend(ServerLevel level) {
        BlockPos at = blockPosition().below();
        if (!level.getBlockState(at).is(Blocks.AMETHYST_BLOCK)) {
            at = null;
            if (isClimbing()) for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = blockPosition().relative(d);
                if (level.getBlockState(q).is(Blocks.AMETHYST_BLOCK)) {
                    at = q;
                    break;
                }
            }
            if (at == null) return null;
        }
        Map<Long, Long> m;
        synchronized (TENDED) {
            m = TENDED.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
        }
        if (m.size() > 4096) m.clear();
        long now = level.getGameTime();
        Long last = m.get(at.asLong());
        if (last != null && now - last < UnderConfig.tendInterval()) return null;
        BlockPos bud = grow(level, at, random.nextInt(6));
        if (bud != null) m.put(at.asLong(), now);
        return bud;
    }

    /** One bud stage on a free (or budding) face of the Amethyst Block at {@code pos}, starting from face {@code start}. */
    public static BlockPos grow(ServerLevel level, BlockPos pos, int start) {
        Direction[] all = Direction.values();
        for (int i = 0; i < 6; i++) {
            Direction d = all[(start + i) % 6];
            BlockPos q = pos.relative(d);
            BlockState s = level.getBlockState(q);
            Block next = null;
            if (s.isAir() || s.is(Blocks.WATER) && s.getFluidState().isSource()) next = Blocks.SMALL_AMETHYST_BUD;
            else if (s.is(Blocks.SMALL_AMETHYST_BUD) && s.getValue(AmethystClusterBlock.FACING) == d) next = Blocks.MEDIUM_AMETHYST_BUD;
            else if (s.is(Blocks.MEDIUM_AMETHYST_BUD) && s.getValue(AmethystClusterBlock.FACING) == d) next = Blocks.LARGE_AMETHYST_BUD;
            else if (s.is(Blocks.LARGE_AMETHYST_BUD) && s.getValue(AmethystClusterBlock.FACING) == d) next = Blocks.AMETHYST_CLUSTER;
            if (next == null) continue;
            level.setBlockAndUpdate(q, next.defaultBlockState().setValue(AmethystClusterBlock.FACING, d)
                    .setValue(AmethystClusterBlock.WATERLOGGED, s.getFluidState().isSource()));
            return q;
        }
        return null;
    }

    // ---- model and voice ----

    @Override
    protected String model() {
        return MODEL;
    }

    @Override
    protected String[] idles() {
        return new String[] {"idle_groom", "idle_taste", "idle_twitch", "idle_shift", "idle_drowse", "idle_itch", "idle_sway"};
    }

    @Override
    protected io.github.rowena151.endoverhaul.anim.BlowController<SeamCrawler> actions() {
        var c = actions(ChimePack.ACTIONS);
        c.triggerableAnim("brace", ChimePack.braced(MODEL));
        return c;
    }

    /** Never a random one: they are in tune with each other. */
    @Override
    public float getVoicePitch() {
        return 1;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHIME_CRAWLER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CHIME_CRAWLER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CHIME_CRAWLER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(ModSounds.CHIME_CRAWLER_STEP.get(), 0.15F, 1.0F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Hushed", hushed);
        tag.putBoolean("SungAsleep", sungAsleep);
        if (isTuned()) {
            tag.putBoolean("Tuned", true);
            tag.putLong("Place", getRestrictCenter().asLong());
            tag.putString("PlaceIn", level().dimension().location().toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hushed = tag.getInt("Hushed");
        sungAsleep = tag.getBoolean("SungAsleep");
        if (tag.getBoolean("Tuned")) {
            entityData.set(TUNED, true);
            settle(BlockPos.of(tag.getLong("Place")));
            astray = !level().dimension().location().toString().equals(tag.getString("PlaceIn"));
        }
    }
}
