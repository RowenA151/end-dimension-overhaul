package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MourningConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.SkyHold;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Veilwing over a slain dragon's Eyrie, on a ticking server with a player in the courtyard: {@code ./gradlew runSmokeTest
 * -PsmokeOnly=mournwatch} (about a minute). Fails if none comes in time, if it doesn't keep high over the perch, if it strikes
 * the player unasked, or if it doesn't go back up once a new dragon sits there.
 */
final class MournWatch {
    private static final int WATCH = 2400, WAIT = 1500;

    private final MinecraftServer server;
    private final ServerLevel end;
    private final Runnable passed;
    private final SkyWatch.Flyer flyer, second;
    private final CellPos cell;
    private final BlockPos over;
    private SkyDragon dragon;
    private int ticks, came = -1, sank = Integer.MAX_VALUE, rose = Integer.MIN_VALUE, far, top, gone = -1;
    private boolean done;

    private MournWatch(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        var l = EndLattice.get(server);
        int e = l.settings().endScale();
        var c = l.cluster(0, 0);
        cell = c.cell();
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        flyer = SkyWatch.player(server, end, "mourn_watcher");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) end.getChunk((perch[0] >> 4) + x, (perch[1] >> 4) + z);
        over = SkyGround.heightmapPos(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(perch[0], 0, perch[1]));
        flyer.goTo(end, Vec3.atCenterOf(over).add(30, 6, 0));
        second = SkyWatch.player(server, end, "mourn_second"); // two are there, and still only one comes
        second.goTo(end, Vec3.atCenterOf(over).add(-30, 6, 0));
    }

    static void start(MinecraftServer server, Runnable passed) {
        MournWatch w = new MournWatch(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> w.tick());
        server.tickRateManager().requestGameToSprint(20000);
    }

    private void tick() {
        if (done) return;
        flyer.tick();
        second.tick();
        if (++ticks == 200) {
            end.getAllEntities().forEach(e -> {
                if (e instanceof ClusterDragon d) d.discard();
            });
            // slain long enough ago for the first to come
            DomainRegistry.get(server).setState(cell, DomainState.SLAIN, end.getGameTime() - MourningConfig.after());
        }
        if (ticks <= 200) return;
        if (dragon == null) {
            for (SkyDragon d : end.getEntitiesOfClass(SkyDragon.class, new net.minecraft.world.phys.AABB(over).inflate(200, 128, 200))) if (d.mourns() != null) dragon = d;
            if (dragon != null) {
                came = ticks - 200;
                EndOverhaul.LOGGER.info("MOURNWATCH a Veilwing came after {} ticks, {} blocks off, {} over the perch", came, (int) dragon.distanceTo(flyer.player()), (int) dragon.getY() - over.getY());
            } else if (ticks > 200 + WAIT) finish("no Veilwing came in " + WAIT + " ticks");
            return;
        }
        int since = ticks - 200 - came;
        if (gone < 0 && (!dragon.isAlive() || dragon.isRemoved())) {
            finish("it was gone after " + since + " ticks: " + dragon.getRemovalReason());
            return;
        }
        if (gone < 0) {
            if (dragon.isHunting()) finish("it struck out at a player who did nothing");
            if (since > 300) {
                sank = Math.min(sank, (int) dragon.getY() - over.getY());
                rose = Math.max(rose, (int) dragon.getY() - over.getY());
                far = Math.max(far, (int) Math.hypot(dragon.getX() - over.getX(), dragon.getZ() - over.getZ()));
            }
            if (since % 200 == 0) EndOverhaul.LOGGER.info("MOURNWATCH {}: {} over the perch, {} from its middle", since, (int) dragon.getY() - over.getY(), (int) Math.hypot(dragon.getX() - over.getX(), dragon.getZ() - over.getZ()));
            if (since == WATCH) {
                EndOverhaul.LOGGER.info("MOURNWATCH it kept {} to {} over the perch, at most {} from its middle", sank, rose, far);
                if (sank < 15 || rose < 40 || far > 90) finish("it does not keep over the perch");
                long homes = end.getEntities(io.github.rowena151.endoverhaul.registry.ModSkyLife.SKY_DRAGON.get(), d -> d.mourns() != null).stream()
                        .map(d -> io.github.rowena151.endoverhaul.home.HomeTie.home(d)).distinct().count();
                if (homes != 1) finish("Veilwings of " + homes + " nests mourn there at once");
                DomainRegistry.get(server).setState(cell, DomainState.ACTIVE, end.getGameTime());
                gone = ticks;
            }
            return;
        }
        if (!dragon.isRemoved()) top = (int) dragon.getY() - over.getY();
        if (dragon.isRemoved() && top < 100) finish("it was gone " + top + " over the perch: " + dragon.getRemovalReason());
        else if (dragon.isRemoved() || SkyHold.inSky(end, dragon.position())) {
            EndOverhaul.LOGGER.info("MOURNWATCH it was back in the sky after {} ticks ({})", ticks - gone, dragon.isRemoved() ? dragon.getRemovalReason() : "flying");
            finish(null);
        } else if (ticks - gone > 3000) finish("it never went back up: " + (int) (dragon.getY() - over.getY()) + " over the perch");
    }

    private void finish(String wrong) {
        if (done) return;
        done = true;
        if (wrong == null) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: mournwatch");
        } else EndOverhaul.LOGGER.error("SMOKE FAIL: mournwatch: {}", wrong);
        server.halt(false);
    }
}
