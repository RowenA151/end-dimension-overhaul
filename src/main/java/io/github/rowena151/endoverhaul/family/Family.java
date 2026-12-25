package io.github.rowena151.endoverhaul.family;

import io.github.rowena151.endoverhaul.config.FamilyConfig;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * Young ones for the creatures that are no vanilla {@code Animal} (Rowen 2026-12-25): fed what they like, two of a kind come
 * together and have one, which keeps by a grown one and grows up. Each creature holds one of these and calls it from its own
 * tick, clicks and saves; the small body, no loot and no experience of a young one come from {@code isBaby}.
 */
public final class Family {
    /** How near two come before their young one is there, and how near one follows whoever it follows, blocks. */
    private static final double TOGETHER = 2.2, BESIDE = 2.5;
    /** Ticks between two looks about, and at least between two signs that it takes no food. */
    private static final int LOOK = 10, DECLINES = 20;

    private final Mob self;
    private final EntityDataAccessor<Boolean> baby;
    private final TagKey<Item> food;
    /** Below 0: ticks until it is grown. Above: ticks until it can have another. */
    private int age;
    /** Made young by somebody (a spawn egg used on a grown one): kept, from its first tick. */
    private boolean byHand;
    /** Ticks it still looks for a mate, and those it has one in reach. */
    private int love, waited;
    private int declinesAgain;
    @Nullable
    private UUID feeder;
    /** Whom it goes to now: its mate, somebody with food, or a grown one. */
    @Nullable
    private Entity toward;

    public <T extends Mob & Member> Family(T self, EntityDataAccessor<Boolean> baby, TagKey<Item> food) {
        this.self = self;
        this.baby = baby;
        this.food = food;
    }

    /** The family of {@code e}; null for a creature that has none of this kind. */
    @Nullable
    public static Family of(Entity e) {
        return e instanceof Member m ? m.family() : null;
    }

    // ---- what it is ----

    public int age() {
        return age;
    }

    /** Sets how long until it is grown (below 0) or can have another. */
    public void setAge(int to) {
        age = to;
        self.getEntityData().set(baby, to < 0);
    }

    /** Young, with all its growing before it, or grown at once. */
    public void setBaby(boolean young) {
        if (young != self.isBaby()) setAge(young ? -FamilyConfig.growTicks() : 0);
        byHand = young;
    }

    /** It came with a wild group: nobody's, and not kept. */
    public void wildBorn() {
        byHand = false;
    }

    public boolean inLove() {
        return love > 0;
    }

    @Nullable
    public UUID feeder() {
        return feeder;
    }

    public boolean isFood(ItemStack s) {
        return FamilyConfig.enabled() && s.is(food);
    }

    public boolean offered(Player p) {
        return isFood(p.getMainHandItem()) || isFood(p.getOffhandItem());
    }

    /** Whether it would take its food now: to grow, or to have a young one. */
    public boolean hungry() {
        return age < 0 || age == 0 && love == 0;
    }

    /** Courting, or on its way to food: nothing else gets a hold of it. */
    public boolean busy() {
        return love > 0 || toward instanceof Player;
    }

    private boolean courts() {
        return self.isAlive() && ((Member) self).courts();
    }

    // ---- fed ----

    /** A click with whatever is in {@code hand}; null if that is none of its food. */
    @Nullable
    public InteractionResult interact(Player player, InteractionHand hand, SoundEvent eats) {
        ItemStack held = player.getItemInHand(hand);
        if (!isFood(held) || !self.isAlive()) return null;
        if (!(self.level() instanceof ServerLevel level)) return InteractionResult.CONSUME;
        String no = refusal(level);
        if (no != null) {
            Component line = Component.translatable("message.endoverhaul.family." + no, self.getName(), (age + 1199) / 1200);
            player.displayClientMessage(line, true);
            if (self.tickCount >= declinesAgain) {
                declinesAgain = self.tickCount + DECLINES;
                self.playSound(eats, 0.6F, self.getVoicePitch() * 0.75F);
                ((Member) self).declines();
            }
            return InteractionResult.CONSUME;
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, held.copyWithCount(1)), self.getX(), self.getY(0.6), self.getZ(), 6, 0.12, 0.1, 0.12, 0.03);
        held.consume(1, player);
        eat(player.getUUID());
        self.playSound(eats, 0.8F, self.getVoicePitch());
        self.gameEvent(GameEvent.EAT, player);
        return InteractionResult.SUCCESS;
    }

    /** Why it takes no food now, a line of {@code message.endoverhaul.family.*}; null if it does. Public for tests. */
    @Nullable
    public String refusal(ServerLevel level) {
        if (love > 0) return "love";
        if (age > 0) return "rests";
        if (!courts()) return ((Member) self).unwilling();
        return age == 0 && crowded(level) ? "crowd" : null;
    }

    /** One meal, from {@code by}: a young one grows by it, a grown one looks for a mate. Public for tests. */
    public void eat(@Nullable UUID by) {
        boolean wild = !self.isPersistenceRequired();
        self.setPersistenceRequired();
        ((Member) self).fed(wild);
        feeder = by;
        if (age < 0) {
            setAge(Math.min(0, age + Math.max(1, (int) (-age * FamilyConfig.feedShare()))));
            if (self.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, self.getX(), self.getY(0.7), self.getZ(), 5, 0.25, 0.2, 0.25, 0);
        } else if (age == 0) {
            love = FamilyConfig.loveTicks();
            waited = 0;
            hearts(5);
        }
    }

    private boolean crowded(ServerLevel level) {
        return level.getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(FamilyConfig.crowdRange()), m -> m.getType() == self.getType() && m.isAlive()).size() >= FamilyConfig.crowd();
    }

    private void hearts(int n) {
        if (self.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HEART, self.getX(), self.getY(0.9), self.getZ(), n, self.getBbWidth() * 0.5, 0.25, self.getBbWidth() * 0.5, 0.02);
    }

    // ---- every tick (server) ----

    public void tick() {
        if (!(self.level() instanceof ServerLevel level) || !self.isAlive()) return;
        if (byHand) {
            byHand = false;
            self.setPersistenceRequired();
        }
        if (age < 0) {
            if (age + 1 == 0) hearts(1);
            setAge(age + 1);
        } else if (age > 0) age--;
        if (love > 0) {
            love--;
            if (love % 12 == 0) hearts(1);
        }
        if ((self.tickCount + self.getId()) % LOOK == 0) toward = look(level);
        if (love == 0 || toward == null || !(of(toward) instanceof Family other) || other.love == 0) return;
        if (waited++ == 0) love = other.love = Math.max(love, other.love); // fed one long after the other, neither gives up now
        if (self.distanceToSqr(toward) < TOGETHER * TOGETHER && waited > 2 * LOOK || waited >= FamilyConfig.waitTicks()) breed(level, (Mob) toward);
    }

    /** Whom it goes to: a mate first, then food in a hand, then, still young, a grown one. */
    @Nullable
    private Entity look(ServerLevel level) {
        if (!courts() || self.isPassenger()) return null;
        if (love > 0) return nearest(level, FamilyConfig.range(), m -> of(m) instanceof Family f && f.love > 0 && f.courts());
        int r = FamilyConfig.temptRange();
        if (r > 0 && hungry()) {
            Player p = level.getNearestPlayer(self.getX(), self.getY(), self.getZ(), r, e -> e instanceof Player q && q.isAlive() && !q.isSpectator() && offered(q));
            if (p != null) return p;
        }
        return age < 0 && ((Member) self).follows() && FamilyConfig.followRange() > 0 ? nearest(level, FamilyConfig.followRange(), m -> !m.isBaby()) : null;
    }

    @Nullable
    private Mob nearest(ServerLevel level, double r, java.util.function.Predicate<Mob> which) {
        Mob best = null;
        for (Mob m : level.getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(r), m -> m != self && m.getType() == self.getType() && m.isAlive() && which.test(m)))
            if (best == null || m.distanceToSqr(self) < best.distanceToSqr(self)) best = m;
        return best;
    }

    /** Whom it goes to now; null when it goes its own way, or is there. */
    @Nullable
    public Entity toward() {
        if (toward == null || toward.isRemoved() || !toward.isAlive() || toward.level() != self.level()) return null;
        double near = love > 0 ? 1.2 : BESIDE + (age < 0 && !(toward instanceof Player) ? 1.5 : 0);
        return self.distanceToSqr(toward) < near * near ? null : toward;
    }

    /** The mate it has found; null for none. */
    @Nullable
    public Mob mate() {
        return love > 0 && toward instanceof Mob m && m.isAlive() ? m : null;
    }

    /** For one that swims or flies by its own speed: toward whomever it goes to, at most {@code speed} blocks a tick; null when it goes its own way. */
    @Nullable
    public Vec3 pull(double speed) {
        Entity to = toward();
        if (to == null) return null;
        Vec3 at = to instanceof Player p ? p.getEyePosition().add(p.getLookAngle().multiply(1, 0, 1).scale(1.6)) : to.position();
        Vec3 way = at.subtract(self.position()).scale(0.12);
        return way.length() > speed ? way.normalize().scale(speed) : way;
    }

    /** Its young one with {@code mate}, beside it. Null if the world refused it. Public for tests. */
    @Nullable
    public Mob breed(ServerLevel level, Mob mate) {
        Family other = of(mate);
        love = other.love = 0;
        toward = other.toward = null;
        age = other.age = FamilyConfig.restTicks();
        if (!(self.getType().create(level) instanceof Mob child) || of(child) == null) return null;
        child.moveTo(self.getX(), self.getY(), self.getZ(), self.getYRot(), 0);
        child.setBaby(true);
        child.setPersistenceRequired();
        of(child).feeder = feeder;
        ((Member) child).born(self, mate);
        if (!level.addFreshEntity(child)) return null;
        hearts(7);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) && FamilyConfig.xpMax() > 0) {
            int xp = FamilyConfig.xpMin() + self.getRandom().nextInt(FamilyConfig.xpMax() - FamilyConfig.xpMin() + 1);
            if (xp > 0) level.addFreshEntity(new ExperienceOrb(level, self.getX(), self.getY(), self.getZ(), xp));
        }
        return child;
    }

    // ---- kept ----

    public void save(CompoundTag tag) {
        if (age != 0) tag.putInt("FamilyAge", age);
        if (love > 0) tag.putInt("FamilyLove", love);
        if (feeder != null) tag.putUUID("FamilyFeeder", feeder);
    }

    public void load(CompoundTag tag) {
        setAge(tag.getInt("FamilyAge"));
        love = age == 0 ? tag.getInt("FamilyLove") : 0;
        feeder = tag.hasUUID("FamilyFeeder") ? tag.getUUID("FamilyFeeder") : null;
    }
}
