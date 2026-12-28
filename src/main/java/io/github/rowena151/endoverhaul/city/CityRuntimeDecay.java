package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A Domain City already standing when its dragon dies decays where it stands (docs/10: "the Destabilised timers carry
 * a city from one to the other at runtime"). Once its domain has been cleared for {@code cities.decayDays}, each
 * chunk of the city near a player crumbles the same way a Decaying City is built: the same seeded rolls, so the city
 * ends up as if it had generated decayed (purpur crumbles and falls away, lights go out). It happens once per chunk,
 * a few chunks at a time. Shulkers meet their fate through Destabilisation; Guarded Vaults turn to Cracked Vaults; the altar is left as it is.
 */
public final class CityRuntimeDecay {
    private CityRuntimeDecay() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CityRuntimeDecay::onTick);
    }

    private static void onTick(ServerTickEvent.Post e) {
        int interval = EndOverhaulConfig.cityRuntimeInterval();
        if (interval <= 0 || e.getServer().getTickCount() % interval != 0) return;
        ServerLevel end = e.getServer().getLevel(Level.END);
        if (end == null || end.players().isEmpty()) return;
        int budget = EndOverhaulConfig.cityRuntimeChunks(), r = EndOverhaulConfig.cityRuntimeRadius();
        for (ServerPlayer p : end.players()) {
            ChunkPos at = p.chunkPosition();
            for (int dx = -r; dx <= r && budget > 0; dx++)
                for (int dz = -r; dz <= r && budget > 0; dz++) {
                    LevelChunk chunk = end.getChunkSource().getChunkNow(at.x + dx, at.z + dz);
                    if (chunk != null && decayChunk(end, chunk, EndCities.gameTime()) >= 0) budget--;
                }
        }
    }

    /**
     * Decays the parts of Domain Cities in this chunk whose domain has been dead long enough; marks the chunk done.
     * Returns the blocks changed, or -1 when the chunk needed no look (done already, or no city in it), so the caller
     * only spends its budget on chunks it actually scanned. Public for tests.
     */
    public static int decayChunk(ServerLevel end, LevelChunk chunk, long gameTime) {
        if (chunk.hasData(ModCities.CITY_DECAYED.get())) return -1;
        Structure city = end.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.END_CITY);
        if (city == null) return -1;
        var refs = chunk.getReferencesForStructure(city);
        if (refs.isEmpty()) return -1;
        int changed = 0;
        boolean pending = false;
        BoundingBox inChunk = new BoundingBox(chunk.getPos().getMinBlockX(), end.getMinBuildHeight(), chunk.getPos().getMinBlockZ(),
                chunk.getPos().getMaxBlockX(), end.getMaxBuildHeight() - 1, chunk.getPos().getMaxBlockZ());
        for (long ref : refs) {
            // Only cities whose start chunk is loaded: never a disk read on the server thread. Otherwise look again later.
            LevelChunk home = end.getChunkSource().getChunkNow(ChunkPos.getX(ref), ChunkPos.getZ(ref));
            if (home == null) {
                pending = true;
                continue;
            }
            StructureStart start = home.getStartForStructure(city);
            if (start == null || !start.isValid() || start.getPieces().isEmpty()) continue;
            if (!(start.getPieces().get(0) instanceof CityPiece first) || first.endoverhaul$cityState() != CityState.DOMAIN) continue;
            // The base floor's template position is the point the city's state was decided at when it was laid out.
            BlockPos anchor = start.getPieces().get(0) instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t
                    ? t.templatePosition() : start.getPieces().get(0).getBoundingBox().getCenter();
            if (EndCities.stateAt(end.getSeed(), anchor.getX(), anchor.getZ(), gameTime) != CityState.DECAYING) {
                pending = true; // still standing: look again later
                continue;
            }
            // A chunk at the loaded area's edge still holds its banners' block entities as saved data: make them real,
            // or a banner whose wall falls leaves its block entity behind.
            io.github.rowena151.endoverhaul.block.PendingBlockEntities.settle(end, chunk.getPos());
            var standing = CityTops.sound(start.getPieces(), false);
            var tower = CityTops.sound(start.getPieces(), true);
            // the beams first: what they leave wears with the towers they stood in
            for (StructurePiece piece : start.getPieces()) if (piece instanceof CityBeamPiece beam && beam.getBoundingBox().intersects(inChunk)) changed += beam.fall(end, inChunk);
            for (StructurePiece piece : start.getPieces()) {
                BoundingBox box = piece.getBoundingBox();
                if (!box.intersects(inChunk) || piece instanceof io.github.rowena151.endoverhaul.structure.CityUndercroftPiece || piece instanceof CityBeamPiece) continue; // the hall below keeps standing
                if (piece instanceof CityRoomPiece room) changed += room.fall(end, inChunk);
                boolean ship = piece instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t && "ship".equals(templateOf(t));
                changed += decayBox(end, intersection(box, inChunk), ship, standing, tower, held(end, intersection(box, inChunk)), start.getPieces().get(0).getBoundingBox().minY());
                if (piece instanceof CityRoomPiece room) changed += room.drop(end, inChunk, held(end, intersection(box, inChunk.inflatedBy(1))));
                if (piece instanceof net.minecraft.world.level.levelgen.structure.TemplateStructurePiece t && CityTerraces.has(templateOf(t))) changed += CityTerraces.fall(end, t, templateOf(t), inChunk, start.getPieces());
            }
            var shafts = CityTops.shafts(start.getPieces());
            // Last, once everything that touches it has worn: a crumb left with nothing round it.
            for (StructurePiece piece : start.getPieces())
                if (piece.getBoundingBox().intersects(inChunk) && !(piece instanceof io.github.rowena151.endoverhaul.structure.CityUndercroftPiece) && !(piece instanceof CityBeamPiece))
                    changed += crumbs(end, intersection(piece.getBoundingBox(), inChunk.inflatedBy(1)), shafts);
        }
        if (!pending) chunk.setData(ModCities.CITY_DECAYED.get(), true);
        return changed;
    }

    private static String templateOf(net.minecraft.world.level.levelgen.structure.TemplateStructurePiece piece) {
        return ((io.github.rowena151.endoverhaul.mixin.TemplateStructurePieceAccessor) piece).endoverhaul$templateName();
    }

    private static BoundingBox intersection(BoundingBox a, BoundingBox b) {
        return new BoundingBox(Math.max(a.minX(), b.minX()), Math.max(a.minY(), b.minY()), Math.max(a.minZ(), b.minZ()),
                Math.min(a.maxX(), b.maxX()), Math.min(a.maxY(), b.maxY()), Math.min(a.maxZ(), b.maxZ()));
    }

    /**
     * Blocks something hangs on: an open cocoon's wall (a ship's elytra must never pop loose), an item frame's and a
     * shulker's face. Decay leaves these standing. Public for tests.
     */
    public static java.util.Set<BlockPos> held(ServerLevel end, BoundingBox box) {
        java.util.Set<BlockPos> out = new java.util.HashSet<>();
        var area = net.minecraft.world.phys.AABB.of(box).inflate(1);
        for (var frame : end.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, area)) out.add(frame.getPos().relative(frame.getDirection().getOpposite()));
        for (var shulker : end.getEntitiesOfClass(net.minecraft.world.entity.monster.Shulker.class, area)) out.add(shulker.blockPosition().relative(shulker.getAttachFace()));
        // A ship's wings and the husks in its hold, and their walls, which may stand in the next chunk's slice.
        for (BlockPos q : BlockPos.betweenClosed(box.minX() - 1, box.minY(), box.minZ() - 1, box.maxX() + 1, box.maxY(), box.maxZ() + 1)) {
            if (!end.hasChunkAt(q)) continue;
            BlockState s = end.getBlockState(q);
            if (!(s.getBlock() instanceof io.github.rowena151.endoverhaul.moth.MothCocoonBlock) && !(s.getBlock() instanceof io.github.rowena151.endoverhaul.moth.MothHuskBlock)) continue;
            out.add(q.immutable());
            out.add(q.relative(s.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getOpposite()));
        }
        return out;
    }

    /** A few blocks of the city's stone, or a lamp, that hang in the air with nothing on any side go; not what something hangs on,
     * nor a step in the altar's towers ({@code shafts}): the winding steps pass the open doors of its bridges touching nothing. A Driftvine goes when what it hung from has. */
    private static int crumbs(ServerLevel end, BoundingBox box, java.util.List<BoundingBox> shafts) {
        java.util.Set<BlockPos> held = null;
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!end.isLoaded(q)) continue;
            BlockState s = end.getBlockState(q);
            if (CitySettle.vine(s) && !s.canSurvive(end, q)) {
                for (BlockPos.MutableBlockPos v = q.mutable(); CitySettle.vine(end.getBlockState(v)); v.move(net.minecraft.core.Direction.DOWN), n++)
                    end.setBlock(v, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                continue;
            }
            if ((s.getBlock() instanceof net.minecraft.world.level.block.SlabBlock || s.getBlock() instanceof net.minecraft.world.level.block.StairBlock) && CityTops.in(shafts, q)) continue;
            if (!s.is(Blocks.END_ROD) && !CitySettle.built(s)) continue;
            var crumb = CityRoomPiece.adrift(end, q.immutable());
            if (crumb.isEmpty()) continue;
            if (held == null) held = held(end, box);
            if (!java.util.Collections.disjoint(crumb, held)) continue;
            for (BlockPos c : crumb) end.setBlock(c, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            n += crumb.size();
        }
        return n;
    }

    /** A Guarded Vault left in a decaying city becomes a Cracked Vault that opens by hand; who already looted it stays looted. */
    public static void crackVault(ServerLevel end, BlockPos q, BlockState s) {
        var opened = end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity v ? v.openedFor() : java.util.Set.<java.util.UUID>of();
        end.removeBlockEntity(q);
        end.setBlock(q, io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING, s.getValue(io.github.rowena151.endoverhaul.block.CrackedVaultBlock.FACING)), Block.UPDATE_ALL);
        if (end.getBlockEntity(q) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity v) v.addOpened(opened);
    }

    /**
     * The decay processor's rules, applied in place ({@link CityRuin}, then {@link CitySettle} over this slice of the
     * piece), sparing what something hangs on and anything with a block entity (vaults, cages, altars, relays) and
     * what it stands on. What is in {@code standing} never breaks off, and no hole opens in the altar's {@code tower} ({@link CityTops}). {@code baseY} is the city start's lowest block, as at generation.
     */
    private static int decayBox(ServerLevel end, BoundingBox box, boolean ship, java.util.List<BoundingBox> standing, java.util.List<BoundingBox> tower, java.util.Set<BlockPos> held, int baseY) {
        double scale = ship ? EndOverhaulConfig.cityShipDecay() : 1.0;
        double crumble = Math.min(1, EndOverhaulConfig.cityCrumble() * scale), holes = Math.min(1, EndOverhaulConfig.cityHoles() * scale);
        double trim = EndOverhaulConfig.cityTrimHoles(), lights = EndOverhaulConfig.cityLightsLost();
        double collapse = ship ? 0 : EndOverhaulConfig.cityCollapse();
        long seed = end.getSeed();
        int changed = 0;
        BlockState air = Blocks.AIR.defaultBlockState();
        java.util.Map<BlockPos, BlockState> was = new java.util.LinkedHashMap<>();
        java.util.Set<BlockPos> protect = new java.util.HashSet<>();
        for (BlockPos q0 : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockPos q = q0.immutable();
            BlockState s = end.getBlockState(q);
            if (s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.GUARDED_VAULT.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.TOP_VAULT.get())) { // a dead city's vault: the chains rust through (even with a shulker on it)
                crackVault(end, q, s);
                changed++;
                s = end.getBlockState(q);
            }
            was.put(q, s);
            if (held.contains(q)) protect.add(q);
            // Furniture the city's functions hang on (vaults, altars, cages, relays: some have no block entity).
            if (end.getBlockEntity(q) != null || s.is(io.github.rowena151.endoverhaul.registry.ModBrewer.BREWER_CAGE.get())
                    || io.github.rowena151.endoverhaul.relay.EnderRelays.isRelay(s)) {
                protect.add(q);
                protect.add(q.below());
                protect.add(q.above());
                if (s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get())) // the altar's floor round it
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) protect.add(q.offset(dx, -1, dz));
            }
        }
        java.util.Map<BlockPos, BlockState> blocks = new java.util.LinkedHashMap<>(was);
        java.util.Set<BlockPos> removed = new java.util.HashSet<>();
        for (var e : was.entrySet()) {
            BlockPos q = e.getKey();
            BlockState s = e.getValue();
            if (s.isAir() || protect.contains(q)) continue;
            int x = q.getX(), y = q.getY(), z = q.getZ();
            BlockState to = null;
            boolean stone = s.is(Blocks.PURPUR_BLOCK) || s.is(Blocks.PURPUR_PILLAR) || s.is(Blocks.AMETHYST_BLOCK), trimmed = s.is(Blocks.PURPUR_STAIRS) || s.is(Blocks.PURPUR_SLAB);
            boolean light = s.is(Blocks.END_ROD) || s.is(Blocks.MAGENTA_STAINED_GLASS) || s.is(Blocks.MAGENTA_STAINED_GLASS_PANE)
                    || s.is(Blocks.PURPLE_STAINED_GLASS) || s.is(Blocks.PURPLE_STAINED_GLASS_PANE)
                    || ship && (s.is(Blocks.PINK_STAINED_GLASS_PANE) || s.is(Blocks.WHITE_STAINED_GLASS_PANE)); // its sail
            // Above a tower's break everything went down together (furniture is spared above: a player may have used it).
            if (CitySettle.built(s) && CityRuin.collapsed(seed, baseY, x, y, z, collapse) && !CityTops.in(standing, q)) to = air;
            // First architecture grows over the same patches it would have at generation (not on a ship).
            else if (!ship && FirstGrowth.patch(seed, x, y, z, EndOverhaulConfig.cityFirstGrowth())
                    && FirstGrowth.over(s, seed, x, y, z, EndOverhaulConfig.cityFirstObsidian(), EndOverhaulConfig.cityFirstCrying()) instanceof BlockState grown) to = grown;
            // A Domain City's amethyst pillars crumble like the purpur they stand in for.
            else if (stone || trimmed) to = switch (CityRuin.fate(seed, baseY, x, y, z, crumble, CityTops.in(tower, q) ? 0 : holes, 0, trimmed ? trim : 1)) {
                case GONE -> air;
                case CRUMBLE -> ModCities.crumbledShape(s);
                case KEEP -> null;
            };
            else if (light && CityRuin.lightLost(seed, baseY, x, y, z, lights)) to = air;
            if (to == null) continue;
            blocks.put(q, to);
            if (to.isAir() && CitySettle.decayable(s)) removed.add(q);
        }
        for (BlockPos q : was.keySet()) if (CityTops.in(tower, q)) protect.add(q); // nothing of it settles either
        BoundingBox column = new BoundingBox(box.minX(), end.getMinBuildHeight(), box.minZ(), box.maxX(), end.getMaxBuildHeight() - 1, box.maxZ());
        CitySettle.settle(blocks, removed, protect, new CitySettle.Params(seed, baseY, EndOverhaulConfig.citySag(), EndOverhaulConfig.cityDebris(),
                ship ? 0 : EndOverhaulConfig.cityOvergrowth()), (x, y, z) -> CitySettle.ground(end, column, x, y, z));
        // Bales go with the floor they lay on; from below up, so a stack goes whole.
        for (BlockPos q : was.keySet())
            if (was.get(q).is(io.github.rowena151.endoverhaul.registry.ModWorldgen.TENDRIL_MAT.get()) && blocks.containsKey(q.below()) && blocks.get(q.below()).isAir()) blocks.put(q, air);
        for (var e : blocks.entrySet()) {
            if (e.getValue() == was.get(e.getKey()) || (!was.containsKey(e.getKey()) && end.getBlockState(e.getKey()) == e.getValue())) continue;
            end.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS);
            changed++;
        }
        return changed;
    }
}
