package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Can a player follow a Veilwing home? {@code ./gradlew runSmokeTest -PsmokeOnly=skyfollow} (about a minute, at the game's own
 * speed): in the sky of several stretches one is sent home, a player glides after it, and it must sit down on its nest, with
 * the player near. Once nobody follows: then it must come back to who stayed behind.
 */
final class SkyFollow {
    /** How fast the player glides after it, blocks a tick, and how near they come. */
    private static final double GLIDE = 1.2, NEAR = 26;
    private static final int GIVE_UP = 1600;

    private final MinecraftServer server;
    private final ServerLevel end;
    private final Runnable passed;
    private final SkyWatch.Flyer flyer;
    private final List<Vec3> from;
    private int leg = -1, ticks, turns, waited;
    private double farthest;
    private SkyDragon dragon;
    private String key;
    private Vec3 began;
    private boolean over;

    private SkyFollow(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        flyer = SkyWatch.player(server, end, "sky_follower");
        var spots = SkyWatch.spots(end);
        from = List.of(spots.get(SkyLayout.Biome.STARWARD_SHOALS), spots.get(SkyLayout.Biome.HALO), spots.get(SkyLayout.Biome.WYRM_CRADLE), spots.get(SkyLayout.Biome.MOULT));
        next();
    }

    static void start(MinecraftServer server, Runnable passed) {
        SkyFollow f = new SkyFollow(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> f.tick());
    }

    /** On the last leg the player stays where they are. */
    private boolean stays() {
        return leg == from.size() - 1;
    }

    private void next() {
        if (dragon != null) dragon.discard();
        dragon = null;
        ticks = turns = waited = 0;
        farthest = 0;
        if (++leg >= from.size()) {
            end("");
            return;
        }
        began = from.get(leg).add(0, 10, 0);
        flyer.goTo(end, began);
    }

    private void end(String wrong) {
        over = true;
        if (wrong.isEmpty()) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: skyfollow");
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: skyfollow: {}", wrong);
        server.halt(false);
    }

    private void tick() {
        if (over) return;
        flyer.tick();
        var p = flyer.player();
        if (dragon == null) {
            var home = SkyHomes.veilwing(end, began.x, began.z);
            if (!SkyWatch.ticks(end, began, 120) || SkyHomes.whereabouts(end, home.key) == null) {
                if (++waited > 2400) end("the sky of leg " + leg + " never loads, or has no nest");
                return;
            }
            key = home.key;
            dragon = BigHomes.bring(end, home, ModSkyLife.SKY_DRAGON.get(), i -> i == 0 ? began.add(0, 12, 0) : null).getFirst();
            BlockPos nest = SkyHomes.whereabouts(end, key);
            EndOverhaul.LOGGER.info("SKYFOLLOW leg {}: from {}, the nest {} blocks off", leg, BlockPos.containing(began).toShortString(), (int) Math.hypot(nest.getX() - began.x, nest.getZ() - began.z));
        }
        if (++ticks == 2 && !dragon.goHome(end)) end("on leg " + leg + " it does not set off");
        if (over || ticks <= 2) return;
        double off = dragon.distanceTo(p);
        farthest = Math.max(farthest, off);
        if (stays()) {
            if (farthest < 60 || dragon.mode() == SkyDragon.HOMING) {
                if (ticks > GIVE_UP) end("with nobody after it, it never turned back: mode " + dragon.mode() + ", " + (int) off + " off");
                return;
            }
            if (off > 60) {
                if (ticks > GIVE_UP) end("it never came back to who stayed behind: " + (int) off + " off");
                return;
            }
            EndOverhaul.LOGGER.info("SKYFOLLOW leg {}: nobody came after it; it went {} blocks and was back after {} ticks", leg, (int) farthest, ticks);
            next();
            return;
        }
        Vec3 to = dragon.position().subtract(p.position());
        Vec3 step = off <= NEAR ? Vec3.ZERO : to.normalize().scale(Math.min(GLIDE, off - NEAR));
        p.setPos(p.position().add(step));
        p.setKnownMovement(step);
        end.getChunkSource().move(p);
        if (dragon.isPerched()) {
            var home = SkyHomes.veilwing(end, began.x, began.z);
            double miss = home.nest() == null ? -1 : Math.sqrt(home.nest().distToCenterSqr(dragon.position()));
            EndOverhaul.LOGGER.info("SKYFOLLOW leg {}: perched after {} ticks, {} blocks from its nest's middle, the player {} off ({} at most), {} times off its way", leg, ticks, String.format("%.1f", miss), (int) off, (int) farthest, turns);
            if (home.nest() == null || miss > 6 || off > 80) end("on leg " + leg + " it did not lead to its nest");
            else next();
            return;
        }
        if (dragon.mode() != SkyDragon.HOMING && dragon.mode() != SkyDragon.LANDING) {
            // called off its way (land still being made ahead of it): it goes again, as it would by itself later
            if (ticks % 40 == 0) {
                turns++;
                dragon.goHome(end);
            }
        }
        if (ticks > GIVE_UP) end("on leg " + leg + " it is not home after " + ticks + " ticks: mode " + dragon.mode() + ", " + off + " off");
    }
}
