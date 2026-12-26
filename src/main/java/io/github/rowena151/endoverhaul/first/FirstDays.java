package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FirstDaysConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.entity.TheFirst.Doing;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The First's days (2026-12-22, docs/07): the vigil round the well, the still spell after it, the Wellkeeper's round of
 * the rim, one walking over to greet another, a Mender mending its kin, and how they meet a player who comes to the
 * well ({@link Regard}). Each is a {@link WellLife.Paced} goal, so nothing is searched every tick.
 */
public final class FirstDays {
    private FirstDays() {}

    /** Dev only (films of a well): every well keeps this part of the day; null for its own time. */
    @Nullable
    public static volatile FirstDay.Phase forced;

    /** The part of the day it is at the well whose Heart is at {@code well}. */
    public static FirstDay.Phase phase(ServerLevel sl, BlockPos well) {
        if (forced != null) return forced;
        if (!FirstDaysConfig.daysOn()) return FirstDay.Phase.WORK;
        int day = FirstDaysConfig.dayTicks();
        return FirstDay.phase(FirstDay.time(sl.getGameTime(), well.getX(), well.getZ(), day), day, FirstDaysConfig.vigilTicks(), FirstDaysConfig.stillTicks());
    }

    /** A goal that looks at something every tick and lets go of its pose when it ends. */
    private abstract static class Standing extends WellLife.Paced {
        Standing(TheFirst f) {
            super(f);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            f.setDoing(Doing.NONE);
            f.getNavigation().stop();
        }

        /** Nothing more pressing has come up. */
        final boolean free() {
            return f.getTarget() == null && !f.mourning() && !f.watchingNow() && !f.escorting();
        }

        /** Walks to {@code to}; true once within {@code reach} of it on the flat. Stops there. */
        final boolean arrive(BlockPos to, double reach) {
            if (Math.hypot(f.getX() - to.getX() - 0.5, f.getZ() - to.getZ() - 0.5) <= reach) {
                f.getNavigation().stop();
                return true;
            }
            if (f.getNavigation().isDone()) f.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
            return false;
        }
    }

    /** Ground to stand on about {@code r} out from the well at angle {@code a}, level with it; null if there is none. */
    @Nullable
    static BlockPos beside(ServerLevel sl, BlockPos well, double a, double r) {
        for (double d = r; d <= r + 1.6; d += 0.8) {
            BlockPos g = WellLife.groundAt(sl, well.getX() + (int) Math.round(Math.cos(a) * d), well.getZ() + (int) Math.round(Math.sin(a) * d), well);
            if (g != null && Math.abs(g.getY() - well.getY()) <= 1) return g;
        }
        return null;
    }

    // ---- the vigil ----

    /**
     * In the vigil every First of the well stands in a ring round it, facing in, and one gesture passes from each to the
     * next, a thread of souls going from its hands into the liquid. A well mourning its Wellkeeper stands it bowed.
     */
    public static final class VigilGoal extends Standing {
        @Nullable
        private BlockPos to;
        private int slot, count, late;

        public VigilGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return 40;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            WellHeartBlockEntity heart = f.heart();
            if (w == null || heart == null || f.hurriedAway(getClass()) || f.carried() > 0 || phase(sl, w) != FirstDay.Phase.VIGIL) return false;
            List<TheFirst> kin = new ArrayList<>(heart.first(sl));
            kin.sort(Comparator.comparing(TheFirst::getUUID));
            slot = kin.indexOf(f);
            count = kin.size();
            if (slot < 0) return false;
            to = beside(sl, w, Math.PI * 2 * slot / count + 0.4, 3.2);
            return to != null;
        }

        @Override
        public void start() {
            late = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && f.well() != null && free() && late < 400 && f.level() instanceof ServerLevel sl && phase(sl, f.well()) == FirstDay.Phase.VIGIL;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || to == null || f.well() == null) return;
            BlockPos w = f.well();
            if (!arrive(to, 0.9)) {
                late++;
                return;
            }
            WellHeartBlockEntity heart = f.heart();
            long now = sl.getGameTime();
            f.setDoing(heart != null && heart.quiet(now) ? Doing.GRIEVE : Doing.STAND);
            f.getLookControl().setLookAt(w.getX() + 0.5, w.getY() + 0.8, w.getZ() + 0.5);
            if (!FirstDay.turn(now, slot, count, FirstDaysConfig.vigilRoundTicks())) return;
            f.playAction("offering");
            thread(sl, f, Vec3.atCenterOf(w).add(0, 0.3, 0));
            // Each a little higher than the one before it, so a round of the ring is a slow phrase.
            sl.playSound(null, f.getX(), f.getEyeY(), f.getZ(), ModSounds.THE_FIRST_AMBIENT.get(), SoundSource.NEUTRAL, 0.5F, 0.85F + 0.07F * (slot % 5));
            if (slot == 0) sl.sendParticles(ParticleTypes.SCULK_SOUL, w.getX() + 0.5, w.getY() + 0.8, w.getZ() + 0.5, 8, 0.7, 0.1, 0.7, 0.03);
        }
    }

    /** A thread of light from {@code f}'s hands to {@code to}. */
    static void thread(ServerLevel sl, TheFirst f, Vec3 to) {
        Vec3 from = f.position().add(Vec3.directionFromRotation(0, f.yBodyRot).scale(0.6)).add(0, f.getBbHeight() * 0.55, 0);
        for (int i = 0; i <= 10; i++) {
            Vec3 p = from.lerp(to, i / 10.0);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
        sl.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y, from.z, 1, 0.05, 0.05, 0.05, 0.0);
    }

    // ---- stillness ----

    /** At the day's end each is still in a place of its own: a grave cairn, the totem, a cairn, the chorus, the rim. */
    public static final class StillGoal extends Standing {
        @Nullable
        private BlockPos to;
        private Vec3 look = Vec3.ZERO;
        private int late;

        public StillGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return 100;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || f.hurriedAway(getClass()) || phase(sl, w) != FirstDay.Phase.STILL) return false;
            BlockPos at = place(sl, w);
            // Beside its place, on the well's side of it; with none, somewhere about the well, looking out.
            to = at == null ? null : near(sl, at, w);
            look = at == null ? Vec3.ZERO : Vec3.atCenterOf(at).add(0, 1, 0);
            if (to == null) {
                double a = f.getRandom().nextDouble() * Math.PI * 2;
                to = beside(sl, w, a, f.role() == FirstRole.WELLKEEPER ? 3.2 : 5);
                if (to == null) return false;
                Vec3 out = f.role() == FirstRole.WELLKEEPER ? Vec3.atCenterOf(w) : Vec3.atCenterOf(w).add(Math.cos(a) * 32, 2, Math.sin(a) * 32);
                look = out;
            }
            return true;
        }

        @Nullable
        private BlockPos place(ServerLevel sl, BlockPos w) {
            Cairns.Well made = Cairns.get(sl).wellIfAny(w);
            if (made == null) return null;
            int kind = switch (f.role()) {
                case MOURNER -> FirstWellSites.GRAVE;
                case ELDER -> FirstWellSites.TOTEM;
                case GATHERER -> FirstWellSites.CAIRN;
                default -> -1;
            };
            if (f.role() == FirstRole.MENDER && !made.crops.isEmpty()) return made.crops.get(0);
            for (Cairns.Stack s : made.stacks) if (s.kind == kind && s.built > 0) return s.base;
            return null;
        }

        @Nullable
        private static BlockPos near(ServerLevel sl, BlockPos at, BlockPos w) {
            double a = Math.atan2(w.getZ() - at.getZ(), w.getX() - at.getX());
            for (double turn : new double[] {0, 0.8, -0.8, 1.6, -1.6}) {
                BlockPos g = WellLife.groundAt(sl, at.getX() + (int) Math.round(Math.cos(a + turn) * 2), at.getZ() + (int) Math.round(Math.sin(a + turn) * 2), at);
                if (g != null && Math.abs(g.getY() - at.getY()) <= 1) return g;
            }
            return null;
        }

        @Override
        public void start() {
            late = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && f.well() != null && free() && late < 400 && f.level() instanceof ServerLevel sl && phase(sl, f.well()) == FirstDay.Phase.STILL;
        }

        @Override
        public void tick() {
            if (to == null) return;
            if (!arrive(to, 1.0)) {
                late++;
                return;
            }
            f.setDoing(f.role() == FirstRole.MOURNER ? Doing.GRIEVE : f.role() == FirstRole.WAYFINDER ? Doing.POINT : Doing.STAND);
            f.getLookControl().setLookAt(look);
        }
    }

    // ---- the Wellkeeper's round ----

    /** The Wellkeeper walks the rim, stopping at each side to draw its hands over the liquid, which stirs under them. */
    public static final class RimGoal extends Standing {
        private static final int STOP_TICKS = 60;
        private int sides, held, late;
        private double from;
        @Nullable
        private BlockPos to;

        public RimGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return f.role() == FirstRole.WELLKEEPER ? FirstDaysConfig.rimIntervalTicks() : 0;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            BlockPos w = f.well();
            if (w == null || f.heart() == null || f.hurriedAway(getClass()) || stillNow(sl)) return false;
            from = Math.atan2(f.getZ() - w.getZ() - 0.5, f.getX() - w.getX() - 0.5);
            sides = 0;
            return next(sl, w);
        }

        /** On to the next side with ground to stand on; false once round. */
        private boolean next(ServerLevel sl, BlockPos w) {
            held = late = 0;
            for (; sides < 4; ) {
                to = beside(sl, w, from + Math.PI / 2 * sides++, 2.8);
                if (to != null) return true;
            }
            to = null;
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && f.well() != null && free();
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || to == null || f.well() == null) return;
            BlockPos w = f.well();
            f.getLookControl().setLookAt(w.getX() + 0.5, w.getY() + 0.5, w.getZ() + 0.5);
            if (!arrive(to, 0.9)) {
                f.setDoing(Doing.NONE);
                if (++late > 160) next(sl, w);
                return;
            }
            f.setDoing(Doing.TEND_WELL);
            WellHeartBlockEntity heart = f.heart();
            boolean full = heart != null && heart.full();
            if (++held % 12 == 0) {
                // The liquid nearest it answers its hands; a dry well only gives dust.
                Vec3 c = Vec3.atCenterOf(w), at = c.add(f.position().subtract(c).multiply(1, 0, 1).normalize().scale(1.2)).add(0, 0.2, 0);
                sl.sendParticles(full ? ModWeather.VOID_SPARK.get() : ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 5, 0.3, 0.05, 0.3, 0.02);
                if (full && held == 36) sl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.1, at.z, 2, 0.15, 0.05, 0.15, 0.02);
            }
            if (held == 24) sl.playSound(null, w, ModSounds.WELL_SURFACE.get(), SoundSource.BLOCKS, 0.35F, full ? 0.8F : 0.5F);
            if (held >= STOP_TICKS) next(sl, w);
        }
    }

    // ---- each other ----

    /** One walks over to another; it bows, and the other answers. An Elder is bowed to first, whoever came. */
    public static final class MeetGoal extends Standing {
        @Nullable
        private TheFirst kin;
        private int late, met;

        public MeetGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return FirstDaysConfig.meetIntervalTicks();
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            WellHeartBlockEntity heart = f.heart();
            if (heart == null || f.hurriedAway(getClass()) || stillNow(sl)) return false;
            List<TheFirst> idle = heart.first(sl).stream().filter(k -> k != f && k.idle() && k.distanceToSqr(f) < 14 * 14).toList();
            if (idle.isEmpty()) return false;
            kin = idle.get(f.getRandom().nextInt(idle.size()));
            return true;
        }

        @Override
        public void start() {
            late = met = 0;
            kin.attend(f, 300, Doing.NONE);
            f.getNavigation().moveTo(kin, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return kin != null && kin.isAlive() && kin.attending(f) && free() && late < 260;
        }

        @Override
        public void stop() {
            if (kin != null && kin.attending(f)) kin.attend(null, 0, Doing.NONE);
            kin = null;
            super.stop();
        }

        @Override
        public void tick() {
            if (kin == null) return;
            f.getLookControl().setLookAt(kin);
            if (met == 0 && f.distanceToSqr(kin) > 2.8 * 2.8) {
                if (++late % 20 == 0) f.getNavigation().moveTo(kin, 1.0);
                return;
            }
            f.getNavigation().stop();
            boolean elderCame = f.role() == FirstRole.ELDER;
            TheFirst first = elderCame ? kin : f, second = elderCame ? f : kin;
            switch (++met) {
                case 12 -> {
                    first.playAction("bow");
                    first.speak();
                }
                case 48 -> {
                    second.playAction(second.role() == FirstRole.ELDER ? "offering" : "bow");
                    second.speak();
                }
                case 110 -> {
                    kin.attend(null, 0, Doing.NONE);
                    kin = null;
                }
                default -> {
                }
            }
        }
    }

    /** The Mender goes to hurt kin and holds its hands to them until they are mended some. */
    public static final class MendKinGoal extends Standing {
        @Nullable
        private TheFirst kin;
        private int late, held;

        public MendKinGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return f.role() == FirstRole.MENDER ? FirstDaysConfig.mendIntervalTicks() : 0;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            WellHeartBlockEntity heart = f.heart();
            if (heart == null || FirstDaysConfig.mendHealth() <= 0) return false;
            kin = heart.first(sl).stream().filter(k -> k != f && k.getHealth() < k.getMaxHealth() - 0.5F && k.getTarget() == null && !k.escorting() && !k.attending() && k.distanceToSqr(f) < 20 * 20)
                    .min(Comparator.comparingDouble(TheFirst::getHealth)).orElse(null);
            return kin != null;
        }

        @Override
        public void start() {
            late = held = 0;
            kin.attend(f, 300, Doing.NONE);
        }

        @Override
        public boolean canContinueToUse() {
            return kin != null && kin.isAlive() && free() && late < 260;
        }

        @Override
        public void stop() {
            if (kin != null && kin.attending(f)) kin.attend(null, 0, Doing.NONE);
            kin = null;
            super.stop();
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || kin == null) return;
            f.getLookControl().setLookAt(kin);
            if (f.distanceToSqr(kin) > 2.6 * 2.6) {
                f.setDoing(Doing.NONE);
                if (late++ % 20 == 0) f.getNavigation().moveTo(kin, 1.0);
                return;
            }
            f.getNavigation().stop();
            f.setDoing(Doing.MEND);
            if (++held % 8 == 0) sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP, kin.getX(), kin.getY() + 1.4, kin.getZ(), 4, 0.3, 0.6, 0.3, 0.02);
            if (held < 60) return;
            kin.heal((float) FirstDaysConfig.mendHealth());
            sl.sendParticles(ParticleTypes.SCULK_SOUL, kin.getX(), kin.getY() + 1.4, kin.getZ(), 6, 0.3, 0.6, 0.3, 0.02);
            sl.playSound(null, kin.blockPosition(), ModSounds.FIRST_MEND.get(), SoundSource.NEUTRAL, 0.6F, 1.0F);
            // Unless a rite or an offering has called it away meanwhile.
            if (kin.attending(f)) {
                kin.attend(null, 0, Doing.NONE);
                kin.playAction("bow");
            }
            kin = null;
        }
    }

    // ---- prey that dug itself in ----

    /** It walks to where the Shardmole it hunted dug itself in, bends over the spot and searches the ground with its hands, then gives up. */
    public static final class SearchGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final TheFirst f;
        @Nullable
        private BlockPos at;
        private int late, bent;

        public SearchGoal(TheFirst f) {
            this.f = f;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean free() {
            return f.getTarget() == null && !f.mourning() && !f.watchingNow() && !f.escorting() && !f.attending();
        }

        @Override
        public boolean canUse() {
            at = f.takeLostPrey();
            return at != null && FirstDaysConfig.searchTicks() > 0 && free();
        }

        @Override
        public void start() {
            late = bent = 0;
            f.setSearching(true);
        }

        @Override
        public boolean canContinueToUse() {
            return at != null && free() && late < 160 && bent < FirstDaysConfig.searchTicks();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl) || at == null) return;
            f.getLookControl().setLookAt(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            if (bent == 0 && Math.hypot(f.getX() - at.getX() - 0.5, f.getZ() - at.getZ() - 0.5) > 1.6) {
                if (late++ % 20 == 0) f.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1.0);
                return;
            }
            f.getNavigation().stop();
            f.setDoing(Doing.FORAGE);
            // Its hands turn the ground over.
            var ground = sl.getBlockState(at.below());
            if (++bent % 14 != 0 || ground.isAir()) return;
            double a = f.getRandom().nextDouble() * Math.PI * 2;
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground),
                    at.getX() + 0.5 + Math.cos(a) * 0.5, at.getY() + 0.05, at.getZ() + 0.5 + Math.sin(a) * 0.5, 6, 0.15, 0.02, 0.15, 0.0);
            sl.playSound(null, at, ground.getSoundType(sl, at.below(), f).getHitSound(), SoundSource.NEUTRAL, 0.35F, 0.7F + f.getRandom().nextFloat() * 0.2F);
        }

        @Override
        public void stop() {
            at = null;
            f.setSearching(false);
            f.setDoing(Doing.NONE);
            f.getNavigation().stop();
        }
    }

    // ---- a mote set free ----

    /** A mote let out of its bottle by the well: those about who see it turn and watch it rise, and the nearest nods. */
    public static void moteFreed(ServerLevel sl, WellHeartBlockEntity heart, net.minecraft.world.entity.Entity mote) {
        int ticks = FirstDaysConfig.moteWatchTicks();
        if (ticks <= 0) return;
        List<TheFirst> near = heart.first(sl).stream().filter(k -> k.idle() && k.distanceToSqr(mote) < 16 * 16 && k.hasLineOfSight(mote))
                .sorted(Comparator.comparingDouble(k -> k.distanceToSqr(mote))).toList();
        for (TheFirst k : near) k.attend(mote, ticks, Doing.NONE);
        if (!near.isEmpty()) near.get(0).playSoon("nod", Math.min(ticks / 2, 30)); // once it has turned
    }

    // ---- a player at the well ----

    /**
     * A player has come to the well. The first of them to notice answers for all: a stranger is watched, one they know is
     * bowed to, to a friend it walks over and the others turn and bow in turn. From one who wronged them each
     * turns its back, for as long as they stay near. None of them ever flees or strikes.
     */
    public static final class GreetGoal extends Standing {
        @Nullable
        private Player player;
        private Regard.Tier tier = Regard.Tier.STRANGER;
        private int ticks;

        public GreetGoal(TheFirst f) {
            super(f);
        }

        @Override
        protected int interval() {
            return FirstDaysConfig.regardOn() ? 20 : 0;
        }

        @Override
        protected boolean ready(ServerLevel sl) {
            WellHeartBlockEntity heart = f.heart();
            if (heart == null || f.hurriedAway(getClass()) || f.carried() > 0) return false;
            double range = FirstDaysConfig.greetRange();
            long now = sl.getGameTime();
            // the nearest it has not greeted yet: one it knows already, standing nearer, keeps nobody from a greeting
            Player p = sl.getNearestPlayer(f.getX(), f.getY(), f.getZ(), range, e -> e.closerThan(f, range) && !e.isSpectator()
                    && (heart.regard(e.getUUID(), now) == Regard.Tier.WRONGED || heart.wouldGreet(e.getUUID(), now)) && f.hasLineOfSight(e));
            if (p == null) return false;
            tier = heart.regard(p.getUUID(), now);
            if (tier != Regard.Tier.WRONGED && !heart.greets(p.getUUID(), now)) return false;
            player = p;
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            f.getNavigation().stop();
            if (tier != Regard.Tier.FRIEND || f.heart() == null || !(f.level() instanceof ServerLevel sl)) return;
            for (TheFirst k : f.heart().first(sl)) if (k != f && k.idle() && k.distanceToSqr(player) < 16 * 16) k.attend(player, 100, Doing.NONE);
        }

        @Override
        public boolean canContinueToUse() {
            if (player == null || !player.isAlive() || player.isSpectator() || player.level() != f.level() || !free()) return false;
            double far = FirstDaysConfig.greetRange() + 4;
            if (f.distanceToSqr(player) > far * far) return false;
            return tier == Regard.Tier.WRONGED ? ticks < 1200 : ticks < (tier == Regard.Tier.FRIEND ? 140 : 100);
        }

        @Override
        public void tick() {
            if (player == null || !(f.level() instanceof ServerLevel sl)) return;
            ticks++;
            if (tier == Regard.Tier.WRONGED) {
                f.setDoing(Doing.TURNED);
                Vec3 away = f.position().subtract(player.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                away = f.position().add(away.normalize().scale(6));
                f.getLookControl().setLookAt(away.x, f.getEyeY() - 1.5, away.z);
                // A gift may have won it back meanwhile.
                if (ticks % 40 == 0 && (f.heart() == null || f.heart().regard(player.getUUID(), sl.getGameTime()) != Regard.Tier.WRONGED)) player = null;
                return;
            }
            f.getLookControl().setLookAt(player);
            if (tier == Regard.Tier.STRANGER) return;
            if (tier == Regard.Tier.FRIEND && ticks < 40 && f.distanceToSqr(player) > 3.2 * 3.2) {
                if (ticks % 10 == 1) f.getNavigation().moveTo(player, 1.0);
                return;
            }
            f.getNavigation().stop();
            if (tier == Regard.Tier.KNOWN && ticks == 20 || tier == Regard.Tier.FRIEND && ticks == 44) {
                f.playAction("bow");
                f.speak();
            }
            if (tier == Regard.Tier.FRIEND && ticks >= 54 && ticks % 10 == 4 && f.heart() != null) {
                // The others, one after another.
                int i = (ticks - 54) / 10;
                List<TheFirst> kin = f.heart().first(sl).stream().filter(k -> k != f && k.attending(player)).sorted(Comparator.comparing(TheFirst::getUUID)).toList();
                if (i < kin.size()) kin.get(i).playAction("bow");
            }
        }

        @Override
        public void stop() {
            player = null;
            super.stop();
        }
    }
}
