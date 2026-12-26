package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/** What Crawlers and Knuckleboneses do with others of their own kind ({@link Encounters#rows}). Clips: scripts/models/crawler_pastimes.py. */
final class CrawlerMeetings {
    private CrawlerMeetings() {}

    /** Whether the two could be at one now. */
    static boolean pair(PathfinderMob a, LivingEntity b) {
        return a != b && !a.isBaby() && !b.isBaby() && free(a) && free(b) && Math.abs(b.getY() - a.getY()) < 0.6;
    }

    private static boolean free(LivingEntity e) {
        return e.onGround() && e.getPose() != Mind.DOZING && (!(e instanceof PathfinderMob m) || m.getTarget() == null)
                && !(e instanceof SeamCrawler s && s.isHatchling()) && !(e instanceof ChimeCrawler c && (c.isNoticing() || c.isStaggering() || c.isScattering()))
                && !(e instanceof ChorusCrawler c && (c.clinging() || c.isFeeding() || c.isWeaving())) && !(e instanceof Knucklebone k && (!k.free() || k.company().busy()));
    }

    /** Two Seam Crawlers put their forefeet up against each other and pat and push, till the one that began it goes over backwards. */
    static boolean spar(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = met(g, me, o, 0.3, t);
        if (n < 0) return t < 300;
        face(me, o);
        face(o, me);
        if (n == 14) both(me, o, "spar_open", "spar_match", 104);
        int k = n - 14;
        if (k > 12 && k < 60 && k % 9 == 0) say(k % 2 == 0 ? me : o, ModSounds.SEAM_CRAWLER_STEP.get(), 0.6F, 1.3F);
        if (k == 67) {
            say(me, ModSounds.SEAM_CRAWLER_DROP.get(), 0.5F, 1.2F);
            dust(me, 9);
        }
        return k < 106;
    }

    /** A Chime Crawler goes to another and turns its back, and that one sees to the crystals on it, that it can't reach itself. Without a sound: there are many of them. */
    static boolean tend(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = met(g, me, o, 0.42, t);
        if (n < 0) return t < 300;
        away(me, o);
        if (n == 34) both(me, o, "tend_get", "tend_give", 134);
        return n < 34 + 136;
    }

    /** A Chainbound Crawler has seen enough of another and turns to go; that one has its foot on its chain. */
    static boolean tread(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = met(g, me, o, 0.95, t);
        if (n < 0) return t < 300;
        away(me, o);
        if (n == 34) both(me, o, "tread_pulled", "tread_on", 118);
        int k = n - 34;
        if (k == 14 || k == 32 || k == 42) say(me, ModSounds.CHAINBOUND_CLANK.get(), k == 14 ? 0.35F : 0.6F, k == 14 ? 0.8F : 1);
        if (k == 57) say(me, ModSounds.CHAINBOUND_CLANK.get(), 0.8F, 1.2F);
        if (k == 62) {
            say(me, ModSounds.CHAINBOUND_STEP.get(), 0.9F, 0.8F);
            dust(me, 9);
        }
        return k < 120;
    }

    /** Two Chorus Crawlers go up at the front and cross antennae; one is flicked on the nose with its own. */
    static boolean antennae(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = met(g, me, o, 0.8, t);
        if (n < 0) return t < 300;
        face(me, o);
        face(o, me);
        if (n == 14) {
            boolean won = me.getRandom().nextBoolean();
            both(me, o, won ? "fence_win" : "fence_lose", won ? "fence_lose" : "fence_win", 114);
        }
        int k = n - 14;
        if (k > 14 && k < 42 && k % 6 == 0) say(k % 4 == 0 ? me : o, ModSounds.CHORUS_CRAWLER_STEP.get(), 0.4F, 1.5F);
        if (k == 61) say(o, ModSounds.CHORUS_CRAWLER_SQUEAK.get(), 0.15F, 1.5F);
        return k < 116;
    }

    /** Two Knuckleboneses, claw in claw: they pull, and pull, till the claws slip and both sit down. */
    static boolean tug(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = met(g, me, o, 1.1, t);
        if (n < 0) return t < 300;
        face(me, o);
        face(o, me);
        if (n == 14) both(me, o, "tug_first", "tug_other", 126);
        int k = n - 14;
        if (k == 15) say(me, ModSounds.KNUCKLEBONE_CLACK.get(), 0.5F, 1.1F);
        if (k == 27 || k == 42 || k == 58 || k == 72) {
            say(k == 42 ? o : me, ModSounds.KNUCKLEBONE_STEP.get(), 0.5F, 0.9F);
            dust(k == 42 ? o : me, 4);
        }
        if (k == 82) {
            say(me, ModSounds.KNUCKLEBONE_CLACK.get(), 0.5F, 1.4F);
            dust(me, 6);
            dust(o, 6);
        }
        return k < 128;
    }

    /** Ticks since the two stand {@code gap} blocks apart, not a step nearer; -1 on the way there. */
    private static int met(Meet g, PathfinderMob me, LivingEntity o, double gap, int t) {
        g.hold(o, 10);
        if (g.there == 0) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1);
            double near = gap + (me.getBbWidth() + o.getBbWidth()) / 2, far = off.length();
            if (far < near - 0.2 && me.onGround() && Encounters.ground(me, off.normalize())) { // too close: back a step
                face(me, o);
                me.getNavigation().stop();
                me.setDeltaMovement(off.x / far * 0.08, me.getDeltaMovement().y, off.z / far * 0.08);
                return -1;
            }
            if (!Encounters.reach(me, o, gap, 0.7, t)) return -1;
            g.at = off;
        }
        me.getNavigation().stop();
        return g.there++;
    }

    private static void both(LivingEntity a, LivingEntity b, String one, String other, int ticks) {
        Antics.play(a, one, ticks);
        Antics.play(b, other, ticks);
    }

    private static void face(LivingEntity who, LivingEntity to) {
        turn(who, to.position().subtract(who.position()), 12);
        if (who instanceof PathfinderMob m) m.getLookControl().setLookAt(to, 30, 40);
    }

    /** Its back to {@code from}. */
    private static void away(PathfinderMob who, LivingEntity from) {
        Vec3 off = who.position().subtract(from.position()).multiply(1, 0, 1).normalize();
        turn(who, off, 9);
        who.getLookControl().setLookAt(who.getEyePosition().add(off.scale(4)));
    }

    private static void turn(LivingEntity who, Vec3 way, float by) {
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        who.setYRot(Mth.approachDegrees(who.getYRot(), yaw, by));
        who.yBodyRot = who.getYRot();
    }

    private static void say(LivingEntity e, SoundEvent s, float volume, float pitch) {
        e.playSound(s, volume, pitch);
    }

    private static void dust(LivingEntity e, int n) {
        if (e.level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, e.getBlockStateOn()), e.getX(), e.getY() + 0.08, e.getZ(), n, e.getBbWidth() * 0.35, 0.04, e.getBbWidth() * 0.35, 0.05);
    }
}
