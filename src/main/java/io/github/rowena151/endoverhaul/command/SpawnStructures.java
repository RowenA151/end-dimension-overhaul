package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SpawnConfig;
import io.github.rowena151.endoverhaul.config.WellAgeConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.structure.ArrivalCourtPiece;
import io.github.rowena151.endoverhaul.structure.ArrivalRoomPiece;
import io.github.rowena151.endoverhaul.structure.DungeonIslandPiece;
import io.github.rowena151.endoverhaul.structure.EnderRelayPiece;
import io.github.rowena151.endoverhaul.structure.EyrieSpirePiece;
import io.github.rowena151.endoverhaul.structure.FirstWellPiece;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece;
import io.github.rowena151.endoverhaul.structure.ObsidianQuarryPiece;
import io.github.rowena151.endoverhaul.structure.RiftCryptPiece;
import io.github.rowena151.endoverhaul.structure.RiftWaystonePiece;
import io.github.rowena151.endoverhaul.structure.StrongholdCampPiece;
import io.github.rowena151.endoverhaul.structure.StrongholdKind;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import io.github.rowena151.endoverhaul.structure.XpAltarPiece;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/**
 * {@code /endoverhaul spawn}: builds a structure at a spot, from chat. Most of the mod's structures only start in the one
 * chunk the seeded lattice picks, so vanilla {@code /place structure} can't put them anywhere else; this builds their
 * pieces straight at the spot (the floor at the given y, or for a buried one its way in at your feet), loads the
 * chunks they touch and post-processes each, as {@code /place} does. Any other structure id goes through the
 * structure's own placement, as {@code /place structure} would, but loads the chunks first.
 * <p>
 * {@code /endoverhaul spawn} lists what can be spawned (click one to spawn it at your feet);
 * {@code /endoverhaul spawn <structure> [pos] [variant]} spawns one.
 * <p>
 * A copy is never part of the Rift network: a lattice gate half it builds (an arrival room's) is given a pair of its own
 * that leads nowhere, so touching it never moves the real half; a rift piece's half carries an extra-gate number no plan
 * has.
 */
public final class SpawnStructures {
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(
            id -> Component.literal("No structure " + id + " (see /endoverhaul spawn for the mod's own)"));
    private static final DynamicCommandExceptionType BAD_VARIANT = new DynamicCommandExceptionType(v -> Component.literal("Variants: " + v));
    private static final DynamicCommandExceptionType TOO_BIG = new DynamicCommandExceptionType(
            n -> Component.literal("That would touch " + n + " chunks, more than spawnCommand.maxChunks (" + SpawnConfig.maxChunks() + ")"));
    private static final DynamicCommandExceptionType FAILED = new DynamicCommandExceptionType(
            id -> Component.literal(id + " found no place to start here (it may be tied to the world's lattice: a live dragon's cell)"));
    private static final DynamicCommandExceptionType LATTICE_BOUND = new DynamicCommandExceptionType(id -> Component.literal(id
            + " is tied to the lattice (a real Eyrie or Rift Gate) and can't be spawned elsewhere; /endoverhaul spawn lists what can"));
    private static final SimpleCommandExceptionType OUT_OF_WORLD = new SimpleCommandExceptionType(Component.literal("That spot is outside the world"));
    /** Extra-gate numbers from here up are never planned ({@link RiftExtras#MAX} is far below): a spawned rift half's own. */
    private static final int SPAWNED_GATE_N = 1000;

    private SpawnStructures() {}

    /** What one spawn has to work with, and the chunks its pieces reserve (capped by {@code spawnCommand.maxChunks}). */
    static final class Job {
        final ServerLevel level;
        final BlockPos pos;
        final String variant;
        final RandomSource random;
        final long seed;
        final Set<Long> chunks = new LinkedHashSet<>();

        Job(ServerLevel level, BlockPos pos, String variant) {
            this.level = level;
            this.pos = pos;
            this.variant = variant;
            this.random = level.getRandom();
            this.seed = level.getSeed();
        }

        /** Adds the chunks {@code box} touches; refuses past the cap before anything is loaded. */
        void reserve(BoundingBox box) throws CommandSyntaxException {
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                    chunks.add(ChunkPos.asLong(cx, cz));
                    if (chunks.size() > SpawnConfig.maxChunks()) throw TOO_BIG.create(countChunks(box));
                }
        }

        private int countChunks(BoundingBox box) {
            Set<Long> all = new LinkedHashSet<>(chunks);
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) all.add(ChunkPos.asLong(cx, cz));
            return all.size();
        }

        /** The variant asked for, or one of {@code options} at random. */
        String pick(List<String> options) {
            return variant != null ? variant : options.get(random.nextInt(options.size()));
        }

        /** The nearest lattice satellite (any extra gate needs one to name). */
        io.github.rowena151.endoverhaul.lattice.Satellite satellite() {
            ClusterLattice l = EndLattice.get(level.getServer());
            int e = l.settings().endScale();
            return l.nearestSatellite(pos.getX() / (double) e, pos.getZ() / (double) e);
        }

        /** An extra gate of {@code kind} no plan has, its half on {@code side} at (x, z), the other half 48 blocks east or west. */
        RiftExtras.Extra extra(RiftExtras.Kind kind, int side, int x, int z) {
            int n = SPAWNED_GATE_N + Math.floorMod(Long.hashCode(BlockPos.asLong(x, pos.getY(), z) * 31 + random.nextInt()), 1_000_000);
            return side == 0 ? new RiftExtras.Extra(satellite(), n, kind, x, z, x + 48, z) : new RiftExtras.Extra(satellite(), n, kind, x - 48, z, x, z);
        }
    }

    /** What a builder made: the pieces and the variant they are (shown in chat). */
    record Plan(List<StructurePiece> pieces, String variant) {}

    @FunctionalInterface
    interface Builder {
        Plan build(Job job) throws CommandSyntaxException;
    }

    /**
     * One spawnable: its name, the registered structure its pieces belong to (for the start written into the chunks;
     * null if none), what it is, its variants (the first is the default where one is fixed) and how it is built.
     */
    record Spawnable(String name, String structure, String what, List<String> variants, Builder builder) {}

    private static final Map<String, Spawnable> SPAWNABLE = new LinkedHashMap<>();

    private static void add(String name, String structure, String what, List<String> variants, Builder b) {
        SPAWNABLE.put(name, new Spawnable(name, structure, what, variants, b));
    }

    static {
        add("xp_altar", "xp_altar", "A ruined XP Altar site, its floor where you stand: ring, chapel or henge (random), turned a random way.",
                List.of("ring", "chapel", "henge"), j -> {
                    String v = j.pick(List.of("ring", "chapel", "henge"));
                    int variant = List.of("ring", "chapel", "henge").indexOf(v);
                    return new Plan(List.of(new XpAltarPiece(j.pos, j.seed, variant, j.random.nextInt(4))), v);
                });
        add("ender_relay", "ender_relay", "An Ender Relay shrine, the Relay where you stand (its shape, a needle, a claw or a fallen needle, comes from the spot).", List.of(),
                j -> new Plan(List.of(new EnderRelayPiece(j.pos, j.seed)), ""));
        add("first_well", "first_well", "A First well (the First's portal) centred where you stand, level with your feet; "
                + "its age from the spot unless given, or raised on an islet.", List.of("border", "common", "old", "islet"), j -> {
                    BlockPos c = j.pos;
                    if ("islet".equals(j.variant)) return new Plan(List.of(new FirstWellPiece(c, j.seed, true, FirstWellSites.Age.COMMON)), "islet");
                    FirstWellSites.Age age = j.variant == null ? WellAgeConfig.age(j.seed, c.getX(), c.getZ())
                            : FirstWellSites.Age.valueOf(j.variant.toUpperCase(Locale.ROOT));
                    return new Plan(List.of(new FirstWellPiece(c, j.seed, false, age, FirstWellPiece.ALL_SIDES)), age.name().toLowerCase(Locale.ROOT));
                });
        add("keeper_dungeon", "keeper_dungeon", "The Keeper's dungeon: buried (default) puts its shaft's mouth two blocks south of you, the "
                + "dungeon under it; here puts you on the corridor floor at the shaft's foot.", List.of("buried", "here"), j -> {
                    String v = j.variant == null ? "buried" : j.variant;
                    int top = KeeperDungeonPiece.CEILING + EndOverhaulConfig.keeperDungeonCover() + 1;
                    BlockPos origin = v.equals("here") ? j.pos.offset(-11, -1, -6) : j.pos.offset(-11, -top, 2);
                    return new Plan(List.of(new KeeperDungeonPiece(origin, j.seed, top, j.random.nextInt())), v); // the mural is picked modulo the designs
                });
        add("obsidian_quarry", "obsidian_quarry", "A First quarry: the terraced pit cut down from your feet, its rim at your level.", List.of(),
                j -> new Plan(List.of(new ObsidianQuarryPiece(j.pos.below(), j.seed)), ""));
        add("threshold_stronghold", "threshold_stronghold", "A Threshold Stronghold buried under you, its stair's mouth at your feet: "
                + "camp (default: a survey camp's), bare (the same without its camp), sealed (far down, no way in), hold (Vindicators') or study "
                + "(an Evoker's). Its side rooms come from the spot.",
                List.of("camp", "bare", "sealed", "hold", "study"), SpawnStructures::stronghold);
        add("arrival_room", "arrival_room", "An arrival room, its floor under your feet: a satellite's ruin (default) or the Eyrie's landing "
                + "(its gate halves are left out: they stand round a real Eyrie).", List.of("satellite", "eyrie"), j -> {
                    String v = j.variant == null ? "satellite" : j.variant;
                    return new Plan(List.of(new ArrivalRoomPiece(j.pos.below(), j.seed, v.equals("eyrie"))), v);
                });
        add("eyrie_landing", "eyrie_landing", "The Eyrie's landing round its portal, its floor under your feet (same as arrival_room eyrie).",
                List.of(), j -> new Plan(List.of(new ArrivalRoomPiece(j.pos.below(), j.seed, true)), ""));
        add("arrival_court", "arrival_room", "An arrival court (the First's old landing and its Wayfinder stone) centred where you stand, "
                + "its avenue running back north.", List.of(), j -> new Plan(List.of(new ArrivalCourtPiece(j.pos, j.seed, 0)), ""));
        add("eyrie_spire", "eyrie_spire", "The Eyrie Spire with its vault, its centre on the ground where you stand (no Rift Gate shrines).",
                List.of(), j -> new Plan(List.of(new EyrieSpirePiece(j.pos, j.seed, new int[0], 0, 0)), ""));
        add("rift_waystone", "rift_outpost", "An extra Rift Gate's waystone (near half), its floor under your feet: plain, keeper, well or "
                + "dungeon. Its gate leads nowhere.", List.of("plain", "keeper", "well", "dungeon"), j -> {
                    String v = j.variant == null ? "plain" : j.variant;
                    RiftExtras.Kind k = switch (v) {
                        case "keeper" -> RiftExtras.Kind.TARGET;
                        case "well" -> RiftExtras.Kind.WELL;
                        case "dungeon" -> RiftExtras.Kind.DUNGEON;
                        default -> RiftExtras.Kind.SHRINE;
                    };
                    BlockPos o = j.pos.below();
                    return new Plan(List.of(new RiftWaystonePiece(o, j.seed, j.extra(k, 0, o.getX(), o.getZ()), false, false)), v);
                });
        add("rift_shrine", "rift_outpost", "An extra Rift Gate's far shrine on its plinth, its floor under your feet (ground), or hanging on its "
                + "knot of End Stone (floating). Its gate leads nowhere.", List.of("ground", "floating"), j -> {
                    String v = j.variant == null ? "ground" : j.variant;
                    BlockPos o = j.pos.below();
                    return new Plan(List.of(new RiftWaystonePiece(o, j.seed, j.extra(RiftExtras.Kind.SHRINE, 1, o.getX(), o.getZ()), true,
                            v.equals("floating"))), v);
                });
        add("rift_crypt", "rift_outpost", "An extra Rift Gate's crypt, you on its gate chamber's floor, its stair climbing north. "
                + "Its gate leads nowhere.", List.of(), j -> {
                    BlockPos o = j.pos.below();
                    int top = Math.max(RiftCryptPiece.CEILING + 1, RiftCryptPiece.CEILING + EndOverhaulConfig.riftExtraCryptCover());
                    return new Plan(List.of(new RiftCryptPiece(o, j.seed, j.extra(RiftExtras.Kind.CRYPT, 1, o.getX(), o.getZ()), top)), "");
                });
        add("dungeon_island", "rift_outpost", "An offshoot dungeon's arena island (Trial Core, Trial Vault, the gate home on its north rim), "
                + "its floor under your feet; its look by the biome unless given. Its gate leads nowhere.",
                java.util.Arrays.stream(ArenaStyle.values()).map(a -> a.name().toLowerCase(Locale.ROOT)).toList(), j -> {
                    BlockPos o = j.pos.below();
                    var biome = j.level.getNoiseBiome(QuartPos.fromBlock(o.getX()), QuartPos.fromBlock(o.getY()), QuartPos.fromBlock(o.getZ()));
                    String here = biome.unwrapKey().map(k -> k.location().toString()).orElse("");
                    ArenaStyle look = j.variant != null ? ArenaStyle.valueOf(j.variant.toUpperCase(Locale.ROOT)) : ArenaStyle.of(here);
                    boolean alive = io.github.rowena151.endoverhaul.domain.Domains.life(j.level, o.getX(), o.getZ()) >= DungeonConfig.aliveLife();
                    int r = DungeonConfig.islandRadius();
                    var x = j.extra(RiftExtras.Kind.DUNGEON, 1, o.getX(), o.getZ() - (r - 2));
                    var cs = j.level.getChunkSource();
                    var ground = DungeonIslandPiece.Ground.sample(cs.getGenerator(), j.level, cs.randomState(), o.getX(), o.getZ(), DungeonIslandPiece.reach(r), DungeonConfig.arenaGroundStep());
                    return new Plan(List.of(new DungeonIslandPiece(o, j.seed, x, r, 0, -(r - 2), false, DungeonIslandPiece.Palette.of(here), ground, look, alive)), look.name().toLowerCase(Locale.ROOT));
                });
    }

    /** The names {@code /endoverhaul spawn} builds itself, in list order. */
    public static List<String> spawnable() {
        return List.copyOf(SPAWNABLE.keySet());
    }

    private static Plan stronghold(Job j) throws CommandSyntaxException {
        String v = j.variant == null ? "camp" : j.variant;
        StrongholdKind kind = StrongholdKind.of(v); // bare: a survey camp's stronghold
        int floor = j.pos.getY() - (kind == StrongholdKind.SEALED ? EndOverhaulConfig.strongholdDeepDepth() : ThresholdStrongholdPiece.DEPTH);
        // The stair's mouth (piece-local x 11, z 0) at your feet.
        BlockPos origin = new BlockPos(j.pos.getX() - 11, floor, j.pos.getZ());
        List<StructurePiece> pieces = new ArrayList<>();
        ThresholdStrongholdPiece main = new ThresholdStrongholdPiece(origin, j.seed, 0, kind);
        pieces.add(main);
        j.reserve(main.getBoundingBox());
        StrongholdCampPiece.Camp camp = v.equals("bare") ? null : StrongholdCampPiece.Camp.of(kind, j.seed, origin);
        if (camp != null) {
            int ground = floor + ThresholdStrongholdPiece.DEPTH + 1;
            // The camp's box first (it depends on its ground level only), so the cap is checked before its ground is read.
            j.reserve(new StrongholdCampPiece(new StrongholdCampPiece.Site(origin, ground, new int[0], false, camp), j.seed).getBoundingBox());
            pieces.add(new StrongholdCampPiece(StrongholdCampPiece.liveSite(origin, ground, camp, j.level), j.seed));
        }
        return new Plan(pieces, v);
    }

    // ---- the command ----

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        SuggestionProvider<CommandSourceStack> ids = (c, b) -> {
            Set<ResourceLocation> all = new LinkedHashSet<>();
            for (String n : SPAWNABLE.keySet()) all.add(EndOverhaul.id(n));
            all.addAll(c.getSource().registryAccess().registryOrThrow(Registries.STRUCTURE).keySet());
            return SharedSuggestionProvider.suggestResource(all, b);
        };
        SuggestionProvider<CommandSourceStack> variants = (c, b) -> {
            Spawnable s;
            try {
                s = ours(ResourceLocationArgument.getId(c, "structure"));
            } catch (IllegalArgumentException e) {
                s = null;
            }
            return s == null ? b.buildFuture() : SharedSuggestionProvider.suggest(s.variants(), b);
        };
        return Commands.literal("spawn").executes(SpawnStructures::list)
                .then(Commands.argument("structure", ResourceLocationArgument.id()).suggests(ids)
                        .executes(c -> spawn(c, BlockPos.containing(c.getSource().getPosition()), null))
                        .then(Commands.argument("variant", StringArgumentType.word()).suggests(variants)
                                .executes(c -> spawn(c, BlockPos.containing(c.getSource().getPosition()), StringArgumentType.getString(c, "variant"))))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(c -> spawn(c, BlockPosArgument.getBlockPos(c, "pos"), null))
                                .then(Commands.argument("variant", StringArgumentType.word()).suggests(variants)
                                        .executes(c -> spawn(c, BlockPosArgument.getBlockPos(c, "pos"), StringArgumentType.getString(c, "variant"))))));
    }

    /** One of ours, by bare name or {@code endoverhaul:} id (a bare name parses as {@code minecraft:}, which has none of these). */
    private static Spawnable ours(ResourceLocation id) {
        if (!id.getNamespace().equals(EndOverhaul.MODID) && !id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)) return null;
        return SPAWNABLE.get(id.getPath());
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        MutableComponent line = Component.literal("Spawn at your feet (click), or /endoverhaul spawn <structure> [pos] [variant]: ");
        boolean first = true;
        for (Spawnable s : SPAWNABLE.values()) {
            if (!first) line.append(Component.literal(", "));
            first = false;
            String hover = s.what() + (s.variants().isEmpty() ? "" : "\nVariants: " + String.join(", ", s.variants()));
            line.append(Component.literal(s.name()).withStyle(st -> st.withColor(ChatFormatting.GREEN).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/endoverhaul spawn " + s.name()))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover)))));
        }
        line.append(Component.literal(". Any other structure id (minecraft:end_city ...) is placed by its own rules.").withStyle(ChatFormatting.GRAY));
        c.getSource().sendSuccess(() -> line, false);
        return SPAWNABLE.size();
    }

    private static int spawn(CommandContext<CommandSourceStack> c, BlockPos pos, String variant) throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        if (!level.isInWorldBounds(pos)) throw OUT_OF_WORLD.create();
        ResourceLocation id = ResourceLocationArgument.getId(c, "structure");
        Spawnable s = ours(id);
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        String name;
        String shown;
        StructureStart start;
        Job job;
        if (s != null) {
            if (variant != null) {
                variant = variant.toLowerCase(Locale.ROOT);
                if (!s.variants().contains(variant)) throw BAD_VARIANT.create(s.variants().isEmpty() ? "none" : String.join(", ", s.variants()));
            }
            job = new Job(level, pos, variant);
            Plan plan = s.builder().build(job);
            Structure structure = registry.get(EndOverhaul.id(s.structure()));
            start = new StructureStart(structure, new ChunkPos(pos), 0, new PiecesContainer(plan.pieces()));
            name = s.name();
            shown = plan.variant().isEmpty() ? name : name + " (" + plan.variant() + ")";
        } else {
            Structure structure = registry.get(id);
            if (structure == null) throw UNKNOWN.create(id);
            // The mod's other structures (the Eyrie arena and pillars, rift outposts) are tied to the lattice: built by their
            // own placement they would carry real Rift Gate links and dragon data, so only the list above may be spawned.
            if (id.getNamespace().equals(EndOverhaul.MODID)) throw LATTICE_BOUND.create(id);
            if (variant != null) throw BAD_VARIANT.create("none");
            job = new Job(level, pos, null);
            var gen = level.getChunkSource().getGenerator();
            start = structure.generate(level.registryAccess(), gen, gen.getBiomeSource(), level.getChunkSource().randomState(),
                    level.getStructureManager(), level.getSeed(), new ChunkPos(pos), 0, level, b -> true);
            if (!start.isValid()) throw FAILED.create(id);
            name = id.toString();
            shown = name;
        }
        BoundingBox box = start.getBoundingBox();
        for (StructurePiece p : start.getPieces()) job.reserve(p.getBoundingBox());
        place(level, start, job.chunks, s != null);
        String what = shown;
        Component at = ComponentUtils.wrapInSquareBrackets(Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()))
                .withStyle(st -> st.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, pos.getX() + " " + pos.getY() + " " + pos.getZ()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy"))));
        int n = job.chunks.size();
        String size = box.getXSpan() + "×" + box.getYSpan() + "×" + box.getZSpan();
        src.sendSuccess(() -> Component.literal("Spawned " + what + " at ").append(at)
                .append(Component.literal(", " + size + " blocks (" + box.minX() + " " + box.minY() + " " + box.minZ() + " to " + box.maxX() + " "
                        + box.maxY() + " " + box.maxZ() + "), " + n + " chunk" + (n == 1 ? "" : "s"))), true);
        return start.getPieces().size();
    }

    /**
     * Loads every reserved chunk and builds the start in each, as {@code /place structure} does (a column-high box per
     * chunk); then frees any lattice gate half it built from the real pair, and writes the start into the chunks.
     */
    private static void place(ServerLevel level, StructureStart start, Set<Long> chunks, boolean ours) {
        var gen = level.getChunkSource().getGenerator();
        List<ChunkAccess> loaded = new ArrayList<>();
        for (long key : chunks) loaded.add(level.getChunk(ChunkPos.getX(key), ChunkPos.getZ(key)));
        for (ChunkAccess chunk : loaded) {
            ChunkPos cp = chunk.getPos();
            BoundingBox clip = new BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(), cp.getMinBlockZ(), cp.getMaxBlockX(),
                    level.getMaxBuildHeight(), cp.getMaxBlockZ());
            if (start.getStructure() != null) start.placeInChunk(level, level.structureManager(), gen, level.getRandom(), clip, cp);
            else {
                // No registered structure (a datapack took it out): the pieces alone, as placeInChunk would run them.
                BoundingBox first = start.getPieces().get(0).getBoundingBox();
                BlockPos pivot = new BlockPos(first.getCenter().getX(), first.minY(), first.getCenter().getZ());
                for (StructurePiece p : start.getPieces())
                    if (p.getBoundingBox().intersects(clip)) p.postProcess(level, level.structureManager(), gen, level.getRandom(), clip, cp, pivot);
            }
        }
        if (ours) detachGates(level, start, loaded);
        if (!SpawnConfig.registerStart() || start.getStructure() == null) return;
        ChunkAccess home = level.getChunk(start.getChunkPos().x, start.getChunkPos().z);
        if (home.getStartForStructure(start.getStructure()) != null) return; // never over a start already there
        home.setStartForStructure(start.getStructure(), start);
        home.setUnsaved(true);
        for (ChunkAccess chunk : loaded) {
            chunk.addReferenceForStructure(start.getStructure(), start.getChunkPos().toLong());
            chunk.setUnsaved(true);
        }
    }

    /**
     * A copy's lattice gate half (an arrival room's) would carry the real link's pair, and touching it would move the
     * real half to it: each is given a pair of its own, which no link holds, so it is a gate that leads nowhere.
     */
    private static void detachGates(ServerLevel level, StructureStart start, List<ChunkAccess> loaded) {
        BoundingBox box = start.getBoundingBox();
        for (ChunkAccess chunk : loaded)
            for (BlockPos p : List.copyOf(chunk.getBlockEntitiesPos())) {
                if (!box.isInside(p) || !(level.getBlockEntity(p) instanceof RiftGateBlockEntity be) || be.lattice() == null) continue;
                UUID own = UUID.nameUUIDFromBytes(("endoverhaul:spawned:" + level.getSeed() + ":" + p.asLong()).getBytes(StandardCharsets.UTF_8));
                be.set(own, be.side(), null);
            }
    }
}
