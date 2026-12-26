package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.FishCompany;
import io.github.rowena151.endoverhaul.alive.FolkCompany;
import io.github.rowena151.endoverhaul.alive.Manners;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * What each creature does when a player turns up, comes close, bows, stares, holds out food, jumps about, keeps still, goes
 * away or glides by (Rowen 2026-12-24: "custom things they do when they see players. Just for flair"). Every kind has its
 * own, in the table of its family; they are watched for by one goal, and nothing is gained by any of them. The clips one
 * kind uses only when it meets another ({@code Encounters}) are named here too ({@link Table#clips}).
 */
public final class Antics {
    private Antics() {}

    /** Filled by the families, once. */
    public static final class Table {
        private final Map<EntityType<?>, List<Antic>> rows = new HashMap<>();
        private final Map<EntityType<?>, Set<String>> clips = new HashMap<>();
        private final Map<EntityType<?>, Set<String>> moving = new HashMap<>();
        private final Set<EntityType<?>> afloat = new HashSet<>();
        private final Map<EntityType<?>, List<Pastime>> pastimes = new HashMap<>();

        /** What {@code type} does about players. */
        public void of(EntityType<?> type, Antic... antics) {
            rows.computeIfAbsent(type, t -> new ArrayList<>()).addAll(Arrays.asList(antics));
            for (Antic a : antics) {
                clips.computeIfAbsent(type, t -> new HashSet<>()).add(a.clip());
                if (a.moves()) moving.computeIfAbsent(type, t -> new HashSet<>()).add(a.clip());
            }
        }

        /** What {@code type} does with itself ({@link Pastimes}). */
        public void pastimes(EntityType<?> type, Pastime... rows) {
            pastimes.computeIfAbsent(type, t -> new ArrayList<>()).addAll(Arrays.asList(rows));
            for (Pastime p : rows) {
                clips(type, p.clip());
                if (p.moves()) movingClips(type, p.clip());
            }
        }

        /** Clips it plays only when it meets others. */
        public void clips(EntityType<?> type, String... names) {
            clips.computeIfAbsent(type, t -> new HashSet<>()).addAll(Arrays.asList(names));
        }

        /** The same, for ones that go on while it walks or leaps. */
        public void movingClips(EntityType<?> type, String... names) {
            clips(type, names);
            moving.computeIfAbsent(type, t -> new HashSet<>()).addAll(Arrays.asList(names));
        }

        /** It swims or hangs in the air and never stands still: an antic plays as it goes, and takes nothing over. */
        public void afloat(EntityType<?>... types) {
            afloat.addAll(Arrays.asList(types));
        }
    }

    @Nullable private static Table table;

    private static synchronized Table table() {
        if (table == null) {
            Table t = new Table();
            SmallAntics.fill(t);
            MountAntics.fill(t);
            BrewAntics.fill(t);
            CrawlerAntics.fill(t);
            CityAntics.fill(t);
            FirstAntics.fill(t);
            WaterAntics.fill(t);
            GreatAntics.fill(t);
            SmallPastimes.fill(t);
            MountPastimes.fill(t);
            BrewPastimes.fill(t);
            CrawlerPastimes.fill(t);
            CityPastimes.fill(t);
            FirstPastimes.fill(t);
            WaterPastimes.fill(t);
            GreatPastimes.fill(t);
            table = t;
        }
        return table;
    }

    /** What {@code type} does about players; empty for one that does nothing of its own. */
    public static List<Antic> of(EntityType<?> type) {
        return table().rows.getOrDefault(type, List.of());
    }

    static List<Pastime> pastimes(EntityType<?> type) {
        return table().pastimes.getOrDefault(type, List.of());
    }

    /** Every kind that does something with itself. */
    public static Set<EntityType<?>> potterers() {
        return table().pastimes.keySet();
    }

    /** Every kind with a row. */
    public static Set<EntityType<?>> kinds() {
        return table().rows.keySet();
    }

    /** Every clip of {@code type} named here, for its mood controller. */
    public static Set<String> clips(EntityType<?> type) {
        return table().clips.getOrDefault(type, Set.of());
    }

    /** Whether {@code clip} (its bare name) goes on while {@code type} is on the move. */
    public static boolean moves(EntityType<?> type, String clip) {
        return table().afloat.contains(type) || table().moving.getOrDefault(type, Set.of()).contains(clip);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!(e.getLevel() instanceof ServerLevel) || !(e.getEntity() instanceof Mob mob) || !(mob instanceof GeoEntity) || !MobLifeConfig.enabled()) return;
            boolean afloat = table().afloat.contains(mob.getType());
            if (!of(mob.getType()).isEmpty() && mob.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Watch)) mob.goalSelector.addGoal(3, new Watch(mob, afloat));
            if (!pastimes(mob.getType()).isEmpty() && mob.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Pastimes.Potter)) mob.goalSelector.addGoal(4, new Pastimes.Potter(mob, afloat));
        });
    }

    /** {@code mob} plays {@code clip}, toward {@code to} if that is somebody; whatever small moods it has wait {@code ticks}. For meetings. */
    public static void play(LivingEntity mob, String clip, int ticks) {
        if (!(mob instanceof GeoEntity g)) return;
        settle(mob, ticks);
        g.triggerAnim(Anims.MOOD, clip);
    }

    /** Its other small moods keep quiet for {@code ticks}, so none cuts in. */
    static void settle(LivingEntity mob, int ticks) {
        if (mob instanceof Manners.Mannered m) m.manners().occupy(ticks);
        if (mob instanceof FolkCompany.Folk f) f.company().occupy(ticks);
        if (mob instanceof FishCompany.Shoaler s) s.company().occupy(ticks);
    }

    /** Ticks an asked antic waits for its chance. */
    private static final int ASKED = 40;

    /** The antic {@code clip} begins at the next chance, toward the nearest player. Returns whether {@code mob} has it. For tests and films. */
    public static boolean ask(Mob mob, String clip) {
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof Watch w)
            for (Antic a : of(mob.getType())) if (a.clip().equals(clip)) {
                w.asked = a;
                w.askedUntil = mob.tickCount + ASKED;
                return true;
            }
        return false;
    }

    /** The antic it is at, or null. */
    @Nullable
    public static String at(Mob mob) {
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.isRunning() && g.getGoal() instanceof Watch w && w.now != null) return w.now.clip();
        return null;
    }

    /** Enough of its kind near {@code mob} are at something of the sort already. */
    static boolean crowded(Mob mob) {
        int n = 0;
        for (Mob m : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8), m -> m != mob && m.getType() == mob.getType())) if (at(m) != null || SideWatch.at(m)) n++;
        return n >= MobLifeConfig.anticCrowd();
    }

    /** Whether {@code mob} has nothing better to do than show off. */
    static boolean free(Mob mob) {
        return calm(mob) && !fed(mob);
    }

    /** Somebody near holds out its food: that comes before all but what it does about just that. */
    private static boolean fed(Mob mob) {
        return mob instanceof net.minecraft.world.entity.animal.Animal p && Mind.tempted(p);
    }

    /** The same as {@link #free}, whatever is held out to it. */
    private static boolean calm(Mob mob) {
        if (!mob.isAlive() || mob.isNoAi() || mob.getTarget() != null || mob.hurtTime > 0 || mob.isLeashed() || mob.isPassenger() || mob.isVehicle()
                || mob.getTags().contains(TrialCoreBlockEntity.MOB_TAG) || mob.getPose() == Mind.DOZING) return false;
        if (mob instanceof net.minecraft.world.entity.animal.Animal a && a.isInLove()) return false;
        if (mob instanceof net.minecraft.world.entity.TamableAnimal t && t.isOrderedToSit()) return false;
        if (mob instanceof PathfinderMob p && Encounters.busy(p)) return false;
        if (Minds.of(mob) instanceof Mind m && !m.idle()) return false;
        if (mob instanceof Manners.Mannered m && (!m.calm() || m.dormant())) return false;
        if (mob instanceof FolkCompany.Folk f && (!f.calm() || f.waiting() != null)) return false;
        return !(mob instanceof FishCompany.Shoaler s) || s.calm();
    }

    /** Watches the nearest player and answers what they do. */
    private static final class Watch extends Goal {
        /** How often it looks, ticks (goals are asked every other tick). */
        private static final int LOOK = 4;
        /** Ticks it must have stood before one that needs it to stand begins: a clip sent while it still walks on screen is dropped there. */
        private static final int STOOD = 8;
        private static final double NEAR = 3.2, AWAY = 7;

        private final Mob mob;
        private final boolean afloat;
        private final double sight;
        private final Map<Antic, Integer> ready = new HashMap<>();
        @Nullable private Antic asked, now, next;
        @Nullable private Player who;
        private int t, wait, askedUntil, quietUntil, lastSeen = -1_000_000;
        // what the player has been at
        private boolean near, down;
        private int beside, stared, still, bows, bowUntil, hops, hopUntil;
        private boolean aloft;

        Watch(Mob mob, boolean afloat) {
            this.mob = mob;
            this.afloat = afloat;
            sight = of(mob.getType()).stream().mapToDouble(Antic::range).max().orElse(0);
            setFlags(afloat ? EnumSet.noneOf(Flag.class) : EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (mob.tickCount > askedUntil) asked = null;
            if (asked != null) {
                Player p = mob.level().getNearestPlayer(mob, Math.max(48, sight + 4));
                if (p == null || !mayDo(asked)) return false;
                who = p;
                next = asked;
                asked = null;
                return true;
            }
            if (MobLifeConfig.anticRate() <= 0 || mob.tickCount % LOOK != mob.getId() % LOOK && mob.tickCount % LOOK != (mob.getId() + 1) % LOOK) return false;
            Player p = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), sight + 4, q -> !q.isSpectator() && !q.isInvisible() && q.isAlive());
            if (p == null) {
                if (now == null) forget();
                return false;
            }
            if (p != who) forget();
            who = p;
            EnumSet<Antic.Cue> cues = read(p);
            if (cues.isEmpty() || mob.tickCount < quietUntil || !afloat && !mob.onGround() && !mob.isNoGravity() || !calm(mob)) return false;
            if (fed(mob)) {
                if (!afloat && mob.getNavigation().isInProgress()) return false; // it comes to the hand first: vanilla's TemptGoal rests for 5 seconds once cut short
                cues.retainAll(EnumSet.of(Antic.Cue.TREAT));
            }
            double far = p.distanceTo(mob);
            List<Antic> can = new ArrayList<>();
            for (Antic a : of(mob.getType()))
                if (cues.contains(a.cue()) && far <= a.range() && mob.tickCount >= ready.getOrDefault(a, 0) && a.when().test(mob, p)) can.add(a);
            if (can.isEmpty() || !mob.hasLineOfSight(p) || crowded()) return false;
            next = can.get(mob.getRandom().nextInt(can.size()));
            return true;
        }

        private void forget() {
            who = null;
            near = false;
            beside = stared = still = bows = hops = 0;
        }

        /** What {@code p} is doing now, as far as it can tell. */
        private EnumSet<Antic.Cue> read(Player p) {
            EnumSet<Antic.Cue> out = EnumSet.noneOf(Antic.Cue.class);
            double far = p.distanceTo(mob) - mob.getBbWidth() / 2;
            int tick = mob.tickCount;
            if (tick - lastSeen > MobLifeConfig.anticForgetTicks()) out.add(Antic.Cue.SEEN);
            else lastSeen = tick; // still about
            if (far < NEAR) {
                if (!near && !p.isShiftKeyDown()) out.add(Antic.Cue.NEAR);
                near = true;
                beside += LOOK;
            } else if (near && far > AWAY) {
                if (beside > 60) out.add(Antic.Cue.LEFT);
                near = false;
                beside = 0;
            }
            boolean crouch = p.isShiftKeyDown();
            if (crouch && !down) {
                bows = tick < bowUntil ? bows + 1 : 1;
                bowUntil = tick + 40;
            }
            down = crouch;
            if (bows >= 2 && !crouch) {
                out.add(Antic.Cue.BOW);
                bows = 0;
            }
            boolean up = !p.onGround() && !p.isFallFlying() && !p.getAbilities().flying && !p.isInWater();
            if (up && !aloft) {
                hops = tick < hopUntil ? hops + 1 : 1;
                hopUntil = tick + 40;
            }
            aloft = up;
            if (hops >= 2 && !up) {
                out.add(Antic.Cue.JUMP);
                hops = 0;
            }
            Vec3 to = mob.getBoundingBox().getCenter().subtract(p.getEyePosition());
            double off = to.normalize().dot(p.getViewVector(1)), wide = Math.atan2(Math.max(0.5, mob.getBbWidth()) * 0.7, to.length());
            stared = off > Math.cos(wide) ? stared + LOOK : 0;
            if (stared >= 50) out.add(Antic.Cue.STARED);
            still = near && p.getKnownMovement().lengthSqr() < 1.0E-3 ? still + LOOK : 0;
            if (still >= 100) out.add(Antic.Cue.STILL);
            if (p.isFallFlying()) out.add(Antic.Cue.FLYBY);
            out.add(Antic.Cue.TREAT); // the row's own test says whether it is one
            return out;
        }

        /** Enough of its kind near it are at theirs already: a herd that does the same thing at once looks like a machine. */
        private boolean crowded() {
            return Antics.crowded(mob);
        }

        @Override
        public boolean canContinueToUse() {
            return now != null && who != null && who.isAlive() && who.level() == mob.level() && t < now.ticks() && mayDo(now);
        }

        private boolean mayDo(Antic a) {
            return a.cue() == Antic.Cue.TREAT ? calm(mob) : free(mob);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            now = next;
            next = null;
            t = -1;
            wait = 0;
            lastSeen = mob.tickCount;
            settle(mob, now.ticks() + STOOD);
            if (!afloat) mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (now == null || who == null) return;
            if (!afloat && (now.act() == null || !now.moves())) face();
            if (t < 0) { // it comes to a stand first, and turns to them
                if (!afloat && ++wait < STOOD) return;
                ((GeoEntity) mob).triggerAnim(Anims.MOOD, now.clip());
            }
            t++;
            if (now.act() != null) now.act().tick(mob, who, t);
        }

        private void face() {
            mob.getLookControl().setLookAt(who, 20, 40);
            float yaw = (float) (Mth.atan2(who.getZ() - mob.getZ(), who.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            if (Math.abs(Mth.wrapDegrees(yaw - mob.getYRot())) < 15) return;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, 10));
            mob.yBodyRot = mob.getYRot();
        }

        @Override
        public void stop() {
            if (now != null) {
                if (t >= 0 && t < now.ticks() - 1) ((GeoEntity) mob).stopTriggeredAnim(Anims.MOOD, now.clip()); // something came up
                double r = Math.max(0.01, MobLifeConfig.anticRate());
                ready.put(now, mob.tickCount + (int) (MobLifeConfig.anticCooldown() * (0.75 + mob.getRandom().nextDouble() / 2) / r));
                quietUntil = mob.tickCount + (int) (MobLifeConfig.anticGap() / r);
            }
            now = null;
            stared = still = 0;
        }
    }
}
