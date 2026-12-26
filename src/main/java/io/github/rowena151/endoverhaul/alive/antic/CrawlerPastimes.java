package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.config.RaspConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the four Crawlers, the Rasp and the Knucklebone do with themselves ({@link Pastimes}). Clips: scripts/models/crawler_pastimes.py;
 * the ticks below that something happens at are read off them. A Chime Crawler's are quiet: there are many of them, and all ring.
 */
final class CrawlerPastimes {
    private CrawlerPastimes() {}

    static void fill(Antics.Table t) {
        Predicate<Mob> grown = m -> m.onGround() && m instanceof SeamCrawler c && !c.isHatchling();
        t.pastimes(ModCaves.SEAM_CRAWLER.get(),
                new Pastime("edge_feel", 150, straight(Spot.edge(6, 2, 0.05))).weight(2).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 66) { // its weight goes over
                        dust(m, 0.7, 12);
                        call(m, ModSounds.SEAM_CRAWLER_DROP.get(), 0.4F, 1.4F);
                    }
                    if (n == 70 || n == 73 || n == 76) call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.6F, 1.2F);
                }),
                new Pastime("wall_thread", 178, tall(roomy(Spot.wall(7, 0.7)))).weight(2).when(grown).moving((m, at, n) -> {
                    wall((SeamCrawler) m, n, 20, 44, 148, 172, 0.085);
                    if (n == 24 || n == 31 || n == 38 || n == 152 || n == 160) call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.5F, 1.2F);
                }),
                new Pastime("crack_stuck", 130, foot(7, 0.95)).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 19 || n == 27 || n == 36) call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.45F, 1.5F);
                    if (n == 50 || n == 58 || n == 66 || n == 74) dust(m, -0.2, 4);
                    if (n == 80) {
                        call(m, ModSounds.SEAM_CRAWLER_DROP.get(), 0.5F, 1.3F);
                        dust(m, 0.8, 8);
                    }
                }),
                new Pastime("foot_clean", 142, Spot.here()).when(Mob::onGround),
                new Pastime("dust_stalk", 128, open(1, s -> true)).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 7 || n == 12) {
                        dust(m, 0.8, 7);
                        call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.4F, 0.9F);
                    }
                    if (n > 16 && n < 56 && n % 6 == 0) dust(m, 0.95, 2); // it moves
                    if (n == 59) {
                        dust(m, 0.95, 9);
                        call(m, ModSounds.SEAM_CRAWLER_DROP.get(), 0.4F, 1.5F);
                    }
                }),
                new Pastime("tail_round", 115, young(m -> !grown.test(m), open(1, s -> true))).weight(2).when(Mob::onGround).act((m, at, n) -> {
                    if (n > 8 && n < 74 && n % 4 == 0) call(m, ModSounds.SEAM_CRAWLER_STEP.get(), 0.3F, 1.7F);
                    if (n == 85) dust(m, -0.2, 7);
                }));
        t.clips(ModCaves.SEAM_CRAWLER.get(), "spar_open", "spar_match");

        Predicate<Mob> alone = m -> m.onGround() && m instanceof ChimeCrawler c && !c.isNoticing() && !c.isStaggering() && !c.isScattering();
        t.pastimes(ModUnder.CHIME_CRAWLER.get(),
                new Pastime("edge_knock", 142, straight(Spot.edge(6, 2, 0.05))).weight(2).when(alone).act((m, at, n) -> {
                    if (n == 15 || n == 45 || n == 51) dust(m, 0.75, n == 45 ? 7 : 4);
                    if (n == 71) dust(m, 0.5, 5);
                }),
                new Pastime("bud_nuzzle", 134, Spot.beside(CrawlerPastimes::crystal, 7, 1, 1.25)).weight(2).when(alone).act((m, at, n) -> {
                    if ((n == 34 || n == 39) && at.block() != null) glint(m, at.look(), 2);
                    if (n > 50 && n < 95 && n % 11 == 0 && at.block() != null) glint(m, at.look(), 1);
                }),
                new Pastime("wall_cluster", 178, tall(roomy(Spot.wall(7, 0.7)))).weight(1.5).when(alone).moving((m, at, n) -> wall((SeamCrawler) m, n, 16, 42, 144, 172, 0.075)),
                new Pastime("crystal_wipe", 130, Spot.here()).when(alone).act((m, at, n) -> {
                    if (n == 24 || n == 41 || n == 86) glint(m, back(m, 0.55, 0.95), 2);
                }),
                new Pastime("ground_settle", 138, open(1, s -> true)).when(alone).act((m, at, n) -> {
                    if (n == 40 || n == 46 || n == 52) dust(m, -0.6, 4);
                    if (n == 78) dust(m, 0, 6);
                }));
        t.clips(ModUnder.CHIME_CRAWLER.get(), "tend_give", "tend_get");

        t.pastimes(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(),
                new Pastime("chain_haul", 136, behind(straight(Spot.edge(6, 2, -0.3)))).weight(2).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 18 || n == 25 || n == 31) call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.3F, 1.3F);
                    if (n == 35) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.7F, 0.8F);
                        dust(m, -0.6, 8);
                    }
                    if (n == 58 || n == 74 || n == 88) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.4F, 1.05F);
                        dust(m, 0.4, 4);
                    }
                }),
                new Pastime("plate_rub", 132, along(roomy(Spot.wall(7, 0.7)))).weight(1.5).when(Mob::onGround).act((m, at, n) -> {
                    if ((n > 20 && n < 54 || n > 74 && n < 102) && n % 6 == 0) {
                        call(m, ModSounds.CHAINBOUND_STEP.get(), 0.45F, 0.75F);
                        side(m, at, 3);
                    }
                }),
                new Pastime("wall_push", 132, roomy(Spot.wall(7, 0.85))).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 13) call(m, ModSounds.CHAINBOUND_STEP.get(), 0.7F, 0.9F);
                    if (n == 27 || n == 50) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.4F, 0.75F);
                        dust(m, -0.4, 5);
                    }
                }),
                new Pastime("chain_caught", 136, open(1, s -> true)).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 11) call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.7F, 0.9F);
                    if (n == 23 || n == 29) dust(m, 0, 4);
                    if (n == 87) {
                        call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.5F, 1.2F);
                        dust(m, -1.1, 5);
                    }
                }),
                new Pastime("guard_doze", 146, Spot.here()).weight(0.7).when(Mob::onGround).act((m, at, n) -> {
                    if (n == 4) call(m, ModSounds.CHAINBOUND_STEP.get(), 0.5F, 0.9F);
                    if (n == 90) call(m, ModSounds.CHAINBOUND_CLANK.get(), 0.35F, 1.3F);
                }));
        t.clips(ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), "tread_on", "tread_pulled");

        Predicate<Mob> down = m -> m.onGround() && m instanceof ChorusCrawler c && !c.clinging() && !c.isFeeding() && !c.isWeaving();
        t.pastimes(ModCrawlers.CHORUS_CRAWLER.get(),
                new Pastime("edge_dangle", 150, straight(Spot.edge(6, 2, 0.36))).weight(2).when(down).act((m, at, n) -> {
                    if (n == 67) { // it begins to go
                        dust(m, 0.1, 6);
                        call(m, ModSounds.CHORUS_CRAWLER_SQUEAK.get(), 0.15F, 1.5F * voice(m));
                    }
                    if (n > 68 && n < 82 && n % 3 == 0 || n == 121 || n == 124) call(m, ModSounds.CHORUS_CRAWLER_STEP.get(), 0.5F, 1.2F * voice(m));
                }),
                new Pastime("stalk_feel", 142, Spot.beside(s -> s.is(Blocks.CHORUS_PLANT), 7, 1, 0.68)).weight(2).when(down).act((m, at, n) -> {
                    if (n == 22 || n == 28 || n == 35 || n == 42) call(m, ModSounds.CHORUS_CRAWLER_STEP.get(), 0.4F, 1.3F * voice(m));
                }),
                new Pastime("moss_roll", 154, open(1, CrawlerPastimes::moss)).weight(1.5).when(down).act((m, at, n) -> {
                    if (n == 26 || n == 44 || n == 62 || n == 96) under(m, 4);
                    if (n == 136) under(m, 6);
                }),
                new Pastime("ground_dig", 144, open(1, s -> true)).when(down).act((m, at, n) -> {
                    if (n > 10 && n < 50 && n % 7 == 0 || n > 60 && n < 82 && n % 5 == 0) {
                        fling(m, 0.35, -0.12);
                        call(m, ModSounds.CHORUS_CRAWLER_STEP.get(), 0.4F, 0.9F * voice(m));
                    }
                    if (n == 122) dust(m, 0.4, 5);
                }),
                new Pastime("tail_meet", 152, open(1, s -> true)).when(down),
                new Pastime("trip", 110, young(Mob::isBaby, open(1, s -> true))).weight(2).when(down).act((m, at, n) -> {
                    if (n == 18 || n == 29) dust(m, n == 18 ? 0.2 : -0.1, 5);
                    if (n == 29) call(m, ModSounds.CHORUS_CRAWLER_STEP.get(), 0.7F, 1.5F);
                }));
        t.clips(ModCrawlers.CHORUS_CRAWLER.get(), "fence_win", "fence_lose");

        rasp(t);

        Pastime[] house = {
                new Pastime("edge_rock", 130, straight(Spot.edge(6, 2, 0.1))).weight(2).when(CrawlerPastimes::home).act((m, at, n) -> {
                    if (n == 27) dust(m, 0.4, 7);
                    if (n == 27 || n == 41 || n == 53) clack(m, 0.7F, 0.8F);
                    if (n == 93 || n == 97 || n == 101) clack(m, 0.4F, 1.1F);
                }),
                new Pastime("stone_heave", 144, boulder(7, 1.0)).weight(1.5).when(CrawlerPastimes::home).act((m, at, n) -> {
                    if (n == 30 || n == 47 || n == 66) dust(m, 0.85, n == 66 ? 8 : 4);
                    if (n == 73) {
                        dust(m, 0, 7);
                        clack(m, 0.9F, 0.7F);
                    }
                    if (n == 103) clack(m, 0.4F, 1.4F);
                }),
                new Pastime("moss_roof", 146, open(1, CrawlerPastimes::moss)).weight(1.5).when(CrawlerPastimes::home).act((m, at, n) -> {
                    if (n == 27 || n == 76) dust(m, 0.75, 3);
                    if (n == 45 || n == 51 || n == 56 || n == 95 || n == 100) { // what it has in its claw comes to lie, or doesn't
                        bits(m, back(m, -0.25, 0.85), 2);
                        clack(m, 0.25F, 1.3F);
                    }
                }),
                new Pastime("house_sweep", 142, open(1, s -> true)).when(CrawlerPastimes::home).act((m, at, n) -> {
                    if (n == 5) clack(m, 0.7F, 0.8F);
                    if (n == 43 || n == 53 || n == 63 || n == 70 || n == 77) {
                        fling(m, 0.35, 0.16);
                        clack(m, 0.3F, 1.4F);
                    }
                    if (n == 127) clack(m, 0.7F, 0.9F);
                }),
                new Pastime("house_air", 138, open(1, s -> true)).when(CrawlerPastimes::home).act((m, at, n) -> {
                    if (n > 30 && n < 66 && n % 7 == 0) bits(m, back(m, -0.1, 0.25), 2);
                    if (n == 99) {
                        dust(m, 0, 9);
                        clack(m, 1.0F, 0.65F);
                    }
                }),
                new Pastime("claw_polish", 138, Spot.here()).when(CrawlerPastimes::home).act((m, at, n) -> {
                    if ((n > 12 && n < 40 || n > 50 && n < 74) && n % 8 == 0) clack(m, 0.2F, 1.7F);
                    if (n == 115) call(m, m.getType() == ModVariants.EGGSHELL_KNUCKLEBONE.get() ? ModSounds.EGGSHELL_KNUCKLEBONE_CLACK.get() : ModSounds.KNUCKLEBONE_CLACK.get(), 0.35F, 1.1F);
                })};
        t.pastimes(ModBoneShoals.KNUCKLEBONE.get(), house);
        t.pastimes(ModVariants.EGGSHELL_KNUCKLEBONE.get(), house);
        t.clips(ModBoneShoals.KNUCKLEBONE.get(), "tug_first", "tug_other");
    }

    /** A Rasp lies on any face of a block and never walks: what it does, it does where it is, or a run away ({@link Rasp#run}). */
    private static void rasp(Antics.Table t) {
        Predicate<Mob> lies = m -> m instanceof Rasp r && r.atLeisure(), up = m -> lies.test(m) && ((Rasp) m).face() == Direction.UP;
        t.pastimes(ModMoult.RASP.get(),
                new Pastime("edge_lie", 160, CrawlerPastimes::brink).weight(2).when(up).moving((m, at, n) -> {
                    Rasp r = (Rasp) m;
                    double far = at.look().subtract(at.stand()).horizontalDistance();
                    int there = (int) Math.ceil(far / Math.max(0.01, RaspConfig.crawl())) + 4;
                    if (n == 0) {
                        r.hold(there + 126);
                        r.run(at.look().subtract(at.stand()), far);
                    }
                    if (n == there) Antics.play(r, "edge_lie", 124);
                    if (n == there + 56) dust(m, 0.35, 4);
                }),
                still("slough_scratch", 142, lies, (m, n) -> {
                    if (n == 24 || n == 38 || n == 60 || n == 66) flake(m, 0.35, 2);
                    if (n == 100) flake(m, 0.45, 4);
                }),
                still("mote_snap", 98, lies, (m, n) -> {
                    if (n > 3 && n < 47 && m.level() instanceof ServerLevel l) { // the mote: past its nose, up, over, and away
                        Rasp r = (Rasp) m;
                        Vec3 up_ = Vec3.atLowerCornerOf(r.face().getNormal()), a = r.facing(), side = a.cross(up_);
                        double u = (n - 4) / 42.0;
                        Vec3 p = r.belly().add(a.scale(0.95 - 0.1 * u)).add(up_.scale(0.3 + 0.35 * u + 0.05 * Math.sin(n * 0.7))).add(side.scale(-0.55 + 1.0 * u));
                        l.sendParticles(ModWeather.VOID_SPARK.get(), p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }),
                still("tail_own", 130, lies, (m, n) -> {}),
                still("stone_taste", 118, lies, (m, n) -> {}).weight(1.5),
                still("fan_air", 118, m -> lies.test(m) && m.level().canSeeSky(m.blockPosition()), (m, n) -> {
                    if (n > 38 && n < 82 && n % 5 == 0 && m.level() instanceof ServerLevel l) l.sendParticles(ModWeather.WIND_DUST.get(), m.getX(), m.getY() + 0.3, m.getZ(), 1, 0.4, 0.2, 0.4, 0.02);
                }));
        t.clips(ModMoult.RASP.get(), "nod_first", "nod_after");
    }

    private interface Then {
        void tick(Mob m, int n);
    }

    private static Pastime still(String clip, int ticks, Predicate<Mob> when, Then then) {
        Spot here = m -> new Spot.Place(m.position(), ((Rasp) m).belly().add(((Rasp) m).facing().scale(3)), null, null);
        return new Pastime(clip, ticks, here).when(when).moving((m, at, n) -> {
            if (n == 0) ((Rasp) m).hold(ticks);
            then.tick(m, n);
        });
    }

    // ---- places ----

    /** The brink straight ahead of a Rasp, beside it or behind it, a few blocks off at most: {@code look} is where its belly comes to lie, its chin over it. */
    @Nullable
    private static Spot.Place brink(Mob me) {
        Level level = me.level();
        BlockPos from = BlockPos.containing(((Rasp) me).belly().add(0, 0.3, 0));
        for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(me.getRandom()))
            for (int i = 1; i <= 5; i++) {
                BlockPos p = from.relative(d, i);
                if (!level.isLoaded(p) || Spot.solid(level, p)) break;
                if (Spot.solid(level, p.below())) continue;
                if (Spot.solid(level, p.below(2)) || Spot.solid(level, p.below(3))) break;
                Vec3 way = Vec3.atLowerCornerOf(d.getNormal()), edge = Vec3.atCenterOf(p).subtract(way.scale(0.5));
                double far = edge.subtract(me.position()).dot(way) - 0.36;
                if (far < 0.05) break;
                return new Spot.Place(me.position(), me.position().add(way.scale(far)), p, null);
            }
        return null;
    }

    /** Open ground that is {@code what}: {@code room} blocks of it before and behind. */
    private static Spot open(int room, Predicate<BlockState> what) {
        return me -> {
            Level level = me.level();
            RandomSource r = me.getRandom();
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos at = i == 0 ? me.blockPosition() : near(me, i < 8 ? 2 : 5);
                if (at == null || Spot.floor(level, at, 0) == null || !what.test(level.getBlockState(at.below())) && !what.test(level.getBlockState(at))) continue;
                Direction d = i == 0 ? Direction.fromYRot(me.yBodyRot) : Direction.Plane.HORIZONTAL.getRandomDirection(r);
                boolean ok = true;
                for (int k = 1; k <= room && ok; k++) ok = Spot.floor(level, at.relative(d, k), 0) != null && Spot.floor(level, at.relative(d, -k), 0) != null;
                if (!ok) continue;
                Vec3 mid = i == 0 ? me.position() : Vec3.atBottomCenterOf(at);
                Vec3 to = me.position().subtract(mid).multiply(1, 0, 1);
                if (to.lengthSqr() > 1) mid = mid.add(to.normalize().scale(0.35)); // its near side: a small one's path ends more than a block short of the middle
                return new Spot.Place(mid, mid.add(Vec3.atLowerCornerOf(d.getNormal()).scale(3)), at.below(), null);
            }
            return null;
        };
    }

    /** What the young do, and a grown one that forgets itself. */
    private static Spot young(Predicate<Mob> small, Spot spot) {
        return me -> small.test(me) || me.getRandom().nextInt(10) == 0 ? spot.find(me) : null;
    }

    /** A brink with ground on both sides and behind (one as wide as these finds no way to a corner, nor from there) and nothing before it. */
    private static Spot straight(Spot edge) {
        return me -> {
            for (int i = 0; i < 4; i++) {
                if (!(edge.find(me) instanceof Spot.Place p) || p.block() == null) continue;
                BlockPos at = BlockPos.containing(p.stand());
                Direction out = Direction.getNearest(p.block().getX() - at.getX(), 0, p.block().getZ() - at.getZ());
                boolean ok = !lit(me, at) && !Spot.solid(me.level(), at.relative(out, 2)) && !Spot.solid(me.level(), at.relative(out, 3));
                for (int s = -1; s <= 1 && ok; s++) for (int in = 0; in < 2 && ok; in++) ok = Spot.floor(me.level(), at.relative(out, -in).relative(out.getClockWise(), s), 0) != null;
                if (ok) return p;
            }
            return null;
        };
    }

    /** The place of {@code wall}, where that goes up four blocks and it has room before it to climb them. */
    private static Spot tall(Spot wall) {
        return me -> {
            for (int i = 0; i < 4; i++) {
                if (!(wall.find(me) instanceof Spot.Place p) || p.block() == null) return null;
                BlockPos foot = BlockPos.containing(p.stand());
                boolean ok = full(me.level(), p.block());
                for (int k = 1; k < 4 && ok; k++) ok = full(me.level(), p.block().above(k)) && me.level().getBlockState(foot.above(k)).isAir();
                if (ok) return p;
            }
            return null;
        };
    }

    /** Too bright there for one that shuns light: it would turn round before it got there. */
    private static boolean lit(Mob me, BlockPos at) {
        return me instanceof SeamCrawler c && c.isBright(at) && !c.isBright(c.blockPosition());
    }

    private static boolean full(Level level, BlockPos p) {
        return level.getBlockState(p).isCollisionShapeFullBlock(level, p);
    }

    /** A place at {@code wall} with level ground beside it and behind it: not squeezed in behind a boulder. */
    private static Spot roomy(Spot wall) {
        return me -> {
            for (int i = 0; i < 4; i++) {
                if (!(wall.find(me) instanceof Spot.Place p) || p.block() == null) return null;
                BlockPos at = BlockPos.containing(p.stand());
                Direction in = Direction.getNearest(p.block().getX() - at.getX(), 0, p.block().getZ() - at.getZ());
                boolean ok = !lit(me, at);
                for (int s = -1; s <= 1 && ok; s++) for (int b = 0; b < 2 && ok; b++) ok = Spot.floor(me.level(), at.relative(in, -b).relative(in.getClockWise(), s), 0) != null;
                if (ok) return p;
            }
            return null;
        };
    }

    /** At the foot of a wall or a single block, {@code off} blocks from its face. */
    private static Spot foot(int reach, double off) {
        return Spot.or(roomy(Spot.wall(reach, off)), boulder(reach, off));
    }

    /** Before a block that lies there by itself, {@code off} blocks from its face. */
    private static Spot boulder(int reach, double off) {
        return me -> {
            Level level = me.level();
            for (int i = 0; i < Spot.TRIES; i++) {
                BlockPos at = near(me, reach);
                if (at == null) continue;
                for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(me.getRandom())) {
                    BlockPos b = at.relative(d);
                    if (!level.getBlockState(b).isCollisionShapeFullBlock(level, b) || Spot.solid(level, b.above())) continue;
                    Vec3 way = Vec3.atLowerCornerOf(d.getNormal());
                    if (Spot.floor(level, at.relative(d, -1), 0) == null) continue; // room for its house
                    return new Spot.Place(Vec3.atBottomCenterOf(at).add(way.scale(0.5 - off)), Vec3.atCenterOf(b), b, null);
                }
            }
            return null;
        };
    }

    /** By a wall, but along it: that is on its left. */
    private static Spot along(Spot wall) {
        return me -> {
            if (!(wall.find(me) instanceof Spot.Place p) || p.block() == null) return null;
            Vec3 in = Vec3.atBottomCenterOf(p.block()).subtract(p.stand()).multiply(1, 0, 1).normalize();
            in = Vec3.atLowerCornerOf(Direction.getNearest(in.x, 0, in.z).getNormal());
            return new Spot.Place(p.stand(), p.stand().add(-in.z * 3, 0.3, in.x * 3), p.block(), null);
        };
    }

    /** The same place, its back to it. */
    private static Spot behind(Spot spot) {
        return me -> {
            if (!(spot.find(me) instanceof Spot.Place p)) return null;
            Vec3 off = p.stand().subtract(p.look()).multiply(1, 0, 1).normalize();
            return new Spot.Place(p.stand(), p.stand().add(off.scale(3)).add(0, 0.3, 0), p.block(), null);
        };
    }

    @Nullable
    private static BlockPos near(Mob me, int reach) {
        RandomSource r = me.getRandom();
        return Spot.floor(me.level(), me.blockPosition().offset(r.nextInt(2 * reach + 1) - reach, 0, r.nextInt(2 * reach + 1) - reach), 1);
    }

    private static boolean moss(BlockState s) {
        return s.is(ModBloom.BREATH_MOSS.get()) || s.is(ModGround.BREATH_MOSS_CARPET.get()) || s.is(ModFen.ASHEN_MOSS.get()) || s.is(Blocks.MOSS_BLOCK);
    }

    private static boolean crystal(BlockState s) {
        return s.is(ModShelf.SHELF_CRYSTAL_CLUSTER.get()) || s.is(ModShelf.LARGE_SHELF_CRYSTAL_BUD.get()) || s.is(ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get()) || s.is(ModShelf.SHELF_CRYSTAL.get())
                || s.is(Blocks.AMETHYST_CLUSTER) || s.is(Blocks.LARGE_AMETHYST_BUD) || s.is(Blocks.MEDIUM_AMETHYST_BUD) || s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST);
    }

    /** Out of its door, and nobody it has business with. */
    private static boolean home(Mob m) {
        return m.onGround() && m instanceof Knucklebone k && k.free() && !k.company().busy();
    }

    // ---- what goes with the clips ----

    /** Up the wall it stands at from tick {@code a} to {@code b}, held there, and down again from {@code c} to {@code d}. */
    private static void wall(SeamCrawler m, int n, int a, int b, int c, int d, double speed) {
        if (n < a || n >= d) return;
        m.holdWall(3, n < b ? speed : n < c ? 0 : -speed * (b - a) / (d - c));
    }

    private static float voice(Mob m) {
        return m.isBaby() ? 1.5F : 1;
    }

    private static void call(Mob m, SoundEvent s, float volume, float pitch) {
        m.playSound(s, volume, pitch);
    }

    /** Bone on the ground: a Knucklebone's, or that of its kin. */
    private static void clack(Mob m, float volume, float pitch) {
        call(m, m.getType() == ModVariants.EGGSHELL_KNUCKLEBONE.get() ? ModSounds.EGGSHELL_KNUCKLEBONE_STEP.get() : ModSounds.KNUCKLEBONE_STEP.get(), volume, pitch);
    }

    /** {@code by} blocks behind the middle of it, {@code high} over its feet. */
    private static Vec3 back(Mob m, double by, double high) {
        return m.position().subtract(Vec3.directionFromRotation(0, m.yBodyRot).scale(by)).add(0, high, 0);
    }

    /** Bits of what it stands on, {@code n} of them, {@code ahead} blocks before its middle. */
    private static void dust(Mob m, double ahead, int n) {
        Vec3 at = back(m, -ahead, 0.08);
        double wide = 0.12 + m.getBbWidth() * 0.15;
        if (m.level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, m.getBlockStateOn()), at.x, at.y, at.z, n, wide, 0.03, wide, 0.06);
    }

    /** The same, all along under it. */
    private static void under(Mob m, int n) {
        if (m.level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, m.getBlockStateOn()), m.getX(), m.getY() + 0.08, m.getZ(), n, 0.3, 0.04, 0.3, 0.05);
    }

    private static void bits(Mob m, Vec3 at, int n) {
        if (m.level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, m.getBlockStateOn()), at.x, at.y, at.z, n, 0.12, 0.05, 0.12, 0.03);
    }

    /** A handful of the ground thrown along the way it faces at {@code speed} (less than 0: behind it). */
    private static void fling(Mob m, double ahead, double speed) {
        Vec3 way = Vec3.directionFromRotation(0, m.yBodyRot), at = back(m, -ahead, 0.12);
        if (m.level() instanceof ServerLevel l) for (int i = 0; i < 4; i++) {
            double x = 0.05 * (m.getRandom().nextDouble() - 0.5), z = 0.05 * (m.getRandom().nextDouble() - 0.5);
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, m.getBlockStateOn()), at.x, at.y, at.z, 0, way.x * speed + x, 0.12, way.z * speed + z, 1);
        }
    }

    /** Bits of the wall that is on its left. */
    private static void side(Mob m, Spot.Place at, int n) {
        if (at.block() == null || !(m.level() instanceof ServerLevel l)) return;
        Vec3 left = Vec3.directionFromRotation(0, m.yBodyRot - 90), v = m.position().add(left.scale(0.62));
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(at.block())), v.x, v.y + 0.45, v.z, n, 0.12, 0.12, 0.12, 0.02);
    }

    /** A little light off crystal, and no sound. */
    private static void glint(Mob m, Vec3 at, int n) {
        if (m.level() instanceof ServerLevel l) l.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, n, 0.2, 0.2, 0.2, 0.01);
    }

    /** Old skin off a Rasp, before its shoulder. */
    private static void flake(Mob m, double ahead, int n) {
        Rasp r = (Rasp) m;
        Vec3 at = r.belly().add(r.facing().scale(ahead)).add(Vec3.atLowerCornerOf(r.face().getNormal()).scale(0.15));
        if (m.level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), at.x, at.y, at.z, n, 0.08, 0.05, 0.08, 0.02);
    }
}
