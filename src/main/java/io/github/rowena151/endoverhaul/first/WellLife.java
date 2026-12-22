package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The First's days by their well (1.0.0, "The First"): they keep coming back to it and hang about it; they gather a
 * block nearby and set it on a cairn or a totem, a block at a time over the days ({@link Cairns}); they plant and tend
 * a little chorus; the Elder (or, with none, the Wellkeeper) now and then holds a rite at the totem that brings
 * something; they eat a Void Mote when one drifts close; and the Wayfinder walks to the edge of the well's ground and
 * looks out toward the next well. Roles show in what each does: the Gatherer builds most and carries the blocks, the
 * Mender tends the crops, the Mourner raises a grave cairn, the Elder leads the rites. Every goal waits out its own
 * cooldown between tries; nothing scans the world each tick.
 */
public final class WellLife {
    private WellLife() {}

    /** A goal with a seeded wait between tries (in game ticks), so a well's First do not all move at once. */
    public abstract static class Paced extends Goal {
        protected final TheFirst f;
        private long nextTry;

        Paced(TheFirst f) {
            this.f = f;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Average ticks between tries for this First (its role's pace); 0 or less never tries. */
        protected abstract int interval();

        protected abstract boolean ready(ServerLevel sl);

        @Override
        public final boolean canUse() {
            if (!(f.level() instanceof ServerLevel sl) || f.mourning() || f.watchingNow() || f.escorting() || f.getTarget() != null) return false;
            long now = sl.getGameTime();
            if (nextTry == 0) nextTry = now + f.getRandom().nextInt(Math.max(1, interval()) + 1);
            if (now < nextTry) return false;
            int i = interval();
            if (i <= 0) {
                nextTry = now + 1200;
                return false;
            }
            nextTry = now + i / 2 + f.getRandom().nextInt(i + 1);
            return ready(sl);
        }

        /** The well's still spell: nobody works or goes visiting in it. */
        final boolean stillNow(ServerLevel sl) {
            return f.well() != null && !f.hurried(getClass()) && FirstDays.phase(sl, f.well()) == FirstDay.Phase.STILL;
        }

        /** Tests: try now. */
        public void hurry() {
            nextTry = 1;
        }
    }

    /** The ground's top at column (x, z), or null where it is far from {@code near}'s level or over the void. */
    @Nullable
    static BlockPos groundAt(ServerLevel sl, int x, int z, BlockPos near) {
        if (!sl.isLoaded(new BlockPos(x, near.getY(), z))) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= sl.getMinBuildHeight() + 1 || Math.abs(y - near.getY()) > 6) return null;
        return new BlockPos(x, y, z);
    }

    // ---- home ----

    /** Back to the well when idle and wandered off: most of their time is spent about it. */
    public static final class ReturnGoal extends Paced {
        public ReturnGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return 80;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || f.distanceToSqr(Vec3.atCenterOf(w)) <= sq(EndOverhaulConfig.wellReturnDistance())) return false;
            for (int i = 0; i < 6; i++) {
                double a = f.getRandom().nextDouble() * Math.PI * 2, d = 3 + f.getRandom().nextDouble() * 3;
                BlockPos g = groundAt(sl, w.getX() + (int) Math.round(Math.cos(a) * d), w.getZ() + (int) Math.round(Math.sin(a) * d), w);
                if (g != null && f.getNavigation().moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 1.0)) return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return !f.getNavigation().isDone();
        }
    }

    // ---- cairns and totems ----

    /** Gathers a block nearby, carries it (in hand) to a cairn or totem and sets it on top. */
    public static final class BuildGoal extends Paced {
        @Nullable
        private Cairns.Stack stack;
        @Nullable
        private BlockPos gatherAt;
        private boolean carrying;
        private int ticks, chipping;

        public BuildGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            int base = EndOverhaulConfig.cairnIntervalTicks();
            return switch (f.role()) {
                case WELLKEEPER -> 0; // it keeps the well
                case GATHERER, MOURNER -> base / 2;
                case WAYFINDER, ELDER -> base * 2;
                default -> base;
            };
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || stillNow(sl) || !EndOverhaulConfig.cairnsOn() || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(sl, f)) return false;
            Cairns c = Cairns.get(sl);
            if (!c.allowance(c.well(w), sl.getGameTime(), false)) return false;
            stack = c.pick(sl, w, f.role(), f.getRandom());
            if (stack == null) return false;
            // Something to gather: natural ground a few blocks off, on the way.
            gatherAt = null;
            for (int i = 0; i < 6 && gatherAt == null; i++) {
                BlockPos g = groundAt(sl, f.getBlockX() + f.getRandom().nextInt(11) - 5, f.getBlockZ() + f.getRandom().nextInt(11) - 5, f.blockPosition());
                if (g != null && sl.getBlockState(g.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND) && f.isWithinRestriction(g)) gatherAt = g;
            }
            return true;
        }

        @Override
        public void start() {
            ticks = chipping = 0;
            carrying = gatherAt == null;
            if (carrying) takeUp();
            walk();
        }

        private void walk() {
            BlockPos to = carrying ? stack.base : gatherAt;
            if (to != null) f.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
        }

        private void takeUp() {
            var s = Cairns.blockFor(stack.kind, stack.built, stack.target, stack.base.getX(), stack.base.getZ());
            f.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(s.getBlock()));
            f.setDropChance(EquipmentSlot.MAINHAND, 0);
            carrying = true;
        }

        @Override
        public boolean canContinueToUse() {
            return stack != null && ticks < 900 && !f.mourning() && f.getTarget() == null && !stack.grown();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return false;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || stack == null) return;
            ticks += 2;
            BlockPos to = carrying ? stack.base : gatherAt;
            if (to == null) return;
            f.getLookControl().setLookAt(to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5);
            double d = Math.hypot(f.getX() - to.getX() - 0.5, f.getZ() - to.getZ() - 0.5);
            if (d > 2.6) {
                if (f.getNavigation().isDone()) walk();
                return;
            }
            if (!carrying) {
                // Bends to the ground and works a piece loose.
                f.getNavigation().stop();
                f.setDoing(TheFirst.Doing.FORAGE);
                if (++chipping < 20) {
                    if (chipping % 5 == 0) sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, sl.getBlockState(gatherAt.below())),
                            gatherAt.getX() + 0.5, gatherAt.getY() + 0.05, gatherAt.getZ() + 0.5, 5, 0.2, 0.02, 0.2, 0.0);
                    return;
                }
                f.setDoing(TheFirst.Doing.NONE);
                // Chips a piece from the ground (the ground stays: they take only what has broken loose) and takes it up.
                sl.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, gatherAt.below(), Block.getId(sl.getBlockState(gatherAt.below())));
                takeUp();
                walk();
                return;
            }
            Cairns c = Cairns.get(sl);
            BlockPos w = f.well();
            if (w != null && c.allowance(c.well(w), sl.getGameTime(), false) && c.place(sl, w, stack, f)) {
                c.allowance(c.well(w), sl.getGameTime(), true);
                f.playAction("offering");
            }
            stack = null;
        }

        @Override
        public void stop() {
            f.setDoing(TheFirst.Doing.NONE);
            f.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            f.getNavigation().stop();
            stack = null;
            carrying = false;
        }
    }

    // ---- crops ----

    /** Walks to the crops and tends them (plants, replants, harvests): the Mender's work, now and then another's. */
    public static final class TendGoal extends Paced {
        @Nullable
        private BlockPos to;
        private int ticks, bent;

        public TendGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            int base = EndOverhaulConfig.cropIntervalTicks();
            return switch (f.role()) {
                case MENDER -> base;
                case WELLKEEPER, ELDER, MOURNER -> 0;
                default -> base * 4;
            };
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || stillNow(sl) || !EndOverhaulConfig.cropsOn() || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(sl, f)) return false;
            var crops = Cairns.get(sl).well(w).crops;
            to = crops.isEmpty() ? w : crops.get(f.getRandom().nextInt(crops.size()));
            return true;
        }

        @Override
        public void start() {
            ticks = bent = 0;
            f.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
        }

        @Override
        public void stop() {
            f.setDoing(TheFirst.Doing.NONE);
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && ticks < 600 && f.getTarget() == null;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || to == null) return;
            ticks++;
            if (Math.hypot(f.getX() - to.getX() - 0.5, f.getZ() - to.getZ() - 0.5) > 3.5) {
                if (f.getNavigation().isDone()) f.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
                return;
            }
            // Bends over the plant a while, then the work shows.
            f.getNavigation().stop();
            f.setDoing(TheFirst.Doing.FORAGE);
            f.getLookControl().setLookAt(to.getX() + 0.5, to.getY() + 0.3, to.getZ() + 0.5);
            if (++bent < 30) return;
            f.setDoing(TheFirst.Doing.NONE);
            BlockPos w = f.well();
            BlockPos worked = w == null ? null : Cairns.get(sl).tend(sl, w, f, f.getRandom());
            if (worked != null) {
                f.getLookControl().setLookAt(Vec3.atCenterOf(worked));
                f.playAction("offering");
            }
            to = null;
        }
    }

    // ---- rites ----

    /**
     * A rite at the totem, led by the Elder (or the Wellkeeper of a well with none): the others gather round, the
     * leader stands before the totem for {@code firstWells.riteTicks} while it glows, and then something comes
     * ({@link #perform}).
     */
    public static final class RiteGoal extends Paced {
        @Nullable
        private Cairns.Stack totem;
        private int ticks;
        private boolean begun;

        public RiteGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return f.role() == FirstRole.ELDER || f.role() == FirstRole.WELLKEEPER ? 400 : 0;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || !EndOverhaulConfig.ritesOn()) return false;
            Cairns c = Cairns.get(sl);
            if (sl.getGameTime() - c.well(w).lastRite < EndOverhaulConfig.riteIntervalTicks()) return false;
            var heart = f.heart();
            if (f.role() == FirstRole.WELLKEEPER && heart != null && heart.hasElder(sl)) return false; // the Elder leads
            totem = c.riteTotem(sl, w);
            return totem != null;
        }

        @Override
        public void start() {
            ticks = 0;
            begun = false;
            // The well's rite is taken from the moment one sets out: a second leader finds it already held.
            if (f.level() instanceof ServerLevel sl && f.well() != null) {
                Cairns c = Cairns.get(sl);
                c.well(f.well()).lastRite = sl.getGameTime();
                c.setDirty();
            }
            f.getNavigation().moveTo(totem.base.getX() + 0.5, totem.base.getY(), totem.base.getZ() + 0.5, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return totem != null && ticks < EndOverhaulConfig.riteTicks() + 600 && f.getTarget() == null && !f.mourning();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || totem == null) return;
            ticks++;
            Vec3 top = Vec3.atCenterOf(totem.top());
            f.getLookControl().setLookAt(top);
            if (!begun) {
                if (Math.hypot(f.getX() - totem.base.getX() - 0.5, f.getZ() - totem.base.getZ() - 0.5) > 3.0) {
                    if (f.getNavigation().isDone() && ticks % 20 == 0)
                        f.getNavigation().moveTo(totem.base.getX() + 0.5, totem.base.getY(), totem.base.getZ() + 0.5, 1.0);
                    return;
                }
                begun = true;
                ticks = 0;
                f.getNavigation().stop();
                f.speak();
                f.setDoing(TheFirst.Doing.STAND);
                gather(sl, f, totem.base);
                return;
            }
            if (ticks % 10 == 0)
                sl.sendParticles(ParticleTypes.ENCHANT, top.x, top.y + 0.8, top.z, 12, 0.5, 0.6, 0.5, 0.6);
            if (ticks % 40 == 0) sl.playSound(null, totem.top(), ModSounds.FIRST_TOTEM_HUM.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (ticks >= EndOverhaulConfig.riteTicks()) {
                BlockPos w = f.well();
                if (w != null) {
                    Cairns c = Cairns.get(sl);
                    c.well(w).lastRite = sl.getGameTime();
                    io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.shine(sl, w);
                    c.setDirty();
                }
                perform(sl, totem.top(), f.getRandom());
                f.playAction("offering");
                totem = null;
            }
        }

        @Override
        public void stop() {
            f.setDoing(TheFirst.Doing.NONE);
            // Broken off before its end: tried again in half the interval.
            if (totem != null && f.level() instanceof ServerLevel sl && f.well() != null) {
                Cairns c = Cairns.get(sl);
                c.well(f.well()).lastRite = sl.getGameTime() - EndOverhaulConfig.riteIntervalTicks() / 2;
                c.setDirty();
            }
            totem = null;
        }
    }

    /** Calls the well's other idle First to stand round the totem at {@code base}. */
    static void gather(ServerLevel sl, TheFirst leader, BlockPos base) {
        List<TheFirst> kin = sl.getEntitiesOfClass(TheFirst.class, leader.getBoundingBox().inflate(16),
                k -> k != leader && k.isAlive() && base != null && leader.well() != null && leader.well().equals(k.well()) && k.getTarget() == null && !k.escorting());
        for (int i = 0; i < kin.size(); i++) {
            double a = i * Math.PI * 2 / Math.max(1, kin.size());
            BlockPos at = groundAt(sl, base.getX() + (int) Math.round(Math.cos(a) * 3), base.getZ() + (int) Math.round(Math.sin(a) * 3), base);
            // They stand it out, facing the totem.
            kin.get(i).attend(Vec3.atCenterOf(base).add(0, 1.5, 0), at, EndOverhaulConfig.riteTicks() + 40, TheFirst.Doing.STAND);
        }
    }

    /**
     * What a rite brings, over the totem's top at {@code top}: one of {@code firstWells.riteOutputs} by weight, an
     * entity summoned or an item set down. Returns the id it brought, or null if the list is empty or names nothing.
     */
    @Nullable
    public static String perform(ServerLevel sl, BlockPos top, RandomSource random) {
        Map<String, Integer> outputs = EndOverhaulConfig.riteOutputs();
        int total = 0;
        for (int w : outputs.values()) total += w;
        if (total <= 0) return null;
        int roll = random.nextInt(total);
        String pick = null;
        for (var e : outputs.entrySet())
            if ((roll -= e.getValue()) < 0) {
                pick = e.getKey();
                break;
            }
        ResourceLocation id = pick == null ? null : ResourceLocation.tryParse(pick);
        if (id == null) return null;
        Vec3 at = Vec3.atBottomCenterOf(top.above());
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), at.x, at.y + 0.3, at.z, 30, 0.3, 0.4, 0.3, 0.05);
        sl.playSound(null, top, ModSounds.FIRST_TOTEM_END.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isPresent() && !BuiltInRegistries.ITEM.containsKey(id)) {
            Entity e = type.get().create(sl);
            if (e == null) return null;
            e.moveTo(at.x, at.y + 0.5, at.z, random.nextFloat() * 360, 0);
            if (e instanceof net.minecraft.world.entity.Mob m) m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(top), MobSpawnType.MOB_SUMMONED, null);
            sl.addFreshEntity(e);
            return pick;
        }
        var item = BuiltInRegistries.ITEM.getOptional(id);
        if (item.isEmpty() || item.get() == net.minecraft.world.item.Items.AIR) return null;
        ItemEntity drop = new ItemEntity(sl, at.x, at.y + 0.3, at.z, new ItemStack(item.get()));
        drop.setDeltaMovement(0, 0.15, 0);
        drop.setDefaultPickUpDelay();
        sl.addFreshEntity(drop);
        return pick;
    }

    // ---- motes ----

    /** Now and then a First goes to a Void Mote drifting close and eats it (never a perched or named one). */
    public static final class EatMoteGoal extends Paced {
        @Nullable
        private io.github.rowena151.endoverhaul.mote.VoidMote mote;
        private int ticks;

        public EatMoteGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return EndOverhaulConfig.moteEatIntervalTicks();
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            if (stillNow(sl) || f.getRandom().nextDouble() >= EndOverhaulConfig.moteEatChance()) return false;
            mote = sl.getEntitiesOfClass(io.github.rowena151.endoverhaul.mote.VoidMote.class, new AABB(f.blockPosition()).inflate(10, 4, 10),
                    m -> m.isAlive() && m.perch() == null && !m.hasCustomName()).stream().findFirst().orElse(null);
            return mote != null;
        }

        @Override
        public void start() {
            ticks = 0;
            f.getNavigation().moveTo(mote, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return mote != null && mote.isAlive() && ticks < 300 && f.getTarget() == null;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || mote == null) return;
            ticks++;
            f.getLookControl().setLookAt(mote);
            if (f.distanceToSqr(mote) > 6.25) {
                if (ticks % 20 == 0) f.getNavigation().moveTo(mote, 1.0);
                return;
            }
            eat(sl, f, mote);
            mote = null;
        }
    }

    /** {@code f} eats {@code mote}: it is gone, and the First is healed a little. */
    public static void eat(ServerLevel sl, TheFirst f, Entity mote) {
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), mote.getX(), mote.getY() + 0.3, mote.getZ(), 16, 0.2, 0.2, 0.2, 0.02);
        sl.playSound(null, mote.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.7F, 0.6F);
        mote.discard();
        f.heal(4.0F);
        f.playAction("offering");
    }

    // ---- the Wayfinder's edge ----

    /** The Wayfinder walks to the edge of the well's ground on the side of the next well, and stands looking out. */
    public static final class EdgeGoal extends Paced {
        @Nullable
        private BlockPos to;
        @Nullable
        private Vec3 look;
        private int ticks;

        public EdgeGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return f.role() == FirstRole.WAYFINDER ? EndOverhaulConfig.wayfinderEdgeTicks() : 0;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || stillNow(sl)) return false;
            var next = Wells.nearest(sl, w.getX(), w.getZ(), EndOverhaulConfig.rodWayfinderIgnoreWithin());
            double a = next.map(n -> Math.atan2(n.z() - w.getZ(), n.x() - w.getX())).orElse(f.getRandom().nextDouble() * Math.PI * 2);
            double reach = Math.max(4, EndOverhaulConfig.firstWellRadius() * 0.75);
            for (double d = reach; d >= 4; d -= 2) {
                BlockPos g = groundAt(sl, w.getX() + (int) Math.round(Math.cos(a) * d), w.getZ() + (int) Math.round(Math.sin(a) * d), w);
                if (g != null && f.isWithinRestriction(g)) {
                    to = g;
                    look = new Vec3(w.getX() + Math.cos(a) * 64, g.getY() + 1.5, w.getZ() + Math.sin(a) * 64);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            ticks = 0;
            f.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && ticks < 500 && f.getTarget() == null;
        }

        @Override
        public void stop() {
            f.setDoing(TheFirst.Doing.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (to == null) return;
            if (!f.getNavigation().isDone() && ticks < 300) return;
            // Stands at the edge a while, looking out toward the next well.
            f.setDoing(TheFirst.Doing.POINT);
            f.getLookControl().setLookAt(look.x, look.y, look.z);
            if (ticks > 420) to = null;
        }
    }

    // ---- hunting ----

    /**
     * Whether {@code e} is a beast the First hunt besides the small prey: a wild adult Breath Grazer or Void Drifter, low
     * enough to reach. Never a baby, nor one a player has a hand in: named, leashed, ridden or carrying anyone,
     * Chorus-saddled (parked or not), out of a bucket, fed, bred or harvested (all of which keep it, persistence
     * required), in love, or owned.
     */
    public static boolean beast(TheFirst f, net.minecraft.world.entity.LivingEntity e) {
        if (!EndOverhaulConfig.huntBeasts()) return false;
        if (!(e instanceof io.github.rowena151.endoverhaul.entity.BreathGrazer) && !(e instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter)) return false;
        return wild(e) && Math.abs(e.getY() - f.getY()) <= 3;
    }

    /** Whether {@code e} is wild: no baby, and nothing a player named, leashed, rode, saddled, bucketed, fed, bred or owns. */
    public static boolean wild(net.minecraft.world.entity.LivingEntity e) {
        if (e.isBaby() || e.hasCustomName() || e.isVehicle() || e.isPassenger()) return false;
        if (e instanceof net.minecraft.world.entity.Mob m && (m.isLeashed() || m.isPersistenceRequired())) return false;
        if (e instanceof net.minecraft.world.entity.animal.Animal a && (a.isInLove() || a.getLoveCause() != null)) return false;
        if (e instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwnerUUID() != null) return false;
        if (e instanceof io.github.rowena151.endoverhaul.mount.ChorusSaddleable s && s.isChorusSaddled()) return false;
        if (e instanceof net.minecraft.world.entity.animal.Bucketable b && b.fromBucket()) return false;
        return true;
    }

    private static double sq(double d) {
        return d * d;
    }
}
