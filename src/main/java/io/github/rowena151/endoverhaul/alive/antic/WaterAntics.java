package io.github.rowena151.endoverhaul.alive.antic;

import static io.github.rowena151.endoverhaul.alive.antic.Antic.Cue;

import io.github.rowena151.endoverhaul.alive.FishCompany;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.mixin.SlimeMoveControlAccessor;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The pond, the Bone Shoals, the Moult and all that swims, in water or in the sky: what each does about a player
 * ({@link Antics}). A shoal does its own as one: it runs through it from the fish that saw them first. Clips:
 * scripts/models/water_antics.py; the ticks below that something happens at are read off them.
 */
final class WaterAntics {
    private WaterAntics() {}

    static void fill(Antics.Table t) {
        pond(t);
        shoals(t);
        great(t);
        t.afloat(ModLith.LITH.get(), ModSkyfish.MOONFISH.get(), ModSkyfish.SKYLANCE.get(), ModSkyfish.SKYRAY.get(), ModSkyfish.GLOAMFISH.get(),
                ModWaterKin.TIDERAY.get(), ModWaterKin.BELLFISH.get(), ModWaterKin.DEEPWISP.get(), ModWaterKin.REEDLANCE.get());
        lith(t);
        fish(t);
    }

    private static void pond(Antics.Table t) {
        t.of(ModTearPond.TEAR_FROG.get(),
                new Antic("seen_swell", Cue.SEEN, 9, 60).when((m, p) -> sits(m)),
                new Antic("bow_sink", Cue.BOW, 9, 54).when((m, p) -> sits(m)),
                new Antic("treat_tongue", Cue.TREAT, 6, 52).when((m, p) -> sits(m) && holds(p, ((TearFrog) m)::isFood)).act((m, p, n) -> {
                    if (n == 28) call(m, ModSounds.TEAR_FROG_TONGUE.get(), 0.7F, 1.1F);
                }),
                new Antic("jump_answer", Cue.JUMP, 8, 42).when((m, p) -> sits(m)).act((m, p, n) -> {
                    if (n == 8) call(m, ModSounds.TEAR_FROG_JUMP.get(), 0.7F, 1);
                    if (n == 23) dust(m, 6);
                }));
        t.clips(ModTearPond.TEAR_FROG.get(), "duet_call", "duet_listen", "ferry_perch");
        t.movingClips(ModTearPond.TEAR_FROG.get(), "ferry_ride");
        t.of(ModTearPond.TEAR_CUBE.get(),
                new Antic("seen_core", Cue.SEEN, 9, 58).act((m, p, n) -> {
                    turn(m, p);
                    if (n == 4) call(m, ModSounds.TEAR_CUBE_GATHER.get(), 0.4F, 1.5F);
                }),
                new Antic("bow_spill", Cue.BOW, 8, 52).act((m, p, n) -> {
                    turn(m, p);
                    if (n == 7) call(m, ModSounds.TEAR_CUBE_SQUISH.get(), 0.6F, 0.7F);
                    if (n == 32) call(m, ModSounds.TEAR_CUBE_SQUISH.get(), 0.5F, 1.3F);
                }),
                new Antic("jump_answer", Cue.JUMP, 8, 44).act((m, p, n) -> {
                    turn(m, p);
                    if (n == 6) call(m, ModSounds.TEAR_CUBE_JUMP.get(), 0.5F, 1.2F);
                    if (n == 18 || n == 29) call(m, ModSounds.TEAR_CUBE_SQUISH.get(), n == 18 ? 0.7F : 0.4F, n == 18 ? 0.8F : 1.2F);
                }),
                // it knows what goes in those
                new Antic("treat_shiver", Cue.TREAT, 5, 62).when((m, p) -> holds(p, s -> s.is(Items.GLASS_BOTTLE) || s.is(Items.BUCKET))).moving((m, p, n) -> {
                    turn(m, p);
                    if (n == 2) call(m, ModSounds.TEAR_CUBE_SQUISH.get(), 0.4F, 1.7F);
                    if (n == 3) back(m, p, 0.16, 0.2);
                }));
    }

    /** The Great Crab, when you are nobody to fight: on Peaceful, or a guest in Creative. */
    private static void great(Antics.Table t) {
        t.of(ModBosses.GREAT_CRAB.get(),
                new Antic("peer", Cue.STILL, 12, 80).act((m, p, n) -> {
                    if (n == 14 || n == 48) call(m, ModSounds.GREAT_CRAB_AMBIENT.get(), 0.8F, n == 14 ? 1.1F : 0.95F);
                }),
                new Antic("pose", Cue.SEEN, 24, 84).act((m, p, n) -> {
                    if (n == 27 || n == 57) call(m, ModSounds.GREAT_CRAB_SNAP.get(), 0.8F, n == 27 ? 1 : 1.06F);
                }));
        // The Gathered hears that somebody is there, and that they are no use to it
        t.of(ModBosses.THE_GATHERED.get(),
                new Antic("bend", Cue.STILL, 12, 100).act((m, p, n) -> {
                    if (n == 24 || n == 62) call(m, ModSounds.THE_GATHERED_SEEK.get(), 0.7F, n == 24 ? 1.1F : 0.95F);
                }),
                new Antic("regard", Cue.SEEN, 26, 90).act((m, p, n) -> {
                    if (n == 12 || n == 55) call(m, ModSounds.THE_GATHERED_AMBIENT.get(), 0.7F, n == 12 ? 1.05F : 0.9F);
                }));
        // The True Wyrm, which has seen everything
        t.of(ModBosses.TRUE_WYRM.get(),
                new Antic("regard", Cue.STILL, 40, 100).act((m, p, n) -> {
                    if (n == 26) call(m, ModSounds.TRUE_WYRM_AMBIENT.get(), 1.5F, 1.1F);
                }),
                new Antic("yawn", Cue.SEEN, 60, 104).act((m, p, n) -> {
                    if (n == 14) call(m, ModSounds.TRUE_WYRM_AMBIENT.get(), 2, 0.8F);
                }));
    }

    private static void shoals(Antics.Table t) {
        t.of(ModBoneShoals.KNUCKLEBONE.get(),
                // farther off than it is shy of: nearer, it is a bone already
                new Antic("seen_rear", Cue.SEEN, 14, 58).when((m, p) -> out(m)).act((m, p, n) -> {
                    if (n == 26 || n == 40) call(m, ModSounds.KNUCKLEBONE_CLACK.get(), n == 40 ? 0.9F : 0.5F, n == 40 ? 0.9F : 1.2F);
                }),
                new Antic("bow_claws", Cue.BOW, 12, 58).when((m, p) -> out(m)).act((m, p, n) -> {
                    if (n == 22 || n == 30) scrape(m, p, 4);
                    if (n == 45) call(m, ModSounds.KNUCKLEBONE_STEP.get(), 0.7F, 0.7F);
                }),
                new Antic("treat_measure", Cue.TREAT, 5, 68).when((m, p) -> out(m) && ((Knucklebone) m).ready() && holds(p, s -> Knucklebone.House.from(s) != null)));
        // shut in, it sees to its own (boneshoals/BoneTricks)
        t.movingClips(ModBoneShoals.KNUCKLEBONE.get(), "shut_peek", "shut_sidle", "shut_knock");
        t.clips(ModBoneShoals.KNUCKLEBONE.get(), "ferry_feel", "ferry_off", "fetch_tug", "fetch_free");
        // among its own, and up to somebody who keeps still (boneshoals/CrabCompany)
        for (var type : java.util.List.of(ModBoneShoals.KNUCKLEBONE.get(), io.github.rowena151.endoverhaul.registry.ModVariants.EGGSHELL_KNUCKLEBONE.get())) {
            t.clips(type, io.github.rowena151.endoverhaul.boneshoals.CrabCompany.CLIPS);
            t.movingClips(type, io.github.rowena151.endoverhaul.boneshoals.CrabCompany.GOING);
        }
        t.of(ModMoult.RASP.get(),
                new Antic("seen_fans", Cue.SEEN, 13, 58).when((m, p) -> lies(m)).moving((m, p, n) -> {
                    lie(m, p, n, 60);
                    if (n == 9) call(m, ModSounds.RASP_STARTLE.get(), 0.5F, 0.9F);
                }),
                new Antic("bow_tail", Cue.BOW, 11, 54).when((m, p) -> lies(m)).moving((m, p, n) -> {
                    lie(m, p, n, 56);
                    if (n == 20) m.playAmbientSound();
                }),
                new Antic("treat_taste", Cue.TREAT, 7, 60).when((m, p) -> lies(m) && holds(p, s -> s.is(Rasp.FOOD))).moving((m, p, n) -> lie(m, p, n, 62)),
                new Antic("friend_rub", Cue.NEAR, 4, 60).when((m, p) -> lies(m) && p.getUUID().equals(((Rasp) m).friend())).moving((m, p, n) -> {
                    lie(m, p, n, 62);
                    if (n == 16 || n == 29) call(m, ModSounds.RASP_RASP.get(), 0.3F, 0.8F);
                }));
    }

    private static void lith(Antics.Table t) {
        t.of(ModLith.LITH.get(),
                new Antic("seen_lean_l", Cue.SEEN, 26, 86).when((m, p) -> alone(m) && side(m, p) > 0).act(WaterAntics::groan),
                new Antic("seen_lean_r", Cue.SEEN, 26, 86).when((m, p) -> alone(m) && side(m, p) <= 0).act(WaterAntics::groan),
                new Antic("bow_tip", Cue.BOW, 20, 86).when((m, p) -> alone(m)).act((m, p, n) -> {
                    groan(m, p, n);
                    if (n == 32) grit(m, 24);
                }),
                new Antic("near_ruffle", Cue.NEAR, 7, 66).when((m, p) -> alone(m)).act((m, p, n) -> {
                    if (n == 14) grit(m, 16);
                    if (n == 14 || n == 44) call(m, ModSounds.LITH_DOCK.get(), n == 14 ? 0.4F : 0.6F, 1.3F);
                }),
                new Antic("left_after", Cue.LEFT, 24, 82).when((m, p) -> alone(m)).act(WaterAntics::groan));
    }

    private static void fish(Antics.Table t) {
        t.of(ModSkyfish.MOONFISH.get(),
                shoal("seen_fill", Cue.SEEN, 13, 60),
                new Antic("near_eye", Cue.STILL, 7, 54).when(WaterAntics::calls).act((m, p, n) -> come(m, p, n, 2.3, 54)));
        t.of(ModSkyfish.SKYLANCE.get(),
                shoal("seen_flash", Cue.SEEN, 22, 34),
                new Antic("stared_point", Cue.STARED, 16, 52).when(WaterAntics::calls).act((m, p, n) -> come(m, p, n, 5, 52)));
        t.of(ModSkyfish.SKYRAY.get(),
                shoal("seen_heel", Cue.SEEN, 22, 54),
                shoal("flyby_roll", Cue.FLYBY, 20, 44));
        t.of(ModSkyfish.GLOAMFISH.get(),
                new Antic("seen_lamp", Cue.SEEN, 12, 56).when(WaterAntics::calls).act((m, p, n) -> come(m, p, n, 3, 56)),
                shoal("stared_dark", Cue.STARED, 14, 60));
        t.of(ModWaterKin.BELLFISH.get(),
                shoal("seen_toll", Cue.SEEN, 11, 56),
                new Antic("near_peer", Cue.NEAR, 5, 62).when(WaterAntics::calls).act((m, p, n) -> come(m, p, n, 2, 62)));
        t.of(ModWaterKin.DEEPWISP.get(),
                shoal("seen_open", Cue.SEEN, 14, 72),
                new Antic("near_furl", Cue.NEAR, 4, 56).act((m, p, n) -> {
                    if (n == 2) call(m, ModSounds.DEEPWISP_CLENCH.get(), 0.6F, 1.2F);
                }));
        t.of(ModWaterKin.REEDLANCE.get(),
                new Antic("seen_draw", Cue.SEEN, 9, 60).when(WaterAntics::calls).act((m, p, n) -> {
                    come(m, p, n, 3, 60);
                    if (n == 3) call(m, ModSounds.REEDLANCE_COIL.get(), 0.5F, 1.1F);
                }),
                new Antic("stared_reed", Cue.STARED, 9, 70).when(WaterAntics::calls).act((m, p, n) -> come(m, p, n, 3, 70)));
        t.of(ModWaterKin.TIDERAY.get(),
                new Antic("seen_cloak", Cue.SEEN, 11, 60).when(WaterAntics::calls).act((m, p, n) -> {
                    come(m, p, n, 3, 60);
                    if (n == 5) call(m, ModSounds.TIDERAY_STIR.get(), 0.7F, 0.8F);
                }),
                new Antic("bow_fold", Cue.BOW, 9, 58).when(WaterAntics::calls).act((m, p, n) -> {
                    come(m, p, n, 2.5, 58);
                    if (n == 40) call(m, ModSounds.TIDERAY_STIR.get(), 0.6F, 1.2F);
                }),
                new Antic("still_feel", Cue.STILL, 6, 68).when(WaterAntics::calls).act((m, p, n) -> come(m, p, n, 1.6, 68)),
                new Antic("jump_roll", Cue.JUMP, 9, 40).act((m, p, n) -> {
                    if (n == 18) call(m, ModSounds.TIDERAY_LASH.get(), 0.4F, 1.3F);
                }));
        t.clips(ModWaterKin.TIDERAY.get(), "race_beat");
    }

    // ---------------------------------------------------------------- shoals

    /** What a shoal does as a whole: it runs out through it from the first of them, about half a block a tick. Once for each time a player turns up. */
    private static Antic shoal(String clip, Cue cue, double range, int ticks) {
        return new Antic(clip, cue, range, ticks).when((m, p) -> !((FishCompany.Shoaler) m).company().signalled(cue == Cue.SEEN ? MobLifeConfig.anticForgetTicks() : 200)).act((m, p, n) -> {
            if (n == 1) m.playAmbientSound();
            if (n > 0 && n < 28 && n % 2 == 0 && m.level() instanceof ServerLevel level) ((FishCompany.Shoaler) m).company().signal(level, clip, ticks, n * 0.45);
        });
    }

    /** One leaves the others for a look at them, not one after another. */
    private static boolean calls(Mob m, Player p) {
        return !((FishCompany.Shoaler) m).company().signalled(60);
    }

    /** It comes to within {@code off} blocks of their eyes, no nearer, and keeps its nose on them. */
    private static void come(Mob m, Player p, int n, double off, int ticks) {
        if (n >= ticks - 8 || n % 4 != 0) return;
        Vec3 eye = p.getEyePosition(), from = m.position().subtract(eye);
        double far = from.length();
        if (far < 0.1) return;
        Vec3 at = far <= off ? m.position() : eye.add(from.scale(off / far));
        if (m instanceof Skyfish f) f.call(at, eye, 6);
        else if (m instanceof WaterKin k) k.call(at, eye, 6);
    }

    // ---------------------------------------------------------------- the frog and the cube

    private static boolean sits(Mob m) {
        return m.getPose() == Pose.STANDING && !m.isInWater() && !((TearFrog) m).inTears();
    }

    /** A cube's own move control turns it. */
    private static void turn(Mob m, Player p) {
        if (m.getMoveControl() instanceof SlimeMoveControlAccessor c) c.endoverhaul$setDirection(Mth.approachDegrees(m.getYRot(), yawTo(m, p), 14), false);
    }

    // ---------------------------------------------------------------- the crab

    private static boolean out(Mob m) {
        return ((Knucklebone) m).free() && !((Knucklebone) m).company().busy();
    }

    private static void scrape(Mob m, Player p, int bits) {
        Vec3 at = m.position().add(p.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(0.6));
        bits(m, at, bits, 0.12);
        call(m, ModSounds.KNUCKLEBONE_STEP.get(), 0.5F, 0.8F);
    }

    // ---------------------------------------------------------------- the Rasp

    private static boolean lies(Mob m) {
        return ((Rasp) m).atLeisure();
    }

    private static void lie(Mob m, Player p, int n, int ticks) {
        Rasp r = (Rasp) m;
        if (n != 0) return;
        r.hold(ticks);
        r.turnTo(p.position());
    }

    // ---------------------------------------------------------------- the Lith

    private static boolean alone(Mob m) {
        Lith l = (Lith) m;
        return l.adrift() && !l.laden() && l.growth() > 0.6F;
    }

    /** Over 0 to its left. */
    private static double side(Mob m, Player p) {
        return p.position().subtract(m.position()).dot(Vec3.directionFromRotation(0, m.getYRot() - 90));
    }

    private static void groan(Mob m, Player p, int n) {
        if (n == 6) call(m, ModSounds.LITH_DRIFT.get(), 1, 0.7F);
        if (n == 24) grit(m, 8);
    }

    /** End stone crumbs off its underside. */
    private static void grit(Mob m, int n) {
        if (m.level() instanceof ServerLevel level) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE.defaultBlockState()), m.getX(), m.getY(), m.getZ(), n, 1.4, 0.1, 1.4, 0.02);
    }

    // ---------------------------------------------------------------- all of them

    private static boolean holds(Player p, Predicate<ItemStack> what) {
        return what.test(p.getMainHandItem()) || what.test(p.getOffhandItem());
    }

    private static void call(Mob m, SoundEvent s, float volume, float pitch) {
        m.playSound(s, volume, pitch * (0.96F + m.getRandom().nextFloat() * 0.08F));
    }

    private static float yawTo(Mob m, Player p) {
        return (float) (Mth.atan2(p.getZ() - m.getZ(), p.getX() - m.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** A hop away from them, where there is ground to come down on. */
    private static void back(Mob m, Player p, double fast, double up) {
        Vec3 off = m.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        if (!m.onGround() || !footing(m, off)) return;
        m.setDeltaMovement(off.x * fast, up, off.z * fast);
        m.hasImpulse = true;
    }

    /** Firm ground a step off that way, and two. */
    private static boolean footing(Mob m, Vec3 way) {
        for (int i = 1; i <= 2; i++) {
            BlockPos p = BlockPos.containing(m.getX() + way.x * i, m.getY() - 0.5, m.getZ() + way.z * i);
            if (!m.level().getBlockState(p).isFaceSturdy(m.level(), p, Direction.UP)) return false;
        }
        return true;
    }

    private static void dust(Mob m, int n) {
        bits(m, m.position(), n, m.getBbWidth() * 0.4);
    }

    private static void bits(Mob m, Vec3 at, int n, double wide) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
        if (m.level() instanceof ServerLevel level && !level.getBlockState(under).isAir())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(under)), at.x, at.y + 0.05, at.z, n, wide, 0.03, wide, 0.05);
    }
}
