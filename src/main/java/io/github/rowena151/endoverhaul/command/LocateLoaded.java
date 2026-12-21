package io.github.rowena151.endoverhaul.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.rowena151.endoverhaul.command.Locate.Found;
import io.github.rowena151.endoverhaul.command.Locate.Reach;
import io.github.rowena151.endoverhaul.command.LocateStructures.Dim;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrTagKeyArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of {@code /endoverhaul locate} that read what the world already holds: points of interest (stored for every
 * generated chunk, read a chunk at a time without loading the chunk itself), blocks (loaded chunks only, skipping every
 * chunk section whose palette cannot hold the block) and loaded mobs. Block and POI searches walk chunk rings outward,
 * a slice per tick, and stop once nothing nearer can turn up.
 */
public final class LocateLoaded {
    private LocateLoaded() {}

    static Stream<ResourceLocation> poiIds(CommandSourceStack src) {
        return src.getServer().registryAccess().registryOrThrow(Registries.POINT_OF_INTEREST_TYPE).keySet().stream().sorted();
    }

    static Stream<ResourceLocation> poiTags(CommandSourceStack src) {
        return src.getServer().registryAccess().registryOrThrow(Registries.POINT_OF_INTEREST_TYPE).getTagNames().map(t -> t.location());
    }

    /** A find in a chunk walk: what it is (for per-kind lists), where, how far (3D). */
    private record Spot(ResourceLocation kind, BlockPos pos, double distance) {}

    /**
     * Walks chunk rings out from {@code origin}, one chunk per {@link #visit}, keeping either the nearest {@code count}
     * spots (one thing) or the nearest of each kind (everything).
     */
    private abstract static class ChunkWalk extends LocateJobs.Job {
        final ServerLevel level;
        final BlockPos origin;
        final int maxBlocks, count, rings;
        final boolean perKind;
        final List<Spot> spots = new ArrayList<>();
        final Map<ResourceLocation, Spot> nearestOf = new HashMap<>();
        int ring, index;

        ChunkWalk(CommandSourceStack src, String what, ServerLevel level, BlockPos origin, int maxBlocks, int count, boolean perKind) {
            super(src, what);
            this.level = level;
            this.origin = origin;
            this.maxBlocks = maxBlocks;
            this.count = count;
            this.perKind = perKind;
            this.rings = (maxBlocks >> 4) + 1;
        }

        abstract void visit(ChunkPos cp);

        void add(ResourceLocation kind, BlockPos pos) {
            double d = Math.sqrt(pos.distSqr(origin));
            if (d > maxBlocks) return;
            if (perKind) {
                Spot s = nearestOf.get(kind);
                if (s == null || d < s.distance()) nearestOf.put(kind, new Spot(kind, pos, d));
            } else {
                spots.add(new Spot(kind, pos, d));
                if (spots.size() > count * 4) trim();
            }
        }

        private void trim() {
            spots.sort(Comparator.comparingDouble(Spot::distance));
            spots.subList(count, spots.size()).clear();
        }

        List<Spot> result() {
            List<Spot> out = new ArrayList<>(perKind ? nearestOf.values() : spots);
            out.sort(Comparator.comparingDouble(Spot::distance));
            return perKind || out.size() <= count ? out : out.subList(0, count);
        }

        @Override
        protected boolean step(long deadline) {
            int cx = origin.getX() >> 4, cz = origin.getZ() >> 4;
            while (ring <= rings) {
                // Chunks of ring r are at least (r - 1) * 16 blocks away: once the count-th spot is nearer, stop.
                if (index == 0 && !perKind && spots.size() >= count) {
                    trim();
                    if (spots.get(count - 1).distance() <= (ring - 1) * 16.0) return true;
                }
                int sides = Math.max(1, 8 * ring);
                while (index < sides) {
                    int[] d = ringOffset(ring, index++);
                    visit(new ChunkPos(cx + d[0], cz + d[1]));
                    if (System.nanoTime() > deadline) return false;
                }
                index = 0;
                ring++;
            }
            return true;
        }

        @Override
        protected double progress() {
            return ring / (double) Math.max(1, rings);
        }
    }

    /** Offset of cell {@code i} on the edge of square ring {@code r}. */
    static int[] ringOffset(int r, int i) {
        if (r == 0) return new int[] {0, 0};
        int side = i / (2 * r), off = i % (2 * r);
        return switch (side) {
            case 0 -> new int[] {-r + off, -r};
            case 1 -> new int[] {r, -r + off};
            case 2 -> new int[] {r - off, r};
            default -> new int[] {-r, r - off};
        };
    }

    // ---- points of interest

    static int pois(CommandContext<CommandSourceStack> c, Dim d, @Nullable ResourceOrTagKeyArgument.Result<PoiType> target, Reach reach, int count)
            throws CommandSyntaxException {
        CommandSourceStack src = c.getSource();
        ServerLevel level = Locate.level(src, d);
        BlockPos origin = Locate.originIn(src, d);
        Predicate<Holder<PoiType>> test = target == null ? h -> true : target;
        int n = count < 0 ? LocateConfig.defaultCount() : count;
        String what = (target == null ? "every point of interest" : Locate.pretty(target.asPrintable())) + " in " + d.label;
        String again = "/endoverhaul locate poi " + d.id + (target == null ? "" : " " + target.asPrintable());
        PoiManager pois = level.getPoiManager();
        LocateJobs.start(new ChunkWalk(src, what, level, origin, reach.blocks(), n, target == null) {
            @Override
            void visit(ChunkPos cp) {
                pois.getInChunk(test, cp, PoiManager.Occupancy.ANY)
                        .forEach(r -> add(r.getPoiType().unwrapKey().map(k -> k.location()).orElse(ResourceLocation.withDefaultNamespace("unknown")), r.getPos()));
            }

            @Override
            protected void report(boolean partial) {
                List<Found> found = new ArrayList<>();
                for (Spot s : result())
                    found.add(new Found(Locate.pretty(s.kind()), s.kind() + "\nClick for the nearest " + LocateConfig.defaultCount(),
                            "/endoverhaul locate poi " + d.id + " " + s.kind(), s.pos(), true, s.distance(),
                            "/endoverhaul locate goto " + d.id + " pos " + s.pos().getX() + " " + s.pos().getY() + " " + s.pos().getZ()));
                String title = target == null ? "Nearest points of interest in " + d.label : "Nearest " + Locate.pretty(target.asPrintable()) + " in " + d.label;
                Locate.send(source, title, Locate.from(source, d, origin) + ", generated chunks", reach, partial, origin, found, again, n);
            }
        });
        return 1;
    }

    // ---- blocks

    static int blocks(CommandContext<CommandSourceStack> c, ResourceOrTagKeyArgument.Result<Block> target, Reach reach, int count) {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        BlockPos origin = BlockPos.containing(src.getPosition());
        Predicate<BlockState> test = s -> target.test(s.getBlockHolder());
        int n = count < 0 ? LocateConfig.defaultCount() : count;
        int perSection = LocateConfig.blockHitsPerSection();
        String what = Locate.pretty(target.asPrintable());
        String again = "/endoverhaul locate block " + target.asPrintable();
        String dimId = level.dimension().location().toString();
        Dim dim = Dim.of(level.dimension());
        LocateJobs.start(new ChunkWalk(src, what, level, origin, reach.blocks(), n, false) {
            @Override
            void visit(ChunkPos cp) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x, cp.z);
                if (chunk == null) return; // loaded chunks only: nothing is generated or read from disk
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection s = sections[i];
                    if (s.hasOnlyAir() || !s.maybeHas(test)) continue; // the palette says it can't be here
                    int baseY = level.getSectionYFromSectionIndex(i) << 4, kept = 0;
                    for (int y = 0; y < 16 && kept < perSection; y++)
                        for (int z = 0; z < 16 && kept < perSection; z++)
                            for (int x = 0; x < 16 && kept < perSection; x++) {
                                BlockState st = s.getBlockState(x, y, z);
                                if (!test.test(st)) continue;
                                kept++;
                                add(st.getBlockHolder().unwrapKey().map(k -> k.location()).orElseThrow(), new BlockPos(cp.getMinBlockX() + x, baseY + y, cp.getMinBlockZ() + z));
                            }
                }
            }

            @Override
            protected void report(boolean partial) {
                List<Found> found = new ArrayList<>();
                for (Spot s : result())
                    found.add(new Found(Locate.pretty(s.kind()), s.kind().toString(), null, s.pos(), true, s.distance(), teleport(dim, dimId, s.pos())));
                Locate.send(source, "Nearest " + what, origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + ", loaded chunks", reach, partial, origin, found, again, n);
            }
        });
        return 1;
    }

    /** The goto button where the dimension is one of the two; plain /tp elsewhere (the Nether, other mods' dimensions). */
    private static String teleport(@Nullable Dim dim, String dimId, BlockPos p) {
        return dim != null ? "/endoverhaul locate goto " + dim.id + " pos " + p.getX() + " " + p.getY() + " " + p.getZ()
                : "/execute in " + dimId + " run tp @s " + p.getX() + " " + (p.getY() + 1) + " " + p.getZ();
    }

    // ---- loaded mobs

    static int entities(CommandContext<CommandSourceStack> c, @Nullable ResourceOrTagKeyArgument.Result<EntityType<?>> target, Reach reach, int count) {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        Vec3 at = src.getPosition();
        BlockPos origin = BlockPos.containing(at);
        double max2 = (double) reach.blocks() * reach.blocks();
        int n = count < 0 ? LocateConfig.defaultCount() : count;
        List<Entity> hits = new ArrayList<>();
        Map<EntityType<?>, Entity> nearestOf = new HashMap<>();
        for (Entity e : level.getAllEntities()) {
            if (e == src.getEntity() || e.isRemoved()) continue;
            double d2 = e.distanceToSqr(at);
            if (d2 > max2) continue;
            if (target != null) {
                if (target.test(e.getType().builtInRegistryHolder())) hits.add(e);
            } else {
                Entity b = nearestOf.get(e.getType());
                if (b == null || d2 < b.distanceToSqr(at)) nearestOf.put(e.getType(), e);
            }
        }
        if (target == null) hits.addAll(nearestOf.values());
        hits.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        if (target != null && hits.size() > n) hits = hits.subList(0, n);
        List<Found> found = new ArrayList<>();
        for (Entity e : hits) {
            ResourceLocation id = EntityType.getKey(e.getType());
            String name = e.hasCustomName() ? e.getName().getString() + " (" + Locate.pretty(id) + ")" : Locate.pretty(id);
            found.add(new Found(name, id + "\nClick for the nearest " + LocateConfig.defaultCount(), "/endoverhaul locate entity " + id, e.blockPosition(), true,
                    Math.sqrt(e.distanceToSqr(at)), "/tp @s " + e.getStringUUID()));
        }
        String title = target == null ? "Nearest mobs of each kind" : "Nearest " + Locate.pretty(target.asPrintable());
        String again = "/endoverhaul locate entity" + (target == null ? "" : " " + target.asPrintable());
        Locate.send(src, title, origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + ", loaded", reach, false, origin, found, again, n);
        return found.size();
    }
}
