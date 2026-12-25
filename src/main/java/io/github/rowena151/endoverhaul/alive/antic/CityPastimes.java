package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.alive.FolkCompany;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the End City's own and the Shellless do with themselves ({@link Pastimes}). In irons they steal a moment and are back in
 * their place before anybody has seen; free, they find out what there is to do. The Custodian does its part between two stops of
 * its round. Clips: {@code scripts/models/city_pastimes.py}.
 */
final class CityPastimes {
    private CityPastimes() {}

    static void fill(Antics.Table t) {
        yoked(t);
        wick(t);
        stilled(t);
        shellless(t);
        shellward(t);
        custodian(t);
    }

    private static final Predicate<Mob> FREE = m -> ((FolkCompany.Folk) m).isUnbound(), BOUND = FREE.negate();

    private static final Predicate<BlockState> CHORUS = s -> s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER);
    private static final Predicate<BlockState> GROWS = CHORUS.or(s -> s.is(BlockTags.FLOWERS));
    private static final Predicate<BlockState> GLASS = s -> s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof StainedGlassBlock || s.getBlock() instanceof TransparentBlock;
    /** A block high, and hollow. */
    private static final Predicate<BlockState> HOLLOW = s -> s.is(ModEndStone.FIRST_URN.get()) || s.is(Blocks.DECORATED_POT) || s.is(BlockTags.CAULDRONS) || s.is(Blocks.COMPOSTER);
    /** What stands about in a house, and may stand crooked. */
    private static final Predicate<BlockState> STANDS = s -> s.is(ModEndStone.FIRST_URN.get()) || s.is(Blocks.DECORATED_POT) || s.is(Blocks.CHEST);

    /** Only where it may go: in irons it has its rooms, and the Custodian and the Shellward have a post. */
    private static Spot kept(Spot s) {
        return me -> {
            for (int i = 0; i < 3; i++) if (s.find(me) instanceof Spot.Place p && me.isWithinRestriction(BlockPos.containing(p.stand()))) return p;
            return null;
        };
    }

    /** Only on a whole block, not on a crystal or a flower pot. */
    private static Spot onRock(Spot s) {
        return me -> s.find(me) instanceof Spot.Place p && me.level().getBlockState(BlockPos.containing(p.stand()).below()).isCollisionShapeFullBlock(me.level(), BlockPos.containing(p.stand()).below()) ? p : null;
    }

    /** The place turned round: its back to what it went to. */
    private static Spot backTo(Spot s) {
        return me -> s.find(me) instanceof Spot.Place p ? new Spot.Place(p.stand(), p.stand().scale(2).subtract(p.look()).with(Direction.Axis.Y, p.stand().y + 0.3), p.block(), p.other()) : null;
    }

    /** The place with its left side to what it went to. */
    private static Spot sideTo(Spot s) {
        return me -> {
            if (!(s.find(me) instanceof Spot.Place p)) return null;
            Vec3 to = p.look().subtract(p.stand()).multiply(1, 0, 1).normalize();
            return new Spot.Place(p.stand(), p.stand().add(-to.z * 3, 0.5, to.x * 3), p.block(), p.other());
        };
    }

    private static void yoked(Antics.Table t) {
        t.pastimes(ModCityFolk.YOKED.get(),
                new Pastime("set_down", 144, kept(Spot.here())).when(BOUND).act((me, at, n) -> {
                    if (n == 38) {
                        say(me, ModSounds.YOKED_KNEEL, 0.6F, 0.85F);
                        ground(me, 0.9, 12, 0.05);
                    }
                    if (n == 56) say(me, ModSounds.YOKED_AMBIENT, 0.5F, 0.8F);
                    if (n == 82 || n == 112) say(me, ModSounds.YOKED_IRONS, 0.5F, n == 82 ? 1.15F : 0.9F);
                }),
                new Pastime("muzzle_rub", 116, kept(Spot.wall(5, 1.75))).when(BOUND).act((me, at, n) -> {
                    if (n == 18 || n == 36 || n == 53) say(me, ModSounds.YOKED_IRONS, 0.35F, 0.8F + n * 0.004F);
                    if (n == 65) say(me, ModSounds.YOKED_IRONS, 0.8F, 1.1F);
                    if (n == 20 || n == 38 || n == 60) scrape(me, at, 4);
                }),
                new Pastime("muzzle_reach", 122, kept(Spot.beside(CHORUS, 6, 2, 2.15))).when(BOUND).weight(1.5).act((me, at, n) -> {
                    if (n == 32 || n == 49) say(me, ModSounds.YOKED_IRONS, 0.5F, 1.2F);
                    if (n == 70) say(me, ModSounds.YOKED_IRONS, 0.7F, 0.9F);
                    if (n == 86) say(me, ModSounds.YOKED_AMBIENT, 0.6F, 0.75F);
                }),
                new Pastime("brink_haul", 122, kept(Spot.edge(5, 4, -0.2))).when(BOUND).act((me, at, n) -> {
                    if (n == 81) {
                        say(me, ModSounds.YOKED_IRONS, 1, 0.8F);
                        ground(me, 0.8, 8, 0.06);
                    }
                }),
                new Pastime("free_browse", 126, Spot.beside(CHORUS, 8, 2, 2.15)).when(FREE).weight(1.5).act((me, at, n) -> {
                    if (n == 28 || n == 50) crumbs(me, at, 5);
                    if (n == 40) say(me, ModSounds.YOKED_AMBIENT, 0.3F, 1.2F);
                    if (n == 64) say(me, ModSounds.YOKED_FREE, 0.6F, 0.8F);
                }),
                new Pastime("free_dust", 140, Spot.here()).when(FREE).act((me, at, n) -> {
                    if (n == 34) say(me, ModSounds.YOKED_KNEEL, 0.6F, 0.9F);
                    if (n > 40 && n < 92 && n % 7 == 0) ground(me, 1.4, 9, 0.1);
                    if (n == 118) ground(me, 0.4, 16, 0.12);
                }),
                new Pastime("free_brink", 130, Spot.edge(8, 4, -0.2)).when(FREE).act((me, at, n) -> {
                    if (n == 8 || n == 56) {
                        say(me, ModSounds.YOKED_STEP, 0.8F, 0.8F);
                        ground(me, 1.0, 9, 0.1);
                    }
                    if (n == 99) say(me, ModSounds.YOKED_FREE, 0.8F, 0.7F);
                }),
                new Pastime("free_canter", 108, Spot.here()).when(FREE).moving((me, at, n) -> {
                    if (n == 2) say(me, ModSounds.YOKED_FREE, 0.7F, 1.1F);
                    if (!(me instanceof PathfinderMob p) || n > 84 || n % 26 != 0 && !me.getNavigation().isDone()) return;
                    if (DefaultRandomPos.getPos(p, 8, 2) instanceof Vec3 to) me.getNavigation().moveTo(to.x, to.y, to.z, 1.5);
                }));
        t.clips(ModCityFolk.YOKED.get(), "free_nudge");
    }

    private static void wick(Antics.Table t) {
        t.pastimes(ModCityFolk.WICK.get(),
                new Pastime("lamp_rest", 124, kept(Spot.here())).when(BOUND).act((me, at, n) -> {
                    if (n == 42) say(me, ModSounds.STILLED_CHAIN, 0.3F, 1.5F);
                    if (n == 60) say(me, ModSounds.WICK_AMBIENT, 0.4F, 0.9F);
                    if (n == 96) say(me, ModSounds.WICK_COWER, 0.4F, 1.2F);
                }),
                new Pastime("lamp_lower", 118, kept(Spot.edge(3, 4, 0.2))).when(BOUND).act((me, at, n) -> {
                    if (n == 40) say(me, ModSounds.WICK_AMBIENT, 0.4F, 1.1F);
                    if (n == 88) say(me, ModSounds.WICK_COWER, 0.7F, 1.15F);
                }),
                new Pastime("wall_light", 116, kept(Spot.wall(3, 1.5))).when(BOUND).act((me, at, n) -> {
                    if (n == 48) say(me, ModSounds.WICK_AMBIENT, 0.4F, 1.15F);
                    if (n == 89) say(me, ModSounds.STILLED_CHAIN, 0.35F, 1.4F);
                }),
                new Pastime("free_poke", 128, Spot.beside(GROWS, 8, 1, 1.3)).when(FREE).weight(1.5).act((me, at, n) -> {
                    if (n == 39) {
                        crumbs(me, at, 3);
                        say(me, ModSounds.WICK_COWER, 0.45F, 1.3F);
                    }
                    if (n == 86) say(me, ModSounds.WICK_FREE, 0.5F, 1.1F);
                }),
                new Pastime("free_lure", 132, Spot.edge(8, 4, 0.2)).when(FREE).act((me, at, n) -> {
                    if (n == 26 || n == 32 || n == 50) say(me, ModSounds.STILLED_CHAIN, 0.25F, 1.6F);
                    if (n == 76) say(me, ModSounds.WICK_AMBIENT, 0.4F, 1.1F);
                }),
                new Pastime("free_swing", 110, Spot.here()).when(FREE).act((me, at, n) -> {
                    if (n == 63) say(me, ModSounds.WICK_FREE, 0.7F, 1.25F);
                    if (n == 66) say(me, ModSounds.WICK_STEP, 1, 0.9F);
                }),
                new Pastime("free_lookout", 108, onRock(Spot.high(8))).when(FREE).weight(1.5).act((me, at, n) -> {
                    if (n == 24) say(me, ModSounds.WICK_FREE, 0.6F, 0.95F);
                }));
        t.clips(ModCityFolk.WICK.get(), "free_peer_in");
    }

    private static void stilled(Antics.Table t) {
        t.pastimes(ModCityFolk.STILLED.get(),
                new Pastime("chain_ease", 130, kept(Spot.here())).when(BOUND).act((me, at, n) -> {
                    if (n == 32) say(me, ModSounds.STILLED_CHAIN, 0.3F, 1.2F);
                    if (n == 56) say(me, ModSounds.STILLED_AMBIENT, 0.4F, 0.8F);
                    if (n == 97) say(me, ModSounds.STILLED_CHAIN, 0.8F, 0.9F);
                }),
                new Pastime("pane_look", 132, kept(Spot.beside(GLASS, 7, 2, 1.25))).when(BOUND).weight(2).act((me, at, n) -> {
                    if (n == 60) say(me, ModSounds.STILLED_AMBIENT, 0.5F, 0.9F);
                    if (n == 102) say(me, ModSounds.STILLED_CHAIN, 0.6F, 0.85F);
                }),
                new Pastime("brink_lean", 120, kept(Spot.edge(6, 4, 0.2))).when(BOUND).act((me, at, n) -> {
                    if (n == 68) {
                        say(me, ModSounds.STILLED_CHAIN, 1, 0.9F);
                        ground(me, 0.3, 8, 0.08);
                    }
                    if (n == 75 || n == 80) say(me, ModSounds.STILLED_STEP, 1, 0.9F);
                }),
                new Pastime("wall_rest", 130, kept(Spot.wall(6, 1.15))).when(BOUND).act((me, at, n) -> {
                    if (n == 48) say(me, ModSounds.STILLED_AMBIENT, 0.3F, 0.7F);
                    if (n == 62 || n == 78) scrape(me, at, 3);
                    if (n == 85) say(me, ModSounds.STILLED_CHAIN, 0.7F, 1.05F);
                }),
                new Pastime("free_sift", 134, Spot.here()).when(FREE).act((me, at, n) -> {
                    if (n == 22 || n == 88) ground(me, 0.8, 8, 0.05);
                    if (n > 42 && n < 66 && n % 3 == 0) fall(me, 0.9, 1.25, 2);
                    if (n == 109) puff(me, new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), 1.0, 1.5, 10, 0.15, 0.12);
                }),
                new Pastime("free_blink_hop", 130, Spot.here()).when(FREE).act((me, at, n) -> {
                    if (n == 22) say(me, ModSounds.STILLED_STEP, 1, 0.9F);
                    if (n == 14 || n == 58) puff(me, ParticleTypes.REVERSE_PORTAL, 0, 1.2, 10, 0.3, 0.02);
                    if (n == 70) say(me, ModSounds.STILLED_FREE, 0.5F, 1.1F);
                    if (n != 82) return;
                    say(me, ModSounds.STILLED_STEP, 1, 0.7F);
                    ground(me, 0, 10, 0.08);
                }),
                new Pastime("free_brink", 170, Spot.edge(8, 4, 0.15)).when(FREE).act((me, at, n) -> {
                    if (n == 41) say(me, ModSounds.STILLED_LAY, 0.5F, 0.9F);
                    if (n == 100) say(me, ModSounds.STILLED_FREE, 0.5F, 0.8F);
                }),
                new Pastime("free_heft", 124, Spot.beside(CHORUS.or(HOLLOW), 8, 1, 1.25)).when(FREE).weight(1.5).act((me, at, n) -> {
                    if (n == 28 || n == 58) say(me, ModSounds.STILLED_LIFT, 0.5F, n == 28 ? 1.1F : 0.9F);
                    if (n == 77) {
                        say(me, ModSounds.STILLED_STEP, 1, 0.8F);
                        crumbs(me, at, 5);
                    }
                }));
        t.clips(ModCityFolk.STILLED.get(), "free_palms", "inspected");
    }

    private static void shellless(Antics.Table t) {
        t.pastimes(ModShellless.SHELLLESS.get(),
                new Pastime("pot_try", 132, Spot.beside(HOLLOW, 8, 0, 0.85)).weight(3).act((me, at, n) -> {
                    if (n == 19) say(me, ModSounds.SHELLLESS_SHULKER_LEAP, 0.4F, 1.3F);
                    if (n == 43) knockOn(me, at, 0.5F, 0.7F);
                    if (n == 72 || n == 79 || n == 86) knockOn(me, at, 0.3F, 0.9F);
                    if (n == 91) say(me, ModSounds.SHELLLESS_SHULKER_LEAVE, 0.7F, 1.2F);
                    if (n == 98) flop(me, 8);
                }),
                new Pastime("wall_wedge", 112, backTo(Spot.wall(6, 0.42))).act((me, at, n) -> {
                    if (n == 25) flop(me, 3);
                    if (n == 40) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.3F, 1.3F);
                    if (n == 88) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.5F, 0.8F);
                }),
                new Pastime("brink_ooze", 116, Spot.edge(5, 3, 0.22)).act((me, at, n) -> {
                    if (n == 59) say(me, ModSounds.SHELLLESS_SHULKER_WINDUP, 0.4F, 1.4F);
                    if (n > 58 && n < 80 && n % 6 == 0) {
                        say(me, ModSounds.SHELLLESS_SHULKER_STEP, 0.6F, 1.2F);
                        ground(me, -0.2, 3, 0.05);
                    }
                }),
                new Pastime("dust_dig", 118, Spot.here()).act((me, at, n) -> {
                    if ((n > 8 && n < 26 || n > 56 && n < 74) && n % 4 == 0) {
                        say(me, ModSounds.SHELLLESS_SHULKER_STEP, 0.6F, 1.1F);
                        fall(me, 0, 0.55, 5);
                    }
                    if (n == 100) ground(me, 0, 9, 0.1);
                }),
                new Pastime("tail_chase", 94, Spot.here()).act((me, at, n) -> {
                    if (n > 16 && n < 62 && n % 5 == 0) say(me, ModSounds.SHELLLESS_SHULKER_STEP, 0.6F, 1.3F);
                    if (n == 36) flop(me, 4);
                    if (n == 66) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.6F, 1.2F);
                }));
        t.clips(ModShellless.SHELLLESS.get(), "burrow_under", "hoisted");
    }

    private static void shellward(Antics.Table t) {
        t.pastimes(ModKeeperCompanions.SHELLWARD.get(),
                new Pastime("shell_knock", 104, kept(Spot.here())).act((me, at, n) -> {
                    if (n == 16 || n == 22 || n == 45 || n == 50 || n == 55 || n == 85) say(me, ModSounds.SHELLWARD_HURT_SHUT, 0.3F, n < 40 || n > 80 ? 1.2F : 1.35F);
                    if (n == 65) say(me, ModSounds.SHELLWARD_OPEN, 0.3F, 1.3F);
                }),
                new Pastime("air_out", 124, kept(Spot.here())).act((me, at, n) -> {
                    if (n == 5 || n == 16) say(me, ModSounds.SHELLWARD_OPEN, n == 5 ? 0.3F : 0.8F, 1);
                    if (n == 32) say(me, ModSounds.SHELLWARD_AMBIENT, 0.6F, 0.9F);
                    if (n == 66 || n == 75 || n == 84) {
                        say(me, ModSounds.SHELLWARD_CLOSE, 0.25F, 1.4F);
                        puff(me, ParticleTypes.WHITE_ASH, 0.2, 0.9, 8, 0.25, 0.05);
                    }
                    if (n == 101) shutDown(me, 8);
                }),
                new Pastime("spin_box", 112, kept(Spot.here())).act((me, at, n) -> {
                    if (n == 9) shutDown(me, 5);
                    if (n == 21) say(me, ModSounds.SHELLWARD_LUNGE, 0.5F, 1.1F);
                    if (n > 21 && n < 58 && n % 5 == 0) ground(me, 0, 4, 0.12);
                    if (n == 65) say(me, ModSounds.SHELLWARD_OPEN, 0.3F, 1.3F);
                    if (n == 84 || n == 94) say(me, ModSounds.SHELLWARD_STEP, 0.7F, 1);
                }),
                new Pastime("brink_tip", 106, kept(Spot.edge(5, 3, 0.05))).act((me, at, n) -> {
                    if (n == 39) say(me, ModSounds.SHELLWARD_OPEN, 0.5F, 0.9F);
                    if (n == 50) say(me, ModSounds.SHELLWARD_STEP, 0.5F, 1.2F);
                    if (n == 73) shutDown(me, 10);
                }),
                new Pastime("wall_buff", 100, kept(sideTo(Spot.wall(5, 0.62)))).act((me, at, n) -> {
                    if (n > 12 && n < 68 && n % 9 == 0) {
                        say(me, ModSounds.SHELLWARD_STEP, 0.5F, 0.7F);
                        scrape(me, at, 3);
                    }
                    if (n == 81) {
                        say(me, ModSounds.SHELLWARD_HURT_SHUT, 0.3F, 1);
                        fall(me, 0, 0.8, 8);
                    }
                }));
        t.clips(ModKeeperCompanions.SHELLWARD.get(), "lid_snap", "dormant_lodger");
    }

    private static void custodian(Antics.Table t) {
        Predicate<Mob> between = m -> !((Custodian) m).onRound();
        t.pastimes(ModCustodian.CUSTODIAN.get(),
                new Pastime("floor_sound", 134, kept(Spot.here())).when(between).act((me, at, n) -> {
                    if (n == 19 || n == 67) {
                        say(me, ModSounds.CUSTODIAN_STEP, 1, n == 19 ? 0.7F : 0.62F);
                        ground(me, 0.7, 8, 0.06);
                        Stir.shake((ServerLevel) me.level(), me.position(), 4, 0.35);
                    }
                    if (n == 27 || n == 75 || n == 102) say(me, ModSounds.CUSTODIAN_CRACK, 0.35F, 0.95F);
                }),
                new Pastime("plate_press", 132, kept(Spot.here())).when(between).act((me, at, n) -> {
                    if (n == 2 || n == 29 || n == 60) say(me, ModSounds.CUSTODIAN_LOOSEN, 0.35F, 1.2F);
                    if (n == 24 || n == 55 || n == 83) say(me, ModSounds.CUSTODIAN_CRACK, 0.6F, 0.8F);
                }),
                new Pastime("brink_still", 156, kept(Spot.edge(8, 4, 0.12))).when(between).act((me, at, n) -> {
                    if (n == 14 || n == 23 || n == 37) say(me, ModSounds.CUSTODIAN_CRACK, 0.35F, 0.9F);
                    if (n == 92) say(me, ModSounds.CUSTODIAN_STEP, 0.8F, 0.8F);
                }),
                new Pastime("urn_set", 136, kept(Spot.beside(STANDS, 8, 1, 1.75))).when(between).weight(1.5).act((me, at, n) -> {
                    if (n == 8 || n == 17 || n == 78 || n == 85 || n == 108) say(me, ModSounds.CUSTODIAN_CRACK, 0.35F, 0.95F);
                    if (n == 28 || n == 92) knockOn(me, at, 0.4F, 0.6F);
                }));
        t.clips(ModCustodian.CUSTODIAN.get(), "inspect");
    }

    // ---------------------------------------------------------------- what is heard and seen of it
    private static void say(Mob me, Supplier<SoundEvent> what, float volume, float pitch) {
        me.level().playSound(null, me.getX(), me.getY(0.6), me.getZ(), what.get(), me.getSoundSource(), volume, pitch * (0.96F + me.getRandom().nextFloat() * 0.08F));
    }

    /** The block it went to sounds as it does when it is touched. */
    private static void knockOn(Mob me, Spot.Place at, float volume, float pitch) {
        if (at.block() == null) return;
        me.level().playSound(null, at.block(), me.level().getBlockState(at.block()).getSoundType(me.level(), at.block(), me).getHitSound(), me.getSoundSource(), volume, pitch);
    }

    private static void flop(Mob me, int bits) {
        say(me, ModSounds.SHELLLESS_SHULKER_SPLAT, 0.5F, 1.05F);
        ground(me, 0, bits, 0.08);
    }

    private static void shutDown(Mob me, int bits) {
        say(me, ModSounds.SHELLWARD_CLOSE, 0.7F, 0.9F);
        ground(me, 0, bits, 0.08);
    }

    /** {@code n} of {@code what} in the air, {@code ahead} blocks before it and {@code up} blocks over its feet. */
    private static void puff(Mob me, ParticleOptions what, double ahead, double up, int n, double wide, double speed) {
        if (!(me.level() instanceof ServerLevel level)) return;
        Vec3 at = me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(ahead));
        level.sendParticles(what, at.x, at.y + up, at.z, n, wide, wide, wide, speed);
    }

    /** Bits of what it stands on. */
    private static void ground(Mob me, double ahead, int n, double speed) {
        if (!me.getBlockStateOn().isAir()) puff(me, new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), ahead, 0.1, n, 0.25, speed);
    }

    /** Dust of what it stands on, that runs down from {@code up}. */
    private static void fall(Mob me, double ahead, double up, int n) {
        if (!me.getBlockStateOn().isAir()) puff(me, new BlockParticleOption(ParticleTypes.FALLING_DUST, me.getBlockStateOn()), ahead, up, n, 0.14, 0);
    }

    /** Bits of the block it went to, on the side it stands. */
    private static void crumbs(Mob me, Spot.Place at, int n) {
        if (at.block() == null || !(me.level() instanceof ServerLevel level)) return;
        Vec3 mid = Vec3.atCenterOf(at.block()), p = mid.add(me.getEyePosition().subtract(mid).normalize().scale(0.5));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(at.block())), p.x, p.y, p.z, n, 0.12, 0.12, 0.12, 0.04);
    }

    /** Bits of the wall at its head's height. */
    private static void scrape(Mob me, Spot.Place at, int n) {
        if (at.block() == null || !(me.level() instanceof ServerLevel level)) return;
        Vec3 mid = Vec3.atCenterOf(at.block()), to = me.position().subtract(mid).multiply(1, 0, 1).normalize().scale(0.55);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(at.block())), mid.x + to.x, me.getY(0.65), mid.z + to.z, n, 0.12, 0.15, 0.12, 0.02);
    }
}
