package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /endoverhaul locate goto <overworld|end> ...}, what the [Teleport] buttons run (and vanilla /locate's green
 * coordinates, {@code mixin/LocateCommandMixin}):
 * <ul>
 * <li>{@code biome <biome> <x> <z>}: well inside that biome at its own height, on level ground ({@link Landing})</li>
 * <li>{@code <x> <z> <structure>}: beside the structure, facing it; inside it when it is buried</li>
 * <li>{@code pos <x> <y> <z>}: the nearest room to stand, at any height</li>
 * <li>{@code <x> <z>}: the ground there; {@code air <x> <y> <z>}: that very spot, with Slow Falling</li>
 * </ul>
 */
public final class LocateGoto {
    private LocateGoto() {}

    static final String FLOATING = ". No ground found nearby: you have Slow Falling";
    /** Ground beside a structure at least this good is taken before a floor inside it ({@link Landing.Stand#quality}). */
    private static final double FAIR = 0.35;
    /** How far out from a structure's first piece you may be put, ring by ring, and how far above or below it. */
    private static final int[] BESIDE = {3, 6, 10, 16};
    private static final int BESIDE_UP = 10;
    /** The most pieces of a buried structure searched for a floor. */
    private static final int PIECES = 12;

    static LiteralArgumentBuilder<CommandSourceStack> node(Dim d) {
        return Commands.literal(d.id)
                .then(Commands.literal("biome").then(Commands.argument("biome", ResourceLocationArgument.id()).then(whole("x").then(whole("z")
                        .executes(c -> biome(c, d))))))
                .then(Commands.literal("pos").then(whole("x").then(whole("y").then(whole("z").executes(c -> pos(c, d))))))
                .then(Commands.literal("air").then(whole("x").then(whole("y").then(whole("z").executes(c -> air(c, d))))))
                .then(whole("x").then(whole("z").executes(c -> column(c.getSource(), d, x(c), z(c), ""))
                        .then(Commands.argument("structure", ResourceLocationArgument.id()).executes(c -> structure(c, d)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> whole(String name) {
        return Commands.argument(name, IntegerArgumentType.integer(-30_000_000, 30_000_000));
    }

    private static int x(CommandContext<CommandSourceStack> c) {
        return IntegerArgumentType.getInteger(c, "x");
    }

    private static int z(CommandContext<CommandSourceStack> c) {
        return IntegerArgumentType.getInteger(c, "z");
    }

    /** The command that lands you in a biome found at {@code at}. */
    public static String biomeCommand(Dim d, ResourceLocation biome, BlockPos at) {
        return "/endoverhaul locate goto " + d.id + " biome " + biome + " " + at.getX() + " " + at.getZ();
    }

    /** The command that lands you at a structure whose start is at {@code at}. */
    public static String structureCommand(Dim d, ResourceLocation structure, BlockPos at) {
        return "/endoverhaul locate goto " + d.id + " " + at.getX() + " " + at.getZ() + " " + structure;
    }

    /** The command that lands you by a point (a point of interest, a block). */
    public static String posCommand(Dim d, BlockPos at) {
        return "/endoverhaul locate goto " + d.id + " pos " + at.getX() + " " + at.getY() + " " + at.getZ();
    }

    // ---- a biome

    private static int biome(CommandContext<CommandSourceStack> c, Dim d) throws CommandSyntaxException {
        ServerLevel level = Locate.level(c.getSource(), d);
        ResourceLocation id = ResourceLocationArgument.getId(c, "biome");
        Holder<Biome> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(ResourceKey.create(Registries.BIOME, id))
                .orElseThrow(() -> Locate.BAD_ID.create(id));
        if (!Locate.biomesIn(level).contains(biome)) throw Locate.NOT_HERE.create(id);
        LocateJobs.start(new Land(c.getSource(), c.getSource().getPlayerOrException(), d, level, biome, Locate.pretty(id), x(c), z(c)));
        return 1;
    }

    /** Plans spots on a worker, then generates and looks at one a tick until one is good. */
    private static final class Land extends LocateJobs.Job {
        private final java.util.UUID who;
        private final Dim d;
        private final ServerLevel level;
        @Nullable private final Holder<Biome> biome;
        private final String name;
        private final int x, z;
        private final Landing.Plan plan;
        private final CompletableFuture<Void> work;
        private final Landing.Visit visit;

        Land(CommandSourceStack src, ServerPlayer player, Dim d, ServerLevel level, @Nullable Holder<Biome> biome, String name, int x, int z) {
            super(src, "a good spot in " + name);
            this.who = player.getUUID();
            this.d = d;
            this.level = level;
            this.biome = biome;
            this.name = name;
            this.x = x;
            this.z = z;
            this.plan = new Landing.Plan(level, biome, x, z);
            this.visit = new Landing.Visit(plan);
            this.work = CompletableFuture.runAsync(plan, LocateBiomes.pool());
        }

        @Override
        protected boolean step(long deadline) {
            if (!work.isDone()) return false;
            work.join(); // a plan that threw fails the search
            return visit.step();
        }

        @Override
        protected double progress() {
            return plan.progress();
        }

        @Override
        protected void stop() {
            super.stop();
            plan.cancelled = true;
        }

        @Override
        protected void report(boolean partial) {
            BlockPos to = visit.feet();
            if (to == null) {
                source.sendFailure(Component.literal("No safe ground in " + name + " within " + Locate.blocks(LocateConfig.landingRadius()) + " of " + x + ", " + z
                        + (partial ? " (the search ran out of time)" : "") + "; not teleporting"));
                return;
            }
            // dying or leaving the End meanwhile makes a new player of the same one
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(who);
            if (player == null || !player.isAlive()) {
                source.sendFailure(Component.literal("Not teleporting: you died meanwhile"));
                return;
            }
            boolean drop = visit.ground() != null && Landing.byADrop(level, to);
            arrive(player, level, to, null, drop);
            said(source, d, to, " (" + name + ")", visit.outside() ? ". There is no safe ground in it: this is the nearest beside it, above or below"
                    : visit.ground() == null ? ". It is all water here" : drop ? ". Mind the drop: you have Slow Falling" : "");
        }
    }

    // ---- a structure

    private static int structure(CommandContext<CommandSourceStack> c, Dim d) throws CommandSyntaxException {
        ServerLevel level = Locate.level(c.getSource(), d);
        ServerPlayer player = c.getSource().getPlayerOrException();
        ResourceLocation id = ResourceLocationArgument.getId(c, "structure");
        int x = x(c), z = z(c);
        String what = " (" + Locate.pretty(id) + ")";
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOptional(id).orElseThrow(() -> Locate.BAD_ID.create(id));
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), structure, chunk);
        if (start == null || !start.isValid()) return column(c.getSource(), d, x, z, what);
        Landing.Stand stand = by(level, start);
        BoundingBox box = box(start);
        if (stand != null) {
            arrive(player, level, stand.feet(), Vec3.atCenterOf(box.getCenter()), false);
            said(c.getSource(), d, stand.feet(), what, "");
            return 1;
        }
        BlockPos mid = box.getCenter();
        BlockPos water = new BlockPos(mid.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, mid.getX(), mid.getZ()) - 1, mid.getZ());
        if (water.getY() > box.maxY() && Landing.surface(level, water) != null) {
            arrive(player, level, water, null, false);
            said(c.getSource(), d, water, what, ". It is under water, below you");
            return 1;
        }
        BlockPos to = new BlockPos(mid.getX(), Math.min(level.getMaxBuildHeight() - 2, box.maxY() + 2), mid.getZ());
        Optional<BlockPos> ground = LocateStructures.findRoomNear(level, to.getX(), to.getY(), to.getZ(), LocateConfig.standReach())
                .or(() -> ground(level, mid.getX(), mid.getZ()));
        arrive(player, level, ground.orElse(to), null, ground.isEmpty());
        said(c.getSource(), d, ground.orElse(to), what, ground.isEmpty() ? FLOATING : "");
        return 1;
    }

    /** The structure's box as its pieces stand now (the start's own is kept from before they were built). */
    public static BoundingBox box(StructureStart start) {
        return BoundingBox.encapsulatingBoxes(start.getPieces().stream().map(StructurePiece::getBoundingBox)::iterator).orElseGet(start::getBoundingBox);
    }

    /** Where to stand for a structure: on the ground beside its first piece, else on a floor of its own; null when neither is found. */
    @Nullable
    public static Landing.Stand by(ServerLevel level, StructureStart start) {
        List<StructurePiece> pieces = start.getPieces();
        // Some pieces (igloos, shipwrecks, buried treasure) only learn their height as their chunk is made.
        Landing.load(level, pieces.getFirst().getBoundingBox().getCenter(), 8);
        BoundingBox box = box(start), first = pieces.getFirst().getBoundingBox();
        BlockPos mid = first.getCenter();
        int top = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mid.getX(), mid.getZ());
        boolean buried = top > box.maxY() + 2;
        // An igloo's first piece is its cellar: what stands in the open is the highest one.
        if (!buried && first.maxY() < top - 2)
            first = pieces.stream().map(StructurePiece::getBoundingBox).max(java.util.Comparator.comparingInt(BoundingBox::maxY)).orElse(first);
        Landing.Stand beside = buried ? null : beside(level, first, pieces);
        if (beside != null && beside.quality() >= FAIR) return beside;
        Landing.Stand inside = inside(level, pieces);
        return inside != null ? inside : beside;
    }

    /** The best ground round the first piece, outside every piece, nearest ring first. */
    @Nullable
    private static Landing.Stand beside(ServerLevel level, BoundingBox first, List<StructurePiece> pieces) {
        Landing.Stand best = null;
        for (int out : BESIDE) {
            if (out > LocateConfig.landingBeside()) break;
            BoundingBox ring = first.inflatedBy(out);
            for (int x = ring.minX(); x <= ring.maxX(); x += 2)
                for (int z = ring.minZ(); z <= ring.maxZ(); z += x == ring.minX() || x + 2 > ring.maxX() ? 2 : Math.max(2, ring.maxZ() - ring.minZ())) {
                    int bx = x, bz = z;
                    if (pieces.stream().anyMatch(p -> p.getBoundingBox().intersects(bx - 1, bz - 1, bx + 1, bz + 1))) continue;
                    Landing.load(level, new BlockPos(x, 0, z), 2);
                    // in a sky structure's column the ground below the veil is not its ground
                    int y = first.minY() > io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
                            : SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos feet = new BlockPos(x, y, z);
                    if (y < first.minY() - BESIDE_UP || y > first.maxY() + BESIDE_UP || !Landing.canStand(level, feet)) continue;
                    double q = Landing.quality(level, feet);
                    if (best == null || q > best.quality()) best = new Landing.Stand(feet, q);
                }
            if (best != null && best.quality() >= Landing.GOOD) break;
        }
        return best;
    }

    /** The best floor inside the pieces, the first piece's before the next's. */
    @Nullable
    private static Landing.Stand inside(ServerLevel level, List<StructurePiece> pieces) {
        Landing.Stand best = null;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (StructurePiece piece : pieces.subList(0, Math.min(PIECES, pieces.size()))) {
            BoundingBox b = piece.getBoundingBox();
            BlockPos mid = b.getCenter();
            double half = Math.max(1, Math.max(b.getXSpan(), b.getZSpan()) / 2.0);
            for (int x = b.minX(); x <= b.maxX(); x++)
                for (int z = b.minZ(); z <= b.maxZ(); z++)
                    for (int y = b.minY() + 1; y <= b.maxY(); y++) {
                        if (!Landing.canStand(level, p.set(x, y, z))) continue;
                        // the middle of a room before its corners
                        double q = Landing.quality(level, p) - 0.1 * Math.hypot(x - mid.getX(), z - mid.getZ()) / half;
                        if (best == null || q > best.quality()) best = new Landing.Stand(p.immutable(), q);
                    }
            if (best != null && best.quality() >= Landing.GOOD) break;
        }
        return best;
    }

    // ---- a point, a column, the air

    private static int pos(CommandContext<CommandSourceStack> c, Dim d) throws CommandSyntaxException {
        ServerLevel level = Locate.level(c.getSource(), d);
        ServerPlayer player = c.getSource().getPlayerOrException();
        var room = LocateStructures.findRoomNear(level, x(c), IntegerArgumentType.getInteger(c, "y"), z(c), LocateConfig.standReach());
        if (room.isEmpty()) return column(c.getSource(), d, x(c), z(c), "");
        arrive(player, level, room.get(), null, false);
        said(c.getSource(), d, room.get(), "", "");
        return 1;
    }

    private static int air(CommandContext<CommandSourceStack> c, Dim d) throws CommandSyntaxException {
        ServerLevel level = Locate.level(c.getSource(), d);
        BlockPos to = new BlockPos(x(c), IntegerArgumentType.getInteger(c, "y"), z(c));
        arrive(c.getSource().getPlayerOrException(), level, to, null, true);
        said(c.getSource(), d, to, "", ". You are in the air, with Slow Falling");
        return 1;
    }

    /** The ground at (x, z); in the End with none near, the nearest there is, looked for as a biome's is. */
    static int column(CommandSourceStack src, Dim d, int x, int z, String what) throws CommandSyntaxException {
        ServerLevel level = Locate.level(src, d);
        ServerPlayer player = src.getPlayerOrException();
        var ground = ground(level, x, z);
        if (ground.isEmpty() && d == Dim.END) {
            LocateJobs.start(new Land(src, player, d, level, null, d.label, x, z));
            return 1;
        }
        BlockPos to = ground.orElse(new BlockPos(x, floatY(level), z));
        arrive(player, level, to, null, ground.isEmpty());
        said(src, d, to, what, ground.isEmpty() ? FLOATING : "");
        return 1;
    }

    /** Level ground at or near (x, z), below the sky layer. */
    static Optional<BlockPos> ground(ServerLevel level, int x, int z) {
        return LocateStructures.findGround(level, x, z, LocateConfig.groundRadius()).map(g -> {
            Landing.Stand s = Landing.settle(level, g, LocateConfig.landingSettle(), 2, null);
            return s == null ? g : s.feet();
        });
    }

    static int floatY(ServerLevel level) {
        return Math.min(level.getMaxBuildHeight() - 2, Math.max(level.getSeaLevel(), LocateConfig.noGroundY()));
    }

    /** Puts the player there, facing {@code look} if given; {@code floating}: with Slow Falling. */
    static void arrive(ServerPlayer player, ServerLevel level, BlockPos to, @Nullable Vec3 look, boolean floating) {
        float yaw = player.getYRot(), pitch = player.getXRot();
        if (look != null) {
            double dx = look.x - to.getX() - 0.5, dy = look.y - to.getY() - player.getEyeHeight(), dz = look.z - to.getZ() - 0.5;
            if (dx * dx + dz * dz > 1) {
                yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
                pitch = (float) Math.max(-40, Math.min(30, -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
            }
        }
        player.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, Set.of(), yaw, pitch);
        player.resetFallDistance();
        if (floating) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * LocateConfig.slowFallSeconds()));
    }

    private static void said(CommandSourceStack src, Dim d, BlockPos to, String what, String note) {
        String where = String.format(Locale.ROOT, "%d %d %d in %s", to.getX(), to.getY(), to.getZ(), d.label);
        src.sendSuccess(() -> Component.literal("Teleported to " + where + what + note), true);
    }
}
