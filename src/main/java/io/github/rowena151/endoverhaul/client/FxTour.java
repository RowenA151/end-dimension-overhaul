package io.github.rowena151.endoverhaul.client;

import com.mojang.authlib.GameProfile;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.fx.Stir;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Tour stops for judging effects as a fighter sees them: the End's own light (no night vision), eye height, real fight
 * distance. {@code fx-atk[-name]}: each dragon attack on a big End Stone stage, stopped with {@code tick freeze} late in
 * its warning and again as it strikes, each seen from the ground beside it and from a little way up. {@code fx-far}: the
 * dragon's body against the sky, the land and the void at 40, 80 and 120 blocks. {@code fx-mob[-name]}: the
 * creatures' attacks, as the wind-up starts, just before the hit and at the hit. {@code fx-glow}: the void's blocks and bursts.
 * {@code fx-tr}: what the films show round dragons, End Crystals and creatures that go ({@link DragonShade}, {@link CrystalHalo}, {@link PartingView}).
 * {@code fx-ray[-name]}: every beam, breath, chain and wave ({@link RayView}, the Crawler's {@code ChainShot}) a few ticks after it is let go,
 * from beside it, from behind who sends it, and from whoever it is meant for.
 * {@code fx-air}: what creatures do to the world round them ({@link CreatureAir}), and the light over a well that answers.
 */
final class FxTour {
    private FxTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final int X = 2600, Y = 110, Z = -2600, R = 34;
    private static final Vec3 SPOT = new Vec3(X + 0.5, Y + 1, Z + 0.5);

    private static MinecraftServer server;
    private static ServerPlayer fake;
    private static volatile int freezeIn = -1;
    private static boolean listening;
    /** The creature on stage ({@code fx-mob}), the ticks it has been winding up or striking, and the one to stop at. */
    private static Mob actor;
    private static int wound, stopAt;
    /** Done every tick until the stop. */
    @org.jetbrains.annotations.Nullable private static volatile Runnable each;
    @org.jetbrains.annotations.Nullable private static volatile ClusterDragon placing;

    /** An attack, where its dragon starts (from the spot), and the ticks after its start it is stopped at: warning, strike. */
    private record Shot(Attack attack, Vec3 from, int warn, int strike) {}

    private static final List<Shot> SHOTS = List.of(
            new Shot(Attack.STORM_CALL, new Vec3(0, 14, 20), 30, 42),
            new Shot(Attack.BREATH_SWEEP, new Vec3(0, 12, 14), 22, 50),
            new Shot(Attack.TALON_RAKE, new Vec3(0, 12, 22), 22, 46),
            new Shot(Attack.LANE_CHARGE, new Vec3(0, 10, 26), 22, 40),
            new Shot(Attack.DOWNDRAFT, new Vec3(0, 12, 6), 18, 26),
            new Shot(Attack.STARFALL_DIVE, new Vec3(0, 26, 6), 30, 62),
            new Shot(Attack.STARFALL_DIVE, new Vec3(0, 26, 6), 65, 69),
            new Shot(Attack.ABYSS_BARRAGE, new Vec3(0, 24, 6), 34, 48),
            new Shot(Attack.SPIRAL_BREATH, new Vec3(0, 14, 8), 30, 70));

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        if (!listening) {
            listening = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> {
                swimOn();
                if (actor != null && actor.isAlive() && fake != null) {
                    if (actor.getTarget() != fake) actor.setTarget(fake);
                    if ((WindUp.of(actor) || actor instanceof io.github.rowena151.endoverhaul.custodian.Custodian c && (c.isSwinging() || wound > 0)) && ++wound == stopAt) {
                        EndOverhaul.LOGGER.info("TOUR fx {} stopped {} ticks into its attack", actor.getType(), wound);
                        e.getServer().tickRateManager().setFrozen(true);
                        actor = null;
                    }
                }
                if (placing != null && !placing.attacks().begun() && placing.isAlive()) return; // it is still flying to its place
                placing = null;
                if (each != null) each.run();
                if (freezeIn > 0 && --freezeIn == 0) {
                    each = null;
                    e.getServer().tickRateManager().setFrozen(true);
                    freezeIn = -1;
                }
            });
        }
        sink.add("fx-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect clear @s", END + "tp @s " + X + " " + (Y + 12) + " " + (Z - 24) + " 0 20"), 240, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = true));
        sink.add("fx-stage", List.of(), 60, FxTour::stage);
        if (onlys.stream().anyMatch(o -> "fx-atk".startsWith(o) || o.startsWith("fx-atk"))) attacks(onlys, sink);
        if (onlys.stream().anyMatch(o -> "fx-mob".startsWith(o) || o.startsWith("fx-mob"))) mobs(onlys, sink);
        if (onlys.stream().anyMatch(o -> "fx-ray".startsWith(o) || o.startsWith("fx-ray"))) rays(onlys, sink);
        if (onlys.stream().anyMatch("fx-far"::startsWith)) far(sink);
        if (onlys.stream().anyMatch("fx-glow"::startsWith)) glows(sink);
        if (onlys.stream().anyMatch("fx-air"::startsWith)) air(sink);
        if (onlys.stream().anyMatch(o -> "fx-tr".startsWith(o) || o.startsWith("fx-tr"))) films(sink);
        sink.add("fx-done", List.of("tick unfreeze", END + "kill @e[tag=fx]"), 5, null);
    }

    private static ServerLevel end() {
        return server.getLevel(Level.END);
    }

    private static void stage() {
        BlockState stone = Blocks.END_STONE.defaultBlockState(), dark = Blocks.OBSIDIAN.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(X - R, Y, Z - R, X + R, Y, Z + R))
            // one corner of it dark ground, and a few steps: marks must read on both and follow the land
            end().setBlock(p, p.getX() > X + 6 && p.getZ() > Z + 6 ? dark : stone, 2);
        // what an earlier run on this world left standing
        for (BlockPos p : BlockPos.betweenClosed(X - R, Y + 1, Z - R, X + R, Y + 21, Z + R)) if (!end().isEmptyBlock(p)) end().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos p : BlockPos.betweenClosed(X - 9, Y + 1, Z + 3, X - 6, Y + 1, Z + 9)) end().setBlock(p, stone, 2);
    }

    private static void attacks(List<String> onlys, VisualPassTour.Sink sink) {
        for (Shot s : SHOTS) {
            String n = "fx-atk-" + s.attack().name().toLowerCase(Locale.ROOT).replace('_', '-');
            if (onlys.stream().noneMatch(o -> n.startsWith(o) || o.startsWith(n))) continue;
            for (int k = 0; k < 2; k++) {
                int stop = k == 0 ? s.warn() : s.strike();
                String f = n + (k == 0 ? "-warn" : "-hit");
                sink.add(f + "-set", List.of("tick unfreeze"), 20, () -> {
                    see(SPOT.add(-15, 1.62, -9), SPOT.add(0, 3, 0));
                    cast(s);
                });
                sink.add(f + "-run", List.of(), stop + 60, () -> {
                    ClusterDragon d = dragon();
                    if (d == null) return;
                    freezeIn = stop;
                    EndOverhaul.LOGGER.info("TOUR fx {} started {}", s.attack(), d.attacks().startForTests(end(), s.attack(), fake));
                    if (s.attack() != Attack.LANE_CHARGE) placing = d; // vanilla's charge never flies into place
                });
                sink.add(f + "-eye", List.of(), 12, () -> see(SPOT.add(-15, 1.62, -9), SPOT.add(0, 3, 0)));
                sink.add(f + "-up", List.of(), 12, () -> see(SPOT.add(-24, 15, -20), SPOT.add(0, 1, 0)));
            }
        }
        if (onlys.stream().anyMatch(o -> "fx-atk-tower-sweep".startsWith(o) || o.startsWith("fx-atk-tower"))) towerSweep(sink);
        if (onlys.stream().anyMatch(o -> "fx-atk-thrash".startsWith(o) || o.startsWith("fx-atk-thrash"))) thrash(sink);
        if (onlys.stream().anyMatch(o -> "fx-atk-last-breath".startsWith(o) || o.startsWith("fx-atk-last"))) lastBreath(sink);
        sink.add("fx-atk-end", List.of("tick unfreeze", END + "kill @e[tag=fx]"), 5, null);
    }

    /** Tower Sweep at a climber 7 blocks up a tower: from the land, from the climber's place and from under it. */
    private static void towerSweep(VisualPassTour.Sink sink) {
        BlockPos foot = BlockPos.containing(SPOT);
        for (int stop : new int[] {25, 41}) {
            String n = "fx-atk-tower-sweep-" + stop;
            sink.add(n + "-set", List.of("tick unfreeze"), 30, () -> {
                cast(new Shot(Attack.TOWER_SWEEP, new Vec3(0, 14, 16), stop, stop));
                for (BlockPos p : BlockPos.betweenClosed(foot.offset(-1, 0, -1), foot.offset(1, 19, 1))) end().setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 2);
                end().setBlock(foot.offset(-2, 6, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
                var c = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(end(), SPOT.x, SPOT.y + 20, SPOT.z);
                c.addTag("fx");
                end().addFreshEntity(c);
                for (Entity e : end().getAllEntities()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand && e.getTags().contains("fx")) e.moveTo(SPOT.x - 2, SPOT.y + 7, SPOT.z);
                fake.moveTo(SPOT.x - 2, SPOT.y + 7, SPOT.z, 90, 0);
                see(SPOT.add(-15, 1.62, -9), SPOT.add(0, 7, 0));
            });
            sink.add(n + "-run", List.of(), stop + 8, () -> {
                ClusterDragon d = dragon();
                if (d == null) return;
                freezeIn = stop;
                EndOverhaul.LOGGER.info("TOUR fx tower sweep started {}", d.attacks().startForTests(end(), Attack.TOWER_SWEEP, fake));
                placing = d;
            });
            sink.add(n + "-eye", List.of(), 12, null);
            sink.add(n + "-climber", List.of(), 12, () -> see(SPOT.add(-2, 8.62, -0.6), SPOT.add(-9, 8, -6)));
            sink.add(n + "-under", List.of(), 12, () -> see(SPOT.add(-3, 1.62, -3), SPOT.add(-1, 8, 0)));
        }
        sink.add("fx-atk-tower-clear", List.of("tick unfreeze"), 5, FxTour::stage);
    }

    /** Held by an anchor's chain, a moment before its first thrash: from the land and level with it. */
    private static void thrash(VisualPassTour.Sink sink) {
        int stop = io.github.rowena151.endoverhaul.config.DragonAttackConfig.TH_COIL.i() + io.github.rowena151.endoverhaul.config.DragonAttackConfig.TH_EVERY.i() - 3;
        sink.add("fx-atk-thrash-set", List.of("tick unfreeze"), 30, () -> cast(new Shot(Attack.STORM_CALL, new Vec3(0, 14, 6), stop, stop)));
        sink.add("fx-atk-thrash-run", List.of(), stop + 8, () -> {
            ClusterDragon d = dragon();
            if (d == null) return;
            freezeIn = stop;
            d.bindTo(BlockPos.containing(SPOT), 100);
        });
        sink.add("fx-atk-thrash-eye", List.of(), 12, () -> {
            ClusterDragon d = dragon();
            if (d != null) see(SPOT.add(-15, 1.62, -9), d.position());
        });
        sink.add("fx-atk-thrash-level", List.of(), 12, () -> {
            ClusterDragon d = dragon();
            if (d != null) see(d.position().add(-16, 3, -10), d.position());
        });
    }

    /** Last Breath's inhale, staged at the camera itself (the attack picks only real players): what the one it aims at sees. */
    private static void lastBreath(VisualPassTour.Sink sink) {
        double up = io.github.rowena151.endoverhaul.config.DragonAttackConfig.LB_HEIGHT.get();
        for (int stop : new int[] {20, 70}) {
            String n = "fx-atk-last-breath-" + stop;
            sink.add(n + "-set", List.of("tick unfreeze", END + "summon endoverhaul:cluster_dragon " + (SPOT.x) + " " + (SPOT.y + up) + " " + SPOT.z + " {NoAI:1b,Tags:[\"fx\"]}"), 60, () -> {
                clear();
                see(SPOT.add(-18, 1.62, -18), SPOT.add(0, up * 0.75, 0));
            });
            sink.add(n + "-run", List.of(), stop + 8, () -> {
                ClusterDragon d = dragon();
                if (d == null) return;
                freezeIn = stop;
                each = () -> {
                    ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                    Vec3 mouth = d.position().add(0, 2, -6);
                    Stir.inhale(end(), mouth, 14, 2.0, mouth);
                    Stir.inhale(end(), p.position().add(0, 1.3, 0), 1.0, 1.5, mouth);
                };
            });
            sink.add(n + "-eye", List.of(), 12, null);
        }
    }

    /** A creature, where it starts (from its target) and the ticks into its attack it is stopped at. */
    private record Mobbed(String id, Vec3 from, int early, int late, int hit) {}

    private static void mobs(List<String> onlys, VisualPassTour.Sink sink) {
        for (Mobbed m : List.of(new Mobbed("peeled", new Vec3(0, 0, 3.2), 4, 16, 27), new Mobbed("seam_crawler", new Vec3(0, 0, 4.5), 10, 16, 24),
                new Mobbed("shellless_shulker", new Vec3(0, 0, 3.5), 8, 13, 20), new Mobbed("tear_cube", new Vec3(0, 0, 5), 15, 24, 34),
                new Mobbed("wyrm", new Vec3(0, 4, 6), 13, 18, 23), new Mobbed("custodian", new Vec3(0, 0, 2.6), 10, 15, 21))) {
            String n = "fx-mob-" + m.id().replace('_', '-');
            if (onlys.stream().noneMatch(o -> n.startsWith(o) || o.startsWith(n))) continue;
            int[] stops = {m.early(), m.late(), m.hit()};
            for (int k = 0; k < 3; k++) {
                int stop = stops[k];
                String f = n + "-" + new String[] {"early", "late", "hit"}[k];
                sink.add(f + "-set", List.of("tick unfreeze", "difficulty normal"), 160, () -> {
                    clear();
                    target();
                    Mob mob = (Mob) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(m.id())).create(end());
                    if (mob instanceof net.minecraft.world.entity.monster.Slime cube) cube.setSize(4, true);
                    mob.addTag("fx");
                    mob.setPersistenceRequired();
                    Vec3 at = SPOT.add(m.from());
                    mob.moveTo(at.x, at.y, at.z, 180, 0);
                    end().addFreshEntity(mob);
                    mob.hurt(mob.damageSources().playerAttack(fake), 0.5F);
                    wound = 0;
                    stopAt = stop;
                    actor = mob;
                    see(SPOT.add(-4, 1.62, -2.5), SPOT.add(0, 0.6, 1.5));
                });
                sink.add(f + "-eye", List.of(), 12, null);
                sink.add(f + "-up", List.of(), 12, () -> see(SPOT.add(-4, 4, -3.5), SPOT.add(0, 0, 1.5)));
            }
        }
        if (onlys.stream().anyMatch(o -> "fx-mob-aberrant".startsWith(o) || o.startsWith("fx-mob-aberrant"))) for (int stop : new int[] {6, 16}) {
            String n = "fx-mob-aberrant-" + stop; // its blink, started by hand: it waits long before its first
            sink.add(n + "-set", List.of("tick unfreeze", "difficulty normal"), 40, () -> {
                clear();
                target();
                var a = (io.github.rowena151.endoverhaul.aberrant.Aberrant) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id("aberrant_enderman")).create(end());
                a.addTag("fx");
                a.setPersistenceRequired();
                a.moveTo(SPOT.x, SPOT.y, SPOT.z + 7, 180, 0);
                end().addFreshEntity(a);
                see(SPOT.add(-5, 1.62, -4), SPOT.add(0, 0.8, 1.5));
            });
            sink.add(n + "-run", List.of(), stop + 8, () -> {
                for (Entity e : end().getAllEntities())
                    if (e instanceof io.github.rowena151.endoverhaul.aberrant.Aberrant a && a.getTags().contains("fx")) EndOverhaul.LOGGER.info("TOUR fx aberrant blink {}", a.beginBlink(fake));
                freezeIn = stop;
            });
            sink.add(n + "-eye", List.of(), 12, null);
            sink.add(n + "-up", List.of(), 12, () -> see(SPOT.add(-5, 5, -5), SPOT.add(0, 0, 0)));
        }
        sink.add("fx-mob-end", List.of("tick unfreeze", END + "kill @e[tag=fx]"), 5, () -> actor = null);
    }

    /** One attack that is a beam, a chain or a wave: how to set it up, how to let it go, and the ticks after that it is stopped at. */
    private record Let(String name, Runnable set, Runnable go, int stop, Vec3 eye, Vec3 at) {}

    private static <T extends Mob> T stand(String id, Vec3 from, Vec3 toward) {
        @SuppressWarnings("unchecked") T mob = (T) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id)).create(end());
        mob.addTag("fx");
        mob.setPersistenceRequired();
        mob.setNoAi(true);
        Vec3 at = SPOT.add(from), l = toward.subtract(from);
        float yaw = (float) (Math.toDegrees(Math.atan2(l.z, l.x)) - 90);
        mob.moveTo(at.x, at.y, at.z, yaw, 0);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        end().addFreshEntity(mob);
        actorOf = mob;
        return mob;
    }

    private static Mob actorOf;

    private static void glare(net.minecraft.world.entity.LivingEntity aim, boolean keeper) {
        var by = (io.github.rowena151.endoverhaul.fx.Ray.Source) actorOf;
        var hit = io.github.rowena151.endoverhaul.fx.Glare.fire(end(), actorOf, by.raySource(1), aim, 24, 0,
                (keeper ? io.github.rowena151.endoverhaul.config.LookConfig.RAY_KEEPER : io.github.rowena151.endoverhaul.config.LookConfig.RAY_SHELLWARD).f());
        EndOverhaul.LOGGER.info("TOUR fx glare struck {}", hit);
    }

    private static void rays(List<String> onlys, VisualPassTour.Sink sink) {
        Vec3 none = Vec3.ZERO, ward = new Vec3(1, 0, 13), beside = new Vec3(-6, 1.62, 3), mid = new Vec3(0, 1, 6);
        Runnable pillar = () -> {
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(SPOT.add(-1, 0, 4)), BlockPos.containing(SPOT.add(1, 3, 4)))) end().setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 2);
        };
        Runnable shellward = () -> ((io.github.rowena151.endoverhaul.entity.Shellward) FxTour.<Mob>stand("shellward", ward, none)).holdOpen(400);
        java.util.function.Supplier<ServerPlayer> me = () -> server.getPlayerList().getPlayers().get(0);
        Runnable crowd = () -> FxTour.<Mob>stand("peeled", new Vec3(0.5, 0, 6), ward);
        Runnable cast = () -> cast(new Shot(Attack.SPIRAL_BREATH, new Vec3(0, 14, 0), 1, 1));
        List<Let> all = List.of(
                new Let("shellward", shellward, () -> glare(fake, false), 4, beside, mid),
                new Let("shellward-thin", shellward, () -> glare(fake, false), 13, beside, mid),
                new Let("shellward-behind", shellward, () -> glare(fake, false), 4, new Vec3(3, 1.9, 17), none.add(0, 1, 0)),
                new Let("shellward-cover", () -> {
                    pillar.run();
                    shellward.run();
                }, () -> glare(fake, false), 4, new Vec3(-3, 1.62, 0.5), new Vec3(0, 1.4, 8)),
                new Let("shellward-first", () -> {
                    crowd.run();
                    shellward.run();
                }, () -> glare(fake, false), 4, beside, mid),
                new Let("shellward-me", shellward, () -> glare(me.get(), false), 4, new Vec3(0, 1.62, 0), new Vec3(1, 1.1, 13)),
                new Let("shellward-unseen", shellward, () -> glare(fake, false), 4, new Vec3(3, 1.62, 6), new Vec3(-1, 1, -3)),
                new Let("shellward-pillar", () -> {
                    pillar.run();
                    shellward.run();
                }, () -> glare(fake, false), 4, new Vec3(-6, 1.62, 9), new Vec3(0, 1.4, 6)),
                new Let("keeper", () -> stand("threshold_keeper", ward, none), () -> glare(fake, true), 4, beside, mid),
                new Let("keeper-me", () -> stand("threshold_keeper", ward, none), () -> glare(me.get(), true), 4, new Vec3(0, 1.62, 0), new Vec3(1, 2.2, 13)),
                new Let("keeper-cover", () -> {
                    pillar.run();
                    stand("threshold_keeper", ward, none);
                }, () -> glare(fake, true), 4, new Vec3(-3, 1.62, 0.5), new Vec3(0, 1.6, 8)),
                new Let("gust", () -> {}, () -> io.github.rowena151.endoverhaul.dungeon.DungeonHazards.fire(end(), new io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Beam(SPOT.add(-14, 0, 4), SPOT.add(14, 0, 4), 0), List.of()), 2,
                        new Vec3(-7, 1.62, -6), new Vec3(1, 1, 4)),
                new Let("gust-thin", () -> {}, () -> io.github.rowena151.endoverhaul.dungeon.DungeonHazards.fire(end(), new io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Beam(SPOT.add(-14, 0, 4), SPOT.add(14, 0, 4), 0), List.of()), 8,
                        new Vec3(-7, 1.62, -6), new Vec3(1, 1, 4)),
                new Let("gust-in", () -> {}, () -> io.github.rowena151.endoverhaul.dungeon.DungeonHazards.fire(end(), new io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Beam(SPOT.add(-14, 0, 4), SPOT.add(14, 0, 4), 0), List.of()), 2,
                        new Vec3(8, 1.62, 4.4), new Vec3(-10, 1.2, 4)),
                new Let("pulse", () -> {}, FxTour::pulse, 10, new Vec3(-9, 1.62, -7), new Vec3(0, 0.5, 0)),
                new Let("pulse-far", () -> {}, FxTour::pulse, 20, new Vec3(-9, 1.62, -7), new Vec3(0, 0.5, 0)),
                new Let("lash-out", () -> stand("chainbound_crawler", new Vec3(0, 0, 6), none), () -> chain(false), 3, new Vec3(-4, 1.62, 2), new Vec3(0, 0.5, 3.4)),
                new Let("lash-held", () -> stand("chainbound_crawler", new Vec3(0, 0, 6), none), () -> chain(true), 3, new Vec3(-4, 1.62, 2), new Vec3(0, 0.5, 3.4)),
                new Let("lash-me", () -> stand("chainbound_crawler", new Vec3(0, 0, 6), none), () -> chain(true), 3, new Vec3(-2.2, 1.62, 1), new Vec3(0, 0.6, 6)),
                new Let("spiral", cast, () -> arms(20), 20, new Vec3(-15, 1.62, -9), new Vec3(0, 3, 0)),
                new Let("spiral-in", cast, () -> arms(20), 26, new Vec3(-8, 1.62, 6), new Vec3(0, 3, 0)),
                new Let("spiral-up", cast, () -> arms(20), 20, new Vec3(-24, 15, -20), none),
                new Let("last", FxTour::overhead, () -> torrent(fake), 6, new Vec3(-18, 1.62, -18), new Vec3(0, 12, 0)),
                new Let("last-me", FxTour::overhead, () -> torrent(me.get()), 6, new Vec3(-4, 1.62, -14), new Vec3(0, 24, -2)),
                new Let("last-cover", () -> {
                    overhead();
                    for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(SPOT.add(-2, 4, -2)), BlockPos.containing(SPOT.add(2, 5, 2)))) end().setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 2);
                }, () -> torrent(fake), 6, new Vec3(-9, 1.62, -9), new Vec3(0, 6, 0)));
        sink.add("fx-ray-go", List.of(), 100, null);
        for (Let l : all) {
            String n = "fx-ray-" + l.name();
            if (onlys.stream().noneMatch(o -> n.startsWith(o) || o.startsWith(n))) continue;
            sink.add(n + "-set", List.of(), 50, () -> {
                server.tickRateManager().setFrozen(false); // by hand: the command writes in the chat
                clear();
                stage();
                target();
                if (l.name().endsWith("-me")) for (Entity e : end().getAllEntities()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand && e.getTags().contains("fx")) e.moveTo(SPOT.x - 3, SPOT.y, SPOT.z + 1);
                l.set().run();
                see(SPOT.add(l.eye()), SPOT.add(l.at()));
            });
            sink.add(n + "-run", List.of(), l.stop() + 12, () -> {
                l.go().run();
                freezeIn = l.stop();
            });
            sink.add(n + "-eye", List.of(), 12, null);
        }
        sink.add("fx-ray-end", List.of("tick unfreeze", END + "kill @e[tag=fx]"), 5, FxTour::stage);
    }

    /** An arena's pulse, its core at the spot. */
    private static void pulse() {
        var hz = new io.github.rowena151.endoverhaul.dungeon.DungeonHazards();
        BlockPos c = BlockPos.containing(SPOT);
        hz.lay(end(), c, new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Hazards(0, 0, 1, 0, 0, "minecraft:purpur_block"), () -> c.above());
        hz.mark(end(), io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.PULSE, SPOT, 0);
        each = () -> hz.tick(end(), c, List.of(), List.of(), (x, z) -> new BlockPos(x, c.getY(), z), false);
    }

    private static void chain(boolean caught) {
        var c = (io.github.rowena151.endoverhaul.crawler.ChainboundCrawler) actorOf;
        for (Entity e : end().getAllEntities()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand s && s.getTags().contains("fx")) {
            if (caught) c.lash(s);
            else io.github.rowena151.endoverhaul.chain.ChainShot.lash(end(), c, s, 5);
        }
    }

    /** The two arms as the Spiral Breath pours them out, from a dragon that hangs over the spot. */
    private static void arms(int hold) {
        ClusterDragon d = dragon();
        if (d == null) return;
        for (int i = 0; i < 2; i++) new io.github.rowena151.endoverhaul.fx.Ray(io.github.rowena151.endoverhaul.fx.Ray.Kind.ARM, d.getId(), -1, SPOT, SPOT.add(i == 0 ? 27 : -27, 0, 0), 2.5F, 3, 4.5F, 80, 5).send(end());
    }

    private static void overhead() {
        ClusterDragon d = stand("cluster_dragon", new Vec3(0, io.github.rowena151.endoverhaul.config.DragonAttackConfig.LB_HEIGHT.get(), 0), new Vec3(0, 0, -20));
        d.setYRot(0); // a dragon faces away from its yaw
    }

    private static void torrent(net.minecraft.world.entity.LivingEntity at) {
        ClusterDragon d = dragon();
        if (d == null) return;
        Vec3 from = d.raySource(1), cover = io.github.rowena151.endoverhaul.fx.Ray.stopped(end(), from, at.getEyePosition(), 2);
        new io.github.rowena151.endoverhaul.fx.Ray(io.github.rowena151.endoverhaul.fx.Ray.Kind.BREATH, d.getId(), cover == null ? at.getId() : -1, from, cover == null ? at.position().add(0, 1.1, 0) : cover, 1.3F, 0.6F, 2, 14, 5).send(end());
    }

    private static ClusterDragon dragon() {
        for (Entity e : end().getAllEntities()) if (e instanceof ClusterDragon d && d.getTags().contains("fx") && d.isAlive()) return d;
        EndOverhaul.LOGGER.warn("TOUR fx no dragon");
        return null;
    }

    /** Takes the last stop's actors away here, not by command: a stop's commands run after its action. */
    private static void clear() {
        List<Entity> old = new java.util.ArrayList<>();
        for (Entity e : end().getAllEntities()) if (e.getTags().contains("fx") || e instanceof net.minecraft.world.entity.LightningBolt) old.add(e);
        old.forEach(Entity::discard);
    }

    /** Who is attacked: a fake player, and an armour stand to see where it is. */
    private static void target() {
        ServerLevel lv = end();
        fake = FakePlayerFactory.get(lv, new GameProfile(UUID.fromString("6a1e7c2e-0000-4000-8000-000000000a12"), "fx_target"));
        fake.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        fake.setHealth(fake.getMaxHealth());
        fake.moveTo(SPOT.x, SPOT.y, SPOT.z, 0, 0);
        var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(lv);
        stand.moveTo(SPOT.x, SPOT.y, SPOT.z, 90, 0);
        stand.addTag("fx");
        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
        lv.addFreshEntity(stand);
    }

    private static void cast(Shot s) {
        ServerLevel lv = end();
        clear();
        target();
        ClusterDragon d = (ClusterDragon) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id("cluster_dragon")).create(lv);
        d.addTag("fx");
        Vec3 at = SPOT.add(s.from());
        d.moveTo(at.x, at.y, at.z, 0, 0);
        d.setFightOrigin(BlockPos.containing(SPOT));
        lv.addFreshEntity(d);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
    }

    private static void far(VisualPassTour.Sink sink) {
        String dragon = END + "summon endoverhaul:cluster_dragon " + SPOT.x + " " + (Y + 30) + " " + SPOT.z + " {NoAI:1b,Tags:[\"fx\"],CustomName:'\"anim:fly\"'}";
        sink.add("fx-far-set", List.of("tick unfreeze", END + "kill @e[tag=fx]", dragon), 60, () -> see(SPOT.add(-28, 1.62, -28), SPOT.add(0, 30, 0)));
        for (int dist : new int[] {40, 80, 120}) {
            double k = dist / Math.sqrt(2);
            sink.add("fx-far-" + dist + "-below", List.of(), 30, () -> see(SPOT.add(-k, 1.62, -k), SPOT.add(0, 30, 0)));
            sink.add("fx-far-" + dist + "-side", List.of(), 30, () -> see(SPOT.add(-dist, 31, 0), SPOT.add(0, 31, 0)));
            sink.add("fx-far-" + dist + "-above", List.of(), 30, () -> see(SPOT.add(k * 0.8, 30 + dist * 0.6, k * 0.8), SPOT.add(0, 30, 0)));
        }
    }

    /** The void's blocks and bursts in a row: Void Altar, Chain Post, full Void Wells, a Rift Gate; then vanilla's mote beside ours. */
    private static void glows(VisualPassTour.Sink sink) {
        sink.add("fx-glow-set", List.of("tick unfreeze"), 100, () -> {
            clear();
            var lv = end();
            String[] row = {"void_altar", "chain_post", "void_well"};
            for (int i = 0; i < row.length; i++) {
                BlockState s = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(EndOverhaul.id(row[i])).defaultBlockState();
                if (s.hasProperty(io.github.rowena151.endoverhaul.block.VoidWellBlock.FULL)) s = s.setValue(io.github.rowena151.endoverhaul.block.VoidWellBlock.FULL, true);
                BlockPos at = BlockPos.containing(SPOT).offset(-9 + i * 4, 0, 0);
                lv.setBlock(at, s, 3);
                if (i == 2) for (int k = 1; k < 4; k++) lv.setBlock(at.offset(k % 2, 0, k / 2), s, 3);
            }
            FirstSightTour.pair(lv, BlockPos.containing(SPOT).offset(4, 0, 0), lv, BlockPos.containing(SPOT).offset(8, 0, 0), "fx-glow");
            see(SPOT.add(-1, 1.62, -8), SPOT.add(-1, 1, 0));
        });
        sink.add("fx-glow-near", List.of(), 30, null);
        sink.add("fx-glow-far", List.of(), 40, () -> see(SPOT.add(-1, 1.62, -20), SPOT.add(-1, 1, 0)));
        // a tower crystal's wind-up at a flier (ChainWard's own chain)
        sink.add("fx-glow-ward-set", List.of(), 40, () -> {
            var c = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(end(), SPOT.x + 12, SPOT.y + 14, SPOT.z);
            var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(end());
            stand.moveTo(SPOT.x - 8, SPOT.y + 17, SPOT.z - 4, 90, 0);
            stand.setNoGravity(true);
            for (Entity e : List.of(c, stand)) {
                e.addTag("fx");
                end().addFreshEntity(e);
            }
            see(SPOT.add(0, 1.62, -22), SPOT.add(2, 13, 0));
        });
        sink.add("fx-glow-ward", List.of(), 30, () -> {
            Entity c = null, t = null;
            for (Entity e : end().getAllEntities()) {
                if (!e.getTags().contains("fx")) continue;
                if (e instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) c = e;
                else t = e;
            }
            if (c == null || t == null) return;
            int from = c.getId(), to = t.getId();
            int[] n = {0};
            each = () -> end().sendParticles(new io.github.rowena151.endoverhaul.fx.ChainRearParticle(from, to, Math.min(1F, ++n[0] / 20F)), SPOT.x + 12, SPOT.y + 15, SPOT.z, 1, 0, 0, 0, 0);
            freezeIn = 17;
        });
        sink.add("fx-glow-ward-near", List.of(), 12, () -> see(SPOT.add(7, 14, -7), SPOT.add(10, 15.5, 0)));
        // a Chorus Crawler's puff, and a Chainbound Crawler's lash
        sink.add("fx-glow-crawlers-set", List.of("tick unfreeze"), 40, () -> {
            clear();
            cast(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id("chorus_crawler")), SPOT.add(-4, 0, 0), true);
            cast(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id("chainbound_crawler")), SPOT.add(5, 0, 0), true);
            cast(net.minecraft.world.entity.EntityType.ARMOR_STAND, SPOT.add(1, 0, 0), true);
            see(SPOT.add(0, 1.62, -9), SPOT.add(0, 1, 0));
        });
        sink.add("fx-glow-crawlers", List.of(), 10, () -> {
            net.minecraft.world.entity.LivingEntity stand = null;
            io.github.rowena151.endoverhaul.crawler.ChainboundCrawler bound = null;
            for (Entity e : end().getAllEntities()) {
                if (!e.getTags().contains("fx")) continue;
                if (e instanceof net.minecraft.world.entity.decoration.ArmorStand a) stand = a;
                if (e instanceof io.github.rowena151.endoverhaul.crawler.ChainboundCrawler b) bound = b;
                if (e instanceof io.github.rowena151.endoverhaul.crawler.ChorusCrawler c) c.puff(end());
            }
            if (stand != null && bound != null) bound.lash(stand);
        });
        sink.add("fx-glow-pinned", List.of("tick unfreeze"), 120, () -> {
            clear();
            Entity husk = cast(net.minecraft.world.entity.EntityType.HUSK, SPOT.add(0, 0, -3), true);
            ((net.minecraft.world.entity.LivingEntity) husk).addEffect(new net.minecraft.world.effect.MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModOvercharge.PINNED, 1200));
            see(SPOT.add(0, 1.62, -9), SPOT.add(0, 1, -3));
        });
        for (int k = 0; k < 2; k++) {
            double back = k == 0 ? 8 : 20;
            sink.add("fx-glow-burst-" + (int) back + "-set", List.of("tick unfreeze"), 40, () -> see(SPOT.add(0, 1.62, -9 - back), SPOT.add(0, 1, -9)));
            sink.add("fx-glow-burst-" + (int) back, List.of(), 14, () -> {
                var kinds = List.of(net.minecraft.core.particles.ParticleTypes.PORTAL, net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,
                        io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get());
                for (int i = 0; i < 3; i++) end().sendParticles(kinds.get(i), SPOT.x - 3 + i * 3, SPOT.y + 1, SPOT.z - 9, 40, 0.4, 0.8, 0.4, 0.05);
            });
        }
    }

    /** Puts the eye at {@code from}, looking at {@code to}. */
    /** A Drifter on its run over the pool: the tick it is at, below 0 for none. */
    private static int swim = -1;
    private static Entity swimmer;

    private static Entity cast(net.minecraft.world.entity.EntityType<?> type, Vec3 at, boolean still) {
        Entity e = type.create(end());
        e.moveTo(at.x, at.y, at.z, 90, 0);
        e.addTag("fx");
        if (still && e instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
        end().addFreshEntity(e);
        return e;
    }

    private static void air(VisualPassTour.Sink sink) {
        sink.add("fx-air-dragon", List.of("tick unfreeze", "difficulty normal"), 60, () -> {
            clear();
            cast(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), SPOT.add(0, 5 + ClusterDragon.DROP, 0), true);
            see(SPOT.add(-20, 1.62, -14), SPOT.add(0, 3, 0));
        });
        sink.add("fx-air-lith", List.of(), 80, () -> {
            clear();
            Entity lith = cast(io.github.rowena151.endoverhaul.registry.ModLith.LITH.get(), SPOT.add(0, 9, 0), true);
            lith.setCustomName(net.minecraft.network.chat.Component.literal("anim:idle")); // one with no lane would leave
            see(SPOT.add(-10, 1.62, -8), SPOT.add(0, 7, 0));
        });
        sink.add("fx-air-lith-dies", List.of(), 30, () -> {
            for (Entity e : end().getAllEntities()) if (e instanceof io.github.rowena151.endoverhaul.lith.Lith l && l.getTags().contains("fx")) l.setHealth(0);
        });
        sink.add("fx-air-keeper-set", List.of(), 20, () -> {
            clear();
            cast(io.github.rowena151.endoverhaul.registry.ModEntities.THRESHOLD_KEEPER.get(), SPOT, true);
            see(SPOT.add(-7, 1.62, -5), SPOT.add(0, 1.5, 0));
        });
        sink.add("fx-air-keeper", List.of(), 26, () -> {
            for (Entity e : end().getAllEntities()) if (e instanceof io.github.rowena151.endoverhaul.entity.ThresholdKeeper k && k.getTags().contains("fx")) k.awaken();
        });
        sink.add("fx-air-well", List.of(), 18, () -> {
            clear();
            BlockPos w = BlockPos.containing(SPOT);
            end().setBlock(w, io.github.rowena151.endoverhaul.registry.ModFirst.VOID_WELL.get().defaultBlockState(), 2);
            see(SPOT.add(-12, 1.62, -9), SPOT.add(0, 4, 0));
            io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.shine(end(), w);
        });
        sink.add("fx-air-pool", List.of(), 60, () -> {
            end().setBlock(BlockPos.containing(SPOT), Blocks.AIR.defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(X - 20, Y - 2, Z - 6, X + 20, Y, Z + 6))
                end().setBlock(p, p.getY() == Y - 2 ? Blocks.END_STONE.defaultBlockState() : io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS.get().defaultFluidState().createLegacyBlock(), 2);
            swimmer = cast(io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get(), new Vec3(X - 16, Y + 0.3, Z + 0.5), true);
            see(SPOT.add(-6, 2.6, -11), SPOT.add(0, 0, 0));
        });
        // it swims the pool, then goes up through the surface and comes down
        for (int[] at : new int[][] {{22, 0}, {34, 1}, {52, 2}})
            sink.add("fx-air-drifter-" + new String[] {"wake", "breach", "splash"}[at[1]], List.of(), at[0], () -> swim = 0);
        sink.add("fx-air-end", List.of(), 5, FxTour::clear);
    }

    private static void films(VisualPassTour.Sink sink) {
        for (int[] at : new int[][] {{6, 0}, {16, 1}, {34, 2}})
            sink.add("fx-tr-shade-" + at[0], List.of("tick unfreeze", "difficulty normal"), 50, () -> {
                clear();
                cast(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), SPOT.add(8, at[0] + ClusterDragon.DROP, 8), true);
                see(SPOT.add(-24, 15, -22), SPOT.add(2, 1 + at[1] * 3, 2));
            });
        sink.add("fx-tr-shade-sky", List.of(), 50, () -> {
            clear();
            cast(io.github.rowena151.endoverhaul.registry.ModSkyLife.SKY_DRAGON.get(), SPOT.add(8, 16, 8), true);
            see(SPOT.add(-24, 15, -22), SPOT.add(2, 3, 2));
        });
        sink.add("fx-tr-shade-steep", List.of(), 50, () -> { // over a cliff twelve high
            clear();
            for (BlockPos p : BlockPos.betweenClosed(X - 20, Y + 1, Z - 14, X + 4, Y + 12, Z - 2)) end().setBlock(p, Blocks.END_STONE.defaultBlockState(), 2);
            cast(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), SPOT.add(4, 22 + ClusterDragon.DROP, 8), true);
            see(SPOT.add(24, 24, 24), SPOT.add(-4, 6, -2));
        });
        sink.add("fx-tr-shade-down", List.of(), 30, () -> { // the dragon itself is out of the picture
            for (BlockPos p : BlockPos.betweenClosed(X - 20, Y + 1, Z - 14, X + 4, Y + 12, Z - 2)) end().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            see(SPOT.add(0, 1.62, -14), SPOT.add(1, 0, 1));
        });
        sink.add("fx-tr-halo", List.of(), 30, () -> {
            clear();
            for (int i = 0; i < 3; i++) {
                var c = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(end(), SPOT.x - 8 + i * 14, SPOT.y + 1 + i * 5, SPOT.z - 6 + i * 12);
                c.addTag("fx");
                end().addFreshEntity(c);
            }
            see(SPOT.add(-20, 1.62, -20), SPOT.add(2, 4, 4));
        });
        sink.add("fx-tr-halo-near", List.of(), 20, () -> see(SPOT.add(-8, 2.6, -12), SPOT.add(-8, 2, -6))); // the ground must not end it in a line
        sink.add("fx-tr-halo-far", List.of(), 20, () -> see(SPOT.add(-60, 20, -70), SPOT.add(2, 4, 4)));
        sink.add("fx-tr-rays", List.of(), 30, () -> { // a dark room eight high, a froglight of each colour in its ceiling
            clear();
            for (BlockPos p : BlockPos.betweenClosed(X - 12, Y + 1, Z - 8, X + 12, Y + 9, Z + 8))
                if (p.getY() == Y + 9 || Math.abs(p.getX() - X) == 12 || Math.abs(p.getZ() - Z) == 8) end().setBlock(p, Blocks.END_STONE_BRICKS.defaultBlockState(), 2);
            var lamps = List.of(io.github.rowena151.endoverhaul.registry.ModTearPond.VIOLET_FROGLIGHT, io.github.rowena151.endoverhaul.registry.ModTearPond.PALE_FROGLIGHT, io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT);
            for (int i = 0; i < 3; i++) end().setBlock(new BlockPos(X - 6 + i * 6, Y + 9, Z + 3), lamps.get(i).get().defaultBlockState(), 3);
            see(SPOT.add(-1, 1.62, -7), SPOT.add(0, 3.6, 3));
        });
        sink.add("fx-tr-rays-gone", List.of(), 30, () -> { // mined, they are gone
            for (int i = 0; i < 3; i++) end().setBlock(new BlockPos(X - 6 + i * 6, Y + 9, Z + 3), Blocks.SEA_LANTERN.defaultBlockState(), 3);
        });
        sink.add("fx-tr-rays-end", List.of(), 5, () -> {
            for (BlockPos p : BlockPos.betweenClosed(X - 12, Y + 1, Z - 8, X + 12, Y + 9, Z + 8)) end().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        });
        parts(sink, "custodian", io.github.rowena151.endoverhaul.registry.ModCustodian.CUSTODIAN.get(), "blink_out", 9, 10, 12, 14);
        parts(sink, "first", io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(), "phase_out", 14, 12, 15, 18);
        parts(sink, "peeled", io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), "step_in", 57, 16, 34, 44, 56);
        parts(sink, "mote", io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get(), "bottled", 19, 12, 18, 22);
        sink.add("fx-tr-end", List.of(), 5, FxTour::clear);
    }

    /** A creature goes ({@link io.github.rowena151.endoverhaul.anim.Parting}), seen some ticks into it and once it is over. */
    private static void parts(VisualPassTour.Sink sink, String name, net.minecraft.world.entity.EntityType<?> type, String clip, int ticks, int... at) {
        for (int k = 0; k <= at.length; k++) {
            int wait = k < at.length ? at[k] : ticks + 20;
            sink.add("fx-tr-" + name + "-set", List.of("tick unfreeze"), 25, () -> {
                clear();
                if (name.equals("peeled")) end().setBlock(BlockPos.containing(SPOT.add(-2, -1, 2)), io.github.rowena151.endoverhaul.registry.ModFirst.VOID_WELL.get().defaultBlockState(), 2);
                Entity e = cast(type, SPOT, true);
                e.setYRot(150);
                e.setYBodyRot(150);
                e.setYHeadRot(150);
                see(SPOT.add(-3, 1.62, -4), SPOT.add(0, 1.2, 0));
            });
            sink.add("fx-tr-" + name + "-" + (k < at.length ? k : "gone"), List.of(), wait, () -> {
                for (Entity e : end().getAllEntities())
                    if (e.getType() == type && e.getTags().contains("fx")) {
                        io.github.rowena151.endoverhaul.anim.Parting.leave(e, clip, ticks, name.equals("peeled") ? SPOT.add(-2, 0, 2) : name.equals("mote") ? SPOT.add(-2.4, 1, -3.2) : e.position(), name.equals("peeled") ? 26 : 19);
                        e.discard();
                    }
            });
        }
    }

    private static void swimOn() {
        if (swim < 0 || swimmer == null) return;
        int t = swim++;
        if (t > 60) {
            swim = -1;
            return;
        }
        double up = t < 26 ? 0 : Math.max(0, 0.42 * (t - 26) - 0.018 * (t - 26) * (t - 26));
        swimmer.setPos(X - 12 + t * 0.4, Y + 0.3 + up, Z + 0.5);
        swimmer.setYRot(-90);
    }

    private static void see(Vec3 from, Vec3 to) {
        Vec3 l = to.subtract(from);
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        p.teleportTo(end(), from.x, from.y - p.getEyeHeight(), from.z, (float) (Math.toDegrees(Math.atan2(l.z, l.x)) - 90),
                (float) -Math.toDegrees(Math.atan2(l.y, l.horizontalDistance())));
    }
}
