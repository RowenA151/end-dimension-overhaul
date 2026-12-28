package io.github.rowena151.endoverhaul.client;

import com.mojang.authlib.GameProfile;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.dragon.DragonMood;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Dev only: each blow of a big dragon that touches something, seen from the side with a stand-in where it is aimed, to judge
 * whether it lands where its damage is (scripts/film.sh dragonblows, or ragwingblows). Each one's name is in the log by the
 * frame it starts at ("FILM LABEL").
 */
final class FilmBlows {
    private FilmBlows() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static final Vec3 SPOT = new Vec3(X + 0.5, Y, Z + 0.5);

    /** An attack, where its dragon starts from its target, how far to the side the camera stands, how high it looks, and how long it runs. */
    private record Blow(Attack attack, Vec3 from, double off, double high, int ticks) {}

    private static final List<Blow> BLOWS = List.of(
            new Blow(Attack.TALON_RAKE, new Vec3(0, 10, 18), 21, 3, 130),
            new Blow(Attack.DOWNDRAFT, new Vec3(0, 9, 4), 22, 6, 150),
            new Blow(Attack.STARFALL_DIVE, new Vec3(0, 40, 4), 21, 4, 150),
            new Blow(Attack.ABYSS_BARRAGE, new Vec3(0, 26, 8), 40, 24, 110),
            new Blow(Attack.TOWER_SWEEP, new Vec3(0, 9, 14), 24, 8, 90));

    /** Films of the walkers' blows, and whose they are. */
    private static final java.util.Map<String, String> SMALL = new java.util.TreeMap<>(java.util.Map.of("stilledblow", "stilled", "peeledblow", "peeled", "knuckleblow", "knucklebone",
            "shellwardblow", "shellward", "shelllessblow", "shellless_shulker", "seamblow", "seam_crawler", "chainblow", "chainbound_crawler", "firstblow", "the_first", "cubeblow", "tear_cube"));

    private static ClusterDragon star;
    private static ServerPlayer target;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (onlys.stream().anyMatch(o -> o.startsWith("film-dragonblows-"))) reel(end, "dragonblows", false, sink);
        if (onlys.stream().anyMatch(o -> "film-shadowbite-".startsWith(o))) blows(end, sink, "shadowbite", io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get(), 9, 9, 9, 10);
        if (onlys.stream().anyMatch(o -> "film-wyrmbite-".startsWith(o))) blows(end, sink, "wyrmbite", io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get(), 11, 9, 9, 10);
        if (onlys.stream().anyMatch(o -> "film-custodianblow-".startsWith(o))) blows(end, sink, "custodianblow", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse("endoverhaul:custodian")), 7, 0, 2, 4);
        if (onlys.stream().anyMatch(o -> "film-keeperblow-".startsWith(o))) blows(end, sink, "keeperblow", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse("endoverhaul:threshold_keeper")), 10, 0, 3, 4);
        if (onlys.stream().anyMatch(o -> "film-keeperslam-".startsWith(o))) blows(end, sink, "keeperslam", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse("endoverhaul:threshold_keeper")), 10, 0, 3, 4);
        if (onlys.stream().anyMatch(o -> "film-shellwardglare-".startsWith(o))) blows(end, sink, "shellwardglare", io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.SHELLWARD.get(), 9, 0, 6, 4);
        SMALL.forEach((name, id) -> {
            if (onlys.stream().anyMatch(o -> ("film-" + name + "-").startsWith(o)))
                blows(end, sink, name, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse("endoverhaul:" + id)), 5, 0, 2, 4);
        });
        if (onlys.stream().anyMatch(o -> o.startsWith("film-ragwingblows-"))) reel(end, "ragwingblows", true, sink);
    }

    /** Blows at somebody who stands still, from the side and slowed: scripts/film.sh shadowbite wyrmbite custodianblow keeperblow keeperslam shellwardglare, and those in {@link #SMALL}. */
    private static void blows(ServerLevel end, VisualPassTour.Sink sink, String name, net.minecraft.world.entity.EntityType<?> type, double far, double up, double off, int rate) {
        net.minecraft.world.entity.Mob[] cast = new net.minecraft.world.entity.Mob[2]; // GeckoLib starts a clip a drawn frame or two late: at a high rate a slow machine's film shows it later than a player sees it
        sink.add("film-" + name + "-set", List.of("tick rate 20", "gamemode spectator @s", at(far, far < 6 ? 1.6 : 2.5)), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 20, Y - 2, Z - 20, X + 20, Y + 24, Z + 20))
                end.setBlock(p, p.getY() < Y ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            cast[0] = net.minecraft.world.entity.EntityType.VINDICATOR.create(end);
            cast[1] = (net.minecraft.world.entity.Mob) type.create(end);
            cast[0].setNoAi(true);
            cast[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            cast[0].setHealth(1000);
            cast[0].moveTo(SPOT.x, SPOT.y, SPOT.z, -90, 0);
            cast[1].moveTo(SPOT.x, SPOT.y + up, SPOT.z - off, 0, 0);
            for (var m : cast) {
                m.setPersistenceRequired();
                end.addFreshEntity(m);
            }
            if (cast[1] instanceof io.github.rowena151.endoverhaul.entity.ThresholdKeeper k) { // awake, and hurt enough to have lost its chains
                k.setCrew(0);
                k.awaken();
                k.setHealth(k.getMaxHealth() * 0.6F);
                if (name.equals("keeperslam")) { // unbound already, and with a mind to slam
                    var tag = new net.minecraft.nbt.CompoundTag();
                    k.addAdditionalSaveData(tag);
                    tag.putInt("Phase", io.github.rowena151.endoverhaul.entity.ThresholdKeeper.UNBOUND);
                    k.readAdditionalSaveData(tag);
                    k.setCooldowns(400, 0, 400);
                }
            }
            if (cast[1] instanceof io.github.rowena151.endoverhaul.pond.TearCube c) c.setSize(4, true);
            if (cast[1] instanceof io.github.rowena151.endoverhaul.entity.Shellward w) {
                w.wake(null);
                w.setGlareCooldown(0);
            }
            FilmTour.fixed = SPOT.add(0, far < 6 || up == 0 && off > 4 ? 1.2 : 2.5, up == 0 && off > 4 ? -off / 2 : 0); // two far apart: between them
        });
        sink.add("film-" + name + "-roll", List.of("tick rate " + rate), 10, () -> FilmTour.roll(name));
        for (int i = 0; i < 60; i++) sink.add("film-" + name + "-go-" + i, List.of(), 5, () -> {
            if (cast[1] instanceof io.github.rowena151.endoverhaul.entity.Wyrm w) {
                if (w.getTarget() == null) w.provoke(cast[0]);
            } else if (cast[1].getTarget() == null) cast[1].setTarget(cast[0]);
        });
        sink.add("film-" + name + "-cut", List.of("tick rate 20"), 5, FilmTour::cut);
    }

    private static void reel(ServerLevel end, String name, boolean wild, VisualPassTour.Sink sink) {
        String n = "film-" + name;
        sink.add(n + "-set", List.of("tick rate 20", "gamemode spectator @s", at(20, 3)), 60, () -> {
            FilmTour.cut();
            FilmTour.strike(end);
            for (BlockPos p : BlockPos.betweenClosed(X - 36, Y - 2, Z - 30, X + 36, Y + 44, Z + 30))
                end.setBlock(p, p.getY() < Y ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        });
        sink.add(n + "-roll", List.of("tick rate 5"), 10, () -> FilmTour.roll(name));
        for (String threat : List.of("tail_slap", "stamp", "snap")) {
            sink.add(n + "-" + threat, List.of(at(17, 2.5)), 25, () -> {
                if (star == null || star.isRemoved()) {
                    stage(end, new Vec3(0, 0, 0), wild);
                    star.moveTo(SPOT.x, SPOT.y, SPOT.z, 180, 0);
                    star.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
                    star.stirNow(4000);
                    target.moveTo(SPOT.x, SPOT.y, SPOT.z + 9, 180, 0);
                }
                FilmTour.fixed = SPOT.add(0, 3.5, 0);
            });
            sink.add(n + "-" + threat + "-warn", List.of(), threat.equals("tail_slap") ? 110 : 30, () -> { // it was asleep: it wakes first
                int id = star.getId(); // it makes these threats only while it warns someone off
                Minecraft.getInstance().execute(() -> {
                    if (Minecraft.getInstance().level.getEntity(id) instanceof ClusterDragon d) d.showMood(DragonMood.WARN);
                });
            });
            sink.add(n + "-" + threat + "-go", List.of(), 50, () -> {
                label(threat);
                int id = star.getId();
                Minecraft.getInstance().execute(() -> {
                    if (Minecraft.getInstance().level.getEntity(id) instanceof ClusterDragon d) d.motionCalls().add(threat);
                });
            });
        }
        for (Blow b : BLOWS) {
            if (wild && b.attack() != Attack.TALON_RAKE && b.attack() != Attack.STARFALL_DIVE) continue;
            String f = n + "-" + b.attack().name().toLowerCase(Locale.ROOT).replace('_', '-');
            sink.add(f, List.of(at(b.off(), b.high() * 0.6)), 24, () -> {
                stage(end, b.from(), wild);
                if (b.attack() == Attack.TOWER_SWEEP) tower(end);
                FilmTour.fixed = SPOT.add(0, b.high(), 0);
            });
            sink.add(f + "-go", List.of(), b.ticks(), () -> {
                label(b.attack().name());
                EndOverhaul.LOGGER.info("FILM blow {} started {}", b.attack(), star.attacks().startForTests(end, b.attack(), target));
            });
        }
        // down on open ground (dragon/DragonGround): it lands by its target, which then stands before it, behind it and beside it; once more with its hit boxes shown
        for (String how : List.of("ground", "boxes")) {
            String f = n + "-" + how;
            sink.add(f, List.of(at(24, 4)), 24, () -> {
                for (BlockPos p : BlockPos.betweenClosed(X - 5, Y, Z - 5, X + 5, Y + 24, Z + 5)) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                stage(end, new Vec3(0, 14, 24), wild);
                star.setFightOrigin(BlockPos.containing(SPOT).offset(0, 0, 200));
                FilmTour.fixed = SPOT.add(0, 4, 8);
                boxes(how.equals("boxes"));
            });
            for (int i = 0; i < 3; i++) {
                int k = i;
                sink.add(f + "-go-" + i, List.of(), i == 0 ? 170 : 150, () -> {
                    label(how + " " + List.of("ahead", "behind", "beside").get(k));
                    if (k == 0) EndOverhaul.LOGGER.info("FILM blow {} started {}", how, star.attacks().restForTests(end, target));
                    else if (!star.attacks().downForTests()) { // it has sprung up already: down again where it was
                        star.moveTo(star.getX(), SPOT.y + io.github.rowena151.endoverhaul.dragon.DragonAttacks.CRASH_HEIGHT, star.getZ(), star.getYRot(), 0);
                        star.attacks().standForTests(target);
                    }
                    double[] ahead = io.github.rowena151.endoverhaul.dragon.DragonHull.forward(star.getYRot()), right = io.github.rowena151.endoverhaul.dragon.DragonHull.right(star.getYRot());
                    double on = k == 1 ? -9 : 1, by = k == 2 ? 6 : 0;
                    if (k == 0) return;
                    target.moveTo(star.getX() + (ahead[0] * on + right[0] * by) * star.renderScale(), SPOT.y, star.getZ() + (ahead[1] * on + right[1] * by) * star.renderScale(), 0, 0);
                    for (var e : end.getAllEntities()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand) e.moveTo(target.getX(), SPOT.y, target.getZ(), 0, 0);
                });
            }
        }
        sink.add(n + "-boxes-off", List.of(), 5, () -> boxes(false));
        if (!wild) {
            sink.add(n + "-thrash", List.of(at(24, 6)), 20, () -> {
                for (BlockPos p : BlockPos.betweenClosed(X - 5, Y, Z - 5, X + 5, Y + 24, Z + 5)) end.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                stage(end, new Vec3(0, 9, 0), false);
                FilmTour.fixed = SPOT.add(0, 7, 0);
            });
            sink.add(n + "-thrash-go", List.of(), 100, () -> {
                label("THRASH");
                star.bindTo(BlockPos.containing(SPOT), 90);
            });
        }
        sink.add(n + "-cut", List.of("tick rate 20"), 5, () -> {
            FilmTour.fixed = null;
            FilmTour.cut();
            star.discard();
            star = null;
        });
    }

    private static String at(double off, double up) {
        return FilmTour.END + "tp @s " + (SPOT.x - off) + " " + (Y + up) + " " + SPOT.z + " -90 0";
    }

    private static void boxes(boolean shown) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().getEntityRenderDispatcher().setRenderHitBoxes(shown));
    }

    private static void label(String what) {
        EndOverhaul.LOGGER.info("FILM LABEL {} {}", FilmTour.frames, what);
    }

    /** A dragon {@code from} its target, hanging there, and the target: a stand-in nothing sees, with an armour stand in its place. */
    private static void stage(ServerLevel end, Vec3 from, boolean wild) {
        FilmTour.strike(end);
        target = FakePlayerFactory.get(end, new GameProfile(UUID.fromString("6a1e7c2e-0000-4000-8000-000000000a13"), "film_target"));
        target.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        target.setHealth(target.getMaxHealth());
        target.moveTo(SPOT.x, SPOT.y, SPOT.z, 0, 0);
        var stand = EntityType.ARMOR_STAND.create(end);
        stand.moveTo(SPOT.x, SPOT.y, SPOT.z, 90, 0);
        stand.setInvulnerable(true);
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        end.addFreshEntity(stand);
        star = (ClusterDragon) FilmTour.bring(end, "endoverhaul:cluster_dragon", ",Cell:" + (wild ? "123456789L,Wild:1" : "987654321L") + ",AgeStep:-1", X, Z, 0);
        Vec3 at = SPOT.add(from);
        star.moveTo(at.x, at.y, at.z, 0, 0);
        star.setFightOrigin(BlockPos.containing(SPOT));
        star.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
    }

    /** The target up a crystal's tower. */
    private static void tower(ServerLevel end) {
        for (BlockPos p : BlockPos.betweenClosed(X - 4, Y, Z - 4, X + 4, Y + 19, Z + 4)) if (p.distToCenterSqr(SPOT.x, p.getY() + 0.5, SPOT.z) <= 17) end.setBlock(p, // as thick as the taller towers
                Blocks.OBSIDIAN.defaultBlockState(), 2);
        end.setBlock(new BlockPos(X, Y + 6, Z + 5), Blocks.OBSIDIAN.defaultBlockState(), 2);
        var c = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(end, SPOT.x, Y + 20, SPOT.z);
        end.addFreshEntity(c);
        for (var e : end.getAllEntities()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand) e.moveTo(SPOT.x, Y + 7, SPOT.z + 5, 0, 0);
        target.moveTo(SPOT.x, Y + 7, SPOT.z + 5, 0, 0);
    }
}
