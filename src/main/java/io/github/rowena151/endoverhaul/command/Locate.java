package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import io.github.rowena151.endoverhaul.command.LocateStructures.Hit;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * {@code /endoverhaul locate}: finds things and puts a click-to-teleport button on each find.
 * <ul>
 * <li>{@code structure <overworld|end> [structure|#tag]}: structures that generate in that dimension (also the older
 * {@code locate <overworld|end> ...})</li>
 * <li>{@code biome <overworld|end> [biome|#tag]}: sampled on a worker thread, caves and the deep layer included</li>
 * <li>{@code poi <overworld|end> [type|#tag]}: points of interest (beds, job sites, the mod's wells and relays) in generated chunks</li>
 * <li>{@code block <block|#tag>}: blocks in loaded chunks; {@code entity [type|#tag]}: loaded mobs; both in your dimension</li>
 * <li>{@code doorway}: the nearest caves with a stray doorway into a Strayed Hall</li>
 * <li>{@code migration}: the nearest Skyray flyways, Moonfish round, Skylance climb and Gloamfish undertow, and which way they run</li>
 * <li>{@code domain}: dragon domains (Eyries and wild nests) with their state and life</li>
 * </ul>
 * With no target it lists the nearest of every kind. After the target: {@code near} (the default), {@code far} or a
 * number of blocks, then how many to list. Searches run a slice per tick ({@link LocateJobs}) and can be cancelled.
 */
public final class Locate {
    private Locate() {}

    static final DynamicCommandExceptionType NOT_HERE = new DynamicCommandExceptionType(
            o -> Component.literal(o + " is not found in that dimension"));
    static final SimpleCommandExceptionType NO_LEVEL = new SimpleCommandExceptionType(Component.literal("That dimension is not loaded"));
    static final DynamicCommandExceptionType TOO_MANY = new DynamicCommandExceptionType(o -> Component.literal("At most " + o + " results (locateCommand.maxCount)"));
    static final DynamicCommandExceptionType BAD_ID = new DynamicCommandExceptionType(o -> Component.literal("Unknown: " + o));

    /** How far a search reaches: the word said ("near", "far" or "custom") and the blocks it stands for. */
    public record Reach(String word, int blocks) {
        String label() {
            return word.equals("custom") ? Locate.blocks(blocks) : word + ", " + Locate.blocks(blocks);
        }

        /** What to put after the target to ask again with this reach. */
        String arg() {
            return word.equals("custom") ? Integer.toString(blocks) : word;
        }
    }

    /** One find, ready to print. */
    public record Found(String name, String hover, @Nullable String clickCommand, BlockPos pos, boolean hasY, double distance,
            String teleport) {}

    @FunctionalInterface
    interface Action {
        /** {@code count} is -1 when not given. */
        int run(CommandContext<CommandSourceStack> c, Reach reach, int count) throws CommandSyntaxException;
    }

    @FunctionalInterface
    interface ReachOf {
        Reach of(CommandContext<CommandSourceStack> c);
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        var root = Commands.literal("locate").executes(Locate::help);
        root.then(Commands.literal("cancel").executes(c -> {
            boolean had = LocateJobs.cancel(c.getSource());
            c.getSource().sendSuccess(() -> Component.literal(had ? "Search cancelled" : "No search is running"), false);
            return had ? 1 : 0;
        }));
        var structure = Commands.literal("structure");
        var biome = Commands.literal("biome");
        var poi = Commands.literal("poi");
        for (Dim d : Dim.values()) {
            structure.then(structureTree(Commands.literal(d.id), d));
            root.then(structureTree(Commands.literal(d.id), d)); // the older form, kept for muscle memory
            biome.then(withTarget(Commands.literal(d.id), "biome", Registries.BIOME, src -> biomeIds(src, d), src -> biomeTags(src, d),
                    (c, r, n) -> LocateBiomes.run(c, d, null, r), (c, r, n) -> LocateBiomes.run(c, d, result(c, "biome", Registries.BIOME), r),
                    LocateConfig::biomeNear, LocateConfig::biomeFar, false));
            poi.then(withTarget(Commands.literal(d.id), "type", Registries.POINT_OF_INTEREST_TYPE, src -> LocateLoaded.poiIds(src), src -> LocateLoaded.poiTags(src),
                    (c, r, n) -> LocateLoaded.pois(c, d, null, r, n), (c, r, n) -> LocateLoaded.pois(c, d, result(c, "type", Registries.POINT_OF_INTEREST_TYPE), r, n),
                    LocateConfig::poiNear, LocateConfig::poiFar, true));
            root.then(Commands.literal("goto").then(Commands.literal(d.id)
                    .then(Commands.literal("pos").then(Commands.argument("x", IntegerArgumentType.integer())
                            .then(Commands.argument("y", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
                                    .executes(c -> goTo(c, d, null, IntegerArgumentType.getInteger(c, "y")))))))
                    .then(Commands.argument("x", IntegerArgumentType.integer())
                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                    .executes(c -> goTo(c, d, null, null))
                                    .then(Commands.argument("structure", ResourceLocationArgument.id())
                                            .executes(c -> goTo(c, d, ResourceLocationArgument.getId(c, "structure"), null)))))));
        }
        root.then(structure).then(biome).then(poi);
        root.then(Commands.literal("block").then(withReach(Commands.argument("block", ResourceOrTagKeyArgument.resourceOrTagKey(Registries.BLOCK))
                .suggests(suggest(src -> src.getServer().registryAccess().registryOrThrow(Registries.BLOCK).keySet().stream(),
                        src -> src.getServer().registryAccess().registryOrThrow(Registries.BLOCK).getTagNames().map(t -> t.location()))),
                (c, r, n) -> LocateLoaded.blocks(c, result(c, "block", Registries.BLOCK), r, n), LocateConfig::blockNear, LocateConfig::blockFar, true)));
        root.then(withTarget(Commands.literal("entity"), "type", Registries.ENTITY_TYPE,
                src -> src.getServer().registryAccess().registryOrThrow(Registries.ENTITY_TYPE).keySet().stream(),
                src -> src.getServer().registryAccess().registryOrThrow(Registries.ENTITY_TYPE).getTagNames().map(t -> t.location()),
                (c, r, n) -> LocateLoaded.entities(c, null, r, n), (c, r, n) -> LocateLoaded.entities(c, result(c, "type", Registries.ENTITY_TYPE), r, n),
                LocateConfig::entityNear, LocateConfig::entityFar, true));
        root.then(Commands.literal("migration").executes(LocateMigrations::run));
        root.then(withReach(Commands.literal("aerie"), LocateAeries::run, LocateConfig::domainNear, LocateConfig::domainFar, true));
        root.then(Commands.literal("doorway").executes(LocateDoorways::run));
        root.then(withReach(Commands.literal("domain"), LocateDomains::run, LocateConfig::domainNear, LocateConfig::domainFar, true));
        return root;
    }

    private static <T> ResourceOrTagKeyArgument.Result<T> result(CommandContext<CommandSourceStack> c, String name,
            net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<T>> registry) throws CommandSyntaxException {
        return ResourceOrTagKeyArgument.getResourceOrTagKey(c, name, registry, BAD_ID);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> structureTree(LiteralArgumentBuilder<CommandSourceStack> n, Dim d) {
        return withTarget(n, "structure", Registries.STRUCTURE, src -> structureIds(src, d), src -> structureTags(src, d),
                (c, r, cnt) -> structures(c, d, null, r, cnt), (c, r, cnt) -> structures(c, d, result(c, "structure", Registries.STRUCTURE), r, cnt),
                LocateConfig::structureNear, LocateConfig::structureFar, true);
    }

    /**
     * {@code node [near|far|<blocks>]} (everything) and {@code node <target> [near|far|<blocks>] [count]}. The reach
     * comes before the target among the children, so a number is read as a reach, never as an id.
     */
    static <T extends ArgumentBuilder<CommandSourceStack, T>, R> T withTarget(T node, String argName,
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<R>> registry, Function<CommandSourceStack, Stream<ResourceLocation>> ids, Function<CommandSourceStack, Stream<ResourceLocation>> tags,
            Action all, Action one, IntSupplier near, IntSupplier far, boolean counted) {
        withReach(node, all, near, far, false);
        node.then(withReach(Commands.argument(argName, ResourceOrTagKeyArgument.resourceOrTagKey(registry))
                .suggests(suggest(ids, tags)), one, near, far, counted));
        return node;
    }

    static <T extends ArgumentBuilder<CommandSourceStack, T>> T withReach(T node, Action a, IntSupplier near, IntSupplier far, boolean counted) {
        node.executes(c -> a.run(c, new Reach("near", near.getAsInt()), -1));
        node.then(reachNode(Commands.literal("near"), c -> new Reach("near", near.getAsInt()), a, counted));
        node.then(reachNode(Commands.literal("far"), c -> new Reach("far", far.getAsInt()), a, counted));
        // Any positive number parses as a reach (so a number is never read as an id); it is held to the kind's far reach.
        node.then(reachNode(Commands.argument("blocks", IntegerArgumentType.integer(1)),
                c -> new Reach("custom", Math.max(16, Math.min(far.getAsInt(), IntegerArgumentType.getInteger(c, "blocks")))), a, counted));
        return node;
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T reachNode(T n, ReachOf r, Action a, boolean counted) {
        n.executes(c -> a.run(c, r.of(c), -1));
        if (counted) n.then(Commands.argument("count", IntegerArgumentType.integer(1)).executes(c -> {
            int count = IntegerArgumentType.getInteger(c, "count");
            if (count > LocateConfig.maxCount()) throw TOO_MANY.create(LocateConfig.maxCount());
            return a.run(c, r.of(c), count);
        }));
        return n;
    }

    static SuggestionProvider<CommandSourceStack> suggest(Function<CommandSourceStack, Stream<ResourceLocation>> ids,
            Function<CommandSourceStack, Stream<ResourceLocation>> tags) {
        return (c, b) -> {
            SharedSuggestionProvider.suggestResource(tags.apply(c.getSource()), b, "#");
            return SharedSuggestionProvider.suggestResource(ids.apply(c.getSource()), b);
        };
    }

    // ---- what each dimension offers

    @Nullable
    static ServerLevel levelOrNull(CommandSourceStack src, Dim d) {
        return src.getServer().getLevel(d.key);
    }

    static ServerLevel level(CommandSourceStack src, Dim d) throws CommandSyntaxException {
        ServerLevel level = levelOrNull(src, d);
        if (level == null) throw NO_LEVEL.create();
        return level;
    }

    private static Stream<ResourceLocation> structureIds(CommandSourceStack src, Dim d) {
        ServerLevel level = levelOrNull(src, d);
        return level == null ? Stream.empty() : LocateStructures.structuresIn(level).stream().map(h -> h.key().location());
    }

    private static Stream<ResourceLocation> structureTags(CommandSourceStack src, Dim d) {
        ServerLevel level = levelOrNull(src, d);
        if (level == null) return Stream.empty();
        var here = LocateStructures.structuresIn(level);
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTags()
                .filter(p -> here.stream().anyMatch(h -> h.is(p.getFirst())))
                .map(p -> p.getFirst().location());
    }

    static Set<Holder<net.minecraft.world.level.biome.Biome>> biomesIn(ServerLevel level) {
        return level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
    }

    private static Stream<ResourceLocation> biomeIds(CommandSourceStack src, Dim d) {
        ServerLevel level = levelOrNull(src, d);
        return level == null ? Stream.empty() : biomesIn(level).stream().flatMap(h -> h.unwrapKey().stream()).map(k -> k.location()).sorted();
    }

    private static Stream<ResourceLocation> biomeTags(CommandSourceStack src, Dim d) {
        ServerLevel level = levelOrNull(src, d);
        if (level == null) return Stream.empty();
        var here = biomesIn(level);
        return level.registryAccess().registryOrThrow(Registries.BIOME).getTags()
                .filter(p -> here.stream().anyMatch(h -> h.is(p.getFirst())))
                .map(p -> p.getFirst().location());
    }

    // ---- where a search starts

    /** The searcher's position in the target dimension: scaled across the dimension hierarchy, else the world origin. */
    static BlockPos originIn(CommandSourceStack src, Dim d) {
        var pos = src.getPosition();
        String from = src.getLevel().dimension().location().toString(), to = d.key.location().toString();
        if (from.equals(to)) return BlockPos.containing(pos);
        return EndOverhaulConfig.scale().scale(from, to, pos.x, pos.z)
                .map(xz -> BlockPos.containing(xz[0], 64, xz[1]))
                .orElse(BlockPos.ZERO);
    }

    /** Where a search starts, said in the output header. */
    static String from(CommandSourceStack src, Dim d, BlockPos origin) {
        boolean mapped = src.getLevel().dimension().equals(d.key) || !origin.equals(BlockPos.ZERO);
        return origin.getX() + ", " + origin.getZ() + (mapped ? "" : " (the world origin: your dimension does not map onto it)");
    }

    // ---- structures

    private static int structures(CommandContext<CommandSourceStack> c, Dim d, @Nullable ResourceOrTagKeyArgument.Result<Structure> target,
            Reach reach, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel level = level(src, d);
        BlockPos origin = originIn(src, d);
        List<Holder.Reference<Structure>> pick = LocateStructures.structuresIn(level);
        if (target != null) {
            pick = pick.stream().filter(target).toList();
            if (pick.isEmpty()) throw NOT_HERE.create(target.asPrintable());
        }
        int n = target == null ? 1 : count < 0 ? LocateConfig.defaultCount() : count;
        String what = target == null ? "every structure in " + d.label : pretty(target.asPrintable()) + " in " + d.label;
        String again = "/endoverhaul locate structure " + d.id + (target == null ? "" : " " + target.asPrintable());
        LocateJobs.start(new StructureJob(src, what, d, level, origin, pick, target, reach, n, again));
        return 1;
    }

    /** Several structure searches one after another (a tag, or every structure), sharing one check budget. */
    private static final class StructureJob extends LocateJobs.Job {
        private final Dim d;
        private final BlockPos origin;
        private final List<LocateStructures.Search> searches = new ArrayList<>();
        @Nullable private final ResourceOrTagKeyArgument.Result<Structure> target;
        private final Reach reach;
        private final int count;
        private final String again;
        private int at;

        StructureJob(CommandSourceStack src, String what, Dim d, ServerLevel level, BlockPos origin, List<Holder.Reference<Structure>> pick,
                @Nullable ResourceOrTagKeyArgument.Result<Structure> target, Reach reach, int count, String again) {
            super(src, what);
            this.d = d;
            this.origin = origin;
            this.target = target;
            this.reach = reach;
            this.count = count;
            this.again = again;
            // Each structure has a budget of its own, so one that runs out can't leave the rest unsearched.
            int each = target == null || pick.size() > 1 ? LocateConfig.overviewChecks() : LocateConfig.structureChecks();
            for (var s : pick)
                searches.add(new LocateStructures.Search(level, s, origin, count, reach.blocks(), new int[] {each}, LocateConfig.structureMaxRings()));
        }

        @Override
        protected boolean step(long deadline) {
            while (at < searches.size()) {
                if (!searches.get(at).step(deadline)) return false;
                at++;
                if (System.nanoTime() > deadline) return at >= searches.size();
            }
            return true;
        }

        @Override
        protected double progress() {
            return searches.isEmpty() ? 1 : (at + (at < searches.size() ? searches.get(at).progress() : 0)) / searches.size();
        }

        @Override
        protected void report(boolean partial) {
            List<Found> found = new ArrayList<>();
            List<ResourceLocation> missing = new ArrayList<>(), unfinished = new ArrayList<>();
            boolean cut = partial;
            for (var s : searches) {
                var hits = s.result();
                ResourceLocation id = s.structure().unwrapKey().orElseThrow().location();
                cut |= s.cut();
                if (hits.isEmpty()) (s.cut() || partial ? unfinished : missing).add(id);
                for (Hit h : hits) found.add(structureFound(d, h));
            }
            found.sort(Comparator.comparingDouble(Found::distance));
            if (target != null && found.size() > count) found = found.subList(0, count);
            String title = target == null ? "Nearest structures in " + d.label : "Nearest " + pretty(target.asPrintable()) + " in " + d.label;
            send(source, title, from(source, d, origin), reach, cut, origin, found, again, count);
            if (target == null && !missing.isEmpty()) sendMissing(source, reach, missing, id -> "/endoverhaul locate structure " + d.id + " " + id);
            if (target == null && !unfinished.isEmpty()) sendUnfinished(source, unfinished, id -> "/endoverhaul locate structure " + d.id + " " + id);
        }
    }

    private static Found structureFound(Dim d, Hit h) {
        ResourceLocation id = h.structure().unwrapKey().orElseThrow().location();
        String xz = h.pos().getX() + " " + h.pos().getZ();
        return new Found(pretty(id), id + "\nClick for the nearest " + LocateConfig.defaultCount(), "/endoverhaul locate structure " + d.id + " " + id,
                h.pos(), false, h.distance(), "/endoverhaul locate goto " + d.id + " " + xz + " " + id);
    }

    // ---- printing

    /** Prints a header and a line per find, or says none was found and offers the far search. */
    static void send(CommandSourceStack src, String title, String fromText, Reach reach, boolean partial, BlockPos origin, List<Found> found,
            String again, int count) {
        if (found.isEmpty()) {
            MutableComponent none = Component.literal("None found: " + title.replaceFirst("^Nearest ", "") + ", within " + reach.label() + " of " + fromText
                    + (partial ? " (the search stopped early: out of checks or time)" : "") + ". ").withStyle(ChatFormatting.GRAY);
            if (!reach.word().equals("far") || partial) none.append(button("[Search far]", "Search out to " + blocks(reachFar(again)), again + " far"));
            src.sendFailure(none);
            return;
        }
        MutableComponent head = Component.literal(title + " from " + fromText + " (" + reach.label() + (partial ? ", stopped early: out of checks or time" : "") + "):")
                .withStyle(ChatFormatting.GOLD);
        if (!reach.word().equals("far")) head.append(Component.literal(" ")).append(button("[Far]", "Search farther", again + " far"));
        src.sendSuccess(() -> head, false);
        for (Found f : found) src.sendSuccess(() -> line(origin, f), false);
    }

    /** The far reach for the kind a command string asks about (for the button's hover). */
    private static int reachFar(String again) {
        String k = again.replace("/endoverhaul locate ", "");
        if (k.startsWith("biome")) return LocateConfig.biomeFar();
        if (k.startsWith("poi")) return LocateConfig.poiFar();
        if (k.startsWith("block")) return LocateConfig.blockFar();
        if (k.startsWith("entity")) return LocateConfig.entityFar();
        if (k.startsWith("domain") || k.startsWith("aerie")) return LocateConfig.domainFar();
        return LocateConfig.structureFar();
    }

    /** "Not found within ...: A, B, C", each name a far search for it. */
    static void sendMissing(CommandSourceStack src, Reach reach, List<ResourceLocation> missing, Function<ResourceLocation, String> command) {
        MutableComponent none = Component.literal("Not found within " + blocks(reach.blocks()) + " (click one to search far): ").withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < missing.size(); i++) {
            if (i > 0) none.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            ResourceLocation id = missing.get(i);
            none.append(Component.literal(pretty(id)).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command.apply(id) + " far"))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(id + "\nClick to search far")))));
        }
        src.sendSuccess(() -> none, false);
    }

    /** "Not searched to the end: A, B", each name its own search (with the whole budget for one structure). */
    static void sendUnfinished(CommandSourceStack src, List<ResourceLocation> ids, Function<ResourceLocation, String> command) {
        MutableComponent none = Component.literal("Not searched to the end (ran out of checks or time; click one to search it alone): ")
                .withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) none.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            ResourceLocation id = ids.get(i);
            none.append(Component.literal(pretty(id)).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command.apply(id)))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(id + "\nClick to search for it alone")))));
        }
        src.sendSuccess(() -> none, false);
    }

    /** "Name  1,234 blocks NE  x 100 y 40 z -40  [Teleport]". */
    static Component line(BlockPos origin, Found f) {
        MutableComponent out = Component.literal(" ");
        Style name = Style.EMPTY.withColor(ChatFormatting.AQUA).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(f.hover())));
        if (f.clickCommand() != null) name = name.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, f.clickCommand()));
        out.append(Component.literal(f.name()).withStyle(name)).append(Component.literal("  "));
        out.append(Component.literal(blocks((int) Math.round(f.distance())) + " " + compass(origin, f.pos())).withStyle(ChatFormatting.WHITE));
        out.append(Component.literal("  "));
        String coords = f.hasY() ? f.pos().getX() + " " + f.pos().getY() + " " + f.pos().getZ() : f.pos().getX() + " ~ " + f.pos().getZ();
        String shown = f.hasY() ? "x " + f.pos().getX() + " y " + f.pos().getY() + " z " + f.pos().getZ() : "x " + f.pos().getX() + " z " + f.pos().getZ();
        out.append(Component.literal(shown).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, coords))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy")))));
        out.append(Component.literal("  "));
        out.append(button("[Teleport]", "Teleport there", f.teleport()).withStyle(ChatFormatting.GREEN));
        return out;
    }

    static MutableComponent button(String text, String hover, String command) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(ChatFormatting.YELLOW).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
    }

    static String blocks(int n) {
        return String.format(Locale.ROOT, "%,d blocks", n);
    }

    /** One of the eight compass points from {@code from} toward {@code to} (north is -z); "here" when on top of it. */
    static String compass(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        if (dx * (long) dx + dz * (long) dz < 4) return "here";
        double a = Math.toDegrees(Math.atan2(dx, -dz)); // 0 = north, 90 = east
        String[] points = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return points[(int) Math.floorMod(Math.round(a / 45.0), 8)];
    }

    /** {@code minecraft:village_plains} or {@code #minecraft:village} -> "Village Plains" / "#Village". */
    static String pretty(String printable) {
        boolean tag = printable.startsWith("#");
        ResourceLocation id = ResourceLocation.parse(tag ? printable.substring(1) : printable);
        return (tag ? "#" : "") + LocateStructures.pretty(id);
    }

    static String pretty(ResourceLocation id) {
        return LocateStructures.pretty(id);
    }

    private static int help(CommandContext<CommandSourceStack> c) {
        CommandSourceStack src = c.getSource();
        src.sendSuccess(() -> Component.literal("Locate (add near, far or a number of blocks after the target; click to run):").withStyle(ChatFormatting.GOLD), false);
        String[][] rows = {
                {"structure end", "Nearest of every End structure"},
                {"structure overworld", "Nearest of every Overworld structure"},
                {"biome end", "Nearest of every End biome, caves included"},
                {"biome overworld", "Nearest of every Overworld biome"},
                {"poi end", "Points of interest (wells, relays, beds, job sites) in generated chunks"},
                {"entity", "Nearest loaded mob of each kind in your dimension"},
                {"migration", "The nearest skyfish migration routes"},
                {"doorway", "The nearest stray doorways, in caves that hold one"},
                {"domain", "Dragon domains: Eyries and wild nests, with their state"},
                {"aerie", "The nearest Elder Aeries, the dungeons in the High Roosts"}};
        for (String[] r : rows)
            src.sendSuccess(() -> Component.literal(" ").append(button("/endoverhaul locate " + r[0], r[1], "/endoverhaul locate " + r[0]).withStyle(ChatFormatting.AQUA))
                    .append(Component.literal("  " + r[1]).withStyle(ChatFormatting.GRAY)), false);
        src.sendSuccess(() -> Component.literal(" /endoverhaul locate block <block|#tag> [near|far|blocks] [count]  Blocks in loaded chunks")
                .withStyle(ChatFormatting.GRAY), false);
        src.sendSuccess(() -> Component.literal(" ").append(button("/endoverhaul spawn", "List the structures you can build here", "/endoverhaul spawn")
                .withStyle(ChatFormatting.AQUA)).append(Component.literal("  Build one of the mod's structures where you stand").withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    // ---- the [Teleport] button

    /**
     * {@code goto <dim> <x> <z> [structure]}: lands on solid ground at (or next to) the spot, the structure's middle when
     * it is given. {@code goto <dim> pos <x> <y> <z>}: an underground find (a cave biome, a point of interest) gets room
     * to stand near that height; a find in the open gets the ground there.
     */
    static int goTo(CommandContext<CommandSourceStack> c, Dim d, @Nullable ResourceLocation structureId, @Nullable Integer y) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = level(src, d);
        int x = IntegerArgumentType.getInteger(c, "x"), z = IntegerArgumentType.getInteger(c, "z");
        BoundingBox box = null;
        if (structureId != null) {
            var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOptional(structureId);
            if (structure.isPresent()) {
                ChunkAccess chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), structure.get(), chunk);
                if (start != null && start.isValid()) {
                    box = start.getBoundingBox();
                    x = box.getCenter().getX();
                    z = box.getCenter().getZ();
                }
            }
        }
        int radius = LocateConfig.groundRadius();
        Optional<BlockPos> room = y == null ? Optional.empty() : LocateStructures.findRoomNear(level, x, y, z, LocateConfig.standReach());
        Optional<BlockPos> ground = room.isPresent() ? room : LocateStructures.findGround(level, x, z, radius);
        BlockPos to;
        boolean floating = ground.isEmpty();
        if (floating && box == null && d == Dim.END) {
            src.sendFailure(Component.literal("No ground within " + radius + " blocks of " + x + ", " + z + " in the End; not teleporting over the void"));
            return 0;
        }
        if (floating) to = new BlockPos(x, box != null ? Math.min(level.getMaxBuildHeight() - 2, box.maxY() + 2)
                : Math.min(level.getMaxBuildHeight() - 2, Math.max(level.getSeaLevel(), LocateConfig.noGroundY())), z);
        else to = ground.get();
        player.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());
        player.resetFallDistance();
        if (floating) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * LocateConfig.slowFallSeconds()));
        String where = String.format(Locale.ROOT, "%d %d %d in %s", to.getX(), to.getY(), to.getZ(), d.label);
        String what = structureId == null ? "" : " (" + pretty(structureId) + ")";
        String note = floating ? ". No ground found nearby: you have Slow Falling"
                : box != null && box.maxY() < to.getY() - 6 ? ". It is underground, between y " + box.minY() + " and " + box.maxY() : "";
        src.sendSuccess(() -> Component.literal("Teleported to " + where + what + note), true);
        return 1;
    }
}
