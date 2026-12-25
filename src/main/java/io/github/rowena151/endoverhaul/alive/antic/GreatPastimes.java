package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.MarkParticle;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What dragons, their young and the Wyrms do with themselves ({@link Pastimes}). None of them walks as a creature does, so each
 * sees to that itself: an Eyas goes on foot ({@code YoungDragon.sendTo}), a grown dragon does it where it lies, and a Wyrm
 * swims there. Art: {@code scripts/models/great_pastimes.py}.
 */
public final class GreatPastimes {
    private GreatPastimes() {}

    static void fill(Antics.Table t) {
        eyas(t);
        grown(t);
        veilwing(t);
        wyrm(t);
        elder(t);
        shadow(t);
    }

    /** It leaves off whatever it is at: something matters more. */
    public static void drop(Mob mob) {
        if (Pastimes.at(mob) == null) return;
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.isRunning() && g.getGoal() instanceof Pastimes.Potter) g.stop();
    }

    // ---- the Eyas ----

    private static void eyas(Antics.Table t) {
        Spot brink = Spot.edge(6, 3, 0.2);
        t.pastimes(ModYoungDragons.YOUNG_DRAGON.get(),
                small("tail_whirl", 124, 1.2, Spot.here()).moving((me, at, i) -> {
                    if (i > 26 && i < 76 && me instanceof YoungDragon d) d.spin(19 * Math.min(1, Math.min((i - 26) / 10F, (76 - i) / 12F)));
                    if (i > 28 && i < 74 && i % 4 == 0) dust(me, at(me, -0.2, 0.05, 0), 3, 0.3);
                    if (i == 84) thump(me, 6);
                }),
                small("mote_bat", 140, 1.4, Spot.here()).act(GreatPastimes::mote),
                small("brink_peek", 152, 1.4, brink).act((me, at, i) -> {
                    Vec3 lip = at(me, 0.62, 0, 0);
                    if (i == 52) crumbs(me, lip, 10);
                    if (i == 90) landed(me, lip);
                }),
                small("leap_practise", 76, 1.2, brink).moving((me, at, i) -> {
                    if (i == 60) crumbs(me, at(me, 0.4, 0, 0), 8);
                    if (i == 63 && me instanceof YoungDragon d) d.slipOff(ahead(me));
                }),
                small("bough_gnaw", 130, 1.2, Spot.beside(GreatPastimes::bough, 7, 1, 1.0)).act((me, at, i) -> {
                    if (at.block() != null && (i > 14 && i < 56 || i > 98 && i < 116) && i % 6 == 0) chips(me, at.block(), at(me, 0.75, 0.35, 0));
                    if (i == 58) thump(me, 8);
                }),
                small("small_roar", 98, 0.9, GreatPastimes::company).act((me, at, i) -> {
                    if (i == 35) say(me, ModSounds.YOUNG_DRAGON_AMBIENT.get(), 1.0F, 1.75F);
                    if (i >= 35 && i < 41 && i % 2 == 1) spray(me, ModWeather.ABYSS_BREATH.get(), at(me, 0.85, 0.75, 0), ahead(me).add(0, 0.1, 0), 1, 0.1, 0.05);
                }),
                small("roll_shake", 136, 1.2, Spot.or(on(GreatPastimes::soft, 6), Spot.here())).act((me, at, i) -> {
                    if (i == 22) thump(me, 8);
                    if (i > 28 && i < 66 && i % 4 == 0) dust(me, at(me, 0.2 - 0.02 * (i % 20), 0.05, 0), 4, 0.4);
                    if (i > 110 && i < 122 && i % 3 == 0) dust(me, at(me, 0, 0.5, 0), 5, 0.35);
                }),
                small("tread_tend", 112, 0.8, Spot.or(Spot.high(7), on(GreatPastimes::soft, 6))).moving((me, at, i) -> {
                    if (!(me instanceof YoungDragon d)) return;
                    if (i > 6 && i < 42 || i > 76 && i < 98) d.spin(9);
                    if (i > 44 && i < 74 && i % 7 == 0) dust(me, at(me, 0.25, 0.03, 0), 2, 0.12);
                    if (i == 108) d.napNow();
                }).when(m -> m instanceof YoungDragon d && d.leisure("tread_tend", 420)),
                small("ambush_play", 94, 3, GreatPastimes::tailTip).act((me, at, i) -> {
                    if (i == 0 && at.other() instanceof Mob great) GreatAntics.show(great, me, "tail_tease", 100);
                    if (i == 30 || i == 50) thump(me, 4);
                }),
                small("box_play", 90, 2.5, Spot.by(e -> e instanceof YoungDragon d && d.leisure("box_play", 200), 9, -2.4)).act((me, at, i) -> {
                    if (at.other() instanceof YoungDragon o) {
                        GreatAntics.turnTo(o, me, 14, 4);
                        if (i == 4) GreatAntics.show(o, me, "box_play", 88);
                    }
                    if (i == 46) thump(me, 4);
                }));
    }

    /** One of an Eyas's: it goes there on foot, and only while it has time to sit about. */
    private static Pastime small(String clip, int ticks, double weight, Spot spot) {
        return new Pastime(clip, ticks, me -> {
            if (!(me instanceof YoungDragon d)) return null;
            Spot.Place here = d.cameFor(clip);
            if (here != null || d.isOut()) return here;
            Spot.Place to = spot.find(me);
            if (to == null || to.stand().subtract(me.position()).horizontalDistance() < 0.06) return to;
            d.sendTo(to, clip);
            return null;
        }).weight(weight).when(m -> m instanceof YoungDragon d && d.leisure(clip, ticks + 60));
    }

    /** The mote it hunts: where the clip looks for it. */
    private static void mote(Mob me, Spot.Place at, int i) {
        double s = i / 20.0;
        Vec3 p;
        if (s < 3.75) {
            double x = keys(s, 0, 0.9, 0.45, 0.75, 0.95, -0.6, 1.45, 0.5, 1.9, 0, 2.9, 0.15, 3.4, 0, 3.75, 0);
            double y = keys(s, 0, 0.5, 0.45, 0.8, 0.95, 1.25, 1.45, 0.75, 1.9, 1.45, 2.1, 1.35, 2.3, 1.6, 2.7, 1.45, 3.15, 0.25, 3.5, 0.5, 3.75, 0.05);
            p = at(me, 1.0 + 0.1 * Math.sin(s * 5), y + 0.04 * Math.sin(s * 9), x);
        } else if (s > 5.45 && s < 7) p = at(me, 0.75 + 0.5 * Math.max(0, s - 6), 0.05 + 1.3 * (s - 5.45) + 0.05 * Math.sin(s * 11), 0.12 * Math.sin(s * 6));
        else return;
        if (me.level() instanceof ServerLevel server) server.sendParticles(speck(0.42F), p.x, p.y, p.z, 1, 0, 0, 0, 0); // gone in a few ticks: one mote that moves, not a trail
        if (i == 77) thump(me, 6);
    }

    /** A lit speck, pale as the abyss, that is gone at once. */
    private static MarkParticle speck(float size) {
        return new MarkParticle(new org.joml.Vector3f(0.72F, 0.96F, 0.92F), size);
    }

    /** Somebody to be as big as: a grown dragon, or whoever is there to see it. */
    private static Spot.Place company(Mob me) {
        Mob great = GreatAntics.near(me, Mob.class, 40, m -> m instanceof ClusterDragon || m instanceof SkyDragon);
        Vec3 look = great == null ? me.getEyePosition().add(ahead(me).scale(4)) : great.position();
        return new Spot.Place(me.position(), look, null, null);
    }

    /** Behind the tail of a grown dragon that sits at its ease and has nothing against a game. */
    @Nullable
    private static Spot.Place tailTip(Mob me) {
        Mob great = GreatAntics.near(me, Mob.class, 24, m -> (m instanceof ClusterDragon d && d.atEase() || m instanceof SkyDragon s && GreatAntics.stands(s)) && GreatAntics.minds(m) == null && m.hurtTime == 0 && Pastimes.at(m) == null);
        if (great == null) return null;
        double scale = great instanceof ClusterDragon d ? d.renderScale() : ((SkyDragon) great).renderScale();
        Vec3 back = ahead(great).scale(-1), stand = great.position().add(back.scale(6.5 * scale + 1.1));
        BlockPos floor = Spot.floor(me.level(), BlockPos.containing(stand), 1);
        if (floor == null || stand.distanceToSqr(me.position()) > 14 * 14) return null;
        return new Spot.Place(new Vec3(stand.x, floor.getY(), stand.z), great.position(), null, great);
    }

    private static boolean soft(BlockState s) {
        return s.is(ModBloom.BREATH_MOSS.get()) || s.is(BlockTags.SAND) || s.is(BlockTags.WOOL) || s.is(BlockTags.DIRT);
    }

    /** Something to get its teeth into. */
    private static boolean bough(BlockState s) {
        return s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER) || s.is(Blocks.BONE_BLOCK) || s.is(BlockTags.LOGS);
    }

    /** On ground that is {@code what}. */
    private static Spot on(Predicate<BlockState> what, int reach) {
        return me -> {
            var r = me.getRandom();
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos at = Spot.floor(me.level(), me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 0, r.nextInt(2 * reach + 1) - reach), 1);
                if (at == null || !what.test(me.level().getBlockState(at.below()))) continue;
                Vec3 mid = Vec3.atBottomCenterOf(at);
                return new Spot.Place(mid, mid.add(ahead(me).scale(3)), at, null);
            }
            return null;
        };
    }

    // ---- grown dragons: they do it where they stand ----

    private static void grown(Antics.Table t) {
        var dragon = ModDragon.CLUSTER_DRAGON.get();
        Spot lip = GreatPastimes::lip;
        t.pastimes(dragon, // the Eyrie Sovereign
                large("web_preen", 164, 1.2, false, Spot.here()).act((me, at, i) -> {
                    if (i == 60 || i == 88 || i == 108) flakes(me, 2.4, 2.4, -2.5, 3);
                }),
                large("jaw_rub", 140, 1.1, false, GreatPastimes::ground).act((me, at, i) -> {
                    if (i > 46 && i < 112 && i % 5 == 0) grit(me, 6.8, 0.1, i < 70 ? -1.6 : 1.3, 7, 0.4);
                    if (i == 48 || i == 84) shudder(me, 6.8, 0, 2.5, 0.35);
                }),
                large("cat_stretch", 144, 1.1, false, Spot.here()).act((me, at, i) -> {
                    if (i > 34 && i < 58 && i % 4 == 0) for (int s = -1; s <= 1; s += 2) grit(me, 3.6 - (i - 34) * 0.02, 0, s, 4, 0.25);
                }),
                large("breath_yawn", 94, 0.8, false, Spot.here()).act((me, at, i) -> {
                    if (i > 30 && i < 64 && me.level() instanceof ServerLevel server) { // it rolls out over the lip and down, too heavy to hang there
                        Vec3 mouth = of(me, 4.5, 7.4, 0);
                        if (i % 6 == 0) server.sendParticles(ModWeather.BILLOW.get(), mouth.x, mouth.y, mouth.z, 0, ahead(me).x * 0.06, -0.03, ahead(me).z * 0.06, 1);
                        spray(me, ModWeather.ABYSS_BREATH.get(), mouth, ahead(me).add(0, -0.25, 0), 2, 0.09, 0.2);
                    }
                }),
                large("mote_watch", 160, 1, false, Spot.here()).act((me, at, i) -> {
                    if (i > 8 && i < 96 && me.level() instanceof ServerLevel server) { // something very small, very busy, under its nose
                        double s = i / 20.0;
                        Vec3 p = of(me, 5.6 + 0.5 * Math.sin(s * 2.1), 0.5 + 0.4 * Math.abs(Math.sin(s * 5)), 1.6 * Math.sin(s * 1.3));
                        server.sendParticles(speck(0.6F), p.x, p.y, p.z, 2, 0.02, 0.02, 0.02, 0);
                    }
                    if (i == 98) {
                        grit(me, 5.2, 0, 0, 26, 0.6);
                        shudder(me, 5.2, 0, 2.5, 0.5);
                    }
                }),
                large("nest_tread", 130, 1, false, Spot.here()).act((me, at, i) -> {
                    if (i == 22 || i == 40 || i == 58 || i == 76) grit(me, 2.6, 0, i % 36 == 4 ? 0.9 : -0.9, 8, 0.3);
                    if (i == 102) for (int k = 0; k < 10; k++) grit(me, 3.5 * Math.cos(k * 0.63), 0, 3.5 * Math.sin(k * 0.63), 4, 0.4);
                    if (i == 126 && me instanceof ClusterDragon d) d.restNow();
                }),
                large("low_peek", 148, 2, false, lip).act(GreatPastimes::over),
                // the Ragwing
                large("shoulder_rub", 138, 1.1, true, GreatPastimes::ground).act((me, at, i) -> {
                    if (i > 34 && i < 104 && i % 4 == 0) grit(me, 5.5 - 0.02 * i, 0, i % 8 == 0 ? -0.7 : 0.7, 8, 0.6);
                }),
                large("dig_sniff", 124, 1.4, true, GreatPastimes::ground).act((me, at, i) -> {
                    if ((i > 12 && i < 38 || i > 64 && i < 88) && i % 3 == 0) thrown(me, 2.6, i % 6 == 0 ? 0.6 : -0.6);
                    if (i == 40 || i == 90) grit(me, 6.4, 0, 0, 5, 0.3);
                }),
                large("flea_gnaw", 112, 1.1, true, Spot.here()).act((me, at, i) -> {
                    if (i == 44 || i == 74) flakes(me, 1.9, 2.8, i == 44 ? 3 : -2.4, 3);
                }),
                large("claw_scratch", 126, 1.1, true, GreatPastimes::ground).act((me, at, i) -> {
                    if (i > 22 && i < 98 && i % 5 == 0) grit(me, 3.3 - 0.03 * (i % 20), 0, i % 10 == 0 ? 0.75 : -0.75, 6, 0.2);
                    if (i == 30 || i == 52 || i == 74) scrape(me, 0.8F);
                }),
                large("nothing_bristle", 114, 0.8, true, Spot.here()),
                large("rag_tend", 152, 1, true, Spot.here()).act((me, at, i) -> {
                    if (i == 70 || i == 104) flakes(me, 1.6, 3, -2.2, 2);
                }),
                large("rim_peek", 114, 2, true, lip).act(GreatPastimes::over));
        t.clips(dragon, "tail_tease");
    }

    /** One of a grown End dragon's, the Ragwing's or the Sovereign's: standing at its ease, and nobody there to be warned off. */
    private static Pastime large(String clip, int ticks, double weight, boolean wild, Spot spot) {
        return new Pastime(clip, ticks, me -> me instanceof ClusterDragon d && d.isWild() == wild ? spot.find(me) : null).weight(weight)
                .when(m -> m instanceof ClusterDragon d && d.isWild() == wild && d.atEase() && GreatAntics.minds(m) == null);
    }

    private static void veilwing(Antics.Table t) {
        t.pastimes(ModSkyLife.SKY_DRAGON.get(),
                heron("stilt_nod", 168, 1.3, Spot.here()),
                heron("mist_sip", 144, 2, GreatPastimes::lip).act((me, at, i) -> {
                    if ((i == 35 || i == 86) && me.level() instanceof ServerLevel server) for (int k = 0; k < 9; k++) { // what lies under the edge is stirred
                        Vec3 p = of(me, 6 + 0.6 * Math.cos(k * 0.7), 0.1, 0.6 * Math.sin(k * 0.7));
                        server.sendParticles(ModWeather.ABYSS_BREATH.get(), p.x, p.y, p.z, 0, 0.03 * Math.cos(k * 0.7), 0.02, 0.03 * Math.sin(k * 0.7), 1);
                    }
                    if ((i > 42 && i < 60 || i > 92 && i < 112) && i % 3 == 0) spray(me, ModWeather.ABYSS_BREATH.get(), of(me, 4.5, 4 + 0.15 * (i % 50 - 42 % 50), 0), new Vec3(0, -1, 0), 1, 0.03, 0.2);
                }),
                heron("sun_bask", 156, 1.2, Spot.here()),
                heron("still_strike", 140, 1.3, GreatPastimes::ground).act((me, at, i) -> {
                    if (i == 73) {
                        grit(me, 7.4, 0, -0.6, 14, 0.25);
                        scrape(me, 1.5F);
                    }
                    if (i > 86 && i < 106) bit(me, i < 102 ? of(me, 4.4, 8.6 + (i - 86) * 0.05, -0.2) : of(me, 4.6 + 0.2 * (i - 102), 9.9 - 0.12 * (i - 102) * (i - 102), 0.2));
                }),
                heron("down_toss", 152, 1.2, Spot.here()).act(GreatPastimes::plume),
                heron("wind_sail", 148, 1.1, Spot.here()).act((me, at, i) -> {
                    if (i == 66 || i == 84) grit(me, 0, 0, 0, 14, 1.6);
                }),
                heron("bow_greet", 140, 4, GreatPastimes::partner).act((me, at, i) -> {
                    if (at.other() instanceof SkyDragon o && i == 9) GreatAntics.show(o, me, "bow_greet", 140);
                    if (i == 65) grit(me, 0.8, 0, 0, 14, 1.4);
                }));
        t.clips(ModSkyLife.SKY_DRAGON.get(), "tail_tease");
    }

    private static Pastime heron(String clip, int ticks, double weight, Spot spot) {
        return new Pastime(clip, ticks, spot).weight(weight).when(m -> m instanceof SkyDragon d && GreatAntics.stands(d) && GreatAntics.minds(m) == null);
    }

    /** Another Veilwing that stands before it, near enough that they see each other do it. */
    @Nullable
    private static Spot.Place partner(Mob me) {
        SkyDragon o = GreatAntics.near(me, SkyDragon.class, 30, d -> GreatAntics.stands(d) && GreatAntics.minds(d) == null && d.hurtTime == 0 && Pastimes.at(d) == null);
        return o == null ? null : new Spot.Place(me.position(), o.position(), null, o);
    }

    /** A plume let go of high up: this way, that way, down, and blown up once more. Where the clip looks for it. */
    private static void plume(Mob me, Spot.Place at, int i) {
        double s = i / 20.0;
        if (s < 1.6 || s > 6.9 || !(me.level() instanceof ServerLevel server)) return;
        Vec3 p = s < 3.05 ? of(me, keys(s, 1.6, 3.4, 2.4, 4.6), keys(s, 1.6, 2.8, 2.05, 6, 2.5, 8.7), keys(s, 1.6, -1, 2.4, -2, 3, -2))
                : of(me, keys(s, 3.05, 5, 4, 6.6, 5.6, 6.8, 6.9, 9.5), keys(s, 3.05, 8.6, 3.8, 6.2, 4.5, 3.2, 5.2, 0.5, 5.6, 0.25, 6.1, 1.8, 6.9, 0.6),
                keys(s, 3.05, -2, 3.25, -2.2, 3.8, 2, 4.4, -2, 5, 1, 5.4, 0, 6.9, -0.6));
        server.sendParticles(speck(0.6F), p.x, p.y, p.z, 4, 0.07, 0.02, 0.07, 0);
    }

    /** Ground under its nose, not air. */
    @Nullable
    private static Spot.Place ground(Mob me) {
        Vec3 nose = of(me, 5.5, 0, 0);
        return Spot.floor(me.level(), BlockPos.containing(nose), 1) == null ? null : new Spot.Place(me.position(), nose, null, null);
    }

    /** It stands with an edge before it: ground under its forefeet, and none under its nose. */
    @Nullable
    private static Spot.Place lip(Mob me) {
        if (Spot.floor(me.level(), BlockPos.containing(of(me, 2.2, 0, 0)), 1) == null) return null;
        Vec3 nose = of(me, 5.2, 0, 0);
        for (int i = -1; i < 4; i++) if (Spot.solid(me.level(), BlockPos.containing(nose).below(i))) return null;
        return new Spot.Place(me.position(), nose, null, null);
    }

    private static void over(Mob me, Spot.Place at, int i) {
        boolean wild = me instanceof ClusterDragon d && d.isWild();
        int blow = wild ? 86 : 111;
        if (i == (wild ? 34 : 44)) crumbs(me, of(me, 3.4, 0, 0.8), 12);
        if (i >= blow && i < blow + 7) spray(me, ModWeather.ABYSS_BREATH.get(), of(me, 5.2, 0.4, 0), ahead(me).scale(0.3).add(0, -1, 0), 2, 0.12, 0.25);
    }

    // ---- the Wyrms: they swim to it, and swim it ----

    /** Where each is on its way to, and for what, until when. */
    private record Errand(Spot.Place to, String clip, int until) {}

    private static final java.util.Map<Mob, Errand> ERRANDS = new java.util.WeakHashMap<>(); // a place may name another creature, but never the one that is going there

    /** On its way somewhere for {@code clip}, or for nothing at all. */
    private static boolean may(Mob me, String clip) {
        Errand e = ERRANDS.get(me);
        return e == null || me.tickCount > e.until || e.clip.equals(clip);
    }

    /** {@code spot}, but it swims there first; found only once it has come. */
    private static Spot swum(String clip, Spot spot) {
        return swum(clip, spot, 0);
    }

    /** {@code near}: how close to the place it must come; 0 for near enough. */
    private static Spot swum(String clip, Spot spot, double near) {
        return me -> {
            Errand e = ERRANDS.get(me);
            if (e != null && me.tickCount > e.until) {
                if (me.tickCount < e.until + 80) return null; // it never got there: it is let be a while
                e = null;
            }
            if (e == null) {
                Spot.Place to = spot.find(me);
                if (to == null || me instanceof net.minecraft.world.entity.TamableAnimal a && a.isTame() && to.stand().distanceToSqr(me.position()) > 16) return null;
                e = new Errand(to, clip, me.tickCount + 200);
            }
            if (e.to.stand().distanceTo(me.position()) < (near > 0 ? near : 0.5 + 0.65 * me.getBbWidth())) {
                ERRANDS.remove(me);
                return e.to;
            }
            ERRANDS.put(me, new Errand(new Spot.Place(e.to.stand(), e.to.look(), e.to.block(), null), clip, e.until));
            Vec3 to = e.to.stand();
            if (me instanceof WyrmShadow s) s.sendTo(to, e.until - me.tickCount);
            else if (to.distanceTo(me.position()) < 3.5) reach(me, to, 0.13, 10); // its way finder is content with near enough
            else {
                BlockPos goes = me.getNavigation().getTargetPos();
                if (me.getNavigation().isDone() || goes == null || goes.distToCenterSqr(to) > 6) me.getNavigation().moveTo(to.x, to.y, to.z, 1.6);
            }
            Pastimes.ask(me, clip); // so that it looks again and again whether it is there
            return null;
        };
    }

    /** Moves it as it has to go: {@code way} blocks a tick, its head coming round to that by at most {@code turn} degrees; its body follows by itself. */
    private static void swim(Mob me, Vec3 way, float turn) {
        me.getNavigation().stop();
        if (me instanceof WyrmShadow s) {
            s.drift(way, way.horizontalDistance() > 0.02 ? me.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw(way) - me.getYRot()), -turn, turn) : me.getYRot());
            return;
        }
        me.setDeltaMovement(me.getDeltaMovement().lerp(way, 0.45));
        if (way.horizontalDistance() > 0.02) face(me, yaw(way), turn);
    }

    private static void face(Mob me, float yaw, float turn) {
        me.setYRot(me.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - me.getYRot()), -turn, turn));
        me.yBodyRot = me.yHeadRot = me.getYRot();
    }

    /** Straight on, and round to its right by {@code turn} degrees a tick. */
    private static void round(Mob me, double fast, double up, float turn) {
        float yaw = me.getYRot() + turn;
        swim(me, Vec3.directionFromRotation(0, yaw).scale(fast).add(0, up, 0), Math.abs(turn) + 0.5F);
    }

    /** To {@code to}, at most {@code fast}. */
    private static void reach(Mob me, Vec3 to, double fast, float turn) {
        Vec3 way = to.subtract(me.position());
        swim(me, way.length() > fast ? way.scale(fast / way.length()) : way, turn);
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }

    /** Up from 0 to 1 between a and b, eased. */
    private static double ramp(double a, double b, double t) {
        double u = Mth.clamp((t - a) / (b - a), 0, 1);
        return u * u * (3 - 2 * u);
    }

    private static boolean loose(Mob m) {
        return switch (m) {
            case Wyrm w -> w.free() && w.dance == null && !w.isCurled() && !w.isBaby();
            case ElderWyrm e -> e.flying() && !e.isVehicle();
            case WyrmShadow s -> !s.isFlaring();
            default -> true;
        };
    }

    private static Pastime serpent(String clip, int ticks, double weight, Spot spot, Pastime.Act act) {
        return new Pastime(clip, ticks, spot).weight(weight).when(m -> loose(m) && may(m, clip) && GreatAntics.minds(m) == null).moving((me, at, i) -> {
            if (loose(me)) act.tick(me, at, i);
            else drop(me);
        });
    }

    private static void wyrm(Antics.Table t) {
        t.pastimes(ModWyrms.WYRM.get(),
                serpent("hoop_play", 136, 1.3, open(2, 2), (me, at, i) -> {
                    float in = (float) (ramp(6, 24, i) * (1 - ramp(94, 112, i)));
                    round(me, 0.05 + 0.15 * in, 0.015 * Math.sin(i * 0.12), 12.5F * in);
                }),
                serpent("grip_round", 140, 1.6, swum("grip_round", pillar(8, 1.9)), (me, at, i) -> climb(me, at, i, 1.5, 0.25)),
                serpent("leap_plunge", 116, 1.4, open(4, 5), GreatPastimes::leap),
                serpent("belly_float", 160, 1.2, open(1, 2), (me, at, i) -> swim(me, ahead(me).scale(0.025).add(0, 0.006 * Math.sin(i * 0.09), 0), 2)),
                serpent("lip_doze", 172, 1.6, swum("lip_doze", GreatPastimes::ledge, 0.35), (me, at, i) -> {
                    Vec3 in = at.look().subtract(at.stand()).multiply(1, 0, 1).normalize(), rest = at.look();
                    if (i < 24) reach(me, new Vec3(at.stand().x, rest.y + 0.3, at.stand().z), 0.2, 12); // up past the edge first, and only then in over it: it is wide
                    else if (i < 40) reach(me, rest.add(0, 0.15, 0), 0.09, 12);
                    else if (i < 152) reach(me, rest.subtract(in.scale(i > 94 && i < 112 ? 0.22 : 0)).add(0, 0.02, 0), 0.05, 6);
                    else swim(me, in.scale(-0.09).add(0, -0.1, 0), 0);
                    face(me, yaw(in), 12);
                    if (i == 100) crumbs(me, rest, 6);
                }),
                serpent("tag_play", 104, 4, swum("tag_play", GreatPastimes::fan), GreatPastimes::tag));
        t.clips(ModWyrms.WYRM.get(), "nipped_play");
    }

    private static void elder(Antics.Table t) {
        t.pastimes(ModElderWyrms.ELDER_WYRM.get(),
                serpent("bark_rub", 164, 1.5, swum("bark_rub", GreatPastimes::face), (me, at, i) -> {
                    Vec3 to = at.look().subtract(at.stand()).multiply(1, 0, 1).normalize(), along = new Vec3(to.z, 0, -to.x); // what it rubs on is to its right
                    double rub = i > 36 && i < 140 ? 0.22 * Math.sin((i - 36) * 0.33) : 0;
                    reach(me, at.stand().add(along.scale(0.3)).add(to.scale(0.25 * ramp(20, 40, i) * (1 - ramp(140, 160, i)))).add(0, -rub, 0), 0.06, 0);
                    face(me, yaw(along), 5);
                    if (i > 40 && i < 134 && i % 8 == 0 && at.block() != null) chips(me, at.block(), me.position().add(along.scale(1.1)).add(to.scale(0.9)).add(0, 0.5, 0));
                }),
                serpent("plume_gust", 160, 1.3, open(5, 2), (me, at, i) -> {
                    double up = 0.13 * ramp(4, 20, i) * (1 - ramp(40, 56, i)) - 0.05 * ramp(118, 134, i) * (1 - ramp(148, 160, i));
                    swim(me, ahead(me).scale(0.03).add(0, up, 0), 2);
                    Vec3 nose = at(me, me.getBbWidth() * 0.5 + 0.9, 1.2, 0);
                    if (i >= 49 && i < 66 && me.level() instanceof ServerLevel server) {
                        if (i % 4 == 1) server.sendParticles(ModWeather.BILLOW.get(), nose.x, nose.y + 0.4, nose.z, 0, 0, 0.12, 0, 1);
                        spray(me, ModWeather.ABYSS_BREATH.get(), nose, new Vec3(0, 1, 0), 5, 0.3 - 0.012 * (i - 49), 0.16);
                    }
                    if (i > 86 && i < 124 && i % 2 == 0) { // and in again
                        Vec3 off = new Vec3(me.getRandom().nextGaussian(), me.getRandom().nextGaussian() * 0.5, me.getRandom().nextGaussian()).add(ahead(me)).scale(1.4);
                        spray(me, ModWeather.ABYSS_BREATH.get(), nose.add(off), off.scale(-0.05), 1, 1, 0);
                    }
                }),
                serpent("ring_nod", 192, 1.2, open(2, 3), (me, at, i) -> {
                    float in = (float) (ramp(4, 36, i) * (1 - ramp(166, 190, i)));
                    double slow = 1 - 0.55 * ramp(66, 100, i) * (1 - ramp(160, 180, i));
                    round(me, 0.03 + 0.085 * in * slow, 0, (float) (3.8 * in * slow));
                }),
                serpent("slow_belly", 196, 1.1, open(2, 2), (me, at, i) -> {
                    swim(me, ahead(me).scale(0.02).add(0, 0.005 * Math.sin(i * 0.07), 0), 2);
                    if (i > 70 && i < 116 && i % 5 == 0) spray(me, ModWeather.ABYSS_BREATH.get(), at(me, me.getBbWidth() * 0.5 + 0.9, 0.9, 0.2), new Vec3(0, 1, 0), 1, 0.05, 0.3);
                }),
                serpent("feeler_sift", 156, 1.6, swum("feeler_sift", bottom(12, 1.0)), (me, at, i) -> {
                    double on = 0.055 * ramp(4, 20, i) * (1 - 0.95 * bump(66, 82, 116, 130, i)), up = 0.05 * ramp(130, 146, i);
                    round(me, on + 0.01, up + (i < 130 ? Mth.clamp((at.stand().y - me.getY()) * 0.1, -0.04, 0.04) : 0), i > 24 && i < 70 ? (float) (1.6 * Math.sin(i * 0.14)) : 0);
                    Vec3 nose = at(me, me.getBbWidth() * 0.5 + 1.2, 0, 0);
                    BlockPos floor = Spot.floor(me.level(), BlockPos.containing(nose), 2);
                    if (floor == null) return;
                    if (i > 26 && i < 100 && i % 6 == 0) settle(me, new Vec3(nose.x, floor.getY(), nose.z), 2, 0.4);
                    if (i == 106 || i == 109 || i == 112) settle(me, new Vec3(nose.x, floor.getY(), nose.z), 14, 0.5);
                }),
                serpent("brow_rub", 160, 4, swum("brow_rub", GreatPastimes::abreast), (me, at, i) -> {
                    ElderWyrm o = GreatAntics.near(me, ElderWyrm.class, 7, e -> e.flying() && !e.isVehicle() && e.getTarget() == null && e.hurtTime == 0);
                    if (o == null) {
                        drop(me);
                        return;
                    }
                    if (i == 0) GreatAntics.show(o, me, "brow_rub", 160);
                    Vec3 along = ahead(o).scale(-1), side = new Vec3(ahead(o).z, 0, -ahead(o).x).scale(-1); // o's right side: they lie head to tail, each with the other on its right
                    reach(me, o.position().add(side.scale(me.getBbWidth() * 0.5 + o.getBbWidth() * 0.5 + 0.15)).add(ahead(o).scale(0.9)), 0.07, 0);
                    face(me, yaw(along), 6);
                    swim(o, new Vec3(0, 0.004 * Math.sin(i * 0.1), 0), 0);
                }));
    }

    private static void shadow(Antics.Table t) {
        t.pastimes(ModWyrms.WYRM_SHADOW.get(),
                serpent("leaf_fall", 134, 1.4, open(1, 8), (me, at, i) -> {
                    double s = Math.cos((i - 12) / 22.0 * Math.PI), in = ramp(2, 12, i) * (1 - ramp(106, 116, i));
                    Vec3 on = ahead(me), side = new Vec3(on.z, 0, -on.x);
                    swim(me, side.scale(-0.17 * s * in).add(on.scale(0.05)).add(0, -0.03 * in - 0.07 * in * Math.abs(s) + 0.2 * bump(108, 114, 120, 134, i), 0), 0);
                }),
                serpent("ground_sprawl", 152, 1.6, swum("ground_sprawl", bottom(14, 1.6)), (me, at, i) -> {
                    double ground = at.look().y;
                    if (i < 122) swim(me, ahead(me).scale(0.05 * (1 - ramp(20, 40, i))).add(0, Mth.clamp((ground + 0.02 - me.getY()) * 0.16, -0.12, 0.1), 0), 0);
                    else swim(me, ahead(me).scale(0.14 * ramp(122, 146, i)).add(0, 0.17 * ramp(122, 140, i), 0), 2);
                }),
                serpent("rag_spin", 112, 1.2, open(2, 2), (me, at, i) -> {
                    float in = (float) (ramp(4, 30, i) * (1 - ramp(66, 80, i)));
                    round(me, 0.04 + 0.05 * in, 0.03 * ramp(74, 84, i), 24 * in);
                }),
                serpent("lamp_wonder", 144, 2, swum("lamp_wonder", GreatPastimes::lamp), (me, at, i) -> {
                    double near = 2.3 - 0.5 * ramp(80, 100, i), a = Mth.atan2(me.getZ() - at.look().z, me.getX() - at.look().x) + 0.16;
                    if (i > 122) swim(me, ahead(me).scale(0.24), 0);
                    else reach(me, at.look().add(Math.cos(a) * near, 0.5 + 0.35 * Math.sin(i * 0.06), Math.sin(a) * near), 0.2, 14);
                }),
                serpent("over_pair_sail", 144, 4, me -> GreatAntics.near(me, WyrmShadow.class, 20, o -> o.getTarget() == null && !o.isFlaring() && GreatAntics.ready(o)) instanceof WyrmShadow o
                        ? new Spot.Place(me.position(), o.position(), null, o) : null, (me, at, i) -> {
                    if (!(at.other() instanceof WyrmShadow o) || !o.isAlive() || o.getTarget() != null || o.hurtTime > 0) {
                        drop(me);
                        return;
                    }
                    if (i == 0) GreatAntics.show(o, me, "under_pair_sail", 144);
                    round(o, 0.19, 0, 1.6F);
                    Vec3 over = o.position().add(0, i < 120 ? 0.75 : 0.75 + 0.1 * (i - 120), 0).add(ahead(o).scale(0.19));
                    Vec3 way = over.subtract(me.position());
                    me.setYRot(me.getYRot() + Mth.clamp(Mth.wrapDegrees(o.getYRot() - me.getYRot()), -9, 9));
                    swim(me, way.length() > 0.42 ? way.scale(0.42 / way.length()) : way, 0);
                }));
        t.clips(ModWyrms.WYRM_SHADOW.get(), "under_pair_sail");
    }

    private static double bump(double a, double b, double c, double d, double t) {
        return ramp(a, b, t) * (1 - ramp(c, d, t));
    }

    /** Up round it, clockwise, to the top; over that, a look; and off. */
    private static void climb(Mob me, Spot.Place at, int i, double wide, double fast) {
        Vec3 top = at.look();
        if (i < 92) {
            double a = Mth.atan2(me.getZ() - top.z, me.getX() - top.x) + fast * 1.6 / wide;
            double y = Mth.lerp(ramp(8, 88, i), at.stand().y, top.y + 0.5), out = wide / Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a))); // its box is square, and so is the pillar: on a circle it would stick at the corners
            reach(me, new Vec3(top.x + Math.cos(a) * out, y, top.z + Math.sin(a) * out), fast, 18);
            if (i % 14 == 0 && !me.level().getBlockState(BlockPos.containing(top.x, me.getY(), top.z)).isAir()) me.level().playSound(null, me.blockPosition(), me.level().getBlockState(BlockPos.containing(top.x, me.getY(), top.z)).getSoundType().getHitSound(), SoundSource.NEUTRAL, 0.25F, 1.5F);
        } else if (i < 118) reach(me, new Vec3(top.x, top.y + 0.75, top.z).add(ahead(me).scale(-0.9)), 0.05, 3);
        else swim(me, ahead(me).scale(0.16 * ramp(116, 130, i)).add(0, 0.07, 0), 2);
    }

    /** Down, up out of the top of whatever it is in, and back into it. */
    private static void leap(Mob me, Spot.Place at, int i) {
        double up = -0.13 * bump(2, 10, 18, 28, i) + 0.4 * bump(20, 30, 42, 54, i) - 0.32 * bump(56, 66, 76, 90, i);
        swim(me, ahead(me).scale(0.1 + 0.1 * bump(20, 40, 70, 100, i)).add(0, up, 0), 2);
        if (!(me.level() instanceof ServerLevel server) || Double.isNaN(at.look().x)) return;
        double top = at.look().y, was = me.yo, now = me.getY();
        if (i > 4 && (was < top) != (now < top)) for (int k = 0; k < 26; k++) { // it breaks the top of it, and takes some along
            double a = k * 2.4;
            server.sendParticles(ModWeather.ABYSS_BREATH.get(), me.getX() + 0.5 * Math.cos(a), top + 0.1, me.getZ() + 0.5 * Math.sin(a), 0, 0.09 * Math.cos(a), now > was ? 0.16 : 0.09, 0.09 * Math.sin(a), 1);
        }
        if (now > top && i > 34 && i < 74 && i % 2 == 0) spray(me, ModWeather.ABYSS_BREATH.get(), at(me, -1, 0.2, 0), new Vec3(0, -1, 0), 1, 0.06, 0.3);
    }

    /** The one behind steals up, nips, and is off; the other comes after it. */
    private static void tag(Mob me, Spot.Place at, int i) {
        Wyrm o = GreatAntics.near(me, Wyrm.class, 16, w -> w.free() && w.dance == null && !w.isCurled() && w.hurtTime == 0 && w.getTarget() == null);
        if (o == null) {
            drop(me);
            return;
        }
        if (i == 0) GreatAntics.show(o, me, "nipped_play", 104);
        Vec3 fan = o.position().subtract(ahead(o).scale(4.6));
        if (i < 32) {
            reach(me, fan.subtract(ahead(o).scale(1.5 - 0.02 * i)), 0.07, 8);
            face(me, yaw(o.position().subtract(me.position())), 9);
        } else if (i < 38) reach(me, fan.subtract(ahead(o).scale(0.5)), 0.28, 8);
        else round(me, 0.28 - 0.1 * ramp(80, 104, i), 0.07 * bump(38, 46, 56, 70, i), i < 60 ? -7 : (float) (4 * Math.sin(i * 0.1)));
        if (i < 58) swim(o, new Vec3(0, 0.004, 0), 0);
        else reach(o, me.position().subtract(ahead(me).scale(5)), 0.27, 11);
    }

    // ---- where ----

    /** Right here, if there is room: air for {@code up} blocks over it and {@code down} under it, and round about. {@code look}: the top of the breath near by, if there is one. */
    private static Spot open(int up, int down) {
        return me -> {
            BlockPos at = me.blockPosition();
            for (int y = -down; y <= up; y++) if (Spot.solid(me.level(), at.above(y))) return null;
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int k = 2; k <= 4; k += 2) if (Spot.solid(me.level(), at.relative(d, k))) return null;
            double top = Double.NaN;
            if (me.level() instanceof ServerLevel server) {
                if (Domains.isActive(server, me.getX(), me.getZ()) && Math.abs(Domains.cloudHeight(server) - me.getY()) < 6) top = Domains.cloudHeight(server);
                else if (!Breath.nearby(server, at, 6).isEmpty()) top = Breath.nearby(server, at, 6).getFirst().getY() + 0.5;
            }
            return new Spot.Place(me.position(), new Vec3(top, top, top), null, null);
        };
    }

    /** Beside something tall that stands by itself, three blocks or more to go up it: {@code look} is the middle of its top. */
    private static Spot pillar(int reach, double wide) {
        return me -> {
            var level = me.level();
            var r = me.getRandom();
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos c = me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, r.nextInt(9) - 6, r.nextInt(2 * reach + 1) - reach);
                if (!Spot.solid(level, c) || !clear(level, c)) continue;
                int up = 0, down = 0;
                while (up < 8 && Spot.solid(level, c.above(up + 1)) && clear(level, c.above(up + 1))) up++;
                if (Spot.solid(level, c.above(up + 1))) continue; // it goes on up: no top to look over
                while (down < 6 && up + down < 7 && Spot.solid(level, c.below(down + 1)) && clear(level, c.below(down + 1))) down++;
                if (up + down < 3) continue;
                Vec3 top = Vec3.atBottomCenterOf(c.above(up + 1)), from = me.position().subtract(top).multiply(1, 0, 1).normalize();
                if (from.lengthSqr() < 0.5) from = new Vec3(1, 0, 0);
                return new Spot.Place(top.add(from.scale(wide)).subtract(0, up + down + 0.4, 0), top, c, null);
            }
            return null;
        };
    }

    /** Nothing solid round {@code c}, two blocks off on every side. */
    private static boolean clear(net.minecraft.world.level.Level level, BlockPos c) {
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (Spot.solid(level, c.relative(d, 2)) || Spot.solid(level, c.relative(d).relative(d.getClockWise()))) return false;
        return true;
    }

    /** Under the edge of something flat with nothing below: {@code look} is where its shoulders lie when its chin is on it. */
    @Nullable
    private static Spot.Place ledge(Mob me) {
        var level = me.level();
        var r = me.getRandom();
        for (int i = 0; i < Spot.TRIES; i++) {
            BlockPos at = Spot.floor(level, me.blockPosition().offset(r.nextInt(17) - 8, r.nextInt(9) - 6, r.nextInt(17) - 8), 2);
            if (at == null || Spot.solid(level, at.above())) continue;
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
                boolean falls = true;
                for (int y = -1; y < 6 && falls; y++) falls = !Spot.solid(level, at.relative(d).below(y)) && !Spot.solid(level, at.relative(d, 2).below(y));
                if (!falls || Spot.solid(level, at.relative(d.getOpposite()))) continue;
                Vec3 out = Vec3.atLowerCornerOf(d.getNormal()), rest = Vec3.atBottomCenterOf(at).add(out.scale(0.95));
                return new Spot.Place(rest.add(out.scale(0.6)).subtract(0, 3.2, 0), rest, at.below(), null);
            }
        }
        return null;
    }

    /** Along a rock face, near enough to lean on it. */
    @Nullable
    private static Spot.Place face(Mob me) {
        var level = me.level();
        var r = me.getRandom();
        double off = me.getBbWidth() / 2 + 0.95;
        for (int i = 0; i < Spot.TRIES; i++) {
            BlockPos c = me.blockPosition().offset(r.nextInt(19) - 9, r.nextInt(9) - 5, r.nextInt(19) - 9);
            if (!Spot.solid(level, c) || !Spot.solid(level, c.above()) || !Spot.solid(level, c.below())) continue;
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL.shuffledCopy(r)) {
                Vec3 stand = Vec3.atBottomCenterOf(c).add(Vec3.atLowerCornerOf(d.getNormal()).scale(off));
                if (!level.noCollision(me, me.getBoundingBox().move(stand.subtract(me.position())).inflate(0.2))) continue;
                return new Spot.Place(stand, Vec3.atCenterOf(c), c, null);
            }
        }
        return null;
    }

    /** Low over the ground, {@code over} blocks: {@code look} is the ground itself. */
    private static Spot bottom(int down, double over) {
        return me -> {
            var r = me.getRandom();
            for (int i = 0; i < 6; i++) {
                BlockPos p = me.blockPosition().offset(r.nextInt(9) - 4, 0, r.nextInt(9) - 4);
                for (int y = 0; y < down; y++) if (Spot.solid(me.level(), p.below(y + 1))) {
                    BlockPos at = p.below(y);
                    if (Spot.solid(me.level(), at) || !me.level().getFluidState(at).isEmpty()) break;
                    Vec3 ground = Vec3.atBottomCenterOf(at);
                    return new Spot.Place(ground.add(0, over, 0), ground, at.below(), null);
                }
            }
            return null;
        };
    }

    /** Something that shines, with room to go round it. */
    @Nullable
    private static Spot.Place lamp(Mob me) {
        var r = me.getRandom();
        for (int i = 0; i < 3 * Spot.TRIES; i++) {
            BlockPos c = me.blockPosition().offset(r.nextInt(17) - 8, r.nextInt(15) - 10, r.nextInt(17) - 8);
            BlockState s = me.level().getBlockState(c);
            if (s.getLightEmission(me.level(), c) < 9 || !clear(me.level(), c)) continue;
            Vec3 mid = Vec3.atCenterOf(c), from = me.position().subtract(mid).multiply(1, 0, 1);
            from = from.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : from.normalize();
            return new Spot.Place(mid.add(from.scale(2.6)).add(0, 0.6, 0), mid, c, null);
        }
        return null;
    }

    /** Behind the tail of another that hangs about and thinks of nothing. */
    @Nullable
    private static Spot.Place fan(Mob me) {
        Wyrm o = GreatAntics.near(me, Wyrm.class, 16, w -> loose(w) && GreatAntics.ready(w) && Pastimes.at(w) == null);
        return o == null ? null : new Spot.Place(o.position().subtract(ahead(o).scale(6.6)), o.position(), null, o);
    }

    /** At the right side of another Elder Wyrm, the other way about. */
    @Nullable
    private static Spot.Place abreast(Mob me) {
        ElderWyrm o = GreatAntics.near(me, ElderWyrm.class, 24, w -> loose(w) && GreatAntics.ready(w) && Pastimes.at(w) == null);
        if (o == null) return null;
        Vec3 right = new Vec3(-ahead(o).z, 0, ahead(o).x);
        return new Spot.Place(o.position().add(right.scale(me.getBbWidth() + 0.6)).add(ahead(o).scale(0.9)), o.position(), null, o);
    }

    // ---- what goes with the clips ----

    private static double size(Mob me) {
        return me instanceof ClusterDragon d ? d.renderScale() : me instanceof SkyDragon s ? s.renderScale() : 1;
    }

    /** {@link #at} for a grown dragon, in blocks of its model as it is drawn full size. */
    private static Vec3 of(Mob me, double ahead, double up, double left) {
        double k = size(me);
        return at(me, ahead * k, up * k, left * k);
    }

    /** Bits of the ground there, as it is under the place itself. */
    private static void grit(Mob me, double ahead, double up, double left, int n, double wide) {
        settle(me, of(me, ahead, up, left), n, wide * size(me));
    }

    private static void settle(Mob me, Vec3 at, int n, double wide) {
        BlockPos floor = Spot.floor(me.level(), BlockPos.containing(at), 1);
        if (floor == null || !(me.level() instanceof ServerLevel server)) return;
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, me.level().getBlockState(floor.below())), at.x, floor.getY() + 0.08, at.z, n, wide, 0.05, wide, 0.05);
    }

    private static void shudder(Mob me, double ahead, double left, double radius, double power) {
        Vec3 p = of(me, ahead, 0, left);
        if (me.level() instanceof ServerLevel server && Spot.floor(server, BlockPos.containing(p), 1) != null) io.github.rowena151.endoverhaul.fx.Stir.blow(server, p, radius * size(me), power);
    }

    /** What a forefoot digs out goes out behind, between its legs. */
    private static void thrown(Mob me, double ahead, double left) {
        Vec3 p = of(me, ahead, 0.1, left);
        BlockPos floor = Spot.floor(me.level(), BlockPos.containing(p), 1);
        if (floor == null) return;
        BlockState s = me.level().getBlockState(floor.below());
        spray(me, new BlockParticleOption(ParticleTypes.BLOCK, s), p, ahead(me).scale(-1).add(0, 0.7, 0), 9, 0.3, 0.3);
        if (me.tickCount % 2 == 0) me.level().playSound(null, floor, s.getSoundType().getHitSound(), SoundSource.NEUTRAL, 0.8F, 0.7F);
    }

    /** Loose bits of its hide. */
    private static void flakes(Mob me, double ahead, double up, double left, int n) {
        Vec3 p = of(me, ahead, up, left);
        if (me.level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WHITE_ASH, p.x, p.y, p.z, 6 * n, 0.3, 0.2, 0.3, 0);
    }

    private static void scrape(Mob me, float pitch) {
        BlockState ground = me.level().getBlockState(BlockPos.containing(of(me, 3, -0.3, 0)));
        if (!ground.isAir()) say(me, ground.getSoundType().getHitSound(), 1.2F, 0.55F * pitch);
    }

    /** One bit of stone, held or thrown. */
    private static void bit(Mob me, Vec3 at) {
        BlockState ground = me.level().getBlockState(BlockPos.containing(of(me, 5, -0.3, 0)));
        if (!ground.isAir() && me.level() instanceof ServerLevel server && me.tickCount % 2 == 0) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
    }


    /** The way its nose points. The End dragon's own yaw points along its tail. */
    static Vec3 ahead(Mob me) {
        return Vec3.directionFromRotation(0, me instanceof EnderDragon ? me.getYRot() + 180 : me.getYRot());
    }

    /** A place as its body has it: blocks ahead of its middle, over its feet, and to its left. */
    static Vec3 at(Mob me, double ahead, double up, double left) {
        Vec3 a = ahead(me);
        return me.position().add(a.x * ahead + a.z * left, up, a.z * ahead - a.x * left);
    }

    private static double keys(double t, double... k) {
        if (t <= k[0]) return k[1];
        for (int i = 2; i < k.length; i += 2) if (t < k[i]) {
            double u = (t - k[i - 2]) / (k[i] - k[i - 2]);
            return Mth.lerp(u * u * (3 - 2 * u), k[i - 1], k[i + 1]);
        }
        return k[k.length - 1];
    }

    static void say(Mob me, net.minecraft.sounds.SoundEvent sound, float loud, float pitch) {
        me.level().playSound(null, me.getX(), me.getEyeY(), me.getZ(), sound, SoundSource.NEUTRAL, loud, pitch);
    }

    /** {@code n} bits from {@code from}, going {@code way} at {@code fast} blocks a tick, as wide as {@code wide}. */
    static void spray(Mob me, ParticleOptions what, Vec3 from, Vec3 way, int n, double fast, double wide) {
        if (!(me.level() instanceof ServerLevel server)) return;
        var r = me.getRandom();
        for (int i = 0; i < n; i++) {
            Vec3 v = way.add(r.nextGaussian() * wide, r.nextGaussian() * wide * 0.7, r.nextGaussian() * wide).scale(fast * (0.6 + 0.8 * r.nextDouble()));
            server.sendParticles(what, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
    }

    /** Bits of the ground under {@code at}, lifted no higher than a knee. */
    static void dust(Mob me, Vec3 at, int n, double wide) {
        BlockState ground = me.level().getBlockState(BlockPos.containing(at.x, me.getY() - 0.3, at.z));
        if (!ground.isAir() && me.level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.05, at.z, n, wide, 0.05, wide, 0.03);
    }

    private static void thump(Mob me, int bits) {
        dust(me, me.position(), bits, 0.3);
        BlockState ground = me.level().getBlockState(BlockPos.containing(me.getX(), me.getY() - 0.3, me.getZ()));
        if (!ground.isAir()) say(me, ground.getSoundType().getFallSound(), 0.35F, 1.2F);
    }

    /** Bits off the lip in front of it, over the edge. */
    static void crumbs(Mob me, Vec3 lip, int n) {
        BlockState ground = me.level().getBlockState(BlockPos.containing(me.getX(), me.getY() - 0.3, me.getZ()));
        if (ground.isAir()) return;
        spray(me, new BlockParticleOption(ParticleTypes.BLOCK, ground), lip, ahead(me).scale(0.8), n, 0.12, 0.25);
        say(me, ground.getSoundType().getHitSound(), 0.4F, 1.5F);
    }

    /** They have come down, if there is anything there to come down on. */
    private static void landed(Mob me, Vec3 lip) {
        BlockPos p = BlockPos.containing(lip);
        for (int i = 0; i < 24; i++) {
            BlockState s = me.level().getBlockState(p = p.below());
            if (s.isAir()) continue;
            me.level().playSound(null, p.above(), s.getSoundType().getStepSound(), SoundSource.NEUTRAL, 0.9F, 1.4F);
            return;
        }
    }

    static void chips(Mob me, BlockPos of, Vec3 at) {
        BlockState s = me.level().getBlockState(of);
        if (s.isAir() || !(me.level() instanceof ServerLevel server)) return;
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y, at.z, 3, 0.08, 0.08, 0.08, 0.02);
        say(me, s.getSoundType().getHitSound(), 0.35F, 1.3F);
    }
}
