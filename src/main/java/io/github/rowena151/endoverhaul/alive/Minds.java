package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Gives each creature with a {@link Nature} its {@link Mind} as it enters a level, and brings the world's news to it. */
public final class Minds {
    private Minds() {}

    public static final TagKey<GameEvent> STARTLING = TagKey.create(Registries.GAME_EVENT, EndOverhaul.id("startling"));
    public static final TagKey<EntityType<?>> OVERHEAD_TERROR = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("overhead_terror"));
    public static final TagKey<EntityType<?>> CRAWLER_PREY = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("crawler_prey"));

    public static final TagKey<EntityType<?>> WATCHED_OVER = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("watched_over"));

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Mind>> MIND = ATTACHMENTS.register("mind",
            () -> AttachmentType.<Mind>builder(holder -> new Mind((PathfinderMob) holder, Nature.of(((Entity) holder).getType()))).build());

    /** The dragons in each level, kept as they come and go so that no creature has to search the sky for them (server thread). */
    private static final Map<ServerLevel, Set<Entity>> TERRORS = new WeakHashMap<>();
    /** The last sound each level's creatures were told of: one a tick is plenty. */
    private static final Map<ServerLevel, Long> LAST_SOUND = new WeakHashMap<>();

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(Minds::onJoin);
        NeoForge.EVENT_BUS.addListener(Minds::onLeave);
        NeoForge.EVENT_BUS.addListener(Minds::onSound);
        NeoForge.EVENT_BUS.addListener(Minds::onHurt);
        NeoForge.EVENT_BUS.addListener(Minds::onHunted);
        NeoForge.EVENT_BUS.addListener(Minds::onDeath);
        NeoForge.EVENT_BUS.addListener(Minds::onSpawn);
    }

    /** The mind of {@code e}; null on a client, and for a creature without one. */
    @Nullable
    public static Mind of(@Nullable Entity e) {
        return e != null && e.hasData(MIND) ? e.getData(MIND) : null;
    }

    private static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (e.getEntity().getType().is(OVERHEAD_TERROR))
            TERRORS.computeIfAbsent(level, l -> java.util.Collections.newSetFromMap(new WeakHashMap<>())).add(e.getEntity());
        if (!MobLifeConfig.enabled() || !(e.getEntity() instanceof PathfinderMob mob) || mob.hasData(MIND)) return;
        Encounters.give(mob);
        Nature n = Nature.of(mob.getType());
        if (n == null) return;
        Mind mind = mob.getData(MIND);
        mob.goalSelector.addGoal(0, new SenseGoal(mind));
        // Over each creature's own wandering (5 and up), which holds MOVE nearly all the time in the ones that fly.
        mob.goalSelector.addGoal(4, new Moods.Listen(mind));
        if (n.has(Nature.Trait.HERD)) {
            mob.goalSelector.addGoal(1, new Moods.Bolt(mind));
            mob.goalSelector.addGoal(5, new Company.Follow(mind));
        } else if (n.has(Nature.Trait.CURIOUS)) mob.goalSelector.addGoal(1, new Moods.Bolt(mind));
        if (n.has(Nature.Trait.DREADS)) mob.goalSelector.addGoal(1, new Moods.Hush(mind));
        if (n.has(Nature.Trait.PLAYS)) mob.goalSelector.addGoal(4, new Company.Play(mind));
        if (n.has(Nature.Trait.GREETS)) mob.goalSelector.addGoal(4, new Company.Greet(mind));
        if (n.has(Nature.Trait.CURIOUS)) mob.goalSelector.addGoal(4, new Company.Inspect(mind));
        if (n.has(Nature.Trait.DOZES)) mob.goalSelector.addGoal(4, new Moods.Doze(mind));
        if (n.has(Nature.Trait.LIGHT)) mob.goalSelector.addGoal(2, new MothLight(mob));
        if (n.has(Nature.Trait.STALKS)) mob.targetSelector.addGoal(4, new Stalk(mind));
    }

    private static void onLeave(EntityLeaveLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel level && TERRORS.get(level) instanceof Set<Entity> s) s.remove(e.getEntity());
    }

    /** The dragon flying over {@code mob}: in the air well above it, near to the side, and seen; null for none. */
    @Nullable
    static Entity terrorOver(PathfinderMob mob) {
        double r = MobLifeConfig.dreadRange();
        Set<Entity> all = TERRORS.get(mob.level());
        if (r <= 0 || all == null) return null;
        for (Entity d : all) {
            if (over(mob, d, r) && mob.hasLineOfSight(d)) return d;
        }
        return null;
    }

    static boolean over(PathfinderMob mob, Entity d, double r) {
        double dx = d.getX() - mob.getX(), dz = d.getZ() - mob.getZ(), dy = d.getY() - mob.getY();
        return d.isAlive() && d.level() == mob.level() && dy > MobLifeConfig.dreadLow() && dy < MobLifeConfig.dreadHigh() && dx * dx + dz * dz < r * r;
    }

    private static void onSound(VanillaGameEvent e) {
        int r = MobLifeConfig.hearRange();
        if (!MobLifeConfig.enabled() || !(e.getLevel() instanceof ServerLevel level) || !e.getVanillaEvent().is(STARTLING)) return;
        // Creatures startle at people, their doings and blasts, not at each other's footfalls.
        if (!(e.getCause() instanceof net.minecraft.world.entity.player.Player p ? !p.isDiscrete() && !p.isSpectator() : e.getCause() instanceof net.minecraft.world.entity.projectile.Projectile
                || e.getVanillaEvent().is(GameEvent.EXPLODE))) return;
        long now = level.getGameTime();
        if (LAST_SOUND.getOrDefault(level, -1L) == now) return;
        LAST_SOUND.put(level, now);
        Vec3 at = e.getEventPosition();
        if (r > 0) hear(level, at, r);
        if (MobLifeConfig.onlookerHearRange() > 0) io.github.rowena151.endoverhaul.onlooker.Onlooker.hear(level, at, MobLifeConfig.onlookerHearRange(), MobLifeConfig.onlookerGlanceTicks());
        int motes = MobLifeConfig.moteScatterRange();
        if (motes > 0) level.getEntitiesOfClass(io.github.rowena151.endoverhaul.mote.VoidMote.class, AABB.ofSize(at, motes * 2, motes * 2, motes * 2)).forEach(m -> m.scatter(at));
    }

    /** Every creature within {@code r} of {@code at} hears it. Returns how many turn. Public for tests. */
    public static int hear(ServerLevel level, Vec3 at, double r) {
        int n = 0;
        for (PathfinderMob m : level.getEntitiesOfClass(PathfinderMob.class, AABB.ofSize(at, r * 2, r * 2, r * 2), m -> m.hasData(MIND) && m.distanceToSqr(at) <= r * r))
            if (of(m).hear(at)) n++;
        return n;
    }

    private static void onHurt(LivingDamageEvent.Post e) {
        Mind m = of(e.getEntity());
        if (m == null) return;
        m.peace = 0;
        Vec3 from = e.getSource().getSourcePosition();
        if (from != null) m.spread(from);
    }

    /** A hunter that turns on one of a herd in its sight is seen by it, a moment later: the chase is on. */
    private static void onHunted(LivingChangeTargetEvent e) {
        Mind m = of(e.getNewAboutToBeSetTarget());
        if (m == null || m.dozing() || !m.nature.has(Nature.Trait.HERD) || e.getEntity() == e.getNewAboutToBeSetTarget()) return;
        double sight = MobLifeConfig.hunterSight();
        if (e.getEntity().distanceToSqr(m.mob) > sight * sight || !m.mob.hasLineOfSight(e.getEntity())) return;
        Vec3 from = e.getEntity().position();
        if (m.alarm(from, 15 + m.mob.getRandom().nextInt(25))) m.spread(from);
    }

    /** Whether a hunter may take {@code e}: small, wild, and not dug in. */
    public static boolean prey(net.minecraft.world.entity.LivingEntity e) {
        return Stalk.wild(e);
    }

    private static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level() instanceof ServerLevel sl && MobLifeConfig.enabled() && MobLifeConfig.deathLookTicks() > 0 && e.getEntity().getType().is(WATCHED_OVER))
            io.github.rowena151.endoverhaul.onlooker.Onlooker.hear(sl, e.getEntity().position(), Math.max(48, MobLifeConfig.onlookerHearRange()), MobLifeConfig.deathLookTicks());
        Mind m = of(e.getSource().getEntity());
        if (m != null && m.nature.has(Nature.Trait.STALKS) && e.getEntity().getType().is(CRAWLER_PREY))
            m.satedUntil = e.getEntity().level().getGameTime() + MobLifeConfig.satedTicks();
    }

    /** Now and then one of a wild group is a young one, if a grown one is there for it to follow. */
    private static void onSpawn(FinalizeSpawnEvent e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL || !(e.getEntity() instanceof AgeableMob a) || !MobLifeConfig.enabled()) return;
        Nature n = Nature.of(a.getType());
        if (n == null || !n.has(Nature.Trait.PLAYS) || a.getRandom().nextDouble() >= MobLifeConfig.youngChance()) return;
        if (!a.level().getEntitiesOfClass(AgeableMob.class, a.getBoundingBox().inflate(10), o -> o != a && o.getType() == a.getType() && !o.isBaby()).isEmpty()) a.setBaby(true);
    }
}
