package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdStructure;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/** Admin commands (permission level 2): a 32,000-block dimension cannot be tested by walking. */
public final class EndOverhaulCommands {
    private static final SimpleCommandExceptionType UNKNOWN_DIM =
            new SimpleCommandExceptionType(Component.literal("This dimension is not in the scale hierarchy"));
    private static final SimpleCommandExceptionType BAD_STATE =
            new SimpleCommandExceptionType(Component.literal("Unknown domain state"));
    private static final SimpleCommandExceptionType NO_SATELLITE =
            new SimpleCommandExceptionType(Component.literal("That cluster has no such satellite"));

    private EndOverhaulCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("endoverhaul").requires(s -> s.hasPermission(2))
                .then(Commands.literal("where").executes(EndOverhaulCommands::where))
                .then(Locate.node())
                .then(SpawnStructures.node())
                .then(Commands.literal("lattice")
                        .then(Commands.literal("dump")
                                .executes(c -> dump(c, 2))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(0, 64))
                                        .executes(c -> dump(c, IntegerArgumentType.getInteger(c, "radius"))))))
                .then(Commands.literal("tp")
                        .then(Commands.argument("i", IntegerArgumentType.integer())
                                .then(Commands.argument("j", IntegerArgumentType.integer())
                                        .executes(c -> tp(c, -1, Level.END))
                                        .then(Commands.literal("overworld").executes(c -> tp(c, -1, Level.OVERWORLD)))
                                        .then(Commands.argument("satellite", IntegerArgumentType.integer(0, 15))
                                                .executes(c -> tp(c, IntegerArgumentType.getInteger(c, "satellite"), Level.END))
                                                .then(Commands.literal("overworld")
                                                        .executes(c -> tp(c, IntegerArgumentType.getInteger(c, "satellite"), Level.OVERWORLD)))))))
                .then(Commands.literal("domain")
                        .then(Commands.literal("set")
                                .then(Commands.argument("i", IntegerArgumentType.integer())
                                        .then(Commands.argument("j", IntegerArgumentType.integer())
                                                .then(Commands.argument("state", StringArgumentType.word())
                                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                                java.util.Arrays.stream(DomainState.values()).map(DomainState::id), b))
                                                        .executes(EndOverhaulCommands::setState))))))
                .then(weatherCommands())
                .then(starfallCommands())
                .then(dragonCommands())
                .then(io.github.rowena151.endoverhaul.life.LifeCatchupCommand.build())
                .then(Commands.literal("lith").then(Commands.literal("find").executes(EndOverhaulCommands::findLith))));
    }

    /** {@code lith find}: looks hard for a Lith lane near you (in loaded chunks) and puts its Lith down. */
    private static int findLith(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c) {
        var src = c.getSource();
        if (!(src.getLevel() instanceof net.minecraft.server.level.ServerLevel end) || end.dimension() != Level.END) {
            src.sendFailure(Component.literal("Lith lanes are in the End"));
            return 0;
        }
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(src.getPosition());
        for (int i = 0; i < 400; i++) {
            var lane = io.github.rowena151.endoverhaul.lith.LithManager.findLane(end, at, end.random, false);
            if (lane != null) {
                var lith = io.github.rowena151.endoverhaul.lith.LithManager.spawn(end, lane, end.getGameTime(), false);
                String msg = "Lane " + lane.id + " (" + lane.variant.id() + ") from " + net.minecraft.core.BlockPos.containing(lane.a).toShortString()
                        + " to " + net.minecraft.core.BlockPos.containing(lane.b).toShortString() + (lith == null ? "" : ", Lith at " + lith.blockPosition().toShortString());
                src.sendSuccess(() -> Component.literal(msg), true);
                return lane.id;
            }
        }
        src.sendFailure(Component.literal("No lane found near here (too many in this region, or no two islands with a clear gap)"));
        return 0;
    }

    /** {@code dragon <i> <j> spawn|kill|light}: wake, kill or light the links of a cluster's dragon. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> dragonCommands() {
        return Commands.literal("dragon").then(Commands.argument("i", IntegerArgumentType.integer())
                .then(Commands.argument("j", IntegerArgumentType.integer())
                        .then(Commands.literal("spawn").executes(c -> dragon(c, "spawn")))
                        .then(Commands.literal("kill").executes(c -> dragon(c, "kill")))
                        .then(Commands.literal("light").executes(c -> dragon(c, "light")))));
    }

    private static int dragon(CommandContext<CommandSourceStack> c, String action) {
        MinecraftServer server = c.getSource().getServer();
        net.minecraft.server.level.ServerLevel end = server.getLevel(Level.END);
        Cluster cl = EndLattice.get(server).cluster(IntegerArgumentType.getInteger(c, "i"), IntegerArgumentType.getInteger(c, "j"));
        if (end == null) return 0;
        switch (action) {
            case "spawn" -> {
                var d = io.github.rowena151.endoverhaul.dragon.ClusterFights.ensureDragon(end, cl, true);
                String msg = d == null ? "No dragon (domain not active?)" : String.format("Dragon of %s at %s, %.0f blocks from its perch %s, %.0f/%.0f health, phase %s",
                        cl.cell(), d.blockPosition().toShortString(), Math.sqrt(d.blockPosition().distSqr(d.getFightOrigin().atY(d.getBlockY()))),
                        d.getFightOrigin().toShortString(), d.getHealth(), d.getMaxHealth(), d.getPhaseManager().getCurrentPhase().getPhase());
                io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.info(msg);
                c.getSource().sendSuccess(() -> Component.literal(msg), true);
            }
            case "kill" -> {
                var d = io.github.rowena151.endoverhaul.dragon.ClusterFights.find(end, cl.cell());
                if (d != null) d.kill();
                c.getSource().sendSuccess(() -> Component.literal(d == null ? "That dragon is not loaded" : "Killed the dragon of " + cl.cell()), true);
            }
            default -> {
                int n = io.github.rowena151.endoverhaul.dragon.ClusterFights.lightAllLinks(server, cl);
                c.getSource().sendSuccess(() -> Component.literal("Lit " + n + " Eyrie links of " + cl.cell()), true);
            }
        }
        return 1;
    }

    /** The source position converted to Overworld coordinates. */
    private static double[] overworldPos(CommandSourceStack src) throws CommandSyntaxException {
        String dim = src.getLevel().dimension().location().toString();
        Vec3 p = src.getPosition();
        return EndOverhaulConfig.scale().scale(dim, DimensionScale.OVERWORLD, p.x, p.z).orElseThrow(UNKNOWN_DIM::create);
    }

    private static int where(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        MinecraftServer server = src.getServer();
        ClusterLattice lattice = EndLattice.get(server);
        double[] ow = overworldPos(src);
        int e = lattice.settings().endScale();
        Cluster nearest = lattice.nearestCluster(ow[0], ow[1]);
        long now = server.overworld().getGameTime();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Overworld %.0f, %.0f = End %.0f, %.0f%n", ow[0], ow[1], ow[0] * e, ow[1] * e));
        sb.append(String.format("Nearest cluster %s: stronghold %d, %d / Eyrie %d, %d, %.0f Overworld blocks away%n",
                nearest.cell(), nearest.centerX(), nearest.centerZ(), nearest.centerX() * e, nearest.centerZ() * e,
                nearest.distance(ow[0], ow[1])));
        var inside = lattice.domainAt(ow[0], ow[1]);
        if (inside.isPresent()) {
            var dom = inside.get();
            DomainRegistry.Entry entry = DomainRegistry.get(server).touch(dom, now);
            ServerLevel endLevel = server.getLevel(Level.END);
            double life = endLevel == null ? 0 : io.github.rowena151.endoverhaul.domain.Domains.life(endLevel, ow[0] * e, ow[1] * e);
            sb.append(String.format("Inside %s domain %s (radius %d / End %d): %s, first seen %d ticks ago, in this state %d ticks, life here %.2f%n",
                    dom.isWild() ? "the wild" : "its", dom, dom.radius(), dom.radius() * e, entry.state().id(), now - entry.firstSeen(),
                    now - entry.stateSince(), life));
        } else {
            sb.append("In the Wastes, outside every domain\n");
        }
        Satellite s = lattice.nearestSatellite(ow[0], ow[1]);
        sb.append(String.format("Nearest satellite %s #%d at %d, %d / End %d, %d: %s", s.cell(), s.index(), s.x(), s.z(), s.x() * e, s.z() * e,
                ThresholdStrongholdStructure.kind(lattice.seed(), s.x(), s.z()).title()));
        String text = sb.toString();
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int dump(CommandContext<CommandSourceStack> c, int radius) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        MinecraftServer server = src.getServer();
        ClusterLattice lattice = EndLattice.get(server);
        double[] ow = overworldPos(src);
        int e = lattice.settings().endScale();
        List<Cluster> clusters = lattice.clustersAround(ow[0], ow[1], radius);
        DomainRegistry reg = DomainRegistry.get(server);
        StringBuilder sb = new StringBuilder();
        sb.append("# End Dimension Overhaul lattice dump, seed ").append(lattice.seed()).append('\n');
        sb.append("# ").append(lattice.settings()).append('\n');
        sb.append("# cell | stronghold (Overworld) | Eyrie (End) | domain radius OW/End | state | satellites (Overworld -> End)\n");
        for (Cluster cl : clusters) {
            DomainRegistry.Entry entry = reg.peek(cl.cell());
            sb.append(String.format("%s | %d %d | %d %d | %d/%d | %s |", cl.cell(), cl.centerX(), cl.centerZ(), cl.centerX() * e,
                    cl.centerZ() * e, cl.domainRadius(), cl.domainRadius() * e, entry == null ? "active (untouched)" : entry.state().id()));
            for (Satellite s : cl.satellites())
                sb.append(String.format(" #%d %d %d -> %d %d %s;", s.index(), s.x(), s.z(), s.x() * e, s.z() * e,
                        ThresholdStrongholdStructure.kind(lattice.seed(), s.x(), s.z()).id()));
            for (var w : cl.wild()) {
                DomainRegistry.Entry we = reg.peek(w);
                sb.append(String.format(" wild%d nest %d %d -> %d %d radius %d/%d %s;", w.wild(), w.centerX(), w.centerZ(), w.centerX() * e,
                        w.centerZ() * e, w.radius(), w.radius() * e, we == null ? "active (untouched)" : we.state().id()));
            }
            sb.append('\n');
        }
        Path out = server.getWorldPath(LevelResource.ROOT).resolve("endoverhaul").resolve("lattice-dump.txt");
        try {
            Files.createDirectories(out.getParent());
            Files.writeString(out, sb.toString());
        } catch (IOException ex) {
            src.sendFailure(Component.literal("Could not write " + out + ": " + ex.getMessage()));
        }
        int n = clusters.size();
        src.sendSuccess(() -> Component.literal(n + " clusters within " + radius + " cells written to " + out.toAbsolutePath().normalize()), false);
        for (Cluster cl : clusters.subList(0, Math.min(5, n))) {
            src.sendSuccess(() -> Component.literal(String.format("  %s stronghold %d,%d Eyrie %d,%d, %d satellites, domain %d",
                    cl.cell(), cl.centerX(), cl.centerZ(), cl.centerX() * e, cl.centerZ() * e, cl.satellites().size(), cl.domainRadius() * e)), false);
        }
        return n;
    }

    private static int tp(CommandContext<CommandSourceStack> c, int satellite, net.minecraft.resources.ResourceKey<Level> dim)
            throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        MinecraftServer server = src.getServer();
        ClusterLattice lattice = EndLattice.get(server);
        Cluster cl = lattice.cluster(IntegerArgumentType.getInteger(c, "i"), IntegerArgumentType.getInteger(c, "j"));
        int x = cl.centerX(), z = cl.centerZ();
        if (satellite >= 0) {
            if (satellite >= cl.satellites().size()) throw NO_SATELLITE.create();
            x = cl.satellites().get(satellite).x();
            z = cl.satellites().get(satellite).z();
        }
        ServerLevel level = server.getLevel(dim);
        if (level == null) throw UNKNOWN_DIM.create();
        double f = EndOverhaulConfig.scale().factor(DimensionScale.OVERWORLD, dim.location().toString()).orElseThrow(UNKNOWN_DIM::create);
        int tx = (int) Math.floor(x * f), tz = (int) Math.floor(z * f);
        return LocateGoto.column(src, LocateStructures.Dim.of(dim), tx, tz, "");
    }

    private static int setState(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        DomainState s = DomainState.byId(StringArgumentType.getString(c, "state"));
        if (s == null) throw BAD_STATE.create();
        CellPos cell = new CellPos(IntegerArgumentType.getInteger(c, "i"), IntegerArgumentType.getInteger(c, "j"));
        DomainRegistry.get(src.getServer()).setState(cell, s, src.getServer().overworld().getGameTime());
        src.sendSuccess(() -> Component.literal("Domain " + cell + " is now " + s.id()), true);
        return 1;
    }

    /**
     * {@code weather here} tells the weather of the domain you stand in; {@code weather here <type> [seconds]} and
     * {@code weather <i> <j> <type> [seconds]} force one (clear ends it, with no cooldown). With no seconds, a length
     * is rolled from the weather's config.
     */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> weatherCommands() {
        com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> kinds = (c, b) -> SharedSuggestionProvider.suggest(
                java.util.Arrays.stream(io.github.rowena151.endoverhaul.weather.WeatherKind.values()).map(io.github.rowena151.endoverhaul.weather.WeatherKind::id), b);
        return Commands.literal("weather")
                .then(Commands.literal("here").executes(c -> weatherHere(c))
                        .then(Commands.argument("type", StringArgumentType.word()).suggests(kinds).executes(c -> forceWeather(c, true, 0))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 360000))
                                        .executes(c -> forceWeather(c, true, IntegerArgumentType.getInteger(c, "seconds"))))))
                .then(Commands.argument("i", IntegerArgumentType.integer()).then(Commands.argument("j", IntegerArgumentType.integer())
                        .then(Commands.argument("type", StringArgumentType.word()).suggests(kinds).executes(c -> forceWeather(c, false, 0))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 360000))
                                        .executes(c -> forceWeather(c, false, IntegerArgumentType.getInteger(c, "seconds")))))));
    }

    /** {@code starfall} tells when it rains stars; {@code starfall start [seconds]} and {@code starfall stop} bring it on and end it; {@code starfall star} drops one star near you. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> starfallCommands() {
        return Commands.literal("starfall").executes(c -> starfall(c, end -> {
                    var s = io.github.rowena151.endoverhaul.starfall.Starfall.now(end);
                    return s == null ? "No Starfall now" : "Starfall: " + (s.until() - end.getGameTime()) / 20 + " s left";
                }))
                .then(Commands.literal("start").executes(c -> startStarfall(c, io.github.rowena151.endoverhaul.config.StarfallConfig.minTicks()))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 360000)).executes(c -> startStarfall(c, IntegerArgumentType.getInteger(c, "seconds") * 20))))
                .then(Commands.literal("stop").executes(c -> starfall(c, end ->
                        io.github.rowena151.endoverhaul.starfall.Starfall.stop(end) ? "The Starfall is over" : "No Starfall now")))
                .then(Commands.literal("star").executes(c -> starfall(c, end -> c.getSource().getLevel() == end
                        && io.github.rowena151.endoverhaul.starfall.Starfall.dropNear(end, c.getSource().getPosition()) != null ? "A star falls" : "No star can fall here")));
    }

    private static int startStarfall(CommandContext<CommandSourceStack> c, int ticks) {
        return starfall(c, end -> {
            io.github.rowena151.endoverhaul.starfall.Starfall.start(end, ticks);
            return "Starfall for " + ticks / 20 + " s";
        });
    }

    private static int starfall(CommandContext<CommandSourceStack> c, java.util.function.Function<ServerLevel, String> does) {
        ServerLevel end = c.getSource().getServer().getLevel(Level.END);
        if (end == null) {
            c.getSource().sendFailure(Component.literal("No End"));
            return 0;
        }
        String said = does.apply(end);
        c.getSource().sendSuccess(() -> Component.literal(said), false);
        return 1;
    }

    private static int weatherHere(CommandContext<CommandSourceStack> c) {
        CommandSourceStack src = c.getSource();
        ServerLevel end = src.getServer().getLevel(Level.END);
        Vec3 at = src.getPosition();
        var cl = end == null || src.getLevel() != end ? null : io.github.rowena151.endoverhaul.domain.Domains.livingAt(end, at.x, at.z);
        if (cl == null) {
            src.sendFailure(Component.literal("You are not in a living domain"));
            return 0;
        }
        var data = io.github.rowena151.endoverhaul.weather.DomainWeather.get(src.getServer());
        var st = data.state(cl);
        long now = end.getGameTime();
        var k = io.github.rowena151.endoverhaul.weather.DomainWeather.active(st, now, io.github.rowena151.endoverhaul.weather.WeatherMath.night(end.getDayTime()));
        String msg = "Domain " + cl + " (age " + String.format(java.util.Locale.ROOT, "%.1f", io.github.rowena151.endoverhaul.weather.DomainWeather.ageDays(end, cl))
                + " days): " + k.id() + (k == io.github.rowena151.endoverhaul.weather.WeatherKind.CLEAR
                        ? ", next roll allowed in " + Math.max(0, st.nextAllowed() - now) / 20 + " s"
                        : ", " + io.github.rowena151.endoverhaul.weather.WeatherMath.remaining(st, now) / 20 + " s left");
        src.sendSuccess(() -> Component.literal(msg), false);
        return k.ordinal();
    }

    private static int forceWeather(CommandContext<CommandSourceStack> c, boolean here, int seconds) {
        CommandSourceStack src = c.getSource();
        ServerLevel end = src.getServer().getLevel(Level.END);
        var k = io.github.rowena151.endoverhaul.weather.WeatherKind.byId(StringArgumentType.getString(c, "type"));
        if (end == null || k == null) {
            src.sendFailure(Component.literal(end == null ? "No End" : "Unknown weather; one of clear, dragon_storm, ember_fall, hush, mote_swarm"));
            return 0;
        }
        if (k == io.github.rowena151.endoverhaul.weather.WeatherKind.MOTE_SWARM && !io.github.rowena151.endoverhaul.weather.WeatherMath.night(end.getDayTime())) {
            src.sendFailure(Component.literal("A Mote Swarm comes only at night (it ends at dawn); set the time to night first"));
            return 0;
        }
        Object cell;
        long key;
        if (here) {
            Vec3 at = src.getPosition();
            var cl = src.getLevel() != end ? null : io.github.rowena151.endoverhaul.domain.Domains.livingAt(end, at.x, at.z);
            if (cl == null) {
                src.sendFailure(Component.literal("You are not in a living domain"));
                return 0;
            }
            cell = cl;
            key = cl.key();
        } else {
            CellPos cp = new CellPos(IntegerArgumentType.getInteger(c, "i"), IntegerArgumentType.getInteger(c, "j"));
            cell = cp;
            key = cp.key();
        }
        int ticks = seconds > 0 ? seconds * 20
                : io.github.rowena151.endoverhaul.weather.WeatherMath.duration(k, end.random.nextDouble(), EndOverhaulConfig.weatherTiming());
        io.github.rowena151.endoverhaul.weather.DomainWeather.force(end, key, k, ticks);
        String msg = "Domain " + cell + " weather: " + k.id() + (k == io.github.rowena151.endoverhaul.weather.WeatherKind.CLEAR ? "" : " for " + ticks / 20 + " s");
        src.sendSuccess(() -> Component.literal(msg), true);
        return 1;
    }
}
