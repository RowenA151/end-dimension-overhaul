package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.FishCompany;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.mixin.SlimeMoveControlAccessor;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHome;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What those that live in and by the tears, in the water and in the sky do with themselves ({@link Pastimes}). */
final class WaterPastimes {
    private WaterPastimes() {}

    static void fill(Antics.Table t) {
        frog(t);
        cube(t);
        water(t);
        sky(t);
        air(t);
    }

    // ---------------------------------------------------------------- the Tear Frog

    private static void frog(Antics.Table t) {
        t.pastimes(ModTearPond.TEAR_FROG.get(),
                new Pastime("miss_lick", 108, Spot.here()).weight(1.2).when(WaterPastimes::sits).act((me, at, n) -> {
                    // the mote: past its nose to the right, to the left, right before it, and off
                    double side = n < 27 ? 0.55 : n < 55 ? Mth.lerp((n - 27) / 14.0, 0.55, -0.6) : Mth.lerp((n - 55) / 9.0, -0.6, 0.2);
                    if (n < 70 && n % 3 == 0) spark(me, ahead(me, at, n < 55 ? 1.0 : 1.35, Mth.clamp(side, -0.6, 0.55)).add(0, 0.55 + 0.1 * Mth.sin(n * 0.4F), 0), ParticleTypes.GLOW);
                    if (n == 17 || n == 47) call(me, ModSounds.TEAR_FROG_TONGUE.get(), 0.8F, 1.1F);
                    if (n == 67) call(me, ModSounds.TEAR_FROG_JUMP.get(), 0.6F, 0.9F);
                    if (n == 71) {
                        call(me, ModSounds.TEAR_FROG_STEP.get(), 0.9F, 0.7F);
                        bits(me, ahead(me, at, 0.5, 0), 7, 0.15);
                    }
                }),
                new Pastime("brink_peek", 96, Spot.edge(5, 2, 0.22)).weight(1.5).when(WaterPastimes::sits).act((me, at, n) -> {
                    if (n == 38 || n == 47) call(me, ModSounds.TEAR_FROG_STEP.get(), 0.4F, 1.3F);
                    if (n == 52) {
                        call(me, ModSounds.TEAR_FROG_STEP.get(), 0.9F, 0.8F);
                        bits(me, ahead(me, at, 0.2, 0), 9, 0.15);
                    }
                    if (n == 61) call(me, ModSounds.TEAR_FROG_JUMP.get(), 0.6F, 1.2F);
                }),
                new Pastime("flank_rub", 96, along(me -> Spot.wall(5, me.getBbWidth() / 2 + 0.06).find(me))).when(WaterPastimes::sits).act((me, at, n) -> {
                    if (n == 16 || n == 34 || n == 62) scrape(me, at, 4);
                    if (n == 80) call(me, ModSounds.TEAR_FROG_STEP.get(), 0.5F, 1.4F);
                }),
                new Pastime("moss_dig", 106, on(s -> s.is(ModBloom.BREATH_MOSS.get()) || s.is(ModGround.CHORUS_LOAM.get()) || s.is(ModFen.FEN_SILT.get()) || s.is(ModFen.FEN_ASH.get()) || s.is(ModFen.ASHEN_MOSS.get())
                        || s.is(ModUnder.ABYSS_MOSS.get()) || s.is(ModWorldgen.TENDRIL_MAT.get()) || s.is(ModHome.LIVING_LOAM.get()), 7)).when(WaterPastimes::sits).act((me, at, n) -> {
                    if (n > 4 && n < 58 && (n < 28 || n > 40) && n % 6 == 0) {
                        bits(me, me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(-0.25)), 5, 0.2);
                        call(me, ModSounds.TEAR_FROG_STEP.get(), 0.4F, 0.9F);
                    }
                    if (n == 73) call(me, ModSounds.TEAR_FROG_AMBIENT.get(), 0.4F, 0.6F);
                }),
                new Pastime("rim_slide", 98, Spot.beside(s -> s.getFluidState().is(ModFluids.VOID_TEARS.get()) || s.getFluidState().is(FluidTags.WATER), 6, 0, 0.86)).weight(1.5).when(WaterPastimes::sits).act((me, at, n) -> {
                    if (n == 11 || n == 25 || n == 62) call(me, ModSounds.TEAR_FROG_STEP.get(), 0.7F, 1.2F);
                    if (n == 31) {
                        call(me, ModSounds.TEAR_CUBE_SQUISH.get(), 0.5F, 1.5F);
                        bits(me, ahead(me, at, 0.45, 0), 8, 0.2);
                    }
                }),
                new Pastime("wall_croak", 104, Spot.wall(5, 0.75)).when(WaterPastimes::sits).act((me, at, n) -> {
                    if (n == 5) call(me, ModSounds.TEAR_FROG_AMBIENT.get(), 0.7F, 1.1F);
                    if (n == 33) call(me, ModSounds.TEAR_FROG_AMBIENT.get(), 1.0F, 1.0F);
                    if (n == 61) call(me, ModSounds.TEAR_FROG_AMBIENT.get(), 1.4F, 0.85F);
                    // what the wall says
                    if (n == 19 || n == 47) me.level().playSound(null, at.block() == null ? me.blockPosition() : at.block().relative(Direction.getNearest(at.look().subtract(at.stand())), 2), ModSounds.TEAR_FROG_AMBIENT.get(), me.getSoundSource(), 0.3F, n == 19 ? 1.1F : 1.0F);
                }));
        t.movingClips(ModTearPond.TEAR_FROG.get(), "wrestle_shove", "wrestle_flop", "row_left", "row_right");
    }

    private static boolean sits(Mob m) {
        return m.getPose() == Pose.STANDING && !m.isInWater() && !((TearFrog) m).inTears() && !m.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET);
    }

    // ---------------------------------------------------------------- the Tear Cube

    private static void cube(Antics.Table t) {
        t.pastimes(ModTearPond.TEAR_CUBE.get(),
                new Pastime("lip_spill", 96, ooze(me -> Spot.edge(2, 2, Math.min(0.42, 0.72 - me.getBbWidth() / 2)).find(me))).weight(3).when(WaterPastimes::rests).moving((me, at, n) -> {
                    turn(me, at);
                    if (n == 8 || n == 26) call(me, ModSounds.TEAR_CUBE_GATHER.get(), 0.4F, 0.8F);
                    if (n == 55) call(me, ModSounds.TEAR_CUBE_JUMP.get(), 0.4F, 1.3F);
                    if (n == 62) call(me, ModSounds.TEAR_CUBE_SQUISH.get(), 0.7F, 1.0F);
                }),
                new Pastime("wall_squash", 92, ooze(me -> Spot.wall(2, me.getBbWidth() / 2 + 0.08).find(me))).weight(3).when(WaterPastimes::rests).moving((me, at, n) -> {
                    turn(me, at);
                    if (n == 10) call(me, ModSounds.TEAR_CUBE_SQUISH.get(), 0.6F, 0.7F);
                    if (n == 57) call(me, ModSounds.TEAR_CUBE_JUMP.get(), 0.6F, 1.5F);
                }),
                // one that has drunk its fill: any other goes in
                new Pastime("rim_taste", 80, ooze(me -> Spot.beside(s -> !s.getFluidState().isEmpty(), 2, 0, 0.55 + me.getBbWidth() / 2).find(me))).weight(3).when(m -> rests(m) && !((TearCube) m).wantsToDrink()).moving((me, at, n) -> {
                    turn(me, at);
                    if (n == 11 || n == 32) call(me, ModSounds.TEAR_CUBE_SQUISH.get(), 0.4F, 1.5F);
                    if (n == 45) call(me, ModSounds.TEAR_CUBE_GATHER.get(), 0.4F, 1.4F);
                }),
                new Pastime("apart_stretch", 100, Spot.here()).weight(0.8).when(WaterPastimes::rests).moving((me, at, n) -> {
                    turn(me, at);
                    if (n == 6 || n == 38) call(me, ModSounds.TEAR_CUBE_GATHER.get(), 0.5F, 0.7F);
                    if (n == 22 || n == 63) call(me, ModSounds.TEAR_CUBE_SQUISH.get(), n == 63 ? 0.9F : 0.6F, 0.9F);
                }),
                new Pastime("edge_balance", 94, Spot.here()).weight(0.8).when(WaterPastimes::rests).moving((me, at, n) -> {
                    turn(me, at);
                    if (n == 9) call(me, ModSounds.TEAR_CUBE_JUMP.get(), 0.4F, 1.1F);
                    if (n == 64) {
                        call(me, ModSounds.TEAR_CUBE_SQUISH.get(), 0.9F, 0.8F);
                        bits(me, me.position(), 6, me.getBbWidth() * 0.4);
                    }
                }),
                new Pastime("core_play", 92, Spot.here()).weight(0.8).when(WaterPastimes::rests).moving((me, at, n) -> {
                    turn(me, at);
                    if (n == 7 || n == 21 || n == 39) call(me, ModSounds.TEAR_CUBE_GATHER.get(), 0.4F, n == 7 ? 1.2F : n == 21 ? 1.35F : 1.5F);
                    if (n == 59) call(me, ModSounds.TEAR_CUBE_SQUISH.get(), 0.7F, 0.8F);
                }));
        t.movingClips(ModTearPond.TEAR_CUBE.get(), "press_play");
    }

    private static boolean rests(Mob m) {
        var company = ((TearCube) m).company();
        return m.onGround() && !m.isInWater() && !((TearCube) m).ofDungeon() && company != null && !company.busy();
    }

    /** A cube goes by hops, and hops too far to come to a lip or a wall with one: it does this where it is near enough already, and creeps up to it. */
    private static Spot ooze(Spot spot) {
        return me -> {
            for (int i = 0; me.onGround() && i < 3; i++) {
                if (!(spot.find(me) instanceof Spot.Place p)) continue;
                Vec3 way = p.stand().subtract(me.position());
                if (way.horizontalDistance() < 1.25 && Math.abs(way.y) < 0.6) return p;
            }
            return null;
        };
    }

    private static void turn(Mob m, Spot.Place at) {
        steer(m, yaw(at.look().subtract(at.stand())), 14);
    }

    private static void steer(Mob m, float yaw, float most) {
        if (m.getMoveControl() instanceof SlimeMoveControlAccessor c) c.endoverhaul$setDirection(Mth.approachDegrees(m.getYRot(), yaw, most), false);
    }

    // ---------------------------------------------------------------- in the water

    private static final Predicate<Mob> LOOSE = m -> !((FishCompany.Shoaler) m).company().along();

    private static void water(Antics.Table t) {
        var ray = ModWaterKin.TIDERAY.get();
        t.pastimes(ray,
                new Pastime("stone_rub", 102, over(0.12)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 14 || n == 34 || n == 56 || n == 72) scrape(me, at, 5);
                })),
                new Pastime("bottom_sift", 102, over(0.3)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 12 || n == 46) call(me, ModSounds.TIDERAY_STIR.get(), 0.5F, 1.2F);
                    if (n > 10 && n < 26 || n > 44 && n < 63) if (n % 3 == 0) dig(me, at, 4);
                    if (n == 88) spark(me, me.position().add(Vec3.directionFromRotation(0, me.getYRot()).scale(0.7)), ParticleTypes.BUBBLE);
                })),
                new Pastime("over_loop", 62, open(1)).when(LOOSE).moving(run(0.08, (me, at, n) -> {
                    if (n == 8) call(me, ModSounds.TIDERAY_STIR.get(), 0.5F, 1.1F);
                })),
                new Pastime("current_wake", 114, open(1)).when(LOOSE).moving(adrift(88)),
                new Pastime("tail_play", 84, open(1)).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 26) call(me, ModSounds.TIDERAY_STIR.get(), 0.5F, 1.3F);
                    if (n == 66) call(me, ModSounds.TIDERAY_LASH.get(), 0.35F, 1.4F);
                })));
        var bell = ModWaterKin.BELLFISH.get();
        t.pastimes(bell,
                new Pastime("bubble_pick", 76, open(1)).weight(1.4).when(LOOSE).moving((me, at, n) -> {
                    Vec3 dir = dir(at);
                    // the bubble goes up; the fish goes up after it
                    double up = Math.max(0, n - 10) * 0.022;
                    go(me, at.stand().add(0, Math.min(0.9, up), 0), at.stand().add(dir.scale(1.5)).add(0, up + (n < 12 ? 0 : 0.9), 0), 6, 0.06);
                    Vec3 bubble = at.stand().add(dir.scale(0.62 + 0.06 * Mth.sin(n * 0.35F))).add(0, 0.42 + up * 1.15, 0);
                    if (n >= 9 && n < 52) spark(me, bubble, ParticleTypes.BUBBLE);
                    if (n == 9) call(me, ModSounds.BELLFISH_GULP.get(), 0.4F, 1.5F);
                    if (n == 52) {
                        burst(me, bubble, ParticleTypes.BUBBLE_POP, 4);
                        call(me, net.minecraft.sounds.SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0F, 1.2F);
                    }
                }),
                new Pastime("stone_rub", 80, beside(0.03)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 16 || n == 34 || n == 54) scrape(me, at, 4);
                })),
                new Pastime("bottom_sift", 94, over(0.12)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 9 || n == 48) dig(me, at, 7);
                    if (n == 34) {
                        call(me, ModSounds.BELLFISH_GULP.get(), 0.5F, 1.4F);
                        spit(me, 8);
                    }
                    if (n == 79) call(me, ModSounds.BELLFISH_GULP.get(), 0.5F, 0.9F);
                })),
                new Pastime("cork_wake", 102, open(1)).when(LOOSE).moving((me, at, n) -> go(me, at.stand().add(0, n < 80 ? n * 0.007 : 0.56, 0), at.stand().add(dir(at).scale(3)), 6, 0.05)),
                new Pastime("over_play", 60, open(1)).when(LOOSE).moving(run(0.06, null)));
        var wisp = ModWaterKin.DEEPWISP.get();
        t.pastimes(wisp,
                new Pastime("stem_comb", 110, over(0.35)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 18 || n == 64) scrape(me, at, 3);
                })),
                new Pastime("over_unfurl", 120, open(1)).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 78) call(me, ModSounds.DEEPWISP_CLENCH.get(), 0.4F, 0.8F);
                })),
                new Pastime("knot_shake", 106, open(1)).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 20 || n == 40) call(me, ModSounds.DEEPWISP_CLENCH.get(), 0.35F, 1.3F);
                })),
                new Pastime("bubble_stir", 100, open(1)).when(LOOSE).moving((me, at, n) -> {
                    go(me, at.stand().add(0, n < 68 ? n * 0.008 : Math.max(0, 0.54 - (n - 68) * 0.02), 0), at.stand().add(dir(at).scale(3)), 6, 0.05);
                    if (n < 12 && n % 2 == 0) spark(me, me.position().add(0, -0.4 + n * 0.06, 0), ParticleTypes.BUBBLE);
                    if (n == 69) burst(me, me.position().add(0.3, 0.7, 0), ParticleTypes.BUBBLE, 8);
                }));
        var reed = ModWaterKin.REEDLANCE.get();
        t.pastimes(reed,
                new Pastime("bottom_poke", 96, over(0.32)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 24 || n == 57) dig(me, at, 9);
                    if (n == 36) spit(me, 6);
                })),
                new Pastime("ring_play", 84, open(1)).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 60) call(me, ModSounds.REEDLANCE_COIL.get(), 0.5F, 1.4F);
                })),
                new Pastime("stem_rub", 90, beside(0.02)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 14 || n == 32 || n == 50) scrape(me, at, 3);
                })),
                new Pastime("adrift_wake", 110, open(1)).when(LOOSE).moving(adrift(84)),
                new Pastime("screw_play", 58, open(1)).when(LOOSE).moving(run(0.12, null)));
        for (var fish : new net.minecraft.world.entity.EntityType<?>[] {ray, bell, reed}) t.clips(fish, "lead_flick", "nip_play");
        t.clips(wisp, "beat_first", "beat_after");
    }

    // ---------------------------------------------------------------- in the sky

    private static void sky(Antics.Table t) {
        var moon = ModSkyfish.MOONFISH.get();
        t.pastimes(moon,
                new Pastime("rock_bump", 94, before(0.34)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 12 || n == 36) {
                        call(me, net.minecraft.sounds.SoundEvents.SLIME_SQUISH_SMALL, 0.35F, 1.5F);
                        scrape(me, at, 3);
                    }
                })),
                new Pastime("slack_wake", 100, open(1)).when(LOOSE).moving((me, at, n) -> go(me, at.stand().add(0, n < 76 ? -n * 0.006 : -0.46 + Math.min(0.46, (n - 76) * 0.03), 0), at.stand().add(dir(at).scale(3)), 6, 0.06)),
                new Pastime("mote_taste", 80, open(1)).when(LOOSE).moving((me, at, n) -> {
                    Vec3 dir = dir(at), side = right(dir);
                    double turn = Mth.clamp((n - 27) / 8.0, 0, 1);
                    Vec3 mote = at.stand().add(dir.scale(1.0)).add(side.scale(Mth.lerp(turn, 0.35, -0.55))).add(0, 0.4 + 0.05 * Mth.sin(n * 0.5F), 0);
                    go(me, at.stand(), at.stand().add(dir.scale(3)), 6, 0.05);
                    if (n < 46 && n % 3 == 0) spark(me, mote, ParticleTypes.GLOW);
                }),
                new Pastime("over_play", 62, open(1)).when(LOOSE).moving(run(0.05, null)));
        var lance = ModSkyfish.SKYLANCE.get();
        t.pastimes(lance,
                new Pastime("bill_polish", 84, beside(0.3)).weight(3).when(LOOSE).moving(keep((me, at, n) -> {
                    if (n == 12 || n == 20 || n == 28 || n == 34 || n == 58 || n == 65) scrape(me, at, 2);
                })),
                new Pastime("mote_joust", 88, open(1)).when(LOOSE).moving((me, at, n) -> {
                    Vec3 dir = dir(at), side = right(dir);
                    double s = n < 20 ? 0.25 : n < 41 ? Mth.lerp((n - 20) / 12.0, 0.25, -0.35) : 0.1;
                    go(me, at.stand().add(dir.scale(n < 18 ? 0 : n < 40 ? 0.35 : 0.6)), at.stand().add(dir.scale(4)), 6, 0.12);
                    if (n < 58 && n % 3 == 0) spark(me, at.stand().add(dir.scale(1.6)).add(side.scale(Mth.clamp(s, -0.35, 0.25))).add(0, 0.3 + 0.05 * Mth.sin(n * 0.5F), 0), ParticleTypes.GLOW);
                }),
                new Pastime("screw_play", 52, open(1)).when(LOOSE).moving(run(0.16, null)),
                new Pastime("wind_wake", 104, open(1)).when(LOOSE).moving(adrift(80)));
        var ray = ModSkyfish.SKYRAY.get();
        t.pastimes(ray,
                new Pastime("cliff_rub", 78, beside(0.25)).weight(3).when(LOOSE).moving((me, at, n) -> {
                    go(me, at.stand().add(dir(at).scale(Math.min(1.1, n * 0.017))), at.look().add(dir(at).scale(2)), 6, 0.06);
                    if (n > 12 && n < 58 && n % 9 == 0) scrape(me, at, 2);
                }),
                new Pastime("over_loop", 70, open(2)).when(LOOSE).moving(run(0.1, null)),
                new Pastime("wind_stretch", 76, open(1)).when(LOOSE).moving((me, at, n) -> go(me, at.stand().add(dir(at).scale(n < 40 ? n * 0.02 : 0.8 - (n - 40) * 0.015)).add(0, n < 26 ? n * 0.02 : n < 54 ? 0.52 - (n - 26) * 0.03 : -0.32, 0),
                        at.stand().add(dir(at).scale(6)), 6, 0.1)),
                new Pastime("wing_preen", 86, open(1)).when(LOOSE).moving(run(0.03, null)),
                new Pastime("thermal_wake", 96, open(2)).when(LOOSE).moving((me, at, n) -> {
                    // round on the warm air, once
                    Vec3 dir = dir(at), side = right(dir);
                    double a = Math.min(n, 74) / 74.0 * Math.PI * 1.6, r = 1.3;
                    Vec3 to = at.stand().add(side.scale(r - r * Math.cos(a))).add(dir.scale(r * Math.sin(a))).add(0, n < 72 ? n * 0.004 : 0.1, 0);
                    Vec3 fore = dir.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
                    go(me, to, me.position().add(fore.scale(4)), 6, 0.1);
                }));
        var gloam = ModSkyfish.GLOAMFISH.get();
        t.pastimes(gloam,
                new Pastime("lamp_bite", 82, open(1)).weight(1.3).when(LOOSE).moving(keep(null)),
                new Pastime("rock_peek", 94, before(0.55)).weight(3).when(LOOSE).moving(keep(null)),
                new Pastime("nod_wake", 98, open(1)).when(LOOSE).moving((me, at, n) -> go(me, at.stand().add(0, n < 66 ? -n * 0.004 : -0.2, 0), at.stand().add(dir(at).scale(3)), 6, 0.05)),
                new Pastime("whirl_play", 68, open(1)).when(LOOSE).moving(keep(null)));
        t.clips(moon, "lead_flick", "nip_play");
        t.clips(lance, "lead_flick", "cross_play");
        t.clips(ray, "lead_flick", "nip_play");
        t.clips(gloam, "lead_lamp", "nip_play");
    }

    // ---------------------------------------------------------------- on the air

    private static void air(Antics.Table t) {
        Predicate<Mob> small = m -> !((Puffwisp) m).giant();
        var puff = ModPuffwisps.PUFFWISP.get();
        t.pastimes(puff,
                new Pastime("block_bounce", 82, down(0.75)).weight(1.6).when(small).moving((me, at, n) -> {
                    drift(me, at.stand(), 0.06);
                    if (n == 11 || n == 27 || n == 49) {
                        call(me, ModSounds.PUFFWISP_PULSE.get(), 0.6F, n == 11 ? 1.2F : n == 27 ? 1.35F : 1.0F);
                        bits(me, new Vec3(me.getX(), me.getBlockY() + 0.02, me.getZ()), 5, 0.3);
                    }
                }),
                new Pastime("thing_scent", 88, down(0.42)).weight(1.4).when(small).moving((me, at, n) -> {
                    drift(me, at.stand(), 0.05);
                    if (n == 13) call(me, ModSounds.PUFFWISP_PULSE.get(), 0.5F, 1.6F);
                    if (n == 40) call(me, ModSounds.PUFFWISP_AMBIENT.get(), 0.7F, 1.2F);
                }),
                new Pastime("brink_peek", 92, float_(Spot.edge(5, 2, 0.85), 0.55)).weight(1.6).when(small).moving((me, at, n) -> {
                    drift(me, at.stand().add(0, n < 42 ? -n * 0.006 : 0.05, 0), 0.05);
                    if (n == 42) call(me, ModSounds.PUFFWISP_PULSE.get(), 0.7F, 1.5F);
                }),
                new Pastime("balloon_sail", 94, coast()).weight(0.9).when(small).moving((me, at, n) -> {
                    drift(me, at.stand().add(0, n < 42 ? n * 0.008 : 0.34, 0), 0.05);
                    if (n == 2 || n == 14 || n == 24) call(me, ModSounds.PUFFWISP_AMBIENT.get(), 0.5F, 1.4F - n * 0.015F);
                    if (n == 42) call(me, ModSounds.PUFFWISP_PULSE.get(), 0.9F, 0.8F);
                }));
        t.movingClips(puff, "round_play", "round_after");
        Pastime.Act hold = (me, at, n) -> {
            if (n % 3 == 0) ((VoidMote) me).drawTo(at.stand());
        };
        t.pastimes(ModMotes.VOID_MOTE.get(),
                new Pastime("spark_play", 100, Spot.here()).moving((me, at, n) -> {
                    hold.tick(me, at, n);
                    if (n == 8 || n == 32 || n == 58) call(me, ModSounds.VOID_MOTE_AMBIENT.get(), 0.4F, 1.2F + n * 0.006F);
                }),
                new Pastime("top_play", 96, Spot.here()).moving(hold),
                new Pastime("beat_listen", 98, glow(2.6)).weight(3).moving((me, at, n) -> {
                    hold.tick(me, at, n);
                    if (n == 6 || n == 34 || n == 41 || n == 78) call(me, ModSounds.VOID_MOTE_AMBIENT.get(), 0.4F, n == 6 ? 1.2F : n == 78 ? 0.9F : 1.4F);
                }),
                new Pastime("ember_wake", 90, Spot.here()).moving(hold));
        t.pastimes(ModLith.LITH.get(),
                new Pastime("edge_stretch", 200, Spot.here()).when(WaterPastimes::alone).moving((me, at, n) -> {
                    if (n == 14 || n == 96) call(me, ModSounds.LITH_DRIFT.get(), 1.2F, 0.6F);
                    if (n == 150) call(me, ModSounds.LITH_DOCK.get(), 0.5F, 0.7F);
                    if (n > 40 && n < 110 && n % 8 == 0) grit(me, 6);
                }),
                new Pastime("wind_taste", 200, Spot.here()).when(WaterPastimes::alone).moving((me, at, n) -> {
                    if (n == 10 || n == 110) call(me, ModSounds.LITH_DRIFT.get(), 1, 0.75F);
                    if (n == 60) grit(me, 5);
                }),
                new Pastime("dust_shake", 178, Spot.here()).when(WaterPastimes::alone).moving((me, at, n) -> {
                    if (n == 32 || n == 104) call(me, ModSounds.LITH_DOCK.get(), 0.7F, 0.6F);
                    if (n > 34 && n < 84 && n % 4 == 0 || n > 104 && n < 126 && n % 3 == 0) grit(me, 9);
                }));
    }

    private static boolean alone(Mob m) {
        Lith l = (Lith) m;
        return l.adrift() && !l.laden() && l.growth() > 0.6F;
    }

    // ---------------------------------------------------------------- places

    /** The same place, but alongside of what is there, with it on the right. */
    private static Spot along(Spot spot) {
        return me -> {
            if (!(spot.find(me) instanceof Spot.Place p)) return null;
            return new Spot.Place(p.stand(), p.stand().add(left(p.look().subtract(p.stand()).multiply(1, 0, 1).normalize()).scale(3)).add(0, 0.3, 0), p.block(), null);
        };
    }

    /** On ground that is {@code what}. */
    private static Spot on(Predicate<BlockState> what, int reach) {
        return me -> {
            var r = me.getRandom();
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos at = Spot.floor(me.level(), me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 0, r.nextInt(2 * reach + 1) - reach), 1);
                if (at != null && what.test(me.level().getBlockState(at.below()))) return new Spot.Place(Vec3.atBottomCenterOf(at), Vec3.atCenterOf(at).add(Vec3.directionFromRotation(0, me.yBodyRot).scale(4)), at.below(), null);
            }
            return null;
        };
    }

    /** What a swimmer or a flier can be in: water for the kin of the water, open air for the rest. */
    private static boolean room(Mob me, BlockPos p) {
        Level l = me.level();
        return !Spot.solid(l, p) && l.getFluidState(p).is(FluidTags.WATER) == me instanceof WaterKin;
    }

    /** Where it is, with room for {@code r} blocks round it. */
    private static Spot open(int r) {
        return me -> {
            BlockPos at = BlockPos.containing(me.getBoundingBox().getCenter());
            for (Direction d : Direction.values()) if (!room(me, at.relative(d, d.getAxis().isVertical() ? 1 : r))) return null;
            return new Spot.Place(me.position(), me.position().add(Vec3.directionFromRotation(0, me.getYRot()).scale(3)), null, null);
        };
    }

    private interface Side {
        /** A place by the solid {@code p} out of its side {@code out}, null if this is not one. */
        @Nullable
        Spot.Place of(Mob me, BlockPos p, Direction out);
    }

    /** By the stone nearest to it. It goes there first, and does its thing once it has come. */
    private static Spot stone(Side side) {
        return me -> {
            if (!me.level().isLoaded(me.blockPosition())) return null;
            for (BlockPos p : BlockPos.withinManhattan(BlockPos.containing(me.getBoundingBox().getCenter()), 4, 3, 4)) {
                if (!Spot.solid(me.level(), p)) continue;
                Spot.Place best = null;
                for (Direction d : Direction.values()) if (room(me, p.relative(d)) && side.of(me, p.immutable(), d) instanceof Spot.Place q && (best == null || q.stand().distanceToSqr(me.position()) < best.stand().distanceToSqr(me.position()))) best = q;
                if (best == null) continue;
                if (best.stand().distanceToSqr(me.position()) < 0.35 * 0.35 && Math.abs(Mth.wrapDegrees(yaw(best.look().subtract(best.stand())) - me.getYRot())) < 40) return best;
                go(me, best.stand(), best.stand().distanceToSqr(me.position()) < 1 ? best.look() : best.stand(), 60, 0.08);
                return null;
            }
            return null;
        };
    }

    /** Alongside, {@code off} blocks from it, with it on the right. */
    private static Spot beside(double off) {
        return stone((me, p, d) -> {
            if (d.getAxis().isVertical()) return null;
            Vec3 out = Vec3.atLowerCornerOf(d.getNormal()), dir = left(out.scale(-1));
            BlockPos at = p.relative(d), fore = BlockPos.containing(Vec3.atCenterOf(at).add(dir));
            if (!room(me, fore) || !room(me, at.relative(d))) return null;
            Vec3 stand = Vec3.atCenterOf(p).add(out.scale(0.5 + off + me.getBbWidth() / 2)).add(0, -me.getBbHeight() / 2, 0);
            return new Spot.Place(stand, stand.add(dir.scale(3)), p, null);
        });
    }

    /** Before it, {@code off} blocks from it, nose to it. */
    private static Spot before(double off) {
        return stone((me, p, d) -> {
            if (d.getAxis().isVertical() || !room(me, p.relative(d, 2))) return null;
            Vec3 out = Vec3.atLowerCornerOf(d.getNormal()), stand = Vec3.atCenterOf(p).add(out.scale(0.5 + off + me.getBbWidth() / 2)).add(0, -me.getBbHeight() / 2, 0);
            return new Spot.Place(stand, stand.subtract(out.scale(3)), p, null);
        });
    }

    /** Over it, {@code off} blocks from it. */
    private static Spot over(double off) {
        return stone((me, p, d) -> {
            if (d != Direction.UP || !room(me, p.above(2))) return null;
            Vec3 stand = Vec3.atBottomCenterOf(p.above()).add(0, off, 0), dir = Vec3.directionFromRotation(0, me.getYRot());
            return new Spot.Place(stand, stand.add(dir.scale(3)), p, null);
        });
    }

    /** Where a Puffwisp that stops drifting now comes to rest: the air takes 9 parts in 100 of its speed a tick. */
    private static Vec3 rest(Mob me) {
        return me.position().add(me.getDeltaMovement().scale(10));
    }

    /** For a Puffwisp: wherever it comes to rest. */
    private static Spot coast() {
        return me -> new Spot.Place(rest(me), rest(me).add(Vec3.directionFromRotation(0, me.yBodyRot).scale(5)), null, null);
    }

    /** For a Puffwisp: {@code off} blocks over what lies under it. */
    private static Spot down(double off) {
        return float_(me -> {
            BlockPos p = me.blockPosition();
            Vec3 rest = rest(me);
            for (int i = 0; i < 5; i++, p = p.below()) if (Spot.solid(me.level(), p.below())) {
                Vec3 at = new Vec3(rest.x, p.getY(), rest.z);
                return new Spot.Place(at, at.add(Vec3.directionFromRotation(0, me.yBodyRot).scale(3)), p.below(), null);
            }
            return null;
        }, off);
    }

    /** For a Puffwisp: {@code off} blocks over the place. It floats there first, and does its thing once it has come. */
    private static Spot float_(Spot spot, double off) {
        return me -> {
            if (!(spot.find(me) instanceof Spot.Place p)) return null;
            Vec3 stand = p.stand().add(0, off, 0);
            if (stand.distanceToSqr(me.position()) < 0.5) {
                return new Spot.Place(new Vec3(rest(me).x, stand.y, rest(me).z), p.look(), p.block(), null);
            }
            me.getMoveControl().setWantedPosition(stand.x, stand.y, stand.z, 1);
            return null;
        };
    }

    /** For a mote: near something that gives light. */
    private static Spot glow(double reach) {
        return me -> {
            for (BlockPos p : BlockPos.withinManhattan(me.blockPosition(), 2, 2, 2)) {
                Vec3 mid = Vec3.atCenterOf(p);
                if (me.level().getBlockState(p).getLightEmission(me.level(), p) > 5 && mid.distanceToSqr(me.position()) < reach * reach) return new Spot.Place(me.position(), mid, p.immutable(), null);
            }
            return null;
        };
    }

    // ---------------------------------------------------------------- what they do there

    /** It keeps to its place, nose where it should be. */
    private static Pastime.Act keep(@Nullable Pastime.Act more) {
        return (me, at, n) -> {
            go(me, at.stand(), at.look(), 6, 0.05);
            if (more != null) more.tick(me, at, n);
        };
    }

    /** On it goes, straight ahead, {@code fast} blocks a tick. */
    private static Pastime.Act run(double fast, @Nullable Pastime.Act more) {
        return (me, at, n) -> {
            Vec3 dir = dir(at), to = me.position().add(dir.scale(1.5));
            go(me, new Vec3(to.x, at.stand().y, to.z), to.add(dir.scale(4)), 6, fast);
            if (more != null) more.tick(me, at, n);
        };
    }

    /** Asleep till {@code wakes}: the current takes it backward, and down. */
    private static Pastime.Act adrift(int wakes) {
        return (me, at, n) -> {
            Vec3 dir = dir(at);
            int m = Math.min(n, wakes);
            go(me, at.stand().add(dir.scale(-0.009 * m)).add(0, -0.004 * m, 0), at.stand().add(dir.scale(4)).add(0, -0.004 * m, 0), 6, 0.04);
        };
    }

    private static void go(Mob me, Vec3 at, Vec3 look, int ticks, double fast) {
        if (me instanceof WaterKin w) w.callClose(at, look, ticks, fast);
        else if (me instanceof Skyfish f) f.call(at, look, ticks, fast);
    }

    /** A Puffwisp goes to {@code at}, no faster than {@code most}, and hangs there. */
    private static void drift(Mob me, Vec3 at, double most) {
        Vec3 to = at.subtract(me.position()).scale(0.12);
        me.setDeltaMovement(me.getDeltaMovement().lerp(to.length() > most ? to.normalize().scale(most) : to, 0.3));
    }

    private static Vec3 dir(Spot.Place at) {
        Vec3 d = at.look().subtract(at.stand()).multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : d.normalize();
    }

    private static Vec3 right(Vec3 d) {
        return new Vec3(-d.z, 0, d.x);
    }

    private static Vec3 left(Vec3 d) {
        return new Vec3(d.z, 0, -d.x);
    }

    /** {@code far} blocks before it and {@code side} to its right, as it stands at its place. */
    private static Vec3 ahead(Mob me, Spot.Place at, double far, double side) {
        Vec3 d = dir(at);
        return me.position().add(d.scale(far)).add(right(d).scale(side));
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }

    // ---------------------------------------------------------------- what is seen and heard of it

    private static void call(Mob m, SoundEvent s, float volume, float pitch) {
        m.playSound(s, volume, pitch);
    }

    private static void spark(Mob m, Vec3 at, ParticleOptions what) {
        if (m.level() instanceof ServerLevel level) level.sendParticles(what, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    private static void burst(Mob m, Vec3 at, ParticleOptions what, int n) {
        if (m.level() instanceof ServerLevel level) level.sendParticles(what, at.x, at.y, at.z, n, 0.08, 0.08, 0.08, 0.03);
    }

    /** Bits of the ground under {@code at}. */
    private static void bits(Mob m, Vec3 at, int n, double wide) {
        chips(m, BlockPos.containing(at.x, at.y - 0.2, at.z), at.add(0, 0.05, 0), n, wide);
    }

    private static void chips(Mob m, BlockPos of, Vec3 at, int n, double wide) {
        if (m.level() instanceof ServerLevel level && !level.getBlockState(of).isAir() && level.getFluidState(of).isEmpty())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(of)), at.x, at.y, at.z, n, wide, 0.04, wide, 0.05);
    }

    /** It goes along the stone it is at: a few grains come off, and it is heard. */
    private static void scrape(Mob m, Spot.Place at, int n) {
        if (at.block() == null) return;
        BlockState s = m.level().getBlockState(at.block());
        Vec3 mid = m.getBoundingBox().getCenter(), stone = Vec3.atCenterOf(at.block());
        // where it touches: on the face of the stone toward it
        Vec3 on = new Vec3(Mth.clamp(mid.x, stone.x - 0.52, stone.x + 0.52), Mth.clamp(mid.y, stone.y - 0.52, stone.y + 0.52), Mth.clamp(mid.z, stone.z - 0.52, stone.z + 0.52));
        chips(m, at.block(), on, n, 0.12);
        m.playSound(s.getSoundType(m.level(), at.block(), m).getStepSound(), 0.35F, 1.3F);
    }

    /** What it digs up out of the ground under it. */
    private static void dig(Mob m, Spot.Place at, int n) {
        if (at.block() == null) return;
        Vec3 nose = m.position().add(dir(at).scale(0.4));
        chips(m, at.block(), new Vec3(nose.x, at.block().getY() + 1.1, nose.z), n, 0.25);
        if (m.level() instanceof ServerLevel level && m instanceof WaterKin) level.sendParticles(ParticleTypes.BUBBLE, nose.x, at.block().getY() + 1.1, nose.z, 2, 0.2, 0.05, 0.2, 0.01);
    }

    /** Out of its mouth again. */
    private static void spit(Mob m, int n) {
        Vec3 at = m.getEyePosition().add(Vec3.directionFromRotation(0, m.getYRot()).scale(m.getBbWidth() / 2 + 0.2));
        if (m.level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE.defaultBlockState()), at.x, at.y, at.z, n, 0.06, 0.06, 0.06, 0.05);
            level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 3, 0.06, 0.06, 0.06, 0.02);
        }
    }

    private static void grit(Mob m, int n) {
        if (m.level() instanceof ServerLevel level) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE.defaultBlockState()), m.getX(), m.getY(), m.getZ(), n, 1.4, 0.1, 1.4, 0.02);
    }
}
