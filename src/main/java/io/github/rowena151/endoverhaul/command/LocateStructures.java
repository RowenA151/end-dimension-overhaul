package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * {@code /endoverhaul locate <overworld|end> [structure] [count]}: finds structures in one of the two dimensions only
 * (only structures that can generate there are offered), lists the nearest ones by distance and puts a click-to-teleport
 * button on each. With no structure it lists the nearest of every structure in that dimension.
 * {@code /endoverhaul locate goto <dimension> <x> <z> [structure]} is what the button runs: it lands you on solid ground
 * at (or next to) the structure.
 */
public final class LocateStructures {
    /** How far the every-structure overview looks (blocks); a single-structure search goes as far as vanilla /locate. */
    static final int OVERVIEW_BLOCKS = 6000;
    /** Region rings a single-structure search may scan, like vanilla /locate's radius of 100. */
    static final int MAX_RINGS = 100;
    /** Stops a search for a rare structure before it stalls the server for long (one structure). */
    static final int MAX_CHECKS = 6000;
    /** The same cap shared by every structure of an overview, which runs in one server tick. */
    static final int OVERVIEW_CHECKS = 2000;
    /** How far {@code goto} looks for ground around the structure. */
    public static final int GROUND_RADIUS = 32;

    private static final DynamicCommandExceptionType NOT_HERE = new DynamicCommandExceptionType(
            o -> Component.literal(o + " does not generate in that dimension"));
    private static final SimpleCommandExceptionType NO_LEVEL = new SimpleCommandExceptionType(Component.literal("That dimension is not loaded"));

    /** The two dimensions players may pick from. */
    public enum Dim {
        OVERWORLD("overworld", Level.OVERWORLD, "the Overworld"),
        END("end", Level.END, "the End");

        final String id;
        final ResourceKey<Level> key;
        final String label;

        Dim(String id, ResourceKey<Level> key, String label) {
            this.id = id;
            this.key = key;
            this.label = label;
        }
    }

    /** One found structure: its locate position (start chunk, like vanilla /locate) and horizontal distance. */
    public record Hit(Holder<Structure> structure, BlockPos pos, double distance) {}

    private LocateStructures() {}

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        var root = Commands.literal("locate");
        for (Dim d : Dim.values()) {
            root.then(Commands.literal(d.id)
                    .executes(c -> overview(c, d))
                    .then(Commands.argument("structure", ResourceLocationArgument.id())
                            .suggests((c, b) -> {
                                ServerLevel level = c.getSource().getServer().getLevel(d.key);
                                return level == null ? b.buildFuture()
                                        : SharedSuggestionProvider.suggestResource(structuresIn(level).stream().map(h -> h.key().location()), b);
                            })
                            .executes(c -> single(c, d, 5))
                            .then(Commands.argument("count", IntegerArgumentType.integer(1, 20))
                                    .executes(c -> single(c, d, IntegerArgumentType.getInteger(c, "count"))))));
            root.then(Commands.literal("goto").then(Commands.literal(d.id)
                    .then(Commands.argument("x", IntegerArgumentType.integer())
                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                    .executes(c -> goTo(c, d, null))
                                    .then(Commands.argument("structure", ResourceLocationArgument.id())
                                            .executes(c -> goTo(c, d, ResourceLocationArgument.getId(c, "structure"))))))));
        }
        return root;
    }

    /** Every structure that has a placement in this level, which is exactly what can generate there. */
    public static List<Holder.Reference<Structure>> structuresIn(ServerLevel level) {
        var state = level.getChunkSource().getGeneratorState();
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).holders()
                .filter(h -> !state.getPlacementsForStructure(h).isEmpty())
                .sorted(Comparator.comparing(h -> h.key().location().toString()))
                .toList();
    }

    /**
     * The nearest {@code count} starts of a structure within {@code maxBlocks} (horizontally) of {@code origin}, nearest
     * first. Same checks as vanilla's nearest-structure search, but it keeps going past the first hit.
     */
    public static List<Hit> nearest(ServerLevel level, Holder<Structure> structure, BlockPos origin, int count, int maxBlocks) {
        return nearest(level, structure, origin, count, maxBlocks, new int[] {MAX_CHECKS});
    }

    /** As above, spending at most {@code budget[0]} presence checks (and lowering it by what was spent). */
    static List<Hit> nearest(ServerLevel level, Holder<Structure> structure, BlockPos origin, int count, int maxBlocks, int[] budget) {
        var state = level.getChunkSource().getGeneratorState();
        StructureManager sm = level.structureManager();
        List<Hit> hits = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        int[] checks = budget;
        for (StructurePlacement placement : state.getPlacementsForStructure(structure)) {
            if (placement instanceof ConcentricRingsStructurePlacement rings) {
                List<ChunkPos> positions = state.getRingPositionsFor(rings);
                if (positions == null) continue;
                positions.stream()
                        .sorted(Comparator.comparingDouble(cp -> horizontal(origin, cp.getMiddleBlockX(), cp.getMiddleBlockZ())))
                        .filter(cp -> horizontal(origin, cp.getMiddleBlockX(), cp.getMiddleBlockZ()) <= maxBlocks + 16)
                        .limit(count * 4L)
                        .forEach(cp -> check(level, sm, structure, placement, cp, origin, maxBlocks, hits, seen, checks));
            } else if (placement instanceof RandomSpreadStructurePlacement spread) {
                int spacing = spread.spacing();
                int rings = Math.min(MAX_RINGS, Math.max(1, (int) Math.ceil(maxBlocks / (spacing * 16.0)) + 1));
                int ox = SectionPos.blockToSectionCoord(origin.getX()), oz = SectionPos.blockToSectionCoord(origin.getZ());
                for (int r = 0; r <= rings && checks[0] > 0; r++) {
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                            ChunkPos cp = spread.getPotentialStructureChunk(state.getLevelSeed(), ox + spacing * dx, oz + spacing * dz);
                            check(level, sm, structure, placement, cp, origin, maxBlocks, hits, seen, checks);
                        }
                    // Ring r+1 starts at least (r * spacing) chunks away, less one cell for lattice satellites that sit
                    // outside their own cluster's cell: once that is past the count-th hit, stop.
                    if (enough(hits, count, Math.max(0, r - 1) * spacing * 16.0)) break;
                }
            } else {
                var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                        net.minecraft.core.HolderSet.direct(structure), origin, MAX_RINGS, false);
                if (found != null && horizontal(origin, found.getFirst().getX(), found.getFirst().getZ()) <= maxBlocks
                        && seen.add(ChunkPos.asLong(found.getFirst())))
                    hits.add(new Hit(structure, found.getFirst(), horizontal(origin, found.getFirst().getX(), found.getFirst().getZ())));
            }
        }
        hits.sort(Comparator.comparingDouble(Hit::distance));
        return hits.size() > count ? List.copyOf(hits.subList(0, count)) : hits;
    }

    private static boolean enough(List<Hit> hits, int count, double nextRingMin) {
        if (hits.size() < count) return false;
        double kth = hits.stream().mapToDouble(Hit::distance).sorted().skip(count - 1).findFirst().orElse(Double.MAX_VALUE);
        return kth <= nextRingMin;
    }

    private static void check(ServerLevel level, StructureManager sm, Holder<Structure> structure, StructurePlacement placement, ChunkPos cp,
            BlockPos origin, int maxBlocks, List<Hit> hits, Set<Long> seen, int[] checks) {
        if (!seen.add(cp.toLong())) return;
        BlockPos at = placement.getLocatePos(cp);
        double dist = horizontal(origin, at.getX(), at.getZ());
        if (dist > maxBlocks || checks[0] <= 0) return;
        checks[0]--;
        StructureCheckResult r = sm.checkStructurePresence(cp, structure.value(), placement, false);
        if (r == StructureCheckResult.START_NOT_PRESENT) return;
        if (r != StructureCheckResult.START_PRESENT) {
            ChunkAccess chunk = level.getChunk(cp.x, cp.z, ChunkStatus.STRUCTURE_STARTS);
            StructureStart start = sm.getStartForStructure(SectionPos.bottomOf(chunk), structure.value(), chunk);
            if (start == null || !start.isValid()) return;
        }
        hits.add(new Hit(structure, at, dist));
    }

    static double horizontal(BlockPos a, int x, int z) {
        double dx = a.getX() - x, dz = a.getZ() - z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** The searcher's position in the target dimension: scaled across the dimension hierarchy, else the origin. */
    /** Where a search starts, said in the output header. */
    private static String from(CommandSourceStack src, Dim d, BlockPos origin) {
        boolean mapped = src.getLevel().dimension().equals(d.key) || !origin.equals(BlockPos.ZERO);
        return origin.getX() + ", " + origin.getZ() + (mapped ? "" : " (the world origin: your dimension does not map onto it)");
    }

    private static BlockPos originIn(CommandSourceStack src, Dim d) {
        var pos = src.getPosition();
        String from = src.getLevel().dimension().location().toString(), to = d.key.location().toString();
        if (from.equals(to)) return BlockPos.containing(pos);
        return EndOverhaulConfig.scale().scale(from, to, pos.x, pos.z)
                .map(xz -> BlockPos.containing(xz[0], 64, xz[1]))
                .orElse(BlockPos.ZERO);
    }

    private static ServerLevel level(CommandSourceStack src, Dim d) throws CommandSyntaxException {
        ServerLevel level = src.getServer().getLevel(d.key);
        if (level == null) throw NO_LEVEL.create();
        return level;
    }

    private static int overview(CommandContext<CommandSourceStack> c, Dim d) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel level = level(src, d);
        BlockPos origin = originIn(src, d);
        List<Hit> found = new ArrayList<>();
        List<Holder.Reference<Structure>> missing = new ArrayList<>();
        int[] budget = {OVERVIEW_CHECKS};
        for (var s : structuresIn(level)) {
            var hits = nearest(level, s, origin, 1, OVERVIEW_BLOCKS, budget);
            if (hits.isEmpty()) missing.add(s);
            else found.add(hits.get(0));
        }
        found.sort(Comparator.comparingDouble(Hit::distance));
        src.sendSuccess(() -> Component.literal("Nearest structures in " + d.label + " from " + from(src, d, origin)
                + " (click a name for more of it):").withStyle(ChatFormatting.GOLD), false);
        for (Hit h : found) src.sendSuccess(() -> line(d, h, true), false);
        if (!missing.isEmpty()) {
            MutableComponent none = Component.literal("Not found within " + String.format(Locale.ROOT, "%,d", OVERVIEW_BLOCKS) + " blocks (click to search farther): ")
                    .withStyle(ChatFormatting.GRAY);
            for (int i = 0; i < missing.size(); i++) {
                if (i > 0) none.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                none.append(name(d, missing.get(i), true));
            }
            src.sendSuccess(() -> none, false);
        }
        return found.size();
    }

    private static int single(CommandContext<CommandSourceStack> c, Dim d, int count) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel level = level(src, d);
        ResourceLocation id = ResourceLocationArgument.getId(c, "structure");
        var structure = structuresIn(level).stream().filter(h -> h.key().location().equals(id)).findFirst()
                .orElseThrow(() -> NOT_HERE.create(id));
        BlockPos origin = originIn(src, d);
        List<Hit> hits = nearest(level, structure, origin, count, Integer.MAX_VALUE / 2);
        if (hits.isEmpty()) {
            src.sendFailure(Component.literal("No " + pretty(id) + " found near " + origin.getX() + ", " + origin.getZ() + " in " + d.label));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Nearest " + pretty(id) + " in " + d.label + " from " + from(src, d, origin) + ":")
                .withStyle(ChatFormatting.GOLD), false);
        for (Hit h : hits) src.sendSuccess(() -> line(d, h, false), false);
        return hits.size();
    }

    /** "Name  1,234 blocks  x 100 z -40  [Teleport]". */
    private static Component line(Dim d, Hit h, boolean withName) {
        ResourceLocation id = h.structure().unwrapKey().orElseThrow().location();
        MutableComponent out = Component.literal(" ");
        if (withName) out.append(name(d, h.structure(), false)).append(Component.literal("  "));
        out.append(Component.literal(String.format(Locale.ROOT, "%,d blocks", Math.round(h.distance()))).withStyle(ChatFormatting.WHITE));
        out.append(Component.literal("  "));
        String xz = h.pos().getX() + " " + h.pos().getZ();
        out.append(Component.literal("x " + h.pos().getX() + " z " + h.pos().getZ()).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, xz))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy")))));
        out.append(Component.literal("  "));
        out.append(Component.literal("[Teleport]").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/endoverhaul locate goto " + d.id + " " + xz + " " + id))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.literal("Teleport to this " + pretty(id) + " in " + d.label)))));
        return out;
    }

    /** A structure's name; clicking it searches for more of it. */
    private static MutableComponent name(Dim d, Holder<Structure> s, boolean missing) {
        ResourceLocation id = s.unwrapKey().orElseThrow().location();
        return Component.literal(pretty(id)).withStyle(Style.EMPTY.withColor(missing ? ChatFormatting.GRAY : ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/endoverhaul locate " + d.id + " " + id))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.literal(id + (missing ? "\nClick to search farther" : "\nClick for the nearest five")))));
    }

    /** {@code minecraft:village_plains} -> "Village Plains"; other mods' structures keep their namespace. */
    static String pretty(ResourceLocation id) {
        StringBuilder sb = new StringBuilder();
        for (String w : id.getPath().replace('/', '_').split("_")) {
            if (w.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        String ns = id.getNamespace();
        return ns.equals("minecraft") || ns.equals("endoverhaul") ? sb.toString() : sb + " (" + ns + ")";
    }

    private static int goTo(CommandContext<CommandSourceStack> c, Dim d, @Nullable ResourceLocation structureId) throws CommandSyntaxException {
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
        Optional<BlockPos> ground = findGround(level, x, z, GROUND_RADIUS);
        BlockPos to;
        boolean floating = ground.isEmpty();
        if (floating && box == null && d == Dim.END) {
            src.sendFailure(Component.literal("No ground within " + GROUND_RADIUS + " blocks of " + x + ", " + z + " in the End; not teleporting over the void"));
            return 0;
        }
        if (floating) to = new BlockPos(x, box != null ? Math.min(level.getMaxBuildHeight() - 2, box.maxY() + 2) : Math.max(level.getSeaLevel(), 100), z);
        else to = ground.get();
        player.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());
        player.resetFallDistance();
        if (floating) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 30));
        String where = String.format(Locale.ROOT, "%d %d %d in %s", to.getX(), to.getY(), to.getZ(), d.label);
        String what = structureId == null ? "" : " (" + pretty(structureId) + ")";
        String note = floating ? ". No ground found nearby: you have Slow Falling"
                : box != null && box.maxY() < to.getY() - 6 ? ". It is underground, between y " + box.minY() + " and " + box.maxY() : "";
        src.sendSuccess(() -> Component.literal("Teleported to " + where + what + note), true);
        return 1;
    }

    /**
     * Standing room on solid, non-liquid ground nearest to (x, z): the column itself, then rings every 8 blocks out to
     * {@code radius}. Loads (generates) the chunks it looks at.
     */
    public static Optional<BlockPos> findGround(ServerLevel level, int x, int z, int radius) {
        for (int r = 0; r <= radius; r += 8) {
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx += 8)
                for (int dz = -r; dz <= r; dz += 8) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    BlockPos p = standAt(level, x + dx, z + dz);
                    if (p != null && dx * dx + dz * dz < bestD) {
                        best = p;
                        bestD = dx * dx + dz * dz;
                    }
                }
            if (best != null) return Optional.of(best);
        }
        return Optional.empty();
    }

    @Nullable
    private static BlockPos standAt(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4); // generates it, so the heightmap is real
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() || y >= level.getMaxBuildHeight() - 2) return null;
        BlockPos feet = new BlockPos(x, y, z);
        var below = level.getBlockState(feet.below());
        if (!below.getFluidState().isEmpty() || !below.isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)) return null;
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) return null;
        return feet;
    }
}
