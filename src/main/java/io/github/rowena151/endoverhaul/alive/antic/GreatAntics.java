package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.antic.Antic.Cue;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.config.YoungDragonConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The dragons and Wyrms: what each does about a player ({@link Antics}), and about each other ({@link #meet}). Their clips
 * lie over whatever the body is at ({@code anim/motion}); art: {@code scripts/models/great_antics.py}. A dragon that fights,
 * hunts or sleeps does none of it.
 */
public final class GreatAntics {
    private GreatAntics() {}

    static void fill(Antics.Table t) {
        var dragon = ModDragon.CLUSTER_DRAGON.get();
        BiPredicate<Mob, Player> sovereign = (m, p) -> m instanceof ClusterDragon d && !d.isWild() && d.atEase() && ahead(m, p, 80);
        BiPredicate<Mob, Player> ragwing = (m, p) -> m instanceof ClusterDragon d && d.isWild() && d.atEase() && ahead(m, p, 80);
        t.afloat(dragon, ModSkyLife.SKY_DRAGON.get(), ModYoungDragons.YOUNG_DRAGON.get(), ModWyrms.WYRM.get(), ModElderWyrms.ELDER_WYRM.get(), ModWyrms.WYRM_SHADOW.get());

        t.of(dragon, // the Eyrie Sovereign
                new Antic("loom_heed", Cue.SEEN, 48, 80).when(sovereign),
                new Antic("eye_peek", Cue.NEAR, 24, 86).when(sovereign),
                new Antic("old_greet", Cue.BOW, 40, 88).when(sovereign),
                new Antic("outstare_snort", Cue.STARED, 32, 80).when(sovereign).act((m, p, i) -> {
                    if (i == 39) puff(m, p, 14, 0.45);
                }),
                new Antic("left_peek", Cue.FLYBY, 56, 70).when((m, p) -> cruises(m, false) && side(m, p) < 0),
                new Antic("right_peek", Cue.FLYBY, 56, 70).when((m, p) -> cruises(m, false) && side(m, p) >= 0));
        t.of(dragon, // the Ragwing
                new Antic("slink_heed", Cue.SEEN, 48, 64).when(ragwing),
                new Antic("snatch_scent", Cue.NEAR, 24, 68).when(ragwing),
                new Antic("scrape_greet", Cue.BOW, 40, 62).when(ragwing),
                new Antic("broadside_rattle", Cue.STARED, 32, 60).when(ragwing),
                new Antic("left_perk", Cue.FLYBY, 56, 52).when((m, p) -> cruises(m, true) && side(m, p) < 0),
                new Antic("right_perk", Cue.FLYBY, 56, 52).when((m, p) -> cruises(m, true) && side(m, p) >= 0));
        t.clips(dragon, "nestle_groom");

        BiPredicate<Mob, Player> veilwing = (m, p) -> m instanceof SkyDragon d && stands(d) && ahead(m, p, 90);
        t.of(ModSkyLife.SKY_DRAGON.get(),
                new Antic("crest_perk", Cue.SEEN, 48, 72).when(veilwing),
                // it is off before anyone is as near as NEAR asks: this one is for whoever stops just short of where it warns them (TREAT leaves it to the test)
                new Antic("veil_peek", Cue.TREAT, 30, 80).when((m, p) -> veilwing.test(m, p) && p.distanceTo(m) - m.getBbWidth() / 2 < SkyLifeConfig.waryDistance() + 8 && p.getKnownMovement().lengthSqr() < 0.01),
                new Antic("curtain_display", Cue.BOW, 40, 88).when(veilwing),
                new Antic("one_wing_unfurl", Cue.STARED, 32, 88).when(veilwing),
                new Antic("left_sail", Cue.FLYBY, 56, 70).when((m, p) -> flies(m) && side(m, p) < 0),
                new Antic("right_sail", Cue.FLYBY, 56, 70).when((m, p) -> flies(m) && side(m, p) >= 0));

        Antic.Act hopsRound = (m, p, i) -> {
            if (m instanceof YoungDragon d && d.isPerched()) turnTo(m, p, 9, 12);
        };
        t.of(ModYoungDragons.YOUNG_DRAGON.get(),
                new Antic("flat_perk", Cue.SEEN, 40, 66).when(GreatAntics::trusts).act(hopsRound),
                new Antic("bow_play", Cue.BOW, 32, 58).when(GreatAntics::trusts).act(hopsRound),
                new Antic("spring_play", Cue.JUMP, 24, 54).when(GreatAntics::trusts).act(hopsRound),
                new Antic("creep_scent", Cue.NEAR, 12, 60).when(GreatAntics::trusts).act(hopsRound),
                new Antic("left_wonder", Cue.LEFT, 24, 72).when(GreatAntics::trusts).act(hopsRound),
                new Antic("tumble_left_play", Cue.FLYBY, 32, 54).when((m, p) -> glides(m) && side(m, p) < 0),
                new Antic("tumble_right_play", Cue.FLYBY, 32, 54).when((m, p) -> glides(m) && side(m, p) >= 0));
        t.clips(ModYoungDragons.YOUNG_DRAGON.get(), "small_greet");

        BiPredicate<Mob, Player> swims = (m, p) -> m instanceof Wyrm w && w.free() && w.dance == null && !w.isCurled();
        t.of(ModWyrms.WYRM.get(),
                new Antic("hook_perk", Cue.SEEN, 20, 64).when(swims).moving((m, p, i) -> hang(m, p, 9)),
                new Antic("ripple_greet", Cue.BOW, 16, 58).when(swims).moving((m, p, i) -> hang(m, p, 9)),
                new Antic("nose_taste", Cue.NEAR, 10, 58).when((m, p) -> swims.test(m, p) && ((Wyrm) m).isTended()).moving((m, p, i) -> {
                    hang(m, p, 9);
                    if (i == 39) puff(m, p, 4, 0.12);
                }),
                new Antic("behind_peek", Cue.STARED, 14, 72).when(swims).moving((m, p, i) -> hang(m, p, 7)),
                new Antic("bob_play", Cue.JUMP, 14, 50).when(swims).moving((m, p, i) -> hang(m, p, 9)));
        t.clips(ModWyrms.WYRM.get(), "yield_greet");

        BiPredicate<Mob, Player> moored = (m, p) -> m instanceof ElderWyrm w && w.flying();
        t.of(ModElderWyrms.ELDER_WYRM.get(),
                new Antic("sail_heed", Cue.SEEN, 28, 92).when(moored).moving((m, p, i) -> hang(m, p, 3)),
                new Antic("antler_greet", Cue.BOW, 20, 100).when(moored).moving((m, p, i) -> hang(m, p, 3)),
                new Antic("whisker_scent", Cue.NEAR, 14, 96).when(moored).moving((m, p, i) -> hang(m, p, 3)),
                new Antic("eyes_wonder", Cue.STARED, 18, 96).when(moored).moving((m, p, i) -> hang(m, p, 3)),
                new Antic("spread_sail", Cue.FLYBY, 32, 82).when(moored));

        t.of(ModWyrms.WYRM_SHADOW.get(),
                new Antic("flat_heed", Cue.SEEN, 32, 64),
                new Antic("bell_greet", Cue.BOW, 28, 68),
                new Antic("hem_shiver", Cue.STARED, 24, 58),
                new Antic("over_sail", Cue.FLYBY, 32, 60));
    }

    // ---- whether it would ----

    private static boolean cruises(Mob m, boolean wild) {
        return m instanceof ClusterDragon d && d.isWild() == wild && d.cruising();
    }

    private static boolean stands(SkyDragon d) {
        return d.mode() == SkyDragon.PERCHED && !d.isWarning();
    }

    private static boolean flies(Mob m) {
        return m instanceof SkyDragon d && (d.mode() == SkyDragon.SOARING || d.mode() == SkyDragon.ESCORTING);
    }

    private static boolean glides(Mob m) {
        return m instanceof YoungDragon d && d.mode() == YoungDragon.GLIDE_MODE;
    }

    /** An Eyas plays up only to someone it lets come near, or who is too far off to flee from. */
    private static boolean trusts(Mob m, Player p) {
        return m instanceof YoungDragon d && awake(d) && (d.isCalm() || YoungDragon.offering(p) || p.distanceTo(d) > YoungDragonConfig.fleeDistance());
    }

    private static boolean awake(YoungDragon d) {
        return d.mode() == YoungDragon.PERCH_MODE && !d.isAsleep() && !d.isStartled();
    }

    /** Degrees round from its nose to {@code at}, + to its right. The End dragon's own yaw points along its tail. */
    private static float side(Mob m, Entity at) {
        float faces = m instanceof EnderDragon ? m.getYRot() + 180 : m.getYRot();
        return Mth.wrapDegrees((float) (Mth.atan2(at.getZ() - m.getZ(), at.getX() - m.getX()) * Mth.RAD_TO_DEG) - 90 - faces);
    }

    /** These stand as they landed and turn only their heads: a bow to somebody behind them is for nobody. */
    private static boolean ahead(Mob m, Entity at, float within) {
        return Math.abs(side(m, at)) < within;
    }

    // ---- what goes with the clip ----

    private static void turnTo(Mob m, Entity to, float most, float near) {
        float off = side(m, to);
        if (Math.abs(off) < near) return;
        m.setYRot(m.getYRot() + Mth.clamp(off, -most, most));
        m.yBodyRot = m.getYRot();
    }

    /** A Wyrm stops where it is in the air and comes round to them. */
    private static void hang(Mob m, Entity to, float turn) {
        m.getNavigation().stop();
        m.setDeltaMovement(m.getDeltaMovement().scale(0.82));
        m.getLookControl().setLookAt(to, 20, 30);
        turnTo(m, to, turn, 4);
    }

    /** Breath blown at somebody from its nose. */
    private static void puff(Mob m, Entity at, int bits, double fast) {
        if (!(m.level() instanceof ServerLevel server)) return;
        Vec3 way = at.getEyePosition().subtract(m.getEyePosition()).normalize();
        Vec3 from = m instanceof ClusterDragon d ? d.head.getBoundingBox().getCenter().add(way.scale(2)) : m.getEyePosition().add(way.scale(m.getBbWidth() * 0.6));
        for (int i = 0; i < bits; i++) {
            Vec3 v = way.add(m.getRandom().nextGaussian() * 0.16, m.getRandom().nextGaussian() * 0.12, m.getRandom().nextGaussian() * 0.16).scale(fast * (0.5 + m.getRandom().nextDouble()));
            server.sendParticles(ModWeather.ABYSS_BREATH.get(), from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
    }

    // ---- each other ----

    /** Whom each is showing something, and until when; when it will next. */
    private record Shown(Entity to, int until, int again) {}

    private static final Map<Mob, Shown> SHOWN = new WeakHashMap<>();

    /** Whom {@code me} does something about just now, for its eyes to be on, or null. */
    @Nullable
    public static Entity minds(Mob me) {
        Shown s = SHOWN.get(me);
        if (s != null && me.tickCount < s.until && s.to.isAlive()) return s.to;
        return Antics.at(me) == null ? null : me.level().getNearestPlayer(me, 64);
    }

    private static boolean ready(Mob m) {
        Shown s = SHOWN.get(m);
        return (s == null || m.tickCount >= s.again) && m.getTarget() == null && m.hurtTime == 0 && !m.isVehicle() && !m.isNoAi() && Antics.at(m) == null;
    }

    private static void show(Mob me, Entity to, String clip, int ticks) {
        double rate = Math.max(0.01, MobLifeConfig.encounterRate());
        SHOWN.put(me, new Shown(to, me.tickCount + ticks, me.tickCount + ticks + (int) (MobLifeConfig.encounterCooldown() * (0.75 + me.getRandom().nextDouble() / 2) / rate)));
        Antics.play(me, clip, ticks);
    }

    @Nullable
    private static <T extends Mob> T near(Mob me, Class<T> kind, double r, Predicate<T> which) {
        T best = null;
        for (T o : me.level().getEntitiesOfClass(kind, me.getBoundingBox().inflate(r), o -> o != me && o.isAlive() && which.test(o)))
            if ((best == null || o.distanceToSqr(me) < best.distanceToSqr(me)) && me.hasLineOfSight(o)) best = o;
        return best;
    }

    /**
     * Server, each tick of a great one: now and then it does something about another that is by. An Eyas makes itself small
     * before any grown dragon, and a Ragwing lays its chin over its own; a Ragwing shows a passing Veilwing its side, two
     * Veilwings open their wings to each other or tip them in the air, a Wyrm rolls over for its elder, who looks it over, and
     * a shadow bows to the Wyrm that cast it.
     */
    public static void meet(Mob me) {
        if ((me.tickCount + me.getId()) % 20 != 0 || MobLifeConfig.encounterRate() <= 0 || !ready(me)) return;
        switch (me) {
            case YoungDragon small when awake(small) -> {
                ClusterDragon great = near(small, ClusterDragon.class, 32, d -> d.calm() && !d.isDeadOrDying());
                Mob grown = great != null ? great : near(small, SkyDragon.class, 32, d -> !d.isHunting());
                if (grown == null) return;
                float off = side(small, grown);
                if (Math.abs(off) > 60) small.setYRot(small.getYRot() + off * 0.8F);
                show(small, grown, "small_greet", 68);
                if (great != null && great.isWild() && great.atEase() && ready(great) && ahead(great, small, 70)) show(great, small, "nestle_groom", 80);
                else if (grown instanceof SkyDragon s && stands(s) && ready(s)) show(s, small, "crest_perk", 72);
            }
            case ClusterDragon d when d.isWild() && d.atEase() -> {
                SkyDragon rival = near(d, SkyDragon.class, 40, s -> !s.isHunting());
                if (rival != null) show(d, rival, "broadside_rattle", 60);
            }
            case ClusterDragon d when !d.isWild() && d.atEase() -> {
                SkyDragon other = near(d, SkyDragon.class, 48, s -> !s.isPerched());
                if (other != null) show(d, other, "loom_heed", 80);
            }
            case SkyDragon d when stands(d) -> {
                SkyDragon other = near(d, SkyDragon.class, 40, s -> !s.isHunting());
                if (other == null) return;
                show(d, other, "curtain_display", 88);
                if (stands(other) && ready(other)) show(other, d, "crest_perk", 72);
            }
            case SkyDragon d when d.mode() == SkyDragon.WINGING -> {
                SkyDragon other = near(d, SkyDragon.class, 24, s -> s.mode() == SkyDragon.WINGING);
                if (other != null) show(d, other, side(d, other) < 0 ? "left_sail" : "right_sail", 70);
            }
            case Wyrm w when w.free() && w.dance == null && !w.isCurled() -> {
                ElderWyrm elder = near(w, ElderWyrm.class, 12, e -> e.flying() && !e.isVehicle());
                if (elder == null) return;
                show(w, elder, "yield_greet", 64);
                if (ready(elder)) show(elder, w, "whisker_scent", 96);
            }
            case WyrmShadow s when s.caster() instanceof Wyrm w && w.distanceTo(s) < 14 -> show(s, w, "bell_greet", 68);
            default -> {}
        }
    }
}
